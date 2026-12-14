import json, re, sys
sys.path.insert(0,'/home/claude/i18n')
from norm import templ
LANGS=['en','ar','hi','ja','kk','ko','ru','zh']
mob=json.load(open('/home/claude/i18n/mobile_dict.json'))
items=json.load(open('/home/claude/i18n/items.json'))
nl=json.load(open('/home/claude/i18n/nllb_en_out.json'))
nl['en']=json.load(open('/home/claude/i18n/en_list.json'))
enl=nl['en']
try: fixes=json.load(open('/home/claude/i18n/fixes.json'))
except Exception: fixes={}
NUM=re.compile(r'\d+(?:[.,]\d+)?')
def placeholders(v):
    n=[0]
    def rep(m):
        n[0]+=1; return '%'+str(n[0])
    return re.sub(r'%[sd]', rep, v)
def retempl(src, out):
    nums=NUM.findall(src)
    for i,n in enumerate(nums,1):
        # en uzun eşleşmeyi bul ve yalnız bir kez değiştir
        m=re.search(r'(?<![\d%])'+re.escape(n)+r'(?!\d)', out)
        if m: out=out[:m.start()]+'%'+str(i)+out[m.end():]
        else:
            # Doğu Arap rakamları vb.: dokunma
            pass
    return out
for L in LANGS:
    d={}
    for k,row in mob.items():
        v=placeholders(row[L]); kk=placeholders(k)
        d.setdefault(kk, v)
        if NUM.search(kk) and '%' not in kk:
            kn=NUM.findall(kk); vn=NUM.findall(v)
            if len(kn)==len(vn) and kn==vn:
                t=templ(kk); tv=v
                for i,n in enumerate(vn,1): tv=re.sub(r'(?<![\d%])'+re.escape(n)+r'(?!\d)', '%'+str(i), tv, count=1)
                d.setdefault(t, tv)
    res=nl.get(L, [])
    for i,it in enumerate(items):
        if i>=len(res): break
        out=res[i].strip()
        key=it['key']
        src_en=enl[i]
        if L!='en':
            if '%' in key:
                out=retempl(it['src'], out)
                if '%1' not in out and not NUM.findall(it['src']):
                    out=re.sub(r'(?<![\d%])1(?!\d)', '%1', out, count=1)
            # noktalama kaynağa uysun
            if src_en.endswith('…'):
                out=re.sub(r'(\.\.\.|…|\.|。|।)$','',out).rstrip()+'…'
            elif not re.search(r'[.!?。]$', src_en):
                out=re.sub(r'[.。।]$','',out).rstrip()
            if src_en.startswith('· ') and not out.startswith('·'): out='· '+out.lstrip('·').strip()
            if src_en[:1].islower() and out[:1].isupper() and L in ('ru','kk'): out=out[0].lower()+out[1:]
        if L in fixes and key in fixes[L]: out=fixes[L][key]
        d[key]=out
    # elle düzeltmeler (yeni anahtarlar da)
    for k,v in fixes.get(L,{}).items(): d[k]=v
    json.dump(d, open(f'/home/claude/proto/resources/i18n/{L}.json','w'), ensure_ascii=False, separators=(',',':'))
    print(L, len(d))
