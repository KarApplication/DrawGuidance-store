import Foundation

/// v64 K11 (fen planı Madde 6) kimyasal denklem: okuma, denkleştirme, denetim (Android `Equation`).
enum Equation {
    struct Species: Equatable {
        let coef: Int?
        let formula: String
        let charge: Int
        let state: String?
        let counts: [String: Int]
        let pos: Int
        let end: Int
        func pretty() -> String { (formula == "e" ? "e" : Chem.pretty(formula)) + Equation.chargeText(charge) }
    }

    struct Parsed: Equatable { let left: [Species]; let right: [Species]; let arrow: String; let condition: String? }

    struct Result: Equatable {
        let parsed: Parsed
        let coefs: [Int]
        let userGiven: Bool
        var left: [Species] { parsed.left }
        var right: [Species] { parsed.right }

        func text() -> String {
            func side(_ list: [Species], _ off: Int) -> String {
                list.enumerated().map { i, s in
                    let c = coefs[off + i]
                    return (c == 1 ? "" : "\(c)") + s.formula + Equation.plainCharge(s.charge) + (s.state.map { "(\($0))" } ?? "")
                }.joined(separator: " + ")
            }
            let arrow = parsed.arrow == "⇌" ? "<=>" : "->"
            return side(left, 0) + " \(arrow)" + (parsed.condition.map { "[\($0)]" } ?? "") + " " + side(right, left.count)
        }

        func atomTable() -> [(String, Int, Int)] {
            var els: [String] = []
            for s in left + right { for e in s.counts.keys.sorted() where !els.contains(e) { els.append(e) } }
            els.sort { a, b in
                let ka = a == "C" ? 0 : a == "H" ? 1 : 2, kb = b == "C" ? 0 : b == "H" ? 1 : 2
                return ka != kb ? ka < kb : a < b
            }
            return els.map { e in
                (e, left.indices.reduce(0) { $0 + coefs[$1] * (left[$1].counts[e] ?? 0) },
                 right.indices.reduce(0) { $0 + coefs[left.count + $1] * (right[$1].counts[e] ?? 0) })
            }
        }

        static func == (a: Result, b: Result) -> Bool { a.parsed == b.parsed && a.coefs == b.coefs && a.userGiven == b.userGiven }
    }

    private static let ARROWS = ["<=>", "⇌", "<->", "->", "→", "=>", "="]
    private static let STATES: Set<String> = ["s", "l", "g", "aq", "k", "sv", "suda"]
    private static let SUPER = Array("⁰¹²³⁴⁵⁶⁷⁸⁹")

    static func chargeText(_ c: Int) -> String {
        if c == 0 { return "" }
        let mag = abs(c) == 1 ? "" : String(String(abs(c)).map { SUPER[Int(String($0))!] })
        return mag + (c > 0 ? "⁺" : "⁻")
    }

    static func plainCharge(_ c: Int) -> String {
        if c == 0 { return "" }
        if abs(c) == 1 { return c > 0 ? "+" : "-" }
        return "^\(abs(c))" + (c > 0 ? "+" : "-")
    }

    static func solve(_ text: String) throws -> Result {
        let p = try parse(text)
        let all = p.left + p.right
        if all.contains(where: { $0.coef != nil }) {
            let coefs = all.map { $0.coef ?? 1 }
            let r = Result(parsed: p, coefs: coefs, userGiven: true)
            if let bad = r.atomTable().first(where: { $0.1 != $0.2 }) { throw unbalanced(text, r, bad.0, "\(bad.1)/\(bad.2)") }
            let ch = chargeSums(p, coefs)
            if ch.0 != ch.1 { throw unbalanced(text, r, "±", "\(ch.0)/\(ch.1)") }
            return r
        }
        guard let coefs = balance(p) else { throw ChemError(code: .CANNOT_BALANCE, pos: 0, end: text.count) }
        return Result(parsed: p, coefs: coefs, userGiven: false)
    }

    static func trySolve(_ text: String) -> (Result?, ChemError?) {
        do { return (try solve(text), nil) } catch let e as ChemError { return (nil, e) } catch { return (nil, ChemError(code: .SYNTAX)) }
    }

