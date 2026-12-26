package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.integrations.igtooltip.ClientRegistration;
import appeng.api.integrations.igtooltip.TooltipProvider;
import appeng.integration.modules.igtooltip.TooltipIds;
import appeng.integration.modules.igtooltip.blocks.GridNodeStateDataProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

/** AE2 already sends the state of NetworkEntity via AEBaseBlockEntity.
 *  Client registration is per block, so vanilla BaseEntityBlock subclasses need an explicit binding. */
public final class DragonNetworkTooltips implements TooltipProvider {
    @Override public void registerClient(ClientRegistration registration) {
        var status = new GridNodeStateDataProvider();
        registration.addBlockEntityBody(NetworkEntity.class, NetworkBlock.class, TooltipIds.GRID_NODE_STATE, status);
        // The core has no block entity. The AE2 body reader only uses the server tag.
        registration.addBlockEntityBody(BlockEntity.class, ForgeCoreBlock.class, TooltipIds.GRID_NODE_STATE, status);
    }
}
