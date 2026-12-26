package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Formed cores open the adjacent interface without creating a second inventory. */
final class ForgeCoreBlock extends Block {
    ForgeCoreBlock(Properties properties) { super(properties); }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,
                                                         Player player,BlockHitResult hit) {
        var port = linkedPort(level, pos);
        if (port == null) return InteractionResult.PASS;
        if (player instanceof ServerPlayer) port.openMenu(player, MenuLocators.forBlockEntity(port));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // Menus and Jade resolve the same formed structure. Never force a chunk or create a second node.
    static PortEntity linkedPort(Level level, BlockPos pos) {
        for (var side:Direction.Plane.HORIZONTAL) {
            var at=pos.relative(side);
            if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof PortEntity port)) continue;
            var shape=ForgeStructure.find(level,at);
            if (shape==null || shape.toCore()!=side.getOpposite()) continue;
            return port;
        }
        return null;
    }
}
