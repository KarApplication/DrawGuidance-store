#!/usr/bin/env python3
"""v64 K13 fen modellerinin (Sci*.kt) Swift karşılıklarını üretir.

Kullanım (depo kökünde): python3 ios/tools/sci-port/port.py [SciPhysics1 …]
Kotlin'in yalnız modellerde kullanılan küçük bir alt kümesini çevirir: `internal object XModel : SciModel(…)`, tek
satırlık `private fun`, val/var, if/for, if-ifadesi, listOf/mapOf, metin şablonları. SciKit elle yazılmıştır.
"""
import re, sys, glob, os
K = 'android/core/content/src/main/kotlin/com/karapp/drawguidance/content/library/science/'
S = 'ios/DrawGuidance/Core/Content/Science/'
OPEN, CLOSE = '([{', ')]}'

def tokens(src):
    """(metin mi, parça) listesi; metin şablonlarının içi ayrıca çevrilir."""
    out, i, buf = [], 0, ''
    while i < len(src):
        if src.startswith('//', i):
            j = src.find('\n', i); j = len(src) if j < 0 else j
            out.append(('code', buf)); buf = ''; out.append(('com', src[i:j])); i = j; continue
        if src.startswith('/*', i):
            j = src.index('*/', i) + 2
            out.append(('code', buf)); buf = ''; out.append(('com', src[i:j])); i = j; continue
        if src[i] == '"':
            out.append(('code', buf)); buf = ''
            j, s = i + 1, '"'
            while src[j] != '"':
                if src[j] == '\\': s += src[j:j + 2]; j += 2
                elif src.startswith('${', j):
                    d, k = 1, j + 2
                    while d:
                        if src[k] == '"':
                            k += 1
                            while src[k] != '"': k += 1
                        d += (src[k] == '{') - (src[k] == '}'); k += 1
                    s += '\\(' + conv(src[j + 2:k - 1]) + ')'; j = k
                elif src[j] == '$' and re.match(r'[A-Za-z_]', src[j + 1]):
                    m = re.match(r'\w+', src[j + 1:]); s += '\\(' + ('$0' if m[0] == 'it' else m[0]) + ')'; j += 1 + len(m[0])
                else: s += src[j]; j += 1
            out.append(('str', s + '"')); i = j + 1; continue
        buf += src[i]; i += 1
    out.append(('code', buf)); return out

def match(s, i):
    """s[i] açılış ayracının kapanışı (yer tutucularla metinsiz kod)."""
    d = 0
    for j in range(i, len(s)):
        d += (s[j] in OPEN) - (s[j] in CLOSE)
        if d == 0: return j
    raise ValueError('ayraç: ' + s[i:i + 80])

def split(s, sep=','):
    out, d, b, i = [], 0, '', 0
    while i < len(s):
        c = s[i]; d += (c in OPEN) - (c in CLOSE)
        if d == 0 and s.startswith(sep, i): out.append(b); b = ''; i += len(sep); continue
        b += c; i += 1
    out.append(b); return [x for x in out if x.strip()]

def lists(s):
    for name in ('listOf', 'mapOf', 'mutableListOf', 'arrayListOf'):
        while (m := re.search(r'\b' + name + r'(<[^()]*?>)?\(', s)):
            a = m.end() - 1; e = match(s, a); inner = s[a + 1:e]
            if name == 'mapOf':
                items = []
                for x in split(inner):
                    kv = split(x, ' to '); items.append(kv[0] + ': ' + ' to '.join(kv[1:]).strip())
                r = '[' + ','.join(items) + ']' if items else '[:]'
            else: r = '[' + inner + ']'
            s = s[:m.start()] + r + s[e + 1:]
    return s

def ifexpr(s):
    """İfade konumundaki `if (c) a else b` → `(c ? a : b)`."""
    pos = 0
    while (m := re.compile(r'(?<=[=(,+\-*/>?:\[])(\s*)if \(|(?<=\breturn)(\s*)if \(').search(s, pos)):
        a = m.end() - 1; e = match(s, a); cond = s[a + 1:e]
        d, j = 0, e + 1
        while not (d == 0 and s.startswith(' else ', j)):
            d += (s[j] in OPEN) - (s[j] in CLOSE); j += 1
            if d < 0 or j >= len(s): raise ValueError('else yok: ' + s[m.start():m.start() + 120])
        then = s[e + 1:j].strip(); k = j + 6; d = 0; st = k
        while k < len(s):
            c = s[k]
            if d == 0 and (c in ',;\n' or c in CLOSE): break
            d += (c in OPEN) - (c in CLOSE); k += 1
        els = s[st:k].strip()
        s = s[:m.start()] + ' (' + cond + ' ? ' + then + ' : ' + ifexpr('=' + els)[1:].strip() + ')' + s[k:]
        pos = m.start()
    return s

