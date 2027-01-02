# Hazır şekil kütüphanesi: envanter ve genişletme listesi

DrawGuidance çizim modları için, 2027-01-01. Planın U5 bölümünün ayrıntısıdır.

**Karar (Ahmet):** mevcut ve yeni şekiller, küçük resimleriyle birlikte derleme sırasında üretilip uygulamaya gömülü gelir (plan H1, H3); cihazda hesaplanmaz. Sunucudan gelen ek paketlerin küçük resimleri de pakette hazır gelir.

## 1. Bugünkü envanter (koddan çıkarıldı, 2027-01-01, claude/v66-dil f03d961)

Kaynak: `ShapeLibrary.bundledCategories` (core/content, Kotlin üreteç kodu) ve yerleşik `ShapeKind` şekilleri (`ShapeCatalog.kt`). Kütüphanede **723 şekil / 56 kategori** var, hiçbiri parametreli değil. Yerleşik 91 `ShapeKind` şekli ayrıca Kotlin ve Swift'te iki kez yazılı. Kütüphane şekilleri iOS'a `ios/tools/content-export` ile `catalog-vectors.bin` (2,4 MB) olarak aktarılıyor, yani kütüphaneye eklenen şekil tek yerde yazılır.

Tam tablo: `sekil-envanteri.tsv` (bölüm, kategori, hedef kitle, listelenme, kimlik, başlık, etiketler). Her kategorinin görsel sayfası `sayfalar/<kategori>.png`.

### 1.1 Sanatsal çizim seçicisi (SIMPLE_ART) — 3 kategori, yaklaşık 91 şekil

- **Çizim yardımcıları** (`gen_drawing_aids`, 13): Üçler kuralı ızgarası, Altın spiral, Tek kaçış noktalı perspektif, İki kaçış noktalı kutu, Figür iskeleti, Baş oranları, El iskeleti, Işık ve gölge küresi, Perspektifte daire, Silindir taslağı, Çiçek taslağı, Ağaç taslağı, Yağmur çizgileri
- **Doğa** = yerleşik 14 (Güneş, Ay, Bulut, Damla, Dağlar, Tepeler, Dalgalar, Ağaç, Çam, Palmiye, Çimen, Çiçek, Yaprak, Kaya) + `draw_nature` 9 + `draw_animals` 9
  - **Hazır çizim: doğa** (`draw_nature`, 9): Meşe ağacı, Çam ağacı, Saksıda çiçekler, Ayçiçeği, Mantarlar, Kaktüs, Dağ manzarası, Gökkuşağı, Göl kıyısı
  - **Hazır çizim: hayvanlar** (`draw_animals`, 9): Kedi, Köpek, Balık, Dalda kuş, Kelebek, Tavşan, Baykuş, Arı, Kaplumbağa
- **Nesneler** = yerleşik 10 (Kuş, Kelebek, Balık, Elma, Ev, Tekne, Küp, Küre, Silindir, Koni) + 36 hazır çizim
  - **Hazır çizim: eşyalar** (`draw_objects`, 9): Sandalye, Masa lambası, Kupa ve kurabiye, Kitap yığını, Çalar saat, Şemsiye, Gitar, Dizüstü bilgisayar, Çaydanlık ve çay
  - **Hazır çizim: yiyecek** (`draw_food`, 10): Elma, Armut, Pasta dilimi, Dondurma külahı, Pizza dilimi, Kiraz, Çilek, Karpuz dilimi, Ekmek, Havuç
  - **Hazır çizim: taşıtlar** (`draw_vehicles`, 8): Araba, Otobüs, Bisiklet, Uçak, Yelkenli, Buharlı tren, Helikopter, Roket
  - **Hazır çizim: ev ve şehir** (`draw_city`, 9): Kır evi, Apartman, Kale, Deniz feneri, Dükkan, Taş köprü, Kamp çadırı, Yel değirmeni, Şehir manzarası

### 1.2 Vektörel çizim seçicisi (ART) — 10 kategori, 171 şekil

