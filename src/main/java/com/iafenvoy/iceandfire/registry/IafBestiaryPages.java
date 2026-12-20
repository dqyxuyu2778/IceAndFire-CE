package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.BestiaryPage;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

public final class IafBestiaryPages {
    public static final BestiaryPage INTRODUCTION = register("introduction", 2);
    public static final BestiaryPage FIRE_DRAGON = register("firedragon", 4);
    public static final BestiaryPage FIRE_DRAGON_EGG = register("firedragonegg", 1);
    public static final BestiaryPage ICE_DRAGON = register("icedragon", 4);
    public static final BestiaryPage ICE_DRAGON_EGG = register("icedragonegg", 1);
    public static final BestiaryPage LIGHTNING_DRAGON = register("lightningdragon", 5);
    public static final BestiaryPage LIGHTNING_DRAGON_EGG = register("lightningdragonegg", 1);
    public static final BestiaryPage TAMED_DRAGONS = register("tameddragons", 3);
    public static final BestiaryPage MATERIALS = register("materials", 2);
    public static final BestiaryPage ALCHEMY = register("alchemy", 1);
    public static final BestiaryPage DRAGON_FORGE = register("dragonforge", 3);

    private static BestiaryPage register(String name, int page) {
        return Registry.register(IafRegistries.BESTIARY_PAGE, ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, name), new BestiaryPage(name, page));
    }

    public static void init() {
    }
}
