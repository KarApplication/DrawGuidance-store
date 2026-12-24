#!/usr/bin/env python3
"""Web belgelerini uygulamanın kendi eğitimlerinden ve metinlerinden üretir.

Kullanım: build.py <yakalama klasörü> <web klasörü>
  yakalama: V64TutorialCatalogTest ve V64DocsCapture çıktısı (catalog.json, tutorials/<dil>/<grup>/step-N.jpg,
            <TÜR>/<dil>/tools.tsv, video/<dil>/<grup>.mp4, showcase/<dil>/<örnek>.mp4 — videos.sh üretir)
  web:      src/content/docs/docs.json ve public/docs/<tr|en>/ yazılır.
Uygulamanın araç menülerinde görünüp belgesi olmayan bir araç varsa hata verir.
"""
import usage
import glob, html, json, os, re, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '../../android/app/src/main/res/')
SRC = os.path.join(HERE, '../../android/app/src/main/java/com/karapp/drawguidance/ui/screens/canvasedit/components/ToolHelp.kt')
LANGS = ['tr', 'en', 'zh', 'ja', 'ko', 'ru', 'ar', 'hi']


def load(lang):
    out = {}
    for f in sorted(glob.glob(RES + ('values' if lang == 'tr' else 'values-' + lang) + '/strings*.xml')):
        for k, v in re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>', open(f, encoding='utf8').read(), re.S):
            v = html.unescape(re.sub(r'</?(b|i|u|xliff:g)[^>]*>', '', v)).replace("\\'", "'").replace('\\"', '"').replace('\\n', ' ').replace('\\@', '@').strip()
            out[k] = v[1:-1] if len(v) > 1 and v[0] == v[-1] == '"' else v
    return out


S = {l: load(l) for l in LANGS}
HELP = dict(re.findall(r'R\.string\.(\w+) to R\.string\.(\w+)', open(SRC, encoding='utf8').read()))
HELP.update(v63_color='v64_help_brush_color', v52_graph_short='v64_help_add_graph')
PHRASES = {}
for line in open(os.path.join(HERE, 'phrases.txt'), encoding='utf8'):
    if line.strip() and line[0] != '#':
        k, *v = line.rstrip('\n').split('|')
        PHRASES[k] = dict(zip(LANGS, v))
OPTION_TEXT = {}
for line in open(os.path.join(HERE, 'options.txt'), encoding='utf8'):
    if line.strip() and line[0] != '#':
        k, *v = line.rstrip('\n').split('|')
        assert k in S['tr'], f'options.txt: {k} metni yok'
        OPTION_TEXT[k] = dict(zip(LANGS, v))
QUOTES = {'ja': '「」', 'ru': '«»', 'ar': '«»'}


def text(key):
    return {l: S[l].get(key) or S['en'].get(key) or S['tr'][key] for l in LANGS}


def clean(t):
    """Uygulamadaki sayı yer tutucuları belgede gösterilmez ("Opaklık %1$d%%" → "Opaklık")."""
    return {l: re.sub(r'\s{2,}', ' ', re.sub(r'\s*[:：(（]?\s*%\d?\$?[dsf]\s*(px|°|%%)?[)）]?', ' ', v)).replace('%%', '%').strip(' :：·') for l, v in t.items()}


def phrase(key, mode, tool):
    out = {}
    for l in LANGS:
        s = PHRASES[key][l].replace('{m}', S[l][mode] if mode else '').replace('{t}', tool[l]).replace('{s}', S[l]['mode_select'])
        q = QUOTES.get(l)
        out[l] = re.sub('“([^”]*)”', q[0] + r'\1' + q[1], s) if q else s
    return out


MODE = {'DRAW': 'mode_draw', 'SELECT': 'mode_select', 'EDIT_PICK': 'mode_edit_pick', 'ADD': 'mode_add'}

