package com.iafenvoy.iceandfire.compat.jei;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.item.block.DragonForgeCoreBlock;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.registry.IafRecipes;
import com.iafenvoy.iceandfire.screen.gui.bestiary.BestiaryScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

//By jdkdigital
@JeiPlugin
public class IceAndFireJeiPlugin implements IModPlugin {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, IceAndFire.MOD_ID);

    public static final RecipeType<DragonForgeRecipe> FIRE = RecipeType.create(IceAndFire.MOD_ID, "dragonforge_fire", DragonForgeRecipe.class);
    public static final RecipeType<DragonForgeRecipe> ICE = RecipeType.create(IceAndFire.MOD_ID, "dragonforge_ice", DragonForgeRecipe.class);
    public static final RecipeType<DragonForgeRecipe> LIGHTNING = RecipeType.create(IceAndFire.MOD_ID, "dragonforge_lightning", DragonForgeRecipe.class);

    private static final java.util.Map<String,RecipeType<DragonForgeRecipe>> CUSTOM = new java.util.LinkedHashMap<>();


    // One JEI plugin and one page per species. Avoid loading AE classes on a JEI-only install.
    private final IModPlugin ae = net.neoforged.fml.ModList.get().isLoaded("ae2")
            ? new com.iafenvoy.iceandfire.compat.dragonlink.ForgeJei() : null;

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        if (ae != null) ae.registerItemSubtypes(registration);
    }

    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        if (ae != null) ae.registerExtraIngredients(registration);
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
        if (ae != null) ae.registerIngredients(registration);
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        if (ae != null) ae.registerAdvanced(registration);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        if (ae != null) ae.registerRecipeTransferHandlers(registration);
    }

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IJeiHelpers jeiHelpers = registration.getJeiHelpers();
        IGuiHelper guiHelper = jeiHelpers.getGuiHelper();

        registration.addRecipeCategories(new HatchRecipes(guiHelper));
        registration.addRecipeCategories(new FireDragonForgeRecipeCategory(guiHelper));
        registration.addRecipeCategories(new IceDragonForgeRecipeCategory(guiHelper));
        registration.addRecipeCategories(new LightningDragonForgeRecipeCategory(guiHelper));
        CUSTOM.clear();
        for (var def : com.iafenvoy.iceandfire.api.DragonCatalog.all()) if (!def.builtIn()) {
            var core = DragonForgeCoreBlock.findCore(def.id(), false).orElseThrow();
            var type = RecipeType.create(IceAndFire.MOD_ID,"dragonforge_"+def.id(), DragonForgeRecipe.class);
            CUSTOM.put(def.id(),type);
            registration.addRecipeCategories(new DragonForgeRecipeCategory(guiHelper, type, def.id(),
                    guiHelper.createDrawableItemLike(core), core.getName()) {});
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        CUSTOM.forEach((id, type) -> {
            DragonForgeCoreBlock.findCore(id, false).ifPresent(core -> registration.addRecipeCatalyst(core, type));
            DragonForgeCoreBlock.findCore(id, true).ifPresent(core -> registration.addRecipeCatalyst(core, type));
        });
        registration.addRecipeCatalyst(IafBlocks.DRAGONFORGE_FIRE_CORE_DISABLED.get(), FIRE);
        registration.addRecipeCatalyst(IafBlocks.DRAGONFORGE_ICE_CORE_DISABLED.get(), ICE);
        registration.addRecipeCatalyst(IafBlocks.DRAGONFORGE_LIGHTNING_CORE_DISABLED.get(), LIGHTNING);
        registration.addRecipeCatalyst(IafBlocks.DRAGONFORGE_FIRE_CORE.get(), FIRE);
        registration.addRecipeCatalyst(IafBlocks.DRAGONFORGE_ICE_CORE.get(), ICE);
        registration.addRecipeCatalyst(IafBlocks.DRAGONFORGE_LIGHTNING_CORE.get(), LIGHTNING);
        if (ae != null) ae.registerRecipeCatalysts(registration);
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        registration.addRecipes(HatchRecipes.TYPE,HatchRecipes.rows());
        RecipeManager recipeManager = Minecraft.getInstance().level.getRecipeManager();

        List<RecipeHolder<DragonForgeRecipe>> recipeList = recipeManager.getAllRecipesFor(IafRecipes.DRAGON_FORGE_TYPE.get());

        List<DragonForgeRecipe> FIRE_RECIPES = new ArrayList<>();
        List<DragonForgeRecipe> ICE_RECIPES = new ArrayList<>();
        List<DragonForgeRecipe> LIGHTNING_RECIPES = new ArrayList<>();

        for (RecipeHolder<DragonForgeRecipe> recipe : recipeList) {
            switch (recipe.value().getDragonType()) {
                case "fire":
                    FIRE_RECIPES.add(recipe.value());
                    break;
                case "ice":
                    ICE_RECIPES.add(recipe.value());
                    break;
                case "lightning":
                    LIGHTNING_RECIPES.add(recipe.value());
                    break;
            }
        }

        CUSTOM.forEach((id, type) -> registration.addRecipes(type,recipeList.stream()
                .map(RecipeHolder::value).filter(r -> id.equals(r.getDragonType())).toList()));
        registration.addRecipes(FIRE, FIRE_RECIPES);
        registration.addRecipes(ICE, ICE_RECIPES);
        registration.addRecipes(LIGHTNING, LIGHTNING_RECIPES);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiScreenHandler(BestiaryScreen.class, screen -> new IGuiProperties() {
            @Override
            public @NotNull Class<? extends Screen> screenClass() {
                return BestiaryScreen.class;
            }

            @Override
            public int guiLeft() {
                return 0;
            }

            @Override
            public int guiTop() {
                return 0;
            }

            @Override
            public int guiXSize() {
                return screen.width;
            }

            @Override
            public int guiYSize() {
                return screen.height;
            }

            @Override
            public int screenWidth() {
                return screen.width;
            }

            @Override
            public int screenHeight() {
                return screen.height;
            }
        });
    }
}