TYPES = [(r'\bList<Double>', '[Double]'), (r'\bList<String>', '[String]'), (r'\bList<Int>', '[Int]'), (r'\bList<Grip>', '[Grip]'), (r'\bList<List<Double>>', '[[Double]]'),
         (r'\bList<\[(\w+)\]>', r'[[\1]]'), (r'\bList<(\w+)>', r'[\1]'), (r'\bMap<String, Double>', '[String: Double]'), (r'\bMap<String, String>', '[String: String]'), (r'\bBoolean\b', 'Bool')]
RET = {'label': '[String]', 'notes': '[String]', 'steps': '[String]', 'grips': '[Grip]', 'pull': '[String: Double]', 'sweepable': '[ParamDef]', 'choicesFor': '[String]', 'motionPeriod': 'Double?', 'shown': 'Bool'}

def types(s):
    for a, b in TYPES + TYPES: s = re.sub(a, b, s)
    return s

def fun(m):
    ov, name, args, ret = m[1], m[2], types(m[3]), m[4]
    args = ', '.join('_ ' + a.strip() for a in split(args))
    r = types(ret) if ret else RET.get(name, '')
    return f"{'override ' if ov else 'fileprivate '}func {name}({args})" + (f' -> {r}' if r else '')

def code(s):
    s = re.sub(r'\binternal fun (\w+)', r'fun \1__PUB', s)
    s = re.sub(r'(?m)^([ ]+)fun (\w+)(?<!__PUB)(?=\()', r'\1fun \2__PUB', s)  # yerel işlev ve sınıf üyesi
    s = lists(s); s = ifexpr(s)
    s = re.sub(r'ArrayList<([^()]*?)>\(\)', lambda m: '[' + types(m[1]) + ']()', s)
    s = re.sub(r'\bval (\w+) = \[(\w+|\[\w+\])\]\(\)', r'var \1 = [\2]()', s)
    # tek ifadeli işlevler
    def one(m):
        head = fun(m); i = m.end()
        d, j = 0, i
        while j < len(s1):
            c = s1[j]; d += (c in OPEN) - (c in CLOSE)
            if d < 0: break
            if d == 0 and c == '\n' and not re.match(r'\s*(\.|\?:|\+|-|&&|\|\||else\b)', s1[j + 1:]) and not re.search(r'[+\-*/=:&|]\s*$', s1[i:j]): break
            j += 1
        return head, i, j
    pat = re.compile(r'(override )?(?:private |internal )?fun (\w+)\(((?:[^()]|\([^()]*\))*)\)(?:: ([\w<>, \[\]:?]+?))? = ')
    while True:
        s1 = s; m = pat.search(s)
        if not m: break
        head, i, j = one(m); s = s[:m.start()] + head + ' { ' + s[i:j].strip() + ' }' + s[j:]
    s = re.sub(r'(override )?(?:private |internal )?fun (\w+)\(((?:[^()]|\([^()]*\))*)\)(?:: ([\w<>, \[\]:?]+?))?(?= \{)', fun, s)
    s = types(s)
    s = re.sub(r'\{ (\w+) ->', r'{ \1 in', s); s = re.sub(r'\{ (\w+), (\w+) ->', r'{ \1, \2 in', s)
    s = re.sub(r'\bit\b', '$0', s)
    s = re.sub(r'\bfor \((\w+) in (.+?) until (.+?)\) \{', r'for \1 in \2..<(\3) {', s)
    s = re.sub(r'\bfor \((\w+) in ([\w.]+?)\.\.(.+?)\) \{', r'for \1 in \2...(\3) {', s)
    s = re.sub(r'\bfor \((\w+) in ', r'for (\1) in (', s)  # geçici: aşağıda düzeltilir
    s = re.sub(r'for \((\w+)\) in \(', r'for \1 in (', s)
    s = s.replace('?: ', '?? ').replace('.size', '.count').replace('.isNotEmpty()', '.isNotEmpty').replace('.isEmpty()', '.isEmpty').replace('.isFinite()', '.isFinite').replace('emptyList()', '[]').replace('emptyMap()', '[:]')
    s = re.sub(r'\b(const )?val\b', 'let', s); s = re.sub(r'\bnull\b', 'nil', s)
    s = re.sub(r'\bprivate let\b', 'fileprivate let', s); s = re.sub(r'\bDouble\.NaN\b', 'Double.nan', s)
    return s