# --- aracın kullanımı: adımlar ve ipuçları -------------------------------------------------------------------------
EDIT = ['select_first', 'open']
HOW = {
    'brush_select': ['open', 'window', 'draw_free'], 'v64_brush_color': ['open', 'window', 'draw_free'], 'v63_color': ['open', 'window', 'draw_free'],
    'brush_eraser': ['open', 'erase', 'again'], 'fill_color': ['open', 'window', 'tap_area'], 'tool_region_fill': ['open', 'window', 'tap_area'],
    'mode_paint': ['open', 'window', 'tap_area'], 'undo': ['open'], 'redo': ['open'], 'v43_eyedropper': ['open', 'tap_item', 'draw_free'],
    'add_pen': ['open', 'curve_points', 'finish_points'], 'v64_at_polyline': ['open', 'tap_points', 'finish_points'],
    'v64_at_bezier': ['open', 'curve_points', 'finish_points'], 'v64_at_freehand': ['open', 'draw_free'], 'v64_vt_pencil': ['open', 'draw_free'],
    'v64_vt_curvature_circle': ['open', 'tap_points', 'finish_points'], 'v64_at_dynamic': ['open', 'draw_free', 'again'],
    'v56_glitter_brush': ['open', 'draw_free'], 'v56_shadow_layer': ['open', 'paint_layer'], 'v56_light_layer': ['open', 'paint_layer'],
    'v64_layer_add_paint': ['open', 'paint_layer'], 'v56_add_texture': ['open', 'window', 'adjust', 'apply'],
    'v64_kr_colorize': ['open', 'draw_free', 'apply'], 'v64_kr_smart_patch': ['open', 'around'], 'v64_kr_measure': ['open', 'drag_size', 'again'],
    'v64_kr_reference': ['open', 'window', 'drag_item'],
    'v43_select_rect': ['open', 'box_select', 'then_edit'], 'v44_select_rect_simple': ['open', 'box_select', 'then_edit'],
    'v43_select_lasso': ['open', 'around', 'then_edit'], 'v64_kr_select_ellipse': ['open', 'box_select', 'then_edit'],
    'v64_kr_select_polygon': ['open', 'tap_points', 'then_edit'], 'v64_kr_select_magnetic': ['open', 'around', 'then_edit'],
    'v64_kr_select_contiguous': ['open', 'tap_item', 'then_edit'], 'v64_kr_select_similar': ['open', 'tap_item', 'then_edit'],
    'v56_magic_wand': ['open', 'tap_item', 'adjust', 'then_edit'], 'v64_vt_poly_lasso': ['open', 'tap_points', 'then_edit'],
    'v64_vt_enclose_lasso': ['open', 'around', 'then_edit'], 'v56_element_lasso_fill': ['open', 'around'],
    'duplicate_selection': EDIT + ['copy_move'], 'v56_clip_cut': EDIT + ['instant'], 'v56_clip_copy': EDIT + ['instant'], 'v56_clip_paste': ['open', 'copy_move'],
    'hide_elements': EDIT + ['instant'], 'delete_selection': EDIT + ['instant'],
    'mode_move': EDIT + ['drag_item', 'apply'], 'mode_rotate': EDIT + ['handles', 'apply'], 'mode_scale': EDIT + ['handles', 'apply'],
    'mode_crop': EDIT + ['handles', 'apply'], 'mode_expand': ['open', 'handles', 'apply'], 'v56_transform': EDIT + ['handles', 'adjust', 'apply'],
    'v56_liquify': EDIT + ['adjust', 'rub', 'apply'], 'v56_reflection': EDIT + ['adjust'], 'v56_pattern': EDIT + ['adjust', 'apply'],
    'v56_color_adjust': EDIT + ['adjust', 'apply'], 'v56_object_menu': EDIT + ['window', 'adjust'], 'v56_clone': EDIT + ['copy_move'],
    'v56_opacity_mask': EDIT + ['instant'], 'v64_gradient_tool': ['open', 'adjust', 'tap_area', 'again'], 'v64_fx_open': EDIT + ['window', 'adjust', 'apply'],
    'edit_nodes': EDIT + ['drag_item', 'apply'], 'edit_lines': EDIT + ['tap_item', 'adjust', 'apply'], 'v64_vt_grp_reshape': EDIT + ['window', 'rub', 'again'],
    'v64_vt_grp_path': EDIT + ['instant'], 'v43_harmonize': EDIT + ['adjust', 'apply'], 'v43_place': EDIT + ['adjust', 'apply'],
    'v40_ruler': ['open', 'adjust', 'along', 'again'], 'v40_template': ['open', 'window', 'along', 'again'], 'add_guide': ['open', 'window', 'adjust'],
    'add_perspective': ['open', 'window', 'drag_item'], 'v53_struct_short': ['open', 'window', 'drag_item', 'draw_free'], 'v50_practice': ['open', 'window', 'along'],
    'add_background': ['open', 'window', 'adjust', 'apply'], 'add_shape': ['open', 'window', 'drag_size'], 'add_text': ['open', 'place', 'write'],
    'v53_quick_text': ['open', 'write', 'drag_item'], 'add_image': ['open', 'window', 'handles'], 'add_model3d': ['open', 'window', 'handles'],
    'add_formula': ['open', 'window', 'place', 'values'], 'v52_graph_short': ['open', 'window', 'drag_size', 'values'], 'v52_table_short': ['open', 'adjust', 'apply', 'write'],
    'add_diagram': ['open', 'window', 'drag_size', 'write'], 'v45_panels_add': ['open', 'window'], 'add_balloon': ['open', 'window', 'write', 'drag_item'],
    'add_templates': ['open', 'window', 'handles'], 'add_characters': ['open', 'window', 'handles'], 'v41_add_location': ['open', 'window'],
    'v42_add_objects': ['open', 'window', 'handles'], 'add_effects': ['open', 'window', 'handles'], 'effects_tab_lines': ['open', 'window', 'adjust'],
    'v53_patterns': ['open', 'window', 'adjust', 'apply'], 'v53_tones': ['open', 'window', 'adjust', 'apply'],
    'tab_elements': ['open_bar', 'panel'], 'tab_layers': ['open_bar', 'panel'], 'brush_settings_toggle': ['open_bar', 'adjust'], 'editor_more': ['open_bar', 'window'],
    'save_as_image': ['open_bar', 'save'], 'save_now': ['open_bar', 'save'], 'zoom_fit': ['open_bar'], 'page_add': ['open_bar'], 'style_line_cd': [],
    'mode_draw': ['open_bar', 'draw_free'], 'mode_select': ['open_bar', 'tap_item', 'then_edit'], 'mode_edit_pick': ['open_bar', 'tap_item', 'adjust'], 'mode_add': ['open_bar', 'window', 'place'],
}
for _k in ('v64_at_line', 'v64_at_ellipse', 'v64_at_rect', 'v64_at_polygon', 'v64_vt_circle'):
    HOW[_k] = ['open', 'drag_size']
TIPS = {'undo': ['tip_swipe'], 'redo': ['tip_swipe'], 'tab_layers': ['tip_layer'], 'v56_shadow_layer': ['tip_layer'], 'v56_light_layer': ['tip_layer'], 'v64_layer_add_paint': ['tip_layer']}


