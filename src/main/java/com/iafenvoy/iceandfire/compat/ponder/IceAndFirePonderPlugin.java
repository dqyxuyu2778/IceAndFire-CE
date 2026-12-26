package com.iafenvoy.iceandfire.compat.ponder;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import com.iafenvoy.iceandfire.item.block.DragonForgeCoreBlock;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.registry.IafDragonTypes;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class IceAndFirePonderPlugin implements PonderPlugin {
    public static boolean isScene(net.minecraft.world.level.Level level) {
        return level instanceof net.createmod.catnip.levelWrappers.SchematicLevel;
    }

    private static final ResourceLocation DRAGON_TAG_ID = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "dragon_forge");

    @Override
    public @NotNull String getModId() {
        return IceAndFire.MOD_ID;
    }

    @Override
    public void registerScenes(@NotNull PonderSceneRegistrationHelper<ResourceLocation> helper) {
        HatchingStory.register(helper);
        helper.forComponents(IafBlocks.DRAGONFORGE_FIRE_CORE_DISABLED.getId())
                .addStoryBoard(DragonForgeStoryBoard.id(IafDragonTypes.FIRE), new DragonForgeStoryBoard<>(IafEntities.FIRE_DRAGON.get()::create, FireDragonEntity.class));
        helper.forComponents(IafBlocks.DRAGONFORGE_ICE_CORE_DISABLED.getId())
                .addStoryBoard(DragonForgeStoryBoard.id(IafDragonTypes.ICE), new DragonForgeStoryBoard<>(IafEntities.ICE_DRAGON.get()::create, IceDragonEntity.class));
        helper.forComponents(IafBlocks.DRAGONFORGE_LIGHTNING_CORE_DISABLED.getId())
                .addStoryBoard(DragonForgeStoryBoard.id(IafDragonTypes.LIGHTNING), new DragonForgeStoryBoard<>(IafEntities.LIGHTNING_DRAGON.get()::create, LightningDragonEntity.class));
        for (DragonType type : IafRegistries.DRAGON_TYPE) {
            DragonType base = type.archetype();
            if (base == type) continue;
            helper.forComponents(IceAndFire.id(DragonForgeCoreBlock.name(type, false)))
                    .addStoryBoard(DragonForgeStoryBoard.id(base), DragonForgeStoryBoard.forSpecies(type));
        }
    }

    @Override
    public void registerTags(@NotNull PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(DRAGON_TAG_ID)
                .addToIndex()
                .item(IafBlocks.DRAGONFORGE_FIRE_CORE_DISABLED.get(), true, false)
                .title("Dragon Forge")
                .description("Dragon Forge")
                .register();
        var cores = helper.addToTag(DRAGON_TAG_ID)
                .add(IafBlocks.DRAGONFORGE_FIRE_CORE_DISABLED.getId())
                .add(IafBlocks.DRAGONFORGE_ICE_CORE_DISABLED.getId())
                .add(IafBlocks.DRAGONFORGE_LIGHTNING_CORE_DISABLED.getId());
        for (DragonType type : IafRegistries.DRAGON_TYPE)
            if (type.archetype() != type) cores.add(IceAndFire.id(DragonForgeCoreBlock.name(type, false)));
    }

    public static void init() {
        PonderIndex.addPlugin(new IceAndFirePonderPlugin());
    }
}
