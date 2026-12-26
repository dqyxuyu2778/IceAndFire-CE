package com.iafenvoy.iceandfire.particle;

import com.iafenvoy.iceandfire.api.DragonBreathStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Client-only effects. No registration, world random numbers, or contact callbacks. */
public final class DragonBreathVisuals {
    private DragonBreathVisuals() {}

    private static final Map<DragonBreathStyle, Optional<ParticleOptions>> PARTICLES = new HashMap<>();
    private static final Map<Entity, Integer> LAST_EMISSION = new WeakHashMap<>();
    private static final int MAX_ACCENTS_PER_TICK = 32;
    private static long lastTick;
    private static int emitted;

    // Resolve only configured options. A registered complex type cannot be instantiated with just an ID.
    public static Optional<ParticleOptions> resolveParticle(DragonBreathStyle style) {
        if (!style.hasParticle()) return Optional.empty();
        ResourceLocation id = ResourceLocation.tryParse(style.particle());
        if (id == null) return Optional.empty();
        var type = BuiltInRegistries.PARTICLE_TYPE.getOptional(id).orElse(null);
        if (type == ParticleTypes.DUST)
            return Optional.of(style.hasColor() ? new DustParticleOptions(Vec3.fromRGB24(style.color()).toVector3f(), 1.0F)
                    : DustParticleOptions.REDSTONE);
        return type instanceof SimpleParticleType simple ? Optional.of(simple) : Optional.empty();
    }

    private static @Nullable ParticleOptions particle(DragonBreathStyle style) {
        return PARTICLES.computeIfAbsent(style, DragonBreathVisuals::resolveParticle).orElse(null);
    }

    private static void emit(Level level, ParticleOptions option, double x, double y, double z) {
        long tick = level.getGameTime();
        if (tick != lastTick) {
            lastTick = tick;
            emitted = 0;
        }
        if (emitted >= MAX_ACCENTS_PER_TICK) return;
        emitted++;
        level.addParticle(option, x, y, z, 0, 0, 0);
    }

    /** Keep the original randomly chosen sprite, size and motion. Match its neutral mask after each reload. */
    static TextureAtlasSprite apply(Particle particle, TextureAtlasSprite original, String species, ClientLevel level,
                                    double x, double y, double z, double vx, double vy, double vz) {
        var style = DragonBreathStyle.forSpecies(species);
        if (style.hasParticle() && ThreadLocalRandom.current().nextInt(6) == 0) {
            var accent = particle(style);
            if (accent != null) {
                double t = ThreadLocalRandom.current().nextDouble();
                emit(level, accent, x + vx * t, y + vy * t, z + vz * t);
            }
        }
        if (!style.hasColor()) return original;
        int rgb = style.color();
        particle.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
        var texture = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        if (texture instanceof TextureAtlas atlas) {
            var mask = atlas.getSprite(original.contents().name().withSuffix("_tint"));
            if (!mask.contents().name().equals(MissingTextureAtlasSprite.getLocation())) return mask;
        }
        return original;
    }

    /** Render callbacks can run many times per tick. Emit at most once per visible dragon or charge. */
    public static void lightning(Entity source, DragonBreathStyle style, Vec3 from, Vec3 to) {
        if (!style.hasParticle() || Minecraft.getInstance().isPaused()) return;
        Integer last = LAST_EMISSION.put(source, source.tickCount);
        if (last != null && last == source.tickCount) return;
        var accent = particle(style);
        if (accent == null) return;
        int samples = Math.clamp((int) Math.ceil(from.distanceTo(to) / 8.0), 1, 3);
        for (int i = 0; i < samples; i++) {
            Vec3 pos = from.lerp(to, (i + ThreadLocalRandom.current().nextDouble()) / samples);
            emit(source.level(), accent, pos.x, pos.y, pos.z);
        }
    }
}
