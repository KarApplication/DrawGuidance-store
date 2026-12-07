package com.karapp.drawguidance.ui.drawing

import com.karapp.drawguidance.content.model3d.TipGlyph
import com.karapp.drawguidance.content.model3d.TipKind
import com.karapp.drawguidance.data.model.BrushType

/**
 * v59 madde 3: 2B fırçaların uç simgesi (hızlı fırça listesi). Her fırça kendi ucunu temsil eden şekille (yuvarlak, yassı,
 * kesik uç, kıl, sünger, sıçrama, damga…) ve sertliği/greniyle gösterilir. iOS `BrushTipGlyphs.swift` aynı tablo.
 */
object BrushTipGlyphs {

    private fun g(kind: TipKind, hardness: Float = 1f, size: Float = 0.85f, grain: Float = 0f, angle: Float = 0f, aspect: Float = 1f,
                  alpha: Float = 0.9f, wet: Boolean = false, metal: Boolean = false) =
        TipGlyph(kind, hardness, angle, aspect, grain, wet, metal, size, alpha)

    fun of(type: BrushType): TipGlyph = when (type) {
        BrushType.PENCIL, BrushType.NOTE_PENCIL -> g(TipKind.ROUND, 0.9f, 0.5f, grain = 0.6f)
        BrushType.INK_PEN -> g(TipKind.ROUND, 1f, 0.58f)
        BrushType.FINELINER, BrushType.NOTE_FINELINER -> g(TipKind.ROUND, 1f, 0.34f)
        BrushType.CALLIGRAPHY -> g(TipKind.NIB, angle = 40f)
        BrushType.NOTE_FOUNTAIN -> g(TipKind.NIB, size = 0.7f, angle = 35f)
        BrushType.CHARCOAL -> g(TipKind.SQUARE, 0.7f, 0.85f, grain = 0.75f, angle = 18f, aspect = 0.75f)
        BrushType.MARKER -> g(TipKind.CHISEL, 0.95f, angle = 30f, alpha = 0.8f)
        BrushType.FLAT_BRUSH -> g(TipKind.FLAT, 0.9f)
        BrushType.HIGHLIGHTER, BrushType.NOTE_HIGHLIGHTER -> g(TipKind.CHISEL, 1f, angle = 30f, aspect = 0.5f, alpha = 0.5f)
        BrushType.HARD_ROUND -> g(TipKind.ROUND, 1f, 0.95f)
        BrushType.PASTEL -> g(TipKind.ROUND, 0.7f, 0.85f, grain = 0.5f)
        BrushType.SOFT_ROUND -> g(TipKind.ROUND, 0.05f, 1f)
        BrushType.AIRBRUSH -> g(TipKind.SPRAY, size = 0.95f, alpha = 0.8f)
        BrushType.STAMP_STAR -> g(TipKind.STAR)
        BrushType.STAMP_HEART -> g(TipKind.HEART)
        BrushType.STAMP_LEAF, BrushType.TEXTURE_PLANT -> g(TipKind.LEAF)
        BrushType.PATTERN_DOTS, BrushType.HALFTONE_DOTS, BrushType.PATTERN_CARPET, BrushType.PATTERN_WALLPAPER -> g(TipKind.GRID)
        BrushType.PATTERN_ZIGZAG -> g(TipKind.ZIGZAG)
        BrushType.PATTERN_HATCH -> g(TipKind.HATCH)
        BrushType.TEXTURE_SPONGE, BrushType.FX_SPONGE -> g(TipKind.SPONGE)
        BrushType.TEXTURE_SKIN -> g(TipKind.SPONGE, 0.6f, alpha = 0.75f)
        BrushType.TEXTURE_CANVAS -> g(TipKind.SQUARE, 0.85f, 0.8f, grain = 0.45f)
        BrushType.TEXTURE_SPLATTER -> g(TipKind.SPLATTER)
        BrushType.HALFTONE_LINES, BrushType.PATTERN_WOODPAINT, BrushType.TEXTURE_WOOD -> g(TipKind.LINES)
        BrushType.NOTE_BALLPOINT -> g(TipKind.ROUND, 1f, 0.4f)
        BrushType.NOTE_GEL -> g(TipKind.ROUND, 1f, 0.5f)
        BrushType.NOTE_FELT -> g(TipKind.ROUND, 0.85f, 0.7f, alpha = 0.85f)
        BrushType.DOT_PEN -> g(TipKind.SPRAY, size = 0.75f)
        BrushType.BRUSH_3D -> g(TipKind.ROUND, 1f, 0.85f, metal = true)
        BrushType.INK_TRAIL, BrushType.DRIP_TRAIL -> g(TipKind.DRIP)
        BrushType.PAINT_TRAIL, BrushType.OIL_PAINT, BrushType.TEXTURE_FUR -> g(TipKind.BRISTLE)
        BrushType.TEXTURE_IRON -> g(TipKind.ROUND, 1f, 0.85f, grain = 0.35f, metal = true)
        BrushType.TEXTURE_METAL -> g(TipKind.ROUND, 1f, 0.85f, metal = true)
        BrushType.ACRYLIC -> g(TipKind.FLAT, 0.85f)
        BrushType.CLOUD_SMOKE, BrushType.FX_MIXER -> g(TipKind.CLOUD)
        BrushType.FX_BLUR -> g(TipKind.ROUND, 0f, 1f, alpha = 0.55f)
        BrushType.FX_SHARPEN -> g(TipKind.SPARK)
        BrushType.FX_DODGE -> g(TipKind.ROUND, 0.3f, 0.95f, alpha = 0.35f)
        BrushType.FX_BURN -> g(TipKind.ROUND, 0.3f, 0.95f, alpha = 0.95f)
        BrushType.FX_CLONE -> g(TipKind.ROUND, 0.9f, 0.9f, wet = true)
        BrushType.FX_HEAL -> g(TipKind.ROUND, 0.4f, 0.9f, wet = true)
        BrushType.ERASER -> g(TipKind.ROUND, 1f, 0.85f, alpha = 0.35f, wet = true)
        else -> g(TipKind.ROUND)
    }
}
