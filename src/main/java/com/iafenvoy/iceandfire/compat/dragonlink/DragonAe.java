package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.AECapabilities;
import appeng.api.stacks.AEKeyType;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.items.storage.BasicStorageCell;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** ME cells and forge work without LDLib2 or Astral Sorcery. */
final class DragonAe {
    private DragonAe() {}
    static final DeferredRegister<AEKeyType> KEYS = DeferredRegister.create(AEKeyType.REGISTRY_KEY, DragonLink.ID);
    static final DeferredBlock<PortBlock> PORT = DragonLink.BLOCKS.register("me_forge_interface",
            () -> new PortBlock(DragonLink.housing()));
    static final Supplier<BlockEntityType<PortEntity>> PORT_ENTITY = DragonLink.ENTITIES.register("me_forge_interface",
            () -> BlockEntityType.Builder.of(PortEntity::new, PORT.get()).build(null));
    static final Map<String, DeferredBlock<Block>> CORES = new LinkedHashMap<>();
    static final Map<Integer, DeferredItem<BasicStorageCell>> CELLS = new LinkedHashMap<>();

    static void install(IEventBus bus) {
        DragonLink.ITEMS.registerSimpleBlockItem(PORT);
        KEYS.register("dragon_breath", () -> BreathKey.TYPE);
        KEYS.register(bus);
        int n = 0;
        for (int k : new int[]{1,4,16,64,256}) {
            double drain = 0.5 * ++n;
            CELLS.put(k, DragonLink.ITEMS.register("dragon_breath_cell_" + k + "k", () ->
                    new BasicStorageCell(new Item.Properties().stacksTo(1), drain, k, 8*k, 18, BreathKey.TYPE)));
        }
        bus.addListener(DragonAe::common);
        bus.addListener(DragonAe::capabilities);
    }

    static void registerSpecies(DragonDefinition def) {
        BreathKey.register(def);
        var core = DragonLink.BLOCKS.<Block>register("me_dragonforge_" + def.id() + "_core",
                () -> new ForgeCoreBlock(DragonLink.housing()));
        CORES.put(def.id(), core);
        DragonLink.ITEMS.registerSimpleBlockItem(core);
    }

    static ItemStack icon() { return PORT.get().asItem().getDefaultInstance(); }

    private static void common(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> AEBaseBlockEntity.registerBlockEntityItem(PORT_ENTITY.get(), PORT.get().asItem()));
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, PORT_ENTITY.get(), (entity, ctx) -> entity);
        // Only expose the inward face touching this forge's own communications block.
        for (var core : CORES.values()) {
            event.registerBlock(AECapabilities.CRAFTING_MACHINE, (level, pos, state, be, side) -> {
                if (side == null || side.getAxis().isVertical()) return null;
                var adjacent = pos.relative(side);
                if (!level.isLoaded(adjacent) || !(level.getBlockEntity(adjacent) instanceof PortEntity port))
                    return null;
                return port.coreTarget(side);
            }, core.get());
        }
    }
}
