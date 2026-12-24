"""Örnek videolardaki çizimlerin yapı taşları: eğriler, şekiller ve fırça izleri (tuval koordinatı) ve önizleme."""
import json, math, random
from math import cos, pi, sin

W, H = 1200, 1600


def smooth(pts, closed=False, n=8):
    """Noktalardan geçen yumuşak eğri (Catmull-Rom)."""
    m = len(pts)
    out = []
    rng = range(m if closed else m - 1)
    for i in rng:
        g = (lambda k: pts[k % m]) if closed else (lambda k: pts[max(0, min(m - 1, k))])
        a, b, c, d = g(i - 1), g(i), g(i + 1), g(i + 2)
        for j in range(n):
            t = j / n
            out.append(tuple(.5 * (2 * b[q] + (c[q] - a[q]) * t + (2 * a[q] - 5 * b[q] + 4 * c[q] - d[q]) * t * t + (3 * b[q] - a[q] - 3 * c[q] + d[q]) * t ** 3) for q in (0, 1)))
    if not closed: out.append(tuple(pts[-1]))
    return out


def ell(cx, cy, rx, ry=None, a0=0, a1=360, n=None, rot=0):
    ry = rx if ry is None else ry
    n = n or max(12, min(72, int(max(rx, ry) * .6) + 10))
    c, s = cos(math.radians(rot)), sin(math.radians(rot))
    out = []
    for i in range(n + 1):
        a = math.radians(a0 + (a1 - a0) * i / n)
        x, y = rx * cos(a), ry * sin(a)
        out.append((cx + x * c - y * s, cy + x * s + y * c))
    return out


def rect(x, y, w, h): return [(x, y), (x + w, y), (x + w, y + h), (x, y + h)]


def rrect(x, y, w, h, r):
    r = min(r, w / 2, h / 2)
    return ell(x + w - r, y + r, r, r, -90, 0, 8) + ell(x + w - r, y + h - r, r, r, 0, 90, 8) + ell(x + r, y + h - r, r, r, 90, 180, 8) + ell(x + r, y + r, r, r, 180, 270, 8)


def move(pts, dx, dy, k=1, rot=0, kx=None, o=(0, 0)):
    c, s = cos(math.radians(rot)), sin(math.radians(rot))
    kx = k if kx is None else kx
    return [(o[0] + dx + ((x - o[0]) * kx) * c - ((y - o[1]) * k) * s, o[1] + dy + ((x - o[0]) * kx) * s + ((y - o[1]) * k) * c) for x, y in pts]


def mix(a, b, t):
    p = lambda h: [int(h[i:i + 2], 16) for i in (1, 3, 5)]
    return '#%02X%02X%02X' % tuple(round(x + (y - x) * t) for x, y in zip(p(a), p(b)))


def ridge(x0, x1, y, amp, seed, step=40, rough=.5, base=None):
    """Dağ/tepe sırtı: iki uç arası kırık çizgi; [base] verilirse aşağı kapanır."""
    r = random.Random(seed)
    pts = {0: r.uniform(-1, 1), 1: r.uniform(-1, 1)}
    k = 1.0
    xs = [0, 1]
    while (x1 - x0) * (xs[1] - xs[0]) > step:
        nx = []
        for a, b in zip(xs, xs[1:]):
            m = (a + b) / 2
            pts[m] = (pts[a] + pts[b]) / 2 + r.uniform(-1, 1) * k
            nx += [a, m]
        xs = nx + [1]
        k *= rough
    out = [(x0 + (x1 - x0) * t, y + pts[t] * amp) for t in xs]
    return out if base is None else out + [(x1, base), (x0, base)]


