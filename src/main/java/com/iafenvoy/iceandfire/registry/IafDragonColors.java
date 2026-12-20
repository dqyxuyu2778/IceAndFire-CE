package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.data.DragonType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

public final class IafDragonColors {
    public static final DragonColor RED = register("red", IafDragonTypes.FIRE, IafItems.DRAGONEGG_RED, IafItems.DRAGONSCALES_RED);
    public static final DragonColor GREEN = register("green", IafDragonTypes.FIRE, IafItems.DRAGONEGG_GREEN, IafItems.DRAGONSCALES_GREEN);
    public static final DragonColor BRONZE = register("bronze", IafDragonTypes.FIRE, IafItems.DRAGONEGG_BRONZE, IafItems.DRAGONSCALES_BRONZE);
    public static final DragonColor GRAY = register("gray", IafDragonTypes.FIRE, IafItems.DRAGONEGG_GRAY, IafItems.DRAGONSCALES_GRAY);
    public static final DragonColor BLUE = register("blue", IafDragonTypes.ICE, IafItems.DRAGONEGG_BLUE, IafItems.DRAGONSCALES_BLUE);
    public static final DragonColor WHITE = register("white", IafDragonTypes.ICE, IafItems.DRAGONEGG_WHITE, IafItems.DRAGONSCALES_WHITE);
    public static final DragonColor SAPPHIRE = register("sapphire", IafDragonTypes.ICE, IafItems.DRAGONEGG_SAPPHIRE, IafItems.DRAGONSCALES_SAPPHIRE);
    public static final DragonColor SILVER = register("silver", IafDragonTypes.ICE, IafItems.DRAGONEGG_SILVER, IafItems.DRAGONSCALES_SILVER);
    public static final DragonColor ELECTRIC = register("electric", IafDragonTypes.LIGHTNING, IafItems.DRAGONEGG_ELECTRIC, IafItems.DRAGONSCALES_ELECTRIC);
    public static final DragonColor AMETHYST = register("amethyst", IafDragonTypes.LIGHTNING, IafItems.DRAGONEGG_AMETHYST, IafItems.DRAGONSCALES_AMETHYST);
    public static final DragonColor COPPER = register("copper", IafDragonTypes.LIGHTNING, IafItems.DRAGONEGG_COPPER, IafItems.DRAGONSCALES_COPPER);
    public static final DragonColor BLACK = register("black", IafDragonTypes.LIGHTNING, IafItems.DRAGONEGG_BLACK, IafItems.DRAGONSCALES_BLACK);

    private static DragonColor register(String name, DragonType dragonType, Supplier<Item> eggItem, Supplier<Item> scaleItem) {
        var variant = DragonCatalog.get(dragonType.name()).variants().stream().filter(v -> v.id().equals(name)).findFirst().orElseThrow();
        var color = ChatFormatting.getByName(variant.formatting());
        return Registry.register(IafRegistries.DRAGON_COLOR, ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, name), new DragonColor(name, color, dragonType, eggItem, scaleItem));
    }

    public static void init() {
    }
}
