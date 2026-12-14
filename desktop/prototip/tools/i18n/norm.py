import re, json
def lower_tr(s): return s.replace('I','ı').replace('İ','i').lower()
SEP=re.compile(r'\s+[·●—]\s+|\s{2,}●\s{2,}')
def templ(s):
    n=[0]
    def rep(m):
        n[0]+=1; return '%'+str(n[0])
    return re.sub(r'\d+(?:[.,]\d+)?', rep, s)
def keys(s):
    t=s.strip()
    base=[t, t.rstrip('…').rstrip(), t.rstrip(':')]
    out=[]
    for b in base:
        out+= [b, lower_tr(b)]
    return out
