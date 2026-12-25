"""3B çizim örneği: kardan adam (gerçek arayüzde)."""
from studio import *

UNIT, CX, CY = 512, 960, 820  # bir birim (piksel), ekranın ortası


ORBIT = .4  # piksel başına derece (Sketch3DViewport)


class Solid(Studio):
    XF = {'move': 'sketch3d_xf_move', 'rotate': 'sketch3d_xf_rotate', 'scale': 'sketch3d_xf_scale'}

    def __init__(self, id, lang='tr'):
        self.id, self.lang, self.i = id, lang, 0 if lang == 'tr' else 1; self.ops, self.mode, self.tool = [], 'draw', None; self.ty = .5; self.parts = {}; self.cur = None; self.op('open3d'); self.hold(1)

    def go(self, m):
        if self.mode != m: self.op('tap', tag='sketch3d_mode_' + m); self.hold(.3); self.mode = m

    def view(self, k):
        """Görünüm › Ön, Yan, İzometrik: kamera modelin ortasına bakar (yükseklik [ty])."""
        self.go('view'); self.note('s_view'); self.op('tap', text={'front': ('Ön', 'Front'), 'side': ('Yan', 'Side'), 'iso': ('İzometrik', 'Isometric')}[k][self.i]); self.hold(.5)
        if self.parts: self.ty = (min(y - h for y, h in self.parts.values()) + max(y + h for y, h in self.parts.values())) / 2

    def py(self, y): return CY - UNIT * (y - self.ty)
    def orbit(self, deg): self.note('s_orbit'); self.drag(300, 420, -deg / ORBIT, 0, 1)
    def plane(self, k): self.go('plane'); self.note('s_plane'); self.op('tap', tag='sketch3d_plane_' + k); self.hold(.3)

    def drag(self, x0, y0, dx, dy, s=.8):
        """Nesne tam (dx, dy) kadar etkilenir: sürüklemenin ilk 36 pikseli başlama payıdır, o kadar uzatılır."""
        n = int(s * 20); L = math.hypot(dx, dy); k = 1.0
        for _ in range(30):
            step = L * k / n; m = int(36 / step + 1e-6); k = n / (n - m) if n > m else k
        self.op('swipe', p=[round(v, 1) for v in (x0, y0, x0 + dx * k, y0 + dy * k)], s=s)

    def add(self, kind):
        self.go('add'); self.note('s_' + kind); self.op('tap', tag='sketch3d_add_' + kind); self.mode = 'select'; self.hold(.5)
        self.cur = f'{kind}{len(self.parts)}'; h = .12 if kind == 'torus' else .5; self.parts[self.cur] = (h, h)

    def xf(self, k): self.go('select'); self.note('s_' + k); self.op('tap', tag=self.XF[k])
    def scale(self, k): y, h = self.parts[self.cur]; self.xf('scale'); a = 260 * math.log(1 / k) / 2; self.drag(CX, self.py(y), -a, a); self.hold(.3); self.parts[self.cur] = (y, h * k)
    def move(self, to, dx=0): y, h = self.parts[self.cur]; self.xf('move'); self.drag(CX, self.py(y), dx, -UNIT * (to - y)); self.hold(.3); self.parts[self.cur] = (to, h)


def _dab(self, color, *at):
    self.note('s_paint'); self.op('tap', tag='sketch3d_color_' + color)
    for x, y in at: self.op('swipe', p=[x, self.py(y), x + 1, self.py(y)], s=.1); self.hold(.3)


def _size(self, px): self.op('tap', tag='sketch3d_opt_size'); self.hold(.2); self.op('slide', slider=True, x0=.5, x1=PAD + (1 - 2 * PAD) * (px - 1) / 79 - .02); self.op('tap', tag='sketch3d_draw_option_close')


Solid.dab, Solid.size = _dab, _size


