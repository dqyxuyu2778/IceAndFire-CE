package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.stacks.*;
import appeng.integration.modules.itemlists.EncodingHelper;
import appeng.menu.me.items.PatternEncodingTermMenu;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import java.util.*;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.*;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import tamaized.ae2jeiintegration.integration.modules.jei.GenericEntryStackHelper;
import tamaized.ae2jeiintegration.integration.modules.jei.transfer.EncodePatternTransferHandler;

/** A typed JEI transfer takes priority over AE's universal transfer for this page and menu only.
 * The native page itself remains two ingredients and one result, even for ingredient lookups.
 */
final class ForgePatternTransfer<M extends PatternEncodingTermMenu>
        implements IRecipeTransferHandler<M,DragonForgeRecipe> {
    @FunctionalInterface
    interface Writer<T> {
        void encode(T menu, List<List<GenericStack>> inputs, List<GenericStack> outputs);
    }

    private final RecipeType<DragonForgeRecipe> page;
    private final IUniversalRecipeTransferHandler<M> normal;
    private final IRecipeTransferHandlerHelper helper;
    private final Writer<M> writer;

    private ForgePatternTransfer(RecipeType<DragonForgeRecipe> page, IUniversalRecipeTransferHandler<M> normal,
                                 IRecipeTransferHandlerHelper helper, Writer<M> writer) {
        this.page=page;
        this.normal=normal;
        this.helper=helper;
        this.writer=writer;
    }

    static void register(IRecipeTransferRegistration registration) {
        var standard=new EncodePatternTransferHandler<>(PatternEncodingTermMenu.TYPE,PatternEncodingTermMenu.class,
                registration.getTransferHelper(),registration.getJeiHelpers().getIngredientVisibility());
        registerFor(registration,standard,EncodingHelper::encodeProcessingRecipe);
        if (ModList.get().isLoaded("ae2cs")) ResonantForgeTransfer.register(registration);
    }

    static <T extends PatternEncodingTermMenu> void registerFor(IRecipeTransferRegistration registration,
            IUniversalRecipeTransferHandler<T> normal,Writer<T> writer) {
        for (String species : DragonAe.CORES.keySet()) {
            ForgeJei.category(registration.getJeiHelpers(),species).ifPresent(type ->
                    registration.addRecipeTransferHandler(new ForgePatternTransfer<>(
                            type,normal,registration.getTransferHelper(),writer),type));
        }
    }

    @Override public Class<? extends M> getContainerClass() { return normal.getContainerClass(); }
    @Override public Optional<MenuType<M>> getMenuType() { return normal.getMenuType(); }
    @Override public RecipeType<DragonForgeRecipe> getRecipeType() { return page; }

    @Override public IRecipeTransferError transferRecipe(M menu, DragonForgeRecipe recipe, IRecipeSlotsView slots,
                                                         Player player, boolean maxTransfer, boolean doTransfer) {
        if (!NativeForge.usable(recipe) || !page.getUid().equals(ForgeJei.categoryId(recipe.getDragonType())))
            return helper.createInternalError();
        // JEI calls this repeatedly to draw the plus button. Never write on a preview call.
        if (!doTransfer) return normal.transferRecipe(menu,recipe,slots,player,maxTransfer,false);
        if (menu.getClientRepo()==null) return helper.createInternalError();
        var plan=plan(recipe,slots);
        if (plan==null) return helper.createInternalError();
        writer.encode(menu,plan.inputs,plan.outputs);
        return null;
    }

    record Plan(List<List<GenericStack>> inputs,List<GenericStack> outputs) {}

    static Plan plan(DragonForgeRecipe recipe,IRecipeSlotsView slots) {
        if (!NativeForge.usable(recipe)) return null;
        // Retain all JEI alternatives per slot. Let the terminal prefer craftable/in-stock variants.
        var inputs=new ArrayList<>(GenericEntryStackHelper.ofInputs(slots));
        var outputs=GenericEntryStackHelper.ofOutputs(slots);
        if (inputs.size()!=2 || outputs.size()!=1) return null;
        for (int slot=0;slot<2;slot++) {
            var choices=inputs.get(slot);
            if (choices.isEmpty()) return null;
            for (var choice:choices) {
                if (choice.amount()!=1 || !(choice.what() instanceof AEItemKey item)) return null;
                ItemStack stack=item.toStack(1);
                if (!(slot==0 ? recipe.isValidInput(stack) : recipe.isValidBlood(stack))) return null;
            }
        }
        var result=recipe.getResultItem();
        if (!outputs.getFirst().equals(new GenericStack(AEItemKey.of(result),result.getCount()))) return null;
        var breath=BreathKey.of(recipe.getDragonType());
        inputs.add(List.of(new GenericStack(breath,recipe.getCookTime())));
        return new Plan(inputs,outputs);
    }
}
