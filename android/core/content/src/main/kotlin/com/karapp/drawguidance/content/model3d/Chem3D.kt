package com.karapp.drawguidance.content.model3d

import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.ChemResult
import com.karapp.drawguidance.content.library.science.chem.Elements
import com.karapp.drawguidance.content.library.science.chem.Embed3D
import com.karapp.drawguidance.content.library.science.chem.Molecule
import com.karapp.drawguidance.content.library.science.chem.MoleculeNames
import com.karapp.drawguidance.content.library.science.chem.PeriodicTable
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Kristal örgüsü: [cubic] birim hücre konumları (küp kenarı 1) ya da özel kurulum (grafit, hcp). */
class Lattice(val kind: String, val title: String, val description: String, val facts: String)

/**
 * v64 K13 (fen planı Madde 4) formülden gerçek 3B model: küre ve silindirlerden kurulan, her yönden bakılabilen molekül ve
 * kristal örgüleri. Kimlikler: `mol:<görünüm>:<formül ya da ad>`, `lat:<tür>:<görünüm>:<hücre sayısı>`; [Catalog3D.byId]
 * bunları da çözer, böylece tuvale ekleme ve 3B Çizim aynı yolu kullanır. Swift `Chem3D` aynıdır.
 */
object Chem3D {
    const val BALL = "ball"
    const val FILL = "fill"
    const val WIRE = "wire"
    val views = listOf(BALL, FILL, WIRE)
    const val MOL = "mol:"
    const val LAT = "lat:"
    const val MAX_CELLS = 3

    /** Ağır ve hidrojen atomu toplamı bunu aşınca 3B model kurulmaz (cihazda yavaşlar). */
    const val MAX_ATOMS = 200

    fun viewTitle(v: String): String = when (v) { FILL -> "Dolu küre"; WIRE -> "Tel kafes"; else -> "Top-çubuk" }
    fun molId(view: String, text: String) = "$MOL$view:${text.trim()}"
    fun latId(kind: String, view: String, cells: Int) = "$LAT$kind:$view:$cells"
    fun dynamic(id: String) = id.startsWith(MOL) || id.startsWith(LAT)

    val lattices: List<Lattice> = listOf(
        Lattice("nacl", "NaCl kristal örgüsü", "Yüzey merkezli kübik örgü: Na⁺ (mor), Cl⁻ (yeşil)", "Koordinasyon sayısı 6 : 6; birim hücrede 4 Na⁺ ve 4 Cl⁻"),
        Lattice("cscl", "CsCl kristal örgüsü", "Küp köşelerinde Cl⁻, merkezde Cs⁺", "Koordinasyon sayısı 8 : 8; birim hücrede 1 Cs⁺ ve 1 Cl⁻"),
        Lattice("diamond", "Elmas örgüsü", "Her karbon dört karbona bağlı (109,5°)", "Koordinasyon sayısı 4; birim hücrede 8 karbon; doluluk %34"),
        Lattice("graphite", "Grafit örgüsü", "Altıgen katmanlar; katman arası 0,335 nm", "Her karbon üç karbona bağlı; katmanlar arasında zayıf çekim"),
        Lattice("bcc", "Hacim merkezli kübik (bcc)", "Köşelerde ve merkezde atom: Fe, Na, W", "Koordinasyon sayısı 8; birim hücrede 2 atom; doluluk %68"),
        Lattice("fcc", "Yüzey merkezli kübik (fcc)", "Köşelerde ve yüzlerde atom: Cu, Al, Au", "Koordinasyon sayısı 12; birim hücrede 4 atom; doluluk %74"),
        Lattice("hcp", "Sıkı istifli altıgen (hcp)", "ABAB dizilen katmanlar: Mg, Zn, Ti", "Koordinasyon sayısı 12; altıgen hücrede 6 atom; doluluk %74"),
    )

    /** Yazılan formül ya da ad çiziliyorsa sonucu (yoksa null). */
    fun read(text: String): ChemResult? = Chem.tryRead(text).first
    fun tooLarge(r: ChemResult): Boolean = r.mol.explicitH().atoms.size > MAX_ATOMS

