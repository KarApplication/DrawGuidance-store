# v64 planı: vektörel ve sanatsal çizimin ayrılması, efektler, fen şekilleri, tablo

Tarih: 15 Aralık 2026. Taban: `KarApplication/DrawGuidance-store` `ios/v63` (`dc83de4`, 1.16.4 / 63). Dal: `claude/v64`.
İstek: Ahmet'in 15 Aralık 2026 mesajı (madde 1–14). Her madde Android ve iOS'ta birlikte, 9 dilde, testleriyle yapılır.

## Kararlar (Ahmet, 15 Aralık 2026)

- **Teslim:** kontrol noktalarıyla. Her kontrol noktası sonunda o ana kadar değişen
  **(24 Aralık 03:12: klasöre yalnız Ahmet söyleyince yazılır)** dosyalar bilgisayar bağlıysa proje klasöründe değiştirilir (eskiler `_eski_v64\<KN>\` altına), bağlı değilse zip verilir;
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
| K4b | Vektörel çizimde Düzenle › Vektör araçları tek düğmesinin dağıtılması (ek istek, 2026-12-16): **Şekillendir** Düzenle alt menüsünde ayrı düğme (genişlik, bük, girdap, büz, şişir, tarak, kristalleştir, buruştur, yumuşat, yol silgisi; boyut ve güç ayarı); **Çiz** grubu Çiz alt menüsüne (vektör kalem, elips, daire, eğrilik çemberi); **Seç** grubu Seç alt menüsüne (kement, çokgen kement, kapsayan kement, sihirli değnek); **Yol** Düzenle alt menüsünde ayrı düğme (birleştir). Her düğmenin seçenekleri yine alt panelde açılır; eski tek "Vektör araçları" düğmesi kalkar. Yalnız vektörel çizim; Android ve iOS birlikte | Tamam |
| K4c | Sanatsal çizim Krita gibi (ek istek, 2026-12-16): sanatsal çizim için gerekli hem raster hem vektör araçlar, Krita'daki gibi çalışır. Önce Krita araç kutusuyla eşdeğer tablosu (Krita kılavuzu docs.krita.org ve yazılı eğitimler; video izlenemiyor, yerine kılavuz ve eğitim metinleri). Katman modeli: raster (boya) katmanı + vektör katmanı. Çizim araçları (çizgi, dikdörtgen, elips, çokgen, çoklu çizgi, Bezier, serbest yol, dinamik fırça, çoklu fırça, kaligrafi) raster katmanda seçili fırçayla piksel olarak işlenir, vektör katmanda düzenlenebilir vektör şekil olur. Şekil seç/şekil düzenle yalnız vektör katmanda. Eksikse eklenecekler: kırp, taşı, dönüştür, doldur, kapatıp doldur, gradyan, renk alma, renklendirme maskesi, akıllı yama, çizim yardımcıları, referans görseller, ölçü; seçimler: dikdörtgen, elips, serbest, çokgen, bitişik (sihirli değnek), yol, benzer renk, manyetik. Her araç Krita'daki işlevle denetlenir. K4'teki çoklu çizgi, Bezier, serbest yol ve dinamik fırça bu modele uyarlanır | Tamam |
| K4d | Özellikler penceresi (ek istek, 2026-12-16): çizim (fırça) ve şekil özellik penceresindeki tüm seçenekler dikey ve yatay telefon ekranında görünür ve ayırt edilebilir olur (kesilen, üst üste binen, çok küçük ya da birbirine benzeyen öğe kalmaz; bölüm başlıkları, yeterli dokunma alanı, kaydırma); en küçük telefon boyutlarında iki yönde ekran testleri. Konum ve boyut (X, Y, genişlik, yükseklik) giriş kutularının yanına kaydırma tutamacı: sağa kaydırınca artırır, sola kaydırınca azaltır, adım kaydırma hızına göre büyür (yavaşta ince, hızlıda kaba ayar); tek geri alma adımı, oranı koru ile uyumlu. Android ve iOS birlikte | Tamam |
| K4e | Boya kutusu, gradyan ve renk seçimi (ek istek, 2026-12-21; sanatsal ve vektörel çizim, Android ve iOS birlikte): **(1)** Çiz'deki "Boya kutusu" ile Düzenle'deki "Alan boya" tek ad altında **Boya kutusu** olur. Seçilince önce pencerede renk seçici açılır (RGB veya HSV). Sonra boya kutusu simgesiyle dokunulan eleman önce seçilir, ardından seçilen renk ona uygulanır: şekil ise dolgusu, kapalı kalem çizimi ise iç alanı boyanır; hiçbir şey seçilemezse arka plan boyanır. Düzenle'de gradyan uygulama seçeneği yoksa eklenir: pencereden gradyan seçilir, dokunulan şekle veya kapalı çizime uygulanır, hiçbir şey yoksa arka plana. **(2)** Çiz menüsündeki renk seçeneğinden arka plan rengi kalkar; seçeneğin adı **Fırça rengi** olur. **(3)** Arka plan seçeneğiyle açılan pencerede renk, renk seçiciyle (RGB/HSV); gradyan ise özel **gradyan aracıyla** ayarlanır (renk durakları ekle/sil/taşı, açı, doğrusal/dairesel, önizleme). Aynı gradyan aracı Düzenle'deki gradyan uygulama penceresinde de kullanılır (tek ortak bileşen) | Tamam |
| K5 | Efekt seçme penceresi, 12 kategori (9): 1 renk ve ton, 2 bulanıklaştırma, 3 keskinleştirme, 4 gürültü ve doku. Efektler: aşağıdaki "Efekt listesi" (Ahmet, 17 Aralık) | Tamam (23 Aralık) |
| K6 | Efekt penceresi devamı (9): 5 sanatsal, 6 kenar ve kontur, 7 deformasyon, 8 ışık ve gölge (efekt listesi) | Tamam (23 Aralık) |
| K7 | Efekt penceresi sonu (9): 9 kabartma ve yüzey, 10 piksel ve palet, 11 morfolojik, 12 özel görüntü işleme (efekt listesi) | Tamam (23 Aralık) |
| K8 | Not alma tablosu: 9×9 pasif ızgaradan seçilerek satır/sütun belirleme; eklendikten sonra alttaki Seç panelinden satır/sütun ve diğer ayarlar (12) | Tamam (23 Aralık) |
| K9 | Fen planı (`fen-sekilleri-genisletme-plani.md`) kimya Madde 1–2: ortak hata kutusu (neden, yer, dokunup uygulanan öneri), parametrelerin tam adları ve "?" yardımı, 118 element, sınır 120 ağır atom, stereo işaretleri okunur, "Neler destekleniyor?" | Tamam (23 Aralık) |
| K10 | Fizik F1 canlandırma (eğik atış, sarkaç, yay, dalga, eğik düzlem, Ohm; diğer şekillerde değer tarama; oynat/duraklat, hız 0.25×–2×, zaman çubuğu, döngü, iz, "Bu kareyi sabitle") + F2 (gezegen seçimi, çözüm adımları) | Tamam (23 Aralık); F2'de birim seçimi ve etiket modu, makara/kaldıraçta zamana bağlı hareket kaldı |
| K11 | Kimya Madde 6 (denklem şekli: denkleştirme, katsayı denetimi, iyon/yük, hal ve koşul) ve Madde 7'nin ilk adımı (bilinen moleküller 89 → 139: 20 amino asit, nükleobazlar, şekerler, yağ asitleri, ilaçlar, çözücüler, iyonlar); 3B görünümde çakışma giderme | Tamam (23 Aralık); Madde 7'de 9 dilde adlar ve "Başka yapı" kaldı |
| K12 | Fizik F5'in ilk üçü (Snell kırılması ve tam yansıma, dairesel hareket (canlanır), vektör toplama), eğik düzlemde "μ ≥ tanθ: blok kaymaz" uyarısı; kimya Madde 5'in ilk adımı (tam periyodik tablo: vurgu, elektronegatiflik ısı haritası, elektron dizilimi; Bohr modelinde iyon ve izotop yazımı; orbital kutu diyagramı ve Lewis nokta simgesi); F2 düğmeleri değer satırına alındı (panel yükselmez) | Tamam (23 Aralık) |
| K13 | Kimya 3, 4, 5 kalanı (enerji diyagramı, 9 dilde element adları), 8; fizik F3, F4, F5 kalanı, F7 GIF/MP4, F8–F9; biyoloji B1–B8; F2 kalanı (birim, etiket modu) | Tamam (24 Aralık): K13a (Madde 7 kalanı: 9 dilde molekül adları, "Başka yapı" izomer seçimi) tamam (23 Aralık); K13b (Madde 3: Lewis, kama-kesikli, dolu küre, tel kafes; 5 bilgi katmanı) tamam (23 Aralık); K13c (Newman, Fischer, Haworth; R/S, E/Z, kama bağlar) tamam (23 Aralık); K13d (denklemde molekül çizimi, iyonik ve net iyonik görünüm) tamam (23 Aralık); K13e (fizik F4: yedi sabit şekil parametreli) tamam (23 Aralık); K13f (fizik F3, F5 kalanı, F8, F9: 84 konu şekli) tamam (24 Aralık); K13g (kimya Madde 8 ve alt kabuk enerji diyagramı: 27 konu şekli) tamam (24 Aralık); K13h (biyoloji B1–B8: 18 organ/hücre ve 42 konu şekli, hepsi gerçekçi çizimle) tamam (24 Aralık); K13i (formülden 3B model, 7 kristal örgüsü, 118 element adı 9 dilde) tamam (24 Aralık); K13j (F2 kalanı: birim seçimi, ok/ad/değer gizleme; F6: 25 sabit şekil parametreli ve canlanır, dönen molekül ve Bohr) tamam (24 Aralık); K13k (F7: hareketli not sayfasının GIF ve MP4 dışa aktarımı) tamam (24 Aralık) |
| K14 | Kütüphane soyutlamaları, kod, hız ve bellek optimizasyonu; iOS menü/panel/pencere düzeninin Android ile birebir aynılığının denetimi (13). Ek (Ahmet, 23 Aralık 19:23): açılış optimizasyonu, Android ve iOS'ta, bütün fen işlerinden sonra ve derlemelerden önce: (1) soğuk açılış ölçümü (Android Macrobenchmark + Perfetto, iOS Instruments/`os_signpost`); (2) Android Baseline Profile (açılış, tuval açma, kütüphane); (3) açılıştaki ikincil işlerin ilk kareden sonraya ya da WorkManager'a ertelenmesi (önbellek temizliği, geçici tuval silme, sürüm denetimi, paketler) ve `runBlocking` ağ beklemelerinin kaldırılması; (4) katalog, kütüphane kategorileri, çizgi roman paketleri ve iOS içerik/dil tablolarının yalnız gerektiğinde açılması; (5) R8 tam mod ve kullanılmayan kaynakların ayıklanması, yalnız hiçbir özelliği bozmuyorsa (Ahmet, 19:30: bir özelliğin çalışmasını engelleyecekse yapılmaz; serileştirme, yansıma, Koin, Room, Talsec, faturalandırma ve kayıt biçimleri imzalı sürümde tek tek denenir, sorun çıkan ayar geri alınır); ölçümle önce/sonra karşılaştırması | Kısmen (23 Aralık): etiket eşitliği, eski test; açılış optimizasyonu bekliyor |
| K15 | Ad ve varsayılanlar (ek istek, 2026-12-23): **(1)** "Basit çizim" adı her yerde **Sanatsal çizim** olur (ana sayfa, tuval türü, eğitim ve karşılama metinleri, ayarlar, 9 dil; `SIMPLE_ART` kimliği değişmez). **(5)** Yapay zekâ önerisi yeni tuvallerde ve ilk kurulumda **kapalı** gelir; kullanıcı açarsa tuval başına hatırlanır, eski tuvallerin ayarı değişmez | Tamam (23 Aralık) |
| K16 | Referans görseli kapatma (ek istek, 2026-12-23; madde 2): sanatsal çizimde referans katmanı/görseli gizlenebilir, kapatılabilir ve kaldırılabilir (katman panelinde ve referans seçiliyken Seç panelinde; tek geri alma adımı). Gizleme kayda yazılır | Tamam (23 Aralık) |
| K17 | Menülerde tek seçim (ek istek, 2026-12-23; madde 3): bütün menü ve alt panellerde aynı anda iki seçeneğin seçili görünmesi taranır; özellik için gerekli değilse biri seçilince öbürü kapanır (ör. çizim aracı + seçim aracı, boya kutusu + gradyan, iki dönüşüm aracı). Gerekli birlikte seçimler (ör. simetri + fırça, ızgara yaslama + araç) korunur ve listelenir. Android ve iOS, testli | Tamam (23 Aralık) |
| K18 | Üst menü düzeni (ek istek, 2026-12-23; madde 4): sanatsal ve vektörel çizimde en üst menünün düğmeleri dikeyde ve yatayda ilgi (aynı işe yarayanlar yan yana) ve kullanım sıklığına göre (en sık kullanılanlar başta, kaydırmadan görünür) yeniden sıralanır. Önce önerilen sıra tablosu Ahmet'e sunulur, onaydan sonra uygulanır; en küçük telefonda iki yönde ekran testleri | Tamam (23 Aralık) |
| K19 | Sanatsal çizimde vektör efektleri (23 Aralık karşılaştırması; Kararlar: "raster efekt + vektör şekil = canlı efekt"): **(a)** K3 vektör efektleri (karışım, kontur, zarf, perspektif, PowerClip, it-çek, fermuar, burgu, gölge, iç gölge, blok gölge, ekstrüzyon, eğim, mercek, saydamlık) sanatsal çizimin vektör katmanındaki şekillerde de; **(b)** efekt penceresindeki raster efektler vektör şekle canlı efekt olarak (şekil vektör kalır, efekt sonradan değiştirilir ya da kaldırılır); bugün şekil önce resme çevriliyor | Tamam (23 Aralık) |
| K20 | Not almada alt panel (ek istek, 2026-12-23): not alma tuvalinde alttaki panelin seçenekleri (Seç paneli, tablo araçları ve öbür mod çubukları) dikeyde ve yatayda alt alta dizilmez; tek satırda yan yana durur, sığmayınca yatay kaydırılır. Seçenek adları kesilmez, dokunma alanı korunur; en küçük telefonda iki yönde ekran testleri. Android ve iOS | Tamam (23 Aralık) |
| K23 | Not almada ders kapsamı: **Temel / Gelişmiş** (ek istek, 2026-12-23 21:38; **derlemelerden önce**, K13 fen şekilleri bitince yapılır). Not alma tuvali oluşturma formunda aç/kapa anahtarı: **Gelişmiş ders şekilleri ve formülleri**. Kapalı (varsayılan) = **Temel**: şekil kütüphanesinde ve formül listesinde yalnız lise düzeyinde gerekli ders şekilleri ve formülleri görünür. Açık = **Gelişmiş**: bütün ders şekilleri ve formülleri görünür. Ayrı bir tuval türü ya da mod değildir; `NOTES` tuvalinin kayda yazılan bir ayarıdır. Yapılacaklar: her `sci.*` şekli, molekül görünümü/bilgi katmanı ve formül şablonu için düzey etiketi (lise / ileri) ve lise listesinin müfredata göre çıkarılması; kütüphane, arama, öneri ve "Neler destekleniyor?" süzgeci; Temel'de tuvalde zaten bulunan ileri şekil gizlenmez, düzenlenebilir kalır. Kararlar (Ahmet, 23 Aralık 21:43): eski not tuvalleri **Gelişmiş** sayılır (kayıtta ayar yoksa Gelişmiş; yeni tuvalde açıkça Temel yazılır), ayar sonradan tuval ayarlarından da değiştirilebilir (tek geri alma adımı; Temel'e geçince tuvaldeki şekiller silinmez). Android + iOS, 9 dil, testler | Tamam (24 Aralık); düzey ayrımı (20 ileri şekil) MEB programına göre Claude'un değerlendirmesidir, `LessonLevel` listesinden değişir |
| K21 | Web sitesinde Dokümantasyon (ek istek, 2026-12-23): `web/`'e "Dokümantasyon" sayfası, sitenin desteklediği bütün dillerde. Doküman yapısı: dört kategori (Sanatsal çizim, Vektörel çizim, Çizgi roman, Not alma), her kategoride araç grubu başına alt sayfa (ör. Çiz, Seç, Düzenle, Ekle, Katmanlar, Efektler; gruptaki araçların özeti ve bağlantıları) ve her grubun altında, o gruptaki araçlar için ayrı alt sayfalar (Ahmet, 23 Aralık: araç başına üst düzey sayfa değil, önce grup sayfası, sonra grubun altında araç sayfaları). Kategori ana sayfasında örnek bir çalışmanın (sanatsal çizim, vektörel çizim, 4 sayfalık çizgi roman, ders notu) uygulamada adım adım nasıl yapıldığını gösteren çizim videosu. Araç sayfalarında her araç tek tek anlatılır; örnek videoda kullanıldıysa "şöyle kullanmıştık" diye o adımın ekran görüntüsüyle referans verilir. Örnekler internetteki profesyonel çalışmalara benzer (aynı tür, kompozisyon ve kalite düzeyi), hatasız ve gerçekten kullanılabilir olur (Ahmet, 23 Aralık); telifli bir eser birebir kopyalanmaz; videolar ve görüntüler uygulamanın kendi ekranlarından üretilir | Bekliyor (derlemeden sonra) |
| K22 | Rehberler (ek istek, 2026-12-23): backend'in ayrı sunucuya taşınma rehberi (yeni sunucu kurulumu, Docker, gizli anahtarlar, veritabanı ve GCS verisinin taşınması, DNS/HTTPS, kesintisiz geçiş ve geri dönüş) ve web sitesi için yayınlama (deploy) rehberi (Vercel, ortam değişkenleri, veritabanı göçü, alan adı). `belgeler/` altına | Bekliyor (derlemeden sonra) |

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
| Efekt penceresi (9) | ImageLook 16, FilterKind 5, ComicFilter 4, ayarlar (parlaklık, kontrast, eğriler, renk dengesi, HSL, vinyet, gren, keskinlik, bulanıklık), sıvılaştır | Ayrıntı: "Efekt listesi" bölümü (195 efekt: 35 var, 40 kısmen, 120 yeni). Var olanlar yeni pencereye taşınacak |
| Tablo (12) | `v52_table_*` satır/sütun sayısı, başlık, çizgi, görünüm | Var. 9×9 seçici ve seç panelinden satır/sütun yeni |

## Vektörel (K3) ve sanatsal (efekt listesi) efektlerin karşılaştırması (23 Aralık 2026)

| Vektörel çizim (K2/K3, şekil vektör kalır) | Sanatsal listedeki karşılığı (raster) | Durum |
|---|---|---|
| Gölge | Drop Shadow (8) | İkisinde de var |
| İç gölge | Inner Shadow (8) | İkisinde de var |
| Eğim | Bevel (6), Bevel and Emboss (9) | İkisinde de var |
| Burgu (canlı), girdap (K2) | Twirl, Swirl (7) | İkisinde de var |
| Büz, şişir (K2) | Pinch, Bulge, Spherize (7) | İkisinde de var |
| Kristalleştir (K2) | Crystallize (10) | Adı aynı, işi farklı (şekil kenarı / piksel hücre) |
| Perspektif | Perspective Transform (7) | İkisinde de var |
| Zarf, buruştur (K2) | Distort, Displacement Map, Wave, Ripple (7) | Kısmen |
| Kontur (iç içe kopyalar) | Outline (6) | Kısmen (raster yalnız dış çizgi) |
| Mercek: renklendir, aydınlat, ters çevir, büyüteç | Colorize/Tint (1), Screen/Soft Light (8), Invert (1), Fisheye/Spherize (7) | Kısmen (raster tek seferlik, mercek canlı) |
| Saydamlık (düz, gradyan maske) | Transparency, Alpha Mask (12) | Kısmen (raster gradyan maske yok) |
| Karışım (blend), blok gölge, ekstrüzyon, PowerClip, it-çek, fermuar | — | Yalnız vektörel |
| — | Renk/ton, bulanıklık, keskinlik, gürültü, sanatsal boya, kenar bulma, ışık/parıltı, yüzey, piksel/palet, morfolojik (~170) | Yalnız sanatsal |

Eksik: K3 vektör efektleri bugün yalnız vektörel çizimde (`VECTOR_TOOLS`); sanatsal çizimin vektör katmanında yok. Raster
efektler vektör şekle canlı efekt olarak bağlanmadı (şekil önce resme çevriliyor). İkisi K19'da.

## Efekt penceresi: efekt listesi (Ahmet, 17 Aralık 2026)

Ahmet'in 17 Aralık 2026 listesi. K5–K7 bu listeyle yapılır. "Uygulamada" sütunu 17 Aralık taraması: **Var** olan yeni pencereye taşınır (gerekiyorsa ayarı genişler), **Kısmen** olanın altyapısı kullanılır, **Yeni** olan yazılır. Görünen adlar 9 dile çevrilir; listedeki İngilizce adlar karşılık olarak tutulur.

Toplam 195 efekt (Emboss iki kategoride sayıldı): 35 var, 40 kısmen, 120 yeni.

Ortak kurallar:

- Her efektin ayarları (miktar, yarıçap, açı, eşik…) ve canlı önizlemesi olur; Uygula, İptal ve Sıfırla.
- Sanatsal çizimde seçili raster katmana ya da seçime uygulanır. Vektör şekilde canlı efekt olur (şekil vektör kalır, efekt sonradan değiştirilir ya da kaldırılır; Kararlar).
- İki kategoride geçen efekt (Emboss: 6 ve 9) tek uygulamadır, iki kategoride de görünür. Benzer efektler (Pointillism/Pointillize, Contour Detection/Contour Extraction, Twirl/Swirl, Pixelize/Pixel Art) ortak altyapıyla, ayrı ayarlarla yapılır.
- Android ve iOS aynı algoritmayı kullanır; her efekt için aynı girdiye aynı (ya da tanımlı tolerans içinde) çıktı veren birim testi.
- Büyük resimlerde işlem arka planda ve iptal edilebilir; ilerleme gösterilir, arayüz donmaz. Önizleme küçültülmüş resimde hesaplanır.
- Var olan efektlerin (ImageLook, FilterKind, ComicFilter, ayarlar) eski kayıtları aynı görünür.

### 1. Renk ve ton (K5; 25 efekt: 14 var, 3 kısmen, 8 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Brightness | Parlaklık | Var | `ImageAdjust.brightness` |
| Contrast | Kontrast | Var | `ImageAdjust.contrast` |
| Auto Contrast | Otomatik kontrast | Yeni |  |
| Exposure | Pozlama | Var | `PhotoLight.exposure` |
| Gamma Correction | Gama düzeltme | Yeni |  |
| Levels | Düzeyler | Yeni | giriş/çıkış siyah-beyaz-gama, kanal başına |
| Curves | Eğriler | Var | renk ayarları › Eğriler |
| Color Balance | Renk dengesi | Var | `PhotoBalance` (gölge/orta/vurgu) |
| Hue | Ton | Var | HSL (8 renk aralığı) |
| Saturation | Doygunluk | Var | `ImageAdjust.saturation` |
| Vibrance | Canlılık | Var | `PhotoLight.vibrance` |
| Temperature | Sıcaklık | Var | `ImageAdjust.warmth` |
| Tint | Renk tonu | Var | `ImageAdjust.tint` |
| Invert Colors | Renkleri ters çevir | Var | `ImageLook.INVERT` |
| Grayscale | Gri tonlama | Var | `ImageLook.GRAYSCALE` |
| Desaturate | Rengi sök | Kısmen | doygunluk −1; parlaklık yöntemi seçimi yeni |
| Threshold | Eşik | Yeni |  |
| Posterize | Posterleştir | Var | `ImageLook.POSTERIZE`; düzey sayısı ayarı yeni |
| Colorize | Renklendir | Kısmen | `ImageLook.DUOTONE` yakın; tek renk tonu + doygunluk yeni |
| Gradient Map | Gradyan haritası | Var | v59 K14a |
| Color Lookup (LUT) | Renk arama tablosu (LUT) | Yeni | .cube dosyası içe aktarma + hazır LUT'lar |
| Selective Color | Seçici renk | Kısmen | HSL aralıkları var; CMYK tarzı seçici renk yeni |
| Channel Mixer | Kanal karıştırıcı | Yeni |  |
| Color Transfer | Renk aktarımı | Yeni | başka bir resmin renk dağılımını uygular |
| Color to Alpha | Rengi saydamlığa çevir | Yeni |  |

### 2. Bulanıklaştırma (K5; 15 efekt: 2 var, 2 kısmen, 11 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Box Blur | Kutu bulanıklığı | Yeni |  |
| Gaussian Blur | Gauss bulanıklığı | Var | `ImageAdjust.blur`; yarıçap ayarı genişler |
| Motion Blur | Hareket bulanıklığı | Var | `FilterKind.MOTION_BLUR` |
| Radial Blur | Dairesel bulanıklık | Yeni |  |
| Zoom Blur | Yakınlaştırma bulanıklığı | Yeni |  |
| Lens Blur | Mercek bulanıklığı | Yeni |  |
| Bokeh Blur | Bokeh bulanıklığı | Yeni | diyafram şekli seçimi |
| Surface Blur | Yüzey bulanıklığı | Yeni | kenarı koruyan |
| Bilateral Blur | İki taraflı bulanıklık | Yeni |  |
| Median Blur | Medyan bulanıklığı | Yeni |  |
| Directional Blur | Yönlü bulanıklık | Kısmen | hareket bulanıklığının tek yönlü hali |
| Angular Blur | Açısal (dönme) bulanıklık | Yeni |  |
| Tilt-Shift Blur | Tilt-shift bulanıklığı | Kısmen | `FilterKind.PERSPECTIVE_BLUR` ortayı keskin tutar; bant konumu/açısı yeni |
| Depth of Field Blur | Alan derinliği bulanıklığı | Yeni | derinlik maskesi: gradyan ya da arka plan kaldırıcının maskesi |
| Smart Blur | Akıllı bulanıklık | Yeni | eşikli, kenar korumalı |

### 3. Keskinleştirme ve detay (K5; 10 efekt: 2 var, 2 kısmen, 6 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Sharpen | Keskinleştir | Var | `ImageAdjust.sharpen` |
| Unsharp Mask | Keskinlik maskesi | Kısmen | miktar/yarıçap/eşik ayarları yeni |
| High Pass | Yüksek geçiren | Yeni |  |
| Clarity | Netlik | Var | `PhotoLight.clarity` |
| Texture Enhancement | Doku güçlendirme | Yeni |  |
| Detail Enhancement | Detay güçlendirme | Yeni |  |
| Edge Enhancement | Kenar güçlendirme | Yeni |  |
| Local Contrast | Yerel kontrast | Kısmen | netlikle aynı altyapı; ayrı yarıçap ayarı |
| High Frequency Enhancement | Yüksek frekans güçlendirme | Yeni |  |
| Mean Removal | Ortalama çıkarma | Yeni | 3×3 keskinleştirme çekirdeği |

### 4. Gürültü ve doku (K5; 13 efekt: 1 var, 4 kısmen, 8 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Add Noise | Gürültü ekle | Kısmen | `ImageAdjust.grain`; renkli/tek renk seçimi yeni |
| Gaussian Noise | Gauss gürültüsü | Yeni |  |
| Uniform Noise | Düzgün gürültü | Yeni |  |
| Salt and Pepper Noise | Tuz-biber gürültüsü | Yeni |  |
| Film Grain | Film greni | Var | `ImageAdjust.grain`; tane boyutu ayarı yeni |
| Paper Texture | Kâğıt dokusu | Kısmen | fırça gren dokuları (v56) var; resme bindirme yeni |
| Canvas Texture | Tuval dokusu | Kısmen | aynı |
| Watercolor Paper Texture | Suluboya kâğıdı dokusu | Kısmen | aynı |
| Noise Reduction | Gürültü azaltma | Yeni |  |
| Gaussian Noise Reduction | Gauss gürültü azaltma | Yeni |  |
| Median Denoise | Medyan gürültü giderme | Yeni |  |
| Wavelet Denoise | Dalgacık gürültü giderme | Yeni |  |
| Dust and Scratches | Toz ve çizikler | Yeni |  |

### 5. Sanatsal efektler (K6; 27 efekt: 6 var, 2 kısmen, 19 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Oil Painting | Yağlı boya | Var | `ImageLook.OIL`; fırça boyu/detay ayarı yeni |
| Watercolor | Suluboya | Yeni |  |
| Gouache | Guaj | Yeni |  |
| Acrylic Painting | Akrilik boya | Yeni |  |
| Pastel | Pastel | Yeni |  |
| Colored Pencil | Kuru boya | Yeni |  |
| Pencil Sketch | Karakalem eskiz | Var | `ImageLook.SKETCH` |
| Charcoal | Kömür kalem | Yeni |  |
| Ink Drawing | Mürekkep çizim | Yeni |  |
| Pen and Ink | Kalem ve mürekkep | Yeni |  |
| Comic Book | Çizgi roman | Var | `ComicFilter.COMIC` |
| Manga | Manga | Var | `ComicFilter.MANGA` |
| Halftone | Yarım ton (raster nokta) | Var | `ComicFilter.HALFTONE` |
| Crosshatching | Çapraz tarama | Yeni |  |
| Stippling | Noktalama | Yeni |  |
| Pointillism | Noktacılık | Yeni |  |
| Line Art | Çizgi sanatı | Yeni |  |
| Cartoon | Karikatür | Yeni |  |
| Cel Shading | Cel gölgelendirme | Yeni |  |
| Pop Art | Pop art | Var | `ComicFilter.POP` |
| Vintage Poster | Eski afiş | Kısmen | `ImageLook.VINTAGE` yakın |
| Woodcut | Ahşap baskı | Yeni |  |
| Linocut | Linol baskı | Yeni |  |
| Engraving | Gravür | Yeni |  |
| Etching | Asitle oyma (etching) | Yeni |  |
| Lithography | Taş baskı | Yeni |  |
| Pixel Art | Piksel sanatı | Kısmen | `ImageLook.PIXELATE` + palet (kategori 10) |

### 6. Kenar ve kontur (K6; 14 efekt: 1 var, 3 kısmen, 10 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Edge Detection | Kenar bulma | Yeni |  |
| Sobel Edge | Sobel kenarı | Yeni |  |
| Canny Edge | Canny kenarı | Yeni |  |
| Laplacian Edge | Laplace kenarı | Yeni |  |
| Prewitt Edge | Prewitt kenarı | Yeni |  |
| Contour Detection | Kontur bulma | Kısmen | resimden çizim (vektörleştirme, v50) altyapısı |
| Outline | Dış çizgi | Yeni |  |
| Find Edges | Kenarları bul | Yeni |  |
| Edge Glow | Kenar parıltısı | Yeni |  |
| Line Extraction | Çizgi çıkarma | Kısmen | vektörleştirme altyapısı |
| Sketch Edges | Eskiz kenarları | Yeni |  |
| Emboss | Kabartma | Var | `ImageLook.EMBOSS` (kategori 9'da da) |
| Relief | Rölyef | Yeni |  |
| Bevel | Eğim | Kısmen | vektörde K3 eğim var; raster yeni |

### 7. Deformasyon ve geometrik (K6; 19 efekt: 1 var, 9 kısmen, 9 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Wave | Dalga | Kısmen | vektörde `EffectKind.WAVE`; raster yeni |
| Ripple | Dalgacık | Yeni |  |
| Twirl | Burgu | Kısmen | vektörde `Effect.TWIRL`, sıvılaştır; raster filtre yeni |
| Swirl | Girdap | Kısmen | aynı |
| Pinch | Sıkıştır | Kısmen | vektörde `PUCKER`, sıvılaştır |
| Bulge | Şişir | Kısmen | vektörde `BLOAT`, sıvılaştır |
| Spherize | Küreselleştir | Yeni |  |
| Distort | Bozma | Kısmen | dönüştür › bozma (`TransformKind`) |
| Displacement Map | Yer değiştirme haritası | Yeni |  |
| Perspective Transform | Perspektif dönüşüm | Var | dönüştür paneli |
| Lens Distortion | Mercek bozulması | Yeni | fıçı/yastık |
| Fisheye | Balık gözü | Yeni |  |
| Polar Coordinates | Kutupsal koordinatlar | Yeni |  |
| Kaleidoscope | Kaleydoskop | Kısmen | simetri (v56) var; filtre yeni |
| Mirror | Ayna | Kısmen | çevir ve simetri var; yarıyı yansıtma filtresi yeni |
| Tile | Döşe | Yeni |  |
| Seamless Tile | Dikişsiz döşeme | Yeni |  |
| Offset | Kaydır (sarmalı) | Yeni |  |
| Shear | Eğ | Kısmen | dönüştür paneli |

### 8. Işık ve gölge (K6; 18 efekt: 4 var, 7 kısmen, 7 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Drop Shadow | Gölge | Kısmen | vektörde K3 gölge var; raster katman/resim için yeni |
| Inner Shadow | İç gölge | Kısmen | aynı |
| Outer Glow | Dış parıltı | Kısmen | `ImageLook.GLOW` yakın |
| Inner Glow | İç parıltı | Yeni |  |
| Bloom | Işıma (bloom) | Var | `FilterKind.BLOOM` |
| Gaussian Glow | Gauss parıltısı | Yeni |  |
| Light Rays | Işık hüzmeleri | Yeni |  |
| God Rays | Tanrı ışınları | Yeni |  |
| Lens Flare | Mercek parlaması | Yeni |  |
| Vignette | Vinyet | Var | `ImageAdjust.vignette` |
| Ambient Light | Ortam ışığı | Yeni |  |
| Rim Light | Kenar ışığı | Yeni |  |
| Highlight | Vurgular | Var | `PhotoLight.highlights` |
| Shadow Enhancement | Gölge güçlendirme | Var | `PhotoLight.shadows` |
| Dodge | Açma (dodge) | Kısmen | fırça olarak var (v51); filtre olarak yeni |
| Burn | Yakma (burn) | Kısmen | aynı |
| Soft Light | Yumuşak ışık | Kısmen | karışım modu olarak var; renkle bindirme filtresi yeni |
| Hard Light | Sert ışık | Kısmen | aynı |

### 9. Kabartma ve yüzey (K7; 11 efekt: 1 var, 1 kısmen, 9 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Emboss | Kabartma | Var | kategori 6 ile aynı efekt |
| Bump Map | Tümsek haritası | Yeni |  |
| Normal Map | Normal haritası | Yeni |  |
| Height Map | Yükseklik haritası | Yeni |  |
| Phong Bumpmap | Phong tümsek haritası | Yeni |  |
| Metallic Effect | Metal efekti | Yeni |  |
| Chrome Effect | Krom efekti | Yeni |  |
| Glass Effect | Cam efekti | Yeni |  |
| Plastic Effect | Plastik efekti | Yeni |  |
| Bevel and Emboss | Eğim ve kabartma | Kısmen | vektörde K3 eğim |
| Surface Relief | Yüzey rölyefi | Yeni |  |

### 10. Piksel ve renk paleti (K7; 13 efekt: 1 var, 2 kısmen, 10 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Pixelize | Pikselleştir | Var | `ImageLook.PIXELATE`; hücre boyu ayarı yeni |
| Mosaic | Mozaik | Kısmen | piksel altyapısı; derz çizgisi yeni |
| Crystallize | Kristalleştir | Yeni | raster (vektördeki K2 kristalleştir ayrı) |
| Pointillize | Noktala | Yeni | kategori 5'teki noktacılıkla altyapı ortak |
| Color Quantization | Renk nicemleme | Kısmen | posterleştir yakın |
| Palettize | Paletle | Yeni |  |
| Index Color | Dizinli renk | Yeni |  |
| Dithering | Titreşim (dithering) | Yeni |  |
| Ordered Dithering | Sıralı titreşim | Yeni |  |
| Floyd-Steinberg Dithering | Floyd-Steinberg titreşimi | Yeni |  |
| Bayer Dithering | Bayer titreşimi | Yeni |  |
| Color Reduction | Renk azaltma | Yeni |  |
| Palette Extraction | Palet çıkarma | Yeni | çıkan palet renk paletlerine kaydedilir |

### 11. Morfolojik ve şekil işleme (K7; 10 efekt: 0 var, 1 kısmen, 9 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Erosion | Aşındırma | Yeni |  |
| Dilation | Genişletme | Yeni |  |
| Opening | Açma | Yeni |  |
| Closing | Kapama | Yeni |  |
| Skeletonization | İskeletleştirme | Yeni |  |
| Morphological Gradient | Morfolojik gradyan | Yeni |  |
| Distance Transform | Uzaklık dönüşümü | Yeni |  |
| Contour Extraction | Kontur çıkarma | Kısmen | vektörleştirme altyapısı |
| Shape Smoothing | Şekil yumuşatma | Yeni |  |
| Corner Rounding | Köşe yuvarlatma | Yeni |  |

### 12. Özel görüntü işleme (K7; 20 efekt: 2 var, 4 kısmen, 14 yeni)

| Efekt | Türkçe ad | Uygulamada | Not |
|---|---|---|---|
| Auto Color | Otomatik renk | Yeni |  |
| Auto White Balance | Otomatik beyaz dengesi | Yeni |  |
| Color Replacement | Renk değiştirme | Yeni |  |
| Selective Blur | Seçici bulanıklık | Kısmen | bulanıklaştırma fırçası (foto araçları) var |
| Background Blur | Arka plan bulanıklığı | Kısmen | arka plan kaldırıcının maskesiyle |
| Background Removal | Arka plan kaldırma | Var | `BackgroundRemover` |
| Foreground Extraction | Ön plan çıkarma | Kısmen | aynı altyapı |
| Alpha Mask | Saydamlık maskesi | Kısmen | katman maskesi (v59 K14b) |
| Transparency Adjustment | Saydamlık ayarı | Var | katman opaklığı |
| Channel Isolation | Kanal ayırma | Yeni |  |
| Channel Maximize | Kanal en büyük | Yeni |  |
| Channel Minimize | Kanal en küçük | Yeni |  |
| Normalize | Normalleştir | Yeni |  |
| Wavelet Decompose | Dalgacık ayrıştırma | Yeni | katmanlara ayırır |
| Frequency Separation | Frekans ayırma | Yeni | düşük/yüksek frekans katmanları |
| Texture Synthesis | Doku sentezi | Yeni |  |
| Pattern Generation | Desen üretme | Yeni |  |
| Fractal Generation | Fraktal üretme | Yeni |  |
| Raindrops | Yağmur damlaları | Yeni |  |
| Small Tiles | Küçük karolar | Yeni |  |

## Ek istekler (24 Aralık)

- **Eski tuval uyumu:** bu sürümde olmayan şekil, diyagram, resim ya da yazı tipi tuvali bozmaz; yerine yer tutucu ya da varsayılan gelir, özgün bilgi kayıtta kalır. Bozuk kaydın okunan kısmı açılır, aslı yedeklenir. Android ve iOS.
- **Eğitimler:** sürüm adı yok, her tuval türünde amaca göre gruplar (`TutorialScripts`, `TutorialTools`). Araç adımlarının metni düğmenin kendi adı ve açıklamasıdır.
- **Web belgeleri (K21):** eğitimlerdeki bütün gruplar ve adımlar aynı metinle yer alır; ayrıca her araçta menüdeki yeri, adım adım kullanımı, alt seçenekleri ve ilgili araçlar anlatılır. Üretici, uygulamanın ekranından okunan araç listesiyle karşılaştırır: belgesi olmayan araç varsa derleme durur.
- Web belgeleri admin panelinden düzenlenir: araç/grup metinleri 8 dilde, gizleme, ekran görüntüsü değiştirme, özgün haline döndürme; üretici yeniden çalışınca düzenlemeler korunur.
- Web örnek videoları: her bölümde birden çok, baştan sona yapılan ayrıntılı çalışma (karmaşık şekil ve çizimler), daha yüksek çözünürlük ve akıcılık, 8 dilde adım adım anlatım.
