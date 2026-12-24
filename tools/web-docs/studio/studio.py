"""Örnek videoların çekim betikleri için komut üreticisi. Her işlev uygulamadaki gerçek bir düğmeye dokunur ya da tuvalde
parmak sürükler; komutları `V64StudioVideoTest` (Android) sırayla uygular ve kareleri çeker. Kullanılan araçlar `note` ile
işaretlenir: videonun şeridi ve anlatımı bu işaretlerden gelir."""
import json, math, os, sys, time
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'showcase'))

NAMES = {  # ekrandaki ad: tr, en
    'draw': ('Çiz', 'Draw'), 'select': ('Seç', 'Select'), 'edit': ('Düzenle', 'Edit'), 'add': ('Ekle', 'Add'),
    'lasso': ('Kement dolgu', 'Lasso fill'), 'gradient': ('Gradyan', 'Gradient'), 'brushes': ('Fırça Seç', 'Select brush'),
}


def flat(pts): return [round(v, 1) for p in pts for v in p]


class Studio:
    def __init__(self, id, kind, w, h, lang='tr', name=None, vector=False):
        self.id, self.kind, self.w, self.h, self.lang = id, kind, w, h, lang
        self.i = 0 if lang == 'tr' else 1
        self.ops, self.mode, self.tool, self.col, self.br = [], 'draw', None, None, None
        self.known, self.brush_state = set(), {}
        self.op('open', name=name or id, w=w, h=h, kind=kind)

    def op(self, op, **k): self.ops.append({'op': op, **k}); return self
    def n(self, key): return NAMES[key][self.i]

    # --- kayıt
    def step(self, key): self.op('mark', key=key)
    def note(self, *tools): self.op('note', text=','.join(tools))
    def speed(self, n): self.op('speed', n=n)
    def hold(self, s): self.op('hold', s=s)

    # --- ortak
    def go(self, mode):
        if self.mode != mode: self.op('tap', cd=self.n(mode)); self.mode = mode; self.tool = None

    def beat(self): self.op('note', text='beat')
    def outside(self): self.op('xy', x=60, y=1500, after=3)


class Art(Studio):
    """Sanatsal ve vektörel çizim düzenleyicisi."""
    BR = {'SOFT': ('Yumuşak Fırça', 'Soft brush'), 'HARD': ('Sert Fırça', 'Hard brush'), 'INK': ('Mürekkep Kalemi', 'Ink pen'), 'PENCIL': ('Kalem', 'Pencil'),
          'AIR': ('Airbrush', 'Airbrush'), 'WATER': ('Sulu Boya', 'Watercolor'), 'TECH': ('Teknik Kalem', 'Technical pen'), 'CHALK': ('Pastel Boya', 'Pastel'), 'CLOUD': ('Bulut / Duman', 'Cloud / Smoke')}

    def prepare(self):
        """Kayıttan önce: renk penceresi kenara alınır, sayfa ipucu yazısının üstünde kalacak kadar küçülür."""
        self.op('tap', tag='tool_color'); self.op('slide', tag='window_drag:sheet', x1=14); self.outside()
        self.op('zoom', x=self.w / 2, y=self.h / 2, k=.92, tx=PAGE_X, ty=PAGE_Y); self.hold(.5)

    def color(self, hex):
        if self.col == hex: return
        self.go('draw'); self.note('color'); self.op('tap', tag='tool_color', after=3); self.op('type', tag='color_hex', value=hex); self.hold(.25); self.outside(); self.col = hex

    def lasso(self, pts, hex=None, s=.6, op=1.0):
        """Kement dolgu: çevrelenen alan fırçanın rengi ve opaklığıyla dolar (opaklık önce fırçada ayarlanır)."""
        if self.br is None or self.br[2] != op: self.brush('HARD', 20, op, hex)
        if hex: self.color(hex)
        self.go('select')
        if self.tool != 'lasso': self.op('tap', cd=self.n('lasso'), after=3); self.tool = 'lasso'
        self.note('lasso'); self.op('draw', p=flat(pts + [pts[0]]), s=s)

    def brush(self, name, size, op=1.0, hex=None):
        """Tüm fırçalar'dan fırçayı seçer, boyutunu ve opaklığını ayarlar."""
        self.go('draw')
        if self.br != (name, size, op):
            self.note('brush:' + name); self.op('tap', cd=self.n('brushes')); self.hold(.3); self.op('tap', text=self.BR[name][self.i]); self.hold(.3)
            self.op('slide', tag='brush_size_slider', x0=.5, x1=PAD + (1 - 2 * PAD) * math.log(size) / math.log(380)); self.op('slide', slider=True, n=1, x0=.9, x1=1.0 if op == 1 else PAD + (1 - 2 * PAD) * (op - .05) / .95); self.hold(.2); self.outside(); self.br = (name, size, op)
        if hex: self.color(hex)
        self.tool = 'brush'

    def stroke(self, pts, s=.6): self.note('stroke'); self.op('draw', p=flat(pts), s=s)
    def dot(self, x, y, hold=1): self.note('stroke'); self.op('at', x=round(x, 1), y=round(y, 1), hold=hold, after=1)

    def gradient(self, stops, at, radial=False):
        """Düzenle › Gradyan: duraklar yazılır, sonra [at] noktalarına dokunulur (boş yer: kâğıt)."""
        self.go('edit'); self.note('gradient'); self.op('tap', cd=self.n('gradient')); self.hold(.4)
        for i, c in enumerate(stops):
            if i >= 2: self.op('tap', tag=f'v64_grad_stop_{i - 1}', after=2); self.op('tap', tag='v64_grad_add', after=2)
            self.op('tap', tag=f'v64_grad_stop_{i}', after=2); self.op('type', tag='color_hex', value=c)
        self.op('tap', tag='v64_bucket_start'); self.hold(.2)
        for p in at: self.op('at', x=p[0], y=p[1], hold=2, after=6)
        self.mode = 'select'; self.tool = None