    /** Modelin adı: bilinen molekülün adı (uygulama dilinde) ya da yazılan formül. */
    fun name(r: ChemResult, text: String): String = r.known?.let { MoleculeNames.name(it) } ?: Chem.pretty(text.trim())

    fun item(id: String): CatalogItem? {
        if (id.startsWith(MOL)) {
            val rest = id.removePrefix(MOL); val view = rest.substringBefore(':'); val text = rest.substringAfter(':', "")
            if (view !in views) return null
            val r = read(text)?.takeIf { !tooLarge(it) } ?: return null
            val name = name(r, text)
            return CatalogItem(id, name, Catalog3D.CHEMISTRY, viewTitle(view)) { moleculeModel(id, name, text, view)!! }
        }
        if (id.startsWith(LAT)) {
            val p = id.removePrefix(LAT).split(':'); val l = lattices.firstOrNull { it.kind == p[0] } ?: return null
            val view = p.getOrNull(1)?.takeIf { it in views && it != WIRE } ?: BALL; val n = (p.getOrNull(2)?.toIntOrNull() ?: 1).coerceIn(1, MAX_CELLS)
            return CatalogItem(id, l.title, Catalog3D.CHEMISTRY, l.facts) { latticeModel(id, l.title, l, view, n) }
        }
        return null
    }

    // ------------------------------------------------------------------------------------------ molekül

    private val VDW = mapOf("H" to 1.2, "C" to 1.7, "N" to 1.55, "O" to 1.52, "F" to 1.47, "P" to 1.8, "S" to 1.8, "Cl" to 1.75, "Br" to 1.85, "I" to 1.98)
    private fun argb(hex: String): Int = (0xFF000000L or hex.removePrefix("#").toLong(16)).toInt()
    private fun colorOf(el: String): Int = when (el) { "C" -> 0xFF424242.toInt(); "H" -> 0xFFF5F5F5.toInt(); else -> argb(Elements[el]?.color ?: "#9E9E9E") }
    private fun nameOf(el: String): String = PeriodicTable.find(el)?.name ?: el
    private fun covalent(el: String): Double = Elements[el]?.radius ?: 0.75

    /** Aynı renkli küre ve silindirler tek parça olur (seçmesi, boyaması kolay; çizimi hızlı). */
    private class Bag(val b: Catalog3D.B) {
        val groups = LinkedHashMap<String, Pair<Int, ArrayList<Mesh>>>()
        fun add(name: String, color: Int, mesh: Mesh) { groups.getOrPut(name) { color to ArrayList() }.second += mesh }
        fun done() { for ((name, g) in groups) b.mesh(name, Mesh.concat(g.second), g.first, smooth = true, shine = 0.6f) }
    }

    fun moleculeModel(id: String, name: String, text: String, view: String, boat: Boolean = false): Model3D? {
        val r = read(text) ?: return null
        val m = r.mol.explicitH()
        val pos = Embed3D.embedFull(m, boat)
        return Catalog3D.model(id, name, yaw = 25f, pitch = 14f) { val bag = Bag(this); atoms(bag, m, pos, view); bag.done() }
    }

