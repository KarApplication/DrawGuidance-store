> Canlı belge: https://claude.ai/artifact/NSV6vEzn1cJSa9L6KyBNvg (2 Ocak 2027, sürüm 41'den dışa aktarıldı). Görseller `../sablon-plani/onizleme/` altında.

# Çizim motoru performans planı (Android + iOS)

1 Oca 2027 · @Ahmet

En zayıf desteklenen cihazlarda (Android 6 / 2 GB / 4×A53 ve iPhone 8 / iPad 5) çok elemanlı, katmanlı ve efektli sayfalarda donmayı kaldırmak için önce efekt önbelleği, ara katman sınırları ve iOS kare başı CPU işi düzeltilmeli (Faz 1), ardından seçim/katman önbellekleri (Faz 2) ve döşeme tabanlı motor (Faz 3) gelmeli. Kod tabanı 1.18.0 / versionCode 67 (claude/v66-dil f03d961); 3B çizim modu kapsam dışı. Süre ve hız rakamları koddan çıkarılmış tahminlerdir ve Faz 0 ölçümleriyle doğrulanacaktır.

## Özet

En büyük donma kaynağı çok elemana uygulanan canlı efektler; ikinci sırada her seçim, geri alma ve katman ayarında bütün sahnenin baştan çizilmesi geliyor.

**Hedef cihaz (en zayıf desteklenen)**

- **Android:** minSdk 23 (Android 6.0). Pratikte 1–2 GB RAM, 4 çekirdek Cortex-A53 (\~1,3–1,5 GHz), Mali-T720 / Adreno 304–308 sınıfı GPU, 720×1520 ekran. Uygulama bunları zaten `DeviceCaps.lowRam` (≤ 2 GB) ve `Tier.LOW` (≤ 3 GB ya da ≤ 4 çekirdek) olarak tanıyor.
- **iOS:** iOS 16 tabanı. En zayıfları iPhone 8 (A11, 2 GB) ve iPad 5. nesil (A9, 2 GB).

**Hedefler (kabul ölçütleri)**

1. Çizerken, taşırken, yakınlaştırırken 60 fps (kare başına 16,7 ms); en zayıf cihazda en az 30 fps ve 100 ms’yi aşan takılma yok.
2. Ana iş parçacığında 50 ms’yi aşan iş yok.
3. Ağır işler (baştan çizim, efekt hesabı) her zaman iptal edilebilir, öncelikli ve parça parça; kullanıcı beklerken eski görüntü + önizleme görür.
4. Düşük RAM’li cihazda çizim motorunun toplam önbelleği ≤ 96 MB.

**En önemli 5 bulgu (ayrıntısı Darboğazlar bölümünde)**

1. **Tek parça görünüm önbelleği:** Çizgi eklemek dışındaki her değişiklik (seçme, taşıma, geri alma, katman opaklığı, katman gizleme, yakınlaştırma bitişi, canlandırma karesi) bütün görünür çizimleri fırça motorundan baştan geçiriyor. Maliyet eleman sayısıyla doğru orantılı.
2. **Canlı efektler (v64 K19):** CPU’da, tek iş parçacığında, eleman başına 1600 px’e kadar hesaplanıyor ve arka plan çiziminde eşzamanlı bekleniyor. Sonuçlar fotoğraflarla aynı 24 MB’lık önbellekte (düşük RAM): 1600×1600 bir sonuç 10,2 MB, yani yalnızca 2 sonuç sığıyor. 20 efektli elemanda her baştan çizim neredeyse bütün efektleri yeniden hesaplıyor (önbellek çalkalanması).
3. **Efekt anahtarı her çizimde bütün elemanı özetliyor:** Android’de `V64LiveFx.key()` elemanın kopyasını çıkarıp bütün nokta listesini hash’liyor; iOS’ta `String(describing:)` ile bütün elemanı metne çeviriyor.
4. **Sınırsız ara katmanlar (`saveLayer`):** Katman, maske, karışım modu ve alfa kilidi ara katmanlarının sınırı ±1e6, yani her biri kâğıdın tamamı kadar (720×1520’de \~4,4 MB, 1080×2400’de \~10,4 MB). İç içe gelince 3–4 kat.
5. **iOS her karede bütün ekranı CPU’da çiziyor:** `draw(_:)` her karede bütün görünümü, 18 pt bulanık kâğıt gölgesini ve ekran boyu saydamlık katmanını yeniden çiziyor; her yeni çizgide önbellek resmi ana iş parçacığında yeni bir bitmap’e kopyalanıyor.

**En büyük kazançlar (tahmini, en zayıf cihazda):** Faz 1 efektli sahnelerde baştan çizimi 10–50 kat, ara katman belleğini 10–100 kat azaltır. Faz 2–3 tek elemanı seçme/taşıma/geri alma maliyetini eleman sayısından bağımsız hale getirir ve yakınlaştırmada donma yerine kademeli netleşme sağlar.

## Motor bugün nasıl çalışıyor

İki platform da aynı fikri kullanıyor: görünür çizimler görünüm boyunda tek bir bitmap’e arka planda çizilir, ekrana her karede bu bitmap + o an değişenler çizilir. Temel doğru; sorun, bu tek bitmap’in yalnızca “sona ekleme”de artımlı güncellenebilmesi.

**Android (Compose + Skia)**

- `DrawingCanvas.kt`: `StrokeCache` bitmap’i `Dispatchers.Default`’ta, `CanvasDrawScope` ile yazılımsal Skia’da üretilir; yeni istek gelince iptal edilir (`collectLatest` + `checkpoint`).
- Artımlı güncelleme yalnızca sona eklenen, silgi ya da piksel fırçası olmayan, birleştirilen katmana düşmeyen çizgi için (`isAppend` + `LayerCompositor.appendSafe`). Diğer her durumda baştan üretim.
- `CacheKey` içinde hariç tutulan (seçili/taşınan) kimlikler var: seçim başlayınca ve bitince anahtar değişir.
- `StrokeRenderer`: eleman başına `Picture` kaydı (LRU, 400 000 nokta ağırlığı), `paintBounds` ile görünür alan süzmesi (her seferinde bütün liste).
- `LayerCompositor`: opaklığı < 1, modu Normal olmayan, kırpmalı ya da maskeli her katman `saveLayer(±1e6)` ara katmanında.
- `RasterStrokes`: piksel fırçası izi, önceki aynı katman çizimlerini okur; her iz için bütün önceki çizimler süzülür.
- `V64LiveFx`: 194 efekt saf Kotlin `IntArray` döngüleriyle, tek `dg-livefx` iş parçacığında; sonuçlar fotoğraflarla ortak `CanvasImageCache`’te.
- `TextRenderer`: `StaticLayout` LRU’su 64 girdi.
- Canlı çizgi: `LiveStrokeLayer` (karolar) + `FrontBufferInk` (düşük gecikmeli ön tampon). Bu kısım iyi durumda.

**iOS (UIKit + Core Graphics)**

- `EditorCanvasView.swift`: aynı önbellek mantığı; baştan üretim `Task.detached` ile arka planda.
- Ekrana çizim `draw(_:)` içinde, CPU’da, her karede bütün görünüm için: kâğıt + gölge (blur 18), arka plan deseni, kılavuz, önbellek resmi, bekleyen çizimler, seçim. Ekran boyu bir `beginTransparencyLayer` her karede açılıyor.
- Sona eklemede `Bitmaps.draw` ile yeni bir bitmap oluşturulup eski resim içine kopyalanıyor (ana iş parçacığında).
- `V64LiveFx.swift`: aynı tasarım; anahtar `String(describing:)` ile.

## Darboğazlar

On beş darboğazın altısı “çok yüksek/yüksek” önemde; hepsi aşağıdaki dosyalarda kodla doğrulandı.

| # | Sorun | Nerede | Neden donma yaratıyor | Önem |
| --- | --- | --- | --- | --- |
| B1 | Ekleme dışındaki her değişiklikte bütün görünümü baştan çizme | `DrawingCanvas.kt` \~365–420, `EditorCanvasView.swift` 530–578 | Maliyet = görünür eleman × fırça motoru; 2 000 çizgi + 300 nesnede her seçim/geri alma/katman ayarı bütün sahneyi yeniden üretir | Çok yüksek |
| B2 | Seçim başında ve sonunda iki kez baştan çizim | `CacheKey.excluded` | Taşınan elemanlar önbellekten çıkarılır, bırakınca geri eklenir: iki kez anahtar değişir | Yüksek |
| B3 | Canlı efektler CPU’da, tek iş parçacığında, 1600 px, eşzamanlı | `V64LiveFx`, `StrokeRenderer.drawStrokeUnguarded` | Arka plan çizimi her efektli eleman için `now()` ile hesabı bekler; süre = efektlerin toplamı | Çok yüksek |
| B4 | Efekt sonuçları fotoğraf önbelleğini paylaşıyor (düşük RAM’de 24 MB) | `CanvasImageCache`, `DeviceCaps.imageCacheBytes` | 10,2 MB’lık sonuçlar birbirini ve fotoğrafları atar; her baştan çizimde yeniden hesap + fotoğrafların yeniden çözülmesi | Çok yüksek |
| B5 | Efekt anahtarı her çizimde bütün elemanı özetliyor | `V64LiveFx.key()` | Android: `copy()` + nokta listesi hash’i; iOS: bütün elemanı metne çevirme; her efektli eleman × her kare | Yüksek (iOS’ta çok yüksek) |
| B6 | Sınırsız `saveLayer` | `LayerCompositor.kt`, `StrokeRenderer.drawStyled/drawPlainList/drawInRun` | Her ara katman kâğıt boyu bellek + temizleme + birleştirme; iç içe 3–4 kat | Yüksek |
| B7 | iOS’ta her karede bütün ekranı CPU’da çizme | `EditorCanvasView.draw(_:)` | Gölge bulanıklığı, desen, ekran boyu saydamlık katmanı her karede | Yüksek |
| B8 | iOS’ta her yeni çizgide önbellek resmini yeni bitmap’e kopyalama | `updateCache` (ekleme dalı) | iPhone 8’de \~4 MB ayırma + kopya, ana iş parçacığında | Orta |
| B9 | Piksel fırçası bağlamı O(N²) | `drawRaster`, `RasterStrokes.entryFor` | Her piksel fırçası izi bütün önceki çizimleri dolaşır ve bir yama çizer | Orta–yüksek |
| B10 | Görünürlük süzmesi ve dokunma testi doğrusal | `StrokeRenderer.visibleIn`, `ElementOps` | Her baştan çizimde ve her dokunuşta bütün liste | Orta (10 000+ elemanda yüksek) |
| B11 | Yazı düzeni önbelleği 64 girdi | `TextRenderer.layouts` | 64’ten fazla balon/yazılı çizgi roman sayfasında her baştan çizimde bütün düzenler yeniden kurulur | Orta–yüksek (çizgi roman) |
| B12 | Hız/odak çizgileri yüzlerce ayrı eleman | `ComicController.buildLines` | Her çizgi ayrı `Stroke`: N büyür, her biri ayrı Picture | Orta (çizgi roman) |
| B13 | Tram noktaları tek tek `drawCircle` | `ToneRenderer.kt` 51–56 | Büyük tram alanında binlerce çizim komutu | Orta (çizgi roman) |
| B14 | Nokta verisi nesne listesi | `StrokePoint`, `List<StrokePoint>` | Nokta başına ayrı nesne (\~40–56 bayt), GC baskısı; Picture’ı olmayan izler her çizimde `FloatArray` ayırır | Orta |
| B15 | Picture bütçesi cihazdan bağımsız | `PICTURE_BUDGET = 400_000` | Bütçe aşılınca izler her seferinde fırça motorundan geçer | Düşük–orta |

## Önerilen optimizasyonlar

Çok elemana efekt için belirleyici olan O6 (efekt motoru), genel donma için O1–O2 (döşeme ve seçim önbellekleri); her öneri Ne, Teori, Etki ve Maliyet olarak verildi. Etkiler en zayıf cihaz için tahmindir.

### O1. Döşeme (tile) tabanlı önbellek + kirli alan güncellemesi

**Ne:** Tek parça görünüm bitmap’i yerine tuvali 256×256 px’lik döşemelere bölmek. Her döşeme kendisine değen elemanların listesini (uzamsal indeksten, O4) ve bir sürüm numarasını tutar. Bir eleman değişince yalnızca eski ve yeni sınırlarına değen döşemeler kirlenir ve yalnızca onlar, yalnızca kendi elemanlarıyla yeniden çizilir. Kaydırmada yalnızca yeni görünen döşemeler çizilir.

**Teori:** Değişikliğin maliyeti içeriğin toplamıyla değil, etkilenen alanla orantılı olur: O(N) yerine O(k · nₜ) (k = kirli döşeme, nₜ = döşeme başına eleman). Krita ve MyPaint’in döşemeli yüzeyleri, Figma’nın döşeme tabanlı motoru ve Penpot’un yeni Skia çizicisindeki döşeme önbelleği aynı ilkeyle çalışır. Mobil GPU’lar da kendi içinde döşeme tabanlıdır.

**Anlam korunumu:** Döşeme kendi elemanlarını bugünkü `drawStrokeList` ile aynı sırada çizdiği için silgi-katman kuralı, kırpma tabanı, maske ve alfa kilidi döşeme içinde aynen korunur. Piksel fırçası izleri zaten bitmap olarak saklanıyor; döşemeye bu bitmap’in ilgili parçası çizilir.

**Etki:** Tipik bir eleman 1–6 döşemeye değer. 2 000 çizgi + 300 nesneli sayfada tek elemanı seçmek/taşımak/geri almak bütün sahne yerine toplamın küçük bir kesrini çizer (10–50 kat daha az iş).

**Maliyet:** En büyük yapısal değişiklik (Faz 3). Döşeme başına 256 KB; 720×1520 ekran + bir halka ön yükleme ≈ 40–50 döşeme ≈ 12 MB, LRU ile sınırlı.

### O2. “Alt / seçili / üst” üçlü önbelleği ve katman önbellekleri

**Ne:** Seçim başlayınca sahne üçe ayrılır: seçilenlerin altındakiler, seçilenler, üstündekiler. Alt ve üst birer bitmap’e bir kez, seçilenler kendi küçük bitmap’ine çizilir. Sürükleme/döndürme/ölçekleme sırasında her karede yalnızca bu üç bitmap birleştirilir; bırakınca yalnızca seçilenlerin eski ve yeni alanı güncellenir. Opaklık/karışım modu/kırpma kullanan katmanlar için de katman başına bitmap tutulur: opaklık veya mod değişince çizimler değil, yalnızca bitmap’ler `Paint(alpha, blendMode)` ile yeniden birleştirilir.

**Teori:** Değişmeyenin sonucunu saklamak (memoization), değişeni yalnızca birleştirme aşamasında uygulamak. Birleştirme GPU’da tek doku çizimidir, fırça motoruna dokunmaz. Procreate ve Krita’da katman sayısının RAM’e göre sınırlı olması da bu tamponlar yüzündendir.

**Etki:** Seçim başında/sonunda çift baştan çizim (B2) kalkar. 200 elemanı birden taşırken kare maliyeti eleman sayısından bağımsız olur. Katman opaklığı kaydırıcısı sahneyi yeniden üretmez.

**Maliyet:** Orta (Faz 2). Düşük RAM’de en fazla 3–4 katman bitmap’i, gerisi düz birleşik bitmap’te.

### O3. Yakınlaştırma için ayrıntı düzeyi (LOD / mip) ve kademeli netleşme

**Ne:** Döşemeleri 1, ½, ¼ ölçek düzeylerinde tutmak. Yakınlaştırma sırasında en yakın hazır düzey ölçeklenerek gösterilir; doğru ölçek görünür olandan başlayarak arkadan üretilip geldikçe değiştirilir.

**Teori:** Krita’nın Instant Preview (Level of Detail strokes) tekniği ve mipmap ilkesi: önce küçük çözünürlükte anında geri bildirim, asıl çözünürlük arkadan. Kullanıcı donma değil netleşme görür.

**Etki:** İlk net görüntü 4–16 kat daha az işle gelir; yoğun sahnede iptal/yeniden başlama döngüsü kırılır.

**Maliyet:** O1’e bağlı (Faz 3); ek bellek ≈ %33.

### O4. Uzamsal indeks (R-ağacı ya da düzgün ızgara)

**Ne:** Elemanların `paintBounds` kutularını bir R-ağacında ya da 512 px hücreli ızgarada tutmak; görünürlük süzmesi, dokunma testi, kement seçimi, döşeme üyeliği ve piksel fırçası bağlamı buradan sorgulanır.

**Teori:** Guttman’ın R-ağacı (SIGMOD 1984) dikdörtgen sorgularını ortalamada O(log N + k)’da yanıtlar; R\*-ağacı örtüşmeyi azaltır. Sık değişen çizim verisinde güncellemesi ucuz ızgara çoğu zaman yeterlidir; ikisi aynı arayüzün arkasına konabilir.

**Etki:** 10 000 elemanda her baştan çizimdeki ve her dokunuştaki tam tarama kalkar. Tek başına büyük değil, ama O1, O2 ve O7’nin ön koşulu.

**Maliyet:** Düşük–orta (Faz 2), saf Kotlin/Swift, birim testli.

### O5. Ara katmanları (`saveLayer`) daraltmak ve gereksizini atlamak

**Ne:**

- Katman ara katmanı sınırı = katmandaki elemanların `paintBounds` birleşimi ∩ kâğıt (bugün ±1e6).
- Eleman düzeyindeki ara katmanlar (karışım modu, opaklık maskesi, yumuşak maske, alfa kilidi) = elemanın kendi sınırı.
- Tek elemanlı ya da elemanları örtüşmeyen katmanda opaklık için ara katman açmamak, alfayı doğrudan `Paint`’e vermek (Compose’daki `CompositingStrategy.ModulateAlpha` fikri).
- Katman maskesini her maske çizgisi için iki ara katman yerine bir kez `ALPHA_8` bitmap’e çizip saklamak.

**Teori:** Android belgelerine göre `saveLayer` içerdiği çizimin iki katından fazla maliyetlidir ve `bounds` ayrılacak tamponun en büyük boyutudur. Maliyet alanla orantılı (temizle + çiz + birleştir = bellek bant genişliği). Düşük uçlu cihazların asıl darboğazı bant genişliğidir (ARM’ın Bandwidth-Efficient Rendering sunumunun ana teması).

**Etki:** Ara katman başına \~4,4 MB yerine eleman boyu (ör. 300×300 = 0,36 MB): alan olarak 10–100 kat azalma.

**Maliyet:** Düşük (Faz 1). Yanlış sınır kenarda kırpılma yapar; gölge, parıltı ve yumuşak maske payları golden image testleriyle korunmalı.

### O6. Efekt motorunun yeniden tasarımı (çok elemana efekt için ana madde)

**O6a. Ekran çözünürlüğünde efekt (LOD).** Efekti elemanın ekrandaki boyu × yoğunlukla (ör. 300–400 px) hesaplamak; yakınlaştırılınca yüksek düzeyi arkadan üretmek; dışa aktarmada tam çözünürlük (bugünkü `now()` yolu). Teori: maliyet piksel sayısıyla orantılı; 1600² = 2,56 Mpx, 400² = 0,16 Mpx, yani 16 kat daha az iş ve bellek.

**O6b. Bulanıklığı piramitle hesaplamak.** Gauss bugün tam çözünürlükte 6 geçiş (3 kutu × 2 yön). Büyük yarıçapta 2ᵏ kat küçültüp bulanıklaştırıp büyütmek ya da çift Kawase (dual filtering). Teori: Bjørge’nin (ARM, SIGGRAPH 2015) filtresi 4 küçültme + 4 büyütme geçişiyle çalışır; toplam işlenen piksel tam çözünürlüklü tek geçişin yaklaşık üçte biri ve maliyet yarıçaptan neredeyse bağımsız. Sunumda referans Gauss’a göre \~50 dB PSNR, yani gözle ayırt edilemez. Gölge, parıltı, yumuşatma da bundan yararlanır. Etki: büyük yarıçapta 5–20 kat.

**O6c. GPU ve SIMD yolları (cihaza göre kademeli).**

- Android 12+ (API 31): `RenderEffect` (bulanıklık, renk matrisi, zincir) `RenderNode` üzerinde GPU’da.
- Android 13+ (API 33): AGSL `RuntimeShader` ile piksel başı efektler (renk, gürültü, çarpıtma, tram).
- Android 6–11 (en zayıflar dahil): Google’ın RenderScript Intrinsics Replacement Toolkit’i (C++, NEON, çok iş parçacıklı; Google’a göre RenderScript CPU yolunun \~2 katı hızlı) ile bulanıklık, renk matrisi, evrişim, yeniden boyutlandırma. Egzotik efektler Kotlin’de kalır.
- iOS 16+: Core Image (Metal arka uçlu `CIContext`) ve Accelerate/vImage (NEON; `tentConvolve`, kutu evrişimi).

Teori: piksel efektleri tümüyle paraleldir; SIMD tek komutta 4–16 kanal, GPU binlerce piksel işler. Kanal ayırma (`a(c)`, `r(c)`…) ve sınır kontrollü dizi erişimi en yavaş yoldur. Etki: CPU SIMD’de 3–10 kat, GPU yolunda daha fazla; en zayıf Android’de asıl kazanç O6a + O6b.

**O6d. Efekt havuzu ve öncelik.** Tek iş parçacığı yerine `min(çekirdek − 1, 3)` iş parçacığı; önce görünür, sonra yakın elemanlar; görünümden çıkan ya da değişen elemanın işi iptal. Arka plan çiziminde de beklememek: efekt hazır değilse eleman efektsiz ya da düşük düzeyli sonuçla çizilir, sonuç gelince yalnızca o elemanın döşemeleri güncellenir.

**O6e. Ayrı efekt önbelleği ve ucuz anahtar.** Efekt sonuçlarını fotoğraf önbelleğinden ayırmak, bütçeyi cihaz sınıfına göre vermek (düşük RAM’de ör. 16 MB; O6a ile \~100 adet 200×200 sonuç). Anahtarı her çizimde hash’lemek yerine elemanın revizyon sayacından ya da kimlik eşitliğinden üretmek; iOS’taki `String(describing:)` mutlaka kalkmalı. Etki: B4 çalkalanması ve B5 kare maliyeti tamamen kalkar. Faz 1’in en değerli maddesi.

**O6f. “Çok elemana aynı efekt” = grup/katman efekti.** 50 seçili elemana aynı efekt uygulanınca 50 hesap yerine seçimi tek gruba çizip efekti bir kez uygulama seçeneği (Photoshop katman stilleri, Krita filtre katmanları, Figma grup efektleri). Teori: maliyet N × eleman alanı yerine birleşik alan olur. Ayrıca aynı görünümlü elemanlar aynı sonucu paylaşır (flyweight): kopyalanmış 30 yıldız tek sonuç kullanır. Etki: 50 elemana bulanıklıkta 10–50 kat. Görsel fark: grup efekti elemanlar arasında da yayılır (gölgeler birleşir); bu yüzden “Her elemana ayrı / Gruba tek” seçimi sunulmalı, varsayılan bugünkü davranış kalmalı.

**O6g. Efekt penceresi önizlemesi.** 320 px önizleme iyi; kaydırıcı sürüklenirken 160 px, bırakınca 320 px; “Uygula” arka planda, ilerleme göstergesiyle.

### O7. Fırça izlerini pişirme ve piksel fırçası bağlamını daraltma

**Ne:** Piksel fırçası bağlamını bütün listeden değil uzamsal indeksten, yalnızca izin bölgesine değenlerden almak; bağlam taban yamasını katman + döşeme sürümüyle saklamak; `PICTURE_BUDGET`’ı cihaz sınıfına göre ölçeklemek (düşük RAM \~250 000, güçlü cihaz 1 000 000+); Picture’ı olmayan izlerin `FloatArray`’lerini bir kez hesaplayıp saklamak.

**Teori:** Değişmeyen girdinin sonucunu saklamak; O(N²) → yaklaşık O(N log N).

**Etki:** Sulu boya/karıştırma ağırlıklı çizimlerde baştan çizimde 2–10 kat. **Maliyet:** Düşük–orta (Faz 1–2).

### O8. Nokta verisini paketlemek

