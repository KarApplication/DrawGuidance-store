# v64 planı: vektörel ve sanatsal çizimin ayrılması, efektler, fen şekilleri, tablo

Tarih: 15 Aralık 2026. Taban: `KarApplication/DrawGuidance-store` `ios/v63` (`dc83de4`, 1.16.4 / 63). Dal: `claude/v64`.
İstek: Ahmet'in 15 Aralık 2026 mesajı (madde 1–14). Her madde Android ve iOS'ta birlikte, 9 dilde, testleriyle yapılır.

## Kararlar (Ahmet, 15 Aralık 2026)

- **Teslim:** kontrol noktalarıyla. Her kontrol noktası sonunda o ana kadar değişen
  dosyalar bilgisayar bağlıysa proje klasöründe değiştirilir (eskiler `_eski_v64\<KN>\` altına), bağlı değilse zip verilir;
  devir notu ve plan durumu GitHub'a gönderilir. İmzalı test APK'sı ve Device Farm IPA yalnız K14 sonunda verilir (Ahmet,
  15 Aralık 2026).
- **Gelişmiş çizim tamamen vektörel:** raster fırçalar, sıvılaştır, raster katmanlar ve resim katmanı (piksel) düzenleme
  sanatsal çizime taşınır. Eski gelişmiş tuvaller açılır; raster katmanlar resim olarak kalır, piksel düzenlemek için sanatsal
  çizime gidilir.
- **Efekt penceresinde raster efekt + vektör şekil:** canlı efekt. Şekil vektör kalır, efekt sonradan değiştirilir ya da
  kaldırılır; çizimde raster olarak işlenir.
- **Foto düzenleme modu kalkar:** araçları (kırp/döndür, ışık, renk, arka plan silme, rötuş fırçaları) sanatsal çizime ve
  efekt penceresine taşınır; eski foto tuvalleri sanatsal tuval olarak açılır. Diğer modlardan düzenlenecek şekil ya da resim
  için sanatsal ya da vektörel çizime gidilir.
- **Vektör efektleri (madde 1):** CorelDRAW'daki vektör efektleri.
- **Yeni tuval (madde 5):** hazır boyutlar + özel boyut (genişlik × yükseklik) + dikey/yatay + birim (px, mm, inç). Diğer
  seçenekler kalkar.
- **Şekil kütüphaneleri (madde 6.1):** sanatsal çizimde yalnız çizim kılavuzları (anatomi oranları, poz iskeleti, perspektif
  ızgaraları, yüz kılavuzu) ile doğa ve nesne siluetleri; vektörel çizimde yalnız tasarım öğeleri (ok, şerit/afiş, çerçeve,
  rozet, ikon, süsleme, konuşma balonu, arayüz öğeleri), logo tabanları, tipografi ve desenler.
- Ders şekilleri (`sci.*`, parametreli) asla gelişmiş çizime yönlendirilmez (önceki kural; madde 10 ile çelişmez: ders
  şekilleri not sayfasında düzenlenir).

## Kontrol noktaları

| KN | İçerik (madde) | Durum |
|---|---|---|
| K1 | Mod yapısı: foto düzenleme modu kalkar, araçları sanatsal çizime (10); gelişmiş çizimden animasyon kalkar, sanatsal çizimdeki animasyon paneli taşınır/kapatılır (10.1); gelişmiş çizim yalnız vektör, raster araçlar sanatsal çizime (6); yeni tuval hazır boyutları (5); bekleyen iOS 3B varsayılan ad yaması; sürüm 1.17.0 (64) | Tamam |
| K2 | Vektör düzenleme araçları: genişlik, bük (warp), girdap (twirl), büz (pucker), şişir (bloat), tarak (scallop), kristalleştir, buruştur (2); elips, daire, eğrilik dairesi, kement, kapsayan kement, çokgen kement, sihirli değnek kontrolü ve Düzenle menüsüne toplu ekleme (3); vektör kalem (pencil), yumuşat (smooth), yol silgisi, birleştir (join) (4) | Tamam |
| K3 | CorelDRAW vektör efektleri (1): karışım (blend), kontur, bozma (it-çek, fermuar, burgu), gölge, iç gölge, blok gölge, zarf, ekstrüzyon, eğim (bevel), mercek, saydamlık, perspektif, PowerClip; özelliklerde dönüştür/dolgu/kontur (5.1); katman hiyerarşisi (5.2); hizalama (5.3) | Tamam |
| K4 | Şekil kütüphanelerinin moda göre yenilenmesi (6.1); sanatsal çizime çizgi, elips, dikdörtgen, çokgen, çoklu çizgi, Bezier, serbest yol, dinamik fırça araçları (7); sanatsal çizimde gelişmiş çizimdeki gibi üst menü düzeni (dikeyde üst menü, yatayda solda menüler, sağda elemanlar/özellikler/katmanlar) (8) | Tamam |
| K4b | Vektörel çizimde Düzenle › Vektör araçları tek düğmesinin dağıtılması (ek istek, 2026-12-16): **Şekillendir** Düzenle alt menüsünde ayrı düğme (genişlik, bük, girdap, büz, şişir, tarak, kristalleştir, buruştur, yumuşat, yol silgisi; boyut ve güç ayarı); **Çiz** grubu Çiz alt menüsüne (vektör kalem, elips, daire, eğrilik çemberi); **Seç** grubu Seç alt menüsüne (kement, çokgen kement, kapsayan kement, sihirli değnek); **Yol** Düzenle alt menüsünde ayrı düğme (birleştir). Her düğmenin seçenekleri yine alt panelde açılır; eski tek "Vektör araçları" düğmesi kalkar. Yalnız vektörel çizim; Android ve iOS birlikte | Bekliyor |
| K4c | Sanatsal çizim Krita gibi (ek istek, 2026-12-16): sanatsal çizim için gerekli hem raster hem vektör araçlar, Krita'daki gibi çalışır. Önce Krita araç kutusuyla eşdeğer tablosu (Krita kılavuzu docs.krita.org ve yazılı eğitimler; video izlenemiyor, yerine kılavuz ve eğitim metinleri). Katman modeli: raster (boya) katmanı + vektör katmanı. Çizim araçları (çizgi, dikdörtgen, elips, çokgen, çoklu çizgi, Bezier, serbest yol, dinamik fırça, çoklu fırça, kaligrafi) raster katmanda seçili fırçayla piksel olarak işlenir, vektör katmanda düzenlenebilir vektör şekil olur. Şekil seç/şekil düzenle yalnız vektör katmanda. Eksikse eklenecekler: kırp, taşı, dönüştür, doldur, kapatıp doldur, gradyan, renk alma, renklendirme maskesi, akıllı yama, çizim yardımcıları, referans görseller, ölçü; seçimler: dikdörtgen, elips, serbest, çokgen, bitişik (sihirli değnek), yol, benzer renk, manyetik. Her araç Krita'daki işlevle denetlenir. K4'teki çoklu çizgi, Bezier, serbest yol ve dinamik fırça bu modele uyarlanır | Bekliyor |
| K4d | Özellikler penceresi (ek istek, 2026-12-16): çizim (fırça) ve şekil özellik penceresindeki tüm seçenekler dikey ve yatay telefon ekranında görünür ve ayırt edilebilir olur (kesilen, üst üste binen, çok küçük ya da birbirine benzeyen öğe kalmaz; bölüm başlıkları, yeterli dokunma alanı, kaydırma); en küçük telefon boyutlarında iki yönde ekran testleri. Konum ve boyut (X, Y, genişlik, yükseklik) giriş kutularının yanına kaydırma tutamacı: sağa kaydırınca artırır, sola kaydırınca azaltır, adım kaydırma hızına göre büyür (yavaşta ince, hızlıda kaba ayar); tek geri alma adımı, oranı koru ile uyumlu. Android ve iOS birlikte | Bekliyor |
| K5 | Efekt seçme penceresi, 12 kategori (9): 1 renk ve ton, 2 bulanıklaştırma, 3 keskinleştirme, 4 gürültü ve doku | Bekliyor |
| K6 | Efekt penceresi devamı (9): 5 sanatsal, 6 kenar ve kontur, 7 deformasyon, 8 ışık ve gölge | Bekliyor |
| K7 | Efekt penceresi sonu (9): 9 kabartma ve yüzey, 10 piksel ve palet, 11 morfolojik, 12 özel görüntü işleme | Bekliyor |
| K8 | Not alma tablosu: 9×9 pasif ızgaradan seçilerek satır/sütun belirleme; eklendikten sonra alttaki Seç panelinden satır/sütun ve diğer ayarlar (12) | Bekliyor |
| K9–K13 | Fen şekilleri planı (11, `fen-sekilleri-genisletme-plani.md`): ortak hata sistemi + parametre adları + kimya Madde 1–2; F1 canlandırma + F2; kimya 3, 5, 7; fizik F3–F5 + F7 GIF/MP4; kimya 4, 6, 8; fizik F8–F9; biyoloji B1–B8 | Bekliyor |
| K14 | Kütüphane soyutlamaları, kod, hız ve bellek optimizasyonu; iOS menü/panel/pencere düzeninin Android ile birebir aynılığının denetimi (13) | Bekliyor |

Her kontrol noktası: Android Robolectric testleri, iOS derleme ve XCTest (CI'da), PC'ye ya da zip olarak değişen dosyalar,
`belgeler/v64-devir-notu.md` ve bu tablonun güncellenmesi. İmzalı APK ve Device Farm IPA yalnız K14 sonunda.

## Notlar

- Bulutta Swift derleyicisi yok; iOS derlemesi GitHub Actions (`ios-shots.yml` iş akışı, `ios/v63` dalında iOS derlemesini
  taşır) ile yapılır.
- Eski kayıtlar bozulmaz: tuval türü kimlikleri (`ART`, `SIMPLE_ART`…) değişmez; foto tuvalleri açılışta sanatsal tuval olarak
  yorumlanır.

## Mevcut eşdeğerler (15 Aralık 2026 taraması)

Yeni araçlar yazılmadan önce uygulamada var olanlar. "Var" olanlar yeniden yazılmaz; düzenle menüsüne taşınır ya da
genişletilir.

| İstek | Uygulamadaki karşılığı | Karar |
|---|---|---|
| Twirl / Pucker / Bloat | `V56Arrange.Effect` TWIRL, PUCKER, BLOAT (nesne menüsü, miktar kaydırıcısı) | Var. Düzenle menüsüne fırça gibi sürüklenen araç olarak da eklenecek |
| Warp | `TransformKind.WARP` (dönüştür paneli, ağ) | Var (dönüştürme). Fırça biçimi Warp aracı yeni |
| Width tool | `StrokeAlign`, sabit kalınlık; noktaya göre değişken kalınlık yok | Yeni (kontur genişlik profili) |
| Scallop / Crystallize / Wrinkle | `EffectKind` ROUGHEN, ZIGZAG, WAVE yakın ama aynı değil | Yeni (ROUGHEN altyapısı kullanılır) |
| Ellipse / Circle | Şekil ekle: Daire, Elips; `fix_circle`, `fix_ellipse` | Var. Düzenle menüsüne doğrudan araç olarak alınacak |
| Curvature circle | Yok (yalnız elle yay çizimi) | Yeni (3 noktadan çember) |
| Lasso / Polygonal / Enclosing lasso | Dikdörtgen ve serbest seçim (v43/v56), kement dolgu | Kement var; çokgen kement ve "tamamen içine alanı seç" yeni |
| Magic wand | `v56_magic_wand` (renk, kontur, görünüm, tolerans) | Var. Düzenle menüsüne de konacak |
| Pencil (vektör) | Kalem aracı (yol), `ink_smooth` | Var (bezier kalem). Serbest vektör kalem yeni |
| Smooth tool | Seçili çizimi yumuşat (`ink_smooth`), düğüm yumuşat | Var (tüm çizgi). Fırçayla bölgesel yumuşatma yeni |
| Path eraser | `PathOp.ERASER`, nesne silgisi | Kısmen. Yolu kesen vektör silgi yeni |
| Join | Yolu kapat, iki noktayı bağla (Şekli düzenle → bağla), Birleştir (pathfinder) | Kısmen. İki açık yolun uçlarını birleştir yeni |
| Hizalama (5.3) | `v56_align_*` hizala ve dağıt (kâğıt, seçim, ana nesne) | Var. Yazı ve çizimde de çalıştığı doğrulanacak |
| Katman hiyerarşisi (5.2) | 2B'de yok; yalnız 3B çizimde "Gruba al"; elemanlarda grup var | Yeni (katman grubu, iç içe) |
| Transform / Fill / Stroke (5.1) | Sayısal dönüştür paneli, kontur hizası, köşe biçimi, gradyan, serbest gradyan | Var. Özellikler panelinde tek yerde toplanacak |
| Sanatsal: Line, Ellipse, Rectangle, Polygon | Şekil ekle ve çizim düzeltme (`fix_*`) | Var. Sanatsal menüye araç olarak alınacak |
| Polyline / Bezier / Freehand path | Kalem aracı (bezier yol), `fix_polyline` | Kısmen. Ayrı Polyline ve Serbest yol araçları yeni |
| Dynamic brush | Yok (basınç ve eğim var, hıza bağlı dinamik yok) | Yeni |
| Efekt penceresi (9) | ImageLook 16, FilterKind 5, ComicFilter 4, ayarlar (parlaklık, kontrast, eğriler, renk dengesi, HSL, vinyet, gren, keskinlik, bulanıklık), sıvılaştır | Yaklaşık 35 efekt var; kalan ~200 yeni. Var olanlar yeni pencereye taşınacak |
| Tablo (12) | `v52_table_*` satır/sütun sayısı, başlık, çizgi, görünüm | Var. 9×9 seçici ve seç panelinden satır/sütun yeni |
