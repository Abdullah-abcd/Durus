import sys; from PIL import Image,ImageDraw
f,x0,y0,x1,y1=sys.argv[1],*map(int,sys.argv[2:6]); k=min(1400//(x1-x0),1300//(y1-y0)); im=Image.open(f).convert('RGB').crop((x0,y0,x1,y1)).resize(((x1-x0)*k,(y1-y0)*k),3); d=ImageDraw.Draw(im)
for x in range((x0+9)//10*10,x1,10): d.line([((x-x0)*k,0),((x-x0)*k,im.height)],fill=(255,255,255) if x%50==0 else (90,200,200),width=1); d.text(((x-x0)*k+2,1),str(x),fill=(255,255,0))
for y in range((y0+9)//10*10,y1,10): d.line([(0,(y-y0)*k),(im.width,(y-y0)*k)],fill=(255,255,255) if y%50==0 else (90,200,200),width=1); d.text((1,(y-y0)*k+1),str(y),fill=(255,255,0))
im.save('/tmp/s/gr.png')
