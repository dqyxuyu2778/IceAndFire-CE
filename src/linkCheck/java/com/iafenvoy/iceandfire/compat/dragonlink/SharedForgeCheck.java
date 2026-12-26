package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.stacks.*;
import appeng.crafting.pattern.AEProcessingPattern;
import com.google.gson.*;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;

/** Real upstream JSON, codec, tag lookup, RecipeManager, AE keys and counters. Only the item
 * registrations and recipe-type bootstrap are fixtures in this isolated JVM, not a running world. */
final class SharedForgeCheck {
    private static int tests;
    private static void check(boolean v,Object msg) {
        tests++;
        if (!v) throw new AssertionError(msg);
    }

    private static JsonObject read(String path) throws Exception {
        try(var stream=DragonDefinition.class.getResourceAsStream("/data/iceandfire/"+path+".json")) {
            if(stream==null) throw new AssertionError(path);
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
    private static Item register(String key) {
        return Registry.register(BuiltInRegistries.ITEM,ResourceLocation.parse(key),new Item(new Item.Properties()));
    }

    private static void registerFixtures(List<DragonDefinition> defs) throws Exception {
        ((MappedRegistry<?>)BuiltInRegistries.RECIPE_TYPE).unfreeze();
        Registry.register(BuiltInRegistries.RECIPE_TYPE,ResourceLocation.parse("iceandfire:dragonforge"),
                new RecipeType<DragonForgeRecipe>(){});
        BuiltInRegistries.RECIPE_TYPE.freeze();
        ((MappedRegistry<?>)BuiltInRegistries.ITEM).unfreeze();
        register("ae2:missing_content");
        register("ae2:processing_pattern");
        Map<TagKey<Item>,List<Holder<Item>>> tags=new HashMap<>();
        for(var d:defs) {
            register("iceandfire:"+d.bloodId());
            register("iceandfire:"+d.steelId());
            if(!DragonDefinition.BASES.contains(d.id())) continue;
            String tag="scales/dragon/"+d.id();
            var values=read("tags/item/"+tag).getAsJsonArray("values");
            var members=new ArrayList<Holder<Item>>();
            for(var value:values) members.add(register(value.getAsString()).builtInRegistryHolder());
            tags.put(TagKey.create(Registries.ITEM,ResourceLocation.parse("iceandfire:"+tag)),members);
        }
        BuiltInRegistries.ITEM.freeze();
        BuiltInRegistries.ITEM.bindTags(tags);
    }
    private static RegistryAccess lookup;
    private static RecipeHolder<DragonForgeRecipe> decode(String path,JsonObject json) {
        check(json.get("type").getAsString().equals("iceandfire:dragonforge"),path);
        var codec=new DragonForgeRecipe.Serializer().codec().codec();
        var r=codec.parse(lookup.createSerializationContext(JsonOps.INSTANCE),json).getOrThrow();
        return new RecipeHolder<>(ResourceLocation.parse(path),r);
    }
    private static GenericStack item(ItemStack stack) {return new GenericStack(AEItemKey.of(stack),stack.getCount());}
    private static GenericStack item(Item i) {return item(new ItemStack(i));}
    private static GenericStack gas(String id,long count) {return new GenericStack(BreathKey.of(id),count);}
    private static final class Sheet {
        final RecipeManager rm;
        final String species;
        final List<GenericStack> items,results;
        Sheet(RecipeManager rm,String species,List<GenericStack> items,List<GenericStack> results) {
            this.rm=rm;this.species=species;this.items=items;this.results=results;
        }
        AEProcessingPattern build() {
            // AE2's real encoder/decoder with a registered carrier in this isolated test JVM.
            var encoded=new ItemStack(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem());
            AEProcessingPattern.encode(encoded,items,results);
            return new AEProcessingPattern(AEItemKey.of(encoded));
        }
        ForgeRecipe submit(List<GenericStack> delivery) {
            var real=new KeyCounter();
            for(var stack:delivery)real.add(stack.what(),stack.amount());
            var before=new LinkedHashMap<AEKey,Long>();
            for(var entry:real)before.put(entry.getKey(),entry.getLongValue());
            var match=BatchMatch.find(NativeForge.all(rm),species,build(),new KeyCounter[]{real});
            var after=new LinkedHashMap<AEKey,Long>();
            for(var entry:real)after.put(entry.getKey(),entry.getLongValue());
            check(before.equals(after),"validation modified AE input counters");
            return match;
        }
        ForgeRecipe advertise() {
            return BatchMatch.find(NativeForge.all(rm),species,build(),null);
        }
        Sheet inputs(List<GenericStack> next){return new Sheet(rm,species,next,results);}
        Sheet outputs(List<GenericStack> next){return new Sheet(rm,species,items,next);}
        Sheet forge(String type){return new Sheet(rm,type,items,results);}
        void reject(String msg) {
            check(advertise()==null,msg+" advertised");
            check(submit(items)==null,msg+" dispatched");
        }
    }
    private static void timed(ForgeRecipe spec,int duration) {
        check(spec!=null && spec.ticks()==duration && spec.breath()==duration,"cookTime mapping "+duration);
        var jobs=new ForgeQueue<ForgeOrder>();
        check(jobs.offer(new ForgeOrder(spec),true),"accept batch");
        int[] returned={0};
        int halfway=duration/2;
        for(int i=0;i<duration;i++) {
            if(i==halfway) {
                var nbt=new CompoundTag();
                jobs.current().save(nbt,lookup);
                var restored=ForgeOrder.load(nbt,lookup);
                check(restored!=null && restored.remaining==duration-i && restored.recipe.breath()==duration
                        && restored.recipe.products().equals(spec.products()),"resume from NBT");
                jobs.restore(restored,null);
                check(!jobs.advance(false,j->j.pending) && jobs.current().remaining==duration-i,"paused");
            }
            check(returned[0]==0 && jobs.current()!=null && jobs.current().remaining==duration-i,"early return "+i);
            jobs.advance(true,j->{returned[0]+=j.pending;return j.pending;});
        }
        check(returned[0]==spec.result().getCount() && jobs.current()==null,"finish exactly on tick "+duration);
    }
    static void run(List<DragonDefinition> defs) throws Exception {
        registerFixtures(defs);
        NativeReturnsCheck.bootstrapKeys();
        lookup=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var rm=new RecipeManager(lookup);
        List<RecipeHolder<?>> pool=new ArrayList<>();
        for(var base:DragonDefinition.BASES) {
            for(var key:List.of("dragonsteel_"+base+"_ingot",base+"_dragon_blood")) {
                String path="dragonforge/"+key;
                pool.add(decode("iceandfire:"+path,read("recipe/"+path)));
            }
        }
        rm.replaceRecipes(pool);
        var effective=NativeForge.all(rm);
        check(effective.size()==6,"native count "+effective.size());
        int variants=0;
        for(var holder:effective) {
            var r=holder.value();
            var id=r.getDragonType();
            String other=id.equals("fire")?"ice":"fire";
            boolean blood=holder.id().getPath().endsWith("_dragon_blood");
            int cost=blood?750:1000;
            check(NativeForge.usable(r) && r.getCookTime()==cost,"native cost");
            var inputs=r.getInput().getItems();
            check(inputs.length==(blood?4:1),"missing tag members for "+id+" ("+inputs.length+")");
            var viaJei=ForgeJeiCheck.fromNative(r);
            check(viaJei!=null && viaJei.inputs().size()==3 && viaJei.inputs().getFirst().size()==inputs.length,"JEI alternatives");
            check(viaJei.inputs().get(2).equals(List.of(gas(id,cost))),"JEI breath");
            for(var stack:inputs) {
                var selected=item(stack);
                check(viaJei.inputs().getFirst().contains(selected),"missing variant");
                var transferred=List.of(selected,viaJei.inputs().get(1).getFirst(),viaJei.inputs().get(2).getFirst());
                var terminals=TerminalSelectionCheck.collect(viaJei,selected);
                check(terminals.size()==4,"terminal coverage");
                for(var entry:terminals.entrySet()) {
                    var actual=entry.getValue();
                    check(actual.size()==3 && actual.containsAll(transferred),entry.getKey()+" lost a JEI group: "+actual);
                    var fromPage=new Sheet(rm,id,actual,viaJei.outputs());
                    var verified=fromPage.submit(actual);
                    check(verified!=null && verified.breath()==cost && verified.ticks()==cost,"JEI -> "+entry.getKey()+" -> ME");
                }
                var main=item(stack);
                var aux=item(r.getBlood().getItems()[0]);
                var mist=gas(id,cost);
                var pattern=new Sheet(rm,id,List.of(aux,mist,main),List.of(item(r.getResultItem())));
                var job=pattern.advertise();
                check(job!=null && job.dragon().equals(id) && job.ticks()==cost && job.breath()==cost,"advertise "+holder.id());
                check(job.inputs().get(0).is(stack.getItem()),"ordered ingot/scale");
                var delivered=pattern.submit(List.of(main,aux,mist));
                check(delivered!=null && delivered.required().equals(job.required()),"dispatch "+holder.id());
                timed(delivered,cost);
                if(blood)variants++;
                pattern.forge(other).reject("wrong forge species");
                pattern.inputs(List.of(main,aux)).reject("no breath");
                pattern.inputs(List.of(main,aux,gas(other,cost))).reject("wrong breath key");
                pattern.inputs(List.of(main,aux,gas(id,cost-1))).reject("wrong pattern below");
                pattern.inputs(List.of(main,aux,gas(id,cost+1))).reject("wrong pattern above");
                pattern.inputs(List.of(main,mist)).reject("missing secondary");
                pattern.inputs(List.of(main,main,aux,mist)).reject("surplus item");
                pattern.inputs(List.of(main,aux,mist,gas(other,1))).reject("surplus breath");
                pattern.inputs(List.of(item(Items.COAL),aux,mist)).reject("wrong primary");
                pattern.inputs(List.of(main,item(Items.COAL),mist)).reject("wrong secondary");
                pattern.outputs(List.of(item(Items.DIAMOND))).reject("wrong product");
                pattern.outputs(List.of(item(r.getResultItem()),item(Items.DIAMOND))).reject("extra output");
                pattern.outputs(List.of(item(r.getResultItem().copyWithCount(2)))).reject("wrong result count");
                check(pattern.submit(List.of(main,aux,gas(id,cost-1)))==null,"short delivery");
                check(pattern.submit(List.of(main,aux,gas(id,cost+1)))==null,"excess delivery");
                check(pattern.submit(List.of(main,aux,gas(other,cost)))==null,"wrong delivered breath");
                check(pattern.submit(List.of(main,gas(id,1),aux,gas(id,cost-1)))!=null,"split counter");
            }
            System.out.println("Native recipe "+holder.id()+" -> "+cost+" mB / "+cost+" ticks, choices="+inputs.length);
        }
        check(variants==12,"scale count");
        var json=read("recipe/dragonforge/dragonsteel_fire_ingot");
        String key="iceandfire:dragonforge/dragonsteel_fire_ingot";
        var first=decode(key,json).value();
        var ingot=item(Items.IRON_INGOT);
        var blood=item(first.getBlood().getItems()[0]);
        var before=new Sheet(rm,"fire",List.of(ingot,blood,gas("fire",1000)),List.of(item(first.getResultItem())));
        var prepaid=before.submit(before.items);
        json.addProperty("cookTime",2000);
        rm.replaceRecipes(List.of(decode(key,json)));
        before.reject("outdated pattern");
        timed(prepaid,1000);
        var after=before.inputs(List.of(ingot,blood,gas("fire",2000)));
        timed(after.submit(after.items),2000);
        rm.replaceRecipes(List.of());
        after.reject("removed native recipe");
        check(NativeForge.all(rm).isEmpty(),"removed from current pool");
        json.addProperty("dragonType","tempest");
        json.addProperty("cookTime",1);
        json.getAsJsonObject("input").addProperty("item","minecraft:gold_ingot");
        json.getAsJsonObject("blood").addProperty("item","minecraft:gold_ingot");
        json.getAsJsonObject("result").addProperty("count",3);
        var custom=decode("kubejs:dragonforge/storm",json);
        rm.replaceRecipes(List.of(custom));
        var customPattern=new Sheet(rm,"tempest",List.of(gas("tempest",1),item(new ItemStack(Items.GOLD_INGOT,2))),
                List.of(item(custom.value().getResultItem())));
        var customJob=customPattern.submit(customPattern.items);
        check(customJob!=null && customJob.result().getCount()==3,"custom output stack");
        timed(customJob,1);
        customPattern.forge("lightning").reject("no inheritance from base skin");
        customPattern.inputs(List.of(gas("lightning",1),item(new ItemStack(Items.GOLD_INGOT,2)))).reject("no parent key substitution");
        for(int i:new int[]{0,-1}) {
            json.addProperty("cookTime",i);
            var bad=decode("kubejs:dragonforge/bad",json);
            check(!NativeForge.usable(bad.value()),"nonpositive time");
            rm.replaceRecipes(List.of(bad));
            customPattern.reject("bad cookTime");
        }
        System.out.println("SharedForgeCheck: "+tests+" checks passed, native recipes=6, scale variants="+variants+
                ", custom species, exact outputs, reload/edit/remove, AE2 + 3 Crystal Science selection modes, AEProcessingPattern encode/decode, counters, persisted progress, pause OK");
    }
}
