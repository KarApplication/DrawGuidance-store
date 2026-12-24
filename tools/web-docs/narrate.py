#!/usr/bin/env python3
"""Belge videolarına 8 dilde sesli anlatım (Google Cloud Text-to-Speech, Chirp 3 HD). build.py'den sonra çalışır.
narrate.py <web klasörü> <yakalama klasörü> <ses önbelleği>   (DG_TTS_TOKEN: erişim belirteci, DG_TTS_PROJECT: proje)

Üstteki şeritte adımın adı ve kullanılan araçlar görünür, o anda kullanılan araç renklidir (usage.py). Her adımın başlığı,
araçları ve metni okunur; söz bitmeden sonraki adıma geçilmez (adımın son karesi bekler). Zamanlar dile göre
docs.json'a yazılır (`voice`), site altyazıyı bunlardan üretir. Aynı metin yeniden seslendirilmez (önbellek).
"""
import base64, hashlib, json, os, subprocess, sys, threading, time, urllib.error, urllib.request
from concurrent.futures import ThreadPoolExecutor
import usage

web, cap, cache = sys.argv[1:4]; os.makedirs(cache, exist_ok=True)
VOICE = 'Aoede'
CODE = {'tr': 'tr-TR', 'en': 'en-US', 'zh': 'cmn-CN', 'ja': 'ja-JP', 'ko': 'ko-KR', 'ru': 'ru-RU', 'ar': 'ar-XA', 'hi': 'hi-IN'}
GAP, TAIL, LEAD = .45, 1.6, .15
DOCS = os.path.join(web, 'src/content/docs/docs.json')
data = json.load(open(DOCS, encoding='utf8'))


def run(*a): return subprocess.run(a, check=True, capture_output=True, text=True).stdout


def say(lang, text):
    """Metnin sesi (24 kHz wav) ve süresi."""
    f = os.path.join(cache, hashlib.sha1(f'{VOICE}|{lang}|{text}'.encode()).hexdigest() + '.wav'); tmp = f'{f}.{threading.get_ident()}'
    if not os.path.exists(f):
        body = json.dumps({'input': {'text': text}, 'voice': {'languageCode': CODE[lang], 'name': f'{CODE[lang]}-Chirp3-HD-{VOICE}'}, 'audioConfig': {'audioEncoding': 'LINEAR16', 'sampleRateHertz': 24000}}).encode()
        for n in range(6):
            try:
                r = urllib.request.Request('https://texttospeech.googleapis.com/v1/text:synthesize', body, {'Authorization': 'Bearer ' + os.environ['DG_TTS_TOKEN'], 'x-goog-user-project': os.environ['DG_TTS_PROJECT'], 'Content-Type': 'application/json'})
                raw = base64.b64decode(json.load(urllib.request.urlopen(r, timeout=60))['audioContent']); break
            except urllib.error.HTTPError as e:
                if e.code not in (429, 500, 503) or n == 5: sys.exit(f'{lang} {e.code} {e.read()[:300]}')
                time.sleep(4 * (n + 1))
        open(tmp, 'wb').write(raw)
        # baştaki ve sondaki sessizlik kırpılır, ses düzeyi eşitlenir
        run('ffmpeg', '-loglevel', 'error', '-y', '-i', tmp, '-af', 'silenceremove=start_periods=1:start_threshold=-50dB,areverse,silenceremove=start_periods=1:start_threshold=-50dB,areverse,loudnorm=I=-17:TP=-2', '-ar', '24000', '-ac', '1', tmp + '.wav')
        os.replace(tmp + '.wav', f); os.remove(tmp)
    return f, float(run('ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', f))


def spoken(step, lang):
    t, s = step['title'][lang].strip(), step['text'][lang].strip()
    dot = '。' if lang in ('zh', 'ja') else '।' if lang == 'hi' else '.'
    use = step['use'][lang] + ' ' if step.get('use') else ''
    return use + s if s.startswith(t) else f'{t}{dot} {use}{s}'


