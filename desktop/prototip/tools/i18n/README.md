# Çeviri araçları

Sıra: `build_dict.py` (mobil strings.xml → mobile_dict.json) → `extract.py` (masaüstü metinleri) → `coverage.py`
(çevrilmesi gerekenler) → `prepare.py` (items.json) → İngilizce elle: `en_manual.txt` → `nllb.py`
(İngilizceden ar, hi, ja, kk, ko, ru, zh; facebook/nllb-200-distilled-600M) → `fixes.json` (elle düzeltmeler) →
`merge.py` (resources/i18n/<dil>.json). Betiklerdeki yollar bulut çalışma alanına göredir.
Makine çevirileri (öteki 7 dil) ana dili konuşan biri tarafından gözden geçirilmelidir.
