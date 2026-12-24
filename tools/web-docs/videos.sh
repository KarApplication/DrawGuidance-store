#!/bin/bash
# Eğitim karelerinden web videoları: videos.sh <kare klasörü (DG_DOCS_VIDEO çıktısı)> <yakalama klasörü>
set -e
for d in "$1"/tutorials/*/*/; do
  g=$(basename "$d"); l=$(basename "$(dirname "$d")"); out="$2/video/$l"; mkdir -p "$out"
  [ -f "$d/f00000.jpg" ] || continue
  ffmpeg -loglevel error -y -framerate 10 -i "$d/f%05d.jpg" -vf "scale=540:-2:flags=area,tpad=stop_mode=clone:stop_duration=1.5,format=yuv420p" -r 20 -c:v libx264 -preset slow -crf 27 -movflags +faststart "$out/$g.mp4"
  ffprobe -v error -show_entries format=duration -of csv=p=0 "$out/$g.mp4" > "$out/$g.txt"
done
