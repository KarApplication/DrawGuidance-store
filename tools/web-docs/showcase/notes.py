"""Not alma örnekleri: uygulamanın ders şekilleriyle dolu üç sayfa (şekillerin yazıları uygulamanın dilinde)."""
from kit import *

# en/boy oranları (ScienceLibrary)
ASPECT = {'bio.plant_cell': 1.3, 'bio.animal_cell': 1.3, 'bio.mitochondrion': 1.6, 'bio.dna': .62, 'bio.neuron': 2.0 / .9, 'bio.heart': 1 / 1.1, 'chem.distillation': 1.8, 'chem.molecule_3d': 1.2, 'chem.nacl_lattice': 1, 'chem.titration': .8 / 1.1,
          'chem.titration_curve': 1.5, 'chem.ph_scale': 3.2, 'phys.prism': 1.6, 'phys.telescope': 1.9, 'phys.projectile': 1.8, 'phys.rlc': 1.7, 'phys.satellite': 1.1, 'phys.doppler': 1.6, 'phys.pendulum': 1}


class Page(Scene):
    def __init__(self, id, accent):
        super().__init__(id, 'NOTES', w=1300, h=1300, paper=['#FFFFFF', '#F7FAFF'])
        self.accent = accent

    def head(self, key, half=220):
        self.step('title', mode='DRAW', seconds=4)
        self.shape(rrect(30, 40, 1240, 74, 18), grad=[mix(self.accent, '#FFFFFF', .82), mix(self.accent, '#FFFFFF', .93)], angle=0, stroke=mix(self.accent, '#FFFFFF', .45), sw=2.5)
        self.shape(rrect(30, 40, 14, 74, 7), fill=self.accent, how='pop', weight=.3)
        self.text(key, 650, 77, 44, '#16233B')
        self.brush('NOTE_HIGHLIGHTER', '#FFE066', 30, [(650 - half, 80), (650 + half, 78)], .8, .6)

    def fig(self, id, x, y, w, label=None, params=None, weight=1, tag=300):
        h = w / ASPECT[id]
        self.add(t='lib', id='sci.' + id, x=x, y=y, w=w, h=h, params=params or {}, weight=weight)
        if label:
            self.shape(rrect(x + w / 2 - tag / 2, y + h + 12, tag, 38, 19), fill=mix(self.accent, '#FFFFFF', .86), how='pop', weight=.1)
            self.text(label, x + w / 2, y + h + 31, 24, mix(self.accent, '#101828', .45))

    def box(self, x, y, w, h, keys, color, row=46):
        self.shape(rrect(x, y, w, h, 18), fill=mix(color, '#FFFFFF', .86), stroke=color, sw=3)
        for i, k in enumerate(keys): self.text(k, x + 28, y + row - 4 + i * row, 26 if i else 30, '#16233B' if i else color, bold=i == 0, align='LEFT', font='POPPINS' if i == 0 else 'NUNITO')


def cell():
    s = Page('notes-cell', '#2E9E6B'); s.head('cell.title')
    s.step('cells', seconds=8); s.fig('bio.plant_cell', 40, 128, 580, 'cell.plant'); s.fig('bio.animal_cell', 680, 128, 580, 'cell.animal')
    s.step('inside', seconds=8); s.fig('bio.mitochondrion', 40, 660, 500, 'cell.mito'); s.fig('bio.dna', 575, 650, 205, 'cell.dna', tag=180); s.fig('bio.heart', 860, 650, 350, 'cell.heart')
    s.step('nerve', seconds=5); s.fig('bio.neuron', 40, 1045, 540)
    s.step('summary', seconds=6); s.box(620, 1100, 640, 184, ['cell.s0', 'cell.s1', 'cell.s2', 'cell.s3'], '#2E9E6B', 41)
    s.brush('NOTE_BALLPOINT', '#D64545', 5, smooth([(612, 1122), (520, 1078), (420, 1092), (385, 1140)]) + [(376, 1116), (385, 1140), (408, 1128)], 1, .3)
    return s


def chemistry():
    s = Page('notes-lab', '#3B6FE0'); s.head('lab.title')
    s.step('molecules', seconds=8); s.fig('chem.molecule_3d', 40, 130, 400, 'lab.glucose', {'formula': 'C6H12O6'}); s.fig('chem.molecule_3d', 470, 130, 380, 'lab.ethanol', {'formula': 'C2H5OH'}); s.fig('chem.nacl_lattice', 900, 125, 330, 'lab.salt')
    s.step('setups', seconds=8); s.fig('chem.distillation', 40, 540, 700, 'lab.distill'); s.fig('chem.titration', 800, 535, 290, 'lab.titration')
    s.step('graphs', seconds=6); s.fig('chem.titration_curve', 40, 1000, 420); s.fig('chem.ph_scale', 500, 1010, 420)
    s.step('summary', seconds=5); s.box(960, 1015, 310, 262, ['lab.s0', 'lab.s1', 'lab.s2', 'lab.s3', 'lab.s4'], '#3B6FE0')
    s.brush('NOTE_HIGHLIGHTER', '#9BE7C4', 26, [(566, 1210), (916, 1206)], .8, .3); s.text('lab.eq', 742, 1206, 30, '#16233B')
    return s


def physics():
    s = Page('notes-physics', '#D9622B'); s.head('phys.title')
    s.step('optics', seconds=8); s.fig('phys.prism', 40, 130, 560, 'phys.prism'); s.fig('phys.telescope', 660, 150, 590, 'phys.telescope')
    s.step('motion', seconds=8); s.fig('phys.projectile', 40, 560, 600, 'phys.shot', {'v': '20', 'angle': '55'}); s.fig('phys.rlc', 690, 555, 560, 'phys.rlc')
    s.step('waves', seconds=7); s.fig('phys.satellite', 40, 985, 325); s.fig('phys.doppler', 400, 985, 470)
    s.step('summary', seconds=5); s.box(905, 1000, 360, 262, ['phys.s0', 'phys.s1', 'phys.s2', 'phys.s3', 'phys.s4'], '#D9622B')
    return s


SCENES = [cell, chemistry, physics]
