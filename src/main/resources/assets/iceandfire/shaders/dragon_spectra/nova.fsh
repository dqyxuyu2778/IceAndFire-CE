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
vec3 hue(){return rad==1?vec3(.47,1.,.087):vec3(.1,.53,1.);}
vec3 fogged(vec3 col,float d){
 float z=(1.-exp(-.0075*max(d-28.,0.)))*.925;
 vec3 fog=rad==1?vec3(.128,.104,.111):vec3(.043,.071,.174);
 return mix(col,fog,z);
}


in vec2 st;
out vec4 color;
uniform sampler2D world,depths;
const float MAXT=700.;
vec2 sphere(vec3 ro,vec3 D,float r){
 float q=dot(ro,D),d=q*q-dot(ro,ro)+r*r;
 if(d<=0.)return vec2(1.,-1.);float h=sqrt(d);return vec2(-q-h,-q+h);
}
float sdLine(vec3 p,vec3 a,vec3 b){vec3 d=b-a;return length(p-a-d*ss(dot(p-a,d)/max(.00001,dot(d,d))));}
float smin(float a,float b,float k){float h=max(k-abs(a-b),0.)/k;return min(a,b)-h*h*h*k*.25;}
float gauss(float x){return exp(-x*x);}
vec3 addSeed(vec3 bg,vec3 D,float end,vec3 pos,float R,float t){
 if(R<.02)return bg;
 vec3 L=pos-eye;float near=dot(D,L);
 vec3 dr=D*min(near,end)-L;
 float r=length(dr)/R;
 if(near<.1||near>end+R*1.3||r>7.3)return bg;
 vec3 arm=hue();
 vec3 dark=rad==1?vec3(.65,.87,.071):vec3(.1,.26,.96);
 float mist=exp(-1.27*r);
 float t0=ss((end-near+R)/R);
 vec3 sum=bg+arm*(.82*mist);
 vec3 p=dr/R;
 if(r<2.){
  vec2 seg=sphere(-L,D,R*1.86);
  float stepD=R*.1038;
  float T=1.;
  vec3 Le=vec3(0.);
  for(int i=0;i<36;i++){
    float x=seg.x+(float(i)+.35)*stepD;
    if(x>min(end,seg.y))break;
    vec3 q=(x*D-L)/R;
    q.xy=rot(t*1.66)*q.xy;
    q.yz=rot(t*1.31)*q.yz;
    float m=length(q);
    float cell=fractal(2.7*q+vec3(1.28*t,-.98*t,t));
    float df=m+cell*.54-.31;
    float shell=gauss((df-.98)*8.);
    float core=ease(.9,.27,df);
    float sigma=ss((1.35-df)*1.33);
    vec3 heat=mix(.8*dark,1.42*arm,ss(1.6-cell*2.));
    heat=mix(heat,vec3(2.55,2.6,2.41),core*core);
    Le+=T*(heat*(sigma*.157+.2*shell)+heat*shell*.54*ss(1.1-1.4*cell));
    T*=1.-sigma*.22;
  }
  sum=sum*T+Le;
 }
 float X=dot(p,camRight),Y=dot(p,camUp);
 float streak=gauss(Y*18.)*exp(-.71*abs(X))+.23*gauss(Y*6.)*exp(-.4*abs(X));
 if(rad==0)streak+=gauss(X*25.)*exp(-.92*abs(Y));
 return sum+t0*(arm*.78+vec3(.42))*streak+gauss(r*1.55)*vec3(2.05);
}
struct Voxel{float d;float field;float stem;float cap;};
float jRnd;
float upH,capR,t,expansion,invR,fireR;
void axes(){
 t=max(0.,hit-.129);
 expansion=(1.-exp(-2.7*t));
 upH=1.65+6.65*(1.-exp(-2.61*t))+40.8*(1.-exp(-t*.263))+max(t-4.,0.)*1.2;
 capR=(1.35+11.6*(1.-exp(-t*4.5))+14.4*(1.-exp(-t*.672)))*(.96+.04*expansion);
 invR=1./capR;
 fireR=capR*(.92-.85*ease(.39,1.96,t));
}
Voxel mushroom(vec3 P,bool lite) {
 vec3 p=P;
 p.x+=.072*p.y*sin(.11*p.y-.91*t)+.04*p.y;
 p.z+=.033*p.y*sin(p.y*.149+.7*t);
 float r=length(p.xz);
 float h=p.y-upH;
 float crown=length(vec2(r*1.05,(h-capR*.09)*1.61))-capR*.79;
 float radtube=length(vec2(r-capR*.668,h*1.08))-capR*.344;
 float cap=smin(crown,radtube,.16*capR);
 float H=ss(p.y/upH);
 float stemR=(2.8+1.6*expansion+1.3*H+2.3*H*H+5.*exp(-.35*p.y))*(.69+.29*expansion);
 float stem=r-stemR*(1.+.09*sin(1.99*t-p.y*.75)+.07*sin(4.3*t-p.y*1.1));
 stem=max(stem,h-.07*capR);
 float early=length(p-vec3(0.,fireR*.65,0.))-fireR;
 float rough=smin(smin(cap,stem,capR*.153),early,capR*.23);
 float gain=ss(H*1.5);
 float shape=ease(.13,-.13,(cap-stem)*invR);
 if(rough>capR*.33+1.9)return Voxel(rough-capR*.221,.37,0.,0.);
 vec3 q=p/(.102*capR+1.54);
 q.y=h/(.098*capR+1.52);
 vec3 q0=q;
 vec3 n=normalize(vec3(p.x,.01,p.z));
 vec2 u=vec2(r*invR-.654,h*invR);
 float a=length(u),spin=-min(2.3,t*.52)*exp(-4.*a*a);
 vec2 s=(rot(spin)*u-u);
 q+=(n*s.x+vec3(0,s.y,0))*capR/(.102*capR+1.54);
 vec3 neck=vec3(p.xz/(2.48+.53*gain),(p.y-t*7.)*.144);
 neck.xy=rot(.57*t-p.y*.078)*neck.xy;
 neck+=.64*cloudTex(neck*.9+2.).rgb;
 vec3 drift=vec3(.33,-.87,.27)*t;
 vec3 v=mix(neck,(q-drift*.36),shape)+vec3(6.2);
 vec3 perturb=cloudTex(v*1.34+.78).yxz-.5;
 v+=perturb*.73;
 vec4 s1=cloudTex(v*.918);
 vec4 s2=cloudTex(v.zxy*2.053+drift*.44);
 float fb=s1.x*.49+.16*s1.z+.208*s2.y+.055*s2.z;
 if(!lite)fb+=.075*rnd(v.yzx*4.23+drift);
 else fb+=.037;
 
 float cell=cloudTex(v*3.6+vec3(2.,-1.,0.)).w;
 float bud=cloudTex(v.zxy*7.60-drift*.6).w;
 float boil=cloudTex(q0.yzx*14.2-drift*2.).a;
 float crest=fractal(v*1.78+drift*.25);
 fb=.44*fb+.39*cell+.245*bud+.118*boil+.10*crest-.13;
 
 float a0=(fb-.494);
 float size=mix(.52*min(capR,10.)+1.1,.61*capR,shape);
 float dd=rough-a0*size*.95;
 dd+=ease(5.,7.45,t)*(1.-ease(.49,.62,fb))*min(2.8,.81*capR)*(1.1-.18*shape);
 return Voxel(dd,fb,1.-shape,shape);
}
vec4 fallout(vec3 D,float end){
 vec2 seg=sphere(eye-vec3(0.,upH*.6,0.),D,capR*1.04+upH*.51+3.25);
 float ahead=max(0.,seg.x),farT=min(seg.y,end); if(eye.y<-.229 && D.y>0.)ahead=max(ahead,(-.229-eye.y)/D.y);
 float tau=1.;vec3 sum=vec3(0.);
 if(ahead<farT){
  float minStep=clamp(capR*.013,.057,.39);
  ahead+=jRnd*minStep;
  vec3 key=normalize(vec3(-.47,1.,.34));
  float closeup=ease(.035,.4,t);
  for(int i=0;i<136;i++){
   if(ahead>farT||tau<.009)break;
   vec3 p=eye+ahead*D;
   if(p.y<-.23){if(D.y<=0.)break; ahead+=minStep;continue;}
   Voxel s=mushroom(p,false);
   float stepD=clamp(s.d*.59,minStep,5.5);
   if(s.d<minStep*2.1){
    float radius=length(p.xz);
    float ht=(p.y-upH)*invR;
    float inside=ss(.52-s.d/(minStep*4.85));
    float thickness=stepD*inside*(1.08+.8*s.field)*(1.-ease(6.4,8.10,t));
    float alpha=1.-exp(-thickness);
    float q=1.2+capR*.051;
    Voxel l=mushroom(p+key*q,true);
    float lit=ss(.21+.73*(l.d-s.d)/q);
    float edge=ss(.42*(s.field-.24)*2.1+.35*lit);
    vec3 eP=p-vec3(0.,s.cap*upH+t*2.11,0.);
    vec3 w=eP*mix(.6,.31,s.cap)+vec3(3.,0.,14.);
    float curl=fractal(w+1.25*(cloudTex(w*1.6).rgb-.5));
    float ridges=cloudTex(w.yzx*5.4-vec3(.4*t,0.,0.)).w;
    float plume=ss(.35-ht)*s.cap;
    float fissure=.83*(.52-s.field)+1.67*(curl-.49)+.58*(.47-ridges);
    float life=ease(.16,1.36,t);
    float warm=1.-ease(.35,5.9,t);
    float hotspot=(1.-ease(.16,1.47,t))*.63+warm*.32
          +.48*ease(.21,-.23,ht)*s.cap+.28*exp(-sq((ht+.25)*3.3))
          +.24*ss(1.-radius/(.9*capR))-.17*life-.06*t;
    hotspot-=.098*ease(.45,1.1,t)*(1.-ease(3.9,5.6,t));
    hotspot+=s.stem*(.25*warm-.09+max(.0,sin(t*5.-p.y*.6))*.094)+fissure;
    float f=ss(hotspot*.88+.02);
    float leak=pow(ss((hotspot-.48)*1.71),3.);
    vec3 soot=mix(vec3(.007,.006,.014),vec3(.087,.07,.112),lit);
    soot+=vec3(.29,.20,.14)*pow(lit,2.)*(.15+.66*ss(curl));
    soot*=.4+clamp(curl*.7+fissure*.4,-.15,.65);
    float y=clamp(1.-s.field-.04,-.01,.95);
    float glow=ss(hotspot-.04);
    vec3 fire=vec3(1.35,.12,.005)*pow(glow,2.45)+vec3(2.6,.98,.035)*leak*leak;
    float rim=ease(.09,.47,ht)-.12;
    float nucl=ss(.29+.62*ease(.6,2.1,t)+.6*fissure-.5*rim+.6*s.stem);
    float fringe=gauss((s.field-.472)*19.)*.26+gauss((curl-.51)*28.)*.21;
    fire+=vec3(.18,1.32,.031)*(fringe*.73+leak*1.44)*nucl*ss(hotspot*1.36+.31);
    fire+=mix(vec3(1.9,.81,.032),vec3(.17,1.31,.024),nucl)*ss(hotspot*1.21-.49);
    fire+=vec3(1.24,1.84,.39)*max(0.,hotspot-1.04)*2.85;
    vec3 hot=soot+fire*1.12; hot+=vec3(.18,.72,.006)*gauss((ht+.29+s.field*.13)*8.)*(1.-ease(3.3,6.9,t))*(.28+curl*.5);
    hot+=vec3(.021,.42,.004)*pow(ss(.16+3.1*(fissure+.01)),2.)*(1.-ease(4.5,7.3,t))*ss(.4-ht+.6*s.stem);
    hot+=vec3(1.31,1.84,.36)*gauss(2.83*t);
    float horizon=ease(-1.,2.,p.y);
    sum+=tau*alpha*(hot*.89+.004)*mix(.78,1.,horizon);
    tau*=1.-alpha;
   }
   ahead+=stepD;
  }
 }
 return vec4(sum,tau);
}