    private fun atoms(bag: Bag, m: Molecule, pos: List<Embed3D.V>, view: String) {
        val rad = m.atoms.map { a -> when (view) { FILL -> VDW[a.el] ?: (covalent(a.el) + 0.8); WIRE -> 0.11; else -> 0.2 + 0.3 * covalent(a.el) } }
        // ölçek: kısa kenarı büyük moleküller 1,6 birime sığar; küçük moleküllerde 1 Å = 0,45 birim
        val lo = DoubleArray(3) { 1e9 }; val hi = DoubleArray(3) { -1e9 }
        for ((i, p) in pos.withIndex()) { val c = doubleArrayOf(p.x, p.y, p.z); for (k in 0..2) { lo[k] = min(lo[k], c[k] - rad[i]); hi[k] = max(hi[k], c[k] + rad[i]) } }
        val k = min(0.45, 1.6 / max(max(hi[0] - lo[0], hi[1] - lo[1]), hi[2] - lo[2]))
        fun at(i: Int) = V3(((pos[i].x - (lo[0] + hi[0]) / 2) * k).toFloat(), ((pos[i].y - lo[1]) * k).toFloat(), ((pos[i].z - (lo[2] + hi[2]) / 2) * k).toFloat())
        val seg = if (m.atoms.size > 60) 10 else if (m.atoms.size > 24) 12 else 16
        for (i in m.atoms.indices) bag.add(nameOf(m.atoms[i].el), colorOf(m.atoms[i].el), Generators3D.sphere(at(i), (rad[i] * k).toFloat(), if (view == WIRE) 8 else seg, if (view == WIRE) 4 else seg / 2))
        if (view == FILL) return
        for (b in m.bonds) {
            val p = at(b.a); val q = at(b.b); val side = sideOf(m, pos, b.a, b.b); val r = ((if (view == WIRE) 0.075 else if (b.order == 1) 0.085 else 0.06) * k).toFloat(); val gap = ((if (view == WIRE) 0.2 else 0.13) * k).toFloat()
            val offs = when (b.order) { 2 -> listOf(-gap, gap); 3 -> listOf(-gap * 1.5f, 0f, gap * 1.5f); else -> listOf(0f) }
            for (o in offs) {
                val d = side * o
                if (view == WIRE) { val c = (p + q) * 0.5f + d; bag.add(nameOf(m.atoms[b.a].el), colorOf(m.atoms[b.a].el), Generators3D.cylinder(p + d, c, r, 7)); bag.add(nameOf(m.atoms[b.b].el), colorOf(m.atoms[b.b].el), Generators3D.cylinder(c, q + d, r, 7)) }
                else bag.add("Bağlar", 0xFFCFD8DC.toInt(), Generators3D.cylinder(p + d, q + d, r, if (m.atoms.size > 60) 6 else 8))
            }
        }
    }

    /** Çift bağın ayrılma yönü: molekül düzleminde, bağa dik. */
    private fun sideOf(m: Molecule, pos: List<Embed3D.V>, a: Int, b: Int): V3 {
        val d = (pos[b] - pos[a]).norm()
        for ((i, o) in listOf(a to b, b to a)) for (n in m.neighbors(i)) if (n != o) { val e = pos[n] - pos[i]; val u = e - d * (e dot d); if (u.len() > 0.2) { val z = u.norm(); return V3(z.x.toFloat(), z.y.toFloat(), z.z.toFloat()) } }
        val t = if (abs(d.y) < 0.9) Embed3D.V(0.0, 1.0, 0.0) else Embed3D.V(1.0, 0.0, 0.0)
        val z = (t - d * (t dot d)).norm(); return V3(z.x.toFloat(), z.y.toFloat(), z.z.toFloat())
    }

    // ------------------------------------------------------------------------------------------ kristal örgüleri

    private class Site(val x: Double, val y: Double, val z: Double, val el: Int)

    /** Kübik örgülerin birim hücresi: (x, y, z, tür), örgü sabiti 1. */
    private fun basis(kind: String): List<Site> {
        val f = listOf(Triple(0.0, 0.0, 0.0), Triple(0.0, 0.5, 0.5), Triple(0.5, 0.0, 0.5), Triple(0.5, 0.5, 0.0))
        return when (kind) {
            "nacl" -> f.map { Site(it.first, it.second, it.third, 0) } + f.map { Site((it.first + 0.5) % 1.0, it.second, it.third, 1) }
            "cscl" -> listOf(Site(0.0, 0.0, 0.0, 0), Site(0.5, 0.5, 0.5, 1))
            "diamond" -> f.map { Site(it.first, it.second, it.third, 0) } + f.map { Site(it.first + 0.25, it.second + 0.25, it.third + 0.25, 0) }
            "bcc" -> listOf(Site(0.0, 0.0, 0.0, 0), Site(0.5, 0.5, 0.5, 0))
            else -> f.map { Site(it.first, it.second, it.third, 0) }
        }
    }

