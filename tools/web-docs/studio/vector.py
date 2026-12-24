"""Vektörel çizim örnekleri: kalem aracı, şekiller, boya kutusu, gradyan ve tekrarlama ile (gerçek arayüzde)."""
from studio import *


def city(lang='tr', name='Gün batımında kent'):
    v = Vec('vector-city', 'ART', 1600, 1000, lang, name); H = 700
    v.prepare(); v.op('rec', dir=OUT(v))

    v.step('sky')
    v.gradient(['#2B1B5E', '#A8407E', '#F98E5B', '#FFD98A'], [(400, 300)])
    v.beat(); v.circle(1130, 450, 130, '#FFE08A'); v.gradient(['#FFF8D0', '#FFC05C'], [(1130, 450)])
    v.beat(); v.shape('round', 860, 180, 1180, 214, '#F7B7A6'); v.bucket('#F7B7A6', (1000, 197))
    v.speed(2); v.shape('round', 980, 150, 1300, 184); v.bucket('#F7B7A6', (1200, 167)); v.shape('round', 90, 110, 400, 142, '#8A4C94'); v.bucket('#8A4C94', (240, 126)); v.shape('round', 200, 142, 480, 172); v.bucket('#8A4C94', (440, 157))

    v.step('far'); v.speed(1)
    far = [(4, H), (4, 520), (110, 520), (110, 460), (200, 460), (200, 560), (300, 560), (330, 420), (390, 420), (420, 560), (520, 560), (520, 480), (640, 480), (640, 580), (760, 580), (760, 520), (880, 520), (880, 610),
           (1010, 610), (1010, 570), (1090, 570), (1090, 630), (1230, 630), (1230, 560), (1330, 560), (1330, 500), (1420, 500), (1420, 590), (1500, 590), (1500, 540), (1596, 540), (1596, H)]
    v.pen(far[:10], '#7A3B78', closed=None); v.speed(2); v.pen(far[10:], closed=None); v.speed(1); v.tap(*far[0], after=4)
    v.beat(); v.gradient(['#7A3B78', '#C2607A'], [(50, 640)])

    v.step('near'); v.speed(1)
    B = [([(60, H), (60, 380), (150, 320), (240, 380), (240, H)], ('#4B2C74', '#2A1B4E')),
         ([(268, H), (268, 300), (310, 300), (310, 250), (400, 250), (400, 300), (442, 300), (442, H)], ('#3E2A78', '#231A4C')),
         ([(470, H), (470, 440), (620, 390), (620, H)], ('#5A3280', '#2E1D52')),
         ([(648, H), (648, 260), (722, 170), (796, 260), (796, H)], ('#35266C', '#1E1744'))]
    for i, (p, g) in enumerate(B):
        v.speed(1 if i < 1 else 2)
        if i == 1: v.beat()
        v.pen(p, '#2A1B4E'); v.gradient(list(g), [(p[0][0], 660)])

    v.step('windows'); v.speed(1)
    v.shape('rect', 88, 420, 116, 458, '#FFD36E'); v.bucket('#FFD36E', (102, 439)); v.beat(); v.grid(3, 4, 22, 24)
    v.speed(2); v.beat()
    for x, y, c, r, gx, gy in ((296, 340, 3, 5, 20, 26), (498, 470, 2, 3, 38, 30), (680, 300, 2, 6, 30, 22)):
        v.shape('rect', x, y, x + 30, y + 38); v.bucket('#FFD36E', (x + 15, y + 19)); v.grid(c, r, gx, gy)

    v.step('water'); v.speed(1)
    v.shape('rect', 4, H, 1596, 996, '#3A2A6B'); v.gradient(['#E9807A', '#6B3C86', '#241A52'], [(500, 880)])
    v.beat(); v.speed(1)
    for i, (w, y) in enumerate(((150, 716), (110, 756), (76, 796), (44, 836))):
        v.speed(1 if i < 1 else 2); v.shape('round', 1130 - w, y, 1130 + w, y + 18, '#FFD98A'); v.bucket('#FFD98A', (1130, y + 9))

    v.step('bridge'); v.speed(1)
    def tower(x): v.shape('rect', x - 15, 466, x + 15, 880, '#C93A4E'); v.bucket('#C93A4E', (x - 15, 640))
    def cables(x):
        q = []
        for k in range(5): q += [(x - 270 + k * 52, 770), (x - 6, 486 + k * 26)]
        for k in range(5): q += [(x + 6, 590 - k * 26), (x + 62 + k * 52, 770)]
        return q
    tower(960); v.beat(); c = cables(960); v.pen(c[:4], '#FFE3C2', closed=None); v.speed(3); v.pen(c[4:], closed=False)
    v.speed(2); tower(1440); v.speed(3); v.pen(cables(1440)[:-6], '#FFE3C2', closed=False)
    v.speed(1); v.beat(); v.shape('rect', 640, 768, 1596, 792, '#A62B45'); v.bucket('#A62B45', (820, 780))

    v.step('boat'); v.speed(1)
    v.pen([(230, 890), (460, 890), (420, 945), (268, 945)], '#7A2438'); v.bucket('#B5384C', (340, 920))
    v.beat(); v.speed(1); v.pen([(350, 880), (350, 720), (446, 880)], '#FFF3DC'); v.bucket('#FFF3DC', (370, 850)); v.speed(2); v.pen([(334, 880), (334, 750), (262, 880)], '#FFD9B0'); v.bucket('#FFD9B0', (318, 860))
    v.speed(1); v.clear(); v.hold(1.5); v.op('done')
    return v


def OUT(v): return f"{os.environ.get('DG_FRAMES', '/tmp/studio')}/{v.lang}/{v.id}"


if __name__ == '__main__':
    lang = sys.argv[1] if len(sys.argv) > 1 else 'tr'
    v = city(lang, {'tr': 'Gün batımında kent', 'en': 'City at sunset'}[lang]); print(len(v.ops)); print(send(v.ops)[-900:])
