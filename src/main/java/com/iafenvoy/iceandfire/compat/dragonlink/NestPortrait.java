package com.iafenvoy.iceandfire.compat.dragonlink;

import com.iafenvoy.iceandfire.api.DragonInHorn;
import com.iafenvoy.iceandfire.registry.IafDataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

/** Render-only identity. Never synchronize horn contents, dragon UUID, owner or inventory. */
record NestPortrait(String species, String variant, int stage, boolean male) {
    static NestPortrait inspect(ItemStack stack, DragonInHorn horn) {
        if (horn == null) return null;
        var data = stack.get(IafDataComponents.DRAGON_HORN.get());
        if (data == null) return null;
        var tag = data.entityData();
        return new NestPortrait(horn.species().id(), tag.getString("Variant"), horn.stage(), tag.getBoolean("Gender"));
    }

    static void write(RegistryFriendlyByteBuf buf, NestPortrait portrait) {
        buf.writeBoolean(portrait != null);
        if (portrait != null) {
            buf.writeUtf(portrait.species());
            buf.writeUtf(portrait.variant());
            buf.writeByte(portrait.stage());
            buf.writeBoolean(portrait.male());
        }
    }

    static NestPortrait read(RegistryFriendlyByteBuf buf) {
        return !buf.readBoolean() ? null : new NestPortrait(buf.readUtf(), buf.readUtf(),
                Math.clamp(buf.readUnsignedByte(), 1, 5), buf.readBoolean());
    }
}
