package com.iafenvoy.iceandfire.client.spectra;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonChargeEntity;
import com.iafenvoy.iceandfire.entity.DragonSpectra;
import com.iafenvoy.iceandfire.network.payload.DragonCast;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.*;

/** Render only tracked casts. Do not scan loaded entities or generate extra client-side hits. */
public final class DragonEffects {
    private DragonEffects(){}
    private static final StormVolume volume=new StormVolume();
    private static final Map<Integer,Jet> streams=new LinkedHashMap<>();
    private static final Map<Integer,Socket> mouths=new LinkedHashMap<>();
    private static final Map<Integer,DragonChargeEntity> shots=new LinkedHashMap<>();
    private static final WeakHashMap<DragonChargeEntity,Vec3> shift=new WeakHashMap<>();
    private static final ArrayList<Burst> impacts=new ArrayList<>();
    private static ClientLevel world;
    private static boolean ribbonsFailed,volumeFailed, allocated;
    private static long idle;
    private record Socket(DragonBaseEntity dragon,Vec3 pos,long stamp){}
    private record Burst(DragonCast data,long stamp){
        float duration(){return data.stage()==5 ? data.kind()==DragonSpectra.ABYSS ? 10.76f : 7.55f
                : data.kind()==DragonSpectra.STAR ? 1.72f : 3.48f;}
    }
    private record Jet(DragonCast data,long stamp,long start,Vec3 last){
        Vec3 end(float f){return last.lerp(data.point(),f);}
    }
    private static final Vector3f CENTER=new Vector3f();

    public static void install(){
        NeoForge.EVENT_BUS.addListener(DragonEffects::render);
        NeoForge.EVENT_BUS.addListener(DragonEffects::logout);
    }
    private static void logout(ClientPlayerNetworkEvent.LoggingOut event){
        if(RenderSystem.isOnRenderThread()){changeLevel(null);release();}
        else RenderSystem.recordRenderCall(()->{changeLevel(null);release();});
    }
    private static void release(){
        if(allocated){volume.close();DragonLines.discard();allocated=false;}
    }
    private static void changeLevel(ClientLevel level){
        if(level!=world){
            mouths.clear();streams.clear();shots.clear();shift.clear();impacts.clear();
            world=level;idle=0;volumeFailed=false;ribbonsFailed=false;
        }
    }
    private static void warmup(){
        if(!volumeFailed && !ribbonsFailed){volume.prepare();allocated=true;}
    }
    public static void receive(DragonCast data){
        changeLevel(Minecraft.getInstance().level);
        if(world==null || data.kind()<1 || data.kind()>3 || data.stage()<1 || data.stage()>5 ||
                !Double.isFinite(data.point().lengthSqr()))return;
        long now=world.getGameTime();
        if(data.action()==DragonCast.BEAM){
            Jet old=streams.get(data.actor());
            boolean first=old==null || old.stamp+4<now || old.data.kind()!=data.kind();
            if(first && streams.size()>=32)streams.remove(streams.keySet().iterator().next());
            streams.put(data.actor(),new Jet(data,now,first?now:old.start,
                    first || old.data.point().distanceToSqr(data.point())>144 ? data.point():old.data.point()));
        }else if(data.action()==DragonCast.SKY||data.action()==DragonCast.LAND){
            if(impacts.size()>=12)impacts.removeFirst();
            impacts.add(new Burst(data,now));
        }
        if(data.stage()==5 && (data.kind()==DragonSpectra.ABYSS || data.action()!=DragonCast.BEAM))warmup();
    }
    public static Vec3 target(DragonBaseEntity dragon,float partial){
        if(dragon.level()!=world || world==null)return null;
        Jet jet=streams.get(dragon.getId());
        if(jet==null || world.getGameTime()-jet.stamp>3)return null;
        return jet.end(partial);
    }
    public static void muzzle(DragonBaseEntity actor,Vec3 point){
        ClientLevel level=Minecraft.getInstance().level;
        if(level==null || actor.level()!=level || actor.isRemoved() || !Double.isFinite(point.lengthSqr()))return;
        changeLevel(level);
        mouths.put(actor.getId(),new Socket(actor,point,level.getGameTime()));
        if(actor.getDragonStage()==5)warmup();
    }
    public static boolean canDrawCharge(){return !ribbonsFailed;}
    public static void track(DragonChargeEntity shot){
        ClientLevel level=Minecraft.getInstance().level;
        if(level==null || shot.level()!=level || shot.isRemoved())return;
        changeLevel(level);
        shots.put(shot.getId(),shot);
        if(shot.launchStage()==5)warmup();
    }

