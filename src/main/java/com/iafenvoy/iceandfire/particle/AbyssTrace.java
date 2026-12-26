package com.iafenvoy.iceandfire.particle;

import net.minecraft.world.phys.Vec3;

/**
 * Visual-only envelope of the native breath samples. Only remember the most
 * distant sample of a tick. No extra network message, ray cast, or entity scan.
 */
public final class AbyssTrace {
    private Vec3 far, previous;
    private double dist;
    private long tick = Long.MIN_VALUE;

    public void accept(long now, Vec3 from, Vec3 end) {
        double d=from.distanceToSqr(end);
        if (!(d>.01 && d<256*256)) return;
        if (now!=tick) {
            previous=now==tick+1 ? far : null;
            tick=now;
            dist=0;
        }
        if (d>dist) { far=end; dist=d; }
    }

    public Vec3 endpoint(long now, float partial) {
        if (far==null || now<tick || now-tick>2) return null;
        if (previous==null || now!=tick || previous.distanceToSqr(far)>9) return far;
        return previous.lerp(far,partial);
    }
}
