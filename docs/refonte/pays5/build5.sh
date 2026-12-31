set -e
python3 layers4.py
python3 cut.py
python3 -c "
for n in (1,3): open(f'page4/scene{n}.js','w').write(f'(window.SCENE=window.SCENE||{{}})[{n}]='+open(f'page4/scene{n}.json').read()+';\n')
"
rm page4/scene*.json
NODE_PATH=$(npm root -g) node t7.js
python3 -I -c '
from PIL import Image
a=Image.open("v5/a.png").convert("RGB").crop((0,200,320,420)).resize((960,660)); b=Image.open("page4/fond1.webp").convert("RGB").crop((0,200,320,420)).resize((960,660))
o=Image.new("RGB",(1940,660),"red"); o.paste(b,(0,0)); o.paste(a,(980,0)); o.save("v5/tl.png")
Image.open("v5/a.png").convert("RGB").crop((0,150,940,950)).save("v5/z.png")'
