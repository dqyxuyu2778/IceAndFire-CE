package com.iafenvoy.iceandfire.api;

import com.google.gson.JsonParser;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** A deterministic startup registry, locked before the first NeoForge RegisterEvent. */
public final class DragonCatalog {
    private DragonCatalog() {}
    private static final Map<String, DragonDefinition> BUILT_INS = builtIns();
    private static final Map<String, DragonDefinition.Builder> SCRIPTS = new TreeMap<>();
    private static final Map<String, DragonBreathStyle.Builder> BREATH_OVERRIDES = new TreeMap<>();
    private static volatile Map<String, DragonDefinition> catalog;

    private static Map<String, DragonDefinition> builtIns() {
        Map<String, DragonDefinition> types = new LinkedHashMap<>();
        for (String id : DragonDefinition.BASES) {
            String path = "/data/iceandfire/dragon_types/" + id + ".json";
            try (var in = new InputStreamReader(Objects.requireNonNull(DragonCatalog.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
                DragonDefinition def = DragonDefinition.parse(id, JsonParser.parseReader(in).getAsJsonObject());
                if (!def.base().equals(id)) throw new IllegalStateException("Built-in model must match " + id);
                types.put(id, def);
            } catch (IOException e) { throw new UncheckedIOException(path, e); }
        }
        return Collections.unmodifiableMap(types);
    }

    public static synchronized DragonDefinition.Builder create(String id) {
        if (catalog != null) throw new IllegalStateException("Dragon registry is locked. Restart the game to change species.");
        DragonDefinition.Builder builder = new DragonDefinition.Builder(id);
        if (BUILT_INS.containsKey(id) || SCRIPTS.putIfAbsent(id, builder) != null)
            throw new IllegalArgumentException("Duplicate dragon species: " + id);
        return builder;
    }

    /** Built-ins keep their reserved registry IDs, skins and equipment. Only their VFX are mutable. */
    public static synchronized DragonBreathStyle.Builder breath(String id) {
        if (catalog != null) throw new IllegalStateException("Dragon registry is locked. Restart to change breath effects.");
        if (!BUILT_INS.containsKey(id)) throw new IllegalArgumentException("Use breathColor/breathParticle on the new species builder: " + id);
        var builder = new DragonBreathStyle.Builder();
        if (BREATH_OVERRIDES.putIfAbsent(id, builder) != null)
            throw new IllegalArgumentException("Duplicate breath style: " + id);
        return builder;
    }

    public static synchronized void freeze(Path configDirectory) {
        if (catalog != null) return;
        Map<String, DragonDefinition> types = new LinkedHashMap<>(BUILT_INS);
        if (Files.isDirectory(configDirectory)) {
            try (var paths = Files.list(configDirectory)) {
                for (Path p : paths.filter(p -> p.toString().endsWith(".json") && Files.isRegularFile(p)).sorted().toList()) {
                    String id = p.getFileName().toString().replaceFirst("\\.json$", "");
                    try (Reader in = Files.newBufferedReader(p)) {
                        var json = JsonParser.parseReader(in).getAsJsonObject();
                        if (BUILT_INS.containsKey(id)) {
                            if (!json.keySet().equals(Set.of("breath")) || !json.get("breath").isJsonObject())
                                throw new IllegalArgumentException("Built-in species only accept a breath override: " + id);
                            if (BREATH_OVERRIDES.containsKey(id)) throw new IllegalArgumentException("Duplicate breath style: " + id);
                            types.put(id, BUILT_INS.get(id).withBreath(DragonBreathStyle.parse(json.getAsJsonObject("breath"))));
                        } else if (types.putIfAbsent(id, DragonDefinition.parse(id, json)) != null)
                            throw new IllegalArgumentException("Duplicate dragon species " + id);
                    } catch (RuntimeException e) { throw new IllegalArgumentException("Invalid dragon species in " + p, e); }
                }
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
        BREATH_OVERRIDES.forEach((id, style) -> types.put(id, BUILT_INS.get(id).withBreath(style.build())));
        SCRIPTS.forEach((id, builder) -> {
            if (types.putIfAbsent(id, builder.build()) != null) throw new IllegalArgumentException("Duplicate dragon species: " + id);
        });
        Set<String> variants = new HashSet<>();
        for (var def : types.values()) for (var v : def.variants()) {
            if (!variants.add(v.id())) throw new IllegalArgumentException("Duplicate dragon variant: " + v.id());
            if (BUILT_INS.get(def.base()).variants().stream().noneMatch(b -> b.id().equals(v.skin())))
                throw new IllegalArgumentException(def.id() + " expects a skin of " + def.base() + ", got " + v.skin());
        }
        catalog = Collections.unmodifiableMap(types);
        SCRIPTS.clear();
        BREATH_OVERRIDES.clear();
    }

    public static boolean frozen() { return catalog != null; }
    public static Collection<DragonDefinition> all() {
        if (catalog == null) throw new IllegalStateException("Wait for NewRegistryEvent at LOW priority");
        return catalog.values();
    }
    static DragonDefinition find(String id) {
        var snapshot = catalog;
        return (snapshot == null ? BUILT_INS : snapshot).get(id);
    }
    public static DragonDefinition get(String id) {
        return Objects.requireNonNull(find(id), "Unknown dragon: " + id);
    }
    public static Optional<DragonDefinition> byEntity(String path) {
        if (!path.endsWith("_dragon")) return Optional.empty();
        return Optional.ofNullable((catalog == null ? BUILT_INS : catalog).get(path.substring(0, path.length() - 7)));
    }
}
