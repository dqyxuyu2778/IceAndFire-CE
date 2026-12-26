package com.iafenvoy.iceandfire.render.entity;

import com.iafenvoy.iceandfire.api.DragonBreathStyle;
import com.iafenvoy.iceandfire.entity.DragonChargeEntity;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.jetbrains.annotations.NotNull;

public class DragonChargeEntityRenderer extends EntityRenderer<Fireball> {
    public final boolean isFire;

    public DragonChargeEntityRenderer(EntityRendererProvider.Context context, boolean isFire) {
        super(context);
        this.isFire = isFire;
    }

    @SuppressWarnings("deprecation")
    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull Fireball entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(@NotNull Fireball entityIn, float entityYaw, float partialTicks, PoseStack matrixStackIn, @NotNull MultiBufferSource bufferIn, int packedLightIn) {
        if (entityIn instanceof DragonChargeEntity cast && cast.hasSpectra() && com.iafenvoy.iceandfire.client.spectra.DragonEffects.canDrawCharge()) {
            com.iafenvoy.iceandfire.client.spectra.DragonEffects.track(cast);
            return;
        }
        if (this.isFire && entityIn instanceof DragonChargeEntity shot &&
                com.iafenvoy.iceandfire.particle.AbyssBreathParticle.enabled(shot.getBreathStyleId())) {
            matrixStackIn.pushPose();
            var correction = com.iafenvoy.iceandfire.render.model.AbyssMuzzle.releaseOffset(shot, partialTicks);
            matrixStackIn.translate(correction.x, .5+correction.y, correction.z);
            AbyssCharge.draw(matrixStackIn,bufferIn,entityIn.tickCount+partialTicks);
            matrixStackIn.popPose();
            return;
        }
        matrixStackIn.pushPose();
        matrixStackIn.translate(0.0D, 0.5D, 0.0D);
        matrixStackIn.mulPose(Axis.YP.rotationDegrees(-90.0F));
        matrixStackIn.translate(-0.5D, -0.5D, 0.5D);
        matrixStackIn.mulPose(Axis.YP.rotationDegrees(90.0F));
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(this.isFire ? Blocks.MAGMA_BLOCK.defaultBlockState() : IafBlocks.DRAGON_ICE.get().defaultBlockState(), matrixStackIn, bufferIn, packedLightIn, OverlayTexture.NO_OVERLAY);
        if (entityIn instanceof DragonChargeEntity charge && !charge.getBreathStyleId().isEmpty()) {
            var style = DragonBreathStyle.forSpecies(charge.getBreathStyleId());
            if (style.hasColor()) renderTint(matrixStackIn, bufferIn, style.color());
        }
        matrixStackIn.popPose();
    }

    // A neutral translucent shell preserves the moving magma/ice detail underneath.
    // Multiplying the orange texture by a blue RGB value would produce a black projectile.
    private static void renderTint(PoseStack pose, MultiBufferSource buffers, int rgb) {
        pose.translate(-0.002, -0.002, -0.002);
        pose.scale(1.004F, 1.004F, 1.004F);
        var tint = new VertexConsumerWrapper(buffers.getBuffer(RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS))) {
            @Override
            public VertexConsumer setColor(int r, int g, int b, int a) {
                return super.setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 175);
            }
        };
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.WHITE_CONCRETE.defaultBlockState(),
                pose, layer -> tint, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
