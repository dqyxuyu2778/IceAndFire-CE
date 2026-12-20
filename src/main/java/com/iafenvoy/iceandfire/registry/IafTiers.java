package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

public enum IafTiers implements Tier {
    DRAGONBONE_TOOL_MATERIAL("dragon_bone", 1660, 4.0F, 10.0F, 22, BlockTags.INCORRECT_FOR_DIAMOND_TOOL),
    BLOODED_DRAGONBONE_TOOL_MATERIAL("blooded_dragon_bone", 2000, 5.5F, 10F, 22, BlockTags.INCORRECT_FOR_DIAMOND_TOOL),
    DRAGONSTEEL_FIRE("dragon_steel_fire", IafCommonConfig.INSTANCE.armors.dragonSteelBaseDurability.getValue(), IafCommonConfig.INSTANCE.armors.dragonSteelBaseDamage.getValue().floatValue() - 1, 10F, 21, BlockTags.INCORRECT_FOR_NETHERITE_TOOL),
    DRAGONSTEEL_ICE("dragon_steel_ice", IafCommonConfig.INSTANCE.armors.dragonSteelBaseDurability.getValue(), IafCommonConfig.INSTANCE.armors.dragonSteelBaseDamage.getValue().floatValue() - 1, 10F, 21, BlockTags.INCORRECT_FOR_NETHERITE_TOOL),
    DRAGONSTEEL_LIGHTNING("dragon_steel_lightning", IafCommonConfig.INSTANCE.armors.dragonSteelBaseDurability.getValue(), IafCommonConfig.INSTANCE.armors.dragonSteelBaseDamage.getValue().floatValue() - 1, 10F, 21, BlockTags.INCORRECT_FOR_NETHERITE_TOOL);

    private final String name;
    private final int durability;
    private final float damage;
    private final float speed;
    private final int enchantability;
    private final TagKey<Block> inverted;
    private Ingredient ingredient = Ingredient.of(Items.AIR);

    IafTiers(String name, int durability, float damage, float speed, int enchantability, TagKey<Block> inverted) {
        this.name = name;
        this.durability = durability;
        this.damage = damage;
        this.speed = speed;
        this.enchantability = enchantability;
        this.inverted = inverted;
    }

    public String getName() {
        return this.name;
    }

    @Override
    public int getUses() {
        return this.durability;
    }

    @Override
    public float getSpeed() {
        return this.speed;
    }

    @Override
    public float getAttackDamageBonus() {
        return this.damage;
    }

    @Override
    public @NotNull TagKey<Block> getIncorrectBlocksForDrops() {
        return this.inverted;
    }

    @Override
    public int getEnchantmentValue() {
        return this.enchantability;
    }

    @Override
    public @NotNull Ingredient getRepairIngredient() {
        return this.ingredient == null ? Ingredient.EMPTY : this.ingredient;
    }

    public void setRepairMaterial(Ingredient ingredient) {
        this.ingredient = ingredient;
    }

    public static void init() {
        DRAGONBONE_TOOL_MATERIAL.setRepairMaterial(Ingredient.of(IafItems.DRAGON_BONE.get()));
        BLOODED_DRAGONBONE_TOOL_MATERIAL.setRepairMaterial(Ingredient.of(IafItems.DRAGON_BONE.get()));
        DRAGONSTEEL_FIRE.setRepairMaterial(Ingredient.of(IafItems.DRAGONSTEEL_FIRE_INGOT.get()));
        DRAGONSTEEL_ICE.setRepairMaterial(Ingredient.of(IafItems.DRAGONSTEEL_ICE_INGOT.get()));
        DRAGONSTEEL_LIGHTNING.setRepairMaterial(Ingredient.of(IafItems.DRAGONSTEEL_LIGHTNING_INGOT.get()));
    }
}
