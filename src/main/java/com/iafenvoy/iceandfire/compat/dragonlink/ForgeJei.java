package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.client.AEKeyRendering;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.*;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import mezz.jei.api.helpers.IJeiHelpers;
import com.iafenvoy.iceandfire.compat.jei.IceAndFireJeiPlugin;
import net.minecraft.world.level.ItemLike;
import mezz.jei.api.registration.*;
import appeng.api.stacks.GenericStack;
import appeng.core.definitions.AEItems;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.ModList;

/** JEI uses the actual AE2 display stack. The forge still owns the millibucket cost. */
public final class ForgeJei implements IModPlugin {
    // Old world bookmarks contain this codec id. Do not add these objects to the ingredient list.
    static final IIngredientType<Mist> BREATH = new IIngredientType<>() {
        @Override public Class<? extends Mist> getIngredientClass() { return Mist.class; }
        @Override public String getUid() { return DragonLink.id("dragon_breath").toString(); }
    };
    @Override public ResourceLocation getPluginUid() {return DragonLink.id("jei");}

    public record Mist(BreathKey key,long amount) {
        static final Codec<Mist> CODEC=RecordCodecBuilder.create(b -> b.group(
                Codec.STRING.comapFlatMap((String id) -> {
                    var key=BreathKey.of(id);
                    return key==null?DataResult.<BreathKey>error(() -> "Unknown breath "+id):DataResult.success(key);
                },BreathKey::species).fieldOf("dragon").forGetter(Mist::key),
                Codec.LONG.validate(n -> n>0?DataResult.success(n):DataResult.error(() -> "Nonpositive breath amount")).fieldOf("amount").forGetter(Mist::amount)
        ).apply(b,Mist::new));
    }
    static final class Info implements IIngredientHelper<Mist>, IIngredientRenderer<Mist> {
        @Override public IIngredientType<Mist> getIngredientType() {return BREATH;}
        @Override public String getDisplayName(Mist s) {return s.key.getDisplayName().getString();}
        @Override public ResourceLocation getResourceLocation(Mist s) {return s.key.getId();}
        @Override public Object getUid(Mist s,UidContext ctx) {return s.key.getId();}
        @Override public String getUniqueId(Mist s,UidContext ctx) {return s.key.getId().toString();}
        @Override public Mist copyIngredient(Mist s) {return s;}
        @Override public String getErrorInfo(Mist s) {return s==null?"null breath":s.key.getId()+" x "+s.amount;}
        @Override public void render(GuiGraphics g,Mist s) {
            AEKeyRendering.drawInGui(Minecraft.getInstance(),g,0,0,s.key);
        }
        @Override public List<Component> getTooltip(Mist s,TooltipFlag flag) {
            return List.of(s.key.getDisplayName());
        }
    }
    @Override public void registerIngredients(IModIngredientRegistration r) {
        var info=new Info();
        r.register(BREATH,List.of(),info,info,Mist.CODEC);
        if (ModList.get().isLoaded("ae2jeiintegration")) BreathEncoding.register();
    }
    @Override public void registerItemSubtypes(ISubtypeRegistration r) {
        // Only classify our keys. Do not make other AE resources or their amounts new subtypes.
        r.registerSubtypeInterpreter(AEItems.WRAPPED_GENERIC_STACK.asItem(), new ISubtypeInterpreter<ItemStack>() {
            @Override public Object getSubtypeData(ItemStack stack, UidContext ctx) {
                var data = GenericStack.unwrapItemStack(stack);
                return data != null && data.what() instanceof BreathKey k ? k.getId() : null;
            }
            @Override public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext ctx) {
                var id = getSubtypeData(stack, ctx);
                return id == null ? "" : id.toString();
            }
        });
    }

    @Override public void registerExtraIngredients(IExtraIngredientRegistration r) {
        com.iafenvoy.iceandfire.compat.jei.DragonForgeRecipeCategory.setBreathIndex(ForgeJei::indexBreath);
        r.addExtraIngredients(VanillaTypes.ITEM_STACK,
                BreathKey.all().stream().map(BreathKey::wrapForDisplayOrFilter).toList());
    }

    public static void indexBreath(IRecipeLayoutBuilder builder, DragonForgeRecipe recipe) {
        if (!NativeForge.usable(recipe)) return;
        var key = BreathKey.of(recipe.getDragonType());
        if (key == null) return;
        // A JEI lookup only. No visible third slot: ForgePatternTransfer supplies cookTime exactly once.
        var lookup = builder.addInvisibleIngredients(RecipeIngredientRole.INPUT);
        lookup.addItemStack(key.wrapForDisplayOrFilter());
        lookup.addIngredient(BREATH, new Mist(key, recipe.getCookTime()));
    }

    /** Native JEI owns the page, art, recipe registration, two inputs and output. */
    static ResourceLocation categoryId(String species) {
        return switch (species) {
            case "fire" -> IceAndFireJeiPlugin.FIRE.getUid();
            case "ice" -> IceAndFireJeiPlugin.ICE.getUid();
            case "lightning" -> IceAndFireJeiPlugin.LIGHTNING.getUid();
            default -> ResourceLocation.fromNamespaceAndPath("iceandfire","dragonforge_"+species);
        };
    }

    static Optional<RecipeType<DragonForgeRecipe>> category(IJeiHelpers helpers, String species) {
        return helpers.getRecipeType(categoryId(species),DragonForgeRecipe.class);
    }

    static void addCore(IRecipeCatalystRegistration registration,String species,ItemLike core) {
        category(registration.getJeiHelpers(),species)
                .ifPresent(type -> registration.addRecipeCatalysts(type,core));
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        DragonAe.CORES.forEach((species,core) -> addCore(registration,species,core.get()));
    }

    @Override public void registerAdvanced(IAdvancedRegistration registration) {
        for (String species:DragonAe.CORES.keySet()) {
            category(registration.getJeiHelpers(),species)
                    .ifPresent(type -> registration.addRecipeCategoryDecorator(type,TIPS));
        }
    }

    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        if (ModList.get().isLoaded("ae2jeiintegration"))
            ForgePatternTransfer.register(registration);
    }

    // Decorate empty pixels on the existing native image, never add an ingredient or a widget.
    static final IRecipeCategoryDecorator<DragonForgeRecipe> TIPS = new IRecipeCategoryDecorator<>() {
        @Override public void decorateTooltips(ITooltipBuilder tooltip, DragonForgeRecipe recipe,
                                              IRecipeCategory<DragonForgeRecipe> category,
                                              IRecipeSlotsView slots, double x, double y) {
            if (!NativeForge.usable(recipe)) return;
            switch (ForgeDiagram.hit(x,y)) {
                case HEAD -> tooltip.add(Component.translatable("jei.iceandfire.species."+recipe.getDragonType()));
                case BREATH -> tooltip.add(Component.literal(recipe.getCookTime()+" mB"));
                case ARROW -> tooltip.add(Component.literal(java.math.BigDecimal.valueOf(recipe.getCookTime())
                        .divide(java.math.BigDecimal.valueOf(20)).stripTrailingZeros().toPlainString()+" s"));
                case NONE -> { }
            }
        }
    };
}
