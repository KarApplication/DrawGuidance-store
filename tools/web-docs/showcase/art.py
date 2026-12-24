"""Sanatsal çizim örnekleri: gece feneri ve ayçiçekleri."""
from kit import *


def lighthouse():
    s = Scene('art-lighthouse', 'SIMPLE_ART', paper=['#0B1238', '#2A2464', '#6A3A86', '#D0657E', '#F7A46C', '#FBD49A'])
    r = random.Random(7)
    s.step('sky', seconds=6)
    s.shape([ell(r.uniform(20, W - 20), r.uniform(10, 620) ** 1.0, k := r.choice([1.6, 2, 2.4, 3.2]), n=8) for _ in range(130)], fill='#FFF6DC', op=.9)
    for x, y, q in ((180, 150, 15), (470, 90, 11), (900, 330, 12), (330, 330, 9), (1090, 120, 10)):
        s.shape([(x, y - q * 2), (x + q * .35, y - q * .35), (x + q * 2, y), (x + q * .35, y + q * .35), (x, y + q * 2), (x - q * .35, y + q * .35), (x - q * 2, y), (x - q * .35, y - q * .35)], fill='#FFFFFF', how='pop', weight=.2)
    for k, o in ((190, .10), (145, .14), (108, .2)): s.shape(ell(820, 230, k), fill='#FFE9B8', op=o, how='pop', weight=.4)
    s.shape(ell(820, 230, 78), grad=['#FFFDF2', '#FFE6A6'], radial=True, weight=1.4)
    s.shape([ell(795, 205, 15, 12), ell(842, 250, 20, 15), ell(850, 200, 9), ell(800, 258, 8), ell(825, 222, 6)], fill='#EFD08C', op=.65, weight=.5)

    s.step('clouds', seconds=6)
    def cloud(cx, cy, w, h, c, op, seed):
        q = random.Random(seed); n = 9
        top = []
        for i in range(n):
            t = i / (n - 1); bx = cx - w / 2 + w * t; bh = h * (sin(pi * t) ** .6) * q.uniform(.75, 1.15) + 6
            top += ell(bx, cy - bh * .55, w / n * .82, bh * .6, 200, 340, 7)
        s.shape(smooth([(cx - w * .56, cy)] + top[::2] + [(cx + w * .56, cy), (cx + w * .3, cy + h * .16), (cx - w * .25, cy + h * .13)], True, 3), grad=c, op=op)
    cloud(240, 500, 620, 120, ['#8C5AA6', '#3F2F74'], .85, 1); cloud(960, 560, 700, 130, ['#B76C96', '#5A3A80'], .85, 2)
    cloud(520, 650, 820, 110, ['#F09A8C', '#A85A86'], .8, 3); cloud(1050, 730, 560, 90, ['#FFC79A', '#D97C80'], .8, 4); cloud(130, 745, 520, 84, ['#FFD2A4', '#E58C82'], .8, 5)
    for i in range(12):
        x = r.uniform(0, 900); y = r.uniform(470, 780)
        s.brush('SOFT_ROUND', r.choice(['#FFD9B0', '#F6A98F', '#C97AA0']), r.uniform(5, 12), smooth([(x, y), (x + 90, y - 9), (x + 190, y + 5), (x + 300, y - 4)]), .35, .3)

    s.step('sea', seconds=6)
    s.shape(ridge(-20, W + 20, 838, 34, 3, 30, .55, 905), grad=['#7A4C86', '#A8608A'], op=.95)
    s.shape(ridge(-20, W + 20, 866, 26, 11, 26, .55, 905), grad=['#4E3A78', '#6E4684'])
    s.shape(rect(-10, 890, W + 20, 720), grad=['#F2A77E', '#A85C82', '#4B3A7E', '#1C2358', '#0D1437'], how='pop')
    s.shape([ell(820 + r.gauss(0, 26 + k * 1.5), 900 + k * 7.4, r.uniform(26, 92) * (1 + k / 70), r.uniform(1.8, 4.2), n=10) for k in range(62)], fill='#FFE3AE', op=.55, weight=1.5)
    waves = []
    for k in range(95):
        y = 905 + (k / 95) ** 1.35 * 640; x = r.uniform(-60, W); L = r.uniform(40, 130) * (.6 + (y - 900) / 420)
        waves.append(smooth([(x, y), (x + L * .25, y - 4 - (y - 900) * .012), (x + L * .6, y + 2), (x + L, y - 1)], n=4))
    s.line(waves[:50], '#F9C6A2', 2.4, .5); s.line(waves[50:], '#8FA0DC', 3.2, .45)
    # yelkenli
    s.shape(smooth([(212, 938), (232, 966), (318, 966), (344, 936)], n=5), grad=['#8A4A3C', '#3E2030'], stroke='#2A1626', sw=2)
    s.shape([(272, 930), (272, 806), (342, 926)], grad=['#FFF4DE', '#F2B98F'], angle=0, stroke='#5B3450', sw=2)
    s.shape([(264, 930), (264, 824), (214, 926)], grad=['#F7D2AC', '#D98F80'], angle=0, stroke='#5B3450', sw=2)
    s.line([[(268, 936), (268, 796)]], '#2A1626', 4)

    s.step('cliff', seconds=7)
    # yontulmuş kaya: yüzler ışığa göre tonlanır
    edge = [(1210, 1000), (1010, 1010), (900, 1000), (770, 1024), (690, 1060), (640, 1112), (655, 1180), (590, 1240), (604, 1330), (530, 1400), (548, 1490), (490, 1612), (1210, 1612)]
    s.shape(edge, grad=['#7A5470', '#3A2A50', '#1A1734'], stroke='#1A1430', sw=3, weight=2)
    grid = {}
    for i in range(9):
        for j in range(8):
            y = 1012 + i * 76; xl = min((x for x, yy in [(a[0] + (b[0] - a[0]) * ((y - a[1]) / (b[1] - a[1])), y) for a, b in zip(edge[1:-2], edge[2:-1]) if min(a[1], b[1]) <= y <= max(a[1], b[1]) and a[1] != b[1]]), default=700)
            grid[i, j] = (xl + 8 + (1212 - xl - 8) * j / 7 + (r.uniform(-18, 18) if 0 < j < 7 else 0), y + r.uniform(-16, 16) * (i > 0))
    faces = []
    for i in range(8):
        for j in range(7):
            a, b, c, d = grid[i, j], grid[i, j + 1], grid[i + 1, j + 1], grid[i + 1, j]
            for tri in ((a, b, c), (a, c, d)) if r.random() < .5 else ((a, b, d), (b, c, d)):
                light = max(0, 1 - j / 5.2) * .5 + r.uniform(0, .38) - i * .035
                faces.append({'p': tri, 'fill': mix(mix('#1B1836', '#5D4468', min(1, max(0, light) * 1.25)), '#F0A07E', max(0, .42 - j * .13) * r.uniform(.2, 1))})
    s.shape(faces, fill='#3A2A50', stroke='#241B40', sw=1, weight=3)
    grass = [(1212, 1012), (1212, 962)] + smooth([(1212, 962), (1060, 950), (930, 962), (800, 992), (700, 1040), (640, 1098)], n=8) + smooth([(648, 1122), (720, 1082), (800, 1052), (900, 1030), (1010, 1040), (1100, 1022), (1212, 1040)], n=5)
    s.shape(grass, grad=['#7E9A58', '#2F4A44'], stroke='#22343A', sw=2)
    for k in range(26):
        t = k / 25; x = 655 + t * 545; y = 1098 - 140 * (1 - (1 - t) ** 2.1) + r.uniform(0, 16)
        s.brush('INK_PEN', r.choice(['#A9BE6A', '#5D7F4E', '#E0C27A']), r.uniform(3, 5), smooth([(x, y + 14), (x - 4, y - 4), (x - r.uniform(8, 16), y - r.uniform(18, 34))], n=4), 1, .12)

    s.step('tower', mode='ADD', seconds=9)
    cx, top, base = 930, 440, 972
    X = lambda y, k: cx + k * (50 + 34 * (y - top) / (base - top))
    s.shape([(X(top, -1), top), (X(top, 1), top), (X(base, 1), base), (X(base, -1), base)], grad=['#FFF8EC', '#F3E2D6', '#9C86A4'], angle=0, stroke='#3B2A4A', sw=3, weight=1.6)
    for k in range(4):
        a = top + 52 + k * 126; b = a + 64
        s.shape([(X(a, -1), a), (cx, a + 9), (X(a, 1), a), (X(b, 1), b), (cx, b + 9), (X(b, -1), b)], grad=['#F0564A', '#D0323C', '#6E1F3C'], angle=0, stroke='#3B2A4A', sw=2)
    for y in (560, 690, 818): s.shape(rrect(cx - 11, y, 22, 34, 11), grad=['#FFE9A0', '#F7A94C'], stroke='#3B2A4A', sw=3, weight=.6)
    s.shape(rrect(cx - 21, 906, 42, 68, 20), grad=['#5C3A54', '#2B1B38'], stroke='#F3E2D6', sw=3, weight=.7)
    s.shape([rect(cx - 78, 424, 156, 18), rect(cx - 66, 442, 132, 10)], grad=['#4A3A5E', '#221A38'], stroke='#1A1430', sw=2)
    s.line([[(cx - 74 + k * 18.5, 424), (cx - 74 + k * 18.5, 388)] for k in range(9)] + [[(cx - 76, 388), (cx + 76, 388)], [(cx - 76, 405), (cx + 76, 405)]], '#1A1430', 3)
    s.shape(rect(cx - 40, 336, 80, 88), grad=['#FFF7C8', '#FFD25E'], radial=True, stroke='#2B1B38', sw=4)
    s.line([[(cx - 14, 336), (cx - 14, 424)], [(cx + 14, 336), (cx + 14, 424)]], '#2B1B38', 3)
    s.shape(ell(cx, 338, 54, 50, 180, 360), grad=['#F0564A', '#7A2340'], stroke='#2B1B38', sw=3)
    s.shape(ell(cx, 284, 8), fill='#2B1B38', how='pop'); s.line([[(cx, 280), (cx, 246)]], '#2B1B38', 4)
    # bekçi evi
    s.shape(rect(1040, 884, 130, 92), grad=['#F7E6D4', '#B79AAC'], angle=0, stroke='#3B2A4A', sw=3)
    s.shape([(1026, 888), (1062, 826), (1150, 826), (1186, 888)], grad=['#C84A48', '#6E2440'], stroke='#3B2A4A', sw=3)
    s.shape(rect(1126, 806, 20, 36), fill='#6E2440', stroke='#3B2A4A', sw=2, how='pop')
    s.shape([rect(1056, 908, 34, 32), rect(1120, 908, 34, 32)], fill='#FFD36E', stroke='#3B2A4A', sw=3)
    s.line([[(1073, 908), (1073, 940)], [(1056, 924), (1090, 924)], [(1137, 908), (1137, 940)], [(1120, 924), (1154, 924)]], '#3B2A4A', 2.5)
    for k in range(9): s.shape([rect(690 + k * 26, 1018 - k * 8.5, 7, 34)], fill='#E9D6C6', stroke='#5B3450', sw=1.5, how='pop', weight=.12)
    s.line([[(690, 1030), (905, 960)], [(690, 1042), (905, 972)]], '#E9D6C6', 4)

    s.step('light', mode='DRAW', seconds=5)
    s.layer('SCREEN')
    for k, o in ((1.0, .22), (.62, .25), (.3, .3)):
        s.shape([(cx - 30, 378), (-40, 378 - 250 * k), (-40, 378 + 190 * k)], grad=['#1A1408', '#FFE79A'], angle=0, op=o, how='trace', weight=.9)
        s.shape([(cx + 30, 378), (1240, 378 - 90 * k), (1240, 378 + 80 * k)], grad=['#FFE79A', '#4A3A18'], angle=0, op=o, how='pop', weight=.5)
    for k, o in ((150, .16), (95, .25), (55, .4)): s.shape(ell(cx, 380, k), fill='#FFE08A', op=o, how='pop', weight=.4)

    s.step('foam', seconds=8)
    s.layer('NORMAL')
    for k in range(7):
        y = 1210 + k * 58 + r.uniform(-14, 14); x1 = 640 - k * 26; q = r.uniform(.45, 1.15)
        s.brush('SOFT_ROUND', mix('#FFE7D2', '#C9D4FF', k / 6), 13 - k * .4, smooth([(x1 + 10, y), (x1 - 60 * q, y + 16), (x1 - 130 * q, y - 8), (x1 - 220 * q, y + 18), (x1 - 330 * q, y + 2), (x1 - 430 * q, y + 22)]), .55, .7)
        s.brush('INK_PEN', '#FFFFFF', 5, smooth([(x1 + 4, y - 6), (x1 - 40, y + 8), (x1 - 96, y - 10), (x1 - 170, y + 10)]), .9, .5)
    s.shape([ell(620 - k * 1.2 + r.gauss(0, 46), 1240 + k * 3.6 + r.gauss(0, 22), r.uniform(2, 7), n=8) for k in range(90)], fill='#FFFFFF', op=.85)
    for x, y, k in ((420, 420, 1), (500, 380, .75), (350, 360, .6), (560, 450, .55)):
        s.brush('INK_PEN', '#1A1430', 6 * k, smooth([(x - 44 * k, y - 10 * k), (x - 22 * k, y - 24 * k), (x, y), (x + 22 * k, y - 24 * k), (x + 44 * k, y - 10 * k)]), 1, .3)
    s.shape(smooth([(-10, 1612), (-10, 1470), (90, 1440), (190, 1486), (270, 1552), (300, 1612)], n=6), grad=['#3A2F58', '#12122C'], stroke='#0D0D22', sw=3)
    for k in range(18):
        x = 6 + k * 13; y = 1470 + (k / 18) ** 2 * 70
        s.brush('INK_PEN', r.choice(['#4F6A58', '#2F4A44', '#7E8A5A']), 5, smooth([(x, y + 26), (x + 4, y - 18), (x + r.uniform(8, 24), y - r.uniform(50, 100))], n=5), 1, .12)
    return s


