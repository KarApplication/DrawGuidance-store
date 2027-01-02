> Canlı belge: https://claude.ai/artifact/JxRmreWvHDUD2782FhWT5T (2 Ocak 2027, sürüm 11'den dışa aktarıldı). Görseller `onizleme/` altında.

# Çizgi roman ve 3B çizim şablonları planı

2 Oca 2027 · @Ahmet

Hedef: çizgi roman ve 3B çizim şablonlarının, yalnız uygulamada bulunan araç ve varlıklarla, profesyonel örneklere yakın ve estetik sonuç vermesi. Plan ana plana eklenmek içindir; onaydan önce kod yazılmaz. Önizlemeler en altta.

## Seçilen kapsam (2 Ocak 2027)

Ahmet’in kararıyla ana plana yalnız şu şablonlar girer. Aşağıdaki daha geniş listeler sonraki paketler için seçenek olarak kalır.

- **Çizgi roman (3 şablon, her biri 2 sayfa):** Neon şehir soygunu, Kayıp harita, Kahraman doğuyor. İkinci sayfa hikâyeyi birinciden devam ettirir ve “Devam edecek...” ile biter.
- **Manga (2 şablon, her biri 2 sayfa, sağdan sola):** Kılıç düellosu, Büyücü okulu.
- **3B çizim (3 örnekli sahne):** Deniz feneri adası, Mercan resifi ve yeni **Şehir caddesi** (akşam mavisi saatte dükkânlı cadde, tenteler, ışıklı pencereler, sokak lambaları, arabalar, yaya geçidi, ağaçlar ve yayalar).

Hepsi yalnız uygulamadaki araç ve varlıklarla yapıldı: 3B sahneler uygulamanın kendi 3B motoruyla çizildi; çizgi roman ve manga sayfaları uygulamadaki karakter, arka plan, efekt ve yazı tipi dosyalarıyla kuruldu.

### Önizleme: Şehir caddesi (3B, yumuşak görünüm)

![Şehir caddesi 3B sahne](onizleme/secilenler/3b-sehir-caddesi.png)

### Önizleme: Deniz feneri adası (3B, toon)

![Deniz feneri 3B sahne](onizleme/secilenler/3b-deniz-feneri.png)

### Önizleme: Mercan resifi (3B, yumuşak görünüm)

![Mercan resifi 3B sahne](onizleme/secilenler/3b-mercan-resifi.png)

### Çizgi roman 1: Neon şehir soygunu (sayfa 1 ve 2)

![Neon şehir soygunu, iki sayfa](onizleme/secilenler/ikili-cizgi-roman-1-neon-sehir-soygunu.jpg)

### Çizgi roman 2: Kayıp harita (sayfa 1 ve 2)

![Kayıp harita, iki sayfa](onizleme/secilenler/ikili-cizgi-roman-2-kayip-harita.jpg)

### Çizgi roman 3: Kahraman doğuyor (sayfa 1 ve 2)

![Kahraman doğuyor, iki sayfa](onizleme/secilenler/ikili-cizgi-roman-3-kahraman-doguyor.jpg)

### Manga 1: Kılıç düellosu (sağdan sola, sayfa 1 ve 2)

![Kılıç düellosu, iki sayfa](onizleme/secilenler/ikili-manga-1-kilic-duellosu.jpg)

### Manga 2: Büyücü okulu (sağdan sola, sayfa 1 ve 2)

![Büyücü okulu, iki sayfa](onizleme/secilenler/ikili-manga-2-buyucu-okulu.jpg)

Tek tek tam boy sayfalar: onizleme/secilenler/ (2 Ocak 2027 akşamı yenilendi: tüm karakterler tam boy, kesiksiz ve konuştuğu kişiye dönük; balonlar yüzleri kapatmıyor).

## Mevcut durum

Uygulamada çok zengin çizgi roman varlıkları ve iyi bir 3B motoru var, ama şablonlar bunların küçük bir kısmını kullanıyor. İnceleme: KarApplication/DrawGuidance-store, claude/v66-dil (f03d961, PC ile aynı).

