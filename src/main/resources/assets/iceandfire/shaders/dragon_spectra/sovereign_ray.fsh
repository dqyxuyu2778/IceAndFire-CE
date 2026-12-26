#version 150
uniform float intensity,impactScale,focusAltitude;

uniform float time,hit,power,charge,lens;
uniform mat4 mVP,invVP,sunVP;
uniform vec2 sizePx;
uniform vec3 eye,forward,camRight,camUp,ball,mouth;
uniform sampler3D noise3;
uniform int rad;
const float PI=3.141592654;
const float TAU=6.2831853;
float ss(float x){return clamp(x,0.,1.);}
float ease(float a,float b,float x){float k=ss((x-a)/(b-a));return k*k*(3.-2.*k);}
float sq(float x){return x*x;}
float hash21(vec2 v){vec3 p=fract(v.xyx*vec3(.1031,.1030,.0973));p+=dot(p,p.yzx+33.33);return fract((p.x+p.y)*p.z);}
mat2 rot(float a){float c=cos(a),s=sin(a);return mat2(c,s,-s,c);}
float rnd(vec3 v){return textureLod(noise3,(v+.5)/96.,0.).r;}
vec4 cloudTex(vec3 v){return textureLod(noise3,(v+.5)/96.,0.);}
float fractal(vec3 v){
 float a=rnd(v)*.54+.27*rnd(v.yzx*2.07+vec3(6,.7,63))+.135*rnd(v.zxy*4.15+19.)+.065*rnd(v*8.71-10.);
 return a;
}
vec3 lineOfSight(vec2 st){
 vec4 v=invVP*vec4(st*2.-1.,.90,1.);
 return normalize(v.xyz/v.w-eye);
}
vec3 atDepth(vec2 st,float depth){
 vec4 v=invVP*vec4(st*2.-1.,depth*2.-1.,1.);return v.xyz/v.w;
}
uniform vec3 heart,throat,target,face;
uniform float pulse3,roar;
uniform int bare;
vec3 hue(){return vec3(1.,.012,.023);}
float g(float x){return exp(-x*x);}
float gate(float a,float b,float c,float d,float t){return ease(a,b,t)*ease(d,c,t);}
vec3 coals(float w){return vec3(1.,.022,.007)*w+vec3(.97,.163,.055)*max(.0,w-.65)+vec3(.68,.83,.67)*max(.0,(w-1.47)*.72);}
float wakeTime(){return hit-3.75;}
float midnight(){return (rad==1?gate(.41,2.88,12.46,15.49,time):gate(.45,1.62,6.94,8.76,time))*float(bare==0);}
vec3 fogged(vec3 col,float d){
 float z=(1.-exp(-.0075*max(d-28.,0.)))*.77;
 vec3 fog=mix(vec3(.083,.066,.119),vec3(.064,.007,.015),midnight());
 return mix(col,fog,z);
}

vec3 highSky(vec3 d){
 float night=midnight();
 vec3 hi=mix(vec3(.026,.049,.116),vec3(.003,.002,.01),night);
 vec3 hz=mix(vec3(.40,.236,.205),mix(vec3(.069,.0059,.013),vec3(.064,.0048,.019),ease(12.,64.,target.y)),night);
 vec3 floorCol=mix(vec3(.051,.048,.091),vec3(.019,.004,.013),night);
 vec3 p=d*vec3(3.93,7.62,3.93)+vec3(1.7+time*.052,3.+time*.007,2.8);
 float v=fractal(p);
 float w=fractal(p*1.97+vec3(1.2,.77,1.5)*v+vec3(.028*time,4.9,.03*time));
 float shelf=ease(-.36,.04,d.y);
 float lum=exp(-4.23*max(.0,d.y));
 vec3 col=mix(floorCol,mix(hi,hz,lum),shelf);
 float m=ss(.41+v*.87-w*.36);
 float flame=g(8.1*(w+.24*v-.65));
 col=col*(.41+m*.94)*(.48+1.22*ease(.21,.71,w));
 col+=mix(vec3(.105,.082,.094),vec3(.047,.002,.006),night)*flame*(.31+v)*(.28+.36*lum);
 float ds=length(d-normalize(vec3(-.73,.188,-.7)));
 col+=vec3(.37,.177,.081)*(exp(-2.98*ds)*w+exp(-18.*ds)*.62)*(1.-night);
 float u=wakeTime();
 col+=vec3(.39,.008,.006)*float(rad==1)*gate(.01,.23,.63,4.22,u)*(.16+flame*.87)*w;
 return col;
}

in vec2 st;
uniform sampler2D world,depths;
out vec4 color;
float T;

