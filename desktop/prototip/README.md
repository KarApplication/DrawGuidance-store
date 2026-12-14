# DrawGuidance Masaüstü — arayüz prototipi

Qt 6.12 LTS Widgets (C++20) ile mobil uygulamanın **yatay** tasarımının masaüstüne uyarlaması.
Yalnız arayüz ve akış vardır: veritabanı, ağ, eşitleme, yayın, yapay zekâ ya da kaydetme **çalışmaz**.
Tuvale fareyle (ya da kalemle) çizilebilir; çizgiler yalnız bellekte durur.

## Çalıştırma (Windows 10/11 x64)

`DrawGuidance-Prototip\DrawGuidance.exe` dosyasını çift tıklayın. Kurulum gerekmez; DLL'ler yanındadır.

- Esc: tuval ekranından geri
- Fare tekerleği: yakınlaştır · Shift + sürükle ya da orta tuş: kaydır
- `DrawGuidance.exe --shots <klasör>`: bütün ekranların görüntüsünü PNG olarak kaydedip kapanır

## Ekranlar ve düzen

- **Pencere iskeleti:** Windows çerçevesi yok; temaya uygun başlık çubuğu (sürükle, çift tıkla: ekranı kapla, kenarlardan boyutlandır, simge durumuna küçült / ekranı kapla / kapat).
- **Üst menü:** logo ve ad | sayfa sekmeleri (Ana sayfa, Tuvallerim, Kaydedilenler, 3B Çizim) | **yalnız o sayfaya ait seçenekler**:
  Ana sayfa: Yeni, Ayarlar, Mobil cihazlar, Hesap · Tuvallerim: Yeni, Görünüm, Sırala, Klasör, Seç, İçe aktar, Mobil cihazlar · Kaydedilenler: Görünüm, Sırala, Klasör, Paylaş · 3B Çizim: Yeni 3B, Görünüm, Sırala, Model içe aktar.
- **Ana sayfa:** Basit / Gelişmiş çizim kareleri tıklanınca genişler; seçenekler kendi karelerinde tek cümlelik açıklamalarıyla.
- **Tuvallerim:** türlere göre sayı veren kutucuklar sekmedir (Tümü, Vektörel Çizim, Çizgi roman, Çizim, Çalışma / Not, Çocuk). **Kaydedilenler:** Tümü, Resimler, Belgeler, Videolar. Üç sayfada da dört listeleme görünümü: büyük kareler, küçük kareler, liste, ayrıntılar (tablo); sıralama.
- **Yeni tuval:** her tür ayrı sekme ve yalnız o türün uygulamadaki seçenekleri (çizgi roman ve not şablonları, 30 not kâğıdı, 30 desen, sayfa sayısı ve kapak, boyama sayfası, 3B düzlem / görünüm / model).
- **Ayarlar:** sekmeli pencere (Genel, Çizim, Kalem ve fare, Kaydetme, Bağlantı, Hesap, Gelişmiş); giriş seçenekleri yok.
- **Tuval ekranı (bütün türler ve 3B):** başlık çubuğunda yalnız o türe ve **seçili moda** ait menüler (Yeni, Kaydet, Düzen, mod menüsü: Fırça / Seçim / Ekle / Dönüştür / Düzlem / Işık, Tuval veya Sahne, Sayfa, Görünüm, Yapay zekâ, Yayınla, 3B'de Video al, çizimle ilgili Ayarlar).
- **Çalışma alanı:** üstte modun araçları; **solda mod seçici**, **sağda Elemanlar / Katmanlar / Özellikler** rayı ve paneli; altta sayfa şeridi ve seçim paneli. Varsayılan yerleşimde paneller birbirine binmez; sürüklenirken de başka panelin üstüne bırakılamaz. Çift tıklama yerine döndürür.
- **Araçlar:** pencere açanlar yer tutucu pencere, seçim paneli açanlar altta yer tutucu panel gösterir. Premium özelliklerin hepsi açık.

## Diller

Mobil uygulamanın dokuz dili: Türkçe, English, العربية, हिन्दी, 日本語, Қазақша, 한국어, Русский, 中文. İlk açılışta Windows dili
seçilir; Ayarlar › Genel › Dil ya da Ayarlar ▾ › Dil ile değişir, arayüz yeni dille yeniden kurulur. Arapçada düzen sağdan soladır.
Sözlükler `resources/i18n/<dil>.json`: mobilin `strings.xml` çevirileri + masaüstüne özgü metinler (İngilizce elle;
öteki diller İngilizceden NLLB-200 ile makine çevirisi, gözden geçirilmeli). `DrawGuidance.exe --lang en` ile dil zorlanır.

## Derleme

Linux'tan Windows'a çapraz derleme (GitHub Actions: `.github/workflows/masaustu-prototip.yml`):

```bash
tools/qt-indir.sh ~/qt                       # Qt 6.12.1 MinGW + Linux araçları
cmake -S . -B bwin -G Ninja -DCMAKE_BUILD_TYPE=Release \
  -DCMAKE_TOOLCHAIN_FILE=cmake/mingw-w64.cmake \
  -DCMAKE_PREFIX_PATH=$HOME/qt/winqt -DQT_HOST_PATH=$HOME/qt/host/6.12.1/gcc_64
cmake --build bwin
tools/paketle.sh bwin/DrawGuidance.exe ~/qt/winqt DrawGuidance-Prototip
```

Windows'ta doğrudan: Qt 6.12 MinGW 64-bit kurulu Qt Creator ile `CMakeLists.txt` açılıp derlenebilir.

İş akışı derledikten sonra exe'yi `windows-latest` üzerinde açar, ekran görüntülerini alır ve iki çıktı
bırakır: `DrawGuidance-Prototip-Windows` (çalıştırılabilir klasör) ve `windows-ekran-goruntuleri`.

## Kaynak düzeni

- `src/Theme.*`: v40 sade nöromorfik renkler ve şekiller (mobil NeuTheme)
- `src/NeuWidgets.*`, `src/Widgets2.*`: NeuSurface, NeuButton, NeuIconButton, RailItem, kartlar, ızgara
- `src/HomePage.cpp`, `src/ListPages.cpp`: bölüm sayfaları
- `src/Chrome.*`: pencere iskeleti, üst menü düğmeleri, temalı menü ve pencereler, taşınabilir panel
- `src/Dialogs.*`: Ayarlar, Yeni tuval, Tuval aç, yer tutucu pencere
- `src/EditorPage.cpp`: tuval ekranı (2B ve 3B), araç çubuğu, paneller
- `src/View3D.cpp`: 3B görünüm
- `src/I18n.*`: dil seçimi ve çeviri (uygulama geneli olay süzgeci)
- `src/DemoArt.*`: örnek tuval çizimleri (QPainter)
- `resources/icons`: Material Symbols Rounded (Apache 2.0)

Mobil başvuru görüntüleri: `android/app/src/test/.../DesktopRefShotsTest.kt`
(`DG_SHOTS=<klasör> ./gradlew :app:testDebugUnitTest --tests '*DesktopRef*' -ProboRepo=<maven aynası>`).