- **Temel şekiller** (yerleşik `ART_GENERAL`, 14): Çizgi, Ok, Çift ok, Daire, Elips, Kare, Dikdörtgen, Yuvarlak köşeli dikdörtgen, Üçgen, Dik üçgen, Eşkenar dörtgen, Beşgen, Altıgen, Kalp
- **Çizgiler ve oklar** (`gen_lines`, 16): Kesik çizgi, Noktalı çizgi, Çift çizgi, Dalgalı çizgi, Zikzak çizgi, Uçları noktalı çizgi, Ölçü çizgisi, Kesik ok, Noktalı ok, Kalın ok, Üçgen uçlu ok, Çift üçgen uçlu ok, Yuvarlak kuyruklu ok, Kavisli ok, Dalgalı ok, Dirsekli bağlayıcı ok
- **Blok oklar** (`gen_block_arrows`, 16): Sağ blok ok, Sol blok ok, Yukarı blok ok, Aşağı blok ok, Sağ-sol blok ok, Yukarı-aşağı blok ok, Dört yönlü ok, Çentikli ok, Çizgili ok, Köşeli şerit ok, Beşgen ok, Bükülmüş ok, U dönüşlü ok, Kavisli blok ok, Dairesel ok, Çift dairesel ok
- **Yıldızlar ve patlamalar** (`gen_stars`, 17): 4 köşeli yıldız, 5 köşeli yıldız, 6 köşeli yıldız, 7 köşeli yıldız, 8 köşeli yıldız, 10 köşeli yıldız, 12 köşeli yıldız, 16 köşeli yıldız, 24 köşeli yıldız, 32 köşeli yıldız, Patlama 1, Patlama 2, Mühür, Rozet, Parıltı, Yıldızlı rozet, Işın patlaması
- **Afişler ve kurdeleler** (`gen_banners`, 16): Kurdele afiş, Aşağı kavisli kurdele, Yukarı kavisli kurdele, Düz şerit, Dalgalı afiş, Çift dalgalı afiş, Kemerli afiş, Yatay parşömen, Dikey parşömen, Flama, Dalgalanan bayrak, Ödül kurdelesi, Yer imi, Etiket, Bilet, Levha
- **Akış şeması** (`gen_flowchart`, 28): İşlem, Alternatif işlem, Karar, Veri, Önceden tanımlı işlem, İç depolama, Belge, Çoklu belge, Sonlandırıcı, Hazırlık, Elle giriş, Elle işlem, Bağlayıcı, Sayfa dışı bağlayıcı, Kart, Delikli şerit, Toplama birleşimi, Veya, Harmanla, Sırala, Ayıkla, Birleştir, Depolanmış veri, Gecikme, Sıralı erişimli depolama, Manyetik disk, Doğrudan erişimli depolama, Ekran
- **Konuşma ve açıklama kutuları** (`gen_callouts`, 17): Dikdörtgen konuşma kutusu, Yuvarlak köşeli konuşma kutusu, Oval konuşma balonu, Fısıltı balonu, Düşünce balonu, Bağırma balonu, İki kuyruklu kutu, Yandan kuyruklu kutu, Çizgili açıklama, Kırık çizgili açıklama, Vurgu çizgili açıklama, Sağ oklu açıklama, Sol oklu açıklama, Aşağı oklu açıklama, Yukarı oklu açıklama, Dört oklu açıklama, Not kâğıdı
- **Semboller ve çerçeveler** (`gen_symbols`, 22): Artı, Eksi, Çarpı, Bölü, Eşittir, Eşit değil, Onay işareti, Yasak işareti, Şimşek, Hilal, Güneş, Gülen yüz, Bulut, Kalp çerçeve, Dişli, Çerçeve, Eğimli çerçeve, Halka, Yay bloğu, Gözyaşı damlası, Küp, Silindir
- **Logo ve amblem** (`gen_logo`, 12): Yuvarlak rozet, Kalkan amblem, Altıgen amblem, Mühür, Uygulama simgesi, Defne dallı amblem, Monogram çerçevesi, Kurdeleli rozet, Kanatlı amblem, Yıldızlı daire, Halka, Etiket
- **Tipografi** (`gen_typography`, 13): Açılış tırnağı, Kapanış tırnağı, Elmaslı ayraç, Noktalı ayraç, Kıvrımlı süsleme, Yay parantez çerçevesi, Köşeli parantez çerçevesi, Kuyruklu alt çizgi, Çift çizgili yazı çerçevesi, Köşe süsü, Elmas madde imi, Yazı satır kılavuzu, Harf ızgarası

### 1.3 Var olan ama hiçbir çizim seçicisinde görünmeyen şekiller (140)

v64 K4'te Sanatsal ve Vektörel seçiciler sadeleştirilince aşağıdakiler yalnız alıştırma (challenge) ve eğitim ekranlarında kaldı; kullanıcı bunları tuvale şekil olarak ekleyemiyor.

