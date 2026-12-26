package com.iafenvoy.iceandfire.compat.dragonlink;

/** Coordinates in the 170 x 79 DragonForgeRecipeCategory, relative to its cropped background. */
final class ForgeDiagram {
    private ForgeDiagram() {}

    enum Part { HEAD, BREATH, ARROW, NONE }

    // Envelopes of the three shared 1.21.1 silhouettes. Keep the hot spots stable
    // while the JEI progress wipe moves across the grey background.
    private static final int[] JET_LEFT = {
        60,59,58,57,57,56,49,48,48,47,46,45,41,40,36,36,
        38,42,45,46,47,48,51,52,54,54,55,56,57,58,59
    };
    private static final int[] JET_RIGHT = {
        104,104,104,104,103,103,106,108,108,108,107,105,104,103,102,103,
        104,104,104,104,105,106,106,106,102,101,102,103,103,103,103
    };
    private static final int[] JAW_RIGHT = {
        42,41,39,37,34,34,36,38,40,40,41,41,41,41,40
    };

    static Part hit(double mouseX, double mouseY) {
        int x = (int)Math.floor(mouseX), y = (int)Math.floor(mouseY);
        if (x < 9 || x >= 135 || y < 19 || y >= 57) return Part.NONE;
        // Include the slot frames in the cutout. JEI owns their native tooltips and clicks.
        if (x >= 64 && x < 100 && y >= 29 && y < 47) return Part.NONE;
        if (x >= 110) {
            int tip = 134 - Math.max(38 - y, y - 39);
            boolean arrow = y >= 36 && y <= 40 || (x >= 126 && y >= 31 && y <= 46);
            return arrow && x <= tip ? Part.ARROW : Part.NONE;
        }
        if (y >= 23 && y <= 53 && x >= JET_LEFT[y - 23] && x <= JET_RIGHT[y - 23]) return Part.BREATH;
        if ((y < 23 || y > 53) && ((x >= 70 && x <= 73) || (x >= 79 && x <= 82)
                || (x >= 93 && x <= 96))) return Part.BREATH;
        if (y >= 20 && y <= 23 && x <= 13) return Part.HEAD;
        if (y >= 24 && y <= 32 && x <= Math.min(43, 38 + (y - 24))) return Part.HEAD;
        if (y >= 33 && y <= 47 && x <= JAW_RIGHT[y - 33]) {
            if (y < 43 || x <= 21 - 2 * (y - 43) || x >= 30 + 2 * (y - 43)) return Part.HEAD;
        }
        return Part.NONE;
    }
}
