package com.iafenvoy.iceandfire.event.handler;

import com.iafenvoy.iceandfire.data.component.ChainData;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.AbyssMotion;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import com.iafenvoy.iceandfire.entity.util.ICustomMoveController;
import com.iafenvoy.iceandfire.network.payload.DragonControlC2SPayload;
import com.iafenvoy.iceandfire.registry.IafKeyMappings;
import com.iafenvoy.iceandfire.registry.IafMobEffects;
import com.iafenvoy.iceandfire.render.entity.feature.DragonRiderFeatureRenderer;
import com.iafenvoy.iceandfire.render.misc.ChainRenderer;
import com.iafenvoy.iceandfire.render.misc.FrozenStateRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Tuple;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.concurrent.CopyOnWriteArrayList;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(Dist.CLIENT)
public final class ClientEvents {
    private static final float MIN_DISTANCE = 2F;
    private static float cameraDistance = 4F;
    private static float abyssCameraOffset;

    private static float displayedDistance(DragonBaseEntity dragon, Player player) {
        return AbyssMotion.isRider(dragon, player) ? AbyssMotion.cameraDistance(dragon.getRenderSize(), abyssCameraOffset)
                : Math.min(cameraDistance, maxDistance(dragon));
    }
    public static final CopyOnWriteArrayList<Tuple<Vec3, Vec3>> LIGHTNINGS = new CopyOnWriteArrayList<>();


    private static float maxDistance(DragonBaseEntity dragon) {
        return Math.max(12F, dragon.getRenderSize() * 5F / 3F);
    }

    @SubscribeEvent
    public static void onCameraSetup(CalculateDetachedCameraDistanceEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !(player.getVehicle() instanceof DragonBaseEntity dragon)) return;
        if (AbyssMotion.isRider(dragon, player)) {
            var camera = event.getCamera();
            if (camera.getEntity() != player) return;
            float scale = dragon.getRenderSize()/3f;
            // Move the pivot before the vanilla eight-ray zoom calculation, not the finished camera.
            // Also check the small upward segment itself when under a roof.
            float rise = event.isCameraFlipped() ? .07f*scale : Math.max(.85f,.26f*scale);
            Vec3 from = camera.getPosition();
            Vec3 to = from.add(new Vec3(camera.getUpVector()).scale(rise));
            var hit = player.level().clip(new ClipContext(from,to,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,player));
            if (hit.getType() != HitResult.Type.MISS) rise = Math.max(0f, (float)from.distanceTo(hit.getLocation())-.18f);
            camera.move(0, rise, 0);
        }
        event.setDistance(displayedDistance(dragon, player));
    }

    @SubscribeEvent
    public static void onCameraHint(RenderGuiLayerEvent.Pre event) {
        if (!VanillaGuiLayers.OVERLAY_MESSAGE.equals(event.getName()) || !IafKeyMappings.DRAGON_CHANGE_VIEW.isDown()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || !(mc.player.getVehicle() instanceof DragonBaseEntity dragon)) return;

        // Replace only this frame's action bar, preserving any pending vanilla message.
        event.setCanceled(true);
        var gui = event.getGuiGraphics();
        int center = gui.guiWidth() / 2;
        int y = gui.guiHeight() - 72;
        if (mc.options.getCameraType().isFirstPerson()) {
            gui.drawCenteredString(mc.font, Component.translatable("message.iceandfire.dragon_camera.third_person",
                    mc.options.keyTogglePerspective.getTranslatedKeyMessage()), center, y, 0xFFFFFF);
        } else {
            gui.drawCenteredString(mc.font, Component.translatable("message.iceandfire.dragon_camera.hint",
                    IafKeyMappings.DRAGON_CHANGE_VIEW.getTranslatedKeyMessage()), center, y - 11, 0xFFFFFF);
            gui.drawCenteredString(mc.font, Component.translatable("message.iceandfire.dragon_camera.distance",
                    Math.round(displayedDistance(dragon, mc.player) * 10F) / 10F), center, y, 0xFFFFFF);
        }
    }

    @SubscribeEvent
    public static void onCameraScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || !(mc.player.getVehicle() instanceof DragonBaseEntity dragon)
                || !IafKeyMappings.DRAGON_CHANGE_VIEW.isDown() || event.getScrollDeltaY() == 0) return;
        event.setCanceled(true);
        if (mc.options.getCameraType().isFirstPerson()) return;
        float max = maxDistance(dragon);
        float step = Math.max(0.5F, max / 32F);
        if (AbyssMotion.isRider(dragon, mc.player)) {
            float size = dragon.getRenderSize();
            float normal = AbyssMotion.cameraDistance(size, 0);
            abyssCameraOffset = AbyssMotion.cameraDistance(size, abyssCameraOffset - (float)event.getScrollDeltaY()*step) - normal;
        } else cameraDistance = Mth.clamp(Math.min(cameraDistance, max) - (float) event.getScrollDeltaY() * step, MIN_DISTANCE, max);
    }

    @SubscribeEvent
    public static void onLivingUpdate(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (entity instanceof ICustomMoveController moveController) {
            if (entity.getVehicle() != null && entity.getVehicle() == mc.player) {
                byte previousState = moveController.getControlState();
                moveController.dismount(mc.options.keyShift.isDown());
                byte controlState = moveController.getControlState();
                if (controlState != previousState)
                    PacketDistributor.sendToServer(new DragonControlC2SPayload(entity.getId(), controlState, entity.blockPosition()));
            }
        }
        if (entity instanceof Player player && player == Minecraft.getInstance().player && player.getVehicle() instanceof ICustomMoveController controller) {
            Entity vehicle = player.getVehicle();
            byte previousState = controller.getControlState();
            controller.up(mc.options.keyJump.isDown());
            controller.down(IafKeyMappings.DRAGON_DOWN.isDown());
            controller.attack(IafKeyMappings.DRAGON_STRIKE.isDown());
            controller.dismount(mc.options.keyShift.isDown());
            controller.strike(IafKeyMappings.DRAGON_BREATH.isDown());
            byte controlState = controller.getControlState();
            if (controlState != previousState)
                PacketDistributor.sendToServer(new DragonControlC2SPayload(vehicle.getId(), controlState, vehicle.blockPosition()));
        }
    }

    @SubscribeEvent
    public static void onPostRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        float partialRenderTick = event.getPartialTick();
        PoseStack matrixStack = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();

        //Frozen
        MobEffectInstance effect = entity.getEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(IafMobEffects.FROZEN.get()));
        if (effect != null) FrozenStateRenderer.render(entity, matrixStack, buffers, light, effect.getDuration());
        //Chain
        ChainData chainData = ChainData.get(entity);
        ChainRenderer.render(entity, matrixStack, buffers, light, chainData.getChainedTo());
    }

    @SubscribeEvent
    public static void disablePlayerRenderWhenNeed(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (player.getVehicle() instanceof DragonBaseEntity mount && AbyssMotion.isRider(mount, player)) {
            if (player instanceof LocalPlayer && Minecraft.getInstance().options.getCameraType().isFirstPerson())
                event.setCanceled(true);
            return;
        }
        if (player.getVehicle() instanceof DragonBaseEntity && player instanceof LocalPlayer && (Minecraft.getInstance().options.getCameraType().isFirstPerson() || !DragonRiderFeatureRenderer.RENDERING_RIDERS.contains(player)))
            event.setCanceled(true);
        if (player instanceof RemotePlayer && player.getVehicle() instanceof DragonBaseEntity && !DragonRiderFeatureRenderer.RENDERING_RIDERS.contains(player))
            event.setCanceled(true);
    }
}
