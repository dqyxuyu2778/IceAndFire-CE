package com.iafenvoy.iceandfire.compat.dragonlink;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import com.iafenvoy.iceandfire.api.DragonDefaults;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.*;

import java.io.InputStream;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Internal feature of the iceandfire container. No second mod entry or external DragonLink jar. */
public final class DragonLink {
    private DragonLink() {}
    public static final String ID = IceAndFire.MOD_ID;
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ID);
    static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ID);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    static final Map<String, Blood> BLOOD = new LinkedHashMap<>();
    private static LinkFeatures features;

    static Block.Properties housing() {
        return Block.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(4, 8).noOcclusion().requiresCorrectToolForDrops();
    }

    public static void install(IEventBus bus) {
        install(bus, LinkFeatures.detect());
    }

    static LinkFeatures features() {
        if (features == null) throw new IllegalStateException("Dragon integrations have not been initialized");
        return features;
    }

    static void install(IEventBus bus, LinkFeatures active) {
        if (features != null) throw new IllegalStateException("Duplicate dragon integrations");
        features = active;
        if (active.ae()) DragonAe.install(bus);
        if (active.nest()) DragonNest.install(bus);
        if (active.astral()) AstralLink.install(bus);
        TABS.register("dragonlink", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.iceandfire.dragonlink"))
                .icon(DragonLink::tabIcon)
                .displayItems((parameters, output) -> ITEMS.getEntries().forEach(entry -> output.accept(entry.get())))
                .build());
        for (var register : List.of(ITEMS, BLOCKS, FLUIDS, TYPES, ENTITIES, TABS)) register.register(bus);
        // CustomDragons freezes both the KubeJS and JSON definitions at HIGHEST.
        bus.addListener(EventPriority.LOW, DragonLink::onCatalog);
    }

    public static Map<String, Supplier<InputStream>> defaults(boolean client) {
        return defaults(DragonCatalog.all(), client, features());
    }

    static Map<String, Supplier<InputStream>> defaults(Collection<DragonDefinition> dragons, boolean client,
                                                        LinkFeatures active) {
        return DragonDefaults.generate(dragons, client, LinkDefaults.generate(dragons, client, active));
    }

    private static ItemStack tabIcon() {
        if (features().nest()) return DragonNest.icon();
        if (features().ae()) return DragonAe.icon();
        return BLOOD.get("fire").bucket.get().getDefaultInstance();
    }

    static void onCatalog(NewRegistryEvent event) {
        for (var def : DragonCatalog.all()) {
            if (features().ae()) DragonAe.registerSpecies(def);
            for (String form : LinkDefaults.FORMS)
                ITEMS.registerSimpleItem("dragonsteel_" + def.id() + "_" + form, new Item.Properties());
            // Bottled blood already exists in the item registry. The liquid has no BlockItem.
            BLOOD.put(def.id(), new Blood(def));
        }
    }
}