| Mod | Bugün ne var | Eksik |
| --- | --- | --- |
| Çizgi roman şablonları | 9 şablon (assets/templates/catalog.json): 5 boş düzen (sayfalar, manga, webtoon, şeritler, aksiyon), 3 hikâyeli sayfa (polisiye, manga, dede-torun şakası) + 23 panel düzeni (ComicTemplates) | Boş düzenlerde yalnız panel ve “– – –” yer tutucu balon var; 14 temanın 11’inde hiç şablon yok; hikâyeli şablonlar görselleri kendi klasörüne kopyalıyor (0,6–1 MB her biri) |
| Çizgi roman varlıkları | 69 karakter (694 ifade/poz), 50 arka plan, 470 efekt, 476 nesne, 14 tema, 38 yazı tipi, ekran tonları, hız ve odak çizgileri, eğik paneller | İfade büstleri küçük (yaklaşık 150–200 px): yakın planda bulanık ve beyaz kenar halesi görünüyor |
| 3B çizim | “3B çizim oluştur” penceresi: arka plan rengi, başlangıç düzlemi, görünüm. Tek örnek çizim “Büyü köşesi” (⋮ menüsünde). Örnek modeller eğitim amaçlı (geometri, fizik, kimya…) | 3B şablon hiç yok; örnek çizim yalnız bir tane ve şablon seçicide görünmüyor |

Bulgu: 3B motoru (Renderer, toon/yumuşak görünüm, cam/parlama malzemeleri, ışık stüdyosu, fırça ön ayarları, dairesel simetri) “Büyü köşesi” kalitesinde sahneleri zaten çiziyor. Eksik olan motor değil, şablon içeriği ve seçici. Ek not: V59ExampleTest’in iOS verisi denetimi şu an başarısız (iOS’taki sketch3-example.d3 eski); şablon işiyle birlikte yenilenmeli.

## Çizgi roman şablonları

Her tema en az bir hazır hikâye sayfası ve bir başlangıç şablonu alır; toplam 22 yeni şablon, mevcut 9’un yenilenmesiyle birlikte 31.

### Şablon türleri

1. **Hazır hikâye sayfası:** baştan sona dolu, her şeyi düzenlenebilir (karakter, ifade, balon metni, efekt, arka plan). Kullanıcı kendi hikâyesine çevirir.
2. **Tür başlangıcı:** panel düzeni, arka planlar ve yerleştirilmiş karakterler hazır; balonlar doğru yerde ama metin kullanıcıya bırakılır (“Buraya yaz” yerine kısa örnek cümle, dokununca seçilir).
3. **Boş profesyonel düzen:** bugünkü 5 boş şablonun yenisi. Gerçek sayfa ölçüleri (kesim payı, güvenli alan), tür başına oluk ve panel çizgisi, yer tutucu balon yerine hafif “çekim türü” etiketi (genel plan, yakın plan…).

### İlk liste

| Şablon | Tür | Biçim | Kullanılan varlıklar |
| --- | --- | --- | --- |
| Neon şehir soygunu | Hazır hikâye | Çizgi roman, 2 sayfa | ajan\_nova, hacker\_ozan, neon\_cadde, neon\_ara\_sokak, enerji efektleri |
| Kılıç düellosu | Hazır hikâye | Manga (sağdan sola), 2 sayfa | kilicci\_lale, samuray\_kenji, ucurum\_kale\_m, orman\_harabe\_m, ekran tonu |
| Sınav paniği | Hazır hikâye | 4 şerit komedi, 1 sayfa | ogrenci\_ece, ogrenci\_arda, sakura\_sokak, sinif, okul\_koridor, okul\_cati |
| Kayıp harita | Hazır hikâye | Çizgi roman, 2 sayfa | kasif\_cem, arkeolog\_kemal, tropik\_sahil, orman\_harabe, hazine nesneleri |
| Kale kuşatması | Hazır hikâye | Çizgi roman, 2 sayfa | yeniceri\_osman, akinci\_tugrul, ucurum\_kale, duman ve patlama efektleri |
| Kasabaya yabancı geldi | Hazır hikâye | Çizgi roman, 1 sayfa | serif, kovboy\_riza, col\_karakol |
| Kırmızı alarm | Hazır hikâye | Webtoon, 4 dikey sayfa | astronot\_kaan, robotcu\_mert, kutup\_us, bilimkurgu nesneleri |
| Büyücü okulu | Hazır hikâye | Manga, 2 sayfa | buyucu\_efe, elf\_buyucu\_kadin, avlu2, portal ve büyü efektleri |
| Kahraman doğuyor | Hazır hikâye | Çizgi roman, 2 sayfa | kaptan\_hilal, yikik\_sehir, cati\_teras, enerji efektleri |
| Son raunt | Hazır hikâye | Manga, 1 sayfa | boksor\_emre, depo, odak çizgileri |
| Buhar şehri | Hazır hikâye | Çizgi roman, 1 sayfa | mucit\_volkan, simyaci\_kadin, fabrika |
| Enkazdan kaçış | Hazır hikâye | Çizgi roman, 2 sayfa | komando\_baris, asker\_mert, yikik\_bina, yikik\_merdiven |
| Günlük hayat, Ofiste bir gün, Dedektif bürosu, Okul aşkı, Fantastik yolculuk, Bilim kurgu, Tarih, Spor, Korku, Vahşi Batı | Tür başlangıcı (10) | Tür başına uygun biçim | Temaya ait karakter, arka plan ve efektler |
| Mevcut 5 boş düzen | Boş profesyonel düzen | Yenilenir | Yalnız panel |
| Mevcut 3 hikâye | Hazır hikâye | Yenilenir | Kopya görseller yerine katalog varlığına bağlanır |