def tips(key, mode):
    if key in TIPS: return TIPS[key]
    if mode == 'ADD' or key.startswith('add_'): return ['tip_reselect', 'tip_undo']
    if mode == 'EDIT_PICK': return ['tip_multi', 'tip_undo']
    if mode == 'SELECT': return ['tip_multi', 'tip_zoom']
    return ['tip_zoom', 'tip_undo']


# --- alt seçenekler: uygulamadaki adları (ve varsa açıklamaları) ----------------------------------------------------
def fam(prefix, *names, use=None):
    return [(prefix + n, (prefix + n + use) if use else None) for n in names]


VT = [('v64_vt_' + n, None) for n in ('width', 'warp', 'twirl', 'pucker', 'bloat', 'scallop', 'crystallize', 'wrinkle', 'smooth', 'path_eraser')]
RULERS = fam('v40_ruler_', 'straight', 'protractor', 'set45', 'set30', 'compass', 'ellipse', 'french')
TEXT = fam('text_', 'font_label', 'size_label', 'bold', 'italic', 'underline', 'align_left', 'align_center', 'align_right', 'fill_color', 'outline_color', 'outline_width', 'paragraph_bullet', 'paragraph_numbered', 'paragraph_checklist')
OPTIONS = {
    'brush_select': fam('brush_cat_', 'fine_art', 'broad', 'hard', 'soft', 'shape', 'pattern', 'texture', 'halftone', 'effects', 'trail', 'living', 'material'),
    'v40_ruler': RULERS + fam('v40_ruler_', 'unit', 'scale'), 'v40_template': [('v40_template_library', None), ('v40_template_lock', None)],
    'add_guide': fam('guide_', 'grid', 'ruled', 'dots', 'isometric', 'spacing', 'opacity', 'clear_all'), 'add_perspective': fam('guide_', 'p1', 'p2', 'p3', 'horizon'),
    'v64_vt_grp_reshape': VT + [('v64_vt_size', None), ('v64_vt_strength', None)],
    'v64_gradient_tool': fam('v64_grad_', 'presets', 'custom', 'stops', 'reverse', 'linear', 'radial', 'angle'),
    'v64_fx_open': fam('v64_fx_', 'blend', 'contour', 'push_pull', 'zipper', 'twister', 'drop_shadow', 'inner_shadow', 'block_shadow', 'extrude', 'bevel', 'lens', 'transparency', 'envelope', 'perspective', 'powerclip'),
    'v56_transform': fam('v56_tf_', 'free', 'uniform', 'distort', 'warp', 'advanced_mesh', 'flip_h', 'flip_v', 'rotate45', 'rotate90', 'shear', 'pivot', 'fit', 'each', 'repeat', 'duplicate', 'numeric'),
    'v56_liquify': fam('v56_lq_', 'push', 'twirl', 'pinch', 'bloat', 'size', 'strength'),
    'v56_pattern': [('v56_pattern_gap', None)], 'v56_magic_wand': fam('v56_wand_', 'color', 'stroke', 'appearance', 'tolerance'),
    'v56_object_menu': [('v64_tf_title', None), ('v56_object_blend', None), ('v56_pathfinder', None)],
    'tab_layers': [('layer_add', None), ('layer_hide', None), ('layer_lock', None), ('v56_layer_blend', None), ('v56_layer_alpha_lock', None), ('v56_layer_clip', 'v56_layer_clip_hint'), ('v56_layer_duplicate', None), ('v56_layer_merge_down', None), ('v64_layer_group', None), ('layer_rename', None), ('layer_delete', None)],
    'v53_tones': fam('v53_tone_', 'skin', 'soft_shadow', 'deep_shadow', 'night', 'sky', 'glow', 'sand', 'lines', 'hatch', 'kakeami', use='_use'),
    'v53_patterns': fam('v53_tone_', 'flowers', 'sparkle', 'bubbles', 'nawaami', 'gloom', 'stars', 'hearts', 'zigzag', 'polka', 'stripes', 'plaid', 'check', 'brick', 'wood', use='_use'),
    'effects_tab_lines': fam('lines_', 'speed_h', 'speed_v', 'speed_diag', 'focus', 'focus_rough', 'burst', 'radiate', 'flash', 'motion_curve', 'waver', 'swirl', 'rings', 'zoom', 'perspective', 'beams', 'manga_dense', 'anime_soft', 'krackle', 'impact'),
    'add_balloon': fam('balloon_', 'speech', 'rounded', 'thought', 'shout', 'whisper', 'narration', 'electric', 'wavy', 'double', 'icicle', 'drip', 'scallop', 'flash', 'heart', 'cut', 'rough'),
    'add_templates': fam('templates_', 'add_side', 'add_below', 'gutter', 'margin', 'move_prev', 'move_next', 'delete'),
    'add_text': TEXT, 'v53_quick_text': TEXT[:8],
    'v52_table_short': fam('v52_table_', 'rows', 'cols', 'header_row', 'header_col', 'zebra', 'borders', 'style', 'fill', 'text_color', 'align', 'text_size', 'line_width'),
    'v52_graph_short': fam('graph_', 'formula', 'range', 'numbers', 'grid', 'fill_under', 'key_points', 'x_label', 'y_label'),
    'add_shape': fam('shape_cat_', 'basic', 'landscape', 'portrait', 'lines', 'plane', 'solids', 'graphs'),
    'add_background': fam('bg_', 'color', 'pattern', 'scale', 'opacity', 'image', 'gallery', 'apply_all'),
    'add_image': fam('image_source_', 'device', 'saved'), 'v53_struct_short': fam('v53_struct_', 'group_living', 'group_object', 'group_item', 'flip', 'opacity'),
    'v50_practice': [('v50_practice_kind_trace', 'v50_practice_intro_trace'), ('v50_practice_kind_fade', 'v50_practice_intro_fade'), ('v50_practice_kind_mirror', 'v50_practice_intro_mirror')] + fam('v50_practice_group_', 'basics', 'patterns', 'volume', 'motifs', 'subjects'),
    'mode_expand': fam('expand_', 'left', 'right', 'top', 'bottom'), 'save_as_image': fam('save_', 'file_name', 'format', 'resolution', 'include_guides', 'location'),
    'save_now': fam('v42_save_', 'tab_image', 'tab_pdf', 'tab_cbz') + fam('save_', 'pages', 'resolution', 'location'),
    'v64_kr_reference': fam('v64_kr_reference_', 'hide', 'show', 'remove'), 'add_model3d': [('model3d_panel_parts', None), ('model3d_panel_material', None), ('model3d_shadow', None), ('model3d_edges', None), ('model3d_image_angle', None)],
    'v64_kr_colorize': [('v64_kr_colorize_apply', None)],
}
NOTE_BRUSH = fam('brush_cat_', 'note_writing', 'note_marking')

