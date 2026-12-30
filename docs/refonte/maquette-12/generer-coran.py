"""Écrit coran.js à partir d'un fichier de texte TÉLÉCHARGÉ sur tanzil.net (format « sourate|verset|texte »).
Rien n'est tapé ni corrigé : le texte est recopié tel quel, et la mention de Tanzil (lignes #) est gardée.
Usage : python3 generer-coran.py /chemin/quran-uthmani.txt"""
import json, pathlib, re, sys

ici = pathlib.Path(__file__).parent
meta = (ici.parent / 'maquette' / 'chemin4.js').read_text(encoding='utf-8')   # métadonnées Tanzil : nombre de versets
nb = [int(x.split(';')[0]) for x in re.search(r'D4\.sourates=`([^`]+)`', meta).group(1).split('|')]
assert len(nb) == 114 and sum(nb) == 6236, 'métadonnées inattendues'

brut = pathlib.Path(sys.argv[1]).read_text(encoding='utf-8-sig')
mention = [l for l in brut.splitlines() if l.startswith('#')]
if not any('tanzil' in l.lower() for l in mention):
    sys.exit('Refusé : la mention de Tanzil manque dans ce fichier.')
s = [[] for _ in range(114)]
for ligne in brut.splitlines():
    if not ligne.strip() or ligne.startswith('#'):
        continue
    a, b, texte = ligne.split('|', 2)
    assert int(b) == len(s[int(a) - 1]) + 1, f'verset hors ordre : {a}|{b}'
    s[int(a) - 1].append(texte)
if [len(x) for x in s] != nb:
    sys.exit('Refusé : il manque des versets (6236 attendus, sourate par sourate).')
js = json.dumps({'mention': mention, 's': s}, ensure_ascii=False).replace('<', '\\u003c')
(ici / 'coran.js').write_text('/* Texte du Coran : Tanzil.net, recopié sans changement. Écrit par generer-coran.py. */\nwindow.CORAN=' + js + ';\n', encoding='utf-8')
print('coran.js écrit : 114 sourates, 6236 versets')
