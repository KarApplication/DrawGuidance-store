#!/usr/bin/env bash
# Belge videolarına altyazıyı videonun altındaki şeride işler (Google Drive oynatıcısı dış altyazı dosyası almaz).
# Kullanım: altyazi.sh <video klasörü: dil/ad.mp4> <vtt klasörü: dil-ad.vtt> <çıktı klasörü>
# Yazı tipleri (Inter, Noto Sans Arabic / Devanagari / SC / JP / KR) sistemde kurulu olmalı. Bitmiş dosya yeniden yapılmaz.
set -eu
in=$1 vtt=$2 out=$3
for f in "$in"/*/*.mp4; do
  l=$(basename "$(dirname "$f")") n=$(basename "$f" .mp4)
  o="$out/$l/$n.mp4"; [ -s "$o" ] && continue
  mkdir -p "$out/$l"
  case $l in ar) font="Noto Sans Arabic,46";; hi) font="Noto Sans Devanagari,44";; zh) font="Noto Sans SC,38";; ja) font="Noto Sans JP,38";; ko) font="Noto Sans KR,38";; *) font="Inter,31";; esac
  IFS=, read -r w h < <(ffprobe -v error -select_streams v -show_entries stream=width,height -of csv=p=0 "$f")
  t=$(((h + 122 * w / 810) / 2 * 2))
  python3 - "$vtt/$l-$n.vtt" "$out/$l/$n.ass" "$font" "$t" "$w" <<'P'
import html, re, sys
src, dst, font, h, w = sys.argv[1:]; k = int(w) / 810
font = f"{font.rsplit(',', 1)[0]},{round(float(font.rsplit(',', 1)[1]) * k)}"
def ass(t):  # 00:00:01.234 -> 0:00:01.23
    return t[1:-1]
rows = re.findall(r"(\d\d:\d\d:\d\d\.\d{3}) --> (\d\d:\d\d:\d\d\.\d{3})\n(.+)", open(src, encoding="utf-8").read())
with open(dst, "w", encoding="utf-8") as f:
    f.write(f"""[Script Info]
ScriptType: v4.00+
PlayResX: {w}
PlayResY: {h}
WrapStyle: 0

[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: D,{font},&H00FFFFFF,&H00FFFFFF,&H00000000,&H00000000,0,0,0,0,100,100,0,0,1,0,0,5,{round(30 * k)},{round(30 * k)},0,-1

[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
""")
    for a, b, s in rows:
        f.write(f"Dialogue: 0,{ass(a)},{ass(b)},D,,0,0,0,,{{\\pos({int(w) // 2},{int(h) - round(61 * k)})}}{html.unescape(s)}\n")
P
  nice -n 19 ffmpeg -v error -y -i "$f" -vf "pad=iw:$t:0:0:color=0x1D1B2E,ass=$out/$l/$n.ass" -c:v libx264 -preset veryfast -crf 24 -pix_fmt yuv420p -c:a copy -movflags +faststart "$out/$l/$n.tmp.mp4"
  mv "$out/$l/$n.tmp.mp4" "$o"
done
