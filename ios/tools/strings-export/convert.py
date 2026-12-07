#!/usr/bin/env python3
"""Android string kaynaklarını (app/src/main/res/values*/strings*.xml) iOS .strings tablolarına çevirir.

Çıktı: v59 K22 (C17) her dil için sıkıştırılmış tablo DrawGuidance/Resources/Lang/<dil>.strings.lzfse (LZFSE; uygulama
dil seçilince açar, `AndroidStrings`). Android'deki gibi bir dilde eksik anahtar varsayılan (Türkçe) metinle doldurulur.
Biçim belirteçleri iOS'a uyarlanır (%1$s -> %1$@, %s -> %@). Koddaki metinlerin tabloları (android/.../resources/i18n/*.tsv)
de sıkıştırılıp Resources/i18n/i18n-<dil>.tsv.lzfse olarak yazılır. `.lproj` klasörlerinde yalnız sistemin istediği küçük
dosyalar (InfoPlist.strings, Localizable.strings) kalır; App Store dil listesi bunlardan çıkar.

Gerekli: pip install pyliblzfse

Kullanım: python3 convert.py <android/app/src/main/res> <ios/DrawGuidance/Resources>
"""
import glob
import os
import re
import sys
import xml.etree.ElementTree as ET

try:
    import liblzfse
except ImportError:  # pragma: no cover
    sys.exit("pyliblzfse gerekli: pip install pyliblzfse")

LOCALES = {"values": "tr", "values-en": "en", "values-ar": "ar", "values-ja": "ja", "values-ko": "ko",
           "values-ru": "ru", "values-zh": "zh-Hans", "values-hi": "hi", "values-kk": "kk"}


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


def main(res, dest):
    base, base_pl = load(os.path.join(res, "values"))
    for d, loc in LOCALES.items():
        strings, pl = load(os.path.join(res, d))
        merged = dict(base)
        merged.update(strings)
        plm = dict(base_pl)
        plm.update(pl)
        os.makedirs(os.path.join(dest, loc + ".lproj"), exist_ok=True)
        lines = ["/* Android string kaynaklarından üretildi (ios/tools/strings-export). Elle düzenlemeyin. */"]
        for k in sorted(merged):
            lines.append('"%s" = "%s";' % (k, ios_escape(merged[k])))
        # Çoğul biçimler: iOS'ta her biçim ayrı anahtar olarak (adı .other ile) yazılır
        for k in sorted(plm):
            for q, v in sorted(plm[k].items()):
                lines.append('"%s.%s" = "%s";' % (k, q, ios_escape(v)))
        data = ("\n".join(lines) + "\n").encode("utf-8")
        os.makedirs(os.path.join(dest, "Lang"), exist_ok=True)
        with open(os.path.join(dest, "Lang", loc + ".strings.lzfse"), "wb") as fh:
            fh.write(liblzfse.compress(data))
        # Eski düz tablo kaldırılır (K22 öncesi .lproj/Android.strings)
        old = os.path.join(dest, loc + ".lproj", "Android.strings")
        if os.path.exists(old):
            os.remove(old)
        print(loc, len(merged), "metin,", len(plm), "çoğul,", len(data), "->", os.path.getsize(os.path.join(dest, "Lang", loc + ".strings.lzfse")), "bayt")
    # Koddaki metinlerin tabloları
    tsv_src = os.path.join(res, "..", "resources", "i18n")
    os.makedirs(os.path.join(dest, "i18n"), exist_ok=True)
    for f in sorted(glob.glob(os.path.join(tsv_src, "*.tsv"))):
        code = os.path.basename(f)[:-4]
        with open(os.path.join(dest, "i18n", "i18n-%s.tsv.lzfse" % code), "wb") as fh:
            fh.write(liblzfse.compress(open(f, "rb").read()))
        old = os.path.join(dest, "i18n", "i18n-%s.tsv" % code)
        if os.path.exists(old):
            os.remove(old)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
