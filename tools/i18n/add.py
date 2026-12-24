#!/usr/bin/env python3
"""templates.txt'teki çevirileri uygulamanın tablolarına ekler (var olan anahtara dokunmaz)."""
import os
H = os.path.dirname(os.path.abspath(__file__)); D = os.path.join(H, '../../android/app/src/main/resources/i18n')
rows = [l.rstrip('\n').split('|') for l in open(os.path.join(H, 'templates.txt'), encoding='utf8') if l.strip() and l[0] != '#']
for r in rows: assert len(r) == 9 and all(r) and all(x.count('\\n') == r[0].count('\\n') for x in r), r[0]
for i, l in enumerate('en ar hi ja kk ko ru zh'.split(), 1):
    p = os.path.join(D, l + '.tsv'); s = open(p, encoding='utf8').read(); have = {x.split('\t')[0] for x in s.split('\n')}
    new = [f'{r[0]}\t{r[i]}' for r in rows if r[0] not in have]
    if new: open(p, 'w', encoding='utf8').write(s.rstrip('\n') + '\n' + '\n'.join(new) + '\n')
    print(l, len(new))
