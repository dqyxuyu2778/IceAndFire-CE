package com.iafenvoy.iceandfire.compat.dragonlink;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;

/** Already paid. Keep an immutable snapshot of the accepted recipe across reloads, with only
 * the unreturned output count and remaining time mutable. Never publish the snapshot as a recipe. */
final class ForgeOrder extends ForgeQueue.Batch {
    final ForgeRecipe recipe;

    ForgeOrder(ForgeRecipe recipe) { this(recipe,recipe.ticks(),recipe.result().getCount()); }
    private ForgeOrder(ForgeRecipe recipe, int remaining, int pending) {
        super(remaining,pending);
        this.recipe=recipe;
    }
    private static final Codec<ForgeOrder> CODEC=RecordCodecBuilder.<ForgeOrder>create(b -> b.group(
            ForgeRecipe.CODEC.fieldOf("spec").forGetter(j -> j.recipe),
            Codec.intRange(0,Integer.MAX_VALUE).fieldOf("remaining").forGetter(j -> j.remaining),
            Codec.intRange(1,99).fieldOf("pending").forGetter(j -> j.pending)
    ).apply(b,ForgeOrder::new)).validate(j -> j.remaining<=j.recipe.ticks() && j.pending<=j.recipe.result().getCount()
                    ? DataResult.success(j) : DataResult.error(() -> "Invalid pending forge batch"));
    void save(CompoundTag root,HolderLookup.Provider registries) {
        root.put("DragonOrder",CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE),this).getOrThrow());
    }
    static ForgeOrder load(CompoundTag root,HolderLookup.Provider registries) {
        if (!root.contains("DragonOrder",Tag.TAG_COMPOUND)) return null;
        return CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE),root.get("DragonOrder")).result().orElse(null);
    }
}
