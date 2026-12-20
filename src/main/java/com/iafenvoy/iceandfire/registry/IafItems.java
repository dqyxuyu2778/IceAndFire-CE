package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.compat.delight.DelightFoodItem;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.data.DragonArmorMaterial;
import com.iafenvoy.iceandfire.data.DragonArmorPart;
import com.iafenvoy.iceandfire.item.*;
import com.iafenvoy.iceandfire.item.ability.BuiltinAbilities;
import com.iafenvoy.iceandfire.item.armor.DragonSteelArmorItem;
import com.iafenvoy.iceandfire.item.tool.*;
import com.iafenvoy.iceandfire.registry.tag.IafBannerPatternTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Unbreakable;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static net.minecraft.world.item.DiggerItem.createAttributes;

//FIXME::Specific vararg and remove .get()
@SuppressWarnings("unused")
public final class IafItems {
    public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(IceAndFire.MOD_ID);

    //Items
    public static final DeferredItem<Item> BESTIARY = registerItem("bestiary", BestiaryItem::new);
    public static final DeferredItem<Item> MANUSCRIPT = registerItem("manuscript", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> SAPPHIRE_GEM = registerItem("sapphire_gem", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> SILVER_INGOT = registerItem("silver_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> SILVER_NUGGET = registerItem("silver_nugget", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> RAW_SILVER = registerItem("raw_silver", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> COPPER_NUGGET = registerItem("copper_nugget", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> FIRE_STEW = registerItem("fire_stew", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> FROST_STEW = registerItem("frost_stew", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LIGHTNING_STEW = registerItem("lightning_stew", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> DRAGONEGG_RED = registerItem("dragonegg_red", () -> new DragonEggItem(IafDragonColors.RED));
    public static final DeferredItem<Item> DRAGONEGG_GREEN = registerItem("dragonegg_green", () -> new DragonEggItem(IafDragonColors.GREEN));
    public static final DeferredItem<Item> DRAGONEGG_BRONZE = registerItem("dragonegg_bronze", () -> new DragonEggItem(IafDragonColors.BRONZE));
    public static final DeferredItem<Item> DRAGONEGG_GRAY = registerItem("dragonegg_gray", () -> new DragonEggItem(IafDragonColors.GRAY));
    public static final DeferredItem<Item> DRAGONEGG_BLUE = registerItem("dragonegg_blue", () -> new DragonEggItem(IafDragonColors.BLUE));
    public static final DeferredItem<Item> DRAGONEGG_WHITE = registerItem("dragonegg_white", () -> new DragonEggItem(IafDragonColors.WHITE));
    public static final DeferredItem<Item> DRAGONEGG_SAPPHIRE = registerItem("dragonegg_sapphire", () -> new DragonEggItem(IafDragonColors.SAPPHIRE));
    public static final DeferredItem<Item> DRAGONEGG_SILVER = registerItem("dragonegg_silver", () -> new DragonEggItem(IafDragonColors.SILVER));
    public static final DeferredItem<Item> DRAGONEGG_ELECTRIC = registerItem("dragonegg_electric", () -> new DragonEggItem(IafDragonColors.ELECTRIC));
    public static final DeferredItem<Item> DRAGONEGG_AMETHYST = registerItem("dragonegg_amethyst", () -> new DragonEggItem(IafDragonColors.AMETHYST));
    public static final DeferredItem<Item> DRAGONEGG_COPPER = registerItem("dragonegg_copper", () -> new DragonEggItem(IafDragonColors.COPPER));
    public static final DeferredItem<Item> DRAGONEGG_BLACK = registerItem("dragonegg_black", () -> new DragonEggItem(IafDragonColors.BLACK));
    public static final DeferredItem<Item> DRAGONSCALES_RED = registerItem("dragonscales_red", () -> new DragonScalesItem(IafDragonColors.RED));
    public static final DeferredItem<Item> DRAGONSCALES_GREEN = registerItem("dragonscales_green", () -> new DragonScalesItem(IafDragonColors.GREEN));
    public static final DeferredItem<Item> DRAGONSCALES_BRONZE = registerItem("dragonscales_bronze", () -> new DragonScalesItem(IafDragonColors.BRONZE));
    public static final DeferredItem<Item> DRAGONSCALES_GRAY = registerItem("dragonscales_gray", () -> new DragonScalesItem(IafDragonColors.GRAY));
    public static final DeferredItem<Item> DRAGONSCALES_BLUE = registerItem("dragonscales_blue", () -> new DragonScalesItem(IafDragonColors.BLUE));
    public static final DeferredItem<Item> DRAGONSCALES_WHITE = registerItem("dragonscales_white", () -> new DragonScalesItem(IafDragonColors.WHITE));
    public static final DeferredItem<Item> DRAGONSCALES_SAPPHIRE = registerItem("dragonscales_sapphire", () -> new DragonScalesItem(IafDragonColors.SAPPHIRE));
    public static final DeferredItem<Item> DRAGONSCALES_SILVER = registerItem("dragonscales_silver", () -> new DragonScalesItem(IafDragonColors.SILVER));
    public static final DeferredItem<Item> DRAGONSCALES_ELECTRIC = registerItem("dragonscales_electric", () -> new DragonScalesItem(IafDragonColors.ELECTRIC));
    public static final DeferredItem<Item> DRAGONSCALES_AMETHYST = registerItem("dragonscales_amethyst", () -> new DragonScalesItem(IafDragonColors.AMETHYST));
    public static final DeferredItem<Item> DRAGONSCALES_COPPER = registerItem("dragonscales_copper", () -> new DragonScalesItem(IafDragonColors.COPPER));
    public static final DeferredItem<Item> DRAGONSCALES_BLACK = registerItem("dragonscales_black", () -> new DragonScalesItem(IafDragonColors.BLACK));
    public static final DeferredItem<Item> DRAGON_BONE = registerItem("dragonbone", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> WITHERBONE = registerItem("witherbone", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> WITHER_SHARD = registerItem("wither_shard", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> DRAGON_SKULL_FIRE = registerItem("dragon_skull_fire", () -> new DragonSkullItem(IafDragonTypes.FIRE));
    public static final DeferredItem<Item> DRAGON_SKULL_ICE = registerItem("dragon_skull_ice", () -> new DragonSkullItem(IafDragonTypes.ICE));
    public static final DeferredItem<Item> DRAGON_SKULL_LIGHTNING = registerItem("dragon_skull_lightning", () -> new DragonSkullItem(IafDragonTypes.LIGHTNING));
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_IRON_HEAD = buildDragonArmor(DragonArmorPart.HEAD, DragonArmorMaterial.IRON);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_IRON_NECK = buildDragonArmor(DragonArmorPart.NECK, DragonArmorMaterial.IRON);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_IRON_BODY = buildDragonArmor(DragonArmorPart.BODY, DragonArmorMaterial.IRON);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_IRON_TAIL = buildDragonArmor(DragonArmorPart.TAIL, DragonArmorMaterial.IRON);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_COPPER_HEAD = buildDragonArmor(DragonArmorPart.HEAD, DragonArmorMaterial.COPPER);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_COPPER_NECK = buildDragonArmor(DragonArmorPart.NECK, DragonArmorMaterial.COPPER);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_COPPER_BODY = buildDragonArmor(DragonArmorPart.BODY, DragonArmorMaterial.COPPER);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_COPPER_TAIL = buildDragonArmor(DragonArmorPart.TAIL, DragonArmorMaterial.COPPER);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_SILVER_HEAD = buildDragonArmor(DragonArmorPart.HEAD, DragonArmorMaterial.SILVER);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_SILVER_NECK = buildDragonArmor(DragonArmorPart.NECK, DragonArmorMaterial.SILVER);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_SILVER_BODY = buildDragonArmor(DragonArmorPart.BODY, DragonArmorMaterial.SILVER);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_SILVER_TAIL = buildDragonArmor(DragonArmorPart.TAIL, DragonArmorMaterial.SILVER);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_GOLD_HEAD = buildDragonArmor(DragonArmorPart.HEAD, DragonArmorMaterial.GOLD);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_GOLD_NECK = buildDragonArmor(DragonArmorPart.NECK, DragonArmorMaterial.GOLD);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_GOLD_BODY = buildDragonArmor(DragonArmorPart.BODY, DragonArmorMaterial.GOLD);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_GOLD_TAIL = buildDragonArmor(DragonArmorPart.TAIL, DragonArmorMaterial.GOLD);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DIAMOND_HEAD = buildDragonArmor(DragonArmorPart.HEAD, DragonArmorMaterial.DIAMOND);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DIAMOND_NECK = buildDragonArmor(DragonArmorPart.NECK, DragonArmorMaterial.DIAMOND);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DIAMOND_BODY = buildDragonArmor(DragonArmorPart.BODY, DragonArmorMaterial.DIAMOND);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DIAMOND_TAIL = buildDragonArmor(DragonArmorPart.TAIL, DragonArmorMaterial.DIAMOND);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_NETHERITE_HEAD = buildDragonArmor(DragonArmorPart.HEAD, DragonArmorMaterial.NETHERITE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_NETHERITE_NECK = buildDragonArmor(DragonArmorPart.NECK, DragonArmorMaterial.NETHERITE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_NETHERITE_BODY = buildDragonArmor(DragonArmorPart.BODY, DragonArmorMaterial.NETHERITE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_NETHERITE_TAIL = buildDragonArmor(DragonArmorPart.TAIL, DragonArmorMaterial.NETHERITE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_FIRE_HEAD = buildDragonArmor(DragonArmorPart.HEAD, DragonArmorMaterial.DRAGON_STEEL_FIRE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_FIRE_NECK = buildDragonArmor(DragonArmorPart.NECK, DragonArmorMaterial.DRAGON_STEEL_FIRE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_FIRE_BODY = buildDragonArmor(DragonArmorPart.BODY, DragonArmorMaterial.DRAGON_STEEL_FIRE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_FIRE_TAIL = buildDragonArmor(DragonArmorPart.TAIL, DragonArmorMaterial.DRAGON_STEEL_FIRE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_ICE_HEAD = buildDragonArmor(DragonArmorPart.HEAD, DragonArmorMaterial.DRAGON_STEEL_ICE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_ICE_NECK = buildDragonArmor(DragonArmorPart.NECK, DragonArmorMaterial.DRAGON_STEEL_ICE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_ICE_BODY = buildDragonArmor(DragonArmorPart.BODY, DragonArmorMaterial.DRAGON_STEEL_ICE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_ICE_TAIL = buildDragonArmor(DragonArmorPart.TAIL, DragonArmorMaterial.DRAGON_STEEL_ICE);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_LIGHTNING_HEAD = buildDragonArmor(DragonArmorPart.HEAD, DragonArmorMaterial.DRAGON_STEEL_LIGHTNING);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_LIGHTNING_NECK = buildDragonArmor(DragonArmorPart.NECK, DragonArmorMaterial.DRAGON_STEEL_LIGHTNING);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_LIGHTNING_BODY = buildDragonArmor(DragonArmorPart.BODY, DragonArmorMaterial.DRAGON_STEEL_LIGHTNING);
    public static final DeferredItem<DragonArmorItem> DRAGONARMOR_DRAGONSTEEL_LIGHTNING_TAIL = buildDragonArmor(DragonArmorPart.TAIL, DragonArmorMaterial.DRAGON_STEEL_LIGHTNING);
    public static final DeferredItem<Item> DRAGON_MEAL = registerItem("dragon_meal", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> SICKLY_DRAGON_MEAL = registerItem("sickly_dragon_meal", () -> new GenericItem(1));
    public static final DeferredItem<Item> CREATIVE_DRAGON_MEAL = registerItem("creative_dragon_meal", () -> new GenericItem(2));
    public static final DeferredItem<Item> FIRE_DRAGON_FLESH = registerItem("fire_dragon_flesh", () -> new DragonFleshItem(IafDragonTypes.FIRE));
    public static final DeferredItem<Item> ICE_DRAGON_FLESH = registerItem("ice_dragon_flesh", () -> new DragonFleshItem(IafDragonTypes.ICE));
    public static final DeferredItem<Item> LIGHTNING_DRAGON_FLESH = registerItem("lightning_dragon_flesh", () -> new DragonFleshItem(IafDragonTypes.LIGHTNING));
    public static final DeferredItem<Item> FIRE_DRAGON_HEART = registerItem("fire_dragon_heart", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> ICE_DRAGON_HEART = registerItem("ice_dragon_heart", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LIGHTNING_DRAGON_HEART = registerItem("lightning_dragon_heart", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> FIRE_DRAGON_BLOOD = registerItem("fire_dragon_blood", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> ICE_DRAGON_BLOOD = registerItem("ice_dragon_blood", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LIGHTNING_DRAGON_BLOOD = registerItem("lightning_dragon_blood", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> DRAGON_STAFF = registerItem("dragon_stick", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> DRAGON_HORN = registerItem("dragon_horn", DragonHornItem::new);
    public static final DeferredItem<Item> DRAGON_FLUTE = registerItem("dragon_flute", DragonFluteItem::new);
    public static final DeferredItem<Item> SUMMONING_CRYSTAL_FIRE = registerItem("summoning_crystal_fire", SummoningCrystalItem::new);
    public static final DeferredItem<Item> SUMMONING_CRYSTAL_ICE = registerItem("summoning_crystal_ice", SummoningCrystalItem::new);
    public static final DeferredItem<Item> SUMMONING_CRYSTAL_LIGHTNING = registerItem("summoning_crystal_lightning", SummoningCrystalItem::new);
    public static final DeferredItem<Item> CHAIN = registerItem("chain", () -> new ChainItem(false));
    public static final DeferredItem<Item> CHAIN_STICKY = registerItem("chain_sticky", () -> new ChainItem(true));
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_INGOT = registerItem("dragonsteel_fire_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_INGOT = registerItem("dragonsteel_ice_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_INGOT = registerItem("dragonsteel_lightning_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> DRAGON_SEEKER = registerItem("dragon_seeker", () -> new DragonSeekerItem(DragonSeekerItem.SeekerType.NORMAL));
    public static final DeferredItem<Item> EPIC_DRAGON_SEEKER = registerItem("epic_dragon_seeker", () -> new DragonSeekerItem(DragonSeekerItem.SeekerType.EPIC));
    public static final DeferredItem<Item> LEGENDARY_DRAGON_SEEKER = registerItem("legendary_dragon_seeker", () -> new DragonSeekerItem(DragonSeekerItem.SeekerType.LEGENDARY));
    public static final DeferredItem<Item> GODLY_DRAGON_SEEKER = registerItem("godly_dragon_seeker", () -> new DragonSeekerItem(DragonSeekerItem.SeekerType.GODLY));
    public static final DeferredItem<BannerPatternItem> PATTERN_FIRE = registerItem("banner_pattern_fire", () -> new BannerPatternItem(IafBannerPatternTags.FIRE_BANNER_PATTERN, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BannerPatternItem> PATTERN_ICE = registerItem("banner_pattern_ice", () -> new BannerPatternItem(IafBannerPatternTags.ICE_BANNER_PATTERN, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BannerPatternItem> PATTERN_LIGHTNING = registerItem("banner_pattern_lightning", () -> new BannerPatternItem(IafBannerPatternTags.LIGHTNING_BANNER_PATTERN, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BannerPatternItem> PATTERN_FIRE_HEAD = registerItem("banner_pattern_fire_head", () -> new BannerPatternItem(IafBannerPatternTags.FIRE_HEAD_BANNER_PATTERN, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BannerPatternItem> PATTERN_ICE_HEAD = registerItem("banner_pattern_ice_head", () -> new BannerPatternItem(IafBannerPatternTags.ICE_HEAD_BANNER_PATTERN, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BannerPatternItem> PATTERN_LIGHTNING_HEAD = registerItem("banner_pattern_lightning_head", () -> new BannerPatternItem(IafBannerPatternTags.LIGHTNING_HEAD_BANNER_PATTERN, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DelightFoodItem> COOKED_RICE_WITH_FIRE_DRAGON_MEAT = registerItem("cooked_rice_with_fire_dragon_meat", () -> new DelightFoodItem(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).usingConvertsTo(Items.BOWL).effect(() -> new MobEffectInstance(MobEffects.SATURATION, 20 * 5), 1).effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 2), 1).build())));
    public static final DeferredItem<DelightFoodItem> COOKED_RICE_WITH_ICE_DRAGON_MEAT = registerItem("cooked_rice_with_ice_dragon_meat", () -> new DelightFoodItem(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).usingConvertsTo(Items.BOWL).effect(() -> new MobEffectInstance(MobEffects.SATURATION, 20 * 5), 1).effect(() -> new MobEffectInstance(MobEffects.JUMP, 20 * 60 * 2, 2), 1).build())));
    public static final DeferredItem<DelightFoodItem> COOKED_RICE_WITH_LIGHTNING_DRAGON_MEAT = registerItem("cooked_rice_with_lightning_dragon_meat", () -> new DelightFoodItem(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).usingConvertsTo(Items.BOWL).effect(() -> new MobEffectInstance(MobEffects.SATURATION, 20 * 5), 1).effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60 * 2, 2), 1).build())));

    //spawn Eggs
    static {
        registerItem("spawn_egg_fire_dragon", () -> new DeferredSpawnEggItem(IafEntities.FIRE_DRAGON, 0X340000, 0XA52929, new Item.Properties()));
        registerItem("spawn_egg_ice_dragon", () -> new DeferredSpawnEggItem(IafEntities.ICE_DRAGON, 0XB5DDFB, 0X7EBAF0, new Item.Properties()));
        registerItem("spawn_egg_lightning_dragon", () -> new DeferredSpawnEggItem(IafEntities.LIGHTNING_DRAGON, 0X422367, 0X725691, new Item.Properties()));
    }

    //Hidden
    public static final DeferredItem<Item> DRAGON_DEBUG_STICK = register("dragon_debug_stick", () -> new GenericItem(1));

    //Armors
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_HELMET = registerArmor("dragonsteel_fire_helmet", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_FIRE, ArmorItem.Type.HELMET));
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_CHESTPLATE = registerArmor("dragonsteel_fire_chestplate", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_FIRE, ArmorItem.Type.CHESTPLATE));
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_LEGGINGS = registerArmor("dragonsteel_fire_leggings", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_FIRE, ArmorItem.Type.LEGGINGS));
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_BOOTS = registerArmor("dragonsteel_fire_boots", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_FIRE, ArmorItem.Type.BOOTS));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_HELMET = registerArmor("dragonsteel_ice_helmet", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_ICE, ArmorItem.Type.HELMET));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_CHESTPLATE = registerArmor("dragonsteel_ice_chestplate", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_ICE, ArmorItem.Type.CHESTPLATE));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_LEGGINGS = registerArmor("dragonsteel_ice_leggings", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_ICE, ArmorItem.Type.LEGGINGS));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_BOOTS = registerArmor("dragonsteel_ice_boots", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_ICE, ArmorItem.Type.BOOTS));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_HELMET = registerArmor("dragonsteel_lightning_helmet", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_LIGHTNING, ArmorItem.Type.HELMET));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_CHESTPLATE = registerArmor("dragonsteel_lightning_chestplate", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_LIGHTNING, ArmorItem.Type.CHESTPLATE));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_LEGGINGS = registerArmor("dragonsteel_lightning_leggings", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_LIGHTNING, ArmorItem.Type.LEGGINGS));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_BOOTS = registerArmor("dragonsteel_lightning_boots", () -> new DragonSteelArmorItem(IafArmorMaterials.DRAGONSTEEL_LIGHTNING, ArmorItem.Type.BOOTS));

    //Tools&Weapons
    public static final DeferredItem<Item> DRAGONBONE_SWORD = registerToolOrWeapon("dragonbone_sword", () -> new SwordItem(IafTiers.DRAGONBONE_TOOL_MATERIAL, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONBONE_TOOL_MATERIAL, 3.0F, -2.4F))));
    public static final DeferredItem<Item> DRAGONBONE_SHOVEL = registerToolOrWeapon("dragonbone_shovel", () -> new ShovelItem(IafTiers.DRAGONBONE_TOOL_MATERIAL, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONBONE_TOOL_MATERIAL, 1.5F, -2.8F))));
    public static final DeferredItem<Item> DRAGONBONE_PICKAXE = registerToolOrWeapon("dragonbone_pickaxe", () -> new PickaxeItem(IafTiers.DRAGONBONE_TOOL_MATERIAL, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONBONE_TOOL_MATERIAL, 1.0F, -2.8F))));
    public static final DeferredItem<Item> DRAGONBONE_AXE = registerToolOrWeapon("dragonbone_axe", () -> new AxeItem(IafTiers.DRAGONBONE_TOOL_MATERIAL, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONBONE_TOOL_MATERIAL, 5.0F, -3.0F))));
    public static final DeferredItem<Item> DRAGONBONE_HOE = registerToolOrWeapon("dragonbone_hoe", () -> new HoeItem(IafTiers.DRAGONBONE_TOOL_MATERIAL, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONBONE_TOOL_MATERIAL, -4.0F, 0.0F))));
    public static final DeferredItem<Item> DRAGONBONE_ARROW = registerToolOrWeapon("dragonbone_arrow", DragonArrowItem::new);
    public static final DeferredItem<Item> DRAGON_BOW = registerToolOrWeapon("dragonbone_bow", DragonBowItem::new);
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_SWORD = registerToolOrWeapon("dragonsteel_fire_sword", () -> new ActivePostHitSwordItem(IafTiers.DRAGONSTEEL_FIRE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_FIRE, 3.0F, -2.4F)), BuiltinAbilities.DRAGONSTEEL_FIRE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_PICKAXE = registerToolOrWeapon("dragonsteel_fire_pickaxe", () -> new ActivePostHitPickaxeItem(IafTiers.DRAGONSTEEL_FIRE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_FIRE, 1.0F, -2.8F)), BuiltinAbilities.DRAGONSTEEL_FIRE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_AXE = registerToolOrWeapon("dragonsteel_fire_axe", () -> new ActivePostHitAxeItem(IafTiers.DRAGONSTEEL_FIRE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_FIRE, 5.0F, -3.0F)), BuiltinAbilities.DRAGONSTEEL_FIRE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_SHOVEL = registerToolOrWeapon("dragonsteel_fire_shovel", () -> new ActivePostHitShovelItem(IafTiers.DRAGONSTEEL_FIRE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_FIRE, 1.5F, -3.0F)), BuiltinAbilities.DRAGONSTEEL_FIRE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_FIRE_HOE = registerToolOrWeapon("dragonsteel_fire_hoe", () -> new ActivePostHitHoeItem(IafTiers.DRAGONSTEEL_FIRE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_FIRE, -4.0F, 0.0F)), BuiltinAbilities.DRAGONSTEEL_FIRE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_SWORD = registerToolOrWeapon("dragonsteel_ice_sword", () -> new ActivePostHitSwordItem(IafTiers.DRAGONSTEEL_ICE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_ICE, 3.0F, -2.4F)), BuiltinAbilities.DRAGONSTEEL_ICE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_PICKAXE = registerToolOrWeapon("dragonsteel_ice_pickaxe", () -> new ActivePostHitPickaxeItem(IafTiers.DRAGONSTEEL_ICE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_ICE, 1.0F, -2.8F)), BuiltinAbilities.DRAGONSTEEL_ICE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_AXE = registerToolOrWeapon("dragonsteel_ice_axe", () -> new ActivePostHitAxeItem(IafTiers.DRAGONSTEEL_ICE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_ICE, 5.0F, -3.0F)), BuiltinAbilities.DRAGONSTEEL_ICE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_SHOVEL = registerToolOrWeapon("dragonsteel_ice_shovel", () -> new ActivePostHitShovelItem(IafTiers.DRAGONSTEEL_ICE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_ICE, 1.5F, -3.0F)), BuiltinAbilities.DRAGONSTEEL_ICE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_ICE_HOE = registerToolOrWeapon("dragonsteel_ice_hoe", () -> new ActivePostHitHoeItem(IafTiers.DRAGONSTEEL_ICE, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_ICE, -4.0F, 0.0F)), BuiltinAbilities.DRAGONSTEEL_ICE_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_SWORD = registerToolOrWeapon("dragonsteel_lightning_sword", () -> new ActivePostHitSwordItem(IafTiers.DRAGONSTEEL_LIGHTNING, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_LIGHTNING, 3.0F, -2.4F)), BuiltinAbilities.DRAGONSTEEL_LIGHTNING_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_PICKAXE = registerToolOrWeapon("dragonsteel_lightning_pickaxe", () -> new ActivePostHitPickaxeItem(IafTiers.DRAGONSTEEL_LIGHTNING, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_LIGHTNING, 1.0F, -2.8F)), BuiltinAbilities.DRAGONSTEEL_LIGHTNING_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_AXE = registerToolOrWeapon("dragonsteel_lightning_axe", () -> new ActivePostHitAxeItem(IafTiers.DRAGONSTEEL_LIGHTNING, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_LIGHTNING, 5.0F, -3.0F)), BuiltinAbilities.DRAGONSTEEL_LIGHTNING_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_SHOVEL = registerToolOrWeapon("dragonsteel_lightning_shovel", () -> new ActivePostHitShovelItem(IafTiers.DRAGONSTEEL_LIGHTNING, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_LIGHTNING, 1.5F, -3.0F)), BuiltinAbilities.DRAGONSTEEL_LIGHTNING_TOOL));
    public static final DeferredItem<Item> DRAGONSTEEL_LIGHTNING_HOE = registerToolOrWeapon("dragonsteel_lightning_hoe", () -> new ActivePostHitHoeItem(IafTiers.DRAGONSTEEL_LIGHTNING, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.DRAGONSTEEL_LIGHTNING, -4.0F, 0.0F)), BuiltinAbilities.DRAGONSTEEL_LIGHTNING_TOOL));
    //--Legendary
    public static final DeferredItem<Item> DRAGONBONE_SWORD_FIRE = registerToolOrWeapon("dragonbone_sword_fire", () -> new ActivePostHitSwordItem(IafTiers.BLOODED_DRAGONBONE_TOOL_MATERIAL, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.BLOODED_DRAGONBONE_TOOL_MATERIAL, 3.0F, -2.4F)), BuiltinAbilities.FIRE_DRAGON_BLOOD_TOOL));
    public static final DeferredItem<Item> DRAGONBONE_SWORD_ICE = registerToolOrWeapon("dragonbone_sword_ice", () -> new ActivePostHitSwordItem(IafTiers.BLOODED_DRAGONBONE_TOOL_MATERIAL, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.BLOODED_DRAGONBONE_TOOL_MATERIAL, 3.0F, -2.4F)), BuiltinAbilities.ICE_DRAGON_BLOOD_TOOL));
    public static final DeferredItem<Item> DRAGONBONE_SWORD_LIGHTNING = registerToolOrWeapon("dragonbone_sword_lightning", () -> new ActivePostHitSwordItem(IafTiers.BLOODED_DRAGONBONE_TOOL_MATERIAL, new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(IafTiers.BLOODED_DRAGONBONE_TOOL_MATERIAL, 3.0F, -2.4F)), BuiltinAbilities.LIGHTNING_DRAGON_BLOOD_TOOL));

    public static DeferredItem<DragonArmorItem> buildDragonArmor(DragonArmorPart type, DragonArmorMaterial material) {
        return registerItem(String.format("dragonarmor_%s_%s", material.name(), type.getId()), () -> new DragonArmorItem(material, type));
    }

    public static <T extends Item> DeferredItem<T> registerBlock(String name, Supplier<T> item) {
        DeferredItem<T> r = register(name, item);
        IafCreativeModeTabs.BLOCKS_LIST.add(r);
        return r;
    }

    public static <T extends Item> DeferredItem<T> registerItem(String name, Supplier<T> item) {
        DeferredItem<T> r = register(name, item);
        IafCreativeModeTabs.ITEMS_LIST.add(r);
        return r;
    }

    public static <T extends Item> DeferredItem<T> registerToolOrWeapon(String name, Supplier<T> item) {
        DeferredItem<T> r = register(name, item);
        IafCreativeModeTabs.TOOLS_WEAPONS_LIST.add(r);
        return r;
    }

    public static <T extends Item> DeferredItem<T> registerArmor(String name, Supplier<T> item) {
        DeferredItem<T> r = register(name, item);
        IafCreativeModeTabs.ARMORS_LIST.add(r);
        return r;
    }

    public static Item.Properties cosmeticArmorProperties(Item.Properties properties) {
        if (!IafCommonConfig.INSTANCE.armors.cosmeticArmorUnbreakable.getValue()) return properties;
        return properties.durability(1).component(DataComponents.UNBREAKABLE, new Unbreakable(false));
    }

    static <T extends Item> DeferredItem<T> register(String name, Supplier<T> item) {
        return REGISTRY.register(name, item);
    }
}
