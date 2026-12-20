package com.iafenvoy.iceandfire.api;

import com.iafenvoy.iceandfire.registry.IafDataComponents;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.world.item.ItemStack;
import java.util.Optional;

/** A read-only view. Never loads, spawns, or rewrites the dragon in a horn. */
public record DragonInHorn(DragonDefinition species, int stage) {
    public static Optional<DragonInHorn> inspect(ItemStack stack) {
        if (!stack.is(IafItems.DRAGON_HORN.get()) || stack.getCount() != 1) return Optional.empty();
        var data = stack.get(IafDataComponents.DRAGON_HORN.get());
        if (data == null || !data.entityType().getNamespace().equals("iceandfire")) return Optional.empty();
        var tag = data.entityData();
        if (tag.isEmpty() || tag.getBoolean("ModelDead") || !tag.contains("AgeTicks", 3) ||
                !tag.getString("id").equals(data.entityType().toString()) || !tag.hasUUID("UUID") || !data.entityUuid().equals(tag.getUUID("UUID"))
                || tag.contains("Health") && tag.getFloat("Health") <= 0) return Optional.empty();
        int stage = Math.min(5, Math.max(0, tag.getInt("AgeTicks")) / (25 * 24000) + 1);
        return DragonCatalog.byEntity(data.entityType().getPath()).map(species -> new DragonInHorn(species, stage));
    }
}