- **Yardımcı: Portreler** (`sketch_portraits`, 10): Yüz (önden), Yüz (3/4 açı), Yüz (profil), Çocuk yüzü, Kafa kurgusu, Göz, Burun, Dudaklar, Kulak, Saç çizgileri
- **Yardımcı: İnsan** (`sketch_people`, 6): Vücut oranları (ayakta), Yürüyen insan, Koşan insan, Oturan insan, Çocuk oranları, El (açık)
- **Yardımcı: Taşıtlar** (`sketch_vehicles`, 10): Araba (yandan), Araba (önden), Spor araba, Otobüs, Kamyon, Bisiklet, Motosiklet, Uçak, Yelkenli, Tren
- **Yardımcı: Yapılar** (`sketch_buildings`, 10): Ev, İki katlı ev, Ev (perspektif), Apartman, Gökdelen, Dükkan, Ambar, Kale kulesi, Deniz feneri, Köprü
- **Yardımcı: Doğa** (`sketch_nature`, 12): Bulut, Bulutlar, Güneş, Ay ve yıldızlar, Ağaç, Çam ağacı, Palmiye, Çalı, Çimen, Çiçek, Dağlar, Yaprak
- **Yardımcı: Hayvanlar** (`sketch_animals`, 10): Kedi, Köpek, Kuş, Balık, At, Tavşan, Kelebek, Baykuş, Kaplumbağa, Fil
- **Yardımcı: Meyveler** (`sketch_fruits`, 10): Elma, Armut, Muz, Çilek, Üzüm, Portakal, Kiraz, Karpuz dilimi, Limon, Ananas
- **Yardımcı: Sebzeler** (`sketch_vegetables`, 10): Havuç, Domates, Patlıcan, Biber, Mısır, Brokoli, Soğan, Patates, Salatalık, Mantar
- **Yardımcı: Ev eşyaları** (`sketch_household`, 12): Sandalye, Masa, Abajur, Kupa, Çaydanlık, Kitaplar, Duvar saati, Kanepe, Vazo ve çiçekler, Yatak, Şişe ve bardak, Saksı bitkisi
- **Alıştırma: Temel alıştırmalar** (`practice_basics`, 6): Düz çizgiler, Işınsal çizgiler, Elips tüneli, Spiral, Dalga ritmi, Tarama ve ton skalası
- **Alıştırma: Desenler ve motifler** (`practice_patterns`, 7): Mandala, Petek deseni, Balık pulu deseni, Sekiz kollu yıldız, On iki kollu yıldız, Lale motifi, Rumi motifi
- **Alıştırma: Hacim ve konular** (`practice_subjects`, 10): Tek kaçış noktalı küp, İki kaçış noktalı kutu, Küre ve gölgesi, Silindir, Göz, Yüz oranları, Damarlı yaprak, Gül, Kubbe silueti, Fincan
- **Efekt: Aksiyon** (`fx_action`, 7): Hız çizgileri, Darbe, Çarpışma, Patlama, Parçalanma, Toz bulutu, Yumruk hareket izi
- **Efekt: Büyü ve enerji** (`fx_magic`, 7): Şimşek, Alev, Buz, Enerji aurası, Büyü çemberi, Işık huzmesi, Portal parıltısı
- **Efekt: Duygu** (`fx_emotion`, 6): Kalpler, Gözyaşları, Ter damlaları, Öfke işareti, Şaşkınlık çizgileri, Titreme çizgileri
- **Efekt: Atmosfer** (`fx_atmosphere`, 7): Yağmur, Kar, Sis, Duman, Kıvılcımlar, Parlama, Noktacık dokusu

### 1.4 Çocuk modu (KIDS) — 10 kategori, 86 şekil

- **Hayvanlar** (`kids_animals`, 9): Kedi, Köpek, Tavşan, Aslan, Fil, İnek, Civciv, Baykuş, Dinozor
- **Deniz** (`kids_sea`, 7): Balık, Ahtapot, Balina, Yengeç, Deniz yıldızı, Denizanası, Kaplumbağa
- **Taşıtlar** (`kids_vehicles`, 7): Araba, Otobüs, Tren, Uçak, Yelkenli, Helikopter, Traktör
- **Meyve ve yiyecek** (`kids_food`, 7): Elma, Muz, Çilek, Karpuz, Üzüm, Dondurma, Kek
- **Doğa ve gökyüzü** (`kids_nature`, 7): Güneş, Gökkuşağı, Çiçek, Ağaç, Mantar, Kelebek, Uğur böceği
- **Uzay** (`kids_space`, 6): Roket, Gezegen, Ay, Uçan daire, Astronot, Dünya
- **Oyuncak ve eşyalar** (`kids_toys`, 7): Oyuncak ayı, Top, Uçurtma, Balonlar, Robot, Ev, Şemsiye
- **Çizgi film karakterleri** (`kids_characters`, 14): Yavru ejderha, Prenses, Şövalye, Korsan, Sevimli uzaylı, Süper kahraman çocuk, Peri, Büyücü, Deniz kızı, Tek boynuzlu at, Sevimli canavar, Sevimli hayalet, Yumurtadan çıkan dinozor, Kurbağa prens
- **Masal ve macera yerleri** (`kids_places`, 11): Şato, Korsan gemisi, Ağaç ev, Şeker ev, Ahır, İglo, Sirk çadırı, Deniz feneri, Orman kulübesi, Ejderha mağarası, Uzay istasyonu
- **Sihirli nesneler** (`kids_magic`, 11): Sihirli değnek, Taç, Hazine sandığı, Kalkan ve kılıç, Uçan halı, Teleskop, İksir şişesi, Sihirli lamba, Hazine haritası, Büyü kitabı, Pusula

### 1.5 Not alma (NOTES) — yerleşik + grafik + fen, 303 kütüphane şekli