const float pi=3.14159265;
float sat(float k){return clamp(k,0.,1.);}
float ns(vec2 p){
 vec3 p3=fract(p.xyx*vec3(.1031,.103,.0973));p3+=dot(p3,p3.yzx+33.33);return fract((p3.x+p3.y)*p3.z);
}
float rand(float k){return ns(vec2(k,k+.818));}
float smoothN(vec2 p){
 vec2 a=floor(p),b=fract(p);b=b*b*(3.-2.*b);
 return mix(mix(ns(a),ns(a+vec2(1,0)),b.x),mix(ns(a+vec2(0,1)),ns(a+1.),b.x),b.y);
}
float cloud(vec2 p){
 float a=.0,w=.52;
 for(int i=0;i<4;i++){ a+=w*smoothN(p);p=mat2(1.76,1.21,-1.21,1.76)*p+vec2(9.21,81.56);w*=.5; }return a;
}
mat2 turn(float k){float c=cos(k),s=sin(k);return mat2(c,s,-s,c);}
float spike(float x){return exp2(-abs(x));}
float amp(float a){return pow(sat(a),2.0);}
vec3 rust(float u){return vec3(1.16*u,.012*u+.091*u*u,.018*u+.069*u*u*u);}
vec2 project(vec3 P){vec4 o=mVP*vec4(P,1.);return o.xy/o.w*.5+.5;}
#define asp vec2(sizePx.x/sizePx.y,1.)
vec2 bound(vec3 ro,vec3 D,float radius){
 float h=dot(ro,D);float u=h*h-dot(ro,ro)+radius*radius;
 if(u<0.)return vec2(1.,-1.);
 float v=sqrt(u);return vec2(-h-v,-h+v);
}
float coreRadius(){return power*(hit<0.?2.29:2.29+1.26*ease(0.,1.2,hit));}
float satnoise(vec3 q){
 return fractal(q*1.62+vec3(1.3,-.7,.36))*.82+.134*cloudTex(q*7.2).a+.08*cloudTex(q*17.01).a;
}
vec3 ink(vec3 c,float fog){return mix(c,vec3(.0019,.0011,.0031),ss(fog));}
float jitter;

