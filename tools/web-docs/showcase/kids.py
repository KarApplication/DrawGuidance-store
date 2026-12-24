"""Çocuk modu örneği: denizin altı."""
from kit import *


def ocean():
    s = Scene('kids-ocean', 'KIDS', w=1200, h=1300, paper=['#7BE0F2', '#35B4E0', '#1B78BE', '#14508F'])
    r = random.Random(4); INK = '#17304F'
    s.step('sea', seconds=5)
    for x, w in ((120, 120), (360, 80), (640, 150), (930, 90)): s.shape([(x, -10), (x + w, -10), (x + w * 1.4 - 190, 1310), (x - w * .4 - 260, 1310)], fill='#FFFFFF', op=.12, how='pop', weight=.3)
    s.shape(smooth([(-10, 1120), (160, 1070), (380, 1110), (620, 1062), (860, 1108), (1080, 1066), (1210, 1092)], n=8) + [(1210, 1310), (-10, 1310)], grad=['#FFE8A8', '#F2C46C'], stroke=INK, sw=5)
    s.shape([ell(r.uniform(20, 1180), r.uniform(1150, 1290), r.uniform(3, 8), n=8) for _ in range(46)], fill='#DDA552', op=.8, weight=.5)
    s.step('coral', seconds=8)
    def coral(x, y, k, c):
        def branch(px, py, a, L, d, out):
            qx, qy = px + L * cos(a), py + L * sin(a); w = d * 6.2 * k
            out.append({'p': [(px - w * sin(a), py + w * cos(a))] + ell(qx, qy, w * .92, a0=math.degrees(a) + 90, a1=math.degrees(a) - 90, n=8) + [(px + w * sin(a), py - w * cos(a))]})
            if d > 1:
                for da in (-.55, .1, .62): branch(qx, qy, a + da * r.uniform(.8, 1.2), L * r.uniform(.66, .84), d - 1, out)
            return out
        b = branch(x, y, -pi / 2, 84 * k, 4, []); s.shape(b, fill=c, stroke=INK, sw=4); s.shape([dict(p=q['p']) for q in b], fill=mix(c, '#FFFFFF', .12), how='pop', weight=.3)
    coral(190, 1130, 1.15, '#FF7E8A'); coral(1010, 1120, 1.05, '#B77CE8'); coral(830, 1170, .62, '#FFA64D')
    for x, y, h, c in ((60, 1110, 420, '#3FBF7F'), (330, 1130, 330, '#2F9E6E'), (690, 1100, 300, '#57CC8A'), (1130, 1100, 460, '#3FBF7F'), (560, 1120, 220, '#2F9E6E')):
        for d in (-26, 0, 28):
            L = h * r.uniform(.7, 1); left = [(x + d + 22 * sin(t * 7 + d) - 13 * (1 - t), y - L * t) for t in [i / 14 for i in range(15)]]; right = [(px + 26 * (1 - i / 14), py) for i, (px, py) in enumerate(left)]
            s.shape(smooth(left + right[::-1], n=3), grad=[mix(c, '#FFFFFF', .3), c, mix(c, INK, .3)], stroke=INK, sw=4, weight=.6)
    for x, y, k, c in ((430, 1205, 1, '#FF6B6B'), (930, 1240, .8, '#FFD93D')):
        s.shape(smooth([(x + (62 if i % 2 == 0 else 28) * k * cos(i * pi / 5 - pi / 2), y + (62 if i % 2 == 0 else 28) * k * sin(i * pi / 5 - pi / 2)) for i in range(10)], True, 5), fill=c, stroke=INK, sw=5); s.shape([ell(x - 13 * k, y - 6 * k, 6 * k), ell(x + 13 * k, y - 6 * k, 6 * k)], fill=INK, how='pop', weight=.1); s.line([smooth([(x - 11 * k, y + 10 * k), (x, y + 18 * k), (x + 11 * k, y + 10 * k)])], INK, 4, how='pop', weight=.1)

    s.step('octopus', seconds=8)
    ox, oy = 640, 760
    for i in range(6):
        side = -1 if i < 3 else 1; j = (2 - i if i < 3 else i - 3); a = 40 + j * 52
        c = smooth([(ox + side * (24 + j * 30), oy + 70), (ox + side * (50 + a), oy + 170 + j * 6), (ox + side * (40 + a * 1.25), oy + 262 - j * 34), (ox + side * (96 + a * 1.35), oy + 292 - j * 66), (ox + side * (124 + a * 1.35), oy + 232 - j * 66)], n=7)
        n = len(c); q = []; p = []
        for k, (x, y) in enumerate(c):
            x2, y2 = c[min(n - 1, k + 1)]; x1, y1 = c[max(0, k - 1)]; d = math.hypot(x2 - x1, y2 - y1) or 1; w = 27 * (1 - k / n) + 6; q.append((x - (y2 - y1) / d * w, y + (x2 - x1) / d * w)); p.append((x + (y2 - y1) / d * w, y - (x2 - x1) / d * w))
        s.shape(q + p[::-1], grad=['#FF9AC8', '#F0609E'], stroke=INK, sw=5)
        s.shape([ell(c[k][0], c[k][1], 7 - k * .16, n=8) for k in range(6, n - 4, 5)], fill='#FFD3E6', how='pop', weight=.15)
    s.shape(smooth([(ox - 128, oy + 74), (ox - 158, oy - 60), (ox - 104, oy - 180), (ox, oy - 218), (ox + 104, oy - 180), (ox + 158, oy - 60), (ox + 128, oy + 74), (ox, oy + 116)], True, 8), grad=['#FFB3D6', '#F0609E'], stroke=INK, sw=6)
    s.shape(ell(ox - 62, oy - 140, 34, 20, rot=-32), fill='#FFFFFF', op=.5, how='pop', weight=.1)
    for d in (-1, 1):
        s.shape(ell(ox + d * 56, oy - 28, 42, 50), fill='#FFFFFF', stroke=INK, sw=5); s.shape(ell(ox + d * 50, oy - 20, 24, 31), fill=INK, how='pop', weight=.15); s.shape([ell(ox + d * 50 - 9, oy - 34, 10), ell(ox + d * 50 + 9, oy - 8, 5)], fill='#FFFFFF', how='pop', weight=.1); s.shape(ell(ox + d * 104, oy + 32, 24, 14), fill='#FF7DB4', how='pop', weight=.1)
    s.shape(ell(ox, oy + 34, 40, 34, 0, 180), fill='#8A1F52', stroke=INK, sw=5); s.shape(ell(ox, oy + 58, 20, 9), fill='#FF7D9C', how='pop', weight=.1)

    s.step('fish', seconds=9)
    def fish(x, y, k, c1, c2, stripe, flip=1):
        f = lambda q: move(q, x, y, k, kx=k * flip)
        s.shape(f(smooth([(-70, 0), (-132, -56), (-116, 0), (-132, 56)], True, 6)), fill=c2, stroke=INK, sw=5)
        s.shape(f(smooth([(-20, -56), (10, -100), (58, -62)], n=6)), fill=c2, stroke=INK, sw=5); s.shape(f(smooth([(-6, 56), (6, 92), (44, 54)], n=6)), fill=c2, stroke=INK, sw=5)
        s.shape(f(ell(0, 0, 92, 64)), grad=[mix(c1, '#FFFFFF', .35), c1], stroke=INK, sw=5)
        for bx in (-46, -6): s.shape(f([(bx + 12 * cos(t) * 0 + 0, -58 * math.sqrt(max(0, 1 - (bx / 92) ** 2)))] + smooth([(bx + 12, -58 * math.sqrt(max(0, 1 - ((bx + 12) / 92) ** 2))), (bx + 24, 0), (bx + 12, 58 * math.sqrt(max(0, 1 - ((bx + 12) / 92) ** 2)))]) + smooth([(bx, 58 * math.sqrt(max(0, 1 - (bx / 92) ** 2))), (bx + 8, 0), (bx, -58 * math.sqrt(max(0, 1 - (bx / 92) ** 2)))])) if (t := 0) == 0 else [], fill=stripe, how='pop', weight=.15)
        s.shape(f(ell(50, -16, 18)), fill='#FFFFFF', stroke=INK, sw=4, how='pop', weight=.12); s.shape(f(ell(54, -15, 9)), fill=INK, how='pop', weight=.08); s.line([f(smooth([(58, 22), (70, 27), (80, 16)]))], INK, 4, how='pop', weight=.08)
        s.shape(f(smooth([(6, 6), (-26, 24), (4, 32)], True, 5)), fill=c2, stroke=INK, sw=4, how='pop', weight=.12)
    fish(270, 480, 1.05, '#FF8C42', '#FFD166', '#FFFFFF'); fish(960, 560, .95, '#FFD93D', '#FF6B6B', '#3D7BE0', -1); fish(1010, 250, .7, '#4ED8C7', '#1F9FB0', '#FFF3B0', -1); fish(140, 760, .62, '#C49BFF', '#7F5AF0', '#FFFFFF')
    for i in range(6): fish(430 + (i % 3) * 92 + (i // 3) * 40, 300 + (i // 3) * 66 - (i % 3) * 16, .3, '#FF6FA5', '#FFC2DD', '#FFFFFF')
    # kaplumbağa
    tx, ty = 300, 190
    for px, py, a in ((-104, 40, 38), (90, 46, -36), (-86, -42, -30), (92, -44, 34)): s.shape(ell(tx + px, ty + py, 58, 24, rot=a), grad=['#A6E27A', '#5DB35A'], stroke=INK, sw=5, weight=.4)
    s.shape(ell(tx + 146, ty - 6, 42, 36), grad=['#B8EE8C', '#6BC063'], stroke=INK, sw=5); s.shape(ell(tx + 158, ty - 14, 7), fill=INK, how='pop', weight=.08); s.line([smooth([(tx + 160, ty + 8), (tx + 170, ty + 10), (tx + 178, ty + 2)])], INK, 4, how='pop', weight=.08)
    s.shape(ell(tx, ty, 118, 86), grad=['#C98B4B', '#8A5526'], stroke=INK, sw=6)
    hexa = lambda x, y, k: [(x + k * cos(i * pi / 3), y + k * .74 * sin(i * pi / 3)) for i in range(6)]
    s.shape([hexa(tx, ty, 36)] + [hexa(tx + 66 * cos(a), ty + 49 * sin(a), 25) for a in [pi / 6 + i * pi / 3 for i in range(6)]], fill='#E8B36A', stroke='#6B3F1A', sw=4)

    s.step('submarine', seconds=8)
    x, y = 850, 950; s.shape(rrect(x - 40, y - 168, 90, 74, 20), fill='#FF9F1C', stroke=INK, sw=6)
    s.shape(smooth([(x + 10, y - 168), (x + 10, y - 214), (x + 48, y - 214)], n=5) + smooth([(x + 48, y - 196), (x + 30, y - 196), (x + 30, y - 168)], n=5), fill='#E07A0B', stroke=INK, sw=5)
    s.shape([(x + 178, y - 26), (x + 246, y - 74), (x + 246, y + 34)], fill='#E07A0B', stroke=INK, sw=6)
    s.shape(ell(x, y - 20, 200, 98), grad=['#FFE066', '#FFC21A', '#F29A0B'], stroke=INK, sw=6); s.shape(smooth([(x - 190, y + 6), (x, y + 40), (x + 190, y + 6), (x + 120, y + 60), (x, y + 78), (x - 120, y + 60)], True, 6), fill='#F2790F', op=.65, how='pop', weight=.2)
    for i, wx in enumerate((-104, -8, 88)): s.shape(ell(x + wx, y - 26, 39), fill='#FFFFFF', stroke=INK, sw=5, weight=.4); s.shape(ell(x + wx, y - 26, 28), grad=['#C5F1FF', '#5EC0EA'], stroke=INK, sw=4, weight=.3); s.line([smooth([(x + wx - 16, y - 34), (x + wx - 8, y - 44), (x + wx + 2, y - 47)])], '#FFFFFF', 5, how='pop', weight=.06)
    s.step('bubbles', seconds=5)
    for _ in range(26):
        bx, by, q = r.uniform(40, 1160), r.uniform(40, 1050), r.uniform(8, 26)
        s.shape([{'p': ell(bx, by, q)}, {'p': ell(bx - q * .35, by - q * .35, q * .2, n=8), 'fill': '#FFFFFF', 'w': 0}], fill='#DFF8FF', stroke='#FFFFFF', sw=3, op=.62, how='pop', weight=.25)
    return s


SCENES = [ocean]
if __name__ == '__main__':
    for f in SCENES + __import__('vector').SCENES[1:2]:
        d = f().d; preview(d, f'/tmp/shots/{d["id"]}.png', .7); print(d['id'], sum(len(x['items']) for x in d['steps']))
