package com.iafenvoy.iceandfire.render.entity;

import net.minecraft.util.Mth;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Redwake. Positions in the Y-up / Z-forward bind frame. Uses the same mesh
 * emitter for the charging sphere and the entity after release. No world state,
 * damage events, random global state, frame cache or screen-space passes.
 */
public final class RedwakeEffects {
    @FunctionalInterface
    public interface Sink {
        void vertex(float x, float y, float z, int argb);
    }

    private final Vector3f right, up, front, lift;
    private final Vector3f a = new Vector3f(), b = new Vector3f(), c = new Vector3f();
    private final Vector3f d = new Vector3f(), n = new Vector3f();
    private final Vector3f anchor = new Vector3f(), tangent = new Vector3f();
    private final Vector3f skullRight = new Vector3f(), skullUp = new Vector3f(), forward = new Vector3f();
    private final boolean far;
    private Sink out;

    public RedwakeEffects(Vector3fc right, Vector3fc up, Vector3fc towardEye, Vector3fc worldUp, boolean distant) {
        this.right = new Vector3f(right).normalize();
        this.up = new Vector3f(up).normalize();
        this.front = new Vector3f(towardEye).normalize();
        this.lift = new Vector3f(worldUp).normalize();
        this.far = distant;
    }

    private static float sin(float t) { return Mth.sin(t); }
    private static float cos(float t) { return Mth.cos(t); }
    private static float unit(float value) { return Math.clamp(value, 0f, 1f); }
    private static float hash(int k) {
        k = (k ^ k >>> 16) * 0x7feb352d;
        k = (k ^ k >>> 15) * 0x846ca68b;
        return (k >>> 8) * 0x1.0p-24f;
    }
    private static int color(int rgb, float opacity) {
        return (rgb & 0xffffff) | (int)(unit(opacity)*255f+.5f) << 24;
    }
    private void vertex(Vector3fc p, int col) { out.vertex(p.x(), p.y(), p.z(), col); }
    private void offset(Vector3fc p, Vector3fc axis, float k, int col) {
        out.vertex(p.x()+axis.x()*k,p.y()+axis.y()*k,p.z()+axis.z()*k,col);
    }
    private Vector3f view(Vector3f v, float x, float y, float z) {
        return v.set(right).mul(x).fma(y,up).fma(z,front);
    }
    private void radial(Vector3fc p, float rx, float ry, float t, int col) {
        float x=rx*cos(t), y=ry*sin(t);
        out.vertex(p.x()+right.x*x+up.x*y, p.y()+right.y*x+up.y*y, p.z()+right.z*x+up.z*y, col);
    }
    // A vertex-alpha falloff. Depth tested, with no transparent depth writes.
    private void glow(Vector3fc center, float radius, float height, int rgb, float intensity) {
        if (intensity<.009f) return;
        int segments=far ? 5 : radius<.035f?6:10;
        int strong=color(rgb,intensity);
        for(int i=0;i<segments;i++) {
            vertex(center,strong);
            radial(center,radius,height,i*Mth.TWO_PI/segments,rgb);
            radial(center,radius,height,(i+1)*Mth.TWO_PI/segments,rgb);
            vertex(center,strong);
        }
    }

    private void line(Vector3fc p, Vector3fc q, float start, float end, int col, int next) {
        tangent.set(q).sub(p).cross(front);
        float len=tangent.lengthSquared();
        if (len<1e-13f) return;
        tangent.mul(Mth.invSqrt(len));
        offset(p,tangent, start,col); offset(q,tangent,end,next);
        offset(q,tangent,-end,next); offset(p,tangent,-start,col);
    }

    // A shared axis joins the two edges exactly. Fading the skirts into the scene
    // avoids cracks between consecutive segments, even when the beam bends rapidly.
    private void wisp(Vector3fc p, Vector3fc q, Vector3fc edge, float w0, float w1,
                      int hot0, int hot1, int skirt) {
        offset(p,edge,w0,skirt); offset(q,edge,w1,skirt);
        vertex(q,hot1); vertex(p,hot0);
        vertex(p,hot0); vertex(q,hot1);
        offset(q,edge,-w1,skirt); offset(p,edge,-w0,skirt);
    }