**Ne:** Motor içinde `List<StrokePoint>` yerine iz başına paketlenmiş `PointBuffer` (tek `FloatArray`; basınç/eğim yoksa o alanlar tutulmaz). Kayıt biçimi değişmez. Her `Stroke`’a bir `revision` sayacı (O6e ve önbellek anahtarları için).

**Teori:** Nesne başlığı ve referans yükü kalkar (nokta başına \~40–56 bayttan \~8–32 bayta), veri ardışık olur, çizimde ayırma olmaz. Düşük uçlu ART cihazlarda GC duraklamaları doğrudan kare kaçırma olarak görünür.

**Etki:** Büyük belgelerde bellek 2–5 kat azalır, ara ara takılmalar düşer. **Maliyet:** Yüksek (model katmanı, iki platform); Faz 4, önce GC payı ölçülmeli.

### O9. iOS’a özel: çizimi GPU bileşimine taşımak

1. Önbellek resmini bir alt `CALayer`’ın `contents`’ine koymak; kaydırma/yakınlaştırmada yalnızca `transform` değişir (yeniden çizim yok).
2. Canlı çizgi ve seçim süslerini ayrı küçük katmanlarda tutmak; `setNeedsDisplay(_ rect:)` ile yalnızca kirli dikdörtgen.
3. Kâğıt gölgesini her karede bulanıklaştırmak yerine `CALayer.shadowPath` ya da hazır gölge resmiyle vermek.
4. Arka plan desenini bir kez döşeme resmine çizip desen olarak kullanmak.
5. Sona eklemede yeni bitmap yerine kalıcı bir `CGContext`’e çizmek.
6. Efekt anahtarını düzeltmek (O6e), efektleri Core Image/vImage’e taşımak (O6c).

**Teori:** Apple’ın Improving Drawing Performance rehberi: `setNeedsDisplay`’i seyrek çağır, güncelleme dikdörtgeniyle sınırla. `draw(_:)` CPU’da çizip bütün tamponu her seferinde GPU’ya yükler; `CALayer` içeriği bir kez yüklenir, dönüşümler GPU’da neredeyse bedavadır.

**Etki:** iPhone 8 / iPad 5’te çizerken ve kaydırırken ana iş parçacığı CPU süresi büyük ölçüde düşer. **Maliyet:** Orta (Faz 1: 3, 5, 6; Faz 2: 1, 2, 4). Uzun vadede 2B için Metal çizici (3B’deki `MetalRenderer3` paylaşılabilir) Faz 4 araştırması.

### O10. Android’e özel: donanım hızlandırmalı döşemeler

**Ne:** API 29+ cihazlarda döşeme/katman içeriğini `RenderNode` görüntü listesi olarak kaydedip GPU’da oynatmak; API 31+’da birleştirme ve efektte `RenderEffect`. API 23–28’de yazılımsal döşeme yolu kalır.

**Teori:** `RenderNode` komutları bir kez kaydeder; opaklık ve dönüşüm değişiklikleri komutları yeniden üretmeden uygulanır. **Etki:** Orta/üst sınıfta katman ayarları GPU’ya geçer; en zayıf cihaza doğrudan etkisi yok, bu yüzden Faz 4.

### O11. Zaman dilimleme ve iş önceliği

**Ne:** Baştan çizim ve efekt işlerini döşeme başına küçük işlere bölmek, önceliklendirmek (görünür → yakın → ön yükleme), her parçadan sonra iptal kontrolü (bugünkü `checkpoint` eleman başına yapıyor, iyi). Ana iş parçacığındaki artımlı çizimi (`drawIntoViewportCache`) kare başına \~6 ms bütçeyle sınırlamak, aşanı arka plana atmak.

**Teori:** Oyun motorlarındaki kare bütçesi ve iş kuyruğu. Atlassian’ın Confluence Whiteboards çizicisi de oyun motoru mimarisinden esinlenip 5 000 eleman + 50 ortak çalışanda 60 fps hedefini görünürlük ayıklaması ve sanal döşemeyle tutuyor. **Etki:** Toplam işi azaltmaz, algılanan donmayı kaldırır.

### O12. Çizgi roman moduna özel

1. **Sayfa başına önbellek:** yalnızca açık sayfa tam çözünürlükte; komşu sayfalar ve sayfa şeridi düşük çözünürlüklü küçük resim.
2. **Yazı/balon:** `StaticLayout` önbelleğini cihaz sınıfına göre 256–512’ye büyütmek, anahtarı metin revizyonundan üretmek, düzeni arka planda kurmak; balon dış çizgisi önbelleği (48) de aynı.
3. **Hız/odak/patlama çizgileri:** yüzlerce ayrı eleman yerine çok alt yollu tek bir bileşik eleman (tek `Path`, tek Picture); düzenleme bilgisi zaten saklanıyor.
4. **Tram:** noktaları tek tek çizmek yerine bir hücrelik desen bitmap’iyle `BitmapShader` (tüm sürümler) ya da AGSL desen gölgelendiricisi (API 33+); iOS’ta `CGPattern`.
5. **Panel kırpması:** panel dışına taşan kısımlar için fırça motoru çalışmasın.

**Etki:** 64+ yazılı sayfada yazı düzeni maliyeti neredeyse sıfıra iner; hız çizgili panellerde eleman sayısı onlarca kat azalır; tram alanında binlerce çizim komutu bire iner.

### O13. Cihaz sınıfına göre uyarlanır kalite

- **LOW:** efekt ölçeği 0,5×; hareket sırasında canlı efekt önizlemesi yok (son sonuç gösterilir); en fazla 3 katman bitmap’i; ön yükleme halkası 1; kaydırma sırasında kenar yumuşatma kapalı, bırakınca açık.
- **MID/HIGH:** tam kalite, geniş önbellek.
- **Dinamik:** kare süresini ölçüp (Android JankStats, iOS `CADisplayLink`) üst üste kare kaçırılırsa bir kademe düşmek.
- Ayarlarda “Performans modu” (Otomatik / Kalite / Hız).

**Teori:** Sabit zaman bütçesine sığmak için kaliteyi değişken yapmak (oyunlardaki dinamik çözünürlük). `DeviceCaps.Tier` zaten var.

### O14. Ölçüm altyapısı (her şeyden önce)

- **Android:** Macrobenchmark senaryo testleri (kare süresi yüzdelikleri), JankStats, Perfetto izleri (`Trace.beginSection`: baştan çizim, efekt, katman birleştirme), Baseline Profile.
- **iOS:** `os_signpost` + Instruments (Time Profiler, Core Animation), XCTest performans ölçütleri.
- **Test sahneleri (iki platformda aynı dosyalar):** S1: 2 000 fırça izi + 300 nesne, 8 katman (2’si çarpma modunda, 1’i kırpmalı). S2: 50 elemana gölge + Gauss bulanıklığı + parıltı. S3: çizgi roman, 6 sayfa × 6 panel, sayfa başına 40 balon, hız çizgileri ve tram. S4: 10 000 küçük eleman (not modu, el yazısı).
- **Senaryolar:** çiz, seç, 200 elemanı taşı, geri al, katman opaklığını sürükle, yakınlaştır, sayfa değiştir, efekt uygula.
- **Cihazlar:** en az bir 2 GB / 4 çekirdek Android (API 24–27), bir orta sınıf Android, iPhone 8 ya da iPad 5. Device Farm’da düşük uçlu Android cihazlar da seçilebilir.

## Aşamalı plan

Faz 1 mimariyi bozmadan en büyük donma kaynaklarını kaldırır ve tek başına yayınlanabilir; Faz 2’nin uzamsal indeksi Faz 3’ün döşeme motorunun temelidir; Faz 4 ancak ölçüm gerekçe gösterirse yapılır.

| Faz | Süre (tahmini) | İçerik | Kabul ölçütü |
| --- | --- | --- | --- |
| 0. Ölçüm | 1 hafta | O14: test sahneleri S1–S4, benchmark ve iz noktaları, en zayıf cihazlarda temel ölçüm | S1–S4 için kare süresi ve baştan çizim süresi tablosu (bu belgedeki tahminleri doğrular ya da düzeltir) |
| 1. Hızlı kazançlar | 1–2 hafta | O6e (ayrı efekt önbelleği, revizyon anahtarı, iOS `String(describing:)` kaldırma), O6d (arka planda beklememe + havuz), O6a (ekran çözünürlüğünde efekt), O5 (dar `saveLayer`), O11 ana iş parçacığı bütçesi, O12.2 (yazı önbelleği), O7 (bağlamı sınırla süz, Picture bütçesi), O9.3/5/6 (iOS gölge, kalıcı bağlam, efekt anahtarı) | S2’de baştan çizim ≥ 10 kat hızlı; ana iş parçacığında 50 ms+ iş yok; golden image testleri birebir |
| 2. Seçim ve katman | 2–4 hafta | O4 (uzamsal indeks), O2 (alt/seçili/üst + katman bitmap’leri), O6b (piramit / çift Kawase), O6c (Toolkit, Core Image, vImage), O6f (grup efekti seçeneği), O9.1/2/4 (iOS CALayer), O12.3/4 (bileşik hız çizgisi, tram deseni) | 200 elemanı taşırken zayıf cihazda ≥ 30 fps, orta cihazda 60 fps; katman opaklığı sürüklenirken baştan çizim yok |
| 3. Döşeme motoru | 4–6 hafta | O1 (döşeme + kirli alan), O3 (LOD/mip), O11 (döşeme işleri ve öncelik), O12.1/5 (sayfa önbelleği, panel ayıklama), O13 (uyarlanır kalite + Performans modu) | Tek eleman düzenleme maliyeti eleman sayısından bağımsız (S1 ve S4 aynı mertebe); yakınlaştırmada ilk net görüntü < 150 ms |
| 4. Araştırma | ayrı karar | O8 (PointBuffer), O10 (RenderNode / RenderEffect / AGSL), iOS Metal 2B çizici, GPU fırça izi çizimi (Ciallo yaklaşımı, Jetpack Ink) | Prototip + ölçüm raporu, sonra uygulama kararı |

Her faz Android ve iOS’ta birlikte yapılır; kabul ölçütleri iki platformda aynı test sahneleriyle ölçülür.

## Beklenen etki özeti

En büyük sıçrama efektli ve çok katmanlı sahnelerde Faz 1’de, eleman sayısından bağımsızlık Faz 3’te gelir (değerler en zayıf cihaz için koddan çıkarılmış tahmindir).

| Senaryo | Bugün | Faz 1 sonrası | Faz 3 sonrası |
| --- | --- | --- | --- |
| 50 efektli elemanlı sayfada bir elemanı seçmek | Bütün sahne + önbelleğe sığmayan bütün efektler yeniden; saniyeler mertebesi | Efektler ekran boyunda ve önbellekte kalır; 10–50 kat kısa | Yalnızca seçilenin döşemeleri; eleman sayısından bağımsız |
| Aynı efekti 50 elemana uygulamak | 50 × 1600 px’e kadar, tek iş parçacığı, saf Kotlin/Swift | 50 × ekran boyu, çok iş parçacığı | Grup efekti seçeneğiyle 1 hesap; SIMD/GPU yolu |
| 200 elemanı birlikte taşımak | Başta ve sonda baştan çizim, her karede 200 eleman | Dar ara katmanlarla daha hafif | 3 bitmap birleşimi, kare başı sabit maliyet |
| Katman opaklığı kaydırıcısı | Her değerde baştan çizim | Dar ara katmanlar | Yalnızca katman bitmap’lerinin birleşimi |
| Yakınlaştırma bitişi | Bütün görünüm yeni ölçekte baştan | Aynı, daha ucuz elemanlarla | Kademeli netleşme, hazır mip düzeyi anında |
| 64+ balonlu çizgi roman sayfası | Her baştan çizimde yazı düzenleri yeniden | Düzenler önbellekte | Sayfa ve döşeme önbelleği |
| iOS’ta çizerken kaydırma | Her karede bütün ekran CPU’da + gölge bulanıklığı | Gölge ve bitmap kopyası kalkar | GPU bileşimi, CPU’da yalnızca kirli alan |

## Riskler ve korunma

Asıl risk görsel farklılık; her fazdan önce piksel karşılaştırmalı test seti kurulmalı.

- **Görsel birebirlik:** Silgi-katman kuralları, piksel fırçasının alttakini okuması, kırpma tabanı, maskeler ve alfa kilidi yeni yollarda aynı sonucu vermeli. S1–S4 ve mevcut Robolectric/XCTest ekran görüntüsü testleriyle golden image karşılaştırması.
- **Bellek:** Döşeme, katman ve efekt önbellekleri tek bir bütçe yöneticisinden pay almalı (bugünkü `DeviceCaps.cache` / `onTrim` düzeni genişletilebilir). Bellek uyarısında önce ön yükleme döşemeleri, sonra mip düzeyleri, en son görünür döşemeler atılır.
- **İki platform eşliği:** Her madde Android ve iOS’ta aynı fazda; ortak test sahneleri ve ortak kabul ölçütleri bunu zorlar.
- **Grup efekti davranış farkı:** O6f açık bir seçim olarak sunulur, varsayılan bugünkü davranış kalır.
- **Kapsam:** Faz 3 büyük bir değişiklik; Faz 1–2 tek başına da belirgin iyileşme getirir.

## Yeterli mi? Açıklar ve derin araştırma önerileri

**Kısa cevap:** Faz 1–3, bugün cihazı donduran üç ana nedeni kapatıyor: her değişiklikte tüm görüntünün yeniden çizilmesi, efektlerin çizim sırasında eşzamanlı hesaplanması ve 24 MB’lık ortak önbelleğin taşması. Ama “en zayıf cihazda, olabildiğince çok elemana efekt” hedefi için yeterli değil. Beş alan açık kalıyor:

1. **Vektör ve fırça çizimi hâlâ CPU’da.** Önbellek her şeyi hızlandırır ama önbelleğin ilk dolumu ve yakınlaştırma sonrası yeniden dolum CPU raster hızına bağlı kalır.
2. **Bellek ve çöp toplayıcı.** Her nokta ayrı bir `StrokePoint` nesnesi; geri al geçmişi tüm belgenin anlık kopyalarını tutuyor. 2 GB cihazda GC duraklamaları takılma olarak görünür.
3. **Depolama.** Kayıt her seferinde tüm belgeyi tek bir Room satırına yazıyor (not alma bölümünde ayrıntılı).
4. **Isınma (termal).** Zayıf cihazlar 5–10 dakika yoğun çizimden sonra frekans düşürür; plan bunu şimdilik izlemiyor.
5. **Metin ve büyük görseller.** Çok balonlu çizgi roman sayfaları ve büyük fotoğraf katmanları ayrı bir bellek ve yerleşim yükü getiriyor.

Aşağıdaki O15–O23 bu açıkları kapatır. Etki rakamları tahmindir; Faz 0’daki S1–S4 sahneleriyle ölçülüp doğrulanmalı.

### O15. Çizgi sadeleştirme ve eğri uydurma

**Teori:** 120–240 Hz kalem girişi, birbirine çok yakın ve neredeyse doğrusal binlerce nokta üretir. Ramer–Douglas–Peucker (Ramer 1972; Douglas ve Peucker 1973) yukarıdan aşağı çalışır: uç noktaları birleştirir, bu doğrudan en uzak noktayı ε hatasından büyükse tutar ve iki yarıyı özyinelemeli işler. Visvalingam–Whyatt (1993) aşağıdan yukarı çalışır: her adımda komşularıyla en küçük üçgen alanını oluşturan noktayı atar; görsel olarak daha doğal sonuç verir. Schneider (1990) kalan noktalara kübik Bézier uydurur, böylece yüzlerce nokta birkaç eğri parçasına iner.

**Uygulama:** (a) Kayıtta ε ≈ 0,25 px (belge birimi) ile kayıpsıza yakın sadeleştirme; basınç ve eğim değerleri korunan noktalarda kalır. (b) LOD için ekran biriminde ε ≈ 0,5 px: uzaklaştırınca çizgi daha az noktayla çizilir (O3 ile birlikte). (c) Ham çizgi, düzenleme gerekirse geri alınabilir biçimde ayrı tutulabilir.

**Beklenen etki:** El yazısı ve serbest çizimde nokta sayısında tipik olarak 3–10 kat azalma (tahmin), buna bağlı olarak Picture kaydı, path oluşturma, isabet testi ve dosya boyutu aynı oranda küçülür. Not alma modunda en büyük kazanç budur.

### O16. Bellek yapısı: nokta tamponu ve kalıcı veri yapıları

**Teori:** O8’deki PointBuffer (yapı dizisi yerine dizi yapısı, `FloatArray`) nesne başına \~16–24 bayt başlık yükünü ve GC taramasını kaldırır. Geri al için iki yol var: (1) komut kaydı (sadece değişikliği saklamak), (2) yapısal paylaşımlı kalıcı listeler. RRB-Vector (Stucki ve ark., ICFP 2015) ekleme, bölme ve birleştirmeyi neredeyse sabit zamanda yapar ve eski sürümlerle ortak düğümleri paylaşır.

**Uygulama:** `DocumentState` içindeki sayfa ve katman listelerini `kotlinx.collections.immutable` kalıcı listeleriyle değiştirmek; katman işlemlerinde tüm sayfaları `map` etmek yerine sadece etkilenen sayfayı değiştirmek.

**Beklenen etki:** Geri al belleği belge boyutuyla değil değişiklik boyutuyla orantılı olur. 1000+ çizgili belgelerde düzenleme başına kopyalama maliyeti O(N)’den O(log N)’e iner, GC duraklamaları belirgin azalır.

### O17. GPU’da vektör ve fırça çizimi (araştırma hattı)

**Teori:** Vektör yollarını GPU’da çizmenin üç ana ailesi var. *Stencil-then-cover* (Kilgard ve Bolz 2012): yol önce şablon tamponuna sarılım sayısı olarak yazılır, sonra tek bir kaplama çizimiyle boyanır. *Eğri üçgenleri* (Loop ve Blinn 2005): kuadratik ve kübik eğriler, piksel kabuğunda örtük denklemle değerlendirilen üçgenlere dönüşür. *Tarama çizgisi/şerit* yaklaşımları (Li, Hou ve Zhou 2016; Vello’nun sparse strips çalışması): yol, GPU’da paralel işlenen yatay şeritlere ayrılır; Li ve ark. hareketli sahnelerde tutarlı \~10 kat hız bildiriyor.

**Açık kaynak:** Rive Renderer (MIT) yumuşatılmış yolları üçgen yamalarına çevirir; Apple GPU’larında pixel local storage kullanır, Qualcomm’da framebuffer fetch yavaş olduğu için kapatır. Bu tam bizim zayıf cihaz dağılımımızla ilgili bir bilgi. Vello ağırlıkla compute shader kullanır; compute’u zayıf GPU’lar için `vello_hybrid` ve `vello_cpu` deneysel.

**Uygulama önerisi:** En zayıf cihazlar GLES 3.0 seviyesinde ve compute zayıf. Bu yüzden Vello’nun compute yolu değil, Rive tarzı üçgen yolu veya stencil-then-cover değerlendirilmeli. İlk adım: tek tip fırçalı düz çizgileri GPU üçgen şeridi olarak çizen bir deneme ve S1–S4’te karşılaştırma.

**Beklenen etki:** Önbellek dolumu ve yakınlaştırma sonrası yeniden çizim çok daha hızlı (deneme olmadan rakam vermek doğru olmaz). **Risk:** yüksek; çizim birebir aynı görünmeli, sürücü farkları büyük. Faz 4.

### O18. Isınma ve sürdürülebilir performans

**Teori:** Mobil SoC’ler sıcaklık sınırına yaklaşınca frekansı düşürür; ilk dakikada akıcı olan bir sahne 10. dakikada takılır. Android ADPF Thermal API (`PowerManager.getThermalHeadroom`, API 30) önümüzdeki saniyelerde ne kadar pay kaldığını 0–1 arasında verir; 0,85 civarı hafif kısma başlangıcıdır ve en fazla 10 saniyede bir sorgulanmalı. Daha eski sürümlerde `getCurrentThermalStatus` (API 29) ve `Window.setSustainedPerformanceMode` (API 24, cihaza bağlı) var. iOS’ta `ProcessInfo.thermalState`.

**Uygulama:** O13’teki uyarlanır kaliteye girdi olarak bağlanır: pay azaldıkça canlı efekt önizleme çözünürlüğü, MSAA ve ikinci arka plan işçisi kısılır.

**Beklenen etki:** Uzun çizim oturumlarında kare süresi dalgalanması ve ani donmalar azalır; pil tüketimi düşer.

### O19. Metin yerleşimini arka plana almak

**Teori:** Metin yerleşimi (satır kırma, glif ölçümü) pahalıdır. `PrecomputedTextCompat` bu işi arka plan iş parçacığında yapar; tam destek API 29+, API 21–28 arası iç yerleşim önbelleğiyle çalışır. Android ekibi RecyclerView’da işin %90’ından fazlasının UI iş parçacığından çıktığını bildiriyor (tek makale, ölçüm değil).

**Uygulama:** `TextRenderer` LRU’su (64) balon sayısına göre büyütülür; her balon metni bir kez arka planda ölçülüp Picture olarak saklanır; iOS’ta `CTFramesetter` sonuçları aynı şekilde önbelleğe alınır.

**Beklenen etki:** 30+ balonlu çizgi roman sayfasında kaydırma ve yakınlaştırma sırasında metin kaynaklı takılmalar kalkar.

### O20. Büyük görseller

**Teori:** 12 MP bir fotoğraf ARGB\_8888’de \~48 MB’tır; 2 GB cihazda tek başına önbelleğin iki katı. Çözüm, ekranda gereken çözünürlükten fazlasını asla belleğe almamak: `inSampleSize` ile alt örnekleme, yakınlaştırmada `BitmapRegionDecoder` ile sadece görünen karoları çözme (subsampling-scale-image-view’in yaptığı), sadece gösterilen görsellerde `Bitmap.Config.HARDWARE` (API 26+, GPU belleğinde), yeniden kullanım için `inBitmap` havuzu. iOS’ta ImageIO `CGImageSourceCreateThumbnailAtIndex` ile çözmeden küçültme (WWDC18 “Image and Graphics Best Practices”).

**Beklenen etki:** 2 kat alt örnekleme belleği 4 kat azaltır; fotoğraf katmanlı sahnelerde önbellek taşması ve OOM riski büyük ölçüde kalkar.

### O21. Depolama: belge başına tek satır yerine parçalı kayıt

Tüm modları etkiler ama en çok not alma modunu; ayrıntısı “Not alma modu” bölümünde (N1–N3).

### O22. Ölçüm araçlarını genişletmek

O14’e ek olarak: Android GPU Inspector (AGI) ile GPU sayaçları ve kare profili, Arm Performance Studio (Streamline) ile Mali cihazlarda CPU/GPU zaman çizelgesi, Perfetto bellek izleri; iOS’ta Instruments Allocations ve Metal System Trace. Zayıf GPU’da darboğazın CPU mu, bant genişliği mi, parça gölgelendirici mi olduğunu bunlar ayırır.

### O23. Ortak yerel çekirdek (uzun vade)

**Teori:** Aynı efekt ve raster kodunun Kotlin ve Swift’te iki kez yazılması hem bakım hem hız sorunu. Masaüstü planındaki C17 `dg_core` mobilde de kullanılırsa NEON SIMD ile efektler ve fırçalar tek yerde hızlandırılır. Blend2D (zlib lisansı) AArch64 ASIMD için JIT üreten bir CPU 2B motoru; çok iş parçacıklı bağlamı üçüncü taraf kaynaklarda deneysel olarak anılıyor.

**Beklenen etki:** Efekt döngülerinde SIMD ile birkaç kat hız (tahmin), üç platformda tek davranış. **Risk:** yüksek, JNI/FFI ve derleme altyapısı gerekir. Faz 4 sonrası.

**Sonuç:** Önce Faz 0 ölçümü, sonra Faz 1–3. O15, O16, O18, O19, O20 görece düşük riskli ve Faz 1–2’ye eklenebilir; O17 ve O23 ölçümler gerekli gösterirse açılacak araştırma hatları.

## Not alma modu

### Bugün nasıl çalışıyor

