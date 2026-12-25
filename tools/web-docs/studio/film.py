#!/usr/bin/env python3
"""Stüdyo çekimlerinden (V64StudioVideoTest kareleri) anlatımlı videolar: film.py <web klasörü> <ses önbelleği> [dil:örnek,…]

Kareler gerçek uygulamadan gelir; her söz (texts.txt), anlattığı aracın kullanıldığı kareyle aynı anda söylenir. Araç şeridinde o
anda elde olan araç renklidir (notes.tsv). Söz uzunsa görüntü yavaşlar ya da bekler, kısaysa hızlanır. Zamanlar docs.json'a yazılır
(`voice`: adımlar, `parts`: sözler); site altyazıyı bunlardan üretir.
Ortam: DG_TTS_TOKEN, DG_TTS_PROJECT, DG_FRAMES (/tmp/studio), DG_TAKES="örnek=en" (öteki dillerin çekimi).
"""
import base64, glob, hashlib, json, os, re, subprocess, sys, threading, time, urllib.error, urllib.request
from concurrent.futures import ThreadPoolExecutor
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__)); FRAMES = os.environ.get('DG_FRAMES', '/tmp/studio')
web, cache = sys.argv[1:3]; only = set(filter(None, (sys.argv[3] if len(sys.argv) > 3 else '').split(',')))
os.makedirs(os.path.join(cache, 'band'), exist_ok=True)
LANGS = ['tr', 'en', 'zh', 'ja', 'ko', 'ru', 'ar', 'hi']
CODE = dict(zip(LANGS, ['tr-TR', 'en-US', 'cmn-CN', 'ja-JP', 'ko-KR', 'ru-RU', 'ar-XA', 'hi-IN'])); VOICE = 'Aoede'
W, H, BAND, FPS = 1080, 922, 140, 20
LEAD, GAP, TAIL, FAST, SLOW = .2, .4, 2.0, 2.0, 1.5
RES = os.path.join(HERE, '../../../android/app/src/main/res'); DOCS = os.path.join(web, 'src/content/docs/docs.json')

# sözlerdeki {ad} ve şeritteki araçlar → uygulama metni, simge, belgedeki araç (bölüme göre ilk bulunan)
KEYS = {'edit': 'mode_edit_pick', 'draw': 'mode_draw', 'select': 'mode_select', 'add': 'mode_add', 'gradient': 'v64_gradient_tool', 'brushes': 'brush_select', 'soft': 'brush_soft_round', 'hard': 'brush_hard_round',
        'ink': 'brush_ink_pen', 'color': 'v64_brush_color', 'lasso': 'v56_element_lasso_fill', 'light': 'v56_light_layer', 'props': 'brush_settings_toggle', 'circle': 'v64_vt_circle', 'shape': 'add_shape', 'rounded': 'shape_rounded_rect',
        'rect': 'shape_rectangle', 'bucket': 'fill_color', 'pen': 'mode_pen', 'object': 'v56_object_menu', 'repeat': 'v56_repeat_title', 'grid': 'v56_repeat_grid', 'ok': 'ok_button', 'finish': 'pen_finish', 'layers': 'tab_layers',
        'k_background': 'v45_kids_background', 'k_pen': 'v45_kids_pen', 'k_paint': 'v45_kids_paint_brush', 'k_shapes': 'v45_kids_shapes', 'k_bucket': 'v45_kids_bucket', 'k_select': 'v45_kids_select', 'k_done': 'move_done',
        **json.load(open(os.path.join(HERE, 'keys.json'), encoding='utf8'))}
TOOL = {  # not → (ad anahtarı, simge, belge aracı)
    'color': ('color', 'palette', 'brush-color'), 'brush:SOFT': ('soft', 'brush', 'brush-select'), 'brush:HARD': ('hard', 'brush', 'brush-select'), 'brush:INK': ('ink', 'edit', 'brush-select'),
    'lasso': ('lasso', 'highlight_alt', 'element-lasso-fill'), 'gradient': ('gradient', 'gradient', 'gradient-tool'), 'light-layer': ('light', 'light_mode', 'light-layer'), 'pen': ('pen', 'gesture', 'add-pen'),
    'bucket': ('bucket', 'format_color_fill', 'fill-color'), 'shape': ('shape', 'category', 'add-shape'), 'circle': ('circle', 'circle', 'circle'), 'repeat': ('repeat', 'grid_view', 'repeat-title'),
    'k_background': ('k_background', 'wallpaper', None), 'k_pen': ('k_pen', 'edit', None), 'k_paint': ('k_paint', 'brush', None), 'k_shapes': ('k_shapes', 'category', None), 'k_bucket': ('k_bucket', 'format_color_fill', None), 'k_select': ('k_select', 'touch_app', None),
    **{k: tuple(v) for k, v in json.load(open(os.path.join(HERE, 'tools.json'), encoding='utf8')).items()}}

