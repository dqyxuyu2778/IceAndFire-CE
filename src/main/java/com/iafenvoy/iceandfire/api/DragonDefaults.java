package com.iafenvoy.iceandfire.api;

import com.google.gson.Gson;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Supplier;

/** Pure resource generation for the in-memory pack. Image aliases read from the jar on demand. */
public final class DragonDefaults {
    private static final Gson GSON = new Gson();
    private final Map<String, Supplier<InputStream>> resources = new LinkedHashMap<>();

    public static Map<String, Supplier<InputStream>> generate(Collection<DragonDefinition> definitions, boolean client) {
        DragonDefaults generator = new DragonDefaults();
        generator.populate(definitions, client);
        return Collections.unmodifiableMap(generator.resources);
    }

    private void populate(Collection<DragonDefinition> definitions, boolean client) {
        Map<String, String> en = new LinkedHashMap<>(), zh = new LinkedHashMap<>();
        Map<String, List<String>> tags = new TreeMap<>();
        for (DragonDefinition def : definitions) {
            if (def.builtIn()) continue;
            if (client) client(def, en, zh);
            else server(def, tags);
        }
        if (client) {
            json("lang/en_us", en);
            json("lang/zh_cn", zh);
        } else tags.forEach((path, values) -> json(path, Map.of("replace", false, "values", values)));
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
            tag(tags,"item/scales/dragon/"+s,"dragonscales_"+v.id());
            tag(tags,"item/scales/dragon","dragonscales_"+v.id());
            tag(tags,"item/storage_blocks/scales/dragon/"+s,"dragonscale_"+v.id());
            for (String slot : List.of("helmet","chestplate","leggings","boots")) cloneData("recipe/armor_red_"+slot,"red",v.id());
            cloneData("recipe/dragonscales_red_to_dragonscale_red","red",v.id());
            cloneData("recipe/dragonscale_red_to_dragonscales_red","red",v.id());
            cloneData("loot_table/blocks/dragonscale_red","red",v.id());
        }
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
