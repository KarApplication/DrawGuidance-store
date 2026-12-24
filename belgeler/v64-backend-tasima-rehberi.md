# Sunucuyu (backend) yeni bir makineye taşıma rehberi

`https://drawapi.ahmetkar.com` sunucusunu eski makineden yeni bir Linux sunucusuna taşır: Docker Swarm yığını, sırlar,
MongoDB verisi ve sertifika. Sürüm değişmez (55.0.0).

**Alan adı aynı kalmalı.** Yayındaki Android ve iOS uygulamaları `https://drawapi.ahmetkar.com` adresini içinde taşır;
taşınan şey adresin arkasındaki makinedir.

| | |
|---|---|
| Hazırlık (eski sunucu çalışırken) | 1–2 saat |
| Kesinti (son yedek + geri yükleme + DNS) | 10–20 dakika |
| Kesintide uygulama | Çizimler cihazda durduğu için çalışmaya devam eder; giriş, eşitleme ve satın alma doğrulaması bekler, sunucu dönünce kuyruktan gönderilir |
| Taşınmayan | Cloud Storage kovası `dgpackets`, Firebase, Google Play, App Store Connect (hepsi buluttadır) |

Kullanılan adlar: **ESKİ** = şimdiki sunucu, **YENİ** = yeni sunucu. `<...>` yer tutucudur. Bu rehberde sır değeri yoktur;
sırları ekrana, sohbete ya da dosyaya yazmayın.

---

## 1. Bir gün önce: DNS süresini kısalt

`ahmetkar.com` DNS yönetiminde `drawapi` A kaydının (varsa AAAA'nın da) **TTL** değerini `300` yapın. Adresi henüz değiştirmeyin. Böylece
geçiş günü yeni adres birkaç dakikada yayılır. Kontrol: `dig +noall +answer drawapi.ahmetkar.com`

## 2. YENİ sunucuyu hazırla

En az 2 çekirdek, 4 GB bellek, 40 GB disk; Ubuntu 24.04 LTS önerilir. (Yığın sınırları: api 2×1 GB, MongoDB 2 GB.)

```bash
sudo apt update && sudo apt -y upgrade
curl -fsSL https://get.docker.com | sudo sh
sudo timedatectl set-timezone UTC
sudo ufw default deny incoming
sudo ufw allow 80/tcp && sudo ufw allow 443/tcp
sudo ufw allow from <YÖNETİCİ_IP> to any port 22 proto tcp     # kendi IP'niz; yanlışsa SSH'tan düşersiniz
sudo ufw enable

sudo docker swarm init --advertise-addr <YENİ_IP>
N=$(sudo docker node ls -q)
sudo docker node update --label-add drawguidance.edge=true --label-add drawguidance.db=true "$N"
```

Birden çok düğüm kuracaksanız ek kapılar için `backend/docker/swarm/README.md` → "Güvenlik duvarı".

## 3. Kaynağı ve imaj erişimini kur

PC'deki `D:\Projects\DrawGuidance\backend` klasörünü `backend-55.0.0-dagitim-rehberi.md` 0. adımdaki gibi arşivleyip
YENİ sunucuya gönderin (`.env` ve `secrets` hariç), sonra:

```bash
mkdir -p ~/deploy/DrawGuidance && cd ~/deploy/DrawGuidance && tar xzf ~/backend-55.0.0.tar.gz
read -rs GHCR_PAT; echo "$GHCR_PAT" | sudo docker login ghcr.io -u ahmetkar --password-stdin; unset GHCR_PAT
sudo docker pull ghcr.io/ahmetkar/drawguidance-server:55.0.0      # imaj zaten ghcr'de, yeniden derlemek gerekmez
```

## 4. Sırları taşı

Docker sırları `docker secret` ile geri okunamaz; çalışan kapsayıcının içinden, ekrana basmadan aktarılır.

| Sır | Ne yapılmalı |
|---|---|
| `device_data_key` | **Aynısı taşınmalı.** Değişirse şifreli cihaz kayıtları okunamaz. |
| `ip_hash_salt` | Aynısı taşınmalı (eski özetler eşleşsin). |
| `play_service_account`, `gcs_service_account`, `apple_iap_key`, `slack_webhook`, `cli_password_hash` | Aynısı taşınır. |
| `mongo_root_password`, `mongo_app_password`, `mongo_backup_password`, `mongo_keyfile` | Yenisi üretilir (veri, parolalardan bağımsız taşınır). |

ESKİ sunucuda çalıştırın (ESKİ'den YENİ'ye SSH erişimi olmalı; YENİ'deki kullanıcı `docker` komutunu parolasız çalıştırabilmeli):

```bash
Y=<kullanici>@<YENİ_IP>
C=$(sudo docker ps -qf name=drawguidance_api | head -1)
aktar() { sudo docker exec "$C" cat "/run/secrets/$1" | ssh "$Y" "sudo docker secret create $2 -" >/dev/null && echo "tamam $2"; }
aktar device_data_key   device_data_key
aktar ip_hash_salt      ip_hash_salt
aktar play.json         play_service_account
aktar gcs.json          gcs_service_account
aktar apple_iap.p8      apple_iap_key
aktar slack_webhook     slack_webhook
aktar cli_password_hash cli_password_hash
```

YENİ sunucuda MongoDB için:

```bash
for s in mongo_root_password mongo_app_password mongo_backup_password; do
  openssl rand -base64 33 | tr -d '\n' | sudo docker secret create "$s" -
done
openssl rand -base64 756 | tr -d '\n' | sudo docker secret create mongo_keyfile -
sudo docker secret ls        # 11 sır görünmeli
```

`device_data_key` değerinin bir kopyası parola yöneticinizde de dursun: eski sunucu kapandıktan sonra başka yerden bulunamaz.

## 5. Yığını YENİ sunucuda başlat

```bash
cd ~/deploy/DrawGuidance/backend/docker/swarm
sudo env REGISTRY=ghcr.io/ahmetkar API_TAG=55.0.0 ACME_EMAIL=ahmetkar.1258@gmail.com \
  docker stack deploy -c stack.yml --with-registry-auth --detach=false drawguidance
sudo docker stack services drawguidance        # traefik 1/1, socket-proxy 1/1, api 2/2, mongo1 1/1, mongo-backup 1/1
```

DNS hâlâ ESKİ sunucuyu gösterdiği için sertifika alınamaması bu aşamada normaldir (6. adım çözer). Ama Let's Encrypt'i boşuna
yormamak için 6. adımı hemen yapın.

## 6. Sertifikayı taşı (geçişte "güvenli değil" hatası olmasın)

ESKİ sunucuda:

```bash
sudo docker run --rm -v drawguidance_letsencrypt:/d:ro alpine cat /d/acme.json \
  | ssh "$Y" 'sudo docker service scale drawguidance_traefik=0 >/dev/null; sudo docker run --rm -i -v drawguidance_letsencrypt:/d alpine sh -c "cat > /d/acme.json && chmod 600 /d/acme.json"; sudo docker service scale drawguidance_traefik=1'
```

DNS'i değiştirmeden YENİ sunucuyu gerçek adla deneyin (kendi bilgisayarınızdan):

```bash
curl -fsS --resolve drawapi.ahmetkar.com:443:<YENİ_IP> https://drawapi.ahmetkar.com/api/health    # "version":"55.0.0"
```

Sertifika hatası çıkmamalı. Buraya kadar kullanıcılar hiç etkilenmedi.

## 7. Veri taşıma provası (kesintisiz)

8. adımın 2–4. komutlarını api'yi durdurmadan bir kez çalıştırın; süresini ölçün ve sayıları karşılaştırın. Geçişte aynı işlem
yeniden yapılır, `--drop` provadan kalan veriyi temizler.

## 8. Geçiş (kesinti burada başlar)

**1) ESKİ: yazmaları durdur.** Böylece son yedekten sonra hiçbir kayıt kaybolmaz.

```bash
sudo docker service scale drawguidance_api=0
```

**2) ESKİ: yedek al ve YENİ'ye gönder.**

