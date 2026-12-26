#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
out vec2 local;
out float strength;
flat out int layer;
flat out float T;

void main() {
    vec3 bytes=floor(Color.rgb*255.0+.5);
    T=dot(bytes,vec3(256.0,1.0,1.0/256.0));
    layer=int(floor(UV0.y*.25+.5));
    strength=Color.a;
    local=UV0-vec2(0.0,float(layer)*4.0);
    gl_Position=ProjMat*ModelViewMat*vec4(Position,1.0);
}