class Vec(Art):
    """Vektörel çizim: yatay sayfa, alttaki panelin üstünde kalır."""
    SHAPE = {'rect': ('Dikdörtgen', 'Rectangle'), 'round': ('Yuvarlak Köşeli', 'Rounded rectangle'), 'line': ('Doğru Parçası', 'Line Segment')}

    def prepare(self):
        self.op('tap', tag='tool_color'); self.op('slide', tag='window_drag:sheet', x1=14); self.outside()
        self.op('zoom', x=self.w / 2, y=self.h / 2, k=.80, tx=PAGE_X, ty=440); self.hold(.5)

    def tap(self, x, y, after=2): self.op('at', x=round(x, 1), y=round(y, 1), hold=1, after=after)

    def pen(self, pts, hex=None, closed=True, after=1):
        """Kalem aracı: her noktaya dokunulur, ilk noktaya dönünce yol kapanır. (x, y, dx, dy): sürükleyerek eğri noktası."""
        if hex: self.color(hex)
        self.go('draw')
        if self.tool != 'pen': self.op('tap', tag='tool_pen'); self.tool = 'pen'
        self.note('pen')
        for p in pts:
            if len(p) == 4: self.op('draw', p=flat([p[:2], (p[0] + p[2], p[1] + p[3])]), s=.35)
            else: self.tap(*p, after=after)
        if closed: self.tap(*pts[0][:2], after=3)
        elif closed is False: self.op('tap', cd=('Yolu bitir', 'Finish path')[self.i])

    def bucket(self, hex, *at):
        """Çiz › Boya kutusu: renk seçilir, sonra boyanacak şekillere dokunulur."""
        self.go('draw'); self.note('bucket'); self.op('tap', tag='tool_fill'); self.op('type', tag='color_hex', value=hex); self.hold(.25); self.op('tap', tag='v64_bucket_start')
        for p in at: self.tap(*p, after=4)
        self.mode, self.tool = 'select', None

    def shape(self, kind, x0, y0, x1, y1, hex=None):
        if hex: self.color(hex)
        self.mode = None; self.go('add'); self.note('shape'); self.op('tap', cd=('Şekil ekle', 'Add shape')[self.i]); self.hold(.3)
        self.op('tap', text=self.SHAPE[kind][self.i]); self.hold(.2); self.op('draw', p=flat([(x0, y0), (x1, y1)]), s=.6); self.mode, self.tool = 'move', None

    def circle(self, cx, cy, r, hex=None):
        if hex: self.color(hex)
        self.go('draw'); self.note('circle'); self.op('tap', tag='tool_v64_vt_circle'); self.op('draw', p=flat([(cx - r, cy - r), (cx + r, cy + r)]), s=.8); self.mode, self.tool = 'move', None

    def grid(self, cols, rows, gx=None, gy=None):
        """Düzenle › Nesne › Tekrarla › Izgara (seçili şekil): sütun, satır ve aralıklar kaydırıcıyla verilir; panel aşağı kaydırılır."""
        self.mode = None; self.go('edit'); self.note('repeat'); self.op('tap', cd=('Nesne', 'Object')[self.i]); self.hold(.4); self.op('tap', tag='v56_objcat_repeat'); self.hold(.5); self.op('tap', tag='v56_repeat_grid'); self.hold(.4)
        at = lambda v, lo, hi: PAD + (1 - 2 * PAD) * (v - lo) / (hi - lo) - .025  # .025: sürüklemenin başlama payı
        self.op('slide', tag='v56_repeat_cols', x0=.5, x1=at(cols, 1, 20)); up = lambda: self.op('swipe', p=[700, 1470, 700, 1340], s=.4)
        up(); self.op('slide', tag='v56_repeat_rows', x0=.5, x1=at(rows, 1, 20))
        if gx is not None: up(); self.op('slide', tag='v56_repeat_gapx', x0=.5, x1=at(gx, 0, 200))
        if gy is not None: up(); self.op('slide', tag='v56_repeat_gapy', x0=.5, x1=at(gy, 0, 200))
        self.hold(.4); self.op('tap', tag='v56_repeat_apply'); self.hold(.3); self.close(); self.mode = 'edit'

    def clear(self):
        self.mode = None; self.go('select'); self.op('tap', text=('Seçimi temizle', 'Clear selection')[self.i])

    def close(self): self.op('tap', tag='v56_tab_close'); self.tool = None


