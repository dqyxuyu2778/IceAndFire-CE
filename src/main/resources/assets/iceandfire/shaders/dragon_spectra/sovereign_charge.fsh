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
 vec3 fog=mix(vec3(.083,.066,.119),vec3(.102,.009,.022),midnight());
 return mix(col,fog,z);
}

vec3 highSky(vec3 d){
 float night=midnight();
 vec3 hi=mix(vec3(.026,.049,.116),vec3(.003,.002,.01),night);
 vec3 hz=mix(vec3(.40,.236,.205),mix(vec3(.125,.008,.026),vec3(.078,.008,.032),ease(12.,64.,target.y)),night);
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
 col+=mix(vec3(.105,.082,.094),vec3(.061,.002,.008),night)*flame*(.31+v)*(.28+.36*lum);
 float ds=length(d-normalize(vec3(-.73,.188,-.7)));
 col+=vec3(.37,.177,.081)*(exp(-2.98*ds)*w+exp(-18.*ds)*.62)*(1.-night);
 float u=wakeTime();
 col+=vec3(.39,.008,.006)*gate(.01,.23,.63,4.22,u)*(.16+flame*.87)*w;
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

float arcmat(vec2 coord,float inv,float t){
 float r=length(coord);
 vec2 c=coord/max(r,.001);
 float speed=.5+.85*pow(max(.68,r),-1.14);
 c=turn(t*speed-1.34*inv*sqrt(r+.1))*c;
 // Sample circular noise in Cartesian coordinates. No atan seam when the disc turns.
 float ruffle=cloud(c*3.5+vec2(-.032*T,r*1.83));
 float warp=.33*(ruffle-.5);
 float rid=r+warp*.87;
 float rings=cloud(vec2(18.*rid-1.87*T,3.58*ruffle+c.x+c.y*1.7));
 float a=cloud(c*(4.13+1.6*r)+vec2(2.7*rid+t,.27*t));
 float rolls=.47+.36*sin(rid*22.-T*3.4-6.75*a)+.16*sin(96.*r-18.*a-2.*T);
 float shed=ease(.98,1.24,rid)*ease(5.04,1.11,r+ruffle-.67);
 float emb=pow(sat(rings*.7+.35*a+.37*rolls),2.1);
 float ragged=shed*(.11+emb*1.72)*(.56+.57*ruffle)*(.65+1.26*ease(4.34,.97,r));
 return ragged;
}

vec3 hole(vec3 src,vec3 dir,float depth){
 vec3 srcRay=ball-eye;float z=dot(forward,srcRay);
 if(z<.21||power<=.0001)return src;
 float cameraRadius=coreRadius();
 float mass=max(.0003,cameraRadius/(2.*lens*z));
 vec2 center=project(ball);
 vec2 p=(st-center)*asp;
 float d=length(p);
 vec2 ax=p/max(.0001,d);
 float a=atan(p.y,p.x);
 float r=d/mass;
 float heat=ease(.041,.315,power);
 float cmp=ease(2.47,3.36,hit);
 float pull=.945*heat;
 float front=sqrt(max(0.,1.-r*r));
 float mask=ease(-.88,-.42,(depth-dot(srcRay,dir))/max(.82,cameraRadius)+.46*front);
 float bender=ss(pull)*ease(8.6,1.,r);
 float ring=spike((r-1.06)*7.);
 float bend=.28*bender*(r<1.01?1.:pow(max(r,.10),-.6));
 vec2 s=turn(.026*pull/(.089+d))*(p*(1.+bend)+ax*bender*.0062);
 vec2 point=mix(st,center+s/asp,bender);
 vec2 pad=min(st,1.-st); float antibleed=ease(.009,.103,min(pad.x,pad.y));
 vec2 gap=min(point,1.-point); float outside=1.-ease(.004,.045,min(gap.x,gap.y));
 point=mix(st,point,min(antibleed,1.-outside));
 vec3 bg=mix(src,texture(world,point).rgb,bender);
 if(bender>.01){
  vec2 off=vec2(.0018,0)*bender;
  bg.r=mix(bg.r,texture(world,point+off).r,.76*bender);
  bg.b=mix(bg.b,texture(world,point-off).b,.76*bender);
 }
 bg*=1.-.35*ease(0.,1.,d)*bender;
 bg+=vec3(.091,.001,.009)*spike((r-2.)*.84)*pull;
  float k=hit*1.23;
 float dt=k*(1.29+.12*k)+cmp*1.76;
 float tilt=.14+.19*sin(1.2*k)+.21*ease(-2.,-.4,hit)-cmp*.66;
 float cs=.242+.058*sin(2.31*time)+.13*cmp;
 vec2 b=turn(tilt)*p/max(mass,.0005);
 float lense=1.-.13/max(1.,r);
 vec2 vb=vec2(b.x,b.y+.14*b.x*sin(.63*k+.22*b.x)*.24);
 vec3 ember=vec3(0.);
 if(r<7.61&&mass>.001){
  float disk=.47+.53*ease(-.18,1.29,hit);
  float halo=ease(1.,1.06,r);
  float flare=spike((r-1.)*111.);
  float glow=spike((r-1.04)*11.);
  float dist=lense*r;
  // Secondary and tertiary arcs above and beneath: lensed light from the far lip.
  float xx=vb.x,yy=vb.y;
  float arc=length(vec2(xx,yy*1.16));
  float h=1.-.34*ease(1.62,3.38,abs(xx));
  float high=length(vec2(xx,yy/h-.209));
  float s=1.0+max(.0,high-1.02)*4.39;
  float rad=arcmat(vb*s/max(r,.02),1.,dt*.68)*ease(.17,.72,yy)*ease(2.29,1.13,high);
  float tail=length(vec2(xx,yy*1.53+.31));
  float m=1.+max(0.,tail-1.12)*6.67;
  rad+=arcmat(vb*m/max(r,.01),1.,dt*.62)*ease(-.04,-.76,yy)*ease(2.16,1.16,tail)*.47;
  // Particle light behind the nearDisc-side arc and banded plasma in front.
  float doppler=.62+.59*ease(1.66,-2.33,xx);
  vec3 atmosphere=rust(rad*doppler*.96)+rust((.121*ring+.25*glow)*(.85+.35*sin(5.*a+T*.91)));
  vec2 diskpoint=vec2(xx*(1.-.029/max(.1,r)),(yy+.12*exp(-xx*xx*.24))/cs);
  float pr=length(diskpoint);
  float work=arcmat(diskpoint,-1.,dt)*doppler;
  float nearDisc=ease(.023,-.054,diskpoint.y);
  float lamp=ease(1.06,1.3,pr)*ease(5.15,2.6,pr)*(.33+.72*work)*nearDisc;
  float caustic=spike((r-.974)*187.)+spike((r-1.051)*241.)*.32;
  float feed=cloud(ax*vec2(6.,4.)+vec2(.71*T,4.06*r))*.79+.367;
  float caustic2=spike((r-(1.+feed*.12))*35.);
  vec3 corona=rust(caustic*1.56+.31*caustic2+.21*ring+.61*glow)*(.47+feed);
  corona+=vec3(1.06,.65,.45)*flare*1.57;
  vec3 light=rust(work*1.133)*(.64+.25*nearDisc)+coals(work*.75)*.63;
  light+=vec3(1.01,.119,.082)*.147*spike(abs(diskpoint.y+.39)*1.67+abs(xx)*.51);
  vec3 dark=vec3(.0003,.0001,.0006);
  vec3 fog=mix(bg,dark,.64*sat(rad*.66+work*.18));
  fog+=(atmosphere*.89+light*.63*(1.-nearDisc))*disk;
  fog=mix(dark,fog,ease(.983,1.014,r));
  fog=mix(fog,dark,sat(lamp*.86*disk));
  fog+=corona*min(1.,1.47*pull)+light*nearDisc*disk*.52; fog.g*=.72;fog.b*=.77;fog.r*=.89;
  fog+=vec3(1.,.03,.017)*.056*spike((r-.87)*84.);
  bg=mix(bg,fog,heat*ease(7.55,4.94,r));
 }

 float fine=spike(abs(p.y)*228.+abs(p.x)*11.)*gate(3.,3.32,3.62,3.78,hit);
 bg+=vec3(1.,.18,.11)*fine*3.21;
 return mix(src,bg,mask);
}

vec3 cleave(vec2 p,vec3 bg,float r,float slice,float age){
 vec2 q=turn(slice*.91-.6)*p;
 float rot=atan(q.y,q.x);
 float twist=cloud(q*vec2(5.1,8.1)-2.*age);
 float star=pow(abs(cos(rot*(2.+slice)+.24*twist)),10.);
 float wave=ease(.0,.105,age);
 float crush=(.177+.274*wave)*(.86+.27*twist);
 float ray=pow(sat(smoothN(vec2(47.*rot+28.*slice,r*6.-wave))),3.1);
 float rim=r-crush*(.45+.53*star+ray*.46);
 float edge=spike(rim*79.);
 float void0=ease(crush*.426,crush*.317,r);
 float cut=spike(39.*abs(q.y+.021*(twist-.5))+.77*abs(q.x));
 vec3 ash=vec3(1.,.856,.786);
 vec3 port=mix(vec3(.034,.012,.027),ash,1.-void0);
 if(abs(slice-2.)<.1){port=mix(vec3(.011,.01,.017),vec3(.873,.942,1.),void0);}
 float teeth=ease(.25,.63,star+.76*ray)*ease(.71,.09,r);
 float mark=spike((r-.197*wave)*243.);
 float blades=spike((r-.2*wave)*53.)+.36*edge;
 float halo=ease(.59,.05,r);
 vec3 frost=vec3(.027,.013,.02)+pow(max(0.,1.-r*2.5),8.)*vec3(.061,.065,.09);
 frost+=port*(.53*teeth+.38*halo+.42*ease(.01,-.09,rim));
 frost+=vec3(.972,.946,1.)*(.61*edge+.489*cut+.76*mark+.31*blades);
 frost+=vec3(.94,.96,1.)*pow(abs(cos(rot*4.+slice)),270.)*spike(4.7*r)*1.84;
 float amt=ease(0.,.022,age)*ease(.231,.073,age);
 return mix(bg,frost,amt*ease(.916,.306,r));
}
float fault(vec2 p,float mult,float seed){
 vec2 v=p*mult;
 vec2 k=floor(v);
 float f1=33.,f2=33.;
 for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
  vec2 a=k+vec2(i,j);
  vec2 b=a+vec2(ns(a+seed),ns(a+3.21+seed))*.86-v;
  float d=dot(b,b);
  f2=min(max(d,f1),f2);f1=min(d,f1);
 }
 return (sqrt(f2)-sqrt(f1))/mult;
}