### Estetik kurallar (her şablon bu denetimden geçer)

- **Okuma akışı:** çizgi romanda Z düzeni, mangada ters Z; balonlar okuma sırasına göre dizilir, kuyruk konuşanın ağzına yönelir.
- **Balon yüzü kapatmaz:** karakter varlıklarına yüz ve ağız kutusu eklenir; balon ya da kuyruk yüz kutusuna girerse derleme uyarır. Önizlemelerde bu kuralın neden gerektiği görülüyor.
- **Çekim çeşitliliği:** her sayfada en az bir genel plan, bir orta plan, bir yakın plan; aynı çekim iki panelde üst üste gelmez.
- **Sayfa ritmi:** oluk sayfanın %2–2,5’i, panel çizgisi sabit; bir sayfada en çok 1 eğik ya da taşan panel (aksiyonda 2).
- **Renk:** tema başına 4–5 renklik palet; manga gri ton + ekran tonu, webtoon yumuşak degrade.
- **Yazı:** balon metni en çok 2–3 satır, 12 kelime; ses efektleri Bangers / Luckiest Guy, kalın kontur ve gölge; anlatı kutusu Special Elite ya da Comic Relief.

### Varlık iyileştirmeleri

- İfade büstleri en az 512 px’e çıkarılır (yakın planlar için). Beyaz kenar halesi derleme aşamasında alfa temizlemeyle giderilir.
- Yüz/ağız kutusu metaverisi catalog.json’a eklenir (balon yerleştirme ve denetim için).
- Hikâye şablonları görsel kopyalamaz, katalog kimliğiyle bağlanır. Bugünkü 3 hikâye şablonu yaklaşık 2,5 MB; bağlanınca 0,1 MB’ın altına iner.
- Balon metinleri şablonda dil anahtarıyla tutulur; TR ve EN elle, diğer diller mevcut tools/i18n hattıyla çevrilir.

## 3B çizim şablonları

3B çizime 12 örnekli sahne şablonu, 6 boş sahne başlangıcı ve 5 ışık stüdyosu eklenir; hepsi “3B çizim oluştur” penceresinde ve ana sayfadaki “Şablondan oluştur” şeridinde görünür.

### Şablon türleri

1. **Örnekli sahne:** bitmiş bir çizim, katmanlara bölünmüş (taban, ana cisim, ayrıntı, ışık, süs). Kullanıcı olduğu gibi değiştirebilir ya da adım modunda kendisi çizer.
2. **Boş sahne başlangıcı:** hazır taban (yüzen ada, yuvarlak kaide, masa, oda köşesi, sahne, zemin), kamera, ışık ve 5–6 renklik palet ayarlı; sahne boş, kullanıcı çizer.
3. **Işık stüdyosu:** yalnız ışık, arka plan ve görünüm ön ayarı (Gün ışığı, Gün batımı, Gece, Pastel stüdyo, Neon). Her çizime sonradan da uygulanabilir.

### İlk liste (örnekli sahneler)

