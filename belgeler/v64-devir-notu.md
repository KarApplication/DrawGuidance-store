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

## Sıradaki: K2

Vektör düzenleme araçları (madde 2–4): genişlik, bük, girdap, büz, şişir, tarak, kristalleştir, buruştur; elips, daire,
eğrilik dairesi, kement, kapsayan kement, çokgen kement, sihirli değnek (kontrol + Düzenle menüsüne toplu); vektör kalem,
yumuşat, yol silgisi, birleştir. Mevcut altyapı: `ShapeTool` (`CanvasEditViewModel.kt`), `V56Arrange.Effect` (TWIRL, PUCKER,
BLOAT nesne efekti olarak var), `ShapeController`, iOS karşılıkları.
