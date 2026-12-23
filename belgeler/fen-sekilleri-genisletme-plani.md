# Fen şekilleri genişletme planı (Kimya, Fizik, Biyoloji)

Tarih: 9 Aralık 2026. Canlı belge: https://claude.ai/artifact/Sgsan7yk4fLaaDXrYvcmUz (bu dosya o belgenin 9 Aralık 2026 23:45 kopyasıdır; güncel hali belgededir).
Durum: plan, kodlama Ahmet'in onayını bekliyor. Kod tabanı: v63 (1.16.4), PC `android\` = magaza `ios/v63` dc83de4.

Bölümler: 1) Kimya (genel kurallar ve Madde 1–8), 2) Fizik şekilleri (F1–F9), 3) Biyoloji (B1–B8).

## Molekül formülü desteği ve hata nedenleri — plan

Tarih: 9 Aralık 2026 · Kapsam: Android + iOS (aynı kimya motoru, iki platformda aynı kural) · Kod tabanı: v63 (1.16.4), PC'deki `android\` ile aynı

### Bugünkü durum (kısa)

- Formül `Chem.read()` ile sırayla şöyle okunuyor: bilinen ad → kapalı formül → yarı açık formül → SMILES. Okunan yapıdan 2B, iskelet ve 3B (VSEPR) çizim üretiliyor. Bu yüzden destek, hazır listedeki 90 molekülle sınırlı değil.
- Hata olursa motor `ChemError` (kod + tek bir metin argümanı) döndürüyor. Arayüz bunu `CODE:arg` dizgisinden geri çözüp tek satırlık genel bir ileti gösteriyor (`ParamControls.chemErrorText`, iOS'ta `ShapeEditControls.chemErrorText`). Örnekler: "Formül okunamadı", "Bilinmeyen element: Hg".
- Bugünkü iletilerin eksikleri:
  - Hatanın formülün **neresinde** olduğu söylenmiyor. Motor konumu (`pos`) biliyor ama arayüze iletilmiyor.
  - `[C@@H]` gibi kiral işaretler "Formül okunamadı" diye düşüyor. Asıl neden olan "stereokimya desteklenmiyor" söylenmiyor.
  - Hg, Sn, Pt gibi **gerçek** elementler "bilinmeyen element" diye gösteriliyor. Oysa bunlar gerçek elementler; sadece molekül motorunda yoklar.
  - Büyük moleküllerde sınır (40) söyleniyor ama girilen molekülün kaç ağır atom içerdiği söylenmiyor.
  - Değerlik hatasında hangi atomun kaç bağ yaptığı ve en çok kaç bağ yapabileceği söylenmiyor.
  - Okuma birden çok yolla denendiğinde kullanıcıya en son denenen yolun hatası gösteriliyor. Bu, asıl sorunu gizleyebiliyor (örneğin yarı açık formül olarak yazılan metne SMILES hatası gösterilmesi).
  - Kapalı formülden kurulan "örnek yapı"nın tek bir izomer olduğu açıkça anlatılmıyor.

* Molekül ve element üreten şekiller bugün şunlar:
  - 2B, formülden üretilen: `MoleculeModel` ("Molekül (formülden)", "Molekül modeli (3B)" ve 12 hazır molekül), `PeriodicCellModel` (periyodik tablo hücresi), `BohrAtomModel` (Bohr atom modeli).
  - 2B, sabit çizim: NaCl ve pH ölçeği.
  - 3B Çizim / 3B Şekillerim kataloğu: H₂O, CO₂, CH₄, NH₃, benzen, etanol, NaCl örgüsü. Bunlar formülden üretilmiyor, elle kurulmuş modeller (`Catalog3D`).

### Hedef

Molekül ve element üreten bütün şekillerde desteği olabildiğince genişletmek. Kullanıcı neredeyse her ders kitabı molekülünü, iyonu, tuzu, elementi ve tepkimeyi yazabilsin. Yazdığı şey çizilemiyorsa nedenini, yerini ve ne yapabileceğini görsün.

### Genel kural — ders şekilleri asla gelişmiş çizime yönlendirilmez

Kimya, fizik, biyoloji, geometri ve uzay gibi derslerle ilgili bütün şekiller (bu plandaki yeni şekiller dahil, parametreli ya da sabit) not sayfasında, olduğu yerde düzenlenir. Hiçbir durumda "Gelişmiş çizimde düzenle" penceresi açılmaz ve geçici gelişmiş tuvale geçilmez.

- Bugün not modunda bir şekil düzenlenmek istendiğinde v56 K9'daki yönlendirme (`editShapeElsewhere` → `V56ShapeRedirectDialog` → geçici şekil tuvali) devreye girebiliyor. Ders şekilleri (`sci.*` kimlikli ve parametreli tüm şekiller) bu yoldan tamamen çıkarılır; iOS'taki karşılığı da aynı şekilde.
- Bu şekillerin bütün düzenlemeleri (parametreler, formül metni, tutamaklar, etiket seçimi, renk, canlandırma ayarları, hata önerileri) not sayfasındaki düzenleme panelinde yapılır.
- Panelde olmayan bir değişiklik gerekirse (ör. serbest çizgiyle eklemek) şekil not sayfasında kalır; kullanıcı üstüne not kalemiyle çizer ya da şekli sıradan çizime çevirir ("Vektöre çevir" seçeneği, onay sorusuyla, parametreler kaybolacağı söylenerek), yine gelişmiş çizime gidilmez.
- Testler: ders şekline dokunup düzenle denildiğinde yönlendirme penceresinin hiç açılmadığını doğrulayan Android ve iOS testleri eklenir. Yeni eklenen her ders şekli bu kuralı otomatik alır.

### Genel kural — parametre adları açık ve okunur olur

Bugün düzenleme panelindeki sürgülerde yalnızca simge görünüyor (ör. "v = 20 m/s", "do = 25 cm", "Pm = 0 N", "I\_max = 2 A"); tam ad (`ParamDef.title`) panelde yazılmıyor ve etiket tek satıra sığmazsa kesiliyor. Bu kural hem bugünkü hem plandaki yeni bütün şekillerde (kimya, fizik, biyoloji, geometri, uzay) geçerlidir.

- **Her alanda tam ad:** "İlk hız (v): 20 m/s", "Cismin merceğe uzaklığı (do): 25 cm". Ad önce, simge parantez içinde, birim değerin yanında. Hesaplanan değerler de aynı biçimde ("Menzil (R): 33,4 m").
- **Anlaşılmaz kısaltma yok:** "do, di, Pm, I\_max, A, k, μ" gibi tek başına anlamı olmayan harfler etiket olarak kullanılmaz. Aynı harf farklı şeyler için kullanılmışsa (dalgada k = dalga sayısı, yayda k = yay sabiti) ad bunu ayırır. Ders kitabındaki standart simge formüllerde ve çizim üzerindeki etikette kalır.
- **Kısa açıklama:** her parametrenin yanında "?" simgesi; dokununca bir cümlelik açıklama ve geçerli aralık (ör. "Atma anındaki hız. 1–100 m/s").
- **9 dilde ad:** her parametre ve hesaplanan değerin adı 9 dile çevrilir; çeviri eksikse şekil tamam sayılmaz.
- **Çizim üzerindeki etiket:** şekil başına "Simgeler / Adlar / İkisi" seçeneği (varsayılan: simge, çünkü ders defterine benzer).
- **Bugünkü şekillerin elden geçirilmesi:** 12 fizik, 5 geometri ve 3 kimya parametreli şeklinin bütün ad, simge ve birimleri bu kurala göre gözden geçirilip düzeltilir (ilk teslimde).

**Ad sığmazsa arayüz ona göre düzenlenir (kesmek yok):**

- Etiket uzunsa sürgünün üstüne ayrı satıra geçer, gerekirse 2 satıra kayar; "…" ile kesme yapılmaz.
- Yazı boyutu en fazla bir kademe küçülür; daha küçük yazı kullanılmaz, onun yerine yerleşim değişir.
- Dar ekranda ya da çok parametreli şekilde alanlar tek sütuna iner, panel kaydırılabilir olur; tablette ve yatay ekranda iki sütun ve daha geniş panel.
- Değer kutusu ve birim etiketin sığmaması yüzünden ezilmez; dokunma alanı en az 48 dp / 44 pt kalır.
- Sistem yazı boyutu büyütülmüşken de (erişilebilirlik) aynı kurallar çalışır.
- **Testler:** her şekil için 9 dilde, küçük telefon, büyük yazı boyutu ve tablette ekran görüntüsü testi; kesilmiş etiket ya da üst üste binen yazı bulunursa test başarısız olur. Android `ParamControls` ve iOS `ShapeEditControls` birlikte düzenlenir.

### Madde 1 — Hatanın asıl nedenini kullanıcıya söyleme (öncelikli)

**Amaç:** Bir molekül, element ya da denklem üretilemediğinde kullanıcı üç şeyi görsün: **neden** üretilmediğini, girdinin **neresinde** sorun olduğunu ve **ne yapabileceğini**. Madde 2–7'de eklenen her yeni girdi türü (iyon, izotop, ad, denklem…) bu hata sisteminin içinde olacak.

#### 1.1 Motor (core:content `science/chem`, iOS `Core/Content/Science/Chem`)

- `ChemError` yapılandırılmış hale gelsin. İçinde şunlar olsun: `code`, `args`, `span` (girdide başlangıç–bitiş), `atomIndex`, `hint` (öneri), `readAs` (hangi okuma yoluyla okunduğu).
- Hata kodları:
  - `UNSUPPORTED_ELEMENT` (gerçek element, ama bu şekilde henüz desteklenmiyor)
  - `UNKNOWN_SYMBOL` (element değil; en yakın öneri verilir: "CL" → "Cl", "co" → "Co / CO")
  - `TOO_LARGE` (girilen ve izin verilen sayı birlikte)
  - `VALENCE` (atom, sırası, yaptığı bağ sayısı, izin verilen değerlikler)
  - `HYDROGEN_COUNT` (doymamışlık hesabıyla)
  - `SYNTAX` (karakter ve konumu)
  - `PARENTHESIS`, `RING` (açık kalan yerin konumu)
  - `IONIC` (eşleşmeyen iyon)
  - `CHARGE` (iyonun yükü yapıyla uyuşmuyor)
  - `UNKNOWN_NAME` (ad tanınmadı; benzer adlar önerilir)
  - `EQUATION_UNBALANCED` (denklem denkleşmiyor; hangi elementin fazla ya da eksik olduğu söylenir)
  - `EQUATION_IMPOSSIBLE` (katsayı bulunamadı)
  - `ISOTOPE` (geçersiz kütle numarası)
- Okuma yolu seçimi: bütün denemelerin hataları toplansın. Kullanıcıya girdinin görünüşüne göre en olası yolun hatası gösterilsin; eşitlikte en ileri konuma kadar okuyabilen yol seçilsin.
- Uyarılar (çizim yapılır ama not düşülür):
  - kapalı formülden kurulan örnek izomer
  - yok sayılan işaretler
  - yaklaşık 3B yerleşim
  - büyük molekülde sadeleştirilmiş görünüm

#### 1.2 Arayüz (Android `ParamControls.kt`, iOS `ShapeEditControls.swift`)

- Formül alanının altında hata kutusu: neden (başlık), kısa açıklama, girdinin sorunlu kısmının altı kırmızıyla çizilmiş hali ve "Şunu deneyin" önerisi (dokununca alana yazılır).
- Uyarılar sarı bilgi satırı olarak gösterilsin; şekil çizilmeye devam eder.
- "Neler destekleniyor?" penceresi: yazım biçimleri, element kapsamı, sınırlar ve örnekler. Bu pencere her şekil türü için ayrı olsun (molekül, element, denklem).
- Hatalı girdi uygulanmasın; son geçerli çizim kalsın.

#### 1.3 Metinler ve testler

- Bütün iletiler 9 dilde olacak (tr, en, ar, hi, ja, kk, ko, ru, zh-Hans).
- Her hata kodu için birim testleri.
- Android ve iOS'un aynı girdiye aynı kodu ve konumu verdiği `tools/sci-parity` aracıyla doğrulanacak.

#### 1.4 Aynı hata geri bildirimi bütün şekillerde (kimya, fizik, biyoloji, geometri, dışa aktarma)

Madde 1'deki sistem yalnızca molekül için değil, planda geçen ve uygulamada olan **bütün parametreli şekiller ve yeni araçlar** için ortak altyapı olur. Bugünkü `ParamError` (geometri/fizik) ve `ChemError` tek bir yapıda birleşir: kod, açıklama değişkenleri, sorunun yeri, öneri, uyarı ya da hata düzeyi.

**Her hata kutusunda:**

- **Ne oldu:** tek cümlelik asıl neden ("bir şey ters gitti" değil).
- **Nerede:** formül metninde altı çizili yer, ilgili sürgü ya da alan kırmızı çerçeveli, çizimde sorunlu parça (atom, kol, bağlantı, organel) vurgulu.
- **Neden:** "Neden?" ile açılan kısa kural ya da formül (ör. "1/f = 1/do + 1/di; do = f iken 1/di = 0").
- **Ne yapabilirim:** dokununca uygulanan öneri (en yakın geçerli değer, doğru yazım, eksik bağlantıyı ekle).
- **Uyarı ve hata ayrımı:** çizilebilen ama gerçekçi olmayan durumlar çizilir ve sarı uyarı gösterilir; çizilemeyenler kırmızı hata olur ve son geçerli hali ekranda kalır.
- Birim uyuşmazlığı, aralık dışı değer (sınırın nedeniyle), birbiriyle çelişen değerler, formül metninde sözdizimi hatası (konumuyla) her yerde aynı biçimde söylenir.

**Alan alan örnekler:**

- **Kimya (Madde 2–8):** bilinmeyen element ya da ad, değerlik aşımı (hangi atom, kaç bağ), denkleştirilemeyen denklem ve nedeni, yük dengesizliği, sınırlayıcı bileşen hesabında eksik veri, geçersiz derişim (çözünürlük sınırını aşıyor), pil için aynı elektrot seçimi.
- **Fizik (F1–F9):** "μ ≥ tanθ: blok kaymaz", "do = f: görüntü sonsuzda", "Bu açı ve hızla cisim yere ulaşmaz", kritik açının üstünde kırılma olmaz (tam yansıma), devre kurucuda kısa devre / açık devre / paralel bağlı ampermetre / seri bağlı voltmetre, transformatörde doğru akım, kaldıraçta dengesiz yük.
- **Biyoloji (B1–B8):** Punnett'te geçersiz genotip yazımı (ör. "Aab"), DNA dizisinde A/T/G/C dışı harf ve yeri, okuma çerçevesi 3'ün katı değil, başlangıç ya da bitir kodonu yok, soyağacında kalıtım tipiyle çelişen birey, enerji piramidinde %10 kuralıyla uyuşmayan değer, besin ağında bağlantısız canlı.
- **Geometri ve grafikler:** üçgen eşitsizliği (hangi kenar çok uzun), açılar toplamı 180° değil, parabolde a = 0, elle çizilen eğri şekle uymuyor (neden: çok az nokta / orijinden geçmiyor).
- **Canlandırma ve GIF dışa aktarma (F1, F7):** sayfada canlandırılmış şekil yok, süre çok uzun ya da dosya çok büyük olacak (tahmini boyutla), bellek yetersiz, kodlama hatası; her birinde öneri (süreyi kısalt, boyutu 480 px yap, MP4 seç).

**Altyapı:** her hata kodu için 9 dilde metin, her kod için birim testi, Android–iOS aynılığı `sci-parity` aracıyla denetlenir. Yeni bir şekil eklenirken hata kodları ve önerileri tanımlanmadan şekil tamam sayılmaz.

### Madde 2 — Okuma kapsamını genişletme (molekül girdisi)

- **Stereokimya:**
  - `@`/`@@` (kiral merkez) ve `/`, `\` (cis/trans) okunsun, yapıda saklansın.
  - Çizimde kama/kesikli bağ, E/Z ve R/S etiketi gösterilsin (Madde 3).
  - İlk adımda en azından hata vermesin.
- **İyonlar ve tuzlar:**
  - Yüklü formüller: `NH4+`, `SO4^2-`, `[Fe(CN)6]4-`.
  - Çok parçalı tuzlar: `NaCl`, `CaCO3`, `CuSO4·5H2O` (kristal suyu).
  - Bilinen çok atomlu iyon tablosu (sülfat, nitrat, fosfat, amonyum, asetat…).
- **İzotoplar:** `[13C]`, `D2O`, `C-14` yazımı okunsun, kütle hesabına katılsın.
- **Adla girdi:**
  - Bilinen ad listesi (Madde 7) 9 dilde aransın.
  - Basit IUPAC adlarından yapı kurulsun: düz ve dallı alkan, alken, alkin, alkol, aldehit, keton, karboksilli asit, ester, amin, halojenür. Örnekler: "2-metilpropan", "but-2-en", "propan-2-ol", "etil asetat".
- **Element kapsamı:**
  - Molekül motoru 27 elementten periyodik tablodaki 118 elementin hepsine çıksın.
  - Değerlik, yarıçap ve renk bilinmeyen elementlerde periyodik tablodan türetilen varsayılan değerler kullanılsın.
  - Organometalik/koordinasyon bileşiklerinde basit merkez atom + ligand çizimi yapılsın. Olmuyorsa Madde 1'in iletisiyle söylensin.
- **Boyut sınırı:**
  - 40 olan ağır atom sınırı ölçümle 100–150'ye çıksın.
  - Daha büyük girdilerde sadeleştirilmiş görünüm (iskelet) kullanılsın, uyarı verilsin.
  - `Layout2D`/`Embed3D` sonuçları formül başına önbellekte tutulsun.

### Madde 3 — Molekül görünümlerini genişletme (2B şekil)

- Bugünkü 4 görünüme (açık, yoğun, iskelet, top-çubuk) şunlar eklensin:
  - **Lewis yapısı:** bağ çizgileri, yalın çift noktaları, formal yükler.
  - **Kama-kesikli (stereo) gösterim.**
  - **Dolu küre (CPK):** van der Waals yarıçaplarıyla.
  - **Tel kafes.**
  - **Fischer, Haworth ve Newman** izdüşümleri (şekerler ve basit zincirler için).
- İsteğe bağlı açılır bilgi katmanları:
  - atom numaraları
  - fonksiyonel grupların renkli vurgusu
  - VSEPR geometri adı ve bağ açıları ("üçgen piramit, 107°")
  - kısmi yük / polarite okları
  - molar kütle ve kütlece yüzde bileşim
  - kapalı formül / Hill formülü
- Köşedeki yazıda ad, formül ve kütleye ek olarak yük, izotop ve uyarı notu da gösterilsin.

### Madde 4 — Formülden gerçek 3B model

- 3B Çizim ve 3B Şekillerim'e "Molekül (formülden)" eklensin. Formül yazılır, `Embed3D` konumlarından dönebilen gerçek bir 3B model (küreler + silindir bağlar, çift/üçlü bağlar paralel silindir) kurulur. 2B şekildeki gibi sadece izdüşüm değil.
- Model türleri: top-çubuk, dolu küre, tel kafes.
- Katalogdaki elle kurulmuş moleküller (H₂O, CO₂, CH₄, NH₃, benzen, etanol) bu üreticiye bağlansın. Böylece yeni bir molekül eklemek tek satır olur.
- Kristal örgüleri: NaCl, CsCl, elmas, grafit, metal örgüleri (bcc/fcc/hcp) için parametreli üretici.
- İsteğe bağlı: halkalı moleküllerde (sikloheksan sandalye ve kayık) basit bir kuvvet alanıyla daha gerçekçi yerleşim. Yaklaşık kaldığı durumlarda uyarı verilsin.

### Madde 5 — Element şekillerini genişletme

- **Periyodik tablo hücresi:** gösterilecek bilgiler seçilebilsin:
  - elektron dizilimi (`[Ne] 3s¹`)
  - elektronegatiflik
  - yaygın yükseltgenme basamakları
  - erime ve kaynama noktası, yoğunluk
  - grup/periyot/blok
  - keşif yılı
- **Yeni element şekilleri:**
  - orbital kutu diyagramı (Hund ve Pauli kurallarıyla)
  - Lewis nokta simgesi
  - elektron dizilimi yazısı
  - kabuk/alt kabuk enerji diyagramı
- **Tam periyodik tablo şekli:**
  - 118 hücre
  - seçilen elementi, grubu, periyodu ya da bloğu vurgulama
  - özellik ısı haritası (elektronegatiflik, atom yarıçapı, iyonlaşma enerjisi…)
- **İyon ve izotop girdisi:** "Na+", "O2-", "Fe3+", "C-14", "²³⁵U". Bohr modeli ve hücre elektron, proton ve nötron sayısını buna göre değiştirsin.
- **Ad desteği:** Element adları 9 dilde yazılıp aranabilsin. Bugün Türkçe ad ve sembol tanınıyor.

### Madde 6 — Kimyasal denklem şekli (yeni)

- Yazım: `CH4 + O2 -> CO2 + H2O` (→, ⇌, durum işaretleri (s), (l), (g), (aq), koşul yazısı ok üstünde).
- Otomatik denkleştirme: katsayıların bulunması. Kullanıcının yazdığı katsayıların denetlenmesi (kütle ve yük korunumu).
- Görünümler:
  - yalnız formüller
  - formül + molekül çizimleri
  - iyonik ve net iyonik denklem
- Hatalar Madde 1'deki kodlarla gösterilsin: hangi elementin dengesiz olduğu, hangi tarafta kaç atom bulunduğu.

### Madde 7 — Bilinen molekül veritabanı ve izomer seçimi

- Bilinen molekül tablosu 90'dan birkaç yüze çıksın:
  - 20 amino asit
  - nükleobazlar
  - yaygın şekerler, yağ asitleri
  - ders kitabı ilaçları (aspirin, parasetamol, kafein)
  - laboratuvar çözücüleri ve reaktifleri
  - yaygın iyonlar
- Adlar 9 dilde olsun.
- Kapalı formülde, bilinen tabloda olmayanlar için "Başka yapı" düğmesi: değerlik kurallarına uyan sonraki izomer çizilsin. Bilinen izomerler listeden seçilebilsin (bütanol / dietil eter, propanal / aseton…).

### Madde 8 — Temel kimya konuları için yeni şekiller

Hepsi parametreli olur; Madde 1'deki hata sistemini, fizik sekmesindeki canlandırmayı (F1, F6) ve sayfa GIF dışa aktarımını (F7) kullanır.

- **Maddenin halleri:** katı/sıvı/gaz tanecik modeli (sıcaklığa göre tanecik hızı, canlanır), hal değişimi ısıtma eğrisi, faz diyagramı (üçlü nokta, kritik nokta).
- **Karışımlar ve ayırma:** çözünürlük–sıcaklık grafiği, derişim hesabı (molarite, kütlece/hacimce yüzde, ppm), seyreltme; kromatografi, kristallendirme, mıknatısla ve yoğunlukla ayırma.
- **Atom ve bağlar:** iyonik bağ oluşumu (elektron aktarımı) ve kovalent bağ (elektron paylaşımı) canlanır; metalik bağ (elektron denizi); molekül arası etkileşimler (hidrojen bağı, dipol–dipol, London).
- **Tepkimeler:** tepkime türleri (yanma, çökelme, nötrleşme, redoks, sentez/analiz), mol–kütle–hacim–tanecik hesabı, sınırlayıcı bileşen, verim. Madde 6'daki denklem şekline bağlanır.
- **Enerji ve hız:** ekzotermik/endotermik potansiyel enerji diyagramı, aktivasyon enerjisi ve katalizör etkisi, hız–derişim ve hız–sıcaklık grafiği, çarpışma teorisi (canlanır), Maxwell–Boltzmann dağılımı.
- **Kimyasal denge:** Le Chatelier (sıcaklık, basınç, derişim değişince dengenin kayması, canlanır), Kc/Kp hesabı, derişim–zaman grafiği.
- **Asit–baz:** titrasyon eğrisi (güçlü/zayıf, eşdeğerlik noktası), parametreli pH ölçeği ve indikatör renkleri, tampon çözelti; mevcut pH çizelgesi ve titrasyon düzeneği parametreliye çevrilir.
- **Elektrokimya:** galvanik pil (Daniell; elektrotlar ve tuz köprüsü seçilebilir, pil gerilimi hesaplanır), elektroliz (su, erimiş tuz), aktiflik sırası, korozyon.
- **Gazlar:** Boyle, Charles ve Gay‑Lussac düzenekleri (piston, canlanır), ideal gaz denklemi, kısmi basınç ve difüzyon (Graham).
- **Organik:** fonksiyonel gruplar tablosu, izomer karşılaştırması, polimerleşme (monomer → polimer, canlanır). Madde 3 ve 7 ile birleşir.
- **Laboratuvar araçları:** mevcut 13 düzenek parametreliye çevrilir (sıvı seviyesi, renk, ölçek okuma, ısıtma durumu).

### Kapsam dışı

- Tam bir kimya yazılımı düzeyinde konformasyon araması ve kuantum hesapları.
- Büyük biyomoleküllerin (proteinler, DNA) atom atom çizimi. Bunlar için sadeleştirilmiş şema şekilleri ayrı bir iş olabilir.

### Sıra ve teslim

1. **Madde 1** (hata nedenleri) ve **Madde 2**'nin ilk adımı (stereo işaretlerinin hata vermemesi, 118 element, atom sınırı). Bunlar en hızlı kazanç.
2. **Madde 2**'nin kalanı (iyon, izotop, adla girdi) ve **Madde 7** (veritabanı).
3. **Madde 3** (yeni 2B görünümler) ve **Madde 5** (element şekilleri).
4. **Madde 4** (gerçek 3B model) ve **Madde 6** (denklem şekli).
5. Madde 8 (temel kimya konuları; önce maddenin halleri, bağlar, tepkime ve mol hesabı, asit–baz).

Her adım Android ve iOS'a birlikte, 9 dilde, testleriyle yapılacak. Sonunda imzalı APK/AAB ve Device Farm IPA verilecek. PC bağlıysa değişen dosyalar doğrudan PC klasörüne yazılacak (eskileri `_eski_v63\` altına yedeklenerek); bağlı değilse değişen dosyalar zip olarak verilecek.

---

## Fizik şekilleri — genişletme planı

Bu sekme kimya planının devamıdır. Kimyadaki hata sistemi (Madde 1) fizik şekillerinde de aynen kullanılır. Her madde Android ve iOS'ta birlikte, 9 dilde yapılır.

### Bugünkü durum

Fizik kategorisinde 27 şekil var.

**Değiştirilebilen 12 şekil** (sürgü, formül metni, tutamak sürükleme; atış, dalga, yay ve Ohm'da elle çizilen eğriyi uydurma):

| Şekil | Parametreler | Hesaplananlar |
| --- | --- | --- |
| Eğik atış | v, θ, g | menzil, en büyük yükseklik, uçuş süresi |
| Dalga | A, k | dalga boyu λ |
| Yay | k, x | F = k·x |
| Sarkaç | L, θ, g | periyot T |
| Yakınsak / ıraksak mercek | f, do | di, büyütme |
| Eğik düzlem | θ, μ, m, g | ivme, normal kuvvet |
| Serbest cisim diyagramı | m, F, α, μ, g | G, N, sürtünme, ivme |
| Sabit makara | P, h | F, çekilen ip |
| Hareketli makara | P, Pm, h | F, çekilen ip |
| Kaldıraç | P, a, b | F |
| Ohm grafiği | R, I\_max | V |

**Sabit 15 şekil:** düz ayna, prizma, çubuk mıknatıs, basit devre, 8 devre sembolü (pil, direnç, reosta, ampul, anahtar, ampermetre, voltmetre, kondansatör), boyuna dalga, termometre, manometre.

### Gelişmiş hata geri bildirimi (F1–F9'un hepsinde)

Kimya sekmesindeki 1.4'te anlatılan ortak sistem bu sekmedeki her şekil ve araç için geçerlidir: asıl neden, sorunun yeri (formül metninde altı çizili, sürgü ya da çizim parçası vurgulu), "Neden?" ile kural/formül, dokununca uygulanan öneri, uyarı (çizilir) ve hata (çizilmez) ayrımı. Örnekler: "μ ≥ tanθ: blok kaymaz", "do = f: görüntü sonsuzda", kritik açının üstünde tam yansıma, devre kurucuda kısa devre / açık devre / yanlış bağlı ölçü aleti, transformatörde doğru akım, GIF dışa aktarmada çok büyük dosya (tahmini boyut ve öneriyle). Her yeni şekil hata kodları ve önerileri tanımlanmadan tamam sayılmaz.

**Genel kural:** Bu sekmedeki bütün fizik şekilleri asla gelişmiş çizime yönlendirilmez; tüm düzenleme not sayfasında yapılır (ayrıntı: Kimya sekmesi, "Genel kural").

**Parametre adları:** Bu sekmedeki bütün şekillerde parametreler tam adıyla gösterilir (ör. "İlk hız (v)", "Cismin merceğe uzaklığı (do)", "Makaranın ağırlığı (Pm)"), anlaşılmaz kısaltma kullanılmaz; ad sığmazsa arayüz yerleşimi değişir, kesilmez (ayrıntı: Kimya sekmesi, "Parametre adları").

### F1 — Canlandır düğmesi (bütün fizik şekilleri)

Evet, canlandırma bütün fizik şekillerine uygulanabilir. İki tür canlandırma olur:

**Zamana bağlı hareket** (fizik kuralıyla, gerçek hızda ya da yavaşlatılmış):

- Eğik atış: top yörüngede ilerler, iz bırakır, hız bileşen okları anlık değişir.
- Sarkaç: salınır; isteğe göre sönümlü.
- Yay: kütle titreşir; x, v, a okları değişir.
- Dalga (enine): dalga ilerler; işaretli bir parçacık yalnızca yukarı aşağı oynar.
- Boyuna dalga: sıkışma ve seyrelmeler ilerler.
- Eğik düzlem ve serbest cisim: blok hesaplanan ivmeyle kayar; μ yeterliyse durduğu gösterilir.
- Sabit ve hareketli makara, palanga: ip çekilir, yük h kadar yükselir, çekilen ip uzunluğu sayılır.
- Kaldıraç: dengede değilse döner, dengeye gelince durur.
- Basit devre ve devre kurucu: akım yönünde ilerleyen noktalar; ampul parlaklığı akıma göre; anahtar açılıp kapanabilir.
- Çubuk mıknatıs: alan çizgileri boyunca dolaşan pusula iğnesi.
- Yeni şekiller: çarpışma, dairesel hareket, x‑t / v‑t grafiğinde ilerleyen nokta.

**Parametre tarama** (seçilen bir değer zamanla değişir, çizim ona göre güncellenir):

- Mercek ve ayna: cisim yaklaşır/uzaklaşır; görüntünün yer, boy ve türünün değişmesi izlenir.
- Düz ayna ve Snell: gelme açısı döner; tam yansımaya geçiş görülür.
- Prizma: gelme açısı ya da kırılma indisi değişir.
- Ohm grafiği: akım artar, nokta doğru üzerinde ilerler.
- Termometre ve manometre: sıcaklık ya da basınç değişir, sıvı yükselir.
- Geometri ve kimya dahil her parametreli şekilde genel olarak: herhangi bir sürgüyü "oynat".

Devre sembolleri tek başına sabit kalır; yalnızca anahtar açık/kapalı geçişi olabilir.

**Ortak kontroller:** oynat/durdur, hız (0.25×–2×), zaman çubuğu ile kare seçme, iz bırakma, döngü. "Bu kareyi sabitle" ile o anki çizim tuvale normal şekil olarak kalır. Canlandırma video (MP4) ya da GIF olarak dışa aktarılabilir.

**Nasıl yapılır:** `ParamModel`'e isteğe bağlı bir zaman tanımı eklenir (hangi parametre ya da t değişkeni, süre, döngü). Çizim zaten vektör ve parametreden üretildiği için her kare ucuzdur. Düğme `ParamControls` (Android) ve `ShapeEditControls` (iOS) içine gelir. Kaydedilen dosya formatı değişmez.

### F2 — Bütün şekillerde ortak özellikler

- Birim seçimi: cm/m, N/kgf, °C/°F/K, s/ms.
- Hangi okların, etiketlerin ve hesaplanan değerlerin görüneceğini seçme.
- "Çözüm adımlarını göster": formül → değerler yerine konmuş hali → sonuç, ayrı bir metin kutusu olarak.
- Hatanın asıl nedeni: değer neden çizilemiyor (ör. "do = f olduğunda görüntü sonsuzda oluşur", "μ ≥ tanθ: blok kaymaz"). Kimya Madde 1'deki hata kutusu, altı çizili yer ve dokunup uygulanan öneriyle aynı sistem.
- Değer aralıklarının genişletilmesi ve "gelişmiş" değerlerin (g gibi) gezegen seçimiyle verilmesi (Dünya, Ay, Mars…).
- Formül metninde her parametrenin ve hesaplanan değerin çözülebilmesi (ör. menzili yazıp v'yi buldurmak).

### F3 — Var olan şekillere yeni özellikler

- **Eğik atış:** yükseklikten atış, yatay atış, hava direnci (isteğe bağlı), hız bileşenleri vx/vy, tepe noktası işareti.
- **Dalga:** faz, frekans/hız/periyot girişi, iki dalganın girişimi (üst üste binme), duran dalga ve düğüm/karın noktaları.
- **Sarkaç ve yay:** kinetik/potansiyel enerji çubukları, x‑t grafiği, seri/paralel yay, yayda kütle–periyot ilişkisi.
- **Mercek:** çukur ve tümsek ayna, iki mercekli sistem, görüntü türü yazısı (gerçek/sanal, ters/düz, büyük/küçük).
- **Eğik düzlem:** statik/kinetik sürtünme ayrımı, makara ile bağlı iki kütle.
- **Serbest cisim:** birden çok kuvvet ekleme, bileşke kuvvet oku.
- **Makara ve kaldıraç:** palanga (n makara), 1., 2. ve 3. sınıf kaldıraç, verim.
- **Ohm grafiği:** birden çok direnç doğrusu, güç P = V·I.

### F4 — Sabit şekilleri parametreliye çevirmek

- **Düz ayna:** gelme açısı tutamağı; yansıma açısı ve normal otomatik.
- **Prizma:** tepe açısı, kırılma indisi, renklerin ayrılma açısı.
- **Çubuk mıknatıs:** kutup yönü, iki mıknatıs (itme/çekme), alan çizgisi yoğunluğu.
- **Basit devre:** pil gerilimi, direnç değerleri; akım ve ampul parlaklığı hesaplanır (F5'teki devre kurucuya bağlanır).
- **Boyuna dalga:** dalga boyu ve sıkışma aralığı.
- **Termometre:** değer, °C/°F/K, ölçek aralığı.
- **Manometre:** basınç farkı, sıvı yoğunluğu, sıvı yükseklik farkı.

Kimlikler (`sci.phys.*`) aynı kalır, eski kayıtlar varsayılan değerlerle aynı görünür. Optik şekillerde v45'te yapılanla aynı yöntem.

### F5 — Yeni parametreli şekiller

- **Devre kurucu:** sembolleri sürükleyip bağlama; seri/paralel eşdeğer direnç, kol akımları ve gerilimler otomatik. Ampermetre ve voltmetre bağlandığı yeri ölçer. Hatalı bağlantı açıklanır (kısa devre, açık devre, ampermetre paralel bağlı).
- **Snell kırılması ve tam yansıma:** n1, n2, gelme açısı; kritik açı.
- **Hareket grafikleri:** x‑t, v‑t, a‑t ve aralarındaki ilişki (eğim ve alan gösterimi).
- **Vektör toplama:** uç uca ve paralelkenar yöntemi, bileşenler.
- **Çarpışma ve momentum:** esnek/esnek olmayan, önce/sonra hızları.
- **Dairesel hareket:** yarıçap, hız, merkezcil kuvvet.
- **Yüzme/batma:** cisim ve sıvı yoğunluğu, kaldırma kuvveti, batan hacim.
- **Basınç:** katı ve sıvı basıncı, kap şekli.
- **Isı ve hal değişimi grafiği:** sıcaklık–zaman; erime ve kaynama düzlükleri.
- **Elektrik alan çizgileri:** nokta yükler (işaret ve büyüklük).

### F6 — Canlandırmanın fizik dışındaki şekillere yayılması

Canlandırma altyapısı (F1) yalnızca fizikte kalmaz; anlamlı olan her şekle uygulanır. Hareketi olmayan şekillerde düğme görünmez.

- **Geometri (parametreli):** üçgende köşe dolaşır ve açılar/alan anlık değişir; çemberde yarıçap ya da çevre açı taranır; çokgende kenar sayısı artar (çembere yaklaşma); parabolde a, b, c taranır; nüfus modelinde zaman ilerler.
- **Geometri (şimdi sabit):** merkez açı–çevre açı (nokta çember üzerinde gezer), Pisagor (kareler dolar), koni/silindir/piramit/küp açınımı (katlanıp açılma), katı cisimler (döndürme).
- **Kimya:** 2B molekülden 3B görünümde döndürme, Bohr modelinde elektronların dönmesi, titrasyonda büretten damlama ve renk dönüşümü, damıtmada buhar ve damla akışı, pH çizelgesinde gösterge kayması.
- **Uzay:** Güneş sisteminde gezegen yörüngeleri, gece–gündüz (Dünya döner), mevsimler (yıllık dolanım), Ay'ın evreleri, Güneş ve Ay tutulması, kuyruklu yıldız, uydu yörüngesi, roket fırlatma.
- **Biyoloji:** kalpte kan akışı oku, akciğerde nefes alıp verme, nöronda sinyal ilerlemesi, DNA sarmalının dönmesi, sindirim sisteminde besin ilerlemesi.
- **Genel:** her parametreli şekilde herhangi bir sürgüyü oynatma (parametre tarama).

Sabit şekillerde canlandırma, şekle eklenen hareketli parçalar (yörünge, ok, damla) ile yapılır. Kimlikler değişmez, eski kayıtlar aynı görünür.

### F7 — Bütün not sayfasını GIF (ve MP4) olarak dışa aktarma

- Sayfadaki **bütün canlandırılmış şekiller aynı anda**, her biri kendi ayarıyla (hız, döngü, iz, taranan değer) oynatılarak tek GIF'e kaydedilir. Hareketsiz yazı, çizim ve resimler kareye sabit olarak girer.
- Dışa aktarma ayarları: süre (otomatik = en uzun canlandırmanın bir turu ya da 5/10/20/30 sn), kare hızı (10/15/24), boyut (GIF en çok 480–720 px), döngü (sonsuz/bir kez), arka plan (sayfa rengi/şeffaf), yalnızca seçili alan ya da bütün sayfa.
- Şekil başına "dışa aktarmaya dahil et" anahtarı ve başlangıç gecikmesi; böylece şekiller sırayla başlayabilir.
- Aynı akıştan MP4 de alınabilir; çok sayfalı notlarda her sayfa ayrı dosya ya da tek dosyada art arda.
- Mevcut altyapı kullanılır: uygulamada zaman atlamalı kayıt ve katman animasyonu için GIF/MP4 kodlayıcı zaten var (`V40ExportController`, `AnimationController`, iOS karşılıkları). Yeni iş, kareleri sayfadaki şekillerin zamana göre çizimiyle üretmek ve ayar ekranı.
- Paylaşım: kaydet, galeriye ekle, paylaş menüsü. Büyük dosyalarda boyut uyarısı ve ilerleme çubuğu.
- **Canlandırma eklensin mi sorusu:** GIF/MP4 dışa aktarma başlarken sayfada canlandırılabilir şekil varsa sorulur: "Canlandırmalar eklensin mi?" Seçenekler: Evet (hepsi kendi ayarıyla) / Hayır (şekiller durgun, o anki kareleriyle) / Seç (şekil listesinden tek tek). Son seçim hatırlanır, "bir daha sorma" seçilebilir ve ayarlardan geri açılabilir. Hayır seçilip sayfada başka hareket de yoksa PNG/PDF önerilir.
- **Dosya boyutu iyileştirme (kaydederken otomatik):**
  - GIF: sayfaya özel renk paleti (gerektiği kadar renk, en çok 256), yalnızca değişen bölgeyi yazan kareler (kare farkı ve şeffaf piksel), tekrarlanan karelerin birleştirilmesi (süre uzatılır), hareketsiz kısımlarda kare atlama, gereksiz titreşim (dithering) kapalı; LZW sıkıştırması en iyi ayarla.
  - MP4: hareket miktarına göre bit hızı, durgun bölümlerde düşük kare hızı.
  - Çizim zaten vektör olduğu için kareler hedef boyutta doğrudan çizilir (büyük çizip küçültme yok).
  - Kaydetmeden önce tahmini dosya boyutu gösterilir; "Küçük / Dengeli / Yüksek kalite" seçilebilir, varsayılan Dengeli. Hedef boyut (ör. WhatsApp için 16 MB altı) verilirse süre, boyut ve kare hızı otomatik ayarlanır.
  - Kayıttan sonra gerçek boyut ve ne kadar küçültüldüğü yazılır; hedefe sığmazsa ortak hata sistemiyle nedeni ve önerisi gösterilir.

### F8 — İleri elektrik ve devre konuları

Hepsi parametreli olur, F2'deki hata ve çözüm adımlarını, F1'deki canlandırmayı kullanır. Çoğu F5'teki devre kurucuya bileşen olarak da eklenir.

- **Kirchhoff kuralları:** çok halkalı devre; düğüm ve çevre akımları, her kolun akım yönü ve gerilim düşümü otomatik.
- **İç dirençli pil:** emk, iç direnç, uç gerilimi; seri/paralel pil bağlama.
- **Gerilim bölücü, potansiyometre, Wheatstone köprüsü:** denge koşulu ve bilinmeyen direnç.
- **Kondansatör:** seri/paralel sığa, yük ve enerji; paralel levha arasında alan.
- **RC devresi:** şarj ve deşarj eğrisi, zaman sabiti τ = RC (canlanan grafik).
- **RL ve RLC devreleri:** akımın yükselişi, rezonans frekansı, empedans.
- **Alternatif akım:** sinüs gerilim/akım, frekans, tepe ve etkin değer, faz farkı, fazör (dönen vektör) diyagramı, osiloskop ekranı görünümü.
- **Transformatör:** sarım oranı, giriş/çıkış gerilim ve akımı, verim.
- **Diyot ve doğrultucu:** yarım ve tam dalga doğrultma, LED, filtre kondansatörü ile çıkış dalgası.
- **Transistör:** anahtar ve basit yükselteç olarak.
- **Mantık kapıları:** VE, VEYA, DEĞİL, VE DEĞİL, ÖZEL VEYA; doğruluk tablosu ve girişe göre çıkış.
- **Manyetizma:** akım taşıyan düz tel, halka ve akım makarasında (selenoid) alan; sağ el kuralı; manyetik kuvvet (F = qvB, F = BIL).
- **Elektromanyetik indüksiyon:** Faraday ve Lenz (mıknatıs bobine girip çıkar, galvanometre sapar), elektrik motoru ve jeneratör (dönen bobin, çıkış dalgası).
- **Elektrostatik:** Coulomb kuvveti, elektroskop, eş potansiyel çizgiler, Faraday kafesi, topraklama.
- **Ev elektriği:** güç ve enerji tüketimi (kWh hesabı), sigorta, topraklı priz, paralel bağlı ev tesisatı.

### F9 — Diğer temel fizik konuları

- **Kinematik:** serbest düşme, yukarı/aşağı atış, bağıl hareket, nehir–kayık problemi, düzgün ve ivmeli hareket karşılaştırması.
- **Dinamik:** Atwood makinesi, ip gerilmesi, bağlı cisimler, asansörde görünür ağırlık, Newton'un üç yasası örnek düzenekleri.
- **İş, enerji, güç:** enerji korunumu rampası (lunapark rayı), kuvvet–yol grafiğinde iş = alan, sürtünmeyle ısıya dönüşen enerji, güç ve verim.
- **Tork ve denge:** tahterevalli, ağırlık merkezi, dişli çarklar ve kasnak–kayış (dönme hızı oranı), çıkrık, vida ve eğik düzlem karşılaştırması.
- **Dönme ve dairesel hareket:** açısal hız, açısal ivme, eylemsizlik momenti, açısal momentumun korunması (dönen buz patencisi).
- **Kütle çekimi:** Newton kütle çekim yasası, Kepler yasaları (eşit alanlar), uydu yörüngesi ve kaçış hızı.
- **Akışkanlar:** Pascal ilkesi (hidrolik kaldıraç), Torricelli deneyi ve açık hava basıncı, Bernoulli (daralan boru, uçak kanadı), Torricelli boşalma hızı, bileşik kaplar.
- **Isı ve sıcaklık:** genleşme (çubuk, halka, sıvı), ısı iletimi/konveksiyon/ışıma, kalorimetre ve denge sıcaklığı, öz ısı.
- **Gazlar ve termodinamik:** pistonlu silindirde ideal gaz (P, V, T), P‑V diyagramı, izotermal/izobar/izokor süreçler, Carnot çevrimi ve verim.
- **Ses ve dalgalar:** ses dalgası ve frekans/yükseklik, Doppler etkisi, telde ve açık/kapalı boruda harmonikler, rezonans, dalga leğeninde yansıma ve kırılma, kırınım, çift yarıkta girişim, polarizasyon.
- **Optik (ek):** gölge ve yarı gölge, çukur/tümsek aynada ışın çizimi (F3'e ek), göz ve kusurları (miyopi, hipermetropi ve düzeltici mercek), mikroskop ve teleskop ışın yolu, fiber optik, renk ve ışık karışımı (toplamsal/çıkarmalı).
- **Modern fizik:** fotoelektrik olay (eşik frekansı, kinetik enerji grafiği), atomun enerji seviyeleri ve tayf çizgileri, radyoaktif bozunma ve yarı ömür grafiği, alfa/beta/gama girginliği, basit özel görelilik (zaman genişlemesi).
- **Ölçme araçları:** kumpas (verniye), mikrometre, dinamometre, eşit kollu terazi, ampermetre/voltmetre okuma; okunan değer parametreden çizilir, öğrenci okuma alıştırması yapabilir.

### Sıra ve teslim

1. F1 (canlandırma altyapısı ve zamana bağlı hareketli şekiller) + F2'nin hata ve çözüm adımları kısmı.
2. F5'ten devre kurucu ve Snell + F4'te basit devre, ayna ve prizma.
3. F3 (var olan şekillerin genişletilmesi) + F4'ün geri kalanı.
4. F5'in geri kalanı + F6 (canlandırmanın diğer şekillere yayılması) + F7 (bütün not sayfasının GIF/MP4 dışa aktarımı).
5. F8 (ileri elektrik ve devre konuları; önce Kirchhoff, RC, alternatif akım, manyetizma ve indüksiyon) + F9 (diğer temel fizik konuları; önce kinematik, dinamik, enerji, akışkanlar, dalgalar).

Her adım imzalı APK/AAB ve Device Farm IPA ile teslim edilir. Kodlama Ahmet'in onayından sonra başlar.

---

## Biyoloji şekilleri — genişletme planı

Kimya ve fizik sekmelerinin devamıdır. Hata sistemi (Kimya Madde 1), canlandırma (Fizik F1, F6) ve sayfa GIF dışa aktarımı (F7) burada da kullanılır. Her madde Android ve iOS'ta birlikte, 9 dilde yapılır. Sınıflandırma ve evrim konuları kapsam dışıdır.

### Bugünkü durum

18 sabit şekil var, hiçbiri değiştirilemiyor: hayvan ve bitki hücresi, mitokondri, bakteri, virüs (bakteriyofaj), kan hücreleri, nöron, DNA çift sarmalı, kalp, akciğerler, göz, diş, böbrek, beyin, sindirim sistemi, iskelet, ışık mikroskobu, çiçek.

### Gelişmiş hata geri bildirimi (B1–B8'in hepsinde)

Kimya sekmesindeki 1.4'te anlatılan ortak sistem burada da geçerlidir: asıl neden, sorunun yeri (altı çizili harf ya da vurgulu parça), "Neden?" ile kural, dokununca uygulanan öneri, uyarı ve hata ayrımı. Örnekler: Punnett'te geçersiz genotip ("Aab": alel sayısı tutmuyor), DNA dizisinde A/T/G/C dışı harf ve yeri, okuma çerçevesi 3'ün katı değil ya da başlangıç/bitir kodonu yok, soyağacında seçilen kalıtım tipiyle çelişen birey, enerji piramidinde %10 kuralıyla uyuşmayan değer, besin ağında bağlantısız canlı, mikroskop hesabında geçersiz büyütme. Her yeni şekil hata kodları ve önerileri tanımlanmadan tamam sayılmaz.

**Genel kural:** Bu sekmedeki bütün biyoloji şekilleri asla gelişmiş çizime yönlendirilmez; tüm düzenleme not sayfasında yapılır (ayrıntı: Kimya sekmesi, "Genel kural").

**Parametre adları:** Bütün biyoloji şekillerinde parametre ve seçenekler tam adıyla gösterilir (ör. "Anne genotipi", "Oküler büyütmesi"), anlaşılmaz kısaltma kullanılmaz; ad sığmazsa arayüz yerleşimi değişir, kesilmez (ayrıntı: Kimya sekmesi, "Parametre adları").

### B1 — Var olan 18 şekli parametreliye çevirmek

- Etiketleri tek tek açıp kapatma, etiket dili ve yazı boyutu.
- Kesit ya da tam görünüm; organel ya da bölüm vurgulama (renkle).
- Canlandırma: kalpte kan akışı, akciğerde nefes alıp verme, nöronda sinyal ilerlemesi, DNA sarmalının dönmesi, sindirimde besin ilerlemesi, gözde ışığın retinaya düşmesi.
- Kimlikler (`sci.bio.*`) aynı kalır, eski kayıtlar aynı görünür.

### B2 — Hücre

- Hücre zarı ve madde geçişi: difüzyon, osmoz (derişim farkına göre su hareketi), aktif taşıma, endositoz/ekzositoz; canlanır.
- Bitki hücresinde osmoz (plazmoliz/deplazmoliz).
- Mitoz ve mayoz evreleri: adım adım ya da canlandırmalı; kromozom sayısı parametreli.
- Organel tablosu ve görev eşleştirme.

### B3 — Kalıtım ve moleküler biyoloji

- Parametreli Punnett karesi: tek ve iki karakter, eş baskınlık, eşeye bağlı kalıtım; genotip ve fenotip oranları otomatik.
- Soyağacı: semboller, taşıyıcı gösterimi, olasılık hesabı.
- Kromozom, gen ve alel gösterimi.
- DNA eşlenmesi (canlanır), protein sentezi: transkripsiyon ve translasyon (canlanır), kodon tablosu; girilen DNA dizisinden mRNA ve amino asit zinciri üretme. Hatalı dizide nedeni söylenir.
- Mutasyon türleri (nokta, ekleme, silme) ve etkisi.

### B4 — Ekoloji

- Besin zinciri ve besin ağı (canlıları ekleyip bağlama).
- Enerji piramidi ve %10 kuralı (enerji miktarı hesaplanır), biyokütle ve sayı piramidi.
- Madde döngüleri: karbon, azot, su (canlanır).
- Parametreli av–avcı popülasyon grafiği (canlanır) ve popülasyon büyüme eğrisi (mevcut nüfus modeli ile bağlantılı).

### B5 — Bitkiler

- Fotosentez ve solunum: ışık şiddeti, CO₂ ve sıcaklığa göre hız grafiği; giren/çıkan maddeler.
- Yaprak kesiti (stoma açılıp kapanır), gövde ve kökte taşıma (ksilem, floem).
- Çimlenme ve tohumun yapısı, tozlaşma ve döllenme (mevcut çiçek şekliyle bağlantılı).

### B6 — İnsan sistemleri

- Dolaşım: büyük ve küçük dolaşım şeması, kan akışı canlanır; nabız ve tansiyon değerleri.
- Solunum: diyafram ve kaburga hareketi (canlanır), alveolde gaz değişimi.
- Sindirim: enzimler ve etki yerleri, villus.
- Boşaltım: nefron ve süzülme–geri emilim.
- Sinir: refleks yayı, sinaps (canlanır).
- Endokrin bezler ve hormonlar.
- İskelet ve kas: eklem türleri, kasın kasılması (kol modeli, canlanır).
- Duyu organları: kulak, deri, dil, burun (göz zaten var).

### B7 — Bağışıklık ve mikrobiyoloji

- Antikor–antijen bağlanması, aşının çalışması (birincil ve ikincil yanıt grafiği).
- Bakteri büyüme eğrisi (evreler, parametreli).
- Virüs çoğalma döngüsü: litik ve lizojenik (canlanır).

### B8 — Ölçme

- Mikroskopta büyütme hesabı (oküler × objektif), görüş alanı ve hücre boyu tahmini; mevcut mikroskop şekliyle bağlantılı.

### Sıra ve teslim

1. B1 (mevcut şekiller parametreli + canlandırma) + B2.
2. B3 (kalıtım, Punnett, protein sentezi).
3. B6 (insan sistemleri).
4. B4, B5, B7, B8.

Her adım imzalı APK/AAB ve Device Farm IPA ile teslim edilir. Kodlama Ahmet'in onayından sonra başlar.
