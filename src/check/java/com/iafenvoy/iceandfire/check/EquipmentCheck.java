package com.iafenvoy.iceandfire.check;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.iafenvoy.iceandfire.api.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Supplier;

/** Independent of Minecraft bootstrap. Check actual generated resources against the upstream items. */
final class EquipmentCheck {
    private static int assertions;
    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
        assertions++;
    }

    private record Pack(Map<String, Supplier<InputStream>> files) {
        byte[] read(String key) throws IOException {
            var resource = files.get(key);
            check(resource != null, "Missing " + key);
            try (var in = resource.get()) { return in.readAllBytes(); }
        }
        JsonObject json(String path) throws IOException {
            return JsonParser.parseString(new String(read("iceandfire:" + path + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        boolean tagged(String tag, String item) throws IOException {
            String key = (tag.contains(":") ? tag : "iceandfire:" + tag).replace(":", ":tags/") + ".json";
            var values = JsonParser.parseString(new String(read(key), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("values");
            for (var value : values) if (value.getAsString().equals("iceandfire:" + item)) return true;
            return false;
        }
        void sameImage(String path, String donor) throws IOException {
            try (var in = EquipmentCheck.class.getResourceAsStream("/assets/iceandfire/textures/" + donor + ".png")) {
                check(in != null && Arrays.equals(read("iceandfire:textures/" + path + ".png"), in.readAllBytes()),
                        "Donor mismatch: " + path);
            }
        }
    }

    static void run() throws IOException {
        List<DragonDefinition> defs = List.of(
                new DragonDefinition.Builder("ember_2").base("fire").build(),
                new DragonDefinition.Builder("winter_7").base("ice").build(),
                new DragonDefinition.Builder("arc_one").base("lightning").build(),
                new DragonDefinition.Builder("arc_two").base("lightning").variant("dark_9","black","red")
                        .variant("light_4","electric","aqua").build());
        Pack client = new Pack(DragonDefaults.generate(defs, true));
        Pack data = new Pack(DragonDefaults.generate(defs, false));
        var zh = client.json("lang/zh_cn");
        var en = client.json("lang/en_us");
        check(DragonGear.values().length == 14, "Gear count");
        Set<String> ids = new HashSet<>();
        for (var def : defs) {
            String species = def.id(), donor = def.base();
            String steel = "dragonsteel_" + species;
            String armorName = "item.iceandfire.dragonarmor_dragon_steel_" + species;
            check(zh.has(armorName) && en.has(armorName), "Dragon armor translation " + species);
            for (int layer : List.of(1,2)) {
                String suffix = "_layer_" + layer;
                client.sameImage("models/armor/" + steel + suffix, "models/armor/dragonsteel_" + donor + suffix);
            }
            for (var part : DragonGear.values()) {
                String name = part.id(species), key = "item.iceandfire." + name;
                check(ids.add(name) && en.has(key) && zh.has(key), "Duplicate or untranslated " + name);
                var model = client.json("models/item/" + name);
                check(model.getAsJsonObject("textures").get("layer0").getAsString().equals("iceandfire:item/" + part.texture(species)), name);
                client.sameImage("item/" + part.texture(species), "item/" + part.texture(donor));
                if (part.group == DragonGear.Group.BARDING) {
                    String prefix = "entity/dragon_armor/armor_" + part.part + "_dragon_steel_";
                    client.sameImage(prefix + species, prefix + donor);
                }
                check(data.tagged(part.tag, name), "Missing equipment tag " + name);
                boolean lightningTool = donor.equals("lightning") && (part.group == DragonGear.Group.TOOL || part.group == DragonGear.Group.BLOOD);
                check(data.tagged("item/make_item_drops_fireimmune", name) == lightningTool, "Fire immunity " + name);
                var recipe = data.json("recipe/" + name);
                check(recipe.getAsJsonObject("result").get("id").getAsString().equals("iceandfire:" + name), "Wrong output " + name);
                String ingredient = switch (part.group) {
                    case TOOL, ARMOR -> def.steelId();
                    case BARDING -> steel + "_block";
                    case BLOOD -> def.bloodId();
                };
                check(recipe.toString().contains("\"iceandfire:" + ingredient + "\""), name + " requires " + ingredient);
                if (part.group == DragonGear.Group.BLOOD) check(recipe.toString().contains("\"iceandfire:dragonbone_sword\""), name);
                if (part.group == DragonGear.Group.TOOL) check(recipe.toString().contains("\"c:bones/wither\""), name);
                String group = part.group == DragonGear.Group.TOOL ? "tools" : "combat";
                var book = data.json("advancement/recipes/" + group + "/" + name);
                check(book.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString().equals("iceandfire:" + name)
                        && book.get("criteria").toString().contains("\"iceandfire:" + ingredient + "\""), "Wrong discovery " + name);
            }
            check(data.tagged("item/dragonsteel_swords", steel + "_sword"), species);
            check(data.tagged("item/dragonsteel_axes", steel + "_axe"), species);
            check(data.tagged("item/blooded_dragonbone_swords", "dragonbone_sword_" + species), species);
            check(data.tagged("item/dragon_forge_bricks", "dragonforge_" + species + "_brick"), species);
            check(data.tagged("item/dragon_forge_cores", "dragonforge_" + species + "_core_disabled"), species);
            for (var variant : def.variants()) check(data.tagged("item/dragon_eggs", "dragonegg_" + variant.id()), species);
            for (String part : List.of("brick", "input", "core_disabled")) {
                String block = "dragonforge_" + species + "_" + part;
                var recipe = data.json("recipe/" + block);
                check(recipe.getAsJsonObject("result").get("id").getAsString().equals("iceandfire:" + block), block);
                check(data.json("advancement/recipes/building_blocks/" + block).get("rewards").toString().contains(block), block);
                check(client.json("blockstates/" + block).has("variants"), block);
            }
            for (String output : List.of(def.bloodId(), def.steelId())) {
                var recipe = data.json("recipe/dragonforge/" + output);
                check(recipe.get("dragonType").getAsString().equals(species), "Forge mismatch " + output);
                check(recipe.get("cookTime").getAsInt() == (output.equals(def.bloodId()) ? 750 : 1000), output);
                check(recipe.getAsJsonObject("result").get("id").getAsString().equals("iceandfire:" + output), output);
            }
        }
        check(ids.size() == 56, "Four distinct gear sets");
        check(client.files().keySet().stream().noneMatch(s -> s.endsWith("_tint.png")), "Unexpected masks");
        System.out.println("EquipmentCheck passed " + assertions + " assertions, four species, 56 pieces, all three bases.");
    }
}
