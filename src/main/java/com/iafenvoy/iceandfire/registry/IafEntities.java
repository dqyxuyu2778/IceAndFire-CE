package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@EventBusSubscriber
public final class IafEntities {
    public static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, IceAndFire.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<DragonEggEntity>> DRAGON_EGG = build("dragon_egg", DragonEggEntity::new, MobCategory.MISC, true, 0.45F, 0.55F);
    public static final DeferredHolder<EntityType<?>, EntityType<DragonArrowEntity>> DRAGON_ARROW = build("dragon_arrow", DragonArrowEntity::new, MobCategory.MISC, false, 0.5F, 0.5F);
    public static final DeferredHolder<EntityType<?>, EntityType<DragonSkullEntity>> DRAGON_SKULL = build("dragon_skull", DragonSkullEntity::new, MobCategory.MISC, false, 0.9F, 0.65F);
    public static final DeferredHolder<EntityType<?>, EntityType<FireDragonEntity>> FIRE_DRAGON = build("fire_dragon", FireDragonEntity::new, MobCategory.CREATURE, true, 0.78F, 1.2F, 256);
    public static final DeferredHolder<EntityType<?>, EntityType<IceDragonEntity>> ICE_DRAGON = build("ice_dragon", IceDragonEntity::new, MobCategory.CREATURE, false, 0.78F, 1.2F, 256);
    public static final DeferredHolder<EntityType<?>, EntityType<LightningDragonEntity>> LIGHTNING_DRAGON = build("lightning_dragon", LightningDragonEntity::new, MobCategory.CREATURE, false, 0.78F, 1.2F, 256);
    public static final DeferredHolder<EntityType<?>, EntityType<FireDragonChargeEntity>> FIRE_DRAGON_CHARGE = build("fire_dragon_charge", FireDragonChargeEntity::new, MobCategory.MISC, false, 0.9F, 0.9F);
    public static final DeferredHolder<EntityType<?>, EntityType<IceDragonChargeEntity>> ICE_DRAGON_CHARGE = build("ice_dragon_charge", IceDragonChargeEntity::new, MobCategory.MISC, false, 0.9F, 0.9F);
    public static final DeferredHolder<EntityType<?>, EntityType<LightningDragonChargeEntity>> LIGHTNING_DRAGON_CHARGE = build("lightning_dragon_charge", LightningDragonChargeEntity::new, MobCategory.MISC, false, 0.9F, 0.9F);
    public static final DeferredHolder<EntityType<?>, EntityType<ChainTieEntity>> CHAIN_TIE = build("chain_tie", ChainTieEntity::new, MobCategory.MISC, false, 0.8F, 0.9F);

    static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> build(String entityName, EntityType.EntityFactory<T> constructor, MobCategory category, boolean fireImmune, float sizeX, float sizeY) {
        EntityType.Builder<T> builder = EntityType.Builder.of(constructor, category).sized(sizeX, sizeY);
        if (fireImmune) builder.fireImmune();
        return register(entityName, () -> builder.build(entityName));
    }

    static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> build(String entityName, EntityType.EntityFactory<T> constructor, MobCategory category, boolean fireImmune, float sizeX, float sizeY, int trackingRange) {
        EntityType.Builder<T> builder = EntityType.Builder.of(constructor, category).sized(sizeX, sizeY).clientTrackingRange(trackingRange);
        if (fireImmune) builder.fireImmune();
        return register(entityName, () -> builder.build(entityName));
    }

    static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(String entityName, Supplier<EntityType<T>> builder) {
        return REGISTRY.register(entityName, builder);
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(DRAGON_EGG.get(), DragonEggEntity.bakeAttributes().build());
        event.put(DRAGON_SKULL.get(), DragonSkullEntity.bakeAttributes().build());
        event.put(FIRE_DRAGON.get(), FireDragonEntity.bakeAttributes().build());
        CustomDragons.FIRE.forEach(holder -> event.put(holder.get(), FireDragonEntity.bakeAttributes().build()));
        event.put(ICE_DRAGON.get(), IceDragonEntity.bakeAttributes().build());
        CustomDragons.ICE.forEach(holder -> event.put(holder.get(), IceDragonEntity.bakeAttributes().build()));
        event.put(LIGHTNING_DRAGON.get(), LightningDragonEntity.bakeAttributes().build());
        CustomDragons.LIGHTNING.forEach(holder -> event.put(holder.get(), LightningDragonEntity.bakeAttributes().build()));
    }

    //Attribute Fix
    @SubscribeEvent
    public static void modifyDefaultAttributes(EntityAttributeModificationEvent event) {
        event.add(FIRE_DRAGON.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);
        CustomDragons.FIRE.forEach(holder -> event.add(holder.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025));
        event.add(ICE_DRAGON.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);
        CustomDragons.ICE.forEach(holder -> event.add(holder.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025));
        event.add(LIGHTNING_DRAGON.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);
        CustomDragons.LIGHTNING.forEach(holder -> event.add(holder.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025));
    }

}
