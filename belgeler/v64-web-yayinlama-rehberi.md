# Web sitesini yayınlama (deploy) rehberi

Çizim Rehberi sitesi (`web/`, Next.js 16.5) Vercel'de çalışır; içerik, blog ve yönetim paneli Neon Postgres veritabanını kullanır.
Bu rehber iki durumu anlatır: **A)** çalışan siteyi güncellemek, **B)** sıfırdan kurmak ya da başka hesaba taşımak.

## A. Güncelleme (her sürümde)

1. **Denetle** (`web/` klasöründe, Node.js 22):
   ```bash
   npm ci
   npm audit --omit=dev      # yüksek/kritik açık çıkmamalı
   npm test && npm run lint && npm run build
   ```
2. **Veritabanı:** `db/schema.sql` ya da hazır blog yazıları değiştiyse, `.env.local` içinde `DATABASE_URL` varken:
   ```bash
   npm run db:migrate
   ```
   Tekrar çalıştırmak güvenlidir; paneldeki içeriği ezmez. **Önce göç, sonra dağıtım.** Yeni kod yeni tabloyu arar.
3. **Gönder:** Vercel'e bağlı dala push edin. Önce başka bir dalla açılan **Preview** adresinde bakın, sonra ana dala alın.
   Git kullanmıyorsanız `web/` klasöründe: `npx vercel` (önizleme), `npx vercel --prod` (yayın).
4. **Denetim:** aşağıdaki "Yayından sonra" tablosu.

**Geri alma:** Vercel → **Deployments** → önceki dağıtım → **Promote to Production**. Saniyeler sürer. Göçler yalnız ekleme yaptığı için veritabanını geri almak gerekmez.

### v64'te bir kez yapılacaklar

- **Göç zorunlu:** `npm run db:migrate` yorum tablosunu ve video ayarını ekler. Yapılmazsa site açılır, ama yorum bölümü görünmez ve panelde
  video kaydedilemez.
- **Belge videoları Google Drive'da:** `drive-videolari` klasörünü Drive'a yükleyin, klasörü "Bağlantıya sahip olan herkes: Görüntüleyen"
  yapın. Bağlantıları yönetim panelinde **Videolar** sayfasına girin (tek tek ya da toplu: her satıra `tr/vector-city.mp4 bağlantı`).
  Bağlantısı girilmeyen videonun yerinde kapak resmi görünür; dağıtım videoları beklemez.
- **Yorumlar:** yeni yorumlar panelde **Yorumlar** sayfasında onay bekler.

## B. Sıfırdan kurulum

### 1. Proje
Vercel → **Add New → Project** → depoyu seçin → **Root Directory: `web`**. Framework Next.js olarak tanınır; komutları değiştirmeyin.

### 2. Veritabanı
Vercel → **Storage → Create → Neon** → bölge olarak Avrupa (Frankfurt) → projeye bağlayın. `DATABASE_URL` kendiliğinden eklenir.

### 3. Ortam değişkenleri
**Settings → Environment Variables → Production** (sır olanları *Sensitive* işaretleyin):

| Değişken | Sır mı | Zorunlu mu | Değer |
|---|---|---|---|
| `DATABASE_URL` | Evet | Evet | Neon ekler |
| `ADMIN_ENCRYPTION_KEY` | Evet | Panel için | En az 32 karakter rastgele. Yereldekiyle **aynı**; değişirse kayıtlı iki adımlı doğrulama okunamaz |
| `IP_HASH_SALT` | Evet | Evet | En az 32 karakter rastgele; yoksa formlar hata verir |
| `NEXT_PUBLIC_SITE_URL` | Hayır | Alan adı farklıysa | Öntanımlı `https://drawguidance.karapplication.store` |
| `NEXT_PUBLIC_API_BASE_URL` | Hayır | Hayır | Öntanımlı `https://drawapi.ahmetkar.com` |
| `NEXT_PUBLIC_FIREBASE_API_KEY`, `_AUTH_DOMAIN`, `_PROJECT_ID`, `_APP_ID` | Hayır | Google ile hesap silme için | Firebase → Proje ayarları → Web uygulaması |
| `NEXT_PUBLIC_GOOGLE_SITE_VERIFICATION` ve öteki arama motorları | Hayır | Hayır | Doğrulama kodları |
| `TRUSTED_PROXY_HOPS` | Hayır | Hayır | Vercel'in önünde ayrıca vekil yoksa **boş** |

