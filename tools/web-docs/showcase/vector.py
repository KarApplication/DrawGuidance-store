"""Vektörel çizim örnekleri: köprülü şehir, izometrik mahalle ve dağ rozeti."""
from kit import *


def city():
    s = Scene('vector-city', 'ART', paper=['#1B1F4B', '#4A2F7A', '#A6437F', '#F0745C', '#FFC26B', '#FFE7A8'])
    r = random.Random(5)
    HZ = 1040
    s.step('sun', mode='ADD', seconds=5)
    for k, o in ((330, .12), (262, .16), (205, .22)): s.shape(ell(600, 760, k), fill='#FFE39A', op=o, how='pop', weight=.4)
    s.shape(ell(600, 760, 156), grad=['#FFF6C9', '#FFD45E', '#FF8F4E'], stroke=None)
    for k in range(7): s.shape(rect(440, 776 + k * 21, 320, 3 + k * 1.9), fill=mix('#F0805C', '#E0605E', k / 6), how='pop', weight=.12)
    for x, y, w in ((60, 250, 330), (760, 180, 380), (300, 420, 260), (840, 470, 320), (-40, 560, 300)):
        s.shape(rrect(x, y, w, 26, 13) , fill='#FFFFFF', op=.16, how='pop', weight=.25); s.shape(rrect(x + 70, y + 30, w * .55, 18, 9), fill='#FFFFFF', op=.12, how='pop', weight=.15)

    def skyline(y0, lo, hi, wmin, wmax, c1, c2, lit, seed, key, sec):
        q = random.Random(seed); s.step(key, mode='ADD', seconds=sec); x = -20
        while x < W + 10:
            w = q.uniform(wmin, wmax); d = abs((x + w / 2) - 600) / 600
            h = q.uniform(lo, hi) * (1.18 - .5 * abs(d - .55)); y = y0 - h; kind = q.randrange(6)
            body = {0: rect(x, y, w, h), 1: [(x, y + 34), (x + w * .5, y), (x + w, y + 34), (x + w, y0), (x, y0)],
                    2: [(x, y), (x + w * .62, y), (x + w * .62, y + 46), (x + w, y + 46), (x + w, y0), (x, y0)],
                    3: [(x + w * .2, y), (x + w * .8, y), (x + w * .8, y + 30), (x + w, y + 30), (x + w, y0), (x, y0), (x, y + 30), (x + w * .2, y + 30)],
                    4: ell(x + w / 2, y + w / 2, w / 2, w / 2, 180, 360, 14) + [(x + w, y0), (x, y0)], 5: [(x, y + 60), (x + w, y), (x + w, y0), (x, y0)]}[kind]
            s.shape(body, grad=[c1, c2], stroke=None, weight=.8)
            if kind in (1, 3) or q.random() < .25: s.line([[(x + w / 2, y + 4), (x + w / 2, y - q.uniform(40, 90))]], c1, 4, how='pop', weight=.1)
            nx = max(2, int(w / 24)); gx = w / (nx + .6); wins = []
            for j in range(int((h - 96) / 31)):
                for i in range(nx):
                    if q.random() < lit: wins.append({'p': rect(x + gx * (.5 + i) , y + 78 + j * 31, gx * .52, 16), 'fill': q.choice(['#FFE08A', '#FFC65C', '#FFF1C0', '#FF9E6B'])})
            if wins: s.shape(wins, fill='#FFE08A', weight=.35)
            x += w + q.uniform(-2, 9)
    skyline(HZ, 210, 380, 70, 130, '#B4568C', '#D9727A', .12, 3, 'far', 5)
    skyline(HZ, 250, 520, 84, 150, '#5B2F7E', '#83408A', .42, 8, 'middle', 7)
    skyline(HZ + 6, 130, 300, 90, 170, '#241C52', '#3B2768', .6, 19, 'near', 7)

    s.step('water', mode='ADD', seconds=6)
    s.shape(rect(-10, HZ, W + 20, 580), grad=['#F58C62', '#B44C80', '#4C2F7C', '#1B1F4B'], how='pop')
    for k in range(34):
        y = HZ + 12 + k * 15; w = (150 - k * 1.2) * r.uniform(.5, 1.25); s.shape(rrect(600 - w + r.uniform(-24, 24), y, 2 * w, 5 + k * .12, 3), fill='#FFD98A', op=.62 - k * .012, how='pop', weight=.1)
    s.shape([rrect(x := r.uniform(-30, W), HZ + 10 + 560 * r.random() ** 1.3, r.uniform(30, 120), 4, 2) for _ in range(90)], fill='#FFFFFF', op=.18, weight=1.2)

    s.step('bridge', mode='ADD', seconds=9)
    deck = lambda x: 1180 - 46 * sin(pi * (x + 60) / 1320)
    s.shape([(x, deck(x)) for x in range(-40, 1260, 40)] + [(x, deck(x) + 30) for x in range(1240, -80, -40)], grad=['#E2475B', '#7E1F4E'], stroke='#3A1238', sw=3)
    for tx in (300, 900):
        for side in (-1, 1): s.shape([(tx + side * 22, 700), (tx + side * 38, 700), (tx + side * 64, 1420), (tx + side * 40, 1420)], grad=['#FF6B6B', '#B32A54', '#5E1846'], stroke='#3A1238', sw=3)
        s.shape([rect(tx - 36, 742, 72, 20), rect(tx - 40, 868, 80, 20), rect(tx - 46, 1010, 92, 20), rect(tx - 56, 1250, 112, 24)], fill='#D63A58', stroke='#3A1238', sw=3)
        s.shape([rrect(tx - 82, 1408, 164, 46, 12)], grad=['#6B4A86', '#2C2258'], stroke='#1B1440', sw=3)
        s.shape(ell(tx, 690, 10), fill='#FFE08A', how='pop', weight=.2)
        for side in (-1, 1): s.line([[(tx + side * 14, 716 + k * 27), (tx + side * (52 + k * 24.5), deck(tx + side * (52 + k * 24.5)))] for k in range(1, 11)], '#FFD9C2', 2.6, .95, weight=1.3)
    cars = []
    for k in range(15):
        x = 20 + k * 80 + r.uniform(-14, 14); cars += [{'p': rrect(x, deck(x) - 17, 34, 14, 5), 'fill': r.choice(['#FFE08A', '#FFFFFF', '#7BD3EA', '#F79F79'])}, {'p': ell(x + 8, deck(x) - 2, 4, n=8), 'fill': '#1B1440'}, {'p': ell(x + 27, deck(x) - 2, 4, n=8), 'fill': '#1B1440'}]
    s.shape(cars, fill='#FFFFFF')

    s.step('boats', mode='ADD', seconds=6)
    def ferry(x, y, k):
        f = lambda q: move(q, x, y, k)
        s.shape(f([(-120, 0), (128, 0), (96, 44), (-96, 44)]), grad=['#FFFFFF', '#C9B6DA'], stroke='#2C2258', sw=3); s.shape(f(rect(-118, 14, 240, 9)), fill='#E2475B', how='pop', weight=.2)
        s.shape(f(rrect(-84, -34, 158, 34, 6)), fill='#F6E9F5', stroke='#2C2258', sw=3); s.shape(f(rrect(-52, -62, 84, 28, 6)), fill='#FFFFFF', stroke='#2C2258', sw=3)
        s.shape([f(rrect(-74 + i * 24, -26, 15, 15, 3)) for i in range(6)] + [f(rrect(-42 + i * 23, -55, 14, 12, 3)) for i in range(3)], fill='#FFC65C', stroke='#2C2258', sw=1.6, weight=.6)
        s.shape(f([(40, -34), (44, -88), (66, -88), (66, -34)]), grad=['#E2475B', '#8C2150'], stroke='#2C2258', sw=3)
        s.line([f([(-150, 52), (-60, 46), (40, 54), (150, 48)]), f([(-110, 62), (0, 58), (110, 64)])], '#FFFFFF', 3, .6, weight=.3)
    ferry(590, 1376, 1.05); ferry(1080, 1530, .8)
    def sail(x, y, k):
        f = lambda q: move(q, x, y, k)
        s.shape(f(smooth([(-46, 0), (-30, 22), (32, 22), (50, -4)], n=5)), fill='#2C2258'); s.shape(f([(2, -8), (2, -118), (52, -14)]), grad=['#FFFFFF', '#FFD0A8'], angle=0); s.shape(f([(-5, -8), (-5, -92), (-42, -12)]), grad=['#FFE6C8', '#F79F79'], angle=0)
    sail(130, 1330, 1.2); sail(700, 1130, .5); sail(480, 1110, .4)
    s.line([smooth([(x - 26 * k, y - 8 * k), (x - 12 * k, y - 17 * k), (x, y), (x + 12 * k, y - 17 * k), (x + 26 * k, y - 8 * k)], n=4) for x, y, k in ((190, 420, 1.2), (250, 380, 1), (300, 440, .8), (980, 350, 1.1), (1040, 390, .8), (930, 400, .7))], '#1B1440', 4)
    return s


