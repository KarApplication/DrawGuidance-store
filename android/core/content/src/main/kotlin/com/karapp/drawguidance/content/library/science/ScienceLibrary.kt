package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.LibCategory

/**
 * Fen ve geometri çizimleri (not tuvali): Fizik, Kimya, Biyoloji & Tıp, Uzay ("Fen" bölümü) ve Geometri
 * ("Geometri" bölümü). Şekil kimlikleri "sci.<alan>.<ad>" biçimindedir ve kayıtta saklanır: değiştirilmemeli.
 */
object ScienceLibrary {
    private fun sciCategory(id: String, title: String, models: List<ParamModel>) =
        LibCategory(id = id, title = title, audience = com.karapp.drawguidance.content.library.Audience.NOTES, section = "Fen", shapes = models.map { it.shape })

    val categories: List<LibCategory> by lazy {
        listOf(
            Physics.category,
            // v64 K13: yeni parametreli şekiller konularına göre ayrı kategorilerde
            sciCategory("sci_phys_mech", "Fizik: mekanik", SCI_MECHANICS),
            sciCategory("sci_phys_matter", "Fizik: enerji, akışkan ve ısı", SCI_MATTER),
            sciCategory("sci_phys_elec", "Fizik: elektrik ve manyetizma", SCI_ELECTRIC),
            sciCategory("sci_phys_wave", "Fizik: dalga, optik ve modern", SCI_WAVES),
            Chemistry.category,
            sciCategory("sci_chem_topics", "Kimya: konular", SCI_CHEMISTRY),
            Biology.category,
            sciCategory("sci_bio_cell", "Biyoloji: hücre ve kalıtım", SCI_CELL),
            sciCategory("sci_bio_eco", "Biyoloji: ekoloji, bitki ve mikrop", SCI_ECOLOGY),
            sciCategory("sci_bio_body", "Biyoloji: insan sistemleri", SCI_BODY),
            Space.category,
            GeometryPlus.category,
        )
    }
}
