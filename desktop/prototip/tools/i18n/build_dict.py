import os, re, json, glob, html
import xml.etree.ElementTree as ET
RES='/home/claude/drawguidance-magaza/android/app/src/main/res'
LANGS=['en','ar','hi','ja','kk','ko','ru','zh']
def clean(s):
    if s is None: return ''
    s=s.strip()
    if len(s)>=2 and s[0]=='"' and s[-1]=='"': s=s[1:-1]
    s=s.replace("\\'", "'").replace('\\"','"').replace('\\n','\n').replace('\\@','@').replace('\\?','?')
    s=re.sub(r'%(\d)\$[sd]', r'%\1', s)
    return s
def load(d):
    m={}
    for f in glob.glob(os.path.join(RES,d,'*.xml')):
        try: root=ET.parse(f).getroot()
        except Exception: continue
        for e in root.findall('string'):
            txt=''.join(e.itertext())
            m[e.get('name')]=clean(txt)
    return m
tr=load('values')
dicts={l:load('values-'+l) for l in LANGS}
out={}
for k,v in tr.items():
    if not v: continue
    row={}
    for l in LANGS:
        if k in dicts[l] and dicts[l][k]: row[l]=dicts[l][k]
    if len(row)==len(LANGS) and v not in out: out[v]=row
json.dump(out, open('/home/claude/i18n/mobile_dict.json','w'), ensure_ascii=False)
print(len(tr), len(out))