# --- bölümler ------------------------------------------------------------------------------------------------------
KINDS = [('artistic', 'SIMPLE_ART'), ('vector', 'ART'), ('comic', 'COMIC'), ('notes', 'NOTES'), ('kids', 'KIDS')]
WEB = json.load(open(os.path.join(HERE, 'sections.json'), encoding='utf8'))
WORKSPACE = ['mode_draw', 'mode_select', 'mode_edit_pick', 'mode_add', 'redo', 'tab_elements', 'tab_layers', 'brush_settings_toggle', 'zoom_fit', 'editor_more', 'page_add', 'save_as_image', 'save_now', 'style_line_cd']


def slug(key):
    s = re.sub(r'^(v\d+[a-z]?_|tut\d*_|help_)+', '', key).replace('_', '-')
    return re.sub(r'^(kr|at|vt|sn|tut)-(grp-)?', '', s)


def main(cap, web):
    catalog = json.load(open(os.path.join(cap, 'catalog.json')))
    size = None
    used = {'tr': set(), 'en': set()}

    def shot(group, n):
        nonlocal size
        name = f'{group}-{n}'
        for l in ('tr', 'en'):
            src = os.path.join(cap, 'tutorials', l, group, f'step-{n}.jpg')
            if not os.path.exists(src): src = os.path.join(cap, 'tutorials', 'tr', group, f'step-{n}.jpg')
            if not os.path.exists(src): return None
            dst = os.path.join(web, 'public/docs', l, name + '.webp')
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            im = Image.open(src).convert('RGB')
            w = 540
            im = im.resize((w, round(im.height * w / im.width)), Image.LANCZOS)
            size = im.size
            if not os.path.exists(dst) or os.path.getmtime(dst) < os.path.getmtime(src): im.save(dst, quality=78, method=5)
            used[l].add(name + '.webp')
        return name

    def spotshot(kind, key):
        """Eğitimde geçmeyen düğme: menü görüntüsünde yeri işaretlenir."""
        nonlocal size
        for row in tsv(kind, 'tr'):
            if row[1] == S['tr'][key] or (key == 'zoom_fit' and row[1].startswith('Yakınlaştırma')):
                mode = row[0] if row[0] != 'ALL' else 'ADD'
                spot = None
                for l in ('tr', 'en'):
                    rows = [r for r in tsv(kind, l) if r[0] == row[0] and (r[1] == S[l][key] or (key == 'zoom_fit' and '%100' in r[1] or key == 'zoom_fit' and '100%' in r[1]))]
                    ll = l if rows else 'tr'
                    r = rows[0] if rows else row
                    src = os.path.join(cap, kind, ll, mode + '.png')
                    im = Image.open(src).convert('RGB'); W, H = im.size
                    if spot is None or l == 'tr': spot = [round(int(r[2]) / W, 4), round(int(r[3]) / H, 4), round((int(r[4]) - int(r[2])) / W, 4), round((int(r[5]) - int(r[3])) / H, 4)]
                    name = f'{kind.lower()}-{mode.lower()}'
                    dst = os.path.join(web, 'public/docs', l, name + '.webp'); os.makedirs(os.path.dirname(dst), exist_ok=True)
                    if name + '.webp' not in used[l]:
                        im.resize((540, round(H * 540 / W)), Image.LANCZOS).save(dst, quality=78, method=5); used[l].add(name + '.webp')
                if spot[0] + spot[2] > 1 or spot[0] < 0 or spot[2] < .01: return name, None
                return name, spot
        return None, None

    cache = {}

    def tsv(kind, lang):
        if (kind, lang) not in cache:
            p = os.path.join(cap, kind, lang, 'tools.tsv')
            cache[kind, lang] = [l.rstrip('\n').split('\t') for l in open(p, encoding='utf8')] if os.path.exists(p) else []
        return cache[kind, lang]

    def tool(key, body, mode, kind, sh, spot=None):
        name = clean(text(key))
        how = list(HOW.get(key, []))
        if how and (not mode or kind in ('NOTES', 'KIDS')): how = ['open_bar' if h == 'open' else h for h in how]
        t = {'id': slug(key), 'key': key, 'name': name, 'text': WEB[body] if body in WEB else clean(text(body)), 'steps': []}
        if sh: t['shot'] = sh
        if spot: t['spot'] = spot
        if mode and kind not in ('NOTES', 'KIDS'): t['mode'] = text(MODE[mode])
        if how:
            t['how'] = [phrase(h, MODE.get(mode), name) for h in how]
            t['tips'] = [phrase(h, None, name) for h in tips(key, mode)]
        opts = NOTE_BRUSH if key == 'brush_select' and kind == 'NOTES' else OPTIONS.get(key, [])
        if opts:
            for n, u in opts:
                assert n in S['tr'], f'{key}: {n} metni yok'
            t['options'] = [dict(name=clean(text(n)), **({'text': clean(text(u))} if u else {'text': OPTION_TEXT[n]} if n in OPTION_TEXT else {})) for n, u in opts]
        return t

    missing, categories = [], []
    for cid, kind in KINDS:
        groups = []
        for g in catalog[kind]:
            gid = re.sub(r'^(simple_art|art|comic|notes|kids)_|^v50_|_kids$', '', g['id'])
            tools, guide, ids = [], [], set()
            for n, s in enumerate(g['steps'], 1):
                key = s['title']
                sh = shot(g['id'], n)
                if not s['tool']:
                    guide.append({'title': clean(text(key)), 'text': clean(text(s['body'])), 'shot': sh, 'tools': []}); continue
                if slug(key) in ids: continue
                ids.add(slug(key))
                if key not in HOW: missing.append(f'{key}: kullanım adımları yok')
                tools.append(tool(key, s['body'], s['mode'] if s['mode'] in MODE else '', kind, sh))
            entry = {'id': gid.replace('_', '-'), 'name': text(g['title']), 'intro': text(g['summary']), 'shot': shot(g['id'], len(g['steps'])), 'tools': tools, 'guide': guide}
            secs = video_info(cap, web, used, g['id'])
            if secs: entry['video'] = {'name': g['id'], 'seconds': secs}
            groups.append(entry)
        have = {t['name']['tr'] for g in groups for t in g['tools']}
        if kind != 'KIDS':
            labels = [r[1] for r in tsv(kind, 'tr')]
            if not labels: sys.exit(f'{kind}: araç listesi (tools.tsv) yok')
            tools = []
            for k in WORKSPACE:
                if k != 'zoom_fit' and S['tr'][k] not in labels: continue
                sh, spot = spotshot(kind, k)
                tools.append(tool(k, HELP.get(k, k), '', kind, sh, spot))
            groups.append({'id': 'workspace', 'name': WEB['workspace']['name'], 'intro': WEB['workspace']['intro'], 'shot': tools[0].get('shot'), 'tools': tools, 'guide': []})
            have |= {t['name']['tr'] for t in tools}
            for lab in dict.fromkeys(labels):
                if lab in have or lab in IGNORE_LABELS or re.fullmatch(r'Sayfa \d+', lab): continue
                keys = [k for k in HELP if S['tr'].get(k) == lab]
                key = next((k for k in keys if k in HOW), None)
                target = next((g for g in groups if g['id'] in EXTRA.get(key, ())), None)
                if target is None: missing.append(f'{kind}: {lab} {keys}'); continue
                sh = spotshot(kind, key)
                mode = next(r[0] for r in tsv(kind, 'tr') if r[1] == lab)
                target['tools'].append(tool(key, HELP[key], mode if mode in MODE else '', kind, *sh)); have.add(lab)
        related(groups)
        example = next((g for g in groups if g['id'] in ('example', 'intro')), groups[0])
        vid = example.get('video', {'name': '', 'seconds': 0})
        ex = {'id': 'basics', 'title': example['name'], 'intro': example['intro'], 'video': vid['name'], 'poster': example['shot'], 'seconds': vid['seconds'], 'size': list(size), 'captions': False, 'steps': example['guide']}
        examples = showcase(cid, cap, web, used) + [ex]
        use_tools(cid, cap, examples, [g for g in groups if g is not example])
        link_examples(examples, [g for g in groups if g is not example])
        cover = examples[0]
        categories.append({'id': cid, 'name': WEB[cid]['name'], 'intro': WEB[cid]['intro'], 'shot': cover['poster'], 'size': cover['size'], 'examples': examples, 'groups': [g for g in groups if g is not example]})
    categories.append(sketch3d(cap, web, used, missing))
    if missing: sys.exit('Belgesi eksik araçlar:\n  ' + '\n  '.join(missing))
    for c in categories:
        for g in c['groups']:
            for t in g['tools']: t.pop('key', None)
    for l in used:
        d = os.path.join(web, 'public/docs', l)
        for f in os.listdir(d):
            if f.endswith(('.webp', '.mp4')) and f not in used[l]: os.remove(os.path.join(d, f))
    out = os.path.join(web, 'src/content/docs'); os.makedirs(out, exist_ok=True)
    data = {'version': '1.17.0', 'size': list(size), 'categories': categories}
    json.dump(data, open(os.path.join(out, 'docs.json'), 'w', encoding='utf8'), ensure_ascii=False, separators=(',', ':'))
    print({c['id']: (len(c['examples']), len(c['groups']), sum(len(g['tools']) for g in c['groups']), sum(len(g['guide']) for g in c['groups'])) for c in categories}, 'boyut', size)


