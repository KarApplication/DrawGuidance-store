#!/usr/bin/env python3
"""Uygulama metinlerinin Vertex AI (Gemini) ile çevrilmesi. Kaynak İngilizcedir; kısa metinlerde Türkçesi anlam ipucu olur.

Kaynaklar: `values/strings*.xml` (arayüz), `resources/i18n/en.tsv` (koddaki metinler), iOS `en.lproj/*.strings`.
Çeviriler `--tm` klasöründe dil başına bir JSON'da birikir; araç yarıda kalırsa kaldığı yerden sürer, bitene yeniden
ödeme yapılmaz. Yer tutucusu bozuk çeviriler reddedilip yeniden istenir. `--write` ile tam olan diller
`values-<dil>/strings.xml`, `resources/i18n/<dil>.tsv` ve `tools/i18n/ios/<dil>.json` dosyalarına yazılır.

Belirteç: DG_TOKEN_CMD ortam değişkenindeki komutun çıktısı (anahtar dosyası bu depoda bulunmaz).

Kullanım: DG_TOKEN_CMD='…' python3 translate.py --project dg-cevirri --tm <klasör> [--only de,fr] [--budget 58]
          [--parallel 60] [--rounds 5] [--write]
"""
import argparse
import collections
import concurrent.futures as cf
import glob
import http.client
import json
import os
import random
import re
import ssl
import subprocess
import sys
import threading
import time
import unicodedata
import xml.etree.ElementTree as ET

import generate as G

HOST = "aiplatform.googleapis.com"
# 3.1 Flash-Lite daha ucuz (0,25/1,50) ama kotası sık doluyor (429); 3.5 Flash-Lite aynı sınıfta ve ayrı kotada: doluysa ötekine geçilir
LITE, LITE2 = "gemini-3.5-flash-lite", "gemini-3.1-flash-lite"
FLASH, FLASH2 = "gemini-3.8-flash", "gemini-3.7-flash"
# 1M belirteç başına $ (girdi, çıktı), standart; esnek kuyrukta (Flex) yarısı. 3.8 Flash 31 Aralık 2026'ya kadar indirimli.
PRICE = {LITE: (0.30, 2.50), LITE2: (0.25, 1.50), FLASH: (0.75, 3.75) if time.time() < 1798750800 else (1.50, 7.50)}
PRICE[FLASH2] = PRICE[FLASH]
# Büyük ve orta diller hafif modelle; kalanlar (az kaynaklı) güçlü modelle
MAJOR = set("""af sq am ar hy az eu be bn bs bg yue ca ceb zh zh-TW hr cs da nl en eo et fil fi fr fr-CA gl ka de el gu ha ht he
hi hu is id ga it ja jv kn kk km ko ky lo la lv lt lb mk mg ms ml mt mr mn my ne nb pa fa pl pt pt-PT ro ru sr si sk sl so es
su sw sv tg ta te th tr tt uk ur uz vi cy yo zu""".split())
SCRIPT = {"ckb": "Arabic script (Sorani)", "ku": "Latin script (Kurmanji)", "mni-Mtei": "Meetei Mayek script", "ms-Arab": "Jawi (Arabic) script",
          "pa": "Gurmukhi script", "pa-Arab": "Shahmukhi (Perso-Arabic) script", "sr": "Cyrillic script", "bs": "Latin script", "uz": "Latin script",
          "zh-TW": "Traditional Chinese characters, Taiwan usage", "yue": "written Cantonese, Traditional characters, Hong Kong usage",
          "crh": "Latin script", "az": "Latin script", "gom": "Devanagari script", "sd": "Arabic script", "sa": "Devanagari script",
          "iu": "syllabics", "ber": "Latin script", "ff": "Latin script", "ha": "Latin script", "tk": "Latin script", "tt": "Cyrillic script",
          "pt": "Brazilian usage", "pt-PT": "European Portuguese usage", "fr-CA": "Canadian usage", "nb": "Bokmål", "cv": "Cyrillic script",
          "new": "Devanagari script", "ug": "Arabic script", "mn": "Cyrillic script", "shn": "Shan (Myanmar) script", "ban": "Latin script", "jv": "Latin script", "su": "Latin script", "bm": "Latin script", "din": "Latin script"}