def base(e):
    """Videonun dili → (sessiz video, adımların saniyesi, süresi)."""
    out = {}
    for l in ('tr', 'en'):
        for folder, name, fps in ((os.path.join(cap, 'showcase', l), None, 20), (os.path.join(cap, 'video', l), e['video'], 10)):
            for n in ([name] if name else [e['video'], 'template-' + e['video'].replace('-', '_')]):
                f = os.path.join(folder, n + '.mp4')
                if not os.path.exists(f): continue
                m = os.path.join(folder, n, 'marks.tsv') if fps == 20 else os.path.join(os.environ.get('DG_FRAMES', '/tmp/docsv'), 'tutorials', l, n, 'marks.tsv')
                at = [int(r.split('\t')[1]) / fps for r in open(m).read().split('\n') if r]
                out.setdefault(l, (f, at[-len(e['steps']):], float(run('ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', f))))
    return out


def bands(jobs):
    """Bütün şerit görüntüleri tek tarayıcı oturumunda: (dil, örnek, adım, etkin araçlar) → png."""
    todo = []
    for cid, e, lang, src, use in jobs:
        for n, (s, u) in enumerate(zip(e['steps'], use)):
            for on in {tuple(x[2]) for x in u['spans']}:
                todo.append({'file': band(e, lang, n, on), 'lang': lang, 'n': n + 1, 'of': len(e['steps']), 'title': s['title'][lang], 'tools': [{'name': name[lang], 'icon': icon, 'on': k in on} for k, (name, icon, _) in enumerate(u['tools'])]})
    p = os.path.join(cache, 'bands.json'); json.dump(todo, open(p, 'w', encoding='utf8'), ensure_ascii=False)
    run('node', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'band.cjs'), p)


def band(e, lang, n, on): return os.path.join(cache, 'band', f"{lang}-{e['video']}-{n}-{'_'.join(map(str, on)) or 'x'}.png")


