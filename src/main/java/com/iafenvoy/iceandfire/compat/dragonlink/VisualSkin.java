package com.iafenvoy.iceandfire.compat.dragonlink;

import net.minecraft.util.StringRepresentable;

/** Nest family only. The furnace interface uses a separate species property. */
enum VisualSkin implements StringRepresentable {
    UNFORMED("unformed"), FIRE("fire"), ICE("ice"), LIGHTNING("lightning");
    private final String serialized;
    VisualSkin(String name) { serialized = name; }
    @Override public String getSerializedName() { return serialized; }

    static String portValue(String species) {
        if (species == null) return "unformed";
        // The old state names stay valid. Prefix only the extensible entries; even a species
        // literally named "unformed" must have a distinct assembled state.
        return switch (species) {
            case "fire", "ice", "lightning" -> species;
            default -> "dragon_" + species;
        };
    }

    static VisualSkin ofBase(String base) {
        if (base == null) return UNFORMED;
        return switch (base) {
            case "fire" -> FIRE;
            case "ice" -> ICE;
            case "lightning" -> LIGHTNING;
            default -> UNFORMED;
        };
    }
}
