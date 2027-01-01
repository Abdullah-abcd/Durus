from PIL import Image; import sys,glob,os
for f in glob.glob('/tmp/s/f_*.png'): Image.open(f).convert('RGB').save('/home/user/Durus/docs/refonte/maquette-12/img/g-'+os.path.basename(f)[2:-4]+'.webp',quality=86,method=6)
