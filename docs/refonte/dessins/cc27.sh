cd /home/user/Durus/docs/refonte/maquette-12; D=../dessins/decoupe27.py; G=/tmp/s/g
c(){ [ -f $G/$1.png ] && python3 $D $G/$1.png img/v-$2.webp $3 $4 $5; }
c m1 m1 380 5; c m2 m2 380 6; c m3 m3 380 6; c b_pont pont 300; c b_livre livre 420; c b_livreo livreo 420 5; c b_fruit grenadier 300; c b_orange oranger 300 9 trou; c b_tapis tapis 300; c b_puits puits 300 9 trou; c b_banc banc 300 9 trou; c b_tente tente 340; c b_cadeau panier 300 9 trou; c b_pupitre pupitre 300
for i in jour sentier coran explorer famille; do c i_$i n-$i 120; done
python3 - <<"X"
from PIL import Image
f="img/v-pont.webp";a=Image.open(f);r,g,b,m=a.split();Image.merge("RGBA",(r.point(lambda v:int(v*.93)),g.point(lambda v:int(v*.84)),b.point(lambda v:int(v*.8)),m)).save(f,quality=88)
X
python3 -c "
from PIL import Image
a=Image.open('img/v-m1.webp');w,h=a.size;a.crop((0,0,w,h-6)).save('img/v-m1.webp',quality=88)"
