package com.iafenvoy.iceandfire.registry.tag;

import com.iafenvoy.iceandfire.IceAndFire;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class IafEntityTags {
    public static final TagKey<EntityType<?>> FIRE_DRAGON = create("fire_dragon");
    public static final TagKey<EntityType<?>> ICE_DRAGON = create("ice_dragon");
    public static final TagKey<EntityType<?>> LIGHTNING_DRAGON = create("lightning_dragon");
    public static final TagKey<EntityType<?>> FEAR_DRAGONS = create("fear_dragons");
    public static final TagKey<EntityType<?>> VILLAGERS = create("villagers");
    public static final TagKey<EntityType<?>> ICE_DRAGON_TARGETS = create("ice_dragon_targets");
    public static final TagKey<EntityType<?>> FIRE_DRAGON_TARGETS = create("fire_dragon_targets");
    public static final TagKey<EntityType<?>> LIGHTNING_DRAGON_TARGETS = create("lightning_dragon_targets");
    public static final TagKey<EntityType<?>> CHAIN_UNTIEABLE = create("chain_untieable");

    private static TagKey<EntityType<?>> create(String id) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, id));
    }
}
