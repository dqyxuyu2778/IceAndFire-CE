package com.iafenvoy.iceandfire.regression;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.api.DragonDefinition;
import com.iafenvoy.iceandfire.item.block.DragonForgeCoreBlock;
import com.iafenvoy.iceandfire.item.block.entity.DragonForgeBlockEntity;
import com.iafenvoy.iceandfire.item.block.entity.DragonForgeInputBlockEntity;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.registry.IafRecipes;
import com.iafenvoy.iceandfire.registry.IafDragonTypes;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("iceandfire")
@PrefixGameTestTemplate(false)
public final class DragonForgeRegressionTests {
    private static final BlockPos CENTER = new BlockPos(3, 2, 3);

    private static Block part(DragonDefinition def, String name) {
        return BuiltInRegistries.BLOCK.getOptional(IceAndFire.id("dragonforge_" + def.id() + "_" + name)).orElseThrow();
    }

    private static DragonForgeBlockEntity build(GameTestHelper helper, DragonDefinition def) {
        Block brick = part(def, "brick");
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && y == 0 && z == 0) continue;
            helper.setBlock(CENTER.offset(x, y, z), x * y * z != 0 ? IafBlocks.DRAGON_BONE_BLOCK.get() : brick);
        }
        helper.setBlock(CENTER, part(def, "core_disabled"));
        helper.setBlock(CENTER.north(), part(def, "input"));
        return helper.getBlockEntity(CENTER);
    }

    @GameTest(template = "regression_empty")
    public static void forgeRequiresExactlyOneMatchingInput(GameTestHelper helper) {
        for (var def : DragonCatalog.all()) {
            var core = build(helper, def);
            Block brick = part(def, "brick");
            Block input = part(def, "input");
            // A custom species must reject its own base species as well.
            var other = DragonCatalog.get(def.builtIn() ? (def.id().equals("fire") ? "ice" : "fire") : def.base());
            helper.setBlock(CENTER.north(), brick);
            helper.assertTrue(!core.assembled(), def.id() + " accepted four bricks and no input");
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos port = CENTER.relative(direction);
                helper.setBlock(port, Blocks.AIR);
                helper.assertTrue(!core.assembled(), def.id() + " accepted a missing face");
                helper.setBlock(port, part(other, "input"));
                helper.assertTrue(!core.assembled(), def.id() + " accepted " + other.id() + " input");
                helper.setBlock(port, input);
                helper.assertTrue(core.assembled(), def.id() + " rejected its input on " + direction);
                BlockPos opposite = CENTER.relative(direction.getOpposite());
                helper.setBlock(opposite, input);
                helper.assertTrue(!core.assembled(), def.id() + " accepted two inputs");
                helper.setBlock(opposite, part(other, "brick"));
                helper.assertTrue(!core.assembled(), def.id() + " accepted a foreign brick");
                helper.setBlock(opposite, brick);
                helper.setBlock(port, brick);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "regression_empty")
    public static void forgeMatchesTheDragonAndProducesItsSteel(GameTestHelper helper) {
        for (var def : DragonCatalog.all()) {
            var level = helper.getLevel();
            var core = build(helper, def);
            DragonForgeInputBlockEntity input = helper.getBlockEntity(CENTER.north());
            var type = IafRegistries.DRAGON_TYPE.getOptional(IceAndFire.id(def.id())).orElseThrow();
            var dragon = type.createEntity(level);
            var wrongType = def.builtIn() ? (type == IafDragonTypes.FIRE ? IafDragonTypes.ICE : IafDragonTypes.FIRE) : type.archetype();
            var wrong = wrongType.createEntity(level);
            try {
                core.setItem(0, new ItemStack(Items.IRON_INGOT));
                core.setItem(1, new ItemStack(dragon.getBloodItem()));
                var recipe = core.getCurrentRecipe().orElseThrow();
                var pool = level.getRecipeManager().getAllRecipesFor(IafRecipes.DRAGON_FORGE_TYPE.get());
                var wrongBlood = new ItemStack(wrong.getBloodItem());
                helper.assertTrue(core.canPlaceItem(1, core.getItem(1)) && !core.canPlaceItem(1, wrongBlood),
                        def.id() + " accepted foreign blood through the side");
                helper.assertTrue(DragonForgeRecipe.quickMoveSlot(pool, def.id(), core.getItem(1), core.getItem(0), ItemStack.EMPTY) == 1,
                        def.id() + " blood was not routed to the blood slot");
                helper.assertTrue(DragonForgeRecipe.quickMoveSlot(pool, def.id(), wrongBlood, core.getItem(0), ItemStack.EMPTY) == -1,
                        def.id() + " quick move accepted wrong blood");
                helper.assertTrue(DragonForgeCoreBlock.findCore(def.id(), false).orElseThrow() == part(def, "core_disabled")
                        && DragonForgeCoreBlock.findCore(def.id(), true).orElseThrow() == part(def, "core"),
                        def.id() + " lost one of its two core states");
                helper.assertTrue(recipe.getToastSymbol().is(part(def, "core").asItem()), def.id() + " has wrong recipe icon");
                input.onHitWithFlame(wrong);
                helper.assertTrue(core.lastDragonFlameTimer == 0, def.id() + " accepted another species' breath");
                helper.setBlock(CENTER.above(), Blocks.AIR);
                input.onHitWithFlame(dragon);
                helper.assertTrue(core.lastDragonFlameTimer == 0, def.id() + " charged while incomplete");
                helper.setBlock(CENTER.above(), part(def, "brick"));
                for (int i = 0; i < recipe.getCookTime() && core.getItem(2).isEmpty(); i++) {
                    input.onHitWithFlame(dragon);
                    DragonForgeBlockEntity.tick(level, core.getBlockPos(), core.getBlockState(), core);
                }
                var steel = BuiltInRegistries.ITEM.getOptional(IceAndFire.id(def.steelId())).orElseThrow();
                helper.assertTrue(core.getItem(2).is(steel) && core.getItem(2).getCount() == 1
                        && core.getItem(0).isEmpty() && core.getItem(1).isEmpty(), def.id() + " did not produce exactly one ingot");
            } finally {
                core.clearContent();
                dragon.discard();
                wrong.discard();
            }
        }
        helper.succeed();
    }
}
