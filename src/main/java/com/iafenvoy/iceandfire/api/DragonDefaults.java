package com.iafenvoy.iceandfire.api;

import com.google.gson.Gson;
import com.iafenvoy.iceandfire.particle.DragonBreathMasks;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Supplier;

/** Pure resource generation for the in-memory pack. Image aliases read from the jar on demand. */
public final class DragonDefaults {
    private static final Gson GSON = new Gson();
    private final Map<String, Supplier<InputStream>> resources = new LinkedHashMap<>();

    public static Map<String, Supplier<InputStream>> generate(Collection<DragonDefinition> definitions, boolean client) {
        return generate(definitions, client, new Additions(Map.of(), Map.of(), Map.of(), Map.of()));
    }

    /** Add entries before language files and tags are serialized, so a single pack serves all dragon resources. */
    public record Additions(Map<String,byte[]> files, Map<String,String> en, Map<String,String> zh,
                            Map<String,List<String>> tags) {}

    public static Map<String, Supplier<InputStream>> generate(Collection<DragonDefinition> definitions, boolean client,
                                                               Additions additions) {
        DragonDefaults generator = new DragonDefaults();
        generator.populate(definitions, client, additions);
        return Collections.unmodifiableMap(generator.resources);
    }

    private void populate(Collection<DragonDefinition> definitions, boolean client, Additions additions) {
        Map<String, String> en = new LinkedHashMap<>(), zh = new LinkedHashMap<>();
        Map<String, List<String>> tags = new TreeMap<>();
        for (DragonDefinition def : definitions) {
            if (def.builtIn()) continue;
            if (client) client(def, en, zh);
            else server(def, tags);
        }
        additions.files.forEach((path,data) -> {
            if (resources.containsKey(key(path))) throw new IllegalStateException("Duplicate dragon resource " + path);
            bytes(path, data);
        });
        if (client) {
            mergeLanguage(en, additions.en);
            mergeLanguage(zh, additions.zh);
            DragonBreathMasks.add(definitions, this::bytes);
            json("lang/en_us", en);
            json("lang/zh_cn", zh);
        } else {
            additions.tags.forEach((key,values) -> tags.computeIfAbsent(key, ignored -> new ArrayList<>()).addAll(values));
            tags.forEach((path, values) -> json(path, Map.of("replace", false, "values", values)));
        }
    }

    private static void mergeLanguage(Map<String,String> original, Map<String,String> additions) {
        additions.forEach((key, value) -> {
            String prior = original.putIfAbsent(key,value);
            if (prior != null && !prior.equals(value)) throw new IllegalStateException("Duplicate dragon translation " + key);
        });
    }

