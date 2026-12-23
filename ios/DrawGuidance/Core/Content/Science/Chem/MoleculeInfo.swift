import Foundation

/*
 * v64 K13 (fen planı Madde 3) molekülün bilgi katmanları (Android `MoleculeInfo.kt`; aynı sonuç, aynı ad tablosu).
 */
enum MoleculeInfo {
    struct Group { let key: String; let atoms: [Int]; let color: String }
    struct Geometry { let atom: Int; let key: String; let angle: Double }

    private static let COLORS: [String: String] = [
        "carboxyl": "#E53935", "ester": "#FB8C00", "amide": "#8E24AA", "aldehyde": "#D81B60", "ketone": "#C62828",
        "hydroxyl": "#1E88E5", "ether": "#00897B", "amine": "#3949AB", "nitrile": "#5E35B1", "nitro": "#6D4C41",
        "thiol": "#F9A825", "halide": "#43A047", "aromatic": "#FFB300", "alkene": "#7CB342", "alkyne": "#00ACC1",
    ]

    static func groups(_ m: Molecule) -> [Group] {
        var out: [Group] = []
        var used = Set<Int>()
        func el(_ i: Int) -> String { m.atoms[i].el }
        func h(_ i: Int) -> Int { m.atoms[i].h + m.neighbors(i).filter { el($0) == "H" }.count }
        func heavy(_ i: Int) -> [Int] { m.neighbors(i).filter { el($0) != "H" } }
        func order(_ i: Int, _ j: Int) -> Int { m.bondBetween(i, j)?.order ?? 0 }
        func add(_ key: String, _ atoms: [Int]) { out.append(Group(key: key, atoms: atoms, color: COLORS[key]!)); used.formUnion(atoms) }
        for r in m.rings() where r.count == 6 && r.allSatisfy({ el($0) == "C" || el($0) == "N" }) {
            let doubles = r.indices.filter { order(r[$0], r[($0 + 1) % r.count]) == 2 }.count
            let all = r.allSatisfy { i in m.bondsOf(i).contains { $0.order == 2 && ["C", "N"].contains(el($0.other(i))) } }
            if doubles >= 2 && all { add("aromatic", r) }
        }
        for c in m.atoms.indices where el(c) == "C" && !used.contains(c) {
            guard let o = heavy(c).first(where: { el($0) == "O" && order(c, $0) == 2 }) else { continue }
            if heavy(c).filter({ order(c, $0) == 2 }).count > 1 { continue }
            let single = heavy(c).filter { order(c, $0) == 1 }
            if let oh = single.first(where: { el($0) == "O" && (h($0) > 0 || m.atoms[$0].charge < 0) }) { add("carboxyl", [c, o, oh]) }
            else if let or = single.first(where: { el($0) == "O" && h($0) == 0 && m.atoms[$0].charge == 0 }) { add("ester", [c, o, or]) }
            else if let n = single.first(where: { el($0) == "N" }) { add("amide", [c, o, n]) }
            else if h(c) > 0 { add("aldehyde", [c, o]) }
            else if single.filter({ el($0) == "C" }).count == 2 { add("ketone", [c, o]) }
        }
        for i in m.atoms.indices where !used.contains(i) {
            let nb = heavy(i)
            switch el(i) {
            case "O":
                if h(i) == 1 && nb.count == 1 && el(nb[0]) == "C" { add("hydroxyl", [i]) }
                else if h(i) == 0 && nb.count == 2 && nb.allSatisfy({ el($0) == "C" }) { add("ether", [i]) }
            case "N":
                let os = nb.filter { el($0) == "O" }
                if os.count == 2 && nb.count == 3 { add("nitro", [i] + os) }
                else if nb.count == 1 && el(nb[0]) == "C" && order(i, nb[0]) == 3 { add("nitrile", [nb[0], i]) }
                else if !nb.isEmpty && nb.allSatisfy({ el($0) == "C" && order(i, $0) == 1 }) && m.atoms[i].charge == 0 { add("amine", [i]) }
            case "S": if h(i) == 1 && nb.count == 1 && el(nb[0]) == "C" { add("thiol", [i]) }
            case "F", "Cl", "Br", "I": if nb.count == 1 && el(nb[0]) == "C" { add("halide", [i]) }
            default: break
            }
        }
        for b in m.bonds where el(b.a) == "C" && el(b.b) == "C" && b.order > 1 && (!used.contains(b.a) || !used.contains(b.b)) {
            let key = b.order == 2 ? "alkene" : "alkyne"
            out.append(Group(key: key, atoms: [b.a, b.b], color: COLORS[key]!))
        }
        return out
    }

