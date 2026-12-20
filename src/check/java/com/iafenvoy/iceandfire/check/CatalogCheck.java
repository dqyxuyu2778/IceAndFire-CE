package com.iafenvoy.iceandfire.check;

import com.google.gson.JsonParser;
import com.iafenvoy.iceandfire.api.DragonCatalog;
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
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory(Path.of(args[0]), "species-test-");
        for (String name : DragonDefinition.BASES) {
            var type = DragonCatalog.get(name);
            check(type.variants().size() == 4, name + " colors");
            check(type.piscivore() == name.equals("ice"), "diet");
            check(type.steelId().equals("dragonsteel_" + name + "_ingot"), "steel");
        }
        rejects(() -> DragonCatalog.create("fire"));
        rejects(() -> DragonCatalog.create("../bad"));
        rejects(() -> DragonDefinition.parse("x",JsonParser.parseString("{'base':'fire','variants':[]}".replace((char)39,(char)34)).getAsJsonObject()));
        rejects(() -> new DragonDefinition.Builder("bad").base("void").build());
        rejects(() -> new DragonDefinition.Builder("bad").tint("red"));
        rejects(() -> new DragonDefinition.Builder("bad").base("ice").variant("rain","blue","aqua").variant("rain","white","white").build());

        // This is the exact builder used by the optional startup plugin.
        DragonCatalog.create("tempest").base("lightning").tint("#3859FF").piscivore(true).variant("storm", "electric", "blue");
        rejects(() -> DragonCatalog.create("tempest"));
        Path file = root.resolve("rime.json");
        Files.writeString(file, "{'base':'ice','variants':[{'id':'red','skin':'blue'}]}".replace((char)39,(char)34));
        rejects(() -> DragonCatalog.freeze(root));
        check(!DragonCatalog.frozen(), "failed registry must not leak");
        Files.writeString(file, "{'base':'ice','variants':[{'id':'pale','skin':'green'}]}".replace((char)39,(char)34));
        rejects(() -> DragonCatalog.freeze(root));
        Files.writeString(file, "{'base':'ice','variants':[{'id':'pale','skin':'white'}]}".replace((char)39,(char)34));
        DragonCatalog.freeze(root);
        check(DragonCatalog.all().stream().map(DragonDefinition::id).toList().equals(List.of("fire","ice","lightning","rime","tempest")), "registry order");
        check(DragonCatalog.get("rime").piscivore(), "default diet");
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
        Files.delete(file);
        Files.delete(root);
        System.out.println("CatalogCheck passed " + assertions + " assertions");
    }
}