- Yerleşik: çizgi/açı 6, düzlem 22, cisim 12+, grafik 10 ve hazır fonksiyon eğrileri.
- **Fizik** (`sci_physics`, 30): Düz aynada yansıma, Yakınsak mercek, Iraksak mercek, Prizmada ışığın ayrışması, Eğik düzlem, Serbest cisim diyagramı, Basit sarkaç, Yay–kütle sistemi, Sabit makara, Hareketli makara (palanga), Kaldıraç, Çubuk mıknatıs ve alan çizgileri, Basit elektrik devresi, Pil (devre sembolü), Direnç (devre sembolü), Reosta (devre sembolü), Ampul (devre sembolü), Anahtar (devre sembolü), Ampermetre (devre sembolü), Voltmetre (devre sembolü), Kondansatör (devre sembolü), Enine dalga, Boyuna dalga, Eğik atış, Ohm yasası grafiği (V = I·R), Termometre, U borulu manometre, Kırılma (Snell yasası), Dairesel hareket, Vektör toplama
- **Fizik: mekanik** (`sci_phys_mech`, 13): Yükseklikten atış, Serbest düşme, Nehir ve kayık, Hareket grafikleri, Çarpışma ve momentum, Sürtünme kuvveti, Atwood makinesi, Eğik düzlem ve makara, Bileşke kuvvet, Palanga, Kaldıraç türleri, Seri ve paralel yaylar, Basit harmonik hareketin enerjisi
- **Fizik: enerji, akışkan ve ısı** (`sci_phys_matter`, 25): Asansörde görünür ağırlık, Enerji korunumu rampası, Kuvvet–yol grafiği ve iş, Tahterevalli ve tork, Dişli çarklar ve kasnak, Çıkrık, Açısal momentumun korunması, Kütle çekim yasası, Kepler yasaları, Uydu yörüngesi ve kaçış hızı, Yüzme, batma ve kaldırma kuvveti, Katı basıncı, Sıvı basıncı, Hidrolik kaldıraç (Pascal ilkesi), Torricelli deneyi, Bernoulli ilkesi (daralan boru), Kaptan fışkıran su, Bileşik kaplar, Isıl genleşme, Isının yayılması, Isı alışverişi ve denge sıcaklığı, Isı ve hâl değişimi grafiği, İdeal gaz ve piston, Basınç–hacim diyagramı, Carnot çevrimi
- **Fizik: elektrik ve manyetizma** (`sci_phys_elec`, 22): Dirençlerin akım–gerilim grafiği, Direnç devresi kurucu, Kirchhoff kuralları (iki halkalı devre), İç dirençli piller, Gerilim bölücü ve Wheatstone köprüsü, Kondansatörlerin bağlanması, Paralel levhalar ve elektrik alan, RC devresi: dolma ve boşalma, RLC devresi ve rezonans, Alternatif akım ve fazör, Transformatör, Diyotla doğrultma, Transistör: anahtar ve yükselteç, Mantık kapıları, Akımın manyetik alanı, Manyetik kuvvet, Elektromanyetik indüksiyon, Elektrik motoru ve jeneratör, Coulomb kuvveti ve elektrik alan çizgileri, Elektroskop ve topraklama, Faraday kafesi, Ev tesisatı ve enerji tüketimi
- **Fizik: dalga, optik ve modern** (`sci_phys_wave`, 24): İki dalganın girişimi, Duran dalga ve harmonikler, Ses dalgası, Doppler olayı, Dalga leğeninde yansıma ve kırılma, Kırınım ve çift yarıkta girişim, Polarizasyon, Gölge ve yarı gölge, Çukur ve tümsek ayna, Teleskop (iki mercekli sistem), Mikroskobun ışın yolu, Göz kusurları ve düzeltici mercek, Fiber optik, Renk karışımı, Fotoelektrik olay, Hidrojenin enerji seviyeleri, Yarı ömür ve radyoaktif bozunma, Alfa, beta ve gama ışınlarının girginliği, Zaman genişlemesi ve boy kısalması, Kumpas (verniye) okuma, Mikrometre okuma, Dinamometre, Eşit kollu terazi, Ampermetre ve voltmetre okuma
- **Kimya** (`sci_chemistry`, 33): Beherglas, Erlenmeyer, Deney tüpü ve tüplük, Balon joje, Dereceli silindir, Büret ve titrasyon düzeneği, Bunsen beki, İspirto ocağı, Süzme (huni ve süzgeç kâğıdı), Ayırma hunisi, Damıtma düzeneği, Bohr atom modeli, Su molekülü (H₂O), Metan molekülü (CH₄), Benzen halkası (C₆H₆), NaCl kristal örgüsü, Periyodik tablo hücresi, pH çizelgesi, Molekül (formülden), Molekül modeli (3B), Kimyasal denklem, Periyodik tablo, Orbital kutu diyagramı, Lewis nokta simgesi, Propan (alkan), Eten (alken), Etanol (alkol), Asetik asit (karboksilli asit), Fenol (benzen türevi), Toluen (benzen türevi), Glisin (amino asit), Alanin (amino asit), Glikoz (C₆H₁₂O₆)
- **Kimya: konular** (`sci_chem_topics`, 27): Maddenin hâlleri (tanecik modeli), Suyun faz diyagramı, Çözünürlük ve sıcaklık, Derişim ve seyreltme, Karışımları ayırma, Alt kabuk enerji diyagramı, Kimyasal bağlar ve etkileşimler, Mol hesabı, Sınırlayıcı bileşen ve verim, Tepkime türleri, Tepkime enerji diyagramı, Tepkime hızı, Çarpışma teorisi, Maxwell–Boltzmann dağılımı, Denge ve Le Chatelier ilkesi, Titrasyon eğrisi, pH ölçeği ve indikatörler, Tampon çözelti, Galvanik pil, Elektroliz, Aktiflik sırası, Demirin paslanması, Gaz yasaları (Boyle, Charles, Gay-Lussac), Kısmi basınç ve difüzyon, Polimerleşme, Fonksiyonel gruplar, Laboratuvar kabı ve hacim okuma
- **Biyoloji & Tıp** (`sci_biology`, 19): Hayvan hücresi, Bitki hücresi, Mitokondri, Bakteri, Virüs (bakteriyofaj), Kan hücreleri, Nöron (sinir hücresi), DNA çift sarmalı, Kalp (kesit), Akciğerler ve soluk borusu, Göz (kesit), Diş (kesit), Böbrek (kesit), Beyin (loblar), Sindirim sistemi, İnsan iskeleti, Işık mikroskobu, Çiçeğin yapısı, Nüfus büyümesi (lojistik)
- **Biyoloji: hücre ve kalıtım** (`sci_bio_cell`, 11): Hücre zarından madde geçişi, Osmoz (plazmoliz, turgor, hemoliz), Mitoz ve mayoz, Organeller ve görevleri, Punnett karesi, Soyağacı, Kromozom, gen ve alel, DNA eşlenmesi, Protein sentezi, Kodon tablosu, Mutasyon türleri
- **Biyoloji: ekoloji, bitki ve mikrop** (`sci_bio_eco`, 15): Besin zinciri ve besin ağı, Ekolojik piramitler, Madde döngüleri, Av–avcı ilişkisi, Fotosentez ve solunum, Fotosentez hızı, Yaprağın yapısı ve stoma, Bitkide taşıma (kök, gövde), Tohum ve çimlenme, Tozlaşma ve döllenme, Antikor ve antijen, Bağışıklık yanıtı ve aşı, Bakteri büyüme eğrisi, Virüsün çoğalması (litik ve lizojenik), Mikroskopta büyütme ve ölçme
- **Biyoloji: insan sistemleri** (`sci_bio_body`, 16): Büyük ve küçük dolaşım, Soluk alıp verme, Alveolde gaz değişimi, Sindirim enzimleri, Enzim etkinliği (sıcaklık, pH), Villus ve emilim, Nefron, Refleks yayı, Sinaps, Endokrin bezler ve hormonlar, Eklem türleri, Kolun kasları ve kaldıraç, Kasın kasılması (sarkomer), Kulak, Deri (kesit), Dil ve burun
- **Uzay** (`sci_space`, 16): Güneş sistemi, Halkalı gezegen (Satürn), Güneş'in katmanları, Dünya'nın katmanları, Paralel ve meridyenler, Gece ve gündüz, Mevsimlerin oluşumu, Ay'ın evreleri, Güneş tutulması, Ay tutulması, Kuyruklu yıldız, Sarmal gökada, Büyükayı takımyıldızı, Roket, Yapay uydu, Teleskop
- **Geometri** (`sci_geometry`, 22): Üçgen (açılar ve kenarlar), Çember (yarıçap), Düzgün çokgen, Parabol (y = ax² + bx + c), Çemberin elemanları, Merkez açı ve çevre açı, Üçgenin iç teğet çemberi, Üçgenin çevrel çemberi, Pisagor bağıntısı, Benzer üçgenler, Temel orantı teoremi (Tales), Üçgende yükseklik, kenarortay, açıortay, Yamuk ve orta taban, Koni açınımı, Silindir açınımı, Kare piramit açınımı, Küp açınımı, Küre, Dikdörtgenler prizması, Kesik piramit, Düzgün sekizyüzlü, Düzgün onikiyüzlü

