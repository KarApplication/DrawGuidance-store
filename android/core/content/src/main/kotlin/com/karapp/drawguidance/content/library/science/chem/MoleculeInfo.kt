package com.karapp.drawguidance.content.library.science.chem

import kotlin.math.PI
import kotlin.math.acos

/*
 * v64 K13 (fen planı Madde 3) molekülün bilgi katmanları: fonksiyonel gruplar, VSEPR geometrisi ve bağ açısı, bağ
 * polaritesi, kütlece yüzde bileşim. Adlar 9 dilde. iOS `MoleculeInfo.swift` aynı sonucu verir.
 */
object MoleculeInfo {
    /** Fonksiyonel grup: ad anahtarı ([name]), atomlar ve vurgu rengi. */
    class Group(val key: String, val atoms: List<Int>, val color: String)

    /** Merkez atomun geometrisi: [key] ad anahtarı, en küçük bağ açısı (derece). */
    class Geometry(val atom: Int, val key: String, val angle: Double)

    private val COLORS = mapOf(
        "carboxyl" to "#E53935", "ester" to "#FB8C00", "amide" to "#8E24AA", "aldehyde" to "#D81B60", "ketone" to "#C62828",
        "hydroxyl" to "#1E88E5", "ether" to "#00897B", "amine" to "#3949AB", "nitrile" to "#5E35B1", "nitro" to "#6D4C41",
        "thiol" to "#F9A825", "halide" to "#43A047", "aromatic" to "#FFB300", "alkene" to "#7CB342", "alkyne" to "#00ACC1",
    )

    /** Fonksiyonel gruplar ([m]: H'leri atomda sayılı ya da ayrı atom). Bir heteroatom tek grupta sayılır. */
    fun groups(m: Molecule): List<Group> {
        val out = ArrayList<Group>()
        val used = HashSet<Int>()
        fun el(i: Int) = m.atoms[i].el
        fun h(i: Int) = m.atoms[i].h + m.neighbors(i).count { el(it) == "H" }
        fun heavy(i: Int) = m.neighbors(i).filter { el(it) != "H" }
        fun order(i: Int, j: Int) = m.bondBetween(i, j)?.order ?: 0
        fun add(key: String, atoms: List<Int>) { out += Group(key, atoms, COLORS.getValue(key)); used += atoms }
        for (r in m.rings()) if (r.size in 5..6 && r.all { el(it) == "C" || el(it) == "N" } && r.size == 6) {
            val doubles = r.indices.count { order(r[it], r[(it + 1) % r.size]) == 2 }
            // birleşik halkada (naftalin) bir halkanın iki çift bağı ortak kenardan tamamlanır
            val all = r.all { i -> m.bondsOf(i).any { it.order == 2 && el(it.other(i)) in setOf("C", "N") } }
            if (doubles >= 2 && all) add("aromatic", r)
        }
        for (c in m.atoms.indices) if (el(c) == "C" && c !in used) {
            val o = heavy(c).firstOrNull { el(it) == "O" && order(c, it) == 2 } ?: continue
            if (heavy(c).count { order(c, it) == 2 } > 1) continue // CO2
            val single = heavy(c).filter { order(c, it) == 1 }
            val oh = single.firstOrNull { el(it) == "O" && (h(it) > 0 || m.atoms[it].charge < 0) }
            val or = single.firstOrNull { el(it) == "O" && h(it) == 0 && m.atoms[it].charge == 0 }
            val n = single.firstOrNull { el(it) == "N" }
            when {
                oh != null -> add("carboxyl", listOf(c, o, oh))
                or != null -> add("ester", listOf(c, o, or))
                n != null -> add("amide", listOf(c, o, n))
                h(c) > 0 -> add("aldehyde", listOf(c, o))
                single.count { el(it) == "C" } == 2 -> add("ketone", listOf(c, o))
            }
        }
        for (i in m.atoms.indices) if (i !in used) when (el(i)) {
            "O" -> {
                val nb = heavy(i)
                if (h(i) == 1 && nb.size == 1 && el(nb[0]) == "C") add("hydroxyl", listOf(i))
                else if (h(i) == 0 && nb.size == 2 && nb.all { el(it) == "C" }) add("ether", listOf(i))
            }
            "N" -> {
                val nb = heavy(i)
                val os = nb.filter { el(it) == "O" }
                when {
                    os.size == 2 && nb.size == 3 -> add("nitro", listOf(i) + os)
                    nb.size == 1 && el(nb[0]) == "C" && order(i, nb[0]) == 3 -> add("nitrile", listOf(nb[0], i))
                    nb.isNotEmpty() && nb.all { el(it) == "C" && order(i, it) == 1 } && m.atoms[i].charge == 0 -> add("amine", listOf(i))
                }
            }
            "S" -> if (h(i) == 1 && heavy(i).size == 1 && el(heavy(i)[0]) == "C") add("thiol", listOf(i))
            "F", "Cl", "Br", "I" -> if (heavy(i).size == 1 && el(heavy(i)[0]) == "C") add("halide", listOf(i))
        }
        for (b in m.bonds) if (el(b.a) == "C" && el(b.b) == "C" && b.order > 1 && (b.a !in used || b.b !in used)) {
            out += Group(if (b.order == 2) "alkene" else "alkyne", listOf(b.a, b.b), COLORS.getValue(if (b.order == 2) "alkene" else "alkyne"))
        }
        return out
    }