STR = {}
for l in LANGS:
    STR[l] = {}
    for f in sorted(glob.glob(f"{RES}/values{'' if l == 'tr' else '-' + l}/strings*.xml")):
        for k, v in re.findall(r'<string name="(\w+)"[^>]*>(.*?)</string>', open(f, encoding='utf8').read(), re.S): STR[l][k] = v.replace("\\'", "'").replace('\\"', '"').replace('&amp;', '&').replace('\\n', ' ')


def name(key, l): return re.sub(r' ?[(（].*[)）]', '', STR[l][KEYS[key]]).strip()


def load_texts():
    """{örnek: {'intro': {dil}, 'steps': {adım: {'title': {dil}, 'beats': [(başlangıç, {dil: metin})]}}}}"""
    out = {}; names = {}; step = None; rows = [r.rstrip('\n') for r in open(os.path.join(HERE, 'texts.txt'), encoding='utf8') if r.strip() and r[0] != '#']; i = 0
    while i < len(rows):
        r = rows[i]
        if r[0] == '~': k, *v = r[2:].split('|'); assert len(v) == 8, k; names[k] = dict(zip(LANGS, v)); i += 1
        elif r[0] == '!': k, *v = r[2:].split('|'); assert len(v) == 8, k; out[k] = {'intro': dict(zip(LANGS, v)), 'steps': {}}; i += 1
        elif r[0] == '=': k, *v = r[2:].split('|'); assert len(v) == 8, k; ex, s = k.split('.'); step = out[ex]['steps'][s] = {'title': dict(zip(LANGS, v)), 'beats': []}; i += 1
        else:
            assert r[0] == '@', r; body = rows[i + 1:i + 9]; assert len(body) == 8 and not any(b[0] in '@=!' for b in body), (r, body[:1])
            step['beats'].append((r[1:].strip(), {l: re.sub(r'\{(\w+)\}', lambda m: name(m[1], l), b) for l, b in zip(LANGS, body)})); i += 9
    for k, v in names.items(): out[k]['title'] = v
    return out


def run(*a): return subprocess.run(a, check=True, capture_output=True, text=True).stdout


def say(lang, text):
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
        run('ffmpeg', '-loglevel', 'error', '-y', '-i', tmp, '-af', 'silenceremove=start_periods=1:start_threshold=-50dB,areverse,silenceremove=start_periods=1:start_threshold=-50dB,areverse,loudnorm=I=-17:TP=-2', '-ar', '24000', '-ac', '1', tmp + '.wav')
        os.replace(tmp + '.wav', f); os.remove(tmp)
    return f, float(run('ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', f))


def take(ex, lang):
    want = 'tr' if lang == 'tr' else dict(x.split('=') for x in os.environ.get('DG_TAKES', '').split(',') if x).get(ex, 'en')
    d = f'{FRAMES}/{want}/{ex}'
    return d if os.path.exists(d + '/marks.tsv') else f"{FRAMES}/{'en' if want == 'tr' else 'tr'}/{ex}"


def spoken(step, k, lang):
    """Adımın ilk sözü adımın adıyla başlar (altyazıda da)."""
    dot = '。' if lang in ('zh', 'ja') else '।' if lang == 'hi' else '.'; t, b = step['title'][lang], step['beats'][k][1][lang]
    return f"{t}{dot}{'' if lang in ('zh', 'ja') else ' '}{b}" if k == 0 else b


