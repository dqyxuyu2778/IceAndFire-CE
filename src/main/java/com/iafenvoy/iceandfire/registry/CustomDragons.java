package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.*;
import com.iafenvoy.iceandfire.item.*;
import com.iafenvoy.iceandfire.item.block.ElementalFlowerBlock;
import com.iafenvoy.iceandfire.item.block.GenericBlock;
import com.iafenvoy.iceandfire.item.block.DragonScalesBlock;
import com.iafenvoy.iceandfire.render.texture.DragonTextureProvider;
import net.minecraft.ChatFormatting;
import com.iafenvoy.iceandfire.registry.tag.IafItemTags;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.NewRegistryEvent;

import java.util.*;
import java.util.function.Supplier;

/** Runs after startup scripts, before the first deferred supplier is resolved. */
public final class CustomDragons {
    private CustomDragons() {}
    public static final List<Supplier<EntityType<FireDragonEntity>>> FIRE = new ArrayList<>();
    public static final List<Supplier<EntityType<IceDragonEntity>>> ICE = new ArrayList<>();
    public static final List<Supplier<EntityType<LightningDragonEntity>>> LIGHTNING = new ArrayList<>();
    private static final List<Supplier<Block>> CORES = new ArrayList<>(), INPUTS = new ArrayList<>(), BRICKS = new ArrayList<>();
    private static final Map<String, Supplier<? extends EntityType<? extends DragonBaseEntity>>> ENTITIES = new HashMap<>();
    private static final Map<String, Supplier<Item>> ITEMS = new HashMap<>();

    // registerGoals runs in the Mob constructor, before DragonBaseEntity sets its dragonType.
    private static final Map<ResourceLocation, Supplier<Item>> BREEDING_STEWS = new HashMap<>();

    public static void register(NewRegistryEvent event) {
        DragonCatalog.freeze(FMLPaths.CONFIGDIR.get().resolve("iceandfire/dragon_types"));
        for (DragonDefinition def : DragonCatalog.all()) if (!def.builtIn()) register(def);
        DragonColor.initArmors();
    }

    private static void register(DragonDefinition def) {
        String id = def.id();
        var crystal = IafItems.registerItem("summoning_crystal_" + id, SummoningCrystalItem::new);
        var skull = IafItems.registerItem("dragon_skull_" + id, () -> new DragonSkullItem(type(id)));
        DragonType type = Registry.register(IafRegistries.DRAGON_TYPE, IceAndFire.id(id),
                new DragonType(id, world -> entity(def).create(world), skull::get, crystal::get, def.piscivore()));
        for (var v : def.variants()) {
            var egg = IafItems.registerItem("dragonegg_" + v.id(), () -> new DragonEggItem(DragonColor.getById(v.id())));
            IafBlocks.register("dragonscale_" + v.id(), () -> new DragonScalesBlock(DragonColor.getById(v.id())));
            var scales = IafItems.registerItem("dragonscales_" + v.id(), () -> new DragonScalesItem(DragonColor.getById(v.id())));
            Registry.register(IafRegistries.DRAGON_COLOR, IceAndFire.id(v.id()),
                    new DragonColor(v.id(), ChatFormatting.getByName(v.formatting()), type,
                            DragonTextureProvider::new, egg::get, scales::get));
        }

        switch (def.base()) {
            case "fire" -> { var holder = IafEntities.<FireDragonEntity>build(def.dragonId(), (e, w) -> new FireDragonEntity(e, w, type), MobCategory.CREATURE, true, 0.78F, 1.2F, 256); FIRE.add(holder); ENTITIES.put(id, holder); }
            case "ice" -> { var holder = IafEntities.<IceDragonEntity>build(def.dragonId(), (e, w) -> new IceDragonEntity(e, w, type), MobCategory.CREATURE, false, 0.78F, 1.2F, 256); ICE.add(holder); ENTITIES.put(id, holder); }
            case "lightning" -> { var holder = IafEntities.<LightningDragonEntity>build(def.dragonId(), (e, w) -> new LightningDragonEntity(e, w, type), MobCategory.CREATURE, false, 0.78F, 1.2F, 256); LIGHTNING.add(holder); ENTITIES.put(id, holder); }
            default -> throw new IllegalArgumentException(def.base());
        }
        IafItems.registerItem("spawn_egg_" + def.dragonId(), () -> new DeferredSpawnEggItem(() -> entity(def), def.tint(), 0x373B40, new Item.Properties()));
        ITEMS.put(def.bloodId(), IafItems.registerItem(def.bloodId(), () -> new Item(new Item.Properties())));
        ITEMS.put(def.dragonId() + "_heart", IafItems.registerItem(def.dragonId() + "_heart", () -> new Item(new Item.Properties())));
        ITEMS.put(def.dragonId() + "_flesh", IafItems.registerItem(def.dragonId() + "_flesh", () -> new DragonFleshItem(type)));
        if (def.breedingLily()) {
            IafBlocks.register(def.lilyId(), () -> new ElementalFlowerBlock(def.base()));
            BREEDING_STEWS.put(IceAndFire.id(def.dragonId()),
                    IafItems.registerItem(def.stewId(), () -> new Item(new Item.Properties())));
        }
        var ingot = IafItems.registerItem(def.steelId(), () -> new Item(new Item.Properties()));
        DragonEquipment.register(def, ingot);
        IafBlocks.register("dragonsteel_" + id + "_block", () -> GenericBlock.builder(10.0F, 1000.0F, SoundType.METAL, MapColor.METAL, null, null, false));
        BRICKS.add(IafBlocks.forgeBrick(type));
        INPUTS.add(IafBlocks.forgeInput(type));
        CORES.add(IafBlocks.forgeCore(type, true));
        CORES.add(IafBlocks.forgeCore(type, false));
    }

    private static DragonType type(String id) {
        return IafRegistries.DRAGON_TYPE.getOptional(IceAndFire.id(id)).orElseThrow();
    }
    private static EntityType<? extends DragonBaseEntity> entity(DragonDefinition def) {
        return ENTITIES.get(def.id()).get();
    }

    public static Item breedingFood(EntityType<?> entity, Supplier<Item> original) {
        return BREEDING_STEWS.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(entity), original).get();
    }

    public static Ingredient temptation(EntityType<?> entity) {
        var stew = BREEDING_STEWS.get(BuiltInRegistries.ENTITY_TYPE.getKey(entity));
        return stew == null ? Ingredient.of(IafItemTags.TEMPT_DRAGON) : Ingredient.of(stew.get());
    }

    public static Item drop(DragonType type, String suffix, Supplier<Item> fallback) {
        return ITEMS.getOrDefault(type.name() + "_dragon_" + suffix, fallback).get();
    }
    static Block[] blocks(String kind, Block... original) {
        var additions = switch (kind) { case "core" -> CORES; case "input" -> INPUTS; case "brick" -> BRICKS; default -> throw new IllegalArgumentException(kind); };
        Block[] blocks = Arrays.copyOf(original, original.length + additions.size());
        for (int i = 0; i < additions.size(); i++) blocks[original.length+i] = additions.get(i).get();
        return blocks;
    }
}
