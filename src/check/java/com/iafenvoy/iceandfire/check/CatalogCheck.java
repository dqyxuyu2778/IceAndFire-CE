package com.iafenvoy.iceandfire.check;

import com.google.gson.JsonParser;
import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.api.DragonBreathStyle;
import com.iafenvoy.iceandfire.api.DragonDefaults;
import com.iafenvoy.iceandfire.api.DragonDefinition;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** JVM-only tests, safe to run without launching Minecraft. */
public final class CatalogCheck {
    private static int assertions;
    private static void check(boolean ok, String message) {
        ++assertions;
        if (!ok) throw new AssertionError(message);
    }
    private static void rejects(Runnable fn) {
        try { fn.run(); }
        catch (IllegalArgumentException | IllegalStateException expected) { assertions++; return; }
        throw new AssertionError("Invalid declaration accepted");
    }
    private static void checkBreedingLily() throws Exception {
        for (String base : DragonDefinition.BASES) {
            check(!DragonCatalog.get(base).breedingLily(), "Existing species retain their stew");
            var plain = new DragonDefinition.Builder("plain_" + base).base(base).build();
            check(!plain.breedingLily(), "No lily by default");
            check(!DragonDefaults.generate(List.of(plain), false)
                    .containsKey("iceandfire:loot_table/blocks/" + plain.lilyId() + ".json"), "No accidental lily");
            var d = new DragonDefinition.Builder("test_" + base).base(base).breedingLily(true).build();
            var files = DragonDefaults.generate(List.of(d), true);
            for (String path : List.of("blockstates/" + d.lilyId(), "models/item/" + d.lilyId(), "models/item/" + d.stewId())) {
                try (var stream = files.get("iceandfire:" + path + ".json").get()) {
                    check(stream.readAllBytes().length > 0, "Parent art fallback " + path);
                }
            }
        }
        var d = DragonDefinition.parse("opal", JsonParser.parseString("""
                {"base":"fire","breeding_lily":true,"breath":{"color":"#42acef"},
                 "variants":[{"id":"opal_one","skin":"red"},{"id":"opal_two","skin":"green"}]}
                """).getAsJsonObject());
        check(d.breedingLily() && d.breath().color() == 0x42acef, "JSON opt-in with custom breath");
        check(d.lilyId().equals("opal_lily") && d.stewId().equals("opal_stew"), "Species IDs");
        var files = DragonDefaults.generate(List.of(d), false);
        for (String path : List.of("minecraft:tags/item/small_flowers.json", "minecraft:tags/block/small_flowers.json",
                "iceandfire:loot_table/blocks/opal_lily.json")) {
            try (var stream = files.get(path).get()) {
                String data = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                check(data.contains("iceandfire:opal_lily") && !data.contains("fire_lily"), "Lily resource " + path);
            }
        }
        try (var in = files.get("justenoughbreeding:recipe/breeding/iceandfire/opal_dragon.json").get()) {
            var json = JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            check(json.get("input_entity").getAsString().equals("iceandfire:opal_dragon"), "Breeding species");
            check(json.getAsJsonArray("inputs").get(0).getAsJsonObject().get("item").getAsString().equals("iceandfire:opal_stew"), "Stew ID");
            var eggs = json.getAsJsonArray("outputs");
            check(eggs.size() == 2 && eggs.toString().contains("dragonegg_opal_one")
                    && eggs.toString().contains("dragonegg_opal_two"), "All variants");
        }
        check(!files.containsKey("iceandfire:recipe/opal_stew.json"), "Pack controls all stew ingredients");
        rejects(() -> new DragonDefinition.Builder("frost").base("ice").breedingLily(true).build());
        rejects(() -> DragonDefinition.parse("bad", JsonParser.parseString("""
                {"base":"fire","breeding_lily":"true"}
                """).getAsJsonObject()));
    }

    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory(Path.of(args[0]), "species-test-");
        for (String name : DragonDefinition.BASES) {
            var type = DragonCatalog.get(name);
            check(type.variants().size() == 4, name + " colors");
            check(type.piscivore() == name.equals("ice"), "diet");
            check(type.steelId().equals("dragonsteel_" + name + "_ingot"), "steel");
        }
        checkBreedingLily();
        EquipmentCheck.run();
        check(DragonBreathStyle.forSpecies(null) == DragonBreathStyle.DEFAULT, "No shooter");
        check(DragonBreathStyle.forSpecies("unloaded") == DragonBreathStyle.DEFAULT, "Missing species");
        rejects(() -> new DragonDefinition.Builder("x").base("fire").breathColor("not-a-color"));
        rejects(() -> new DragonDefinition.Builder("x").base("ice").breathParticle("No Namespace"));
        rejects(() -> new DragonBreathStyle(0x1000000, ""));
        rejects(() -> DragonDefinition.parse("x", JsonParser.parseString("""
                {"base":"ice","breath":{"colour":"#f000ff"}}
                """).getAsJsonObject()));
        rejects(() -> DragonDefinition.parse("x", JsonParser.parseString("""
                {"base":"fire","breath":{"color":123456}}
                """).getAsJsonObject()));
        var black = new DragonDefinition.Builder("black_test").base("fire").breathColor("#000000").build();
        check(black.breath().hasColor() && black.breath().color() == 0 && !black.breath().hasParticle(), "Black is a valid color");
        var many = new DragonDefinition.Builder("spectrum").base("ice");
        for (int i=1; i<=64; i++) many.variant("skin_" + i, "blue", "blue");
        check(many.build().variants().size()==64, "64 variant IDs can reuse a skin");
        rejects(() -> many.variant("skin_65", "blue", "blue").build());
        DragonCatalog.breath("fire").particle("minecraft:flame");
        rejects(() -> DragonCatalog.breath("fire"));
        rejects(() -> DragonCatalog.breath("unknown"));
        Path builtin = root.resolve("ice.json");
        Files.writeString(builtin, """
                {"base":"ice","variants":[{"id":"replacement","skin":"blue"}]}
                """);
        rejects(() -> DragonCatalog.freeze(root));
        Files.writeString(builtin, """
                {"breath":{"color":"#ace123"}}
                """);
        Path conflict = root.resolve("fire.json");
        Files.writeString(conflict, "{\"breath\":{}}");
        rejects(() -> DragonCatalog.freeze(root));
        Files.delete(conflict);
        rejects(() -> DragonCatalog.create("fire"));
        rejects(() -> DragonCatalog.create("../bad"));
        rejects(() -> DragonDefinition.parse("x",JsonParser.parseString("{'base':'fire','variants':[]}".replace((char)39,(char)34)).getAsJsonObject()));
        rejects(() -> new DragonDefinition.Builder("bad").base("void").build());
        rejects(() -> new DragonDefinition.Builder("bad").tint("red"));
        rejects(() -> new DragonDefinition.Builder("bad").base("ice").variant("rain","blue","aqua").variant("rain","white","white").build());

