#version 150
uniform float time,alpha,hole;
uniform vec3 mouth,ball,eye;
uniform mat4 mVP;
in vec2 st;in vec3 radiance;in vec3 localPos;flat in int mode;out vec4 color;
float ss(float s){return clamp(s,0.,1.);}
float ease(float a,float b,float s){float k=ss((s-a)/(b-a));return k*k*(3.-2.*k);}
vec3 coals(float w){return vec3(1.,.022,.007)*w+vec3(.97,.163,.055)*max(.0,w-.65)+vec3(.68,.83,.67)*max(.0,(w-1.47)*.72);}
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
void gaze(){
 float id=float(mode-100)*.107;
 float open=ss(radiance.x),drain=radiance.y,heat=radiance.z;
 if(open<.008)discard;
 vec2 q=st*vec2(1.47,.883);
 vec2 p=q;
 p.y+=.043*(sin(94.*id)*abs(p.x)+.51*cos(113.*id+p.x*6.+time));
 vec2 u=abs(p);
 float eyelid=1.-pow(u.x,1.49);
 float ash=cloud(q*vec2(3.,9.)+vec2(47.*id,time*1.56));
 float lid=u.y-((.39+.045*cos(id*31.22))*open)*eyelid;
 float d=length(q*vec2(.84,1.4));
 float ember=exp(-1.88*d*d)*open;
 float film=ease(.04,-.016,lid)*ease(.08,.43,open);
 float outer=exp(-max(.0,lid)*3.455)*ease(1.42,.85,u.x);
 float contour=spike((lid+.019*(ash-.5))*51.)*ease(1.035,.89,u.x);
 vec2 pupil=p-vec2(.139*sin(id*18.+4.4)*ease(.88,.03,drain),.037*cos(id*7.11));
 float r=length(pupil);
 float a=atan(pupil.y,pupil.x);
 float k=cos(a*22.+r*4.+sin(a*8.));
 float r0=r+.009*k;
 float fiber=smoothN(vec2(atan(abs(pupil.y),pupil.x)*45.+id*15.,r*4.3-time*.65));
 float iris=ease(.342,.303,r0);
 float slit=length(pupil*vec2(3.9,1.));
 float hot=ease(.315,.122,r)*(.61+.58*fiber);
 float glyph=spike((r0-.292)*81.)*.35+spike((slit-.239)*34.)*.81;
 float slitA=ease(.194,.22,slit);
 float streak=spike(41.*p.y)*spike(u.x*2.33)*(.65+.45*sin(time*4.+id*26.));
 float spec=spike(length(pupil-vec2(-.065,.133))*31.)*6.;
 float wick=spike(18.*abs(q.x+.062*sin(q.y*3.+time+id*4.)))*spike(2.61*u.y);
 vec3 ink=vec3(.005,.0008,.006);
 vec3 col=ink+rust(ember*(.22+.84*ash)+.67*streak)*.57;
 col=mix(col,ink,outer*.94);
 vec3 bead=vec3(.026,.001,.005)+rust((.34+1.52*hot+glyph+.19*k)*slitA*iris)+coals(.18*spec);
 col=mix(col,bead,film);
 col+=rust(contour*open*(.08+.61*ash)) + coals(.38*streak*(heat+.12)*open);
 col+=coals(drain*(wick*.37+streak+.27*iris+.72*spike(9.*d)))*.91;
 float fog=sat(ember*1.19+outer+film+contour+wick*.3)*ease(.87,.65,u.y)*ease(1.466,1.07,u.x);
 float qA=fog*ease(0.,.3,open)*alpha; color=vec4(col*(.91+.94*heat)*qA,qA);
}

void main(){
 if(hole>.05){
   vec3 L=localPos-eye, K=ball-eye;
   if(length(K-L*clamp(dot(L,K)/max(.0001,dot(L,L)),0.,1.))<hole*3.22) discard;
 }
 if(mode>=100){gaze();return;}
 vec2 a=abs(st);float x=a.x,y=a.y;
 float r2=dot(st,st),r=sqrt(r2);
 float I=0.,opac=0.;
 if(mode==0){
  I=exp(-18.*y*y)+.125*exp(-3.5*y*y);
 }else if(mode==1){
  I=.29*exp(-6.5*r2)+exp(-33.*r2);
 }else if(mode==2){
  vec2 ray=vec2(x,y*1.08);
  float bound=pow(ray.x,.52)+pow(ray.y,.52);
  float axis=exp(-max(x,y)*3.9-min(x,y)*(36.+36.*max(x,y)));
  I=1.62*ease(.708,.47,bound)+2.58*axis+.33*exp(-19.*r2);
  I+=.23*exp(-abs(x-y)*31.-6.*r);
 }else if(mode==3){
  I=ss(.95+.41*st.y-.27*st.x);
  opac=.91;
 }else if(mode==4){
  I=exp(-y*y*4.)+.42*exp(-31.*y*y);
 }else if(mode==5){
  I=.25*exp(-y*y*8.)+.1*exp(-y*y*3.);
  opac=.20*exp(-y*y*5.);
 }else if(mode==6){
  I=exp(-abs(st.y)*17.)+exp(-6.*r2)*.17;
 }else if(mode==8){
    I=.33*exp(-3.4*y*y)+.47*exp(-46.*pow(abs(y-.62+.06*sin(11.*st.x+time*22.)),2.));
    opac=radiance.y*ease(.97,.21,y)*.17;
    color=vec4(.61*I*opac,.002*opac,.005*opac,opac)*alpha;return;
 }else if(mode==9){
    opac=.97*ease(.95,.6,r);I=0.;
 }else{
    I=.84*ease(1.,.66,max(x,y))+.22*exp(-6.*r2);
 }
 color=vec4(radiance*I*.81,opac)*alpha;
}