float expanding(float tm){return 2.35+35.8*(1.-exp(-1.53*tm))+tm*2.36;}
vec4 stars(vec3 D,float end){
 float tm=t;float relax=1.-exp(-tm*.62);float spinT=1.66*relax+tm*.164;
 float R=expanding(tm);
 float grow=1.-exp(-2.7*tm);
 float lift=2.15+grow*9.05+sin(tm*1.9)*1.1;
 float late=ease(3.8,7.35,tm);
 float fade=1.-ease(3.1,7.03,tm);
 float endlight=1.-ease(4.3,7.36,tm);
 float blast=exp(-tm*1.93);
 vec3 center=vec3(0.,lift,0.);
 float hole=length(eye-center);
 vec2 sg=sphere(eye-center,D,R*1.14+7.);
 float near=max(sg.x,0.),far=min(sg.y,end);
 float tr=1.;
 vec3 sum=vec3(0.);
 if(near<far&&endlight>.001){
  float stride=clamp((far-near)/91.,.17,1.27);
  float posT=near+stride*jRnd;
  for(int i=0;i<100;i++){
   if(posT>=far||tr<.009)break;
   vec3 p=eye+D*posT;
   if(p.y<-.2)break;
   vec3 q=p-center;
   float r=length(q.xz);
   float u=r/R;
   float yr=q.y+.134*q.x-.078*q.z;
   if(abs(yr)>27.||u>1.3){posT+=stride*1.45;continue;}
   // Three rolling lobes and a secondary igniting shell.
   float e=atan(q.z,q.x);
   vec2 ring=rot(.34*spinT-.73*u)*q.xz;
   float bind=sin(3.*e+2.35*spinT-8.*u+.45*sin(7.*e+u*3.2));
   float knot=sin(e*8.-2.*u+.47*spinT);
   float cir=sin(5.*e+3.52*spinT-9.*u);
   float centerY=yr+(1.5*bind+2.28*knot+1.3*cir)*u;
   float wind=length(vec2((u-.71)*2.35,centerY/(4.+9.*grow)));
   vec3 origin=vec3(ring.x/R,centerY/(R*.62+2.),ring.y/R);
   vec3 n=origin;
   n.xz=rot(-.78*u-.33*sin(4.1*u-1.7*spinT))*n.xz;
   n.y+=.036*tm;
   n*=vec3(4.9,4.35,4.9);
   n+=vec3(6.4,3.57,4.2);
   n+=.98*(cloudTex(n*1.12+vec3(.092,-.177,.13)*tm).rgb-.5);
   vec3 small=cloudTex(n*2.7+tm*.15).rgb-.5;
   n+=.35*small;
   float f=fractal(n*1.42+vec3(1.18,.29,-.95)*tm*.16);
   float w=cloudTex(n*8.55+vec3(.11,-.97,.81)*tm*.45).w;
   float shatter=cloudTex(n.zxy*15.4+tm*.107).w;
   float fb=(f-.5)+.164*(w-.5)+.08*(shatter-.5);
   // Threadlike inner rims in the leading and reflected compression fronts.
   float extent=1.-.086*bind+.078*knot;
   float dist=wind-.589+.22*cir+fb*2.71;
   float shape=ease(.23,-.23,dist);
   float angle=e+.17*tm+.172*u+.031*(fb+.5)+.036*yr;
   vec3 jets=vec3(cos(angle),sin(angle),yr/(r+5.));
   float jet=pow(ss((fractal(jets*8.+.12*n+9.)-.41)*2.88),3.);
   float drive=length(vec2(u,(yr*.883)/(R+.1)));
   float axial=jet*ease(1.52,.12,drive)*ease(1.13,.26,u);
   float front=gauss((u-extent*.864+fb*.29)*18.)*gauss(centerY/(5.+2.*grow));
   float inside=gauss((u-.57+fb*.31)*11.3)*gauss(yr/7.);
   float cull=ease(-.23,1.59,p.y)*ease(1.31,.983,u)*ease(26.,14.,abs(yr))*ease(1.16,.916,length(q)/max(R,1.));
   float g=ss(.38+.57*bind+1.8*fb);
   float density=max(.0,shape*(.59+fb*3.6)+.23*front+.42*axial);
   float tw=ss((.38-abs(dist))*4.);
   float edge=gauss((dist+.04)*14.);
   float e2=gauss((dist-.19)*20.);
   float pearl=gauss((f-.57)*20.)*.51+.35*gauss((w-.33)*19.);
   vec3 bright=mix(vec3(.013,.38,1.23),vec3(.515,.036,1.41),g);
   vec3 c=mix(vec3(.004,.013,.063),vec3(.059,.013,.244),g);
   c=c*(1.+1.36*fb)+vec3(.003,.11,.16)*ss(.31-cir);
   c+=bright*(.03+tw*.122+pearl*.26+1.42*edge+e2*.32+.92*front);
   c+=vec3(.032,.47,1.5)*inside*(.21+.82*pearl);
   c+=vec3(.14,1.53,1.61)*ss(.39-bind)*edge*.9;
   c+=vec3(.11,.45,1.51)*pow(1.-ss(drive),4.)*3.2;
   c+=mix(vec3(.023,.61,1.95),vec3(.71,.20,2.36),g)*axial*(1.61+blast*4.1);
   float a=1.-exp(-stride*cull*density*(.128+.24*blast)*endlight);
   sum+=tr*a*c*(.57+blast*2.83-.24*late);
   tr*=1.-a*.92;
   posT+=stride;
  }
 }
 float nearC=dot(D,center-eye);
 if(nearC>0.&&nearC<end+7.){
   vec3 offset=eye+D*nearC-center;
   vec2 p=vec2(dot(offset,camRight),dot(offset,camUp));
   vec2 a=rot(.12+.062*tm)*p;
   float size=(.24+.76*grow)*(.76+.33*exp(-.51*tm));
   float outer=1.-ease(2.33,6.47,tm);
   float x=abs(a.x)/size,y=abs(a.y)/size;
   float d=length(a)/size;
   float spine=.18*exp(-x*.21-y*.25)+2.45*exp(-x*(.71+.21*y)-y*.094);
   spine+=1.62*exp(-x*.078-y*(.82+.18*x));
   spine+=.54*exp(-x*.064-y*4.)+1.2*exp(-x*5.-y*.046);
   float diamond=ss(2.42-1.3*(pow(.056*x,.42)+pow(.038*y,.42)));
   vec2 m=rot(.81)*a;float l=abs(m.x*m.y);
   float glint=exp(-l*.66-.145*d);
   vec3 core=vec3(.39,.87,1.9)*spine+vec3(.44,.42,1.21)*glint;
   core+=vec3(.08,.35,1.17)*gauss(d*.162)*.83+vec3(.38,1.,1.26)*pow(diamond,3.1);
   core+=vec3(1.9,2.31,1.95)*gauss(d*.52)*1.7;
   sum+=core*(.11+.89*outer)*ease(-7.,4.,end-nearC)*endlight*(.86+.14*sin(9.*tm));
 }
 return vec4(sum,tr);
}

