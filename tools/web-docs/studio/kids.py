"""Çocuk modu örneği: denizin altı (gerçek arayüzde)."""
from studio import *
from kit import smooth


def ocean(lang='tr', name='Denizin altı'):
    v = Kids('kids-ocean', 'KIDS', 1800, 1000, lang, name); v.prepare(); v.op('rec', dir=OUT(v))
    wave = lambda x0, x1, y, a, n=9, p=0: smooth([(x0 + (x1 - x0) * i / n, y + a * math.sin(i * 1.7 + p)) for i in range(n + 1)], n=5)
    weed = lambda x, y, h, a, p=0: smooth([(x + a * math.sin(i * 1.3 + p) * (.4 + i / 7), y - h * i / 7) for i in range(8)], n=6)

    v.step('water'); v.background('teal'); v.hold(.4)

    v.step('sand'); v.paint(2, 'yellow'); v.stroke(wave(-20, 1820, 975, 6), 1.2); v.speed(2); v.stroke(wave(1820, -20, 935, 9, p=1), 1); v.stroke(wave(-20, 1820, 900, 12, p=2), 1)
    v.beat(); v.speed(1); v.paint(1, 'green'); v.stroke(weed(110, 900, 430, 30), .8); v.speed(2)
    for x, h, p in ((170, 300, 2), (1690, 460, 1), (1745, 330, 3), (900, 250, 2)): v.stroke(weed(x, 900, h, 26, p), .6)
    v.paint(None, 'lime')
    for x, h, p in ((60, 260, 1), (1630, 280, 0), (850, 170, 4)): v.stroke(weed(x, 905, h, 24, p), .5)
    v.beat(); v.speed(1); v.paint(None, 'pink')
    def coral(x, y, k):
        yield smooth([(x, y), (x + 6 * k, y - 110 * k), (x - 6 * k, y - 240 * k)], n=6)
        for a, b, c, w in ((-1, 60, 130, 74), (1, 90, 110, 70), (-1, 150, 70, 46), (1, 170, 60, 42)): yield smooth([(x, y - b * k), (x + a * w * .8 * k, y - (b + 26) * k), (x + a * w * k, y - (b + c) * k)], n=6)
    for k, p in enumerate(coral(1500, 905, 1.05)): v.speed(1 if k < 2 else 2); v.stroke(p, .5)
    v.paint(None, 'orange')
    for p in coral(330, 905, .9): v.stroke(p, .4)
    v.speed(1); v.paint(0, 'black')

    v.step('animals'); B = {'octopus': (690, 290, 1090, 700), 'fish': (250, 70, 640, 330), 'whale': (1190, 40, 1690, 370), 'turtle': (330, 380, 700, 640), 'crab': (1020, 660, 1390, 930), 'star': (520, 690, 780, 950), 'jelly': (1240, 400, 1500, 700)}
    v.shape('octopus', *B['octopus']); v.beat(); v.shape('fish', *B['fish']); v.speed(2)
    for k in ('whale', 'turtle', 'crab', 'star', 'jelly'): v.shape(k, *B[k])

    v.step('colors'); v.speed(1); v.bucket('pink', (890, 420)); v.beat(); v.bucket('orange', (480, 200), (1205, 810)); v.bucket('blue', (1450, 220)); v.bucket('lime', (500, 530)); v.bucket('purple', (1370, 480)); v.bucket('red', (650, 830))

    v.step('details'); O = ((845, 432), (946, 432)); F = ((348, 209), (671, 496))
    def dots(at, d=0):
        for x, y in at: v.op('at', x=x + d, y=y + d, hold=2, after=3)
    v.paint(2, 'white'); dots(O); v.paint(1); dots(F); v.paint(1, 'black'); dots(O, 4); v.paint(0); dots(F, 3)
    v.beat(); v.paint(0, 'white')
    for k, (x, y, q) in enumerate(((760, 170, 46), (850, 90, 34), (1130, 300, 42), (1090, 190, 30), (190, 340, 40), (130, 235, 30), (1600, 500, 34))):
        v.speed(1 if k < 2 else 2); v.stroke([(x + q * math.sin(i * math.pi / 12), y - q * math.cos(i * math.pi / 12)) for i in range(27)], 1.4)
    v.speed(1); v.op('tap', cd=('Bitti', 'Done')[v.i]); v.op('tap', tag='simple_tool_select'); v.op('at', x=1000, y=60, hold=1, after=4); v.hold(1.5); v.op('done')
    return v


def OUT(v): return f"{os.environ.get('DG_FRAMES', '/tmp/studio')}/{v.lang}/{v.id}"


if __name__ == '__main__':
    lang = sys.argv[1] if len(sys.argv) > 1 else 'tr'
    v = ocean(lang, {'tr': 'Denizin altı', 'en': 'Under the sea'}[lang]); print(len(v.ops)); print(send(v.ops)[-900:])