def make(job):
    cid, e, lang, src, use = job; f, at, total = src.get('tr' if lang == 'tr' else 'en') or src['tr']
    assert len(at) == len(e['steps']), (e['id'], len(at), len(e['steps']))
    voices = [say(lang, spoken(s, lang)) for s in e['steps']]
    ends = at[1:] + [total]; at = [0.0] + at[1:]; start, slow, t = [], [], 0.0
    for i, (a, b) in enumerate(zip(at, ends)):
        need = LEAD + voices[i][1] + (GAP if i + 1 < len(at) else TAIL)
        start.append(t); slow.append(min(max(need / (b - a), 1), 1.9)); t += max(b - a, need)  # çizim söze yayılır, kalan süre son karede beklenir
    folder = os.path.join(web, 'public/docs', lang); os.makedirs(folder, exist_ok=True); out = os.path.join(folder, e['video'] + '.mp4')
    pts = ''
    for i in reversed(range(len(at))):
        run_at = f'{start[i]:.3f}+(T-{at[i]:.3f})*{slow[i]:.4f}'; pts = run_at if not pts else f'if(lt(T,{at[i + 1] - .001:.3f}),{run_at},{pts})'
    # araç şeridi: adımın her aralığı kendi süresince (söz uzarsa son aralık bekler)
    rows = []
    for i, u in enumerate(use):
        length, end = ends[i] - at[i], (start[i + 1] if i + 1 < len(at) else t)
        plan = min(u.get('seconds', length), length); lead = max(length - plan - .3, 0)  # çizim adımın başında kısa bir bekleme bırakır
        edge = [start[i]] + [start[i] + (lead + z * plan) * slow[i] for _, z, _ in u['spans'][:-1]] + [end]
        for k, (_, _, on) in enumerate(u['spans']): rows.append((band(e, lang, i, tuple(on)), max(edge[k + 1] - edge[k], .05)))
    strip = os.path.join(cache, 'band', f"{lang}-{e['video']}.txt")
    open(strip, 'w').write('ffconcat version 1.0\n' + ''.join(f"file '{p}'\nduration {d:.3f}\n" for p, d in rows) + f"file '{rows[-1][0]}'\n")
    args = ['ffmpeg', '-loglevel', 'error', '-y', '-i', f]
    for v, _ in voices: args += ['-i', v]
    args += ['-f', 'concat', '-safe', '0', '-i', strip]
    mix = ''.join(f'[{i + 1}:a]adelay={int((start[i] + LEAD) * 1000)}[a{i}];' for i in range(len(voices))) + ''.join(f'[a{i}]' for i in range(len(voices)))
    graph = f"[0:v]setpts='({pts})/TB',fps=20,tpad=stop_mode=clone:stop_duration=30,scale=810:-2:flags=lanczos,setsar=1,format=yuv420p[m];[{len(voices) + 1}:v]fps=20,setsar=1,format=yuv420p,tpad=stop_mode=clone:stop_duration=30[b];[b][m]vstack=shortest=1[v];{mix}amix=inputs={len(voices)}:normalize=0:duration=longest,apad[a]"
    args += ['-filter_complex', graph, '-map', '[v]', '-map', '[a]', '-t', f'{t:.3f}', '-c:v', 'libx264', '-preset', 'veryfast', '-crf', '28', '-g', '200', '-c:a', 'aac', '-b:a', '48k', '-ac', '1', '-movflags', '+faststart', out]
    # girdiler ve ayarlar aynıysa video yeniden üretilmez
    key = hashlib.sha1(json.dumps([args, rows, os.path.getmtime(f), [hashlib.sha1(open(p, 'rb').read()).hexdigest() for p in sorted({p for p, _ in rows})]]).encode()).hexdigest(); mark = os.path.join(cache, 'band', f"{lang}-{e['video']}.key")
    if not (os.path.exists(out) and os.path.exists(mark) and open(mark).read() == key + str(os.path.getsize(out))):
        r = subprocess.run(args, capture_output=True, text=True)
        if r.returncode: sys.exit(f"{e['id']} {lang}: {r.stderr[-600:]}")
        open(mark, 'w').write(key + str(os.path.getsize(out)))
    return e, lang, {'seconds': round(t, 2), 'at': [round(x, 2) for x in start], 'say': [round(LEAD + v[1], 2) for v in voices]}


only = set(filter(None, os.environ.get('DG_ONLY', '').split(',')))  # deneme: "tr:notes-cell"
from build import S, step_keys  # noqa: E402
os.makedirs(os.path.join(cache, 'band'), exist_ok=True)
jobs = []
for c in data['categories']:
    basics = next((e for e in c['examples'] if e['id'] == 'basics'), None)
    for e in c['examples']:
        use = usage.steps(c['id'], e, c['groups'], basics, S, step_keys(cap, e)); src = base(e)
        jobs += [(c['id'], e, l, src, use) for l in CODE if not only or f"{l}:{e['id']}" in only or f"{l}:{e['video']}" in only]
with ThreadPoolExecutor(6) as p: list(p.map(lambda x: say(*x), {(j[2], spoken(s, j[2])) for j in jobs for s in j[1]['steps']}))
bands(jobs)
with ThreadPoolExecutor(int(os.environ.get('DG_JOBS', 2))) as p:
    for e, lang, v in p.map(make, jobs):
        e.setdefault('voice', {})[lang] = v; e['captions'] = True; print(lang, e['video'], v['seconds'], flush=True)
        if 'frame' not in e:
            w, h = map(int, run('ffprobe', '-v', 'error', '-select_streams', 'v', '-show_entries', 'stream=width,height', '-of', 'csv=p=0', os.path.join(web, 'public/docs', lang, e['video'] + '.mp4')).strip().split(',')); e['frame'] = [w, h]
        if only: json.dump({'voice': v, 'frame': e['frame']}, open('/tmp/voice1.json', 'w'))
if not only: json.dump(data, open(DOCS, 'w', encoding='utf8'), ensure_ascii=False, separators=(',', ':'))