    private static func chargeSums(_ p: Parsed, _ c: [Int]) -> (Int, Int) {
        (p.left.indices.reduce(0) { $0 + c[$1] * p.left[$1].charge }, p.right.indices.reduce(0) { $0 + c[p.left.count + $1] * p.right[$1].charge })
    }

    private static func unbalanced(_ text: String, _ r: Result, _ el: String, _ detail: String) -> ChemError {
        let fixed = balance(r.parsed).map { Result(parsed: r.parsed, coefs: $0, userGiven: false).text() } ?? ""
        return ChemError(code: .UNBALANCED, arg: el, pos: 0, end: text.count, hint: fixed, detail: detail)
    }

    // MARK: - okuma

    static func parse(_ text: String) throws -> Parsed {
        let t = Array(text.trimmingCharacters(in: .whitespaces))
        if t.isEmpty { throw ChemError(code: .EMPTY) }
        let str = String(t)
        var arrowAt = -1, arrow = ""
        for a in ARROWS {
            if let r = str.range(of: a) {
                let i = str.distance(from: str.startIndex, to: r.lowerBound)
                if arrowAt < 0 || i < arrowAt { arrowAt = i; arrow = a }
            }
        }
        if arrowAt < 0 { throw ChemError(code: .NO_ARROW, pos: t.count, end: t.count) }
        var rightStart = arrowAt + arrow.count
        var condition: String? = nil
        if rightStart < t.count && t[rightStart] == "[" {
            guard let close = t[rightStart...].firstIndex(of: "]") else { throw ChemError(code: .PARENTHESIS, pos: rightStart, end: rightStart + 1) }
            let c = String(t[(rightStart + 1)..<close]).trimmingCharacters(in: .whitespaces)
            condition = c.isEmpty ? nil : c
            rightStart = close + 1
        }
        let left = try side(t, 0, arrowAt)
        let right = try side(t, rightStart, t.count)
        if left.isEmpty || right.isEmpty { throw ChemError(code: .SYNTAX, pos: left.isEmpty ? 0 : t.count, end: t.count) }
        let eq = ["<=>", "⇌", "<->"].contains(arrow) ? "⇌" : "→"
        return Parsed(left: left, right: right, arrow: eq, condition: condition)
    }

    private static func side(_ t: [Character], _ from: Int, _ to: Int) throws -> [Species] {
        var out: [Species] = []
        var start = from
        var i = from
        while i <= to {
            let sep = i == to || (t[i] == "+" && isSeparator(t, i, from, to))
            if sep {
                let raw = String(t[start..<i])
                if !raw.trimmingCharacters(in: .whitespaces).isEmpty {
                    let lead = raw.count - String(raw.drop(while: { $0 == " " || $0 == "\t" })).count
                    out.append(try species(raw.trimmingCharacters(in: .whitespaces), start + lead))
                } else if i != to || !out.isEmpty { throw ChemError(code: .SYNTAX, pos: i, end: i + 1) }
                start = i + 1
            }
            i += 1
        }
        return out
    }

    private static func isSeparator(_ t: [Character], _ i: Int, _ from: Int, _ to: Int) -> Bool {
        let before: Character = i > from ? t[i - 1] : " "
        let after: Character = i + 1 < to ? t[i + 1] : " "
        if before.isWhitespace { return true }
        if before == "+" || before == "-" { return true }
        if before == "^" { return false }
        if after.isWhitespace { return false }
        return true
    }

