package com.iafenvoy.iceandfire.api;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Visual overrides only. The species ID still selects the forge and the base still controls combat.
 * No client classes or particle registry access during startup.
 */
public record DragonBreathStyle(int color, String particle) {
    private static final Pattern PARTICLE = Pattern.compile("[a-z0-9_.-]+:[a-z0-9._/-]+");
    private static final Pattern RGB = Pattern.compile("#?[a-fA-F0-9]{6}");
    public static final DragonBreathStyle DEFAULT = new DragonBreathStyle(-1, "");

    public DragonBreathStyle {
        Objects.requireNonNull(particle, "Missing particle ID");
        if (color < -1 || color > 0xFFFFFF) throw new IllegalArgumentException("Invalid breath RGB value");
        if (!particle.isEmpty()) validateParticle(particle);
    }

    public boolean hasColor() { return color >= 0; }
    public boolean hasParticle() { return !particle.isEmpty(); }

    public static DragonBreathStyle forSpecies(String id) {
        if (id == null || id.isEmpty()) return DEFAULT;
        DragonDefinition def = DragonCatalog.find(id);
        return def != null ? def.breath() : DEFAULT;
    }

    private static void validateParticle(String id) {
        if (id == null || id.length() > 256 || !PARTICLE.matcher(id).matches())
            throw new IllegalArgumentException("Expected namespaced breath particle ID, got " + id);
    }

    private static String string(JsonObject json, String field) {
        if (!(json.get(field) instanceof JsonPrimitive value) || !value.isString())
            throw new IllegalArgumentException("breath." + field + " must be a string");
        return value.getAsString();
    }

    static DragonBreathStyle parse(JsonObject json) {
        Builder builder = new Builder();
        for (String field : json.keySet())
            if (!Set.of("color", "particle").contains(field))
                throw new IllegalArgumentException("Unknown breath field: " + field);
        if (json.has("color")) builder.color(string(json, "color"));
        if (json.has("particle")) builder.particle(string(json, "particle"));
        return builder.build();
    }

    public static final class Builder {
        private int color = -1;
        private String particle = "";

        public Builder color(String value) {
            if (value == null || !RGB.matcher(value).matches())
                throw new IllegalArgumentException("Expected a breath color in #RRGGBB");
            color = Integer.parseInt(value.replace("#", ""), 16);
            return this;
        }

        public Builder particle(String id) {
            validateParticle(id);
            particle = id;
            return this;
        }

        public DragonBreathStyle build() {
            return color == -1 && particle.isEmpty() ? DEFAULT : new DragonBreathStyle(color, particle);
        }
    }
}