class Kids(Studio):
    """Çocuk modu: büyük renkli düğmeler; sayfa, alttaki boya panelinin üstünde kalacak kadar küçülür."""
    COL = {'red': ('Kırmızı', 'Red'), 'orange': ('Turuncu', 'Orange'), 'yellow': ('Sarı', 'Yellow'), 'lime': ('Açık yeşil', 'Light green'), 'green': ('Yeşil', 'Green'), 'teal': ('Turkuaz', 'Turquoise'), 'blue': ('Mavi', 'Blue'),
           'purple': ('Mor', 'Purple'), 'pink': ('Pembe', 'Pink'), 'brown': ('Kahverengi', 'Brown'), 'black': ('Siyah', 'Black'), 'white': ('Beyaz', 'White')}
    SEA = {'fish': ('Balık', 'Fish'), 'octopus': ('Ahtapot', 'Octopus'), 'whale': ('Balina', 'Whale'), 'crab': ('Yengeç', 'Crab'), 'star': ('Deniz yıldızı', 'Starfish'), 'jelly': ('Denizanası', 'Jellyfish'), 'turtle': ('Kaplumbağa', 'Turtle')}

    def prepare(self): self.hold(1); self.op('zoom', x=self.w / 2, y=self.h / 2, k=.665, tx=870, ty=340); self.hold(.5)

    def pick(self, tool, note):
        if self.tool != tool: self.note(note); self.op('tap', tag='simple_tool_' + tool); self.hold(.3); self.tool = tool

    def background(self, c): self.pick('background', 'k_background'); self.op('tap', cd=self.COL[c][self.i]); self.hold(.5); self.outside(); self.tool = None

    def paint(self, size=None, c=None):
        """Boya: fırça boyu (0 ince, 1 orta, 2 kalın) ve renk."""
        self.pick('paint_brush', 'k_paint'); self.note('k_paint')
        if size is not None: self.op('tap', tag=f'kids_brush_size_{size}')
        if c: self.op('tap', cd=self.COL[c][self.i])

    def stroke(self, pts, s=.6): self.op('draw', p=flat(pts), s=s)

    def shape(self, id, x0, y0, x1, y1):
        self.tool = None; self.pick('shape', 'k_shapes'); self.op('tap', text=('Deniz', 'Sea')[self.i]); self.hold(.4); self.op('tap', text=self.SEA[id][self.i]); self.hold(.3); self.op('draw', p=flat([(x0, y0), (x1, y1)]), s=.7); self.tool = None

    def bucket(self, c, *at):
        self.pick('paint', 'k_bucket'); self.note('k_bucket'); self.op('tap', cd=self.COL[c][self.i])
        for x, y in at: self.op('at', x=x, y=y, hold=1, after=4)


PAD, PAGE_X, PAGE_Y = .03, 886, 640


def send(ops, live=os.environ.get('DG_STUDIO', '/tmp/live'), timeout=3600):
    out, inp = live + '/out.txt', live + '/in.json'
    if os.path.exists(out): os.remove(out)
    open(live + '/in.tmp', 'w', encoding='utf8').write(json.dumps(ops, ensure_ascii=False)); os.rename(live + '/in.tmp', inp)
    t = time.time()
    while time.time() - t < timeout:
        if os.path.exists(out): time.sleep(.05); return open(out, encoding='utf8').read()
        time.sleep(.1)
    return 'zaman aşımı'
