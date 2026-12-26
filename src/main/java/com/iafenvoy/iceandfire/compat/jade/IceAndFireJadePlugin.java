package com.iafenvoy.iceandfire.compat.jade;

import com.iafenvoy.iceandfire.entity.*;
import com.iafenvoy.iceandfire.item.block.DragonForgeCoreBlock;
import com.iafenvoy.iceandfire.compat.dragonlink.ForgeCoreJade;
import net.minecraft.world.level.block.DragonEggBlock;
import net.neoforged.fml.ModList;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class IceAndFireJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(ForgeWorkData.INSTANCE, DragonForgeCoreBlock.class);
        if (ModList.get().isLoaded("ae2")) ForgeCoreJade.register(registration);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(ForgeProgress.INSTANCE, DragonForgeCoreBlock.class);
        if (ModList.get().isLoaded("ae2")) ForgeCoreJade.registerClient(registration);
        registration.registerBlockComponent(DragonEggBlockComponentProvider.INSTANCE, DragonEggBlock.class);
        registration.registerEntityComponent(DragonEggEntityComponentProvider.INSTANCE, DragonEggEntity.class);

        registration.registerEntityComponent(DragonComponentProvider.INSTANCE, FireDragonEntity.class);
        registration.registerEntityComponent(DragonComponentProvider.INSTANCE, IceDragonEntity.class);
        registration.registerEntityComponent(DragonComponentProvider.INSTANCE, LightningDragonEntity.class);
        registration.registerEntityComponent(MultipartComponentProvider.INSTANCE, MultipartPartEntity.class);
    }
}
