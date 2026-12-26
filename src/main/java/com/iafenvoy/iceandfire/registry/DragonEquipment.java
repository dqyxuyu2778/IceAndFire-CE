package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.api.DragonDefinition;
import com.iafenvoy.iceandfire.api.DragonGear;
import com.iafenvoy.iceandfire.data.DragonArmorMaterial;
import com.iafenvoy.iceandfire.data.DragonArmorPart;
import com.iafenvoy.iceandfire.item.ability.BuiltinAbilities;
import com.iafenvoy.iceandfire.item.ability.PostHitAbility;
import com.iafenvoy.iceandfire.item.armor.DragonSteelArmorItem;
import com.iafenvoy.iceandfire.item.tool.*;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

import java.util.*;
import java.util.function.Supplier;

/** Custom species have their own repair materials and wearables, but inherit native hit mechanics. */
final class DragonEquipment {
    private DragonEquipment() {}

    record PlayerSet(String base, List<Supplier<? extends Item>> items) {}
    static final List<PlayerSet> PLAYER_SETS = new ArrayList<>();

    private record Effects(IafTiers tier, PostHitAbility steel, PostHitAbility blood) {
        static Effects forBase(String base) {
            return switch (base) {
                case "fire" -> new Effects(IafTiers.DRAGONSTEEL_FIRE,
                        BuiltinAbilities.DRAGONSTEEL_FIRE_TOOL, BuiltinAbilities.FIRE_DRAGON_BLOOD_TOOL);
                case "ice" -> new Effects(IafTiers.DRAGONSTEEL_ICE,
                        BuiltinAbilities.DRAGONSTEEL_ICE_TOOL, BuiltinAbilities.ICE_DRAGON_BLOOD_TOOL);
                case "lightning" -> new Effects(IafTiers.DRAGONSTEEL_LIGHTNING,
                        BuiltinAbilities.DRAGONSTEEL_LIGHTNING_TOOL, BuiltinAbilities.LIGHTNING_DRAGON_BLOOD_TOOL);
                default -> throw new IllegalArgumentException(base);
            };
        }
    }

    static void register(DragonDefinition def, Supplier<? extends Item> ingot) {
        String species = def.id();
        var armor = IafArmorMaterials.dragonsteel(species, ingot);
        var barding = new DragonArmorMaterial("dragon_steel_" + species, 10, false, true);
        List<Supplier<? extends Item>> set = new ArrayList<>(4);
        // Never force the item registry or the configured tool tiers during NewRegistryEvent.
        Supplier<Effects> effects = new MemorizeSupplier<>(() -> Effects.forBase(def.base()));
        Supplier<Tier> tier = new MemorizeSupplier<>(() -> {
            IafTiers base = effects.get().tier();
            return new SimpleTier(base.getIncorrectBlocksForDrops(), base.getUses(), base.getSpeed(),
                    base.getAttackDamageBonus(), base.getEnchantmentValue(),
                    new MemorizeSupplier<>(() -> Ingredient.of(ingot.get())));
        });
        for (DragonGear piece : DragonGear.values()) {
            String id = piece.id(species);
            switch (piece.group) {
                case ARMOR -> set.add(IafItems.registerArmor(id, () ->
                        new DragonSteelArmorItem(armor, ArmorItem.Type.valueOf(piece.name()), def.base().equals("lightning"))));
                case BARDING -> IafItems.buildDragonArmor(DragonArmorPart.valueOf(piece.name()), barding);
                case TOOL -> IafItems.registerToolOrWeapon(id, () -> tool(piece, tier.get(), effects.get().steel()));
                case BLOOD -> IafItems.registerToolOrWeapon(id, () ->
                        tool(piece, IafTiers.BLOODED_DRAGONBONE_TOOL_MATERIAL, effects.get().blood()));
            }
        }
        PLAYER_SETS.add(new PlayerSet(def.base(), List.copyOf(set)));
    }

    private static Item.Properties attributes(Tier tier, float damage, float speed) {
        return new Item.Properties().component(DataComponents.ATTRIBUTE_MODIFIERS,
                DiggerItem.createAttributes(tier, damage, speed));
    }

    private static Item tool(DragonGear piece, Tier tier, PostHitAbility hit) {
        return switch (piece) {
            case SWORD, BLOOD_SWORD -> new ActivePostHitSwordItem(tier, attributes(tier, 3, -2.4F), hit);
            case PICKAXE -> new ActivePostHitPickaxeItem(tier, attributes(tier, 1, -2.8F), hit);
            case AXE -> new ActivePostHitAxeItem(tier, attributes(tier, 5, -3), hit);
            case SHOVEL -> new ActivePostHitShovelItem(tier, attributes(tier, 1.5F, -3), hit);
            case HOE -> new ActivePostHitHoeItem(tier, attributes(tier, -4, 0), hit);
            default -> throw new IllegalArgumentException("Not a tool: " + piece);
        };
    }
}