# Eğitimde tek başına anlatılmayan araçlar hangi gruba girer (ilk bulunan)
EXTRA = {'add_image': ('insert',), 'v40_ruler': ('guides',), 'v40_template': ('guides',), 'add_guide': ('guides',), 'add_perspective': ('guides',), 'v53_struct_short': ('guides',), 'v50_practice': ('guides',),
         'v56_element_lasso_fill': ('select',), 'v45_panels_add': ('pages',), 'add_balloon': ('balloons',), 'add_templates': ('panels',), 'add_characters': ('cast',), 'v41_add_location': ('cast',),
         'add_effects': ('balloons',), 'mode_expand': ('transform', 'pages'), 'v64_vt_grp_reshape': ('nodes', 'transform'), 'v56_add_texture': ('layers', 'tones'), 'v53_quick_text': ('write', 'balloons', 'insert'),
         'add_text': ('insert', 'write'), 'add_shape': ('insert', 'science'), 'add_background': ('insert', 'pages'), 'add_image': ('insert',), 'add_model3d': ('insert',),
         'edit_nodes': ('nodes', 'lines', 'transform'), 'edit_lines': ('nodes', 'lines', 'transform'), 'v43_harmonize': ('cast', 'insert'), 'v43_place': ('cast', 'insert')}
