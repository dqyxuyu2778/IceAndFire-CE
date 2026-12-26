package com.iafenvoy.iceandfire.item.block.entity;

import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.item.block.DragonForgeInputBlock;
import com.iafenvoy.iceandfire.registry.IafAttributes;
import com.iafenvoy.iceandfire.registry.IafBlockEntities;
import com.iafenvoy.iceandfire.registry.IafDragonTypes;
import com.iafenvoy.iceandfire.util.DragonTypeProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class DragonForgeInputBlockEntity extends BlockEntity {
    private static final int LURE_DISTANCE = 50;
    private DragonForgeBlockEntity core = null;

    public DragonForgeInputBlockEntity(BlockPos pos, BlockState state) {
        super(IafBlockEntities.DRAGONFORGE_INPUT.get(), pos, state);
    }

    public static void tick(final Level level, final BlockPos position, final BlockState state, final DragonForgeInputBlockEntity forgeInput) {
        if (level.isClientSide) return;
        boolean ready = forgeInput.isAssembled();
        // Mirror the core's real heat window instead of tracking an independent timer.
        boolean active = ready && forgeInput.core.lastDragonFlameTimer > 0 && forgeInput.core.isBurning();
        if (state.getValue(DragonForgeInputBlock.ACTIVE) != active)
            level.setBlockAndUpdate(position, state.setValue(DragonForgeInputBlock.ACTIVE, active));
        if (ready) forgeInput.lureDragons();
    }

    public void onHitWithFlame(LivingEntity entity) {
        if (entity instanceof DragonBaseEntity dragon && dragon.dragonType != this.getDragonType()) return;
        this.onHitWithFlame(entity.getAttributeValue(IafAttributes.DRAGON_FORGE_SPEED));
    }

    public void onHitWithFlame(double amount) {
        this.refreshCore();
        if (this.core != null && this.core.assembled())
            this.core.transferPower(amount);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registryLookup) {
        return this.saveWithFullMetadata(registryLookup);
    }

    protected void lureDragons() {
        AABB searchArea = new AABB(
                (double) this.worldPosition.getX() - LURE_DISTANCE,
                (double) this.worldPosition.getY() - LURE_DISTANCE,
                (double) this.worldPosition.getZ() - LURE_DISTANCE,
                (double) this.worldPosition.getX() + LURE_DISTANCE,
                (double) this.worldPosition.getY() + LURE_DISTANCE,
                (double) this.worldPosition.getZ() + LURE_DISTANCE
        );

        boolean dragonSelected = false;

        assert this.level != null;
        for (DragonBaseEntity dragon : this.level.getEntitiesOfClass(DragonBaseEntity.class, searchArea)) {
            if (!dragonSelected && (dragon.burningTarget == null || this.worldPosition.equals(dragon.burningTarget)) && this.canDragonFuel(dragon)) {
                dragon.burningTarget = this.worldPosition;
                dragonSelected = true;
            } else if (this.worldPosition.equals(dragon.burningTarget)) {
                dragon.burningTarget = null;
                dragon.setBreathingFire(false);
            }
        }
    }

    public boolean isAssembled() {
        this.refreshCore();
        return (this.core != null && this.core.assembled() && this.core.canSmelt());
    }

    private void refreshCore() {
        if (this.level == null) return;
        if (this.core == null || this.core.isRemoved() || this.core.getDragonType() != this.getDragonType() || this.level.getBlockEntity(this.core.getBlockPos()) != this.core)
            this.core = this.getConnectedTileEntity(this.worldPosition);
    }

    // Share the same eligibility, range and head-to-input ray with the dragon's breath logic.
    public boolean canDragonFuel(DragonBaseEntity dragon) {
        return breathPoint(dragon) != null;
    }

    /** The large abyss rig can see the opening while the block centre is behind its side brick. */
    public @org.jetbrains.annotations.Nullable Vec3 breathPoint(DragonBaseEntity dragon) {
        if (this.level == null || !dragon.isAlive() || dragon.isModelDead() || dragon.isSleeping() || dragon.isBaby()
                || this.getDragonType() != dragon.dragonType
                || !(dragon.isChained() || dragon.isTame())) return null;
        Vec3 center = Vec3.atCenterOf(this.worldPosition);
        if (dragon.distanceToSqr(center) > LURE_DISTANCE * LURE_DISTANCE) return null;
        Vec3 head = dragon.getHeadPosition();
        if (visibleFrom(dragon, head, center)) return center;
        if (dragon.abyssMotion == null || core == null || core.isRemoved()) return null;
        Vec3 face = ForgeMouth.exposedPoint(core.getBlockPos(), worldPosition, head);
        return face != null && visibleFrom(dragon, head, face) ? face : null;
    }

    private boolean visibleFrom(DragonBaseEntity dragon, Vec3 head, Vec3 point) {
        var hit = this.level.clip(new ClipContext(head, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
        return hit.getType() == HitResult.Type.MISS || this.worldPosition.equals(hit.getBlockPos());
    }

    private DragonType getDragonType() {
        return this.getBlockState().getBlock() instanceof DragonTypeProvider provider ? provider.getDragonType() : IafDragonTypes.FIRE;
    }

    private DragonForgeBlockEntity getConnectedTileEntity(final BlockPos position) {
        assert this.level != null;
        for (Direction facing : Direction.Plane.HORIZONTAL)
            if (this.level.getBlockEntity(position.relative(facing)) instanceof DragonForgeBlockEntity forge && forge.getDragonType() == this.getDragonType())
                return forge;
        return null;
    }
}