def isometric():
    s = Scene('vector-isometric', 'ART', h=1200, paper=['#E9F4FB', '#D5E9F6'])
    r = random.Random(12); U = 62; OX, OY = 600, 462
    P = lambda x, y, z=0: (OX + (x - y) * U * .866, OY + (x + y) * U * .5 - z * U)
    INK = '#2B3A55'
    top = lambda x, y, w, d, z: [P(x, y, z), P(x + w, y, z), P(x + w, y + d, z), P(x, y + d, z)]
    left = lambda x, y, w, d, z, h: [P(x, y + d, z), P(x + w, y + d, z), P(x + w, y + d, z + h), P(x, y + d, z + h)]
    right = lambda x, y, w, d, z, h: [P(x + w, y, z), P(x + w, y + d, z), P(x + w, y + d, z + h), P(x + w, y, z + h)]

    def box(x, y, w, d, z, h, c, sw=2.5, how='trace', weight=.5):
        s.shape([{'p': left(x, y, w, d, z, h), 'fill': mix(c, '#2B3A7A', .18)}, {'p': right(x, y, w, d, z, h), 'fill': mix(c, '#1E2A5E', .38)}, {'p': top(x, y, w, d, z + h), 'fill': mix(c, '#FFFFFF', .22)}], fill=c, stroke=INK, sw=sw, how='reveal' if how == 'trace' else how, weight=weight)

    def windows(x, y, w, d, z, floors, nl, nr, col='#BFE6FA', fh=.86):
        out = []
        for f in range(floors):
            for i in range(nl):
                a = x + (i + .22) * w / nl; b = a + .56 * w / nl; z0 = z + f * fh + .24; out.append({'p': [P(a, y + d, z0), P(b, y + d, z0), P(b, y + d, z0 + .46), P(a, y + d, z0 + .46)], 'fill': r.choice([col, col, '#FFE7A0'])})
            for i in range(nr):
                a = y + (i + .22) * d / nr; b = a + .56 * d / nr; z0 = z + f * fh + .24; out.append({'p': [P(x + w, a, z0), P(x + w, b, z0), P(x + w, b, z0 + .46), P(x + w, a, z0 + .46)], 'fill': mix(r.choice([col, '#FFD777']), '#3B4C86', .22)})
        s.shape(out, fill=col, stroke=INK, sw=1.4, weight=.5)

    def tree(x, y, k=1, c='#5DB075'):
        bx, by = P(x, y)
        s.shape([{'p': ell(bx, by, 17 * k, 7 * k), 'fill': '#7FA889', 'w': 0}, {'p': rect(bx - 3.5 * k, by - 26 * k, 7 * k, 26 * k), 'fill': '#8A5A3C'}, {'p': ell(bx, by - 46 * k, 22 * k, 27 * k), 'fill': c}, {'p': ell(bx - 6 * k, by - 54 * k, 11 * k, 13 * k), 'fill': mix(c, '#FFFFFF', .3), 'w': 0}], fill=c, stroke=INK, sw=1.8, how='pop', weight=.16)

    def car(x, y, c, alongx=True):
        w, d = (.95, .46) if alongx else (.46, .95)
        box(x, y, w, d, .1, .2, c, 1.6, 'pop', .1); box(x + w * .22, y + d * .12, w * (.55 if alongx else .56), d * (.76 if alongx else .55), .3, .17, '#DDF1FB', 1.4, 'pop', .1)

    s.step('ground', mode='ADD', seconds=6)
    box(-.35, -.35, 10.7, 10.7, -.75, .55, '#B98C66'); box(-.35, -.35, 10.7, 10.7, -.2, .2, '#8CCB86')
    s.shape([top(4.2, -.35, 1.6, 10.7, 0), top(-.35, 4.2, 10.7, 1.6, 0)], fill='#5E6B86', stroke=INK, sw=2)
    s.shape([top(4.0, -.35, .2, 4.35, .02), top(5.8, -.35, .2, 4.35, .02), top(4.0, 6.0, .2, 4.35, .02), top(5.8, 6.0, .2, 4.35, .02), top(-.35, 4.0, 4.35, .2, .02), top(-.35, 5.8, 4.35, .2, .02), top(6.0, 4.0, 4.35, .2, .02), top(6.0, 5.8, 4.35, .2, .02)], fill='#E4E9F1', stroke=INK, sw=1.4)
    s.shape([top(4.96, t, .09, .42, .01) for t in (-.2, .7, 1.6, 2.5, 6.6, 7.5, 8.4, 9.3)] + [top(t, 4.96, .42, .09, .01) for t in (-.2, .7, 1.6, 2.5, 6.6, 7.5, 8.4, 9.3)], fill='#FFFFFF', weight=.6)
    s.shape([top(4.3 + i * .27, 3.45, .15, .5, .01) for i in range(6)] + [top(4.3 + i * .27, 6.1, .15, .5, .01) for i in range(6)] + [top(3.45, 4.3 + i * .27, .5, .15, .01) for i in range(6)] + [top(6.1, 4.3 + i * .27, .5, .15, .01) for i in range(6)], fill='#FFFFFF', weight=.7)

    s.step('tower', mode='ADD', seconds=8)
    box(.4, .4, 2.9, 2.9, 0, .5, '#F2D7B8'); box(.7, .7, 2.3, 2.3, .5, 5.2, '#6FA8DC'); windows(.7, .7, 2.3, 2.3, .52, 6, 4, 4)
    box(1.0, 1.0, 1.7, 1.7, 5.7, .9, '#8FC0E8'); windows(1.0, 1.0, 1.7, 1.7, 5.68, 1, 3, 3); box(1.4, 1.4, .7, .7, 6.6, .35, '#E8EDF5', how='pop', weight=.2)
    a = P(1.75, 1.75, 6.95); s.line([[a, (a[0], a[1] - 86)]], INK, 4, how='pop', weight=.2); s.shape(ell(a[0], a[1] - 90, 7), fill='#F25F5C', how='pop', weight=.1)

    s.step('shops', mode='ADD', seconds=9)
    # sağ üst: kafe ve apartman
    box(6.4, .4, 1.7, 3.1, 0, 2.7, '#F7B267'); windows(6.4, .4, 1.7, 3.1, .2, 3, 2, 4, fh=.82); box(6.55, .6, .6, .6, 2.7, .4, '#E8EDF5', how='pop', weight=.15)
    box(8.4, .6, 1.5, 2.7, 0, 1.9, '#F4845F'); windows(8.4, .6, 1.5, 2.7, .95, 1, 2, 3)
    for i in range(6):
        y0 = .6 + i * .45; s.shape([P(9.9, y0, .92), P(9.9, y0 + .45, .92), P(10.25, y0 + .45, .66), P(10.25, y0, .66)], fill='#FFFFFF' if i % 2 else '#F25F5C', stroke=INK, sw=1.6, how='pop', weight=.1)
    # sol alt: çatılı evler
    for hx, hy, c, rf in ((.5, 6.5, '#FFE8C9', '#D1495B'), (2.3, 6.5, '#D7ECD9', '#3D8B8B'), (.5, 8.5, '#FBD3D3', '#5C6BC0')):
        box(hx, hy, 1.3, 1.3, 0, 1.0, c); windows(hx, hy, 1.3, 1.3, .05, 1, 2, 2)
        e = .12; A, B, C, D = P(hx - e, hy + 1.3 + e, 1.0), P(hx + 1.3 + e, hy + 1.3 + e, 1.0), P(hx + 1.3 + e, hy - e, 1.0), P(hx + .65, hy + .65, 1.95)
        s.shape([{'p': [A, B, D], 'fill': rf}, {'p': [B, C, D], 'fill': mix(rf, '#1E2A5E', .32)}], fill=rf, stroke=INK, sw=2.5, weight=.4)

    s.step('park', mode='ADD', seconds=7)
    s.shape(top(6.35, 6.35, 3.6, 3.6, .02), fill='#A8DBA0', stroke=INK, sw=1.6)
    s.shape([{'p': [P(8.15 + 1.35 * cos(t) * k, 8.15 + 1.35 * sin(t) * k, .04) for t in [i * pi / 18 for i in range(36)]], 'fill': c} for k, c in ((1, '#EADBC0'), (.72, '#FFFFFF'), (.62, '#6EC5E9'))], fill='#FFFFFF', stroke=INK, sw=2)
    f0 = P(8.15, 8.15, .05); s.shape([{'p': rect(f0[0] - 7, f0[1] - 34, 14, 34), 'fill': '#E8EDF5'}, {'p': ell(f0[0], f0[1] - 35, 25, 9), 'fill': '#FFFFFF'}], fill='#FFFFFF', stroke=INK, sw=2)
    s.line([smooth([(f0[0], f0[1] - 40), (f0[0] + d * 14, f0[1] - 84), (f0[0] + d * 34, f0[1] - 62), (f0[0] + d * 42, f0[1] - 12)], n=6) for d in (-1.1, -.6, .6, 1.1)], '#6EC5E9', 4, weight=.5)
    for x, y, k, c in ((6.6, 6.6, 1, '#5DB075'), (7.6, 6.55, .85, '#7CC36A'), (9.65, 6.7, 1.05, '#4C9F70'), (6.6, 9.6, 1.05, '#7CC36A'), (9.6, 9.6, 1, '#5DB075'), (8.4, 9.75, .85, '#E9A23B'), (9.75, 8.2, .9, '#E9A23B'), (3.0, 3.75, .75, '#5DB075'), (3.75, .4, .8, '#7CC36A'), (3.75, 1.7, .8, '#4C9F70'), (3.75, 3.0, .8, '#7CC36A'), (2.3, 8.5, 1, '#5DB075'), (3.2, 9.2, 1.1, '#E9A23B'), (3.4, 8.2, .85, '#7CC36A'), (2.5, 9.7, .85, '#4C9F70')): tree(x, y, k, c)

    s.step('traffic', mode='ADD', seconds=6)
    for x, y, c, ax in ((2.4, 5.25, '#F25F5C', 1), (1.2, 4.4, '#FFD166', 1), (6.8, 5.2, '#70C1B3', 1), (8.6, 4.4, '#FFFFFF', 1), (4.4, 2.4, '#9B5DE5', 0), (5.2, 6.7, '#FFD166', 0), (4.4, 7.4, '#F25F5C', 0), (5.2, 9.0, '#4D96FF', 0)): car(x, y, c, bool(ax))
    for x, y in ((3.9, 3.9), (6.1, 3.9), (3.9, 6.1), (6.1, 6.1), (3.9, 8.3), (6.1, .9)):
        a = P(x, y); s.line([[a, (a[0], a[1] - 62)], [(a[0], a[1] - 62), (a[0] + 15, a[1] - 66)]], INK, 3.4, how='pop', weight=.1); s.shape(ell(a[0] + 17, a[1] - 62, 6), fill='#FFD166', stroke=INK, sw=1.5, how='pop', weight=.06)
    for x, y, k in ((190, 210, 1), (900, 150, 1.25), (1010, 400, .8)):
        s.shape([ell(x, y, 60 * k, 30 * k), ell(x + 42 * k, y - 22 * k, 46 * k, 38 * k), ell(x + 92 * k, y, 58 * k, 29 * k)], fill='#FFFFFF', op=.95, how='pop', weight=.3)
    return s


