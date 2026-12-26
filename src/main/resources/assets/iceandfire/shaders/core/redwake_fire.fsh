#version 150
// Redwake XIX, Last Sky. The original rust and coals ramps, falling
// threads and ragged shock edge are evaluated in local flame coordinates.
in vec2 local;
in float strength;
flat in int layer;
flat in float T;
out vec4 fragColor;
float sat(float k){return clamp(k,0.,1.);}
float ease(float a,float b,float x){float u=sat((x-a)/(b-a));return u*u*(3.-2.*u);}
float ns(vec2 p){
 vec3 p3=fract(p.xyx*vec3(.1031,.103,.0973));p3+=dot(p3,p3.yzx+33.33);return fract((p3.x+p3.y)*p3.z);
}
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
vec3 coals(float u){return vec3(1.42*u,.04*u+.26*u*u,.05*u+.15*u*u*u);}
vec3 rust(float u){return vec3(1.16*u,.012*u+.091*u*u,.018*u+.069*u*u*u);}

float ridge(float d,float width){
    return spike(abs(d)/max(width,.42*fwidth(d)));
}

vec4 torrent(vec2 p) {
    float u=p.x;
    float side=p.y;
    float t=T;
    // The advected field is in muzzle units. Changing targets does not
    // stretch a captured frame over the new length of the stream.
    vec2 q=vec2(u-t*1.54,side);
    float crest=sin(3.78*q.x+.51*sin(4.0*side+3.1*t));
    float zen=cloud(q*vec2(1.38,2.23)+vec2(-.21*t,.32*t));
    float turbulence=cloud(q*vec2(2.75,5.2)+vec2(.63*zen-.43*t,-1.26*zen-.24*t));
    float roll=.085*crest+.16*(zen-.5);
    vec2 field=vec2(q.x+.28*(turbulence-.5),side-.21*(zen-.5)+roll*.38);
    float fume=cloud(field*vec2(5.6,9.3)+vec2(1.2*turbulence+.71*t,.62*zen-.63*t));
    float thread=cloud(field*vec2(2.3,19.0)+vec2(-.69*t,2.6*turbulence+.27*t));
    float grit=smoothN(field*vec2(10.,41.)+vec2(-1.24*t,2.7*thread+4.*fume));
    float spoke=pow(sat(1.84*(thread-.247)),3.);
    float spikes=.36*spoke+.72*pow(grit,4.);
    float power=ease(.04,.95,u);
    float r=abs(side+.063*(turbulence-.5)+.061*sin(t*5.8-u*4.1));
    // Unroll the pressure wall of 'hunger' onto the two sides of the jet.
    float wall=.54+roll+.22*(turbulence-.5);
    float front=wall*(.68+.32*zen+.34*spikes+.093*(fume-.56));
    float dist=r-front;
    float heavy=ease(.082,-.058,dist);
    float scorch=spike(11.6*dist)*(.12+.74*zen+.39*turbulence+.54*fume+.2*spoke);
    float hot=spike(39.*dist);
    float spine=ridge(dist,1./186.);
    float force=spike((r/(wall+.01)-.51)*1.86);
    float flame=pow(sat(1.24*thread+.68*grit-.33),3.)*force;
    float cavity=ease(.072,-.085,r-wall*(.47+.24*(turbulence-.5)+.13*zen+.036*grit));
    float rolloff=ease(.956,.63,abs(side));
    vec3 burn=vec3(.009,.002,.006)+vec3(.218,.008,.009)*turbulence;
    burn+=rust((.27+.73*fume)*spikes*1.74*spike(5.*dist));
    burn+=rust(.941*scorch)*.68;
    burn+=rust(.72*flame+.38*spikes)*(.42+.51*fume);
    burn*=1.-cavity*.81;
    vec3 ink=burn*heavy+rust(.28*scorch+.36*hot+.18*spine);
    ink+=vec3(1.,.71,.53)*spine*(.26+.39*spoke+.20*zen);
    // The bright feed from levy.frag, including the second winding strand.
    float progress=t-u*.102;
    float phase=progress*18.4-u*2.7;
    float knot=.61+.39*sin(phase);
    float axis=side+.086*sin(u*5.7+t*4.)+.19*(turbulence-.5);
    float hotLine=ridge(axis,1./(20.5-6.7*knot));
    float second=ridge(abs(axis)-.26*knot+.056*(fume-.5),1./61.);
    float strand=ridge(axis+.21*sin(phase*.4)+.053*(grit-.5),1./47.);
    float charge=(hotLine*.79+second*.24+strand*.37)*(.69+thread*.6+knot*.61);
    ink+=rust(charge*1.24)+coals((second+.39*hotLine)*spoke*.64);
    ink+=vec3(.8,.47,.39)*ridge(axis,1./157.)*knot*ease(.28,.74,fume);
    // Light follows short cracks in the pressure shadow.
    float fissure=ridge(.22*grit+.52*thread+.26*turbulence-.51,.012);
    ink+=vec3(.61,.016,.027)*fissure*ease(.06,-.3,dist)*ease(.36,.71,fume);
    float seam=ridge(abs(side+roll*.57)-.33+.126*(fume-.5)+.055*crest,1./122.);
    ink+=coals(seam*thread*1.03);
    // Thin patches tear away at the surface, leaving a soft red penumbra.
    float gap=ease(.038,.29,dist);
    float peel=pow(sat(1.89*thread+.65*grit-.85),3.)*gap*power;
    ink+=rust(.46*peel+.17*spike(6.*dist));
    float cover=max(heavy*.98,ease(.34,.21,abs(side)))+.23*peel+.57*spike(8.5*dist);
    return vec4(ink*vec3(.89,.78,.84), sat(cover))*rolloff*strength;
}

