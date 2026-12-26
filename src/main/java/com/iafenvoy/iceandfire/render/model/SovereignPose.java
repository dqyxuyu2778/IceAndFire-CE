package com.iafenvoy.iceandfire.render.model;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.client.spectra.DragonEffects;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Additive recoil on the adult four-wing rig. The animation never drives the rider or the hit test. */
final class SovereignPose {
    private static float sn(double a){return (float)Math.sin(a);}
    private static float ease(float a,float b,float t){float k=Mth.clamp((t-a)/(b-a),0f,1f);return k*k*(3-2*k);}
    private static float wave(float a,float b,float c,float d,float t){return ease(a,b,t)*ease(d,c,t);}
    private static float pulse(float f){return (float)Math.exp(-f*f);}
    private static float pressure(float t){return wave(3.81f,4.19f,6.49f,7.16f,t);}
    private static float pull(float t){return wave(.19f,1.21f,1.41f,1.79f,t);}
    private static float lunge(float t){return wave(1.43f,1.73f,1.79f,2.27f,t)+.67f*wave(3.75f,4.02f,4.12f,4.45f,t);}
    private static float kick(float t){return wave(1.78f,1.99f,2.025f,2.5f,t)+1.25f*wave(4.08f,4.27f,4.36f,4.99f,t);}
    private static float reload(float t){return wave(3.05f,3.66f,3.71f,4.03f,t);}
    private static float jaws(float t){
        float hold=ease(1.439f,1.772f,t), split=wave(.072f,.818f,1.19f,1.49f,t);
        return .074f+(.035f*sn(4.74*t)+.196f*split)*(1-hold)
            +hold*(1.084f+.109f*pressure(t)+.027f*sn(7.41*t)+.011f*sn(26.87*t)+.013f*sn(18.42*t)
            -.121f*reload(t)+.15f*pulse(9.3f*(t-1.805f))+.085f*pulse(10f*(t-4.147f)));
    }
    private final Matrix4f correction=new Matrix4f();
    private final Vector3f rear=new Vector3f(),pos=new Vector3f(),low=new Vector3f(),hinge=new Vector3f(),goal=new Vector3f(),dir=new Vector3f();
    private final Quaternionf rot=new Quaternionf(),turn=new Quaternionf();
    private float t,w,r,prior,lunge,kick,hiss,p,load,shake;
    private int skull,jaw;