// The rupture is anchored in a world plane behind the impact. A pupil in its
// throat opens to swallow the horizon, then tears apart where the dragon crosses.
vec3 fracture(vec3 C,vec3 D,float end,float u){
 float span=gate(.41,1.18,3.95,5.15,u);
 if(span<.001||D.z>-.005)return C;
 float dist=(-15.5-eye.z)/D.z;
 if(dist>end+1.6)return C;
 vec2 pt=(eye+D*dist).xy;
 vec2 p=pt-vec2(0.,29.+target.y);
 float spread=ease(.85,2.37,u);
 float passage=ease(2.52,3.62,u);
 float fade=ease(3.8,5.16,u);
 float spanY=10.+spread*53.+passage*31.;
 float y=abs(p.y)/spanY;
 float rag=cloud(vec2(.059*p.y,.22*u));
 float spine=.097*p.y+8.34*(rag-.54)+1.5*(smoothN(vec2(p.y*.46,.35*u))-.5);
 float line=p.x-spine*(1.-.64*spread);
 vec2 q=vec2(line,p.y);
 float warp=cloud(q*.048+vec2(.12,-.35)*u);
 float cinder=cloud(q*.14+vec2(.57+1.21*warp,-u*1.12));
 float dust=cloud(q*vec2(.52,.24)+vec2(cinder+u,-1.4*u));
 float strength=ease(1.19,.79,y+.12*(rag-.5))*span;
 float wid=(.43+25.7*spread+52.*passage+57.*fade)*pow(max(.0,1.-y*y),1.54);
 wid*=.67+.28*warp+.32*cinder+.19*(rag-.52);
 float opening=abs(line)-wid+5.*(cinder-.52)+3.*(dust-.49)+1.45*(smoothN(q*1.4+u)-.54);
 float slot=1.-ease(-.76,.49,opening);
 float ember=spike(opening*.58);
 float white=spike(opening*4.3);
 float field=.45*warp+.32*cinder+.24*dust;
 vec3 dark=vec3(.001,.0008,.005)+rust(.036+sq(ss((field-.41)*3.6))*.47)*.37;
 float outside=spike(.042*opening)*strength;
 vec2 warped=turn(.066*(warp-.55))*(q*(1.+.071*cinder));
 float cr=fault(warped*.0131,3.3,8.1);
 float lightning=(spike(433.*cr)+.281*spike(153.*cr))*pow(ss(field*1.8-.27),2.)*(.44+.56*sq(sin(u*6.+warp*4.)));
 vec3 cut= C*mix(1.,.26,outside)+rust((.073+.32*cinder+.67*lightning)*outside);
 cut=mix(cut,dark,slot*strength);
 float edge=(.36+.94*field+.31*dust+.34*lightning);
 cut+=coals((.174*spike(opening*.115)+.76*ember+1.03*white)*edge*strength);
 cut+=vec3(1.09,.5,.42)*white*strength*(.25+field);
 cut+=rust(strength*outside*lightning*.56);
 float ash=spike(.64*opening)*ease(.5,1.05,cinder+dust*.5);
 cut+=vec3(2.,.108,.029)*ash*strength;
 // Giant narrow vertical pupil, layered fiber iris and separated dark lids.
 float stare=gate(1.23,1.94,2.56,3.01,u);
 if(stare>0.){
  vec2 v=vec2(p.x+.54,p.y-.32)/22.;
  float blink=ease(1.25,1.83,u);
  float iris=length(v*vec2(1.16,.94));
  float angle=atan(v.y,v.x);
  float ray=cloud(v/max(.0002,length(v))*51.+iris*2.3-u*.71);
  float tears=pow(ss(.29+ray+.54*(dust-.51)),4.);
  float h=length(v*vec2(3.39/(.26+.74*blink),.88))-.661;
  float lid=abs(v.y)-(1.15-.67*sq(v.x))*blink;
  vec3 irisCol=rust(.04+.68*tears+.212*dust+.13*warp);
  irisCol+=coals((.16+tears*.56+ray*.82)*spike((iris-.82-.04*ray)*16.));
  irisCol+=rust(spike((iris-.54)*6.)*.4+.318)*.56;
  float piece=h+.081*(ray-.5);
  irisCol*=ease(-.001,.051,piece)*.6;
  irisCol+=coals((spike(18.*piece)+.53*spike(piece*5.38))*(.52+ray+.49*tears));
  irisCol+=vec3(1.7,1.,.93)*spike(81.*piece);
  irisCol+=coals(2.6*spike(length((v-vec2(-.24,.39))*vec2(1.,1.2))*10.));
  cut*=1.-stare*ease(.06,-.034,piece);cut+=irisCol*stare*ease(.05,-.13,lid)*ease(1.15,.81,iris);
 }
 float sl=ease(1.65,.45,u)*strength;
 cut+=coals((spike(line*3.)+spike(line*.35)*.4)*sl*1.7);
 return mix(C,cut,ss((end-dist+1.)*.85));
}


