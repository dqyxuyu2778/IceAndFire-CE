package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.item.DragonHornItem;
import com.iafenvoy.iceandfire.item.SummoningCrystalItem;
import com.iafenvoy.iceandfire.particle.*;
import com.iafenvoy.iceandfire.render.block.*;
import com.iafenvoy.iceandfire.render.entity.*;
import com.iafenvoy.iceandfire.render.item.armor.BasicArmorRenderer;
import com.iafenvoy.iceandfire.render.item.armor.ScaleArmorRenderer;
import com.iafenvoy.iceandfire.render.model.animator.FireDragonTabulaModelAnimator;
import com.iafenvoy.iceandfire.render.model.animator.IceDragonTabulaModelAnimator;
import com.iafenvoy.iceandfire.render.model.animator.LightningTabulaDragonAnimator;
import com.iafenvoy.iceandfire.render.model.armor.*;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import com.iafenvoy.uranus.client.render.armor.IArmorRendererBase;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(Dist.CLIENT)
public final class IafRenderers {
    public static final ResourceLocation FIRE_DRAGON = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "firedragon/firedragon_ground");
    public static final ResourceLocation ICE_DRAGON = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "icedragon/icedragon_ground");
    public static final ResourceLocation LIGHTNING_DRAGON = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "lightningdragon/lightningdragon_ground");

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(IafEntities.FIRE_DRAGON.get(), x -> new DragonBaseEntityRenderer<>(x, TabulaModelHandlerHelper.getModel(FIRE_DRAGON, new MemorizeSupplier<>(FireDragonTabulaModelAnimator::new))));
        CustomDragons.FIRE.forEach(holder -> event.registerEntityRenderer(holder.get(), context -> StagedFireDragonRenderer.create(context, holder.get())));
        event.registerEntityRenderer(IafEntities.ICE_DRAGON.get(), manager -> new DragonBaseEntityRenderer<>(manager, TabulaModelHandlerHelper.getModel(ICE_DRAGON, new MemorizeSupplier<>(IceDragonTabulaModelAnimator::new))));
        CustomDragons.ICE.forEach(holder -> event.registerEntityRenderer(holder.get(), manager -> new DragonBaseEntityRenderer<>(manager, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(holder.get()).equals(IceAndFire.id("stardust_dragon"))
                ? com.iafenvoy.iceandfire.render.model.CrownedDragonModel.stardust(manager.getResourceManager())
                : TabulaModelHandlerHelper.getModel(ICE_DRAGON, new MemorizeSupplier<>(IceDragonTabulaModelAnimator::new)))));
        event.registerEntityRenderer(IafEntities.LIGHTNING_DRAGON.get(), manager -> new LightningDragonEntityRenderer(manager, TabulaModelHandlerHelper.getModel(LIGHTNING_DRAGON, new MemorizeSupplier<>(LightningTabulaDragonAnimator::new))));
        CustomDragons.LIGHTNING.forEach(holder -> event.registerEntityRenderer(holder.get(), manager -> new LightningDragonEntityRenderer(manager, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(holder.get()).equals(IceAndFire.id("radium_dragon"))
                ? com.iafenvoy.iceandfire.render.model.CrownedDragonModel.radium(manager.getResourceManager())
                : TabulaModelHandlerHelper.getModel(LIGHTNING_DRAGON, new MemorizeSupplier<>(LightningTabulaDragonAnimator::new)))));
        event.registerEntityRenderer(IafEntities.DRAGON_EGG.get(), DragonEggEntityRenderer::new);
        event.registerEntityRenderer(IafEntities.DRAGON_ARROW.get(), DragonArrowEntityRenderer::new);
        event.registerEntityRenderer(IafEntities.DRAGON_SKULL.get(), DragonSkullEntityRenderer::new);
        event.registerEntityRenderer(IafEntities.FIRE_DRAGON_CHARGE.get(), manager -> new DragonChargeEntityRenderer(manager, true));
        event.registerEntityRenderer(IafEntities.ICE_DRAGON_CHARGE.get(), manager -> new DragonChargeEntityRenderer(manager, false));
        event.registerEntityRenderer(IafEntities.LIGHTNING_DRAGON_CHARGE.get(), LightningDragonChargeEntityRenderer::new);
        event.registerEntityRenderer(IafEntities.CHAIN_TIE.get(), ChainTieEntityRenderer::new);
    }

    @SubscribeEvent
    public static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(IafBlockEntities.PODIUM.get(), PodiumBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(IafBlockEntities.IAF_LECTERN.get(), LecternBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(IafBlockEntities.EGG_IN_ICE.get(), EggInIceBlockEntityRenderer::new);
    }

    @SubscribeEvent
    public static void registerParticleRenderers(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(IafParticles.BLOOD.get(), BloodParticle::factory);
        event.registerSpriteSet(IafParticles.ABYSS_EMBER.get(), AbyssBreathParticle::factory);
        event.registerSpriteSet(IafParticles.DRAGON_FLAME.get(), DragonFlameParticle::factory);
        event.registerSpriteSet(IafParticles.DRAGON_FROST.get(), DragonFrostParticle::factory);
    }

    public static void registerArmorRenderers() {
        IArmorRendererBase.register(new BasicArmorRenderer(DragonSteelFireArmorModel::new), IafItems.DRAGONSTEEL_FIRE_HELMET.get(), IafItems.DRAGONSTEEL_FIRE_CHESTPLATE.get(), IafItems.DRAGONSTEEL_FIRE_LEGGINGS.get(), IafItems.DRAGONSTEEL_FIRE_BOOTS.get());
        IArmorRendererBase.register(new BasicArmorRenderer(DragonSteelIceArmorModel::new), IafItems.DRAGONSTEEL_ICE_HELMET.get(), IafItems.DRAGONSTEEL_ICE_CHESTPLATE.get(), IafItems.DRAGONSTEEL_ICE_LEGGINGS.get(), IafItems.DRAGONSTEEL_ICE_BOOTS.get());
        IArmorRendererBase.register(new BasicArmorRenderer(DragonSteelLightningArmorModel::new), IafItems.DRAGONSTEEL_LIGHTNING_HELMET.get(), IafItems.DRAGONSTEEL_LIGHTNING_CHESTPLATE.get(), IafItems.DRAGONSTEEL_LIGHTNING_LEGGINGS.get(), IafItems.DRAGONSTEEL_LIGHTNING_BOOTS.get());
        for (var set : DragonEquipment.PLAYER_SETS) {
            BasicArmorRenderer renderer = switch (set.base()) {
                case "fire" -> new BasicArmorRenderer(DragonSteelFireArmorModel::new);
                case "ice" -> new BasicArmorRenderer(DragonSteelIceArmorModel::new);
                case "lightning" -> new BasicArmorRenderer(DragonSteelLightningArmorModel::new);
                default -> throw new IllegalStateException(set.base());
            };
            IArmorRendererBase.register(renderer, set.items().stream().map(java.util.function.Supplier::get)
                    .toArray(net.minecraft.world.item.Item[]::new));
        }
        for (DragonColor armor : IafRegistries.DRAGON_COLOR)
            IArmorRendererBase.register(new ScaleArmorRenderer(), armor.helmet.get(), armor.chestplate.get(), armor.leggings.get(), armor.boots.get());
    }



    public static void registerModelPredicates() {
        ItemProperties.register(IafItems.DRAGON_BOW.get(), ResourceLocation.withDefaultNamespace("pulling"), (itemStack, clientWorld, livingEntity, seed) -> livingEntity != null && livingEntity.isUsingItem() && livingEntity.getUseItem() == itemStack ? 1 : 0);
        ItemProperties.register(IafItems.DRAGON_BOW.get(), ResourceLocation.withDefaultNamespace("pull"), (itemStack, clientWorld, livingEntity, seed) -> livingEntity == null ? 0 : livingEntity.getUseItem() != itemStack ? 0 : (float) (itemStack.getUseDuration(livingEntity) - livingEntity.getUseItemRemainingTicks()) / 20);

        ItemProperties.register(IafItems.DRAGON_HORN.get(), ResourceLocation.withDefaultNamespace("iceorfire"), (stack, level, entity, p) -> DragonHornItem.getDragonType(stack) * 0.25F);
        for (var def : DragonCatalog.all()) if (!def.builtIn())
            ItemProperties.register(IafRegistries.DRAGON_TYPE.getOptional(IceAndFire.id(def.id())).orElseThrow().getCrystalItem(), ResourceLocation.withDefaultNamespace("has_dragon"), (stack, level, entity, p) -> SummoningCrystalItem.hasDragon(stack) ? 1.0F : 0.0F);
        ItemProperties.register(IafItems.SUMMONING_CRYSTAL_FIRE.get(), ResourceLocation.withDefaultNamespace("has_dragon"), (stack, level, entity, p) -> SummoningCrystalItem.hasDragon(stack) ? 1.0F : 0.0F);
        ItemProperties.register(IafItems.SUMMONING_CRYSTAL_ICE.get(), ResourceLocation.withDefaultNamespace("has_dragon"), (stack, level, entity, p) -> SummoningCrystalItem.hasDragon(stack) ? 1.0F : 0.0F);
        ItemProperties.register(IafItems.SUMMONING_CRYSTAL_LIGHTNING.get(), ResourceLocation.withDefaultNamespace("has_dragon"), (stack, level, entity, p) -> SummoningCrystalItem.hasDragon(stack) ? 1.0F : 0.0F);
    }
}
