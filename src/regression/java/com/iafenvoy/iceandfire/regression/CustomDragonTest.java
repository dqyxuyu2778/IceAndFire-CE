package com.iafenvoy.iceandfire.regression;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.api.DragonInHorn;
import com.iafenvoy.iceandfire.registry.*;
import com.iafenvoy.iceandfire.item.block.entity.DragonForgeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("iceandfire")
@PrefixGameTestTemplate(false)
public final class CustomDragonTest {
    @GameTest(template = "regression_empty")
    public static void breedingStews(GameTestHelper helper) {
        for (var def : DragonCatalog.all()) {
            var type = IafRegistries.DRAGON_TYPE.getOptional(IceAndFire.id(def.id())).orElseThrow();
            var dragon = type.createEntity(helper.getLevel());
            var parentStew = switch (def.base()) {
                case "ice" -> IafItems.FROST_STEW.get();
                case "lightning" -> IafItems.LIGHTNING_STEW.get();
                default -> IafItems.FIRE_STEW.get();
            };
            helper.assertTrue(dragon.isFood(new ItemStack(parentStew)) == !def.breedingLily(), "Base food " + def.id());
            for (var candidate : DragonCatalog.all()) if (candidate.breedingLily()) {
                var stew = new ItemStack(BuiltInRegistries.ITEM.get(IceAndFire.id(candidate.stewId())));
                helper.assertTrue(!stew.isEmpty() && dragon.isFood(stew) == candidate.id().equals(def.id()), "Dedicated food " + def.id());
            }
            if (!def.breedingLily()) continue;
            var partner = type.createEntity(helper.getLevel());
            dragon.setGender(true);
            partner.setGender(false);
            dragon.setAgeInDays(100);
            partner.setAgeInDays(100);
            helper.assertTrue(dragon.isMature() && dragon.canMate(partner), "Compatible pair " + def.id());
            var baseType = IafRegistries.DRAGON_TYPE.getOptional(IceAndFire.id(def.base())).orElseThrow();
            var other = baseType.createEntity(helper.getLevel());
            other.setGender(false);
            helper.assertTrue(!dragon.canMate(other), "No cross-species mating " + def.id());
            helper.assertTrue(dragon.createEgg().getEggType().getType() == type, "Egg species " + def.id());
        }
        helper.succeed();
    }

    @GameTest(template = "regression_empty")
    public static void speciesAndForge(GameTestHelper helper) {
        var pos = new BlockPos(2,2,2);
        var level = helper.getLevel();
        for (var def : DragonCatalog.all()) {
            var type = IafRegistries.DRAGON_TYPE.getOptional(IceAndFire.id(def.id())).orElseThrow();
            var dragon = type.createEntity(level);
            helper.assertTrue(dragon != null && dragon.dragonType == type, "Wrong dragon " + def.id());
            helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.getKey(dragon.getType()).equals(IceAndFire.id(def.dragonId())), "Distinct entity IDs");
            helper.assertTrue(dragon.getBloodItem() == BuiltInRegistries.ITEM.get(IceAndFire.id(def.bloodId())), "Species-specific blood");
            for (int i=1;i<=5;i++) {
                dragon.setAgeInDays((i-1)*25);
                CompoundTag tag = new CompoundTag();
                dragon.save(tag);
                var horn = new ItemStack(IafItems.DRAGON_HORN.get());
                horn.set(IafDataComponents.DRAGON_HORN.get(), new com.iafenvoy.iceandfire.item.component.DragonHornComponent(IceAndFire.id(def.dragonId()), dragon.getUUID(), tag));
                var snapshot = DragonInHorn.inspect(horn).orElseThrow();
                helper.assertTrue(snapshot.species()==def && snapshot.stage()==i, "Wrong type/stage in horn");
            }
            var egg = dragon.createEgg();
            helper.assertTrue(egg.getEggType().getType()==type, "Wrong offspring of " + def.id());
            helper.assertTrue(!dragon.canMate(type.archetype().createEntity(level)) || def.builtIn(), "Cross-species mating");
            var brick = BuiltInRegistries.BLOCK.get(IceAndFire.id("dragonforge_"+def.id()+"_brick"));
            for (int x=-1;x<=1;x++) for (int y=-1;y<=1;y++) for (int z=-1;z<=1;z++)
                helper.setBlock(pos.offset(x,y,z), x*y*z != 0 ? IafBlocks.DRAGON_BONE_BLOCK.get() : brick);
            helper.setBlock(pos,BuiltInRegistries.BLOCK.get(IceAndFire.id("dragonforge_"+def.id()+"_core_disabled")));
            helper.setBlock(pos.north(),BuiltInRegistries.BLOCK.get(IceAndFire.id("dragonforge_"+def.id()+"_input")));
            DragonForgeBlockEntity forge = helper.getBlockEntity(pos);
            helper.assertTrue(forge.assembled() && forge.getDragonType()==type, "Forge not formed " + def.id());
            forge.setItem(0,new ItemStack(Items.IRON_INGOT));
            forge.setItem(1,new ItemStack(dragon.getBloodItem()));
            var input = new DragonForgeBlockEntity.DragonForgeRecipeInput(forge);
            var recipe = level.getRecipeManager().getRecipeFor(IafRecipes.DRAGON_FORGE_TYPE.get(),input,level).orElseThrow().value();
            helper.assertTrue(recipe.getResultItem(level.registryAccess()).is(BuiltInRegistries.ITEM.get(IceAndFire.id(def.steelId()))), "Wrong steel");
            forge.setItem(1,new ItemStack(def.id().equals("fire") ? IafItems.ICE_DRAGON_BLOOD.get() : IafItems.FIRE_DRAGON_BLOOD.get()));
            helper.assertTrue(!recipe.matches(input,level), "Cross-species blood");
            forge.clearContent();
            dragon.discard();
            egg.discard();
        }
        helper.succeed();
    }
}
