package com.iafenvoy.iceandfire.item;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.DragonArmorMaterial;
import com.iafenvoy.iceandfire.data.DragonArmorPart;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

public class DragonArmorItem extends Item {
    public final DragonArmorMaterial type;
    public final DragonArmorPart dragonSlot;
    public final String name;

    public DragonArmorItem(DragonArmorMaterial type, DragonArmorPart dragonSlot) {
        super(type.fireProof() ? new Properties().fireResistant() : new Properties());
        this.type = type;
        this.dragonSlot = dragonSlot;
        this.name = "dragonarmor_" + type.name();
    }

    @Override
    public @NotNull String getDescriptionId() {
        return "item." + IceAndFire.MOD_ID + "." + this.name;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag type) {
        super.appendHoverText(stack, context, tooltip, type);
        String words = "dragon.armor_" + this.dragonSlot.name().toLowerCase(Locale.ROOT);
        tooltip.add(Component.translatable(words).withStyle(ChatFormatting.GRAY));
    }
}
