package com.iafenvoy.iceandfire.entity.util.dragon;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Geometry of the four abyss rigs, independent of the fire AI, hitbox and age curve.
 * Feet-relative renderer space: +Y is up, +forward points towards the muzzle. */
public final class AbyssMotion {
    public static final float SEAT_FORWARD = .638f;
    private float previousSpread, spread, previousHover, hover, previousGlide, glide, previousBank, bank;
    private boolean initialized;

    public static boolean isRider(DragonBaseEntity dragon, Entity passenger) {
        return dragon.abyssMotion != null && passenger instanceof Player && dragon.getControllingPassenger() == passenger;
    }

    private static float approach(float value, float target, float step) {
        return value + Math.clamp(target - value, -step, step);
    }
    public void advance(boolean airborne, boolean hovering, boolean glideMode, float yawSpeed) {
        if (!initialized) {
            spread = airborne ? 1 : 0;
            hover = hovering ? 1 : 0;
            glide = glideMode ? 1 : 0;
            initialized = true;
        }
        previousSpread = spread;
        previousHover = hover;
        previousGlide = glide;
        previousBank = bank;
        // Native fly and hover progresses fall four times faster than they rise.
        // Keep wings open when the two modes hand over to one another.
        spread = approach(spread, airborne ? 1f : 0f, airborne ? 1f/12f : 1f/10f);
        hover = approach(hover, hovering ? 1f : 0f, .085f);
        glide = approach(glide, glideMode && airborne && !hovering ? 1f : 0f, .1f);
        bank = approach(bank, airborne ? Math.clamp(yawSpeed * .016f, -.26f, .26f) : 0, .026f);
    }
    private static float ease(float a, float b, float delta) {
        float x = a + (b-a) * delta;
        return x*x*(3f-2f*x);
    }
    public float spread(float delta) { return ease(previousSpread, spread, delta); }
    public float hover(float delta) { return ease(previousHover, hover, delta); }
    public float glide(float delta) { return ease(previousGlide, glide, delta); }
    public float bank(float delta) { return previousBank + (bank-previousBank)*delta; }

    public static float deck(boolean fourWings) { return fourWings ? 1.055f : 1.003f; }
    public static float lift(float air, float hover) { return air * (.062f + .052f * hover); }

    /** The model, the physical passenger and both cameras use this exact anchor. */
    public static Vec3 local(float renderSize, boolean fourWings, float pitchDegrees, float yawDegrees,
                             float air, float hover) {
        return rotate(renderSize, pitchDegrees, yawDegrees, 0f, deck(fourWings)+lift(air,hover), SEAT_FORWARD);
    }
    public static Vec3 rotate(float renderSize, float pitchDegrees, float yawDegrees,
                              float lateral, float height, float forward) {
        double pitch = Math.toRadians(pitchDegrees), yaw = Math.toRadians(yawDegrees);
        double along = forward*Math.cos(pitch) + height*Math.sin(pitch);
        double above = height*Math.cos(pitch) - forward*Math.sin(pitch);
        return new Vec3(lateral*Math.cos(yaw)-along*Math.sin(yaw), above,
                        lateral*Math.sin(yaw)+along*Math.cos(yaw)).scale(renderSize/3d);
    }
    public Vec3 saddle(DragonBaseEntity dragon) {
        return dragon.position().add(local(dragon.getRenderSize(),dragon.getDragonStage()>=5,
                dragon.getDragonPitch(),dragon.getYRot(),spread(1),hover(1)));
    }
    public Vec3 feet(DragonBaseEntity dragon, Entity rider) {
        // The vanilla seated model pivots its thighs 12 pixels above the foot origin.
        // Leave room below that pivot for the folded thigh and the boot layer.
        double riderScale = rider instanceof Player player ? player.getScale() : 1d;
        return saddle(dragon).add(0, -.455d*riderScale, 0);
    }

    public static float cameraDistance(float size, float offset) {
        float s = size / 3f;
        return Math.clamp(Math.max(6.5f,3.12f*s)+offset,Math.max(3f,1.82f*s),Math.max(12f,5f*s));
    }
}