    private void band(float r0, float r1, float z, int inner, int outer, int sides) {
        for(int i=0;i<sides;i++) {
            float s=i*Mth.TWO_PI/sides, t=(i+1)*Mth.TWO_PI/sides;
            view(a,cos(s)*r0,sin(s)*r0,z);
            view(b,cos(s)*r1,sin(s)*r1,z);
            view(c,cos(t)*r1,sin(t)*r1,z);
            view(d,cos(t)*r0,sin(t)*r0,z);
            vertex(a,inner); vertex(b,outer); vertex(c,outer); vertex(d,inner);
        }
    }

    private static float radius(float tick) { return .298f + .005f*sin(.91f*tick); }

    public void starCore(Sink opaque, float tick) {
        out=opaque;
        band(0,radius(tick),0,0xff070309,0xff2c030e,far?24:56);
    }

    /** Project a rotating, inclined annulus. Its back half is actually hidden by the core. */
    private Vector3f orbit(Vector3f v, float r, float t, float tilt, float flatness, float warp) {
        float x=r*cos(t), y=r*sin(t)*flatness+warp;
        // The disk is slightly lensed away from the equator near the event horizon.
        y*=1f+.35f*unit(1.6f-r*2.3f);
        return view(v,x*cos(tilt)-y*sin(tilt),y*cos(tilt)+x*sin(tilt),-r*sin(t)*.952f);
    }

    public void starLight(Sink emissive, float tick) {
        out=emissive;
        float r=radius(tick), tilt=-.213f+.089f*sin(.071f*tick), flatness=.255f+.038f*sin(.063f*tick);
        int seg=far ? 24 : 56;
        band(r*.69f,r,.006f,0x00790004,0xb3c40011,seg);
        band(r,r*2.36f,-.008f,0x9aee001c,0x00c90010,seg);
        band(r,r*1.25f,.009f,0xddff0a21,0x00ff0714,seg);
        band(r*.955f,r*1.018f,.012f,0x00ff170c,0xffffa077,seg);
        band(r*1.018f,r*1.046f,.013f,0xffffefd2,0xe3ff9f81,seg);
        band(r*1.046f,r*1.116f,.014f,0xffff6951,0x00ff0011,seg);
        // The same bent upper arcs as the Last Sky lens, fading behind the throat.
        if(!far) {
            for(int k=0;k<4;k++) {
                float deflect=tilt+.047f*sin(tick*.165f+k);
                for(int j=0;j<=30;j++) {
                    float u=j/30f, angle=deflect+Mth.PI*(.008f+u*.99f);
                    float bend=sin(u*Mth.PI);
                    float orbit=r*(.984f+(.15f+.115f*k+.018f*cos(angle*7+.18f*tick))*bend);
                    view(b,orbit*cos(angle),orbit*sin(angle),-.021f);
                    float alpha=(.59f+.31f*sin(angle*4.7f-.19f*tick+k))*(.09f+.91f*bend);
                    if(j>0) {
                        line(a,b,.012f,.012f,color(0xff0412,alpha*.48f),color(0xff1614,alpha*.4f));
                        line(a,b,.0022f,.0023f,color(0xff9574,alpha),color(0xff6141,alpha));
                    }
                    a.set(b);
                }
            }
        }
        // Broken coils, three densities. The brightest portions follow the inner edge.
        // Broad red wash along the disk, with a hotter circumference at the inner edge.
        for(int i=0;i<(far?12:26);i++) {
            float theta=Mth.TWO_PI*i/(far?12:26);
            float dist=.534f+.074f*cos(4*theta+.15f*tick);
            orbit(a,dist,theta,tilt,flatness,0);
            glow(a,.43f,.24f,0xfa0114,(far?.18f:.11f)*(.95f+.29f*sin(theta*7+.33f*tick)));
        }
        int streams=far ? 13 : 42;
        for(int i=0;i<streams;i++) {
            int seed=(i+71)*169;
            float h=hash(seed+2), e=hash(seed+3);
            int group=i%3;
            float distance=switch(group) {
                case 0 -> .346f+.438f*h;
                case 1 -> .372f+.605f*h;
                default -> .328f+.183f*h;
            };
            float start=hash(seed)*Mth.TWO_PI+tick*(.052f+.069f*(1-h)+group*.032f);
            float span=1.6f+e*3f;
            float jitter=(hash(seed+4)-.5f)*.06f;
            float width=group==0 ? .033f+.023f*e : (group==1 ? .003f+e*.0088f : .0041f+e*.0055f);
            int tint=group==0 ? 0xee021b : (group==1 ? 0xff302d : (i%2==0 ? 0xffecd7 : 0xff9680));
            float brightness=group==0 ? .19f : (group==1 ? .72f : 1.30f);
            int steps=far?10:23;
            float prev=0;
            for(int j=0;j<=steps;j++) {
                float v=(float)j/steps, t=start+span*v;
                float rad=distance*(1.11f-.18f*v+.024f*sin(4*t+i+.15f*tick));
                if(group==2)rad+=.08f;
                orbit(b,rad,t,tilt,flatness,jitter+.009f*sin(3*t+i));
                float amount=sin(Mth.PI*v)*(.79f+.21f*sin(i+.53f*tick+1.38f*j));
                if(j>0) line(a,b,width*(.10f+prev),width*(.10f+amount),
                        color(tint,brightness*prev),color(tint,brightness*amount));
                a.set(b); prev=amount;
            }
        }
        // Orbiting hot dust, and the tiny glints visible in the dark face in Last Sky.
        for(int i=0;i<(far?9:98);i++) {
            float h=hash(57+i), theta=tick*(.03f+.043f*h)+hash(100+i)*Mth.TWO_PI;
            float wide=.007f+.014f*hash(i+37);
            float y=hash(324+i)-.5f;
            if(i%7==3 && !far) {
                float off=.36f+.67f*h;
                orbit(a,off,theta,tilt,flatness,y*.21f);
                glow(a,.18f,.091f,0xff1a04,.33f+.16f*sin(6*theta));
                glow(a,.055f,.027f,0xff2401,.51f);
            } else if(i%4==1) {
                view(a,r*.82f*h*cos(theta),r*.82f*h*sin(theta),.08f);
                glow(a,wide*.73f,wide,0xffbaa4,.56f+.35f*cos(theta*4));
            } else {
                orbit(a,.43f+h*.54f,theta,tilt,flatness,y*.38f);
                orbit(b,.43f+h*.54f,theta+.046f,tilt,flatness,y*.38f);
                if(i%6==0) line(a,b,wide*2.47f,wide*1.35f,0xff0b030b,0xf53e060e);
                else line(a,b,wide,.0005f,0xfaffb976,0x1aff1818);
            }
        }
        view(a,-.11f*r,.02f*r,.099f);
        glow(a,.038f,.003f,0xffc091,.82f);
        glow(a,.003f,.027f,0xffdec0,.95f);
    }
    // Colour cast on nearby teeth while the throat is ejecting a live stream.
    private static int jetReflection(int rgba) {
        int red=rgba>>>16&255, heat=rgba>>>8&255;
        int g=(heat*heat*119)>>16;
        int b=(red*16+heat*59)>>8;
        return (rgba&0xff000000) | ((red*(214+(heat*41>>8))>>8)<<16) | (g<<8) | b;
    }