Not alma (`CanvasKind.NOTES`) aynı `DrawingCanvas` motorunu kullanıyor; belge `pages: List<List<Stroke>>` olarak tutuluyor ve ekranda sadece geçerli sayfa çiziliyor. Bu yüzden 2B plandaki her madde (O1–O16) not alma için de geçerli. İyi olanlar: el yazısı tanıma `PAUSE_MS` beklemesinden sonra `Dispatchers.Default` üzerinde çalışıyor; çizgili/kareli kağıt deseni karo bitmap’le çiziliyor; kayıtlar `CanvasSaveQueue` ile birleştiriliyor.

### Bulunan darboğazlar

1. **Her kayıtta tüm defter yazılıyor.** `CanvasRepository.saveDocument` tüm sayfaları `ContentCodec.encodePages` ile tek bir bayt dizisine kodlayıp `canvases.content` sütununa yazıyor. Çizgi başına kodlama önbelleği CPU’yu azaltıyor ama yazılan bayt hâlâ tüm defter kadar. 50 sayfalık bir defterde bir harf yazmak birkaç MB yazmak demek.
2. **Kütüphane listesi tüm belgelerin içeriğini okuyor.** `CanvasDao.observeAll` = `SELECT * FROM canvases`, yani liste açılınca ve veritabanındaki her değişiklikte (her kayıt dahil) tüm tuvallerin içerik BLOB’ları okunuyor. Çözme işi önbellekte ama okuma değil. Liste akışı düzenleme sırasında da dinleniyorsa, her otomatik kayıt tüm kütüphaneyi diskten yeniden okutur (doğrulanmalı).
3. **Tek satır boyut sınırı.** Android `CursorWindow` varsayılanı yaygın olarak \~2 MB olarak bildiriliyor; bir satır buna sığmazsa “Row too big to fit into CursorWindow” hatası alınır. API 28’den önce pencere boyutu ayarlanamıyor, minSdk 23 olduğu için büyük defterler açılamama riski taşıyor. (Bu, performanstan önce veri kaybı görünümü riski.)
4. **Açılışta tüm sayfalar çözülüyor ve bellekte tutuluyor.** Sayfa sayısı arttıkça açılış süresi ve bellek doğrusal büyüyor.
5. **Katman işlemleri tüm sayfaları dolaşıyor.** `LayerController` katman silme/birleştirme gibi işlemlerde `canvas.pages.map { ... }` ile her sayfanın her çizgisini kopyalıyor; geri al geçmişi de tüm `DocumentState`’i saklıyor.

### Öneriler

**N1. Sayfa başına kayıt.** *Teori:* Yazma büyümesi (write amplification): küçük bir değişiklik için büyük bir blok yeniden yazılır. Belgeyi `note_pages(docId, index, rev, blob)` gibi sayfa satırlarına ve küçük bir üst bilgi satırına bölmek, sadece kirli sayfanın yazılmasını sağlar. Android ekibi de sorguları tek `CursorWindow`’a sığdırmayı öneriyor. *Etki:* Kayıt maliyeti O(defter) yerine O(değişen sayfa); 50 sayfalık defterde \~50 kat daha az yazım (tahmin), 2 MB satır riski ortadan kalkar. Eski tek satırlı biçimden otomatik geçiş (Room migration) gerekir.

**N2. Kütüphane listesinde içerik okumamak.** Liste sorgusu `content` sütununu atlayan bir projeksiyon (`SELECT localId, name, kind, updatedAt, ...`) ve ayrı küçük resim dosyası kullanmalı. *Etki:* Kütüphane açılışı belge sayısı ve boyutundan bağımsız hızlı olur; düzenleme sırasındaki gereksiz disk okumaları biter. Düşük emek, yüksek etki: Faz 1’e alınmalı.

**N3. Tembel sayfa yükleme ve sayfa LRU’su.** Bellekte sadece geçerli sayfa ve iki komşusu tam çözülü; diğerleri küçük resim olarak tutulur. Sayfa değiştirirken komşu sayfa arka planda önceden çözülür ve viewport önbelleği hazırlanır. *Etki:* Bellek sayfa sayısından bağımsız sabit kalır; 100+ sayfalık defter 2 GB cihazda açılabilir.

**N4. Sayfa içi ekleme günlüğü (append log).** *Teori:* Log yapılı depolama (Rosenblum ve Ousterhout 1992): değişiklikler dosyanın sonuna eklenir, ara sıra sıkıştırılır. Yeni bir çizgi eklemek sadece o çizginin baytlarını yazar; silme ve taşıma küçük kayıtlar olarak eklenir; sayfa kapanınca veya günlük büyüyünce tek seferde sıkıştırılır. *Etki:* Yazarken kayıt maliyeti çizgi boyutu kadar olur; ani kapanmada en fazla son birkaç çizgi kaybolur. N1’den sonra, Faz 3.

**N5. El yazısında O15 sadeleştirme.** Not alma çok sayıda kısa ve yoğun örnekli çizgiden oluşur; kayıtta Ramer–Douglas–Peucker veya Visvalingam–Whyatt ile nokta sayısı düşürülür. *Etki:* Dosya boyutu, açılış süresi ve çizim süresi birlikte azalır.

**N6. Sayfa kapsamlı geri al ve katman işlemleri.** Katman işlemleri sadece değişen sayfaları kopyalar (O16 kalıcı listeler); geri al geçmişi tüm belge yerine değişen sayfa veya komut tutar. *Etki:* Büyük defterde katman işlemi ve geri al anında olur, geçmiş belleği küçülür.

**N7. Düşük gecikmeli mürekkep.** Bugünkü `FrontBufferInk` korunur; Jetpack Ink (`androidx.ink`) kütüphanesinin çizgi ağı üretimi ve ön tampon çizimi referans olarak incelenir. Vektör silgi için ink’in şekil kesme işlemleri, çizgiyi piksel yerine geometriyle bölmeyi sağlar; bu da silgi katı (per-layer saveLayer) maliyetini kaldırır.

**N8. Tanıma sonuçlarını saklamak.** El yazısı tanıma sonucu (arama dizini) sayfa başına ayrı saklandığında açılışta tanıma yeniden çalışmaz; sadece değişen sayfa yeniden tanınır.

*Not:* Bulgular Android kodundan; iOS’ta aynı kayıt yapısının olup olmadığı Faz 0’da kontrol edilmeli.

## 3B çizim modu

### Bugün nasıl çalışıyor

**Android:** `Sketch3DViewport` normalde GPU yolunu (`Model3DGlView`, OpenGL ES **2.0**, `RENDERMODE_WHEN_DIRTY`) kullanıyor. Hızlı modda MSAA 4/2/0 ve 0,75 ölçek var; bunlar doğru kararlar. `GlRenderer3` her çizgi için ayrı bir VBO tutuyor (nesne kimliğiyle önbellekte, nesne değişince yeniden yükleniyor) ve her çizgiyi ayrı bir `drawArrays` çağrısı ve ayrı uniform’larla çiziyor; opak ve yarı saydam için iki geçiş, ayrıca gölge geçişi ve ızgara var. Katmanda gelişmiş karışım modu, kırpma veya maske olduğunda (`Layers3.needsSoftware`) tüm sahne yazılım çiziciye (`model3d/Renderer.kt`) düşüyor: tek iş parçacıklı Kotlin z-tamponu, her karede yeni `IntArray`/`FloatArray`, 320–1000 px, boşta 2 kat süper örnekleme.

**iOS:** `MetalRenderer3` istek üzerine çiziyor (`isPaused`, `setNeedsDisplay`), bu iyi. Ama her karede ana iş parçacığında `MetalRenderer3.build` tüm sahneyi CPU’da yeniden kuruyor: her köşe `view.project` ile CPU’da ekrana izdüşürülüyor, ışık terimleri CPU’da hesaplanıyor, gölge ızgarası (160 px) yeniden üretiliyor. Sonra 4 KB’tan büyük her köşe dizisi için o karede yeni bir `MTLBuffer` oluşturuluyor. Yazılım yedeği `Renderer3D.swift` aynı koşullarda devreye giriyor.

### Bulunan darboğazlar

1. **Çizim çağrısı sayısı.** 2000 çizgili bir sahne kare başına 2000+ `drawArrays` ve uniform değişikliği demek. Arm, mobilde kare başına yaklaşık 50–500 çizim çağrısını hedef gösteriyor; zayıf CPU’da sürücü yükü kare süresinin büyük kısmını yer.
2. **iOS’ta kamera her döndüğünde tüm geometri CPU’da yeniden hesaplanıyor.** Döndürme, yakınlaştırma ve seçim, köşe sayısıyla orantılı CPU işi ve bellek ayırma doğuruyor; üstelik ana iş parçacığında.
3. **iOS’ta her karede yeni GPU tamponu.** Apple’ın Metal rehberi render döngüsünde kaynak oluşturmamayı, dinamik veri için sabit sayıda tamponu döngüyle kullanmayı (üçlü tampon) öneriyor.
4. **Yazılım yedeği uçurumu.** Tek bir katmana gelişmiş karışım modu vermek tüm sahneyi GPU’dan tek çekirdekli CPU çiziciye düşürüyor; kare süresi 10 kat ve daha fazla artabilir (ölçülmeli).

### Öneriler

**D1. Çizgileri toplu VBO’larda birleştirmek (batching).** *Teori:* GLES 2.0’da örnekleme (instancing) çekirdekte yok; en etkili yol, aynı pipeline ve karışım moduna sahip çizgileri katman başına tek büyük VBO’ya koyup tek çağrıda veya birkaç aralıkta çizmek. Renk, opaklık ve kalınlık gibi çizgiye özgü değerler uniform yerine köşe özniteliği olur. Yeni çizgi `glBufferSubData` ile sona eklenir; silme, boşluğu işaretleyip ara sıra sıkıştırmayla yapılır. *Etki:* Çağrı sayısı binlerden onlara iner; zayıf cihazda 3B sahnenin taşıyabileceği çizgi sayısı birkaç kat artar (tahmin).

**D2. iOS: izdüşümü GPU’ya taşımak ve kalıcı tamponlar.** *Teori:* Köşeler dünya koordinatında bir kez GPU tamponuna yüklenir; kamera değişince sadece model-görünüm-izdüşüm matrisi (`setVertexBytes`, 64 bayt) güncellenir; ışık vertex/fragment shader’da hesaplanır. Değişen veri için üç tamponlu halka ve `DispatchSemaphore` kullanılır. *Etki:* Kamera hareketinde kare başına CPU işi O(köşe)’den O(1)’e iner; döndürme büyük sahnelerde bile akıcı olur. 3B’de en büyük ve en az riskli kazanç; Faz 1.

**D3. Gelişmiş karışım ve maskeyi GPU’da yapmak.** *Teori:* Kırpma ve maske şablon (stencil) tamponuyla yapılır. Gelişmiş karışım modları için üç yol var: `KHR_blend_equation_advanced` (destekleyen sürücülerde donanımda), `EXT_shader_framebuffer_fetch` (shader hedef rengini okur) veya her yerde çalışan ping-pong: katman ayrı FBO’ya çizilir, sonra karışım shader’ıyla birleştirilir. Metal’de Apple GPU’ları fragment shader’da hedef rengi okuyabilir (programlanabilir karışım). *Etki:* Yazılım yedeğine düşüş neredeyse tamamen kalkar; en kötü kare süresi bir kademe iyileşir. Yazılım çizici sadece GPU hatasında son yedek olarak kalır.

**D4. Yazılım yedeğini hızlandırmak.** *Teori:* Ekranı karolara bölüp üçgenleri karolara dağıtmak (binning) ve karoları çekirdeklere paylaştırmak, Larrabee (Seiler ve ark. 2008) ve mobil GPU’ların karo tabanlı mimarisinin temelidir. 4×A53’te 3–3,5 kat paralel hız beklenebilir (tahmin). Kare başına yeni dizi ayırmak yerine tamponları yeniden kullanmak GC’yi kaldırır. *Etki:* Yedek devreye girdiğinde bile etkileşim kullanılabilir kalır.

**D5. Sıralamasız saydamlık (isteğe bağlı).** *Teori:* Weighted Blended OIT (McGuire ve Bavoil, JCGT 2013) yarı saydam yüzeyleri sıralamadan, derinliğe göre azalan ağırlıklarla toplayıp tek birleştirme geçişinde çözer; sonuç yaklaşık ama zamanla kararlıdır. Kayan noktalı render hedefi (GLES 3.0 + `EXT_color_buffer_half_float`) gerektirdiği için sadece MID/HIGH seviyede açılır. *Etki:* Çok sayıda yarı saydam çizgide sıralama ve çift geçiş maliyeti kalkar.

**D6. Görüş alanı ayıklama, LOD ve köşe sıkıştırma.** Her çizgi ve parça için sınır küresi tutulup kamera dışındakiler çizilmez; seçim (ray picking) için BVH kullanılır. İçe aktarılan veya formülden üretilen ağlar meshoptimizer (MIT) ile sadeleştirilir (Garland–Heckbert 1997 ikinci dereceden hata ölçüsü) ve köşe önbelleği için yeniden sıralanır. Konum ve normaller yarım kayan nokta veya normalleştirilmiş short ile saklanır. *Etki:* Yakınlaştırılmış sahnelerde GPU işi ve VBO belleği yaklaşık yarıya iner (tahmin).

**D7. Gölgeyi önbelleğe almak.** Zemin gölgesi geometri veya ışık değişmedikçe yeniden hesaplanmaz; sadece kamera döndüğünde önceki gölge dokusu/ağı kullanılır. *Etki:* iOS’ta kare başına 160×160 ızgara hesabı ve Android’de gölge geçişinin büyük kısmı kalkar.

**D8. Etkileşimde düşük, boşta yüksek kalite.** Var olan hızlı modun genişletilmesi: sürükleme sırasında MSAA 0 ve 0,75 ölçek, parmak kalkınca 4× MSAA ile tek bir tam kare. O18 ısı payı düşükse boşta kalite de bir kademe azalır.

**D9. Çizgi ağını arka planda üretmek.** Tüp/şerit ağı üretimi ana iş parçacığından alınır; canlı çizgi toplu VBO’nun sonuna artımlı eklenir. *Etki:* Uzun 3B çizgilerde çizim sırasında takılma kalmaz.

**Referans motorlar:** Filament (Google, Apache-2.0) mobil için çerçeve grafiği, tampon halkaları ve malzeme sistemiyle iyi bir örnek; Arm’ın mobil GPU en iyi uygulamalar rehberi çağrı birleştirme ve durum değişikliği maliyetini anlatıyor.

## Hazır şekiller, içerik yükleme ve sıkıştırma

**Karar (Ahmet, 1 Ocak 2027): hesaplanması gerekmeyen her şey uygulamaya gömülü gelir.** Kütüphanedeki şekiller, küçük resimleri, el yazısı ve şekil tanımanın örnek çizimleri ve şablon özellikleri derleme sırasında bir kez üretilip uygulamanın içine konur; cihazda baştan hesaplanmaz. Aşağıdaki H1, H3, H9 ve tablodaki T1, T2, T3, T5, T6 bu karara göre güncellendi.

**Yazı tipleri:** 38 dosya (2,4 MB) uygulamanın içinde kalır ve hiçbir zaman bir yerden indirilmez. Cihazdaki yerel veritabanında (Room) her yazı tipinin kaydı tutulur: ad, tür, desteklediği alfabeler, lisans ve dosya yolu. Dosya sadece kullanıcı o yazı tipini seçtiğinde ya da açılan belge onu kullandığında yüklenir; açılışta hiçbiri yüklenmez. Seçicideki yazı tipi adları derlemede üretilmiş gömülü önizleme resminden gösterilir, böylece listeyi açmak için 38 dosyayı yüklemek gerekmez. Dosyanın kendisi veritabanına BLOB olarak konmaz, çünkü Android yazı tipini bir dosyadan ya da asset’ten açmak zorunda (bellekteki veriden açma API 29’da geliyor, minSdk 23’te yok); veritabanı kaydı asset’teki dosyayı gösterir.

### Şekiller nereden geliyor, nereye kaydediliyor

1. **Uygulamayla gelen vektör şekiller** (fen ve ders şekilleri, hazır çizimler, çocuk şekilleri, pratik şekilleri): dosya değil, Kotlin kodu. `core/content/.../library` altındaki üreteçler (\~1,9 MB kaynak) şekilleri çalışma anında hesaplıyor. `ShapeLibrary.bundledCategories` ilk erişimde bütün kütüphaneyi bellekte kuruyor. Katalog sürümü değişince (ilk kurulum ve her güncelleme) açılışın 3. aşamasında, düşük öncelikli `dg-warmup` iş parçacığında bütün şekiller 512 birimde yeniden üretilip Room’daki `catalog_vectors` tablosuna yazılıyor (`CatalogVectorRepository.seedBundled`).
2. **Sunucudan gelen şekiller:** Günlük iş sunucunun katalog manifestini ETag ile soruyor (değişmediyse gövde inmiyor, bu iyi). Sürüm yeniyse şablonlar (JSON, içinde base64 alanlar), vektörler (v37 ikili biçim, JSON’un \~dörtte biri) ve sinir ağları **tamamen** yeniden indiriliyor ve Room’a `REMOTE` kaynağıyla yazılıyor. Her açılışta `CatalogSyncer.installSaved` bütün sunucu şekillerini açıp (inflate + unpack) birleşik kütüphaneyi bellekte kuruyor.
3. **Seçicideki küçük resimler:** Cihazda çiziliyor (`ShapeFactory.build` + `ShapeRenderer`, ARGB\_8888 bitmap) ve 6–24 MB’lık bellek LRU’sunda tutuluyor. Diske yazılmıyor; uygulama her açıldığında ya da önbellekten düştüğünde yeniden çiziliyor.
4. **Çizgi roman hazır görselleri** (karakter, nesne, efekt, mekân): APK içinde `assets/comic`, 1.639 görsel ve aynı sayıda küçük resim, toplam **58 MB**. Hepsi kayıplı WebP (saydam olanlar ALPH + VP8), bu doğru seçim. Mekânlar 1440×810 ve ortalama \~300 KB. Açarken `inSampleSize` ile küçültülüyor ve LRU’da tutuluyor, bu da iyi. Ek paketler sunucudan indiriliyor (`PackStore`).
5. **Şablonlar:** `assets/templates/*/content.bin` (belgeyle aynı codec) + `cover.webp`. **Sinir ağları:** kaynak dosyalarında `.bin` olarak geliyor, Room’a kopyalanıyor.

### Sıkıştırmayı yeterince kullanıyor muyuz?

**İyi kullanılan yerler:** Belgeler ve şekil yolları noktaları bir öncekinden fark olarak zigzag + değişken uzunluklu tamsayı (varint) ile yazıyor, sonra Deflate (zlib) ile sıkıştırıyor. Bu, Protocol Buffers’ın varint/zigzag kodlamasıyla aynı fikir: küçük farklar 1–3 bayt tutar. Katalog ikili biçimde iniyor, çizgi roman görselleri kayıplı WebP, iOS dil tabloları LZFSE ile sıkıştırılmış.

**Eksik ya da yanlış ayarlı yerler:**

- **Deflate hep en yüksek seviyede (9).** `ContentCodec.encodePages` her kayıtta **bütün belgeyi** `BEST_COMPRESSION` ile yeniden sıkıştırıyor; şekil satırları da 9. seviyede. zlib’de 9. seviye 6. seviyeden belirgin yavaş ama dosyayı genellikle sadece birkaç yüzde küçültür (S5’te ölçülmeli).
- **Görseller çoğunlukla PNG %100.** Seçimi resme çevirme, kırpma ve içe aktarma PNG yazıyor. İçe aktarmada önce PNG kodlanıyor, sonra gerekirse JPEG’e dönülüyor; `smallestEncoding` ise hem PNG hem kayıpsız WebP’yi (çaba 100, en yavaş) kodlayıp küçüğünü seçiyor. Yani büyük bir resim için iki tam kodlama yapılıyor; 4×A53’te bu saniyeler sürebilir.
- **Küçük resimler tek renk ama 4 bayt/piksel.** Şekil küçük resimleri tek mürekkep rengiyle çiziliyor; ARGB\_8888 yerine ALPHA\_8 maske saklanıp çizerken renklendirilirse bellek 4 kat azalır.
- **Katalog güncellemesi farkla değil, tümüyle iniyor.** Tek bir şekil değişse bile bütün vektör dosyası yeniden iniyor ve yazılıyor.
- **HTTP sıkıştırması doğrulanmadı.** OkHttp yanıt gzip’liyse kendiliğinden açar; ama sunucunun (Spring Boot) `server.compression` ayarı ve `application/octet-stream` dahil MIME türleri PC’deki backend’de kontrol edilmeli. Base64 alanlı şablon JSON’u gzip ile belirgin küçülür.
- **Küçük resimler APK’da iki kez.** Çizgi roman küçük resimleri 11 MB tutuyor ve ana görsellerden cihazda da üretilebilir.

### Öneriler

**H1. Kütüphaneyi hazır, gömülü katalog olarak göndermek.** *Teori:* Aynı sonucu her cihazda yeniden hesaplamak yerine bir kez hesaplayıp uygulamaya koymak (önceden hesaplama). iOS bunu zaten yapıyor: `ios/tools/content-export` Kotlin üreteçlerini derleme sırasında çalıştırıp bütün kütüphaneyi tek bir `catalog-vectors.bin` (2,4 MB) ve `catalog-categories.json` olarak uygulamaya gömüyor. Android de aynı dosyayı `assets`’ten okumalı: başta kimlik ve kaydırma tablosu, şekiller gerektikçe açılır. Böylece `seedBundled` ile her güncellemede bütün kütüphaneyi üretip Room’a yazma işi tamamen kalkar; Room’da yalnız sunucudan gelen şekiller kalır. Üreteç kodu (\~1,9 MB kaynak) sadece derleme aracında kalır, uygulamadan çıkar. *Etki:* Kurulum ve güncelleme sonrasındaki ilk açılışta kütüphane üretimi ve yazımı (zayıf cihazda saniyeler, tahmin) sıfırlanır; iki platform aynı dosyayı kullanır. *Risk:* düşük; bir test, gömülü dosyanın kodla birebir aynı olduğunu denetler.

**H2. Kütüphaneyi tembel yüklemek.** Açılışta sadece başlık, kategori ve etiketlerden oluşan küçük bir dizin yüklenir. Bir şeklin yolları, kategori açıldığında ya da şekil seçildiğinde açılır; sunucu şekilleri de `installSaved` ile topluca açılmaz. *Etki:* Açılış süresi ve bellek kullanımı şekil sayısından bağımsız olur; katalog büyüdükçe uygulama yavaşlamaz.

**H3. Küçük resimleri de uygulamaya gömmek.** Seçicideki şekil küçük resimleri derleme sırasında aynı çizim koduyla üretilir: kategori başına bir gri tonlu (alfa maske) WebP sayfası ve içinde her şeklin konumunu gösteren küçük bir tablo, iki boyutta (ör. 96 ve 192 px). Bu araştırmada 723 şeklin kategori sayfaları JVM’de 19 saniyede üretildi, yani yöntem çalışıyor. Uygulama sayfadan ilgili kareyi kesip çizerken renklendirir (ALPHA\_8, ARGB’nin dörtte biri bellek). Sunucudan gelen yeni şekillerin küçük resimleri sunucuda üretilip paketle gelir; cihazda çizim yalnız bozuk ya da eksik dosyada yedek olarak kalır. *Etki:* Seçici ilk açılışta bile anında dolar, cihazda hiç küçük resim çizilmez. *Maliyet:* uygulamaya \~1–2 MB (tahmin, ölçülecek).

**H4. Deflate seviyesini işe göre seçmek.** Otomatik kayıt ve şekil satırları için seviye 6 (hatta 1), “paylaş/dışa aktar” ve arşiv için 9. *Etki:* Kayıt başına CPU süresi tipik olarak 2–3 kat azalır, dosya boyutu birkaç yüzde büyür (tahmin; S5’te ölçülmeli). N1 (sayfa başına kayıt) ile birleşince sıkıştırılan veri de küçülür.

**H5. Zstandard’ı değerlendirmek (Faz 3, ölçümle).** *Teori:* Zstandard (RFC 8878) aynı oranda zlib’den çok daha hızlı sıkıştırır ve açar; lzbench’te seviye 1’de zstd \~510 MB/s sıkıştırma ve \~1550 MB/s açma, zlib \~105 MB/s ve \~390 MB/s (aynı tabloda, masaüstü işlemcide). Ayrıca küçük, birbirine benzeyen kayıtlar için sözlükle sıkıştırma var; binlerce küçük şekil satırı tam bu durum. *Maliyet:* Android’de platform API’si yok, yerel kütüphane gerekir (APK boyutu artar); iOS’ta da ayrı kütüphane. Bu yüzden önce H4, sonra ölçüm gerekçe gösterirse zstd.