### 1.6 Çizgi roman

- Şekil kütüphanesi değil, `assets/comic` içinde 58 MB WebP: 50 arka plan, 693 karakter, 470 efekt, 476 nesne (ayrı raster sistem).

## 2. Bulgular

1. **Sanatsal çizim seçicisi dar:** yalnız 3 kategori ve yaklaşık 91 şekil var. Portre, insan, taşıt, yapı kurgu çizimleri (90 adet `sketch_*`) zaten çizili ve kaliteli, ama seçicide yok.
2. **Hiçbir kütüphane şekli parametreli değil** (723'ün 0'ı). Yıldızın kol sayısı, okun başı, köşe yarıçapı gibi ayarlar yalnız yerleşik 91 şekilde var.
3. **Vektörel çizimde ikon, infografik, arayüz taslağı, desen ve harita öğeleri yok.** Bunlar vektör tasarımda en çok aranan gruplardır.
4. **Arama yok gibi:** şekillerde etiket var, ama seçicide 170+ şekil kategori kaydırarak bulunuyor.
5. **Hazır çizimler tek parça:** `draw_*` şekilleri renkli bitmiş resim gibi duruyor. Çizgi ve dolgu ayrı katman olarak eklenemiyor, yani "boyamaya hazır" değil.
6. **Yeni şekil eklemek kod yazmak demek:** her şekil Kotlin üreteç fonksiyonu. SVG'den katalog üreten bir araç yok.

## 3. Genişletme listesi (önerilen yeni şekiller)

Öncelik: **Ö1** hemen (çizim gerektirmeyen ya da en çok aranan), **Ö2** sonraki sürüm, **Ö3** sonra. Sayılar yaklaşık.

### 3.1 Sanatsal çizim

**Ö1. Var olanı aç (çizim işi yok, yaklaşık 140 şekil):**
- "Çizim rehberleri" kategorisi: `sketch_*` 90 şekil, 9 alt başlık (Portre, İnsan, Hayvan, Taşıt, Yapı, Doğa, Meyve, Sebze, Ev eşyası).
- "Desen ve motif": `practice_patterns` 7 (Mandala, Petek, Pul, 8 ve 12 kollu yıldız, Lale, Rumi).
- "Atmosfer": `fx_atmosphere` 7 (Yağmur, Kar, Sis, Duman, Kıvılcım, Parlama, Noktacık) ve `fx_magic`'ten Işık huzmesi, Alev.
- Hacim kurguları: `practice_subjects` (Tek/iki kaçış noktalı küp, Küre ve gölgesi, Silindir, Gül, Fincan).

