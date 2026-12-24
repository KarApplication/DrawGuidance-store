#!/bin/bash
# DrawGuidance sunucusu ilk açılış (Ubuntu 24.04, Compute Engine startup-script). Yinelenebilir; sır içermez.
set -euo pipefail
[ -f /var/lib/dg-hazir ] && exit 0
export DEBIAN_FRONTEND=noninteractive
timedatectl set-timezone UTC
if ! swapon --show | grep -q /swapfile; then
  fallocate -l 2G /swapfile; chmod 600 /swapfile; mkswap /swapfile; swapon /swapfile
  grep -q /swapfile /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi
printf 'vm.swappiness=10\nvm.max_map_count=262144\n' > /etc/sysctl.d/90-dg.conf; sysctl -q --system
apt-get update -q
apt-get install -yq ca-certificates curl gnupg unattended-upgrades
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
. /etc/os-release
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $VERSION_CODENAME stable" > /etc/apt/sources.list.d/docker.list
apt-get update -q
apt-get install -yq docker-ce docker-ce-cli containerd.io docker-buildx-plugin
mkdir -p /etc/docker
echo '{"log-driver":"json-file","log-opts":{"max-size":"10m","max-file":"5"},"live-restore":false}' > /etc/docker/daemon.json
systemctl enable docker; systemctl restart docker
IC=$(curl -fsS -H 'Metadata-Flavor: Google' http://metadata.google.internal/computeMetadata/v1/instance/network-interfaces/0/ip)
docker info --format '{{.Swarm.LocalNodeState}}' | grep -q '^active$' || docker swarm init --advertise-addr "$IC"
docker node update --label-add drawguidance.edge=true --label-add drawguidance.db=true "$(docker node ls -q)"
touch /var/lib/dg-hazir