// Horizontal wisps under the flight path. Depth-clipped and advected in world units.
vec3 cloudwake(vec3 C,vec3 D,float end){
 float night=midnight();
 float u=wakeTime();
 float altitude=target.y>0.?42.:23.;
 vec3 hot=vec3(.32,.027,.036);
 for(int i=0;i<3;i++){
   float h=altitude+(i-1)*9.;
   if(abs(D.y)<.004)continue;
   float dist=(h-eye.y)/D.y;
   if(dist<4.||dist>min(end,292.))continue;
   vec3 P=eye+D*dist;
   vec2 xz=P.xz;
   float r=length(xz);
   float down=1.-float(target.y>0.);
   // A clear column for the dive, always show the mouth against the sky.
   float w=ease(3.,17.,dist)*ease(288.,180.,dist)*ease(0.,13.,end-dist);
   float veil=ease(.74,.18,abs(D.y))*.42+.82;
   w*=mix(.76,ease(32.,67.,r),down);
   float front=gate(.05,.34,1.44,2.7,u);
   vec2 flow=normalize(xz+vec2(.1,0.))*min(14.,max(0.,u)*8.)*front;
   vec2 p=(xz-flow-vec2(3.62+float(i)*.76,-.61)*time)*vec2(.021,.042);
   float a=fractal(vec3(p,float(i)*6.92+8.3));
   float b=fractal(vec3(p*2.72+vec2(.16*time,.051*time),6.1*a+.015*time));
   float m=a*.72+.28*b;
   float mist=ease(.43,.71,m)*w*veil;
   float glint=g((m-.574)*16.)*.40+ease(.5,.83,b)*.47;
   vec3 tint=mix(vec3(.171,.16,.206),vec3(.061,.011,.029),night);
   tint+=mix(vec3(.33,.199,.127),vec3(.198,.013,.021),night)*glint;
   tint+=(.37+.63*glint)*hot*front*2.1*g(.054*(r-51.*u));
   C=mix(C,tint,ss(mist*.83));
 }
 return C;
}
// The airborne detonation drives a toroidal front through the surrounding mist.
// The two cavities open along the inclined axis of the accretion disc.
vec3 skyJet(vec3 C,vec3 D,float end,float u){
 if(u<.044||u>4.92)return C;
 vec3 o=eye-vec3(0,12.+target.y,0);
 vec2 t=bound(o,D,79.);
 t=vec2(max(.24,t.x),min(end,t.y));
 if(t.y<=t.x)return C;
 float cut=gate(.043,.37,2.15,4.88,u);
 float rr=8.+39.*(1.-exp(-1.11*u))+4.8*u;
 vec3 ax=normalize(vec3(.48,.87,.136));
 float dt=(t.y-t.x)/39.;
 vec3 s=vec3(0.);
 float tr=1.;
 for(int i=0;i<39;i++){
  vec3 p=o+D*(t.x+dt*(float(i)+jitter));
  float y=dot(p,ax);
  vec3 plane=p-y*ax;
  float l=length(plane);
  float cover=length(vec2(l-rr,y*1.89));
  float d=abs(y);
  float jet=gate(.05,.36,.67,1.59,u)*ease(u*156.,u*92.,d)*ease(73.,57.,d);
  if(cover>23.&& (jet<.001||l>9.+.12*d)) continue;
  float f=fractal(plane*.102+vec3(y*.11-1.94*u,-u,3.1*u));
  float m=satnoise(p*.119+.31*vec3(u,y,-u)+f*.7);
  float a=ss(.19+.67*f+.64*m-.294);
  float rim=cover+16.*(.57-f)+7.6*(.6-m);
  float rho=ease(12.6,1.9,rim)*a*cut*.19;
  float fume=ss(.36*m+.74*f);
  float luma=1.32*g((rim-8.)*.43)*(.44+1.1*a)+.23*g(.13*rim);
  vec3 L=vec3(.033,.003,.014)+coals(luma*fume*(.51+1.47*exp(-.95*(u-.4))))*.91;
  float cone=max(.91,2.1+.052*d+3.74*(f-.5));
  float line=l/(.2+.66*cone);
  float beam=jet*(2.34*g(line*1.12)+.145*g(.46*line)+.19*g(3.8*(line-1.7-.84*f)))*(.42+.94*f+.21*sin(3.3*d-18.7*u));
  float alpha=1.-exp(-dt*rho);
  s+=tr*(alpha*L+coals(beam)*dt*.18);
  tr*=1.-alpha;
  if(tr<.008)break;
 }
 return C*tr+s;
}

