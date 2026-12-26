package com.iafenvoy.iceandfire.compat.jade;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.item.block.entity.DragonForgeBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

enum ForgeWorkData implements IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override public ResourceLocation getUid() { return IceAndFire.id("forge_progress"); }

    @Override public void appendServerData(CompoundTag data, BlockAccessor a) {
        if (!(a.getBlockEntity() instanceof DragonForgeBlockEntity forge)
                || forge.isRemoved() || !forge.isBurning()) return;
        var pos = a.getPosition();
        // Do not pull adjacent chunks into memory to inspect a partial 3x3x3 structure.
        if (!a.getLevel().hasChunksAt(pos.offset(-1,-1,-1),pos.offset(1,1,1)) || !forge.assembled()) return;
        var recipe = forge.getCurrentRecipe().orElse(null);
        if (recipe == null) return;
        var row = ForgeGauge.normal(forge.getDragonType().name(), forge.getCookProgress(),
                recipe.getCookTime(), forge.lastDragonFlameTimer, true, true);
        if (row != null) row.send(data);
    }
}
