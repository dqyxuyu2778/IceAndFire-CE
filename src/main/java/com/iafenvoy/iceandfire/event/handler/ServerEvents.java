package com.iafenvoy.iceandfire.event.handler;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.data.component.ChainData;
import com.iafenvoy.iceandfire.entity.*;
import com.iafenvoy.iceandfire.entity.ai.VillagerAIFearUntamedGoal;
import com.iafenvoy.iceandfire.entity.util.IAnimalFear;
import com.iafenvoy.iceandfire.entity.util.IVillagerFear;
import com.iafenvoy.iceandfire.item.ChainItem;
import com.iafenvoy.iceandfire.item.DragonHornItem;
import com.iafenvoy.iceandfire.item.armor.DragonScaleArmorItem;
import com.iafenvoy.iceandfire.item.armor.DragonSteelArmorItem;
import com.iafenvoy.iceandfire.registry.*;
import com.iafenvoy.iceandfire.registry.tag.IafEntityTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

@EventBusSubscriber
public final class ServerEvents {
    public static final String BOLT_DONT_DESTROY_LOOT = "iceandfire.bolt_skip_loot";
    private static final Predicate<LivingEntity> VILLAGER_FEAR = entity -> entity instanceof IVillagerFear fear && fear.shouldFear();



    public static boolean isRidingOrBeingRiddenBy(final Entity first, final Entity entityIn) {
        if (first == null || entityIn == null) return false;
        for (final Entity entity : first.getPassengers())
            if (entity.equals(entityIn) || isRidingOrBeingRiddenBy(entity, entityIn))
                return true;
        return false;
    }

