package com.iafenvoy.iceandfire.client.spectra;

import java.nio.FloatBuffer;
import org.joml.Vector3f;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import java.io.IOException;

import static org.lwjgl.opengl.GL33C.*;
import static java.lang.Math.*;

/** Dynamic world-space ribbons and sparks from the review rigs. Render thread only. */
final class DragonLines {
 static final int STAR=1,RADIUM=2,ABYSS=3;
 private static int vao,vb;
 private static StormVolume.Program shader;
 private static FloatBuffer q;
 static final float TAU=(float)(PI*2),arrival=4.58f,wake=3.75f;
 static final Vector3f UP=v(0,1,0),X=v(1,0,0),ZERO=v(0,0,0);
 static final Vector3f rt=v(1,0,0),up=v(0,1,0),eye=v(0,0,0),root=v(0,0,0),ball=v(0,0,0),impact=v(0,0,0),target=v(0,0,0),tip=v(0,0,0),look=v(0,0,1);
 private static float t,hit,light,baseY;
 private static boolean airTarget;
 private static int detail;
 static Vector3f v(float x,float y,float z){return new Vector3f(x,y,z);}
 static Vector3f mix(Vector3f a,Vector3f b,float q){return new Vector3f(a).lerp(b,q);}
 static float sn(double a){return (float)sin(a);}
 static float cs(double a){return (float)cos(a);}
 static float ease(float a,float b,float t){return StormVolume.ease(a,b,t);}
 static float clamp(float x){return min(1,max(x,0));}
 static float wave(float a,float b,float c,float d,float t){return ease(a,b,t)*ease(d,c,t);}
 static float hash(int i,int salt){return SkyNoise.seed(i*17377+salt*15377);}
 private static final int LIMIT=119040;
 static void begin(Vector3f e,Matrix4f clip,float clock){
  if(q==null)q=MemoryUtil.memAllocFloat(LIMIT*9);
  q.clear();
  rt.set(clip.m00(),clip.m10(),clip.m20()).normalize();up.set(clip.m01(),clip.m11(),clip.m21()).normalize();
  eye.set(e); t=clock; hit=clock;light=0;baseY=0;target.zero();root.zero();impact.zero();
  detail=e.lengthSquared()>132*132?6:3;
 }
 static void draw(int framebuffer,Matrix4f clip,float alpha)throws IOException{
  if(q.position()==0||alpha<.001f)return;
  try(var state=new StormVolume.State()){
   glBindFramebuffer(GL_DRAW_FRAMEBUFFER,framebuffer);
   glEnable(GL_BLEND);glBlendFuncSeparate(GL_ONE,GL_ONE_MINUS_SRC_ALPHA,GL_ZERO,GL_ONE);
   glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(false);
   if(shader==null)shader=new StormVolume.Program("ribbons");
   if(vao==0){
    vao=glGenVertexArrays();vb=glGenBuffers();glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vb);
    int offset=0;
    for(int i=0;i<4;i++){
     int count=i<2?3:i==2?2:1;
     glEnableVertexAttribArray(i);glVertexAttribPointer(i,count,GL_FLOAT,false,36,offset*4L);offset+=count;
    }
   }else{glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vb);}
   var vp=new Matrix4f(clip).translate(-eye.x,-eye.y,-eye.z);
   shader.bind();shader.matrix("mVP",vp);shader.put("time",t);shader.put("alpha",clamp(alpha));
   shader.vec("eye",eye);shader.vec("mouth",tip);shader.vec("ball",ball);shader.put("hole",light);
   q.flip();
   glBufferData(GL_ARRAY_BUFFER,q,GL_STREAM_DRAW);
   glDrawArrays(GL_TRIANGLES,0,q.remaining()/9);
  }
 }
 static void discard(){
  if(vao!=0)glDeleteVertexArrays(vao);
  if(vb!=0)glDeleteBuffers(vb);
  if(shader!=null)shader.close();
  if(q!=null)MemoryUtil.memFree(q);
  vao=vb=0;shader=null;q=null;
 }

 static final Vector3f red=v(1.41f,.011f,.02f),dark=v(.315f,.003f,.011f),gore=v(.91f,.002f,.011f),ash=v(.014f,.007f,.019f),blaze=v(1.4f,.17f,.054f),sun=v(1.48f,.86f,.66f),shell=v(.119f,.037f,.063f);
 static final Vector3f acid=v(.34f,1.17f,.015f),emerald=v(.062f,.72f,.11f),gold=v(1.26f,.63f,.02f),flash=v(1.31f,1.63f,.57f),flame=v(1,.139f,.007f);
 static final Vector3f ice=v(.026f,.49f,1.44f), ocean=v(.042f,.941f,1.6f), royal=v(.178f,.115f,1.75f), pearl=v(.997f,1.31f,1.74f),lilac=v(.785f,.191f,1.63f);
 static void vertex(Vector3f p,Vector3f s,float u,float v,int n){
  q.put(p.x).put(p.y).put(p.z).put(s.x).put(s.y).put(s.z).put(u).put(v).put(n);
 }
 static void arc(Vector3f a,Vector3f b,Vector3f c,Vector3f d,Vector3f color,int mode) {
  if(q.remaining()<54)return;
  vertex(a,color,-1,-1,mode);vertex(b,color,-1,1,mode);vertex(c,color,1,1,mode);
  vertex(a,color,-1,-1,mode);vertex(c,color,1,1,mode);vertex(d,color,1,-1,mode);
 }
 static void strand(Vector3f a,Vector3f b,float ws,float we,Vector3f col,int kind){
  if(ws+we<=.002f)return;
  Vector3f n=new Vector3f(b).sub(a).cross(new Vector3f(eye).sub(b));
  if(n.lengthSquared()<.000000001f)return;
  n.normalize();
  arc(new Vector3f(a).fma(-ws,n),new Vector3f(a).fma(ws,n),new Vector3f(b).fma(we,n),new Vector3f(b).fma(-we,n),col,kind);
 }
 static void line(Vector3f a,Vector3f b,float wa,float wb,Vector3f col,float brightness){
  if(brightness<.0001f)return;
  strand(a,b,wa,wb,new Vector3f(col).mul(brightness),0);
 }
 static void mark(Vector3f p,float w,float h,float angle,Vector3f col,float brightness,int mode){
  if(w<=.001f||brightness<=.0002f)return;
  float C=cs(angle),S=sn(angle);
  Vector3f x=new Vector3f(rt).mul(w*C).fma(w*S,up),y=new Vector3f(up).mul(h*C).fma(-h*S,rt);
  arc(new Vector3f(p).sub(x).sub(y),new Vector3f(p).sub(x).add(y),new Vector3f(p).add(x).add(y),new Vector3f(p).add(x).sub(y),new Vector3f(col).mul(brightness),mode);
 }
 static void glow(Vector3f pos,float r,Vector3f col,float k){mark(pos,r,r,0,col,k,1);}
 static void gleam(Vector3f p,float r,Vector3f col,float k,float roll){mark(p,r,r*1.2f,roll,col,k,2);}
 static float expf(double f){return (float)exp(f);}
 static float sqr(float f){return f*f;}
 static float frac(float f){return f-(float)floor(f);}
 static float pulse(float x){return expf(-x*x);}
 static Vector3f polar(float r,float a,float y){return v(r*cs(a),y,r*sn(a));}
 static Vector3f axial(float x,float radius,float a){return v(x,radius*cs(a),radius*sn(a));}

 static float pct(float x){return Math.min(1,Math.max(0,x));}
 static Vector3f cold(int i){return switch(i%9){case 0,5->lilac;case 2,7->royal;case 3,8->ocean;case 4->pearl;default->ice;};}
 static final float[][] arch={
  {-26,26,9,1.13f},{23,28,8.7f,1.36f},{-15,36,6.5f,1.43f},{11,39,5.4f,1.83f},
  {-29,13,6.4f,1.72f},{21,12,6,1.9f},{30,19,4.6f,1.78f},{-5,41,4.35f,2.11f},
  {-18,16,3.92f,1.95f},{-21,8,4f,2.14f},{26,36,3.95f,1.85f},{15,21,3.2f,1.84f},
  {1,34,3,2.25f},{-29,34,2.92f,1.93f},{-9,32,3.4f,1.7f}
 };
 static void gaze(int layer,boolean wire){
   for(int i=0;i<(layer==2?13:65);i++){
    float s=hash(i,180),l=hash(i,181),a=hash(i,182),r=hash(i,183),noise=hash(i,184);
    float x0,y0,size,open,shimmer,drain,slant=(l-.5f)*.65f;
    Vector3f o;
    if(i<arch.length){
     x0=arch[i][0];y0=arch[i][1];size=arch[i][2];open=arch[i][3];
    }else{
     x0=(s-.51f)*94;y0=4+l*42;size=.85f+1.91f*noise;open=1.66f+a*1.1f;
     if(Math.abs(x0)<13&&y0>13&&y0<31)continue;
     boolean overlap=false;for(float[] f:arch)if(sqr(x0-f[0])+sqr(1.72f*(y0-f[1]))<sqr(.98f*(f[2]+size))){overlap=true;break;}
     if(overlap)continue;
    }
    float when,until;
    {
     o=v(1.62f*x0+4.45f,baseY+y0*1.43f+.4f*sn(t+i),-20-7f*a+Math.abs(x0)*.4f);
     when=arrival-.12f+(open-1.13f)*.49f;until=arrival+2.49f+.38f*l;size*=1.14f;
    }
    float blink=wave(when,when+.26f,until,until+.246f,t);
    if(blink<.001)continue;
    shimmer=pulse((t-when-.209f)/.12f);
    drain=wave(when+(layer==2?.13f:.39f),when+.73f,until-.24f,until+.13f,t);
    if(wire){
     if(layer==2||drain<.01f)continue;
     Vector3f end=layer==0?ball:ball;
     Vector3f p=new Vector3f(o);
     float speed=frac((t-when)*1.44f+i*.273f);
     for(int k=1;k<=28;k++){
      float x=k/28f,f=zcurve(x),a1=l*TAU+s*4.7f*x+t*3.13f;
      Vector3f n=mix(o,end,x).add(cs(a1)*f*2.2f,sn(a1)*f*1.83f,f*1.7f*sn(a1*1.44f));
      float K=drain*(.142f+.8f*pulse((x-speed)*9f));
      if(layer==1)K*=1-ease(.25f,.57f,x);
      float width=.035f+size*.012f;
      line(p,n,width,width,red,K);
      if(i<10)line(p,n,width*3.4f,width*3f,red,.24f*K);
      p=n;
     }
    }else mark(o,1.47f*size,.883f*size,slant,v(blink,drain,shimmer),1,100+i+layer*80);
   }
 }
 static float zcurve(float x){return sn(clamp(x)*3.14159265);}


 static void mote(Vector3f P,Vector3f vel,float r,float hot){
  if(hot<.019f||r<.011f)return;
  line(P,new Vector3f(P).sub(vel),.46f*r,.055f*r,red,hot*.9f);
  mark(P,r,r,0,blaze,hot,7);
  if(hot>.72f)glow(P,r*4.2f,red,hot*.146f);
 }
 static void halo(Vector3f at,Vector3f baseA,Vector3f baseB,float w,float heat,Vector3f color,int waves,float time){
  if(heat<=0)return;
  final int n=48;
  Vector3f prev=null;
  for(int j=0;j<=n;j++){
   float a=j*TAU/n;
   Vector3f m=new Vector3f(at).fma(cs(a),baseA).fma(sn(a),baseB);
   if(j>0){
    float hot=heat*(waves==0?.85f:.57f+.43f*cs(a*waves+time));
    line(prev,m,w,w,color,hot*.83f);
    line(prev,m,w*3.83f,w*3.83f,red,hot*.22f);
   }prev=m;
  }
 }
 static void air(Vector3f p,Vector3f U,Vector3f V,float size,float w,float bright){
  if(bright<.01f||size<=0)return;
  halo(p,new Vector3f(U).mul(size),new Vector3f(V).mul(size),w,bright,blaze,3,t*2);
 }
 static void footRing(float r,float y,float w,float hot){
  if(hot<=.04f||r<=0)return;
  halo(v(0,y,0),v(r,0,0),v(0,0,r),w,hot,blaze,0,0);
 }
 static Vector3f jag(Vector3f a,Vector3f b,float span,int cadence,float size,int j){
  return mix(a,b,span).add(
   (hash(j,269+cadence)-.5f)*size,(hash(j,311+cadence)-.5f)*size,(hash(j,379+cadence)-.5f)*size);
 }
 static void rootBolt(Vector3f start,Vector3f end,float k,float width,int id,int life){
  if(k<.03f)return;
  int n=11+id%6;
  Vector3f a=start;
  float size=start.distance(end)*.13f;
  for(int j=1;j<=n;j++){
   float s=j/(float)n;
   Vector3f next=j==n?end:jag(start,end,s,life*36+id,size*zcurve(s),j);
   Vector3f m=a;
   for(int g=1;g<=5;g++){
    Vector3f u=g==5?next:jag(a,next,g*.2f,life*713+id,.19f*size,j*5+g);
    float w=width*(1-.54f*s);
    line(m,u,w,w,blaze,k*1.78f);line(m,u,4*w,4*w,red,k*.36f);
    if(g==3&&j%4==2){
     Vector3f F=new Vector3f(u),d=new Vector3f(next).sub(a).normalize().mul(size);
     d.add(size*(hash(j+id,626)-.5f)*1.54f,size*(hash(j+id,12)-.5f)*1.54f,.6f);
     d.add(u);Vector3f last=F;
     for(int z=1;z<=6;z++){
      Vector3f b=jag(F,d,z/6f,id+life*416,.23f*size,z);
      line(last,b,w*.58f,w*.15f,red,k*.84f);
      last=b;
     }
    }
    m=u;
   }
   a=next;
  }
 }


 static void inflow(){
  if(hit<-.02f||hit>3.44f)return;
  if(airTarget){skyPull();return;}
  float cap=wave(-.01f,.24f,2.99f,3.364f,hit);
  float halo=wave(0,.088f,.21f,.83f,hit);
  footRing(1+max(.0f,hit)*41,.18f,.63f,1.42f*halo);
  footRing(1+max(.0f,hit)*35,.18f,.11f,2.98f*halo);
  glow(v(0,1,0),18,red,halo*.58f);
  for(int i=0;i<1600;i+=detail){
   float r=hash(i,276),s=hash(i,422),k=hash(i,355);
   float g=frac(hit*(.41f+.62f*s)+r),l=g*g;
   float ang=i*2.39f+hit*.44f+l*3.5f;
   float d=(9.6f+28*k)*(1-l);
   float alt=(i%7==0?29*s:.09f)+l*ball.y*(1.07f+s*.6f);
   Vector3f p=polar(d,ang,alt);
   float r2=.056f+.122f*hash(i,753);
   float heat=cap*wave(0,.41f,.86f,1,g)*(.41f+1.32f*s);
   if(p.distanceSquared(ball)<sqr(light*2.61f))continue;
   Vector3f tail=polar(d+.71f,ang-.017f-.06f*l,alt-.83f*l);
   line(p,tail,r2,r2*.17f,red,heat*.84f);
   mark(p,r2,r2,0,blaze,heat*1.22f,7);
  }
  for(int i=0;i<7;i++){
   float x=hit*3.74f+hash(i,211),g=frac(x);int seed=(int)floor(x);
   float a=hash(i,184+seed)*TAU;
   if(hash(i,286+seed)<.38f)continue;
   float d=20f+18*hash(i,350+seed);
   Vector3f p=polar(d,a,.02f),q=polar(3.25f*light,a,ball.y-3.1f*light*.52f);
   rootBolt(p,q,cap*wave(0,.12f,.31f,.93f,g),.116f,i,seed);
   glow(p,7,red,.66f*cap*pulse((g-.2f)*4));
  }
  if(hit>2.47f){
    float curl=wave(2.47f,3.16f,3.28f,3.395f,hit);
    for(int i=0;i<460;i+=detail){
     float m=hash(i,27),k=frac((hit-2.4f)*1.74f+m);
     Vector3f P=new Vector3f(ball).add(polar(44*hash(i,615),i*2.438f,hash(i,89)*37-10));
     line(mix(P,ball,k),mix(P,ball,min(1,k+.19f)),.022f,.083f,blaze,curl*wave(0,.2f,.73f,1,k));
    }
  }
 }


 static void blastFront(float u){
  if(u<0||u>4.61f)return;
  Vector3f center=v(0,baseY+12,0);
  if(u<1.62f){
   float w=wave(0,.065f,.39f,1.62f,u);
   if(!airTarget)for(int j=0;j<3;j++)footRing((80-9*j)*u,.36f+.29f*j,.15f+j*.28f,w*(2.56f-.67f*j));
   for(int j=0;j<3;j++){
    float xi=(float)(j-.82)*.92f;
    Vector3f A=v(1,0,0),B=v(0,cs(xi),sn(xi));
    A.rotateY(.49f*j);B.rotateY(.49f*j);
    air(center,A,B,(41.f+14*j)*u,.073f+.29f*u,w*.84f);
   }
   // needles in the advancing front, debris trails self-occlude on the voxel ruins
   for(int j=0;j<1260;j+=detail){
    float s=hash(j,75),q=hash(j,862),r=hash(j,89);
    float d=(6+47*(1-expf(-u*3.48f))+33*u*u)*(.53f+1.16f*s);
    float a=TAU*hash(j,786);
    Vector3f vector=polar(d,a,(q-.37f)*d*1.7f);
    Vector3f n=new Vector3f(center).add(vector);
    if(n.y<.1f || n.distanceSquared(eye)<16)continue;
    float c=wave(.0f,.14f,.51f+.49f*q,1.47f,u)*(.39f+r*.85f);
    if(j%11==1)strand(n,mix(center,n,.65f),.24f,.011f,ash,5);
    line(n,mix(center,n,.81f-.29f*r),.072f+.17f*q,.013f,r>.9?sun:blaze,c*.89f);
    mark(n,.22f,.22f,a,blaze,c,7);
   }
  }
  if(airTarget){blastWake(center,u);return;}
  for(int j=0;j<1585;j+=detail){
   float s=hash(j,400),a=hash(j,406)*TAU,l=hash(j,403),o=hash(j,800);
   float k=u-.08f-.62f*l;
   if(k<0)continue;
   float dt= .31f+1.31f*o+s*1.77f;
   if(k>dt)continue;
   float a0=2.76f+20.92f*s,accel=6+37*l;
   float d=a0+(1-expf(-k*1.6f))*accel;
   float h=(.8f+31*o)*k-8*k*k;
   if(h<.0f)continue;
   float c=wave(0,.16f,dt*.57f,dt,k)*(.43f+1.16f*s);
   Vector3f v=polar(d,a,h);
   mote(v,polar(expf(-k*1.6f)*accel*.078f,a,.044f*(.8f+31*o-16*k)),.04f+s*.158f,c);
  }
 }
 static void torn(float u){
  float visible=wave(.7f,1.58f,3.41f,4.52f,u);
  if(visible<=.002f)return;
  float growth=ease(.85f,2.37f,u);
  float open=ease(2.52f,3.62f,u);
  float base=(22*growth+51*open);
  for(int i=0;i<19;i++){
   float tick=u*3.46f+hash(i,254);
   int seed=(int)floor(tick);
   float f=frac(tick),A=(i%2==0?1:-1);
   float y0=hash(i,146+seed);
   float x=A*(base*(1-.91f*sqr(y0-.47f)*3));
   float Y=baseY+4+65*y0;
   Vector3f m=v(x,Y,-16);
   Vector3f p=v(x+(16+33*hash(i,393+seed))*A, Y+(hash(i,199+seed)-.41f)*72,-17-21*hash(i,74+seed));
   if(!airTarget&&i%5==0)p.y=.02f;
   float h=visible*wave(0,.12f,.18f,.79f,f);
   if(hash(i,160+seed)>.29f)rootBolt(m,p,h*(.66f+.76f*hash(i,7)),.288f,i,seed);
  }
  for(int i=0;i<973;i+=detail){
   float angle=hash(i,78),r=hash(i,444),s=hash(i,264),a=i%2==0?1:-1;
   float k=frac(u*(.29f+.54f*angle)+r),y=63*s+(10+23*r)*k;
   float x=(base*(1-.84f*sqr((y-32)/60f))+29*k*k+1.7f*r)*a;
   Vector3f m=v(x,y+baseY,-14+k*20*angle);
   float h=visible*wave(0,.24f,.57f,.96f,k);
   mote(m,v(.52f*a*k,.65f*s,.47f),.05f+.18f*s,h*(.37f+1.21f*r));
  }
 }

 static void skyPull(){
  // A moving snapshot of a spiral wind field. No stones or grounded targets in open sky.
  float on=wave(-.01f,.28f,2.97f,3.35f,hit),tight=ease(2.22f,3.3f,hit);
  for(int j=0;j<2;j++){
   float f=hit-j*.103f;
   if(f>0&&f<.75f) air(impact,v(1,0,0),v(0,.43f,.90f),3+42*f,.12f+.48f*f,1.42f*wave(0,.08f,.26f,.75f,f));
  }
  for(int i=0;i<1820;i+=detail){
   float g=hash(i,62),r=hash(i,64),s=hash(i,66);
   float m=frac(hit*(.35f+.43f*r)+s),k=m*m;
   float R=(13.5f+25*r)*(1-k)+light*2.43f;
   float ang=i*2.399f+hit*.41f+k*(2.92f+2.64f*g);
   float tilt=(g-.5f)*(i%7==0?2.42f:.55f);
   Vector3f p=polar(R,ang,R*tilt).rotateX(.32f).rotateZ(-.321f).add(ball);
   Vector3f dust=polar(R+.42f*k,ang-.025f-.053f*k-.054f*tight,R*tilt).rotateX(.32f).rotateZ(-.321f).add(ball);
   float h=on*wave(0,.21f,.86f,1,m)*(.35f+.83f*r);
   float size=.048f+.097f*hash(i,185);
   line(p,dust,size*.78f,.012f,red,h);
   mark(p,size,size,0,blaze,h*1.36f,7);
  }
  for(int i=0;i<6;i++){
   float x=hit*3.69f+hash(i,523),g=frac(x);int seed=(int)floor(x);
   if(hash(i,451+seed)<.46f)continue;
   float a=hash(i,336+seed)*TAU;
   Vector3f P=polar(23+18*hash(i,266+seed),a,(hash(i,288+seed)-.5f)*50).add(ball);
   Vector3f K=polar(2.9f*light,a,.22f).add(ball);
   rootBolt(P,K,on*wave(0,.14f,.26f,.91f,g)*.87f,.106f,i,seed);
  }
  if(hit>2.44f){
   float u=wave(2.44f,3.08f,3.19f,3.36f,hit);
   for(int i=0;i<497;i+=detail){
    float k=frac(hit*1.71f+hash(i,521));
    Vector3f out=polar(45*hash(i,397),i*2.394f,hash(i,155)*61-29).add(ball);
    line(mix(out,ball,k),mix(out,ball,min(1,k+.2f)),.018f,.086f,blaze,u*wave(0,.13f,.68f,.98f,k));
   }
  }
 }
 static void blastWake(Vector3f center,float u){
  poles(center,u);
  for(int i=0;i<1580;i+=detail){
   float age=u-.08f-.54f*hash(i,330);
   float s=hash(i,921),l=hash(i,922),b=hash(i,924);
   float life=.88f+2.62f*l;
   if(age<0||age>life)continue;
   float reach=(1-expf(-age*1.83f))*(13+38*s);
   float theta=hash(i,200)*TAU+age*.35f;
   float y=(b-.46f)*(i%3==0?1.37f:.53f);
   Vector3f flow=polar(1,theta,y).rotateX(.32f).rotateZ(-.321f);
   Vector3f p=new Vector3f(center).fma(reach,flow);
   p.y-=2.32f*age*age;
   float h=wave(0,.14f,.61f*life,life,age)*(.43f+1.02f*s);
   if(p.distanceSquared(eye)>11)mote(p,flow.mul(.12f+1.1f*expf(-age*1.81f)).add(0,-.19f*age,0),.063f+.145f*s,h);
  }
 }

 static void poles(Vector3f hub,float u) {
  float force=wave(.087f,.33f,.94f,1.64f,u); if(force<=.002f)return;
  Vector3f axis=v(.48f,.87f,.136f).normalize();
  Vector3f U=new Vector3f(axis).cross(UP).normalize();
  Vector3f V=new Vector3f(axis).cross(U).normalize();
  float length=74f*ease(.09f,.63f,u);
  for(int sign:new int[]{-1,1}){
   for(int i=0;i<28;i++){
    float h=hash(i,sign*81),b=hash(i,93),phase0=TAU*h;
    Vector3f last=hub;
    for(int j=1;j<=27;j++){
     float a=j/27f;
     float phase=phase0-3.3f*a*a+u*5.9f+a*.4f*sn(10*u-1.2*j);
     float r=(.54f+5.11f*a*a+1.31f*sn(3.14*a))*b;
     Vector3f p=new Vector3f(hub).fma(a*sign*length,axis).fma(r*cs(phase),U).fma(r*sn(phase),V);
     float w=force*(.068f+.19f*h+.31f*a)*(.74f+.26f*cs(phase0+a*9.1f-7.8f*u));
     float k=force*wave(-.11f,.18f,.69f,.99f,a);
     if(i%3==0&&b>.64f&&a>.23f)strand(last,p,w*3.12f,w*3.12f,ash,5);
     line(last,p,w*1.08f,w*.95f,red,.51f*k);
     if(i%3!=0)line(last,p,w*.33f,w*.32f,blaze,1.71f*k);
     if(i<2)line(last,p,w*.4f,w*.3f,sun,1.6f*force*(1-a));
     if(i%6==1&&j%3==0)glow(p,3.2f,blaze,.24f*k);
     last=p;
    }
   }
   Vector3f peak=new Vector3f(hub).fma(sign*length*.98f,axis);
   line(hub,peak,1.8f*force,3.22f*force,red,force*.49f);
   line(hub,peak,1.16f*force,.29f*force,blaze,force*1.64f);
   line(hub,peak,.51f*force,.118f*force,sun,force*2.41f);
   for(int i=0;i<6;i++){
    float x=u*1.89f+.1666f*i,dt=frac(x);
    Vector3f p=new Vector3f(hub).fma(sign*dt*length,axis);
    air(p,U,V,1.6f+7.3f*dt,.143f+.112f*dt,.82f*force*wave(0,.1f,.46f,1,dt));
   }
  }
 }

 static void atom(float u){
  // Early ejecta are launched at discrete elevations. All changes to terrain are optical.
  float angle=(float)atan2(eye.z,eye.x);
  float cap=1.35f+11.6f*(1-expf(-u*4.5))+14.4f*(1-expf(-u*.672));
  float height=1.65f+6.65f*(1-expf(-u*2.61))+40.8f*(1-expf(-u*.263))+max(u-4,0)*1.2f;
  if(u<4.5f)for(int i=0;i<395;i+=detail){
   float x=u-hash(i,31)*.32f;
   if(x<0)continue;
   float a=hash(i,32)*TAU;
   float lift=hash(i,33),A=hash(i,34);
   float speed=19+27*A;
   if(i%7==0)speed*=.55f;
   float out=1.19f+speed*(1-expf(-x*1.42));
   float high=1f+x*(5.01f+lift*24.32f)-7.6f*x*x;
   if(high<.05f)continue;
   float z=cs(a-angle);
   float visible=ease(-.28f,.45f,z)+.72f*(1-ease(-.28f,.45f,z))*ease(cap*.8f,cap+.4f,out*abs(sn(a-angle)));
   visible*=ease(.42f,2f,high)*ease(.28f,.36f,x+.25f);
   if(visible<=.0f)continue;
   float S=.086f+hash(i,36)*.218f;
   Vector3f p=polar(out,a,high);
   float camera=ease(6,17,new Vector3f(p).sub(eye).length());visible*=camera;
   float cold=ease(.65f,2.74f,x);
   boolean dark=i%6==0;
   if(!dark){
    float b=visible*(1.55f-1.5f*cold)*(.8f+.2f*sn(i+t*14));
    float tail=(.06f+.17f*A)*(1-cold);
    Vector3f next=p,hot=i%5==0?acid:i%4==0?flash:i%3==0?flame:gold;
    for(int j=1;j<=5;j++){
     float xx=max(0,x-tail*j/5),w=(1-j*.2f);
     float h=1f+xx*(5.01f+lift*24.32f)-7.6f*xx*xx;
     Vector3f q=polar(1.19f+speed*(1-expf(-xx*1.42)),a,h);
     line(next,q,S*(w+.21f),S*w,hot,b*(w+.2f));
     if(i%4==0)line(next,q,1.64f*S,1.6f*S,hot,b*(w+.12f)*.14f);
     next=q;
    }
    glow(p,S*2.4f,hot,1.6f*b);
   }else if(visible>.32f){
    float size=S*(1.82f-.96f*cold)*camera;
    mark(p,size,size*.83f,A*9+x*(3+i%7),mix(v(.022f,.016f,.008f),flame,.38f*(1-cold)*lift),.73f,3);
   }
  }
  // Rolling pressure collar, branching discharges and secondary incandescent dust.
  if(u>.56f&&u<4.74f){
   for(int m=0;m<3;m++){
    float s=u-.63f-m*.51f;
    float z=ease(.08f,.57f,s)*(1-ease(.8f,2.91f,s));
    if(z<=0)continue;
    float radius=(6.81f+5.1f*s)*(1-m*.11f);
    float elev=height*(.49f-m*.061f)-.54f*s;
    for(int layer=0;layer<4;layer++){
     Vector3f prev=null;
     for(int j=0;j<=146;j++){
      float a=j*TAU/146f;
      float n=sn(a*3+s*3)+.52f*cs(a*7+s*4.66f)+.19f*sn(a*18+u+layer);
      float r=radius+n*.33f-layer*.357f;
      float y=elev+.28f*n+.18f*sn(a*8+s*7)+layer*.33f;
      Vector3f p=polar(r,a,y);
      float amp=clamp(.49f+.27f*n+.18f*cs(layer+a*13+t*3.4));
      float v=max(ease(-.25f,.21f,cs(a-angle)),ease(6.3f,10.5f,r*abs(sn(a-angle))));
      if(prev!=null){
       Vector3f col=m==0?v(.88f,1.21f,.69f):v(.67f,.86f,.21f);
       line(prev,p,.88f,.88f,col,amp*v*z*.255f);
       if(layer==0)line(prev,p,.17f,.17f,col,amp*v*z*.71f);
      }
      prev=p;
     }
    }
   }
  }
  for(int i=0;i<41;i++){
   float s=u-.53f-hash(i,38)*4.35f;
   if(s<0||s>.38f)continue;
   float f=ease(.0f,.036f,s)*(1-ease(.098f,.38f,s))*(.62f+.38f*cs(s*69+i));
   float a=hash(i,43)*TAU;
   float v=cs(a-angle);
   if(v<-.18f)continue;
   float elev=(height-.19f*cap)*(.78f+.23f*hash(i,44));
   Vector3f A=polar(cap*(.42f+.51f*hash(i,42)),a,elev);
   Vector3f B=polar(12f+hash(i,40)*23.8f,a+hash(i,39)-.5f,1.3f);
   float r=i*5f;
   Vector3f p=A;
   for(int k=1;k<=31;k++){
    float m=k/31f,w=sn(m*3.14159f);
    int key=i*361+k;
    float nudge=hash(key,5)-.5f+.16f*sn(s*48f+k);
    Vector3f n=mix(A,B,m).add(w*(1.32f*sn(m*15+r)+nudge*2.5f),w*(hash(key,1)-.5f)*1.5f,w*(cs(r+m*9)+(hash(key,0)-.5f)*1.9f));
    line(p,n,.112f,.096f,flash,f*2.3f);
    line(p,n,.51f,.46f,acid,f*.34f);
    if(k%7==3){
     Vector3f side=new Vector3f(n).add(2.45f*sn(r+k),-2.51f,2.93f*cs(r+k));
     Vector3f fork=mix(n,side,.54f).add(.65f*sn(k*3.22f+i),.18f,.5f*cs(k*12f+i));
     line(n,fork,.084f,.047f,acid,f*1.38f);line(fork,side,.047f,.01f,acid,f*.98f);
    }
    p=n;
   }
   glow(B,3.83f,acid,.87f*f);glow(A,4.76f,acid,.67f*f);
  }
  for(int i=0;i<1150;i+=detail){
   float s=u-.23f-hash(i,51)*4.83f;
   if(s<0||s>4.63f)continue;
   float a=TAU*hash(i,53)+s*(.16f+.1f*hash(i,54)),b=hash(i,52);
   float z=cs(a-angle);
   float l=hash(i,55);
   float x=2.1f+s*(3f+9f*hash(i,56))+b*5.02f;
   float r=6.4f+hash(i,57)*22+s*(1.8f+hash(i,58)*1.9f)+.3f*sn(s+i);
   if(z<0&&abs(sn(a-angle))*r<cap)continue;
   float h=(i%4==0?height*.64f+s*(2.4f+l*3.2f):x);
   float k=ease(.0f,.43f,s)*(1-ease(2.04f,4.63f,s))*(1-ease(5.47f,8.33f,u));
   Vector3f P=polar(r,a,h);
   Vector3f col=i%5==3?flame:i%5==1?flash:i%5==2?gold:acid;
   float size=.03f+.11f*b*b;
   float intensity=k*(.71f+.29f*sn(i+t*9.6f))*1.23f;
   if(i%8==0)glow(P,size*4,col,1.1f*intensity);
   mark(P,size,size*1.48f,cs(i+s),col,1.62f*intensity,7);
  }
 }


 static Vector3f spin(float a,float r,float h){
  Vector3f p=polar(r,a,h);p.y+=p.z*.078f-p.x*.134f;return p;
 }
 static float spread(float u){return 2.35f+35.8f*(1-expf(-1.53f*u))+u*2.36f;}
 static void galaxy(float u){
  float h=2.15f+(1-expf(-2.7f*u))*9.05f+sn(u*1.9f)*1.1f;
  float r=spread(u);
  float cam=(float)atan2(eye.z,eye.x);
  ripples(u,h);
  float spin=1.66f*(1-expf(-u*.62f))+.164f*u;
  float fade=1-ease(4.6f,7.39f,u);
  // Radial rays burst from the nova; streaks stay in 3D and turn into stars.
  if(u<3.7f)for(int i=0;i<429;i+=detail){
   float theta=TAU*hash(i,65),mass=hash(i,62);
   float s=u-hash(i,61)*.35f;
   if(s<0)continue;
   float tall=hash(i,60);
   float life=1-ease(.42f+.88f*mass,1.82f+1.6f*mass,s);
   float yy=(tall-.17f)*(i%5==1?52f:23f);
   float rr=(12f+44f*hash(i,63))*(1-.63f*abs(yy/49f));
   float f=1-expf(-1.77f*s);
   float w=hash(i,68);
   float intensity=life*(.43f+.58f*w);
   float angle=theta+.43f*f;
   Vector3f p=spin(angle,rr*f,2.2f+(5+yy)*f+s*1.71f-s*s*2.2f);
   if(p.y<.2f)continue;
   intensity*=.86f*ease(.0f,2f,p.y)*ease(4.1f,16,p.distance(eye));
   Vector3f col=cold(i);
   float size=(.18f+.83f*mass*mass)*intensity;
   if(i%6==0||i%11==4)gleam(p,.65f+size*2.06f,whiten(col,.53f),1.05f*intensity,-.24f+.14f*sn(i*7));
   else glow(p,size*.97f,col,intensity*1.82f);
   Vector3f last=p;
   for(int j=1;j<=6;j++){
    float m=1-j/6f,x=max(s-(.112f+.44f*w)*(1-m),0);
    float w0=1-expf(-1.77f*x);
    Vector3f end=spin(theta+.43f*w0,rr*w0,2.2f+(5+yy)*w0+x*1.71f-x*x*2.2f);
    float diam=(.103f+.38f*mass*mass)*(m+.15f);
    line(last,end,diam,diam*.91f,col,(.58f+m*.73f)*intensity*.89f);
    if(i%8==0)line(last,end,diam*2.51f,diam*2.1f,col,intensity*.29f);
    last=end;
   }
  }
  // Expanding granulated nebula. Each flash follows the same angular phase as its gas knot.
  for(int i=0;i<2850;i+=detail){
   float A=hash(i,82),B=hash(i,83),C=hash(i,84),D=hash(i,85);
   float m=hash(i,81);
   float age=u-.34f*m-.24f*D;
   if(age<=0)continue;
   float fadeout=1-ease(2.8f+C*1.31f,5.14f+C*2.31f,age);
   float grow=ease(0,.26f,age);
   float v=.29f+(.94f*A+.12f*B)*.81f;
   float arm=i%3*TAU/3f;
   float theta=i%3==2?C*TAU+1.33f*v-1.16f*spin:arm+(D*.45f+C*.84f-.62f)*1.87f+v*2.83f-spin*.88f;
   float radius=spread(age)*v;
   float lift=(i%5==2?-3.1f:1.5f)+(B-.49f)*(.92f*radius+7f)+2.6f*sn(theta*3+age-5*v);
   float y=h+lift*(1-expf(-age*3.18f))+2f*sn(1.6f*u+A*18)-.35f*age*age;
   Vector3f p=spin(theta,radius,y);
   float shimmer=sqr(.5f+.5f*cs(4.43f*C+u*(2.77f+B*5.93f)+i));
   float f=grow*fadeout*fade*(.51f+.48f*ease(.3f,2.2f,u))*ease(.01f,2.4f,p.y)*ease(6,21,p.distance(eye));
   if(f<.001)continue;
   Vector3f c=cold(i);
   float chance=hash(i,87);
   float size=.031f+.108f*sqr(m)+shimmer*.034f;
   if(chance>.938f){
    float q=(.62f+1.69f*m)*(.7f+.36f*shimmer);
    gleam(p,q,whiten(c,.48f),(.29f+shimmer*1.1f)*f,.1f*cs(t+m*44)-.24f);
    glow(p,q*.85f,c,f*.66f);
   }else if(chance>.79f)glow(p,.261f+.63f*m,c,(.19f+shimmer*1.64f)*f);
   else mark(p,size,size,.78f+age*.6f,c,(1.27f+shimmer*3.1f)*f,7);
  }
  // Delayed secondary detonations across the field, in outward rings with jittered timing.
  for(int i=0;i<22;i++){
   float a=TAU*(i*.381966f+.1f*hash(i,91)),f=hash(i,92),k=hash(i,94);
   float hold=.81f+.36f*k;
   float radius=17+f*29f;
   float s=u-(.89f+f*2.61f+hash(i,95)*.73f);
   if(s<-.62f||s>2.5f)continue;
   Vector3f p=polar(radius,a,1.4f+(i%4==0?12f:5.25f)*k);
   Vector3f col=cold(i);
   if(s<0){
    float b=ease(-.58f,-.063f,s);
    float d=1-b;
    Vector3f last=null;
    for(int j=0;j<12;j++){
     float m=d+.038f*j;
     Vector3f n=polar(radius*(1-m),a+.425f*m,p.y+(h-p.y)*m+9.4f*sn(m*3.14f));
     if(last!=null)line(last,n,.31f-j*.02f,.29f-j*.02f,col,b*(1.f-j/12f));
     else gleam(n,1.28f+.95f*k,pearl,b,-.28f);
     last=n;
    }
   }else{
    float age=s/hold;
    float amp=expf(-age*2.92f)*ease(5,18,p.distance(eye));
    float rel=1-expf(-s*9.1);
    float size=(4.39f+k*6.21f)*(.76f+.58f*rel);
    gleam(p,size,pearl,1.91f*amp,-.22f);
    glow(p,size,col,1.92f*amp);
    mark(p,size*.16f,size*2.3f,.04f,col,amp*1.19f,1);
    for(int j=0;j<29;j++){
     float angle=TAU*hash(i*29+j,90);
     float gain=hash(i*29+j,97);
     float r2=4.1f+gain*8.5f;
     float stepped=(1-expf(-age*2.96f)),ht=-.23f+hash(i*29+j,96)*1.18f;
     Vector3f here=polar(r2*stepped,angle,ht*stepped*12.5f-2.58f*s*s).add(p);
     float prior=max(age-.19f,0f);
     float prev=1-expf(-prior*2.96f);
     Vector3f tail=polar(r2*prev,angle,ht*prev*12.5f-2.58f*s*s).add(p);
     if(here.y<.1f)continue;
     float intensity=1-ease(.18f,1.57f,age);
     line(here,tail,.195f,.043f,col,.86f*intensity);
     if(j%5==2)gleam(here,1.23f,whiten(col,.32f),intensity,-.25f);
     else glow(here,.37f,col,.67f*intensity);
    }
   }
  }
 }
 static Vector3f whiten(Vector3f c,float k){return mix(c,pearl,k);}

 static void ripples(float u,float lift){
  for(int i=0;i<23;i++){
   float c=hash(i,150);
   float s=u-(.16f+c*.48f+(i%4==1?1.34f:i%4==2?.7f:0f));
   if(s<0||s>3.16f)continue;
   float a=TAU*(i*.381966f+.09f*hash(i,149));
   float height=hash(i,151);
   float reach=32+hash(i,152)*21;
   float strength=ease(.0f,.22f,s)*(1-ease(.67f,2.45f+c*.69f,s));
   float width=.26f+hash(i,145)*.64f;
   float twist=i%4==0?-.6f:1;
   float d=1-expf(-s*1.7f);
   float trail=.812f+.22f*hash(i,142);
   Vector3f prior=null;
   float lastwidth=0;
   for(int j=0;j<=43;j++){
    float q=j/43f;
    float advance=d-trail*q;
    if(advance<=0)break;
    float a1=a+twist*(1.32f*advance*advance+.76f*s-.6f*d);
    float y=lift*(1-advance)+advance*(2.8f+height*12f)+sn(3.14159265*advance)*(height-.4f)*29f;
    float r=reach*advance;
    float amp=strength*(1-q)*ease(4,16,r);
    Vector3f p=spin(a1,r,y);
    float size=width*(.26f+sn(3.14159265*sqrt(q)))*(1-.41f*q);
    Vector3f col=cold(i);
    float z=amp*ease(5,17,p.distance(eye));
    if(prior==null){gleam(p,2.46f,col,amp*1.24f,-.27f);glow(p,2.94f,col,amp*.64f);}
    else{
     line(prior,p,lastwidth,size,col,.75f*z);
     line(prior,p,lastwidth*.28f,size*.28f,whiten(col,.49f),1.04f*z);
     line(prior,p,lastwidth*3.04f,size*3.04f,col,.151f*z);
    }
    lastwidth=size;prior=p;
   }
  }
 }


 static float rndK(int k){return hash(k,117);}
 static void dragonFire(){
  
  float v=ease(1.734f,1.86f,t);
  float hot=ease(1.956f,2.08f,t);
  float reach=ease(1.74f,2.04f,t);
  if(t<1.67f)return;
  Vector3f A=new Vector3f(tip).fma(-.64f,look),B=mix(A,target,reach),D=new Vector3f(B).sub(A).add(.00003f,0,0).normalize();
  Vector3f Z=new Vector3f(D).cross(abs(D.y)>.999f?X:UP).normalize(),Y=new Vector3f(Z).cross(D).normalize();
  if(v>.003f){
   glow(A,3.6f,red,.38f*v);
   float peak=pulse((t-1.79f)*11)+.63f*pulse((t-4.113f)*12);
   gleam(A,8f,blaze,peak*.92f,.29f);
   glow(A,11,red,peak*.49f);
   float amp=v*reach;
   for(int i=0;i<24;i+=2){
    float r=hash(i,220),s=hash(i,250),a=hash(i,260),f=hash(i,265);
    float progress=frac(.83f*t+1.23f*r+.43f*s);
    Vector3f p=A;
    boolean ca=i%5==0;
    for(int j=0;j<=55;j++){
     float q=j/55f,grad=.44f+3.15f*q;
     float angle=TAU*r+q*(a*7.9f+7.2f)-t*(13+6.2f*s)+.38f*sn(t*6+q*23+i);
     float radius=(.37f+.8f*f)*grad*sn(q*2.13f+.22f)*(.81f+.15f*cs(q*23-t*26+a*3)+.17f*cs(q*32+f*7.3f-21*t));
     Vector3f n=mix(A,B,q).fma(radius*cs(angle),Z).fma(radius*sn(angle),Y);
     float k=amp*wave(.0f,.16f,.93f,1,q);
     float w=k*(ca?.41f:.16f)*(.41f+.8f*q+.44f*s);
     if(j>0){
      float energy=pulse((q-progress)*6.46f);
      if(!ca&&i%2==0&&k>.1f)strand(p,n,w*3.6f,w*3.71f,new Vector3f(ash).mul(k),5);
      line(p,n,w,w,i%8==0?blaze:red,k*(.24f+1.21f*energy)*(.49f+.68f*f));
      if(i%3==0)line(p,n,.148f*w,.153f*w,blaze,k*(.49f+.92f*energy));
     }
     p=n;
    }
   }
   for(int i=0;i<5;i++){
    float off=TAU*i/5;
    Vector3f p=A;
    float r0=.005f;
    for(int j=1;j<=78;j++){
     float f=j/78f,x=3.28f*f-t*3.24f;
     float angle=off+1.74f*x+.29f*sn(x*2.3f+.31f*i);
     float coil=.77f+.172f*sn(11*x+off)+.13f*cs(x*7);
     float length= (.19f+3.17f*f+.77f*zcurve(f))*coil*reach;
     float amp2=amp*wave(.00f,.179f,.89f,1,f),a1=zcurve(f);
     Vector3f n=mix(A,B,f).fma(length*cs(angle),Z).fma(length*sn(angle),Y);
     float w=amp2*(.54f+f*1.48f)*(.84f+.26f*cs(x*6.311f+off));
     if(w+r0>.001f){
      strand(p,n,r0,w,new Vector3f(1,amp2,.43f+.46f*f),8);
     }
     p=n;r0=w;
    }
   }
   for(int i=0;i<621;i+=detail){
    float r=hash(i,35),s=hash(i,63),k=hash(i,126),l=hash(i,249);
    float phase=frac(t*(.61f+1.49f*k)+r);
    float angle=TAU*s+phase*(2+4.5f*r);
    float w=(.44f+phase*4.24f)*(.5f+1.09f*l);
    Vector3f p=mix(A,B,phase).fma(w*sn(angle),Y).fma(w*cs(angle),Z);
    float h=amp*wave(0,.23f,.81f,1,phase);
    
    mote(p,new Vector3f(D).mul(.24f+2.13f*l).fma(.13f*sn(angle),Z),.022f+.079f*s,h*(.41f+.67f*l));
   }
   for(int i=0;i<5;i++){
    float s=frac(i*.20f+t*1.35f);
    Vector3f p=mix(A,B,s);
    float rad=.76f+.76f*zcurve(s)+2.32f*s;
    air(p,Y,Z,rad,.113f+.31f*s,.46f*amp*wave(0,.14f,.28f,.71f,s));
   }
  }
  if(hot>.021f){
   for(int i=0;i<15;i++){
    float seed0=hash(i,808);
    float j=t*(1.4f+seed0)+hash(i,72);
    float u=frac(j),w=(int)floor(j);
    float a=TAU*hash(i,(int)w+783);
    float h=hash(i,(int)w+935),r=hash(i,(int)w+578);
    float k=wave(.0f,.27f,.38f,1,u)*hot;
    Vector3f head=new Vector3f(B);
    Vector3f F=polar((5.1f+r*7.22f)*u,a,(5.61f+6.12f*h)*u);
    Vector3f n=new Vector3f(head).add(F);
    strand(head,n,k*(.67f+r*.86f),.01f,new Vector3f(1,k,.61f),8);
    line(head,n,.33f*k,.013f,blaze,k*1.41f);
   }
   float flash=pulse((t-2.08f)*14)+.86f*pulse((t-4.39f)*11);
   glow(B,8+flash*4,red,hot*.66f);
   gleam(B,7.6f+6.21f*flash,blaze,hot*(.46f+flash),-.19f);
   for(int h=0;h<5;h++){
    float z=frac(t*3.16f+h*.2f),a=hash(h,(int)floor(t*3.16f+h*.2f))*TAU;
    Vector3f n=new Vector3f(B).add(polar(5+6*hash(h,16),a,-.96f));
    rootBolt(B,n,.87f*hot*wave(.0f,.13f,.32f,.84f,z),.08f,h,(int)floor(t*3.16f+h*.2f));
   }
  }
  for(int i=0;i<747;i+=detail){
   float r=hash(i,739),s=hash(i,722),k=hash(i,812);
   float period=.34f+.91f*r;
   float age=frac(t/period+s)*period;
   float when=t-age;
   if(when<1.976f)continue;
   Vector3f p=new Vector3f(target);
   float a=i*2.525f;
   float dist=(1+17*k)*(1-expf(-age*2.3f));
   float y=(3.22f+18*r)*age-12.7f*age*age;
   p.add(polar(dist,a,y));
   if(p.y<0)continue;
   mote(p,polar(.74f*expf(-2.3f*age),a,(1.5f+19*r-22*age)*.048f),.031f+.089f*k,wave(0,.051f,.32f*period,period,age)*(.81f+.94f*s));
  }
  for(int i=0;i<8;i++){
   float age=frac(.99f*t+.125f*i),when=t-age;
   if(when<2.01f)continue;
   Vector3f p=new Vector3f(target);p.y=.194f;
   float r=2.43f+age*16.51f;
   halo(p,v(r,0,0),v(0,0,r),.112f+.26f*age,.97f*wave(.0f,.12f,.23f,.64f,age),red,3,t*3);
  }
 }

 // Live coordinates are relative to the contact, except during an actual projectile flight.
 private static Vector3f normal(Vector3f axis){
  return new Vector3f(axis).cross(abs(axis.y)>.98f?X:UP).normalize();
 }
 private static Vector3f tint(int kind){return kind==STAR?ocean:kind==RADIUM?acid:red;}
 private static void ring(Vector3f p,Vector3f u,Vector3f v,float r,float width,Vector3f col,float bright,float tilt){
  Vector3f prev=null;
  for(int n=0;n<=36;n++){
   float a=TAU*n/36+tilt;
   var next=new Vector3f(p).fma(r*sn(a),u).fma(r*cs(a),v);
   if(prev!=null)line(prev,next,width,width,col,bright*(.69f+.31f*sn(a*3-tilt)));
   prev=next;
  }
 }
 static void beam(int kind,int stage,Vector3f mouth,float age,boolean complex){
  target.zero(); tip.set(mouth);
  if(tip.lengthSquared()<.006f)return;
  look.set(tip).negate().normalize();
  var u=normal(look);var v=new Vector3f(u).cross(look);
  float scale=.23f+stage*.154f;
  if(kind==ABYSS){
   t=age+1.96f;
   if(!complex){
    line(tip,target,.72f,1.77f,dark,1);
    line(tip,target,.43f,1.03f,red,1.5f);
    line(tip,target,.16f,.34f,sun,2);
   }
   dragonFire();
   line(tip,target,.156f,.31f,sun,1.52f);
   for(int i=0;i<13;i++){
    float k=(i+.4f)/13, blink=ease(.07f,.53f,age+.23f-k*.46f);
    float a=i*2.39996f+.07f*t;
    Vector3f at=mix(tip,target,k).fma((6+3*hash(i,4))*sn(a),u).fma(7.6f+3.7f*cs(a),v);
    float size=1.32f+1.16f*hash(i,30);
    mark(at,1.47f*size,.883f*size,.25f*cs(i*31),v(blink,.38f+.25f*cs(i+2*t),pulse((age-.3f-k*.43f)*9)),1,260+i);
   }
   return;
  }
  t=age;
  if(kind==STAR){
   line(tip,ZERO,.68f*scale,.83f*scale,royal,.64f);
   line(tip,ZERO,.36f*scale,.46f*scale,ice,1.2f);
   line(tip,ZERO,.112f*scale,.15f*scale,pearl,1.81f);
   for(int arm=0;arm<3;arm++){
    var last=tip;
    for(int i=1;i<=60;i++){
     float k=i/60f,theta=k*12-9*t+TAU*arm/3,r=scale*(.48f+.88f*sn(k*PI))*ease(0,.12f,k)*ease(1,.91f,k);
     var point=mix(tip,target,k).fma(r*sn(theta),u).fma(r*cs(theta),v);
     line(last,point,.083f*scale,.09f*scale,arm==0?lilac:arm==1?ocean:pearl,1.15f);
     last=point;
    }
   }
   for(int i=0;i<62;i++){
    float q=frac(hash(i,32)+t*1.36f),a=t*5+i*9;
    Vector3f pos=mix(tip,ZERO,q).fma(scale*1.88f*sn(a),u).fma(scale*1.88f*cs(a),v);
    line(pos,new Vector3f(pos).fma(-scale*(.22f+.87f*hash(i,5)),look),.054f*scale,.01f,cold(i),.83f);
    if(i%5==0)gleam(pos,scale*.48f,pearl,1,a);
   }
   for(int i=0;i<4;i++)ring(mix(tip,target,frac(t*1.42f+i*.25f)),u,v,1.29f*scale,.066f*scale,ice,.86f,t*6+i);
   gleam(ZERO,2.7f*scale,pearl,1.47f,t*.18f);glow(ZERO,3.37f*scale,ice,.98f);
  }else{
   for(int i=0;i<3;i++){
    float f=frac(t/.915f+i/3f)*.915f,progress=min(1,f/.43f);
    var at=mix(tip,ZERO,progress);
    if(f>.43f){
     float a=(f-.43f)/.485f;
     ring(at,u,v,(1+3.1f*a)*scale,.177f*scale,acid,1-a,t*3);
     glow(at,(.98f+3.74f*a)*scale,emerald,1-a);continue;
    }
    for(int j=0;j<5;j++){
     var prev=at;
     for(int k=1;k<=9;k++){
      float q=max(0,progress-k*.031f),a=q*19+j*2.2f-t*17;
      var p=mix(tip,ZERO,q).fma(q*scale*sn(a)*j*.4f,u).fma(q*scale*.67f*cs(a),v);
      line(prev,p,.08f*scale,.05f*scale,j==1?lilac:acid,.9f);
      prev=p;
     }
    }
    float r=(.41f+1.37f*progress)*scale;
    for(int j=0;j<3;j++)ring(new Vector3f(at).fma(-j*.18f,look),u,v,r+j*.18f*scale,(j==0?.162f:.075f)*scale,j==1?flash:acid,.96f,t*5);
    glow(at,r*1.5f,acid,.84f);gleam(at,scale,flash,1,t);
   }
  }
  glow(tip,1.61f*scale,tint(kind),.95f);
 }
 static void seedShot(int kind,int stage,Vector3f direction,float power,boolean flight){
  if(direction.lengthSquared()<.001f)direction.set(0,0,1);
  direction.normalize();
  var u=normal(direction);var v=new Vector3f(direction).cross(u);
  float s=(.13f+.158f*stage)*power*(stage<5?1:kind==ABYSS?2.2f:1.47f);
  var tone=tint(kind);
  if(flight){
   for(int j=0;j<4;j++){
    var prev=ZERO;
    for(int i=1;i<=22;i++){
     float k=i/22f,angle=k*12+j*1.57f-t*11;
     var next=new Vector3f(direction).mul(-k*(3+s*5)).fma(s*sn(angle)*(1-k),u).fma(s*cs(angle)*(1-k),v);
     line(prev,next,s*.18f*(1-k),s*.16f*(1-k),j==1?kind==STAR?lilac:kind==RADIUM?flash:sun:tone,.81f);
     prev=next;
    }
   }
  }
  if(kind==ABYSS){
   glow(ZERO,s*3.81f,red,.51f);mark(ZERO,s*1.26f,s*1.26f,0,ZERO,1,9);
   ring(ZERO,rt,up,s*.94f,.09f*s,red,2.21f,t*7);
   mark(ZERO,s*1.03f,s*.58f,-.24f,v(1,.83f,.2f),1,404);
  }else{
   glow(ZERO,s*2.42f,tone,1.31f);gleam(ZERO,s*1.42f,kind==STAR?pearl:flash,1.62f,t*.48f);
  }
  for(int i=0;i<3;i++){
   Vector3f slant=new Vector3f(v).mul(cs(t+i)).fma(sn(t+i),direction);
   ring(ZERO,u,slant,s*(1.28f+.16f*i),s*.073f,tone,1.33f,t*6+i);
  }
  for(int i=0;i<39;i++){
   float k=frac(t*.93f+hash(i,4)),a=i*2.4f+k*3;
   var p=polar((1-k)*s*3,a,s*sn(i*7.6f)*(1-k)*2);
   line(p,new Vector3f(p).mul(.78f),.055f*s,.013f,tone,k);
  }
 }
 static void impact(int kind,int stage,float age,boolean air,boolean volume){
  hit=age;airTarget=air;
  if(kind==ABYSS){
   t=arrival+age;
   float k=ease(2.57f,3.37f,age);
   ball.set(0,5.6f+11.27f*(1-expf(-age*2.9))-4.86f*k+.24f*sn(4.3f*age),0);
   light=(1+3.3f*(1-expf(-age*2.13))+.27f*ease(.16f,1.72f,age))*(1-.985f*k)*(1-ease(3.45f,3.7f,age));
   if(hit<3.27f){gaze(1,false);gaze(1,true);}
   if(!volume && age<3.48f){
    float r=light*3.41f;
    glow(ball,3.4f*r,red,.51f);
    mark(ball,r*1.39f,r*1.39f,0,ZERO,1,9);
    ring(ball,rt,up,r,.57f,blaze,1.94f,t);
   }
   if(!volume && age>3.7f)glow(ball,18+max(0,age-3.72f)*24,red,2.5f*wave(3.72f,3.83f,4.06f,5.12f,age));
   inflow();blastFront(hit-wake);torn(hit-wake);
   return;
  }
  t=age+3.8f;
  float u=age-.129f;
  if(stage==5 && u>0){
   if(kind==RADIUM)atom(u);else galaxy(u);
  }
  float r=stage==5?12f:2+stage;
  if(stage<5 || !volume){
    float w=wave(0,.105f,.22f,1.13f,age);
    glow(ZERO,r*1.55f,tint(kind),w*1.29f);gleam(ZERO,r*.81f,kind==STAR?pearl:flash,w*1.84f,t*.34f);
    ring(ZERO,X,v(0,0,1),r*(1-expf(-age*3.24f)),.25f,tint(kind),w,t*3);
  }
  if(kind==STAR){
   for(int i=0;i<(stage==5?6:2);i++){
    float dt=age-(12+8*i)*.05f;
    if(dt<-.57f||dt>.45f)continue;
    Vector3f dest=polar((stage==5?4.6f:1.5f)+.64f*i,i*2.39996f,.45f);
    Vector3f path=v(-.39f,1,.2f);
    Vector3f comet=new Vector3f(dest).fma(max(0,-dt)*49,path);
    line(comet,new Vector3f(comet).fma(11,path),.37f,.004f,ice,ease(.25f,0,dt));
    gleam(comet,1.54f,pearl,ease(.37f,0,dt),.23f);
    if(dt>0)ring(dest,X,v(0,0,1),dt*8,.112f,ocean,1-dt/.45f,t*2);
   }
  }else{
   float strength=ease(stage==5?5.35f:3.31f,1,age);
   for(int j=0;j<3;j++){
    float k=frac(age/.75f+.33f*j);
    ring(v(0,.15f+.3f*k,0),X,v(0,0,1),r*(.29f+.6f*k),.08f,acid,strength*(1-k),t*1.71f+j);
   }
   for(int i=0;i<100;i++){
    float k=frac(.41f*age+hash(i,52));
    var p=polar(r*.91f*hash(i,35),i*2.4f,r*.52f*k);
    mark(p,.094f,.174f,k*5,acid,strength*(1-k),7);
   }
  }
 }
}
