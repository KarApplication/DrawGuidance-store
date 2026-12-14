# Masaüstü (Windows) — devir notu

Son güncelleme: 14 Aralık 2026 (gece) · dal: `claude/masaustu-prototip` · repo: `KarApplication/DrawGuidance-store`

## Durum

| Adım | Durum |
|---|---|
| Plan ve kütüphane araştırması (C17 çekirdek, C++20 arayüz, Qt 6.12 LTS Widgets) | Tamam (Claude Doc + `claude/masaustu-windows-plan.md`) |
| Kararlar: yalnız yerel ağ eşitleme/yayın, ayrı masaüstü Premium, reklamsız, Windows 10 desteği, NSIS kurulum, abonelik altyapısı yazılır ama kapalı (iyzico/Stripe), Premium özellikler "Yakında" | Tamam |
| Arayüz prototipi (`desktop/prototip`): bütün ana ekranlar, 5 tuval türü, paneller, 3B ekranı | Tamam, gerçek Windows'ta (GitHub Actions windows-latest) açılıp ekran görüntüsü alındı |
| Prototip 2. tur (Ahmet'in 13 maddesi): temalı pencere, üst menü, genişleyen kareler, sekmeli Ayarlar penceresi, araç çubuğu menüleri, taşınabilir paneller, yer tutucu pencere/alt paneller, 3B ortak düzen, Premium hepsi açık, giriş seçenekleri kaldırıldı | Tamam |
| Prototip 3. tur: başlık düzeni, mod seçici solda / paneller sağda, moda göre araç çubuğu, türe göre sekmeli Yeni tuval, sekmeli ve dört görünümlü listeler, panellerin çakışmaması, 9 dil | Tamam (makine çevirileri gözden geçirilecek) |
| Mobil başvuru görüntüleri: Robolectric (`DesktopRefShotsTest`) + emülatör iş akışı (`android-yatay-goruntu.yml`) | Tamam (Robolectric tablet yatay, 44 görüntü) |

## Sıradaki

1. Ahmet prototipi dener; görünüm ve akış düzeltmeleri.
2. K1: C17 `dg_core` iskeleti (bellek, dosya, CNG, SQLite) ve CMake düzeni (`desktop/core`, `desktop/app`).
3. K2: D3D11 çizim yüzeyi + WM_POINTER/Ink girişi; prototipteki `CanvasView` yerine gerçek tuval.

## Notlar

- Repo adı `DrawGuidance-magaza` → `DrawGuidance-store` (organizasyon aktarımından sonra yeniden adlandırıldı).
- Bulut ortamında Maven Central 429 verebiliyor: Gradle için `DG_MAVEN_MIRROR`, Robolectric için `-ProboRepo` ile
  `https://maven-central.storage-download.googleapis.com/maven2/` kullanılır.
- Qt 6.12.1 Windows arşivleri `aqt` ile listelenemiyor (yeni depo düzeni); `desktop/prototip/tools/qt-indir.sh` doğrudan indirir.
- Kod imzalama (OV sertifika) K12'den önce alınmalı; iyzico üye işyeri hesabı abonelik açılırken.
