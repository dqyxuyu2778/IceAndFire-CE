package com.iafenvoy.iceandfire.item.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A point one texel inside the exposed intake. Never target the back of a forge. */
final class ForgeMouth {
    private ForgeMouth() {}

    static @Nullable Vec3 exposedPoint(BlockPos core, BlockPos input, Vec3 head) {
        int dx = input.getX()-core.getX(), dz = input.getZ()-core.getZ();
        if (input.getY()!=core.getY() || Math.abs(dx)+Math.abs(dz)!=1) return null;
        Vec3 center = Vec3.atCenterOf(input);
        if ((head.x-center.x)*dx + (head.z-center.z)*dz <= .5) return null;
        return center.add(dx*(7.0/16.0), 0, dz*(7.0/16.0));
    }
}
