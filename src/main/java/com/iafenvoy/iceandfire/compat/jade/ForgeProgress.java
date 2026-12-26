package com.iafenvoy.iceandfire.compat.jade;

import com.iafenvoy.iceandfire.IceAndFire;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.IElementHelper;

/** One work bar for normal and ME cores, independent of AE2's native node status. */
public enum ForgeProgress implements IBlockComponentProvider {
    INSTANCE;

    @Override public ResourceLocation getUid() { return IceAndFire.id("forge_progress"); }
    @Override public void appendTooltip(ITooltip tip, BlockAccessor a, IPluginConfig config) {
        var data = a.getServerData();
        if (!data.contains(ForgeGauge.KEY,Tag.TAG_COMPOUND)) return;
        var row = ForgeGauge.read(data.getCompound(ForgeGauge.KEY));
        if (row == null) return;
        var bar = row.element(IElementHelper.get(),BoxStyle.getNestedBox(),new ForgeFill(row.texture()));
        tip.add(bar.tag(getUid()));
    }
}
