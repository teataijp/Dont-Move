// Small CPU ray tracer for the station preview: vanilla style block light, smooth lighting, ambient occlusion and face shading.
// usage: trace dir < "name w h ex ey ez tx ty tz fov cut" lines. cut: hide everything at or above this y (plans), 0 = off. fov<0: orthographic height.
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <math.h>
#include <pthread.h>
#define W 288
#define H 64
#define MN -144
#define Y0 48
typedef struct { float p[3], u[3], v[3], uv0[2], uu[2], uv[2]; int tex, flags, cull, dir; float n[3]; } Quad;
typedef struct { int op, em, n; Quad *q; } State;
typedef struct { float p[3], u[3], v[3], c[4]; int tex, flags; } Extra; // flags 1 glow 2 additive
static State *st; static int ns, nt; static unsigned char *tex; static float (*mip[5])[4];
static unsigned short grid[H][W][W]; static unsigned char lvl[H][W][W];
static Extra *ex; static int nex; static int *cellHead, *lnk, *lq; static int nl;
static inline int in(int x,int y,int z){return x>=MN&&x<MN+W&&z>=MN&&z<MN+W&&y>=Y0&&y<Y0+H;}
#define G(x,y,z) grid[(y)-Y0][(z)-MN][(x)-MN]
#define L(x,y,z) lvl[(y)-Y0][(z)-MN][(x)-MN]
static const int D[6][3]={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
static inline int opq(int x,int y,int z){return in(x,y,z)&&st[G(x,y,z)].op==1;}
static float curve[16][3];
static void lights(void){
  int cap=W*W*H*6,*q=malloc(cap*4),h=0,t=0;
  for(int y=Y0;y<Y0+H;y++)for(int z=MN;z<MN+W;z++)for(int x=MN;x<MN+W;x++){int e=st[G(x,y,z)].em; if(e){L(x,y,z)=e;q[t++]=((y-Y0)*W+(z-MN))*W+x-MN;}}
  while(h<t){int i=q[h++],x=i%W+MN,z=i/W%W+MN,y=i/W/W+Y0,l=L(x,y,z)-1; if(l<=0)continue;
    for(int d=0;d<6;d++){int a=x+D[d][0],b=y+D[d][1],c=z+D[d][2]; if(!in(a,b,c)||L(a,b,c)>=l||opq(a,b,c)||t>=cap)continue; L(a,b,c)=l;q[t++]=((b-Y0)*W+(c-MN))*W+a-MN;}}
  free(q);
  for(int l=0;l<16;l++){float f=l/15.f,b=f/(4-3*f);b=b*.94f+.06f;float r=b*1.5f,g=r*((r*.6f+.4f)*.6f+.4f),bl=r*(r*r*.6f+.4f);float c[3]={r,g,bl};
    for(int k=0;k<3;k++){float v=c[k]*.96f+.75f*.04f;if(v>1)v=1;float inv=1-(1-v)*(1-v)*(1-v)*(1-v);v=v*.5f+inv*.5f;v=v*.96f+.75f*.04f;curve[l][k]=v>1?1:v;}}
}
static float hash(int a,int b){unsigned h=a*374761393u+b*668265263u;h=(h^(h>>13))*1274126177u;return ((h^(h>>16))&0xffff)/65535.f;}
static void sky(const float*d,float*o){
  float az=atan2f(d[0],-d[2]),el=asinf(d[1]); o[0]=.012f+.02f*fmaxf(0,1-fabsf(el)*2);o[1]=.014f;o[2]=.045f+.05f*fmaxf(0,1-fabsf(el-.2f)*2);
  int a=(int)floorf(az*160),b=(int)floorf(el*160);float h=hash(a,b);if(h>.991f){float s=(h-.991f)*110;o[0]+=s*.8f;o[1]+=s*.85f;o[2]+=s;}
  float c[3]={.62f,.30f,-.72f},n=sqrtf(c[0]*c[0]+c[1]*c[1]+c[2]*c[2]);for(int i=0;i<3;i++)c[i]/=n;
  float rgt[3]={-c[2],0,c[0]},m=sqrtf(rgt[0]*rgt[0]+rgt[2]*rgt[2]);rgt[0]/=m;rgt[2]/=m;float up[3]={-rgt[2]*c[1],c[0]*rgt[2]*1-c[2]*rgt[0]*1,rgt[0]*c[1]};up[1]=fabsf(up[1]);
  float k=d[0]*c[0]+d[1]*c[1]+d[2]*c[2];if(k>0){float x=(d[0]*rgt[0]+d[2]*rgt[2])/k,y=(d[0]*up[0]+d[1]*up[1]+d[2]*up[2])/k,R=.33f,r=sqrtf(x*x+y*y);
    if(r<R){float zz=sqrtf(R*R-r*r)/R,lit=fmaxf(.08f,(-x*.7f+y*.4f)/R*.6f+zz*.6f),band=.5f+.5f*sinf(y*50+sinf(x*9));o[0]=(.85f+.12f*band)*lit;o[1]=(.55f+.2f*band)*lit;o[2]=(.55f-.05f*band)*lit;}
    float xr=x*.94f+y*.34f,yr=(-x*.34f+y*.94f)*4.2f,q=sqrtf(xr*xr+yr*yr);if(q>.42f&&q<.68f&&!(r<R&&yr>0)){float t=.5f+.3f*sinf(q*90);o[0]=o[0]*.4f+.7f*t;o[1]=o[1]*.4f+.55f*t;o[2]=o[2]*.4f+.7f*t;}}
}
static inline void cellLight(int x,int y,int z,float*lt,float*ao){ // light and occlusion of one neighbour cell
  if(opq(x,y,z)){*lt=-1;*ao=.2f;}else{*lt=in(x,y,z)?L(x,y,z):0;*ao=1;}
}
static void shadeAt(const float*p,const float*n,int dir,int*cell,float*rgb){
  // four vertex samples on the face plane, each averaging four cells, blended bilinearly
  int ax=dir/2,s=dir&1?-1:1,u=(ax+1)%3,v=(ax+2)%3;int c[3]={cell[0],cell[1],cell[2]};float fr=p[ax]-floorf(p[ax]+(s>0?-1e-4f:1e-4f));
  if((s>0&&fr>.98f)||(s<0&&fr<.02f))c[ax]+=s; // flush face samples the cell in front
  float fu=p[u]-c[u],fv=p[v]-c[v];float acc[3]={0,0,0};float base;float t;cellLight(c[0],c[1],c[2],&base,&t);if(base<0)base=0;
  for(int i=0;i<2;i++)for(int j=0;j<2;j++){float w=(i?fu:1-fu)*(j?fv:1-fv);if(w<=0)continue;float ls=0,as=0;
    for(int a=0;a<2;a++)for(int b=0;b<2;b++){int k[3]={c[0],c[1],c[2]};k[u]+=i-1+a;k[v]+=j-1+b;float l,o;cellLight(k[0],k[1],k[2],&l,&o);if(l<0)l=base;ls+=l;as+=o;}
    ls/=4;as/=4;int l0=(int)ls;if(l0>14)l0=14;float f=ls-l0;for(int q=0;q<3;q++)acc[q]+=w*as*(curve[l0][q]*(1-f)+curve[l0+1][q]*f);}
  float sh=dir==2?1:dir==3?.5f:ax==2?.8f:.6f;(void)n;for(int q=0;q<3;q++)rgb[q]=acc[q]*sh;
}
static void sample(int t,float u,float v,float dist,float*o){
  int m=dist<14?0:dist<28?1:dist<56?2:dist<110?3:4;int s=64>>m;int x=(int)(u*s),y=(int)(v*s);if(x<0)x=0;if(x>=s)x=s-1;if(y<0)y=0;if(y>=s)y=s-1;memcpy(o,mip[m][t*s*s+y*s+x],16);
}
typedef struct{float t;float c[4];int add;}Hit;
static int hitQuad(const float*o,const float*d,const float*p,const float*u,const float*v,float*t,float*a,float*b){
  float n[3]={u[1]*v[2]-u[2]*v[1],u[2]*v[0]-u[0]*v[2],u[0]*v[1]-u[1]*v[0]};float k=n[0]*d[0]+n[1]*d[1]+n[2]*d[2];if(fabsf(k)<1e-9f)return 0;
  float q[3]={p[0]-o[0],p[1]-o[1],p[2]-o[2]};*t=(q[0]*n[0]+q[1]*n[1]+q[2]*n[2])/k;if(*t<1e-4f)return 0;
  float h[3]={d[0]**t-q[0],d[1]**t-q[1],d[2]**t-q[2]};float uu=u[0]*u[0]+u[1]*u[1]+u[2]*u[2],vv=v[0]*v[0]+v[1]*v[1]+v[2]*v[2],uv=u[0]*v[0]+u[1]*v[1]+u[2]*v[2],hu=h[0]*u[0]+h[1]*u[1]+h[2]*u[2],hv=h[0]*v[0]+h[1]*v[1]+h[2]*v[2],det=uu*vv-uv*uv;
  *a=(hu*vv-hv*uv)/det;*b=(hv*uu-hu*uv)/det;return *a>=-1e-5f&&*a<=1.00001f&&*b>=-1e-5f&&*b<=1.00001f;
}
static void trace(const float*o,const float*d,int cut,float*out,float*glow){
  float T[3]={1,1,1},col[3]={0,0,0},g=0;int c[3];float tm[3],td[3];int s[3];float start=0;
  float lo[3]={MN,Y0,MN},hi[3]={MN+W,Y0+H,MN+W};if(cut)hi[1]=cut;float t0=0,t1=1e9;
  for(int i=0;i<3;i++){if(fabsf(d[i])<1e-9f){if(o[i]<lo[i]||o[i]>hi[i])t1=-1;continue;}float a=(lo[i]-o[i])/d[i],b=(hi[i]-o[i])/d[i];if(a>b){float x=a;a=b;b=x;}if(a>t0)t0=a;if(b<t1)t1=b;}
  if(t1>t0){start=t0+1e-4f;for(int i=0;i<3;i++){float p=o[i]+d[i]*start;c[i]=(int)floorf(p);s[i]=d[i]>0?1:-1;td[i]=fabsf(d[i])<1e-9f?1e9:fabsf(1/d[i]);tm[i]=fabsf(d[i])<1e-9f?1e9:((s[i]>0?c[i]+1:c[i])-o[i])/d[i];}
  float cur=start;
  while(cur<t1&&T[0]+T[1]+T[2]>.02f){
    if(!in(c[0],c[1],c[2]))break;int i=tm[0]<tm[1]?(tm[0]<tm[2]?0:2):(tm[1]<tm[2]?1:2);float te=tm[i];
    State*S=&st[G(c[0],c[1],c[2])];Hit hs[24];int nh=0;
    for(int k=0;k<S->n&&nh<24;k++){Quad*q=&S->q[k];float dn=q->n[0]*d[0]+q->n[1]*d[1]+q->n[2]*d[2];if(dn>=0)continue;
      if(q->cull>=0){int a=c[0]+D[q->cull][0],b=c[1]+D[q->cull][1],e=c[2]+D[q->cull][2];if((!cut||b<cut)&&(opq(a,b,e)||(S->op==2&&in(a,b,e)&&G(a,b,e)==G(c[0],c[1],c[2]))))continue;}
      float p[3]={q->p[0]+c[0],q->p[1]+c[1],q->p[2]+c[2]},t,a,b;if(!hitQuad(o,d,p,q->u,q->v,&t,&a,&b))continue;if(t<start-1e-3f)continue;
      float x[4];sample(q->tex,q->uv0[0]+a*q->uu[0]+b*q->uv[0],q->uv0[1]+a*q->uu[1]+b*q->uv[1],t,x);if(!(q->flags&4)){if(q->flags&8){if(x[3]<.5f)continue;}x[3]=1;}if(x[3]<.01f)continue;
      Hit h;h.t=t;h.add=0;float P[3]={o[0]+d[0]*t,o[1]+d[1]*t,o[2]+d[2]*t},l[3]={1,1,1};if(!(q->flags&1)){shadeAt(P,q->n,q->dir,c,l);}
      for(int z=0;z<3;z++)h.c[z]=x[z]*l[z];h.c[3]=x[3];if(q->flags&1)h.add=2;hs[nh++]=h;}
    if(cellHead)for(int e=cellHead[((c[1]-Y0)*W+c[2]-MN)*W+c[0]-MN];e>=0&&nh<24;e=lnk[e]){Extra*q=&ex[lq[e]];float t,a,b;if(!hitQuad(o,d,q->p,q->u,q->v,&t,&a,&b))continue;float P[3]={o[0]+d[0]*t,o[1]+d[1]*t,o[2]+d[2]*t};
      if((int)floorf(P[0])!=c[0]||(int)floorf(P[1])!=c[1]||(int)floorf(P[2])!=c[2])continue;Hit h;h.t=t;h.add=q->flags;float x[4]={1,1,1,1};if(q->tex>=0)sample(q->tex,a,b,t,x);
      float l[3]={1,1,1};if(!(q->flags&3)){float n[3]={q->u[1]*q->v[2]-q->u[2]*q->v[1],q->u[2]*q->v[0]-q->u[0]*q->v[2],q->u[0]*q->v[1]-q->u[1]*q->v[0]};float m=sqrtf(n[0]*n[0]+n[1]*n[1]+n[2]*n[2]);if(n[0]*d[0]+n[1]*d[1]+n[2]*d[2]>0)m=-m;float sh=.72f+.28f*n[1]/m;int L0=L(c[0],c[1],c[2]);for(int z=0;z<3;z++)l[z]=curve[L0][z]*sh;}
      for(int z=0;z<3;z++)h.c[z]=x[z]*q->c[z]*l[z];h.c[3]=q->c[3];h.add=(q->flags&2)?1:(q->flags&1)?2:0;hs[nh++]=h;}
    for(int a=1;a<nh;a++){Hit h=hs[a];int b=a-1;while(b>=0&&(hs[b].t>h.t+1e-5f)){hs[b+1]=hs[b];b--;}hs[b+1]=h;}
    for(int a=0;a<nh;a++){int last=a;while(last+1<nh&&fabsf(hs[last+1].t-hs[a].t)<2e-5f&&hs[a].add!=1&&hs[last+1].add!=1)last++;Hit*h=&hs[last];a=last; // coplanar overlays: last one drawn wins
      if(h->add==1){for(int z=0;z<3;z++)col[z]+=T[z]*h->c[z]*h->c[3];g+=T[0]*h->c[3]*.4f;continue;}
      for(int z=0;z<3;z++){col[z]+=T[z]*h->c[z]*h->c[3];}if(h->add==2)g+=T[0]*h->c[3];for(int z=0;z<3;z++)T[z]*=1-h->c[3];}
    cur=te;c[i]+=s[i];tm[i]+=td[i];if(cut&&c[1]>=cut)break;
  }}
  float k[3];if(cut){k[0]=k[1]=k[2]=.03f;}else sky(d,k);for(int z=0;z<3;z++)out[z]=col[z]+T[z]*k[z];*glow=g;
}
typedef struct{char name[64];int w,h;float e[3],t[3],fov;int cut;float*img;float*gl;int row;}Shot;static Shot S;static pthread_mutex_t mu=PTHREAD_MUTEX_INITIALIZER;
static void*work(void*_){(void)_;float f[3]={S.t[0]-S.e[0],S.t[1]-S.e[1],S.t[2]-S.e[2]};float n=sqrtf(f[0]*f[0]+f[1]*f[1]+f[2]*f[2]);for(int i=0;i<3;i++)f[i]/=n;
  float r[3]={-f[2],0,f[0]};n=sqrtf(r[0]*r[0]+r[2]*r[2]);if(n<1e-3f){r[0]=1;r[2]=0;n=1;}r[0]/=n;r[2]/=n;float u[3]={r[1]*f[2]-r[2]*f[1],r[2]*f[0]-r[0]*f[2],r[0]*f[1]-r[1]*f[0]};
  for(;;){pthread_mutex_lock(&mu);int y=S.row++;pthread_mutex_unlock(&mu);if(y>=S.h)break;
    for(int x=0;x<S.w;x++){float a[3]={0,0,0},g=0;for(int k=0;k<4;k++){float sx=(x+.25f+.5f*(k&1))/S.w*2-1,sy=1-(y+.25f+.5f*(k>>1))/S.h*2,asp=(float)S.w/S.h,o[3],d[3];
      if(S.fov<0){float h=-S.fov/2;for(int i=0;i<3;i++){o[i]=S.e[i]+r[i]*sx*h*asp+u[i]*sy*h;d[i]=f[i];}}
      else{float h=tanf(S.fov*M_PI/360);for(int i=0;i<3;i++){o[i]=S.e[i];d[i]=f[i]+r[i]*sx*h*asp+u[i]*sy*h;}float m=sqrtf(d[0]*d[0]+d[1]*d[1]+d[2]*d[2]);for(int i=0;i<3;i++)d[i]/=m;}
      float c[3],gg;trace(o,d,S.cut,c,&gg);for(int i=0;i<3;i++)a[i]+=c[i]/4;g+=gg/4;}
      memcpy(S.img+(y*S.w+x)*3,a,12);S.gl[y*S.w+x]=g>1?1:g;}}
  return 0;}
static void bloom(void){int w=S.w,h=S.h;float*a=calloc(w*h*3,4),*b=calloc(w*h*3,4);for(int i=0;i<w*h;i++)for(int k=0;k<3;k++)a[i*3+k]=S.img[i*3+k]*S.gl[i];
  int R=w/70;for(int pass=0;pass<2;pass++){for(int y=0;y<h;y++)for(int k=0;k<3;k++){float s=0;for(int x=-R;x<w;x++){if(x+R<w)s+=a[(y*w+x+R)*3+k];if(x-R-1>=0)s-=a[(y*w+x-R-1)*3+k];if(x>=0)b[(y*w+x)*3+k]=s/(2*R+1);}}
    for(int x=0;x<w;x++)for(int k=0;k<3;k++){float s=0;for(int y=-R;y<h;y++){if(y+R<h)s+=b[((y+R)*w+x)*3+k];if(y-R-1>=0)s-=b[((y-R-1)*w+x)*3+k];if(y>=0)a[(y*w+x)*3+k]=s/(2*R+1);}}}
  for(int i=0;i<w*h*3;i++)S.img[i]+=a[i]*.45f*(1-fminf(1,S.img[i])*.6f);free(a);free(b);}
int main(int ac,char**av){char p[512];sprintf(p,"%s/scene.bin",av[1]);FILE*f=fopen(p,"rb");if(!f)return 1;if(fread(&ns,4,1,f)+fread(&nt,4,1,f)!=2)return 1;st=calloc(ns,sizeof(State));
  for(int i=0;i<ns;i++){int h[3];if(fread(h,4,3,f)!=3)return 1;st[i].op=h[0];st[i].em=h[1];st[i].n=h[2];st[i].q=malloc(h[2]*sizeof(Quad)+1);if(fread(st[i].q,sizeof(Quad),h[2],f)!=(size_t)h[2])return 1;}
  tex=malloc(nt*16384);if(fread(tex,16384,nt,f)!=(size_t)nt)return 1;fclose(f);
  for(int m=0;m<5;m++){int s=64>>m;mip[m]=malloc(nt*s*s*16);for(int t=0;t<nt;t++)for(int y=0;y<s;y++)for(int x=0;x<s;x++){float*o=mip[m][t*s*s+y*s+x];if(!m){for(int k=0;k<4;k++)o[k]=tex[(t*4096+y*64+x)*4+k]/255.f;}
      else{float a[4]={0,0,0,0};for(int j=0;j<4;j++){float*q=mip[m-1][t*s*s*4+(y*2+(j>>1))*s*2+x*2+(j&1)];for(int k=0;k<3;k++)a[k]+=q[k]*(q[3]+1e-4f);a[3]+=q[3]+1e-4f;}for(int k=0;k<3;k++)o[k]=a[k]/a[3];o[3]=a[3]/4;}}}
  sprintf(p,"%s/deck.bin",av[1]);f=fopen(p,"rb");if(!f||fread(grid,2,W*W*H,f)!=W*W*H)return 1;fclose(f);lights();
  sprintf(p,"%s/extra.bin",av[1]);f=fopen(p,"rb");if(f){fseek(f,0,SEEK_END);nex=ftell(f)/sizeof(Extra);rewind(f);ex=malloc(nex*sizeof(Extra)+1);if(fread(ex,sizeof(Extra),nex,f)!=(size_t)nex)return 1;fclose(f);
    cellHead=malloc(W*W*H*4);memset(cellHead,-1,W*W*H*4);int cap=nex*64+16;lnk=malloc(cap*4);lq=malloc(cap*4);
    for(int i=0;i<nex;i++){float a[3],b[3];for(int k=0;k<3;k++){float q=ex[i].p[k],u=ex[i].u[k],v=ex[i].v[k];a[k]=q+fminf(0,u)+fminf(0,v);b[k]=q+fmaxf(0,u)+fmaxf(0,v);}
      for(int y=floorf(a[1]);y<=floorf(b[1]);y++)for(int z=floorf(a[2]);z<=floorf(b[2]);z++)for(int x=floorf(a[0]);x<=floorf(b[0]);x++)if(in(x,y,z)&&nl<cap){int c=((y-Y0)*W+z-MN)*W+x-MN;lnk[nl]=cellHead[c];lq[nl]=i;cellHead[c]=nl++;}}}
  while(scanf("%63s %d %d %f %f %f %f %f %f %f %d",S.name,&S.w,&S.h,S.e,S.e+1,S.e+2,S.t,S.t+1,S.t+2,&S.fov,&S.cut)==11){S.img=malloc(S.w*S.h*12);S.gl=malloc(S.w*S.h*4);S.row=0;
    pthread_t th[4];for(int i=0;i<4;i++)pthread_create(th+i,0,work,0);for(int i=0;i<4;i++)pthread_join(th[i],0);if(S.fov>0)bloom();
    sprintf(p,"%s/%s.ppm",av[1],S.name);f=fopen(p,"wb");fprintf(f,"P6 %d %d 255\n",S.w,S.h);for(int i=0;i<S.w*S.h*3;i++){float v=S.img[i];fputc(v>=1?255:v<=0?0:(int)(v*255+.5f),f);}fclose(f);free(S.img);free(S.gl);}
  return 0;}
