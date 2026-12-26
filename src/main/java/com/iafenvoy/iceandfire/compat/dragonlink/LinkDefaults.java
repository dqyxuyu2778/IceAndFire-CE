package com.iafenvoy.iceandfire.compat.dragonlink;

import com.google.gson.*;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import com.iafenvoy.iceandfire.api.DragonDefaults;
import com.iafenvoy.iceandfire.api.DragonForgeArt;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Pack templates. Only validated lower-case registry names go into JSON substitution.
 * Names are serialized as JSON values, never used as file paths. */
final class LinkDefaults {
    static final List<String> FORMS = List.of("plate","dust","gear","rod","bolt","ring","nugget");
    private static final String NS = DragonLink.ID;
    private final LinkFeatures features;

    private LinkDefaults(LinkFeatures features) {
        this.features = features;
    }
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private final Map<String,byte[]> files = new LinkedHashMap<>();
    private final Map<String,List<String>> tags = new LinkedHashMap<>();
    private final Map<String,String> en = new LinkedHashMap<>(), zh = new LinkedHashMap<>();
    private static final Map<String,String> FORM_CN = Map.of("plate","板","dust","粉","gear","齿轮",
            "rod","杆","bolt","螺栓","ring","环","nugget","粒");
    private static byte[] read(String path) {
        try (InputStream in=LinkDefaults.class.getResourceAsStream("/"+path)) {
            if (in==null) throw new IllegalStateException("Missing dragon link resource "+path);
            return in.readAllBytes();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    static DragonDefaults.Additions generate(Collection<DragonDefinition> species,boolean assets,LinkFeatures features) {
        var gen=new LinkDefaults(features);
        if (assets) {
            for (var d:species) gen.client(d);
            if (features.ae()) gen.ports(species);
        } else {
            var templates=JsonParser.parseString(new String(read("dragonlink/recipes.json"),StandardCharsets.UTF_8)).getAsJsonObject();
            for (var d:species) gen.server(d,templates);
            if (features.ae()) gen.machine("me_forge_interface");
            if (features.nest()) gen.machine("me_dragon_nest");
            if (features.thaumaturge()) gen.aspects(species);
        }
        return new DragonDefaults.Additions(gen.files,gen.en,gen.zh,gen.tags);
    }
    private void put(String path,Object value) {
        if (!path.contains(":")) path=NS+":"+path;
        if (files.putIfAbsent(path,GSON.toJson(value).getBytes(StandardCharsets.UTF_8))!=null)
            throw new IllegalArgumentException("Duplicate generated file "+path);
    }
    private void tag(String key,String value) { tags.computeIfAbsent(key,k->new ArrayList<>()).add(value); }
    private void lang(String key,String english,String chinese) {
        en.put(key,english); zh.put(key,chinese);
    }

    private void machine(String block) {
        String item=NS+":"+block;
        tag("minecraft:tags/block/mineable/pickaxe",item);
        tag("minecraft:tags/block/needs_iron_tool",item);
        put("loot_table/blocks/"+block+".json",Map.of("type","minecraft:block","pools",List.of(
                Map.of("rolls",1,"entries",List.of(Map.of("type","minecraft:item","name",item)),
                    "conditions",List.of(Map.of("condition","minecraft:survives_explosion"))))));
    }

    private void server(DragonDefinition d,JsonObject templates) {
        String id=d.id(), material="dragonsteel_"+id;
        if (features.ae()) machine("me_dragonforge_"+id+"_core");
        for (String form:List.of("ingot","plate","dust","gear","rod","bolt","ring","nugget")) {
            String name=form.equals("ingot") ? "iceandfire:"+d.steelId() : NS+":"+material+"_"+form;
            String parent="c:tags/item/"+form+"s";
            tag(parent+"/"+material,name);
            tag(parent,"#c:"+form+"s/"+material);
        }
        tag("c:tags/fluid/"+d.bloodId(),NS+":"+d.bloodId());
        tag("c:tags/fluid/"+d.bloodId(),NS+":"+d.bloodId()+"_flowing");
        tag("c:tags/item/buckets/"+d.bloodId(),NS+":"+d.bloodId()+"_bucket");
        tag("c:tags/item/buckets","#c:buckets/"+d.bloodId());
        for (var e:templates.entrySet()) {
            String path="recipe/"+e.getKey().replace("@id@",id)+".json";
            String text=GSON.toJson(e.getValue()).replace("@id@",id);
            put(path,JsonParser.parseString(text));
        }
    }

    private void ports(Collection<DragonDefinition> species) {
        var variants = new LinkedHashMap<String,Object>();
        for (var d : species) {
            if (d.builtIn()) continue; // unchanged baked variants from the normal blockstate pack
            String id = d.id(), brick = NS + ":block/dragonforge_" + id + "_brick";
            String port = "me_forge_interface_" + id;
            variants.put("skin=" + VisualSkin.portValue(id), Map.of("model", NS + ":block/" + port));
            put("models/block/" + port + ".json", Map.of("parent",NS+":block/me_forge_interface_formed",
                    "textures",Map.of("brick",brick,"socket",NS+":block/dragonforge_"+id+"_input","particle",brick)));
        }
        if (!variants.isEmpty()) put("blockstates/me_forge_interface.json", Map.of("variants",variants));
    }

    private void client(DragonDefinition d) {
        String id=d.id(), base=d.base(), name=d.name(), cn=d.zhName();
        if (features.ae()) {
            String header="me_dragonforge_"+id+"_core";
            String block=NS+":block/"+header;
            lang("block."+NS+"."+header,"ME "+name+" Dragonforge Core","ME "+cn+"龙钢锻炉核心");
            put("blockstates/"+header+".json",Map.of("variants",Map.of("",Map.of("model",block))));
            put("models/item/"+header+".json",Map.of("parent",block));
            lang("jei."+NS+".species."+id,name+" Dragon",cn+"龙");
            lang("gui."+NS+".steel."+id,name+" Steel",cn+"龙钢");
            lang("resource."+NS+"."+id+"_dragon_breath",name+" Dragon Breath",cn+"龙息");
            if (!d.builtIn()) {
                String in = "assets/"+NS+"/textures/block/", out = NS+":textures/block/";
                String plume = "_dragon_breath.png";
                files.put(out+id+plume,DragonForgeArt.forMachine(read(in+base+plume), d, true));
                files.put(out+id+plume+".mcmeta",read(in+base+plume+".mcmeta"));
                String donor = "assets/"+NS+"/models/block/me_dragonforge_"+base+"_core.json";
                String core = new String(read(donor),StandardCharsets.UTF_8).replace(base+"_forge_", id+"_forge_");
                files.put(NS+":models/block/"+header+".json",core.getBytes(StandardCharsets.UTF_8));
                for (String part:List.of("shell","face","memory","matrix")) {
                    String stem = "_forge_"+part+".png";
                    files.put(out+id+stem, DragonForgeArt.forMachine(read(in+base+stem),d,false));
                }
            }
        }
        for (String form:FORMS) {
            String path="dragonsteel_"+id+"_"+form;
            String title=Character.toUpperCase(form.charAt(0))+form.substring(1);
            lang("item."+NS+"."+path,name+" Dragonsteel "+title,cn+"龙钢"+FORM_CN.get(form));
            put("models/item/"+path+".json",Map.of("parent","minecraft:item/generated",
                    "textures",Map.of("layer0",NS+":item/dragonsteel_"+base+"_"+form)));
        }
        String blood=d.bloodId();
        lang("fluid."+NS+"."+blood,name+" Dragon Blood",cn+"龙血");
        lang("block."+NS+"."+blood,name+" Dragon Blood",cn+"龙血");
        lang("item."+NS+"."+blood+"_bucket",name+" Dragon Blood Bucket",cn+"龙血桶");
        put("blockstates/"+blood+".json",Map.of("variants",Map.of("",Map.of("model",NS+":block/"+blood))));
        put("models/block/"+blood+".json",Map.of("textures",Map.of("particle",NS+":fluid/"+base+"_dragon_blood_still")));
        put("models/item/"+blood+"_bucket.json",Map.of("parent","neoforge:item/bucket","loader","neoforge:fluid_container",
                "fluid",NS+":"+blood));
    }

    private void aspects(Collection<DragonDefinition> dragons) {
        Map<String,Object> items=new TreeMap<>(), mobs=new TreeMap<>();
        for (var d:dragons) {
            String prefix="iceandfire:", id=d.id();
            String nature=switch(d.base()) { case "fire"->"ignis"; case "ice"->"gelum"; default->"potentia"; };
            for (var v:d.variants()) {
                items.put(prefix+"dragonegg_"+v.id(),values("draco",5,nature,5,"desiderium",20,"bestia",6));
                items.put(prefix+"dragonscales_"+v.id(),values("draco",5,nature,5,"desiderium",20,"bestia",6,"praemunio",7));
            }
            items.put(prefix+"dragon_skull_"+id,values("mortuus",15,"draco",20,"praecantatio",2,nature,5));
            items.put(prefix+d.dragonId()+"_flesh",values("mortuus",10,"bestia",10,"draco",15,nature,10,"victus",3));
            items.put(prefix+d.dragonId()+"_heart",values("victus",10,"bestia",10,"draco",15,nature,10,"spiritus",30));
            items.put(prefix+d.bloodId(),values("victus",10,"bestia",10,"draco",15,nature,10,"alkimia",30));
            mobs.put(prefix+d.dragonId(),values(nature,25,"bestia",15,"volatus",25,"cognitio",5,"draco",50,"praecantatio",10));
        }
        aspectData("item/base_aspects",items);
        aspectData("entity_type/entity_aspects",mobs);
    }

    // One data map per registry, combining fixed dragon items with all catalog variants.
    private void aspectData(String path,Map<String,Object> extra) {
        String resource="dragonlink/data/thaumaturge/data_maps/"+path+".json";
        JsonObject root=JsonParser.parseString(new String(read(resource),StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject values=root.getAsJsonObject("values");
        extra.forEach((id,value) -> values.add(id,GSON.toJsonTree(value)));
        put("thaumaturge:data_maps/"+path+".json",root);
    }
    private static List<Map<String,Object>> values(Object... pairs) {
        List<Map<String,Object>> result=new ArrayList<>();
        for (int n=0;n<pairs.length;n+=2) {
            String path=(String)pairs[n];
            String namespace=switch(path) {
                case "draco","mythus" -> NS;
                default -> "thaumaturge";
            };
            result.add(Map.of("aspect",namespace+":"+path,"amount",pairs[n+1]));
        }
        return result;
    }
}