**Ö1. Yeni kurgu rehberleri (yaklaşık 45):**
- Figür: jest pozları 8 (ayakta, oturan, koşan, zıplayan, eğilen, uzanan, dönen, nesne taşıyan); kutu manken 6 poz; el pozları 6 (yumruk, işaret eden, tutan, rahat, yazan, açık avuç); ayak 3 (önden, yandan, 3/4).
- Baş: Loomis kafa açıları 6 (yukarı, aşağı, 3/4 yukarı, 3/4 aşağı, arkadan, tam profil); yüz ifadeleri 8 (gülen, üzgün, kızgın, şaşkın, korkmuş, tiksinen, düşünceli, göz kırpan); saç biçimleri 6.
- Giysi kıvrımları: 7 temel kıvrım (boru, zikzak, sarmal, yarım kilit, sarkık, düşen, durgun).

**Ö2. Perspektif ve kompozisyon (yaklaşık 16):**
- Üç kaçış noktalı ızgara, eğrisel (balık gözü) ızgara, izometrik ızgara, 1 kaçış noktalı oda, 2 kaçış noktalı sokak, perspektifte merdiven, elips şablonları (15°, 30°, 45°, 60°).
- Altın oran ızgarası, dinamik simetri, çapraz ızgara, L, S ve üçgen kompozisyon kılavuzları.

**Ö2. Işık, ton ve renk (yaklaşık 6):** küp, silindir ve koni üzerinde ışık bölgeleri (ışık, yarı ton, öz gölge, yansıyan ışık, düşen gölge); 5 ve 9 basamaklı değer skalası; renk çemberi; sıcak-soğuk ölçeği.

**Ö2. Doğa (yaklaşık 25):** ağaç türleri (meşe, söğüt, huş, kavak, kiraz çiçeği, baobab); bulut türleri (kümülüs, stratüs, sirrüs, fırtına bulutu); çiçekler (gül, lale, papatya, orkide, nilüfer); yapraklar (çınar, meşe, eğrelti, palmiye); kaya ve taş kümeleri; su ve dalga (durgun su yansıması, köpüklü dalga); ufuk manzaraları (deniz, ova, dağ).

**Ö2. Natürmort ve nesneler (yaklaşık 20):** şişe, kase, drapeli kumaş, meyve tabağı, ayakkabı, çanta, şapka, gözlük, telefon, fotoğraf makinesi, keman, piyano tuşları, davul, tava, fincan takımı, saksı bitkileri, kitap açık ve kapalı, mum, anahtar.

**Ö3. Mimari (yaklaşık 12):** pencere ve kapı çeşitleri, kemer, sütun (Dor, İon, Korint), kubbe ve minare, çatı türleri, merdiven, cumba.

**Ö3. Hayvan yapısı (yaklaşık 8):** kedi, köpek, at, kuş, balık için basit şekillerden kurgu (daire, elips ve iskelet çizgileri).

### 3.2 Vektörel çizim

**Ö1. Parametreli temel şekiller (yaklaşık 15):** n kenarlı çokgen, n kollu yıldız (iç yarıçap ayarlı), yay, dilim, halka dilimi, yarım ve çeyrek daire, paralelkenar, yamuk, Arşimet ve logaritmik sarmal, sonsuzluk, organik leke, yuvarlak köşeli üçgen. Kaynağı yerleşik şekillerde zaten var, kütüphaneye parametre desteği eklenerek tek tip yapılır.

**Ö1. İkon seti (yaklaşık 60, çizgi ve dolgu iki biçim):** kişi, ev, ayar, arama, zil, takvim, konum, zarf, telefon, kilit, kalp, yıldız, paylaş, indir, yükle, kamera, resim, müzik, oynat ve durdur, sepet, etiket, grafik, saat, dünya, Wi‑Fi, pil, bulut, klasör, belge, kalem, çöp kutusu, artı ve eksi, onay, uyarı, bilgi, soru, ok yönleri ve benzerleri. Açık kaynak kümelerden uyarlanabilir: Lucide (ISC), Tabler ve Phosphor (MIT), Material Symbols (Apache 2.0). Lisans metni uygulamanın "Açık kaynak lisansları" ekranına eklenir. Marka logoları (Instagram, WhatsApp vb.) eklenmemeli, çünkü marka hakları var.

**Ö2. İnfografik (yaklaşık 15):** zaman çizelgesi, şerit adım okları, döngü diyagramı, piramit, huni, Venn (2 ve 3), 2x2 matris, organizasyon şeması, ilerleme çubuğu, gösterge (gauge), yüzde halkası, numaralı rozetler, karşılaştırma tablosu.

**Ö2. Arayüz taslağı (yaklaşık 12):** telefon ve tablet çerçevesi, tarayıcı penceresi, buton, kart, metin alanı, onay kutusu, anahtar (toggle), kaydırıcı, sekme çubuğu, gezinme çubuğu, modal pencere.

**Ö2. Diyagram eki (yaklaşık 12):** UML sınıf ve aktör, ER varlık, ağ öğeleri (sunucu, bulut, veri tabanı, kullanıcı, telefon, yönlendirici), BPMN olay ve geçit.

