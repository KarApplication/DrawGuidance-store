import json, re, sys
sys.path.insert(0,'/home/claude/i18n')
from norm import *
d=json.load(open('/home/claude/i18n/mobile_dict.json'))
idx={}
for k,v in d.items():
    for kk in keys(k): idx.setdefault(kk,v)
    idx.setdefault(templ(k),v)
strs=json.load(open('/home/claude/i18n/desktop_strings.json'))
strs=[s for s in strs if not re.match(r'^-?\d*[a-z0-9]*-[a-z0-9-]+$', s) and not re.match(r'^[-\d]', s.strip()) or ' ' in s]
need=set()
def resolve(s):
    for k in keys(s):
        if k in idx: return True
    if templ(s) in idx: return True
    return False
for s in strs:
    if resolve(s): continue
    segs=[x for x in SEP.split(s) if x.strip()]
    if len(segs)>1:
        for g in segs:
            g=g.strip()
            if re.search(r'[A-Za-zÇĞİÖŞÜçğıöşü]', g) and not resolve(g):
                need.add(templ(g) if re.search(r'\d',g) else g)
    else:
        need.add(templ(s) if re.search(r'\d',s) else s)
need=sorted(x for x in need if re.search(r'[A-Za-zÇĞİÖŞÜçğıöşü]{2,}', x))
json.dump(need, open('/home/claude/i18n/need.json','w'), ensure_ascii=False, indent=0)
print(len(need), sum(len(x) for x in need))
