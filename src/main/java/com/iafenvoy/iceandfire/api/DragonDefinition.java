package com.iafenvoy.iceandfire.api;

import com.google.gson.*;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Registry names never depend on the chosen model. A species owns its eggs,
 * dragons, breeding pool, drops, crystals, scales and forge, even when two
 * species share a model and an incubation rule.
 */
public record DragonDefinition(String id, String base, String name, String zhName, int tint,
                               boolean piscivore, List<Variant> variants) {
    private static final Pattern PATH = Pattern.compile("[a-z][a-z0-9_]{0,47}");
    private static final List<String> FORMATS = List.of("black","dark_blue","dark_green","dark_aqua",
            "dark_red","dark_purple","gold","gray","dark_gray","blue","green","aqua","red","light_purple","yellow","white");
    public static final List<String> BASES = List.of("fire", "ice", "lightning");
    public record Variant(String id, String skin, String formatting) {
        public Variant {
            checkPath(id);
            checkPath(skin);
            if (!FORMATS.contains(formatting)) throw new IllegalArgumentException("Unknown text color: " + formatting);
        }
    }

    public DragonDefinition {
        checkPath(id);
        if (!BASES.contains(base)) throw new IllegalArgumentException("Expected fire, ice or lightning as base of " + id);
        if (name == null || name.isBlank() || zhName == null || zhName.isBlank()) throw new IllegalArgumentException("Missing species name: " + id);
        if ((tint & ~0xFFFFFF) != 0) throw new IllegalArgumentException("RGB tint out of range for " + id);
        variants = List.copyOf(variants);
        if (variants.isEmpty() || variants.size() > 64) throw new IllegalArgumentException("Expected 1–64 variants for " + id);
        if (variants.stream().map(Variant::id).distinct().count() != variants.size()) throw new IllegalArgumentException("Repeated variant in " + id);
    }

    public static void checkPath(String value) {
        if (value == null || !PATH.matcher(value).matches()) throw new IllegalArgumentException("Invalid registry path: " + value);
    }

    public String dragonId() { return id + "_dragon"; }
    public String steelId() { return "dragonsteel_" + id + "_ingot"; }
    public String bloodId() { return dragonId() + "_blood"; }
    public boolean builtIn() { return BASES.contains(id); }

    public static DragonDefinition parse(String id, JsonObject json) {
        Set<String> fields = Set.of("id", "base", "name", "zh_name", "tint", "piscivore", "variants");
        for (String key : json.keySet()) if (!fields.contains(key)) throw new IllegalArgumentException("Unknown field " + key + " in " + id);
        if (json.has("id") && !json.get("id").getAsString().equals(id)) throw new IllegalArgumentException("File name must match " + id);
        Builder builder = new Builder(id).base(json.get("base").getAsString());
        if (json.has("name")) builder.name(json.get("name").getAsString());
        if (json.has("zh_name")) builder.zhName(json.get("zh_name").getAsString());
        if (json.has("tint")) builder.tint(json.get("tint").getAsString());
        if (json.has("piscivore")) {
            if (!json.getAsJsonPrimitive("piscivore").isBoolean()) throw new IllegalArgumentException("piscivore must be boolean");
            builder.piscivore(json.get("piscivore").getAsBoolean());
        }
        if (json.has("variants")) {
            if (json.getAsJsonArray("variants").isEmpty()) throw new IllegalArgumentException("Empty variants: " + id);
            for (JsonElement value : json.getAsJsonArray("variants")) {
                JsonObject v = value.getAsJsonObject();
                for (String key : v.keySet()) if (!Set.of("id", "skin", "formatting").contains(key)) throw new IllegalArgumentException("Unknown variant field " + key);
                builder.variant(v.get("id").getAsString(), v.get("skin").getAsString(), v.has("formatting") ? v.get("formatting").getAsString() : "white");
            }
        }
        return builder.build();
    }

    /** Also used from KubeJS startup scripts. */
    public static final class Builder {
        private final String id;
        private String base, name, zhName;
        private int tint = 0xFFFFFF;
        private Boolean piscivore;
        private final List<Variant> variants = new ArrayList<>();

        public Builder(String id) {
            checkPath(id);
            this.id = id;
            this.name = Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' ');
        }
        public Builder base(String value) { this.base = value; return this; }
        public Builder name(String value) { name = value; return this; }
        public Builder zhName(String value) { zhName = value; return this; }
        public Builder tint(String value) {
            if (!value.matches("#?[a-fA-F0-9]{6}")) throw new IllegalArgumentException("Expected #RRGGBB for " + id);
            tint = Integer.parseInt(value.replace("#", ""), 16);
            return this;
        }
        public Builder piscivore(boolean value) { piscivore = value; return this; }
        public Builder variant(String id, String skin, String formatting) {
            variants.add(new Variant(id, skin, formatting.toLowerCase(Locale.ROOT)));
            return this;
        }
        public DragonDefinition build() {
            if (base == null) throw new IllegalArgumentException("Missing base for " + id);
            String defaultSkin = switch (base) { case "ice" -> "blue"; case "lightning" -> "electric"; default -> "red"; };
            return new DragonDefinition(id, base, name, zhName == null ? name : zhName, tint,
                    piscivore == null ? base.equals("ice") : piscivore,
                    variants.isEmpty() ? List.of(new Variant(id, defaultSkin, "white")) : variants);
        }
    }
}