def sunflowers():
    s = Scene('art-sunflowers', 'SIMPLE_ART', paper=['#FFF9EC', '#FDEBC8', '#F6D9A8'])
    r = random.Random(21)
    s.step('wash', seconds=5)
    for k in range(16):
        x = r.uniform(80, 1100); y = r.uniform(100, 1200)
        s.shape(smooth([(x + (130 + r.uniform(-45, 60)) * cos(a), y + (105 + r.uniform(-40, 50)) * sin(a)) for a in [i * pi / 5 for i in range(10)]], True, 6), fill=r.choice(['#BFE0D8', '#F9CFA0', '#CFE3B4', '#F7DDA6', '#BBD9EA']), op=.3, how='pop', weight=.4)
    for k in range(5): s.brush('SOFT_ROUND', ['#9CC9C0', '#F3B879', '#B4D190', '#A9CFE3', '#F5CF7E'][k], 70, smooth([(60, 200 + k * 210), (360, 130 + k * 230), (720, 260 + k * 200), (1140, 150 + k * 230)]), .16, 1.2)

    flowers = [(600, 560, 250, 0), (250, 900, 170, 24), (930, 960, 185, -18), (330, 290, 118, 10), (960, 330, 128, 40)]
    s.step('stems', seconds=6)
    for x, y, k, a in flowers:
        bx = 600 + (x - 600) * .22
        c = smooth([(x, y), (x + (bx - x) * .25 + 24, y + (1620 - y) * .4), (bx, 1620)], n=16)
        w = 9 + k * .035
        s.shape([(px - w, py) for px, py in c] + [(px + w, py) for px, py in reversed(c)], grad=['#8DB255', '#4F7F3A', '#2F5A34'], angle=0, stroke='#24482C', sw=2.5)
    def leaf(x, y, L, wd, rot):
        up = [(L * t, -wd * sin(pi * t ** .8) * (1 + .06 * sin(t * 34))) for t in [i / 22 for i in range(23)]]
        dn = [(L * t, wd * .92 * sin(pi * t ** .8) * (1 + .06 * sin(t * 31))) for t in [i / 22 for i in range(22, -1, -1)]]
        m = lambda q: move(q, x, y, rot=rot)
        s.shape(m(up + dn), grad=['#A7C95E', '#5E9443', '#2F6338'], angle=rot + 90, stroke='#24482C', sw=2.5)
        veins = [m([(0, 0), (L * .97, 0)])]
        for i in range(1, 9):
            t = i / 9.5; d = wd * sin(pi * t ** .8) * .82
            veins += [m(smooth([(L * t, 0), (L * (t + .05), -d * .55), (L * min(1, t + .12), -d)], n=3)), m(smooth([(L * t, 0), (L * (t + .05), d * .5), (L * min(1, t + .12), d * .9)], n=3))]
        s.line(veins, '#DDE9A2', 2.4, .8, weight=.7)
    leaf(590, 1010, 300, 88, -28); leaf(560, 1180, 310, 92, 205); leaf(640, 1300, 300, 84, 18); leaf(575, 1420, 260, 74, 168); leaf(385, 1180, 190, 56, 196); leaf(838, 1210, 210, 60, -22); leaf(470, 640, 170, 48, 215)

    def petals(x, y, k, a, key, sec):
        s.step(key, seconds=sec)
        for ring, (n, L, wd, cols) in enumerate(((22, 1.0, .20, ['#B8620F', '#E8920E', '#F7B916']), (21, .92, .19, ['#D97A0E', '#F6AE12', '#FFD23C']), (18, .8, .175, ['#E88E10', '#FFC928', '#FFE978']))):
            for i in range(n):
                an = a + 360 * (i + ring * .5) / n + r.uniform(-4, 4); l = k * L * r.uniform(.93, 1.07); w = k * wd * r.uniform(.85, 1.1)
                q = [(k * .3, 0)] + [(k * .3 + (l - k * .3) * t, -w * sin(pi * t ** .75) * .5) for t in (.15, .35, .55, .75, .9)] + [(l * 1.02, r.uniform(-4, 4))] + [(k * .3 + (l - k * .3) * t, w * sin(pi * t ** .75) * .5) for t in (.9, .75, .55, .35, .15)]
                s.shape(move(smooth(q, True, 4), x, y, rot=an), grad=cols, angle=an, stroke='#9C4F0C', sw=max(1.2, k * .008), how='trace' if k > 200 and ring == 0 and i % 2 == 0 else 'pop', weight=.5)
                if k > 160: s.line([move([(k * .42, d * w * .12), (l * .8, d * w * .2)], x, y, rot=an) for d in (-1, 0, 1)], '#C8720C', 1.6, .55, how='pop', weight=.1)
        s.shape(ell(x, y, k * .43), grad=['#6A3A16', '#3A1C0E', '#24110A'], radial=True, stroke='#24110A', sw=3)
        N = int(260 * (k / 250)) + 60
        for lo, hi, col in ((.0, .33, '#A8B04A'), (.33, .7, '#7A4418'), (.7, 1.0, '#E0A63A')):
            s.shape([ell(x + k * .405 * (q := math.sqrt(i / N)) * cos(i * 2.39996), y + k * .405 * q * sin(i * 2.39996), k * (.0085 + .006 * q), n=7) for i in range(int(N * lo * lo), int(N * hi * hi))], fill=col, op=.95, weight=1.1)
    petals(*flowers[0], 'flower', 11)
    s.step('flowers', seconds=1)
    s.d['steps'].pop()
    for i, f in enumerate(flowers[1:]):
        n0 = len(s.d['steps'])
        petals(*f, 'flowers', 9)
        if i:  # tek adımda dört çiçek
            extra = s.d['steps'].pop(); s.d['steps'][-1]['items'] += extra['items']

    s.step('butterfly', seconds=7)
    def butterfly(x, y, k, rot, c1, c2, c3):
        for side in (1, -1):
            up = smooth([(0, -8), (28, -70), (92, -118), (138, -96), (128, -44), (74, -8), (10, 0)], True, 6)
            lo = smooth([(6, 0), (70, 6), (104, 48), (84, 96), (52, 108), (26, 70), (4, 18)], True, 6)
            f = lambda q: move(q, x, y, k, rot, kx=k * side)
            s.shape(f(lo), grad=[c2, c1], angle=60, stroke='#2A1A1E', sw=4 * k); s.shape(f(up), grad=[c1, c2, c3], angle=-50, stroke='#2A1A1E', sw=5 * k)
            s.line([f([(4, -6), (92, -112)]), f([(4, -6), (132, -90)]), f([(4, -6), (124, -48)]), f([(6, 6), (96, 50)]), f([(6, 6), (78, 96)]), f([(6, 6), (50, 104)])], '#2A1A1E', 2.6 * k, weight=.4)
            s.shape([f(ell(116, -92, 8)), f(ell(126, -66, 6)), f(ell(88, 78, 7)), f(ell(66, 92, 5))], fill='#FFFFFF', op=.95, weight=.3)
        s.shape(move(ell(0, 0, 7, 44), x, y, k, rot), grad=['#5A3A34', '#1E1214'], stroke='#1E1214', sw=2)
        s.line([move(smooth([(0, -40), (-10, -74), (-30, -92)], n=5), x, y, k, rot), move(smooth([(0, -40), (10, -74), (30, -92)], n=5), x, y, k, rot)], '#1E1214', 3 * k)
    butterfly(745, 215, .95, 24, '#F2762E', '#FBB040', '#FFE08A'); butterfly(130, 600, .62, -30, '#3F7FD0', '#7CC0EE', '#D8F0FF')

    s.step('details', seconds=6)
    for k in range(22):
        x = r.uniform(120, 1080); y = r.uniform(1380, 1590)
        s.brush('INK_PEN', r.choice(['#5E9443', '#8DB255', '#2F6338']), r.uniform(4, 7), smooth([(x, 1610), (x + r.uniform(-14, 14), y), (x + r.uniform(-40, 40), y - r.uniform(40, 120))]), .9, .2)
    s.shape([ell(r.uniform(40, 1160), r.uniform(60, 1500), r.uniform(2, 7), n=8) for _ in range(120)], fill='#E8920E', op=.4)
    s.brush('CALLIGRAPHY', '#7A4418', 7, smooth([(880, 1500), (930, 1462), (950, 1520), (1000, 1470), (1030, 1512), (1110, 1490)]), 1, .6)
    return s


SCENES = [lighthouse, sunflowers]
if __name__ == '__main__':
    for f in SCENES:
        d = f().d; preview(d, f'/tmp/shots/{d["id"]}.png', .7); print(d['id'], sum(len(x['items']) for x in d['steps']), [(x['key'], len(x['items'])) for x in d['steps']], len(json.dumps(d)))
