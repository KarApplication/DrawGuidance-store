# v66 devir notu: 192 dil ve kaydetme düzeltmeleri (1.18.0 / 67)

Dal `claude/v66-dil`, taban `claude/v64` (4e13806). Android ve iOS birlikte. Sunucu 56.0.0 (kodu PC'de `backend\`).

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
- `LanguagePacks` (durum ve seçim), `LanguagePackStore` (yerleşim, denetim), `ServerLanguagePacks` (sunucu: `https://drawapi.ahmetkar.com/api/v1/lang/<dil>-<özet>.dglang`),
  `AppleLanguagePacks` (Background Assets), `LanguagePickerView`, `LanguageHost` (dil değişince ekranlar yeniden kurulur; ilk açılış penceresi).
- Seçim `AppleLanguages`'a yazılır; iOS Ayarlar'ındaki uygulama diliyle aynı kaynaktır.
- Apple'ın barındırdığı paketler (`apple-packs.yml`, `LangPackDownloader`) yalnız iş akışında `apple_packs=true` ile derlenir. Gerekenler:
  `group.com.karapp.drawguidance` grubu ve `com.karapp.drawguidance.langpacks` kimliği (geliştirici sitesinden, API'de yok).
  iOS 27 `language` alanına bakar; iOS 26'da eklenti seçer. Apple sınırı uygulama başına 200 paket.
- Düzeltilen eski hata: ana ekrandaki ad ve izin metinleri bütün dillerde Türkçeydi.

## Sunucu (56.0.0)

- `GET /api/v1/lang/<paket>` (`LanguagePackController`, jetonsuz): `gs://dgpackets/lang/` içindeki dosyanın süreli imzalı adresine 302.
  iOS 27'den eskiler buradan indirir; yenilerde Apple'ın paketi alınamazsa yine burası. Web sitesi kullanılmaz.
- Yükleme: PC'de `Dil-Paketleri-Yukle.bat -Upload` (`cli dil-paketi`; veritabanı gerekmez, aynısını atlar, silmez).
  Paketler `tools\dil-paketleri\`. Dağıtım adımları `backend\docs\v66-sunucu-guncelleme.md`.

## Kaydetme (K8)

- **Ana sayfa:** grup adı "Basit çizimler" (`home_new_simple`, `drawing_group_simple`); içindeki mod "Sanatsal Çizim" kaldı.
- **Canlandırma videosu (Android):** Kaydet penceresinin Canlandırma, Zaman atlamalı ve SVG/PSD/DXF sekmeleri kaydırılamıyordu, Kaydet düğmesi
  telefonda ekranın dışındaydı (`saveBody`). Video süresi de yanlıştı: yüzeyle beslenen kodlayıcı karenin çizildiği anı yazıyordu.
- **Video yazıcısı (`OrbitMp4`):** kareler YUV arabelleğiyle kendi zamanlarıyla verilir; boyut kodlayıcının hizasına ve en küçüğüne tamamlanır;
  bir kodlayıcı açılamazsa sıradaki, en son giriş yüzeyi denenir; 15 sn ilerlemeyen kodlayıcı bırakılır. iOS'ta en küçük kenar 144.
- **Kaydedilenler:** canlandırma, zaman atlamalı kayıt, animasyon, 3B model (GLB/OBJ/USDZ) ve iOS'ta 3B şeklin resmi artık listeye girer.
  SVG/PSD belge sayılır (boş resim kartı görünüyordu).
- **Kayıt yeri:** bütün sekmelerde seçilir (`SaveLocationSection`, iOS `SaveLocationRow`); seçilen klasör sonraki kayıtta seçili gelir
  (`rememberSaveTarget`, `SavedFolder.current`). Ayarlar'daki klasör belge ve videolarda da geçerli. Yazılamazsa varsayılan yere düşer.
- **iOS:** seçilen klasördeki dosyalar Kaydedilenler'den açılamıyordu (güvenlik kapsamlı izin); Belgeler klasörü Dosyalar uygulamasında görünür
  (`UIFileSharingEnabled`); yedi sekme yana kayan düğme oldu.
- **Android 9 ve altı:** kaydedilen belgeyi paylaşmak ya da açmak çöküyordu (`file_paths.xml`).
- Testler: `V66SavingTest`, `V66SaveSheetUiTest`, `V66SavingTests` (iOS); cihazda `V66VideoDeviceTest`, `V66SaveDeviceTest` (`src/androidTest`,
  Android 8, 11 ve 14 öykünücüsünde geçti). "Konum seç" ile klasör seçme cihazda denenmedi (sistem penceresi).

## Yayın sırası

1. Paketler kovaya: `Dil-Paketleri-Yukle.bat -Upload`.
2. Sunucu 56.0.0 dağıtılır (yapılmadan iOS sürümü çıkarsa iOS 27 altında öteki diller inmez, uygulama İngilizce açılır).
3. `ios.yml`: `signed=true, apple_packs=true, upload=true` (Apple paketleri ve TestFlight).

## Bilinen

- `claude/v64`'te de aynı olan 4 Android hatası: `V50TraceTutorialTest.art`, `V40SecurityTest.backupRules…` (CI'da google-services.json yok),
  `V59ExampleTest.iosBundleIsUpToDate`, `ContentCodecTest.roundTripIsBitExact…`; ayrıca `V33BackendTest` yerel sunucu ister.
- Yeni dillerde İngilizce kalanlar: element ve molekül adları, çizgi roman karakter ve şablon adları, kullanım şartları ve KVKK metni.
- Az kaynaklı dillerin (ör. Dombe) çevirisi ana dili konuşan biri tarafından denetlenmedi.