    private static func species(_ raw0: String, _ pos: Int) throws -> Species {
        var raw = Array(raw0)
        var k = 0
        while k < raw.count && raw[k].isASCII && raw[k].isNumber { k += 1 }
        var coef: Int? = nil
        if k > 0 {
            guard let c = Int(String(raw[0..<k])), c > 0 else { throw ChemError(code: .SYNTAX, pos: pos, end: pos + k) }
            coef = c
        }
        raw = Array(String(raw[k...]).drop(while: { $0 == " " }))
        let bodyPos = pos + (raw0.count - raw.count)
        var f = String(raw)
        var state: String? = nil
        if let m = f.range(of: "\\(([a-zA-Z]+)\\)$", options: .regularExpression) {
            let inner = String(f[m]).dropFirst().dropLast().lowercased()
            if STATES.contains(inner) { state = inner; f = String(f[..<m.lowerBound]).trimmingCharacters(in: .whitespaces) }
        }
        var charge = 0
        let supTail = String(f.reversed().prefix(while: { SUPER.contains($0) || $0 == "⁺" || $0 == "⁻" }).reversed())
        if let last = supTail.last, last == "⁺" || last == "⁻" {
            var n = 0
            for ch in supTail.dropLast() { n = n * 10 + (SUPER.firstIndex(of: ch) ?? 0) }
            if n == 0 { n = 1 }
            charge = last == "⁺" ? n : -n
            f = String(f.dropLast(supTail.count))
        } else if let m = f.range(of: "\\^?(\\d*)([+-])$", options: .regularExpression) {
            let tok = String(f[m])
            let caret = tok.hasPrefix("^")
            let digits = tok.filter { $0.isNumber }
            let sign = tok.last!
            let mag = digits.isEmpty ? 1 : caret ? Int(digits)! : Int(String(digits.last!))!
            charge = sign == "+" ? mag : -mag
            if caret || digits.isEmpty { f = String(f[..<m.lowerBound]) } else { f = String(f.dropLast(2)) }
        }
        if f.isEmpty { throw ChemError(code: .SYNTAX, pos: bodyPos, end: pos + raw0.count) }
        let counts = f == "e" ? [:] : try countAtoms(f, bodyPos)
        if f == "e" && charge == 0 { charge = -1 }
        return Species(coef: coef, formula: f, charge: charge, state: state, counts: counts, pos: bodyPos, end: pos + raw0.count)
    }

    static func countAtoms(_ f: String, _ pos: Int = 0) throws -> [String: Int] {
        var total: [String: Int] = [:]
        var off = 0
        for part in f.split(omittingEmptySubsequences: false, whereSeparator: { "·*•".contains($0) }).map(Array.init) {
            var k = 0
            while k < part.count && part[k].isASCII && part[k].isNumber { k += 1 }
            let mult = k > 0 ? Int(String(part[0..<k]))! : 1
            let (m, end) = try group(part, k, pos + off)
            for (e, n) in m { total[e, default: 0] += n * mult }
            if end != part.count { throw ChemError(code: .PARENTHESIS, pos: pos + off + end, end: pos + off + end + 1) }
            off += part.count + 1
        }
        if total.isEmpty { throw ChemError(code: .SYNTAX, pos: pos, end: pos + f.count) }
        return total
    }

    private static func group(_ s: [Character], _ start: Int, _ pos: Int) throws -> ([String: Int], Int) {
        var out: [String: Int] = [:]
        var i = start
        func num() -> Int {
            var j = i
            while j < s.count && s[j].isASCII && s[j].isNumber { j += 1 }
            let n = j > i ? Int(String(s[i..<j]))! : 1
            i = j
            return n
        }
        while i < s.count {
            let c = s[i]
            if c == "(" || c == "[" {
                let (inner, end) = try group(s, i + 1, pos)
                if end >= s.count || s[end] != (c == "(" ? ")" : "]") { throw ChemError(code: .PARENTHESIS, pos: pos + i, end: pos + i + 1) }
                i = end + 1
                let n = num()
                for (e, k) in inner { out[e, default: 0] += k * n }
            } else if c == ")" || c == "]" {
                return (out, i)
            } else if c.isUppercase {
                var el = String(c)
                if i + 1 < s.count && s[i + 1].isLowercase { el += String(s[i + 1]) }
                if !Elements.known(el) {
                    if el.count == 2 && Elements.known(String(c)) { el = String(c) }
                    else { throw ChemError(code: .UNKNOWN_SYMBOL, arg: el, pos: pos + i, end: pos + i + el.count, hint: Elements.suggest(el).joined(separator: "|")) }
                }
                i += el.count
                let n = num()
                out[el, default: 0] += n
            } else if c.isLowercase {
                let two = i + 1 < s.count && s[i + 1].isLowercase ? c.uppercased() + String(s[i + 1]) : c.uppercased()
                throw ChemError(code: .UNKNOWN_SYMBOL, arg: String(s[i..<(i + two.count)]), pos: pos + i, end: pos + i + two.count, hint: Elements.known(two) ? two : "")
            } else {
                throw ChemError(code: .SYNTAX, pos: pos + i, end: pos + i + 1)
            }
        }
        return (out, i)
    }

