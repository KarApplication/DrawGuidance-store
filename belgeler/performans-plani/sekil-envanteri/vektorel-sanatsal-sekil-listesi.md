# Vektörel ve Sanatsal çizim: şekil kütüphanesi listesi (mevcut + önerilen)

DrawGuidance, 1 Ocak 2027. Planın U5 bölümünün ve `sekil-envanteri.md` dosyasının devamıdır. Yalnız plan; kod yazılmadı.

İşaretler:
- **[M]** bugün seçicide olan şekil.
- **[Y]** önerilen yeni şekil. Öncelikler: Ö1 ilk sürüm, Ö2 sonraki sürüm, Ö3 daha sonra.
- Sayılar yaklaşıktır.

---

## 0. Karar: Sanatsal çizimdeki bütün şekiller renksiz olacak (Ahmet, 1 Ocak 2027)

**Bugünkü durum (koddan ölçüldü):** Sanatsal seçicisinde 91 şekil var.
- Çizim yardımcıları (13) ve yerleşik doğa/nesne şekilleri (24) zaten yalnız çizgidir.
- **54 hazır çizimin hepsi renkli dolguyla geliyor.** Bunlar doğa 9, hayvanlar 9, eşyalar 9, yiyecek 10, taşıtlar 8, ev ve şehir 9. Sabit renkler kullanılıyor: #F7C948 sarı, #E05A47 kırmızı, #6BBF59 yeşil, #A0673B kahverengi, hat rengi #27283A.
- Bu yüzden şekiller kullanıcının mürekkep rengiyle ve fırçasıyla değil, hazır boyalı resim gibi ekleniyor.

**Kural:** Sanatsal seçicideki bütün şekiller (bugünkü ve yeni eklenecek hepsi) renksizdir, yalnız çizgi hali olarak gelir.
- Şekil yalnız hatlardan oluşur, dolgu içermez.
- Hatlar kullanıcının seçili mürekkep rengi ve fırçasıyla çizilir.
- Kapalı alanlar boya kovası ve doku fırçalarıyla boyanabilecek biçimde kapalı kalır.
- Seçicide renkli bir seçenek sunulmaz; bugünkü renkli haller kaldırılır. Renk, kullanıcının kendi boyamasıyla gelir.

**Nasıl üretilir (uygulamada hesaplanmaz, gömülü gelir):**
- Projede zaten bir "çizgi hali" çıkarıcısı var: `LibraryLineArt` (bugün yalnız testlerde, şekil tanıma ağlarını eğitmek için).
  - Dolgulu parçaların dış hattını alıyor.
  - Gölge ve ışık gibi yalnız dolgulu parçaları atıyor.
  - Tekrarları birleştiriyor.
- Bu çıkarıcı derleme aracına taşınır. Her hazır çizimin renksiz hali derleme sırasında üretilip gömülü kataloğa yazılır.
- Sonra elle gözden geçirilir: kapalı alanlar gerçekten kapalı mı, hat kalınlıkları dengeli mi, önemli iç çizgiler (göz, yaprak damarı, kapı) kalmış mı.
- Yeni Sanatsal şekiller baştan renksiz çizilir.

**Kabul ölçütleri:**
1. Seçicide ve tuvalde dolgu yok, yalnız hatlar var.
2. Hat rengi ve kalınlığı kullanıcının ayarından gelir.
3. Boya kovası her ana bölgeyi ayrı doldurur, taşma olmaz.
4. 48 px küçük resimde şekil tanınır.
5. Aynı şekil "kılavuz olarak ekle" ile soluk ve kilitli katmana da gelebilir (bkz. envanter 6.2).

---

## 1. Sanatsal çizim