    static func geometries(_ m: Molecule, _ p: [Embed3D.V]) -> [Geometry] {
        var out: [Geometry] = []
        for i in m.atoms.indices {
            let nb = m.neighbors(i)
            let key: String
            switch (nb.count, m.lonePairs(i)) {
            case (2, 0), (2, 3): key = "linear"
            case (2, 1), (2, 2): key = "bent"
            case (3, 0): key = "trigonal"
            case (3, 1): key = "pyramid"
            case (3, 2): key = "tshape"
            case (4, 0): key = "tetrahedral"
            case (4, 1): key = "seesaw"
            case (4, 2): key = "squareplanar"
            case (5, 0): key = "bipyramid"
            case (5, 1): key = "squarepyramid"
            case (6, 0): key = "octahedral"
            default: continue
            }
            var best = 180.0
            for x in nb.indices {
                for y in nb.indices where y > x {
                    let u = p[nb[x]] - p[i], v = p[nb[y]] - p[i]
                    let d: Double = u.x * v.x + u.y * v.y + u.z * v.z
                    let lu: Double = (u.x * u.x + u.y * u.y + u.z * u.z).squareRoot()
                    let lv: Double = (v.x * v.x + v.y * v.y + v.z * v.z).squareRoot()
                    best = min(best, acos(min(max(d / (lu * lv), -1), 1)) * 180 / .pi)
                }
            }
            out.append(Geometry(atom: i, key: key, angle: best))
        }
        return out
    }

    static func partial(_ m: Molecule, _ i: Int) -> Int {
        func en(_ k: Int) -> Double { PeriodicTable.find(m.atoms[k].el).map { PeriodicTable.electronegativity($0.z) } ?? 0 }
        let own = en(i)
        if own <= 0 { return 0 }
        var s = 0.0
        for b in m.bondsOf(i) { let o = en(b.other(i)); if o > 0 && abs(own - o) >= 0.5 { s += (own - o) * Double(b.order) } }
        if m.atoms[i].h > 0 && abs(own - 2.20) >= 0.5 { s += (own - 2.20) * Double(m.atoms[i].h) }
        return s >= 0.5 ? -1 : s <= -0.5 ? 1 : 0
    }

    static func composition(_ m: Molecule) -> [(String, Double)] {
        let list = m.counts()
        var counts: [String: Int] = [:]
        for (k, v) in list { counts[k, default: 0] += v }
        let total = m.mass()
        let all = counts.keys.sorted()
        let keys = counts["C"] != nil ? ["C"] + all.filter { $0 == "H" } + all.filter { $0 != "C" && $0 != "H" } : all
        return keys.map { ($0, Double(counts[$0]!) * (Elements[$0]?.mass ?? 0) / total * 100) }
    }

    private static let LANGS = ["tr", "en", "ar", "hi", "ja", "kk", "ko", "ru", "zh"]
    private static let table: [String: [String]] = {
        var out: [String: [String]] = [:]
        for line in TABLE.split(separator: "\n") { let p = line.split(separator: "|").map(String.init); out[p[0]] = Array(p.dropFirst()) }
        return out
    }()

    static func name(_ key: String, _ lang: String = MoleculeNames.language) -> String {
        guard let row = table[key] else { return key }
        return row[LANGS.firstIndex(of: lang) ?? 1]
    }

    private static let TABLE = """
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