    /** Distance is measured from the muzzle in the rig, never as a fraction of
     * the target distance. A close obstruction does not create a large blast. */
    static float jetRadius(float distance) {
        return .045f+.039f*unit(distance*2.6f)+Math.min(.284f,.078f*distance);
    }

    /** The body of the jet, its rolling outer flames and the cuts of hot light
     * share the live dragon's ray. Offsets are perpendicular to the aim even
     * when looking straight down the jet. Only released embers drift away. */
    public void stream(Sink emissive, Vector3fc start, Vector3fc end, float seconds, float strength, float scale) {
        if (strength<.012f) return;
        out=emissive;
        forward.set(end).sub(start);
        float length=forward.length();
        if (!(length>.015f)) return;
        forward.div(length);
        if (Math.abs(forward.dot(lift))>.975f) skullRight.set(right).cross(forward);
        else skullRight.set(lift).cross(forward);
        if (skullRight.lengthSquared()<.0001f) skullRight.set(up).cross(forward);
        skullRight.normalize();
        skullUp.set(forward).cross(skullRight).normalize();
        float speed=seconds*6.1f;
        tangent.set(forward).cross(front);
        // Direction to the viewer projected onto a cross section of the cone.
        float side=front.dot(skullRight), top=front.dot(skullUp);
        if(tangent.lengthSquared()<.001f) tangent.set(skullRight);
        else tangent.normalize();
        int strands=far ? 10 : 24;
        int segments=Math.clamp((int)(length*scale*1.76f),10,far ? 17 : 44);
        for(int lane=0;lane<strands;lane++) {
            boolean base=lane==0;
            boolean hot=!base && lane%3==1;
            boolean edge=!base && lane%3==2;
            float seed=lane*5.34f;
            float scatter=base?0f:hot?.13f+.56f*hash(61+lane):edge?.76f+.37f*hash(88+lane):.28f+.46f*hash(41+lane);
            float weight=base ? 1.07f : (hot ? .074f+.22f*hash(21+lane) : edge?.155f+.39f*hash(133+lane):.44f+.42f*hash(73+lane));
            float advect=.86f+.19f*hash(lane+77);
            float bias=hot?.29f+.23f*hash(51+lane):0f;
            float prevW=0f,prevV=0f,prevHeat=0f;
            int prevCol=0;
            for(int j=0;j<=segments;j++) {
                float u=j/(float)segments, l=length*u;
                float wave=l*scale*.86f-speed;
                float p=wave*advect+seed;
                float rise=unit(l*1.48f);
                float pulse=.84f+.12f*sin(wave)+.079f*cos(wave*2.43f);
                float width=jetRadius(l)*pulse;
                float theta=.61f*p+seed+.51f*sin(1.9f*p+lane);
                float turn=.71f+.235f*sin(1.18f*p+lane)+.184f*cos(.82f*p+3.8f);
                float x=.15f*cos(wave*.81f)+scatter*turn*cos(theta);
                float y=.19f*sin(.87f*wave+.51f*cos(wave))+.125f*u+scatter*turn*sin(theta);
                if(edge) {
                    float peel=rise*unit(.46f*cos(1.3f*p+seed)+.49f*sin(.58f*p));
                    y+=.72f*peel;
                    x+=.36f*peel*sin(.73f*p+seed);
                }
                // Each tongue breaks away at its own length. The central current
                // always reaches the last contact supplied by the game.
                float tail=edge?unit((1f-u)*5.5f-.38f+.32f*cos(seed+speed*.68f)):unit((1f-u)*(base?14f:9f));
                float fade=tail*(.49f+.51f*unit(l*4.2f));
                b.set(start).fma(l,forward).fma(width*(x+side*bias),skullRight).fma(width*(y+top*bias),skullUp);
                float energy=base ? .94f : unit(.57f+.23f*cos(p*.66f)+.35f*sin(2.33f*p+seed)+.1f*cos(p*3.91f));
                float v=energy*strength*fade;
                float size=width*weight*(.47f+.53f*energy)*(.22f+.78f*fade);
                int col=base?0x72000d:hot?(energy>.88f?0xff1223:0xe00018):edge?
                        ((lane&1)==0 ? 0x240109 : 0xa90012):((lane&1)==0 ? 0xb5000d : 0x43020d);
                if(!hot && side*x+top*y>.3f) v*=.84f;
                float heat=hot?unit(energy*2.68f-1.40f)*v:0f;
                if(j>0) {
                    int tone=hot?0xb00011:base?0x260109:edge?0x28010d:0x65000c;
                    wisp(a,b,tangent,prevW*1.58f,size*1.58f,color(prevCol,prevV),color(col,v),tone);
                    if(hot && (heat>.009f || prevHeat>.009f)) {
                        int light=lane%2==0?0xff7770:0xff3f34;
                        offset(a,tangent,prevW*.178f,color(light,prevHeat*.93f));
                        offset(b,tangent,size*.178f,color(light,heat*.93f));
                        offset(b,tangent,-size*.178f,color(0xff2729,heat));
                        offset(a,tangent,-prevW*.178f,color(0xff2729,prevHeat));
                    }
                }
                a.set(b);prevW=size;prevCol=col;prevV=v;prevHeat=heat;
            }
        }
    }