    /** Türlerin adı, rengi ve gerçek yarıçapı (örgü sabitine oranla: dolu küre görünümünde komşular birbirine değer). */
    private class Kind(val name: String, val color: Int, val r: Double)
    private fun kinds(kind: String): List<Kind> = when (kind) {
        "nacl" -> listOf(Kind("Klor (Cl⁻)", 0xFF66BB6A.toInt(), 0.321), Kind("Sodyum (Na⁺)", 0xFF9575CD.toInt(), 0.179))
        "cscl" -> listOf(Kind("Klor (Cl⁻)", 0xFF66BB6A.toInt(), 0.44), Kind("Sezyum (Cs⁺)", 0xFF7E57C2.toInt(), 0.426))
        "diamond" -> listOf(Kind("Karbon", 0xFF455A64.toInt(), sqrt(3.0) / 8))
        "graphite" -> listOf(Kind("Karbon", 0xFF455A64.toInt(), 0.5))
        "bcc" -> listOf(Kind("Metal atomu", 0xFF90A4AE.toInt(), sqrt(3.0) / 4))
        "fcc" -> listOf(Kind("Metal atomu", 0xFFD98E4A.toInt(), sqrt(2.0) / 4))
        else -> listOf(Kind("Metal atomu", 0xFFB0BEC5.toInt(), 0.5))
    }

    fun latticeModel(id: String, name: String, l: Lattice, view: String, cells: Int): Model3D = Catalog3D.model(id, name, yaw = 28f, pitch = 16f) {
        val bag = Bag(this); if (l.kind == "graphite" || l.kind == "hcp") hexagonal(bag, l.kind, view, cells) else cubic(bag, l.kind, view, cells)
        bag.done()
    }