**Ö3. Desen karoları (yaklaşık 10):** çizgili, noktalı, kareli, zikzak, pul, girih (geometrik İslami), Memphis, kumaş dokuları. Dolgu desen sistemiyle (`PaperRepository`) birleştirilir.

**Ö3. Harita ve yön (yaklaşık 6):** pusula gülü, konum işareti, yol ve nehir, ağaç simgesi, dağ simgesi, ölçek çubuğu.

**Ö3. Süs ve çerçeve (yaklaşık 10):** köşe süsleri, ayraçlar, eski tarz etiketler, madalyon, kartuş.

### 3.3 Çocuk modu (yaklaşık 40, Ö3)

Meslekler (doktor, itfaiyeci, polis, aşçı, öğretmen, astronot), çiftlik (koyun, domuz, at, tavuk, ördek), böcekler (arı, karınca, salyangoz, tırtıl), dinozor türleri (T‑rex, triceratops, stegozor, uzun boyunlu), mevsimler ve bayramlar (kardan adam, şemsiye, kabak, hediye kutusu, fener), spor (futbol topu, basketbol, bisiklet), harfler ve rakamlar (boyama için kalın hatlı A–Z, 0–9).

### 3.4 Kaynak seçimi için veri

Google'ın **Quick, Draw!** veri kümesi (CC BY 4.0, 345 kategori, 50 milyon çizim) insanların en çok ve en kolay tanınır çizdiği nesneleri gösterir. Eksik nesneleri seçmek için bu 345 kategoriyle envanterin karşılaştırılması önerilir. Kurgu rehberleri için Loomis (baş ve el), Bridgman (figür) ve Hogarth (7 kıvrım türü) klasik çizim eğitimi kaynaklarıdır.

## 4. "Kullanılabilir halde" ölçütleri (her yeni şekil için)

1. **Kapalı bölgeler:** boya kovası ve dolgu için her alan kapalı yol olmalı.
2. **Katmanlı:** çizgi ve dolgu ayrı yol grupları. "Rehber" (ince, kesik, açık gri) ve "hazır çizim" (dolgulu) olmak üzere iki biçim seçilebilmeli.
3. **Parametre:** anlamlı olan yerde (kol sayısı, köşe, ok başı, kalınlık) tutamakla ayarlanabilir.
4. **Arama:** etiketler ve başlıklar 192 dile çevrilmiş olmalı (tools/i18n).
5. **Bütçe ve gömme:** şekil başına ortalama 3–4 KB (bugün 2,4 MB / yaklaşık 723 şekil); vektörü ve küçük resmi derlemede üretilip uygulamaya gömülür (plan H1, H3).
6. **Test:** sınır kutusu, yol sayısı ve kapalılık testi (`LibraryTest` benzeri), iOS'ta `ShapeLibraryTests`.

## 5. Geliştirme önerileri (şekil kütüphanesi için)

