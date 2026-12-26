#version 150
in vec2 st;
out vec4 color;
uniform sampler2D layer;
vec3 bright(vec2 uv,float lod){
 vec4 v=textureLod(layer,uv,lod);
 return max(v.rgb-vec3(v.a*.2),vec3(.0));
}
void main(){
 vec4 f=textureLod(layer,st,0.);
 vec3 bloom=bright(st,1.4)*.11+bright(st,2.2)*.16+bright(st,3.3)*.145+bright(st,4.)*.116;
 vec3 gain=f.rgb+bloom*.50*clamp(max(f.r,max(f.g,f.b))*2.9+.21,0.,1.);
 color=vec4(gain*vec3(.93,.98,1.),f.a);
}
