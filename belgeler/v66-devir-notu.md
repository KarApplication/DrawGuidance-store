# v66 devir notu: 192 dil (1.18.0 / 67)

Dal `claude/v66-dil`, taban `claude/v64` (4e13806). Android ve iOS birlikte.

## Dil kataloğu ve araçlar (`tools/i18n`)

| Dosya | İş |
|---|---|
| `languages.json` | 192 dil: kod, kendi adı, İngilizce adı, yön, Android niteleyicisi, iOS paket adı |
| `translate.py` | Vertex AI ile çeviri; ara sonuç `--tm` klasöründe (depoda değil), `--write` tam olan dilleri dosyalara yazar |
| `generate.py` | Çevirisi tam olan dilleri `AppLanguage.kt`, `build.gradle.kts`, `AppLanguage.swift` içine yazar |
| `ios/tools/strings-export/convert.py` | iOS dosyaları, indirilen paketler ve `packs.json` |

Metin eklenince: `values/` (İngilizce) ve `values-tr/` + eski 7 dil elle; sonra `translate.py`, `translate.py --write`, `generate.py`, `convert.py`.
Çevirisi eksik dil uygulamada görünmez.

## Android

- Taban `values/` İngilizce (dil paketi olmayan telefonda Türkçe görünmesin), Türkçe `values-tr/`. Testler `tr` niteleyicisiyle koşar.
- `resources/i18n/*.tsv` derlemede `raw-xx/i18n_content` kaynağı olur (`generateContentTables`), böylece AAB'nin dil bölmesine girer.
- `LanguagePacks` (Play), `LanguageDownloads` (durum: kurulu, değil, iniyor %, hata; Koin tekili, sıra), `LanguagePicker.kt` (arama ve liste),
  `LanguagePackHost` (seçili dilin paketi eksikse açılışta indirir). Yüzde Play'in bildirdiği bayt oranıdır.
- `CanvasEditScreen` metot sınırında: artımlı derleme "Method too large" verirse `app/build/kotlin` ve `app/build/tmp/kotlin-classes` silinip
  yeniden derlenir (tam derleme geçer).

## iOS

- IPA'da yalnız Türkçe ve İngilizce. Öteki diller `<dil>.dglang` (LZFSE + JSON, içerik SHA-256 ile denetlenir).
- `LanguagePacks` (durum ve seçim), `LanguagePackStore` (yerleşim, denetim), `WebLanguagePacks` (`https://drawguidance.karapplication.store/lang/<dil>-<özet>.dglang`),
  `AppleLanguagePacks` (Background Assets), `LanguagePickerView`, `LanguageHost` (dil değişince ekranlar yeniden kurulur; ilk açılış penceresi).
- Seçim `AppleLanguages`'a yazılır; iOS Ayarlar'ındaki uygulama diliyle aynı kaynaktır.
- Apple'ın barındırdığı paketler (`apple-packs.yml`, `LangPackDownloader`) yalnız iş akışında `apple_packs=true` ile derlenir. Gerekenler:
  `group.com.karapp.drawguidance` grubu ve `com.karapp.drawguidance.langpacks` kimliği (geliştirici sitesinden, API'de yok).
  iOS 27 `language` alanına bakar; iOS 26'da eklenti seçer. Apple sınırı uygulama başına 200 paket.
- Düzeltilen eski hata: ana ekrandaki ad ve izin metinleri bütün dillerde Türkçeydi.

## Yayın sırası

1. Paketler `web/public/lang/` içinde yayımlanır (yayımlanmadan iOS sürümü çıkarsa öteki diller inmez, uygulama İngilizce açılır).
2. İsteğe bağlı: `apple_packs=true, upload=true` ile paketler App Store Connect'e.
3. İmzalı IPA → TestFlight.

## Bilinen

- `claude/v64`'te de aynı olan 4 Android hatası: `V50TraceTutorialTest.art`, `V40SecurityTest.backupRules…` (CI'da google-services.json yok),
  `V59ExampleTest.iosBundleIsUpToDate`, `ContentCodecTest.roundTripIsBitExact…`; ayrıca `V33BackendTest` yerel sunucu ister.
- Yeni dillerde İngilizce kalanlar: element ve molekül adları, çizgi roman karakter ve şablon adları, kullanım şartları ve KVKK metni.
- Az kaynaklı dillerin (ör. Dombe) çevirisi ana dili konuşan biri tarafından denetlenmedi.
