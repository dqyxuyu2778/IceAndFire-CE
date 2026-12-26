package com.iafenvoy.iceandfire.particle;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;

public abstract class DragonParticleType<T extends DragonParticleType<T>> extends ParticleType<T> implements ParticleOptions {
    protected final float scale;
    private final String species;

    public DragonParticleType(float scale) {
        this(scale, "");
    }

    protected DragonParticleType(float scale, String species) {
        super(false);
        this.species = species;
        this.scale = scale;
    }

    /** Empty for vanilla visuals, including particles created by commands. */
    public String getSpecies() {
        return this.species;
    }

    public float getScale() {
        return this.scale;
    }
}