PH = re.compile(r"%(?:\d+\$)?(?:\.\d+)?[sdf@]|%%|\{\d+\}")
ANDROID_ESC = re.compile(r"\\(['\"@?])")


def ph(s):
    return sorted(PH.findall(s))


def unesc(s):
    s = s.strip()
    if len(s) > 1 and s[0] == s[-1] == '"' and not s.endswith('\\"'):
        s = s[1:-1]
    return ANDROID_ESC.sub(r"\1", s)


def esc(s):
    s = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "\\'").replace('"', '\\"')
    return "\\" + s if s[:1] in "@?" else s


def clean(s):
    """Modelin eklediği kaçışlar atılır; tek kalan ters bölü çiftlenir (yoksa aapt "Invalid unicode escape" ile durur)."""
    s = ANDROID_ESC.sub(r"\1", s)
    return re.sub(r"\\\\|\\[nt]|\\", lambda m: m[0] if len(m[0]) > 1 else "\\\\", s)


def xml_strings(d):
    out = {}
    for f in sorted(glob.glob(os.path.join(d, "strings*.xml"))):
        for e in ET.parse(f).getroot():
            if e.tag == "string" and e.get("translatable") != "false":
                out[e.get("name")] = unesc("".join(e.itertext()))
    return out


def tsv(code):
    return dict(l.split("\t", 1) for l in open(os.path.join(G.TSV, code + ".tsv"), encoding="utf8").read().split("\n") if "\t" in l)


def ios_strings(loc):
    out = {}
    for f in sorted(glob.glob(os.path.join(G.ROOT, "ios", "DrawGuidance", "Resources", loc + ".lproj", "*.strings"))):
        for k, v in re.findall(r'^\s*"((?:[^"\\]|\\.)*)"\s*=\s*"((?:[^"\\]|\\.)*)"\s*;', open(f, encoding="utf8").read(), re.M):
            out[k] = v.replace('\\"', '"')
    return out


def translatable(s):
    return bool(re.search(r"[A-Za-z]{2}", PH.sub("", s)))


def units():
    """İngilizce metin -> Türkçe ipucu (yalnız kısa metinlerde)."""
    out = collections.OrderedDict()

    def add(en, tr):
        if translatable(en):
            out.setdefault(en, tr if len(en) <= 28 and tr and tr != en else "")
    en, tr = xml_strings(os.path.join(G.RES, "values")), xml_strings(os.path.join(G.RES, "values-tr"))
    for k, v in en.items():
        if k != "v59_lang_marker":
            add(v, tr.get(k, ""))
    for k, v in tsv("en").items():
        add(v, k)
    e, t = ios_strings("en"), ios_strings("tr")
    for k, v in e.items():
        add(v, t.get(k, ""))
    return out


class Meter:
    def __init__(self, path, budget):
        self.lock, self.path, self.budget = threading.Lock(), path, budget
        self.spent = json.load(open(path))["usd"] if os.path.exists(path) else 0.0
        self.calls = self.flex = 0

    def add(self, model, usage):
        flex = usage.get("trafficType") == "ON_DEMAND_FLEX"
        i, o = PRICE[model]
        out = usage.get("candidatesTokenCount", 0) + usage.get("thoughtsTokenCount", 0)
        with self.lock:
            self.spent += (usage.get("promptTokenCount", 0) * i + out * o) / 1e6 * (0.5 if flex else 1)
            self.calls += 1
            self.flex += flex
            json.dump({"usd": self.spent}, open(self.path, "w"))

    @property
    def over(self):
        return self.spent >= self.budget


class Token:
    def __init__(self):
        self.lock, self.value, self.at = threading.Lock(), None, 0

    def get(self):
        with self.lock:
            if time.time() - self.at > 240:
                self.value = subprocess.run(os.environ["DG_TOKEN_CMD"], shell=True, check=True, capture_output=True, text=True).stdout.strip()
                self.at = time.time()
            return self.value


TOKEN = Token()
LOCAL = threading.local()
BUSY = collections.Counter()
CTX = ssl.create_default_context()
PROXY = re.match(r"https?://([^:/]+):(\d+)", os.environ.get("HTTPS_PROXY") or os.environ.get("https_proxy") or "")


