import Foundation

/// v64 K23 ders şekillerinin ve formüllerinin düzeyi (Android `LessonLevel` ile aynı listeler). Temel not tuvalinde yalnız lise
/// düzeyinde gerekenler, Gelişmiş'te hepsi görünür.
enum LessonLevel {
    static let REVIEWED = 273

    /// Lise programının dışında kalan ya da derinlik olarak aşan ders şekilleri.
    static let ADVANCED: Set<String> = [
        "sci.geo.frustum", "sci.geo.octahedron", "sci.geo.dodecahedron",
        "sci.phys.carnot", "sci.phys.pv_diagram", "sci.phys.tank_outflow", "sci.phys.rc", "sci.phys.rlc", "sci.phys.rectifier", "sci.phys.transistor",
        "sci.phys.logic_gate", "sci.phys.wheatstone", "sci.phys.polarizer", "sci.phys.microscope_rays", "sci.phys.telescope", "sci.phys.vernier", "sci.phys.micrometer",
        "sci.chem.phase_diagram", "sci.chem.maxwell", "sci.bio.bacterial_growth",
    ]

    /// İleri formüller (matris, ileri analiz, dağılımlar).
    static let ADVANCED_FORMULAS: Set<String> = [
        "matrix.m2", "matrix.m3", "matrix.det2", "matrix.det3", "matrix.product", "matrix.identity", "matrix.inverse", "matrix.transpose", "matrix.linear_system",
        "matrix.vector_magnitude3", "matrix.dot_product", "matrix.dot_angle",
        "calculus.integration_by_parts", "calculus.ode_first_order", "calculus.ode_second_order", "calculus.partial_derivative", "calculus.taylor", "calculus.e_limit", "calculus.geometric_series",
        "probability.normal", "probability.z_score", "probability.binomial_distribution", "probability.expected_value", "probability.variance",
    ]

    /// Molekülün ileri görünümleri ve bilgi katmanları.
    static let ADVANCED_CHOICES: Set<String> = [MolView.NEWMAN, MolView.FISCHER, MolView.HAWORTH, MolView.STEREO]

    /// `id` kütüphane kimliği (`sci.…`, önekli de olabilir) Temel'de de görünür mü.
    static func basic(_ id: String) -> Bool { !ADVANCED.contains(id.range(of: "sci.").map { String(id[$0.lowerBound...]) } ?? id) }

    static func basicFormula(_ id: String) -> Bool { !ADVANCED_FORMULAS.contains(id) }

    /// Seçenek Temel'de gösterilir mi; seçili olan hep görünür (eski şekil düzenlenebilir kalır).
    static func choice(_ choice: String, _ current: String, _ basic: Bool) -> Bool { !basic || choice == current || !ADVANCED_CHOICES.contains(choice) }
}
