package com.iafenvoy.iceandfire.item.armor;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.registry.IafArmorMaterials;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class DragonSteelArmorItem extends ArmorItem {
    private final boolean lightningProof;

    public DragonSteelArmorItem(Holder<ArmorMaterial> material, Type slot) {
        this(material, slot, material == IafArmorMaterials.DRAGONSTEEL_LIGHTNING);
    }

    public DragonSteelArmorItem(Holder<ArmorMaterial> material, Type slot, boolean lightningProof) {
        super(material, slot, IafItems.cosmeticArmorProperties(new Properties().durability(switch (slot) {
            case HELMET -> IafCommonConfig.INSTANCE.armors.dragonsteelHelmetDurability.getValue();
            case CHESTPLATE -> IafCommonConfig.INSTANCE.armors.dragonsteelChestplateDurability.getValue();
            case LEGGINGS -> IafCommonConfig.INSTANCE.armors.dragonsteelLeggingsDurability.getValue();
            case BOOTS -> IafCommonConfig.INSTANCE.armors.dragonsteelBootsDurability.getValue();
            case BODY -> 0;
        })));
        this.lightningProof = lightningProof;
    }

    /** Other lightning species may inherit the bonus, but a mixed set must never activate it. */
    public static boolean hasLightningSet(LivingEntity wearer) {
        if (!(wearer.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof DragonSteelArmorItem head)
                || !head.lightningProof || head.getType() != Type.HELMET) return false;
        return head.matches(wearer, EquipmentSlot.CHEST, Type.CHESTPLATE)
                && head.matches(wearer, EquipmentSlot.LEGS, Type.LEGGINGS)
                && head.matches(wearer, EquipmentSlot.FEET, Type.BOOTS);
    }

    private boolean matches(LivingEntity wearer, EquipmentSlot slot, Type type) {
        return wearer.getItemBySlot(slot).getItem() instanceof DragonSteelArmorItem piece
                && piece.getType() == type && piece.getMaterial().equals(getMaterial());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag type) {
        super.appendHoverText(stack, context, tooltip, type);
        if (IafCommonConfig.INSTANCE.armors.dragonSteelBreathReduction.getValue())
            tooltip.add(Component.translatable("item.dragonscales_armor.desc").withStyle(ChatFormatting.GRAY));
    }
}
