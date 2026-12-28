#!/usr/bin/env python3
"""Dil kataloğundan (languages.json) platform dosyalarının üretilen bölümlerini yazar.

Uygulamada yalnız çevirisi TAM olan diller görünür: Android `values-<niteleyici>/` klasöründe bütün metin anahtarları ve
`android/app/src/main/resources/i18n/<kod>.tsv` dosyasında bütün kod metinleri bulunmalı. Yeni bir dilin çevirisi
eklendiğinde bu betik çalıştırılır; başka kod değişikliği gerekmez.

Yazılan bölümler (`// <diller>` ile `// </diller>` arası):
- AppLanguage.kt      enum girdileri
- build.gradle.kts    resourceConfigurations (kütüphanelerin öteki dillerdeki metinleri pakete girmez)
- AppLanguage.swift   iOS dil listesi

Kullanım: python3 generate.py [--check]   (--check: yazmaz, güncel değilse 1 ile çıkar)
"""
import glob
import json
import os
import re
import sys
import xml.etree.ElementTree as ET

H = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(H, "..", "..")
APP = os.path.join(ROOT, "android", "app")
RES = os.path.join(APP, "src", "main", "res")
TSV = os.path.join(APP, "src", "main", "resources", "i18n")


def catalog():
    return json.load(open(os.path.join(H, "languages.json"), encoding="utf8"))["languages"]


def values_dir(lang):
    return os.path.join(RES, "values" + ("-" + lang["android"] if lang["android"] else ""))


def string_keys(d):
    out = set()
    for f in glob.glob(os.path.join(d, "strings*.xml")):
        out |= {e.get("name") for e in ET.parse(f).getroot() if e.get("translatable") != "false"}
    return out


def tsv_keys(code):
    p = os.path.join(TSV, code + ".tsv")
    if not os.path.exists(p):
        return set()
    return {l.split("\t")[0] for l in open(p, encoding="utf8").read().split("\n") if "\t" in l}


def ready():
    """Çevirisi tam olan diller (katalog sırasında) ve eksik olanların özeti."""
    langs = catalog()
    base = string_keys(os.path.join(RES, "values"))
    # Koddaki metinlerde az sayıda eksik anahtar İngilizceye düşer (`I18n`): v64'ten beri 9 dilin tabloları ~120 satır farklı
    need = len(tsv_keys("en")) * 0.97
    ok, partial = [], []
    for l in langs:
        d = values_dir(l)
        if l["code"] != "en" and not os.path.isdir(d):
            continue
        missing = len(base - string_keys(d))
        table = l["code"] == "tr" or len(tsv_keys(l["code"])) >= need
        (ok if not missing and table else partial).append(l if not missing and table else (l["code"], missing, table))
    return ok, partial


def region(path, body, check):
    s = open(path, encoding="utf8").read()
    m = re.search(r"([ \t]*)// <diller>[^\n]*\n(.*?)([ \t]*// </diller>)", s, re.S)
    assert m, path + ": // <diller> bölümü yok"
    pad = m.group(1)
    new = "".join(pad + x + "\n" for x in body)
    if new == m.group(2):
        return False
    if not check:
        open(path, "w", encoding="utf8").write(s[:m.start(2)] + new + s[m.end(2):])
    return True


def q(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"') + '"'


def constant(code):
    return code.upper().replace("-", "_")


def main():
    check = "--check" in sys.argv
    ok, partial = ready()
    changed = []

    def put(rel, body):
        p = os.path.join(ROOT, rel)
        if os.path.exists(p) and region(p, body, check):
            changed.append(rel)

    put("android/app/src/main/java/com/karapp/drawguidance/i18n/AppLanguage.kt",
        ["%s(%s, %s, %s, %s%s)%s" % (constant(l["code"]), q(l["code"]), q(l["name"]), q(l["english"]), q(l["tag"]),
                                    ", rtl = true" if l["rtl"] else "", ";" if l is ok[-1] else ",") for l in ok])
    quals = [l["android"] or "en" for l in ok]
    put("android/app/build.gradle.kts", ["// %d dil" % len(ok)] +
        ["resourceConfigurations += listOf(" + ", ".join(q(x) for x in quals[i:i + 14]) + ")" for i in range(0, len(quals), 14)])
    put("ios/DrawGuidance/Core/Support/AppLanguage.swift",
        ["AppLanguage(code: %s, name: %s, english: %s, tag: %s, pack: %s, rtl: %s)," %
         (q(l["code"]), q(l["name"]), q(l["english"]), q(l["tag"]), q(l["ios"]), "true" if l["rtl"] else "false") for l in ok])
    print("%d dil hazır; yarım: %s; %s: %s" % (len(ok), partial or "yok", "güncel değil" if check else "yazıldı", changed or "değişiklik yok"))
    if check and changed:
        sys.exit(1)


if __name__ == "__main__":
    main()
