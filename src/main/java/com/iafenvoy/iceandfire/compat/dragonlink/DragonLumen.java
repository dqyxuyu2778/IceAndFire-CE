package com.iafenvoy.iceandfire.compat.dragonlink;

import hellfirepvp.astralsorcery.common.lumen.LumenDynamicColor;
import hellfirepvp.astralsorcery.common.util.data.ColorWrapper;

/** One animation for the Astral and Applied Astral renderers, including spatial colour offsets. */
public final class DragonLumen extends LumenDynamicColor {
    static final int PERIOD = 80;
    private static final ColorWrapper[] PALETTE = makePalette();

    public DragonLumen() {
        super(DragonLumen::tint);
    }

    static ColorWrapper tint(long tick) {
        return PALETTE[Math.floorMod(tick, PERIOD)];
    }

    private static ColorWrapper[] makePalette() {
        // Keep the original E96E4D as the warm shoulder of the pulse.
        int[] keys = {0xAC2330, 0xCF3530, 0xE96E4D, 0xFF9936,
                      0xFFD977, 0xFFAB46, 0xF55A28, 0xD12A29};
        ColorWrapper[] colors = new ColorWrapper[PERIOD];
        for (int i = 0; i < PERIOD; i++) {
            double phase = (double) i * keys.length / PERIOD;
            int k = (int) phase;
            int from = keys[k], to = keys[(k + 1) % keys.length];
            double f = phase - k;
            if (k == 0 || k == 4) f = f * f * (2 - f);
            if (k == 3 || k == 7) f = f + f * f * (1 - f);
            int rgb = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                int a = from >> shift & 255, b = to >> shift & 255;
                rgb |= (int) Math.round(a + (b - a) * f) << shift;
            }
            colors[i] = ColorWrapper.opaque(rgb);
        }
        return colors;
    }
}