**H6. Görsel kodlamayı içeriğe göre seçmek.** Fotoğraf ve saydamsız görseller: JPEG %90 ya da kayıplı WebP (\~%85–90). Saydam grafik ve seçimden üretilen resimler: API 30+ kayıpsız WebP, çaba 100 yerine \~50–75 (Android belgesine göre kayıpsız WebP’de kalite parametresi sıkıştırma çabasıdır). Daha eski sürümde PNG. İki biçimi birden kodlayıp karşılaştırmak yerine tek seferde karar verilir; kodlama hep arka planda yapılır. *Etki:* Büyük resim ekleme ve seçimi resme çevirme süresi yaklaşık yarıya iner (tahmin), depolama da küçülür.

**H7. Katalogda fark güncellemesi.** Manifest her şeklin kimliğini ve içerik özetini (hash) içerir; cihaz sadece değişen ya da yeni şekilleri indirir. *Etki:* Günlük eşitlemede indirilen veri ve yazma işi, değişiklik kadar olur.

**H8. HTTP sıkıştırmasını doğrulamak ve açmak.** Sunucuda gzip (ve isteğe bağlı Brotli) açılır, ikili katalog yanıtları da kapsanır. OkHttp gzip’i kendiliğinden çözer; Brotli için `BrotliInterceptor` var. *Etki:* JSON şablon indirmesi birkaç kat küçülür; ikili dosyalarda kazanç daha az ama ücretsiz.

**H9. Çizgi roman görselleri uygulamada kalır, yalnız kodlama iyileşir.** Karar gereği görseller ve küçük resimleri APK’da hazır kalır (önceki sürümdeki “küçük resimleri cihazda üret” ve “paketlere taşı” önerileri geri alındı). (a) Mekânlarda WebP kalitesi \~%80’e indirilip gözle karşılaştırılır; saydam görsellerde alfa kalitesi ayrı ayarlanır. (b) Aynı görselin kopyaları içerik özetiyle (hash) bulunup teke indirilir. *Etki:* hiçbir şey indirilmeden uygulama boyutu 5–15 MB azalabilir (tahmin).

**H10. 3B modellerde ağ sıkıştırma.** Örnek 3B modeller ve 3B belgeler için nicemleme + öngörülü kodlama: Google Draco (Apache-2.0) ya da meshoptimizer’ın köşe/indeks codec’i. *Etki:* 3B dosyalar birkaç kat küçülür, açma hızlıdır.

**H11. Sunucudan yeni şekil paketi gönderimi: bugünkü durum ve düzeltmeler.** Android’de günlük iş manifesti ETag ile soruyor. Sunucunun sürümü cihazdakinden (uygulamayla gelen `CatalogInfo.VERSION` = 64000 ya da son uygulanan sürüm) büyükse şablonlar, bütün vektörler ve ağlar iniyor; vektörler Room’a sunucu kaydı olarak yazılıyor. `ShapeLibrary.install` aynı kimlikli şekillerin yerine geçiyor, yeni kimlikleri kendi kategorisine, yeni kategorileri listenin sonuna ekliyor. Belge şeklin noktalarını sakladığı için, tuvale eklenmiş bir sunucu şekli o şekli bilmeyen cihazda da doğru çiziliyor. Sorunlar:

1. **iOS sunucu kataloğunu hiç indirmiyor.** `ShapeLibrary.install` var ama çağıran yok, manifest isteği de yok. Gönderilen şekil yalnız Android’e ulaşıyor.
2. **Vektörel ve Sanatsal seçiciler sabit listeden kuruluyor** (`GeneralShapes.categories`, çizim yardımcıları). Sunucunun genel kategorilere eklediği şekiller Vektörel seçicide çıkmıyor; yeni kategoriler bu iki modun hiçbirinde çıkmıyor. Yalnız Doğa ve Nesneler’e (hazır çizim kategorileri), çocuk ve not alma kategorilerine eklenenler görünüyor.
3. **Her seferinde tamamı iniyor:** tek şekil eklense de bütün vektör dosyası iniyor ve her açılışta hepsi açılıyor (T4).
4. **Küçük resimler cihazda çiziliyor**, paketle gelmiyor.
5. **Sürüm tuzağı:** Uygulama güncellemesi gömülü sürümü sunucununkinden yükseğe çıkarırsa sunucu şekilleri yok sayılır. Bu durum sunucu daha yüksek bir sürüm yayınlayana kadar sürer. Yayın kuralı: sunucu kataloğunun sürümü en yeni uygulamanın gömülü sürümünden büyük olmalı, ya da sunucu ekleri bir sonraki uygulama sürümüne gömülmeli.
6. **Biçim değişikliğinde eski uygulamalar:** İkili biçimin sürümü değişirse eski uygulama eşitlemede hata verir ve her gün yeniden dener. Manifeste “en düşük uygulama sürümü” alanı eklenmeli.

*Değişikliklerle uyum:* H1 ile uyumlu. Gömülü katalog temel olur, sunucu paketi onun üstüne biner; Room’da yalnız sunucu şekilleri kalır. H2 ve H7 ile paket, şekil başına özetle parça parça iner ve tembel açılır. H3 için her paket kendi küçük resim sayfasını taşır; bu sayfa paket yayınlanırken aynı araçla üretilir. Sayfa yoksa cihaz çizip diske yazar. *Öneri:* Tek bir “şekil paketi” biçimi olsun: vektörler, küçük resimler ve kategori bilgisi (başlık çevirileri, kitle, hangi modun seçicisinde çıkacağı). İki platform aynı kodu kullansın. Seçiciler kategori listesini sabit koddan değil birleşik katalogdan kursun. iOS’a `CatalogSyncer` karşılığı eklensin.

**H12. Sunucuda yalnız yeni paketler, cihaz eksiğini kendisi ister (Ahmet’in kararı, 1 Ocak 2027; henüz uygulanmadı).** Karar: uygulamada olan her şey (kütüphane şekilleri, küçük resimler, çizgi roman içerikleri) uygulamaya gömülü gelir, sunucuda bunların kopyası tutulmaz. Sunucuda yalnız sonradan eklenen paketler bulunur. Sunucuya yeni paket konunca, o paketi almamış her cihaz bunu kendisi fark eder, ister, indirir ve kalıcı olarak kurar; paket kütüphanede ve ilgili modların şekil seçicisinde görünür. Bu bölüm H11’deki “Öneri” paragrafının yerine geçer. Taslak kod (Android ve ortak çekirdek) yazıldı ama dala gönderilmedi; proje dosyalarında yama olarak duruyor: `drawguidance/performans-plani/sunucu-paketleri/taslak-kod-android-cekirdek.patch`.

**Güncel akış (yapıldıktan sonra):**

1. **Paketi hazırlama (PC):** Yeni şekiller SVG dosyası ya da katalog JSON’u olarak bir klasöre konur, yanına `pack.json` yazılır (paket kimliği, sürüm, ad ve çevirileri, kategoriler ve her kategorinin görüneceği modlar: `ART` Vektörel, `SIMPLE_ART` Sanatsal, `NOTES` not alma, `KIDS` çocuk, `COMIC` çizgi roman; gerekirse en düşük uygulama sürümü). Paket aracı (`tools/shape-pack`, content-export gibi bir JVM aracı) SVG’leri birim kutuya normalleştirip noktalara çevirir, küçük resim sayfasını üretir ve tek bir `.dgpack` dosyası çıkarır.
2. **Sunucuya koyma:** `sekil-paketi yukle --dosya kis.dgpack --yayinla` komutu dosyayı denetler, GCS’ye (`packs/<paket>/<özet>.dgpack`) yükler ve paketi `content_packages` içinde tek `vectors` öğeli paket olarak ekler ya da sürümünü artırır. Çizgi roman resim paketleri bugünkü `paket ekle / yayinla` komutlarıyla aynı kalır.
3. **Cihazın fark etmesi:** Uygulama açıldıktan sonra (ilk kare çizildikten sonra, en sık saatte bir) ve arka plan işinde (en sık 6 saatte bir) `GET /api/v1/packages` çağrılır. Giriş gerekmez. Liste değişmediyse sunucu 304 döner, yani tek ucuz istek. Liste yalnız yayımlanmış ve taban olmayan paketleri içerir: kimlik, mod, sürüm, ad, en düşük uygulama sürümü, pencereler, yaklaşık boyut.
4. **Eksik olanı isteme:** Cihaz listedeki her paketi kendi kurulu sürümüyle karşılaştırır. Hiç olmayan ya da eski sürümü kurulu olan, bu uygulama sürümünün kurabileceği paketler için `GET /api/v1/packages/{id}/data?version=N` ile imzalı indirme adresleri alınır (bugünkü gelen kutusu paket verisiyle aynı biçim).
5. **Kalıcı kurulum:** Dosyalar önce geçici klasöre iner. Vektör paketi bütünüyle çözülüp denetlenir, resimler güvenli resim denetiminden geçer. Hepsi tamamsa paket tek adımda `files/packs/<mod>/<paket>/` klasörüne taşınır (iOS’ta aynı yapı). Bağlantı kopar ya da günlük indirme sınırı dolarsa yarım kalan silinir, sonraki turda baştan iner. Bozuk paket o sürüm için bir daha denenmez; sunucu yeni sürüm yayımlayınca yeniden denenir. Bir kez indikten sonra paket uygulamanın içindedir, açılışta ağ gerekmez.
6. **Kütüphanede görünme:** Kurulu paket listesi değişince paket dosyaları çözülür ve kütüphaneye eklenir (`ShapeLibrary.installPacks`). Paket şekilleri yalnız yeni kimliklerdir, uygulamayla gelen şeklin yerine geçmez. Şekil paketin kendi kategorisine ya da kimliği verilen uygulama kategorisinin sonuna eklenir. Başlıklar uygulamanın diline göre paketin çevirisinden seçilir.
7. **Seçicide görünme:** Vektörel ve Sanatsal seçicileri artık sabit listeden değil birleşik kütüphaneden kurulur: genel şekil kategorilerine eklenen şekiller de görünür, paket kategorileri “Yeni paketler” (ya da paketin verdiği) sekmesinde çıkar. Not, çocuk ve çizgi roman seçicileri paket kategorilerini modlarına göre süzer. Küçük resim paketteki sayfadan okunur, sayfa yoksa şekil çizilir.
8. **Sunucu “gönder” derse:** `gonder paket <id> --herkes` yine çalışır (ör. hemen bildirim için). Cihaz gelen kutusundan gelen paketi aynı kurulumla kurar; paketi listeden zaten almışsa yeniden indirmez, yalnız teslim edildi onayı gider. Kurulu paketler sunucuya bir sonraki cihaz kaydında bildirilir.

**Dil dosyaları sunucudan iner, web sitesinden değil (Ahmet, 2 Ocak 2027).** Uygulamanın indirdiği her şey, yani şekil paketleri, şablonlar ve dil dosyaları, yalnız sunucunun API’sinden gelir (`drawapi`, oradan Cloud Storage’ın süreli indirme adresine yönlendirme). Web sitesi yalnız eğitimleri okumak için açılır ve uygulamaya dosya vermez.

- **Bugün iOS:** Dil paketleri zaten sunucudan iniyor: `GET /api/v1/lang/<dil>-<özet>.dglang` (`LanguagePacks.swift`). İsteğe bağlı yol Apple Background Assets. Bu yol kalır.
- **Bugün Android:** Play sürümünde eksik dil Play’in dil bölmesiyle iner (`LanguagePacks.kt`, SplitInstallManager). Huawei ve test APK’sında bütün diller APK’nın içinde. Plan bunu değiştirmez.
- **Plana giren kural:** H12’deki paket listesi ve ileride eklenecek her indirilebilir içerik aynı sunucu API’sini kullanır. Hiçbir indirme adresi web sitesinin alan adına (`drawguidance.karapplication.store`) konmaz. Dil dosyası da şekil paketi gibi geçici klasöre iner, özeti (sha) denetlenir, sonra kalıcı yerine taşınır.
- **Yayın sırası:** Yeni dil dosyaları ve yeni paketler önce sunucuya yüklenir, sonra uygulama sürümü yayınlanır. Böylece yeni uygulama ilk açılışta istediği dosyayı sunucuda bulur.

**Yapılacak değişiklikler:**

- **Ortak çekirdek (`core/content`):** `.dgpack` biçimi (`ShapePack`: başlık JSON’u, mevcut ikili vektör bölümü, isteğe bağlı küçük resim sayfası) ve denetimi; `ShapeLibrary.installPacks` ile paketlerin eski katalog eşitlemesiyle birlikte kütüphaneye eklenmesi; kategoriye `modes` ve `packId` alanları; `forAudience` ve yeni `shownInMode` / `packCategories` ile moda göre süzme; birim testleri. (Taslakta yazıldı, 5 test geçti.)
- **Android:** `GET /api/v1/packages` ve `/data` uçları; ortak `PackInstaller` (gelen kutusu ve paket listesi aynı kurulumu kullanır, `vectors` penceresi eklenir); yeni `PackPuller` (açılışta ve arka plan işinde); gelen kutusunda zaten kurulu sürümü atlama; `VectorPacks` ile kurulu paketlerin kütüphaneye eklenmesi ve küçük resim sayfasının okunması; seçicilerin birleşik kütüphaneden kurulması; günlük katalog eşitlemesinin kapatılması (daha önce inmiş katalog yine yüklenir). (Taslakta yazıldı, derlenmedi.)
- **iOS:** Bugün iOS hiç sunucu şekli almıyor. Aynı akış Swift’te: `.dgpack` çözücü (mevcut `CatalogBinary.decodeVectors` kullanılır), paket listesi ve indirme `InboxApi` / `InboxRepository` içinde, `PackStore`’a `vectors` penceresi, `ShapeLibrary.installPacks`, `ShapePickerView` seçicileri, açılış ve arka plan bağlantısı.
- **Sunucu (yalnız PC’de):** herkese açık `GET /api/v1/packages` (ETag `"pk-<sürüm>"`, 304) ve `GET /api/v1/packages/{id}/data` (mevcut `DeliveryService.build` yeniden kullanılır); ART ve NOTES modlarına `vectors` penceresi; `sekil-paketi yukle` komutu; `SecurityConfig` içinde yeni uçlara izin; uygulama içeriğinin sunucudan kaldırılması: jar içindeki `catalog.json.gz` tohumu ve taban paket tohumu kapatılır, `katalog temizle` ve taban paket silme komutları eklenir. Eski uygulamalar için `/api/v1/catalog/*` uçları boş katalogda “yeni bir şey yok” yanıtı verecek şekilde kalır.
- **Paket aracı:** SVG (path, rect, circle, ellipse, line, polyline, polygon; eğriler noktalara düzleştirilir) ve katalog JSON’undan `.dgpack` üretimi, Java2D ile küçük resim sayfası.

**Uyumluluk ve riskler:** Eski uygulamalar paket listesini bilmez; onlara `vectors` paketi gelen kutusuyla gönderilirse kuramaz ve teslimat başarısız görünür, bu yüzden vektör paketleri yalnız listeyle dağıtılmalı ve gönderim en düşük uygulama sürümüne göre süzülmeli. Sunucudaki katalog silinmeden önce yeni uygulama sürümü yayımlanmış olmalı. Tuvale eklenmiş paket şekli belgede noktalarıyla saklandığı için paketi almamış cihazda da doğru çizilir.

**Sıra:** 1) ortak çekirdek ve paket aracı, 2) sunucu uçları ve komut (önce yeni uçlar, içerik silme en son), 3) Android, 4) iOS, 5) sunucudaki kataloğu ve taban paketleri temizleme.

*Kaynaklar:* [Zstandard (facebook/zstd)](https://github.com/facebook/zstd) · [RFC 8878](https://www.rfc-editor.org/rfc/rfc8878) · [Facebook: Smaller and faster data compression with Zstandard](https://engineering.fb.com/2016/08/31/core-infra/smaller-and-faster-data-compression-with-zstandard/) · [Protocol Buffers kodlaması (varint, zigzag)](https://protobuf.dev/programming-guides/encoding/) · [Bitmap.CompressFormat](https://developer.android.com/reference/android/graphics/Bitmap.CompressFormat) · [OkHttp BrotliInterceptor](https://square.github.io/okhttp/5.x/okhttp-brotli/okhttp3.brotli/-brotli-interceptor/) · [Play Asset Delivery](https://developer.android.com/guide/playcore/asset-delivery) · [Google Draco](https://github.com/google/draco) · [meshoptimizer](https://github.com/zeux/meshoptimizer)

*Kod referansları:* `data/catalog/CatalogVectorRepository.kt`, `data/catalog/CatalogSyncer.kt`, `core/content/.../catalog/Catalog.kt` (packPaths), `core/content/.../library/Library.kt`, `DrawGuidanceApp.kt` (idleWork, afterFirstFrame), `ui/screens/canvasedit/components/ShapePickerModal.kt` (ShapeThumbnails), `core/model/.../ContentCodec.kt` (Deflater BEST\_COMPRESSION), `ui/screens/canvasedit/state/ImageController.kt`, `data/images/ImageImporter.kt`, `data/images/ImageImportValidator.kt`, `data/comicassets/ComicAssets.kt`. Bulgular Android kodundan; iOS karşılıkları Faz 0’da kontrol edilmeli.

## Her açılışta tekrar yapılan arka plan işleri

Açılış üç aşamada yapılıyor ve ağır işler ekran oturduktan sonra düşük öncelikli `dg-warmup` iş parçacığına alınmış; bu iyi bir temel. Ağır kütüphanelerin çoğu (kâğıt desenleri, 3B dokular, örnek modeller, yerleşik şekiller, sinir ağları, çizgi roman paketleri) sürüm numarasıyla korunuyor ve sadece sürüm değişince yeniden yazılıyor. Ama aşağıdaki işler **her açılışta** baştan yapılıyor; hepsinin sonucu sürüm değişmedikçe aynı. Zayıf cihazda bunlar açılıştan sonraki ilk dakikalarda CPU, ısı ve pil harcıyor ve kullanıcının ilk çizimiyle yarışıyor.

| # | İş | Bugün ne oluyor | Öneri | Emek |
| --- | --- | --- | --- | --- |
| T1 | El yazısı ve şekil tanıma örnek bankası (`Handwriting.warmUp` → `ShapeModel.build`) | 141 örnek çizim × 9 bozulma = \~1.270 çizim her açılışta yeniden çiziliyor ve özellikleri çıkarılıyor (Android `idleWork`, iOS `idleWork`) | Banka (özellikler, kaba özellikler, nokta bulutları; \~1.270 satır) derlemede üretilip `shapenet/shape_bank.bin` olarak gömülsün (yarım duyarlıklı sayılarla \~1–1,5 MB, tahmin), açılışta sadece okunsun. Sözlüğün harf geçiş tablosu (`Lexicon.table`) da derlemede üretilsin. Sinir ağları zaten böyle geliyor | D |
| T2 | Şekil tanıma dizini (`ShapeTemplateRepository.load`) | Veritabanı dolu olsa bile sadece sayıyı karşılaştırmak için bütün şablon kataloğu (`ShapeTemplates.catalog`, 160+ DSL şablonu) yeniden kuruluyor; sonra dizin veritabanından kuruluyor ve `warmAdvanced` her şablonun gelişmiş özelliklerini yeniden hesaplıyor | Sayı karşılaştırması kalksın; şablon kataloğu ve gelişmiş özellikleri (`qOf`, `graphOf`) derlemede üretilip gömülsün (`library_templates.bin` ile aynı yöntem), cihazda yeniden kurulmasın | D–O |
| T3 | Seçicideki şekil küçük resimleri (`ShapeThumbnails`) | Sadece bellekte tutuluyor; her açılışta ve önbellekten düştükçe yeniden çiziliyor | Derlemede üretilip uygulamaya gömülsün, cihazda çizilmesin (H3) | D |
| T4 | Sunucu şekilleri (`CatalogSyncer.installSaved`) | Sunucu kataloğu etkinse her açılışta bütün şekiller açılıyor (inflate + unpack) ve birleşik kütüphane kuruluyor | Sadece dizin yüklensin, yollar gerektikçe açılsın (H2) | O |
| T5 | Yerleşik kütüphane (`ShapeLibrary.bundledCategories`) | İlk erişimde bütün kategoriler ve şekil nesneleri kuruluyor; bir belgede tek bir kütüphane şekli olsa bile | Gömülü katalog dosyasından doğrudan okunsun, Room’a kopyalanmasın (H1) | O |
| T6 | Yazı tipleri (`FontRegistry.preload`) | 38 yazı tipi dosyasının hepsi (2,4 MB) her açılışta yükleniyor, kullanılmasa bile | Açılışta hiçbiri yüklenmesin. Dosyalar uygulamada kalır, indirilmez; yerel veritabanındaki kayıttan seçildiğinde ya da belgede kullanılıyorsa o an yüklenir. Seçicide gömülü önizleme resmi | D |
| T7 | Kâğıt desenleri (`PaperRepository.load`) | Her açılışta bütün desen kayıtları veritabanından okunup çözülüyor | Liste için sadece ad ve tür okunsun; desenin kendisi seçilince ya da belgede kullanılınca çözülsün | D |
| T8 | Önbellek temizliği (`StorageManager.trimCache`) | Her açılışta önbellek klasörleri baştan sona dolaşılıp boyut hesaplanıyor | Günde bir kez çalışsın ya da toplam boyut bir sayaçta tutulsun | D |
| T9 | Kütüphane listesi (`CanvasDao.observeAll`) | Liste her açıldığında ve her kayıtta bütün belgelerin içeriği okunuyor | İçeriksiz projeksiyon (N2) | D |

**Genel ilke:** Sonucu sadece uygulama sürümüne bağlı olan her hesap derleme sırasında bir kez yapılmalı (önceden hesaplama). Sonucu kullanıcı verisine bağlı olanlar ise sonuçla birlikte bir sürüm/özet anahtarıyla diske yazılmalı ve anahtar değişmedikçe yeniden hesaplanmamalı (memoization). `core/content` saf Kotlin/JVM olduğu için T1, T2 ve T5 aynı Gradle görevinde üretilebilir; bir test, üretilen dosyanın kodla aynı olduğunu denetler.

**Beklenen etki:** Zayıf cihazda açılıştan sonraki ilk 10–30 saniyedeki arka plan CPU yükü belirgin azalır (tahmin; Faz 0’da `Startup.mark` ölçümleriyle doğrulanmalı). İlk şekil tanıma ve ilk seçici açılışı beklemeden çalışır. T1, T3, T6, T7, T8 ve T9 düşük emekli, Faz 1’e alınabilir. iOS’ta aynı işler (ör. `Handwriting.warmUp`) aynı şekilde ele alınmalı.

## Kullanıcı deneyimi ekleri: tam ekran, şablonlar, eğitimler

### U1. Çizim modları için tam ekran

**Bugün:** Kodda tam ekran ya da arayüzü gizleme modu yok; `MainActivity` sadece `enableEdgeToEdge` kullanıyor.

**Öneri:**

- **İki kademe.** (1) *Tam ekran:* sistem çubukları gizlenir, araç çubukları kalır. (2) *Odak modu:* araç çubukları da gizlenir; ekranda sadece tuval, küçük yarı saydam bir “çık” düğmesi ve isteğe bağlı bir hızlı araç halkası (fırça, silgi, renk, geri al) kalır.
- **Açma yolları:** Üst menüde düğme, dört parmakla dokunma hareketi ve klavyede F tuşu (tablet ve Chromebook). Tercih her mod için ayrı hatırlanır.
- **Android:** `WindowInsetsControllerCompat.hide(systemBars)` ve `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE` (yapışkan tam ekran: kenardan kaydırınca çubuklar geçici görünür). Kenar hareketleri kalemle çarpışmasın diye `setSystemGestureExclusionRects`; belgeye göre 200 dp dikey sınır, gezinme çubuğu yapışkan gizliyken uygulanmıyor. Çentikli ekranlarda `layoutInDisplayCutoutMode`.
- **iOS:** `prefersStatusBarHidden` ve SwiftUI `persistentSystemOverlays(.hidden)` (iOS 16) ile ana ekran çizgisi solukluğa alınır.
- **Korunacaklar:** İki parmakla geri al, üç parmakla yinele, sıkıştırarak yakınlaştırma ve avuç reddi tam ekranda da çalışır.
- **Kapsam:** Sanatsal, basit, çizgi roman, not alma ve 3B.
- **Performans bağlantısı:** Odak modunda ekranda daha az Compose/SwiftUI öğesi olduğu için yeniden çizim ve ana iş parçacığı yükü azalır; zayıf cihazlarda bu mod aynı zamanda “performans modu” gibi davranır (O13).

**Geliştirme fikirleri:** Tam ekranda kaleme çift dokunma ile araç değiştirme (Apple Pencil 2 ve Samsung S Pen düğmesi); tuvali ekrana sığdırma ve %100 görünüm kısayolları; ikinci ekranda (yansıtma) sadece tuvali gösteren sunum modu.

### U2. Çizim modları için şablonlar ve ana sayfada şablon önerisi

**Bugün:** 23 hazır şablon var: 9 çizgi roman ve 14 not alma. `CanvasTemplates.KINDS = {COMIC, NOTES}` olduğu için **Sanatsal ve Basit çizimde hiç şablon yok**. Ana sayfada “Oluştur”, “Kaldığın yer” ve “En çok zaman” bölümleri var, şablon önerisi yok. Şablonlar `assets/templates` altında (`catalog.json`, `content.bin`, `cover.webp`) ve `V46TemplateExport` düzenleyiciyi sürerek üretiyor; bu altyapı çizim şablonları için de kullanılabilir.

**Karar (Ahmet, 1 Ocak 2027):** Vektörel ve Sanatsal çizimin kendi şablon tuvalleri olacak, tuval oluştururken seçilebilecek. Ana sayfanın en üstüne “Şablondan oluştur” bölümü eklenecek; orada Vektörel, Sanatsal, çizgi roman ve not alma şablonları birlikte önerilecek.

**1) Vektörel çizim şablon tuvalleri (ilk dalga \~30, amaca göre).** Her şablon hazır bir vektör tuvalidir: doğru boyut, katman adları, kilitli kılavuz katmanı (kesim payı, güvenli alan, ızgara), renk paleti örnekleri ve dokununca değiştirilen yer tutucu yazılar ve şekiller. Bütün öğeler düzenlenebilir vektördür; yazılar uygulamadaki yazı tiplerini kullanır (yazı tipi yerel veritabanından, gerektiğinde yüklenir).

