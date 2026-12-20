package com.iafenvoy.iceandfire.registry.tag;

import com.iafenvoy.iceandfire.IceAndFire;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class IafItemTags {
    public static final TagKey<Item> DRAGON_ARROWS = create("dragon_arrows");
    public static final TagKey<Item> DRAGON_BLOODS = create("dragon_bloods");
    public static final TagKey<Item> DRAGON_HEARTS = create("dragon_hearts");
    public static final TagKey<Item> TEMPT_DRAGON = create("tempt_dragon");

    private static TagKey<Item> create(final String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, name));
    }
}
