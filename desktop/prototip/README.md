# DrawGuidance Masaüstü — arayüz prototipi

Qt 6.12 LTS Widgets (C++20) ile mobil uygulamanın **yatay** tasarımının masaüstüne uyarlaması.
Yalnız arayüz ve akış vardır: veritabanı, ağ, eşitleme, yayın, yapay zekâ ya da kaydetme **çalışmaz**.
Tuvale fareyle (ya da kalemle) çizilebilir; çizgiler yalnız bellekte durur.

## Çalıştırma (Windows 10/11 x64)

`DrawGuidance-Prototip\DrawGuidance.exe` dosyasını çift tıklayın. Kurulum gerekmez; DLL'ler yanındadır.

- Esc: tuval ekranından geri
- Fare tekerleği: yakınlaştır · Shift + sürükle ya da orta tuş: kaydır
- `DrawGuidance.exe --shots <klasör>`: bütün ekranların görüntüsünü PNG olarak kaydedip kapanır

## Ekranlar

| Ekran | Mobildeki karşılığı |
|---|---|
| Sol menü (Ana sayfa, Tuvallerim, Kaydedilenler, 3B Çizim, Ayarlar) | MainNavRail (geniş ekran) |
| Ana sayfa: selamlama, kaldığın yerden devam, Yeni oluştur (Basit / Gelişmiş ve alt türler), Bırakıp kapattıkların, En çok vakit geçirdiklerin, Premium (Yakında) | HomeScreen |
| Tuvallerim: arama, sayılar, Bugün / Bu hafta / Daha eski | CanvasListScreen |
| Kaydedilenler: Varsayılan klasör / Diğer konumlar | ImagesScreen |
| 3B Çizimlerim | Model3DListScreen |
| Ayarlar: hesap, Genel / Çizim / Kaydetme / Bağlantı / Gelişmiş | SettingsScreen |
| Tuval düzenleyici: Vektörel Çizim, Çizgi roman (Seç / Çiz / Ekle / Düzenle), Çizim, Çalışma / Not, Çocuk | CanvasEditScreen (yatay) |
| Paneller: Elemanlar, Katmanlar, Özellikler | panel_rail |
| 3B çizim ekranı | Sketch3DScreen |

Premium özellikler (çizgi roman şablonları, karakterler, mekân arka planları, efektler, gelişmiş efektler,
arka plan silme) "Pro" rozetiyle görünür ve tıklanınca "masaüstü aboneliği yakında" uyarısı çıkar.
Masaüstünde reklam yoktur; alıştırmalar ve çizim görevi seviyelerinin hepsi açıktır.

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
- `src/EditorPage.cpp`: tuval düzenleyici ve paneller
- `src/Sketch3DPage.cpp`: 3B çizim ekranı
- `src/DemoArt.*`: örnek tuval çizimleri (QPainter)
- `resources/icons`: Material Symbols Rounded (Apache 2.0)

Mobil başvuru görüntüleri: `android/app/src/test/.../DesktopRefShotsTest.kt`
(`DG_SHOTS=<klasör> ./gradlew :app:testDebugUnitTest --tests '*DesktopRef*' -ProboRepo=<maven aynası>`).