| Sahne | Görünüm | Ana araçlar | Durum |
| --- | --- | --- | --- |
| Kamp gecesi | Toon | Yüzen ada, düzlem dolgulu çadır, parlayan ateş, çamlar, hilal ve yıldızlar | Önizlemesi hazır |
| Sakura bahçesi | Toon | Torii kapısı, taş fener, cam gölet, yaprak fırçası, düşen yapraklar | Önizlemesi hazır |
| Çalışma masası | Yumuşak | Dönel kupa, suluboya buhar, monstera (dairesel simetri), lamba ışığı | Önizlemesi hazır |
| Büyü köşesi | Yumuşak | Mevcut örnek, şablon seçiciye taşınır | Var |
| Deniz feneri adası | Toon | Dönel fener, parlayan ışık konisi, dalga çizgileri, kayalıklar | Yeni |
| Kış kulübesi | Yumuşak | Kar kaplı çatı, duman, ışıklı pencere, karçam | Yeni |
| Küçük gezegen | Toon | Küre gezegen, halka, roket, yıldız fırçası | Yeni |
| Mercan resifi | Yumuşak | Cam su, mercanlar (dairesel simetri), balık dolguları | Yeni |
| Pastane vitrini | Yumuşak | Dönel pastalar, cam fanus, tabela | Yeni |
| Oyuncak odası | Toon | Oda köşesi tabanı, bloklar, ayıcık, uçurtma | Yeni |
| Çöl vahası | Toon | Kum tepeleri, palmiye, cam havuz, gün batımı | Yeni |
| Ejderha yuvası | Yumuşak | Kayalık, hazine yığını, parlayan yumurta | Yeni |

### Estetik kurallar

- **Diorama düzeni:** her sahne sınırlı bir taban üstünde (yüzen ada, kaide, masa); önde boşluk, arkada yükseklik; tek bir hikâye odağı (ateş, fener, kupa).
- **Üç ışık:** sıcak ana ışık, soğuk dolgu, arkadan kenar ışığı; odağın kendi parlayan malzemesi.
- **Sınırlı palet:** 5–6 ana renk + mürekkep kenarı; arka plan paletin en koyu ya da en açık tonu.
- **Kamera:** 20–30° açı, 20–30° eğim, hafif perspektif; kapak ve önizleme aynı açıdan.
- **El çizimi hissi:** her sahnede fırça çizgileri (suluboya duman, guaj parlama, kalem doku) — yalnız hazır cisim değil.

### Adım modu

Örnekli sahne “Adım adım çiz” ile açılınca örnek katman kilitli ve %30 saydam referans olur; “Adım 3/6: çamları çiz” gibi ipuçları sırayla gelir ve her adım kendi boş katmanını açar. Bu, Sanatsal çizim şablonlarındaki (ana plan U2) kilitli örnek katman + adım katmanları fikrinin 3B karşılığıdır.

### Ortak sahne parçaları

Önizlemeleri yaparken aynı parçaları tekrar tekrar kurdum: çam, kaya, taş patika, alev, duman, yıldız, yüzen ada tabanı. Bunlar “Sahne parçaları” kütüphanesinde toplanır; şablonlar da kullanıcı da Ekle menüsünden kullanır. Bu, madde 10’daki “ortak araçlar ortak kütüphanede” ilkesiyle uyumludur.

## Ortak altyapı, aşamalar ve boyut

Şablonlar kodla derlenir ve uygulamaya gömülür (ana plandaki “hesaplanması gerekmeyen her şey gömülü” kararıyla aynı); sonraki şablonlar H12 sunucu paketleriyle `templates` penceresinden gelir.

| Aşama | İçerik | Android + iOS tahmini |
| --- | --- | --- |
| 1. Altyapı | Şablon biçimi katalog varlığına bağlanır; yüz kutusu metaverisi; derleme zamanı estetik denetimi (balon-yüz, okuma sırası, kenar halesi); şablon seçicide tür/tema filtresi ve tam ekran önizleme; 3B “Şablondan başla” sekmesi ve adım modu | 1,5 hafta |
| 2. İlk set | 6 çizgi roman (3 önizlemesi hazır olan dahil) + 6 3B sahne (3 önizlemesi hazır olan dahil) + 5 ışık stüdyosu; mevcut 9 çizgi roman şablonunun yenilenmesi | 2 hafta |
| 3. Kalan set | 16 çizgi roman + 6 3B sahne + 6 boş sahne başlangıcı; sahne parçaları kütüphanesi; yüksek çözünürlüklü ifade büstleri | 2,5 hafta |