IGNORE_LABELS = {S['tr']['back'], 'Yakınlaştırma %100, ekrana sığdır'}


def step_keys(cap, ex):
    """Örneğin videosundaki adım adları (marks.tsv sırası)."""
    for p in (os.path.join(cap, 'showcase/tr', ex['video'], 'marks.tsv'), os.path.join(cap, 'showcase/tr', 'template-' + ex['video'].replace('-', '_'), 'marks.tsv')):
        if os.path.exists(p): return [r.split('\t')[0] for r in open(p).read().split('\n') if r]
    return [str(n) for n in range(len(ex['steps']))]


def use_tools(cid, cap, examples, groups):
    """Adımda kullanılan araçlar: anlatım/altyazı cümlesi ([use]) ve araç sayfalarına bağlantılar."""
    basics = next((e for e in examples if e['id'] == 'basics'), None)
    for ex in examples:
        for n, (step, u) in enumerate(zip(ex['steps'], usage.steps(cid, ex, groups, basics, S, step_keys(cap, ex)))):
            say = usage.sentence(step, u)
            if say: step['use'] = say
            step['tools'] = list(dict.fromkeys(r for _, _, r in u['tools'] if r))
            for g in groups:
                for t in g['tools']:
                    if f"{g['id']}/{t['id']}" in step['tools']: t['steps'].append({'example': ex['id'], 'step': n})


def link_examples(examples, groups):
    """Örnek adımının metninde adı geçen araçlar bağlanır; araç sayfası da örneklerdeki yerini gösterir."""
    for ex in examples:
        for n, step in enumerate(ex['steps']):
            for g in groups:
                for t in g['tools']:
                    name = t['name']['tr']
                    if len(name) > 3 and re.search(r'(?<!\w)' + re.escape(name) + r'(?!\w)', step['text']['tr'], re.I) and not any(r.endswith('/' + t['id']) for r in step['tools']) and len(step['tools']) < 5:
                        step['tools'].append(f"{g['id']}/{t['id']}"); t['steps'].append({'example': ex['id'], 'step': n})


def related(groups):
    for g in groups:
        ids = [t['id'] for t in g['tools']]
        for i, t in enumerate(g['tools']):
            near = [ids[j] for j in (i - 2, i - 1, i + 1, i + 2, i + 3) if 0 <= j < len(ids)]
            t['related'] = near[:4]


# --- ayrıntılı örnekler (V64ShowcaseTest) ----------------------------------------------------------------------------
SHOWCASE = {
    'artistic': ['art-lighthouse', 'art-sunflowers'], 'vector': ['vector-city', 'vector-isometric', 'vector-badge'], 'comic': ['template-comic_story_chase', 'template-comic_story_manga', 'template-comic_story_strip'],
    'notes': ['notes-cell', 'notes-lab', 'notes-physics'], 'kids': ['kids-ocean'], '3d': ['sketch3d'],
}
STORY = {}
for line in open(os.path.join(HERE, 'showcase/texts.txt'), encoding='utf8'):
    if line.strip() and line[0] != '#':
        k, *v = line.rstrip('\n').split('|')
        if len(v) == len(LANGS): STORY[k] = dict(zip(LANGS, v))