```bash
M=$(sudo docker ps -qf name=drawguidance_mongo1 | head -1)
sudo docker exec "$M" bash -c 'umask 077; printf "password: \"%s\"\n" "$(cat /run/secrets/mongo_backup_password)" > /tmp/d.yml
  mongodump --quiet --config=/tmp/d.yml --uri="mongodb://dgbackup@localhost:27017/?authSource=admin&directConnection=true" --gzip --archive=/tmp/tasima.gz; r=$?; rm -f /tmp/d.yml; exit $r'
sudo docker cp "$M":/tmp/tasima.gz ./tasima.gz && sha256sum tasima.gz
scp tasima.gz "$Y":~/
```

**3) YENİ: geri yükle** (yalnız uygulamanın veritabanı; kullanıcılar ve parolalar yeni kurulumdan kalır).

```bash
sha256sum ~/tasima.gz                                   # ESKİ'deki özetle aynı olmalı
sudo docker service scale drawguidance_api=0
M=$(sudo docker ps -qf name=drawguidance_mongo1 | head -1)
sudo docker cp ~/tasima.gz "$M":/tmp/tasima.gz
sudo docker exec "$M" bash -c 'umask 077; printf "password: \"%s\"\n" "$(cat /run/secrets/mongo_root_password)" > /tmp/r.yml
  mongorestore --config=/tmp/r.yml --username=dgadmin --authenticationDatabase=admin --nsInclude="drawguidance.*" --drop --gzip --archive=/tmp/tasima.gz; r=$?; rm -f /tmp/r.yml /tmp/tasima.gz; exit $r'
```

**4) Sayıları karşılaştır** (ESKİ ve YENİ'de aynı komut; çıktılar aynı olmalı).

```bash
M=$(sudo docker ps -qf name=drawguidance_mongo1 | head -1)
sudo docker exec "$M" bash -c 'mongosh --quiet -u drawguidance -p "$(cat /run/secrets/mongo_app_password)" --authenticationDatabase drawguidance drawguidance \
  --eval "db.getCollectionNames().sort().forEach(c => print(c, db[c].countDocuments()))"'
```

**5) YENİ: aç ve dene.**