- **Sosyal medya:** Instagram gönderisi 1080×1080 (duyuru, alıntı, indirim), hikaye ve Reels kapağı 1080×1920, YouTube küçük resmi 1280×720, YouTube/X/LinkedIn kanal başlığı.
- **Marka ve iş:** logo ızgarası (altın oran daireleri ve kılavuz çizgileri), kartvizit ön ve arka (85×55 mm, kesim payı), antetli kağıt, yaka kartı, QR kodlu menü kartı.
- **Basılı işler:** A4 ve A5 poster (etkinlik, konser, duyuru), el ilanı, davetiye (düğün, doğum günü), tebrik kartı (yılbaşı, bayram), sertifika ve katılım belgesi, ürün etiketi, kitap kapağı.
- **Arayüz ve ikon:** 24 px ikon ızgarası, uygulama ikonu 1024 px (köşe maskesiyle), mobil ekran taslağı, web açılış sayfası taslağı.
- **Bilgi grafiği:** 3 ve 5 adımlı infografik, zaman çizelgesi, akış şeması, organizasyon şeması, karşılaştırma tablosu.
- **Baskı ve desen:** tişört baskısı, çıkartma sayfası (kesim çizgili), tekrarlanan desen karosu, rozet ve amblem.

**2) Sanatsal çizim şablon tuvalleri (örnek çizimli, ilk dalga 22).** Her şablonda bitmiş bir örnek çizim vardır. Örnek, düşük saydamlıkta kilitli bir “örnek” katmanında durur; üstünde boş çizim katmanları bulunur. Kullanıcı örneği göster, gizle ya da üzerinden çiz seçeneklerini kullanır. Örneklerin çoğu adım katmanlarına ayrılır (kaba eskiz, hatlar, ana renk, gölge ve ışık); her adım ayrı açılıp kapatılabilir. Şablon o çizim için önerilen fırçaları ve paleti de getirir. (Ahmet, 2 Ocak 2027: doğadan orman yolu, deniz ve dalga, dört mevsim ağaç; hayvanlardan balık ve at çıkarıldı.)

- **Doğa (3):** gün batımı manzarası, dağ ve göl, çiçek buketi.
- **Hayvanlar (3):** kedi, köpek, kuş (temel şekillerden başlayıp hatlara ve gölgeye giden adımlar).
- **Natürmort:** meyve kasesi, fincan ve kitap, vazo ve çiçek.
- **Portre ve figür:** önden ve yandan yüz oranlarıyla örnek portre, jest çizimi figürleri, el pozları.
- **Perspektif:** tek noktada sokak, iki noktada bina köşesi, iç mekân (oda).
- **Teknik alıştırma:** küp, küre ve silindir gölgelendirme, tarama (hatching), renk çarkı ve renk uyumu, yumuşak geçiş (suluboya ve pastel fırçalarıyla).
- **Mevsim ve özel gün:** yılbaşı kartı, bayram kartı, kaligrafi sayfası.

Örnek çizimler uygulamanın kendi fırçalarıyla ve düzenleyici sürülerek (V46TemplateExport yöntemiyle) üretilir. Böylece kullanıcının uygulamada gerçekten yapabileceği şeyi gösterir. Çizimler fırça izi olarak saklanır, resim olarak değil; dosya küçük kalır ve katmanlar düzenlenebilir. U5’teki doğa, hayvan ve nesne şekilleriyle aynı konular seçilir, şekiller örnekte de kullanılabilir.

**3) Tuval oluştururken seçim.** `CanvasTemplates.KINDS` listesine ART ve SIMPLE\_ART eklenir. Yeni tuval penceresinde (Android `CanvasFormModal` / `TemplatePicker`, iOS `CanvasForm`) seçicinin ilk kutusu “Boş tuval” olur, ardından kapaklarıyla şablonlar gelir. Üstte amaç süzgeçleri bulunur: Vektörel için Sosyal medya, Marka, Basılı, Arayüz, Bilgi grafiği, Baskı; Sanatsal için Doğa, Hayvanlar, Natürmort, Portre, Perspektif, Alıştırma. Vektörel şablon seçilince boyut alanları şablonun boyutuyla dolar. Sanatsal şablonda “örneği göster” seçeneği açık gelir. Tuvalin adı şablonun adıyla önerilir, kullanıcı değiştirebilir.

**4) Ana sayfanın en üstünde “Şablondan oluştur”.** Selamlama başlığının hemen altına, “Devam et” kartı ve “Oluştur” bölümünün üstüne yerleşir. Çocuk kilidi açıkken gizlenir.

- Yatay kayan 8–10 kapak gösterilir. Her kapakta modun küçük etiketi bulunur: Vektörel, Sanatsal, Çizgi roman, Not alma. Dokununca tek adımda şablondan yeni tuval açılır.
- **Karışım kuralı:** şeritte dört modun her birinden en az bir şablon bulunur. Kalan yerler aşağıdaki sıralamayla dolar.
- **Sıralama:** (1) kullanıcının en çok zaman geçirdiği mod (`CanvasTimeTracking` verisi zaten var), (2) henüz açmadığı şablonlar, (3) tarih ve mevsim (yılbaşı, bayramlar, okul dönemi), (4) sunucudan gelen anonim popülerlik. İlk açılışta (hiç tuval yokken) her moddan en kolay şablon önerilir.
- **“Tümü”** şablon galerisini açar. Galeride mod sekmeleri (Tümü, Vektörel, Sanatsal, Çizgi roman, Not alma) ve yukarıdaki amaç süzgeçleri bulunur.
- Bugünkü 9 çizgi roman ve 14 not alma şablonu da bu şeritte ve galeride yer alır; yalnız tuval oluşturma penceresinde kalmaz.

**5) Performans ve dağıtım.** İlk şablon seti kapaklarıyla birlikte uygulamaya gömülü gelir (kapaklar \~320 px WebP). 58 yeni şablon (listede 36 Vektörel, 22 Sanatsal) için tahmini ek boyut 3,5–7 MB, çünkü içerik vektör ve fırça izidir. Ana sayfa yalnız kapakları okur, şablon içeriği seçilince açılır. Cihazda kapak üretilmez. Sonraki şablonlar H12’deki paket akışıyla, pakete `templates` penceresi eklenerek gelir: cihaz eksik şablon paketini sunucudan kendisi alır, kalıcı kurar, şablon hem oluşturma penceresinde hem ana sayfa şeridinde görünür.

**Geliştirme fikirleri:** Kullanıcının kendi çiziminden “şablon olarak kaydet”; şablona bağlı adım adım mini eğitim (şablon açılınca ilk 3 adımı gösteren ipuçları); şablon açma ve çizimi bitirme oranının ölçülmesi.

### U3. Tuval açılınca web sitesi eğitimlerine yönlendirme penceresi (kullanıcı başına en fazla 2 kez)

**Bugün:** Uygulamada web sitesine giden hiç bağlantı yok (sadece API adresi). Uygulama içi eğitimler (`canvasedit/tutorial`) ve sitede 8 dilde, videolu araç belgeleri var. `tools/web-docs/build.py` uygulamadaki her aracı bir belge sayfasına eşliyor ve belgesi olmayan araçta hata veriyor; yani her aracın sayfası hazır.

**Karar (Ahmet, 2 Ocak 2027):** Web sitesindeki eğitim bölümüne yönlendiren bir pencere olacak. Pencere, çizim modlarından birinin ya da çizgi roman modunun tuvali açıldığında çıkar. Bir kullanıcıya en fazla 2 kez gösterilir. Bu karar, önceki “her modda ikinci tuval oluşturulunca, cihaz başına” önerisinin yerine geçer.

**Nasıl çalışır:**

- **Hangi tuvaller:** Sanatsal, Vektörel ve 3B çizim modları ile çizgi roman modu. Yeni tuval de açılan eski tuval de sayılır, şablondan açılan da. Not alma modu ve not almanın geçici resim düzenlemesi sayılmaz.
- **Sınır:** Bütün bu modlar için toplam 2 gösterim. Mod başına ayrı sayaç tutulmaz. Sayaç yalnız pencere gerçekten gösterildiğinde artar.
- **Ne zaman:** Tuval açılıp ilk görüntü çizildikten sonra kısa bir gecikmeyle çıkar. Kullanıcı o sırada çiziyorsa çizimi bölmemek için parmağı kalkınca çıkar. İlk gösterim ilk tuval açılışında olur. İkinci gösterim, ilkinden en az 24 saat sonraki bir tuval açılışında olur; böylece iki pencere art arda gelmez.
- **Pencere:** Açılan modun eğitim görseli, kısa bir metin (“Bu modda daha iyi çizmek için web sitemizde eğitimler var”) ve üç düğme: “Eğitimleri aç”, “Sonra”, “Bir daha gösterme”. “Sonra” ikinci gösterime yer bırakır. “Eğitimleri aç” ya da “Bir daha gösterme” seçilirse pencere bir daha çıkmaz.
- **Kullanıcı başına sayaç:** Giriş yapmış kullanıcıda gösterim sayısı hesapla birlikte sunucudaki kullanıcı ayarlarında tutulur, böylece başka cihazda yeniden 2 kez çıkmaz. Giriş yapmamış kullanıcıda sayaç cihazdadır. Sonradan giriş yapılırsa cihazdaki ve hesaptaki sayıdan büyük olan geçerli olur.
- **Bağlantı:** Sitenin eğitim bölümünde, kullanıcının dilinde ve açılan moda ait sayfa açılır: `/docs/<dil>/<bölüm>` (artistic, vector, 3d, comic). Ölçüm için `utm_source=app&utm_medium=prompt&utm_campaign=canvas_open` eklenir. Android’de Custom Tabs (`androidx.browser`), iOS’ta `SFSafariViewController` kullanılır; sayfa hızlı açılır ve kullanıcı uygulamadan kopmaz.
- **Site yalnız okumak için:** Pencere siteyi yalnız tarayıcıda açar; uygulama siteden hiçbir dosya indirmez. Dil dosyaları dahil, inen her şey sunucudan gelir (bkz. H12 sonundaki “Dil dosyaları sunucudan iner”). Sitede kullanıcının dili yoksa (site 8 dilde, uygulama 192 dilde) sayfa İngilizce açılır.
- **Çocuk modu:** Pencere gösterilmez, sayaç da artmaz. Google Play Families ve App Store Kids kuralları dış bağlantıyı ebeveyn kapısı olmadan istemez.
- **Çevrimdışıyken:** Pencere gösterilmez ve sayaç artmaz; sonraki tuval açılışına kalır.
- **Kalıcı girişler:** Pencere bittikten sonra da eğitimlere ulaşılır. Düzenleyicinin yardım menüsüne “Web eğitimleri” girer; araç yardımındaki “?” o aracın sitedeki sayfasına gider.

**Kabul ölçütleri:** Aynı kullanıcı dört moddan hangisinde kaç tuval açarsa açsın pencereyi en fazla 2 kez görür. Not alma modunda ve çocuk modunda hiç görmez. Giriş yapmış kullanıcı ikinci cihazında sınırı aşmaz.

**Geliştirme fikirleri:** Pencerede modun eğitim videosundan sessiz, kısa bir döngü oynatmak; hangi modun eğitimine en çok gidildiğini UTM ile ölçüp uygulama içi eğitimleri ona göre geliştirmek.

### U4. YouTube için vektörel ve sanatsal çizim eğitim videosu (Türkçe ve İngilizce)

**Var olan altyapı:** `tools/web-docs` uygulamayı kendisi sürerek çizim yaptırıyor (`showcase/art.py`, `showcase/vector.py`, `studio/`), kareleri ffmpeg ile videoya çeviriyor ve `narrate.py` Google Cloud Text-to-Speech (Chirp 3 HD, “Aoede” sesi) ile 8 dilde anlatım ekliyor, altyazı zamanlarını da üretiyor. Bugün videolar 540–900 px genişliğinde; YouTube için 1920×1080 (tercihen 60 fps) gerekiyor.

**Plan:**

- **İki ana video:** “Sanatsal çizim: baştan sona bir manzara” ve “Vektörel çizim: logo ve ikon”, her biri 8–12 dakika. Her birinden 30–60 saniyelik dikey Shorts kesitleri.
- **Yapı:** İlk 15 saniyede bitmiş çizim (kanca). Bölümler: arayüz, katmanlar, fırçalar veya vektör araçları (kalem, genişlik, çarpıtma, burgu), efektler, dışa aktarma. YouTube bölümleri için açıklamada 00:00 ile başlayan, en az üç ve her biri en az 10 saniyelik zaman damgaları.
- **Üretim:** Showcase yakalaması 1080p ve 60 fps’e çıkarılır (yatay tablet öykünmesi); `narrate.py` TR ve EN metinleriyle çalışır. Daha samimi bir sonuç için TR anlatımı insan sesiyle kaydedilebilir.
- **Tek video, iki dil:** YouTube’un çok dilli ses özelliğiyle aynı videoya TR ve EN ses izleri yüklenebilir; izlenme tek videoda toplanır. YouTube’a göre özellik kademeli açılıyor, kanalın Studio’sunda görünmezse iki ayrı video yüklenir. Her iki dilde SRT/VTT altyazı da yüklenir.
- **Yayın:** 1280×720 küçük resim, TR/EN başlık ve açıklama, mağaza ve site bağlantıları (UTM ile), bitiş ekranı. Site belgesine de gömülür; U3’teki kart bu videoyu gösterebilir.

**Geliştirme fikirleri:** Yılda birkaç kez güncellenen kısa “yeni özellikler” videoları; seri halinde haftalık Shorts (her biri tek araç); sitede video içi bölümlerden aracın belgesine bağlantı.