- `NEXT_PUBLIC_` ile başlayanlar tarayıcıda görünür; sır yazılmaz.
- `ADMIN_EMAIL` ve `ADMIN_PASSWORD` yalnız bilgisayarınızdaki `web/.env.local` içinde durur; Vercel'e eklenmez.
- Rastgele değer: `openssl rand -base64 48`. Değişken değişince **Redeploy** gerekir.

### 4. İlk göç ve yönetici
`web/.env.local` içine `DATABASE_URL`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` (en az 12 karakter) ve `ADMIN_ENCRYPTION_KEY` yazıp `npm run db:migrate`.
Sonra `/admin/login` → şifre → QR kodunu Google Authenticator ile tarayın → **10 kurtarma kodunu** saklayın.

### 5. Alan adı
Vercel → **Settings → Domains → Add** → alan adınız. Vercel'in gösterdiği kaydı DNS'e ekleyin (alt alan adında genellikle `CNAME`; Cloudflare'de
"DNS only"). Sertifika kendiliğinden gelir.

### 6. Alan adına bağlı ayarlar
Alan adı değişirse hepsi güncellenmeli:

| Yer | Ne |
|---|---|
| Firebase → Authentication → Yetkili alan adları | Yeni alan adı (yoksa Google girişi `unauthorized-domain` verir) |
| Sunucu `stack.yml` → `WEB_ALLOWED_ORIGINS` | Yeni köken (yoksa destek ve silme formları CORS hatası verir), sonra yığın yeniden dağıtılır |
| Play Console | Gizlilik politikası, hesap silme adresi, geliştirici web sitesi |
| App Store Connect | Gizlilik politikası, destek ve pazarlama adresleri |
| Search Console / Bing | Yeni mülk, `sitemap.xml`; eski adresten 301 yönlendirme |
| Uygulama | Uygulamadaki site bağlantıları yeni sürümle değişir; eski alan adı yönlendirme olarak açık kalsın |

> Sitenin adresi her yerde **`https://drawguidance.karapplication.store`** (24 Aralık 2026'da sunucu ayarı, belgeler ve testler de buna göre
> düzeltildi). Çalışan sunucuya yansıması için `stack.yml` ile yığının bir kez yeniden dağıtılması gerekir.

### 7. Eski veriyi taşımak (başka Neon/Vercel hesabına geçiyorsanız)
```bash
pg_dump "$ESKI_DATABASE_URL" --no-owner --no-privileges -Fc -f site.dump
pg_restore --no-owner --no-privileges -d "$YENI_DATABASE_URL" site.dump
```
`ADMIN_ENCRYPTION_KEY` ve `IP_HASH_SALT` aynı değerlerle taşınmalı. `site.dump` kişisel veri içerir; iş bitince silin.

## Yayından sonra

| Adres | Beklenen |
|---|---|
| `/` | Tarayıcı diline yönlenir |
| `/tr`, `/en`, `/ar`, `/hi` | Açılır; Arapça sağdan sola |
| `/tr/docs` | Dokümantasyon; bağlantısı girilmiş videolar Drive oynatıcısıyla açılır |
| `/tr/blog` ve bir yazı | Kart düzeni; yazının altında yorum formu ve "Tavsiye edilen yazılar" |
| `/tr/privacy`, `/tr/delete-account` | Açılır (mağazalar denetler) |
| `/app-ads.txt`, `/robots.txt`, `/sitemap.xml`, `/.well-known/security.txt` | 200 |
| `/tr/contact` | Deneme iletisi panelde **Mesajlar**'da görünür |
| `/admin` | Girişsiz açılmaz |

## Sık hatalar

| Belirti | Neden |
|---|---|
| Formlar 500 | `IP_HASH_SALT` yok ya da kısa |
| Panel "kapalı" | `DATABASE_URL` yok ya da göç çalışmadı |
| Panelde kod kabul edilmiyor | `ADMIN_ENCRYPTION_KEY` yereldekinden farklı. `.env.local`'a `ADMIN_RESET=1` ekleyip göçü çalıştırın, sonra satırı silin |
| Derleme bellekten düşüyor ya da eski görünüyor | **Redeploy** → "Use existing Build Cache" kapalı |
| `relation ... does not exist` | Dağıtım göçten önce yapıldı; `npm run db:migrate` |
