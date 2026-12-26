package com.iafenvoy.iceandfire.render.entity;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.api.DragonBreathStyle;
import com.iafenvoy.iceandfire.entity.LightningDragonChargeEntity;
import com.iafenvoy.iceandfire.particle.DragonBreathVisuals;
import com.iafenvoy.iceandfire.render.model.LightningChargeModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class LightningDragonChargeEntityRenderer extends EntityRenderer<LightningDragonChargeEntity> {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/entity/lightningdragon/charge.png");
    public static final ResourceLocation TEXTURE_CORE = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/entity/lightningdragon/charge_core.png");
    private static final ResourceLocation TINTED = IceAndFire.id("textures/entity/lightningdragon/charge_tint.png");
    private static final ResourceLocation TINTED_CORE = IceAndFire.id("textures/entity/lightningdragon/charge_core_tint.png");
    private static final LightningChargeModel MODEL_SPIRIT = new LightningChargeModel();

    public LightningDragonChargeEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LightningDragonChargeEntity entity, float entityYaw, float partialTicks, PoseStack matrixStackIn, MultiBufferSource bufferIn, int packedLightIn) {
        if (entity.hasSpectra() && com.iafenvoy.iceandfire.client.spectra.DragonEffects.canDrawCharge()) {
            com.iafenvoy.iceandfire.client.spectra.DragonEffects.track(entity);
            return;
        }
        float f = (float) entity.tickCount + partialTicks;
        float yaw = entity.yRotO + (entity.getYRot() - entity.yRotO) * partialTicks;

        var style = DragonBreathStyle.forSpecies(entity.getBreathStyleId());
        int color = style.hasColor() ? 0xff000000 | style.color() : -1;
        if (style.hasParticle()) {
            var pos = entity.position().add(0, 0.5, 0);
            DragonBreathVisuals.lightning(entity, style, pos, pos.subtract(entity.getDeltaMovement()));
        }
        VertexConsumer ivertexbuilder2 = bufferIn.getBuffer(RenderType.eyes(style.hasColor() ? TINTED_CORE : TEXTURE_CORE));
        matrixStackIn.pushPose();
        matrixStackIn.translate(0F, 0.5F, 0F);
        matrixStackIn.translate(0F, -0.25F, 0F);
        matrixStackIn.mulPose(Axis.YP.rotationDegrees(yaw - 180.0F));
        matrixStackIn.mulPose(Axis.XP.rotationDegrees(f * 20.0F));
        matrixStackIn.translate(0F, 0.25F, 0F);
        MODEL_SPIRIT.renderToBuffer(matrixStackIn, ivertexbuilder2, packedLightIn, OverlayTexture.NO_OVERLAY, color);
        matrixStackIn.popPose();

        VertexConsumer ivertexbuilder = bufferIn.getBuffer(RenderType.energySwirl(style.hasColor() ? TINTED : TEXTURE, f * 0.01F, f * 0.01F));
        matrixStackIn.pushPose();
        matrixStackIn.translate(0F, 0.5F, 0F);
        matrixStackIn.translate(0F, -0.25F, 0F);
        matrixStackIn.mulPose(Axis.YP.rotationDegrees(yaw - 180.0F));
        matrixStackIn.mulPose(Axis.XP.rotationDegrees(f * 15.0F));
        matrixStackIn.translate(0F, 0.25F, 0F);
        matrixStackIn.scale(1.5F, 1.5F, 1.5F);
        MODEL_SPIRIT.renderToBuffer(matrixStackIn, ivertexbuilder, packedLightIn, OverlayTexture.NO_OVERLAY, color);
        matrixStackIn.popPose();

        matrixStackIn.pushPose();
        matrixStackIn.translate(0F, 0.75F, 0F);
        matrixStackIn.translate(0F, -0.25F, 0F);
        matrixStackIn.mulPose(Axis.YP.rotationDegrees(yaw - 180.0F));
        matrixStackIn.mulPose(Axis.XP.rotationDegrees(f * 10.0F));
        matrixStackIn.translate(0F, 0.75F, 0F);
        matrixStackIn.scale(2.5F, 2.5F, 2.5F);
        MODEL_SPIRIT.renderToBuffer(matrixStackIn, ivertexbuilder, packedLightIn, OverlayTexture.NO_OVERLAY, color);
        matrixStackIn.popPose();

        super.render(entity, entityYaw, partialTicks, matrixStackIn, bufferIn, packedLightIn);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull LightningDragonChargeEntity entity) {
        return TEXTURE;
    }
}
