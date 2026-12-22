"""Labelled floor plan of the new deck from out of Plan.java (via /tmp dump). Usage: floorplan.py plan.txt out.png"""
import sys
from PIL import Image, ImageDraw, ImageFont
L=[l.rstrip('\n') for l in open(sys.argv[1])]; H=len(L); W=max(map(len,L)); K=12; OX,OY=40,110; MX,MZ=-76,-68
C=[(196,190,182),(200,164,74),(64,106,208),(132,84,204),(70,180,146),(208,108,48),(190,56,72),(26,148,142),(126,170,54),(196,160,42),(206,126,72),(56,166,96),(108,98,196)]+[(150,152,166)]*5
N=['Central Atrium','Command','Communications','Laboratory','Medical','Engineering','Reactor','Life Support','Waste','Cargo','Cafeteria','Hydroponics','Lounge']
F=lambda s:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',s)
im=Image.new('RGB',(W*K+OX*2,H*K+OY-40),(12,15,24)); d=ImageDraw.Draw(im,'RGBA'); cen={}
for z,l in enumerate(L):
    for x,c in enumerate(l):
        if c==' ': continue
        b=(OX+x*K,OY+z*K-60,OX+x*K+K-1,OY+z*K+K-61)
        if 'A'<=c<='R': d.rectangle((b[0],b[1],b[2]+1,b[3]+1),fill=C[ord(c)-65]); cen.setdefault(c,[]).append((x,z))
        else: d.rectangle((b[0],b[1],b[2]+1,b[3]+1),fill=(226,231,240) if c=='#' else (240,214,120) if c=='+' else (120,200,230))
q=lambda x,z:(OX+(x-MX)*K,OY-60+(z-MZ)*K)
R=[(-45,32,-24,34),(-26,32,-24,48),(-26,46,38,48),(36,30,38,48),(36,30,48,32)]
for a,b,c,e in R:
    p,r=q(a,b),q(c+1,e+1); d.rectangle((*p,*r),fill=(20,24,40,95))
D=[(-40,-24,39,-24),(-40,-24,-40,12),(39,-24,39,12),(-52,12,-28,12),(28,12,52,12),(-28,12,-28,50),(36,12,36,50),(-28,50,36,50),(7,-24,7,-36),(-34,-24,-34,-40),(36,-24,36,-38),(39,-12,54,-12),(-40,-14,-54,-14),(39,-2,25,-2),(-40,2,-26,2),(-28,18,-7,18),(10,-24,10,-13)]
for a,b,c,e in D: d.line((*q(a+.5,b+.5),*q(c+.5,e+.5)),fill=(255,240,120,150),width=4)
V=[(-7,18),(7,-36),(36,-38),(54,-12),(25,-2),(52,12),(30,50),(-2,50),(-28,50),(-52,12),(-26,2),(-54,-14),(-34,-40),(10,-13),(-40,-4),(39,-15),(-22,-24),(20,-24),(-28,15),(28,12)]
def vent(X,Y): d.rectangle((X-13,Y-13,X+13,Y+13),fill=(20,22,30),outline=(255,240,120),width=3); [d.line((X-8,Y+k,X+8,Y+k),fill=(255,240,120),width=2) for k in(-5,0,5)]
for x,z in V: vent(*q(x+.5,z+.5))
def stair(X,Y): d.rectangle((X-20,Y-11,X+20,Y+11),fill=(20,24,40),outline='white',width=2); [d.line((X-20+i*8,Y-11,X-20+i*8,Y+11),fill='white',width=1) for i in range(1,5)]
for x,z in ((-48,33),(-29,41),(34,39),(52,32)): stair(*q(x+.5,z))
def t(x,z,s,f): X,Y=q(x,z); w=d.textlength(s,font=f); d.rounded_rectangle((X-w/2-9,Y-f.size/2-7,X+w/2+9,Y+f.size/2+7),8,fill=(10,13,22,225)); d.text((X,Y),s,font=f,fill='white',anchor='mm')
P={'Central Atrium':(0,6),'Command':(0,-44),'Communications':(36,-46),'Laboratory':(55,-19),'Medical':(26,-13),'Engineering':(46,19),'Reactor':(27,45),'Life Support':(0,42),'Waste':(-24,36),'Cargo':(-46,22),'Cafeteria':(-26,-9),'Hydroponics':(-55,-6),'Lounge':(-34,-46)}
for n,(x,z) in P.items(): t(x,z,n,F(24))
for n,x,z in (('Fore passage',-31,-23.5),('Fore passage',30,-23.5),('Foyer',0,-23.5)): t(x,z,n,F(16))
d.text((OX,22),'ASTERION II, FLOOR PLAN',font=F(40),fill='white')
x=OX; y=H*K+OY-85
for draw,s in ((lambda:vent(x+16,y+14),'Vent (20)'),(lambda:d.line((x,y+14,x+34,y+14),fill=(255,240,120),width=4),'Duct, aliens only'),(lambda:stair(x+20,y+14),'Stairs to the service tunnel'),(lambda:d.rectangle((x,y+2,x+34,y+26),fill=(44,48,66)),'Tunnel under the deck'),(lambda:d.rectangle((x,y+2,x+34,y+26),fill=(240,214,120)),'Doorway'),(lambda:d.rectangle((x,y+2,x+34,y+26),fill=(120,200,230)),'Upper walkway door')):
    draw(); d.text((x+48,y+14),s,font=F(17),fill=(220,226,238),anchor='lm'); x+=int(48+d.textlength(s,font=F(17))+36)
im.save(sys.argv[2])