*Kaynaklar:* [WindowInsetsControllerCompat ve hareketle gezinme](https://developer.android.com/develop/ui/views/touch-and-input/gestures/gesturenav) · [YouTube video bölümleri](https://support.google.com/youtube/answer/9884579) · [YouTube çok dilli ses](https://support.google.com/youtube/answer/13338784) · [YouTube blog: multi-language audio](https://blog.youtube/news-and-events/multi-language-audio/)

### U5. Hazır şekil kütüphanesi: envanter ve genişletme

**Bugün (koddan çıkarıldı):** Kütüphanede 56 kategoride 723 şekil var, ayrıca 91 yerleşik şekil. Sanatsal çizim seçicisinde 3 kategori ve yaklaşık 91 şekil (çizim yardımcıları 13, doğa 32, nesneler 46); Vektörel çizimde 10 kategori ve 171 şekil; çocuk modunda 86; not almada 303 fen ve geometri şekli ile grafikler. Her şeklin kimliği, başlığı ve etiketleriyle tam liste ve her kategorinin görsel sayfası eklerde.

**Bulgular:**

- **140 hazır şekil hiçbir seçicide görünmüyor:** 90 kurgu çizimi (portre, insan, taşıt, yapı, doğa, hayvan, meyve, sebze, ev eşyası), 23 alıştırma şekli ve 27 çizgi roman efekti. v64 sadeleştirmesinden beri yalnız alıştırma ekranında kullanılıyorlar.
- 723 kütüphane şeklinin hiçbiri parametreli değil (yıldız kolu, ok başı, köşe ayarı yok).
- Vektörel çizimde ikon, infografik, arayüz taslağı, desen ve harita öğeleri yok.
- Hazır çizimlerde çizgi ve dolgu ayrı değil; boyamaya hazır biçimde eklenemiyor.
- Kütüphane şekli Kotlin’de bir kez yazılıyor ve iOS’a `catalog-vectors.bin` ile geçiyor; yerleşik 91 şekil ise Kotlin ve Swift’te iki kez yazılı. SVG’den şekil alan bir araç yok.

**Genişletme (yaklaşık 300 yeni şekil ve 140 açılan şekil):**

- **Ö1:** Gizli 140 şekli Sanatsal seçiciye açmak (“Çizim rehberleri”, “Desen ve motif”, “Atmosfer”). Yeni kurgu rehberleri \~45: jest pozları, kutu manken, el ve ayak, Loomis baş açıları, yüz ifadeleri, saç, 7 kıvrım türü. Vektörel için parametreli temel şekiller \~15 ve ikon seti \~60 (Lucide ISC, Tabler ve Phosphor MIT, Material Symbols Apache 2.0 lisanslı kümelerden uyarlanabilir; marka logoları eklenmez).
- **Ö2:** Perspektif ve kompozisyon \~16, ışık, ton ve renk \~6, doğa \~25, natürmort \~20; infografik \~15, arayüz taslağı \~12, diyagram \~12.
- **Ö3:** Mimari \~12, hayvan yapısı \~8; desen karoları \~10, harita \~6, süs ve çerçeve \~10; çocuk modu \~40.
- **Seçim verisi:** Google’ın Quick, Draw! veri kümesindeki 345 kategoriyle (CC BY 4.0) envanter karşılaştırılıp eksik nesneler seçilir.

**“Kullanılabilir” ölçütü:** kapalı bölgeler (boya kovası çalışır), çizgi ve dolgu ayrı, “rehber” ve “hazır çizim” iki biçim, anlamlı yerde parametre, 192 dilde başlık ve etiket, şekil başına 3–4 KB, otomatik test.

**Gömülü içerik kararıyla bağlantı:** Yeni şekiller de H1 ve H3’e göre derlemede üretilen katalog ve küçük resim dosyalarıyla uygulamaya gömülü gelir, cihazda hesaplanmaz. Sunucudan gelen ek paketlerin küçük resimleri de pakette hazır gelir.

**Karar (Ahmet, 1 Ocak 2027): Sanatsal çizimdeki bütün şekiller renksiz olacak.** Bugün çizim yardımcıları ve yerleşik doğa/nesne şekilleri zaten yalnız çizgi, ama 54 hazır çizimin hepsi sabit renk dolgularıyla geliyor. Bunların renksiz hali derleme sırasında üretilir. Projede testlerde kullanılan `LibraryLineArt` çizgi çıkarıcısı bu iş için derleme aracına taşınır. Çıkan hatlar elle gözden geçirilir ve renksiz hal gömülü kataloğa yazılır. Şekil, kullanıcının mürekkep rengi ve fırçasıyla çizilir; kapalı alanlar boya kovasıyla boyanabilir kalır; seçicide renkli seçenek sunulmaz. Yeni Sanatsal şekiller baştan renksiz çizilir.

**İki modun birleşik şekil listesi:** mevcut şekiller ve araştırılıp önerilen yenileri, öncelikleriyle birlikte, `sekil-envanteri/vektorel-sanatsal-sekil-listesi.md` dosyasında. Sanatsal için bugün 91 şekil var; gizli şekiller açılınca yaklaşık 230, yeni çizimlerle yaklaşık 420 olur. Vektörel için bugün 171 şekil var; önerilerle yaklaşık 420 olur. Araştırma kaynakları Clip Studio cetvelleri, Concepts, Canva öğeleri, Illustrator ızgara, sarmal ve parlama araçları, Drawabox dersleri ve açık kaynak ikon kümeleri (Lucide, Tabler, Phosphor).

**Şekil kütüphanesi listesi (Ahmet onayladı, 1 Ocak 2027: hepsi plana).** Öncelikler: Ö1 ilk sürüm, Ö2 sonraki sürüm, Ö3 daha sonra. Sanatsal şekillerin hepsi renksizdir.

**1. Sanatsal çizim şekil kütüphanesi (mevcut ve önerilen)**

*1.1 Çizim yardımcıları ve kurgu rehberleri*

- Mevcut: Üçler kuralı ızgarası, Altın spiral, Tek kaçış noktalı perspektif, İki kaçış noktalı kutu, Figür iskeleti, Baş oranları, El iskeleti, Işık ve gölge küresi, Perspektifte daire, Silindir taslağı, Çiçek taslağı, Ağaç taslağı, Yağmur çizgileri (13).
- Yeni (Ö1): Bugün gizli duran `sketch_*` çizim rehberlerinin açılması (90). Bunlar Portre, İnsan, Hayvan, Taşıt, Yapı, Doğa, Meyve, Sebze ve Ev eşyası başlıklarında. Çizim işi yok, yalnız renksiz kuralına göre denetlenir.
- Yeni (Ö1): Kurgu temelleri (12): organik form ve kontur çizgileri, sosis formu, organik ok, kutu yığını, perspektifte elips takımı (15°, 30°, 45°, 60°, 75°), kutunun içinden silindir, kesişen formlar (kutu+silindir, küre+silindir). Kaynak: Drawabox dersleri 1–2.
- Yeni (Ö2): Perspektif ve kompozisyon (16): üç kaçış noktalı ızgara, balık gözü ızgara, izometrik ızgara, tek noktalı oda, iki noktalı sokak, perspektifte merdiven, eşmerkezli çember kılavuzu, radyal çizgi kılavuzu, paralel çizgi kılavuzu, altın oran ızgarası, dinamik simetri, L, S ve üçgen kompozisyon. Kaynak: Clip Studio cetvelleri.
- Yeni (Ö2): Işık ve ton (6): küp, silindir ve koni üzerinde ışık bölgeleri, 5 ve 9 basamaklı değer skalası, renk çemberi, sıcak-soğuk ölçeği.

*1.2 Figür ve portre*

- Mevcut: Figür iskeleti, Baş oranları, El iskeleti (çizim yardımcılarında).
- Yeni (Ö1): Jest pozları (8): ayakta, oturan, koşan, zıplayan, eğilen, uzanan, dönen, nesne taşıyan.
- Yeni (Ö1): Kutu manken (6 poz), el pozları (6: yumruk, işaret eden, tutan, rahat, yazan, açık avuç), ayak (3: önden, yandan, 3/4).
- Yeni (Ö1): Baş: Loomis kafa açıları (6), yüz ifadeleri (8), saç biçimleri (6).
- Yeni (Ö2): Yüz ayrıntıları (12): göz (önden, yandan, 3/4), burun (3 açı), ağız (3), kulak (2), kaş ve kirpik.
- Yeni (Ö2): Giysi kıvrımları (7): boru, zikzak, sarmal, yarım kilit, sarkık, düşen, durgun.
- Yeni (Ö3): Yaş ve beden tipleri (6): çocuk, genç, yetişkin ve yaşlı baş oranları; farklı beden oranları.

*1.3 Doğa*

- Mevcut, yerleşik (14): Güneş, Ay, Bulut, Damla, Dağlar, Tepeler, Dalgalar, Ağaç, Çam, Palmiye, Çimen, Çiçek, Yaprak, Kaya.
- Mevcut, hazır çizim, **renksiz hali gerekli** (9): Meşe ağacı, Çam ağacı, Saksıda çiçekler, Ayçiçeği, Mantarlar, Kaktüs, Dağ manzarası, Gökkuşağı, Göl kıyısı.
- Yeni (Ö2): Ağaç türleri (6): söğüt, huş, kavak, kiraz çiçeği, baobab, çınar.
- Yeni (Ö2): Bulut türleri (4): kümülüs, stratüs, sirrüs, fırtına bulutu.
- Yeni (Ö2): Çiçekler (5): gül, lale, papatya, orkide, nilüfer.
- Yeni (Ö2): Yapraklar (4): çınar, meşe, eğrelti, palmiye.
- Yeni (Ö2): Kaya ve taş kümeleri, durgun su yansıması, köpüklü dalga, ufuk manzaraları (deniz, ova, dağ).
- Yeni (Ö2): Atmosfer (9, bugün `fx_*` içinde gizli): yağmur, kar, sis, duman, kıvılcım, parlama, noktacık, ışık huzmesi, alev.
- Yeni (Ö3): Doku örnekleri (8): ağaç kabuğu, taş, tuğla, kumaş, kürk, tüy, pul, su dalgacığı; çizgi tarama biçiminde.

*1.4 Hayvanlar*

- Mevcut, hazır çizim, **renksiz hali gerekli** (9): Kedi, Köpek, Balık, Dalda kuş, Kelebek, Tavşan, Baykuş, Arı, Kaplumbağa.
- Mevcut, yerleşik (3): Kuş, Kelebek, Balık.
- Yeni (Ö2): Hayvan kurgusu (8): kedi, köpek, at, kuş, balık, inek, fil, aslan; temel şekillerden iskelete giden adımlarla.
- Yeni (Ö2): Böcekler (6): uğur böceği, karınca, örümcek, yusufçuk, çekirge, salyangoz. Kaynak: Drawabox ders 4.
- Yeni (Ö3): Kuş ve balık türleri (8): serçe, kartal, penguen, martı, japon balığı, köpek balığı, yunus, denizatı.

*1.5 Nesneler ve natürmort*

- Mevcut, yerleşik (10): Kuş, Kelebek, Balık, Elma, Ev, Tekne, Küp, Küre, Silindir, Koni.
- Mevcut, eşyalar, **renksiz hali gerekli** (9): Sandalye, Masa lambası, Kupa ve kurabiye, Kitap yığını, Çalar saat, Şemsiye, Gitar, Dizüstü bilgisayar, Çaydanlık ve çay.
- Mevcut, yiyecek, **renksiz hali gerekli** (10): Elma, Armut, Pasta dilimi, Dondurma külahı, Pizza dilimi, Kiraz, Çilek, Karpuz dilimi, Ekmek, Havuç.
- Yeni (Ö1): Hacim kurguları (6, bugün `practice_subjects` içinde gizli): tek ve iki kaçış noktalı küp, küre ve gölgesi, silindir, gül, fincan.
- Yeni (Ö2): Natürmort (20): şişe, kase, drapeli kumaş, meyve tabağı, ayakkabı, çanta, şapka, gözlük, telefon, fotoğraf makinesi, keman, piyano tuşları, davul, tava, fincan takımı, saksı bitkisi, açık ve kapalı kitap, mum, anahtar.
- Yeni (Ö3): Mutfak ve sofra (6): tencere, bıçak ve çatal, demlik, semaver, tepsi, ekmek sepeti.

*1.6 Taşıtlar, yapılar ve şehir*

- Mevcut, taşıtlar, **renksiz hali gerekli** (8): Araba, Otobüs, Bisiklet, Uçak, Yelkenli, Buharlı tren, Helikopter, Roket.
- Mevcut, ev ve şehir, **renksiz hali gerekli** (9): Kır evi, Apartman, Kale, Deniz feneri, Dükkan, Taş köprü, Kamp çadırı, Yel değirmeni, Şehir manzarası.
- Yeni (Ö2): Taşıt kurgusu (4): kutulardan araba, silindirlerden tren, uçak gövdesi, bisiklet geometrisi.
- Yeni (Ö3): Mimari (12): pencere ve kapı çeşitleri, kemer, Dor, İon ve Korint sütun, kubbe ve minare, çatı türleri, merdiven, cumba.
- Yeni (Ö3): Şehir öğeleri (8): sokak lambası, bank, trafik lambası, durak, çeşme, ağaçlı kaldırım, köprü ayağı, kule.

*1.7 Desen ve süs (çizim alıştırması)*

- Yeni (Ö1): Bugün gizli duran `practice_patterns` (7): mandala, petek, pul, 8 ve 12 kollu yıldız, lale, rumi.
- Yeni (Ö2): Zentangle tarzı doku desenleri (8) ve kaligrafi satır kılavuzları (Latin, rik’a, italik).

**Sanatsal toplam:** bugün 91. Gizlilerin açılmasıyla yaklaşık 230, yeni çizimlerle yaklaşık 420.

**2. Vektörel çizim şekil kütüphanesi (mevcut ve önerilen)**

*2.1 Temel şekiller*

- Mevcut: Çizgi, Ok, Çift ok, Daire, Elips, Kare, Dikdörtgen, Yuvarlak köşeli dikdörtgen, Üçgen, Dik üçgen, Eşkenar dörtgen, Beşgen, Altıgen, Kalp (14).
- Yeni (Ö1): Ayarlanabilir şekiller (15): n kenarlı çokgen, n kollu yıldız (iç yarıçap ayarlı), yay, dilim, halka dilimi, yarım ve çeyrek daire, paralelkenar, yamuk, Arşimet sarmalı, logaritmik sarmal, sonsuzluk, organik leke, yuvarlak köşeli üçgen, artı (kalınlık ayarlı).
- Yeni (Ö2): Izgaralar (3): dikdörtgen ızgara, kutupsal ızgara (eşmerkezli çember ve ışınsal bölme), altıgen ızgara.

*2.2 Çizgiler ve oklar*

- Mevcut: Kesik çizgi, Noktalı çizgi, Çift çizgi, Dalgalı çizgi, Zikzak çizgi, Uçları noktalı çizgi, Ölçü çizgisi, Kesik ok, Noktalı ok, Kalın ok, Üçgen uçlu ok, Çift üçgen uçlu ok, Yuvarlak kuyruklu ok, Kavisli ok, Dalgalı ok, Dirsekli bağlayıcı ok (16).
- Yeni (Ö2): Elle çizilmiş görünümlü oklar (6): karalama ok, spiral ok, döngülü ok, fırça darbesi ok, işaretleyici vurgusu, daire içine alma.
- Yeni (Ö2): Ayraç çizgileri (6): süslü, noktalı, dalga, yıldızlı, yaprak ve geometrik ayraç.

*2.3 Blok oklar*

- Mevcut: Sağ, Sol, Yukarı, Aşağı blok ok, Sağ-sol, Yukarı-aşağı, Dört yönlü ok, Çentikli ok, Çizgili ok, Köşeli şerit ok, Beşgen ok, Bükülmüş ok, U dönüşlü ok, Kavisli blok ok, Dairesel ok, Çift dairesel ok (16).
- Yeni (Ö3): Süreç okları (4): 3 ve 5 parçalı dairesel süreç, yükselen basamak ok, birleşen oklar.

*2.4 Yıldızlar, patlamalar ve ışık*

- Mevcut: 4, 5, 6, 7, 8, 10, 12, 16, 24 ve 32 köşeli yıldız, Patlama 1, Patlama 2, Mühür, Rozet, Parıltı, Yıldızlı rozet, Işın patlaması (17).
- Yeni (Ö2): Işık parlaması, parıltı kümesi, ışık halesi, güneş ışınları arka planı.

*2.5 Afişler, kurdeleler ve etiketler*

- Mevcut: Kurdele afiş, Aşağı kavisli kurdele, Yukarı kavisli kurdele, Düz şerit, Dalgalı afiş, Çift dalgalı afiş, Kemerli afiş, Yatay parşömen, Dikey parşömen, Flama, Dalgalanan bayrak, Ödül kurdelesi, Yer imi, Etiket, Bilet, Levha (16).
- Yeni (Ö2): Fiyat ve indirim etiketleri (6): yuvarlak indirim rozeti, köşe şeridi, “yeni” etiketi, fiyat balonu, askılı etiket, kupon.

*2.6 Akış şeması ve diyagram*

- Mevcut, akış şeması (28): İşlem, Alternatif işlem, Karar, Veri, Önceden tanımlı işlem, İç depolama, Belge, Çoklu belge, Sonlandırıcı, Hazırlık, Elle giriş, Elle işlem, Bağlayıcı, Sayfa dışı bağlayıcı, Kart, Delikli şerit, Toplama birleşimi, Veya, Harmanla, Sırala, Ayıkla, Birleştir, Depolanmış veri, Gecikme, Sıralı erişimli depolama, Manyetik disk, Doğrudan erişimli depolama, Ekran.
- Yeni (Ö2): Diyagram eki (12): UML sınıf ve aktör, ER varlık, ağ öğeleri (sunucu, bulut, veritabanı, kullanıcı, telefon, yönlendirici), BPMN olay ve geçit.
- Yeni (Ö2): İnfografik (15): zaman çizelgesi, şerit adım okları, döngü diyagramı, piramit, huni, iki ve üç kümeli Venn, 2x2 matris, organizasyon şeması, ilerleme çubuğu, gösterge, yüzde halkası, numaralı rozetler, karşılaştırma tablosu.

*2.7 Konuşma ve açıklama kutuları*

- Mevcut: Dikdörtgen konuşma kutusu, Yuvarlak köşeli konuşma kutusu, Oval konuşma balonu, Fısıltı balonu, Düşünce balonu, Bağırma balonu, İki kuyruklu kutu, Yandan kuyruklu kutu, Çizgili açıklama, Kırık çizgili açıklama, Vurgu çizgili açıklama, Sağ, sol, aşağı, yukarı ve dört oklu açıklama, Not kâğıdı (17).
- Yeni (Ö3): Sohbet balonları (4): gelen ve giden mesaj balonu, yazıyor göstergesi, emoji balonu.

*2.8 Semboller, ikonlar ve çerçeveler*

- Mevcut, semboller (22): Artı, Eksi, Çarpı, Bölü, Eşittir, Eşit değil, Onay işareti, Yasak işareti, Şimşek, Hilal, Güneş, Gülen yüz, Bulut, Kalp çerçeve, Dişli, Çerçeve, Eğimli çerçeve, Halka, Yay bloğu, Gözyaşı damlası, Küp, Silindir.
- Yeni (Ö1): İkon seti (60, çizgi ve dolgu biçimi): kişi, ev, ayar, arama, zil, takvim, konum, zarf, telefon, kilit, kalp, yıldız, paylaş, indir, yükle, kamera, resim, müzik, oynat ve durdur, sepet, etiket, grafik, saat, dünya, Wi‑Fi, pil, bulut, klasör, belge, kalem, çöp kutusu, uyarı, bilgi, soru, yön okları ve benzerleri. Lucide (ISC), Tabler (MIT) ve Phosphor (MIT) kümelerinden uyarlanır; lisans metni “Açık kaynak lisansları” ekranına eklenir; marka logosu eklenmez.
- Yeni (Ö2): Resim çerçeveleri ve ızgaralar (10): daire, kalp, yıldız, polaroid, film karesi, telefon ekranı ve 2, 3, 4, 6 bölmeli kolaj ızgaraları; içine resim yerleşir ve kırpılır.
- Yeni (Ö3): Harita ve yön (6): pusula gülü, konum işareti, yol ve nehir, ağaç simgesi, dağ simgesi, ölçek çubuğu.

*2.9 Logo, amblem ve tipografi*

- Mevcut, logo ve amblem (12): Yuvarlak rozet, Kalkan amblem, Altıgen amblem, Mühür, Uygulama simgesi, Defne dallı amblem, Monogram çerçevesi, Kurdeleli rozet, Kanatlı amblem, Yıldızlı daire, Halka, Etiket.
- Mevcut, tipografi (13): Açılış tırnağı, Kapanış tırnağı, Elmaslı ayraç, Noktalı ayraç, Kıvrımlı süsleme, Yay parantez çerçevesi, Köşeli parantez çerçevesi, Kuyruklu alt çizgi, Çift çizgili yazı çerçevesi, Köşe süsü, Elmas madde imi, Yazı satır kılavuzu, Harf ızgarası.
- Yeni (Ö2): Logo kurgu ızgaraları (4): altın oran daireleri, 8x8 ızgara, dairesel logo kılavuzu, uygulama ikonu güvenli alan maskesi.
- Yeni (Ö3): Eski tarz etiket ve madalyonlar (10): köşe süsleri, kartuş, madalyon, eski tarz etiketler.

*2.10 Arayüz taslağı*

- Yeni (Ö2): Arayüz öğeleri (12): telefon ve tablet çerçevesi, tarayıcı penceresi, buton, kart, metin alanı, onay kutusu, anahtar, kaydırıcı, sekme çubuğu, gezinme çubuğu, açılır pencere.

*2.11 Desen karoları ve doku*

- Yeni (Ö3): Desen karoları (10): çizgili, noktalı, kareli, zikzak, pul, girih, Memphis, ekose, balıksırtı, kumaş dokusu; dolgu desen sistemiyle (`PaperRepository`) birleştirilir.

**Vektörel toplam:** bugün 171, önerilerle yaklaşık 420 (60’ı ikon setinin çizgi ve dolgu biçimleri).

**Vektörel şekillerde renk, gradyan ve efekt (Ahmet, 1 Ocak 2027).** Gerektiğinde bazı Vektörel şekiller hazır renk, gradyan ve efektle gelir. Yalnız uygulamada zaten bulunan özellikler kullanılır. Koddan çıkan liste şöyle:

- Stil (`ShapeStyle`): kontur rengi ve kalınlığı, dolgu rengi ve saydamlığı, köşe yuvarlaklığı, doğrusal ya da dairesel gradyan (iki ve daha çok renk, açı), ton dolgusu.
- Vektör efektleri (`V64CorelFx`): karışım, kontur, gölge, iç gölge, blok gölge, ekstrüzyon, eğim (bevel), mercek, saydamlık, zarf, perspektif, PowerClip.
- Canlı vektör bozmaları (`VectorEffect`): kaydırma, bükme, pürüzlendirme, zikzak, dalga, it-çek, burgu.
- Canlı efektler (`V64Effects`, 12 kategori): örneğin ışık ve gölge, kabartma ve yüzey.

Şekil grubuna göre öneri:

- Blok oklar ve süreç okları: doğrusal gradyan ve blok gölge.
- Rozet, mühür, amblem ve logo: dairesel gradyan ve eğim.
- Yıldız, patlama ve ışık parlaması: dairesel gradyan, saydamlık ve parlama.
- Afiş, kurdele ve indirim etiketleri: iki tonlu dolgu ve gölge.
- Arayüz öğeleri: yumuşak gölge ve köşe yuvarlaklığı.
- Resim çerçeveleri: iç gölge.
- İkonlar, akış şeması ve diyagram: düz renk ya da renksiz; stil kullanıcının seçiminden gelir.

Kurallar:

- Stilli şekil eklendiğinde bütün özellikler düzenlenebilir ya da kaldırılabilir olur; şekil sıradan bir vektör nesnesi gibi davranır.
- Seçicide “Sade / Stilli” seçimi bulunur; öntanımlı seçim Sade’dir.
- Kütüphane biçimi (`CatalogVector` ve ikili katalog) bugün yalnız düz renk taşıyor. Şekle isteğe bağlı bir “stil” alanı eklenir: stil, efekt adı ve ayarları. İkili biçim, öğe sonuna yeni alan eklenmesine zaten izin veriyor; eski sürümler bu alanı atlar.
- Uygulamada olmayan bir özellik (örneğin desenli kontur ya da 3B malzeme) için şekil stillendirilmez.

**Geliştirme önerileri:** seçicide arama ve “son kullanılanlar”; SVG’den katalog aracı (kod yazmadan şekil eklemek için); kütüphaneye parametre desteği ve yerleşik şekillerin kütüphaneye taşınması (Swift kopyası kalkar); mod bazlı “Öne çıkanlar”; anonim kullanım sayacı ve sonuçsuz aramaların listesi.

*Ekler (proje dosyaları, drawguidance/performans-plani/sekil-envanteri/):* sekil-envanteri.md (tam liste ve genişletme), sekil-envanteri.tsv, sayfalar/\*.png. *Kaynaklar:* [Quick, Draw! veri kümesi](https://github.com/googlecreativelab/quickdraw-dataset) · [Lucide lisansı](https://lucide.dev/license)

### U6. Tam ekran sunum modu (bütün modlar ve Kaydedilenler)

**Karar (Ahmet, 2 Ocak 2027):** Vektörel, Sanatsal, çizgi roman, not alma, çocuk ve 3B çizimde tam ekran bir sunum modu olacak. Sunum modu “Diğer seçenekler” menüsünden açılacak. Kaydedilenlerdeki resimlerden de sunum moduna geçilebilecek.

**Bugün:** Düzenleyicide araç çubuklarını gizleyen bir görünüm yok. U1’deki tam ekran yalnız sistem çubuklarını gizler. Kaydedilenlerde resme dokununca paylaşma düğmeli bir önizleme penceresi açılıyor (`ImagesScreen`), resimler arasında kaydırma ve slayt gösterisi yok.

**Nasıl çalışır:**

- **Açılış:** Düzenleyicide ⋮ “Diğer seçenekler” › “Sunum modu”. Kaydedilenlerde önizlemedeki “Sunum” düğmesi, ya da birden çok resim seçilip “Sunum”.
- **Ortak davranış:** Sistem çubukları ve bütün araç çubukları gizlenir (U1 altyapısı), içerik ekrana sığdırılır. İki parmakla yakınlaştırma ve kaydırma çalışır; çift dokunuş ekrana sığdırır. Sunumda çizim yapılamaz, yanlışlıkla iz bırakılmaz. Ekran kararmaz (Android `FLAG_KEEP_SCREEN_ON`, iOS `isIdleTimerDisabled`). Çıkış geri hareketiyle, klavyede Esc ile ya da dokununca beliren ve 3 saniyede kaybolan küçük kapat düğmesiyle.
- **Not alma:** Sayfa sayfa yatay kaydırma, sayfa numarası göstergesi. Geliştirme: parmak ya da kalemle iz bırakıp kaybolan, kayda geçmeyen lazer işaretçi.
- **Çizgi roman:** Sayfa sayfa gösterim. İkinci adımda kare kare okuma: okuma sırasıyla her kareye yakınlaşılır, karelerin konumu belgede zaten var.
- **Vektörel ve Sanatsal:** Bütün çalışma alanı. Sanatsalda “adım adım” seçeneği katmanları sırayla açar, çizimin nasıl kurulduğu gösterilir (U2’deki adım katmanlarıyla uyumlu).
- **Çocuk:** Büyük kapat düğmesi. Dış bağlantı olmadığı için ebeveyn kapısı gerekmez.
- **3B çizim:** Kendiliğinden yavaş dönen sahne (dönen video kodundaki kamera yolu kullanılır); sürükleyince elle döner, düzenleme kapalıdır.
- **Kaydedilenler:** Klasördeki ya da seçili resimler arasında kaydırma. Otomatik slayt gösterisi 3, 5 ya da 10 saniye aralıkla.

**Performans:** Sunum, düzenleyicinin önbellekteki görüntüsünü kullanır, baştan çizim yapmaz. Yalnız görünen sayfa tam çözünürlükte açılır; sonraki sayfa düşük öncelikle hazırlanır. Kaydedilenlerde resim ekran boyutuna küçültülerek açılır (`inSampleSize`). 3B sahne dururken çizim durur.

**Geliştirme fikirleri:** Cihaz televizyona ya da projeksiyona bağlıyken (Android `Presentation`, iOS dış ekran ve AirPlay) içerik büyük ekranda, denetimler telefonda. Sunumu MP4 olarak kaydetmek.

**Aşama:** Temel sunum modu Faz 1’de (U1 ile birlikte). Kare kare çizgi roman, lazer işaretçi ve dış ekran Faz 2’de.

### U7. Denge ve stres testleri: sınırların zorlanması

**Karar (Ahmet, 2 Ocak 2027):** Denge (kararlılık) ve stres testleri yapılacak, uygulamanın sınırları bilerek zorlanacak.

**Amaç:** Donma, çökme ve bellek sınırlarını kullanıcıdan önce bulmak. Her sınır için açık bir üst değer koymak ve o değere gelince uygulamanın çökmek yerine düzgün davranmasını sağlamak (uyarı, düşük kaliteli önizleme ya da Performans modu).

**Test sahneleri (Faz 0’daki S1–S7’ye ek):**

- S8: tek sayfada 10.000 çizgi (Vektörel).
- S9: canlı efektli 500 eleman.
- S10: maske ve karışım modlu 64 katman.
- S11: 200 sayfalık defter, S12: 600 balonlu 100 sayfalık çizgi roman.
- S13: 20.000 çizgili 3B sahne.
- S14: 12.000×12.000 piksellik resim ekleme.
- S15: %2500 zumda sürekli kaydırma, S16: art arda 1.000 geri al ve yinele.
- S17: 30 dakika kesintisiz çizim (robotla, ısınma ve bellek sızıntısı için).
- S18: 200 tuvali art arda açıp kapatma ve hızlı mod değiştirme.
- S19: kayıt sırasında uygulamanın sistemce kapatılması, S20: disk dolu.
- S21: paket ya da dil dosyası inerken bağlantının kopması (H12).

**Araçlar:** Android’de Macrobenchmark, JankStats, Perfetto, LeakCanary (yalnız test derlemesinde), StrictMode, `adb shell monkey` ve düşük bellek benzetimi (`am send-trim-memory`). iOS’ta XCTest performans ölçümleri (`XCTClockMetric`, `XCTMemoryMetric`, `XCTCPUMetric`, `XCTOSSignpostMetric`), Instruments, bellek uyarısı benzetimi ve sahadan MetricKit verisi. Cihazlar: desteklenen en zayıf cihazlar (Android 6 ve 2 GB, iPhone 8, iPad 5) AWS Device Farm’da. Sunucu: paket ve dil uçları için k6 ile yük testi (ör. yayın günü 1.000 cihazın aynı anda istemesi).

**Sınırlar tablosu:** Katman sayısı, resim boyutu, sayfa sayısı ve sayfa başına canlı efektli eleman sayısı için üst değerler Faz 0 ölçümüyle belirlenir. Sınıra gelince ne olacağı da yazılır (ör. büyük resim ekranın iki katına küçültülür, bütçeyi aşan efektler önizlemede düşük kalitede çizilir).

**Kabul ölçütleri:** Hiçbir sahnede çökme ya da ANR yok. Faz 3 sonunda S8–S10’da en zayıf cihazda etkileşim ≥ 30 fps. Çizim motoru önbelleği ≤ 96 MB. 30 dakikalık testte bellek büyümesi %10’un altında. Sistemce kapatılan uygulama açılınca son 2 saniyeden fazlası kaybolmaz.

**Aşama:** Kurulum ve ilk ölçüm Faz 0’da. Kısa bir alt küme her gece öykünücüde, tam takım her yayından önce Device Farm’da koşar.

### U8. Yatay ekranda daha büyük üst menü ve çocuk modunda sekmeli alt panel

**Karar (Ahmet, 2 Ocak 2027):** Yatay ekranda Vektörel, Sanatsal, not alma ve çizgi romanda üst menüdeki düğmeler biraz büyüyecek. Çocuk modunda alt paneller çizim modlarındaki gibi çok sekmeli olacak ve sekmeye küçültülebilecek. Boya kovası, boyama gibi uygulanması gereken bir araçta uygulayınca panel kendiliğinden sekmeye küçülecek.

**Bugün:** Üst menü düğmeleri `NeuIconButton` ile 42 dp. Yatayda adları simgenin altında yazıyor (`LocalButtonLabels`), sığmazsa satır kayıyor. Çizim modlarında alt panel sekmeli ve küçültülebilir (`V56BottomPanel`, `BottomTab`, küçültme düğmesi). Çocuk modunda ise araç satırı (`KidsToolRow`) ve renk ile fırça boyu çubuğu (`KidsPaintBar`) sekmesiz, alt alta ve hep açık.

**1) Üst menü:**

- Yatay ekranda üst menü düğmeleri 42 dp’den 48 dp’ye, tablette 52 dp’ye çıkar; simge ve alttaki ad da orantılı büyür. 48 dp Android’in, 44 pt Apple’ın önerdiği en küçük dokunma alanıdır.
- Yalnız üst menü değişir: yeni bir `LocalTopMenuScale` değeri üst menüye verilir, uygulamanın öteki düğmeleri aynı kalır.
- Yüksekliği az olan yatay telefonda (yükseklik < 400 dp) boyut kalan yere göre ayarlanır, tuval küçülmez. ⋮ ve kaydet düğmesi yine hep görünür, sığmayan düğmeler kayar.
- iOS’ta aynı kural `CanvasEditScreen` araç çubuğunda uygulanır (44 pt’den 50 pt’ye).

**2) Çocuk modunda sekmeli alt panel:**