    /** Birden çok komşusu olan atomların geometrisi ([m] açık H'li, [p] 3B konumlar). */
    internal fun geometries(m: Molecule, p: List<Embed3D.V>): List<Geometry> = m.atoms.indices.mapNotNull { i ->
        val nb = m.neighbors(i)
        val key = when (nb.size to m.lonePairs(i)) {
            2 to 0 -> "linear"; 2 to 1, 2 to 2 -> "bent"; 2 to 3 -> "linear"
            3 to 0 -> "trigonal"; 3 to 1 -> "pyramid"; 3 to 2 -> "tshape"
            4 to 0 -> "tetrahedral"; 4 to 1 -> "seesaw"; 4 to 2 -> "squareplanar"
            5 to 0 -> "bipyramid"; 5 to 1 -> "squarepyramid"; 6 to 0 -> "octahedral"
            else -> return@mapNotNull null
        }
        var best = 180.0
        for (x in nb.indices) for (y in x + 1 until nb.size) {
            val u = (p[nb[x]] - p[i]).norm(); val v = (p[nb[y]] - p[i]).norm()
            best = minOf(best, acos((u dot v).coerceIn(-1.0, 1.0)) * 180 / PI)
        }
        Geometry(i, key, best)
    }

    /** Kısmi yük: −1 (δ−), +1 (δ+) ya da 0; elektronegatiflik farkı 0,5 ve üstü bağlar sayılır. */
    fun partial(m: Molecule, i: Int): Int {
        fun en(k: Int) = PeriodicTable.find(m.atoms[k].el)?.let { PeriodicTable.electronegativity(it.z) } ?: 0.0
        val own = en(i)
        if (own <= 0) return 0
        var s = 0.0
        for (b in m.bondsOf(i)) { val o = en(b.other(i)); if (o > 0 && kotlin.math.abs(own - o) >= 0.5) s += (own - o) * b.order }
        // atomda sayılı hidrojenler
        if (m.atoms[i].h > 0 && kotlin.math.abs(own - 2.20) >= 0.5) s += (own - 2.20) * m.atoms[i].h
        return if (s >= 0.5) -1 else if (s <= -0.5) 1 else 0
    }

    /** Kütlece yüzde bileşim (Hill sırasıyla element → yüzde). */
    fun composition(m: Molecule): List<Pair<String, Double>> {
        val counts = m.counts()
        val total = m.mass()
        val keys = if ("C" in counts) listOf("C") + counts.keys.filter { it == "H" } + counts.keys.filter { it != "C" && it != "H" }.sorted() else counts.keys.sorted()
        return keys.map { it to counts.getValue(it) * (Elements[it]?.mass ?: 0.0) / total * 100 }
    }

    private val LANGS = listOf("tr", "en", "ar", "hi", "ja", "kk", "ko", "ru", "zh")
    private val table: Map<String, List<String>> by lazy { TABLE.trim().lines().associate { l -> l.trim().split('|').let { it[0] to it.drop(1) } } }

    /** Grup ya da geometri anahtarının [lang] dilindeki adı. */
    fun name(key: String, lang: String = MoleculeNames.language): String {
        val row = table[key] ?: return key
        return row.getOrNull(LANGS.indexOf(lang).takeIf { it >= 0 } ?: 1) ?: row[1]
    }