### 1.1 Çizim yardımcıları ve kurgu rehberleri
- [M] Üçler kuralı ızgarası, Altın spiral, Tek kaçış noktalı perspektif, İki kaçış noktalı kutu, Figür iskeleti, Baş oranları, El iskeleti, Işık ve gölge küresi, Perspektifte daire, Silindir taslağı, Çiçek taslağı, Ağaç taslağı, Yağmur çizgileri (13).
- [Y Ö1] Bugün gizli duran `sketch_*` çizim rehberlerinin açılması (90). Bunlar Portre, İnsan, Hayvan, Taşıt, Yapı, Doğa, Meyve, Sebze ve Ev eşyası başlıklarında. Çizim işi yok, yalnız renksiz kuralına göre denetlenir.
- [Y Ö1] Kurgu (construction) temelleri (12): organik form ve kontur çizgileri, sosis formu, organik ok, kutu yığını, perspektifte elips takımı (15°, 30°, 45°, 60°, 75°), kutunun içinden silindir, kesişen formlar (kutu+silindir, küre+silindir). Kaynak: Drawabox dersleri 1–2.
- [Y Ö2] Perspektif ve kompozisyon (16): üç kaçış noktalı ızgara, balık gözü (eğrisel) ızgara, izometrik ızgara, tek noktalı oda, iki noktalı sokak, perspektifte merdiven, yoğun ve dağınık eşmerkezli çember kılavuzu, ışınsal (radyal) çizgi kılavuzu, paralel çizgi kılavuzu, altın oran ızgarası, dinamik simetri, L, S ve üçgen kompozisyon. Kaynak: Clip Studio cetvelleri (perspektif, balık gözü, eşmerkezli, radyal, paralel).
- [Y Ö2] Işık ve ton (6): küp, silindir ve koni üzerinde ışık bölgeleri, 5 ve 9 basamaklı değer skalası, renk çemberi, sıcak-soğuk ölçeği.

### 1.2 Figür ve portre
- [M] Figür iskeleti, Baş oranları, El iskeleti (çizim yardımcılarında).
- [Y Ö1] Jest pozları (8): ayakta, oturan, koşan, zıplayan, eğilen, uzanan, dönen, nesne taşıyan.
- [Y Ö1] Kutu manken (6 poz), el pozları (6: yumruk, işaret eden, tutan, rahat, yazan, açık avuç), ayak (3: önden, yandan, 3/4).
- [Y Ö1] Baş: Loomis kafa açıları (6), yüz ifadeleri (8), saç biçimleri (6).
- [Y Ö2] Yüz ayrıntıları (12): göz (önden, yandan, 3/4), burun (3 açı), ağız (3), kulak (2), kaş ve kirpik.
- [Y Ö2] Giysi kıvrımları (7): boru, zikzak, sarmal, yarım kilit, sarkık, düşen, durgun.
- [Y Ö3] Yaş ve beden tipleri (6): çocuk, genç, yetişkin, yaşlı baş oranları; farklı beden oranları.

### 1.3 Doğa
- [M] Yerleşik (14): Güneş, Ay, Bulut, Damla, Dağlar, Tepeler, Dalgalar, Ağaç, Çam, Palmiye, Çimen, Çiçek, Yaprak, Kaya.
- [M] Hazır çizim, **renksiz hali gerekli** (9): Meşe ağacı, Çam ağacı, Saksıda çiçekler, Ayçiçeği, Mantarlar, Kaktüs, Dağ manzarası, Gökkuşağı, Göl kıyısı.
- [Y Ö2] Ağaç türleri (6): söğüt, huş, kavak, kiraz çiçeği, baobab, çınar.
- [Y Ö2] Bulut türleri (4): kümülüs, stratüs, sirrüs, fırtına bulutu.
- [Y Ö2] Çiçekler (5): gül, lale, papatya, orkide, nilüfer.
- [Y Ö2] Yapraklar (4): çınar, meşe, eğrelti, palmiye.
- [Y Ö2] Kaya ve taş kümeleri, durgun su yansıması, köpüklü dalga, ufuk manzaraları (deniz, ova, dağ).
- [Y Ö2] Atmosfer (9, bugün `fx_*` içinde gizli): yağmur, kar, sis, duman, kıvılcım, parlama, noktacık, ışık huzmesi, alev.
- [Y Ö3] Doku örnekleri (8): ağaç kabuğu, taş, tuğla, kumaş, kürk, tüy, pul, su dalgacığı. Çizgi tarama biçiminde.

