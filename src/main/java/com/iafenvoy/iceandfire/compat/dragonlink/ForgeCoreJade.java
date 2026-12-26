package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.integration.modules.igtooltip.blocks.GridNodeStateDataProvider;
import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.compat.jade.ForgeGauge;
import com.iafenvoy.iceandfire.compat.jade.ForgeProgress;
import snownee.jade.api.IWailaClientRegistration;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.IWailaCommonRegistration;

/** Loaded only with both Jade and AE2. A broken forge has no linked network information. */
public final class ForgeCoreJade implements IServerDataProvider<BlockAccessor> {
    private static final GridNodeStateDataProvider STATE = new GridNodeStateDataProvider();

    public static void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(new ForgeCoreJade(), ForgeCoreBlock.class);
    }

    public static void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(ForgeProgress.INSTANCE, ForgeCoreBlock.class);
    }

    @Override public ResourceLocation getUid() { return IceAndFire.id("me_forge_status"); }

    @Override public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        var port = ForgeCoreBlock.linkedPort(accessor.getLevel(), accessor.getPosition());
        if (port == null || port.isRemoved()) return;
        STATE.provideServerData(accessor.getPlayer(), port, data);
        var job = port.currentProgress();
        if (job == null) return;
        var core = DragonAe.CORES.get(job.dragon());
        if (core == null || !accessor.getBlockState().is(core.get())) return;
        var row = ForgeGauge.me(job.dragon(),job.remaining(),job.ticks(),job.online(),true);
        if (row != null) row.send(data);
    }
}