    private const val TABLE = """
carboxyl|karboksil|carboxyl|كربوكسيل|कार्बोक्सिल|カルボキシ基|карбоксил|카복실기|карбоксильная|羧基
ester|ester|ester|إستر|एस्टर|エステル結合|эфир тобы|에스터|сложноэфирная|酯基
amide|amit|amide|أميد|ऐमाइड|アミド基|амид|아마이드|амидная|酰胺基
aldehyde|aldehit|aldehyde|ألدهيد|ऐल्डिहाइड|アルデヒド基|альдегид|알데하이드기|альдегидная|醛基
ketone|karbonil (keton)|carbonyl (ketone)|كربونيل (كيتون)|कार्बोनिल (कीटोन)|カルボニル基|карбонил (кетон)|카보닐기|карбонильная|羰基
hydroxyl|hidroksil|hydroxyl|هيدروكسيل|हाइड्रॉक्सिल|ヒドロキシ基|гидроксил|하이드록시기|гидроксильная|羟基
ether|eter|ether|إيثر|ईथर|エーテル結合|эфир|에터|простая эфирная|醚键
amine|amin|amine|أمين|ऐमीन|アミノ基|амин|아미노기|аминогруппа|氨基
nitrile|nitril|nitrile|نيتريل|नाइट्राइल|ニトリル基|нитрил|나이트릴기|нитрильная|氰基
nitro|nitro|nitro|نيترو|नाइट्रो|ニトロ基|нитро|나이트로기|нитрогруппа|硝基
thiol|tiyol|thiol|ثيول|थायोल|チオール基|тиол|싸이올기|тиольная|巯基
halide|halojenür|halide|هاليد|हैलाइड|ハロゲン|галогенид|할로젠|галогенид|卤素
aromatic|aromatik halka|aromatic ring|حلقة عطرية|ऐरोमैटिक वलय|芳香環|ароматты сақина|방향족 고리|ароматическое кольцо|芳香环
alkene|çift bağ (alken)|double bond (alkene)|رابطة ثنائية|द्विबंध|二重結合|қос байланыс|이중 결합|двойная связь|双键
alkyne|üçlü bağ (alkin)|triple bond (alkyne)|رابطة ثلاثية|त्रिबंध|三重結合|үш еселі байланыс|삼중 결합|тройная связь|三键
linear|doğrusal|linear|خطي|रैखिक|直線形|сызықтық|직선형|линейная|直线形
trigonal|düzlem üçgen|trigonal planar|مثلث مستو|त्रिकोणीय समतलीय|平面三角形|жазық үшбұрыш|평면 삼각형|плоская тригональная|平面三角形
bent|kırık doğru (açısal)|bent|منحني|मुड़ी हुई|折れ線形|бұрыштық|굽은형|угловая|V形
tetrahedral|düzgün dörtyüzlü|tetrahedral|رباعي الأوجه|चतुष्फलकीय|正四面体形|тетраэдрлік|사면체형|тетраэдрическая|四面体形
pyramid|üçgen piramit|trigonal pyramidal|هرم ثلاثي|त्रिकोणीय पिरामिडी|三角錐形|үшбұрышты пирамида|삼각뿔형|тригональная пирамида|三角锥形
bipyramid|üçgen çift piramit|trigonal bipyramidal|ثنائي الهرم المثلثي|त्रिकोणीय द्विपिरामिडी|三方両錐形|үшбұрышты қос пирамида|삼각쌍뿔형|тригональная бипирамида|三角双锥形
seesaw|tahterevalli|seesaw|أرجوحة|सी-सॉ|シーソー形|әткеншек пішінді|시소형|искажённый тетраэдр|跷跷板形
tshape|T biçimi|T-shaped|شكل T|T-आकार|T字形|T-тәрізді|T자형|T-образная|T形
octahedral|düzgün sekizyüzlü|octahedral|ثماني الأوجه|अष्टफलकीय|正八面体形|октаэдрлік|팔면체형|октаэдрическая|八面体形
squarepyramid|kare piramit|square pyramidal|هرم رباعي|वर्ग पिरामिडी|四角錐形|шаршылы пирамида|사각뿔형|квадратная пирамида|四方锥形
squareplanar|kare düzlem|square planar|مربع مستو|वर्ग समतलीय|平面四角形|жазық шаршы|평면 사각형|плоская квадратная|平面正方形
eclipsed|çakışık|eclipsed|كسوفي|ग्रस्त (eclipsed)|重なり形|тұтылған|가려진 형태|заслонённая|重叠式
staggered|çapraz|staggered|متعاكس|सांतरित (staggered)|ねじれ形|тежелген|엇갈린 형태|заторможенная|交叉式
gauche|gauche|gauche|غوش|गॉश|ゴーシュ形|гош|고우시|гош|邻位交叉式
anti|anti|anti|مضاد|एंटी|アンチ形|анти|안티|анти|对位交叉式
openchain|açık zincir|open chain|سلسلة مفتوحة|खुली शृंखला|鎖状構造|ашық тізбек|사슬 구조|открытая цепь|开链式
unspecified|yapılandırma belirtilmemiş|configuration not specified|التكوين غير محدد|विन्यास निर्दिष्ट नहीं|立体配置の指定なし|конфигурациясы көрсетілмеген|입체 배열 미지정|конфигурация не указана|未指定构型
spectators|seyirci iyonlar|spectator ions|الأيونات المتفرجة|दर्शक आयन|傍観イオン|бақылаушы иондар|구경꾼 이온|ионы-наблюдатели|旁观离子
nonet|net tepkime yok: bütün iyonlar seyirci|no net reaction: all ions are spectators|لا يوجد تفاعل صافٍ: جميع الأيونات متفرجة|कोई नेट अभिक्रिया नहीं: सभी आयन दर्शक हैं|正味の反応なし：すべて傍観イオン|таза реакция жоқ: барлық иондар бақылаушы|알짜 반응 없음: 모두 구경꾼 이온|реакция не идёт: все ионы — наблюдатели|无净反应：全部为旁观离子
"""
}
