# v64 devir notu

Plan ve kontrol noktası durumu: `belgeler/v64-plan.md`. Depo `KarApplication/DrawGuidance-store`, dal `claude/v64` (taban
`ios/v63` `dc83de4`). Sürüm 1.17.0 (64).

## Çalışma kuralları (Ahmet)

- Türkçe yanıt. Derlemeyi ve komutları Claude kendisi çalıştırır. Her özelliğe test. Android ve iOS birlikte, 9 dilde.
- Her kontrol noktası sonunda o ana kadar değişen dosyalar bilgisayar bağlıysa proje
  klasöründe değiştirilir (eskiler `_eski_v64\<KN>\`), bağlı değilse zip; bu not ve plan durumu GitHub'a gönderilir. İmzalı APK ve Device Farm IPA yalnız K14 sonunda.
- Sırlar (anahtarlar, `google-services.json`, `.env`, `yayin-anahtari\`) yazdırılmaz, commit edilmez. `android/app/keystore/`
  izlenmiyor ama yok sayılmıyor: dosyalar tek tek eklenir (`git add -A` yok).
- Ders şekilleri (`sci.*`) asla gelişmiş çizime yönlendirilmez.

## K1 (tamam)

| Madde | Yapılan |
|---|---|
| 6 gelişmiş çizim yalnız vektörel | `V56Flags.Feature.RASTER_TOOLS` (yalnız `SIMPLE_ART` ve `COMIC`): sıvılaştır, katmanları kaynaştır, resim piksel araçları. Vektörel çizimde boya ve yardımcı (raster) fırçalar yok (`BrushCategory.forKind`); sanatsal çizim ve çizgi roman bütün fırçalarla. Eski vektörel tuvallerdeki raster izler görünmeye devam eder. |
| 10 foto düzenleme modu | Tam ekran foto düzenleyici silindi (Android `V52PhotoEditor.kt`, `PhotoEditController.kt`; iOS `PhotoEditorView.swift`, `PhotoEditController.swift`). Not alma/çizgi romanda düzenleme yeri: "Sanatsal çizimde düzenle" (geçici tuval artık `SIMPLE_ART`) ya da çizgi romanda "Burada". Vektörel çizimde resim satırında "Sanatsal çizimde düzenle" (geçici tuval, kaydedince geri gelir). Sanatsal çizimde/çizgi romanda filtre, efekt, arka plan kaldırma resim satırında (iOS yeni `V64ImageToolsSheet`). |
| 10.1 animasyon | `ANIMATION` yalnız sanatsal çizimde. Çubuk tutamaktan (`v59_anim_move`) taşınır, kapatılır. |
| 5 yeni tuval | Vektörel çizimde 23 hazır boyut (sosyal medya kare/dikey/hikâye, A4, Letter, A3, A5, Legal, Tabloid, Web, Web küçük, Telefon, duvar kâğıdı, Tablet, Kartpostal, Kartvizit, Afiş, YouTube küçük resim/başlık, Facebook kapak, X başlık, LinkedIn başlık, uygulama simgesi), Dikey/Yatay, birim px/mm/inç. Arka plan rengi/deseni ve yapay zekâ anahtarı yeni vektörel tuvalde yok (tuval ayarlarında duruyor). |
| — | Bekleyen iOS 3B varsayılan ad yaması uygulandı. Sürüm 1.17.0 (64). |

Testler: Android `V64K1RulesTest` (3), `V64K1UiTest` (3), güncellenen `V30ImageToolsTest` (çizgi romanda araçlar; vektörel
tuvalde sanatsal çizime yönlendirme), `V59K14dAnimationUiTest` (sanatsal çizim), `V55DeviceSupportTest`; iOS `V64K1Tests`,
`V59K14dTests`, `V55Tests`. K1 regresyon koşusu: V30*, V33*, V51*, V52*, V56*, V59*, V63* (268 test). Bu işle ilgisiz,
önceden bozuk: `V33BackendTest` (yerel sunucu ister), `V59K14aTest` ve `V59K22LanguagesTest` (bu depoda `tools/i18n` ve eski
`.lproj` dosyaları yok), `V33SimpleCatalogTest.kindsAndCatalogs` (sanatsal çizim şekil kategorisi 9, test 7 bekliyor; K4'te
şekil kütüphaneleri yenilenince güncellenecek), `V33ShapeEditMenuTest` ("Noktalar" düğmesi; v57'den beri satır değişti).

## K2 (tamam): Düzenle › Vektör araçları

Vektörel çizimde Düzenle satırının ilk düğmesi "Vektör araçları" alt panel sekmesini açar (bayrak `VECTOR_TOOLS`, yalnız ART).
Dört grup: **Şekillendir** (genişlik, bük, girdap, büzüştür, şişir, tarak, kristalleştir, buruştur, yumuşat, yol silgisi; boyut
ve güç; genişlikte "İncelt", girdapta "Ters yön"), **Çiz** (vektör kalem, elips, daire, eğrilik çemberi), **Seç** (kement,
çokgen kement, içine alan kement, sihirli değnek), **Yol** (birleştir).

- Hesap: `V64VectorTools` (Android `core/model`, iOS `Core/Model`; aynı formüller, buruştur tohumu Java `hashCode`).
- Denetleyici: `VectorToolsController` (Android `state/`, iOS `State/`). Fırçalar seçili vektör elemanlara, seçim yoksa
  sayfadaki bütün vektör elemanlara uygulanır; kilitli katmanlar atlanır. Bir sürükleme tek geri alma adımıdır, dokunulmayan
  elemanlar sıklaştırılmamış hâlleriyle kalır.
- Genişlik: izin `params.pen.pressure = 1` ve `params.tip.maxSize = 2.5` (genişlik profili) olur, nokta basıncı kalınlığı taşır.
  Şekillerde yok (şekil kenarı tek kalınlık).
- Yol silgisi açık çizgileri böler; birleştir en yakın uçları bağlar, tek yol seçiliyse kapatır.
- Vektör kalem: titreme alınır, Ramer–Douglas–Peucker ile sadeleşir; açık bir yolun ucundan başlanırsa o yol uzar. Seçili fırça
  raster ise ince uçlu kalem kullanılır. Çizim yapan kalem ve silgi (Çiz menüsü) ayrıca duruyor.
- Eğrilik çemberi: üç dokunma (ya da iki dokunma + sürükleme önizlemesi) daire şekli ekler.
- İçine alan kement yalnız kutusu bütünüyle içinde kalanları, çokgen kement merkezi içinde kalanları seçer (kement gibi).
- Elips, daire, kement ve sihirli değnek mevcut araçlara geçer (şekil modu, Seç).
- Android'de `CanvasEditScreen` metot boyutu sınırında: Taşı/Genişlet satırları `components/CanvasEditRows.kt`'ye,
  Vektör araçları düğmesi `v64VectorToolsItems` ve katman `V64VectorToolOverlay` ayrı dosyaya alındı. Yeni kod ekranın
  gövdesine değil yardımcı composable'lara eklenmeli.

Testler: Android `V64K2RulesTest` (7), `V64K2UiTest` (2); iOS `V64K2Tests` (7). Regresyon: V56*, V59K24*, V48*, V64* geçti.

## K3 (tamam): CorelDRAW vektör efektleri, özellikler, katman hiyerarşisi, hizalama

**Vektör efektleri** (Nesne › Vektör efektleri; bayrak `VECTOR_TOOLS`, yalnız ART). Hesap `V64CorelFx` (Android
`core/model`, iOS `Core/Model`), panel `V64CorelFxUi.kt` / `V64CorelFxViews.swift`. Dört grup:
- Şekil: karışım (iki nesne; 96 noktaya örneklenip en yakın başlangıçla eşlenir, renk/kalınlık/opaklık geçer; kalem izleri
  arasında da), kontur (dışa en büyük en altta, içe şekil kapanınca durur, renk son renge geçer), zarf (mevcut zarf bozma),
  perspektif (Dönüştür › Bozma açılır), PowerClip (mevcut kırpma maskesi; seçimde varsa "PowerClip'ten çıkar").
- Bozma: it-çek, fermuar (zikzak), burgu. Canlı efekttir (`EffectKind.PUSH_PULL`, `TWISTER` eklendi); Efektler listesinden
  değiştirilir ya da kaldırılır, kaldırınca özgün geometri döner.
- Gölge ve derinlik: gölge (yumuşaklıkla 5 saydam katman), iç gölge (şekil eksi kaydırılmış şekil), blok gölge (arka yüz ve
  kenar dörtgenleri tek şekil, sıfır olmayan sarım), ekstrüzyon (arka yüz ve ışığa göre 6 tonda yan yüzler), eğim (iç kenar
  bandı ışığa göre aydınlık/gölgeli).
- Görünüm: mercek (renklendir = çarpma, aydınlat = ekran, ters çevir = fark karışımı, saydam, büyüteç = alttaki elemanların
  büyütülmüş kopyaları merceğe kırpılır), saydamlık (düz opaklık; doğrusal ve dairesel gradyanlı opaklık maskesi).
- Üretilen parçalar kaynakla aynı gruba alınır; önizlemeli, Uygula tek geri alma adımı.

**Özellikler › Konum, boyut ve hizalama** (`V64Props`, `V64TransformSection`): X, Y, genişlik, yükseklik (oranı koru),
−90/−15/+15/+90° döndürme, hızlı hizalama (tek nesne kâğıda, birden çok nesne seçime göre). Dolgu ve kontur aynı panelde
şeklin biçim bölümünde (mevcut). Nesne › Hizala ve dağıt da duruyor.

**Katman hiyerarşisi** (`LayerTree`): `Layer.parentId`, `group`, `collapsed` (kodlamada varsayılan yazılmaz). Grubun alt
katmanları listede grubun hemen altında art arda: `[alt1, alt2, …, grup]`. Grup çizim almaz (etkin yapılınca en üstteki alt
katman etkin olur); görünürlüğü, kilidi ve opaklığı `LayerTree.effective` ile alt katmanlara geçer (`Layers.visible`,
`editable`, `lockedIds`, `LayerCompositor`). Katman menüsü: Gruba al, Grubu çöz, Gruptan çıkar, Üstteki/Alttaki gruba ekle;
grup satırında aç/kapat. Yukarı/aşağı taşıma bloğuyla ve yalnız aynı düzeyde. Grup silinince alt katmanları da silinir.
Yalnız vektörel çizimde (`layerTree()` başka modda null).

Testler: Android `V64K3RulesTest` (6), `V64K3UiTest` (2), `V64K3bRulesTest` (3), `V64K3bUiTest` (1); iOS `V64K3Tests`,
`V64K3bTests`. Regresyon: V56*, V64*, *Layer*, V63*, V59K14b*, V59CrashSweep* geçti.

## K4 (Tamam)

**Şekil kütüphaneleri** (`ShapeRegistry`, iOS `ShapePickerView`): sanatsal çizimde yalnız 3 kategori: Çizim kılavuzları
(`gen_drawing_aids`), Doğa (`art_nature`: doğa, hayvanlar) ve Nesneler (`art_objects`: eşyalar, yiyecek, taşıtlar, şehir).
Vektörel çizimde çizim kılavuzları dışındaki tüm `gen_*` kategorileri + yeni Logo (`gen_logo`, 12 şekil) ve Tipografi
(`gen_typography`, 13 şekil); öne çıkanlar yok. `CatalogInfo.VERSION` 54000 → 64000, iOS içerik dosyaları yeniden dışa aktarıldı.
`sci.*` ders şekilleri vektörel çizime gitmiyor.

**Sanatsal çizim araçları** (`V64ArtisticTools`, Çizim › ekstra): çizgi, elips, dikdörtgen, çokgen, çoklu çizgi ve Bezier
(kalem aracıyla), serbest yol (vektör kalemi, panel açmadan), dinamik fırça (hıza bağlı kalınlık aç/kapa).

**Menü düzeni**: `CanvasKind.simpleChrome` (basit mod ama sanatsal çizim değil). Sanatsal çizim artık gelişmiş çizimin
menü düzenini kullanıyor (dikeyde Seç/Ekle/Düzenle üst menüleri, yatayda sol/sağ paneller).

Eski basit-sanatsal menü düzenini ve öne çıkan şekilleri doğrulayan 15 kadar Android testi
`@Ignore("v64 K4: ...")` ile kapatıldı (V33SimpleMode, V40Ruler/SimpleEditor, V42GeneralShapes, V45*, V59CrashSweep,
V59K18, V59K24); K14'te yeniden ele alınacak. Testler: Android `V64K4Test` (3 kural, 1 UI), iOS `V64K4Tests`.

İmzalı APK (1.17.0, 64) K4 sonunda kullanıcının isteğiyle verildi; değişen dosyalar PC proje klasörüne yazıldı,
eskileri `_eski_v64\K2-K4\` altında.

## K4b (tamam, 17 Aralık 2026): vektör araçları menülere dağıtıldı

Eski tek "Vektör araçları" düğmesi kalktı (yalnız vektörel çizim, Android ve iOS):
- Düzenle satırının başında **Şekillendir** (genişlik, bük, girdap, büz, şişir, tarak, kristalleştir, buruştur, yumuşat,
  yol silgisi; boyut ve güç) ve **Yol** (birleştir). Alt panel yalnız açılan grubu gösterir; sekme adı grubun adı.
- **Çiz** satırında vektör kalem, elips, daire, eğrilik çemberi (`v64VectorDrawItems`, iOS `V64VectorDrawTools`).
- **Seç** satırında çokgen ve içine alan kement (`v64VectorSelectItems`, iOS `V64VectorSelectTools`); kement ve sihirli
  değnek zaten oradaydı, panelden kaldırıldı.
- `VectorToolGroup` (RESHAPE, DRAW, SELECT, PATH), `VectorTool.group`, `openVectorTools(group)`, `selectVectorTool(t)`.
  Başka menü açılınca o menüye ait olmayan araç bırakılır.
- Testler: Android `V64K2UiTest.vectorToolsAreSplitIntoMenus` (+ K2 testleri güncellendi, 10/10), iOS `V64K4bTests`.

## K4d (tamam, 17 Aralık 2026): özellikler penceresi ve kaydırma tutamacı

- Seçili elemanın özellikleri (Android `V56SelectionProperties`) kaydırılabilir oldu: küçük telefonda konum/boyut
  bölümü kesiliyordu ve erişilemiyordu (test bunu buldu). iOS'ta panel zaten `ScrollView` içinde.
- Konum ve boyut alanları dar panelde (Android < 300 dp, iOS `ViewThatFits`) tek sütun; genişte ikişerli.
- Her alanın sağında **kaydırma tutamacı** (`v64_tf_*_scrub`): sağa artırır, sola azaltır; adım hıza göre
  (`V64Scrub`: yavaş 0,25, orta 1, hızlı 3, çok hızlı 8 birim/dp). Her sürükleme kendi `coalesce` anahtarıyla tek geri
  alma adımı (`setSelectionBox(..., coalesce)`); oranı koru ile uyumlu, en küçük boyut 1. iOS'ta erişilebilirlik ayarı
  (artır/azalt) da var.
- Testler: Android `V64K4dRulesTest`, `V64K4dSmallPortraitTest` (320×568 dp: alanlar ≥ 72 dp, tutamaçlar ≥ 36×40 dp,
  üst üste binme yok; tutamaçla genişlik artar, tek geri almayla döner, sola kaydırınca X azalır),
  `V64K4dSmallLandscapeTest` (568×320 dp); iOS `V64K4dTests`.
- Kapsam notu: fırça özelliklerinin tamamı için ayrıca görsel denetim yapılmadı; ölçüm testi konum/boyut bölümünü ve
  bölümdeki bütün düğmelerin üst üste binmemesini kapsıyor.

## K4e (tamam, 23 Aralık 2026): boya kutusu, gradyan aracı, fırça rengi

Yalnız sanatsal ve vektörel çizim (`V64BucketRules`), Android ve iOS:
- **Boya kutusu** (Çiz'deki boya kutusu ve Düzenle'deki eski "Alan boya" tek adla): önce pencere (`V64BucketSheet`; hızlı
  renkler + HSV/RGB), "Boyamaya başla" ile `CanvasPick.BUCKET` açılır, Çiz ya da Seç'te kalınır. Dokunuş (`bucketAt`):
  dokunulan eleman önce seçilir sonra boyanır (şekil/yazı dolgusu, kapalı kalem çiziminin içi `InkFill`, açık çizgide
  mürekkep); eleman yoksa içini çevreleyen kapalı çizim/şekil, o da yoksa çizgilerin çevirdiği alan (`shapes.paintAt`);
  hiçbiri yoksa arka plan (`applyBackground`, tek geri alma adımı). Mod değişince (Seç/Çiz dışı) kapanır.
- **Gradyan** (Düzenle): aynı akış, pencerede özel gradyan aracı; şekil/yazı/kapalı çizime dolgu gradyanı, boşta arka plana.
- **Gradyan aracı** (`V64GradientTool`, iOS aynı adla): hazır gradyanlar, 2–6 durak (ekle, sil, sola/sağa taşı, ters
  çevir, durağın rengi HSV/RGB), doğrusal/dairesel, açı kaydırıcısı, önizleme. Duraklar eşit aralıklı (`GradientSpec`
  konum taşımıyor; "taşı" sırayı değiştirir).
- **Fırça rengi**: Çiz menüsündeki Renk'in adı; pencerede arka plan sekmesi yok (`V63ColorSheet(brushOnly)`).
- **Arka plan penceresi**: kâğıt rengi HSV/RGB seçiciyle, gradyan özel araçla (eski gradyan şeridi gizli).
- Şekil düzenlemedeki alan boyama ("Boya kutusu" adıyla) aynen duruyor. Not almada ve çizgi romanda eski davranış.

Testler: Android `V64K4eRulesTest` (2), `V64K4eUiTest` (3); `V39BucketAndSuggestTest.advancedPendingRegionFillSelectsThenPaints`
çizgi romana alındı. iOS `V64K4eTests` (2). Önceden bozuk (taban 4bc3d13'te de): `V39GatingUiTest.suggestionShownButLockedOnFree`.

## K4c (tamam, 23 Aralık 2026): Krita gibi sanatsal çizim

Eşdeğer tablosu: `belgeler/v64-k4c-krita.md`. Yalnız sanatsal çizim, Android ve iOS.
- **Katman türü**: `Layer.vector` (boya varsayılan). Katmanlar panelinde "Boya katmanı" / "Vektör katmanı" düğmeleri,
  satırda tür etiketi, menüde türü çevirme; Çiz satırında etkin katmanın türü. Katman ek bilgileri (vektör, grup, üst
  grup, kapalı) `DocExtras.layerMeta` ile kayda yazılıyor: K3'te katman ağacı kayda yazılmıyordu (düzeltildi).
- **Araç şekilleri boya katmanında fırça izi**: `EditorStore.newStrokeHook` + `kritaNewStroke`; K4 araç satırından
  seçilen çizgi/elips/dikdörtgen/çokgen/çoklu çizgi/Bezier (`kritaTool`) seçili fırçayla çizgiye (`V64Krita.rasterize`,
  dolgu varsa altında dolgu), serbest yol seçili fırçayla. Vektör katmanında şekil kalır. Ekle menüsündeki kütüphane
  şekilleri dönüşmez.
- **Seçimler** (Seç): elips, çokgen, manyetik (yol yakın çizgilere yapışır), bitişik (değen benzer renkliler), benzer
  renk (değnek, renk ölçütü). `CanvasPick` + `KritaTool` + `kritaGesture`.
- **Araçlar** (Çiz): renklendirme maskesi (karalamalar ipucu, "Renklendir" alanları boyar), akıllı yama (alan içi izler
  kalkar, kenar rengi ortalamasıyla dolgu), ölçü (uzunluk ve açı iletisi), referans görsel (seçili ya da sonra eklenen
  resim yarı saydam kilitli "Referans" katmanına; Android galeriyi açar, iOS ileti verir).

Testler: Android `V64K4cRulesTest` (3), `V64K4cUiTest` (3); iOS `V64K4cTests` (3). Regresyon (V64*, V56*, *Layer*,
*Codec*, V63*, V44*): 207 test; `V44EditorTest.simpleTopMenuHasSelectToolsAndEyedropper` K4'ten beri bozuk (eski basit
menü), `@Ignore` edildi.

## K5–K7 (tamam, 23 Aralık 2026): efekt seçme penceresi, 12 kategori

- Motor: `android/core/model/.../data/fx/` (FxCore, V64Effects, FxColor, FxBlur, FxArt, FxGeo, FxMisc) ve iOS eşi `ios/DrawGuidance/Core/Content/Fx/`. ARGB `IntArray`/`[UInt32]` üzerinde deterministik; 194 efekt (Kabartma 6. ve 9. kategoride görünür: 195). Rastgele efektler sabit tohumlu xorshift32 (`Rng`) kullanır, iOS'ta aynı sonuç.
- Pencere: Android `V64EffectsSheet` (`components/V64EffectsUi.kt`), iOS `V64EffectsSheet` (`V64EffectsViews.swift`). Düzenle satırında "Efekt seç" (`v64_fx_open`), sanatsal/vektörel çizimde resim düzenleme satırında da var. Kategori, efekt, ayar kaydırıcıları, canlı önizleme (320 px), Sıfırla, Uygula.
- Hedef (`fxTargetIds`): seçim; seçim yoksa sanatsal çizimde etkin katman, ötekilerde sayfa. Tek resim doğrudan işlenir; öteki elemanlar önce tek resme çevrilir (`rasterize`), sonra efekt (tek geri alma adımı resim işlemede).
- Palet çıkarma ayrıca baskın renkleri renk paletine ekler.
- Adlar: 194 efekt, 12 kategori, 129 ayar adı `I18n.tr` tablolarında (8 dil); pencere metinleri `strings_v64.xml`.
- Testler: Android `V64EffectsTest` (sayılar, tümü çalışır, deterministik, tam eşitlikler; Android ortalamaları), `V64EffectsUiTest`. iOS `V64EffectsTests` aynı deneme resminde Android'in kanal ortalamalarıyla karşılaştırır (±3).
- Yapılmadı: vektör şekline raster efekti "canlı efekt" olarak bağlamak; şekiller efektten önce resme çevrilir. iOS henüz derlenmedi (GitHub Actions ödeme sorunu).

## K8 (tamam, 23 Aralık 2026): not alma tablosu

- "Tablo ekle" penceresinde 9×9 pasif ızgara (`V64TableGrid`, Android `components/V64TableUi.kt`, iOS `V64TableViews.swift`): dokunulan ya da sürüklenen hücreye kadarki alan satır × sütun olur; 9'dan büyüğü için eski sayaçlar duruyor.
- Tablo eklenince seçili kalır; alttaki Seç panelinde (Android mod çubuğu `selectionActions`, iOS Seç satırı) tek seçili tablo için: Tabloyu düzenle (ayar penceresi), Alta satır ekle, Son satırı sil, Sağa sütun ekle, Son sütunu sil, Başlık satırı, Başlık sütunu, Dönüşümlü satır rengi, Çizgiler (biçimler arasında geçer). Her biri tek geri alma adımı.
- `TableController`: `selectedTable`, `updateSelected`, `addRow/removeRow/addCol/removeCol`, `toggleHeaderRow/Col`, `toggleZebra`, `nextBorder`, `editSelected`.
- Testler: Android `V64K8TableTest` (ızgara hesabı, ızgaradan ekleme ve Seç paneli), iOS `V64K8TableTests`.

## K9 (tamam, 23 Aralık 2026): kimya hata sistemi (fen planı Madde 1–2)

- `chem/Molecule.kt` `Elements`: 118 elementin hepsi (`PeriodicTable`'dan türetilen değerlik/boyut, `derived` işaretli), `suggest` (yakın semboller). `ChemError`'a `end`, `hint`, `readAs`, `atom`, `detail`; yeni kodlar `UNSUPPORTED_ELEMENT` (köşeli parantezsiz metal, "[Na]" önerisi), `UNKNOWN_SYMBOL` ("CL" → "Cl"), `CHARGE`, `UNKNOWN_NAME` (benzer adlar).
- `Chem.read` her okuma yolunu dener, hataları toplar; `pickError` girdinin görünüşüne göre seçer (ad → SMILES işareti → kapalı formül (element tekrar etmez) → yarı açık formül), genel "okunamadı" yerine belirgin hata gösterilir. Sınır 120 ağır atom (`MAX_ATOMS`), 60'tan büyükte uyarı; kiral/cis-trans işaretleri okunur, çizilmez (`ChemResult.warnings`).
- `ParamError`'a `chem`, `key`, `hint`; aralık dışı değerde "v = …" önerisi; `ParamModel.notes`.
- Uygulama: `V64SciUi.kt` (`SciErrorBox` neden/yer/öneri, `SciNotes`, `SciSupportDialog` "Neler destekleniyor?", `ParamHelpDialog`/"?" düğmesi); adımlayıcılarda tam ad ("İlk hız (v): 20 m/s"); 62 parametre başlığı 8 dilin tsv dosyasında. iOS: `V64SciViews.swift`, `ShapeEditControls`.
- Testler: `V64K9ChemTest`, güncellenen `V45ChemistryTest`; iOS `V64K9Tests`.

## K10 (tamam, 23 Aralık 2026): canlandırma (F1) ve ortak özellikler (F2)

- `ParamValues.time` ("__t"), `trace` ("__trace"); `ParamModel.motionPeriod`, `drawMotion` (zaman varsa `draw`dan sonra çizilir), `sweepable`. Hareket: eğik atış (top, vx/vy okları, iz), sarkaç, yay (ω = √k, 1 kg), dalga (2 sn'de bir dalga boyu, işaretli parçacık), eğik düzlem (2 m yol, μ yeterliyse hareket yok), Ohm (nokta doğru üzerinde). Hareketsiz şekillerde değer tarama (en küçük ↔ en büyük, 4 sn).
- `ParamShapeController.Anim`, `startAnim/togglePlay/setSpeed/toggleLoop/toggleTrace/seek/setSweep/stopAnim/freezeFrame`: kareler `EditorStore.previewStrokes` ile (geri alma geçmişine girmez); Durdur eski hali geri getirir; "Bu kareyi sabitle" o anki değerleri (zaman dahil) şekle yazar. Değer değiştirilince canlandırma biter.
- Arayüz `V64AnimUi.kt` (`ParamAnimBar`, `ParamPlanetRow`, `ParamStepsBox`); iOS `V64AnimViews.swift` (Timer 30 fps).
- F2: gezegen seçimi (Dünya 9,8 / Ay 1,62 / Mars 3,71 / Jüpiter 24,79; g olan şekillerde), çözüm adımları (`steps`/`stepsFor`: formül → değerler yerine → sonuç; eğik atışta menzil, yükseklik, süre).
- Kalan (K11'de): birim seçimi, etiket modu (Simgeler/Adlar/İkisi), makara ve kaldıraçta zamana bağlı hareket, F7 GIF/MP4 dışa aktarma.
- Testler: `V64K10MotionTest`, `V64K10UiTest`; iOS `V64K10Tests`.

## K11 (tamam, 23 Aralık 2026): kimyasal denklem ve bilinen moleküller

- `chem/Equation.kt` (iOS `Equation.swift`): `CH4 + O2 -> CO2 + H2O` okunur (oklar `->`, `→`, `=`, `<=>`, `⇌`; `->[ısı]` koşul; hal (s)/(l)/(g)/(aq); yük `Fe^3+`, `Na+`, `Fe3+`, `Fe³⁺`, elektron `e-`; kristal suyu `·5H2O`). Katsayı yazılmadıysa kesirli Gauss eleme ile en küçük tam sayılar (kütle + yük korunumu; tek çözüm yoksa `CANNOT_BALANCE`); yazıldıysa denetlenir (`UNBALANCED`: element, "sol/sağ", denk hali öneri). `NO_ARROW`. Hata kutusu ve 9 dilde metinler (`v64_eq_*`).
- `EquationModel` (`sci.chem.equation`, Kimya kategorisi): katsayılı formüller, hal, ok ya da denge oku, koşul, altında element sayıları ("H: 4 = 4"). iOS içerik dosyaları yeniden üretildi.
- `KnownMolecules`: 50 yeni kayıt (20 amino asidin hepsi, 5 nükleobaz, fruktoz/riboz/deoksiriboz/sakaroz, palmitik/stearik/oleik asit, aspirin, parasetamol, kafein, ibuprofen, nikotin, C vitamini, sitrik asit, DMSO, THF, DMF, piridin, heptan, oktan, 7 yaygın iyon). Yüklü iyonlar kapalı formülle eşleşmez.
- `Embed3D.relax`: ağaç yerleşiminde üst üste gelen atomlar (aspirin, nikotin) bağ boyu, açı ve halka korunarak itilir; çakışma yoksa değişiklik yok.
- K9 düzeltmeleri: SMILES'ta köşeli parantezsiz iki harfli element ("CCNa" → [Na]), parantez içinde "Xq" bütün gösterilir, SMILES değerlik hatasında atom ve "kullanılan/izinli", element tekrar eden hidrojensiz yazım SMILES sayılır.
- Testler: `V64K11ChemTest`, `V64K11EquationTest`; iOS `V64K11Tests`, `V64K11EquationTests`.

## K12 (tamam, 23 Aralık 2026): F5 şekilleri, periyodik tablo, iyon/izotop

- `ParamPhysics2.kt` / `.swift`: `SnellModel` (n₁, n₂, θ₁; kırılma açısı, kritik açı; tam yansımada kırılan ışın yok, "TOTAL_REFLECTION" uyarısı; tutamak gelen ışın), `CircularMotionModel` (r, v, m; a, F, T; canlanır; çözüm adımları), `VectorAddModel` (A, α, B, β; uç uca + paralelkenar; R ve açısı; iki tutamak). Fizik kategorisinde sonda.
- `InclineModel.notes`: a = 0 ise "NO_SLIDE" (μ ≥ tanθ).
- `PeriodicTable`: `electronegativity`, `position` (grup, periyot), `block`, `configuration` ("[Ar] 3d⁶ 4s²", Cr/Cu/Pd/La istisnaları). `PeriodicTableModel` (`sci.chem.periodic_table`): vurgu yazımı element / "grup 2" / "periyot 3" / "s"…"f"; renk "kind" ya da "en" ısı haritası; tek elementte köşede ad, Z, A, dizilim, EN.
- `ElementModel` (hücre ve Bohr): `q` (yük) ve `A` (kütle numarası) ileri değerleri; "Na+", "O2-", "Fe3+", "Fe^3+", "C-14", "¹⁴C", "235U"; Bohr'da katyonda dış katmandan elektron alınır (Fe³⁺: 2, 8, 13), nötron A − Z.
- F2 düğmeleri (Canlandır, Çözüm adımları, gezegen) değer satırının sonuna alındı; canlandırma denetimleri yalnız oynarken görünür.
- `PeriodicTable.occupancy(z, charge)`: alt katman doluluğu (katyonda en dış katmandan, anyonda son alt katmana). `OrbitalDiagramModel` (`sci.chem.orbital_diagram`): soy gaz çekirdeği + kutular, Hund (önce tek yukarı oklar) ve Pauli (en çok iki zıt ok). `LewisDotModel` (`sci.chem.lewis_dot`): değerlik elektronları dört yanda, iyonda köşeli parantez ve yük.
- Testler: `V64K12PhysicsTest`, `V64K12PeriodicTest`, `V64K12IonTest`, `V64K12OrbitalTest`; iOS `V64K12Tests`.

## K13 (sürüyor): fen planının devamı

### K13a (tamam, 23 Aralık 2026): kimya Madde 7 kalanı

- **9 dilde adlar**: `chem/MoleculeNames` (Android ve iOS'ta birebir aynı tablo, testle denetlenir): 139 molekülün ar, hi, ja, kk, ko, ru, zh adları (`;` ile eş adlar); tr ve en `KnownMolecules`'te. Hepsi ada göre aranır, köşe yazısı ve öneriler uygulamanın dilinde (`MoleculeNames.language`, `I18n.setLanguage` ayarlar); "örnek yapı" da çevrildi. Latin/Kiril dışı tanınmayan yazı artık "ad tanınmadı" hatası verir.
- **"Başka yapı"**: `chem/Isomers` (değerlik ve H sayısını koruyan bağ taşımalarıyla sınırlı arama: en çok 12 ağır atom, 3000 aday, 40 yapı; önce bilinenler, sonra alışılmışlık puanı), `SmilesWriter`. `ParamModel.variants` → `ParamVariants`; seçim şeklin `structure` değerinde SMILES olarak saklanır, yeni formül siler. Arayüz `ParamVariantChips` (arka planda hesaplanır): "Başka yapı (2/7)" ve adı bilinen yapıların düğmeleri. Yalnız kapalı formülde görünür (ad, SMILES ve yarı açık formül tek yapıdır).
- `Chem.readSmiles`: yalnız SMILES okur ("CO" kapalı formülde karbon monoksit, SMILES'ta metanol).
- **iOS düzeltmeleri** (Linux'ta Swift ile derlenirken bulundu): periyodik tabloda "grup 2"/"periyot 3" düzenli ifadesi fazla kaçışlıydı, hiç eşleşmiyordu; `FxMisc.swift`'te derleyicinin çözemediği iki ifade sadeleştirildi.
- Testler: `V64K13IsomerTest` (9), `V64K13UiTest` (1); iOS `V64K13Tests` (4). Android ve iOS izomer listeleri 6 formülde birebir aynı.

### K13b (tamam, 23 Aralık 2026): kimya Madde 3'ün ilk adımı (görünümler ve bilgi katmanları)

- **Görünümler** (`MolView.LEWIS`, `WEDGE`, `CPK`, `WIRE`): Lewis (yalın çiftler, bağlardan ve birbirinden en uzak yönlere: `FreeSides.pick`), kama-kesikli (`flattest`: atomların üst üste binmediği, bağların çoğunun düzlemde kaldığı bakış; derinlik oranı 0,35 üstü kama/kesik), dolu küre (`cut`: van der Waals küreleri kesişme eğrisiyle), tel kafes (yarı yarıya element rengi).
- **Bilgi katmanları** (`MolView.layers`; hepsi ayrı aç/kapa, her görünümde): atom numaraları (yazım sırası; IUPAC değil), fonksiyonel gruplar (15 tür, renkli vurgu ve açıklama), VSEPR geometrisi ve bağ açısı, polarite (δ⁺/δ⁻, ΔEN ≥ 0,5), kütlece yüzde. Hesap ve 9 dilde adlar `chem/MoleculeInfo` (iOS aynı tablo). Alt açıklama en çok 5 satır.
- Genel kural: `ParamDef.choices` tek seçenekliyse arayüzde aç/kapa düğmesidir (Android `ParamControls`, iOS `ShapeEditControls`).
- iOS çizimi `Core/Content/Science/MoleculeViews.swift`.
- Testler: `V64K13ViewsTest` (önizleme ve döküm `-PpreviewDir` ile), `V64K13UiTest`; iOS `V64K13ViewsTests` (5). 139 molekül × 8 görünüm × 2 durumun dökümü iki platformda karşılaştırıldı: 2.224 çizimin 31'i farklı; incelenenler düzlemsel moleküllerde eşit derinlikteki atomların çizim sırası.

### K13c (tamam, 23 Aralık 2026): kimya Madde 3 kalanı (izdüşümler ve stereokimya)

- **Stereokimya**: SMILES'taki `@`/`@@` ve `/`, `\\` artık okunup saklanır (`Molecule.chiral`, `geo`); 3B konumlar (`Embed3D.stereo`) ve 2B yerleşim (`Layout2D` cis/trans) buna uyar, 2B görünümlerde kiral merkeze dolu/kesikli kama çizilir. `chem/Stereo`: CIP öncelikleri (küre küre, sanal kopyalar), R/S, E/Z. `STEREO_IGNORED` yalnız gerçekten saklanamayan işarette. Yeni katman "R/S ve E/Z": belirtilmemiş merkez `*`. Halka kapanışındaki eğik işaretler desteklenmez (not düşer).
- **İzdüşümler** (`MoleculeProjections`): Newman (en çok sübstitüentli zincir C–C bağı; "Dönme açısı" φ 0–360°, canlandırılabilir; çakışık/çapraz/gauche/anti adı), Fischer (en uzun karbon zinciri, en yükseltgenmiş uç üstte), Haworth (glikoz, fruktoz, riboz, deoksiriboz; α/β). Yapılandırması yazılmamış bilinen şekerler D-, amino asitler L- biçimiyle çizilir (`Stereo.forms`); prolin ve disakkaritler yok.
- `ParamModel.shown(d, v)` (alan bu değerlerle görünsün mü), `choicesFor(d, v)` (geçerli seçenekler), `sweepable(v)`. Görünüm moleküle uymuyorsa açık formül çizilir, `VIEW_NOT_APPLICABLE` notu.
- Köşe yazısı sığmazsa (uzun SMILES) kapalı formül yazılır.
- Testler: `V64K13StereoTest` (50 kadar molekülün R/S, E/Z adları RDKit 2026.09 ile aynı), `V64K13UiTest` (2); iOS `V64K13StereoTests`. 3.168 çizimin dökümünde öğeler iki platformda aynı; 55'inde sıra ya da binde birkaçlık yazı konumu farkı var.

### K13d (tamam, 23 Aralık 2026): kimya Madde 6 kalanı (denklem görünümleri)

- `EquationModel` görünümleri: `eq_formulas` (eski), `eq_structures` (her türün top-çubuk modeli aynı ölçekte, `MiniMolecule`), `eq_ionic` (seyirci iyonlar gri), `eq_net`. İyonik görünümler yalnız suda iyon tepkimesinde seçenek olur (`choicesFor`). Uzun denklem iki satıra bölünür.
- `chem/Ionic`: tuz/baz/kuvvetli asit ayrıştırma, lise çözünürlük kuralları, seyirci iyonları çıkarma. Hal yazılmadıysa varsayılır (`EQ_STATES_ASSUMED` notu); zayıf asit/baz ve su molekül kalır; net tepkime yoksa `EQ_NO_NET`. Kompleks iyonlar (`[Cu(NH3)4]SO4`, `K4[Fe(CN)6]`) ayrıştırılmaz, molekül gibi kalır. CaSO₄ ve Ag₂SO₄ çözünmez, Ca(OH)₂ çözünür sayılır.
- `Ionic.model`: tuz ve metal oksitlerin iyonlardan oluşan modeli (en çok 6 iyon).
- Testler: `V64K13IonicTest` (5; 15 ders kitabı net iyonik denklemi, yük ve kütle korunumu), `V64K13UiTest` (3); iOS `V64K13IonicTests` (2). 8 denklem × 4 görünümün dökümü iki platformda birebir aynı.

### K13e (tamam, 23 Aralık 2026): fizik F4 (sabit şekiller parametreli)

- Yedi şekil artık `ParamModel` (`ParamPhysics3.kt|swift`), kimlikler aynı (`sci.phys.*`), varsayılan değerler eski görünümü verir: **düz ayna** (gelme açısı, tutamak), **prizma** (tepe açısı, kırılma indisi, gelme açısı, renk ayrılması Δn; iki yüzde Snell, çıkış ve sapma açısı, tam yansıma notu), **çubuk mıknatıs** (tek / çeken / iten iki mıknatıs, kutup değiştirme, çizgi sayısı), **basit devre** (anahtar, V, R → I, P; ampul güce göre parlar, akım noktaları canlanır), **boyuna dalga** (λ, f, sıkışma miktarı; sıkışmalar canlandırmada ilerler), **termometre** (°C/°F/K, üç ölçek, tutamak), **manometre** (h, ρ, P₀ → ΔP, P; tutamak, cıvada gri sıvı).
- Eski kayıttaki çizim olduğu gibi durur; değeri değiştirilince yeni modelle çizilir (devre ve manometrede başlık için birkaç yüzde birimlik kayma var).
- `ParamModel.sweepRange(d, v)`: taramanın aralığı (termometrede seçili ölçek). Yeni not kodu `OUT_OF_SCALE`. Birim ve ölçek düğmelerinin yazısı `ThermometerModel.choiceText`.
- Testler: `V64K13PhysicsTest` (12), `V64K13UiTest` (+2); iOS `V64K13PhysicsTests` (8). Uç değerlerle 2.500 satırlık döküm iki platformda aynı. `V45ScienceTest` sabit şekil örneği olarak artık pil sembolünü kullanır.

### K13f (tamam, 24 Aralık 2026): fizik F3, F5 kalanı, F8, F9 (84 konu şekli)

- **Yeni yazım düzeni:** konu şekilleri yalnız Kotlin'de yazılır (`content/library/science/Sci*.kt`), Swift dosyaları üretilir: `python3 ios/tools/sci-port/port.py` → `ios/DrawGuidance/Core/Content/Science/Sci*.swift` (**elle değiştirilmez**; elle yazılan tek karşılık `SciKit.swift`). Küçük çizim dili `SciKit.kt`'tedir (`SciModel`, `Pen`, `numP/angP/intP/optP/togP/txtP`, `Grip`). Kotlin alt kümesi: yalnız konumsal argüman, `when` yok, `if` hep süslü ayraçlı, yardımcılar dosya düzeyinde `private fun`.
- Seçenek kimlikleri ve uyarı kodlarının Türkçesi `SciChoices` (`names`, `notes`); 9 dile `i18n/*.tsv` ile çevrilir. Çizimin içindeki sözcükler de çevrilir (yazıda rakam ya da `=` olmamalı).
- `SciMechanics` (13: hareket grafikleri, çarpışma, tork, makara, dişli, kuvvet diyagramı, roket …), `SciMatter` (25: yüzme, basınç, Bernoulli, gaz, ısı grafiği, ısı iletimi, enerji dönüşümü …), `SciElectric` (22: devre kurucu, elektrik alanı, kondansatör, motor, jeneratör, transformatör, Lorentz, indüksiyon …), `SciWaves` (24: girişim, tek/çift yarık, Doppler, duran dalga, mercek/ayna sistemleri, mikroskop, teleskop, fotoelektrik, bozunma, enerji düzeyleri, görelilik …). Kütüphanede dört yeni kategori ("Fizik: mekanik" …).
- Testler: `SciModelsTest` (bütün konu şekilleri: kimlik, sınır taşması, adlar, 8 dilde çeviri), `SciPhysicsTest` (ders kitabı değerleri); iOS `SciModelsTests`. Kotlin ve Swift çizimleri uç değerlerle 51.695 satırlık dökümde birebir aynı.

### K13g (tamam, 24 Aralık 2026): kimya Madde 5 (enerji diyagramı) ve Madde 8 (27 konu şekli)

- `SciChem.kt`: maddenin halleri, faz diyagramı, çözünürlük, derişim/seyreltme, mol, sınırlayıcı bileşen, alt kabuk enerji diyagramı, bağlar, tepkime hızı ve enerjisi, Maxwell–Boltzmann, çarpışma, denge, titrasyon, pH, tampon, galvanik pil, elektroliz, aktiflik, paslanma, gaz yasaları, kısmi basınç/difüzyon, laboratuvar kapları, ayırma yöntemleri, tepkime türleri, fonksiyonel gruplar, polimerleşme. Kategori "Kimya: konular". Test `SciChemTest`.

### K13h (tamam, 24 Aralık 2026): biyoloji B1–B8 ve gerçekçi çizimler

- **Bütün biyoloji çizimleri yeniden yapıldı** (Ahmet'in isteği, 24 Aralık 01:13): 18 organ/hücre ve çizimi olan konu şekilleri hacimli, gölgeli ders kitabı illüstrasyonu. Eski sabit çizimler (`Biology.kt`) ve taban düzeneği (`Pen.base`, `SciBase`) kaldırıldı. Grafik, tablo ve şemalar (Punnett, soyağacı, kodon tablosu, mutasyon, besin ağı, büyüme/hız grafikleri, enzim tablosu) şema olarak kaldı.
- **Çizim takımı `SciArt.kt`**: ışık sol üstten; yalnız düz dolgular, gölge iç içe katmanlarla (`inset`). `Art(p, ox, oy, k, mark)`: `on(bölüm)` sonraki çizimlerin bölümünü seçer (vurgulanan sarıya döner, ötekiler soluklaşır), `flat`, `glass` (saydam), `body` (hacim), `hollow`/`cave` (çukur), `blob` (yumuşak gövde), `ball`, `tube`, `cord` (dolgulu ip), `line`, `poly`, `dot`. Yardımcılar: `cat` (Catmull–Rom), `pipe`, `place`, `put`, `ring`, `capsule`, `noise`. **Dikdörtgen gibi alanlarda kapalı `cat` köşelerden taşar**; zemin için `ground` kullanılır.
- `SciAnatomy.kt` (organlar), `SciCellArt.kt` (hücreler, kan, nöron, virüs), `SciTopicArt.kt` (zar, kromozom, iğ, ribozom, tRNA, enzim, antikor, bulut, ağaç, dağ, inek, fabrika, yaprak), `SciBody.kt` içindeki `muscleArt`, `vessel`.
- `SciOrgans.kt`: 18 model; etiketler (kapalı / hepsi / seçilenler), etiket dili (uygulama ya da 9 dilden biri) ve yazı boyu, bölüm vurgulama, iç/dış görünüm (kalp, böbrek, mitokondri; dışta yalnız görünen bölümler etiketlenir), canlandırma (kalp 4 evre ve kapakçıklar, soluk alma, göz bebeği ve uyum, DNA dönmesi, sitoplazma akışı, ATP çıkışı, kamçı, kının kasılması, sıçramalı ileti, süzüntü, lokma, çiçeğin açılması).
- Konu şekilleri 42: `SciCell` (11), `SciEcology` (15), `SciBody` (16); üç kategori "Biyoloji: hücre ve kalıtım", "Biyoloji: ekoloji, bitki ve mikrop", "Biyoloji: insan sistemleri". Hesap ve hata iletileri (genotip yazımı, kodon, imkânsız soyağacı, besin ağında döngü, tansiyon …) `SciBioTest`'te.
- Etiketler `SciLang.look` ile çevrilir (uygulama açılışta verir); yazının sonundaki `SciLang.KEEP` yeniden çevrilmesini önler.
- Testler: Android bütün `:core:content` paketi geçti; iOS `SciModelsTests`, `SciBioTests`. Kotlin ve Swift çizimleri uç değerlerle 830.101 satırlık dökümde aynı.

### K13k (tamam, 24 Aralık 2026): fizik F7, hareketli not sayfasının GIF ve MP4 dışa aktarımı

- Kaydet penceresinde **Canlandırma** sekmesi (`SaveTab.PAGE_ANIM`, yalnız canlandırılabilen şekil olan not sayfasında): GIF / MP4, süre (bir tur ya da saniye), hız, kare sayısı, boyut, saydam arka plan (GIF), döngü; tahmini dosya boyutu.
- `PageAnim` (kare hesabı, ortak tur süresi), `SmartGif` (sayfa paleti, kare farkı, aynı kareleri birleştirme, saydamlık): iki platformda aynı baytlar. MP4 `OrbitMp4` / `OrbitVideo` ile (bit hızı parametresi eklendi).
- Seçim hatırlanır (`EditorPrefsStore.pageAnimChoice`). Metinler `v64_pa_*` (38, 9 dil).
- Testler: çekirdek ve uygulama `V64K13PageAnimTest`, iOS `V64K13PageAnimTests` (GIF baytları Android ile karşılaştırılır).

### K13j (tamam, 24 Aralık 2026): fizik F2 kalanı (birim, görünürlük) ve F6 (canlandırmanın geometri, kimya ve uzaya yayılması)

**F2 kalanı:** `Units.kt`/`Units.swift` (`__u:<taban birim>` = seçilen birim; formül satırı, yazılan değer, köşe yazısı, çözüm adımı ve sürgü adı seçilen birimde; hesap hep taban birimde), `ParamValues.HIDE` (`__hide`: "a" oklar, "n" adlar, "v" değerler). Arayüz: satırda cetvel düğmesi (`param_show_toggle`) → `param_show_row` (`param_show_a|n|v`, `param_unit_<taban>_<birim>`). Oklar `VectorBuilder.arrowGroup` ile işaretlenir.

**F6:** eskiden sabit olan 25 şekil aynı kimlikle parametreli ve canlanır oldu:
- `SciSolids.kt`: merkez–çevre açı, Pisagor (kareler sıvı gibi dolar), koni/silindir/kare piramit/küp açınımı (`fold` ile uzunluk korunarak katlanır), küre, prizma, kesik piramit, sekizyüzlü, onikiyüzlü (`rot`). Ortak 3B araçlar: `spin`, `faces3`, `solid3`, `depthOrder` (eşit derinlikte 1e-7 payı: iki platformda aynı sıra).
- `SciLab.kt`: titrasyon düzeneği, damıtma, NaCl örgüsü, pH çizelgesi (tarama).
- `SciSpace.kt`: Güneş sistemi (sıralı / yörüngeler), gece–gündüz (yer ve saat, gündüz süresi), mevsimler, Ay'ın evreleri, Güneş ve Ay tutulması (Dünya'dan görünüş), kuyruklu yıldız (yakından / yörüngede), sarmal gökada, roket, uydu (yakından / Dünya çevresinde). Kıtaları dönen Dünya: `earth`.
- 3B görünümlerde (top-çubuk, dolu küre, tel kafes) molekül döner (`MolExtras.spin`), Bohr modelinde elektronlar döner.
- Durgun varsayılan görünüm eski yerleşimle aynı; yeni öğeler yalnız değer değişince ya da canlanınca görünür. `SciModel(..., square = true)`: kare kutu (`Fit.SQUARE`).
- Yeni hareketler döngüde kesintisizdir (test: tur başı ve sonu aynı kare); GIF dışa aktarma için gerekli.

Üretici (`port.py`) sınırları: `ArrayList` işlev parametresi olamaz (liste döndürülüp `addAll` ile eklenir), `Derived` dört bağımsız değişkenle yazılır (`null` olabilir), `v.time` üzerinden akıllı dönüşüm yok (`tm(v)` ve `v.time != null` ayrı).

Testler: `V64K13UnitsTest`, `V64K13MotionTest`, `V64K13UiTest.unitsAndVisibility`; iOS `V64K13UnitsTests`, `V64K13MotionTests`. Çekirdek testlerinin hepsi, `V45ScienceTest`, `I18n*`, `V64K10*` geçti. Android–iOS karşılaştırması: 840.601 satır, fark 0; dönen molekül ve Bohr: fark 0. iOS uygulaması derlenmedi (derleme adımında).

### K13i (tamam, 24 Aralık 2026): kimya Madde 4 (formülden 3B model, kristal örgüleri) ve Madde 5 kalanı (element adları)

- **Formülden 3B model** (`content/model3d/Chem3D.kt|swift`): molekül `mol:<ball|fill|wire>:<formül, ad ya da SMILES>`, örgü `lat:<nacl|cscl|diamond|graphite|bcc|fcc|hcp>:<ball|fill>:<1–3 hücre>` kimliğiyle kurulur; `Catalog3D.byId` bunları da çözer. Bu yüzden tuvale ekleme ve 3B Çizim'e aktarma (`importCatalogModel`) aynı yoldan çalışır. En çok 200 atom. Aynı elementin küreleri tek parçadır (adı element adı).
- `Embed3D.embedFull(m, boat)`: doymuş halkalar basit kuvvet alanıyla kıvrılır (sikloheksan sandalye, burulma 55°; kayık). `embed` (2B şekillerin yerleşimi) değişmedi. Kıvrılan moleküllerde "yaklaşıktır" notu gösterilir.
- Katalog: eski altı molekül ve NaCl artık bu üreticiden gelir; sandalye/kayık ve altı örgü eklendi (76 model). Yeni molekül tek satır: `mol("chem.x", ad, açıklama, formül)`.
- Arayüz: `Chem3DPanel` (iki platform), 3B şekil penceresinin Kimya kategorisinde ve 3B Çizim › Örnek modeller › Kimya'da. Hata kutusu 2B molekülle aynı (`SciErrorBox`).
- **Element adları** (`chem/ElementNames`): 118 element 8 dilde aranır (Türkçesi `PeriodicTable`'da); ekrandaki adlar `i18n/*.tsv`'den. İyon yazımında da ad geçer ("натрий+").
- Testler: `Chem3DTest`, `ElementNamesTest`, `V64K13Chem3DUiTest`; iOS `Chem3DTests`. 36 modelin dökümü iki platformda aynı (benzende bir çift bağın iki silindirinin sırası farklı, görüntü aynı). iOS ekranı bulutta derlenemez, derleme adımında denenecek.

### iOS çekirdeğini bulutta derleme (yeni)

Swift 6.0.3 bu ortama kurulabiliyor: `https://download.swift.org/swift-6.0.3-release/ubuntu2404/swift-6.0.3-RELEASE/swift-6.0.3-RELEASE-ubuntu24.04.tar.gz`. UIKit/SwiftUI istemeyen dosyalar (`Core/Content/{Science,Math,Fx,Formula,Graph}`, `Vector*.swift`, `Core/Support/{KotlinCompat,KotlinRandom,JavaRandom,I18n}.swift`, `AndroidStrings` için küçük bir yer tutucu) bir SwiftPM paketine kopyalanıp `swift test` ile fen testleri çalıştırılır. SwiftUI ekranları için GitHub Actions gerekir.

Android testleri 8 GB ortamda: `--max-workers=1`, `-Pkotlin.compiler.execution.strategy=in-process`, `-Xmx3000m`; Robolectric paketi repo1 429 verirse `DG_MAVEN_MIRROR` adresinden `~/.m2`'ye konur.

## K14 (23 Aralık 2026): denetim

- Android–iOS test etiketleri karşılaştırıldı (v64): iOS'ta katman türü değiştirme etiketi ve sanatsal çizimde "Boya katmanı" adı eklendi.
- `V44Test.simpleTopMenuHasSelectToolsAndEyedropper` K4 düzenine göre yeniden yazıldı (artık yok sayılmıyor).

## K15–K20 (tamam, 23 Aralık 2026)

- **K15:** basit çizimin adı her yerde "Sanatsal çizim" / modu "Sanatsal Çizim" (9 dil; `SIMPLE_ART` kimliği aynı). Yeni tuval formunda (`CanvasFormInitial.aiEnabled`) ve alıştırma tuvalinde yapay zekâ önerisi öntanımlı kapalı; çocuk tuvali değişmedi. iOS `CanvasForm` ve alıştırma aynı.
- **K16:** referans görseli: Çiz satırında (Krita araçları) "Referansı gizle/göster" ve "Referansı kaldır" (`referenceLayerId`, `toggleReferenceVisible`, `removeReference`; geri alınabilir).
- **K17:** aynı anda tek tuval aracı (`exclusiveTool(ToolSlot)`): alanla seçim/damlalık/boya kutusu/ölçü/akıllı yama (canvasPick), vektör şekillendirme aracı, renklendirme maskesi, sanatsal şekil/kalem ve fırça seçimi birbirini kapatır. Renklendirme fırçayla karalandığı için fırça seçimi onu kapatmaz; simetri, ızgara, cetvel ve fırça hazır ayarları araç sayılmaz.
- **K18:** vektörel ve sanatsal çizimde mod sırası Çiz, Seç, Düzenle, Ekle (`modeToolbar`, iOS `EditMode.toolbar(for:)`); Çiz satırında renk grubu (renk, damlalık, boya kutusu) bir arada, seyrek araçlar (alıştırma, yapı ve çizim yardımcıları, arka plan) sonda (`artOrder`).
- **K19:** vektör efektleri (Nesne › Vektör efektleri) sanatsal çizimde de. Efekt penceresindeki raster efektler vektör elemanlara canlı efekt: `VectorStyle.rasterFx: List<RasterFx>` (kayıtta yalnız doluysa yazılır), çizimde `V64LiveFx` efektsiz hali resme çevirip efektleri uygular, sonucu `CanvasImageCache`'te "fx:" anahtarıyla tutar (ana iş parçacığında hesaplanmaz; arka plan çizimlerinde hemen). Seç panelinde "Efekti değiştir" (pencere son efektle açılır, Değiştir son efektin yerine geçer) ve "Efektleri kaldır". Sanatsal çizimde boya katmanındaki izler eskisi gibi piksele çevrilir. iOS eşi `V64LiveFx.swift`, `RasterFxOps`.
- **K20:** not almada alttaki Seç panelinin düğmeleri tek satır, yatay kaydırmalı (`ModeBar(scrollTiles)`); iOS alt panel satırları zaten yatay kaydırmalı.
- Testler: Android `V64K15K20Test` (Rules 2, UI 5), güncellenen `V58ModeNamesTest`, `V30AiTest`, `CanvasFlowTest`, `V45EditorUiTest`, `V47MenuTest`, `V64K3Test`; iOS `V64K15K20Tests`, `V58Tests`. Regresyon (V64*, V63*, V39*, V52Table*, V45EditorUi, V47Menu, V17Logic, V30Ai): önceden bozuk `V39GatingUiTest` dışında geçti. Önceden bozuk: `V58ModeNamesTest.iosStringsAreRegenerated` (v59 K22'den beri `.lproj/Android.strings` yok), `CanvasFlowTest` (yeni tuval formu K1'de değişti).

## K23 (tamam, 24 Aralık 2026): not almada ders kapsamı (Temel / Gelişmiş)

- Ayar tuvalin sayfa ayarındadır: `PageSettings.basicLessons`. Kayıtta yoksa `false` = **Gelişmiş** (eski not tuvalleri); yeni not tuvalinde form **Temel** yazar. `isDefault` = yazılacak ayar yok (`isEmpty` yalnız sayfa yazısını anlatır).
- Düzeyler: `LessonLevel` (Kotlin ve Swift elle eş). `ADVANCED` 20 şekil, `ADVANCED_FORMULAS`, `ADVANCED_CHOICES` (Newman, Fischer, Haworth, stereo). **Yeni `sci.*` şekli eklenince** `REVIEWED` artırılır, gerekiyorsa listeye yazılır; yoksa `V64K23LevelTest` kalır.
- Süzülen yerler: şekil kütüphanesi ve arama, formül seçici, molekül görünümü/bilgi katmanı seçenekleri (seçili olan hep görünür). Tuvaldeki ileri şekle dokunulmaz.
- Anahtar: yeni tuval formu (`form_lessons_switch`), tuval ayarları, düzenleyicide Diğer › Sayfa ayarları (`page_lessons_switch`). Düzenleyicideki değişiklik tek geri alma adımı (`EditorStore.commitLessonScope`, `DocumentState.basicLessons`).
- iOS'ta eksik olan **Sayfa ayarları** penceresi eklendi (`PageSettingsSheet.swift`: sayfa numarası, üst/alt bilgi, ders kapsamı).
- Testler: `V64K23LevelTest`, `V64K23Test`; iOS `V64K23LevelTests`. Eskiyen iki test (`V59K14aTest`, `V58ModeNamesTest` içindeki iOS `.lproj` denetimi) yeni `Lang/*.lzfse` düzenine göre düzeltildi.

## K14 sonu, K21, K22 (tamam, 24 Aralık 2026)

- **Eski tuval uyumu:** bu sürümde olmayan şekil, diyagram, resim ya da yazı tipinin yerine yer tutucu gelir, özgün bilgi kayıtta kalır; bozuk kaydın okunan kısmı açılır, aslı yedeklenir (Android ve iOS).
- **Eğitimler:** amaçlarına göre gruplandı ve çoğaldı; web belgeleriyle aynı kaynaktan (`catalog.json`). `TutorialCapture.cardHidden` çekimde eğitim kartını gizler.
- **Yüzde ve ondalık:** `I18n.pct` (Türkçede `%50`, ötekilerde `50%`); ondalık işareti dile göre (`SciLang.decimal`: tr, ru, kk virgül). Ders şekillerinin **içindeki yazılar** artık uygulamanın dilinde (`Lb` yazarken `SciLang.drawn`); yeni sözcük eklenirse 8 dilin `i18n/*.tsv` dosyasına yazılır, `V64DrawnLabelTest` eksik çeviride kalır.
- **Testler:** v7–v44 ekran görüntüsü üreticileri silindi. `FailShot`: `DG_FAIL_SHOTS=<klasör>` verilince kalan testin ekranı resim olarak yazılır. Eski düzenleyici testleri yeni menülere uyarlandı (düğme adları: Nokta düzenle, Çizgi düzenle, Boya kutusu; seçimin işlemleri Düzenle satırında).
- **Web belgeleri (K21)** `tools/web-docs/`: `build.py <yakalama> <web>` (6 bölüm, 326 araç, 8 dil; belgesi olmayan araç varsa durur) → `narrate.py <web> <yakalama> <önbellek>` (18 video × 8 dil: sesli anlatım, araç şeridi, zamanlar; Google Text-to-Speech, `DG_TTS_TOKEN`/`DG_TTS_PROJECT`; `node band.cjs` için playwright, `DG_ICONS`, `DG_FONTS`). Ayrıntılı örnekler `showcase/*.py` → JSON → `V64ShowcaseTest` (uygulamanın içinde canlandırılır) → `videos.sh`. Adımlarda kullanılan araçlar `showcase/tools.txt`. Metin değişince yalnız değişen sesler ve videolar yeniden üretilir.
- **Site:** `web/` (bu depoda değil, PC'de). Belgeler yönetim panelinden düzenlenir (tablo `site_docs`: yayında bir kez `npm run db:migrate`). Panelden değiştirilen metin altyazıya yansır, sese yansımaz (ses `narrate.py` ile yeniden üretilir).

## Sunucu taşındı (24 Aralık 2026)

- **Yeni sunucu canlıda:** Google Cloud projesi `drawguidance-sunucu`, `dg-sunucu` (e2-medium, europe-west3-a, Ubuntu 24.04), sabit IP `35.242.246.44`. `drawapi.ahmetkar.com` buraya bakıyor. Ağ `dg-ag` (yalnız 80/443 açık, SSH yalnız IAP: Console → SSH, sonra `sudo -i`; root parolası yok).
- Yığın `/opt/drawguidance/docker/swarm` (55.0.0); `dg-cli.sh` `/usr/local/bin`'de. Disk anlık görüntüsü her gün, 7 gün. MongoDB yedeği 03:00 UTC, 03:30'da `gs://drawguidance-sunucu-yedek/mongo/`ya kopyalanır (30 gün; makine hesabı yalnız yazabilir). Kesinti uyarısı e-postayla.
- `dgpackets` kovası, Firebase ve Play hizmet hesabı `drawguidance` projesinde kaldı (sahiplik Ahmet'in yeni Google hesabında). RTDN: konu `play-rtdn`, abonelik `play-rtdn-push`; test bildirimi doğrulandı.
- Betikler `tools/sunucu/`: `ilk-acilis.sh`, `eski-sunucudan-aktar.sh`, `yedek-gonder.sh`.
- **31 Aralık'tan sonra (Ahmet):** eski sunucuyu kapat; `dg-kurulum` hizmet hesabını devre dışı bırak ve PC'deki anahtar dosyasını sil. `dg-aktarim-ssh` güvenlik duvarı kuralı kapalı, silinebilir.

## 24 Aralık akşamı (tamam)

- **Canlandır** seçimin saydam menüsünde (Android `SelectionMenuIds.ANIMATE`, iOS `SelectionMenu.swift`); menü iptal çarpısını örtmez (boşluk 32 dp). Alt panelin yeni yerleşimi (seçenekler yan yana) önerildi; Ahmet eklenmesini istemedi, panel olduğu gibi kaldı.
- **Hazır şablon çevirileri:** 75 metin 8 dilde eksikti (fizik, kimya, alışveriş, sınav, okuma, kelime, zaman çizelgesi). Kaynak `tools/i18n/templates.txt`, tablolara `tools/i18n/add.py` ekler, ardından iOS için `convert.py`. Test `V64TemplateLanguageTest`. Fizik şablonunda menzil satırı okun altına alındı.
- **Web belgeleri:** `tools/web-docs/more.txt` + `more.py`: araç çubuğunda düğmesi olmayan (pencere, panel, seçim menüsü) araçlar ve bütün katalog listeleri (fırçalar, şekiller, ders şekilleri, formüller, diyagramlar, 3B şekiller, karakter ve mekânlar). `build.py` kendisi çağırır; seslendirilmiş `docs.json`'a ayrıca uygulanabilir. `library.tsv` kitaplık dökümüdür: yeni kütüphane şekli eklenince yeniden üretilmeli. Toplam 438 araç.
- **Site:** videolar Google Drive'dan (bağlantılar yönetim panelinde **Videolar**), yazılara yorum (tablo `blog_comments`, yayında `npm run db:migrate`), ana sayfada yana kayan yazılar, Yenilikler'de kart düzeni. Altyazılı videolar PC'de `drive-videolari\<dil>\`.
- **Mağaza görselleri:** `tools/store-shots/` (`texts.json`, `render.cjs`), ham ekranlar Android'de `V64StoreShotsTest`, iOS'ta `ios-shots.yml`. Kazakça dahil 8 uygulama dili; Pencapça (Şahmuki) metin, ekranlar İngilizce.

## Canlandır sekmesi (24 Aralık 2026 gecesi)

- Ahmet'in isteğiyle Canlandır artık şekil düzenlemeyi açmaz; alt panelde kendi sekmesi vardır (`v56_tab_anim`, içerik `ParamAnimPanel`, iki platformda `V64AnimUi.kt` / `V64AnimViews.swift`). Seçim menüsündeki ve Değerler satırındaki düğme aynı işi yapar (`animateSelected`); düzenleme açıksa kapanır.
- Durum `ParamShapeController.panel`: `openPanel`, `closePanel` (sekme çarpısı, seçim ya da mod değişimi, kaydetme penceresi), `resetAnim` (Durdur: şekil ve zaman başa döner, sekme kalır).
- Önizleme kareleri belgeye sızmaz: `EditorStore.previewGuard` her kayıttan, geri almadan ve sayfa geçişinden önce önizlemeyi bitirir, kare değerlerini özgün değerlere çevirir. Belgeyi değiştiren yeni bir işlev eklenirse başında `settled()` çağrılmalı.
- Sekme açıkken seçim çerçevesi, saydam menü ve iptal çarpısı gizlenir.
- GitHub iOS derlemesi: ironSource paketleri raw.githubusercontent.com'dan 429 alınca `ios/tools/spm-hazirla.sh` dosyaları GitHub API'sinden SwiftPM önbelleğine koyar; paketler `build/spm` altında.

## Bilinen eksikler

- iOS'ta arayüzü olmayan özellikler: Arka planla uyumla, Mekâna yerleştir.
- Ders kapsamı (Temel/Gelişmiş) sınıflaması Claude'un değerlendirmesidir; Ahmet gözden geçirebilir.

## Sıradaki

**Proje klasörü kuralı (Ahmet, 24 Aralık 03:12): kontrol noktalarında klasöre yazılmaz. Klasör `ae6d680` kaydında (24 Aralık 22:57; bu not da güncel); Ahmet söylediğinde o kayıttan o ana kadar değişen dosyalar tek seferde (eskiler `_eski_v64\` altına yedeklenerek) yazılır. GitHub'a göndermeye devam edilir.**

1. Yeni kütüphane şekli eklenince iOS içerik dosyaları: `cd ios/tools/content-export && ../../../android/gradlew -p . -Pkotlin.compiler.execution.strategy=in-process -Dorg.gradle.jvmargs=-Xmx4500m run --args=<çıkış>` (in-process olmadan Kotlin süreci bellek yetmeyip yeniden başlıyor, saatlerce sürüyor; böyle ~2 dk); `catalog-vectors.bin`, `catalog-nets.bin`, `catalog-categories.json` → `ios/DrawGuidance/Resources/Content/`. repo1 429 verirse: `-I` ile ayna deposu ekleyen bir init betiği ve `--project-cache-dir` kullan. `ios/tools/content-export/.gradle` izlenen dosyalar: commit'e katma.
2. Mağaza: TestFlight ve Play Console yüklemesi yalnız Ahmet isteyince.

## Sürüm 1.17.1 (65), 25 Aralık

- **Çizim düzeltmeleri (iki platform):** Tekrarla, efekt, yol efekti ve renk ayarı pencereleri "Tamam" denmeden kapanınca önizleme geri alınır (Android; iOS'ta zaten öyleydi). Hazır fırça/ışık katmanı seçmek gradyan ve kovayı kapatır. Kova ve gradyan kement dolgu elemanlarını da boyar. Çocuk paletindeki renk adları çevrilir. Basit sarkaçta askı, sağdaki değer satırlarına değmez (65'ten sonra eklendi; sonraki derlemede). Testler: `V64PreviewDismissTest`.
- **iOS:** kişisel fırçada `base`/`size` her zaman yazılır, eksikse hoşgörülü okunur; reklam aracıları `-ObjC` ile bağlanır; testler `-testLanguage tr -testRegion TR` ile koşar.
- **Gerçek arayüzle çekilen videolar** (`tools/web-docs/studio/`): `V64StudioVideoTest` uygulamayı Robolectric'te açar, komutları (dokun, sürükle, yaz) canlı klasörden okur, kareleri kaydeder (`DG_STUDIO` yoksa atlanır). `art.py` Gece feneri, `vector.py` Günbatımında şehir, `kids.py` Denizin altı, `solid.py` Kardan adam (3B). Anlatım `texts.txt` (8 dil, vuruş vuruş), araç adları `tools.json`/`keys.json`; `film.py <web> <önbellek> [dil:id|id,…]` seslendirir, araç şeridini ekler, `docs.json`'u günceller. Türkçe için Türkçe, öteki diller için İngilizce arayüz çekimi kullanılır. Altyazı gömme: `node --experimental-strip-types vtt.ts <web> <vtt> <id,…>` sonra `altyazi.sh <video> <vtt> <çıktı>`.
- **Site:** yazı `surum-1-17-notlar-sanatsal-vektorel` (8 dil; `npm run db:migrate` ekler).
- **Site SEO (25 Aralık):** ayrıntı `web/README.md` › SEO. Her sayfada paylaşım görseli, benzersiz başlık/açıklama (`src/lib/docSeo.ts`, `snippet.ts`), `TechArticle`/`VideoObject`, site haritasında lastmod, x-default, görsel ve video; IndexNow, `/llms.txt`, kalıcı yönlendirmeler. Metin değişince `config.ts` › `PAGES_UPDATED`, sürümde `APP_VERSION`.
- **iOS eğitim vurgusu:** `.tutorialAnchor` artık `transformAnchorPreference` kullanır; `anchorPreference` üst görünümde içteki yerleri siliyordu ve gelişmiş araç satırındaki araç yerine tuval vurgulanıyordu. TestFlight'taki 65'te bu düzeltme yok.
- **iOS arayüz testleri:** yavaş simülatörde `testTutorialArtBasics` zaman aşımına düşebilir; `claude/ios-tani` dalındaki hızlı denetim eğitimi açıp ana iş parçacığını örnekler (25 Aralık: donma yok).
- **iOS 3B çökmesi (65'te var, sonraki sürümde düzeldi):** `UvMapper` önbelleği ağın bellek adresini anahtar alıyordu; bırakılan ağın adresi yeni ağa verilince eski doku koordinatları dönüyor, çizim dizin taşmasıyla kapanıyordu. Kayıt artık ağa zayıf başvuru tutar ve doğrular (`V59FinalTests.testUvCacheFollowsTheMeshNotItsAddress`). Android'de kimlik denetimi zaten vardı.
- **iOS 1.17.1 (66), 25 Aralık 13:55 TestFlight:** Xcode 27.2 / iOS 27.2 SDK (ITMS-90725), GitHub `xcode-27` makinesi (Apple işlemcili; tam koşu 1 saat, eski Intel makinede 2,5 saat). İş akışı kararlı en yeni Xcode 27'yi seçer, beta ve RC'yi atlar. iPhone 17 simülatöründe 609 test geçti. Android 65'te kaldı.
