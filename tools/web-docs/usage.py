"""Örnek adımlarında kullanılan araçlar: ad (8 dil), simge ve videoda etkin olduğu aralıklar. Tanımlar showcase/tools.txt'de."""
import json, os, re

HERE = os.path.dirname(os.path.abspath(__file__)); SCENES = os.environ.get('DG_SCENES', '/tmp/scenes')
LANGS = ['tr', 'en', 'zh', 'ja', 'ko', 'ru', 'ar', 'hi']
ICON = {'add-shape': 'category', 'add-text': 'text_fields', 'gradient-tool': 'gradient', 'add-pen': 'gesture', 'pencil': 'draw', 'freehand': 'draw', 'brush-select': 'brush', 'circle': 'circle', 'ellipse': 'circle', 'tab-layers': 'layers',
        'light-layer': 'light_mode', 'add-templates': 'auto_awesome_mosaic', 'add-characters': 'emoji_people', 'add-location': 'landscape', 'add-objects': 'inventory', 'add-balloon': 'chat_bubble', 'add-effects': 'flash_on', 'tones': 'grain',
        'effects-tab-lines': 'flare', 'fill-color': 'format_color_fill', 'ruler': 'straighten', 'add-diagram': 'account_tree', 'mode-move': 'open_with', 'mode-add': 'add_circle', 'mode-select': 'highlight_alt', 'mode-edit-pick': 'edit',
        'brush-settings-toggle': 'tune', 'undo': 'undo', 'redo': 'redo', 'save-as-image': 'file_download', 'save-now': 'save', 'page-add': 'note_add', 'color': 'palette', 'duplicate-selection': 'content_copy', 'brush-eraser': 'auto_fix_normal',
        'tab-elements': 'widgets', 'cylinder': 'view_in_ar', 'sphere': 'view_in_ar', 'cone': 'view_in_ar', 'slab': 'view_in_ar', 'library': 'brush', 'size': 'line_weight', 'light-studio': 'wb_sunny', 'shadow': 'contrast', 'video': 'videocam'}
KIDS = {1: 'edit', 2: 'category', 3: 'format_color_fill', 4: 'format_color_fill', 5: 'brush', 6: 'auto_fix_normal', 7: 'undo', 8: 'palette', 9: 'straighten', 10: 'assignment'}
SAY = {'tr': ('Kullanılan araç: {}.', 'Kullanılan araçlar: {}.'), 'en': ('Tool: {}.', 'Tools: {}.'), 'zh': ('使用工具：{}。',) * 2, 'ja': ('使うツール：{}。',) * 2, 'ko': ('사용 도구: {}.',) * 2,
       'ru': ('Инструмент: {}.', 'Инструменты: {}.'), 'ar': ('الأداة: {}.', 'الأدوات: {}.'), 'hi': ('उपकरण: {}।',) * 2}
SEP = {'zh': '、', 'ja': '、', 'ar': '، '}
RULES = {}
for row in open(os.path.join(HERE, 'showcase/tools.txt'), encoding='utf8'):
    if row.strip() and row[0] != '#':
        k, *v = row.strip().split('|'); RULES[k] = {x.split('=')[0]: x.split('=')[1].split(',') for x in v}


def refs(cid, sid, key, item):
    """Çizim öğesinin araçları (fırçada fırçanın türü de)."""
    rules = {**RULES.get(cid, {}), **RULES.get(sid, {}), **RULES.get(f'{sid}.{key}', {})}
    kind = {'shape': item.get('how') or 'pop', 'arc': 'text'}.get(item['t'], item['t'])
    out = [(r, item['b'] if kind == 'brush' else None) for r in rules[kind]]
    if item.get('grad') and 'grad' in rules: out += [(r, None) for r in rules['grad']]
    return out


def steps(cid, ex, groups, basics, strings, marks):
    """Her adım için {'tools': [(ad, simge, bağlantı)], 'spans': [(başlangıç, bitiş, etkin araçlar)]}; aralıklar adımın süresine oranla (0–1)."""
    sid = 'template-' + ex['id'].replace('-', '_') if cid == 'comic' else ex['id']
    scene = {}
    path = os.path.join(SCENES, ex['id'] + '.json')
    if os.path.exists(path): scene = {s['key']: s for s in json.load(open(path, encoding='utf8'))['steps']}
    find = {f"{g['id']}/{t['id']}": t['name'] for g in groups for t in g['tools']}

    def tool(ref, brush=None):
        if ref[0] == '@': n = int(ref[1:]); return basics['steps'][n]['title'], KIDS[n], None
        assert ref in find, f"{ex['id']}: araç yok {ref}"
        name = {l: strings[l].get('brush_' + brush.lower()) or strings['en']['brush_' + brush.lower()] for l in LANGS} if brush else find[ref]
        return name, ICON[ref.split('/')[1]], ref

    out = []
    for n, key in enumerate(marks):
        rule = RULES.get(f'{cid}.basics', {}).get(str(n if cid == 'kids' else n + 1)) if ex['id'] == 'basics' else (RULES.get(f'{cid}.{key}') or RULES.get(f'{sid}.{key}') or {}).get('all')
        if rule or key not in scene:
            use = [tool(r) for r in rule or []]; out.append({'tools': use, 'spans': [(0, 1, list(range(len(use))))]}); continue
        items = scene[key]['items']; total = sum(i.get('weight', 1) for i in items); weight = {}; timeline = []; t = 0
        for i in items:
            w = i.get('weight', 1) / total; rs = refs(cid, sid, key, i); timeline.append((t, t + w, rs)); t += w
            for r in rs: weight[r] = weight.get(r, 0) + w + 1e-6
        keep = set(sorted(weight, key=weight.get, reverse=True)[:4]); order = [r for r in weight if r in keep]
        bins = max(1, round(scene[key]['seconds'] / .8)); spans = []
        for b in range(bins):
            on = [k for k, r in enumerate(order) if any(a < (b + 1) / bins and z > b / bins and r in rs for a, z, rs in timeline)]
            if spans and (spans[-1][2] == on or not on): spans[-1] = (spans[-1][0], (b + 1) / bins, spans[-1][2])
            else: spans.append((b / bins, (b + 1) / bins, on))
        out.append({'tools': [tool(*r) for r in order], 'spans': spans, 'seconds': scene[key]['seconds']})
    return out


def sentence(step, use):
    """Anlatım ve altyazıdaki araç cümlesi (adımın adı aracın kendisiyse yok)."""
    names = [t[0] for t in use['tools']]
    if not names or (len(names) == 1 and names[0]['tr'].lower() == step['title']['tr'].lower()): return None
    return {l: SAY[l][len(names) > 1].format(SEP.get(l, ', ').join(dict.fromkeys(re.sub(r' ?[(（].*[)）]', '', n[l]) for n in names))) for l in LANGS}
