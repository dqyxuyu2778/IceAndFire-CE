package com.iafenvoy.iceandfire.particle;

import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

/** A packet describes a point on a breath ray, not blocks travelled per tick.
 * Keep the moving fire front at or before that point. Only the cooling flecks drift away. */
public final class AbyssJet {
    private final Vec3 from, direction, radial, tangent;
    private final float distance, scale, phase, travel, drift;
    public final boolean cinder;
    public final int ticks, variant;

    public AbyssJet(Vec3 from, Vec3 end, float size, boolean spark, float phase, float choice) {
        this.from = from;
        this.phase = phase;
        this.variant = (int)(phase*9);
        this.drift = .62f+.67f*choice;
        this.scale = Math.clamp(size, .5f, 7f);
        Vec3 diff = end.subtract(from);
        distance = (float)diff.length();
        direction = distance < .001f ? new Vec3(0,1,0) : diff.scale(1d/distance);
        Vec3 side = direction.cross(Math.abs(direction.y)<.92 ? new Vec3(0,1,0) : new Vec3(0,0,1)).normalize();
        Vec3 up = direction.cross(side);
        radial = side.scale(Mth.cos(phase)).add(up.scale(Mth.sin(phase)));
        tangent = direction.cross(radial);
        cinder = spark || distance < .01f;
        travel = Math.clamp(.6f + distance/(3.8f+.29f*scale), .85f, 8f);
        ticks = (int)Math.ceil(travel)+(cinder ? 9+(int)(8*choice) : 4+(int)(3*choice));
    }
    public Vec3 direction() { return direction; }
    public Vec3 at(float tick) {
        float t = Math.clamp(tick/travel, 0f, 1f);
        float cooling = Math.clamp((tick-travel)/(ticks-travel), 0f, 1f);
        float d = distance*t*(1.18f-.18f*t);
        // Keep zero-distance cinders on the charge. The widening stream
        // carries the same number of particles out to its breaking edge.
        float width = Math.min(1.56f, .11f+.067f*scale+.039f*distance)*drift;
        float spreadGain = Math.min(1f, distance/(1.35f+scale*1.8f));
        width *= 1f + spreadGain*(cinder ? .76f : .96f);
        float spread = width * (cinder ? .64f*t + 1.36f*cooling : .35f*t+.54f*cooling);
        float wave = t*1.4f+cooling*1.68f+phase*.57f;
        float dy = cooling * (cinder ? .61f + .45f*Mth.sin(phase*3f) + .82f*cooling*drift : .24f+.49f*drift*cooling);
        return from.add(direction.scale(d)).add(radial.scale(spread*Mth.cos(wave)))
                .add(tangent.scale(spread*Mth.sin(wave))).add(0,dy,0);
    }
    public float width(float tick) {
        float t = Math.clamp(tick/travel, 0f, 1f);
        float cooling = Math.clamp((tick-travel)/(ticks-travel), 0f, 1f);
        float base = Math.min(1.47f, .13f+.097f*scale+.025f*distance)*drift;
        float opening=Math.min(1f,distance/(1.35f+scale*1.8f));
        return (cinder ? (.048f+.069f*base) : base*(.63f+.37f*t)*(1+opening*.54f*t))*(1-cooling*cooling);
    }
    public float length(float tick) {
        float w=width(tick);
        if (cinder) return w*2.19f;
        float cool=Math.clamp((tick-travel)/(ticks-travel),0f,1f);
        float along=Math.min(.86f*w,.11f+distance*.26f);
        return (along+w*.08f)*(1f-cool*.69f);
    }
    public int alpha(float tick) {
        float cooling=Math.clamp((tick-travel)/(ticks-travel),0f,1f);
        return (int)(cinder?255f*(1f-cooling*cooling):235f*(1f-cooling)*(1f-cooling));
    }
    public int sprite(int age) { return cinder ? 6+(variant&1) : (variant+age)%6; }
}