    boolean prepare(DragonBaseEntity d,float partial,float rest,float breath) {
        if(d.getDragonStage()!=5 || d.isModelDead() || d.abyssMotion==null || rest>.1f)return false;
        boolean charge=d.getAnimation()==DragonBaseEntity.ANIMATION_FIRECHARGE;
        if(!charge && !d.isBreathingFire() && breath<.001f)return false;
        float ticks=charge ? d.getAnimationTick()+partial : d.fireBreathTicks+partial;
        if(charge){
            t=1.805f*Math.min(ticks/20f,1f)+Math.max(0,ticks-20)*.05f;
            w=ease(0,4,ticks)*ease(30,21,ticks);
        } else {
            t=1.75f*Math.min(ticks/20f,1f)+Math.max(0,ticks-20)*.05f;
            if(!d.isBreathingFire())t=6.1f;
            w=d.isBreathingFire()?ease(0,4,ticks):breath*breath;
        }
        r=pull(t);prior=wave(0,.28f,.37f,.81f,t);lunge=lunge(t);kick=kick(t);
        hiss=ease(1.392f,1.79f,t);p=pressure(t);load=reload(t);
        shake=.69f*sn(t*24.1f+.8f)+.31f*sn(t*37.41f);
        return w>.0001f;
    }
    void apply(DragonStagePose pose,int i,float dx,float dy,float dz,float vertical,float flight,float rest,float age,float breath){
        var b=pose.mesh.bones[i];var j=pose.joints[i]; int side=j.side();
        float x=0,y=0,z=0;
        switch(j.kind()) {
            case ROOT -> vertical+=w*(.063f*prior-.026f*r+.089f*lunge-.038f*kick+.047f*hiss+.013f*p+.006f*hiss*shake);
            case PELVIS -> x=.052f*prior-.037f*r+.022f*(hiss+p);
            case CHEST -> {x=.081f*prior-.138f*r+.099f*lunge-.111f*kick-.051f*load+.047f*hiss+.009f*sn(4.19*t+.86);z=.008f*hiss*shake;}
            case NECK -> {
                int k=b.name().charAt(5)-'0';float u=t-.022f*k, bow=sn((k-1)*.88f-.86f);
                x=.061f*prior-(.184f+.05f*bow)*pull(u)+.04f*lunge(u)-.061f*kick(u)-.084f*reload(u)
                    +(.007f+.051f*bow)*hiss+.017f*sn(3.95f*t-.53f*k)+.046f*flight*hiss+.007f*sn(24.1f*u)*hiss;
                y=.022f*sn(t*2.12f-.27f*k)*(1-.84f*hiss);z=.026f*sn(t*2.67f+.45f*k)-.014f*kick;
            }
            case HEAD -> {skull=i;x=.09f*prior+.154f*r-.41f*hiss+.042f*sn(2.57*t)-.13f*kick;z=.051f*sn(t*3.09)+.024f*sn(t*8.4)*hiss;}
            case JAW -> {jaw=i;dx=Mth.lerp(w,dx,jaws(t));}
            case FORE -> {x=.146f*prior-.082f*r+.141f*lunge+.118f*hiss-.095f*kick;z=side*hiss*.099f;}
            case THIGH -> x=.092f*prior+.063f*lunge;
            case ELBOW -> x=.244f*prior+.175f*lunge+.173f*hiss;
            case SHIN -> x=-.118f*prior-.08f*lunge;
            case HOCK,FOOT,WRIST -> x=.058f*prior;
            case WING,AFT -> z=side*(.19f*prior+.11f*r+.11f*lunge+.082f*hiss);
            default -> {}
        }
        pose.apply(i,dx+w*x,dy+w*y,dz+w*z,vertical,flight,rest,age,breath);
        if(j.kind()==DragonStagePose.Kind.JAW && dx>1.22f)
            pose.transforms[i].translate(b.x(),b.y(),b.z()).rotateX(dx-1.22f).translate(-b.x(),-b.y(),-b.z());
        if(flight<1 && (j.kind()==DragonStagePose.Kind.WING || j.kind()==DragonStagePose.Kind.AFT)){
            float u=t-(j.kind()==DragonStagePose.Kind.AFT?.11f:0);
            float extend=.077f*pull(u)-.07f*lunge(u)+.119f*kick(u)+.101f*pressure(u)+.036f*sn(u*3.37f)*hiss;
            pose.transforms[i].translate(b.x(),b.y(),b.z()).rotateZ(-side*extend*w*(1-flight)).translate(-b.x(),-b.y(),-b.z());
        }
    }
    void align(DragonStagePose pose,DragonBaseEntity dragon,float partial,float yaw){
        Vec3 point=DragonEffects.target(dragon,partial);
        if(point==null || hiss==0 || skull<=0 || jaw<=0)return;
        Vec3 v=point.subtract(dragon.getPosition(partial)).scale(3d/dragon.getRenderSize());
        float a=yaw*Mth.DEG_TO_RAD, b=Mth.lerp(partial,dragon.prevDragonPitch,dragon.getDragonPitch())*Mth.DEG_TO_RAD;
        float lat=(float)(Mth.cos(a)*v.x+Mth.sin(a)*v.z), along=(float)(-Mth.sin(a)*v.x+Mth.cos(a)*v.z);
        goal.set(lat,1.501f-(Mth.cos(b)*(float)v.y+Mth.sin(b)*along),-(Mth.cos(b)*along-Mth.sin(b)*(float)v.y));
        var bone=pose.mesh.bones[skull];var A=pose.transforms[skull];var B=pose.transforms[jaw];
        A.transformPosition(bone.x(),bone.y(),bone.z(),hinge);
        float budget=1.14f*hiss*w;
        for(int n=0;n<4 && budget>.0001f;n++){
            pose.mouth(.561f,pos,low);
            if(pos.distanceSquared(goal)<.09f)return;
            A.transformPosition(0,1.501f-.561f,-1.274f,rear);
            B.transformPosition(0,1.501f-.561f,-1.224f,low);
            rear.lerp(low,.48f);
            dir.set(pos).sub(rear).normalize();low.set(goal).sub(pos).normalize();
            if(dir.dot(low)<-.42f)return;
            turn.rotationTo(dir,low);
            float angle=turn.angle();
            if(!(angle>.0001f))break;
            float f=Math.min(w*hiss,budget/angle);
            correction.translation(hinge).rotate(rot.identity().slerp(turn,f)).translate(-hinge.x,-hinge.y,-hinge.z);
            correction.mul(A,A);correction.mul(B,B);
            budget-=angle*f;
        }
    }
}
