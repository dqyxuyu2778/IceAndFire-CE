package com.iafenvoy.iceandfire.compat.dragonlink;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Small sleeping model in the glass chamber. No actual dragon or horn is ever loaded into the level. */
final class NestRenderer implements BlockEntityRenderer<NestEntity> {
    static void install(IEventBus bus) { bus.addListener(NestRenderer::register); }
    private static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(DragonNest.NEST_ENTITY.get(), context -> new NestRenderer());
    }

    @Override public void render(NestEntity nest, float partial, PoseStack poses, MultiBufferSource buffer, int light, int overlay) {
        var view = nest.portrait;
        var level = nest.getLevel();
        if (view == null || level == null) return;
        var dragon = nest.miniature;
        if (dragon == null || dragon.level() != level) {
            var type = IafRegistries.DRAGON_TYPE.get(IceAndFire.id(view.species()));
            if (type == null || type.colors().isEmpty()) return;
            dragon = type.createEntity(level);
            if (dragon == null) return;
            dragon.setVariant(view.variant());
            dragon.setGender(view.male());
            dragon.setAgeInDays(1 + (view.stage() - 1) * 25);
            dragon.setNoAi(true);
            dragon.setNoGravity(true);
            dragon.setInSittingPose(true);
            dragon.sleepProgress = dragon.prevAnimationProgresses[1] = 20F;
            dragon.setPos(nest.getBlockPos().getCenter());
            nest.miniature = dragon;
        }
        dragon.tickCount = (int)(level.getGameTime() & 0x3fffffff);
        var direction = nest.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        // The living renderer multiplies by renderSize/3. Normalize at the socket
        // so changing age selects the proper crest/skin without outgrowing the shell.
        float width = (.61F + .041F * (view.stage() - 1));
        float scale = width / (dragon.getRenderSize() * 1.9F);
        float breathing = 1F + .022F * (float)Math.sin((dragon.tickCount + partial) * .105F);
        poses.pushPose();
        try {
            poses.translate(.5, .32, .5);
            poses.mulPose(Axis.YP.rotationDegrees(-direction.toYRot() + 66));
            poses.scale(scale, scale * breathing, scale);
            // Use the real entity renderer without an entity-dispatcher shadow, hitbox or flame pass.
            EntityRenderer<? super DragonBaseEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(dragon);
            renderer.render(dragon, 0, partial, poses, buffer, light);
        } finally { poses.popPose(); }
    }
}