```bash
sudo docker service scale drawguidance_api=2
curl -fsS --resolve drawapi.ahmetkar.com:443:<YENİ_IP> https://drawapi.ahmetkar.com/api/health
```

**6) DNS'i çevir:** `drawapi` A kaydı → `<YENİ_IP>`. AAAA kaydı varsa yeni IPv6 adresine çevirin ya da silin (eski adreste kalırsa bazı
telefonlar eski sunucuya gider). `dig +short drawapi.ahmetkar.com @1.1.1.1` yeni adresi gösterince kesinti biter.

ESKİ sunucuda api kapalı kaldığı için, eski adresi hâlâ önbellekte tutan cihazlar kısa süre hata alır ve yeniden dener. Eski
sunucuya yazılıp kaybolan kayıt olmaz.

## 9. Denetim

```bash
curl -fsS https://drawapi.ahmetkar.com/api/health
curl -s -o /dev/null -w '%{http_code}\n' https://drawapi.ahmetkar.com/actuator/health                                    # 404
curl -s -o /dev/null -w '%{http_code}\n' -X POST https://drawapi.ahmetkar.com/api/v1/subscriptions/verify-apple          # 401
sudo docker service logs --since 15m drawguidance_api | grep -iE "error|exception|App Store|Planlar" | head
sudo docker service update --env-add BACKUP_ON_START=1 --force drawguidance_mongo-backup                                 # ilk yedek
```

| Kontrol | Beklenen |
|---|---|
| Telefonda Google ve Apple ile giriş | Çalışır; Premium hesapta Premium açık |
| Gelen kutusu ve hazır paketler | İner (Cloud Storage imzalı adresleri) |
| Web sitesinde destek formu ve hesap silme | Gönderilir (`WEB_ALLOWED_ORIGINS`, aşağıya bakın) |
| Play Console → Para kazanma → test bildirimi | Sunucu günlüğünde 200 |
| App Store Connect → sunucu bildirimi testi | 200 |

Adres değişmediği için Pub/Sub, Play Console, App Store Connect, Firebase ve Vercel'de ayar değiştirmek gerekmez.

> **`WEB_ALLOWED_ORIGINS`** güncel `stack.yml`'de `https://drawguidance.karapplication.store`. Eski `stack.yml` ile dağıtılmış sunucuda
> `https://drawguidance.store` yazılıdır; o durumda sitedeki formlar CORS hatası verir. YENİ sunucuya güncel dosyayı koyun.

## 10. Geri dönüş

DNS çevrilmeden önce: YENİ'de api'yi kapatın, ESKİ'de `sudo docker service scale drawguidance_api=2`. Veri değişmedi.

DNS çevrildikten sonra: önce YENİ'de api'yi kapatın, 8. adımın 2–4. komutlarını **ters yönde** çalıştırın, sonra DNS'i eskiye çevirin.
Bunu atlarsanız geçişten sonra yazılan kayıtlar kaybolur.

## 11. Eski sunucuyu kapatma

1. En az **7 gün** bekleyin; yeni sunucuda gece yedeklerinin alındığını görün (`ls /backups`).
2. Son yedeği iki ayrı yerde saklayın ve bir kopyayı düzenli olarak sunucu dışına alın.
3. ESKİ'de `sudo docker stack rm drawguidance`; ardından diski sağlayıcının panelinden tamamen silin (birimlerde kullanıcı verisi ve sırlar var).
4. `drawapi` TTL değerini eski haline (ör. 3600) getirin.

## Cloud Storage'ı da taşımak isterseniz

Gerekmez; önerilmez. Hazır paket kayıtları `gs://dgpackets/...` adreslerini tutar. Başka projeye geçmek zorundaysanız kovayı
`gcloud storage rsync --recursive gs://dgpackets gs://<YENİ_KOVA>` ile kopyalayın, yeni hizmet hesabına `roles/storage.objectViewer`
verin, `gcs_service_account` sırrını ve `GCS_BUCKET` değerini değiştirin, paketleri `dg-cli.sh` ile yeni adreslerle yeniden yayımlayın.

## Sık hatalar

| Belirti | Neden ve çözüm |
|---|---|
| `secret not found` | 4. adımdaki sırlardan biri eksik. `sudo docker secret ls` ile karşılaştırın. |
| Sertifika hatası | `acme.json` taşınmadı ya da izni 600 değil. DNS çevrildikten sonra `sudo docker service update --force drawguidance_traefik` ile yeniden alınır. |
| api açılmıyor, günlükte `device-key` | `device_data_key` boş ya da 32 bayt değil; aktarımı yineleyin. |
| `mongo1` bekliyor | Düğümde `drawguidance.db=true` etiketi yok. |
| Cihaz kayıtları okunamıyor | `device_data_key` yeni üretilmiş. Eskisini `device_data_key_v2` adıyla oluşturup `stack.yml` → `secrets:` altında `name:` ile eşleyin. |
