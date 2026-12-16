package com.karapp.drawguidance.data.model

/**
 * v56 özellik bayrakları ve mod kuralı (saf; planın 1. bölümü ve 2D eklemeleri). Bir özellik [off] kümesine eklenerek
 * yayından önce bütün modlarda gizlenebilir. Not almada yalnız yayın düzeltmeleri, sayfalar arası kes-yapıştır ve
 * dışa aktarma (kaydetme seçeneği) vardır; çocuk modunda yalnız simetri.
 */
object V56Flags {
    enum class Feature {
        SELECTION_MASK, LASSO_FILL, LAYER_BLEND, ALPHA_LOCK_CLIP, SELECTION_OPS, GRAIN, COLOR_ADJUST, TRANSFORM_PANEL,
        REFLECTION_LIQUIFY, PRESETS, SYMMETRY, QUICK_BRUSH, SKETCH_3D, ADD_3D_SHAPE, LIVE_FIX, LIVE_APPROVAL, CROSS_PAGE_PASTE,
        // 2D (2026-11-20)
        EXPORT_SVG_PSD_DXF, LAYER_HSL_BALANCE, LAYER_DUPLICATE_MERGE, QUICK_BRUSH_COLOR, EYEDROPPER_LOUPE,
        // 2E gelişmiş çizim araçları (yalnız Resim modu)
        ADV_SELECTION, ADV_TRANSFORM, ADV_ALIGN, ADV_PATHFINDER, ADV_APPEARANCE, ADV_NODES, ADV_REPEAT, ADV_EFFECTS,
        // v59 K14d animasyon yardımcısı (v64: yalnız sanatsal çizim)
        ANIMATION,
        // v64 K1 piksel (raster) araçları: raster fırçalar, sıvılaştır, katmanları resimde kaynaştırma, resmi yerinde
        // düzenleme. Gelişmiş (vektörel) çizimde yok; sanatsal çizimde ve çizgi romanda var.
        RASTER_TOOLS,
        /** v64 K2 Düzenle › Vektör araçları (şekillendirme fırçaları, vektör kalem, eğrilik çemberi, kementler, birleştir). */
        VECTOR_TOOLS,
        /** v64 K4 sanatsal çizimde Çiz satırındaki çizgi, elips, dikdörtgen, çokgen, çoklu çizgi, Bezier, serbest yol, dinamik fırça. */
        ARTISTIC_TOOLS,
    }

    private val advanced = setOf(
        Feature.ADV_SELECTION, Feature.ADV_TRANSFORM, Feature.ADV_ALIGN, Feature.ADV_PATHFINDER, Feature.ADV_APPEARANCE,
        Feature.ADV_NODES, Feature.ADV_REPEAT, Feature.ADV_EFFECTS,
    )

    /** Yayından önce kapatılan özellikler (sorunlu bir özellik buradan gizlenir). */
    val off: Set<Feature> = emptySet()

    private val drawing = setOf(
        Feature.SELECTION_MASK, Feature.LASSO_FILL, Feature.LAYER_BLEND, Feature.ALPHA_LOCK_CLIP, Feature.SELECTION_OPS,
        Feature.GRAIN, Feature.COLOR_ADJUST, Feature.TRANSFORM_PANEL, Feature.REFLECTION_LIQUIFY, Feature.PRESETS,
        Feature.SYMMETRY, Feature.ADD_3D_SHAPE, Feature.LIVE_FIX, Feature.LIVE_APPROVAL, Feature.CROSS_PAGE_PASTE,
        Feature.EXPORT_SVG_PSD_DXF, Feature.LAYER_HSL_BALANCE, Feature.LAYER_DUPLICATE_MERGE, Feature.EYEDROPPER_LOUPE,
    )

    /** [kind] modunda açık olan özellikler (bayrakla kapatılanlar hariç). */
    fun features(kind: CanvasKind): Set<Feature> {
        val base = when (kind) {
            // v64 K1 gelişmiş çizim yalnız vektörel: animasyon ve piksel araçları yok
            CanvasKind.ART -> drawing + advanced + Feature.QUICK_BRUSH + Feature.QUICK_BRUSH_COLOR + Feature.VECTOR_TOOLS
            // v59 K24 sanatsal çizimde de döndürme/bozma/çarpıtma ayarları, tekrar (desen), görünüm (gradyan) ve efektler
            CanvasKind.SIMPLE_ART -> drawing + Feature.QUICK_BRUSH + Feature.QUICK_BRUSH_COLOR +
                Feature.ADV_TRANSFORM + Feature.ADV_REPEAT + Feature.ADV_APPEARANCE + Feature.ADV_EFFECTS + Feature.ANIMATION +
                Feature.RASTER_TOOLS + Feature.ARTISTIC_TOOLS
            CanvasKind.COMIC -> drawing + Feature.RASTER_TOOLS
            CanvasKind.NOTES, CanvasKind.SIMPLE_NOTES -> setOf(
                Feature.LIVE_FIX, Feature.LIVE_APPROVAL, Feature.CROSS_PAGE_PASTE, Feature.EXPORT_SVG_PSD_DXF, Feature.EYEDROPPER_LOUPE,
            )
            // 2D-5: damlalığın canlı renk dairesi çocuk modunda da var (daha büyük halka)
            CanvasKind.KIDS -> setOf(Feature.SYMMETRY, Feature.EYEDROPPER_LOUPE)
        }
        return base - off
    }

    fun enabled(feature: Feature, kind: CanvasKind): Boolean = feature in features(kind)
}
