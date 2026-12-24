#!/bin/bash
# Günlük MongoDB yedeğini Cloud Storage'a kopyalar (cron). Makine hesabı kovaya yalnız yazabilir; silme ve okuma yetkisi yoktur.
set -euo pipefail
KOVA=drawguidance-sunucu-yedek
KAYNAK=/var/lib/docker/volumes/drawguidance_mongo-backups/_data
DURUM=/var/lib/dg-yedek; mkdir -p "$DURUM"
T=$(curl -fsS -H 'Metadata-Flavor: Google' http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token | python3 -c 'import json,sys;print(json.load(sys.stdin)["access_token"])')
for f in "$KAYNAK"/drawguidance-*.archive.gz; do
  [ -f "$f" ] || continue; ad=$(basename "$f"); [ -f "$DURUM/$ad" ] && continue
  printf 'header = "Authorization: Bearer %s"\n' "$T" | curl -fsS -K - -X POST -H 'Content-Type: application/gzip' --upload-file "$f" -o /dev/null \
    "https://storage.googleapis.com/upload/storage/v1/b/$KOVA/o?uploadType=media&name=mongo/$ad" && touch "$DURUM/$ad" && logger -t dg-yedek "gönderildi $ad"
done
find "$DURUM" -mtime +60 -delete