vec3 breathing(vec3 C,vec3 D,float end){
 if(distance(target,mouth)<.12)return C;
 float reach=ease(1.75,2.04,time);
 float on=ease(1.74,1.86,time);
 vec3 axis=normalize(target-mouth);
 // White core originates inside the jaw. The crown and both tusks still occlude it.
 vec3 A=mouth-axis*.42,B=mix(A,target,reach);
 vec3 V=B-A;
 float L=length(V);
 vec3 X=normalize(V+vec3(.0001));
 vec3 Z=normalize(cross(X,abs(X.y)>.999?vec3(1.,0.,0.):vec3(0.,1.,0.)));
 vec3 Y=cross(Z,X);
 // At altitude bound the actual mouth-to-impact vector.
 vec3 S=mix(A,target,.58);
 float radius=length(S-A)+10.8;
 vec2 slice=bound(eye-S,D,radius);
 float start=max(.05,slice.x),finish=min(slice.y,end);
 if(finish<start)return C;
 float dt=(finish-start)/70.;
 vec3 E=vec3(0.);
 float tr=1.;
 float strike=ease(1.97,2.14,time);
 
 float salvo=.44+.56*g(1.46*sin(6.61*time))+.24*g((time-4.386)*8.);
 for(int i=0;i<70;i++){
  float dist=start+(float(i)+.109+.782*jitter)*dt;
  vec3 P=eye+D*dist;
  
  vec3 local=P-A;
  float x=dot(local,X);
  float along=ss(x/max(L,.0002));
  vec2 yz=vec2(dot(local,Y),dot(local,Z));
  float d=length(vec3(x-along*L,yz));
  float ratio=(1.12+along*2.1+.89*along*along)*mix(.37,1.,ease(.0,6.6,L));
  ratio*=.89+.18*sin(.92*x-15.*time)+.073*sin(2.44*x-21.*time);
  float hot=on*ease(-.24,.35,x)*ease(L+2.87,L-.92,x)*ease(2.41,.81,d/ratio);
  vec2 scatter=P.xz-B.xz;
  float crater=length(scatter);
  float base=length(vec3(scatter,P.y*.81));
  float zone=strike*ease(10.76,1.74,base)*ease(.0,2.53,dist);
  float past=strike*ease(3.2,.3,crater)*ease(.13,1.44,abs(P.y))*ease(9.,1.,abs(P.y));
  if(hot<.0005&&zone<.001&&past<.001)continue;
  vec3 col=vec3(0.);
  float opacity=0.;
  if(hot>.0005){

   float ad=x-28.*time;
   float turn=x*.67-11.7*time;
   vec2 drift=vec2(sin(ad*.39)+.5*cos(.63*ad+.9),cos(ad*.37)+.5*sin(ad*.58));
   vec2 w=yz+drift*(.148*ratio);
   vec2 flow=rot(turn*.44+.41*sin(.217*ad))*w;
   vec3 uv=vec3(.18*ad,flow.x*.68,flow.y*.68);
   float curl=fractal(uv*.81+vec3(-time*.36,.1,0.));
   float k=fractal(uv*1.35+1.41*curl);
   float plume=satnoise(vec3(.34*ad,flow)+vec3(2.,.72,.31)*k);
   float n=.81*curl+.64*k+.37*plume-.412;
   float flame=ss((n-.25)*1.46);
   float shape=length(w)/ratio;
   float f=shape-.54-.97*flame;
   float rim=spike((f-.046)*22.);
   float hotfilament=spike((f+.132)*7.6);
   float tongues=ease(.23,-.05,f);
   float pitch=pow(ss(.44+.51*cos(x*.82-19.*time+5.*plume+flow.y)),2.78);
   float r=length(flow/ratio-vec2(.39,-.53));
   float coil=spike((r-.12)*11.);
   float curlband=spike((flow.x/ratio-.76-.23*k)*14.)*tongues;
   float skin=ss((.46+pitch*.41+flame*.45)*tongues+rim*.42);
   float white=exp(-11.56*sq(length(yz)/ratio));
   float ember=sq(ss(.41*plume+1.34*curl-.23));
   float ash=ss((1.76-shape)*(.24+1.84*flame)*ease(-.41,.09,f))*ss((k-.24)*2.31);
   opacity+=hot*(ash*1.21+skin*.51+white*.87);
   vec3 E=vec3(.011,.002,.006)*ash;
   E+=vec3(.72,.002,.009)*ember*skin;
   E+=vec3(1.,.008,.009)*(.62*hotfilament+2.61*rim)*(.04+1.27*ember);
   E+=coals((curlband+coil*.84+pow(ss(1.45*flame*pitch),2.)*.52)*(.39+ember));
   E+=vec3(2.6,.016,.039)*white+vec3(1.53,.36,.38)*white*white;
   col+=hot*E;
  }
  if(zone>.0||past>.001){
   vec3 Q=vec3(P.x*.34,P.y*.41-2.97*time,P.z*.34);
   float drag=fractal(Q*.76+vec3(23.,.2,.49));
   float n=satnoise(Q+.56*drag+vec3(.1,.4,.2));
   float k=ss(.72*n+.57*drag-.095);
   float rim=pow(ss((k-.435)*4.29),2.6);
   float flame=pow(ss((.65-n)*5.7),2.)*ease(1.1,.32,P.y*.08);
   float ash=past*ease(.19,.67,k);
   float swirl=zone*(.39+sq(k)*1.85);
   float flare=g((crater+.17*P.y-4.8-2.*(n-.47))*.58)*zone*ease(11.,2.,P.y);
   float spire=zone*ease(7.,0.,crater)*ease(8.,2.,P.y);
   opacity+=swirl*.81+ash*.58;
   col+=vec3(1.,.011,.009)*((.87+.61*salvo)*rim+.164*flame)*swirl*.82;
   col+=vec3(.65,.002,.01)*flare*(.08+1.76*rim);
   col+=vec3(.019,.003,.009)*ash;
   col+=vec3(.49,.006,.011)*ash*(.041+rim)*(.26+n)*ease(10.,.7,P.y);
   col+=coals(spire*(1.24+1.12*salvo))*.95;
  }
  float k=1.-exp(-opacity*dt);
  E+=tr*k*col/max(.36,opacity);
  tr*=1.-k;
  if(tr<.008)break;
 }

 vec3 Q=A-eye;
 float dx=dot(X,D);
 float x=clamp((dot(Q,D)*dx-dot(Q,X))/max(.0001,1.-dx*dx),0.,L);
 vec3 P=Q+X*x;
 float r=length(P-D*dot(P,D));
 float dr=length((P-D*dot(P,D))+Y*(.14*sin(x*.84-24.*time)+.09*sin(x*1.12-13.8*time)));
 r=mix(r,dr,.75*ease(.06,.97,x));
 float d=x/max(L,.1);
 float w=(.16+.34*d)*(.82+.21*sin(.87*x-14.*time)+.18*cos(1.73*x-19.*time));
 float bright=ease(.02,.48,dot(P,D))*on*ease(0.,1.12,L)*ease(-.1,.135,x)*ease(.0,.39,end-dot(P,D));
 E+=vec3(2.82,.008,.023)*bright*spike(r*1.15/w);
 E+=vec3(3.72,2.65,2.48)*bright*g(r*1.53/w)*(1.-.54*sq(d));
 return C*tr+E;
}

void main(){
 T=time;
 vec3 D=lineOfSight(st);
 jitter=hash21(floor(gl_FragCoord.xy));
 float end=length(atDepth(st,texture(depths,st).r)-eye);
 vec3 c=texture(world,st).rgb;
 if(bare==0){
  c=breathing(c,D,end);
 }

 vec3 original=texture(world,st).rgb;
 vec3 light=max(vec3(0.),c-original);
 light*=vec3(.79,.78,.78);
 vec3 dim=clamp(min(original,c),vec3(0.),vec3(1.));
 vec3 ratio=(dim+vec3(.0001))/(original+vec3(.0001));
 float cover=clamp(1.-min(min(ratio.x,ratio.y),ratio.z),0.,1.);
 vec3 film=(light*(1.94*light+.24))/(light*(1.98*light+.80)+.20);
 vec3 emission=pow(clamp(film,vec3(0.),vec3(1.)),vec3(.53));
 vec3 edge=max(vec3(0.),dim-original*(1.-cover));
 vec4 result=vec4(edge+emission,cover);
 if(any(isnan(result)) || any(isinf(result)))result=vec4(0.);
 color=result*intensity;
}
