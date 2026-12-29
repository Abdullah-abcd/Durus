"""Écrit donnees.js depuis le dépôt : rien n'est tapé à la main (sourates, sentiers, compilations, récitateurs, icônes, cartes).
python3 docs/refonte/maquette-12/generer.py"""
import json, pathlib, re, subprocess
ICI = pathlib.Path(__file__).resolve().parent
RACINE = ICI.parents[2]
BRANCHE = 'origin/claude/project-thread-412c6y'
MAIN = 'app/src/main/'
lire = lambda f: subprocess.check_output(['git', '-C', str(RACINE), 'show', f'{BRANCHE}:{f}'], text=True)

bloc = lire(MAIN + 'java/com/durus/app/data/islamic/Surahs.kt').split('listOf(', 1)[1].split('\n    )', 1)[0]
sourates = re.findall(r'"([^"]+)" to "([^"]+)"', bloc)
assert len(sourates) == 114 and len(set(sourates)) == 114, len(sourates)

m11 = (ICI.parent / 'maquette-11/app.js').read_text()
savants = {k: json.loads('"' + v + '"') for k, v in re.findall(r"(\w+): \['([^']+)', '[^']*'\]", re.search(r'const SAV = \{(.*?)\};', m11).group(1))}
# leçons de la maquette 11 : [id, titre, savant, secondes, image] ; vrais titres et vraies durées
lecons = {i: [t, savants[s], int(d), im] for i, t, s, d, im in re.findall(r"\['(\w+)', '([^']+)', '(\w+)', (\d+), '([\w-]+)'\]", m11)}
cuir = {'fond': 'brun', 'priere': 'vert', 'wudu': 'bleu', 'arabe': 'or', 'nawawi': 'rouge'}
sentiers = [dict(id=i, nom=nom, ar=ar.replace('<br>', ' '), im=im, cuir=cuir[i], pas=[lecons[x] for x in re.findall(r"\['(\w+)', '", pas)])
            for i, nom, ar, im, pas in re.findall(r"\{ id: '(\w+)', nom: '([^']+)', livre: '([^']+)', im: '([\w-]+)', pas: lot\(\[(.*?)\]\) \}", m11, re.S)]
assert [len(x['pas']) for x in sentiers] == [7, 4, 3, 4], [len(x['pas']) for x in sentiers]
naw = next(p for p in json.loads(lire(MAIN + 'assets/paths.json'))['paths'] if p['subject'] == 'hadith')
sentiers.append(dict(id='nawawi', nom='Les 40 hadiths', ar='الأربعون النووية', im='livres', cuir='rouge', pas=[[f'Leçon {k + 1}', naw['scholar'], l['seconds'], 'livres'] for k, l in enumerate(naw['lessons'])]))
courts = [[*lecons[i], int(t)] for i, t in re.findall(r"\['(\w+)', (\d+), '", re.search(r'const COURTS = \[(.*?)\];', m11).group(1))]
seules = [lecons[i] for i in ('c1', 'j1', 'w4', 'e1')]
compilations = [dict(id=c['id'], sujet=c['subject'], t=c['title_fr'], ex=[[s['scholar'], s['e'] - s['s']] for s in c['segments']])
                for c in json.loads(lire(MAIN + 'assets/compilations.json'))['items']]
recit = []
for c in json.loads((RACINE / 'data/whitelist.json').read_text())['channels']:
    n = c.get('dedicated_to')
    if c.get('category') == 'Imam des Haram' and c.get('active') and n and n not in recit: recit.append(n)

icones = {}
for nom, corps in re.findall(r'val (\w+) by icon\((.*)\)\n', lire(MAIN + 'java/com/durus/app/ui2/design/DurusIcons.kt')):
    icones[nom] = ''.join(f'<path d="{d}"' + ('/>' if g == 'line' else ' fill="currentColor"' + (' stroke="none"/>' if g == 'dot' else '/>')) for g, d in re.findall(r'(line|dot|full)\("([^"]+)"\)', corps))

cartes = re.search(r'const CARTES = (\[.*?\n\]);', m11, re.S).group(1)
j = lambda x: json.dumps(x, ensure_ascii=False, separators=(',', ':'))
(ICI / 'donnees.js').write_text(f'''/* Écrit par generer.py : ne pas modifier à la main. */
const SOURATES={j(sourates)};
const SENTIERS={j(sentiers)};
const COURTS={j(courts)};
const SEULES={j(seules)};
const COMPILATIONS={j(compilations)};
const RECITATEURS={j(recit[:6])};
const ICONES={j(icones)};
/* cartes de la maquette 11 (textes déjà dans le dépôt) */
const CARTES={cartes};
''')
print(len(sourates), 'sourates,', len(sentiers), 'sentiers,', len(compilations), 'compilations,', len(icones), 'icônes, récitateurs :', recit)
