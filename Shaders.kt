package com.motionlock

const val VERTEX = """#version 300 es
void main(){ vec2 p=vec2((gl_VertexID<<1)&2, gl_VertexID&2); gl_Position=vec4(p*2.-1.,0,1); }"""

const val FRAGMENT = """#version 300 es
precision highp float;
uniform vec2 uRes; uniform float uTime,uNow,uHue,uBright,uPar;
uniform int uScene,uParticles,uSeg[8]; uniform vec3 uTouch[4];
out vec4 o;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
 return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);}
float fbm(vec2 p){float v=0.,a=.5;for(int i=0;i<4;i++){v+=a*noise(p);p*=2.03;a*=.5;}return v;}
float stars(vec2 p,float n){vec2 g=p*n,i=floor(g);float h=hash(i);
 return step(.93,h)*smoothstep(.12,0.,length(fract(g)-.5))*(.6+.4*sin(uTime*2.+h*60.));}
vec3 planet(vec3 c,vec2 p,vec2 at,float r,vec3 tint){
 vec2 q=(p-at)/r;float d=dot(q,q);if(d>1.)return c+tint*.12/(1.+20.*(d-1.));
 vec3 n=vec3(q,sqrt(1.-d));float lon=atan(n.x,n.z)+uTime*.2;
 float tex=fbm(vec2(lon*2.,n.y*5.));
 return tint*(.4+tex)*max(dot(n,normalize(vec3(-.6,.5,.6))),.04);}
float seg(vec2 p,vec2 a,vec2 b){vec2 d=b-a;return length(p-a-d*clamp(dot(p-a,d)/dot(d,d),0.,1.));}
float digit(vec2 p,int m){float d=9.;
 vec2 v[6]=vec2[](vec2(-1,2),vec2(1,2),vec2(1,0),vec2(1,-2),vec2(-1,-2),vec2(-1,0));
 for(int i=0;i<6;i++)if((m&(1<<i))!=0)d=min(d,seg(p,v[i],v[(i+1)%6]));
 if((m&64)!=0)d=min(d,seg(p,v[5],v[2]));return d;}
float row(vec2 p,int s){float d=9.;for(int i=0;i<4;i++){
 float x=(float(i)-1.5)*3.+(i<2?-.6:.6);d=min(d,digit(p-vec2(x,0),uSeg[s+i]));}return d;}
void main(){
 vec2 uv=gl_FragCoord.xy/uRes, p=(gl_FragCoord.xy-.5*uRes)/uRes.x;
 float t=uTime; vec3 c=vec3(0), purple=vec3(.55,.2,1), blue=vec3(.05,.55,1);
 if(uScene==0){
  vec2 q=p+vec2(uPar*.1,0);float n=fbm(q*3.+fbm(q*2.+t*.03));
  c=mix(purple,blue,fbm(q*2.-t*.02))*pow(n,3.)*1.3;
  if(uParticles==1)for(float k=1.;k<4.;k++)c+=stars(p+vec2(uPar*k*.1+t*.004*k,0),18.*k)/k*1.5;
  c=planet(c,p,vec2(.18+uPar*.3,.3),.19,purple);
  c=planet(c,p,vec2(cos(t*.25)*.32+uPar*.5,sin(t*.25)*.12-.28),.08,blue);
 } else if(uScene==1){
  for(float i=0.;i<5.;i++){
   float y=.12*sin(p.x*(4.+i)+t*(.6+i*.2)+i)+(i-2.)*.17+.2+.025*noise(vec2(p.x*30.,t*8.+i));
   c+=mix(purple,blue,i/4.)*.004/(abs(p.y-y)+.002);}
  if(p.y<-.3){float z=.2/(-.3-p.y+.02);
   vec2 g=abs(fract(vec2((p.x+uPar*.1)*z*5.,z*3.+t))-.5);
   c+=purple*smoothstep(.43,.5,max(g.x,g.y))/(1.+z*.4);}
  if(uParticles==1)c+=blue*stars(p+vec2(0,-t*.05),25.);
 } else if(uScene==2){
  vec2 q=p*2.;for(float i=1.;i<5.;i++)q+=.35/i*sin(q.yx*i*1.7+t*.5+i);
  c=mix(purple,blue,.5+.5*sin(q.x*2.))*(.35+.35*sin(q.y*3.))+vec3(1,.2,.6)*pow(.5+.5*sin(q.x+q.y),4.)*.4;
  if(uParticles==1)for(float i=0.;i<3.;i++){
   vec2 at=vec2(sin(t*.3+i*2.1)*.25+uPar*.1,cos(t*.23+i*1.7)*.55),r=(p-at)/.17;float d=length(r);
   if(d<1.){vec2 b=q-r*d*d;c=mix(purple,blue,.5+.5*sin(b.x*2.+b.y))*.65+pow(d,4.)*.45
     +pow(max(1.-length(r-vec2(-.35,.45)),0.),5.);}}
 } else if(uScene==3){
  float wave=0.;
  for(int i=0;i<4;i++){float age=uNow-uTouch[i].z;if(age<0.||age>4.)continue;
   float d=length((uv-uTouch[i].xy)*vec2(1,uRes.y/uRes.x));
   wave+=sin(d*70.-age*14.)*exp(-abs(d-age*.3)*14.)*(1.-age/4.);}
  if(uParticles==1){vec2 r=p-vec2(.2*sin(floor(t/3.)*7.),.5*cos(floor(t/3.)*3.));float a=mod(t,3.),d=length(r);
   wave+=sin(d*70.-a*14.)*exp(-abs(d-a*.25)*18.)*(1.-a/3.)*.6;}
  vec2 q=p*4.+wave*.25;
  float a=noise(q*1.5+vec2(t*.3,t*.2)),b=noise(q*2.-vec2(t*.25,-t*.15));
  c=mix(vec3(0,.02,.08),blue*.5,uv.y+wave*.15)+vec3(.5,.8,1)*pow(1.-abs(a-b),12.)*.35+max(wave,0.)*.3;
 } else {
  vec2 q=p;q.x+=q.y*uPar*.15;
  if(uParticles==1)c+=purple*stars(p+vec2(0,t*.02),20.)*.7;
  for(float k=8.;k>=0.;k--){
   vec2 off=vec2(-.0015,.0015)*k*(1.+.3*sin(t));
   float d=min(row((q-off-vec2(0,.12))*15.5,0)-.28,(row((q-off+vec2(0,.12))*32.,4)-.25)*15.5/32.);
   float m=smoothstep(.08,0.,d);
   vec3 face=k==0.?mix(blue,vec3(1),smoothstep(0.,.25,q.y)):purple*(.55-k*.04);
   c=mix(c,face,m);if(k==0.)c+=blue*.08*exp(-max(d,0.)*3.);}
 }
 float a=uHue*6.2831;vec3 ax=vec3(.57735);
 c=c*cos(a)+cross(ax,c)*sin(a)+ax*dot(ax,c)*(1.-cos(a));
 o=vec4(clamp(c*uBright,0.,1.),1);
}"""
