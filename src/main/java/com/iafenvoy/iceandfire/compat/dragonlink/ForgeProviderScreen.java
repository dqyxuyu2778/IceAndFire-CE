package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.menu.implementations.PatternProviderMenu;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * AE2 19.2 draws the provider's dialog_title from its shared screen JSON. Supply a
 * per-screen text override only for the forge; retain the original menu, style,
 * slots, toolbar, settings, and packets. Never change AE2's global translations.
 */
public final class ForgeProviderScreen extends PatternProviderScreen<PatternProviderMenu> {
    static final String TITLE="gui.iceandfire.forge";

    private ForgeProviderScreen(PatternProviderMenu menu, ScreenStyle style) {
        super(menu, menu.getPlayerInventory(), Component.translatable(TITLE), style);
        setTextContent(TEXT_ID_DIALOG_TITLE, getTitle());
    }

    public static void opening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof PatternProviderScreen<?> screen
                && !(screen instanceof ForgeProviderScreen)
                && screen.getMenu().getBlockEntity() instanceof PortEntity) {
            event.setNewScreen(new ForgeProviderScreen(screen.getMenu(),screen.getStyle()));
        }
    }
}