### 1.4 Hayvanlar
- [M] Hazır çizim, **renksiz hali gerekli** (9): Kedi, Köpek, Balık, Dalda kuş, Kelebek, Tavşan, Baykuş, Arı, Kaplumbağa.
- [M] Yerleşik (3): Kuş, Kelebek, Balık.
- [Y Ö2] Hayvan kurgusu (8): kedi, köpek, at, kuş, balık, inek, fil, aslan. Temel şekillerden (daire, elips, sosis formu) iskelete giden adımlarla.
- [Y Ö2] Böcekler (6): uğur böceği, karınca, örümcek, yusufçuk, çekirge, salyangoz. Kaynak: Drawabox ders 4.
- [Y Ö3] Kuş ve balık türleri (8): serçe, kartal, penguen, martı, japon balığı, köpek balığı, yunus, denizatı.

### 1.5 Nesneler ve natürmort
- [M] Yerleşik (10): Kuş, Kelebek, Balık, Elma, Ev, Tekne, Küp, Küre, Silindir, Koni.
- [M] Eşyalar, **renksiz hali gerekli** (9): Sandalye, Masa lambası, Kupa ve kurabiye, Kitap yığını, Çalar saat, Şemsiye, Gitar, Dizüstü bilgisayar, Çaydanlık ve çay.
- [M] Yiyecek, **renksiz hali gerekli** (10): Elma, Armut, Pasta dilimi, Dondurma külahı, Pizza dilimi, Kiraz, Çilek, Karpuz dilimi, Ekmek, Havuç.
- [Y Ö1] Hacim kurguları (6, bugün `practice_subjects` içinde gizli): tek ve iki kaçış noktalı küp, küre ve gölgesi, silindir, gül, fincan.
- [Y Ö2] Natürmort (20): şişe, kase, drapeli kumaş, meyve tabağı, ayakkabı, çanta, şapka, gözlük, telefon, fotoğraf makinesi, keman, piyano tuşları, davul, tava, fincan takımı, saksı bitkisi, açık ve kapalı kitap, mum, anahtar.
- [Y Ö3] Mutfak ve sofra (6): tencere, bıçak ve çatal, demlik, semaver, tepsi, ekmek sepeti.

### 1.6 Taşıtlar, yapılar ve şehir
- [M] Taşıtlar, **renksiz hali gerekli** (8): Araba, Otobüs, Bisiklet, Uçak, Yelkenli, Buharlı tren, Helikopter, Roket.
- [M] Ev ve şehir, **renksiz hali gerekli** (9): Kır evi, Apartman, Kale, Deniz feneri, Dükkan, Taş köprü, Kamp çadırı, Yel değirmeni, Şehir manzarası.
- [Y Ö2] Taşıt kurgusu (4): kutulardan araba, silindirlerden tren, uçak gövdesi, bisiklet geometrisi. Kaynak: Drawabox "taşıtlar" dersi.
- [Y Ö3] Mimari (12): pencere ve kapı çeşitleri, kemer, Dor, İon ve Korint sütun, kubbe ve minare, çatı türleri, merdiven, cumba.
- [Y Ö3] Şehir öğeleri (8): sokak lambası, bank, trafik lambası, durak, çeşme, ağaçlı kaldırım, köprü ayağı, kule.

