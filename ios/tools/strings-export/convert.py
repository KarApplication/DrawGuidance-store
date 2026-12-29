#!/usr/bin/env python3
"""Android metinlerinden iOS dil dosyalarını üretir (v66: 192 dil).

- Uygulamanın içinde yalnız Türkçe ve İngilizce: `Resources/Lang/<dil>.strings.lzfse`, `Resources/i18n/i18n-en.tsv.lzfse`.
- Öteki diller indirilen paket: `<paket klasörü>/<dil>-<özet>.dglang` (LZFSE ile sıkıştırılmış JSON; biçimi
  `LanguagePackStore.swift` `LanguagePackFile`). Listesi ve SHA-256 özetleri `Resources/Lang/packs.json`. Paketler depoda
  durmaz; sunucunun kovasına (`Dil-Paketleri-Yukle.bat`) ve App Store Connect'e buradan üretilip konur.
- `.lproj` klasörleri: App Store'un gösterdiği dillerde uygulama adı ve izin metinleri (InfoPlist.strings) ve Info.plist
  `CFBundleLocalizations` listesi. v50'den beri olan 9 dilin Localizable.strings dosyaları elle yazılmıştır, dokunulmaz.
- Testler için eski 7 dilin paketi `DrawGuidanceTests/Fixtures/LangPacks/`.

Biçim belirteçleri iOS'a uyarlanır (%1$s -> %1$@, %s -> %@). Bir dilde eksik anahtar İngilizceyle doldurulur.

Gerekli: pip install pyliblzfse

Kullanım: python3 convert.py [<paket klasörü>]   (öntanımlı ios/build/lang-packs)
"""
import glob
import hashlib
import json
import os
import re
import sys
import xml.etree.ElementTree as ET

try:
    import liblzfse
except ImportError:  # pragma: no cover
    sys.exit("pyliblzfse gerekli: pip install pyliblzfse")

HERE = os.path.dirname(os.path.abspath(__file__))
IOS = os.path.normpath(os.path.join(HERE, "..", ".."))
ROOT = os.path.normpath(os.path.join(IOS, ".."))
sys.path.insert(0, os.path.join(ROOT, "tools", "i18n"))
import generate as G  # noqa: E402

RESOURCES = os.path.join(IOS, "DrawGuidance", "Resources")
FIXTURES = os.path.join(IOS, "DrawGuidanceTests", "Fixtures", "LangPacks")
BUNDLED = ("en", "tr")
OLD = ("ar", "ja", "ko", "ru", "zh", "hi", "kk")
VERSION = 1


def text_of(el):
    # İç biçimlendirme etiketleri (b, i, u) düz metne indirgenir
    return "".join(el.itertext())


def android_unescape(s):
    s = s.strip()
    if len(s) >= 2 and s[0] == '"' and s[-1] == '"':
        s = s[1:-1]
    out, i = [], 0
    while i < len(s):
        c = s[i]
        if c == "\\" and i + 1 < len(s):
            n = s[i + 1]
            if n == "u" and re.fullmatch(r"[0-9a-fA-F]{4}", s[i + 2:i + 6] or ""):
                out.append(chr(int(s[i + 2:i + 6], 16)))
                i += 6
                continue
            out.append({"n": "\n", "t": "\t", "'": "'", '"': '"', "\\": "\\", "@": "@", "?": "?"}.get(n, n))
            i += 2
            continue
        out.append(c)
        i += 1
    return "".join(out)


def to_ios_format(s):
    s = re.sub(r"%(\d+\$)?s", lambda m: "%" + (m.group(1) or "") + "@", s)
    return s


def ios_escape(s):
    return s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n").replace("\t", "\\t")


def strings_file(path):
    if not os.path.exists(path):
        return {}
    return {k: v.replace('\\"', '"').replace("\\n", "\n") for k, v in
            re.findall(r'^\s*"((?:[^"\\]|\\.)*)"\s*=\s*"((?:[^"\\]|\\.)*)"\s*;', open(path, encoding="utf8").read(), re.M)}


def load(dirpath):
    out = {}
    plurals = {}
    for f in sorted(glob.glob(os.path.join(dirpath, "strings*.xml"))):
        root = ET.parse(f).getroot()
        for el in root:
            name = el.get("name")
            if not name or el.get("translatable") == "false" and dirpath.endswith("values") is False:
                continue
            if el.tag == "string":
                out[name] = to_ios_format(android_unescape(text_of(el)))
            elif el.tag == "plurals":
                items = {it.get("quantity"): to_ios_format(android_unescape(text_of(it))) for it in el.findall("item")}
                plurals[name] = items
    return out, plurals