    /** Local meshes only. Angles, time and strength are per draw, not global
     * uniforms, so two dragons can overlap without sharing an effect clock. */
    @FunctionalInterface
    public interface FlameSink {
        void vertex(float x, float y, float z, float u, float v, int argb);
    }

    private static int flameKey(float seconds, float energy) {
        return Math.round(unit(energy)*255f)<<24 | (Math.round(seconds*256f)&0xffffff);
    }

    private static void flameVertex(FlameSink sink, Vector3fc pos, Vector3fc axis, float reach,
                                    float u, float v, int key) {
        sink.vertex(pos.x()+reach*axis.x(),pos.y()+reach*axis.y(),pos.z()+reach*axis.z(),u,v,key);
    }

    public void fireSurface(FlameSink sink, Matrix4fc head, Matrix4fc jaw, int stage,
                            Vector3fc start, Vector3fc end, float seconds, float strength, float scale, boolean mask) {
        if (strength < .008f) return;
        if (start!=null && end!=null) fireCone(sink,start,end,seconds,strength,scale,mask);
        if (mask || far) return;
        float[] sockets=MOUTHS[stage<3 ? stage-1 : stage==5 ? 3 : 2];
        float size=stage==1?1.95f:stage==2?1.38f:1f;
        axis(head,skullRight,1,0,0);
        axis(head,forward,0,0,1);
        // Emission follows each hinge; the inner edge stays below the teeth.
        for (int j=1;j<=10;j++) {
            float k=heat(seconds,j);
            float heat=(.15f+.85f*k)*strength*(j>=7?.61f:1f);
            if(heat<.066f) continue;
            socket(anchor,head,jaw,sockets,j);
            float sign=(j&1)==1 ? 1:-1;
            float h=size*(.74f+.37f*k)*(j>=7?.65f:1f);
            float span=(.051f+.019f*k)*h;
            float rise=(.066f+.084f*k)*h;
            float shift=.027f*sin(seconds*4.66f+j*4.133f);
            // Fan upwards, away from the centre and backwards along the jaw.
            tangent.set(skullRight).mul(sign*(.071f+shift)*h).fma(rise,lift).fma(-.064f*h,forward);
            n.set(tangent).cross(front);
            if(n.lengthSquared()<.000001f)n.set(right);
            else n.normalize();
            a.set(anchor).fma(-.22f,tangent);
            b.set(anchor).fma(1.16f,tangent);
            int key=flameKey(seconds,heat);
            float kind=4f*(j+1);
            flameVertex(sink,a,n,-span,0,kind-1,key);
            flameVertex(sink,b,n,-span,1,kind-1,key);
            flameVertex(sink,b,n,span,1,kind+1,key);
            flameVertex(sink,a,n,span,0,kind+1,key);
        }
    }