vec4 pressure(vec2 p) {
    float r=length(p);
    vec2 eye=p/max(.01,r);
    float t=T;
    float zen=cloud(eye*4.7+vec2(-t*.34,r*5.+t*.17));
    float smoke=cloud(p*vec2(7.,11.)+vec2(zen*2.-t*.14,.88*zen-t*.24));
    float a=cloud(eye*8.7+vec2(-.312*t,r*2.6-1.47*t));
    float b=smoothN(eye*27.+p*5.1+vec2(.38*a,r*5.-t*2.1));
    float spokes=pow(sat(1.84*(a-.247)),3.);
    float waves=.36*spokes+.72*pow(b,4.);
    float front=(.59+.039*sin(9.*t))*(.68+.32*zen+.34*waves+.093*(smoke-.56));
    float d=r-front;
    float hot=spike(39.*d), white=ridge(d,.0058);
    float force=spike((r/.6-.51)*1.86);
    float plume=pow(sat(1.24*a+.68*b-.33),3.)*force;
    float burn=(.27+.73*smoke)*waves*1.74*spike(5.*d);
    float energy=spike(11.6*d)*(.12+.74*zen+.51*smoke+.2*spokes);
    vec3 outcol=rust(.91*energy+.69*hot+.25*white);
    outcol+=rust(.72*plume+waves*.38+burn)*(.42+.51*smoke)*ease(.06,-.08,d);
    outcol+=vec3(1.,.71,.53)*white*(.38+.56*spokes+.28*zen);
    outcol+=rust(.91*spike(8.*r)+.29*spike(21.*abs(p.y)+8.*abs(p.x)));
    float rays=pow(smoothN(eye*124.1+vec2(4.3,r*4.7-t*2.)),3.);
    float voidEdge=front*(.64+.22*(smoke-.46)+.26*(zen-.54)+.18*(a-.5));
    float shadow=ease(.09,-.049,r-voidEdge);
    outcol*=1.-.94*shadow;
    outcol+=rust(.58*rays*spike(d*7.8));
    outcol+=vec3(.62,.017,.023)*ridge(r-voidEdge,.012)*(.13+.51*smoke);
    outcol+=coals(spike(abs(p.y+.016*sin(p.x*9.))*147.+2.31*abs(p.x))*.46);
    outcol+=vec3(.54,.033,.018)*ridge(.68*a+.32*b-.52,.013)*ease(-.1,-.38,d);
    return vec4(outcol,sat(ease(.07,-.02,d)*.96+.41*spike(7.*d)))*ease(.98,.7,r)*strength;
}

