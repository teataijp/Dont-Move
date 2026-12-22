import numpy as np, heapq, math, json, sys
import os
S=int(os.environ.get('PS','4')); R=58; N=2*R*S            # quarter-block raster
yy,xx=np.mgrid[0:N,0:N]; X=(xx+.5)/S-R; Z=(yy+.5)/S-R
rad=np.hypot(X,Z); brg=np.degrees(np.arctan2(X,-Z))%360
def ang(a): return (brg-a+180)%360-180
free=np.zeros((N,N),bool); label=np.full((N,N),-1,np.int16)
def sec(r0,r1,c,w0,w1): d=ang(c); return (rad>=r0)&(rad<=r1)&(d>=w0)&(d<=w1)
def strip(r0,r1,c,half): # straight radial passage, constant width
    t=math.radians(c); u=X*math.sin(t)-Z*math.cos(t); v=X*math.cos(t)+Z*math.sin(t); return (u>=r0)&(u<=r1)&(abs(v)<=half)
def carve(m,l): free[m]=True; label[m]=l
def wall(m): free[m]=False
ROOMS=['Central Atrium','Command','Medical','Life Support','Cafeteria','Communications','Laboratory','Engineering','Reactor','Waste','Cargo','Hydroponics','Lounge','Ring corridor','Spoke','Service closet','Nook']
INNER=[(1,0),(2,90),(3,180),(4,270)]
OUTER=[(5,22.5),(6,67.5),(7,112.5),(8,157.5),(9,202.5),(10,247.5),(11,292.5),(12,337.5)]
carve(rad<=10.5,0)
carve((rad>=27)&(rad<=31.5),13)
G={'doors':[],'vents':[],'jobs':[]}
def door(r0,r1,c,half,l,kind='door'): carve(strip(r0,r1,c,half)&(label!=0)&(label!=13)|strip(r0,r1,c,half)&~free,l); G['doors'].append((c,(r0+r1)/2,half,kind))
# four bent spokes, each one a dog-leg with a blind middle
for b in (45,135,225,315):
    carve(strip(10,18.2,b-11,1.75)&~free,14); carve(sec(14.8,18.6,b,-16.5,16.5),14); carve(strip(15.5,27.5,b+11,1.75)&~free,14)
for l,b in INNER:
    carve(sec(12.5,25.5,b,-22,23)|sec(19.9,25.5,b,-25.5,41),l)
    # half-height islands do not block the plan; the full-height screen makes a blind back half
    wall(sec(18.6,19.4,b,-9,19)&(label==l)); wall(sec(19.9,23.4,b,21.6,23.6)&(label==l))
    door(25,27.5,b-17,1.75,l); door(10,13,b+14,1.6,l)
for l,b in OUTER:
    carve(sec(33.5,55,b,-20.4,20.4),l)
    odd=(l-5)%2; s=1 if odd else -1               # mirrored within a pair, so partners meet at the closet
    wall(sec(37,37.9,b,*( (-20.5,-1) if s<0 else (1,20.5)))&(label==l))        # baffle behind the door
    wall(sec(37.9,49,b,-s*2-.7,-s*2+.7)&(label==l))                            # full-height partition: front half and blind half
    door(31,34,b+s*8,1.9,l)
# service closets between partners: (Comms|Lab) (Engineering|Reactor) (Waste|Cargo) (Hydroponics|Lounge)
for b in (45,135,225,315):
    wall(sec(41.5,56,b,-6.6,6.6)); m=sec(43,54.4,b,-5.2,5.2); carve(m,15); wall(sec(48.3,49.1,b,-5.2,1.6)&(label==15)) 
    carve(sec(44.2,47,b,-7.2,-4.8)&~free,15); carve(sec(51,53.6,b,4.8,7.2)&~free,15)
    G['doors']+= [(b-6,45.6,1.4,'service'),(b+6,52.3,1.2,'service')]
# dead-end nooks off the ring, on the walls that partners do not share
for b in (0,90,180,270):
    wall(sec(32,43.4,b,-6.5,6.5)); carve(strip(31,35,b-3,1.6)&~free,16); carve(sec(33.6,42,b,-4.6,4.6),16); wall(sec(36.6,37.4,b,-5,1)&(label==16)); G['doors'].append((b-3,32.6,1.6,'nook'))
# bulkhead frames every 22.5 degrees cut the view round the ring; every second one is on the inside
for i in range(16):
    c=i*22.5+4; wall(sec(29.6,31.6,c,-1.3,1.3)&(label==13)) if i%2==0 else wall(sec(26.9,28.9,c,-1.3,1.3)&(label==13))
wall(rad<=3.2)
# leftovers behind walls are solid
from collections import deque
def keep():
    seen=np.zeros_like(free); q=deque([(int((R)*S),int((R+6)*S))]); seen[q[0]]=True
    while q:
        i,j=q.popleft()
        for u,v in ((i+1,j),(i-1,j),(i,j+1),(i,j-1)):
            if free[u,v] and not seen[u,v]: seen[u,v]=True; q.append((u,v))
    free[:]=seen
keep()
#    # the atrium tree and its trunk screen
def pt(r,b): t=math.radians(b); return r*math.sin(t),-r*math.cos(t)
V=[('A',0,7.2,30)]
for l,b in INNER: V.append((ROOMS[l][0],l,23,b+33))
for l,b in OUTER:
    s=1 if (l-5)%2 else -1; V.append((ROOMS[l][0],l,51.6,b-s*8))
