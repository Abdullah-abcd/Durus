import sys
from PIL import Image
o=sys.argv[1];h=int(sys.argv[2]);f=[Image.open(x).convert('RGB') for x in sys.argv[3:]]
f=[i.resize((i.width*h//i.height,h)) for i in f];S=Image.new('RGB',(sum(i.width+8 for i in f),h),'#555');x=0
for i in f:S.paste(i,(x,0));x+=i.width+8
S.save(o)
