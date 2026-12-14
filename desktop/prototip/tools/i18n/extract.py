import re, json, glob
src=glob.glob('/home/claude/proto/src/*.cpp')
lit=re.compile(r'"((?:[^"\\\n]|\\.)*)"')
skip=re.compile(r'(QPushButton|QToolButton|QScrollArea|QLineEdit|QMenu|QSlider|QComboBox|QToolTip|QScrollBar|QLabel|background|border|#[0-9A-Fa-f]{3,8}|px;|qlineargradient|:/|\.png|\.svg$|^[a-z0-9_]+$|^%[0-9]$|^\s*$|Ctrl\+|^F[0-9]+$|^[\[\]]$|^Del$|Segoe|Noto Sans|DejaVu|Fusion|^--|DrawGuidance$|KarApplication)')
found=[]
for f in src:
    t=open(f,encoding='utf-8').read()
    t=re.sub(r'//[^\n]*','',t)
    for m in lit.finditer(t):
        s=m.group(1)
        if skip.search(s): continue
        if not re.search(r'[A-Za-zÇĞİÖŞÜçğıöşü]', s): continue
        if re.fullmatch(r'[a-z_.]+', s): continue
        s=s.encode('utf-8').decode('unicode_escape').encode('latin-1').decode('utf-8') if '\\' in s else s
        found.append(s)
uniq=sorted(set(found))
d=json.load(open('/home/claude/i18n/mobile_dict.json'))
miss=[s for s in uniq if s not in d]
json.dump(uniq, open('/home/claude/i18n/desktop_strings.json','w'), ensure_ascii=False, indent=0)
json.dump(miss, open('/home/claude/i18n/missing.json','w'), ensure_ascii=False, indent=0)
print(len(uniq), len(uniq)-len(miss), len(miss))