- Çizim modlarındaki sekmeli panel (`V56BottomPanel`) çocuk moduna da gelir. Sekmeler: Araçlar (kalem, silgi, boya fırçası, boya kovası, geri al, yinele), Renkler, Fırça boyu. Varsa çıkartmalar ve şekiller ayrı sekmede.
- Sekmeler çocuk boyutunda: en az 56 dp, simge ve kısa ad. Maskot ipuçları olduğu gibi kalır.
- Ok düğmesiyle panel sekme şeridine küçülür; sekmeye dokununca yeniden açılır.
- **Kendiliğinden küçülme:** Boya kovası, boyama fırçası ya da çıkartma yerleştirme gibi tuvale uygulanan bir araç seçilip renk seçildikten sonra çocuk “Uygula”ya bastığında ya da tuvale ilk kez dokunduğunda panel kendiliğinden sekme şeridine küçülür ve tuval büyür. Bir sekmeye dokununca panel açılır.
- iOS’ta aynı düzen.

**Aşama:** Faz 1 (arayüz işi, düşük emek). Yatay ve dikey, telefon ve tablette ekran görüntüsü testiyle denetlenir.

### U9. 3B çizim ve çizgi roman şablonları

Ayrı bir çalışmada hazırlandı (daha gelişmiş ve estetik şablonlar). Ahmet 2 Ocak 2027’de sonucu onayladı ve bu plana alınmasını istedi.

**Karar (Ahmet, 2 Ocak 2027):** aşağıdaki 5 çizgi roman/manga şablonu, uygulamadaki **eski çizgi roman şablonlarının hepsinin yerine** çizgi roman şablonu olarak eklenir. 3 örnekli 3B sahne de bunlarla birlikte 3B çizime eklenir. Hepsi yalnız uygulamadaki araç ve varlıklarla yapılır ve uygulamaya gömülür.

- **Çizgi roman, 3 şablon, her biri 2 sayfa:** Neon şehir soygunu, Kayıp harita, Kahraman doğuyor. İkinci sayfa hikâyeyi devam ettirir.
- **Manga, 2 şablon, her biri 2 sayfa (sağdan sola):** Kılıç düellosu, Büyücü okulu.
- **Çıkan eski şablonlar:** assets/templates/catalog.json’daki 9 çizgi roman şablonunun hepsi (5 boş düzen ve 3 hikâyeli sayfa dahil) kaldırılır. Hikâyeli şablonların kendi klasörlerine kopyaladığı img\_\*.webp görselleri de silinir (yaklaşık 2,5 MB kazanç). Yeni şablonlar görsel kopyalamaz, karakter, arka plan ve efektlere katalog kimliğiyle bağlanır. Panel aracındaki 23 panel düzeni (ComicTemplates) şablon değil, düzen seçeneği olduğu için kalır.
- **Her şablon için kalite denetimi:** karakter panelden kesilmez (yakın plan büstleri yalnız alttan kesilir), balon ve ses efekti yüzü kapatmaz, karakter konuştuğu kişiye döner, görsel bulanıklaşacak kadar büyütülmez. Bu denetim derleme aşamasında otomatik çalışır; karakter varlıklarına yüz kutusu metaverisi eklenir.
- **3B çizim, 3 örnekli sahne:** Deniz feneri adası (toon), Mercan resifi (yumuşak), Şehir caddesi (yumuşak, mavi saat). Şablon seçicide ve ana sayfadaki “Şablondan oluştur” şeridinde görünür.

