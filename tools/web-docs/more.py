#!/usr/bin/env python3
"""Araç çubuğunda düğmesi olmayan, pencere ve panellerden açılan araçları belgelere ekler (more.txt) ve seçenek
listelerini uygulamanın kendi kataloglarından doldurur: fırçalar, şekiller, ders şekilleri, formüller, diyagramlar,
3B şekiller, çizgi roman karakter, mekân ve nesneleri. build.py çağırır; seslendirilmiş docs.json'a da uygulanabilir:

    python3 more.py <kaynak docs.json> <hedef docs.json>
"""
import json, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
APP = os.path.join(HERE, '../../android/app/src/main/')
UI = os.path.join(APP, 'java/com/karapp/drawguidance/ui/')


def read(path): return open(path, encoding='utf8').read()


def extend(categories, b):
    """[b] build modülü (S, LANGS, clean, text, phrase, slug, HELP, OPTION_TEXT, related)."""
    L = b.LANGS
    tsv = {l: dict(x.split('\t')[:2] for x in read(os.path.join(APP, f'resources/i18n/{l}.tsv')).split('\n') if '\t' in x) for l in L if l != 'tr'}
    lost = set()

    def tr(title):
        for l in tsv:
            if title not in tsv[l] and (l, title) in SAME: tsv[l][title] = SAME[l, title]
            if title not in tsv[l] and l != 'en': lost.add((l, title))
        return {l: title if l == 'tr' else tsv[l].get(title, title) for l in L}

    def name(key): return b.clean(b.text(key))
    SEP = {'zh': '、', 'ja': '、', 'ar': '، '}
    def join(items): return {l: SEP.get(l, ', ').join(dict.fromkeys(i[l] for i in items)) for l in L}
    def opt(n, items=None): return {'name': n, **({'text': join(items)} if items else {})}

    lib = [r.split('\t') for r in read(os.path.join(HERE, 'library.tsv')).split('\n') if r and r[0] != '#']
    shapes = {r[1]: (r[2], r[6:], r[4], r[5] == 'true') for r in lib if r[0] == 'shape'}
    formulas = [(r[2], r[6:]) for r in lib if r[0] == 'formula']
    models = {}
    for r in lib:
        if r[0] == 'm3d': models.setdefault(r[1], []).append(r[2])

    # --- uygulama kodundaki listeler ---
    brush = read(UI + 'drawing/BrushStyle.kt'); icons = read(UI + 'components/BrushIcons.kt')
    blabel = dict(re.findall(r'BrushType\.(\w+) -> R\.string\.(\w+)', icons)); clabel = {}
    for ks, v in re.findall(r'((?:BrushCategory\.\w+,? ?)+)-> R\.string\.(\w+)', icons):
        for k in re.findall(r'BrushCategory\.(\w+)', ks): clabel[k] = v
    body = re.sub(r'/\*.*?\*/', '', brush.split('enum class BrushCategory')[1].split('companion object')[0], flags=re.S)
    brushes = {k: re.findall(r'BrushType\.(\w+)', v) for k, v in re.findall(r'\b([A-Z_]+)\(\s*listOf\((.*?)\)', body, re.S)}
    klabel = dict(re.findall(r'ShapeKind\.(\w+) -> R\.string\.(\w+)', read(UI + 'screens/canvasedit/components/ShapePickerModal.kt')))
    sc = read(UI + 'drawing/ShapeCatalog.kt'); solid = re.findall(r'ShapeKind\.(\w+)', re.search(r'val SolidShapes[^=]*= listOf\((.*?)\)', sc, re.S)[1])
    kinds = {k: re.findall(r'ShapeKind\.(\w+)', v) + (solid if plus else []) for k, v, plus in re.findall(r'\b([A-Z_]+)\(\s*CanvasKind\.\w+,\s*listOf\((.*?)\)( \+ SolidShapes)?', sc.split('enum class ShapeCategory')[1].split('companion object')[0], re.S)}
    diagrams = re.findall(r'DiagramKind\.\w+ -> R\.string\.(diagram_\w+)', read(UI + 'screens/canvasedit/components/EditorToolbar.kt'))
    comic = json.loads(read(os.path.join(APP, 'assets/comic/catalog.json'))); templates = json.loads(read(os.path.join(APP, 'assets/templates/catalog.json')))['templates']
    assert len(brushes) > 15 and len(klabel) > 60 and len(diagrams) > 40, (len(brushes), len(klabel), len(diagrams))

    kind_names = lambda k: [name(klabel[x]) for x in kinds[k]]
    lib_names = lambda *ids: [tr(t) for i in ids for t in shapes[i][1]]
    brush_opts = lambda *cats: [opt(name(clabel[c]), [name(blabel[x]) for x in brushes[c]]) for c in cats]
    ART = ['FINE_ART', 'BROAD', 'HARD', 'SOFT', 'SHAPE', 'TRAIL', 'PATTERN', 'TEXTURE', 'LIVING', 'MATERIAL', 'HALFTONE', 'EFFECTS']
    gen = [i for i in shapes if i.startswith('gen_') and i != 'gen_drawing_aids']
    SHAPES = {
        'artistic': [opt(tr(shapes['gen_drawing_aids'][0]), lib_names('gen_drawing_aids')), opt(tr('Doğa'), kind_names('SIMPLE_ART_NATURE') + lib_names('draw_nature', 'draw_animals')),
                     opt(tr('Nesneler'), kind_names('SIMPLE_ART_THINGS') + lib_names('draw_objects', 'draw_food', 'draw_vehicles', 'draw_city'))],
        'vector': [opt(name('shape_cat_basic'), kind_names('ART_GENERAL'))] + [opt(tr(shapes[i][0]), lib_names(i)) for i in gen],
        'comic': [opt(name('shape_cat_basic'), kind_names('ART_BASIC'))] + [opt(tr(s[0]), lib_names(i)) for i, s in shapes.items() if s[2] == 'ART' and s[3]],
        'notes': [opt(name(k), kind_names(v)) for k, v in (('shape_cat_lines', 'NOTE_LINES'), ('shape_cat_plane', 'NOTE_PLANE'), ('shape_cat_solids', 'NOTE_SOLIDS'))]
                 + [opt(tr(s[0]), lib_names(i)) for i, s in shapes.items() if i.startswith('sci_')],
    }
    MODELS = [opt(tr(c), [tr(t) for t in ts]) for c, ts in models.items()]
    in_cat = lambda rows, key, cid: sum(1 for x in rows if x[key] == cid)

    def fill(cid, t):
        """Var olan aracın seçeneklerini gerçek kataloglarla doldurur."""
        i = t['id']
        if i == 'brush-select' and cid != '3d': t['options'] = brush_opts(*(['NOTE_WRITING', 'NOTE_MARKING', 'NOTE_EFFECTS'] if cid == 'notes' else ART if cid == 'vector' else ART + ['PAINT', 'HELPER']))
        elif i == 'add-shape': t['options'] = SHAPES[cid]
        elif i == 'add-model3d': t['options'] = MODELS + [o for o in t.get('options', []) if 'text' not in o]
        elif i == 'add-formula': t['options'] = [opt(tr(c), [tr(x) for x in xs]) for c, xs in formulas]
        elif i == 'add-diagram': t['options'] = [opt(name(k)) for k in diagrams]
        elif cid == 'comic' and i == 'add-characters': t['options'] = [opt(th['names'], [c['names'] for c in comic['characters'] if c['theme'] == th['id']]) for th in comic['themes']]
        elif cid == 'comic' and i == 'add-location': t['options'] = [opt(c['names'], [x['names'] for x in comic['backgrounds'] if x['category'] == c['id']]) for c in comic['bgCategories']]
        elif cid == 'comic' and i == 'add-objects': t['options'] = [opt(c['names']) for c in comic['objectCategories']]
        elif cid == 'comic' and i == 'add-effects': t['options'] = [opt(c['names']) for c in comic['effectCategories']]
        elif cid == 'comic' and i == 'add-templates':
            t['options'] = [{'name': x['names'], 'text': x['hints']} for x in templates if x['kind'] == 'COMIC'] + [o for o in t.get('options', []) if o['name']['tr'] not in {x['names']['tr'] for x in templates}]
        elif cid == '3d' and i == 'library':
            cats = re.findall(r'Category\("(\w+)", listOf\((.*?)\)\)', read(os.path.join(HERE, '../../android/core/content/src/main/kotlin/com/karapp/drawguidance/content/model3d/TipGlyph.kt')))
            label = dict(re.findall(r'BrushStyle3\.(\w+), R\.string\.(\w+)', read(UI + 'screens/sketch3d/Sketch3DScreen.kt')))
            t['options'] = [opt(name('v59b_sk_cat_' + c), [name(label[p]) for p in re.findall(r'BrushStyle3\.(\w+)', ps)]) for c, ps in cats] + [opt(name('v59b_sk_cat_personal'), [name('v59_sk_save_personal')])]
        elif cid == '3d' and i == 'brush-settings':
            sec = {'tip': 'v59_sk_hardness v59_sk_roundness v59_sk_tip_angle v58_sk_taper_start v58_sk_taper_end v58_sk_streamline v58_sk_pressure_size v58_sk_pressure_opacity v58_sk_tilt_widen v58_sk_speed_size',
                   'grain': 'v59_sk_grain_paper v59_sk_grain_canvas v59_sk_grain_charcoal v59_sk_grain_noise v59_sk_grain_dots v59_sk_grain_hatch v59_sk_grain_drybrush v59_sk_grain_scale v59_sk_grain_depth',
                   'path': 'v59_sk_stamp_dot v59_sk_stamp_leaf v59_sk_stamp_star v59_sk_spacing v59_sk_jitter_long v59_sk_stamp_rotation', 'color': 'v58_sk_color_jitter v59_sk_tilt_color v59_sk_second_color',
                   'wet': 'v59_sk_wet_edge v59_sk_burnt_edge v59_sk_dilution v59_sk_load v59_sk_wet_jitter', 'material': 'v59_sk_mat_toon v59_sk_mat_matte v59_sk_mat_satin v59_sk_mat_glossy v59_sk_mat_metal v59_sk_gloss'}
            t['options'] = [opt(name('v59_sk_sec_' + s), [name(k) for k in ks.split()]) for s, ks in sec.items()] + [opt(name('v59_sk_dual')), opt(name('v59_sk_save_personal'))]
        elif cid == '3d' and i == 'save': pass
        for o in t.get('options', []): o['name'] = {l: o['name'][l] for l in L}

    def label(part): return tr(part[1:]) if part[0] == '=' else name(part)

    def steps(cid, key, nm, path, how):
        p = [x for x in path if not (cid == 'notes' and x in ('mode_add', 'mode_edit_pick'))]
        names = [label(x) for x in p]; arrow = lambda l: ' ‹ ' if l == 'ar' else ' › '
        out = []
        for h in how:
            if h == 'path' and len(p) == 1: out.append(b.phrase('open_bar', None, names[0]))
            elif h == 'path': out.append({l: b.phrase('path', None, nm)[l].replace('{p}', arrow(l).join(n[l] for n in names)) for l in L})
            else: out.append(b.phrase(h, None, nm))
        return out

    def add(cid, group, key, nm, body, path, how, options, shot):
        t = {'id': b.slug(key), 'name': nm, 'text': body, 'steps': []}
        if any(x['id'] == t['id'] or x['name']['tr'] == nm['tr'] for x in group['tools']): sys.exit(f"{cid}/{group['id']}: {key} zaten var")
        if shot: t['shot'] = shot
        mode = path[0] if path[0].startswith('mode_') else ''
        if mode and cid != 'notes': t['mode'] = b.text(mode)
        t['how'] = steps(cid, key, nm, path, how)
        t['tips'] = [b.phrase(h, None, nm) for h in (['tip_multi', 'tip_undo'] if 'select_first' in how else ['tip_undo'])]
        if options: t['options'] = options
        group['tools'].append(t)

    cats = {c['id']: c for c in categories}
    for c in categories:
        for g in c['groups']:
            for t in g['tools']: fill(c['id'], t)
    count = {}
    for line in read(os.path.join(HERE, 'more.txt')).split('\n'):
        if not line.strip() or line[0] == '#': continue
        sections, gids, key, path, how, opts, *body = line.split('|')
        body = b.clean(b.text(b.HELP[key])) if body == ['@'] else dict(zip(L, body))
        assert len(body) == 8 and all(body.values()), key
        nm = tr(key[1:]) if key[0] == '=' else name(key)
        for cid in sections.split(','):
            group = next((g for g in cats[cid]['groups'] for w in gids.split(',') if g['id'] == w), None)
            assert group, f'{cid}: {gids} grubu yok'
            options = [opt(name(k)) for k in diagrams] if opts == '*diagram' else [{'name': name(o), **({'text': b.OPTION_TEXT[o]} if o in b.OPTION_TEXT else {})} for o in opts.split(',') if o]
            shot = group.get('shot')
            add(cid, group, 'x_' + b.slug(ASCII[key]) if key[0] == '=' else key, nm, body, path.split('>'), how.split(','), options, shot); count[cid] = count.get(cid, 0) + 1
    # Ders şekilleri: her kategori kendi sayfasında, içindeki bütün şekillerin adıyla
    science = next(g for g in cats['notes']['groups'] if g['id'] == 'science')
    for i, (title, items, _, _) in shapes.items():
        if not i.startswith('sci_'): continue
        text = {l: b.PHRASES['lib_shapes'][l].replace('{n}', str(len(items))) for l in L}
        add('notes', science, i, tr(title), text, ['add_shape', '=' + title], ['path', 'place', 'values'], [opt(tr(x)) for x in items], science.get('shot')); count['notes'] += 1
    for c in categories: b.related(c['groups'])
    if lost: sys.exit(f'Çevirisi olmayan adlar: {sorted(lost)[:20]}')
    print('eklenen araçlar:', count)


# Uygulamada Türkçesiyle aynı yazıldığı için çeviri dosyasında olmayan adlar
SAME = {('hi', '2×2 determinant'): '2×2 सारणिक', ('hi', '3×3 determinant'): '3×3 सारणिक', ('hi', 'Limit'): 'सीमा', ('hi', 'Momentum'): 'संवेग', ('hi', 'Paraboloid'): 'परवलयज'}
ASCII = {'=Kimyasal denklem': 'chemical-equation'}

if __name__ == '__main__':
    import build
    data = json.loads(read(sys.argv[1]))
    extend(data['categories'], build)
    json.dump(data, open(sys.argv[2], 'w', encoding='utf8'), ensure_ascii=False, separators=(',', ':'))
    print({c['id']: sum(len(g['tools']) for g in c['groups']) for c in data['categories']})