vec4 escapeFire(vec2 p,float id) {
    float t=T;
    float u=p.x,z=p.y;
    float seed=id*37.81;
    float flow=u-t*(1.23+.56*fract(seed));
    float noiseA=cloud(vec2(seed+flow*2.11,z*1.72+t*.68));
    float noiseB=cloud(vec2(flow*3.44+1.2*noiseA, z*5.14+seed*.63+.63*t));
    float v=z+.41*(noiseA-.5)+.19*sin(flow*6.27+1.8*noiseB+seed)*u;
    float flare=sin(3.1415926*sat(u));
    float distance=abs(v)-flare*(.44+.27*(noiseA-.45)+.41*(noiseB-.5))*(1.26-.88*u);
    float lit=ridge(distance,.037);
    float rind=ridge(distance,.011);
    float mass=ease(.19,-.04,distance);
    float knot=smoothN(vec2(7.*u-5.4*t,10.*v+seed))*.44+.56*noiseB;
    float glow=spike(distance*8.65);
    float lick=ridge(v+.08*sin(u*6.8+seed+t*4.),.066)*(.23+knot);
    vec3 color=rust(.59*glow+.75*lit+.34*rind+.46*mass*noiseA+.81*lick);
    color+=coals(.79*lit+.48*lick)*knot+vec3(1.,.56,.43)*rind*.51;
    float alpha=mass*(.51+.55*noiseB);
    return vec4(color*vec3(.84,.76,.64),alpha)*strength*ease(.0,.158,u)*ease(.997,.57,u)*ease(.98,.67,abs(z));
}

// The hot ridges of the inclined disk. The core's occultation and the
// near-side light arcs remain in the geometric pass.
vec4 orbitFire(vec2 p) {
    p*=3.99;
    float r=length(p);
    if(r<.85 || r>3.98) return vec4(0.);
    vec2 axis=p/max(.01,r);
    float dt=(T+.41)*1.64;
    vec2 c=turn(dt*(.48+.85*pow(max(.68,r),-1.14))+1.34*sqrt(r+.1))*axis;
    float ruffle=cloud(c*3.50+vec2(-.032*T,r*1.83));
    float rid=r+.287*(ruffle-.5);
    float rings=cloud(vec2(18.*rid-1.87*T,3.58*ruffle+c.x+1.7*c.y));
    float a=cloud(c*(4.13+1.6*r)+vec2(2.7*rid+dt,.27*dt));
    float rolls=.47+.36*sin(rid*22.-T*3.4-6.75*a)+.16*sin(96.*r-18.*a-2.*T);
    float cooling=ease(.92,1.16,rid)*ease(3.89,1.05,r+.23*(ruffle-.67));
    float emb=pow(sat(rings*.7+.35*a+.37*rolls),2.1);
    float burn=cooling*(.11+emb*1.72)*(.56+.57*ruffle)*(.65+1.26*ease(3.8,.97,r));
    burn*=.62+.59*ease(1.66,-2.33,p.x);
    return vec4(rust(burn*.84)+coals(burn*.78)*.61,sat(.57*burn+.34*cooling))*strength;
}

void main() {
    if(layer==16) {
        if(strength<.979 || abs(local.y)>.163) discard;
        fragColor=vec4(0.0);
        return;
    }
    if(strength<.003) discard;
    if(layer==0) fragColor=torrent(local);
    else if(layer==1) fragColor=pressure(local);
    else if(layer==12) fragColor=orbitFire(local);
    else fragColor=escapeFire(local,float(layer));
}
