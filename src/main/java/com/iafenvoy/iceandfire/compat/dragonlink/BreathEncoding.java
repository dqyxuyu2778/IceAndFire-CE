package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.stacks.GenericStack;
import mezz.jei.api.ingredients.IIngredientType;
import tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverter;
import tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters;

/** Native AE2 JEI Integration will populate the encoder ghost slots only.
 * Players still have to encode and insert their own pattern. */
final class BreathEncoding implements IngredientConverter<ForgeJei.Mist> {
    static void register() {
        if (IngredientConverters.getConverter(ForgeJei.BREATH)==null)
            IngredientConverters.register(new BreathEncoding());
    }
    @Override public IIngredientType<ForgeJei.Mist> getIngredientType() {return ForgeJei.BREATH;}
    @Override public ForgeJei.Mist getIngredientFromStack(GenericStack stack) {
        return stack!=null && stack.what() instanceof BreathKey key && stack.amount()>0
                ? new ForgeJei.Mist(key,stack.amount()) : null;
    }
    @Override public GenericStack getStackFromIngredient(ForgeJei.Mist m) {
        return new GenericStack(m.key(),m.amount());
    }
}
