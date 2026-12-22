import os; os.environ['PS']='12'
import plan as P, numpy as np, math
from PIL import Image, ImageDraw, ImageFont, ImageFilter
F=lambda s,b=True: ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf'%('-Bold' if b else ''),s)
COL=[(120,130,146),(196,160,72),(66,176,142),(20,140,134),(200,120,66),(62,104,206),(128,80,200),(206,104,44),(186,52,70),(122,168,50),(190,154,40),(52,162,92),(104,96,190),(66,76,98),(84,94,118),(44,48,66),(44,48,66)]
W,H=2600,1900; K=1760/116; OX,OY=70,110
bg=(12,15,24); im=np.zeros((P.N,P.N,3),np.uint8); im[:]=bg
hull=P.rad<=56.6; im[hull]=(222,228,238); im[P.free]=np.array(COL,np.uint8)[P.label[P.free]]
pl=Image.fromarray(im).resize((1760,1760),Image.LANCZOS)
C=Image.new('RGB',(W,H),bg); C.paste(pl,(OX,OY)); d=ImageDraw.Draw(C,'RGBA')
q=lambda x,z:(OX+(x+58)*K,OY+(z+58)*K)
def dash(a,b,c,w,on=16,off=10):
    L=math.dist(a,b); t=0
    while t<L: e=min(L,t+on); d.line([(a[0]+(b[0]-a[0])*t/L,a[1]+(b[1]-a[1])*t/L),(a[0]+(b[0]-a[0])*e/L,a[1]+(b[1]-a[1])*e/L)],fill=c,width=w); t+=on+off
for a,b in P.DUCT: dash(q(*P.V[a][2:]),q(*P.V[b][2:]),(255,240,120,210),5)
def vent(x,y,r=17): d.rectangle((x-r,y-r,x+r,y+r),fill=(20,22,30),outline=(255,240,120),width=4); [d.line((x-r+6,y+k,x+r-6,y+k),fill=(255,240,120),width=3) for k in (-6,0,6)]
def job(x,y,r=11): d.ellipse((x-r,y-r,x+r,y+r),fill=(255,255,255),outline=(20,22,30),width=4)
def text(x,y,t,f,c=(255,255,255),box=True):
    ls=t.split('\n'); 
    w=max(d.textlength(s,font=f) for s in ls); h=(f.size+6)*len(ls)
    if box: d.rounded_rectangle((x-w/2-10,y-h/2-6,x+w/2+10,y+h/2+4),8,fill=(10,13,22,215))
    for i,s in enumerate(ls): d.text((x,y-h/2+i*(f.size+6)),s,font=f,fill=c,anchor='ma')
for l,b in P.OUTER: text(*q(*P.pt(52.6 if l in(5,8,9,12) else 47,b+(-2.6 if (l-5)%2==0 else 2.6))),P.ROOMS[l],F(27))
for l,b in P.INNER: text(*q(*P.pt(21.6 if l in(1,3) else 20.5,b+4)),P.ROOMS[l].replace('Life Support','Life\nSupport'),F(23))
text(*q(0,7.2),'Atrium',F(24))
for b in (45,135,225,315): text(*q(*P.pt(51.6,b-1.5)),'closet',F(18),(200,206,220))
for b in (0,90,180,270): text(*q(*P.pt(39.7,b)),'dead\nend',F(18),(200,206,220))
for l,x,z in P.JOBS: job(*q(x,z))
for v in P.V: vent(*q(*v[2:]))
d.text((OX,30),'ASTERION, PROPOSED LAYOUT',font=F(46),fill='white'); d.text((OX+900,46),'north up, same outer size as now (112 blocks across)',font=F(24,False),fill=(170,180,200))
# sidebar
sx=1900; y=60; 
d.text((sx,y),'What one player can see',font=F(34),fill='white'); y+=56
def inset(fr,cell,src,y,title):
    n=fr.shape[0]; a=np.linspace(0,2*np.pi,2400,endpoint=False); pts=[]
    for t in a:
        r=0
        while True:
            i=int(src[0]+math.sin(t)*r); j=int(src[1]+math.cos(t)*r)
            if not(0<=i<n and 0<=j<n) or not fr[i,j]: break
            r+=.25*cell if cell>1 else .1
        pts.append((src[1]+math.cos(t)*r,src[0]+math.sin(t)*r))
    s=300; g=Image.new('RGB',(n,n),bg); 
    ii,jj=np.mgrid[0:n,0:n]; m=np.zeros((n,n,3),np.uint8)+np.array(bg,np.uint8); m[np.hypot(ii-n/2,jj-n/2)<=56.6*cell]=(222,228,238); m[fr]=(58,68,92); g=Image.fromarray(m).resize((s*2,s*2),Image.NEAREST); e=ImageDraw.Draw(g,'RGBA'); k=s*2/n
    e.polygon([(p[0]*k,p[1]*k) for p in pts],fill=(255,196,70,225)); c=(src[1]*k,src[0]*k); e.ellipse((c[0]-9,c[1]-9,c[0]+9,c[1]+9),fill=(230,40,60),outline='white',width=2)
    C.paste(g.resize((s,s),Image.LANCZOS),(sx if title=='Now' else sx+330,y+36)); d.text(((sx if title=='Now' else sx+330)+150,y),title,font=F(26),fill='white',anchor='ma')
old=[l.rstrip('\n').ljust(117) for l in open('old.txt')]; of=np.array([[c in '.o' for c in l] for l in old]); 
p=P.pt(28.6,14); 
inset(of,1,(p[1]+58.5,p[0]+58.5),y,'Now'); inset(P.free,P.S,((p[1]+58)*P.S,(p[0]+58)*P.S),y,'Proposed'); y+=360
d.text((sx,y),'Yellow is everything visible from the red dot.',font=F(21,False),fill=(170,180,200)); y+=54
R=[l.strip() for l in open('numbers.txt')]
for r in R:
    a,b,c=r.split('|'); d.text((sx,y),a,font=F(22,False),fill=(205,212,226)); d.text((sx+510,y),b,font=F(22),fill=(240,150,140),anchor='ra'); d.text((sx+650,y),c,font=F(22),fill=(130,230,160),anchor='ra'); y+=38
y+=26; d.text((sx,y),'Key',font=F(34),fill='white'); y+=62
vent(sx+18,y+12); d.text((sx+56,y),'Vent grate (21, now 13)',font=F(22,False),fill='white'); y+=50
dash((sx,y+12),(sx+42,y+12),(255,240,120),5); d.text((sx+56,y),'Duct, aliens only',font=F(22,False),fill='white'); y+=50
job(sx+18,y+12); d.text((sx+56,y),'Job spot, in a corner or behind a screen',font=F(22,False),fill='white'); y+=50
d.rectangle((sx,y,sx+38,y+26),fill=(222,228,238)); d.text((sx+56,y),'Full-height wall or screen',font=F(22,False),fill='white'); y+=66
d.text((sx,y),'How it helps the alien',font=F(34),fill='white'); y+=56
for t in open('why.txt').read().strip().split('\n'):
    n,t=t.split('|'); d.ellipse((sx,y,sx+32,y+32),fill=(255,196,70)); d.text((sx+16,y+16),n,font=F(20),fill=(20,20,30),anchor='mm')
    words=t.split(); line=''
    for w in words+[None]:
        if w is None or d.textlength(line+' '+w,font=F(22,False))>590: d.text((sx+46,y+2),line.strip(),font=F(22,False),fill=(225,230,240)); y+=31; line=w or ''
        else: line+=' '+w
    y+=16
print(y); C.save('/tmp/lay/Asterion-layout-proposal.png')