def ios_only(lang, english):
    """Yalnız iOS'ta olan metinler: elle yazılmış .lproj ya da çeviri aracının çıktısı."""
    own = strings_file(os.path.join(RESOURCES, lang["ios"] + ".lproj", "Localizable.strings"))
    p = os.path.join(G.H, "ios", lang["code"] + ".json")
    if not own and os.path.exists(p):
        own = json.load(open(p, encoding="utf8"))
    return {k: own.get(k, v) for k, v in english.items()}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if not os.path.exists(path) or open(path, "rb").read() != data:
        open(path, "wb").write(data)


def main(out):
    langs, _ = G.ready()
    base, _ = load(G.values_dir({"android": ""}))
    english = strings_file(os.path.join(RESOURCES, "en.lproj", "Localizable.strings"))
    info_en = strings_file(os.path.join(RESOURCES, "en.lproj", "InfoPlist.strings"))
    store = {l["code"] for l in json.load(open(os.path.join(G.H, "store-languages.json"), encoding="utf8"))["languages"] if l["appStore"]}
    keep, packs, lproj, total = set(), {}, [], 0
    for lang in langs:
        code, name = lang["code"], lang["ios"]
        strings = dict(base)
        strings.update(load(G.values_dir(lang))[0])
        table = "" if code == "tr" else open(os.path.join(G.TSV, code + ".tsv"), encoding="utf8").read()
        ios = ios_only(lang, english)
        if code in BUNDLED:
            text = "/* Android string kaynaklarından üretildi (ios/tools/strings-export). Elle düzenlemeyin. */\n" + \
                "".join('"%s" = "%s";\n' % (k, ios_escape(strings[k])) for k in sorted(strings))
            write(os.path.join(RESOURCES, "Lang", name + ".strings.lzfse"), liblzfse.compress(text.encode("utf8")))
            keep.add(name + ".strings.lzfse")
            if table:
                write(os.path.join(RESOURCES, "i18n", "i18n-%s.tsv.lzfse" % code), liblzfse.compress(table.encode("utf8")))
        else:
            raw = json.dumps({"v": VERSION, "code": code, "strings": strings, "table": table, "ios": ios}, ensure_ascii=False, sort_keys=True,
                             separators=(",", ":")).encode("utf8")
            sha, data = hashlib.sha256(raw).hexdigest(), liblzfse.compress(raw)
            packs[name] = {"sha": sha}
            total += len(data)
            write(os.path.join(out, "%s-%s.dglang" % (name, sha[:12])), data)
            if code in OLD:
                write(os.path.join(FIXTURES, name + ".dglang"), data)
        # Uygulama adı ve izin metinleri: yalnız App Store'un bildiği diller ve eski 9 dil
        if code in store or code in BUNDLED or code in OLD:
            lproj.append(name)
            p = os.path.join(RESOURCES, name + ".lproj", "InfoPlist.strings")
            made = os.path.join(G.H, "ios", code + ".json")  # çeviri aracının çıktısı; eski 9 dilinki elle yazılmış dosyada
            info = json.load(open(made, encoding="utf8")) if os.path.exists(made) else strings_file(p)
            info = {k: info.get(k, v) for k, v in info_en.items()}
            info["CFBundleDisplayName"] = strings["app_name"]
            write(p, ("/* ios/tools/strings-export/convert.py tamamlar */\n" + "".join('"%s" = "%s";\n' % (k, ios_escape(info[k])) for k in sorted(info))).encode("utf8"))
    write(os.path.join(RESOURCES, "Lang", "packs.json"), (json.dumps({"v": VERSION, "packs": packs}, indent=1, sort_keys=True) + "\n").encode("utf8"))
    for f in glob.glob(os.path.join(RESOURCES, "Lang", "*.strings.lzfse")):
        if os.path.basename(f) not in keep:
            os.remove(f)
    for f in glob.glob(os.path.join(RESOURCES, "i18n", "i18n-*.tsv.lzfse")):
        if os.path.basename(f) != "i18n-en.tsv.lzfse":
            os.remove(f)
    plist = os.path.join(RESOURCES, "Info.plist")
    s = open(plist, encoding="utf8").read()
    s = re.sub(r"(<key>CFBundleLocalizations</key>\s*<array>).*?(</array>)", lambda m: m[1] + "".join("<string>%s</string>" % x for x in lproj) + m[2], s, flags=re.S)
    open(plist, "w", encoding="utf8").write(s)
    print("%d dil: %d uygulamada, %d paket (ortalama %d KB, toplam %.1f MB) -> %s" %
          (len(langs), len(langs) - len(packs), len(packs), total / max(len(packs), 1) / 1024, total / 1e6, out))


if __name__ == "__main__":
    main(os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else os.path.join(IOS, "build", "lang-packs"))
