package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.networking.GridFlags;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import net.minecraft.core.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

abstract class NetworkEntity extends AENetworkedBlockEntity {
    NetworkEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type,pos,state);
        getMainNode().setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(0);
    }
    abstract void dropContents();
    // Use vanilla blockstate rendering. Never send or store a dragon, a pattern or an order for the skin.
    private boolean visualReady;
    @Override public void onReady() {
        super.onReady();
        if (level != null && !level.isClientSide && !isRemoved()) {
            visualReady = true;
            restoreSkin();
        }
    }
    abstract void restoreSkin();
    final <S extends Comparable<S>> void showSkin(net.minecraft.world.level.block.state.properties.Property<S> property, S next) {
        if (!visualReady || level == null || level.isClientSide || isRemoved()) return;
        var here = level.getBlockState(worldPosition);
        if (!here.is(getBlockState().getBlock()) || !here.hasProperty(property)
                || here.getValue(property).equals(next)) return;
        level.setBlock(worldPosition, here.setValue(property, next),
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS |
                net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
    }

}
