#!/bin/bash
# DrawGuidance: ESKİ sunucudan YENİ sunucuya aktarım. ESKİ sunucuda çalıştırılır; hiçbir sır ekrana ya da diske yazılmaz.
#   bash eski-sunucudan-aktar.sh anahtar    aktarım anahtarı üretir, herkese açık yarısını gösterir
#   bash eski-sunucudan-aktar.sh hazirlik   imaj + sırlar + sertifika (kesinti yok)
#   bash eski-sunucudan-aktar.sh prova      verinin kopyası (kesinti yok, api durmaz)
#   bash eski-sunucudan-aktar.sh gecis      api'yi durdurur, son veriyi taşır (kesinti başlar; sonra DNS çevrilir)
set -euo pipefail
YENI=${YENI:-35.242.246.44}
TAG=${API_TAG:-55.0.0}
IMAJ=ghcr.io/ahmetkar/drawguidance-server:$TAG
K="$HOME/.ssh/dg_aktar"
y() { ssh -i "$K" -o IdentitiesOnly=yes -o StrictHostKeyChecking=accept-new -o ConnectTimeout=15 "aktarim@$YENI" "$@"; }
D="sudo docker"
kap() { local c; c=$($D ps -qf "name=drawguidance_$1" | head -1); [ -n "$c" ] || { echo "HATA: burada drawguidance_$1 çalışmıyor. Bu betik ESKİ sunucuda çalışır." >&2; exit 1; }; echo "$c"; }
onay() { read -rp "$1 (evet yazın): " c; [ "$c" = evet ] || { echo "Vazgeçildi."; exit 1; }; }
SAY='mongosh --quiet -u drawguidance -p "$(cat /run/secrets/mongo_app_password)" --authenticationDatabase drawguidance drawguidance --eval "db.getCollectionNames().sort().forEach(c => print(c, db[c].countDocuments()))"'

veri() {
  local m; m=$(kap mongo1)
  echo "Veri aktarılıyor..."
  $D exec "$m" bash -c 'umask 077; printf "password: \"%s\"\n" "$(cat /run/secrets/mongo_backup_password)" > /tmp/d.yml
    mongodump --quiet --config=/tmp/d.yml --uri="mongodb://dgbackup@localhost:27017/?authSource=admin&directConnection=true" --gzip --archive=/tmp/tasima.gz; r=$?; rm -f /tmp/d.yml; exit $r'
  $D exec "$m" cat /tmp/tasima.gz | y 'docker exec -i "$(docker ps -qf name=drawguidance_mongo1 | head -1)" bash -c "umask 077; cat > /tmp/tasima.gz"'
  local a b
  a=$($D exec "$m" sha256sum /tmp/tasima.gz | cut -d' ' -f1); $D exec "$m" rm -f /tmp/tasima.gz
  b=$(y 'docker exec "$(docker ps -qf name=drawguidance_mongo1 | head -1)" sha256sum /tmp/tasima.gz' | cut -d' ' -f1)
  [ "$a" = "$b" ] || { echo "HATA: arşiv bozuk geldi, yeniden çalıştırın." >&2; exit 1; }
  y 'docker exec -i "$(docker ps -qf name=drawguidance_mongo1 | head -1)" bash -s' <<'R'
umask 077; printf 'password: "%s"\n' "$(cat /run/secrets/mongo_root_password)" > /tmp/r.yml
mongorestore --quiet --config=/tmp/r.yml --username=dgadmin --authenticationDatabase=admin --nsInclude='drawguidance.*' --drop --gzip --archive=/tmp/tasima.gz; r=$?
rm -f /tmp/r.yml /tmp/tasima.gz; exit $r
R
  $D exec "$m" bash -c "$SAY" > /tmp/dg-eski.txt
  y 'docker exec -i "$(docker ps -qf name=drawguidance_mongo1 | head -1)" bash -s' <<<"$SAY" > /tmp/dg-yeni.txt
  if diff /tmp/dg-eski.txt /tmp/dg-yeni.txt; then echo "Kayıt sayıları aynı ($(wc -l < /tmp/dg-eski.txt) koleksiyon)."; else echo "Sayılar farklı (sol: eski, sağ: yeni)."; return 1; fi
}

case "${1:-}" in
  anahtar)
    [ -f "$K" ] || { mkdir -p "$HOME/.ssh"; chmod 700 "$HOME/.ssh"; ssh-keygen -q -t ed25519 -N '' -C dg-aktarim -f "$K"; }
    echo "Aşağıdaki satırı Claude'a gönderin (gizli değildir):"; cat "$K.pub" ;;
  hazirlik)
    y true && echo "Yeni sunucuya bağlanıldı."
    C=$(kap api)
    if y "docker image inspect $IMAJ" </dev/null >/dev/null 2>&1; then echo "imaj zaten var"; else echo "İmaj gönderiliyor (birkaç dakika)..."
      ID=$($D inspect --format '{{.Image}}' "$C"); $D tag "$ID" "$IMAJ"; $D save "$IMAJ" | gzip -1 | y 'gunzip | docker load'; fi
    while read -r -u 3 dosya ad; do
      if y "docker secret inspect $ad" </dev/null >/dev/null 2>&1; then echo "var    $ad"; continue; fi
      $D exec "$C" test -s "/run/secrets/$dosya" || { echo "EKSİK  $ad (eski sunucuda da yok)"; continue; }
      $D exec "$C" cat "/run/secrets/$dosya" | y "docker secret create $ad -" >/dev/null && echo "tamam  $ad"
    done 3<<'L'
device_data_key device_data_key
ip_hash_salt ip_hash_salt
play.json play_service_account
gcs.json gcs_service_account
apple_iap.p8 apple_iap_key
slack_webhook slack_webhook
cli_password_hash cli_password_hash
L
    $D run --rm -v drawguidance_letsencrypt:/d:ro alpine cat /d/acme.json </dev/null \
      | y 'docker volume create drawguidance_letsencrypt >/dev/null; docker run --rm -i -v drawguidance_letsencrypt:/d alpine sh -c "umask 077; cat > /d/acme.json; chmod 600 /d/acme.json"' && echo "tamam  sertifika"
    echo "Hazırlık bitti. Claude'a haber verin." ;;
  prova) veri; echo "Prova bitti. Eski sunucu çalışmaya devam ediyor." ;;
  gecis)
    onay "Eski sunucunun api'si durdurulacak ve kesinti başlayacak. Hazır mısınız?"
    y 'docker service scale -d drawguidance_api=0' >/dev/null
    $D service scale drawguidance_api=0
    if veri; then y 'docker service scale -d drawguidance_api=2' >/dev/null; echo; echo "ŞİMDİ DNS: drawapi A kaydını $YENI yapın (AAAA kaydı varsa silin)."
    else echo "Veri doğrulanamadı; eski sunucu yeniden açılıyor."; $D service scale drawguidance_api=2; exit 1; fi ;;
  *) sed -n 2,7p "$0"; exit 1 ;;
esac
