#!/usr/bin/env bash
# Qt 6.12.1'i indirir: Windows MinGW kopyası (qtbase, qtsvg, MinGW 15.1 çalışma zamanı) ve Linux araç kopyası.
# aqt yeni depo düzenini okuyamadığı için Windows arşivleri download.qt.io'dan doğrudan alınır.
# Kullanım: tools/qt-indir.sh <hedef klasör>
set -euo pipefail
OUT=${1:?hedef klasör}
mkdir -p "$OUT/arsiv" "$OUT/winqt"
B=https://download.qt.io/online/qtsdkrepository/windows_x86/desktop/qt6_6121/qt6_6121_mingw/qt.qt6.6121.win64_mingw/6.12.1-0-202611180427
for a in qtbase qtsvg; do
  curl -sSfL -o "$OUT/arsiv/$a.7z" "${B}${a}-Windows-Windows_11_24H2-Mingw-Windows-Windows_11_24H2-X86_64.7z"
done
curl -sSfL -o "$OUT/arsiv/runtime.7z" "${B}x86_64-15.1.0-release-posix-seh-msvcrt-rt_v12-rev0-runtime.7z"
for f in "$OUT"/arsiv/*.7z; do 7z x -y -o"$OUT/winqt" "$f" >/dev/null; done
aqt install-qt linux desktop 6.12.1 linux_gcc_64 -O "$OUT/host" -m qtimageformats >/dev/null 2>&1 \
  || aqt install-qt linux desktop 6.12.1 linux_gcc_64 -O "$OUT/host"
echo "Qt hazır: $OUT/winqt (Windows), $OUT/host/6.12.1/gcc_64 (araçlar)"