    /** Birim hücredeki atomlar yüz ve köşelerdeki eşleriyle birlikte [n]×[n]×[n] hücre. */
    private fun cubic(bag: Bag, kind: String, view: String, n: Int) {
        val ks = kinds(kind); val fill = view == FILL; val s = 1.5 / n; val sites = ArrayList<Site>(); val seen = HashSet<Triple<Int, Int, Int>>()
        for (i in 0..n) for (j in 0..n) for (k in 0..n) for (b in basis(kind)) {
            val x = i + b.x; val y = j + b.y; val z = k + b.z; if (x > n + 1e-6 || y > n + 1e-6 || z > n + 1e-6) continue
            if (seen.add(Triple((x * 8 + 0.5).toInt(), (y * 8 + 0.5).toInt(), (z * 8 + 0.5).toInt()))) sites += Site(x, y, z, b.el)
        }
        fun at(a: Site) = V3(((a.x - n / 2.0) * s).toFloat(), ((a.y + (if (fill) ks[a.el].r else 0.16)) * s).toFloat(), ((a.z - n / 2.0) * s).toFloat())
        val scale = if (fill) 1.0 else if (kind == "diamond") 0.42 else if (ks.size == 2) 0.42 else 0.4; val seg = if (sites.size > 200) 8 else if (sites.size > 60) 10 else 14
        for (a in sites) bag.add(ks[a.el].name, ks[a.el].color, Generators3D.sphere(at(a), (ks[a.el].r * scale * s).toFloat(), seg, seg / 2))
        if (fill) return
        // en yakın komşu bağları (iyonik örgü ve elmas) ya da birim hücre kenarları (metaller)
        if (kind != "bcc" && kind != "fcc") {
            val d0 = when (kind) { "nacl" -> 0.5; "cscl" -> sqrt(3.0) / 2; else -> sqrt(3.0) / 4 }; val r = ((if (kind == "diamond") 0.03 else 0.014) * s).toFloat()
            for (i in sites.indices) for (j in i + 1 until sites.size) { val a = sites[i]; val b = sites[j]; val d = sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y) + (a.z - b.z) * (a.z - b.z)); if (abs(d - d0) < 1e-3) bag.add("Bağlar", 0xFFCFD8DC.toInt(), Generators3D.cylinder(at(a), at(b), r, 6)) }
        }
        if (kind != "nacl") frame(bag, n, s)
    }

    /** Birim hücrelerin kenarları. */
    private fun frame(bag: Bag, n: Int, s: Double) {
        fun p(x: Int, y: Int, z: Int) = V3(((x - n / 2.0) * s).toFloat(), ((y + 0.16) * s).toFloat(), ((z - n / 2.0) * s).toFloat())
        val r = (0.012 * s).toFloat()
        for (i in 0..n) for (j in 0..n) { bag.add("Birim hücre", 0xFF607D8B.toInt(), Generators3D.cylinder(p(0, i, j), p(n, i, j), r, 6)); bag.add("Birim hücre", 0xFF607D8B.toInt(), Generators3D.cylinder(p(i, 0, j), p(i, n, j), r, 6)); bag.add("Birim hücre", 0xFF607D8B.toInt(), Generators3D.cylinder(p(i, j, 0), p(i, j, n), r, 6)) }
    }

    /** Grafit (AB dizilen altıgen ağlar) ve hcp (altıgen prizma). Uzunluk birimi komşu uzaklığı. */
    private fun hexagonal(bag: Bag, kind: String, view: String, n: Int) {
        val k0 = kinds(kind)[0]; val fill = view == FILL; val pts = ArrayList<Triple<Double, Double, Double>>(); val graphite = kind == "graphite"; val h = if (graphite) 0.335 / 0.142 else sqrt(8.0 / 3); val eps = 1e-6
        if (graphite) {
            val rMax = 1 + 1.7 * n
            for (l in 0..2) { val shift = if (l == 1) 1.0 else 0.0; for (i in -8..8) for (j in -8..8) for (b in 0..1) { val x = 1.5 * (i + j) + b + 1; val z = sqrt(3.0) / 2 * (i - j); if (sqrt(x * x + z * z) <= rMax) pts += Triple(x + shift, l * h, z) } }
        } else for (l in 0..2 * n) for (i in -6..6) for (j in -6..6) {
            val b = l % 2 == 1; val x = i + j / 2.0 + (if (b) 0.5 else 0.0); val z = sqrt(3.0) / 2 * j + (if (b) sqrt(3.0) / 6 else 0.0); val q = max(abs(z) * 2 / sqrt(3.0), abs(x) + abs(z) / sqrt(3.0)); if (q <= n + eps) pts += Triple(x, l * h / 2, z)
        }
        val ext = pts.maxOf { max(abs(it.first), abs(it.third)) } * 2 + 1; val s = min(1.7 / ext, 1.7 / (pts.maxOf { it.second } + 1)); val rr = k0.r * (if (fill) 1.0 else if (graphite) 0.3 else 0.4)
        fun at(p: Triple<Double, Double, Double>) = V3((p.first * s).toFloat(), ((p.second + rr) * s).toFloat(), (p.third * s).toFloat())
        val seg = if (pts.size > 60) 8 else 14
        for (p in pts) bag.add(k0.name, k0.color, Generators3D.sphere(at(p), (rr * s).toFloat(), seg, seg / 2))
        if (fill) return
        if (graphite) { for (i in pts.indices) for (j in i + 1 until pts.size) { val a = pts[i]; val b = pts[j]; val d = sqrt((a.first - b.first) * (a.first - b.first) + (a.third - b.third) * (a.third - b.third)); if (a.second == b.second && abs(d - 1) < 1e-3) bag.add("Bağlar", 0xFFCFD8DC.toInt(), Generators3D.cylinder(at(a), at(b), (0.06 * s).toFloat(), 5)) }; return }
        // altıgen hücre kenarları
        val r = (0.025 * s).toFloat(); val c = List(6) { i -> val t = Math.PI / 3 * i; Pair(n * cos(t), n * sin(t)) }
        for (l in 0..n) for (i in 0..5) { val a = c[i]; val b = c[(i + 1) % 6]; bag.add("Birim hücre", 0xFF607D8B.toInt(), Generators3D.cylinder(at(Triple(a.first, l * h, a.second)), at(Triple(b.first, l * h, b.second)), r, 6)) }
        for (a in c) bag.add("Birim hücre", 0xFF607D8B.toInt(), Generators3D.cylinder(at(Triple(a.first, 0.0, a.second)), at(Triple(a.first, n * h, a.second)), r, 6))
    }
}
