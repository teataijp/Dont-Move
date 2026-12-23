// Finds surfaces that would flicker: two visible faces on (almost) the same plane that overlap and look different.
// Also finds signs and clocks that run into blocks. usage: flicker dir  -> lines "area kind | a | b"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <math.h>
#define W 288
#define H 64
#define MN -144
#define Y0 48
#define EPS .0055f
typedef struct { float p[3], u[3], v[3], uv0[2], uu[2], uv[2]; int tex, flags, cull, dir; float n[3]; } Quad;
typedef struct { int op, em, n; Quad *q; } State;
typedef struct { float p[3], u[3], v[3], c[4]; int tex, flags; } Extra;
typedef struct { float p[3], u[3], v[3], n[3], uv0[2], uu[2], uv[2], c[3]; int tex, cut, two, src; } F; // src >=0 extra line, else -1-cell
static State *st; static int ns, nt; static unsigned char *tex; static unsigned short grid[H][W][W]; static char **pal, **who;
static int in(int x,int y,int z){return x>=MN&&x<MN+W&&z>=MN&&z<MN+W&&y>=Y0&&y<Y0+H;}
#define G(x,y,z) grid[(y)-Y0][(z)-MN][(x)-MN]
static const int D[6][3]={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
static int opq(int x,int y,int z){return in(x,y,z)&&st[G(x,y,z)].op==1;}
static int color(const F*f,float a,float b,float*o){
  if(f->tex<0){for(int k=0;k<3;k++)o[k]=f->c[k];return 1;}
  int x=(int)((f->uv0[0]+a*f->uu[0]+b*f->uv[0])*64),y=(int)((f->uv0[1]+a*f->uu[1]+b*f->uv[1])*64);x=x<0?0:x>63?63:x;y=y<0?0:y>63?63:y;unsigned char*t=tex+(f->tex*4096+y*64+x)*4;
  if(f->cut&&t[3]<128)return 0;if(t[3]<8)return 0;for(int k=0;k<3;k++)o[k]=t[k]/255.f*f->c[k];return 1;}
static int at(const F*f,const float*P,float*a,float*b){float h[3]={P[0]-f->p[0],P[1]-f->p[1],P[2]-f->p[2]};float uu=0,vv=0,uv=0,hu=0,hv=0;for(int k=0;k<3;k++){uu+=f->u[k]*f->u[k];vv+=f->v[k]*f->v[k];uv+=f->u[k]*f->v[k];hu+=h[k]*f->u[k];hv+=h[k]*f->v[k];}
  float d=uu*vv-uv*uv;if(d<1e-12f)return 0;*a=(hu*vv-hv*uv)/d;*b=(hv*uu-hu*uv)/d;return *a>.001f&&*a<.999f&&*b>.001f&&*b<.999f;}
static char*label(const F*f,char*o){if(f->src>=0)return who[f->src];int c=-1-f->src,x=c%W+MN,z=c/W%W+MN,y=c/W/W+Y0;sprintf(o,"%s@%d,%d,%d",pal[G(x,y,z)],x,y,z);return o;}
static void pair(const F*a,const F*b){
  float d=a->n[0]*b->n[0]+a->n[1]*b->n[1]+a->n[2]*b->n[2];if(d<.9995f)return; // faces looking at each other touch, nobody sees them
  float s=0;for(int k=0;k<3;k++)s+=(b->p[k]-a->p[k])*a->n[k];if(fabsf(s)>EPS)return;
  // a glow layer with exactly the corners of the face below it, in the same block, always gets the same depth: steady
  if(a->src==b->src&&a->src<0){int same=1;for(int c=0;c<4&&same;c++){int f=0;for(int e=0;e<4;e++){int m=1;for(int k=0;k<3;k++)if(fabsf(a->p[k]+(c&1)*a->u[k]+(c>>1)*a->v[k]-b->p[k]-(e&1)*b->u[k]-(e>>1)*b->v[k])>1e-6f)m=0;f|=m;}same=f;}if(same)return;}
  float lu=0,lv=0;for(int k=0;k<3;k++){lu+=a->u[k]*a->u[k];lv+=a->v[k]*a->v[k];}lu=sqrtf(lu);lv=sqrtf(lv);int nu=(int)(lu*24)+2,nv=(int)(lv*24)+2;if(nu>200)nu=200;if(nv>200)nv=200;int hit=0;
  for(int i=0;i<nu;i++)for(int j=0;j<nv;j++){float x=(i+.5f)/nu,y=(j+.5f)/nv,P[3],q,r,ca[3],cb[3];for(int k=0;k<3;k++)P[k]=a->p[k]+a->u[k]*x+a->v[k]*y;if(!at(b,P,&q,&r))continue;if(!color(a,x,y,ca)||!color(b,q,r,cb))continue;
    if(fabsf(ca[0]-cb[0])+fabsf(ca[1]-cb[1])+fabsf(ca[2]-cb[2])>.06f)hit++;}
  float area=lu*lv*hit/(nu*nv);if(area<.0012f)return;char x[256],y[256];printf("%.4f overlap | %s | %s\n",area,label(a,x),label(b,y));
}
static void norm(F*f){f->n[0]=f->u[1]*f->v[2]-f->u[2]*f->v[1];f->n[1]=f->u[2]*f->v[0]-f->u[0]*f->v[2];f->n[2]=f->u[0]*f->v[1]-f->u[1]*f->v[0];float m=sqrtf(f->n[0]*f->n[0]+f->n[1]*f->n[1]+f->n[2]*f->n[2]);if(m<1e-9f)m=1;for(int k=0;k<3;k++)f->n[k]/=m;}
static char**lines(const char*p,int*n){FILE*f=fopen(p,"r");char b[4096],**o=0;*n=0;while(f&&fgets(b,sizeof b,f)){b[strcspn(b,"\n")]=0;o=realloc(o,(*n+1)*sizeof*o);o[(*n)++]=strdup(b);}if(f)fclose(f);return o;}
int main(int ac,char**av){(void)ac;char p[512];sprintf(p,"%s/scene.bin",av[1]);FILE*f=fopen(p,"rb");if(!f||fread(&ns,4,1,f)+fread(&nt,4,1,f)!=2)return 1;st=calloc(ns,sizeof(State));
  for(int i=0;i<ns;i++){int h[3];if(fread(h,4,3,f)!=3)return 1;st[i].op=h[0];st[i].em=h[1];st[i].n=h[2];st[i].q=malloc(h[2]*sizeof(Quad)+1);if(fread(st[i].q,sizeof(Quad),h[2],f)!=(size_t)h[2])return 1;}
  tex=malloc(nt*16384);if(fread(tex,16384,nt,f)!=(size_t)nt)return 1;fclose(f);sprintf(p,"%s/deck.bin",av[1]);f=fopen(p,"rb");if(!f||fread(grid,2,W*W*H,f)!=W*W*H)return 1;fclose(f);
  int np,nw;sprintf(p,"%s/palette.txt",av[1]);pal=lines(p,&np);sprintf(p,"%s/extra.txt",av[1]);who=lines(p,&nw);for(int i=0;i<nw;i++){char*s=strrchr(who[i],' ');who[i]=s?s+1:who[i];}
  sprintf(p,"%s/extra.bin",av[1]);f=fopen(p,"rb");fseek(f,0,SEEK_END);int nex=ftell(f)/sizeof(Extra);rewind(f);Extra*ex=malloc(nex*sizeof(Extra)+1);if(fread(ex,sizeof(Extra),nex,f)!=(size_t)nex)return 1;fclose(f);
  F*xf=calloc(nex+1,sizeof(F));int*head=malloc(W*W*H*4),nl=0,cap=nex*64+16,*lnk=malloc(cap*4),*lq=malloc(cap*4);memset(head,-1,W*W*H*4);
  for(int i=0;i<nex;i++){F*q=xf+i;memcpy(q->p,ex[i].p,36);norm(q);for(int k=0;k<3;k++)q->n[k]=-q->n[k]; /* the pen winds inwards */q->uu[0]=q->uv[1]=1;memcpy(q->c,ex[i].c,12);q->tex=ex[i].tex;q->cut=1;q->two=1;q->src=i;if(ex[i].flags&2)continue; // additive light never fights
    float a[3],b[3];for(int k=0;k<3;k++){a[k]=q->p[k]+fminf(0,q->u[k])+fminf(0,q->v[k])-.006f;b[k]=q->p[k]+fmaxf(0,q->u[k])+fmaxf(0,q->v[k])+.006f;}
    int solidsign=!strncmp(who[i],"room_sign",9)||!strncmp(who[i],"wall_clock",10);
    for(int y=floorf(a[1]);y<=floorf(b[1]);y++)for(int z=floorf(a[2]);z<=floorf(b[2]);z++)for(int x=floorf(a[0]);x<=floorf(b[0]);x++)if(in(x,y,z)&&nl<cap){int c=((y-Y0)*W+z-MN)*W+x-MN;lnk[nl]=head[c];lq[nl]=i;head[c]=nl++;}
    if(solidsign&&ex[i].tex>=0&&0){} }
  // signs against blocks: sample the plates and test whether they sit inside a block's own space
  for(int i=0;i<nex;i++){if(strncmp(who[i],"room_sign",9)&&strncmp(who[i],"wall_clock",10))continue;F*q=xf+i;float lu=0,lv=0;for(int k=0;k<3;k++){lu+=q->u[k]*q->u[k];lv+=q->v[k]*q->v[k];}lu=sqrtf(lu);lv=sqrtf(lv);if(lu*lv<.2f)continue;int nu=lu*8+1,nv=lv*8+1;int seen=-1;
    for(int a=0;a<=nu;a++)for(int b=0;b<=nv;b++){float P[3];for(int k=0;k<3;k++)P[k]=q->p[k]+q->u[k]*(.004f+.992f*a/nu)+q->v[k]*(.004f+.992f*b/nv);int x=floorf(P[0]),y=floorf(P[1]),z=floorf(P[2]);if(!in(x,y,z))continue;int g=G(x,y,z);if(!st[g].n&&st[g].op!=1)continue;
      float lo[3]={9,9,9},hi[3]={-9,-9,-9};for(int m=0;m<st[g].n;m++)for(int c=0;c<4;c++)for(int k=0;k<3;k++){float t=st[g].q[m].p[k]+(c&1?st[g].q[m].u[k]:0)+(c&2?st[g].q[m].v[k]:0);lo[k]=fminf(lo[k],t);hi[k]=fmaxf(hi[k],t);}
      float r[3]={P[0]-x,P[1]-y,P[2]-z};int inside=1;for(int k=0;k<3;k++)if(r[k]<lo[k]+.003f||r[k]>hi[k]-.003f)inside=0;int key=((y-Y0)*W+z-MN)*W+x-MN;if(inside&&key!=seen){seen=key;printf("1.0000 through | %s | %s@%d,%d,%d\n",who[i],pal[g],x,y,z);}}}
  static F loc[20000];
  for(int y=Y0;y<Y0+H;y++)for(int z=MN;z<MN+W;z++)for(int x=MN;x<MN+W;x++){int c=((y-Y0)*W+z-MN)*W+x-MN;int own=0,n=0;
    for(int o=0;o<7;o++){int X=x,Y=y,Z=z;if(o){X+=D[o-1][0];Y+=D[o-1][1];Z+=D[o-1][2];}if(!in(X,Y,Z))continue;State*S=&st[G(X,Y,Z)];if(!S->n)continue;
      for(int k=0;k<S->n&&n<15000;k++){Quad*q=&S->q[k];if(q->cull>=0){int a=X+D[q->cull][0],b=Y+D[q->cull][1],e=Z+D[q->cull][2];if(opq(a,b,e)||(S->op==2&&in(a,b,e)&&G(a,b,e)==G(X,Y,Z)))continue;}
        F*l=loc+n++;l->p[0]=q->p[0]+X;l->p[1]=q->p[1]+Y;l->p[2]=q->p[2]+Z;memcpy(l->u,q->u,24);memcpy(l->n,q->n,12);memcpy(l->uv0,q->uv0,24);l->c[0]=l->c[1]=l->c[2]=1;l->tex=q->tex;l->cut=q->flags&12;l->two=0;l->src=-1-(((Y-Y0)*W+Z-MN)*W+X-MN);}
      if(!o)own=n;}
    // a hidden face (flush against a solid cube) cannot be seen
    for(int i=0;i<own;i++)for(int j=i+1;j<n;j++){if(j>=own&&loc[i].src<loc[j].src)continue;pair(loc+i,loc+j);}
    for(int e=head[c];e>=0;e=lnk[e]){F*q=xf+lq[e];
      for(int i=0;i<own;i++){pair(loc+i,q);}
      for(int g=lnk[e];g>=0;g=lnk[g]){F*r=xf+lq[g];if(r==q)continue;float m[3];int first=1;for(int k=0;k<3;k++){float a=fmaxf(q->p[k]+fminf(0,q->u[k])+fminf(0,q->v[k]),r->p[k]+fminf(0,r->u[k])+fminf(0,r->v[k]));m[k]=a;}
        if((int)floorf(m[0])!=x||(int)floorf(m[1])!=y||(int)floorf(m[2])!=z){(void)first;continue;}pair(q,r);}}}
  return 0;}
