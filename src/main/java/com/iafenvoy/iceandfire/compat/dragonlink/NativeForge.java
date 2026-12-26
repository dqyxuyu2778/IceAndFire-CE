package com.iafenvoy.iceandfire.compat.dragonlink;

import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import com.iafenvoy.iceandfire.registry.IafRecipes;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

/** Read the effective native recipe pool after datapack and KubeJS changes. No shadow registry. */
final class NativeForge {
    private NativeForge() {}

    static List<RecipeHolder<DragonForgeRecipe>> all(RecipeManager manager) {
        return manager.getAllRecipesFor(IafRecipes.DRAGON_FORGE_TYPE.get());
    }

    static boolean usable(DragonForgeRecipe r) {
        return r.getCookTime() > 0 && BreathKey.of(r.getDragonType()) != null
                && !r.getInput().isEmpty() && !r.getBlood().isEmpty()
                && !r.getResultItem().isEmpty() && r.getResultItem().getCount() <= r.getResultItem().getMaxStackSize();
    }
}
