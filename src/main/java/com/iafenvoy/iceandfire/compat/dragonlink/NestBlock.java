package com.iafenvoy.iceandfire.compat.dragonlink;

import com.mojang.serialization.MapCodec;
import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;


final class NestBlock extends NetworkBlock implements BlockUIMenuType.BlockUI {
    private static final MapCodec<NestBlock> CODEC=simpleCodec(NestBlock::new);
    NestBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public NestEntity newBlockEntity(BlockPos pos, BlockState state) { return new NestEntity(pos,state); }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof NestEntity)
            BlockUIMenuType.openUI(server,pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return NetworkUI.open(holder);
    }
}
