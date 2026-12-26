package com.iafenvoy.iceandfire.compat.dragonlink;

import com.google.gson.JsonParser;
import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import com.iafenvoy.iceandfire.compat.jei.IceAndFireJeiPlugin;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.fml.ModList;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

/** The production jar with no AE2, LDLib2, Astral or their add-ons on the class path. */
public final class LinkIsolationCheck {
    private static int checks;
    private static void check(boolean condition, Object what) {
        checks++;
        if (!condition) throw new AssertionError(what);
    }

    private static String json(Map<String,byte[]> files,String name) {
        check(files.containsKey(name),name);
        return new String(files.get(name), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        var loader = LinkIsolationCheck.class.getClassLoader();
        for (var name:List.of("appeng/api/stacks/AEKey", "com/lowdragmc/lowdraglib2/gui/factory/BlockUIMenuType",
                              "hellfirepvp/astralsorcery/common/lumen/Lumen")) {
            check(loader.getResource(name+".class")==null,name);
        }
        net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        var mods=ModList.of(List.of(),List.of());
        var init=ModList.class.getDeclaredMethod("setLoadedMods",List.class);
        init.setAccessible(true);
        init.invoke(mods,List.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var bus=BusBuilder.builder().build();
        DragonLink.install(bus);
        DragonLinkClient.install(bus);
        var jei=new IceAndFireJeiPlugin();
        check(jei.getPluginUid().getNamespace().equals("iceandfire"),jei.getPluginUid());
        jei.registerIngredients(null);
        jei.registerAdvanced(null);
        jei.registerRecipeTransferHandlers(null);
        DragonCatalog.create("flowing_fire").name("Ember").zhName("余烬").base("fire")
                .variant("flowing_flame","red","red");
        DragonCatalog.freeze(Path.of("empty-fixture"));
        DragonLink.onCatalog(null);
        var species=DragonCatalog.all();
        var fluids=new TreeSet<String>();
        DragonLink.FLUIDS.getEntries().forEach(holder->fluids.add(holder.getId().toString()));
        check(fluids.size()==species.size()*2,fluids);
        check(fluids.contains("iceandfire:fire_dragon_blood_flowing"),fluids);
        check(fluids.contains("iceandfire:flowing_fire_dragon_blood"),fluids);
        check(DragonLink.ITEMS.getEntries().size()==8*species.size(),"industrial items + one bucket per dragon");
        check(DragonLink.BLOCKS.getEntries().size()==species.size(),"only blood blocks without AE");
        check(DragonLink.ENTITIES.getEntries().isEmpty(),"absent storage cannot register machine entities");

        // Exercise all switches as pure resource generation, even with their classes physically absent.
        for (int mask=0;mask<16;mask++) {
            Set<String> enabled=new HashSet<>();
            int bit=1;
            for(String id:List.of("ae2","ldlib2","astralsorcery","thaumaturge")) {
                if((mask & bit)!=0)enabled.add(id);
                bit<<=1;
            }
            var f=LinkFeatures.detect(enabled::contains);
            check(f.ae()==((mask&1)!=0),mask);
            check(f.nest()==((mask&3)==3),mask);
            check(f.astral()==((mask&4)!=0),mask);
            check(f.thaumaturge()==((mask&8)!=0),mask);
            var client=DefaultCheck.files(species,true,f);
            var data=DefaultCheck.files(species,false,f);
            String zh=json(client,"iceandfire:lang/zh_cn.json");
            check(zh.contains("entity.iceandfire.flowing_fire_dragon"),"base language");
            check(zh.contains("item.iceandfire.dragonsteel_flowing_fire_plate"),"industrial language");
            check(zh.contains("resource.iceandfire.flowing_fire_dragon_breath")==f.ae(),"AE language");
            String picks=json(data,"minecraft:tags/block/mineable/pickaxe.json");
            check(picks.contains("iceandfire:dragonforge_flowing_fire_brick"),"native tag");
            check(picks.contains("iceandfire:me_forge_interface")==f.ae(),"port tag");
            check(picks.contains("iceandfire:me_dragon_nest")==f.nest(),"nest tag");
            check(data.containsKey("iceandfire:loot_table/blocks/me_forge_interface.json")==f.ae(),mask);
            check(data.containsKey("iceandfire:loot_table/blocks/me_dragon_nest.json")==f.nest(),mask);
            check(data.containsKey("thaumaturge:data_maps/item/base_aspects.json")==f.thaumaturge(),mask);
            check(data.containsKey("thaumaturge:data_maps/entity_type/entity_aspects.json")==f.thaumaturge(),mask);
            if (f.thaumaturge()) {
                String aspects=json(data,"thaumaturge:data_maps/item/base_aspects.json");
                check(aspects.contains("iceandfire:dragonbone"),"base aspect entry");
                check(aspects.contains("iceandfire:dragonegg_flowing_flame"),"variant aspect entry");
                check(aspects.contains("iceandfire:draco")&&!aspects.contains("thaumaturge:draco"),"draco owner");
            }
            for(DragonDefinition d:species) {
                String id=d.id();
                String blood=json(data,"c:tags/fluid/"+d.bloodId()+".json");
                check(blood.contains("iceandfire:"+d.bloodId()+"_flowing"),blood);
                check(JsonParser.parseString(blood).getAsJsonObject().getAsJsonArray("values").size()==2,blood);
                check(client.containsKey("iceandfire:blockstates/me_dragonforge_"+id+"_core.json")==f.ae(),id);
                check(data.containsKey("iceandfire:loot_table/blocks/me_dragonforge_"+id+"_core.json")==f.ae(),id);
                check(data.keySet().stream().filter(k->k.startsWith("iceandfire:recipe/dragonsteel/"+id+"/")).count()>0,id);
            }
        }
        System.out.printf("LinkIsolationCheck passed %d checks, JEI and client listeners without AE2, 16 dependency combinations, flowing_fire boundary%n",checks);
    }
}