float shockWidth(float u) {return rad==1?32.1*u-1.31*u*u: 43.*(1.-exp(-1.85*u))+9.*u;}
float plumeSize(float u){return 4.+26.*(1.-exp(-u*.825))+2.3*u;}
vec3 dust(vec3 c,vec3 D,float end,float visible){
 if(t<.04||(eye.y>=9.4&&D.y>=-.001))return c;
 float shock=shockWidth(t),drad=plumeSize(t),q=(.46-eye.y)/min(-.0001,D.y);
 vec3 plane=eye+q*D;
 float r=length(plane.xz);
 float w=1.-ease(2.56,4.,t);
 if(q>0.&&q<=end+.46){
  float edge=exp(-.79*abs(r-shock));
  float thick=ease(-6.,-.3,r-shock)*ease(2.1,-.23,r-shock);
  float front=gauss(.36*(r-(shock-4.8)));
  vec3 glow=(rad==1?vec3(.48,1.0,.069):vec3(.24,.74,1.));
  c+=glow*(edge*4.5+thick*.28+front*.25)*w*mix(1.,visible,ease(shock+3.,shock+22.,length(eye.xz)));
  float rbase=exp(-.07*r);
  if(rad==1){
    float glowR=exp(-.069*abs(r-10.));
    float v=fractal(plane*.48-vec3(0.,.35*t,0.));
    c+=vec3(.29,1.2,.017)*max(.0,.55+(v-.63)*7.)*glowR*visible*ease(.73,1.4,t)*(1.-ease(4.,7.2,t));
    c+=glow*(.7+ease(1.,.2,t))*rbase*.28*visible;
  }
 }
 if(rad==0)return c;
 float startT=eye.y<9.4?.0:max(.0,(eye.y-9.4)/max(-D.y,.00001));
 float stopT=min(end,D.y>.0?(9.4-eye.y)/D.y:eye.y/max(-D.y,.00001));
 vec2 seg=sphere(eye,D,max(shock*w,drad)+19.);
 startT=max(startT,seg.x);stopT=min(stopT,seg.y);
 vec3 sum=vec3(0.);float tr=1.;
 if(startT>stopT)return c;
 float maxAlpha=ease(.11,.51,t)*(1.-ease(4.5,8.9,t));
 float dx=clamp((stopT-startT)/46.,.28,1.75);
 float U=startT+dx*jRnd;
 for(int i=0;i<53;i++){
  if(U>stopT||tr<.015)break;
  vec3 p=eye+D*U;float h=p.y;
  float rho=length(p.xz);
  float s1=rho-shock;
  // A thin moving wall precedes the darker, slower ground surge.
  float roll=length(vec2((s1+2.2)*.72,h*.91))-(1.37+0.8*expansion);
  float R=drad*.62;
  float base=length(vec2((rho-R)*.30,h))-mix(1.68,4.6,ease(.1,2.3,t));
  float distanceField=min(roll,base);
  if(distanceField>3.4){U+=max(dx,min(4.0,distanceField*.54));continue;}
  vec3 f=p/(2.65+min(t,3.)*.46);
  f.xz*=1.-.043*t;
  f.y-=.7*t;
  float density=fractal(f*1.52)+cloudTex(f*5.9).a*.38-.71;
  float wfront=ease(.76,-.9,roll-3.1*density)*w;
  float wcloud=ease(1.,-1.2,base-7.1*density)*maxAlpha;
  float e=1.-exp(-(wfront*.62+wcloud*.37)*dx);
  float ht=ss(h/5.+density*.7);
  float hot=exp(-.08*abs(rho-9.))*(1.-ease(.67,4.9,t));
  vec3 pal=mix(vec3(.034,.019,.031),vec3(.32,.216,.16),ht);
  pal+=mix(vec3(.83,.26,.006),vec3(.59,.99,.053),ss(t*.41))*hot*(1.+density*.72);
  pal+=vec3(.78,.94,.63)*(1.-ease(.42,1.48,t))*max(.02,ht);
  pal=mix(pal,vec3(.61,.61,.33)*(.44+ht)+vec3(.34,.52,.12),wfront*.86);
  if(U>length(eye)+2.)e*=visible;
  sum+=tr*e*pal;tr*=1.-e;
  U+=dx;
 }
 return sum+tr*c;
}
vec3 heatFront(vec3 col,vec3 D,float farDist,float vis){
 vec3 focus=vec3(0.,2.33,0.);
 float near=dot(D,focus-eye);vec3 dr=eye+D*near-focus;
 float r=length(dr);
 float front=shockWidth(t);
 float f=1.-ease(.53,1.67,t);
 if(near>0.&&near<farDist&&f>.01){
  float shell=.12*gauss((r-front)/1.67)+.32*gauss((r-front)/.48);
  col+=shell*f*mix(hue(),vec3(1.),.67);
 }
 return col;
}


