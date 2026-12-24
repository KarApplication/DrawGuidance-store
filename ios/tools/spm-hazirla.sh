#!/bin/bash
# Swift paketlerini build/spm altına indirir (GitHub Actions); derlemeler aynı klasörü kullanır
# (-clonedSourcePackagesDirPath build/spm), böylece paketler bir kez iner.
#
# ironSource ikili paketlerini raw.githubusercontent.com'dan verir; bu adres Actions makinelerini sık sık 429 ile geri çevirir
# ve beklemek yetmez. Reddedilen dosya GitHub API'sinden (oturumlu, ayrı sınır; olmazsa git ile) alınıp SwiftPM önbelleğine konur; SwiftPM
# dosyayı oradan okur ve sağlama toplamını (checksum) yine kendisi doğrular.
set -u
CACHE="$HOME/Library/Caches/org.swift.swiftpm/artifacts"
LOG=build/spm.log
mkdir -p build "$CACHE"

# Yalnız istenen dosyayı git ile alır (API 100 MB üstünü vermez)
from_git() {
  local d; d=$(mktemp -d)
  git clone -q --depth 1 --filter=blob:none --no-checkout -b "$2" "https://github.com/$1.git" "$d" && git -C "$d" show "HEAD:$3" > "$4"
}

for i in 1 2 3 4 5 6 7 8; do
  if xcodebuild -resolvePackageDependencies -project DrawGuidance.xcodeproj -scheme DrawGuidance -clonedSourcePackagesDirPath build/spm > "$LOG" 2>&1; then
    echo "Paketler hazır ($i. deneme)"; exit 0
  fi
  grep -E "failed|error" "$LOG" | sort -u | tail -4
  seeded=0
  for url in $(grep -oE "https://raw\.githubusercontent\.com/[^' ]+\.zip" "$LOG" | sort -u); do
    key=$(printf %s "$url" | sed 's/[^A-Za-z0-9_]/_/g')
    [ -s "$CACHE/$key" ] && continue
    IFS=/ read -r _ _ _ owner repo ref path <<< "$url"
    if curl -fsSL --retry 3 -H "Authorization: Bearer $GH_TOKEN" -H "Accept: application/vnd.github.raw+json" \
        "https://api.github.com/repos/$owner/$repo/contents/$path?ref=$ref" -o "$CACHE/$key.part" || from_git "$owner/$repo" "$ref" "$path" "$CACHE/$key.part"; then
      mv "$CACHE/$key.part" "$CACHE/$key"; seeded=1; echo "Önbelleğe alındı: $path"
    fi
  done
  [ $seeded = 1 ] || sleep $((i * 30))
done
ls -la "$CACHE" | head -20
exit 1
