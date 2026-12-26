package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.AECapabilities;
import appeng.blockentity.AEBaseBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.function.Supplier;

/** The LDLib2 menu must be available on both sides of the connection. */
final class DragonNest {
    private DragonNest() {}
    static final DeferredBlock<NestBlock> NEST = DragonLink.BLOCKS.register("me_dragon_nest",
            () -> new NestBlock(DragonLink.housing()));
    static final Supplier<BlockEntityType<NestEntity>> NEST_ENTITY = DragonLink.ENTITIES.register("me_dragon_nest",
            () -> BlockEntityType.Builder.of(NestEntity::new, NEST.get()).build(null));

    static void install(IEventBus bus) {
        DragonLink.ITEMS.registerSimpleBlockItem(NEST);
        bus.addListener(DragonNest::common);
        bus.addListener(DragonNest::capabilities);
    }

    static ItemStack icon() { return NEST.get().asItem().getDefaultInstance(); }

    private static void common(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> AEBaseBlockEntity.registerBlockEntityItem(NEST_ENTITY.get(), NEST.get().asItem()));
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, NEST_ENTITY.get(), (entity, ctx) -> entity);
    }
}