    // MARK: - denkleştirme (kesirli Gauss eleme; taşma olursa nil)

    private struct Frac {
        var n: Int64, d: Int64
        init(_ n: Int64, _ d: Int64 = 1) {
            var a = n, b = d
            if b < 0 { a = -a; b = -b }
            let g = Equation.gcd(abs(a), b)
            self.n = g == 0 ? a : a / g; self.d = g == 0 ? b : b / g
        }
        var isZero: Bool { n == 0 }
    }

    fileprivate static func gcd(_ a: Int64, _ b: Int64) -> Int64 { var x = a, y = b; while y != 0 { (x, y) = (y, x % y) }; return x }

    private static func mul(_ a: Frac, _ b: Frac) -> Frac? {
        let (n, o1) = a.n.multipliedReportingOverflow(by: b.n), (d, o2) = a.d.multipliedReportingOverflow(by: b.d)
        return o1 || o2 ? nil : Frac(n, d)
    }
    private static func sub(_ a: Frac, _ b: Frac) -> Frac? {
        let (x, o1) = a.n.multipliedReportingOverflow(by: b.d), (y, o2) = b.n.multipliedReportingOverflow(by: a.d), (d, o3) = a.d.multipliedReportingOverflow(by: b.d)
        if o1 || o2 || o3 { return nil }
        let (n, o4) = x.subtractingReportingOverflow(y)
        return o4 ? nil : Frac(n, d)
    }

    static func balance(_ p: Parsed) -> [Int]? {
        let all = p.left + p.right
        let n = all.count
        var els: [String] = []
        for s in all { for e in s.counts.keys.sorted() where !els.contains(e) { els.append(e) } }
        var m: [[Frac]] = els.map { e in (0..<n).map { j in Frac(Int64((all[j].counts[e] ?? 0) * (j < p.left.count ? 1 : -1))) } }
        if all.contains(where: { $0.charge != 0 }) { m.append((0..<n).map { j in Frac(Int64(all[j].charge * (j < p.left.count ? 1 : -1))) }) }
        var pivots: [Int] = []
        var r = 0
        for c in 0..<n where r < m.count {
            guard let pr = (r..<m.count).first(where: { !m[$0][c].isZero }) else { continue }
            m.swapAt(pr, r)
            let inv = Frac(m[r][c].d, m[r][c].n)
            for j in 0..<n { guard let v = mul(m[r][j], inv) else { return nil }; m[r][j] = v }
            for i in m.indices where i != r && !m[i][c].isZero {
                let f = m[i][c]
                for j in 0..<n { guard let t = mul(f, m[r][j]), let v = sub(m[i][j], t) else { return nil }; m[i][j] = v }
            }
            pivots.append(c); r += 1
        }
        let free = (0..<n).filter { !pivots.contains($0) }
        guard free.count == 1, let fc = free.first else { return nil }
        var x = [Frac](repeating: Frac(0), count: n)
        x[fc] = Frac(1)
        for (i, pc) in pivots.enumerated() { x[pc] = Frac(-m[i][fc].n, m[i][fc].d) }
        var lcm: Int64 = 1
        for v in x { let g = gcd(lcm, v.d); let (l, o) = (lcm / g).multipliedReportingOverflow(by: v.d); if o { return nil }; lcm = l }
        let ints = x.map { $0.n * (lcm / $0.d) }
        if ints.contains(0) { return nil }
        let sign = ints[0] > 0
        if ints.contains(where: { ($0 > 0) != sign }) { return nil }
        var g: Int64 = 0
        for v in ints { g = gcd(g, abs(v)) }
        let out = ints.map { abs($0) / g }
        if out.contains(where: { $0 > 10_000 }) { return nil }
        return out.map { Int($0) }
    }
}