vec3 pressure(vec3 C,vec3 D,float end,float u){
 vec3 center=vec3(0,12+target.y,0);
 vec2 p=(st-project(center))*asp;
 float z=max(dot(center-eye,forward),1.);
 float scale=2.*z*lens;
 float d=length(p);
 vec2 axis=p/max(.0001,d);
 float surge=gate(.0,.048,1.07,1.85,u);
 if(surge<.001)return C;
 float R=51.*(1.-exp(-u*1.8))+u*u*6.;
 float wall=R/scale;
 float k=d/max(wall,.01);
 float haze=cloud(5.2*axis+vec2(1.88*k-.043*u,.2*u));
 float fur=cloud(19.*axis+vec2(1.47*k-.48*u,.43*haze));
 float streak=pow(ss(.92*fur+.47*smoothN(axis*130.+vec2(.072*u,k*1.56))-.26),3.2);
 float v=pow(smoothN(axis*245.+vec2(u*.1,3.3*k)),4.);
 float Q=k-(.829+.259*haze+.276*streak+.122*v);
 float rip=spike(Q*36.)+.31*spike(Q*172.);
 float layer=spike(Q*12.);
 float glow=spike(5.*Q);
 float shade=ease(1.,.6,k);
 float flash=exp(-4.7*u);
 float e=sq(1.-ss(k)*.43);
 float rag=.51*cloud(p*11.-axis*1.62*u)+.44*cloud(axis*13.+p*26.+.46*u);
 float bias=gate(.0,.13,.52,1.4,u);
 float spokes=(.14+.29*rag+1.96*streak+v*.65);
 float fil=pow(ss(.39+.59*rag+streak*.87+.55*v),3.7);
 vec3 zone=vec3(.005,.001,.005)+rust((.034+.079*rag+.238*fil)*e);
 vec3 f=mix(C,zone,ease(1.,.72,k)*.94);
 f+=coals((rip*1.52+layer*1.3+glow*.65)*(.156+.53*haze+.39*fur+1.88*streak+.63*v));
 f+=vec3(1.86,.52,.39)*spike(209.*Q)*spokes;
 f+=rust((.11+.398*bias+.46*v)*spokes*ease(1.58,.7,k)*(.16+.38*shade));
 float rush=spike((k-1.205)*143.)+.41*spike((k-1.244)*99.);
 f+=coals((spike((k-1.41)*24.)*.41+rush)*bias*.74);
 f+=vec3(1.,.23,.17)*spike(110.*p.y+d*3.)*flash*2.79;
 f+=vec3(1.,.74,.61)*(4.+4.*fil)*exp(-9.1*d)*flash;
 f+=vec3(2.,.1,.033)*spike(8.7*d)*(spokes+.13)*.65*ease(1.2,.13,u);
 float mask=ease(-13.,-4.,end-z+min(14.,R));
 return mix(C,f,surge*mask);
}
vec3 conflagration(vec3 C,vec3 D,float end,float u){
 // Front to back integration of the lifted crust. The height field stays attached to the ground.
 if(u<=.04||u>=6.75)return C;
 float bottom=-1.4,ceiling=14.+6.*ease(.5,1.97,u);
 vec2 s=bound(eye-vec3(0.,6.,0.),D,97.);
 float x0=(bottom-eye.y)/(D.y+.000001),x1=(ceiling-eye.y)/(D.y+.000001);
 float a=max(.04,max(s.x,min(x0,x1))),b=min(min(end,s.y),max(x0,x1));
 float road=78.*u;
 float born=gate(.04,.29,4.09,6.75,u);
 float wall=gate(.0,.31,1.2,1.72,u);
 float stepT=(b-a)/78.;
 if(stepT<=.0001)return C;
 float tr=1.;
 vec3 c=vec3(0.);
 for(int i=0;i<78;i++){
  float s=a+(float(i)+.16+.74*jitter)*stepT;
  vec3 p=eye+D*s;
  float r=length(p.xz);
  float h=p.y;
  float dr=r-road;
  float ap=atan(p.z,p.x);
  float f=.5+.23*sin(7.*ap+1.1)+.13*sin(12.*ap)+.1*cos(26.*ap);
  float row=r-11.-19.*(.5+f*.8)*ease(.0,1.27,u);
  float cap=(2.8+12.*f+.16*u)*ease(.14,.66,u);
  float hotstrip=gate(-28.,-15.,9.,16.,row)*ease(cap+6.,cap*.49,h)*born*ease(.1,-.32,dr*.05)*ease(4.97,2.35,u)*ease(.16,.78,abs(sin(ap))*.49+f);
  float wave=g((dr+4.+h*.59)*.135)*wall*ease(13.,1.8,h);
  float corridor=ss((p.z+5.)*.055)*ease(46.,14.,abs(p.x));
  hotstrip*=mix(1.,.003,ease(.29,1.46,u)*corridor)*mix(1.,.021,ease(.7,1.78,u)*ease(25.,9.,s));
  if(max(wave,hotstrip)<.0002)continue;
  vec3 dir=p/max(r,1.);dir.y=0.;
  vec3 q=(p-dir*(1.-exp(-u*1.65))*9.)*vec3(.24,.34,.24);
  q.y-=u*1.15+2.1*f;
  float n1=fractal(q+fractal(q*.93+vec3(11,3,-5))*1.51);
  float n=satnoise(q*.93+vec3(.1,.18,.26)*n1);
  float fil=ss(.821*n1+.56*n-.16);
  float op=hotstrip*ease(.29,.65,fil)*1.3+wave*(.22+.53*n);
  float dl=1.-exp(-stepT*op*.78);
  float back=ss((-row+3.)*.06+.43);
  float wick=pow(ss(fil*4.46-2.14),3.1);
  float embers=(.5+.5*back)*(.34+.65*n1+.48*wick)*(.18+1.42*exp(-.245*h))*ease(5.88,.38,u);
  float halo=exp(-.51*abs(dr+.9+h*.37))*wall;
  vec3 ash=vec3(.003,.001,.004)*(.47+fil);
  vec3 flame=ash+coals(1.73*wick+.27)*embers*hotstrip*.81;
  flame+=rust(.006+wave*.12+.04*n)*(.52+.74*back);
  flame+=coals((wave*.131+1.48*halo)*(.41+.97*fil));
  c+=tr*dl*flame;
  tr*=1.-dl;
  if(tr<.017)break;
 }
 return C*tr+c;
}
vec3 skyfall(vec3 src,vec3 D,float end){
 float u=wakeTime();
 if(dot(forward,vec3(0.,12.+target.y,0.)-eye)<.2&&u<0.)return src;
 vec2 p=(st-project(vec3(0.,12.+target.y,0.)))*asp;
 vec3 c=src;
 if(u<0.){
   float hush=ease(3.06,3.37,hit);
   if(hush>.00001){
    float r=length(p);
    c*=1.-.927*hush;
    c+=coals((spike(r*164.)+.11*spike(r*9.)+.61*spike(abs(p.y)*900.+abs(p.x)*11.))*hush);
#ifdef RED_ECLIPSE
    float held=ease(3.30,3.75,hit);
    vec2 plane=turn(-.49+.94*held)*p;
    float edge=spike((length(plane*vec2(1.,1.76))-.19+.185*held)*77.);
    c+=rust(edge*.66+spike(abs(plane.x)*8.+abs(plane.y)*240.)*.96)*ease(3.28,3.42,hit);
#else
    for(int i=0;i<3;i++){
     float a=(hit-3.333-float(i)*.17)*1.65;
     if(a>0.&&a<.239)c=mix(c,cleave(p,c,r,float(i+1),a),impactScale);
    }
#endif
   }
   return c;
 }
 c=fracture(c,D,end,u);
 c=pressure(c,D,end,u);
 if(target.y<1.)c=conflagration(c,D,end,u);
 else c=skyJet(c,D,end,u);
 return c;
}

vec3 breathing(vec3 c,vec3 D,float end){return c;}

void main(){
 T=time;
 vec3 D=lineOfSight(st);
 jitter=hash21(floor(gl_FragCoord.xy));
 float end=length(atDepth(st,texture(depths,st).r)-eye);
 vec3 c=texture(world,st).rgb;
 if(hit>3.7)c=cloudwake(c,D,end);
 if(bare==0){
  if(rad==1){
   if(hit<3.54)c=hole(c,D,end);
   c=skyfall(c,D,end);
  }else c=breathing(c,D,end);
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