def badge():
    s = Scene('vector-badge', 'ART', paper=['#F6EFE2', '#F6EFE2'])
    r = random.Random(3); cx, cy = 600, 720; INK = '#1F3440'
    s.step('ring', mode='ADD', seconds=6)
    n = 40; s.shape([(cx + (470 if i % 2 else 446) * cos(pi * i / n), cy + (470 if i % 2 else 446) * sin(pi * i / n)) for i in range(2 * n)], grad=['#24505C', INK], stroke=None)
    s.shape(ell(cx, cy, 424), fill='#F2B84B'); s.shape(ell(cx, cy, 410), fill=INK); s.shape(ell(cx, cy, 318), fill='#F2B84B')
    s.step('scene', mode='ADD', seconds=9)
    R = 306
    def clip(poly):
        out = []
        for i, (x, y) in enumerate(poly):
            d = math.hypot(x - cx, y - cy); out.append((cx + (x - cx) * R / d, cy + (y - cy) * R / d) if d > R else (x, y))
        return out
    s.shape(ell(cx, cy, R), grad=['#F9DDA0', '#F4A56A', '#D96C5B'])
    s.shape([[(cx + 60 * cos(a - .06), cy - 60 + 60 * sin(a - .06)), (cx + 420 * cos(a - .06), cy - 60 + 420 * sin(a - .06)), (cx + 420 * cos(a + .06), cy - 60 + 420 * sin(a + .06)), (cx + 60 * cos(a + .06), cy - 60 + 60 * sin(a + .06))] and clip([(cx + 100 * cos(a - .05), cy - 60 + 100 * sin(a - .05)), (cx + 238 * cos(a - .05), cy - 60 + 238 * sin(a - .05)), (cx + 238 * cos(a + .05), cy - 60 + 238 * sin(a + .05)), (cx + 100 * cos(a + .05), cy - 60 + 100 * sin(a + .05))]) for a in [pi + pi * i / 14 for i in range(15)]], fill='#FFF3CF', op=.75)
    s.shape(ell(cx, cy - 60, 84), grad=['#FFFBE8', '#FFD777'], stroke=None)
    arc = lambda a, b: [(cx + R * cos(t), cy + R * sin(t)) for t in [a + (b - a) * i / 24 for i in range(25)]]
    s.shape(clip([(cx - 340, cy + 60), (cx - 210, cy - 40), (cx - 130, cy + 20), (cx - 30, cy - 70), (cx + 90, cy + 26), (cx + 190, cy - 30), (cx + 340, cy + 70)]) + arc(.23, pi - .23), fill='#B65A62')
    def peak(x, y, w, h, c):
        s.shape([(x - w, y + h), (x, y), (x + w, y + h)], fill=c); s.shape([(x, y), (x + w, y + h), (x + w * .12, y + h), (x - w * .06, y + h * .52), (x + w * .1, y + h * .3)], fill=mix(c, '#0F1D28', .35), weight=.6)
        s.shape([(x, y), (x + w * .27, y + h * .27), (x + w * .15, y + h * .24), (x + w * .07, y + h * .36), (x - w * .04, y + h * .26), (x - w * .14, y + h * .34), (x - w * .27, y + h * .27)], fill='#FFFFFF', weight=.6)
    peak(cx - 118, cy - 88, 150, 210, '#4F7C82'); peak(cx + 128, cy - 60, 138, 190, '#4F7C82'); peak(cx + 4, cy - 150, 196, 290, '#2F6470')
    s.shape(clip([(cx - 330, cy + 128), (cx - 180, cy + 92), (cx - 20, cy + 122), (cx + 150, cy + 90), (cx + 330, cy + 126)]) + arc(.42, pi - .42), fill='#2C5A4E')
    s.step('forest', mode='ADD', seconds=7)
    for k in range(26):
        x = cx - 262 + k * 21; h = r.uniform(58, 108); y = cy + 164 + 18 * sin(k * .7)
        if math.hypot(x - cx, y - cy) > R - 20: continue
        c = r.choice(['#173B36', '#1F4B42', '#265A4C']); s.shape([[(x - h * .3, y), (x, y - h * .5), (x + h * .3, y)], [(x - h * .24, y - h * .27), (x, y - h * .78), (x + h * .24, y - h * .27)], [(x - h * .17, y - h * .56), (x, y - h), (x + h * .17, y - h * .56)]], fill=c, how='pop', weight=.2)
    s.shape(clip([(cx - 300, cy + 168), (cx + 300, cy + 168)]) + arc(.6, pi - .6), grad=['#5FB3BF', '#1E5A6E'])
    s.line([[(cx - w, cy + y), (cx + w, cy + y)] for w, y in ((150, 188), (90, 204), (190, 218), (60, 234), (130, 250), (80, 270))], '#DFF3F2', 4, .8)
    s.shape(smooth([(cx - 62, cy + 214), (cx - 40, cy + 230), (cx + 40, cy + 230), (cx + 66, cy + 210)], n=5), fill='#7A3B2E', stroke=INK, sw=3); s.line([[(cx + 2, cy + 214), (cx + 2, cy + 178)], [(cx - 18, cy + 196), (cx + 40, cy + 244)]], INK, 5)
    s.shape(ell(cx + 2, cy + 172, 9), fill=INK, how='pop', weight=.1)
    s.step('lettering', mode='ADD', seconds=7)
    s.add(t='arc', key='badge.top', cx=cx, cy=cy, r=348, a0=-152, a1=-28, size=64, color='#F6EFE2', font='BEBAS', weight=1.5)
    s.add(t='arc', key='badge.bottom', cx=cx, cy=cy, r=380, a0=128, a1=52, size=42, color='#F2B84B', font='BEBAS', weight=1.2)
    for a in (-168, -12, 150, 30): 
        x, y = cx + 364 * cos(math.radians(a)), cy + 364 * sin(math.radians(a)); s.shape([(x + (17 if i % 2 == 0 else 7) * cos(i * pi / 5 - pi / 2), y + (17 if i % 2 == 0 else 7) * sin(i * pi / 5 - pi / 2)) for i in range(10)], fill='#F2B84B', how='pop', weight=.15)
    s.step('ribbon', mode='ADD', seconds=7)
    y = 1190
    for d in (-1, 1): s.shape([(cx + d * 330, y + 26), (cx + d * 505, y + 26), (cx + d * 452, y + 78), (cx + d * 505, y + 130), (cx + d * 330, y + 130)], fill='#A63A42', stroke=INK, sw=5); s.shape([(cx + d * 330, y + 130), (cx + d * 396, y + 104), (cx + d * 396, y + 130)], fill='#5E1F2C', stroke=INK, sw=4, how='pop', weight=.2)
    s.shape(rect(cx - 396, y - 14, 792, 118), grad=['#E05A50', '#C4414A'], stroke=INK, sw=5)
    s.line([[(cx - 376, y + 2), (cx + 376, y + 2)], [(cx - 376, y + 88), (cx + 376, y + 88)]], '#F9DDA0', 3)
    s.text('badge.ribbon', cx, y + 45, 62, '#FFF6E2', 'MONTSERRAT')
    s.step('colors', mode='EDIT_PICK', seconds=5)
    for i, c in enumerate(('#1F3440', '#2F6470', '#5FB3BF', '#F2B84B', '#D96C5B', '#C4414A', '#F6EFE2')): s.shape(ell(cx - 270 + i * 90, 1430, 34), fill=c, stroke=INK, sw=4, how='pop', weight=.4)
    return s


SCENES = [city, isometric, badge]
if __name__ == '__main__':
    for f in SCENES:
        d = f().d; d2 = json.loads(json.dumps(d))
        for st in d2['steps']: st['items'] = [i for i in st['items'] if i['t'] != 'arc']
        preview(d2, f'/tmp/shots/{d["id"]}.png', .7); print(d['id'], sum(len(x['items']) for x in d['steps']))
