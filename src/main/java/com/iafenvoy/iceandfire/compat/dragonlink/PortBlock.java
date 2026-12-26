package com.iafenvoy.iceandfire.compat.dragonlink;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import appeng.menu.locator.MenuLocators;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.item.ItemStack;

final class PortBlock extends NetworkBlock {
    private static final MapCodec<PortBlock> CODEC=simpleCodec(PortBlock::new);
    static final ForgeSkinProperty FORGE_SKIN = new ForgeSkinProperty();
    PortBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FORGE_SKIN, FORGE_SKIN.forSpecies(null)));
    }
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, FORGE_SKIN);
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public PortEntity newBlockEntity(BlockPos pos, BlockState state) { return new PortEntity(pos,state); }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PortEntity port)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer) port.openMenu(player,MenuLocators.forBlockEntity(port));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                             BlockPos from, boolean moving) {
        super.neighborChanged(state,level,pos,block,from,moving);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PortEntity port) {
            port.getLogic().updateRedstoneState();
            port.shapeChanged();
        }
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type,DragonAe.PORT_ENTITY.get(),(world,pos,here,port) -> port.tickForge());
    }

    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        var drops=super.getDrops(state,builder);
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PortEntity port)
            drops.stream().filter(stack -> stack.is(asItem())).findFirst().ifPresent(port::saveCarriedOrder);
        return drops;
    }
}