def post(project, model, body, meter):
    """Yarı fiyatlı esnek kuyruk; uzun süre doluysa ve bütçede pay varsa standart hatla gönderilir."""
    attempt = busy = 0
    while attempt < 7 and busy < 150:
        try:
            c = getattr(LOCAL, "c", None)
            if c is None:
                if PROXY:
                    c = http.client.HTTPSConnection(PROXY[1], int(PROXY[2]), timeout=620, context=CTX)
                    c.set_tunnel(HOST, 443)
                else:
                    c = http.client.HTTPSConnection(HOST, timeout=620, context=CTX)
                LOCAL.c = c
            path = "/v1/projects/%s/locations/global/publishers/google/models/%s:generateContent" % (project, model)
            c.request("POST", path, json.dumps(body), {
                "Authorization": "Bearer " + TOKEN.get(), "Content-Type": "application/json", "X-Server-Timeout": "600",
                **({} if busy % 7 == 6 and meter.spent < meter.budget * 0.88 else
                   {"X-Vertex-AI-LLM-Request-Type": "shared", "X-Vertex-AI-LLM-Shared-Request-Type": "flex"})})
            r = c.getresponse()
            data = r.read()
            if r.status == 200:
                return model, json.loads(data)
            if r.status == 401 and attempt < 5:  # belirtecin süresi doldu: yenisi alınır
                TOKEN.at = 0
                attempt += 1
                time.sleep(3)
                continue
            if r.status in (400, 401, 403, 404):
                raise RuntimeError("Vertex %d: %s" % (r.status, data[:400].decode("utf8", "replace")))
            if r.status == 429:  # esnek kuyruk dolu: ücret yok, sıra beklenir
                busy += 1
                BUSY[model] += 1
                model = {LITE: LITE2, LITE2: LITE, FLASH: FLASH2, FLASH2: FLASH}[model]
                time.sleep(4 + random.random() * 16)
                continue
        except (OSError, http.client.HTTPException):
            LOCAL.c = None
        attempt += 1
        time.sleep(min(60, 2 ** attempt) * (0.6 + random.random()))
    return None


def prompt(lang):
    note = SCRIPT.get(lang["code"])
    return (
        "You are a professional app localizer. Translate the user interface texts of DrawGuidance, a drawing app for phones and tablets "
        "(artistic and vector drawing, comics, note taking, school science shapes, 3D drawing, tutorials for adults and children), "
        "from English into %s (%s; BCP-47 %s)%s.\n"
        "Input lines are `number|English text` and sometimes `number|English text ⟦Turkish text⟧`; the Turkish is only a hint for the meaning, never output it.\n"
        "Output exactly one line per input line: `number|translation`. No other text, no comments, no English in parentheses.\n"
        "Rules:\n- Keep placeholders exactly: %%1$s, %%d, %%%%, {0}. You may move them.\n"
        "- `\\n` written in a text is a line break mark: keep the same number of them; never break the line yourself.\n"
        "- Keep formulas, units, symbols, code, file formats and the names DrawGuidance, Premium, Google, Apple, App Store, Wi-Fi unchanged.\n"
        "- Short texts are buttons, menu items, tool, shape and effect names: be equally short, use the usual software and school science terms.\n"
        "- Address the user politely and simply. Write naturally in the target language; if it has no settled term, use the loanword its speakers use.\n"
        % (lang["english"], lang["name"], lang["tag"], ", written in " + note if note else ""))


ALPHABETS = {"HIRAGANA": "CJK", "KATAKANA": "CJK", "KATAKANA-HIRAGANA": "CJK"}


def alphabet(c):
    return ALPHABETS.get(n := unicodedata.name(c, "").split(" ")[0], n)


HOMOGLYPH = dict(zip("aceopxyhiəAECOPXHBKMT", "асеорхуһіәАЕСОРХНВКМТ"))


def tidy(lang, v):
    """Kiril yazılı dilde sözcüğün içine Latin eşi yazılmış harf (ör. Buryatça "Загааhан") Kirile çevrilir."""
    if alphabet(lang["name"][0]) != "CYRILLIC":
        return v
    return re.sub(r"(?<=[\u0400-\u04ff])[%s]|(?<!\\)[%s](?=[\u0400-\u04ff])" % (("".join(HOMOGLYPH),) * 2), lambda m: HOMOGLYPH[m[0]], v)


