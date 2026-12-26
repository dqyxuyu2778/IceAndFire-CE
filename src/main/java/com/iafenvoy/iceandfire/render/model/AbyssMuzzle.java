package com.iafenvoy.iceandfire.render.model;

import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonChargeEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.AbyssMotion;
import net.minecraft.client.multiplayer.ClientLevel;
import com.iafenvoy.iceandfire.particle.AbyssTrace;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.WeakHashMap;

/** Only the visual origin moves. Packets, shooting coordinates and hit detection stay on the server.
 * Match the existing particle's source to a recently rendered muzzle, never search world entities. */
public final class AbyssMuzzle {
    private AbyssMuzzle() {}
    private static final WeakHashMap<FireDragonEntity,Sighting> RECENT = new WeakHashMap<>();
    private static final WeakHashMap<DragonChargeEntity,Vec3> RELEASE = new WeakHashMap<>();
    private static final WeakHashMap<FireDragonEntity,AbyssTrace> STREAMS = new WeakHashMap<>();
    private record Sighting(long time, Vec3 logical, Vec3 rendered) {}

    public static Vec3 endpoint(FireDragonEntity dragon, float partial) {
        var trace=STREAMS.get(dragon);
        return trace==null ? null : trace.endpoint(dragon.level().getGameTime(),partial);
    }
    public static void remember(FireDragonEntity dragon, Vector3f point, float bodyYaw, float partial) {
        if (!(dragon.level() instanceof ClientLevel) ||
                (!dragon.isBreathingFire() && dragon.getAnimation() != DragonBaseEntity.ANIMATION_FIRECHARGE)) return;
        float pitch = Mth.lerp(partial,dragon.prevDragonPitch,dragon.getDragonPitch());
        Vec3 pointWorld = dragon.getPosition(partial).add(AbyssMotion.rotate(dragon.getRenderSize(),pitch,bodyYaw,
                point.x,1.501f-point.y,-point.z));
        if (dragon.getAnimation() == DragonBaseEntity.ANIMATION_FIRECHARGE)
            pointWorld=pointWorld.add(AbyssMotion.rotate(dragon.getRenderSize(),pitch,bodyYaw,0,0,.035f));
        RECENT.put(dragon,new Sighting(dragon.level().getGameTime(),dragon.getHeadPosition(),pointWorld));
        if(dragon.getDragonStage()==5)com.iafenvoy.iceandfire.client.spectra.DragonEffects.muzzle(dragon,pointWorld);
    }
    /** Hand off the model-space charge to the native ballistic trajectory, without moving its hit box. */
    public static Vec3 releaseOffset(DragonChargeEntity shot, float delta) {
        float age = shot.tickCount + delta;
        if (age >= 5) return Vec3.ZERO;
        Vec3 correction = RELEASE.get(shot);
        if (correction == null) {
            if (age >= 3 || !(shot.getOwner() instanceof FireDragonEntity dragon)) return Vec3.ZERO;
            Sighting sight = RECENT.get(dragon);
            long now = shot.level().getGameTime();
            if (sight == null || now < sight.time || now-sight.time>3) return Vec3.ZERO;
            Vec3 start = shot.getPosition(delta);
            // A projectile first tracked in mid-flight must not rewind to the muzzle.
            if (sight.logical.distanceToSqr(start) > 16) return Vec3.ZERO;
            correction = sight.rendered.subtract(start.add(0,.5,0));
            RELEASE.put(shot,correction);
        }
        float x = age*.2f;
        return correction.scale(1f-x*x*(3f-2f*x));
    }

    public static Vec3 sample(ClientLevel world, Vec3 nativeHead, Vec3 end, float size) {
        FireDragonEntity owner=null;
        Vec3 result=null;
        double range = 1.35 + .67 * size;
        double diff = range*range;
        long now=world.getGameTime();
        for (var entry : RECENT.entrySet()) {
            var ref=entry.getKey();
            var mark=entry.getValue();
            if (ref == null || ref.isRemoved() || ref.level()!=world || now-mark.time>3 || now<mark.time) continue;
            double d=mark.logical.distanceToSqr(nativeHead);
            if (d<diff && ref.isBreathingFire()) {
                diff=d;
                owner=ref;
                result=mark.rendered;
            }
        }
        if(owner!=null) STREAMS.computeIfAbsent(owner,key->new AbyssTrace()).accept(now,nativeHead,end);
        return result;
    }
}
