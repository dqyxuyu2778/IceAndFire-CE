package com.iafenvoy.iceandfire.registry.tag;

import com.iafenvoy.iceandfire.IceAndFire;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

public final class IafBiomeTags {
    public static final TagKey<Biome> EMPTY = create("empty");




    private static TagKey<Biome> create(final String name) {
        return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, name));
    }
}