    private static byte[] template(String path) {
        try (InputStream in = DragonDefaults.class.getResourceAsStream(path)) {
            if (in == null) throw new FileNotFoundException(path);
            return in.readAllBytes();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private void json(String path, Object data) {
        bytes(path + ".json", GSON.toJson(data).getBytes(StandardCharsets.UTF_8));
    }

    private static String key(String path) { return path.contains(":") ? path : "iceandfire:" + path; }
    private void bytes(String path, byte[] data) {
        resources.put(key(path), () -> new ByteArrayInputStream(data));
    }
    private void alias(String path, String source) {
        String resource = "/assets/iceandfire/" + source;
        resources.put(key(path), () -> Objects.requireNonNull(DragonDefaults.class.getResourceAsStream(resource), resource));
    }
    private void client(DragonDefinition d, Map<String,String> en, Map<String,String> zh) {
        String s = d.id(), b = d.base();
        String title = d.name() + " Dragon", cn = d.zhName() + "龙";
        if (d.breedingLily()) {
            String source = b.equals("ice") ? "frost" : b;
            // Dedicated models and translations live in the normal resource pack.
            // Species without custom art can still use the parent's flowers and bowls.
            if (DragonDefaults.class.getResource("/assets/iceandfire/blockstates/" + d.lilyId() + ".json") == null)
                block(d.lilyId(), source + "_lily", d.name() + " Lily", d.zhName() + "百合", en, zh);
            if (DragonDefaults.class.getResource("/assets/iceandfire/models/item/" + d.stewId() + ".json") == null)
                item(d.stewId(), source + "_stew", d.name() + " Lily Stew", d.zhName() + "花汤", en, zh);
        }
        en.put("entity.iceandfire." + d.dragonId(), title);
        zh.put("entity.iceandfire." + d.dragonId(), cn);
        en.put("dragon." + s, title);
        zh.put("dragon." + s, cn);
        for (String job : List.of("blood","heart","flesh")) {
            item(s+"_dragon_"+job, b+"_dragon_"+job, title+" "+title(job), cn+switch (job) {
                case "blood" -> "血"; case "heart" -> "心"; default -> "肉";
            }, en, zh);
        }
        item("spawn_egg_"+d.dragonId(),"spawn_egg_"+b+"_dragon",title+" Spawn Egg",cn+"刷怪蛋",en,zh);
        item("dragon_skull_"+s,"dragon_skull_"+b,title+" Skull",cn+"头骨",en,zh);
        item("summoning_crystal_"+s,"summoning_crystal_"+b,title+" Summoning Crystal",cn+"召唤水晶",en,zh);
        item(d.steelId(),"dragonsteel_"+b+"_ingot",title+"steel Ingot",cn+"钢锭",en,zh);
        block("dragonsteel_"+s+"_block","dragonsteel_"+b+"_block",title+"steel Block",cn+"钢块",en,zh);
        en.put("container.dragonforge_"+s,title+" Forge");
        zh.put("container.dragonforge_"+s,cn+"钢锻炉");
        for (String part : List.of("brick","core","core_disabled","input")) {
            String label = switch (part) { case "brick" -> "炉砖"; case "input" -> "龙息口"; default -> "核心"; };
            block("dragonforge_"+s+"_"+part,"dragonforge_"+b+"_"+part,
                    title+" Forge "+(part.startsWith("core") ? "Core" : title(part)), cn+"钢锻炉"+label, en, zh);
        }
        forgeAssets(d);
        gearModels(d, en, zh);
        String poses = "textures/entity/" + s + "dragon/";
        String donor = "textures/entity/" + b + "dragon/";
        for (int stage = 1; stage <= 5; stage++) {
            alias(poses + s + "_skeleton_" + stage + ".png", donor + b + "_skeleton_" + stage + ".png");
        }
        for (var v : d.variants()) {
            for (int stage = 1; stage <= 5; stage++) {
                for (String state : List.of(".png", "_eyes.png", "_sleeping.png")) {
                    String ending = "_" + stage + state;
                    alias(poses + v.id() + ending, donor + v.skin() + ending);
                }
            }
            for (String part : List.of("male_", "egg_")) {
                alias(poses + part + v.id() + ".png", donor + part + v.skin() + ".png");
            }
            String name = d.variants().size() == 1 ? title : title(v.id())+" "+title;
            String nameZh = d.variants().size() == 1 ? cn : cn+" · "+v.id();
            en.put("dragon."+v.id(),name);
            zh.put("dragon."+v.id(),nameZh);
            item("dragonegg_"+v.id(),"dragonegg_"+v.skin(),name+" Egg",nameZh+"蛋",en,zh);
            item("dragonscales_"+v.id(),"dragonscales_"+v.skin(),name+" Scales",nameZh+"鳞片",en,zh);
            block("dragonscale_"+v.id(),"dragonscale_"+v.skin(),name+" Scale Block",nameZh+"鳞块",en,zh);
            for (String slot : List.of("helmet","chestplate","leggings","boots")) {
                item("armor_"+v.id()+"_"+slot,"armor_"+v.skin()+"_"+slot,name+" Scale "+title(slot),nameZh+"鳞甲",en,zh);
            }
            for (int layer : List.of(1,2)) {
                String path = "textures/models/armor/dragon_scales_"+v.id()+"_layer_"+layer+".png";
                alias(path, "textures/models/armor/dragon_scales_"+v.skin()+"_layer_"+layer+".png");
            }
        }
    }
    private void gearModels(DragonDefinition def, Map<String, String> en, Map<String, String> zh) {
        String species = def.id(), donor = def.base();
        for (var gear : DragonGear.values()) {
            String id = gear.id(species);
            String model = new String(template("/assets/iceandfire/models/item/" + gear.id(donor) + ".json"),
                    StandardCharsets.UTF_8);
            // Preserve upstream display transforms; allow a single PNG override per new piece.
            String ownTexture = "item/" + gear.texture(species);
            String original = "item/" + gear.texture(donor);
            bytes("models/item/" + id + ".json", model.replace("iceandfire:" + original,
                    "iceandfire:" + ownTexture).getBytes(StandardCharsets.UTF_8));
            alias("textures/" + ownTexture + ".png", "textures/" + original + ".png");
            en.put("item.iceandfire." + id, gear.english(def));
            zh.put("item.iceandfire." + id, gear.chinese(def));
            if (gear.group == DragonGear.Group.BARDING) {
                String path = "textures/entity/dragon_armor/armor_" + gear.part + "_dragon_steel_";
                alias(path + species + ".png", path + donor + ".png");
            }
        }
        for (int layer : List.of(1, 2)) {
            String path = "textures/models/armor/dragonsteel_";
            String end = "_layer_" + layer + ".png";
            alias(path + species + end, path + donor + end);
        }
        // DragonArmorItem shows one material label with the body part on the next tooltip line.
        String key = "item.iceandfire.dragonarmor_dragon_steel_" + species;
        en.put(key, def.name() + " Dragonsteel Dragon Armor");
        zh.put(key, def.zhName() + "龙钢龙铠");
        en.put("material.dragonsteel_" + species, def.name() + " Dragonsteel");
        zh.put("material.dragonsteel_" + species, def.zhName() + "龙钢");
    }

    private void forgeAssets(DragonDefinition d) {
        String donor = "dragonforge_" + d.base(), forge = "dragonforge_" + d.id();
        String assets = "/assets/iceandfire/";
        bytes("textures/gui/" + forge + ".png", DragonForgeArt.palette(template(
                assets + "textures/gui/" + donor + ".png"), d, true));
        for (String suffix : List.of("_brick","_brick_grill","_input","_input_active","_core","_core_disabled")) {
            String key = forge+suffix, base = donor+suffix;
            for (String dir : List.of("blockstates/","models/item/","models/block/")) {
                if (!dir.equals("models/block/") && (suffix.equals("_brick_grill") || suffix.equals("_input_active"))) continue;
                String json = new String(template(assets+dir+base+".json"), StandardCharsets.UTF_8);
                bytes(dir+key+".json",json.replace(donor+"_",forge+"_").getBytes(StandardCharsets.UTF_8));
            }
            String png = "textures/block/";
            bytes(png+key+".png",DragonForgeArt.palette(template(assets+png+base+".png"),d,false));
            if (suffix.equals("_core") || suffix.equals("_brick_grill"))
                alias(png+key+".png.mcmeta",png+base+".png.mcmeta");
        }
    }

    private static String title(String s) { return Character.toUpperCase(s.charAt(0))+s.substring(1).replace('_',' '); }
    private void item(String id, String source, String name, String local, Map<String,String> en, Map<String,String> zh) {
        alias("models/item/"+id+".json", "models/item/"+source+".json");
        en.put("item.iceandfire."+id,name);
        zh.put("item.iceandfire."+id,local);
    }
    private void block(String id, String source, String name, String local, Map<String,String> en, Map<String,String> zh) {
        item(id,source,name,local,en,zh);
        alias("blockstates/"+id+".json", "blockstates/"+source+".json");
        en.put("block.iceandfire."+id,name);
        zh.put("block.iceandfire."+id,local);
    }
    private void server(DragonDefinition d, Map<String,List<String>> tags) {
        String s = d.id(), b = d.base();
        if (d.breedingLily()) {
            tag(tags, "minecraft:item/small_flowers", d.lilyId());
            tag(tags, "minecraft:block/small_flowers", d.lilyId());
            cloneData("loot_table/blocks/fire_lily", "fire", s);
            json("justenoughbreeding:recipe/breeding/iceandfire/" + d.dragonId(), Map.of(
                    "neoforge:conditions", List.of(Map.of("type", "neoforge:mod_loaded", "modid", "justenoughbreeding")),
                    "type", "justenoughbreeding:breeding", "mod", "iceandfire",
                    "input_entity", key(d.dragonId()), "inputs", List.of(Map.of("item", key(d.stewId()))),
                    "outputs", d.variants().stream().map(v -> Map.of("item", key("dragonegg_" + v.id()))).toList(),
                    "spawn_eggs", List.of(Map.of("item", key("spawn_egg_" + d.dragonId())))));
        }
        tag(tags,"entity_type/"+b+"_dragon",d.dragonId());
        if (b.equals("ice")) {
            tag(tags,"minecraft:entity_type/can_breathe_under_water",d.dragonId());
            tag(tags,"minecraft:entity_type/freeze_immune_entity_types",d.dragonId());
        }
        for (String tag : List.of("minecraft:item/skulls","c:item/skulls")) tag(tags,tag,"dragon_skull_"+s);
        tag(tags,"minecraft:item/meat",s+"_dragon_flesh");
        tag(tags,"c:item/ingots",d.steelId());
        tag(tags,"minecraft:block/mineable/pickaxe","dragonsteel_"+s+"_block");
        for (String part : List.of("brick","core","core_disabled","input"))
            tag(tags,"minecraft:block/mineable/pickaxe","dragonforge_"+s+"_"+part);
        tag(tags,"item/dragon_skulls","dragon_skull_"+s);
        tag(tags,"item/dragon_bloods",d.bloodId());
        tag(tags,"item/dragon_hearts",s+"_dragon_heart");
        tag(tags,"item/dragon_steels",d.steelId());
        tag(tags,"item/dragon_forge_bricks","dragonforge_"+s+"_brick");
        tag(tags,"item/dragon_forge_cores","dragonforge_"+s+"_core_disabled");
        tag(tags,"item/dragonsteel_swords",DragonGear.SWORD.id(s));
        tag(tags,"item/dragonsteel_axes",DragonGear.AXE.id(s));
        tag(tags,"item/blooded_dragonbone_swords",DragonGear.BLOOD_SWORD.id(s));
        for (DragonGear gear : DragonGear.values()) {
            tag(tags, gear.tag, gear.id(s));
            if (b.equals("lightning") && (gear.group == DragonGear.Group.TOOL || gear.group == DragonGear.Group.BLOOD))
                tag(tags, "item/make_item_drops_fireimmune", gear.id(s));
            String prototype = gear.id("fire");
            cloneData("recipe/" + prototype, "fire", s);
            if (gear.group != DragonGear.Group.BARDING) {
                String category = gear.group == DragonGear.Group.TOOL ? "tools" : "combat";
                cloneData("advancement/recipes/" + category + "/" + prototype, "fire", s);
            } else {
                // CE ships no recipe-book unlock for barding. Discover it with the matching steel block.
                unlockBarding(gear.id(s), "dragonsteel_" + s + "_block");
            }
        }
        for (String unlock : List.of("building_blocks/dragonforge_fire_brick","building_blocks/dragonforge_fire_input",
                "building_blocks/dragonforge_fire_core_disabled","building_blocks/dragonsteel_fire_ingot_to_dragonsteel_fire_block",
                "misc/dragonsteel_fire_block_to_dragonsteel_fire_ingot"))
            cloneData("advancement/recipes/" + unlock, "fire", s);
        for (String item : List.of("dragonforge_fire_brick","dragonforge_fire_core_disabled","dragonforge_fire_input",
                "summoning_crystal_fire","summoning_crystal_fire_reset","dragonforge/dragonsteel_fire_ingot",
                "dragonforge/fire_dragon_blood","dragonsteel_fire_ingot_to_dragonsteel_fire_block","dragonsteel_fire_block_to_dragonsteel_fire_ingot"))
            cloneData("recipe/"+item,"fire",s);
        for (String block : List.of("dragonforge_fire_brick","dragonforge_fire_core","dragonforge_fire_core_disabled",
                "dragonforge_fire_input","dragonsteel_fire_block")) cloneData("loot_table/blocks/"+block,"fire",s);
        for (var v : d.variants()) {
            tag(tags,"minecraft:block/mineable/pickaxe","dragonscale_"+v.id());
            tag(tags,"block/storage_blocks/scales/dragon/"+s,"dragonscale_"+v.id());
            tag(tags,"minecraft:item/head_armor","armor_"+v.id()+"_helmet");
            tag(tags,"minecraft:item/chest_armor","armor_"+v.id()+"_chestplate");
            tag(tags,"minecraft:item/leg_armor","armor_"+v.id()+"_leggings");
            tag(tags,"minecraft:item/foot_armor","armor_"+v.id()+"_boots");
            tag(tags,"item/dragon_eggs","dragonegg_"+v.id());
            tag(tags,"item/scales/dragon/"+s,"dragonscales_"+v.id());
            tag(tags,"item/scales/dragon","dragonscales_"+v.id());
            tag(tags,"item/storage_blocks/scales/dragon/"+s,"dragonscale_"+v.id());
            for (String slot : List.of("helmet","chestplate","leggings","boots")) cloneData("recipe/armor_red_"+slot,"red",v.id());
            cloneData("recipe/dragonscales_red_to_dragonscale_red","red",v.id());
            cloneData("recipe/dragonscale_red_to_dragonscales_red","red",v.id());
            cloneData("loot_table/blocks/dragonscale_red","red",v.id());
        }
    }
    private void unlockBarding(String itemId, String block) {
        String recipe = "iceandfire:" + itemId;
        json("advancement/recipes/combat/" + itemId, Map.of(
                "parent", "minecraft:recipes/root",
                "criteria", Map.of(
                        "has_item", Map.of("trigger", "minecraft:inventory_changed", "conditions",
                                Map.of("items", List.of(Map.of("items", List.of("iceandfire:" + block))))),
                        "has_the_recipe", Map.of("trigger", "minecraft:recipe_unlocked", "conditions", Map.of("recipe", recipe))),
                "requirements", List.of(List.of("has_item", "has_the_recipe")),
                "rewards", Map.of("recipes", List.of(recipe))));
    }

    private void cloneData(String original, String key, String to) {
        String data = new String(template("/data/iceandfire/"+original+".json"), StandardCharsets.UTF_8);
        // Only replace a complete ID segment. "fire" in the namespace must never change.
        String pattern = "(^|[_:/\"])"+key+"(?=[_\"/]|$)";
        data = data.replaceAll(pattern, "$1"+to);
        bytes(original.replaceAll(pattern,"$1"+to)+".json", data.getBytes(StandardCharsets.UTF_8));
    }
    private static void tag(Map<String,List<String>> tags, String path, String value) {
        tags.computeIfAbsent(key(path).replace(":", ":tags/"), ignored -> new ArrayList<>()).add("iceandfire:"+value);
    }

}