def own_script(lang, k, v):
    """Model az kaynaklı dillerde ara sıra başka alfabeden harf katar (ör. Laocaya Tayca). Dilin alfabesi kendi adından
    bilinir; Latin yalnız ayrı sözcükse (marka, biçim adı) kabul edilir, kaynakta geçen harfler (formül) serbesttir."""
    main = next(alphabet(c) for c in lang["name"] if c.isalpha() and alphabet(c) not in ("MODIFIER", ""))
    before = ""
    for c in v.replace("\\n", " "):
        kind = alphabet(c) if c.isalpha() else ""
        if kind in OTHER and kind != main and c not in k:
            return False
        if main != "LATIN" and {kind, before} == {main, "LATIN"} and "a" <= c <= "z" and c not in k and main != "CJK":
            return False
        before = kind
    return True


OTHER = set("""CJK HANGUL THAI LAO KHMER MYANMAR TIBETAN DEVANAGARI BENGALI GURMUKHI GUJARATI ORIYA TAMIL TELUGU KANNADA MALAYALAM SINHALA
GEORGIAN ARMENIAN HEBREW ARABIC CYRILLIC GREEK ETHIOPIC THAANA MEETEI""".split())


def valid(k, v, lang):
    """Yer tutucular, satır sonları ve başıboş % işareti kaynaktaki gibi (yoksa biçimleme ya da aapt hata verir); alfabe doğru."""
    return bool(v) and own_script(lang, k, v) and ph(v) == ph(k) and v.count("\\n") == k.count("\\n") and "\t" not in v and len(v) < len(k) * 6 + 60 and \
        PH.sub("", v).count("%") <= PH.sub("", k).count("%")


def parse(text, batch, lang):
    got = {}
    for line in text.replace("\r", "").split("\n"):
        m = re.match(r"\s*(\d+)\|(.*)$", line)
        if m and int(m[1]) < len(batch):
            got[batch[int(m[1])]] = tidy(lang, re.sub(r"\s*⟦.*?⟧\s*$", "", m[2]).strip())
    return {k: v for k, v in got.items() if valid(k, v, lang)}


def ask(args, meter, lang, model, batch, src):
    if meter.over:
        return {}
    lines = "\n".join("%d|%s%s" % (i, s, " ⟦%s⟧" % src[s] if src[s] else "") for i, s in enumerate(batch))
    body = {"systemInstruction": {"parts": [{"text": prompt(lang)}]}, "contents": [{"role": "user", "parts": [{"text": lines}]}],
            "generationConfig": {"temperature": 0.2, "maxOutputTokens": 24000, "thinkingConfig": {"thinkingLevel": "MINIMAL" if model == LITE else "LOW"}}}
    r = post(args.project, model, body, meter)
    if not r:
        return {}
    model, r = r
    meter.add(model, r.get("usageMetadata", {}))
    try:
        text = "".join(p.get("text", "") for p in r["candidates"][0]["content"]["parts"] if not p.get("thought"))
    except (KeyError, IndexError):
        return {}
    return parse(text, batch, lang)


def language(args, meter, pool, lang, src):
    path = os.path.join(args.tm, lang["code"] + ".json")
    tm = json.load(open(path, encoding="utf8")) if os.path.exists(path) else {}
    tm = {k: tidy(lang, v) for k, v in tm.items()}
    tm = {k: v for k, v in tm.items() if k not in src or valid(k, v, lang)}
    lock = threading.Lock()
    for rnd in range(args.rounds):
        todo = [s for s in src if s not in tm]
        if not todo or meter.over:
            break
        # Hafif modelin ilk turda beceremediği metinler güçlü modele gider
        model = LITE if lang["code"] in MAJOR and rnd < 1 and len(todo) > len(src) * 0.2 else FLASH
        size = [args.batch, 60, 25, 10, 4][min(rnd, 4)]
        futures = [pool.submit(ask, args, meter, lang, model, todo[i:i + size], src) for i in range(0, len(todo), size)]
        for n, f in enumerate(cf.as_completed(futures)):
            got = f.result()
            with lock:
                tm.update(got)
                if n % 20 == 19:
                    save(path, tm)
        save(path, tm)
    left = sum(1 for s in src if s not in tm)
    print("%s %s: kalan %d/%d, harcanan %.2f $, kuyruk dolu: %s" % (time.strftime("%H:%M"), lang["code"], left, len(src), meter.spent, dict(BUSY)), flush=True)
    return left


