package com.iafenvoy.iceandfire.compat.dragonlink;

import com.iafenvoy.iceandfire.api.DragonCatalog;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.*;

/** Constructed only during the deferred block registration, after all JSON and KubeJS dragons are frozen.
 * Stable string states keep saves independent of registry ordering and need no BE render packets. */
final class ForgeSkinProperty extends Property<String> {
    private final Map<String, String> allowed;
    ForgeSkinProperty() {
        super("skin", String.class);
        var family = new LinkedHashMap<String, String>();
        family.put("unformed", "unformed");
        for (var definition : DragonCatalog.all()) {
            String skin = VisualSkin.portValue(definition.id());
            if (family.putIfAbsent(skin, skin) != null) throw new IllegalStateException("Duplicate port skin " + skin);
        }
        allowed = Collections.unmodifiableMap(family);
    }
    @Override public Collection<String> getPossibleValues() { return allowed.keySet(); }
    @Override public String getName(String value) { return value; }
    @Override public Optional<String> getValue(String value) { return Optional.ofNullable(allowed.get(value)); }
    String forSpecies(String id) {
        String key = allowed.get(VisualSkin.portValue(id));
        if (key == null) throw new IllegalArgumentException("Unknown port skin " + id);
        return key;
    }
}