    private void fireCone(FlameSink sink, Vector3fc start, Vector3fc end, float seconds,
                          float strength, float scale, boolean mask) {
        forward.set(end).sub(start);
        float length=forward.length();
        if (!(length>.015f)) return;
        forward.div(length);
        tangent.set(forward).cross(front);
        if (tangent.lengthSquared()<.0001f) tangent.set(forward).cross(up);
        tangent.normalize();
        skullUp.set(tangent).cross(forward).normalize();
        int segments=Math.clamp((int)(length*scale*3.05f),12,far?25:86);
        // Both passes need bit-identical triangles. Only the fragment mask
        // narrows the solid core. A thinner mesh causes Z fighting at oblique angles.
        float kind=mask?64:0;
        int prevKey=0;
        float prevW=0,prevU=0;
        float frequency=.83f+.082f*Math.min(8f,scale);
        float fade=Math.min(length*.35f,.55f);
        for(int j=0;j<=segments;j++) {
            float l=j*length/segments;
            float u=l*frequency;
            float phase=l*scale*.86f-seconds*6.10f;
            float wave=.98f+.038f*sin(phase)+.017f*cos(phase*2.43f);
            float radius=jetRadius(l)*2.01f*wave;
            float sway=radius*(.056f*sin(phase*.85f)+.021f*cos(phase*1.37f));
            float width=radius;
            b.set(start).fma(l,forward).fma(sway,tangent);
            float alpha=unit((length-l)/fade)*(.72f+.28f*unit(l*5f));
            int key=flameKey(seconds,strength*alpha);
            if (j>0) {
                flameVertex(sink,a,tangent,-prevW,prevU,kind-1,prevKey);
                flameVertex(sink,b,tangent,-width,u,kind-1,key);
                flameVertex(sink,b,tangent,width,u,kind+1,key);
                flameVertex(sink,a,tangent,prevW,prevU,kind+1,prevKey);
            }
            a.set(b);prevU=u;prevW=width;prevKey=key;
        }
        if(mask)return;
        // At a head-on viewing angle the sides collapse to a line. Close the
        // visible end with the irregular fire front from the final attack.
        float view=forward.dot(front);
        float angle=unit((Math.abs(view)-.79f)*5f);
        angle*=angle*(3f-2f*angle);
        if (view<0f) angle*=.49f;
        if(angle>.01f) {
            float radius=jetRadius(length)*1.99f;
            int key=flameKey(seconds,strength*angle);
            a.set(end).fma(-radius,skullUp);
            b.set(end).fma(radius,skullUp);
            flameVertex(sink,a,tangent,-radius,-1,3,key);
            flameVertex(sink,a,tangent, radius,1,3,key);
            flameVertex(sink,b,tangent, radius,1,5,key);
            flameVertex(sink,b,tangent,-radius,-1,5,key);
        }
    }