def save(path, tm):
    json.dump(tm, open(path + ".tmp", "w", encoding="utf8"), ensure_ascii=False)
    os.replace(path + ".tmp", path)


def write(args, lang, src):
    """Tam dilin dosyaları. Modelin hiç çeviremediği birkaç metin (en çok %0,5) İngilizce kalır."""
    path = os.path.join(args.tm, lang["code"] + ".json")
    if not os.path.exists(path):
        return False
    tm = {k: tidy(lang, v) for k, v in json.load(open(path, encoding="utf8")).items()}
    tm = {k: v for k, v in tm.items() if valid(k, v, lang)}
    left = [s for s in src if s not in tm]
    if len(left) > len(src) * 0.005:
        return False

    def t(s):
        return clean(tm.get(s, s))
    d = G.values_dir(lang)
    os.makedirs(d, exist_ok=True)
    with open(os.path.join(d, "strings.xml"), "w", encoding="utf8") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n<!-- v66 tools/i18n/translate.py yazar (%s); elle düzenlemeyin -->\n<resources>\n' % lang["english"])
        for k, v in xml_strings(os.path.join(G.RES, "values")).items():
            f.write('    <string name="%s">%s</string>\n' % (k, lang["code"] if k == "v59_lang_marker" else esc(t(v))))
        f.write("</resources>\n")
    with open(os.path.join(G.TSV, lang["code"] + ".tsv"), "w", encoding="utf8") as f:
        f.write("".join("%s\t%s\n" % (k, t(v)) for k, v in tsv("en").items()))
    os.makedirs(os.path.join(G.H, "ios"), exist_ok=True)
    json.dump({k: t(v) for k, v in ios_strings("en").items()}, open(os.path.join(G.H, "ios", lang["code"] + ".json"), "w", encoding="utf8"),
              ensure_ascii=False, indent=0, sort_keys=True)
    return True


def main():
    a = argparse.ArgumentParser()
    a.add_argument("--project", default="dg-cevirri")
    a.add_argument("--tm", required=True)
    a.add_argument("--only", default="")
    a.add_argument("--parallel", type=int, default=60)
    a.add_argument("--at-once", type=int, default=8)
    a.add_argument("--batch", type=int, default=120)
    a.add_argument("--rounds", type=int, default=5)
    a.add_argument("--budget", type=float, default=58)
    a.add_argument("--write", action="store_true", help="çeviri yapmadan tam dilleri dosyalara yazar")
    args = a.parse_args()
    os.makedirs(args.tm, exist_ok=True)
    src = units()
    only = set(filter(None, args.only.split(",")))
    langs = [l for l in G.catalog() if l["code"] not in {"tr", "en", "zh", "ja", "ru", "ko", "hi", "kk", "ar"} and (not only or l["code"] in only)]
    if args.write:
        done = [l["code"] for l in langs if write(args, l, src)]
        print("yazıldı: %d dil" % len(done))
        return
    meter = Meter(os.path.join(args.tm, "_harcama.json"), args.budget)
    print("%d metin, %d dil, harcanan %.2f $, sınır %.0f $" % (len(src), len(langs), meter.spent, args.budget), flush=True)

    def group(items, parallel, at_once):
        with cf.ThreadPoolExecutor(parallel) as pool, cf.ThreadPoolExecutor(at_once) as outer:
            return list(outer.map(lambda l: language(args, meter, pool, l, src), items))
    # İki modelin kotası ayrı: büyük diller (hafif model) ve az kaynaklılar (güçlü model) aynı anda, kendi hızlarında
    with cf.ThreadPoolExecutor(2) as both:
        major = both.submit(group, [l for l in langs if l["code"] in MAJOR], args.parallel, args.at_once)
        minor = both.submit(group, [l for l in langs if l["code"] not in MAJOR], args.parallel, args.at_once)
        left = major.result() + minor.result()
    print("bitti: tam %d/%d dil, %d istek (%d esnek kuyrukta), %.2f $" % (sum(1 for x in left if x == 0), len(langs), meter.calls, meter.flex, meter.spent))
    if meter.over:
        print("BÜTÇE SINIRI: durduruldu")
        sys.exit(2)


if __name__ == "__main__":
    main()
