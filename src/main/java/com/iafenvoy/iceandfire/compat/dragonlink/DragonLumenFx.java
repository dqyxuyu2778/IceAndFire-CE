package com.iafenvoy.iceandfire.compat.dragonlink;

import hellfirepvp.astralsorcery.client.ClientProxy;
import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.client.effect.EntityVisualFX;
import hellfirepvp.astralsorcery.client.effect.function.FXAlphaFunction;
import hellfirepvp.astralsorcery.client.effect.function.FXColorFunction;
import hellfirepvp.astralsorcery.client.effect.function.FXScaleFunction;
import hellfirepvp.astralsorcery.client.lib.EffectTemplatesAS;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Adds scales to the existing client-side transfer. No additional packets or permanent emitters. */
public final class DragonLumenFx {
    private static final ResourceLocation SCALE = ResourceLocation.fromNamespaceAndPath(DragonLink.ID, "fx/dragon_scale");
    private static final int MAX_SCALES = 16;
    private static final double RANGE_SQR = 48 * 48;
    private static long lastTick = Long.MIN_VALUE;
    private static int scheduled;

    private static final FXColorFunction<EntityVisualFX> COOLING = (p, partial) ->
            DragonLumen.tint(40 + Math.round(39 * (p.getAge() + partial) / p.getMaxAge()));

    private DragonLumenFx() {}

    public static void transfer(List<Vector3> points, int pointsPerTick) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        var camera = mc.getCameraEntity();
        var setting = mc.options.particles().get();
        if (level == null || camera == null || pointsPerTick < 1 || setting == ParticleStatus.MINIMAL) return;
        long tick = ClientProxy.getClientTick();
        if (lastTick != tick) {
            lastTick = tick;
            scheduled = 0;
        }
        boolean reduced = setting == ParticleStatus.DECREASED;
        int budget = reduced ? 16 : 48;
        int count = count(points.size(), reduced);
        for (int i = 0; i < count && scheduled < budget; i++) {
            int index = sampleIndex(i, count, points.size());
            if (points.get(index).distanceSquared(camera) > RANGE_SQR) continue;
            Fleck fleck = sample(points, index, i, tick);
            if (fleck == null) continue;
            scheduled++;
            ClientProxy.scheduleEffectTask(1 + index / pointsPerTick, () -> {
                if (mc.level == level) spawn(fleck, reduced);
            });
        }
    }

    static int count(int points, boolean reduced) {
        if (points < 2) return 0;
        int n = Math.min(MAX_SCALES, 1 + (points - 1) / 3);
        return reduced ? (n + 1) / 2 : n;
    }

    static int sampleIndex(int i, int count, int size) {
        return (int) ((i + 0.5) * size / count);
    }

    record Fleck(Vec3 pos, Vec3 velocity, float roll, float size, int life) {}

    // Use a local orthogonal frame so a vertical relay bends the trail just like a horizontal one.
    static Fleck sample(List<Vector3> path, int index, int i, long tick) {
        Vec3 center = path.get(index).toVector3d();
        Vec3 next = path.get(Math.min(index + 1, path.size() - 1)).toVector3d();
        Vec3 axis = next.subtract(center);
        if (axis.lengthSqr() < 1.0e-8 && index > 0) axis = center.subtract(path.get(index - 1).toVector3d());
        if (!(axis.lengthSqr() > 1.0e-8) || !Double.isFinite(center.lengthSqr() + axis.lengthSqr())) return null;
        axis = axis.normalize();
        Vec3 side = axis.cross(Math.abs(axis.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(axis);
        double angle = i * 2.40 + (tick % DragonLumen.PERIOD) * (Math.PI / 20);
        Vec3 radial = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
        Vec3 pos = center.add(radial.scale(0.25 + 0.05 * Math.sin(angle * 2)));
        Vec3 velocity = axis.scale(0.038).add(radial.scale(0.014)).add(0, 0.009, 0);
        return new Fleck(pos, velocity, (float) (0.72 * Math.cos(angle)),
                0.124F + (i % 3) * 0.024F, 14 + i % 5);
    }

    private static void spawn(Fleck f, boolean reduced) {
        var scale = EffectHelper.of(EffectTemplatesAS.LUMEN_PARTICLE).spawn(new Vector3(f.pos()));
        scale.setSprite(TexturesAS.ATLAS_LUMEN, SCALE);
        scale.setRoll(f.roll());
        scale.color(COOLING);
        scale.alpha(FXAlphaFunction.FADE_OUT);
        scale.setScale(f.size());
        scale.scale(FXScaleFunction.SHRINK);
        scale.setMotion(new Vector3(f.velocity()));
        scale.setGravity(Vector3.y(0.0009));
        scale.setMaxAge(f.life());
        if (reduced) return;
        var spark = EffectHelper.of(EffectTemplatesAS.GENERIC_PARTICLE_DEPTH).spawn(new Vector3(f.pos()));
        spark.color(COOLING);
        spark.alpha(FXAlphaFunction.FADE_OUT);
        spark.setScale(0.21F);
        spark.scale(FXScaleFunction.SHRINK);
        spark.setMotion(new Vector3(f.velocity().scale(0.6).add(0, 0.040, 0)));
        spark.setMaxAge(10);
    }
}
