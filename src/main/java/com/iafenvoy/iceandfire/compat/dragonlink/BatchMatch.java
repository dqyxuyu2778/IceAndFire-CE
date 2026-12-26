package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.crafting.pattern.AEProcessingPattern;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import java.util.*;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class BatchMatch {
    private BatchMatch() {}
    static AEProcessingPattern decode(ItemStack slot,Level level) {
        if (slot.isEmpty() || level==null) return null;
        try {
            return PatternDetailsHelper.decodePattern(slot,level) instanceof AEProcessingPattern p ? p : null;
        } catch (RuntimeException corruptPattern) {
            return null;
        }
    }

    private static Map<AEKey,Long> stacks(List<GenericStack> amounts) {
        Map<AEKey,Long> out=new HashMap<>();
        for (var stack:amounts) if (stack!=null) ExactBatch.add(out,stack.what(),stack.amount());
        return out;
    }
    private static Map<AEKey,Long> delivery(KeyCounter[] offered) {
        var out=new HashMap<AEKey,Long>();
        for (var counter:offered) {
            if (counter==null) throw new IllegalArgumentException("Missing ingredient counter");
            for (var entry:counter) ExactBatch.add(out,entry.getKey(),entry.getLongValue());
        }
        return out;
    }

    /** A null delivery is used for advertising only. pushPattern must pass the actual AE counters. */
    static ForgeRecipe find(List<RecipeHolder<DragonForgeRecipe>> pool,String type,
                            AEProcessingPattern pattern,KeyCounter[] supplied) {
        if (type==null || pattern==null) return null;
        return match(pool,type,pattern.getSparseInputs(),
                pattern.getSparseOutputs(),supplied);
    }

    private static ForgeRecipe match(List<RecipeHolder<DragonForgeRecipe>> pool, String type,
                             List<GenericStack> inputs, List<GenericStack> outputs, KeyCounter[] supplied) {
        try {
            var encoded=stacks(inputs);
            var advertised=stacks(outputs);
            var offered=supplied==null ? encoded : delivery(supplied);
            var breath=BreathKey.of(type);
            if (breath==null || !encoded.containsKey(breath) || advertised.size()!=1 || !encoded.equals(offered)) return null;

            // Ordinary forge consumes exactly one unit of each item. AE patterns are unordered and can
            // combine identical slots. Inspect at most two items, even for erroneous large quantities.
            ItemStack first=ItemStack.EMPTY, second=ItemStack.EMPTY;
            for (var e:encoded.entrySet()) {
                if (e.getKey()==breath) continue;
                if (!(e.getKey() instanceof AEItemKey item) || e.getValue()>2L) return null;
                for (int i=0;i<e.getValue();i++) {
                    if (first.isEmpty()) first=item.toStack(1);
                    else if (second.isEmpty()) second=item.toStack(1);
                    else return null;
                }
            }
            if (first.isEmpty() || second.isEmpty()) return null;
            for (var holder:pool) {
                var r=holder.value();
                if (!type.equals(r.getDragonType()) || !NativeForge.usable(r)) continue;
                boolean forward=r.isValidInput(first) && r.isValidBlood(second);
                if (!forward && !(r.isValidInput(second) && r.isValidBlood(first))) continue;
                if (encoded.get(breath) != (long)r.getCookTime()) continue;
                var batch=forward ? ForgeRecipe.snapshot(r,first,second) : ForgeRecipe.snapshot(r,second,first);
                if (ExactBatch.accepts(type,batch.dragon(),true,false,true,batch.required(),encoded,offered,
                        batch.products(),advertised)) return batch;
            }
        } catch (ArithmeticException | IllegalArgumentException invalidAmount) {
            return null;
        }
        return null;
    }
}
