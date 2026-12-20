package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.*;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.DefaultedMappedRegistry;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

import java.util.Locale;

public final class IafRegistries {
    public static final DefaultedRegistry<BestiaryPage> BESTIARY_PAGE = create(String.format(Locale.ROOT, "%s:introduction", IceAndFire.MOD_ID), IafResourceKeys.BESTIARY_PAGE);
    public static final DefaultedRegistry<DragonColor> DRAGON_COLOR = create(String.format(Locale.ROOT, "%s:red", IceAndFire.MOD_ID), IafResourceKeys.DRAGON_COLOR);
    public static final DefaultedRegistry<DragonType> DRAGON_TYPE = create(String.format(Locale.ROOT, "%s:fire", IceAndFire.MOD_ID), IafResourceKeys.DRAGON_TYPE);

    private static <T> DefaultedRegistry<T> create(String defaultId, ResourceKey<Registry<T>> key) {
        return new DefaultedMappedRegistry<>(defaultId, key, Lifecycle.stable(), false);
    }
}
