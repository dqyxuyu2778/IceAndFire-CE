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
                               boolean piscivore, List<Variant> variants, DragonBreathStyle breath,
                               boolean breedingLily) {
    public DragonDefinition(String id, String base, String name, String zhName, int tint,
                            boolean piscivore, List<Variant> variants, DragonBreathStyle breath) {
        this(id, base, name, zhName, tint, piscivore, variants, breath, false);
    }

    /** Retained for integrations compiled against the original catalog. */
    public DragonDefinition(String id, String base, String name, String zhName, int tint,
                            boolean piscivore, List<Variant> variants) {
        this(id, base, name, zhName, tint, piscivore, variants, DragonBreathStyle.DEFAULT);
    }

    DragonDefinition withBreath(DragonBreathStyle style) {
        return new DragonDefinition(id, base, name, zhName, tint, piscivore, variants, style, breedingLily);
    }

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
        if (breedingLily && (BASES.contains(id) || "frost".equals(id)))
            throw new IllegalArgumentException("Reserved lily and stew ID: " + id);
        if (!BASES.contains(base)) throw new IllegalArgumentException("Expected fire, ice or lightning as base of " + id);
        if (name == null || name.isBlank() || zhName == null || zhName.isBlank()) throw new IllegalArgumentException("Missing species name: " + id);
        if ((tint & ~0xFFFFFF) != 0) throw new IllegalArgumentException("RGB tint out of range for " + id);
        Objects.requireNonNull(breath, "Missing breath style");
        variants = List.copyOf(variants);
        if (variants.isEmpty() || variants.size() > 64) throw new IllegalArgumentException("Expected 1–64 variants for " + id);
        if (variants.stream().map(Variant::id).distinct().count() != variants.size()) throw new IllegalArgumentException("Repeated variant in " + id);
    }

    public static void checkPath(String value) {
        if (value == null || !PATH.matcher(value).matches()) throw new IllegalArgumentException("Invalid registry path: " + value);
    }

    public String dragonId() { return id + "_dragon"; }
    public String steelId() { return "dragonsteel_" + id + "_ingot"; }
    public String lilyId() { return id + "_lily"; }
    public String stewId() { return id + "_stew"; }
    public String bloodId() { return dragonId() + "_blood"; }
    public boolean builtIn() { return BASES.contains(id); }

    public static DragonDefinition parse(String id, JsonObject json) {
        Set<String> fields = Set.of("id", "base", "name", "zh_name", "tint", "piscivore", "variants", "breath", "breeding_lily");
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
        if (json.has("breeding_lily")) {
            JsonElement value = json.get("breeding_lily");
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean())
                throw new IllegalArgumentException("breeding_lily must be boolean");
            builder.breedingLily(value.getAsBoolean());
        }
        if (json.has("variants")) {
            if (json.getAsJsonArray("variants").isEmpty()) throw new IllegalArgumentException("Empty variants: " + id);
            for (JsonElement value : json.getAsJsonArray("variants")) {
                JsonObject v = value.getAsJsonObject();
                for (String key : v.keySet()) if (!Set.of("id", "skin", "formatting").contains(key)) throw new IllegalArgumentException("Unknown variant field " + key);
                builder.variant(v.get("id").getAsString(), v.get("skin").getAsString(), v.has("formatting") ? v.get("formatting").getAsString() : "white");
            }
        }
        DragonDefinition def = builder.build();
        if (!json.has("breath")) return def;
        if (!json.get("breath").isJsonObject()) throw new IllegalArgumentException("Expected breath object for " + id);
        return def.withBreath(DragonBreathStyle.parse(json.getAsJsonObject("breath")));
    }

    /** Also used from KubeJS startup scripts. */
    public static final class Builder {
        private final String id;
        private String base, name, zhName;
        private int tint = 0xFFFFFF;
        private Boolean piscivore;
        private boolean breedingLily;
        private final DragonBreathStyle.Builder breath = new DragonBreathStyle.Builder();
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
        public Builder breathColor(String value) { breath.color(value); return this; }
        public Builder breathParticle(String id) { breath.particle(id); return this; }
        public Builder breedingLily(boolean value) { breedingLily = value; return this; }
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
                    variants.isEmpty() ? List.of(new Variant(id, defaultSkin, "white")) : variants, breath.build(), breedingLily);
        }
    }
}
