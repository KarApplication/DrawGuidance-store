"""Gece feneri: sanatsal çizimde kement dolgu, fırçalar, gradyan ve ışık katmanıyla (W×H = 1200×1600)."""
from studio import *
from kit import ell, mix, ridge, rrect, smooth, rect
import random


def lighthouse(lang='tr', name='Gece feneri'):
    v = Art('art-lighthouse', 'SIMPLE_ART', 1200, 1600, lang, name); r = random.Random(7)
    v.prepare(); v.op('rec', dir=OUT(v))

    v.step('sky')
    v.gradient(['#0B1238', '#4A2F78', '#D0657E', '#FBC98E'], [(600, 420)])
    v.brush('SOFT', 300, .35, '#FFE9B8'); v.dot(820, 230, 3)
    v.speed(2); v.brush('HARD', 150, 1, '#FFF3CF'); v.dot(820, 230, 3)
    v.brush('HARD', 26, 1, '#EFD08C'); [v.dot(*p) for p in ((795, 206), (842, 250), (800, 262))]
    v.brush('HARD', 6, 1, '#FFFFFF'); v.speed(3)
    for _ in range(46): v.dot(r.uniform(20, 1180), r.uniform(20, 560))

    v.step('clouds'); v.speed(1)
    def cloud(cx, cy, w, h, seed):
        q = random.Random(seed); n = 7; top = []
        for i in range(n):
            t = i / (n - 1); bh = h * math.sin(math.pi * t) ** .6 * q.uniform(.75, 1.15) + 6
            top += ell(cx - w / 2 + w * t, cy - bh * .55, w / n * .82, bh * .6, 200, 340, 6)
        return smooth([(cx - w * .56, cy)] + top[::2] + [(cx + w * .56, cy), (cx + w * .3, cy + h * .16), (cx - w * .25, cy + h * .13)], True, 3)
    v.lasso(cloud(240, 500, 620, 120, 1), '#6A4590', 1.4); v.speed(2); v.lasso(cloud(980, 560, 640, 130, 2), s=1.2)
    v.lasso(cloud(520, 650, 780, 110, 3), '#C97A92', 1.2); v.lasso(cloud(1040, 735, 520, 90, 4), '#F0A284', 1); v.lasso(cloud(130, 745, 500, 84, 5), s=1)
    v.speed(1); v.brush('SOFT', 26, .4, '#FFE0BC')
    for i, (x, y, w) in enumerate(((60, 440, 330), (800, 490, 330), (260, 590, 460), (860, 690, 300), (0, 702, 260))):
        v.speed(1 if i < 2 else 2); v.stroke(smooth([(x, y), (x + w * .3, y - 26), (x + w * .65, y - 14), (x + w, y + 6)]), .7)

    v.step('sea'); v.speed(1)
    v.lasso(ridge(-20, 1220, 852, 30, 3, 60, .55, 905), '#5B3D7A', 1.2)
    v.speed(2); v.lasso(rect(-10, 890, 1220, 730), '#3A2F6E', 1)
    v.speed(1); v.brush('SOFT', 210, .5, '#D98A84'); v.stroke([(-40, 930), (1240, 930)], .8)
    v.speed(2); v.brush('SOFT', 300, .6, '#141C4C'); [v.stroke([(-60, y), (1260, y)], .7) for y in (1260, 1420, 1560)]
    v.speed(1); v.brush('INK', 7, .75, '#FFE3AE')
    for k in range(20):
        if k == 3: v.speed(3)
        y = 905 + k * 21; w = r.uniform(34, 90) * (1 + k / 22); x = 820 + r.gauss(0, 24 + k * 2); v.stroke([(x - w, y), (x + w, y + r.uniform(-3, 3))], .25)
    v.speed(2); v.brush('INK', 5, .5, '#9FB0E8')
    for k in range(16): y = 960 + k * 40; x = r.uniform(-20, 640); L = r.uniform(70, 150); v.stroke(smooth([(x, y), (x + L * .3, y - 7), (x + L * .7, y + 3), (x + L, y - 2)]), .2)
    v.speed(2); v.lasso([(272, 926), (272, 800), (346, 922)], '#FFE8CC', .6); v.lasso([(262, 926), (262, 820), (208, 922)], '#E9A98C', .6)
    v.lasso(smooth([(206, 934), (228, 966), (322, 966), (350, 932)], n=5), '#5A2E34', .6)

    v.step('cliff'); v.speed(1)
    edge = [(1210, 1000), (1010, 1010), (900, 1000), (770, 1024), (690, 1060), (640, 1112), (655, 1180), (590, 1240), (604, 1330), (530, 1400), (548, 1490), (490, 1612), (1210, 1612)]
    v.lasso(edge, '#2A2145', 1.6)
    rows = [1030, 1130, 1240, 1360, 1480, 1600]; left = [712, 668, 610, 560, 542, 500]
    grid = [[(l + 14 + (1196 - l) * j / 5 + (r.uniform(-26, 26) if 0 < j < 5 else 0), y + (r.uniform(-20, 20) if 0 < i < 5 else 0)) for j in range(6)] for i, (y, l) in enumerate(zip(rows, left))]
    tones = {'#8A5A72': [], '#5F4569': [], '#43335B': []}
    for i in range(5):
        for j in range(5):
            a, b, c, d = grid[i][j], grid[i][j + 1], grid[i + 1][j + 1], grid[i + 1][j]
            for k, t in enumerate(((a, b, c), (a, c, d)) if (i + j) % 2 else ((a, b, d), (b, c, d))):
                g = 1.15 - j * .22 - i * .1 + r.uniform(-.22, .22) - k * .12
                if g > .15: tones['#8A5A72' if g > .8 else '#5F4569' if g > .45 else '#43335B'].append(t)
    first = True
    for c, list_ in tones.items():
        for k, t in enumerate(list_): v.speed(1 if first and k < 2 else 3); v.lasso(list(t), c, .35)
        first = False
    v.speed(1); v.lasso([(1212, 1012), (1212, 958)] + smooth([(1212, 958), (1060, 948), (930, 960), (800, 990), (700, 1040), (640, 1098)], n=5) + smooth([(648, 1124), (720, 1084), (800, 1054), (900, 1032), (1010, 1042), (1100, 1024), (1212, 1042)], n=4), '#4E7050', 1)
    v.brush('INK', 6, 1, '#A9BE6A')
    for k in range(24):
        if k == 3: v.speed(3)
        t = k / 23; x = 655 + t * 545; y = 1100 - 140 * (1 - (1 - t) ** 2.1) + r.uniform(0, 14); v.stroke([(x, y + 14), (x - 4, y - 6), (x - r.uniform(8, 16), y - r.uniform(20, 36))], .15)

    v.step('tower'); v.speed(1)
    cx, top, base = 930, 440, 972; X = lambda y, k: cx + k * (50 + 34 * (y - top) / (base - top))
    v.lasso([(X(top, -1), top), (X(top, 1), top), (X(base, 1), base), (X(base, -1), base)], '#F7EBDD', 1)
    band = [(top + 48 + k * 128, top + 112 + k * 128) for k in range(4)]
    for k, (a, b) in enumerate(band): v.speed(1 if k < 1 else 2); v.lasso([(X(a, -1), a), (cx, a + 9), (X(a, 1), a), (X(b, 1), b), (cx, b + 9), (X(b, -1), b)], '#D8343A', .7)
    v.speed(1); v.note('shade')
    ys = [top] + [y for ab in band for y in ab] + [base]
    for k, (a, b) in enumerate(band): v.speed(1 if k < 1 else 2); v.lasso([(X(a, .45), a + 5), (X(a, 1), a), (X(b, 1), b), (X(b, .45), b + 5)], '#8E2440', .5)
    for a, b in zip(ys[::2], ys[1::2]): v.lasso([(X(a, .45), a + (5 if a > top else 0)), (X(a, 1), a), (X(b, 1), b), (X(b, .45), b + 5)], '#BFA7B8', .5)
    v.speed(2); v.lasso(rect(cx - 78, 420, 156, 28), '#2B1F40', .5); v.lasso(rect(cx - 40, 336, 80, 86), '#FFE07A', .5); v.lasso(ell(cx, 338, 54, 52, 180, 360), '#C62F3C', .6)
    v.brush('HARD', 24, 1, '#FFD98A'); [v.stroke([(cx - 4, y + 8), (cx - 4, y + 30)], .3) for y in (566, 694, 822)]
    v.brush('HARD', 46, 1, '#3A2238'); v.stroke([(cx - 2, 922), (cx - 2, 952)], .4)
    v.lasso(rect(1040, 884, 130, 92), '#EAD3C6', .5); v.lasso([(1026, 890), (1062, 826), (1150, 826), (1186, 890)], '#A83A44', .5); v.brush('HARD', 30, 1, '#FFD98A'); [v.stroke([(x, 924), (x, 932)], .3) for x in (1072, 1136)]
    v.speed(1); v.brush('INK', 5, 1, '#2B1F40'); rail = [[(cx - 76, 394), (cx + 76, 394)]] + [[(cx - 74 + k * 24.6, 420), (cx - 74 + k * 24.6, 394)] for k in range(7)] + [[(cx, 336), (cx, 420)], [(cx, 290), (cx, 250)]]
    for k, p in enumerate(rail): v.speed(1 if k < 2 else 3); v.stroke(p, .2)

    v.step('light'); v.speed(1)
    # Işık katmanı kendi yumuşak airbrush fırçasıyla gelir; başka fırça seçmek katmanı kapatır
    v.go('draw'); v.note('light-layer'); v.op('tap', tag='tool_light_layer'); v.hold(.8); v.mode, v.tool, v.br, v.col = 'draw', 'brush', None, None
    for k, p in enumerate([(-30, 300), (-30, 345), (-30, 390), (-30, 435), (-30, 480)]): v.speed(1 if k < 2 else 2); v.stroke([(cx - 60, 380), p], .8)
    for p in ((1230, 340), (1230, 400), (1230, 450)): v.stroke([(cx + 60, 380), p], .5)
    v.beat(); v.speed(1); v.op('tap', tag='panel_btn_BRUSH'); v.hold(.4); v.op('slide', tag='brush_size_slider', x0=.7, x1=.93); v.hold(.3); v.op('tap', cd=('Paneli kapat', 'Close panel')[v.i]); v.hold(.3)
    for _ in range(3): v.dot(cx, 380, 3)

    v.step('foam'); v.speed(1)
    v.op('tap', tag='tool_light_layer'); v.hold(.3)  # ışık katmanı biter, çizim ana katmana döner
    # köpük: kayanın dibini izleyen yumuşak beyaz bant, üstüne daha ince ve parlak bir geçiş
    edge2 = smooth([(488, 1620), (520, 1530), (536, 1470), (524, 1410), (590, 1335), (588, 1250), (640, 1185), (632, 1130)], n=8)
    v.brush('SOFT', 90, .45, '#BFD0F5'); v.stroke([(x - 30, y) for x, y in edge2], 1.6); v.stroke([(x - 52, y + 10) for x, y in edge2[:-14]], 1.2)
    v.beat(); v.speed(1); v.brush('SOFT', 34, .85, '#FFFFFF'); v.stroke([(x - 14 + 5 * math.sin(i * 1.1), y) for i, (x, y) in enumerate(edge2)], 1.6)
    v.brush('INK', 6, .8, '#EAF1FF')
    for k in range(12):
        v.speed(1 if k < 2 else 3); i = 4 + k * (len(edge2) - 8) // 12; x, y = edge2[i]; o = r.uniform(70, 150); L = r.uniform(40, 86); v.stroke(smooth([(x - o - L, y + 4), (x - o - L * .6, y - 6), (x - o - L * .25, y + 3), (x - o, y - 3)]), .25)
    v.beat(); v.speed(1); v.brush('INK', 9, 1, '#F7EBDD')
    for k, (x, y, q) in enumerate(((430, 330, 58), (570, 246, 44), (320, 236, 38))):  # martı: iki kanat, iki kısa çizgi
        v.speed(1 if k < 1 else 2); v.stroke(smooth([(x - q, y - q * .1), (x - q * .5, y - q * .5), (x, y)], n=6), .4); v.stroke(smooth([(x, y), (x + q * .5, y - q * .5), (x + q, y - q * .1)], n=6), .4)
    v.speed(1); v.hold(1.5); v.op('done')
    return v


def OUT(v): return f"{os.environ.get('DG_FRAMES', '/tmp/studio')}/{v.lang}/{v.id}"


if __name__ == '__main__':
    lang = sys.argv[1] if len(sys.argv) > 1 else 'tr'
    v = lighthouse(lang, {'tr': 'Gece feneri', 'en': 'Night lighthouse'}[lang]); print(len(v.ops)); print(send(v.ops)[-900:])