        // This is the exact builder used by the optional startup plugin.
        DragonCatalog.create("tempest").base("lightning").tint("#3859FF").piscivore(true)
                .breathColor("#D892FF").breathParticle("minecraft:dust").variant("storm", "electric", "blue");
        rejects(() -> DragonCatalog.create("tempest"));
        Path file = root.resolve("rime.json");
        Files.writeString(file, "{'base':'ice','variants':[{'id':'red','skin':'blue'}]}".replace((char)39,(char)34));
        rejects(() -> DragonCatalog.freeze(root));
        check(!DragonCatalog.frozen(), "failed registry must not leak");
        Files.writeString(file, "{'base':'ice','variants':[{'id':'pale','skin':'green'}]}".replace((char)39,(char)34));
        rejects(() -> DragonCatalog.freeze(root));
        Files.writeString(file, """
                {"base":"ice","variants":[{"id":"pale","skin":"white"}],
                 "breath":{"color":"#09D8ff","particle":"minecraft:snowflake"}}
                """);
        DragonCatalog.freeze(root);
        check(DragonCatalog.all().stream().map(DragonDefinition::id).toList().equals(List.of("fire","ice","lightning","rime","tempest")), "registry order");
        check(DragonCatalog.get("rime").piscivore(), "default diet");
        check(DragonBreathStyle.forSpecies("ice").equals(new DragonBreathStyle(0xACE123, "")), "Built-in JSON color");
        check(DragonBreathStyle.forSpecies("fire").equals(new DragonBreathStyle(-1, "minecraft:flame")), "Built-in script particle");
        check(DragonBreathStyle.forSpecies("lightning").equals(DragonBreathStyle.DEFAULT), "Unmodified base");
        check(DragonBreathStyle.forSpecies("tempest").equals(new DragonBreathStyle(0xD892FF, "minecraft:dust")), "Custom script style");
        check(DragonBreathStyle.forSpecies("rime").equals(new DragonBreathStyle(0x09D8FF, "minecraft:snowflake")), "Custom JSON style");
        check(DragonCatalog.get("ice").variants().size()==4, "Built-in override preserves species");
        rejects(() -> DragonCatalog.breath("ice"));
        var clientMasks = DragonDefaults.generate(DragonCatalog.all(), true);
        check(clientMasks.keySet().stream().filter(k -> k.endsWith("_tint.png")).count()==4, "Two ice plus two lightning masks");
        check(!clientMasks.containsKey("iceandfire:textures/particle/dragon_flame_tint.png"), "Particle-only config uses original sprite");
        check(DragonDefaults.generate(List.of(black), true).containsKey("iceandfire:textures/particle/dragon_flame_tint.png"), "Fire mask");
        check(DragonDefaults.generate(DragonCatalog.all(), false).keySet().stream().noneMatch(k -> k.endsWith(".png")), "No server textures");
        check(DragonCatalog.get("tempest").tint()==0x3859FF && DragonCatalog.get("tempest").piscivore(), "script overrides");
        check(DragonCatalog.byEntity("rime_dragon").orElseThrow().bloodId().equals("rime_dragon_blood"), "horn ID");
        check(DragonCatalog.byEntity("death_worm").isEmpty() && DragonCatalog.byEntity("unknown_dragon").isEmpty(), "unrecognized horn");
        check(DragonCatalog.all().stream().map(DragonDefinition::steelId).distinct().count()==5, "independent outputs");
        rejects(() -> DragonCatalog.create("late"));
        // Exercise the actual resource generation against every supplied skin.
        var definitions = new java.util.ArrayList<>(DragonCatalog.all());
        for (String base : DragonDefinition.BASES) {
            var builder = new DragonDefinition.Builder("test_" + base).base(base);
            for (var color : DragonCatalog.get(base).variants()) builder.variant("alias_" + color.id(), color.skin(), "white");
            definitions.add(builder.build());
        }
        for (boolean client : new boolean[]{true, false}) {
            var files = com.iafenvoy.iceandfire.api.DragonDefaults.generate(definitions, client);
            for (var entry : files.entrySet()) {
                String path = entry.getKey();
                try (var stream = entry.getValue().get()) {
                    byte[] body = stream.readAllBytes();
                    if (path.endsWith(".png")) check(body.length > 8 && body[0] == (byte)137, "PNG " + path);
                    else {
                        String text = new String(body, java.nio.charset.StandardCharsets.UTF_8);
                        check(JsonParser.parseString(text).isJsonObject(), "JSON " + path);
                        if (!client) check(!text.contains("icetest_") && !text.contains("iceandtest_"), "namespace " + path);
                    }
                }
            }
            for (var d : definitions) {
                if (d.builtIn()) continue;
                if (client) {
                    check(files.containsKey("iceandfire:models/item/" + d.steelId() + ".json"), "steel asset");
                } else {
                    String path = "iceandfire:recipe/dragonforge/" + d.steelId() + ".json";
                    try (var input = files.get(path).get()) {
                        var recipe = JsonParser.parseString(new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                        check(recipe.get("dragonType").getAsString().equals(d.id()), "concrete forge type");
                        check(recipe.getAsJsonObject("blood").get("item").getAsString().equals("iceandfire:" + d.bloodId()), "typed blood");
                        check(recipe.getAsJsonObject("result").get("id").getAsString().equals("iceandfire:" + d.steelId()), "typed output");
                    }
                    check(files.containsKey("minecraft:tags/block/mineable/pickaxe.json"), "mining tag");
                }
            }
        }
        Files.delete(builtin);
        Files.delete(file);
        Files.delete(root);
        System.out.println("CatalogCheck passed " + assertions + " assertions");
    }
}
