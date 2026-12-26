package com.iafenvoy.iceandfire.entity;

import com.iafenvoy.iceandfire.api.DragonBreathStyle;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager;
import com.iafenvoy.iceandfire.particle.DragonFlameParticleType;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.level.Level;

public class FireDragonChargeEntity extends DragonChargeEntity {
    public FireDragonChargeEntity(EntityType<? extends Fireball> type, Level worldIn) {
        super(type, worldIn);
    }

    public FireDragonChargeEntity(EntityType<? extends Fireball> type, Level worldIn, double posX, double posY, double posZ, double accelX, double accelY, double accelZ) {
        super(type, worldIn, posX, posY, posZ, accelX, accelY, accelZ);
    }

    public FireDragonChargeEntity(EntityType<? extends Fireball> type, Level worldIn, DragonBaseEntity shooter, double accelX, double accelY, double accelZ) {
        super(type, worldIn, shooter, accelX, accelY, accelZ);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean displayFireAnimation() {
        // The tinted flame trail already surrounds the projectile. Keep the actual fire state.
        return super.displayFireAnimation() && !DragonBreathStyle.forSpecies(this.getBreathStyleId()).hasColor();
    }

    @Override
    protected net.minecraft.core.particles.ParticleOptions getTrailParticle() {
        if ("abyss".equals(getBreathStyleId()) && "iceandfire:abyss_ember".equals(DragonBreathStyle.forSpecies(getBreathStyleId()).particle()))
            return com.iafenvoy.iceandfire.registry.IafParticles.ABYSS_EMBER.get();
        return super.getTrailParticle();
    }

    @Override
    public void tick() {
        var trail = new DragonFlameParticleType(3, this.getBreathStyleId());
        if (!hasSpectra()) for (int i = 0; i < 4; ++i)
            this.level().addParticle(trail, this.getX() + ((this.random.nextDouble() - 0.5D) * this.getBbWidth()), this.getY() + ((this.random.nextDouble() - 0.5D) * this.getBbWidth()), this.getZ() + ((this.random.nextDouble() - 0.5D) * this.getBbWidth()), 0.0D, 0.0D, 0.0D);
        if (this.isInWater())
            this.remove(RemovalReason.DISCARDED);
        if (this.shouldBurn())
            this.igniteForSeconds(1);
        super.tick();
    }

    @Override
    public DamageSource causeDamage(Entity cause) {
        return IafDamageTypes.causeDragonFireDamage(cause);
    }

    @Override
    public void destroyArea(Level world, BlockPos center, DragonBaseEntity destroyer) {
        IafDragonDestructionManager.destroyAreaCharge(world, center, destroyer);
    }

    @Override
    public float getDamage() {
        return IafCommonConfig.INSTANCE.dragon.attackDamageFire.getValue().floatValue();
    }
}
