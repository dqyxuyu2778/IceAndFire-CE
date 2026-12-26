package com.iafenvoy.iceandfire.compat.dragonlink;

import io.github.lounode.ae2cs.common.init.AECSMenus;
import io.github.lounode.ae2cs.integration.ResonantPatternEncodingTransferHelper;
import io.github.lounode.ae2cs.integration.jei.ResonantEncodePatternTransferHandler;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.gui.screens.Screen;

/** Optional adapter. Crystal Science uses a distinct menu class and its own splitting/CTRL rules. */
final class ResonantForgeTransfer {
    private ResonantForgeTransfer() {}
    static void register(IRecipeTransferRegistration registration) {
        var normal=new ResonantEncodePatternTransferHandler(AECSMenus.RESONANT_TEMPLATE_CODING_TERM_MENU.get(),
                registration.getTransferHelper(),registration.getJeiHelpers().getIngredientVisibility());
        ForgePatternTransfer.registerFor(registration,normal,(menu,inputs,outputs) ->
                ResonantPatternEncodingTransferHelper.encodeProcessingRecipe(menu,inputs,outputs,Screen.hasControlDown()));
    }
}