    /** Only the burning edge of the disk. It lies behind the black sphere,
     * as in Last Sky. The clock is continuous at the launch tick. */
    public void starFire(FlameSink sink, float tick) {
        if(far) return;
        float tilt=-.213f+.089f*sin(.071f*tick);
        float flat=.255f+.038f*sin(.063f*tick);
        float radius=radius(tick)*3.99f;
        view(tangent,cos(tilt),sin(tilt),0);
        view(n,-sin(tilt),cos(tilt),0);
        a.set(n).mul(-radius*flat).fma(-.017f,front);
        b.set(n).mul(radius*flat).fma(-.017f,front);
        int key=flameKey((tick+20)*.05f,.84f);
        flameVertex(sink,a,tangent,-radius,-1,47,key);
        flameVertex(sink,a,tangent, radius,1,47,key);
        flameVertex(sink,b,tangent, radius,1,49,key);
        flameVertex(sink,b,tangent,-radius,-1,49,key);
    }

    // Throat, rear fangs, lower hinges, front fangs and upper palate. Offsets
    // for the large forms were recovered from the original 12 Redwake sockets.
    // Young forms have their own tooth rows and a much wider snout.
    private static final float[][] MOUTHS = {
        {0,.661f,1.189f, .149f,.662f,1.226f, .171f,.655f,1.31f, .159f,.688f,1.249f,
                .152f,.636f,1.40f, .146f,.651f,1.379f, 0,.638f,1.249f},
        {0,.783f,1.232f, .087f,.802f,1.265f, .102f,.784f,1.351f, .089f,.82f,1.284f,
                .093f,.776f,1.446f, .082f,.773f,1.406f, 0,.774f,1.268f},
        {0,.5205f,1.2932f, .0558f,.5151f,1.3122f, .0686f,.5115f,1.3945f, .0648f,.575f,1.3185f,
                .0649f,.5008f,1.4555f, .0641f,.5428f,1.4215f, 0,.5086f,1.3244f},
        {0,.5639f,1.2905f, .0557f,.5586f,1.3095f, .0685f,.555f,1.3917f, .0646f,.6191f,1.3159f,
                .0647f,.5444f,1.4525f, .0640f,.5876f,1.4188f, 0,.5521f,1.3217f}
    };
    private static final float[] DELAYS = {0,.05f,-.06f,.12f,-.018f,.193f,.025f,.378f,.109f,.049f,.226f,.137f};

    private static void socket(Vector3f v, Matrix4fc head, Matrix4fc jaw, float[] points, int j) {
        int o=3*((j+1)/2);
        boolean bottom=j==5 || j==6 || j==9 || j==10;
        (bottom?jaw:head).transformPosition(points[o]*((j&1)==0?-1:1),1.501f-points[o+1],-points[o+2],v);
        v.set(v.x,1.501f-v.y,-v.z);
    }

    private static float heat(float t, int j) {
        float u=t-DELAYS[j], phi=.843f*j+1.617f*(j%2);
        float crest=Math.max(0,sin(7.1f*u+.77f*sin(4.21f*u)));
        if(j==0 || j==11) return unit(.523f+.318f*crest+.112f*sin(10.82f*t+1.37f*sin(4.23f*t))
                +.086f*cos(17.86f*t)+.055f*sin(33.01f*t));
        float w=sin(6.85f*u+phi+1.47f*sin(2.691f*t+.21f*j))+.45f*cos(14.487f*t+phi*.55f)+.19f*sin(24.26f*u);
        float alt=.82f+.35f*sin(4.218f*t+.381f*j)*((j&1)==0?-1:1);
        float power=unit((.462f+.25f*crest+.425f*w)*alt);
        return .06f+.936f*power*power;
    }

    private void axis(Matrix4fc head, Vector3f v, float x, float y, float z) {
        head.transformDirection(x,-y,-z,v);
        v.set(v.x,-v.y,-v.z).normalize();
    }

    public static float jawGap(Matrix4fc head, Matrix4fc jaw) {
        // sin of the local hinge angle, independent of the world pitch or bank.
        float separation = head.m20()*jaw.m10()+head.m21()*jaw.m11()+head.m22()*jaw.m12();
        return unit(separation*5f);
    }

