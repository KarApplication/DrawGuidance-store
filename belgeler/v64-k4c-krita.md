# v64 K4c: Krita araç kutusu eşdeğerleri (sanatsal çizim)

Kaynak: Krita kılavuzu (docs.krita.org, "Tools" ve "Layers" bölümleri). Uygulamadaki karşılıklar yalnız sanatsal
çizimde (`SIMPLE_ART`); Android ve iOS aynı.

## Katman modeli

| Krita | Uygulama |
|---|---|
| Boya katmanı (Paint Layer) | Boya katmanı (varsayılan). Çizim araçları seçili fırçayla çizgiye dönüşür (`V64Krita.rasterize`). |
| Vektör katmanı (Vector Layer) | Vektör katmanı (`Layer.vector`). Çizim araçları düzenlenebilir şekil olur; şekil seçme ve düzenleme burada. |
| Grup katmanı | K3 katman ağacı (vektörel çizim). Katman ağacı ve tür bilgisi artık kayda yazılıyor (`DocExtras.layerMeta`). |
| Katman türünü çevirme | Katman menüsü: "Vektör katmanına çevir" / "Boya katmanına çevir"; Çiz satırında etkin katmanın türü. |

## Araçlar

| Krita aracı | Uygulamadaki karşılık | Durum |
|---|---|---|
| Serbest fırça (Freehand Brush) | Fırça (Çiz) | Var |
| Dinamik fırça (Dynamic Brush) | Çiz › Dinamik fırça (hıza bağlı kalınlık) | K4 |
| Çoklu fırça (Multibrush) | Simetri / ayna (Çiz › kılavuzlar) | Var |
| Çizgi, Dikdörtgen, Elips, Çokgen, Çoklu çizgi | Çiz › Çizgi, Dikdörtgen, Elips, Çokgen, Çoklu çizgi; katman türüne göre fırça ya da şekil | K4 + K4c |
| Bezier eğrisi, Serbest yol | Çiz › Bezier (kalem aracı), Serbest yol (vektör kalem); boya katmanında seçili fırçayla | K4 + K4c |
| Kaligrafi | Kaligrafi fırçası | Var |
| Yazı (Text) | Ekle › Yazı | Var |
| Şekil seç / Şekil düzenle | Seç, Düzenle › Noktalar, Çizgiler (vektör katmanındaki şekiller) | Var |
| Kırp (Crop) | Düzenle › Kırp | Var |
| Taşı (Move) | Düzenle › Taşı | Var |
| Dönüştür (Transform: serbest, perspektif, kafes) | Döndür, Ölçekle, Perspektif, Zarf | Var |
| Doldur (Fill) | Boya kutusu (K4e) | K4e |
| Kapatıp doldur (Enclose and Fill) | Seç › Kement dolgu | Var |
| Gradyan | Düzenle › Gradyan (K4e) | K4e |
| Renk seçici (Color Sampler) | Damlalık | Var |
| Renklendirme maskesi (Colorize Mask) | Çiz › Renklendirme: karalamalar ipucudur; "Renklendir" her karalamanın bulunduğu, çizgilerin çevirdiği alanı onun rengiyle boyar | K4c |
| Akıllı yama (Smart Patch) | Çiz › Akıllı yama: çizilen alandaki fırça izleri kalkar, alan kenarındaki renklerin ortalamasıyla dolar | K4c (basit) |
| Çizim yardımcıları (Assistants) | Çiz › Yardımcılar, Cetvel, Kalıp | Var |
| Referans görseller | Çiz › Referans görsel: seçili ya da sonra eklenen resim en üstteki yarı saydam, kilitli "Referans" katmanına | K4c |
| Ölçü (Measure) | Çiz › Ölçü: sürüklenen çizginin uzunluğu ve açısı | K4c |
| Yakınlaştır, Kaydır | İki parmak | Var |

## Seçimler

| Krita | Uygulama | Durum |
|---|---|---|
| Dikdörtgen seçim | Seç › Dikdörtgen | Var |
| Elips seçim | Seç › Elips seçim | K4c |
| Çokgen seçim | Seç › Çokgen seçim (çokgen kement) | K4c |
| Serbest seçim | Seç › Kement | Var |
| Bitişik seçim (sihirli değnek) | Seç › Bitişik seçim: dokunulan eleman ve ona değen benzer renkliler zincirleme | K4c |
| Benzer renk seçimi | Seç › Benzer renk (sihirli değnek, renk ölçütü) | K4c |
| Bezier yol seçimi | Çokgen seçim (kalem yolu yerine köşeler) | Eşdeğer |
| Manyetik seçim | Seç › Manyetik seçim: çizilen yol yakındaki çizgilere yapışır | K4c |

## Sınırlar

- Uygulamadaki "raster" katman piksel tamponu değil, fırça izleridir; bu yüzden akıllı yama ve renklendirme Krita'daki
  piksel algoritmalarının yaklaşığıdır (iz silme + renkli dolgu, çizgilerin çevirdiği alanı boyama).
- Bezier yol seçimi ayrı araç olarak yok; çokgen seçimle aynı işi görür.