void main(){
 axes();
 vec3 D=lineOfSight(st);
 jRnd=hash21(floor(gl_FragCoord.xy));
 float end=length(atDepth(st,texture(depths,st).r)-eye);
 vec2 shake=vec2(0.);
 vec2 focus=(mVP*vec4(0.,1.,0.,1.)).xy/(mVP*vec4(0.,1.,0.,1.)).w;
 vec2 dx=st-.5-.5*focus;
 vec3 ray=vec3(0.,2.33,0.)-eye;
 float rayLen=length(D*dot(D,ray)-ray);
 if(t>0.)shake=normalize(dx+vec2(.0001))*.009*impactScale*gauss((rayLen-shockWidth(t))*.33)*ease(1.57,.47,t);
 vec3 bg=texture(world,clamp(st+shake,vec2(.001),vec2(.999))).rgb;
 float fade=ease(-.125,.045,hit)*(1.-ease(.097,.147,hit));
 bg*=(1.-.75*fade)*(1.-(rad==1?.43:.62)*ease(.23,.86,t)*(1.-ease(4.,7.32,t)));
 float radius=(.01+1.32*power)*(1.-fade*.86);
 vec3 c=addSeed(bg,D,end,ball,radius,time);
 float k=1.;
 if(hit>.13){
  vec4 s=rad==1?fallout(D,end):stars(D,end);
  k=s.w;
  c=c*s.a+s.rgb;
  c=heatFront(dust(c,D,end,k),D,end,k);
  float flash=exp(-t*7.64);
  float sunR=length(D-normalize(vec3(0.,4.,0.)-eye));
  c+=flash*impactScale*(rad==1?vec3(1.8,1.73,.54):vec3(.55,1.6,2.))*(.84+4.*exp(-sunR*4.));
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
 // Localise the dramatic exposure to visible space near the event.
 float range=length(eye-vec3(0.,focusAltitude,0.));
 float visible=ease(range*.075-.18,range*.36+.4,end);
 color=result*(intensity*visible);
}