def plan(ex, tx, lang):
    """Çekimin adımları: [{'key', 'segs': [(ilk kare, son kare)], 'spans': [(kare, etkin araç)], 'tools': [not]}]"""
    d = take(ex, lang); marks = [(k, int(f)) for k, f in (r.split('\t') for r in open(d + '/marks.tsv').read().split('\n') if r)]
    total = len(glob.glob(d + '/f*.jpg')); notes = [(int(f), t) for f, t in (r.split('\t') for r in open(d + '/notes.tsv').read().split('\n') if r)]
    out = []; hand = None
    for i, (key, a) in enumerate(marks):
        b = marks[i + 1][1] if i + 1 < len(marks) else total; mine = [(f, t) for f, t in notes if a <= f < b or (f == b == total)]
        def at(anchor):
            if not anchor: return a
            tag, n = anchor.rsplit('#', 1); hits = [f for f, t in mine if t == tag]; n = int(n)
            assert len(hits) >= abs(n), (ex, key, anchor, len(hits), sorted({t for _, t in mine})); return hits[n - 1 if n > 0 else n]
        starts = [at(x) for x, _ in tx['steps'][key]['beats']]; assert starts == sorted(starts) and len(set(starts)) == len(starts), (ex, key, starts)
        spans = []
        for f, t in mine:
            t = {'stroke': hand}.get(t, t)
            if t not in TOOL: continue
            if t != 'color': hand = t
            if not spans or spans[-1][1] != t: spans.append((f, t))
        use = {}
        for k, (f, t) in enumerate(spans): use[t] = use.get(t, 0) + (spans[k + 1][0] if k + 1 < len(spans) else b) - f
        keep = set(sorted(use, key=use.get, reverse=True)[:5]); order = [t for t in dict.fromkeys(t for _, t in spans) if t in keep]
        out.append({'key': key, 'segs': list(zip(starts, starts[1:] + [b])), 'spans': [(f, t) for f, t in spans if t in keep], 'tools': order, 'start': a, 'end': b})
    return d, out


def band(ex, lang, i, on): return os.path.join(cache, 'band', f"s-{lang}-{ex}-{i}-{on or 'x'}.png".replace(':', '_'))


def make(job):
    ex, lang, tx = job; d, steps = plan(ex, tx, lang); t = 0.0; frames, strip, voices, at, sayd, parts = [], [], [], [], [], []
    for i, s in enumerate(steps):
        at.append(t); step = tx['steps'][s['key']]; mine = []
        for k, (a, b) in enumerate(s['segs']):
            f, v = say(lang, spoken(step, k, lang)); last = i + 1 == len(steps) and k + 1 == len(s['segs'])
            raw = (b - a) / FPS; need = LEAD + v + (TAIL if last else GAP); shown = min(max(raw / FAST, need), raw * SLOW); long = max(shown, need); step1 = shown / (b - a)
            for f0 in range(a, b): frames.append((f0, t + (f0 - a) * step1))
            on = [(max(f0, a), x) for n, (f0, x) in enumerate(s['spans']) if f0 < b and (s['spans'][n + 1][0] if n + 1 < len(s['spans']) else 1 << 30) > a]
            if not on: on = [(a, s['spans'][0][1] if s['spans'] else '')]
            for n, (f0, x) in enumerate(on): strip.append((band(ex, lang, i, x), t + ((f0 if n else a) - a) * step1))
            voices.append((f, t + LEAD)); mine.append([round(t, 2), round(LEAD + v, 2), len(spoken(step, k, lang))]); t += long
        sayd.append(round(mine[-1][0] + mine[-1][1] - at[-1], 2)); parts.append(mine)
    lst = os.path.join(cache, 'band', f's-{lang}-{ex}'); jpg = lambda n: f'{d}/f{n:05d}.jpg'
    def concat(path, rows):
        # süreler kare ızgarasına oturur (kayma birikmez)
        q = [(p, round(x * FPS)) for p, x in rows] + [(rows[-1][0], round(t * FPS))]; keep = [(p, b - a) for (p, a), (_, b) in zip(q, q[1:]) if b > a]
        open(path, 'w').write('ffconcat version 1.0\n' + ''.join(f"file '{p}'\nduration {n / FPS:.3f}\n" for p, n in keep) + f"file '{keep[-1][0]}'\n")
    concat(lst + '.v.txt', [(jpg(n), x) for n, x in frames]); concat(lst + '.b.txt', strip)
    out = os.path.join(web, 'public/docs', lang, ex + '.mp4'); os.makedirs(os.path.dirname(out), exist_ok=True)
    args = ['ffmpeg', '-loglevel', 'error', '-y', '-f', 'concat', '-safe', '0', '-i', lst + '.v.txt', '-f', 'concat', '-safe', '0', '-i', lst + '.b.txt']
    for f, _ in voices: args += ['-i', f]
    mix = ''.join(f'[{n + 2}:a]adelay={int(x * 1000)}[a{n}];' for n, (_, x) in enumerate(voices)) + ''.join(f'[a{n}]' for n in range(len(voices)))
    graph = f'[0:v]fps={FPS},scale={W}:{H}:flags=bicubic,setsar=1,format=yuv420p[m];[1:v]fps={FPS},scale={W}:{BAND}:flags=bicubic,setsar=1,format=yuv420p,tpad=stop_mode=clone:stop_duration=5[b];[b][m]vstack=shortest=1[v];{mix}amix=inputs={len(voices)}:normalize=0:duration=longest,apad[a]'
    args += ['-filter_complex', graph, '-map', '[v]', '-map', '[a]', '-t', f'{t:.3f}', '-c:v', 'libx264', '-preset', 'veryfast', '-tune', 'animation', '-crf', '26', '-g', '200', '-c:a', 'aac', '-b:a', '56k', '-ac', '1', '-movflags', '+faststart', out]
    r = subprocess.run(args, capture_output=True, text=True)
    if r.returncode: sys.exit(f'{ex} {lang}: {r.stderr[-600:]}')
    return ex, lang, {'seconds': round(t, 2), 'at': [round(x, 2) for x in at], 'say': sayd, 'parts': parts}, steps


