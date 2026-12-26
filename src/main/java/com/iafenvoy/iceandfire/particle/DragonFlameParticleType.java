package com.iafenvoy.iceandfire.particle;

import com.iafenvoy.iceandfire.registry.IafParticles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.NotNull;

public class DragonFlameParticleType extends DragonParticleType<DragonFlameParticleType> {
    private static final MapCodec<DragonFlameParticleType> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.FLOAT.fieldOf("scale").forGetter(DragonFlameParticleType::getScale),
            Codec.string(0, 48).optionalFieldOf("species", "").forGetter(DragonFlameParticleType::getSpecies)
    ).apply(i, DragonFlameParticleType::new));

    public DragonFlameParticleType() {
        this(1);
    }

    public DragonFlameParticleType(float scale) {
        this(scale, "");
    }

    public DragonFlameParticleType(float scale, String species) {
        super(scale, species);
    }

    @Override
    public @NotNull ParticleType<?> getType() {
        return IafParticles.DRAGON_FLAME.get();
    }

    @Override
    public @NotNull MapCodec<DragonFlameParticleType> codec() {
        return CODEC;
    }

    @Override
    public @NotNull StreamCodec<? super RegistryFriendlyByteBuf, DragonFlameParticleType> streamCodec() {
        return StreamCodec.composite(
                ByteBufCodecs.FLOAT, DragonFlameParticleType::getScale,
                ByteBufCodecs.stringUtf8(48), DragonFlameParticleType::getSpecies,
                DragonFlameParticleType::new);
    }
}