Boyut tahmini (ölçüme dayalı): bir 3B sahne .d3 olarak yaklaşık 45 KB (Büyü köşesi 45 KB), kapak 40 KB; 23 3B şablon toplam yaklaşık 2 MB. Kataloğa bağlı çizgi roman şablonları yeni görsel taşımadığı için bugünkü 3 hikâye şablonunun yaklaşık 2,5 MB’ı geri kazanılır. Yüksek çözünürlüklü ifade büstleri tahminen +6–10 MB ekler (bugün 360 ifade dosyası 7,9 MB; küçük olanlar büyütülür). Net etki yaklaşık +6–10 MB.

## Karar bekleyen sorular

1. Yüksek çözünürlüklü ifade büstleri (+6–10 MB) yapılsın mı, yoksa yakın planlar poz görselleriyle mi kurulsun? Önerim: yapılsın; yakın plan kalitesini en çok bu belirliyor.
2. Şablonların ücretsiz/abonelik dağılımı ne olsun? Önerim: her modda 3 çizgi roman + 3 3B şablon ücretsiz, kalanı abonelikte.
3. Balon metinleri kaç dilde gelsin? Önerim: TR ve EN elle yazılır, diğer diller mevcut çeviri hattıyla üretilir.
4. Listedeki sahne ve hikâyelerden çıkarmak ya da eklemek istediğin var mı?
5. Onaylarsan bu plan ana plana (çizim motoru performans planı) yeni bir bölüm olarak eklenir.

## Önizlemeler

3B görüntüler uygulamanın kendi 3B motoruyla (Renderer, JVM testinde) çizildi; ekrandaki sonuç bununla aynı olur. Çizgi roman sayfaları uygulamadaki karakter, arka plan, efekt ve yazı tipi dosyalarıyla bilgisayarda birleştirilmiş taslaktır; uygulama içinde çizilmiş ekran görüntüsü değildir. Son şablonlar bu taslaklardan daha da cilalanır (örneğin okul sayfasında küçük ifade büstlerinin bulanıklığı ve yüzü kapatan balon kuyruğu, planın çözdüğü sorunlardır).

### 3B: Kamp gecesi (toon)

![Kamp gecesi 3B sahne önizlemesi](onizleme/3b-kamp-gecesi.png)

### 3B: Sakura bahçesi (toon)

![Sakura bahçesi 3B sahne önizlemesi](onizleme/3b-sakura-bahcesi.png)

### 3B: Çalışma masası (yumuşak)

![Çalışma masası 3B sahne önizlemesi](onizleme/3b-calisma-masasi.png)

### Çizgi roman: Neon şehir soygunu

![Neon şehir soygunu çizgi roman sayfası](onizleme/cr-neon-sehir.jpg)

### Manga: Kılıç düellosu (sağdan sola)

![Kılıç düellosu manga sayfası](onizleme/manga-kilic-duellosu.jpg)

### Komedi şeridi: Sınav paniği

![Sınav paniği komedi şeridi](onizleme/cr-okul-komedisi.jpg)

### Diğer 3B örnek sahneler (uygulamanın 3B motoruyla çizildi)

Aşağıdaki 8 sahne de ilk üçü gibi uygulamanın kendi 3B motoruyla (aynı fırçalar, dolgular, ışık ve kamera) başsız olarak çizildi; yani kullanıcı şablonu açtığında göreceği görüntüye en yakın sonuç bunlar.

**Deniz feneri (Toon):** kayalık ada, fener ışığı suluboya hüzmelerle.

![Deniz feneri 3B sahne](onizleme/secilenler/3b-deniz-feneri.png)

**Kış kulübesi (Yumuşak):** karlı çamlar, sıcak pencere ışığı.

![Kış kulübesi 3B sahne](onizleme/3b-kis-kulubesi.png)

**Küçük gezegen (Toon):** minik bir gezegende ev, ağaç ve yıldızlar.

![Küçük gezegen 3B sahne](onizleme/3b-kucuk-gezegen.png)

**Mercan resifi (Yumuşak):** kum tabanı, mercanlar ve balıklar.

![Mercan resifi 3B sahne](onizleme/secilenler/3b-mercan-resifi.png)

**Pastane vitrini (Yumuşak):** cam fanus altında pasta, kurabiyeler.

![Pastane vitrini 3B sahne](onizleme/3b-pastane-vitrini.png)

**Oyuncak odası (Toon):** küpler, top, oyuncak tren.