### 1.7 Desen ve süs (çizim alıştırması)
- [Y Ö1] Bugün gizli duran `practice_patterns` (7): mandala, petek, pul, 8 ve 12 kollu yıldız, lale, rumi.
- [Y Ö2] Zentangle tarzı doku desenleri (8) ve kaligrafi satır kılavuzları (Latin, rik'a, italik).

**Sanatsal toplam:** bugün 91. Gizlilerin açılmasıyla yaklaşık 230 olur. Yeni çizimlerle yaklaşık 420 olur.

---

## 2. Vektörel çizim

### 2.1 Temel şekiller
- [M] Çizgi, Ok, Çift ok, Daire, Elips, Kare, Dikdörtgen, Yuvarlak köşeli dikdörtgen, Üçgen, Dik üçgen, Eşkenar dörtgen, Beşgen, Altıgen, Kalp (14).
- [Y Ö1] Ayarlanabilir şekiller (15): n kenarlı çokgen, n kollu yıldız (iç yarıçap ayarlı), yay, dilim, halka dilimi, yarım ve çeyrek daire, paralelkenar, yamuk, Arşimet sarmalı, logaritmik sarmal, sonsuzluk, organik leke, yuvarlak köşeli üçgen, artı (kalınlık ayarlı). Kaynak: Illustrator'daki yay, sarmal ve yıldız araçları.
- [Y Ö2] Izgaralar (3): dikdörtgen ızgara, kutupsal ızgara (eşmerkezli çember + ışınsal bölme), altıgen ızgara. Kaynak: Illustrator'daki dikdörtgen ve kutupsal ızgara araçları.

### 2.2 Çizgiler ve oklar
- [M] Kesik çizgi, Noktalı çizgi, Çift çizgi, Dalgalı çizgi, Zikzak çizgi, Uçları noktalı çizgi, Ölçü çizgisi, Kesik ok, Noktalı ok, Kalın ok, Üçgen uçlu ok, Çift üçgen uçlu ok, Yuvarlak kuyruklu ok, Kavisli ok, Dalgalı ok, Dirsekli bağlayıcı ok (16).
- [Y Ö2] Elle çizilmiş görünümlü oklar (6): karalama ok, spiral ok, döngülü ok, fırça darbesi ok, işaretleyici vurgusu, daire içine alma.
- [Y Ö2] Ayraç çizgileri (6): süslü ayraç, noktalı süs, dalga ayraç, yıldızlı ayraç, yaprak ayraç, geometrik ayraç.

### 2.3 Blok oklar
- [M] Sağ, Sol, Yukarı, Aşağı blok ok, Sağ-sol, Yukarı-aşağı, Dört yönlü ok, Çentikli ok, Çizgili ok, Köşeli şerit ok, Beşgen ok, Bükülmüş ok, U dönüşlü ok, Kavisli blok ok, Dairesel ok, Çift dairesel ok (16).
- [Y Ö3] Süreç okları (4): 3 ve 5 parçalı dairesel süreç, yükselen basamak ok, birleşen oklar.

### 2.4 Yıldızlar, patlamalar ve ışık
- [M] 4, 5, 6, 7, 8, 10, 12, 16, 24 ve 32 köşeli yıldız, Patlama 1, Patlama 2, Mühür, Rozet, Parıltı, Yıldızlı rozet, Işın patlaması (17).
- [Y Ö2] Işık parlaması (flare), parıltı kümesi, ışık halesi, güneş ışınları arka planı. Kaynak: Illustrator parlama aracı.

### 2.5 Afişler, kurdeleler ve etiketler
- [M] Kurdele afiş, Aşağı kavisli kurdele, Yukarı kavisli kurdele, Düz şerit, Dalgalı afiş, Çift dalgalı afiş, Kemerli afiş, Yatay parşömen, Dikey parşömen, Flama, Dalgalanan bayrak, Ödül kurdelesi, Yer imi, Etiket, Bilet, Levha (16).
- [Y Ö2] Fiyat ve indirim etiketleri (6): yuvarlak indirim rozeti, köşe şeridi, "yeni" etiketi, fiyat balonu, askılı etiket, kupon (kesik kenarlı).

### 2.6 Akış şeması ve diyagram
- [M] Akış şeması (28): İşlem, Alternatif işlem, Karar, Veri, Önceden tanımlı işlem, İç depolama, Belge, Çoklu belge, Sonlandırıcı, Hazırlık, Elle giriş, Elle işlem, Bağlayıcı, Sayfa dışı bağlayıcı, Kart, Delikli şerit, Toplama birleşimi, Veya, Harmanla, Sırala, Ayıkla, Birleştir, Depolanmış veri, Gecikme, Sıralı erişimli depolama, Manyetik disk, Doğrudan erişimli depolama, Ekran.
- [Y Ö2] Diyagram eki (12): UML sınıf ve aktör, ER varlık, ağ öğeleri (sunucu, bulut, veritabanı, kullanıcı, telefon, yönlendirici), BPMN olay ve geçit.
- [Y Ö2] İnfografik (15): zaman çizelgesi, şerit adım okları, döngü diyagramı, piramit, huni, iki ve üç kümeli Venn, 2x2 matris, organizasyon şeması, ilerleme çubuğu, gösterge, yüzde halkası, numaralı rozetler, karşılaştırma tablosu.

### 2.7 Konuşma ve açıklama kutuları
- [M] Dikdörtgen konuşma kutusu, Yuvarlak köşeli konuşma kutusu, Oval konuşma balonu, Fısıltı balonu, Düşünce balonu, Bağırma balonu, İki kuyruklu kutu, Yandan kuyruklu kutu, Çizgili açıklama, Kırık çizgili açıklama, Vurgu çizgili açıklama, Sağ oklu, Sol oklu, Aşağı oklu, Yukarı oklu ve Dört oklu açıklama, Not kâğıdı (17).
- [Y Ö3] Sohbet balonları (4): mesajlaşma balonu (gelen, giden), yazıyor göstergesi, emoji balonu.

### 2.8 Semboller, ikonlar ve çerçeveler
- [M] Semboller (22): Artı, Eksi, Çarpı, Bölü, Eşittir, Eşit değil, Onay işareti, Yasak işareti, Şimşek, Hilal, Güneş, Gülen yüz, Bulut, Kalp çerçeve, Dişli, Çerçeve, Eğimli çerçeve, Halka, Yay bloğu, Gözyaşı damlası, Küp, Silindir.
- [Y Ö1] İkon seti (60, çizgi ve dolgu olmak üzere iki biçim): kişi, ev, ayar, arama, zil, takvim, konum, zarf, telefon, kilit, kalp, yıldız, paylaş, indir, yükle, kamera, resim, müzik, oynat ve durdur, sepet, etiket, grafik, saat, dünya, Wi‑Fi, pil, bulut, klasör, belge, kalem, çöp kutusu, uyarı, bilgi, soru, yön okları ve benzerleri.
  - Kaynak: açık kaynak ikon kümeleri. Lucide (ISC, yaklaşık 1.800–2.200 ikon), Tabler (MIT, yaklaşık 5.500–6.200), Phosphor (MIT, yaklaşık 1.500 ikon, altı kalınlık).
  - Lisans metni "Açık kaynak lisansları" ekranına eklenir.
  - Marka logoları eklenmez.
- [Y Ö2] Resim çerçeveleri ve ızgaralar (10): daire, kalp, yıldız, polaroid, film karesi, telefon ekranı ve kolaj ızgaraları (2, 3, 4, 6 bölmeli). İçine resim yerleşir ve kırpılır. Kaynak: Canva'nın çerçeve ve ızgara öğeleri.
- [Y Ö3] Harita ve yön (6): pusula gülü, konum işareti, yol ve nehir, ağaç simgesi, dağ simgesi, ölçek çubuğu.

### 2.9 Logo, amblem ve tipografi
- [M] Logo ve amblem (12): Yuvarlak rozet, Kalkan amblem, Altıgen amblem, Mühür, Uygulama simgesi, Defne dallı amblem, Monogram çerçevesi, Kurdeleli rozet, Kanatlı amblem, Yıldızlı daire, Halka, Etiket.
- [M] Tipografi (13): Açılış tırnağı, Kapanış tırnağı, Elmaslı ayraç, Noktalı ayraç, Kıvrımlı süsleme, Yay parantez çerçevesi, Köşeli parantez çerçevesi, Kuyruklu alt çizgi, Çift çizgili yazı çerçevesi, Köşe süsü, Elmas madde imi, Yazı satır kılavuzu, Harf ızgarası.
- [Y Ö2] Logo kurgu ızgaraları (4): altın oran daireleri, 8x8 ızgara, dairesel logo kılavuzu, uygulama ikonu güvenli alan maskesi.
- [Y Ö3] Vintage etiket ve madalyonlar (10): köşe süsleri, kartuş, madalyon, eski tarz etiketler.

### 2.10 Arayüz taslağı
- [Y Ö2] Arayüz öğeleri (12): telefon ve tablet çerçevesi, tarayıcı penceresi, buton, kart, metin alanı, onay kutusu, anahtar (toggle), kaydırıcı, sekme çubuğu, gezinme çubuğu, modal pencere.

### 2.11 Desen karoları ve doku
- [Y Ö3] Desen karoları (10): çizgili, noktalı, kareli, zikzak, pul, girih (geometrik İslami), Memphis, ekose, balıksırtı, kumaş dokusu. Dolgu desen sistemiyle (`PaperRepository`) birleştirilir.

**Vektörel toplam:** bugün 171. Önerilenlerle yaklaşık 420 olur; bunun 60'ı ikon setinin çizgi ve dolgu biçimleridir.

---

## 2.12 Karar: Vektörel şekillerde renk, gradyan ve efekt (Ahmet, 1 Ocak 2027)

Gerektiğinde bazı Vektörel şekiller hazır renk, gradyan ve efektle gelir. Yalnız uygulamada zaten bulunan özellikler kullanılır:

- Stil (`ShapeStyle`): kontur rengi/kalınlığı, dolgu rengi/saydamlığı, köşe yuvarlaklığı, doğrusal ya da dairesel gradyan (`GradientSpec`), ton dolgusu.
- Vektör efektleri (`V64CorelFx`): karışım, kontur, gölge, iç gölge, blok gölge, ekstrüzyon, eğim (bevel), mercek, saydamlık, zarf, perspektif, PowerClip.
- Canlı vektör bozmaları (`VectorEffect`): kaydırma, bükme, pürüzlendirme, zikzak, dalga, it-çek, burgu.
- Canlı efektler (`V64Effects`, 12 kategori), örneğin ışık ve gölge, kabartma ve yüzey.

Şekil grubuna göre öneri:

| Grup | Hazır stil |
| --- | --- |
| Blok oklar, süreç okları | doğrusal gradyan + blok gölge |
| Rozet, mühür, amblem, logo | dairesel gradyan + eğim |
| Yıldız, patlama, ışık parlaması | dairesel gradyan + saydamlık + parlama |
| Afiş, kurdele, indirim etiketleri | iki tonlu dolgu + gölge |
| Arayüz öğeleri | yumuşak gölge + köşe yuvarlaklığı |
| Resim çerçeveleri | iç gölge |
| İkonlar, akış şeması, diyagram | düz renk ya da renksiz (stil kullanıcıdan) |

Kurallar: stil eklendikten sonra her özellik düzenlenir ya da kaldırılır; seçicide "Sade / Stilli" seçimi olur, öntanımlı Sade; `CatalogVector` ve ikili katalog isteğe bağlı bir stil alanı kazanır (eski sürümler atlar); uygulamada olmayan bir özellik için şekil stillendirilmez. Plandaki yeri: U5 (belge sürüm 27–28).

## 3. Her yeni şekil için ortak ölçütler

1. Şekil birim kutuda çizilir, doğru oran ve yerleştirme biçimi (kutu, kare, çizgi) verilir.
2. Türkçe ad, öteki dillerde çeviri ve arama etiketleri eklenir.
3. 48 px küçük resimde tanınır. Küçük resim derleme sırasında üretilip gömülü gelir.
4. Sanatsal şekiller renksizdir (0. bölüm). Vektörel şekiller düz renk ya da renksiz gelir; renk, kullanıcının stilinden alınır.
5. Lisansı açık olur: ya kendi çizimimiz ya da MIT, ISC veya Apache uyumlu kaynak.
6. Uygulamayla gelen şekiller kataloğa gömülü gelir. Sonradan eklenenler plan H12'deki sunucu paketiyle gelir.

## Kaynaklar

- Clip Studio Paint cetvelleri (perspektif, balık gözü, eşmerkezli, radyal, paralel): https://www.clipstudio.net/en/characterart/tool/rulers/ ve https://www.clipstudio.net/en/functional_list/
- Clip Studio materyal paleti: https://help.clip-studio.com/en-us/manual_en/630_material/Materials_in_Clip_Studio_Paint.htm
- Concepts nesne kütüphanesi: https://concepts.app/en/manual/objects
- Canva şekil, çizgi, çerçeve ve ızgara öğeleri: https://www.canva.com/help/add-edit-shapes/ ve https://www.canva.com/help/add-elements/
- Illustrator ızgara, sarmal ve parlama araçları: https://helpx.adobe.com/illustrator/using/draw-rectangular-and-polar-grids.html, https://helpx.adobe.com/illustrator/using/tool-techniques/spiral-tool.html, https://helpx.adobe.com/illustrator/desktop/draw-shapes-and-paths/draw-shapes/draw-and-edit-flares.html
- Drawabox dersleri (çizgi, elips, kutu, organik form, bitki, böcek, hayvan, taşıt): https://drawabox.com/lesson/1/18
- İkon kümeleri ve lisansları: https://raw.githubusercontent.com/tabler/tabler-icons/main/README.md ve https://dev.to/svgicons/lucide-vs-tabler-vs-phosphor-which-free-icon-set-fits-your-ui-4ocl