def showcase(cid, cap, web, used):
    """Bölümün ayrıntılı örnekleri: video, adım görüntüleri ve adımların videodaki yeri (altyazıyı site bunlardan üretir)."""
    templates = {t['id']: t for t in json.load(open(os.path.join(HERE, '../../android/app/src/main/assets/templates/catalog.json'), encoding='utf8'))['templates']}
    out = []
    for sid in SHOWCASE[cid]:
        have = [l for l in ('tr', 'en') if os.path.exists(os.path.join(cap, 'showcase', l, sid + '.mp4'))]
        if not have: print('örnek videosu yok:', sid); continue
        eid = sid.replace('template-', '').replace('_', '-')
        size = None
        for l in ('tr', 'en'):
            src = os.path.join(cap, 'showcase', l if l in have else have[0])
            d = os.path.join(web, 'public/docs', l); os.makedirs(d, exist_ok=True)
            open(os.path.join(d, eid + '.mp4'), 'wb').write(open(os.path.join(src, sid + '.mp4'), 'rb').read()); used[l].add(eid + '.mp4')
            for f in sorted(glob.glob(os.path.join(src, sid, 'step-*.jpg'))):
                name = f"{eid}-{re.search(r'step-(.+)[.]jpg', f)[1]}.webp"
                im = Image.open(f).convert('RGB'); im = im.resize((720, round(im.height * 720 / im.width)), Image.LANCZOS); size = im.size
                im.save(os.path.join(d, name), quality=82, method=5); used[l].add(name)
        base = os.path.join(cap, 'showcase', have[0])
        secs = float(open(os.path.join(base, sid + '.txt')).read())
        marks = [l.split('\t') for l in open(os.path.join(base, sid, 'marks.tsv')).read().split('\n') if l]
        if sid.startswith('template-'):
            t = templates[sid[9:]]; title = {l: t['names'].get(l) or t['names']['en'] for l in LANGS}; intro = {l: t['hints'].get(l) or t['hints']['en'] for l in LANGS}; prefix = 'comic' if cid == 'comic' else 'notes'
        else: title, intro, prefix = STORY[sid], STORY[sid + '.intro'], sid
        steps = [{'title': STORY[f'{prefix}.{k}'], 'text': STORY[f'{prefix}.{k}.text'], 'shot': f'{eid}-{i + 1}', 'at': round(int(f) / 20, 1), 'tools': []} for i, (k, f) in enumerate(marks)]
        out.append({'id': eid, 'title': title, 'intro': intro, 'video': eid, 'poster': f'{eid}-{len(steps)}', 'seconds': round(secs), 'size': list(size), 'captions': True, 'steps': steps})
    return out


def video_info(cap, web, used, gid):
    secs = 0
    for l in ('tr', 'en'):
        src = os.path.join(cap, 'video', l, gid + '.mp4')
        if not os.path.exists(src): src = os.path.join(cap, 'video', 'tr', gid + '.mp4')
        if not os.path.exists(src): return 0
        dst = os.path.join(web, 'public/docs', l, gid + '.mp4')
        if not os.path.exists(dst) or os.path.getmtime(dst) < os.path.getmtime(src): open(dst, 'wb').write(open(src, 'rb').read())
        used[l].add(gid + '.mp4')
        secs = float(open(os.path.splitext(src)[0] + '.txt').read())
    return round(secs)


# 3B çizim: aracın açıldığı düğme (yoksa grubun modu) ve alt seçenekleri
PANEL3 = {'v59_sk_library': 'v58_sk_brush_settings', 'v58_sk_symmetry': 'v58_sk_guides', 'v58_sk_assist': 'v58_sk_guides', 'v58_sk_surface_draw': 'v58_sk_guides',
          'v58_sk_paint_model': 'sk3_mode_draw', 'v58_sk_light_presets': 'v58_sk_light_studio', 'v58_sk_exposure': 'v58_sk_light_studio', 'sk3_light_dir': 'v58_sk_light_studio', 'sk3_light_height': 'v58_sk_light_studio',
          'model3d_save': '', 'undo': '', 'redo': '', 'sk3_props': '', 'v59_sk_pack_models': 'sk3_mode_add'}
OPTIONS3 = {
    'v59_sk_library': fam('v59b_sk_cat_', 'pencil', 'ink', 'paint', 'dry', 'effect', 'personal'), 'v58_sk_brush_settings': fam('v59_sk_sec_', 'tip', 'grain', 'path', 'wet', 'color', 'material') + [('v59_sk_dual', None), ('v59_sk_save_personal', None)],
    'v58_sk_assist': [('v58_sk_assist_grid', None), ('v58_sk_assist_iso', None), ('sk3_perspective', None)], 'v58_sk_symmetry': fam('v58_sk_sym_', 'mirrored', 'quad', 'radial', 'count') + fam('v59_sk_sym_', 'axis', 'center_pick', 'center_reset'),
    'v58_sk_guides': fam('v59_sk_grid_', 'show', 'spacing', 'width', 'opacity') + [('v59_sk_horizon', None)], 'v58_sk_light_presets': fam('v58_sk_preset_', 'daylight', 'indoor', 'night', 'overcast', 'studio', 'sunset') + fam('v59_sk_preset_', 'candle', 'golden', 'moonlight', 'neon', 'rim'),
    'v58_sk_light_studio': fam('v58_sk_light_', 'add', 'hue', 'sat', 'intensity', 'remove'), 'v59_sk_paint_channel': fam('v59_sk_channel_', 'color', 'rough', 'metal'), 'v56_sk_grp_style': fam('sk3_style_', 'soft', 'toon', 'lines'),
    'v59_sk_texture_adjust': fam('v59_sk_adj_', 'hue', 'saturation', 'lightness', 'balance', 'curve', 'black', 'mid', 'white'), 'v59_sk_project_photo': fam('v59_sk_project_', 'x', 'y', 'scale', 'rotation', 'skew'),
    'sk3_video': fam('v58_sk_video_', 'motion', 'size', 'zoom', 'ease', 'transparent') + [('v56_video_degrees', None), ('sk3_video_format', None)],
}
INSTANT3 = {'sk3_delete', 'sk3_flip', 'sk3_duplicate', 'sk3_ground', 'sk3_select_all', 'sk3_snap', 'sk3_glow'}


