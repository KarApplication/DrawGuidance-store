package com.karapp.drawguidance.content.model3d

/**
 * v56 K9 madde 5: Ana sayfadaki "3B çizim oluştur" penceresinde seçilen ayarlar (yeni çizim açılınca bir kez
 * uygulanır): arka plan rengi, başlangıç düzlemi, görünüm biçimi. v59 C7: başlangıç örnekleri kaldırıldı (örnek çizim
 * yalnız 3B Çizim ekranından ve 3B Çizimlerim'den açılır, [Sketch3Example]).
 */
data class Sketch3Setup(
    val background: Int = PAPER,
    val plane: PlaneSnap.Preset = PlaneSnap.Preset.FRONT,
    val style: Int = RenderStyle.SOFT,
) {
    companion object {
        const val PAPER = 0xFFF7F6F2.toInt()
        val BACKGROUNDS = listOf(PAPER, 0xFFFFFFFF.toInt(), 0xFFE8EEF5.toInt(), 0xFFFFF3E0.toInt(), 0xFF2B2F36.toInt())
        /** Açılacak yeni çizimin ayarları (pencere yazar, düzenleyici bir kez alır). */
        @Volatile var pending: Sketch3Setup? = null
        fun take(): Sketch3Setup? = pending.also { pending = null }
    }
}
