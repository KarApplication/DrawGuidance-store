#!/usr/bin/env bash
# Derlenen exe'yi Qt DLL'leri ve MinGW çalışma zamanıyla birlikte çalıştırılabilir bir klasöre koyar.
# Kullanım: tools/paketle.sh <exe> <winqt klasörü> <çıkış klasörü>
set -euo pipefail
EXE=$1; W=$2; OUT=$3
mkdir -p "$OUT"/{platforms,imageformats,iconengines,styles}
cp "$EXE" "$OUT/"
cp "$W"/bin/Qt6{Core,Gui,Widgets,Svg}.dll "$OUT/"
cp "$W"/{libstdc++-6,libgcc_s_seh-1,libwinpthread-1}.dll "$OUT/"
cp "$W"/plugins/platforms/qwindows.dll "$OUT/platforms/"
cp "$W"/plugins/imageformats/{qsvg,qjpeg,qico,qgif}.dll "$OUT/imageformats/"
cp "$W"/plugins/iconengines/qsvgicon.dll "$OUT/iconengines/"
cp "$W"/plugins/styles/qmodernwindowsstyle.dll "$OUT/styles/"
echo "Paket: $OUT"
