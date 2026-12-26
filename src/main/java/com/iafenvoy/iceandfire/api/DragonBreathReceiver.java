package com.iafenvoy.iceandfire.api;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;

/**
 * Implement on a block entity to consume real dragon breath. Requesting a
 * target is not a hit. Only onBreathContact is allowed to advance work.
 * Directed streams hit only the requested port once the stream has arrived.
 * Combat splash can still hit multiple receivers. Deduplicate ray samples by
 * server tick if the receiver grants a resource per tick.
 */
public interface DragonBreathReceiver {
    boolean wantsBreath(DragonBaseEntity dragon);
    void onBreathContact(DragonBaseEntity dragon);

    static boolean reachable(Level level, BlockPos pos, DragonBaseEntity dragon) {
        if (dragon.level() != level || !dragon.isAlive() || dragon.isModelDead() || dragon.isBaby()
                || dragon.isSleeping() || !(dragon.isTame() || dragon.isChained())) return false;
        Vec3 end = Vec3.atCenterOf(pos);
        if (dragon.distanceToSqr(end) > 50 * 50 || dragon.getControllingPassenger() != null) return false;
        return exposed(level, pos, dragon);
    }

    /** Manual streams need a clear path too, but the rider or owner need not dismount. */
    static boolean exposed(Level level, BlockPos pos, DragonBaseEntity dragon) {
        Vec3 end = Vec3.atCenterOf(pos);
        var hit = level.clip(new ClipContext(dragon.getHeadPosition(), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }

    /** Never steal an occupied dragon. A stopped or removed target is cleared by its owner. */
    static void request(BlockEntity target) {
        Level level = target.getLevel();
        if (!(target instanceof DragonBreathReceiver receiver) || level == null || level.isClientSide || target.isRemoved()) return;
        BlockPos pos = target.getBlockPos();
        if (Math.floorMod(level.getGameTime() + pos.asLong(), 20) != 0) return;
        for (DragonBaseEntity dragon : level.getEntitiesOfClass(DragonBaseEntity.class, new AABB(pos).inflate(50))) {
            if (dragon.burningTarget != null && !pos.equals(dragon.burningTarget)) continue;
            if (receiver.wantsBreath(dragon) && reachable(level, pos, dragon)) {
                dragon.burningTarget = pos.immutable();
                return;
            }
        }
    }
}
