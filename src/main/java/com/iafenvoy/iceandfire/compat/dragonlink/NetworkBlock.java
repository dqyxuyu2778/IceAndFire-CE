package com.iafenvoy.iceandfire.compat.dragonlink;

import net.minecraft.core.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

abstract class NetworkBlock extends BaseEntityBlock {
    static final net.minecraft.world.level.block.state.properties.EnumProperty<VisualSkin> SKIN =
            net.minecraft.world.level.block.state.properties.EnumProperty.create("skin", VisualSkin.class);
    NetworkBlock(Properties properties) {
        super(properties);
        var state = stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        registerDefaultState(state.hasProperty(SKIN) ? state.setValue(SKIN, VisualSkin.UNFORMED) : state);
    }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, SKIN);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,ctx.getHorizontalDirection().getOpposite());
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack item) {
        super.setPlacedBy(level,pos,state,placer,item);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof NetworkEntity machine) {
            if (placer instanceof Player player) machine.getMainNode().setOwningPlayer(player);
            if (machine instanceof PortEntity port) port.loadCarriedOrder(item);
        }
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof NetworkEntity machine)
            machine.dropContents();
        super.onRemove(state,level,pos,next,moving);
    }
}
