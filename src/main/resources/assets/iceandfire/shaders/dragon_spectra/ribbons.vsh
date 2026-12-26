#version 150
uniform mat4 mVP;

in vec3 pos;
in vec3 tint;
in vec2 uv;
in float kind;
out vec3 localPos;
out vec2 st;
out vec3 radiance;
flat out int mode;
void main(){
 gl_Position=mVP*vec4(pos,1.);
 localPos=pos;st=uv;radiance=tint;mode=int(kind+.5);
}