    private static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.getInstance();
        changeLevel(mc.level);
        if(world==null || ribbonsFailed){
            mouths.clear();shots.clear();streams.clear();impacts.clear();
            return;
        }
        long now=world.getGameTime();
        mouths.values().removeIf(s->s.stamp+3<now || s.dragon.isRemoved() || s.dragon.isModelDead());
        streams.values().removeIf(b->b.stamp+4<now);
        impacts.removeIf(b->(now-b.stamp)*.05f>b.duration());
        if(mouths.isEmpty() && shots.isEmpty() && streams.isEmpty() && impacts.isEmpty()){
            if(allocated && now-idle>600)release();
            return;
        }
        idle=now;allocated=true;
        float partial=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        var surface=mc.getMainRenderTarget();
        var clip=new Matrix4f(e.getProjectionMatrix()).mul(e.getModelViewMatrix());
        Vec3 camera=e.getCamera().getPosition();
        Vector3f look=new Vector3f(e.getCamera().getLookVector());
        float lens=1/Math.max(.02f,Math.abs(e.getProjectionMatrix().m11()));
        float flash=mc.options.screenEffectScale().get().floatValue();
        int fbo=surface.frameBufferId;
        int large=0;
        try {
            // Draw impacts before streams so the caster can continue to fire through the afterglow.
            for(int i=impacts.size()-1;i>=0;i--){
                Burst burst=impacts.get(i);DragonCast event=burst.data;
                int kind=event.kind(),stage=event.stage();
                float age=(now-burst.stamp+partial)*.05f;
                float opacity=StormVolume.ease(burst.duration(),burst.duration()*.81f,age);
                var from=camera.subtract(event.point()).toVector3f();
                boolean air=event.action()==DragonCast.SKY;
                float distance=from.length();
                if(distance>202 || from.dot(look)>(stage==5?66:16))continue;
                opacity*=StormVolume.ease(198,149,distance);
                int program=kind==DragonSpectra.ABYSS ? StormVolume.ABYSS :
                        kind==DragonSpectra.STAR ? StormVolume.STAR : StormVolume.RADIUM;
                boolean heavy=stage==5 && large<2 && drawVolume(program,surface,clip,look,lens,from,CENTER,age,opacity,air,flash);
                if(heavy)large++;
                if(large>=2 && !heavy && stage==5)continue;
                DragonLines.begin(from,clip,age);
                DragonLines.impact(kind,stage,age,air,heavy);
                DragonLines.draw(fbo,clip,opacity);
            }
            for(Jet jet:streams.values()){
                var s=jet.data;
                if(!(world.getEntity(s.actor()) instanceof DragonBaseEntity d) || !d.isAlive() || d.isModelDead() ||
                    DragonSpectra.kind(d.dragonType.name())!=s.kind())continue;
                var origin=mouths.get(s.actor());
                Vec3 mouth=origin!=null && d==origin.dragon ? origin.pos:d.getHeadPosition();
                Vec3 end=jet.end(partial);
                if(mouth.distanceToSqr(end)<.01 || mouth.distanceToSqr(end)>200*200)continue;
                var from=camera.subtract(end).toVector3f();
                var offset=mouth.subtract(end).toVector3f();
                if(from.lengthSquared()>200*200)continue;
                float time=(now-jet.start+partial)*.05f;
                float k=StormVolume.ease(4.85f,2f,now-jet.stamp+partial);
                boolean heavy=s.kind()==DragonSpectra.ABYSS && large<3 &&
                    drawVolume(StormVolume.RAY,surface,clip,look,lens,from,offset,time,k,false,flash);
                if(heavy)large++;
                DragonLines.begin(from,clip,time);
                DragonLines.beam(s.kind(),s.stage(),offset,time,heavy);
                DragonLines.draw(fbo,clip,k);
            }
            for(Socket socket:mouths.values()){
                var d=socket.dragon;
                if(d.getAnimation()!=DragonBaseEntity.ANIMATION_FIRECHARGE || d.isInvisible())continue;
                int kind=DragonSpectra.kind(d.dragonType.name());
                float tick=d.getAnimationTick()+partial, fire=kind==DragonSpectra.STAR?15:20;
                if(tick>=fire+1 || kind==0)continue;
                float f=StormVolume.ease(0,fire,tick);
                var direction=d.getViewVector(partial);
                Vec3 anchor=socket.pos.add(direction.scale(f*d.getRenderSize()*.032));
                DragonLines.begin(camera.subtract(anchor).toVector3f(),clip,tick*.05f);
                DragonLines.seedShot(kind,d.getDragonStage(),direction.toVector3f(),.1f+.9f*f,false);
                DragonLines.draw(fbo,clip,StormVolume.ease(0,.31f,f)*StormVolume.ease(fire+1,fire,tick));
            }
            for(var shot:shots.values()){
                if(shot.isRemoved()||shot.level()!=world)continue;
                int type=DragonSpectra.kind(shot.getBreathStyleId());
                float age=shot.tickCount+partial;
                Vec3 at=shot.getPosition(partial).add(0,.5,0);
                if(age<5 && shot.getOwner() instanceof DragonBaseEntity d){
                    if(!shift.containsKey(shot)){
                        var socket=mouths.get(d.getId());
                        shift.put(shot,age<3 && socket!=null && d.getHeadPosition().distanceToSqr(at)<25
                           ? socket.pos.add(d.getViewVector(partial).scale(d.getRenderSize()*.032)).subtract(at) : Vec3.ZERO);
                    }
                    at=at.add(shift.get(shot).scale(StormVolume.ease(5,0,age)));
                }
                DragonLines.begin(camera.subtract(at).toVector3f(),clip,age*.05f);
                DragonLines.seedShot(type,shot.launchStage(),shot.getDeltaMovement().toVector3f(),1,true);
                DragonLines.draw(fbo,clip,1);
            }
        }catch(Exception error){
            IceAndFire.LOGGER.error("Dragon ribbon renderer suspended until rejoin",error);
            release();ribbonsFailed=true;mouths.clear();streams.clear();impacts.clear();
        }finally{shots.clear();}
    }
    private static boolean drawVolume(int kind,RenderTarget surface,Matrix4f clip,Vector3f forward,float lens,Vector3f from,
                                      Vector3f mouth,float age,float opacity,boolean air,float flash){
        if(volumeFailed)return false;
        try{
            return volume.draw(kind,surface.frameBufferId,surface.getColorTextureId(),surface.getDepthTextureId(),
               surface.width,surface.height,clip,forward,lens,from,mouth,age,opacity,air,flash);
        }catch(Exception error){
            IceAndFire.LOGGER.warn("Dragon volume unavailable, using geometric effects until rejoin",error);
            volume.close();volumeFailed=true;
            return false;
        }
    }
}