def conv(src):
    parts = tokens(src); subs = {}; plain = ''
    for k, (t, x) in enumerate(parts):
        if t == 'code': plain += x
        else: key = f'\u27e8{k}\u27e9'; subs[key] = x.replace('/**', '///').replace('*/', '') if t == 'com' and '\n' not in x else x; plain += key
    r = code(plain)
    r = re.sub(r'fileprivate func (\w+)__PUB', r'func \1', r)
    return re.sub('\u27e8\\d+\u27e9', lambda m: subs[m[0]], r)

def model(m):
    return None

def port(name):
    src = open(K + name + '.kt', encoding='utf8').read()
    src = src[src.index('\n', src.rindex('\nimport ') + 1) + 1:] if '\nimport ' in src else src[src.index('\n') + 1:]
    s = conv(src)
    # sınıf başlığı
    def cls(m):
        f = [x.strip().split(': ', 1) for x in split(types(m[2]).replace('let ', ''))]
        return (f"final class {m[1]} {{\n    " + '; '.join(f'let {a}: {t}' for a, t in f) + '\n    init(' + ', '.join(f'_ {a}: {t}' for a, t in f) + ') { ' + '; '.join(f'self.{a} = {a}' for a, _ in f) + ' }\n')
    s = re.sub(r'internal class (\w+)\((let .*?)\) \{\n', cls, s)
    s = re.sub(r'internal object (\w+) : SciModel\((.*?)\) \{\n', lambda m: f'final class {m[1]}: SciModel {{\n    static let shared = {m[1]}()\n    private init() {{ super.init({m[2]}) }}\n', s, flags=re.S)
    # defs / derived: tek sefer kurulan sabitler
    for nm_, ty, c in (('defs', 'ParamDef', 'D'), ('derived', 'Derived', 'DV')):
        s = re.sub(r'    override let ' + nm_ + r' = ', f'    override var {nm_}: [{ty}] {{ Self.{c} }}\n    private static let {c}: [{ty}] = ', s)
    s = re.sub(r'Derived\(([^{}]*?), ([^,{}]*?), ([^,{}]*?), ([^,{}]*?)\) \{', r'Derived(\1, \2, unit: \3, solveFor: \4) {', s)
    s = s.replace('func sweepable(_ v: ParamValues)', 'func sweepable(_ v: ParamValues? = nil)')
    s = re.sub(r'override let labelRight = true', 'override var labelRight: Bool { true }', s)
    s = re.sub(r'override let labelSize = ([\d.]+)f', r'override var labelSize: Float { \1 }', s)
    s = re.sub(r'internal let (\w+): \[ParamModel\] = \[(.*?)\]', lambda m: f'let {m[1]}: [ParamModel] = [' + re.sub(r'\b(\w+Model)\b', r'\1.shared', m[2]) + ']', s, flags=re.S)
    s = re.sub(r'\binternal let\b', 'let', s)
    s = s.replace('object SciChoices {', 'enum SciChoices {').replace('    let names:', '    static let names:').replace('    let notes:', '    static let notes:')
    s = re.sub(r'(\d)f\b', r'\1', s)
    open(S + name + '.swift', 'w', encoding='utf8').write(f'// Bu dosya `ios/tools/sci-port/port.py` ile Android `{name}.kt`\'den üretilir; elle değiştirmeyin.\nimport Foundation\n' + s)
    print(name)

for n in sys.argv[1:] or sorted(os.path.basename(f)[:-3] for f in glob.glob(K + 'Sci[A-Z]*.kt')):
    if n not in ('SciKit', 'ScienceKit', 'ScienceLibrary'): port(n)
