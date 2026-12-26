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

public class DragonFrostParticleType extends DragonParticleType<DragonFrostParticleType> {
    private static final MapCodec<DragonFrostParticleType> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.FLOAT.fieldOf("scale").forGetter(DragonFrostParticleType::getScale),
            Codec.string(0, 48).optionalFieldOf("species", "").forGetter(DragonFrostParticleType::getSpecies)
    ).apply(i, DragonFrostParticleType::new));

    public DragonFrostParticleType() {
        this(1);
    }

    public DragonFrostParticleType(float scale) {
        this(scale, "");
    }

    public DragonFrostParticleType(float scale, String species) {
        super(scale, species);
    }

    @Override
    public @NotNull ParticleType<?> getType() {
        return IafParticles.DRAGON_FROST.get();
    }

    @Override
    public @NotNull MapCodec<DragonFrostParticleType> codec() {
        return CODEC;
    }

    @Override
    public @NotNull StreamCodec<? super RegistryFriendlyByteBuf, DragonFrostParticleType> streamCodec() {
        return StreamCodec.composite(
                ByteBufCodecs.FLOAT, DragonFrostParticleType::getScale,
                ByteBufCodecs.stringUtf8(48), DragonFrostParticleType::getSpecies,
                DragonFrostParticleType::new);
    }
}