if __name__ == '__main__':
    texts = load_texts(); jobs = [(ex, l, tx) for ex, tx in texts.items() for l in LANGS if os.path.exists(take(ex, l) + '/marks.tsv') and (not only or f'{l}:{ex}' in only or ex in only)]
    with ThreadPoolExecutor(6) as p: list(p.map(lambda x: say(*x), {(l, spoken(s, k, l)) for _, l, tx in jobs for s in tx['steps'].values() for k in range(len(s['beats']))}))
    todo = []
    for ex, l, tx in jobs:
        _, steps = plan(ex, tx, l)
        for i, s in enumerate(steps):
            for on in s['tools'] or ['']: todo.append({'file': band(ex, l, i, on), 'lang': l, 'n': i + 1, 'of': len(steps), 'title': tx['steps'][s['key']]['title'][l], 'tools': [{'name': name(TOOL[t][0], l), 'icon': TOOL[t][1], 'on': t == on} for t in s['tools']]})
    lst = os.path.join(cache, 'bands-s.json'); json.dump(todo, open(lst, 'w', encoding='utf8'), ensure_ascii=False)
    r = subprocess.run(['node', os.path.join(HERE, '../band.cjs'), lst], capture_output=True, text=True, env={**os.environ, 'DG_SCALE': '1.3333'})
    if r.returncode: sys.exit(r.stderr[-800:])
    done = {}
    with ThreadPoolExecutor(int(os.environ.get('DG_JOBS', 2))) as p:
        for ex, l, v, steps in p.map(make, jobs): done.setdefault(ex, {})[l] = v; print(l, ex, v['seconds'], flush=True)
    if any(':' in x for x in only): sys.exit(0)
    data = json.load(open(DOCS, encoding='utf8'))
    for ex, voice in done.items():
        tx = texts[ex]; cat = next(c for c in data['categories'] for e in c['examples'] if e['id'] == ex); e = next(e for e in cat['examples'] if e['id'] == ex)
        ref = {t['id']: f"{g['id']}/{t['id']}" for g in reversed(cat['groups']) for t in reversed(g['tools'])}; _, steps = plan(ex, tx, 'tr')
        for l in ('tr', 'en'):
            for i in range(len(steps)):
                im = Image.open(f'{take(ex, l)}/step-{i + 1}.jpg').convert('RGB'); im = im.resize((720, round(im.height * 720 / im.width)), Image.LANCZOS); im.save(os.path.join(web, 'public/docs', l, f'{ex}-{i + 1}.webp'), quality=84, method=5)
        e['intro'] = tx['intro']; e['title'] = tx.get('title', e['title']); e['steps'] = []
        for i, s in enumerate(steps):
            st = tx['steps'][s['key']]; use = list(dict.fromkeys(ref[TOOL[t][2]] for t in s['tools'] if TOOL[t][2])) if s['tools'] else []
            e['steps'].append({'title': st['title'], 'text': {l: ('' if l in ('zh', 'ja') else ' ').join(b[l] for _, b in st['beats']) for l in LANGS}, 'shot': f'{ex}-{i + 1}', 'at': round(s['start'] / FPS, 1), 'tools': use})
        e.update(poster=f'{ex}-{len(steps)}', seconds=round(voice['tr' if 'tr' in voice else next(iter(voice))]['seconds']), size=list(im.size), frame=[W, H + BAND], captions=True); e.setdefault('voice', {}).update(voice)
    json.dump(data, open(DOCS, 'w', encoding='utf8'), ensure_ascii=False, separators=(',', ':'))
