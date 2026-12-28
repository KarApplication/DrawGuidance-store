#!/bin/bash
# Derlemede Apple'ın barındırdığı dil paketlerini açar (CI, xcodegen'den önce): Info.plist anahtarları ve uygulama grubu.
# Ardından `DG_APPLE_PACKS=true xcodegen generate`.
set -euo pipefail
cd "$(dirname "$0")/../.."
P=DrawGuidance/Resources/Info.plist; E=DrawGuidance/Resources/DrawGuidance.entitlements; B=/usr/libexec/PlistBuddy; G=group.com.karapp.drawguidance
$B -c "Print :BAHasManagedAssetPacks" "$P" >/dev/null 2>&1 && exit 0
$B -c "Add :BAHasManagedAssetPacks bool true" -c "Add :BAUsesAppleHosting bool true" -c "Add :BAAppGroupID string $G" "$P"
$B -c "Add :com.apple.security.application-groups array" -c "Add :com.apple.security.application-groups:0 string $G" "$E"