    @SubscribeEvent
    public static void onEntityStruckByLightning(EntityStruckByLightningEvent event) {
        // Lightning summoned by the dragon bone sword carries the UUID of its summoner as a tag.
        // It lands on the target, but its damage radius also covers the attacker, so skip them.
        Entity entity = event.getEntity();
        if (event.getLightning().getTags().contains(entity.getStringUUID()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityDamage(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        DamageSource source = event.getSource();
        float amount = event.getNewDamage();
        if (source.is(IafDamageTypes.DRAGON_FIRE_TYPE) || source.is(IafDamageTypes.DRAGON_ICE_TYPE) || source.is(IafDamageTypes.DRAGON_LIGHTNING_TYPE)) {
            float multi = 1;
            boolean scaleReduction = IafCommonConfig.INSTANCE.armors.dragonScaleBreathReduction.getValue();
            boolean steelReduction = IafCommonConfig.INSTANCE.armors.dragonSteelBreathReduction.getValue();
            if ((entity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof DragonScaleArmorItem && scaleReduction) ||
                    (entity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof DragonSteelArmorItem && steelReduction))
                multi -= 0.1f;
            if ((entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof DragonScaleArmorItem && scaleReduction) ||
                    (entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof DragonSteelArmorItem && steelReduction))
                multi -= 0.3f;
            if ((entity.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof DragonScaleArmorItem && scaleReduction) ||
                    (entity.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof DragonSteelArmorItem && steelReduction))
                multi -= 0.2f;
            if ((entity.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof DragonScaleArmorItem && scaleReduction) ||
                    (entity.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof DragonSteelArmorItem && steelReduction))
                multi -= 0.1f;
            amount *= multi;
        }
        event.setNewDamage(amount);
    }



    @SubscribeEvent
    public static void onEntityDie(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;

        ChainData chainData = ChainData.get(entity);
        if (!chainData.getChainedTo().isEmpty()) {
            ItemEntity entityitem = new ItemEntity(entity.level(),
                    entity.getX(),
                    entity.getY() + 1,
                    entity.getZ(),
                    new ItemStack(IafItems.CHAIN.get(), chainData.getChainedTo().size()));
            entityitem.setDefaultPickUpDelay();
            entity.level().addFreshEntity(entityitem);

            chainData.clearChains();
        }

    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        Player player = event.getEntity();
        Entity entity = event.getTarget();
        InteractionHand hand = event.getHand();
        if (entity instanceof LivingEntity target && !player.isSpectator()) {
            ChainData chainData = ChainData.get(target);
            if (chainData.isChainedTo(player.getUUID())) {
                chainData.removeChain(player.getUUID());
                if (!player.level().isClientSide)
                    entity.spawnAtLocation(IafItems.CHAIN.get(), 1);
                event.setCancellationResult(InteractionResult.SUCCESS);
                return;
            }
        }
        // Handle multipart
        if (entity instanceof MultipartPartEntity multipart) {
            //FIXME::Don't run in item class?
            // Handle some dragon items
            if (player.getItemInHand(hand).getItem() instanceof DragonHornItem horn && multipart.getParent() instanceof LivingEntity living)
                horn.interactLivingEntity(player.getItemInHand(hand), player, living, hand);
        }
    }

    @SubscribeEvent
    public static void onPlayerRightClick(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        BlockPos pos = event.getPos();
        Level world = player.level();
        if (world.getBlockState(pos).getBlock() instanceof AbstractChestBlock && !player.isCreative()) {
            float dist = IafCommonConfig.INSTANCE.dragon.goldSearchLength.getValue();
            final List<Entity> list = world.getEntities(player, player.getBoundingBox().inflate(dist, dist, dist));
            if (!list.isEmpty())
                for (final Entity entity : list)
                    if (entity instanceof DragonBaseEntity dragon)
                        if (!dragon.isTame() && !dragon.isModelDead() && !dragon.isOwnedBy(player)) {
                            dragon.setInSittingPose(false);
                            dragon.setOrderedToSit(false);
                            dragon.setTarget(player);
                        }
        }
        if (world.getBlockState(pos).getBlock() instanceof WallBlock)
            ChainItem.attachToFence(player, world, pos);
    }

    @SubscribeEvent
    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        LevelAccessor world = event.getLevel();
        BlockState state = event.getState();
        Player player = event.getPlayer();
        if (state.getBlock() instanceof AbstractChestBlock || state.is(IafBlocks.GOLD_PILE.get()) || state.is(IafBlocks.SILVER_PILE.get()) || state.is(IafBlocks.COPPER_PILE.get())) {
            final float dist = IafCommonConfig.INSTANCE.dragon.goldSearchLength.getValue();
            List<Entity> list = world.getEntities(player, player.getBoundingBox().inflate(dist, dist, dist));
            if (list.isEmpty()) return;

            for (Entity entity : list)
                if (entity instanceof DragonBaseEntity dragon)
                    if (!dragon.isTame() && !dragon.isModelDead() && !dragon.isOwnedBy(player) && !player.isCreative()) {
                        dragon.setInSittingPose(false);
                        dragon.setOrderedToSit(false);
                        dragon.setTarget(player);
                    }
        }
    }

    @SubscribeEvent
    public static void onPlayerLeaveEvent(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!player.getPassengers().isEmpty())
            for (Entity entity : player.getPassengers())
                entity.stopRiding();
    }

    @SubscribeEvent
    public static boolean onEntityJoinWorld(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Mob mob)
            try {
                if (mob.getType().is(IafEntityTags.VILLAGERS))
                    if (IafCommonConfig.INSTANCE.dragon.villagersFear.getValue())
                        mob.goalSelector.addGoal(1, new VillagerAIFearUntamedGoal((PathfinderMob) mob, LivingEntity.class, 8.0F, 0.8D, 0.8D, VILLAGER_FEAR));
                if (mob.getType().is(IafEntityTags.FEAR_DRAGONS))
                    if (IafCommonConfig.INSTANCE.dragon.animalsFear.getValue())
                        mob.goalSelector.addGoal(1, new VillagerAIFearUntamedGoal((PathfinderMob) mob, LivingEntity.class, 30, 1.0D, 0.5D, e -> e instanceof IAnimalFear fear && fear.shouldAnimalsFear(mob)));
            } catch (Exception e) {
                IceAndFire.LOGGER.warn("Tried to add unique behaviors to vanilla mobs and encountered an error");
            }
        return true;
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        DamageSource source = event.getSource();
        if (source.is(DamageTypes.LIGHTNING_BOLT) &&
                entity.getItemBySlot(EquipmentSlot.HEAD).is(IafItems.DRAGONSTEEL_LIGHTNING_HELMET.get()) &&
                entity.getItemBySlot(EquipmentSlot.CHEST).is(IafItems.DRAGONSTEEL_LIGHTNING_CHESTPLATE.get()) &&
                entity.getItemBySlot(EquipmentSlot.LEGS).is(IafItems.DRAGONSTEEL_LIGHTNING_LEGGINGS.get()) &&
                entity.getItemBySlot(EquipmentSlot.FEET).is(IafItems.DRAGONSTEEL_LIGHTNING_BOOTS.get()))
            event.setNewDamage(0);
    }
}
