package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.stacks.*;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.world.item.ItemStack;

/** Private snapshot for an AE order. Not a recipe type. Never keep a live recipe across reloads. */
record ForgeRecipe(String dragon,int ticks,List<ItemStack> inputs,ItemStack result) {
    ForgeRecipe {
        inputs = inputs.stream().map(ItemStack::copy).toList();
        result = result.copy();
    }

    static ForgeRecipe snapshot(DragonForgeRecipe recipe, ItemStack main, ItemStack blood) {
        return new ForgeRecipe(recipe.getDragonType(), recipe.getCookTime(), List.of(main, blood), recipe.getResultItem());
    }

    // One source of truth: one native progress point = one mB of the right species = one active tick.
    int breath() { return ticks; }

    Map<AEKey,Long> required() {
        var amounts=new LinkedHashMap<AEKey,Long>();
        for (ItemStack in:inputs) ExactBatch.add(amounts,AEItemKey.of(in),in.getCount());
        ExactBatch.add(amounts,BreathKey.of(dragon),breath());
        return amounts;
    }
    Map<AEKey,Long> products() { return Map.of(AEItemKey.of(result),(long)result.getCount()); }

    // Read paid orders from earlier builds as well. Old "breath" is already paid, never debited on load.
    static final Codec<ForgeRecipe> CODEC=RecordCodecBuilder.<ForgeRecipe>create(b -> b.group(
            Codec.STRING.fieldOf("dragon").forGetter(ForgeRecipe::dragon),
            Codec.intRange(1,Integer.MAX_VALUE).optionalFieldOf("ticks",1000).forGetter(ForgeRecipe::ticks),
            ItemStack.STRICT_CODEC.listOf(1,8).fieldOf("inputs").forGetter(ForgeRecipe::inputs),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(ForgeRecipe::result)
    ).apply(b,ForgeRecipe::new)).validate(r -> BreathKey.of(r.dragon)==null
            ? DataResult.error(() -> "Unknown ME dragonforge type: "+r.dragon) : DataResult.success(r));
}