def sketch3d(cap, web, used, missing):
    rows = [l.rstrip('\n').split('|') for l in open(os.path.join(HERE, 'tools3d.txt'), encoding='utf8') if l.strip() and l[0] != '#']
    tsv = {l: [r.rstrip('\n').split('\t') for r in open(os.path.join(cap, 'SKETCH3D', l if os.path.exists(os.path.join(cap, 'SKETCH3D', l, 'tools.tsv')) else 'tr', 'tools.tsv'), encoding='utf8')] for l in ('tr', 'en')}

    def shot(mode):
        name = 'sketch3d-' + mode.lower()
        for l in ('tr', 'en'):
            src = os.path.join(cap, 'SKETCH3D', l, mode + '.png')
            if not os.path.exists(src): src = os.path.join(cap, 'SKETCH3D', 'tr', mode + '.png')
            if name + '.webp' not in used[l]:
                im = Image.open(src).convert('RGB')
                im.resize((540, round(im.height * 540 / im.width)), Image.LANCZOS).save(os.path.join(web, 'public/docs', l, name + '.webp'), quality=78, method=5); used[l].add(name + '.webp')
        return name

    order = ['draw', 'plane', 'select', 'add', 'paint', 'view', 'layers', 'file']
    GROUP = {'select': ('sk3_mode_select', 'SELECT', 'sk3_intro_shape'), 'draw': ('sk3_mode_draw', 'DRAW', 'sk3_intro_draw'), 'plane': ('sk3_mode_plane', 'PLANE', 'sk3_intro_plane'), 'add': ('sk3_mode_add', 'ADD', None),
             'view': ('sk3_mode_view', 'VIEW', 'sk3_intro_view'), 'layers': ('sk3_layers', 'SELECT', None), 'paint': ('v58_sk_paint_settings', 'PAINT', None), 'file': ('more_options', 'MENU', None)}
    HOW3 = {'draw': ['open', 'draw_free'], 'plane': ['open', 'instant'], 'add': ['open', 'then_edit'], 'view': ['open', 'adjust'], 'layers': ['open', 'adjust'], 'paint': ['open', 'rub'], 'file': ['open']}
    groups, labels = [], set()
    W, H = Image.open(os.path.join(cap, 'SKETCH3D/tr/DRAW.png')).size
    for gid in order:
        menu, screen, intro = GROUP[gid]
        title = text('v58_sk_paint_model') if gid == 'paint' else text('v56_sk_menu_file') if gid == 'file' else text(menu)
        tools = []
        for r in rows:
            if r[0] != gid: continue
            key = r[1]; nm = clean(text(key)); labels.add(nm['tr'])
            m = PANEL3.get(key, menu)
            if gid == 'select': how = [phrase('tap_item', None, nm), phrase('open', m, nm), phrase('instant' if key in INSTANT3 else 'handles', None, nm)]
            elif m == '': how = [phrase('open_bar', None, nm)]
            else: how = [phrase(x, m, nm) for x in (HOW3[gid] if key not in ('v58_sk_symmetry', 'v58_sk_assist', 'v58_sk_guides', 'v58_sk_brush_settings') else ['open', 'adjust', 'draw_free'])]
            t = {'id': slug(key).replace('sk3-', '').replace('sk-', '').replace('model3d-', ''), 'name': nm, 'text': dict(zip(LANGS, r[2:])), 'steps': [], 'how': how, 'tips': [phrase('tip_undo' if gid != 'file' else 'tip_zoom', None, nm)], 'shot': shot(screen)}
            if gid == 'file': t.pop('tips')
            if m: t['mode'] = text(m)
            at = next((x for x in tsv['tr'] if x[0] == screen and x[1] == nm['tr']), None)
            if at:
                x0, y0, x1, y1 = (int(v) for v in at[2:6])
                if x0 >= 0 and x1 <= W and y1 <= H and x1 > x0: t['spot'] = [round(x0 / W, 4), round(y0 / H, 4), round((x1 - x0) / W, 4), round((y1 - y0) / H, 4)]
            if key in OPTIONS3:
                for n, _ in OPTIONS3[key]:
                    assert n in S['tr'], n
                    labels.add(clean(text(n))['tr'])
                t['options'] = [dict(name=clean(text(n)), **({'text': OPTION_TEXT[n]} if n in OPTION_TEXT else {})) for n, _ in OPTIONS3[key]]
            tools.append(t)
        it = {l: S[l][intro].split(':', 1)[-1].split('：', 1)[-1].strip() for l in LANGS} if intro else WEB[gid + '3d']
        groups.append({'id': gid, 'name': title, 'intro': it, 'shot': shot(screen), 'tools': tools, 'guide': []})
    # Ekrandaki her düğmenin belgesi olmalı (fırça adları ve renk kutuları dışında)
    skip = {S['tr'][k] for k in ('back', 'more_options', 'sk3_layers', 'v58_sk_paint_settings', 'sk3_mode_draw', 'sk3_mode_plane', 'sk3_mode_select', 'sk3_mode_add', 'sk3_mode_view', 'model3d_more_colors')} | {'bg'}
    for r in tsv['tr']:
        if r[1] not in labels and r[1] not in skip and not (len(r) > 6 and r[6].startswith('sketch3d_brush_')): missing.append(f'3B {r[0]}: {r[1]}')
    related(groups)
    poster = 'EXAMPLE' if os.path.exists(os.path.join(cap, 'SKETCH3D/tr/EXAMPLE.png')) else 'SELECT'
    examples = showcase('3d', cap, web, used)
    use_tools('3d', cap, examples, groups)
    link_examples(examples, groups)
    return {'id': '3d', 'name': WEB['3d']['name'], 'intro': WEB['3d']['intro'], 'shot': examples[0]['poster'] if examples else shot(poster), 'size': examples[0]['size'] if examples else [540, 1171], 'examples': examples, 'groups': groups}


if __name__ == "__main__": main(*sys.argv[1:3])
