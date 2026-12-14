import json, re, sys, torch, time
from transformers import AutoTokenizer, AutoModelForSeq2SeqLM
torch.set_num_threads(2)
M='/home/claude/nllb/model'
tok=AutoTokenizer.from_pretrained(M, src_lang='eng_Latn')
model=AutoModelForSeq2SeqLM.from_pretrained(M).eval()
items=json.load(open('/home/claude/i18n/items.json'))
langs={'ar':'arb_Arab','hi':'hin_Deva','ja':'jpn_Jpan','kk':'kaz_Cyrl','ko':'kor_Hang','ru':'rus_Cyrl','zh':'zho_Hans'}
out={}
try: out=json.load(open('/home/claude/i18n/nllb_en_out.json'))
except Exception: pass
srcs=json.load(open('/home/claude/i18n/en_filled.json'))
for code,nl in langs.items():
    if code in out and len(out[code])==len(srcs): continue
    res=[]
    t0=time.time()
    for i in range(0,len(srcs),24):
        batch=srcs[i:i+24]
        enc=tok(batch, return_tensors='pt', padding=True, truncation=True, max_length=96)
        with torch.no_grad():
            gen=model.generate(**enc, forced_bos_token_id=tok.convert_tokens_to_ids(nl), num_beams=2, max_new_tokens=96)
        res+=tok.batch_decode(gen, skip_special_tokens=True)
    out[code]=res
    json.dump(out, open('/home/claude/i18n/nllb_en_out.json','w'), ensure_ascii=False)
    print(code, round(time.time()-t0), flush=True)
print('NLLBDONE', flush=True)