1. **Seçicide arama kutusu ve "Son kullanılanlar / Sık kullanılanlar"** sekmesi.
2. **SVG'den katalog aracı** (`tools/shape-import`): Inkscape veya Figma'da çizilen SVG, yol sadeleştirme (RDP) ve nicemleme ile `CatalogCodec` biçimine çevrilir. Böylece şekil eklemek kod yazmayı gerektirmez.
3. **Sunucudan yeni şekil paketleri:** `CatalogSyncer` zaten uzak vektörleri indiriyor. Yeni şekiller uygulama sürümü beklemeden paket olarak gönderilebilir (plan H2'deki parça parça indirme ile birlikte).
4. **Kütüphaneye parametre desteği:** `LibShape.param` alanı var ama hiç kullanılmıyor. Yerleşik `ShapeKind` şekilleri zamanla kütüphaneye taşınırsa Swift'teki ikinci kopya da kalkar.
5. **Mod bazlı kürasyon:** her modun seçicisi "Öne çıkanlar + arama + kategoriler" düzeninde olur. Sanatsal için rehberler, Vektörel için ikon ve infografik öne çıkar.
6. **Kullanım ölçümü:** hangi şeklin eklendiği (anonim sayaç) ölçülür, az kullanılanlar alta iner, aranıp bulunamayan kelimeler yeni şekil listesini besler.

## 6. Moda özel kullanım önerileri (Vektörel ve Sanatsal, 2027-01-01)

Aynı şekil iki modda farklı işe yarar. Vektörel çizimde şekil **düzenlenen bir tasarım nesnesi**dir, Sanatsal çizimde ise **üzerinden çizilen bir kılavuz ya da örnek**tir. Aşağıdakiler mevcut araçların üstüne kurulur. Bugün zaten olanlar: yol birleştirme, çıkarma, kesişim (`V56PathOps`), hizalama (`V56Arrange`), vektör şekillendirme araçları (genişlik, bükme, girdap vb.), yeniden renklendirme, perspektif ve izometrik kılavuzlar.

### 6.1 Vektörel çizim (Temel şekiller, çizgi ve oklar, blok oklar, yıldızlar, afişler, akış şeması, açıklama kutuları, semboller, logo, tipografi)

1. **Son stille ekleme:** yeni şekil, son kullanılan dolgu, kontur ve gölge ayarlarıyla gelir. Kategoriye göre hazır stil takımları da sunulur: düz, konturlu, gradyanlı, gölgeli.
2. **Yerleştirirken yakalama:** şekil sürüklenirken öbür şekillerin kenarlarına, merkezlerine ve eşit aralıklara yakalanır, ölçü ve açı etiketi gösterilir. Şekiller hizalama menüsüne gitmeden düzgün durur.
3. **İçine yazı alanı:** afiş, kurdele, konuşma kutusu, etiket, bilet, levha, rozet ve akış şeması kutularına dokunulunca yazı, şeklin iç alanına sığacak biçimde yazılır. Kavisli kurdelede yazı eğriyi izler.
4. **Yapışan bağlayıcılar:** akış şemasında ok ve bağlayıcılar şekillerin bağlantı noktalarına yapışır; şekil taşınınca ok da gider. Hızlı ekleme ile "sağa yeni kutu" düğmesi kutuyu ve oku birlikte ekler.
5. **Ayarlanabilir şekiller:** yıldızın kol sayısı ve iç yarıçapı, çokgenin kenar sayısı, köşe yuvarlaklığı, okun baş ve gövde kalınlığı, konuşma kutusunun kuyruk yeri tutamaklarla değişir (kütüphanedeki parametre desteği, bkz. 3.2 Ö1).
6. **Tek dokunuşla yola çevir:** hazır şekil düğümleriyle düzenlenebilir yola dönüşür. Yol birleştirme ile "ikon kurma tarifleri" sunulur (ör. daire + dikdörtgen çıkar = anahtar deliği).
7. **Tekrarla ve diz:** seçili şekil dairesel ya da doğrusal dizilir (rozet, mandala, gösterge çentikleri, ızgara ikon sayfası).
8. **Logo ve tipografi yardımları:** logo amblemi eklenince logo ızgarası kılavuzu açılır. Monogram çerçevesine yazılan harfler ortalanır. Tipografi süsleri seçili yazının boyutuna göre ölçeklenir.
9. **Kendi şekillerim:** seçili şekil ya da grup "Şekillerim"e kaydedilir ve başka tuvallerde yeniden kullanılır. İstenirse SVG ya da PNG olarak dışa aktarılır.
10. **Öne çıkanlar:** Vektörel seçicinin başında ikonlar, infografik öğeleri ve sosyal medya ölçülerine uygun afişler öne çıkar. Vektörel şablonlarla (plan U2) aynı konular seçilir.

### 6.2 Sanatsal çizim (Çizim yardımcıları, Doğa, Nesneler)

1. **Kılavuz ya da çizim olarak ekle:** şekil eklenirken iki seçenek sunulur. "Kılavuz" seçeneğinde şekil düşük saydamlıkta, kilitli ayrı bir katmana gelir ve üzerinden çizilir. "Çizim" seçeneğinde şekil çizimin parçası olur. Çizim yardımcılarında öntanımlı seçenek kılavuzdur.
2. **Fırçayla yeniden çiz:** hazır şeklin hatları seçili fırçayla (kurşun kalem, karakalem, mürekkep, suluboya) yeniden çizilir, hafif el titremesi eklenir. Şekil böylece vektör gibi değil elle çizilmiş gibi görünür.
3. **Adım adım göster:** hazır çizimler (doğa, hayvanlar, eşyalar, taşıtlar, yapılar) temel şekiller, hatlar ve ayrıntı olarak adımlara ayrılır. "Sonraki adım" düğmesiyle kullanıcı izleyerek çizer. Sanatsal şablonlardaki (plan U2) adım katmanlarıyla aynı yapı kullanılır.
4. **Perspektife oturt:** perspektif kılavuzu açıkken küp, silindir, ev ve kutu gibi şekiller kaçış noktalarına göre eğilerek yerleşir.
5. **Işık yönü:** ışık ve gölge küresi ile küp, küre, silindir ve koni için ışık yönü seçilir. Işık, yarı ton, öz gölge, yansıyan ışık ve düşen gölge bölgeleri kılavuz olarak çizilir (bkz. 3.1 Ö2).
6. **Pozlanan manken:** figür iskeleti ve el iskeleti eklemlerinden sürüklenerek pozlandırılır.
7. **Boyama sayfası olarak ekle:** şeklin kapalı alanları boya kovası ve doku fırçalarıyla boyanacak biçimde, hatlar kilitli üst katmanda gelir.
8. **Sahne derinliği:** doğa öğeleri (dağ, tepe, ağaç, bulut) ön, orta ve arka plana göre ölçek, saydamlık ve renk soğukluğu alarak yerleşir (atmosferik perspektif).
9. **Her eklemede biraz farklı:** ağaç, çiçek, bulut, kaya ve çimen her eklenişte küçük rastgele farklarla gelir, böylece sahne tekdüze görünmez.
10. **Simetri ekseni:** kelebek, çiçek ve yaprak gibi simetrik şekiller eklenince istenirse ayna çizimi o şeklin ekseniyle açılır.
11. **Gizli şekilleri aç:** bugün hiçbir seçicide görünmeyen 140 şekil (`sketch_*` çizim rehberleri, `practice_*` desen ve kurgu, `fx_*` atmosfer) Sanatsal seçicide açılır (3.1 Ö1). Çizim işi gerektirmez.
