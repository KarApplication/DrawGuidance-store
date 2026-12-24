package com.karapp.drawguidance.content.library.science

/**
 * v64 K23 ders şekillerinin ve formüllerinin düzeyi. Temel not tuvalinde yalnız lise düzeyinde gerekenler, Gelişmiş'te hepsi
 * görünür. Yeni ders şekli eklenince düzeyi burada kararlaştırılır: ileri ise [ADVANCED]'a yazılır, her durumda [REVIEWED]
 * artırılır (test sayıyı denetler). iOS `LessonLevel` ile aynı.
 */
object LessonLevel {
    /** Düzeyi gözden geçirilmiş `sci.*` şekli sayısı. */
    const val REVIEWED = 273

    /** Lise programının dışında kalan ya da derinlik olarak aşan ders şekilleri. */
    val ADVANCED: Set<String> = setOf(
        "sci.geo.frustum", "sci.geo.octahedron", "sci.geo.dodecahedron",
        "sci.phys.carnot", "sci.phys.pv_diagram", "sci.phys.tank_outflow", "sci.phys.rc", "sci.phys.rlc", "sci.phys.rectifier", "sci.phys.transistor",
        "sci.phys.logic_gate", "sci.phys.wheatstone", "sci.phys.polarizer", "sci.phys.microscope_rays", "sci.phys.telescope", "sci.phys.vernier", "sci.phys.micrometer",
        "sci.chem.phase_diagram", "sci.chem.maxwell", "sci.bio.bacterial_growth",
    )

    /** İleri formüller (matris, ileri analiz, dağılımlar). */
    val ADVANCED_FORMULAS: Set<String> = setOf(
        "matrix.m2", "matrix.m3", "matrix.det2", "matrix.det3", "matrix.product", "matrix.identity", "matrix.inverse", "matrix.transpose", "matrix.linear_system",
        "matrix.vector_magnitude3", "matrix.dot_product", "matrix.dot_angle",
        "calculus.integration_by_parts", "calculus.ode_first_order", "calculus.ode_second_order", "calculus.partial_derivative", "calculus.taylor", "calculus.e_limit", "calculus.geometric_series",
        "probability.normal", "probability.z_score", "probability.binomial_distribution", "probability.expected_value", "probability.variance",
    )

    /** Molekülün ileri görünümleri ve bilgi katmanları. */
    val ADVANCED_CHOICES: Set<String> = setOf(MolView.NEWMAN, MolView.FISCHER, MolView.HAWORTH, MolView.STEREO)

    /** [id] kütüphane kimliği (`sci.…`, önekli de olabilir) Temel'de de görünür mü. */
    fun basic(id: String): Boolean = id.substring(id.indexOf("sci.").coerceAtLeast(0)) !in ADVANCED

    fun basicFormula(id: String): Boolean = id !in ADVANCED_FORMULAS

    /** Seçenek Temel'de gösterilir mi; seçili olan ([current]) hep görünür (eski şekil düzenlenebilir kalır). */
    fun choice(choice: String, current: String, basic: Boolean): Boolean = !basic || choice == current || choice !in ADVANCED_CHOICES
}