class Scene:
    def __init__(self, id, kind, w=W, h=H, paper=None):
        self.d = {'id': id, 'kind': kind, 'w': w, 'h': h, 'paper': paper, 'steps': []}

    def step(self, key, mode='DRAW', seconds=5):
        self.d['steps'].append({'key': key, 'mode': mode, 'seconds': seconds, 'items': []})

    def add(self, **k): self.d['steps'][-1]['items'].append(k)

    def shape(self, paths, fill=None, grad=None, angle=90, radial=False, stroke=None, sw=0, op=1, how=None, weight=1):
        """[paths] tek yol ya da yol listesi; yol nokta listesi ya da sözlük (p, closed, fill, stroke, w)."""
        if paths and isinstance(paths[0], tuple): paths = [paths]
        sub = []
        for p in paths:
            q = dict(p) if isinstance(p, dict) else {'p': p}
            q.setdefault('closed', True)
            q['p'] = [round(v, 1) for xy in q['p'] for v in xy]
            sub.append(q)
        self.add(t='shape', paths=sub, fill=fill, grad=grad, angle=angle, radial=radial, stroke=stroke, sw=sw, op=op, how=how or ('trace' if len(sub) == 1 else 'reveal'), weight=weight)

    def line(self, paths, color, sw, op=1, how=None, weight=1):
        if paths and isinstance(paths[0], tuple): paths = [paths]
        self.shape([{'p': p, 'closed': False} for p in paths], stroke=color, sw=sw, op=op, how=how or 'reveal', weight=weight)

    def brush(self, brush, color, size, pts, op=1, weight=1):
        self.add(t='brush', b=brush, c=color, s=size, p=[round(v, 1) for xy in pts for v in xy], op=op, weight=weight)

    def text(self, key, x, y, size, color, font='POPPINS', bold=True, align='CENTER'):
        self.add(t='text', key=key, x=x, y=y, size=size, color=color, font=font, bold=bold, align=align, weight=1)

    def layer(self, blend): self.add(t='layer', blend=blend, weight=0)

    def save(self, folder):
        json.dump(self.d, open(f'{folder}/{self.d["id"]}.json', 'w'), separators=(',', ':'))
        return self


def preview(d, path, scale=.5):
    """Uygulamanın çizicisi yerine hızlı önizleme (Pillow)."""
    import cairocffi as cairo
    w, h = int(d['w'] * scale), int(d['h'] * scale)
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, w, h); c = cairo.Context(s); c.scale(scale, scale)
    rgb = lambda x: [int(x[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    c.set_source_rgb(1, 1, 1); c.paint()
    if d['paper']:
        g = cairo.LinearGradient(0, 0, 0, d['h'])
        for i, x in enumerate(d['paper']): g.add_color_stop_rgb(i / (len(d['paper']) - 1), *rgb(x))
        c.set_source(g); c.paint()
    blend = None
    for st in d['steps']:
        for it in st['items']:
            if it['t'] == 'layer':
                blend = it['blend']; continue
            c.set_operator({'SCREEN': cairo.OPERATOR_SCREEN, 'MULTIPLY': cairo.OPERATOR_MULTIPLY}.get(blend, cairo.OPERATOR_OVER))
            if it['t'] == 'text':
                c.set_source_rgb(*rgb(it['color'])); c.select_font_face('sans', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(it['size'])
                e = c.text_extents(it['key']); c.move_to(it['x'] - e[2] / 2, it['y'] + e[3] / 2); c.show_text(it['key']); continue
            if it['t'] == 'brush':
                p = list(zip(it['p'][::2], it['p'][1::2])); c.new_path(); c.move_to(*p[0]); [c.line_to(*q) for q in p[1:]]
                c.set_source_rgba(*rgb(it['c']), it['op'] * .8); c.set_line_width(it['s']); c.set_line_cap(1); c.set_line_join(1); c.stroke(); continue
            xs = [v for q in it['paths'] for v in q['p'][::2]]; ys = [v for q in it['paths'] for v in q['p'][1::2]]
            x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
            for q in it['paths']:
                p = list(zip(q['p'][::2], q['p'][1::2])); c.new_path(); c.move_to(*p[0]); [c.line_to(*z) for z in p[1:]]
                if q['closed']: c.close_path()
                if q['closed'] and (q.get('fill') or it['fill'] or it['grad']):
                    if q.get('fill') or not it['grad']: c.set_source_rgba(*rgb(q.get('fill') or it['fill']), it['op'])
                    else:
                        cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
                        if it['radial']: g = cairo.RadialGradient(cx, cy, 0, cx, cy, max(x1 - x0, y1 - y0) / 2)
                        else:
                            a = math.radians(it['angle']); L = abs((x1 - x0) * cos(a)) + abs((y1 - y0) * sin(a))
                            g = cairo.LinearGradient(cx - cos(a) * L / 2, cy - sin(a) * L / 2, cx + cos(a) * L / 2, cy + sin(a) * L / 2)
                        for i, z in enumerate(it['grad']): g.add_color_stop_rgba(i / (len(it['grad']) - 1), *rgb(z), it['op'])
                        c.set_source(g)
                    c.fill_preserve()
                col = q.get('stroke') or it['stroke']; lw = it['sw'] * (q.get('w') if q.get('w') is not None else 1)
                if col and lw > 0: c.set_source_rgba(*rgb(col), it['op']); c.set_line_width(lw); c.set_line_cap(1); c.set_line_join(1); c.stroke()
                c.new_path()
    s.write_to_png(path)
