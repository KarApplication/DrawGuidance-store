package com.karapp.drawguidance.content.library.science

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10

/**
 * v64 K13 (fen planı F2) şekilde gösterilen birimler. Hesap hep modelin kendi biriminde (taban) yapılır; seçilen birim kayıtta
 * `__u:<taban>` anahtarıyla durur ve alanlarda, formül satırında, şekildeki yazılarda ("20 m/s") çevrilerek gösterilir.
 */
object Units {
    /** Gösterilen = taban·[k] + [off]. */
    class Opt(val name: String, val k: Double, val off: Double = 0.0)

    const val KEY = "__u:"

    private val TABLE: Map<String, List<Opt>> = mapOf(
        "m" to listOf(Opt("cm", 100.0), Opt("mm", 1000.0), Opt("km", 0.001)),
        "cm" to listOf(Opt("mm", 10.0), Opt("m", 0.01)),
        "mm" to listOf(Opt("cm", 0.1), Opt("m", 0.001)),
        "km" to listOf(Opt("m", 1000.0)),
        "µm" to listOf(Opt("nm", 1000.0), Opt("mm", 0.001)),
        "nm" to listOf(Opt("µm", 0.001)),
        "kg" to listOf(Opt("g", 1000.0), Opt("t", 0.001)),
        "g" to listOf(Opt("mg", 1000.0), Opt("kg", 0.001)),
        "N" to listOf(Opt("kN", 0.001), Opt("kgf", 1.0 / 9.80665)),
        "s" to listOf(Opt("ms", 1000.0), Opt("dk", 1.0 / 60.0)),
        "m/s" to listOf(Opt("km/sa", 3.6), Opt("cm/s", 100.0)),
        "°C" to listOf(Opt("K", 1.0, 273.15), Opt("°F", 1.8, 32.0)),
        "K" to listOf(Opt("°C", 1.0, -273.15), Opt("°F", 1.8, -459.67)),
        "V" to listOf(Opt("mV", 1000.0), Opt("kV", 0.001)),
        "A" to listOf(Opt("mA", 1000.0)),
        "mA" to listOf(Opt("A", 0.001)),
        "Ω" to listOf(Opt("kΩ", 0.001)),
        "kΩ" to listOf(Opt("Ω", 1000.0)),
        "W" to listOf(Opt("kW", 0.001)),
        "J" to listOf(Opt("kJ", 0.001), Opt("cal", 1.0 / 4.184)),
        "kJ" to listOf(Opt("J", 1000.0), Opt("kcal", 1.0 / 4.184)),
        "kJ/mol" to listOf(Opt("kcal/mol", 1.0 / 4.184)),
        "Pa" to listOf(Opt("kPa", 0.001)),
        "kPa" to listOf(Opt("Pa", 1000.0), Opt("atm", 1.0 / 101.325), Opt("mmHg", 7.500617)),
        "atm" to listOf(Opt("kPa", 101.325), Opt("mmHg", 760.0)),
        "mmHg" to listOf(Opt("kPa", 0.1333224), Opt("atm", 1.0 / 760.0)),
        "L" to listOf(Opt("mL", 1000.0)),
        "mL" to listOf(Opt("L", 0.001), Opt("cm³", 1.0)),
        "cm²" to listOf(Opt("m²", 0.0001)),
        "m²" to listOf(Opt("cm²", 10000.0)),
        "kg/m³" to listOf(Opt("g/cm³", 0.001)),
        "Hz" to listOf(Opt("kHz", 0.001)),
        "N/m" to listOf(Opt("N/cm", 0.01)),
    )

    /** [base] yerine seçilebilen birimler (yoksa boş). */
    fun options(base: String): List<Opt> = TABLE[base].orEmpty()
    fun chosen(raw: Map<String, String>, base: String): Opt? = raw[KEY + base]?.let { n -> options(base).firstOrNull { it.name == n } }
    fun name(raw: Map<String, String>, base: String): String = chosen(raw, base)?.name ?: base
    fun show(raw: Map<String, String>, base: String, x: Double): Double = chosen(raw, base)?.let { x * it.k + it.off } ?: x
    fun back(raw: Map<String, String>, base: String, y: Double): Double = chosen(raw, base)?.let { (y - it.off) / it.k } ?: y

    /** Çevrilmiş sayının yazımı: en az üç anlamlı basamak. */
    fun num(v: Double): String { val a = abs(v); val dec = if (a < 1e-12) 0 else (2 - floor(log10(a)).toInt()).coerceIn(if (a >= 1000) 0 else 1, 6); return ParamModel.num(v, dec) }
    /** Alan yazısı: çevrilmemiş değer eskisi gibi iki ondalık. */
    fun shown(raw: Map<String, String>, base: String, x: Double): String = if (chosen(raw, base) == null) ParamModel.num(x, 2) else num(show(raw, base, x))

    fun active(raw: Map<String, String>): Boolean = raw.keys.any { it.startsWith(KEY) && chosen(raw, it.removePrefix(KEY)) != null }

    /** Yazıdaki "sayı + taban birim" parçalarını seçilen birime çevirir. Sıcaklık farkında (Δ) yalnız ölçek uygulanır. */
    fun text(raw: Map<String, String>, s: String): String {
        if (!active(raw) || s.none { it.isDigit() }) return s
        val bases = TABLE.keys.filter { chosen(raw, it) != null }.sortedByDescending { it.length }
        val re = Regex("(?<![\\d,.])([−-]?\\d+(?:[.,]\\d+)?)( ?)(" + bases.joinToString("|") { Regex.escape(it) } + ")(?![\\p{L}\\p{M}/·²³⁻¹⁰^\\d])")
        return re.replace(s) { m ->
            val o = chosen(raw, m.groupValues[3])!!; val x = m.groupValues[1].replace(',', '.').replace('−', '-').toDouble()
            val diff = s.substring(0, m.range.first).substringAfterLast(';').contains('Δ')
            num(x * o.k + (if (diff) 0.0 else o.off)) + m.groupValues[2].ifEmpty { if (o.name.startsWith("°")) "" else " " } + o.name
        }
    }
}