![Oyuncak odası 3B sahne](onizleme/3b-oyuncak-odasi.png)

**Çöl vahası (Toon):** palmiyeler, gölet ve kum tepeleri.

![Çöl vahası 3B sahne](onizleme/3b-col-vahasi.png)

**Ejderha yuvası (Yumuşak):** mağarada altın yığını üstünde ejderha.

![Ejderha yuvası 3B sahne](onizleme/3b-ejderha-yuvasi.png)

### Diğer hazır hikâye sayfaları

Hepsi uygulamanın kendi karakter, arka plan, efekt ve yazı tipi dosyalarından oluşturulan taslak sayfalardır (uygulama içi ekran görüntüsü değil, aynı varlıklarla yapılmış maket). Küçük ifade portreleri büyütülünce hafif bulanık ve beyaz kenarlı görünüyor; plandaki “yüksek çözünürlüklü portre” maddesi bunu düzeltmek için.

**Kayıp harita (macera, 3 sıra):**

![Kayıp harita çizgi roman sayfası](onizleme/cr-kayip-harita.jpg)

**Kale kuşatması (fantastik, büyük panel):**

![Kale kuşatması çizgi roman sayfası](onizleme/cr-kale-kusatmasi.jpg)

**Kasabaya bir yabancı (vahşi batı, eski kâğıt):**

![Kasabaya bir yabancı çizgi roman sayfası](onizleme/cr-kasabaya-yabanci.jpg)

**Kırmızı alarm (webtoon, bilim kurgu):**

![Kırmızı alarm webtoon sayfası](onizleme/wt-kirmizi-alarm.jpg)

**Büyücü okulu (manga, sağdan sola, gri ton):**

![Büyücü okulu manga sayfası](onizleme/manga-buyucu-okulu.jpg)

**Kahraman doğuyor (süper kahraman):**

![Kahraman doğuyor çizgi roman sayfası](onizleme/cr-kahraman-doguyor.jpg)

**Son raunt (manga, spor/dövüş):**

![Son raunt manga sayfası](onizleme/manga-son-raunt.jpg)

**Buhar şehri (steampunk):**

![Buhar şehri çizgi roman sayfası](onizleme/cr-buhar-sehri.jpg)

**Enkazdan kaçış (aksiyon, 5 panel):**

![Enkazdan kaçış çizgi roman sayfası](onizleme/cr-enkazdan-kacis.jpg)

### Tür başlangıç şablonları

Bunlar kullanıcının kendi hikâyesini yazacağı başlangıç sayfaları. Balonlardaki **gri yazılar örnek metindir**; kullanıcı dokunup kendi metnini yazar. Sahne, karakter yerleşimi, panel düzeni ve yazı tipi hazır gelir. Not: uygulamada ofis veya ev içi arka plan olmadığı için “Ofiste bir gün” şablonu şimdilik renk geçişli zemin kullanıyor; plana birkaç iç mekân arka planı eklemeyi öneriyorum.

**Günlük hayat:**

![Günlük hayat başlangıç şablonu](onizleme/bs-gunluk-hayat.jpg)

**Ofiste bir gün:**

![Ofiste bir gün başlangıç şablonu](onizleme/bs-ofiste-bir-gun.jpg)

**Dedektif bürosu:**

![Dedektif bürosu başlangıç şablonu](onizleme/bs-dedektif-burosu.jpg)

**Okul aşkı:**

![Okul aşkı başlangıç şablonu](onizleme/bs-okul-aski.jpg)

**Fantastik yolculuk:**

![Fantastik yolculuk başlangıç şablonu](onizleme/bs-fantastik-yolculuk.jpg)

**Bilim kurgu:**

![Bilim kurgu başlangıç şablonu](onizleme/bs-bilim-kurgu.jpg)

**Tarih:**

![Tarih başlangıç şablonu](onizleme/bs-tarih.jpg)

**Spor:**

![Spor başlangıç şablonu](onizleme/bs-spor.jpg)

**Korku (manga, koyu zemin):**

![Korku başlangıç şablonu](onizleme/bs-korku.jpg)

**Vahşi batı (webtoon):**

![Vahşi batı başlangıç şablonu](onizleme/bs-vahsi-bati.jpg)

Tüm dosyalar ve prototip kod: bu klasördeki `onizleme/` ve `prototip-kod/`.