def snowman(lang='tr', part=99):
    v = Solid('sketch3d', lang); v.op('rec', dir=OUT(v))
    v.step('hat'); v.view('front'); v.beat(); v.add('cylinder'); v.scale(.27); v.move(1.42); v.beat(); v.add('torus'); v.scale(.44); v.move(1.33)
    v.step('head'); v.add('sphere'); v.scale(.42); v.move(1.13)
    v.beat(); v.add('cone'); v.scale(.15); v.xf('rotate'); v.op('tap', text='X'); v.hold(.2); v.drag(CX, v.py(.5), 180, 0); v.hold(.4)
    v.beat(); v.view('side'); v.plane('side'); v.go('select'); v.op('xy', x=CX, y=v.py(.5) + 14); v.hold(.3); v.op('shot', file='e.jpg'); v.move(1.12, -.26 * UNIT); v.hold(.5); v.op('shot', file='b.jpg')
    v.go('select'); v.orbit(-90); v.plane('front'); v.hold(.4); v.op('shot', file='c.jpg')
    v.step('body'); v.add('torus'); v.scale(.42); v.move(.95); v.beat(); v.add('sphere'); v.scale(.56); v.move(.75); v.beat(); v.add('sphere'); v.scale(.74); v.op('tap', text=('Zemine oturt', 'Drop to ground')[v.i]); v.hold(.5); v.op('shot', file='d.jpg'); v.parts[v.cur] = (.37, .37)
    v.view('front'); v.op('shot', file='a.jpg')
    v.step('paint'); v.go('draw'); v.note('s_paint'); v.op('tap', tag='sketch3d_paint'); v.op('tap', tag='sketch3d_opt_paint'); v.hold(.3); v.op('tap', tag='sketch3d_paint_fill'); v.hold(.3); v.op('tap', tag='sketch3d_draw_option_close'); v.op('tap', tag='sketch3d_opt_color'); v.hold(.3)
    v.beat(); v.dab('ff263238', (CX, 1.47), (CX, 1.33)); v.dab('ffe53935', (CX, .95)); v.dab('fffb8c00', (CX, 1.12)); v.op('shot', file='e.jpg')
    v.step('face'); v.op('tap', tag='sketch3d_opt_paint'); v.hold(.3); v.op('tap', tag='sketch3d_paint_fill'); v.op('tap', tag='sketch3d_draw_option_close'); v.size(15); v.op('tap', tag='sketch3d_opt_color'); v.hold(.2)
    v.dab('ff000000', (CX - 38, 1.2), (CX + 38, 1.2), (CX, .87), (CX, .76), (CX, .65))
    v.op('tap', tag='sketch3d_draw_option_close'); v.size(8); v.op('swipe', p=[c for k in range(9) for c in (CX - 48 + 12 * k, v.py(1.05) + 16 * math.sin(math.pi * k / 8))], s=.7); v.hold(.3)
    v.beat(); v.note('s_pen'); v.op('tap', tag='sketch3d_brush_pen'); v.size(12); v.op('tap', tag='sketch3d_opt_color'); v.op('tap', tag='sketch3d_color_ff8d6e63'); v.op('tap', tag='sketch3d_draw_option_close')
    for d in (-1, 1):
        for q in (((.22, .82), (.4, .93), (.6, 1.05)), ((.45, .96), (.47, 1.1)), ((.5, .99), (.64, .96))): v.op('swipe', p=[c for x, y in q for c in (CX + d * x * UNIT, v.py(y))], s=.5); v.hold(.15)
    v.op('shot', file='f.jpg')
    v.step('look'); v.view('iso'); v.hold(.6); v.go('select'); v.op('swipe', p=[300, 420, 560, 400], s=1.6); v.hold(.4); v.op('swipe', p=[1500, 420, 900, 470], s=2.4); v.hold(1); v.view('iso'); v.hold(1.5)
    v.op('done')
    return v


def OUT(v): return f"{os.environ.get('DG_FRAMES', '/tmp/studio')}/{v.lang}/{v.id}"


if __name__ == '__main__':
    lang = sys.argv[1] if len(sys.argv) > 1 else 'tr'
    v = snowman(lang); print(len(v.ops)); print(send(v.ops)[-4000:])
