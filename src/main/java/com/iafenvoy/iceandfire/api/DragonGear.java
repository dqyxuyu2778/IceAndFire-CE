package com.iafenvoy.iceandfire.api;

import java.util.Locale;

/** One list drives registration, tags, recipes and the generated client models. */
public enum DragonGear {
    SWORD(Group.TOOL, "swords", "剑"),
    PICKAXE(Group.TOOL, "pickaxes", "镐"),
    AXE(Group.TOOL, "axes", "斧"),
    SHOVEL(Group.TOOL, "shovels", "锹"),
    HOE(Group.TOOL, "hoes", "锄"),
    HELMET(Group.ARMOR, "head_armor", "头盔"),
    CHESTPLATE(Group.ARMOR, "chest_armor", "胸甲"),
    LEGGINGS(Group.ARMOR, "leg_armor", "护腿"),
    BOOTS(Group.ARMOR, "foot_armor", "战靴"),
    HEAD(Group.BARDING, "dragon_armor_head", "头铠"),
    NECK(Group.BARDING, "dragon_armor_neck", "颈铠"),
    BODY(Group.BARDING, "dragon_armor_body", "身铠"),
    TAIL(Group.BARDING, "dragon_armor_tail", "尾铠"),
    BLOOD_SWORD(Group.BLOOD, "swords", "骨血剑");

    public enum Group { TOOL, ARMOR, BARDING, BLOOD }
    public final Group group;
    public final String part;
    public final String tag;
    private final String cn;

    DragonGear(Group group, String tag, String cn) {
        this.group = group;
        this.part = name().toLowerCase(Locale.ROOT);
        this.tag = (group == Group.BARDING ? "item/" : "minecraft:item/") + tag;
        this.cn = cn;
    }

    public String id(String species) {
        return switch (group) {
            case BARDING -> "dragonarmor_dragon_steel_" + species + "_" + part;
            case BLOOD -> "dragonbone_sword_" + species;
            default -> "dragonsteel_" + species + "_" + part;
        };
    }

    public String texture(String species) {
        return switch (group) {
            case BARDING -> "dragonarmor_dragonsteel_" + species + "_" + part;
            case BLOOD -> "dragon_sword_" + species;
            default -> id(species);
        };
    }

    public String english(DragonDefinition def) {
        String title = Character.toUpperCase(part.charAt(0)) + part.substring(1);
        return def.name() + switch (group) {
            case BLOOD -> " Blood-Tempered Dragonbone Sword";
            case BARDING -> " Dragonsteel Dragon Armor (" + title + ")";
            default -> " Dragonsteel " + title;
        };
    }

    public String chinese(DragonDefinition def) {
        return def.zhName() + "龙" + (group == Group.BLOOD ? "" : "钢") + cn;
    }
}