    public void mouth(Sink emissive, Matrix4fc head, Matrix4fc jaw, int stage, float seconds, float strength, boolean exhaling) {
        if (strength<=.002f) return;
        // The same dark red reflection colours the upper and lower flames, including roars.
        out=(x,y,z,rgba) -> emissive.vertex(x,y,z,jetReflection(rgba));
        float[] sockets=MOUTHS[stage<3 ? stage-1 : stage==5 ? 3 : 2];
        float scale=stage==1?1.95f:stage==2?1.38f:1f;
        axis(head,skullRight,1,0,0);
        axis(head,skullUp,0,1,0);
        axis(head,forward,0,0,1);
        socket(c,head,jaw,sockets,0);
        socket(d,head,jaw,sockets,11);
        // Radiance between the jaws, tucked into the cavity rather than on the tip.
        float pulse=strength*(exhaling?1f:.91f)*(.41f+.59f*heat(seconds,0));
        anchor.set(c).lerp(d,.7f).fma(-.020f*scale,skullUp).fma(.024f,forward);
        glow(anchor,.204f*scale,.175f*scale,0xff1401,.51f*pulse);
        glow(anchor,.115f*scale,.085f*scale,0xff1900,.94f*pulse);
        glow(anchor,.045f*scale,.035f*scale,0xff6510,pulse);
        if (far && strength<.15f) return;
        for(int j=1;j<=10;j++) {
            socket(anchor,head,jaw,sockets,j);
            float intensity=(.082f+.918f*heat(seconds,j))*strength*(j>=7?.52f:1);
            float side=j%2==1?1:-1;
            boolean below=j==5 || j==6 || j==9 || j==10;
            float radius=scale*(.046f+.034f*intensity);
            a.set(anchor).fma(.013f*scale*side,skullRight).fma((below?.004f:-.012f)*scale,skullUp);
            glow(a,radius*1.5f,radius*1.46f,0xff1101,.71f*intensity);
            glow(a,radius*.58f,radius*.53f,0xff6501,intensity);
            if (intensity>.2f) {
                a.fma(.032f*scale,front);
                glow(a,.022f*scale,.027f*scale,0xff9f04,intensity);
                glow(a,.012f*scale,.016f*scale,0xffffb1,intensity);
                b.set(a).fma(.014f*scale,skullUp);
                line(a,b,.005f*scale,.0024f*scale,color(0xffd020,intensity),color(0xfff3af,intensity));
            }
            if((j==1 || j==2 || j==5 || j==6) && !far) {
                // A pressure crest on one side, never a symmetric pair of jets.
                float roll=sin(5.74f*seconds+sin(12.19f*seconds)*.47f)*side;
                float bright=unit((roll-.022f)*1.36f)*strength*unit(.55f+heat(seconds,j)*.61f)*(below?.55f:1);
                float size=scale*(.56f+.44f*bright);
                if(bright>.05f) {
                    for(int i=0;i<7;i++) {
                        float u=i/6f, v=seconds*19.4f-3.07f*u;
                        float z=sin(v*1.19f+u*12)*.012f;
                        float offset=.052f+.064f*u+.013f*sin(v+i*.26f);
                        n.set(anchor).fma(side*size*offset,skullRight)
                                .fma((.092f*u*u+.012f*cos(v))*size,lift)
                                .fma((z-.024f*u)*size,forward);
                        float radius2=size*(.046f-.032f*u);
                        glow(n,radius2*1.8f,radius2*2.36f,0xff1902,bright*.62f);
                        n.fma(.016f*size,front);
                        glow(n,radius2*.83f,radius2,0xff8a00,bright);
                        b.set(n).fma(size*(.012f+.022f*u),lift).fma(.011f*size*sin(v),skullRight);
                        line(n,b,radius2*.27f,radius2*.016f,color(0xfff273,bright),color(0xff4500,bright*.25f));
                    }
                }
            }
            if (intensity>.10f && !far && j<7) {
                // A winding filament curls between throat and inner fang.
                a.set(c).fma(-.016f*scale,skullUp);
                for(int step=1;step<=9;step++) {
                    float u=step/9f, ang=seconds*5.2f+j*2.2f+u*6.24f+sin(4.75f*seconds-u*9.7f);
                    b.set(c).lerp(anchor,u).fma(.009f*scale*sin(ang),skullRight)
                            .fma(scale*(.012f*cos(ang)-.016f*(1-u)),skullUp)
                            .fma(.023f*sin(ang+1.73f)*sin(u*Mth.PI),forward);
                    line(a,b,.008f*scale,.006f*scale,color(0xff2a01,intensity*.43f),color(0xff3c00,intensity*.47f));
                    line(a,b,.0025f*scale,.002f*scale,color(0xffcd41,intensity),color(0xff6704,intensity));
                    a.set(b);
                }
            }
            // Nothing in the roar is launched toward a target. Fire peels off laterally,
            // grazes a fang and curls upward and back. Only the attack emits a jet.
            for(int lane=0;lane<(far?1:2);lane++) {
                if(intensity<.046f) break;
                int seed=j+17*lane;
                int count=far ? 5 : 10;
                float k=j*4.1837f+lane*17.269f;
                float span=scale*(j>=7?.66f:1f)*(.56f+intensity*.61f);
                float previous=0, priorWidth=0;
                a.set(anchor);
                for(int step=0;step<=count;step++) {
                    float u=(float)step/count;
                    float wave=6.7f*u+1.83f*sin(k*.47f+2.89f*seconds+u)+k+seconds*3.71f;
                    float curl=sin(wave+1.62f)+.27f*sin(wave*2.33f-.69f*k);
                    float swivel=cos(wave)+.18f*sin(wave*1.74f+1.1f*seconds);
                    float gate=unit(u*3.3f), decay=1f-u;
                    float dist=(.023f+.052f*hash(seed+38))*gate+(.028f+.044f*hash(seed))*u;
                    float climb=(.023f+.106f*hash(seed+113))*(.45f*u+.55f*u*u);
                    float sweep=.006f+.031f*u;
                    b.set(anchor).fma(side*span*(dist+swivel*sweep),skullRight)
                            .fma(span*(climb+curl*sweep),lift)
                            .fma(span*(below?.010f:-.008f),skullUp)
                            .fma(span*(.010f*swivel-.089f*u*u-.018f*u),forward);
                    float energy=strength*(.10f+.90f*heat(seconds-.29f*u,j))*(j>=7?.60f:1f)
                            *(.77f+.20f*sin(6.1f*seconds+k-5.2f*u))*decay;
                    float width=span*(lane==1?.0094f:.015f)*(.98f+.21f*curl)*(.12f+decay);
                    if(step>0) {
                        line(a,b,priorWidth*1.78f,width*1.78f,color(0xff0804,previous*.55f),color(0xe80601,energy*.47f));
                        line(a,b,priorWidth*.74f,width*.74f,color(0xff3600,previous),color(0xff2401,energy));
                        line(a,b,priorWidth*.24f,width*.24f,color(0xffce4a,previous*1.38f),color(0xff6c10,energy*1.48f));
                    }
                    if(!far && lane==0 && step%4==1) {
                        glow(b,width*3,width*3,0xff2400,energy*.47f);
                        n.set(b).fma(width*1.55f,front);
                        glow(n,width*.92f,width*1.23f,0xffad04,energy*1.3f);
                    }
                    priorWidth=width;previous=energy;a.set(b);
                }
            }
            if(far) continue;
            // Cinders are released on their own staggered clocks and cool as they rise.
            for(int i=0;i<8;i++) {
                int k=16*j+i;
                float ht=seconds*(.95f+1.16f*hash(k*13))+hash(k*239);
                float u=ht-(float)Math.floor(ht);
                int seed=79*k+(int)Math.floor(ht);
                float bright=strength*heat(seconds-u*.39f,j)*unit(u*6)*unit((1-u)*3.2f);
                if(bright<.06f) continue;
                float dx=side*(.035f+(.10f+hash(seed)*.10f)*u+.015f*sin(ht*8+k));
                a.set(anchor).fma(scale*dx,skullRight)
                        .fma(scale*(.024f+(hash(seed+58)*.21f+.10f)*u*u),lift)
                        .fma(-scale*u*(.042f+hash(seed+103)*.15f),forward);
                b.set(a).fma(scale*(.006f+.019f*hash(seed+8)),lift).fma(scale*side*.004f,skullRight);
                line(a,b,.0031f*scale,.0004f*scale,color(0xff5f03,bright),color(0xffefa5,bright*1.5f));
                if (i%3==0) glow(a,.013f*scale,.019f*scale,0xff2a00,.44f*bright);
            }
        }
    }
}