Ayrıntı, önizlemeler ve ekran görüntüleri: [Çizgi roman ve 3B çizim şablonları planı](https://claude.ai/artifact/JxRmreWvHDUD2782FhWT5T), “Seçilen kapsam” bölümü. Oradaki daha geniş listeler sonraki paketler için seçenek olarak kalır.

**Önizlemeler.** Çizgi roman sayfaları uygulamanın kendi karakter, arka plan, efekt ve yazı tipi dosyalarıyla birleştirildi. 3B sahneler uygulamanın 3B motoruyla çizildi.

Neon şehir soygunu (sayfa 1 ve 2):

![Neon şehir soygunu, iki sayfa](../sablon-plani/onizleme/secilenler/ikili-cizgi-roman-1-neon-sehir-soygunu.jpg)

Kayıp harita (sayfa 1 ve 2):

![Kayıp harita, iki sayfa](../sablon-plani/onizleme/secilenler/ikili-cizgi-roman-2-kayip-harita.jpg)

Kahraman doğuyor (sayfa 1 ve 2):

![Kahraman doğuyor, iki sayfa](../sablon-plani/onizleme/secilenler/ikili-cizgi-roman-3-kahraman-doguyor.jpg)

Kılıç düellosu, manga (sayfa 1 ve 2):

![Kılıç düellosu, iki sayfa](../sablon-plani/onizleme/secilenler/ikili-manga-1-kilic-duellosu.jpg)

Büyücü okulu, manga (sayfa 1 ve 2):

![Büyücü okulu, iki sayfa](../sablon-plani/onizleme/secilenler/ikili-manga-2-buyucu-okulu.jpg)

3B: Deniz feneri adası

![Deniz feneri 3B sahne](../sablon-plani/onizleme/secilenler/3b-deniz-feneri.png)

3B: Mercan resifi

![Mercan resifi 3B sahne](../sablon-plani/onizleme/secilenler/3b-mercan-resifi.png)

3B: Şehir caddesi

![Şehir caddesi 3B sahne](../sablon-plani/onizleme/secilenler/3b-sehir-caddesi.png)

### U10. Ortak araçlar ortak kütüphanelerde, moda özgü olanlar mod kütüphanelerinde

**Karar (Ahmet, 2 Ocak 2027):** Modlarda ortak olan araç ve işlemler ortak kütüphanelere alınacak; farklı olanlar modlara özel kütüphanelerde duracak.

**Bugün:** Android’de üç modül var: `app`, `core:model`, `core:content`. Bütün modların düzenleyicisi `app` içinde, tek bir yerde (`canvasedit`, \~55 bin satır). `CanvasEditScreen` 3.470, `CanvasEditViewModel` 3.863 satır; modlar `kind`, `simple`, `kids` gibi koşullarla ayrılıyor. iOS aynı mantığın ayrıca yazılmış Swift eşi (`Core/Content` \~51 bin, `Features/CanvasEdit` \~35 bin satır). Bir araçtaki hata iki platformda ve çoğu zaman birkaç mod yolunda ayrı ayrı düzeltiliyor.

**Hedef yapı (Android):**

- `core:model` (var): veri yapıları.
- `core:content` (var): şekiller, fen içerikleri. Üreteçler H1 ile derleme aracına taşınır.
- `core:render` (yeni): fırça izi çizimi, katman birleştirme, efektler (`V64LiveFx`, CorelFx), döşeme önbelleği (O1). Bütün modlar aynı çiziciyi kullanır.
- `core:tools` (yeni): moddan bağımsız araç ve işlemler: seçim, dönüştürme, geri al ve yinele geçmişi, boya kovası, damlalık, pathfinder ve hizalama, içe ve dışa aktarma, otomatik kayıt, cetvel, simetri ve ızgara.
- `core:ui` (yeni): Neu bileşenleri, sekmeli alt panel, araç düğmeleri, renk seçici, fırça penceresi, üst menü (U8 ölçeğiyle birlikte).
- Mod modülleri, yalnız moda özgü olanlarla: `feature:vector` (yol araçları, vektör efekt arayüzü), `feature:artistic` (boya katmanları, Krita tarzı fırçalar), `feature:comic` (kareler, balonlar, çizgi roman içerikleri), `feature:notes` (sayfalar, tablo, fen şekilleri, el yazısı), `feature:kids` (maskot, oyunlar), `feature:sketch3d` (3B çizici).
- `app`: gezinme, ana sayfa, hesap, abonelik, reklam.

**Kurallar:** İki ya da daha çok modda kullanılan araç `core`’a girer. Bir mod modülü başka bir mod modülüne bağlanamaz. Modlar araçlarını bir araç kayıt defterine (`ToolRegistry`: kimlik, simge, yardım metni, hangi modlarda görüneceği, işlem) bildirir; menüler bu listeden kurulur.

**iOS:** Aynı bölünme Swift Package hedefleriyle: `DGModel`, `DGContent`, `DGRender`, `DGTools`, `DGUI` ve mod hedefleri. Uzun vadede O23 ortak yerel çekirdek (`dg_core`) çizim ve efekt kodunun iki platformda iki kez yazılmasını bitirir.

**Yöntem:** Tek seferde büyük taşıma yapılmaz, her adım tek başına yayınlanabilir:

1. Araç envanteri: her aracın hangi modlarda kullanıldığı (`modeToolbar`, `artOrder`, `ToolHelp` listelerinden).
2. Önce `core:ui` ve `core:render` ayrılır, davranış değişmez. U11’deki altın görüntü testleri bunu korur.
3. Araçlar birer birer `core:tools`’a taşınır.
4. `CanvasEditViewModel` mod başına denetleyicilere bölünür.

**Kazanç:** Bir düzeltme bütün modlara birden gider. Gradle modül önbelleğiyle derleme hızlanır. Her modül ayrı test edilir. Faz 3’teki döşeme motoru tek yerde, `core:render`’da yazılır.

**Aşama:** Faz 2. `core:render` ayrımı Faz 3 döşeme motorundan önce bitmeli.

### U11. Son 10 sürümde eklenen araç ve efektlerin vaat ettiğini yaptığını test etmek

**Karar (Ahmet, 2 Ocak 2027):** Çizim modlarında son 10 sürümde eklenen araç ve efektler tek tek, vaat ettikleri işlevi tam olarak yerine getiriyor mu diye test edilecek.

**Kapsam (v58–v67, 1.15.0–1.18.0, Vektörel ve Sanatsal; aynı araçlar çizgi roman ve not almada da varsa orada da):**

- v58: çift fırça, kişisel fırçalar, 2B filtreler, katman maskesi, zaman atlamalı kayıt, animasyon yardımcısı (yalnız Vektörelde; Sanatsaldan kaldırılıyor, bkz. U12).
- v59–v62: fırça penceresi ayarları, “farklı kaydet” ve “yeni fırça”, resim fırçası.
- v63: katman opaklığı, görüntüyü düzleştir, kaynaştır, %2500 zum, silgi halkası, Renk düğmesi, boya kovası.
- v64: vektör araçları (genişlik, bükme, burgu ve ötekiler), 15 CorelDRAW tarzı efekt, özellikler penceresi, boya kutusu ve gradyan aracı, Krita tarzı boya ve vektör katmanları, 12 kategorili efekt penceresi, vektörlere canlı raster efekt, referans görseli, tek araç kuralı, pathfinder ve hizalama.
- v65–v67: dil ve dağıtım işleri; yeni çizim aracı yok, bu sürümler testin dışında. (Ahmet, 2 Ocak 2027: 192 dilde görünüm testi plandan çıkarıldı.)

**Her araç için test:**

1. **Vaat:** Aracın yardım metni (`ToolHelp`) ve sitedeki sayfası ne yapacağını söylüyorsa test onu ölçer.
2. **Otomatik işlev testi:** Sabit bir girişle ölçülebilir bir sonuç denetlenir. Örnekler: boya kovası yalnız kapalı alanın içini boyar; gölge `dx`, `dy` kadar kayar; karışım adım sayısı kadar ara şekil üretir; pathfinder birleşiminin alanı şekillerin birleşim alanına eşittir; %50 katman opaklığı pikselin alfasını yarıya indirir; düzleştirme görüntüyü değiştirmez; damlalık rengi birebir okur.
3. **Altın görüntü:** Aynı giriş Android’de ve iOS’ta çizilip kayıtlı görüntüyle ve birbiriyle karşılaştırılır (küçük piksel farkı payıyla).
4. **Gidiş dönüş:** Geri al, yinele, kaydet ve yeniden aç sonucu korur.
5. **Cihazda elle denetim:** Hareketle çalışan araçlar için liste: parmak ve kalem, telefon ve tablet, dikey ve yatay.
6. **Hız:** En zayıf cihazda ölçüm (U7 ile birlikte).

**Altyapı:** `tools/web-docs` uygulamayı her araçla kendisi sürüyor (`showcase`, `studio`) ve menüde olup belgesi olmayan araçta hata veriyor. Aynı liste test kapsamı için kullanılır, böylece hiçbir araç atlanmaz; sürücüye beklenen sonuç denetimleri eklenir.

**Çıktı:** Araç, sürüm, vaat, Android sonucu, iOS sonucu ve not sütunlu bir rapor. Sonuç tam, eksik ya da bozuk olarak işaretlenir. Eksik ve bozuklar öncelik sırasıyla bir düzeltme listesine girer. Testler CI’da gerileme testi olarak kalır.

**Aşama:** Faz 0. Performans işleri çizim kodunu değiştirmeden önce altın görüntü tabanı hazır olmalı; O1, O5 ve O6 sonrası görüntünün aynı kaldığı buna göre denetlenir.

### U12. Sanatsal çizimden animasyon yardımcısının kaldırılması

**Karar (Ahmet, 2 Ocak 2027):** Animasyon yardımcısı Sanatsal çizimden kaldırılacak.

**Bugün:** v58’de gelen animasyon yardımcısı katmanları kare olarak kullanıyor. Yalnız etkin kare ve soğan kabuğu görünüyor, alttaki çubukta oynat, önceki ve sonraki kare düğmeleri var. Açma anahtarı Katmanlar panelinde (Android `LayersPanelContent`, `AnimationController`, `AnimationBar`; iOS `AnimationController.swift`, `V59AnimationBar.swift`). Anahtar `V56Flags.Feature.ANIMATION` ile açılıyor ve bugün Sanatsalda da görünüyor.

**Yapılacak:**

- Sanatsal tuvalde (`SIMPLE_ART`) Katmanlar panelindeki animasyon anahtarı ve animasyon çubuğu gösterilmez. Sanatsalın araç yardımından, eğitimlerinden ve sitedeki Sanatsal sayfasından animasyon yardımcısı anlatımı çıkarılır.
- Vektörel çizimde animasyon yardımcısı olduğu gibi kalır. Not almadaki “Canlandır” (parametreli şekillerin hareketi) bu işten etkilenmez.
- **Var olan tuvaller:** Kareler zaten katman olduğu için veri kaybı olmaz. Animasyon yardımcısı açık kaydedilmiş bir Sanatsal tuval açılınca yardımcı kapatılır ve bütün katmanlar normal görünür. Kullanıcıya bir kez kısa bir not gösterilir: “Animasyon yardımcısı artık Vektörel çizimde; kareleriniz katman olarak duruyor.”
- Android ve iOS birlikte yapılır. U11’deki testlere “Sanatsalda animasyon anahtarı görünmez, eski animasyonlu tuval katmanlarıyla açılır” denetimi eklenir.

**Aşama:** Faz 1 (düşük emek, düşük risk).

### U13. Katman yönetimi: değerlendirme ve öneriler

**İstek (Ahmet, 2 Ocak 2027):** Katman yönetimi başarılı mı, ayarlar ve seçenekler yeterli mi? Krita, Inkscape ve benzerlerinin belge ve eğitimleriyle karşılaştırıp öneri ver.

**Bugün uygulamada olanlar (koddan, `Layer` modeli, `LayerController`, Katmanlar paneli):**

- Katman türleri: boya (raster) ve vektör katmanı, iç içe grup katmanı, referans katmanı, doku dolgu katmanı, katman maskesi (düzenle, kapat, sil).
- Ayarlar: görünürlük, kilit, her satırda opaklık, 17 karışım modu, alfa kilidi, alttakine kırpma, katman renk ayarları.
- İşlemler: ekle, sil, yeniden adlandır, çoğalt, yukarı ve aşağı taşı, seçimi katmana taşı, birleştir (vektör ya da raster), aşağıyla birleştir, görünenleri düzleştir, kaynaştır, boya ile vektör arasında dönüştür, grupla, grubu çöz, gruba gir ve çık, grubu daralt, çoklu seçim ve tümünü seç.
- Dışa aktarma: katmanlı PSD (opaklık, karışım, kırpma ve alfa kilidiyle), SVG’de katmanlar grup olarak. Katman sayısına sınır yok.

**Değerlendirme:** Temel katman işleri güçlü ve mobil çizim uygulamalarının çoğundan geniş: Procreate’in temel katman seçeneklerinin hepsi var, ayrıca vektör katmanı, iç içe grup ve PSD dışa aktarma da var. Krita ve Affinity’nin gerisinde kaldığı iki alan var: (1) katmanları bulma ve düzenleme kolaylığı (küçük resim, sürükle-bırak, dokunarak katman seçme, etiket ve süzme); (2) yıkıcı olmayan katmanlar (ayar ve filtre katmanı, düzenlenebilir dolgu katmanı, katman efektleri, klon katman).

**Öneriler, öncelik sırasıyla:**

*Ö1: kullanım kolaylığı (düşük ve orta emek)*

1. **Katman küçük resimleri.** Her satırda katmanın küçük görüntüsü; maske varsa yanında maske resmi. Bugün satırlarda yalnız ad ve eleman sayısı var. Resimler O2’nin katman önbelleğinden düşük çözünürlükte üretilir, çizim bitince gecikmeli güncellenir; ana iş parçacığında çizilmez.
2. **Sürükle-bırak ve toplu işlem.** Katman satırı sürüklenerek sıralanır ve bir grubun içine bırakılır. Çoklu seçimde gizle, kilitle, grupla, taşı, sil ve opaklık toplu uygulanır. Procreate’te iki katmanı kıstırarak birleştirme hareketi de eklenebilir.
3. **Dokunarak katman seçme.** Tuvalde uzun basınca o noktada çizimi olan katmanlar listelenir ve biri seçilir (Procreate Layer Select, Krita’da R ile tıklama). “Katman içeriğini seç”: katmanın dolu pikselleri seçim olur (Procreate’te iki parmakla basma).
4. **Tek göster ve ötekileri kilitle.** Göz simgesine uzun basınca yalnız o katman görünür, yeniden basınca eski hal döner. Ayrıca “öteki katmanları kilitle” ve “tümünü göster” (Inkscape’in katman menüsü).
5. **Renk etiketleri ve süzme.** Katmana ve gruba renk etiketi; panelde renge ya da ada göre süzme (Krita 5, Inkscape 1.3). Çok katmanlı çizgi roman ve Sanatsal çizimde katman bulmayı hızlandırır.
6. **Seçimden yeni katman ve tek katman dışa aktarma.** “Kopyala ve yeni katmana yapıştır”, “Kes ve yeni katmana taşı”; tek katmanı saydam PNG olarak kaydetme.
7. **Grup karışımı ve geçiş modu.** Bugün grup görünürlük, kilit ve opaklığı alt katmanlara geçiriyor. Gruba da karışım modu verilir ve “geçiş” (pass-through) seçeneği eklenir: açıkken içerideki katmanların karışım modları grubun dışındaki katmanlara da etki eder (Krita ve Photoshop davranışı).

*Ö2: yıkıcı olmayan katmanlar (orta ve yüksek emek, Faz 2 katman önbelleğinden sonra)*

8. **Düzenlenebilir dolgu katmanı.** Bugünkü doku dolgusu genelleşir: düz renk, gradyan, desen ya da tram; rengi ve gradyanı sonradan değiştirilebilir (Krita fill layer). Paletten katman listesine renk sürüklenince dolgu katmanı oluşur.
9. **Ayar ve filtre katmanı, filtre maskesi.** Efekt penceresindeki 12 kategorideki renk ayarları ve filtreler (parlaklık, HSL, eğriler, bulanıklaştırma…) katman olarak eklenir ve altındaki katmanları bozmadan etkiler; maske olarak eklenirse yalnız bir katmanı etkiler (Krita filter layer ve filter mask, Affinity adjustment layer). Ayar sonradan değiştirilebilir ya da kaldırılabilir. Performans: sonuç katman önbelleğinde tutulur, ayar sürüklenirken düşük çözünürlükte önizlenir (O6 ile aynı kural).
10. **Katman efektleri (fx).** Bugün gölge ve parlama gibi efektler tek tek elemanlara uygulanıyor (CorelFx, canlı efekt). Aynı efektler bütün katmana ya da gruba verilebilir: gölge, dış ve iç parlama, kontur, kabartma (Affinity fx).
11. **Klon (bağlı) katman.** Asıl katman değişince kendiliğinden güncellenen kopya (Krita clone layer). Desen, simetri ve çizgi romanda tekrarlanan arka planlar için.

*Ö3: daha sonra*

12. **Birleşik “Katmanlar ve nesneler” ağacı (Vektörel).** Inkscape 1.3 gibi katmanın altında nesneler listelenir; nesne tek tek gizlenir, kilitlenir, yeniden adlandırılır ve sürüklenir.
13. **Seçim maskesi ve kayıtlı seçimler** (Krita selection mask), **dönüştürme maskesi** (katmanı bozmadan döndürme ve ölçekleme).
14. **PSD ve OpenRaster (.ora) içe aktarma.** Bugün PSD yalnız dışa aktarılıyor. Katmanlı dosyaları (Procreate, Photoshop, Krita) katmanlarıyla açabilmek ve Krita ile alışveriş için ORA yazmak.
15. **Cihaza göre katman sınırı ve bellek göstergesi.** Procreate gibi tuval boyutuna ve cihazın belleğine göre üst katman sayısı gösterilir; sınıra yaklaşınca uyarır. Değerler U7 stres testlerinden gelir.

**Karar (Ahmet, 2 Ocak 2027): öneriler Sanatsal ve Vektörel çizime ihtiyaca göre eklenir.** Sanatsal Krita gibi piksel (boya) ağırlıklıdır; yıkıcı olmayan ayar ve maske katmanları burada gerekir. Vektörel Inkscape ve Illustrator gibi nesne ağırlıklıdır; nesne düzeni, katman efektleri ve simge (klon) burada gerekir. Vektörel nesneler zaten yıkıcı olmadan düzenlendiği için ayar, seçim ve dönüştürme maskeleri orada gerekmez.

| Öneri | Sanatsal | Vektörel | Aşama |
| --- | --- | --- | --- |
| 1. Katman küçük resimleri | Var | Var | Faz 2 (O2 ile) |
| 2. Sürükle-bırak ve toplu işlem (kıstırarak birleştirme dahil) | Var | Var; kıstırarak birleştirme yok (vektör katmanları birleştirilince nesneler korunur, menüden yapılır) | Faz 1 |
| 3. Dokunarak katman seçme | Var: uzun basınca o noktada piksel olan katmanlar listelenir; “katman içeriğini seç” | Var: nesneye dokununca nesnenin katmanı etkin olur; üst üste nesnelerde uzun basınca alttakiler listelenir | Faz 1 |
| 4. Tek göster, ötekileri kilitle, tümünü göster | Var | Var | Faz 1 |
| 5. Renk etiketi ve ada ya da renge göre süzme | Var | Var | Faz 1 |
| 6. Seçimden yeni katman, tek katmanı PNG kaydetme | Var: kopyala ya da kes, yeni boya katmanına | Var: seçili nesneleri yeni katmana taşı; tek katmanı PNG ve SVG kaydetme | Faz 1 |
| 7. Grup karışım modu ve geçiş modu | Var | Var | Faz 2 |
| 8. Düzenlenebilir dolgu katmanı (renk, gradyan, desen, tram) | Var | Var: arka plan ve zemin için renk ve gradyan; tram yok | Faz 2 |
| 9. Ayar ve filtre katmanı, filtre maskesi | Var | Yok (nesnelere canlı efekt zaten var) | Faz 3 |
| 10. Katman efektleri (gölge, parlama, kontur, kabartma) | Yalnız gölge ve dış parlama | Var: bütün liste; katmanın ve grubun tüm nesnelerine birden | Faz 2 |
| 11. Klon (bağlı) katman | Var: tekrarlanan çizim ve desen | Var, “simge” olarak: asıl nesne grubu değişince bütün kopyalar güncellenir | Faz 2 |
| 12. Birleşik katmanlar ve nesneler ağacı | Yok | Var, Ö3’ten Ö2’ye alındı: nesne tek tek gizlenir, kilitlenir, adlandırılır, sürüklenir | Faz 2 |
| 13. Seçim maskesi ve kayıtlı seçim, dönüştürme maskesi | Var | Yok | Faz 3 sonrası |
| 14. İçe aktarma | PSD ve ORA katmanlarıyla | SVG katmanlarıyla (gruplar katman olur) | Faz 3 sonrası |
| 15. Cihaza göre katman sınırı ve bellek göstergesi | Var (boya katmanları bellek ister) | Gerekmez; çok nesneli sayfada U7 sınırları geçerli | Faz 2 |

**Öteki modlar:** Çizgi romanda 1–5 ve dolgu katmanı. Not almada yalnız 1–4 (sade kalır). Çocuk modunda katman paneli değişmez.

**Aşama:** Tablodaki aşama sütunu geçerlidir. Küçük resimler O2’nin katman önbelleğiyle birlikte gelir. Ayar ve filtre katmanları katman önbelleği ve döşeme motoru olmadan zayıf cihazda ağır kalır, bu yüzden Faz 3’te. Her yeni katman türü PSD ve SVG dışa aktarmaya, Android ile iOS’a birlikte ve U11 testlerine eklenir.

*Kaynaklar:* [Krita: Katmanlar ve maskeler](https://docs.krita.org/reference_manual/layers_and_masks.html) · [Krita: Katmanlar paneli](https://docs.krita.org/en/_sources/reference_manual/dockers/layers.rst.txt) · [Krita: Kırpma ve alfa kalıtımı](https://docs.krita.org/Clipping_Masks_and_Alpha_Inheritance) · [Krita: Katman menüsü](https://docs.krita.org/reference_manual/main_menu/layers_menu.html) · [Inkscape: Katmanlar (FLOSS Manuals)](https://archive.flossmanuals.net/inkscape/ch036_layers.html) · [Inkscape 1.3 yenilikleri](https://itsfoss.com/news/inkscape-1-3-release.md) · [Procreate: Katman seçenekleri](https://help.procreate.com/procreate/handbook/5.0/layers/layers-options) · [Procreate: Katmanları düzenleme](https://help.procreate.com/procreate/handbook/layers/layers-organize) · [Affinity Designer katmanları](https://logosbynick.com/affinity-designer-layers/)

## Yeni maddelerin aşamalara dağılımı

Yukarıdaki “Aşamalı plan” tablosu aynen geçerli; yeni maddeler şu aşamalara eklenir. Emek: D düşük, O orta, Y yüksek.

| Aşama | Madde | Emek | Beklenen etki | Risk |
| --- | --- | --- | --- | --- |
| Faz 0 | O22 ölçüm araçları; notlar ve 3B için test sahneleri (S5: 50 sayfalık defter, S6: 2000 çizgili 3B sahne, S7: gelişmiş karışımlı 3B katman) | D | Hangi maddenin gerçekten gerekli olduğunu gösterir | Yok |
| Faz 1 | N2 kütüphane listesinde içerik okumamak | D | Kütüphane ve otomatik kayıt sırasında gereksiz disk okuması biter | Düşük |
| Faz 1 | D2 iOS 3B: izdüşüm GPU’da, kalıcı tamponlar | O | iOS’ta 3B döndürme akıcı | Düşük |
| Faz 1 | D7 gölge önbelleği, D8 etkileşim kalitesi | D | 3B kare süresi düşer | Düşük |
| Faz 1 | O18 ısı payını uyarlanır kaliteye bağlamak | D | Uzun oturumda dalgalanma azalır | Düşük |
| Faz 1 | O19 metin yerleşimini arka plana almak | D | Çok balonlu sayfada takılma kalkar | Düşük |
| Faz 1 | Gömülü içerik: H1 hazır katalog, H3 gömülü küçük resimler, T1 gömülü tanıma bankası, T2 gömülü şablon özellikleri, T6 yazı tiplerini gerektiğinde yüklemek; T7, T8, T9 | D–O | İlk açılış ve şekil seçici beklemesiz; açılış sonrası arka plan yükü belirgin düşer | Düşük (uygulama \~2–4 MB büyür) |
| Faz 1 | H4 Deflate seviyesi, H6 içeriğe göre görsel kodlama, H8 HTTP sıkıştırması; U1 tam ekran, U3 eğitim yönlendirmesi; U5 Ö1 (gizli 140 şekli açmak, arama, Sanatsal şekillerin renksiz haline çevrilmesi) | D | Kayıt ve görsel ekleme hızlanır; Sanatsal seçici 91’den \~230 şekle çıkar | Düşük |
| Faz 1 | H11/H12 sunucu paketleri: sunucuda yalnız yeni paketler, cihazın eksik paketi paket listesinden kendisinin istemesi, .dgpack vektör paketleri ve paket aracı, iOS’ta aynı akış, seçicilerin birleşik kütüphaneden kurulması | O | Sunucudan gönderilen şekil iki platformda ve bütün modlarda görünür | Düşük |
| Faz 2 | N1 sayfa başına kayıt + N3 tembel sayfa yükleme | O | Büyük defterler açılır, kayıt \~sayfa boyutu kadar | Orta (veri taşıma) |
| Faz 2 | O15/N5 çizgi sadeleştirme | O | Nokta sayısı 3–10 kat azalır (tahmin) | Düşük |
| Faz 2 | O16/N6 kalıcı listeler ve sayfa kapsamlı geri al | O | GC ve geri al belleği düşer | Orta |
| Faz 2 | O20 büyük görseller | O | Fotoğraflı sahnede bellek 4 kat azalır | Düşük |
| Faz 2 | D1 toplu VBO, D4 çok çekirdekli yazılım yedeği | O | 3B’de çizilebilecek çizgi sayısı birkaç kat artar | Orta |
| Faz 2 | H2 tembel kütüphane, H7 fark güncellemesi; U2 çizim şablonları ve ana sayfa şeridi; U5 Ö1 yeni şekiller, SVG’den katalog aracı ve Vektörel şekillerde isteğe bağlı stil alanı (renk, gradyan, efekt) | O | Katalog büyüse de açılış yavaşlamaz; yeni şekiller sürüm beklemeden gelir | Düşük |
| Faz 3 | N4 sayfa içi ekleme günlüğü | O | Yazarken kayıt maliyeti çizgi boyutu kadar | Orta |
| Faz 3 | D3 gelişmiş karışım ve maske GPU’da | Y | Yazılım yedeğine düşüş neredeyse biter | Orta |
| Faz 3 | D5 sıralamasız saydamlık, D6 ayıklama/LOD, D9 arka planda ağ üretimi | O | Büyük 3B sahnede GPU ve bellek yükü düşer | Orta |
| Faz 3 | H5 zstd (ölçümle), H9 çizgi roman görsellerinin kodlaması, H10 3B ağ sıkıştırma; U4 YouTube videoları; U5 Ö2 ve Ö3 şekilleri | O | Uygulama boyutu küçülür, kütüphane \~300 şekil büyür | Düşük |
| Faz 4 | O17 GPU vektör/fırça çizimi denemesi | Y | Önbellek dolumu ve zoom sonrası çizim çok hızlanır | Yüksek |
| Faz 4 | O23 ortak yerel çekirdek (dg\_core, Blend2D değerlendirmesi) | Y | Efektlerde SIMD hızı, üç platformda tek kod | Yüksek |

**U6–U11’in aşamalara dağılımı (2 Ocak 2027):**

- **Faz 0:** U7 test sahneleri, araçlar ve ilk ölçüm; U11 araç ve efekt doğrulaması ve altın görüntü tabanı (performans işlerinden önce).
- **Faz 1:** U6 temel sunum modu (U1 ile birlikte); U8 büyük üst menü ve çocuk modunda sekmeli panel; U12 Sanatsaldan animasyon yardımcısının kaldırılması. Emek düşük, risk düşük.
- **Faz 2:** U6 kare kare çizgi roman, lazer işaretçi, dış ekran; U10 ortak kütüphaneler (önce `core:ui` ve `core:render`). Emek orta ve yüksek, risk orta (büyük kod taşıma; altın görüntü testleri korur).
- **Her fazda:** U7 stres takımı yeniden koşar; U11 testleri gerileme testi olarak kalır.
- **U9** ayrı bir iş olarak yürütülüyor.

**Uygulama boyutu tahmini (plan tamamen uygulanırsa, 2 Ocak 2027).** Temel: PC’deki son derlemelerin ölçülen içeriği (v65 AAB 140,9 MB, v65 imzalı APK 161,8 MB, v66 iOS IPA 87,8 MB). Bunun üstüne kodda hazır duran v67’nin 192 dili, sonra planın boyut değişiklikleri eklendi. Rakamlar tahmindir; gerçek sayı derlemede ölçülür.

| Dosya | v65/v66 (ölçülen) | v67 (192 dil, plan öncesi) | Plan tamamen uygulanınca |
| --- | --- | --- | --- |
| AAB (Play’e yüklenen) | 140,9 MB | \~175 MB | \~167–185 MB |
| Play’den inen (arm64 telefon, 1–2 dil) | \~93 MB | \~93 MB | \~85–103 MB |
| Tek APK (Huawei ve test, bütün ABI ve diller) | 161,8 MB | \~196 MB | \~188–206 MB |
| iOS IPA dosyası | 87,8 MB | \~88 MB | \~81–96 MB |
| App Store’dan inen | \~100–110 MB | \~100–110 MB | \~95–118 MB |

- **Planın ekledikleri:** U2 şablonları +3,5–7 MB; U5 yeni şekiller (simge seti ve renksiz sürümler dahil) +3–4 MB; H3 gömülü küçük resimler +1–2 MB; Android’de H1 gömülü katalog +1,2 MB (iOS’ta zaten var); T1 ve T2 bankaları \~0,3 MB.
- **Planın azalttıkları:** H9 çizgi roman görsellerinin yeniden kodlanması −15 ile −5 MB arası (bugün çizgi roman içeriği 52,7 MB, en büyük kalem); H1 ile uygulamadan çıkan üreteç kodu \~−0,5 MB.
- **v67 dilleri:** Android’de 192 dilin metinleri ve içerik tabloları AAB’yi \~34 MB büyütür, ama dil bölmesi sayesinde Play kullanıcıya yalnız telefonunun dilini indirir (+\~0,3 MB). Tek APK’da bütün diller vardır. iOS yalnız Türkçe ve İngilizce taşır, öteki diller sunucudan iner.
- **App Store:** İndirme boyutu IPA dosyasından büyüktür, çünkü Apple’ın şifrelemesinden sonra program dosyası (ham 37 MB) artık sıkışmaz.
- **Kurulu boyut** her iki platformda indirmenin yaklaşık 1,5 katıdır (yerel kitaplıklar ve program açık durur).

## Kaynaklar

**Akademik ve konferans**

- Guttman, A. “R-trees: A dynamic index structure for spatial searching”, ACM SIGMOD 1984 ([PDF](https://www.cs.princeton.edu/courses/archive/fall08/cos597B/papers/rtrees.pdf)); R\*-ağacı: Beckmann ve ark., SIGMOD 1990.
- Bjørge, M. “Bandwidth-Efficient Rendering” (çift Kawase / dual filtering), ARM, SIGGRAPH 2015 ([slaytlar](https://community.arm.com/cfs-file/__key/communityserver-blogs-components-weblogfiles/00-00-00-20-66/siggraph2015_2D00_mmg_2D00_marius_2D00_slides.pdf), [notlar](https://community.arm.com/cfs-file/__key/communityserver-blogs-components-weblogfiles/00-00-00-20-66/siggraph2015_2D00_mmg_2D00_marius_2D00_notes.pdf)).
- Ciao, S. ve ark. “Ciallo: GPU-Accelerated Rendering of Vector Brush Strokes”, SIGGRAPH 2024 ([Adobe Research](https://research.adobe.com/publication/ciallo-gpu-accelerated-rendering-of-vector-brush-strokes), [açık kaynak fırça çizimi eğitimi](https://github.com/ShenCiao/brush-rendering-tutorial)).
- Levien, R. ve Uguray, A. “GPU-friendly Stroke Expansion”, 2024 ([arXiv](https://arxiv.org/html/2405.00127v2)).

**Açık kaynak projeler ve mühendislik yazıları**

- Krita Instant Preview / Level of Detail ([belge](https://docs.krita.org/Instant_Preview), [LOD vuruşları](https://userbase.kde.org/Krita/Manual/BrushEngines/LODstrokes), [mipmap yenileme düzeltmesi](https://mail.kde.org/pipermail/kimageshop/2018-September/015432.html)).
- MyPaint döşemeli yüzey ([tasarım](https://odysseywestra.github.io/mypaint-website/en/docs/backend/canvas), [kaynak](https://sources.debian.org/src/libmypaint/1.6.0-4/mypaint-tiled-surface.h)).
- Penpot yeni çizim sistemi, Rust + Skia, döşeme önbelleği ([blog](https://penpot.app/blog/penpots-new-rendering-system/)).
- Figma döşeme tabanlı motor ([web’de profesyonel tasarım aracı](https://www.figma.com/blog/building-a-professional-design-tool-on-the-web/), [WebGPU](https://www.figma.com/blog/figma-rendering-powered-by-webgpu/)).
- Atlassian Confluence Whiteboards çizicisi ([Rendering like butter](https://www.atlassian.com/engineering/rendering-like-butter-a-confluence-whiteboards-story)).
- Rnote, açık kaynak vektör not uygulaması ([GitHub](https://github.com/flxzt/rnote)).
- Sonsuz tuval eğitimi, döşeme karmaşıklığı ([GitHub](https://github.com/xiaoiver/infinite-canvas-tutorial)).

**Platform belgeleri**

- Android: [Canvas.saveLayer maliyeti](https://developer.android.com/reference/android/graphics/Canvas), [donanım hızlandırma](https://developer.android.com/topic/performance/hardware-accel), [RenderEffect (API 31)](https://developer.android.com/reference/android/graphics/RenderEffect), [RenderNode ile bulanıklık](https://medium.com/androiddevelopers/rendernode-for-bigger-better-blurs-ced9f108c7e2), [AGSL (API 33)](https://developer.android.com/develop/ui/views/graphics/agsl/using-agsl), [RenderScript’ten geçiş](https://developer.android.com/guide/topics/renderscript/migrate), [RenderScript Intrinsics Replacement Toolkit](https://android.googlesource.com/platform/external/renderscript-intrinsics-replacement-toolkit), [Jetpack Ink](https://android-developers.googleblog.com/2024/10/introducing-ink-api-jetpack-library.html).
- iOS: [Improving Drawing Performance](https://developer.apple.com/library/content/documentation/2DDrawing/Conceptual/DrawingPrintingiOS/DrawingTips/DrawingTips.html), [Core Animation performansı](https://developer.apple.com/library/archive/documentation/Cocoa/Conceptual/CoreAnimation_guide/ImprovingAnimationPerformance/ImprovingAnimationPerformance.html), [vImage ile bulanıklık](https://developer.apple.com/documentation/accelerate/blurring-an-image), [MPSImageTent](https://developer.apple.com/documentation/metalperformanceshaders/mpsimagetent).

**Kod referansları:** Android `DrawingCanvas.kt`, `StrokeRenderer.kt`, `LayerCompositor.kt`, `V64LiveFx.kt`, `RasterStrokes.kt`, `TextRenderer.kt`, `ToneRenderer.kt`, `core/model/.../fx/FxCore.kt`, `platform/DeviceCaps.kt`; iOS `EditorCanvasView.swift`, `Core/Render/V64LiveFx.swift`, `Core/Content/Fx/FxCore.swift`.

### Ek kaynaklar (derin araştırma, not alma, 3B)

**Akademik**

- Ramer, U. (1972). An iterative procedure for the polygonal approximation of plane curves. *Computer Graphics and Image Processing* 1(3). [doi:10.1016/S0146-664X(72)80017-0](<https://doi.org/10.1016/S0146-664X(72)80017-0>)
- Douglas, D. ve Peucker, T. (1973). Algorithms for the reduction of the number of points required to represent a digitized line or its caricature. *The Canadian Cartographer* 10(2). [doi:10.3138/FM57-6770-U75U-7727](https://doi.org/10.3138/FM57-6770-U75U-7727)
- Visvalingam, M. ve Whyatt, J. D. (1993). Line generalisation by repeated elimination of points. *The Cartographic Journal* 30(1). [Hull deposu (PDF)](https://hull-repository.worktribe.com/OutputFile/459338) · [özet](https://en.wikipedia.org/wiki/Visvalingam%E2%80%93Whyatt_algorithm) · [MIT algoritma wiki karşılaştırması](https://algorithm-wiki.csail.mit.edu/wiki/Family:Line_Simplification)
- Schneider, P. J. (1990). An algorithm for automatically fitting digitized curves. *Graphics Gems*. [Kod: erich666/GraphicsGems](https://github.com/erich666/GraphicsGems)
- Stucki, Rompf, Bagwell, Ureche, Odersky (2015). RRB Vector: a practical general purpose immutable sequence. *ICFP 2015*. [doi:10.1145/2784731.2784739](https://doi.org/10.1145/2784731.2784739)
- Kilgard, M. ve Bolz, J. (2012). GPU-accelerated path rendering. *ACM TOG* 31(6), SIGGRAPH Asia. [doi:10.1145/2366145.2366191](https://doi.org/10.1145/2366145.2366191)
- Loop, C. ve Blinn, J. (2005). Resolution independent curve rendering using programmable graphics hardware. *SIGGRAPH 2005*. [doi:10.1145/1073204.1073303](https://doi.org/10.1145/1073204.1073303)
- Li, R., Hou, Q. ve Zhou, K. (2016). Efficient GPU path rendering using scanline rasterization. *ACM TOG* 35(6). [doi:10.1145/2980179.2982434](https://doi.org/10.1145/2980179.2982434)
- Rosenblum, M. ve Ousterhout, J. (1992). The design and implementation of a log-structured file system. *ACM TOCS* 10(1). [doi:10.1145/146941.146943](https://doi.org/10.1145/146941.146943)
- Seiler, L. ve ark. (2008). Larrabee: a many-core x86 architecture for visual computing. *SIGGRAPH 2008*. [doi:10.1145/1360612.1360617](https://doi.org/10.1145/1360612.1360617)
- McGuire, M. ve Bavoil, L. (2013). Weighted blended order-independent transparency. *JCGT* 2(2), 122–141. [jcgt.org](https://jcgt.org/published/0002/02/09/) · [LearnOpenGL anlatımı](https://learnopengl.com/Guest-Articles/2020/OIT/Weighted-Blended)
- Garland, M. ve Heckbert, P. (1997). Surface simplification using quadric error metrics. *SIGGRAPH 97*. [doi:10.1145/258734.258849](https://doi.org/10.1145/258734.258849)

**Açık kaynak**

- [mourner/simplify-js](https://github.com/mourner/simplify-js): RDP + mesafe ön filtresi, taşınması kolay küçük örnek
- [Kotlin/kotlinx.collections.immutable](https://github.com/Kotlin/kotlinx.collections.immutable): kalıcı listeler
- [rive-app/rive-runtime](https://github.com/rive-app/rive-runtime): Rive Renderer (MIT)
- [linebender/vello](https://github.com/linebender/vello): compute tabanlı 2B çizici, sparse strips deneyleri
- [Blend2D](https://blend2d.com/): JIT’li CPU 2B motoru
- [davemorrissey/subsampling-scale-image-view](https://github.com/davemorrissey/subsampling-scale-image-view): `BitmapRegionDecoder` ile karo karo büyük görsel
- [zeux/meshoptimizer](https://github.com/zeux/meshoptimizer): ağ sadeleştirme, köşe önbelleği, nicemleme
- [google/filament](https://github.com/google/filament): mobil gerçek zamanlı 3B motoru
- [Jetpack Ink (androidx.ink)](https://developer.android.com/jetpack/androidx/releases/ink): düşük gecikmeli mürekkep ve çizgi geometrisi

**Platform belgeleri**

- ADPF Thermal API: [developer.android.com/games/optimize/adpf/thermal](https://developer.android.com/games/optimize/adpf/thermal) · [Window.setSustainedPerformanceMode](<https://developer.android.com/reference/android/view/Window#setSustainedPerformanceMode(boolean)>) · iOS [ProcessInfo.thermalState](https://developer.apple.com/documentation/foundation/processinfo/thermalstate)
- [PrecomputedTextCompat](https://developer.android.com/reference/androidx/core/text/PrecomputedTextCompat) · [Prefetch Text Layout in RecyclerView](https://medium.com/androiddevelopers/prefetch-text-layout-in-recyclerview-4acf9103f438)
- [BitmapRegionDecoder](https://developer.android.com/reference/android/graphics/BitmapRegionDecoder) · [Bitmap.Config.HARDWARE](https://developer.android.com/reference/android/graphics/Bitmap.Config#HARDWARE) · WWDC18 [Image and Graphics Best Practices](https://developer.apple.com/videos/play/wwdc2018/219/)
- Chris Craik, [Large Database Queries on Android](https://medium.com/androiddevelopers/large-database-queries-on-android-cb043ae626e8) (CursorWindow ve satır boyutu)
- Arm, [Game set and batch](https://developer.arm.com/community/arm-community-blogs/b/mobile-graphics-and-gaming-blog/posts/game-set-and-batch) · [Arm GPU Best Practices Developer Guide](https://developer.arm.com/documentation/101897/latest) · Android, [Game performance: geometry instancing](https://android-developers.googleblog.com/2015/05/game-performance-geometry-instancing.html)
- Apple Metal Best Practices: [Triple Buffering](https://developer.apple.com/library/archive/documentation/3DDrawing/Conceptual/MTLBestPracticesGuide/TripleBuffering.html) · [Persistent Objects](https://developer.apple.com/library/archive/documentation/3DDrawing/Conceptual/MTLBestPracticesGuide/PersistentObjects.html) · [Buffer Bindings](https://developer.apple.com/library/archive/documentation/3DDrawing/Conceptual/MTLBestPracticesGuide/BufferBindings.html)
- Khronos: [KHR\_blend\_equation\_advanced](https://registry.khronos.org/OpenGL/extensions/KHR/KHR_blend_equation_advanced.txt) · [EXT\_shader\_framebuffer\_fetch](https://registry.khronos.org/OpenGL/extensions/EXT/EXT_shader_framebuffer_fetch.txt)
- Ölçüm: [Android GPU Inspector](https://developer.android.com/agi) · [Arm Performance Studio](https://developer.arm.com/Tools%20and%20Software/Arm%20Performance%20Studio)

**Ek kod referansları** (KarApplication/DrawGuidance-store, claude/v66-dil f03d961): `data/repository/CanvasRepository.kt` (saveDocument, observeCanvases), `data/local/.../CanvasDao.kt` (observeAll = SELECT \*), `state/LayerController.kt` (pages.map), `core/content/.../model3d/gl/GlRenderer3.kt` (çizgi başına drawArrays), `ui/screens/model3d/gl/Model3DGlView.kt` (GLES 2, WHEN\_DIRTY), `core/content/.../model3d/Renderer.kt` (yazılım yedeği), iOS `Features/Sketch3D/MetalRenderer3.swift` (build her karede, makeBuffer), `Core/Content/Model3D/Layers3.swift` (needsSoftware).
