/* Orthographic z-buffer over one model's quads: how many pixels show the back of a face (culled in the game, so the player looks through it).
   stdin: per model "name nq", then nq lines of 12 floats (4 corners, clockwise seen from outside as Minecraft bakes them) and the outward normal. */
#include <stdio.h>
#include <stdlib.h>
#include <math.h>
#define V 74
int main(int c,char**a){int S=c>1?atoi(a[1]):220;char name[256];int n;float*zb=malloc(S*S*4);signed char*sg=malloc(S*S);
 while(scanf("%255s %d",name,&n)==2){float*q=malloc(sizeof(float)*15*n);float lo=1e9,hi=-1e9,ctr[3];float mn[3]={1e9,1e9,1e9},mx[3]={-1e9,-1e9,-1e9};
  for(int i=0;i<15*n;i++)if(scanf("%f",q+i)!=1)return 1;
  for(int i=0;i<n;i++)for(int k=0;k<4;k++)for(int d=0;d<3;d++){float v=q[i*15+k*3+d];if(v<mn[d])mn[d]=v;if(v>mx[d])mx[d]=v;}
  float R=0;for(int d=0;d<3;d++){ctr[d]=(mn[d]+mx[d])/2;R+=(mx[d]-mn[d])*(mx[d]-mn[d]);}R=sqrtf(R)/2*1.02;
  long tot=0,bad=0,worst=0;int wv=-1;
  for(int v=0;v<V;v++){float z=1-2*(v+.5f)/V,r=sqrtf(1-z*z),p=v*2.399963f;float D[3]={r*cosf(p),z,r*sinf(p)};/* toward the viewer */
   float U[3]={-sinf(p),0,cosf(p)},W[3]={U[1]*D[2]-U[2]*D[1],U[2]*D[0]-U[0]*D[2],U[0]*D[1]-U[1]*D[0]};
   for(int i=0;i<S*S;i++){zb[i]=-1e9;sg[i]=0;}
   for(int i=0;i<n;i++){float*f=q+i*15;float x[4],y[4],h[4];float nd=f[12]*D[0]+f[13]*D[1]+f[14]*D[2];if(fabsf(nd)<.02f)continue;
    for(int k=0;k<4;k++){float e[3];for(int d=0;d<3;d++)e[d]=f[k*3+d]-ctr[d];x[k]=(e[0]*U[0]+e[1]*U[1]+e[2]*U[2])/R*S/2+S/2;y[k]=(e[0]*W[0]+e[1]*W[1]+e[2]*W[2])/R*S/2+S/2;h[k]=e[0]*D[0]+e[1]*D[1]+e[2]*D[2];}
    float ax=x[1]-x[0],ay=y[1]-y[0],bx=x[3]-x[0],by=y[3]-y[0],det=ax*by-ay*bx;if(fabsf(det)<1e-6f)continue;
    float x0=1e9,x1=-1e9,y0=1e9,y1=-1e9;for(int k=0;k<4;k++){x0=fminf(x0,x[k]);x1=fmaxf(x1,x[k]);y0=fminf(y0,y[k]);y1=fmaxf(y1,y[k]);}
    for(int Y=fmaxf(0,floorf(y0));Y<=y1&&Y<S;Y++)for(int X=fmaxf(0,floorf(x0));X<=x1&&X<S;X++){float px=X+.5f-x[0],py=Y+.5f-y[0],s=(px*by-py*bx)/det,t=(ax*py-ay*px)/det;if(s<-1e-3f||t<-1e-3f||s>1.001f||t>1.001f)continue;
     float d=h[0]+s*(h[1]-h[0])+t*(h[3]-h[0])+(nd>0?.004f:0);int o=Y*S+X;if(d>zb[o]){zb[o]=d;sg[o]=nd>0?1:-1;}}}
   long b=0;for(int i=0;i<S*S;i++){if(sg[i])tot++;if(sg[i]<0){/* a lone pixel is a rounding seam */int m=0,X=i%S,Y=i/S;if(X>0&&sg[i-1]<0)m++;if(X<S-1&&sg[i+1]<0)m++;if(Y>0&&sg[i-S]<0)m++;if(Y<S-1&&sg[i+S]<0)m++;if(m>=2)b++;}}
   bad+=b;if(b>worst){worst=b;wv=v;}}
  printf("%s %.3f %ld %d\n",name,100.0*bad/(tot?tot:1),worst,wv);free(q);}
 return 0;}
