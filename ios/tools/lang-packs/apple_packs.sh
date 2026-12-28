#!/bin/bash
# Dil paketlerinden Apple varlık paketleri (.aar) üretir ve istenirse App Store Connect'e yükler (macOS, Xcode 27).
# Paket bildirimi: kurulumda iner (essential) ve dile bağlıdır (language) — iOS 27 yalnız kullanıcının dilini indirir.
#
# Kullanım: apple_packs.sh <paket klasörü> <çıkış> [--upload]
# --upload için: APP_APPLE_ID, ASC_KEY_ID, ASC_ISSUER_ID, ASC_KEY_PATH
# Apple sınırı: uygulama başına en çok 200 paket.
set -euo pipefail
IN=$(cd "$1" && pwd); mkdir -p "$2"; OUT=$(cd "$2" && pwd); HERE=$(cd "$(dirname "$0")" && pwd)
rm -rf "$OUT/src"; mkdir -p "$OUT/src/lang"
python3 - "$IN" "$OUT" "$HERE/../../../tools/i18n/languages.json" "$HERE/../../DrawGuidance/Resources/Lang/packs.json" <<'PY'
import json, os, shutil, sys
src, out, cat, idx = sys.argv[1:]
packs = json.load(open(idx, encoding="utf8"))["packs"]
langs = {l["ios"]: l for l in json.load(open(cat, encoding="utf8"))["languages"]}
assert len(packs) <= 200, "Apple uygulama başına en çok 200 paket kabul eder"
for name, p in packs.items():
    shutil.copy(os.path.join(src, "%s-%s.dglang" % (name, p["sha"][:12])), os.path.join(out, "src", "lang", name + ".dglang"))
    json.dump({"assetPackID": "lang-" + name, "language": langs[name]["tag"], "platforms": ["iOS"],
               "downloadPolicy": {"essential": {"installationEventTypes": ["firstInstallation", "subsequentUpdate"]}},
               "fileSelectors": [{"file": "lang/%s.dglang" % name}]}, open(os.path.join(out, "src", name + ".json"), "w"))
print(len(packs), "paket")
PY
cd "$OUT/src"
for f in *.json; do n=${f%.json}; xcrun ba-package "$f" -o "$OUT/lang-$n.aar" > "$OUT/$n.log" 2>&1 || { echo "::error::$n paketlenemedi"; cat "$OUT/$n.log"; exit 1; }; done
ls "$OUT"/*.aar | wc -l
[ "${3:-}" = "--upload" ] || exit 0
FAIL=0
for a in "$OUT"/*.aar; do
  xcrun altool --upload-asset-pack "$a" --apple-id "$APP_APPLE_ID" --apiKey "$ASC_KEY_ID" --apiIssuer "$ASC_ISSUER_ID" --p8-file-path "$ASC_KEY_PATH" \
    > "$a.log" 2>&1 && echo "yüklendi: $(basename "$a")" || { echo "::warning::$(basename "$a") yüklenemedi"; tail -5 "$a.log"; FAIL=$((FAIL + 1)); }
done
[ "$FAIL" = 0 ] || { echo "::error::$FAIL paket yüklenemedi"; exit 1; }