for b in (45,135,225,315): V.append(('s',15,46.2,b+1.5)); V.append(('s',14,16.7,b))
V=[(n,l,*pt(r,b)) for n,l,r,b in V]
def vi(l,near=None): c=[k for k,v in enumerate(V) if v[1]==l]; return c if near is None else min(c,key=lambda k:math.hypot(V[k][2]-near[0],V[k][3]-near[1]))
DUCT=[]
for q,b in enumerate((45,135,225,315)):
    cl=vi(15,pt(46,b)); el=vi(14,pt(17,b)); DUCT+=[(cl,vi(5+2*q)[0]),(cl,vi(6+2*q)[0]),(el,0),(el,vi(1+q)[0]),(el,vi(1+(q+1)%4)[0]),(vi(6+2*q)[0],vi(5+(2*q+2)%8)[0]),(cl,vi(1+q)[0]),(cl,vi(1+(q+1)%4)[0])]
JOBS=[]
for l,b in INNER: JOBS+=[(l,*pt(16.2,b-7)),(l,*pt(22.6,b-15))]
for l,b in OUTER:
    s=1 if (l-5)%2 else -1; JOBS+=[(l,*pt(47,b-s*9)),(l,*pt(49.5,b+s*13)),(l,*pt(40.5,b+s*14))]
def idx(x,z): return int((z+R)*S),int((x+R)*S)
def nearest_free(x,z):
    i,j=idx(x,z); f=np.argwhere(free); k=np.argmin(((f-[i,j])**2).sum(1)); return tuple(f[k])
if __name__=='__main__':
    def isovist(fr,floor,name,cell,n=700,seed=3):
        rng=np.random.default_rng(seed); pts=np.argwhere(floor); p=pts[rng.choice(len(pts),n,replace=False)]+.5
        a=np.linspace(0,2*np.pi,540,endpoint=False); ca,sa=np.cos(a),np.sin(a); area=floor.sum(); out=[]; far=[]; seen_by=[]
        step=.5
        for q in p:
            alive=np.ones(540,bool); L=np.zeros(540); d=0
            while alive.any() and d<fr.shape[0]*1.3:
                d+=step; i=(q[0]+sa*d).astype(int); j=(q[1]+ca*d).astype(int); ok=(i>=0)&(j>=0)&(i<fr.shape[0])&(j<fr.shape[1]); ok[ok]=fr[i[ok],j[ok]]; alive&=ok; L[alive]=d
            out.append(.5*np.sum(L**2)*(2*np.pi/540)/ (fr.sum())); far.append(L.max()/cell)
        o=np.array(out); print(name,'sees mean %.1f%% median %.1f%%'%(100*o.mean(),100*np.median(o)),'longest view median %.0f'%np.median(far),'max %.0f'%max(far),'hidden spots(<3%%) %.0f%%'%(100*(o<.03).mean()),'floor',floor.sum()/cell**2)
        return o
    old=[l.rstrip('\n') for l in open('/tmp/lay/old.txt')]; of=np.array([[c in '.o' for c in l.ljust(117)] for l in old]); ofl=np.array([[c=='.' for c in l.ljust(117)] for l in old])
    isovist(of,ofl,'old',1); isovist(free,free,'new',S)
    # connectivity and walking distance
    def dist(src):
        D=np.full((N//2,N//2),np.inf); F=free[::2,::2]; s=(src[0]//2,src[1]//2); D[s]=0; h=[(0,s)]
        while h:
            d,(i,j)=heapq.heappop(h)
            if d>D[i,j]: continue
            for a,b,w in ((1,0,1),(-1,0,1),(0,1,1),(0,-1,1),(1,1,1.414),(1,-1,1.414),(-1,1,1.414),(-1,-1,1.414)):
                u,v=i+a,j+b
                if 0<=u<N//2 and 0<=v<N//2 and F[u,v] and d+w<D[u,v]: D[u,v]=d+w; heapq.heappush(h,(d+w,(u,v)))
        return D/2
    D=dist(nearest_free(0,-7)); print('unreached rooms',[ROOMS[l] for l in range(17) if not np.isfinite(D[(label[::2,::2]==l)&free[::2,::2]]).all()], 'farthest',D[np.isfinite(D)].max())
    ctr={}
    for l in list(range(1,13)):
        v=[q for q in V if q[1]==l][0]; ctr[l]=nearest_free(v[2],v[3])
    w={l:dist(ctr[l]) for l in ctr}; W=lambda a,b: w[a][ctr[b][0]//2,ctr[b][1]//2]
    for a,b in ((5,6),(7,8),(9,10),(11,12),(5,1),(6,2),(7,2),(8,3),(9,3),(10,4),(11,4),(12,1),(1,3),(2,4),(12,5),(8,9)): print(ROOMS[a],'-',ROOMS[b],'walk %.0f'%W(a,b))
    dd=np.full((len(V),)*2,1e9)
    for a,b in DUCT: dd[a,b]=dd[b,a]=math.hypot(V[a][2]-V[b][2],V[a][3]-V[b][3])
    np.fill_diagonal(dd,0)
    for k in range(len(V)): dd=np.minimum(dd,dd[:,k:k+1]+dd[k:k+1])
    P=[(a,b) for a in range(1,13) for b in range(a+1,13)]; r=[(dd[vi(a)[0],vi(b)[0]]/W(a,b)) for a,b in P]; print('shorter by vent %d of %d'%(sum(x<1 for x in r),len(r)),'vents',len(V),'mean walk %.0f'%np.mean([W(a,b) for a,b in P]),'vent/walk mean %.2f'%np.mean(r),'min %.2f max %.2f'%(min(r),max(r)))
    print({ROOMS[l]:int(((label==l)&free).sum()/S/S) for l in range(17)})
