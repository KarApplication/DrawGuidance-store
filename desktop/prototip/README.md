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
- **Üst menü (altı yazılı simgeler):** Ana sayfa, Tuvallerim, Kaydedilenler, 3B Çizim | Yeni ▾, Ayarlar ▾ | Mobil cihazlar ▾ (yerel ağ eşitleme ve yayın), Hesap ▾ (yerel profil, Premium, gizlilik; giriş seçenekleri yok).
- **Ana sayfa:** kaldığın yerden devam; Basit / Gelişmiş çizim kareleri tıklanınca genişler, seçenekler kendi karelerinde tek cümlelik açıklamalarıyla görünür.
- **Ayarlar:** ayrı sayfa değil, sekmeli pencere (Genel, Çizim, Kalem ve fare, Kaydetme, Bağlantı, Hesap, Gelişmiş); Ayarlar ▾ menüsünden doğrudan ilgili sekme açılır.
- **Yeni tuval penceresi:** mobildeki seçenekler (tür, ad, şablon, boyut, arka plan rengi, kâğıt, sayfa sayısı, yapay zekâ). **Tuval aç** penceresi ve Son açılanlar.
- **Tuval ekranı (bütün türler ve 3B):** başlık çubuğu araç çubuğuna dönüşür — Yeni, Kaydet, Düzen, Tuval/Sahne, Sayfa, Görünüm, Yapay zekâ, Yayınla, (3B: Video al), Ayarlar, Mobil, Hesap. Mobildeki "Diğer" seçenekleri bu menülere dağıtıldı.
- **Çalışma alanı:** üstte seçili modun araçları; solda Elemanlar / Katmanlar / Özellikler (3B: Nesneler) rayı ve paneli; sağda mod seçici (Seç, Çiz, Ekle, Düzenle; 3B: Çiz, Düzlem, Seç, Ekle, Görünüm); altta sayfa şeridi. **Bütün paneller tutamağından (⋮⋮) sürüklenerek taşınır**; çift tıklayınca yerine döner, Görünüm ▾ › Panelleri yerine koy hepsini sıfırlar.
- **Araçlar:** pencere açanlar (↗ işareti) yer tutucu pencere, seçim paneli açanlar (˄ işareti) altta yer tutucu panel gösterir.
- **Premium:** bütün özellikler kullanılabilir. Reklam yok.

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
- `src/DemoArt.*`: örnek tuval çizimleri (QPainter)
- `resources/icons`: Material Symbols Rounded (Apache 2.0)

Mobil başvuru görüntüleri: `android/app/src/test/.../DesktopRefShotsTest.kt`
(`DG_SHOTS=<klasör> ./gradlew :app:testDebugUnitTest --tests '*DesktopRef*' -ProboRepo=<maven aynası>`).
