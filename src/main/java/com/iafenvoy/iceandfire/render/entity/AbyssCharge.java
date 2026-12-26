package com.iafenvoy.iceandfire.render.entity;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.particle.AbyssBreathParticle;
import com.iafenvoy.iceandfire.render.model.StagedFireDragonModel;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import com.iafenvoy.iceandfire.render.model.AbyssMuzzle;
import org.joml.Vector3f;

/** Same sockets for a roar and a live breath, same star before and after tick 20. */
final class AbyssCharge extends RenderLayer<FireDragonEntity, TabulaModel<FireDragonEntity>> {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID,
            "textures/entity/abyss_radiance.png");

    AbyssCharge(StagedFireDragonRenderer dragon) { super(dragon); }

    @Override public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, FireDragonEntity dragon,
                                 float stride, float weight, float partial, float age, float yaw, float pitch) {
        if (dragon.isInvisible() || dragon.isModelDead() || !(getParentModel() instanceof StagedFireDragonModel rig)
                || !AbyssBreathParticle.enabled(dragon.breathStyleId)) return;
        var animation=dragon.getAnimation();
        boolean charge=animation==DragonBaseEntity.ANIMATION_FIRECHARGE;
        boolean roar=animation==DragonBaseEntity.ANIMATION_ROAR || animation==DragonBaseEntity.ANIMATION_EPIC_ROAR;
        float t=dragon.getAnimationTick()+partial;
        float strength=Mth.clamp(Mth.lerp(partial,dragon.prevAnimationProgresses[4],dragon.fireBreathProgress)*.1f,0f,1f);
        if (charge || roar) {
            float fall=(charge ? 24f : animation.getDuration()-1f)-t;
            strength=Math.max(strength,Mth.clamp(Math.min((t-2f)/5f,fall/5f),0f,1f));
        }
        if (strength<.005f) return;
        pose.pushPose();
        pose.translate(0,1.501,0);
        pose.scale(1,-1,-1);
        if (charge && t>=4f && t<20f) {
            var pos=rig.mouth();
            pose.pushPose();
            pose.translate(pos.x(),1.501f-pos.y(),.035f-pos.z());
            float swell=(t-4)/16f;
            float scale=3f/dragon.getRenderSize()*(.08f+.92f*swell*swell);
            pose.scale(scale,scale,scale);
            draw(pose,buffers,t-20f);
            pose.popPose();
        }
        var head=rig.headMatrix();
        var jaw=rig.jawMatrix();
        if (head!=null && jaw!=null) {
            // Do not draw a fully lit throat through clenched teeth.
            float gap=RedwakeEffects.jawGap(head,jaw);
            if (gap>0f) {
                var fx=frame(pose,Math.max(28f,dragon.getRenderSize()*2.75f));
                var sink=sink(pose,buffers,false);
                var aim=dragon.isBreathingFire() && !charge ? AbyssMuzzle.endpoint(dragon,partial) : null;
                fx.mouth(sink,head,jaw,dragon.getDragonStage(),age*.05f,strength*gap,aim!=null);
                Vector3f start=null,target=null;
                if (aim!=null) {
                    var eye=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                    target=aim.subtract(eye).toVector3f();
                    new org.joml.Matrix4f(pose.last().pose()).invertAffine().transformPosition(target);
                    var pos=rig.mouth();
                    start=new Vector3f(pos.x(),1.501f-pos.y(),-pos.z());
                }
                if (RedwakeFireLayer.ready()) {
                    int stage=dragon.getDragonStage();
                    float scale=dragon.getRenderSize()/3f;
                    if (target!=null)
                        fx.fireSurface(RedwakeFireLayer.pass(pose,buffers,true),head,jaw,stage,
                                start,target,age*.05f,strength*gap,scale,true);
                    fx.fireSurface(RedwakeFireLayer.pass(pose,buffers,false),head,jaw,stage,
                            start,target,age*.05f,strength*gap,scale,false);
                } else if(target!=null) {
                    fx.stream(sink,start,target,age*.05f,strength*gap,dragon.getRenderSize()/3f);
                }
            }
        }
        pose.popPose();
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, float tick) {
        var fx=frame(pose,22f);
        fx.starCore(sink(pose,buffers,true),tick);
        fx.starLight(sink(pose,buffers,false),tick);
        if (RedwakeFireLayer.ready()) fx.starFire(RedwakeFireLayer.pass(pose,buffers,false),tick);
    }

    // LevelRenderer supplies a world-oriented, camera-relative pose. Convert the camera axes
    // into the uniformly scaled dragon rig before emitting the same geometry as the free shot.
    private static RedwakeEffects frame(PoseStack pose,float lod) {
        var camera=Minecraft.getInstance().gameRenderer.getMainCamera();
        var model=pose.last().pose();
        var toRig=new Matrix3f(model).transpose();
        float dist2=model.m30()*model.m30()+model.m31()*model.m31()+model.m32()*model.m32();
        return new RedwakeEffects(toRig.transform(new Vector3f(camera.getLeftVector()).negate()),
                toRig.transform(new Vector3f(camera.getUpVector())),
                toRig.transform(new Vector3f(camera.getLookVector()).negate()),
                toRig.transform(new Vector3f(0,1,0)),dist2>lod*lod);
    }

    private static RedwakeEffects.Sink sink(PoseStack pose, MultiBufferSource buffers, boolean solid) {
        var out=buffers.getBuffer(solid ? RenderType.entityCutoutNoCull(WHITE) : RenderType.entityTranslucentEmissive(WHITE,false));
        var p=pose.last();
        return (x,y,z,color)->out.addVertex(p,x,y,z).setColor(color).setUv(.5f,.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p,0,1,0);
    }
}
