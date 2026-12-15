# v64 planı: vektörel ve sanatsal çizimin ayrılması, efektler, fen şekilleri, tablo

Tarih: 15 Aralık 2026. Taban: `KarApplication/DrawGuidance-store` `ios/v63` (`dc83de4`, 1.16.4 / 63). Dal: `claude/v64`.
İstek: Ahmet'in 15 Aralık 2026 mesajı (madde 1–14). Her madde Android ve iOS'ta birlikte, 9 dilde, testleriyle yapılır.

## Kararlar (Ahmet, 15 Aralık 2026)

- **Teslim:** kontrol noktalarıyla. Her kontrol noktası sonunda: imzalı test APK'sı + Device Farm IPA; o ana kadar değişen
  dosyalar bilgisayar bağlıysa proje klasöründe değiştirilir (eskiler `_eski_v64\<KN>\` altına), bağlı değilse zip verilir;
  devir notu ve plan durumu GitHub'a gönderilir.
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
| K1 | Mod yapısı: foto düzenleme modu kalkar, araçları sanatsal çizime (10); gelişmiş çizimden animasyon kalkar, sanatsal çizimdeki animasyon paneli taşınır/kapatılır (10.1); gelişmiş çizim yalnız vektör, raster araçlar sanatsal çizime (6); yeni tuval hazır boyutları (5); bekleyen iOS 3B varsayılan ad yaması; sürüm 1.17.0 (64) | Başladı |
| K2 | Vektör düzenleme araçları: genişlik, bük (warp), girdap (twirl), büz (pucker), şişir (bloat), tarak (scallop), kristalleştir, buruştur (2); elips, daire, eğrilik dairesi, kement, kapsayan kement, çokgen kement, sihirli değnek kontrolü ve Düzenle menüsüne toplu ekleme (3); vektör kalem (pencil), yumuşat (smooth), yol silgisi, birleştir (join) (4) | Bekliyor |
| K3 | CorelDRAW vektör efektleri (1): karışım (blend), kontur, bozma (it-çek, fermuar, burgu), gölge, iç gölge, blok gölge, zarf, ekstrüzyon, eğim (bevel), mercek, saydamlık, perspektif, PowerClip; özelliklerde dönüştür/dolgu/kontur (5.1); katman hiyerarşisi (5.2); hizalama (5.3) | Bekliyor |
| K4 | Şekil kütüphanelerinin moda göre yenilenmesi (6.1); sanatsal çizime çizgi, elips, dikdörtgen, çokgen, çoklu çizgi, Bezier, serbest yol, dinamik fırça araçları (7); sanatsal çizimde gelişmiş çizimdeki gibi üst menü düzeni (dikeyde üst menü, yatayda solda menüler, sağda elemanlar/özellikler/katmanlar) (8) | Bekliyor |
| K5 | Efekt seçme penceresi, 12 kategori (9): 1 renk ve ton, 2 bulanıklaştırma, 3 keskinleştirme, 4 gürültü ve doku | Bekliyor |
| K6 | Efekt penceresi devamı (9): 5 sanatsal, 6 kenar ve kontur, 7 deformasyon, 8 ışık ve gölge | Bekliyor |
| K7 | Efekt penceresi sonu (9): 9 kabartma ve yüzey, 10 piksel ve palet, 11 morfolojik, 12 özel görüntü işleme | Bekliyor |
| K8 | Not alma tablosu: 9×9 pasif ızgaradan seçilerek satır/sütun belirleme; eklendikten sonra alttaki Seç panelinden satır/sütun ve diğer ayarlar (12) | Bekliyor |
| K9–K13 | Fen şekilleri planı (11, `fen-sekilleri-genisletme-plani.md`): ortak hata sistemi + parametre adları + kimya Madde 1–2; F1 canlandırma + F2; kimya 3, 5, 7; fizik F3–F5 + F7 GIF/MP4; kimya 4, 6, 8; fizik F8–F9; biyoloji B1–B8 | Bekliyor |
| K14 | Kütüphane soyutlamaları, kod, hız ve bellek optimizasyonu; iOS menü/panel/pencere düzeninin Android ile birebir aynılığının denetimi (13) | Bekliyor |

Her kontrol noktası: Android Robolectric testleri, iOS XCTest (CI'da), imzalı APK, Device Farm IPA, PC'ye ya da zip olarak
değişen dosyalar, `belgeler/v64-devir-notu.md` ve bu tablonun güncellenmesi.

## Notlar

- Bulutta Swift derleyicisi yok; iOS derlemesi GitHub Actions (`ios-shots.yml` iş akışı, `ios/v63` dalında iOS derlemesini
  taşır) ile yapılır.
- Eski kayıtlar bozulmaz: tuval türü kimlikleri (`ART`, `SIMPLE_ART`…) değişmez; foto tuvalleri açılışta sanatsal tuval olarak
  yorumlanır.
