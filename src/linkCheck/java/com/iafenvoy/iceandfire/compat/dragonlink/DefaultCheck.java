package com.iafenvoy.iceandfire.compat.dragonlink;

import com.google.gson.*;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class DefaultCheck {
    static int checks;
    private static void expect(boolean cond,String key) {
        checks++;
        if (!cond) throw new AssertionError(key);
    }
    private static String json(Map<String,byte[]> records,String key) {
        expect(records.containsKey(key),key);
        return new String(records.get(key),StandardCharsets.UTF_8);
    }
    static Map<String,byte[]> files(Collection<DragonDefinition> dragons, boolean client, LinkFeatures features) throws Exception {
        var result=new LinkedHashMap<String,byte[]>();
        for (var entry:DragonLink.defaults(dragons,client,features).entrySet()) {
            try (var stream=entry.getValue().get()) { result.put(entry.getKey(),stream.readAllBytes()); }
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        var dragons=new ArrayList<DragonDefinition>();
        for (String key:DragonDefinition.BASES) {
            Path file=Path.of(args[0],key+".json");
            dragons.add(DragonDefinition.parse(key,JsonParser.parseString(Files.readString(file)).getAsJsonObject()));
        }
        dragons.add(new DragonDefinition.Builder("tempest").base("lightning").name("Tempest").zhName("风暴")
                .tint("#89DDFC").piscivore(false).variant("storm_cloud","electric","aqua").build());
        expect(VisualSkin.ofBase(null) == VisualSkin.UNFORMED,"unformed or empty");
        expect(VisualSkin.ofBase("invalid") == VisualSkin.UNFORMED,"unrecognized");
        for (var d:dragons)
            expect(VisualSkin.ofBase(d.base()).getSerializedName().equals(d.base()),"base visual "+d.id());
        expect(VisualSkin.ofBase(dragons.getLast().base()) == VisualSkin.LIGHTNING,"custom lightning child");
        for (boolean client:List.of(true,false)) {
            var files=files(dragons,client,new LinkFeatures(true,true,true,true));
            String folder=client?"assets":"data";
            for (var e:files.entrySet()) {
                String[] p=e.getKey().split(":",2);
                if (p[1].endsWith(".json") || p[1].endsWith(".mcmeta")) {
                    String text=json(files,e.getKey());
                    expect(!text.contains("@id@"),e.getKey());
                    expect(JsonParser.parseString(text).isJsonObject(),e.getKey());
                }
                Path file=Path.of(args[1],folder,p[0],p[1]);
                Files.createDirectories(file.getParent());
                Files.write(file,e.getValue());
            }
            System.out.println("checked "+folder+" "+files.size()+" files, dragon count="+dragons.size());
            for (DragonDefinition def:dragons) {
                String id=def.id(), ns="iceandfire:";
                if (client && !def.builtIn()) {
                    String port = "me_forge_interface_" + id;
                    String props = json(files,ns+"blockstates/me_forge_interface.json");
                    expect(props.contains("skin="+VisualSkin.portValue(id)) && props.contains(port),"port state "+id);
                    String look = json(files,ns+"models/block/"+port+".json");
                    expect(look.contains("dragonforge_"+id+"_brick") && look.contains("dragonforge_"+id+"_input"),
                            "ported brick and inlet "+id);
                    expect(!look.contains("dragonforge_"+def.base()+"_brick"),"no base leakage "+id);
                }
                if (client) {
                    expect(json(files,ns+"models/item/"+def.bloodId()+"_bucket.json").contains("neoforge:item/bucket"),id);
                    expect(json(files,ns+"models/item/"+def.bloodId()+"_bucket.json").contains(ns+def.bloodId()),id);
                    String me = "me_dragonforge_"+id+"_core";
                    expect(json(files,ns+"blockstates/"+me+".json").contains(me),id);
                    if (!def.builtIn()) {
                        String model = json(files,ns+"models/block/"+me+".json");
                        for (String part:List.of("shell","face","memory","matrix")) {
                            String sprite=id+"_forge_"+part;
                            expect(model.contains("block/"+sprite) && files.containsKey(ns+"textures/block/"+sprite+".png"),sprite);
                        }
                        String tail="_dragon_breath.png";
                        byte[] breath = files.get(ns+"textures/block/"+id+tail);
                        try (var original=DefaultCheck.class.getResourceAsStream("/assets/iceandfire/textures/block/"+def.base()+tail)) {
                            expect(breath!=null && original!=null && !Arrays.equals(original.readAllBytes(),breath),"dedicated AE breath art "+id);
                        }
                    }
                    for (String form:LinkDefaults.FORMS) {
                        expect(json(files,ns+"models/item/dragonsteel_"+id+"_"+form+".json").contains("item/dragonsteel_"+def.base()+"_"+form),form);
                    }
                    expect(json(files,ns+"lang/zh_cn.json").contains(def.zhName()+"龙息"),id);
                } else {
                    expect(files.keySet().stream().noneMatch(key -> key.startsWith(ns+"recipe/me_dragonforge/")),id);
                    expect(files.containsKey(ns+"recipe/dragonsteel/"+id+"/nuggets.json"),id);
                    expect(json(files,"thaumaturge:data_maps/entity_type/entity_aspects.json").contains("iceandfire:"+def.dragonId()),id);
                    for (var v:def.variants()) expect(json(files,"thaumaturge:data_maps/item/base_aspects.json").contains("iceandfire:dragonegg_"+v.id()),id);
                }
            }
        }
        System.out.println("DefaultCheck: "+checks+" checks passed");
    }
}
