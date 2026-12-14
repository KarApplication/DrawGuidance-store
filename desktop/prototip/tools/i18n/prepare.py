import json, re, sys
sys.path.insert(0,'/home/claude/i18n')
from norm import templ
need=json.load(open('/home/claude/i18n/need.json'))
strs=json.load(open('/home/claude/i18n/desktop_strings.json'))
orig={}
for s in strs:
    t=s.strip()
    for c in [t]+[x.strip() for x in re.split(r'\s+[·●—›|]\s+|\n', t)]:
        orig.setdefault(templ(c), c)
skip=re.compile(r'(\.h$|^<svg|\.(pdf|png|mp\d|svg)$|^(PNG|JPEG|PSD|TIFF|WebP|Windows Ink|Wintab|English|Deutsch|Español|Français|Türkçe|Torus|Venn|Cornell)$|güvende|Newton|^%%)')
items=[]
for k in need:
    k=k.replace('%%','%')
    if skip.search(k) or '\n' in k: continue
    src=orig.get(k, k)
    if '%1B' in k: k=k.replace('%1B','3B'); src=src if '3B' in src else k
    items.append({'key':k,'src':src.strip()})
json.dump(items, open('/home/claude/i18n/items.json','w'), ensure_ascii=False, indent=0)
print(len(items))
