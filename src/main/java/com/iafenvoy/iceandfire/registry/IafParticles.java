package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.particle.DragonFlameParticleType;
import com.iafenvoy.iceandfire.particle.DragonFrostParticleType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class IafParticles {
    public static final DeferredRegister<ParticleType<?>> REGISTRY = DeferredRegister.create(Registries.PARTICLE_TYPE, IceAndFire.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD = register("blood", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, DragonFlameParticleType> DRAGON_FLAME = register("dragon_flame", DragonFlameParticleType::new);
    public static final DeferredHolder<ParticleType<?>, DragonFrostParticleType> DRAGON_FROST = register("dragon_frost", DragonFrostParticleType::new);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ABYSS_EMBER = register("abyss_ember", () -> new SimpleParticleType(false));

    private static <T extends ParticleType<?>> DeferredHolder<ParticleType<?>, T> register(String name, Supplier<T> obj) {
        return REGISTRY.register(name, obj);
    }
}
