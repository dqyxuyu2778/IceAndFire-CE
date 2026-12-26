package com.iafenvoy.iceandfire.render.model;

import com.google.gson.Gson;
import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import com.iafenvoy.iceandfire.registry.IafRenderers;
import com.iafenvoy.iceandfire.render.model.animator.IceDragonTabulaModelAnimator;
import com.iafenvoy.iceandfire.render.model.animator.LightningTabulaDragonAnimator;
import com.iafenvoy.uranus.client.model.AdvancedModelBox;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.iafenvoy.uranus.client.model.tabula.TabulaModelContainer;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Keep the original Tabula pose dictionary and armature. Replace only the horn subtrees. */
public final class CrownedDragonModel<T extends DragonBaseEntity> extends TabulaModel<T> {
    private record Segment(String name, float[] position, float[] rotation, float[] scale, int[] txOffset, boolean txMirror) {}
    private record Set(int age, List<AdvancedModelBox> parts) {}
    private final List<Set> crowns = new ArrayList<>();
    private final List<AdvancedModelBox> nativeHorns = new ArrayList<>();
    private final String species;
    private float bodyYaw;
    private final com.mojang.blaze3d.vertex.PoseStack teeth=new com.mojang.blaze3d.vertex.PoseStack();
    private final org.joml.Vector3f upper=new org.joml.Vector3f(),lower=new org.joml.Vector3f();
    public void setBodyAngle(float yaw){this.bodyYaw=yaw;}
    private void moveTo(AdvancedModelBox cube){
        if(cube.getParent()!=null)moveTo(cube.getParent());
        cube.translateAndRotate(teeth);
    }
    private void socket(AdvancedModelBox part,float y,float z,org.joml.Vector3f out){
        teeth.pushPose();
        moveTo(part);
        teeth.last().pose().transformPosition(0,y/16,z/16,out);
        teeth.popPose();
    }

    public static TabulaModel<IceDragonEntity> stardust(ResourceManager manager) {
        return new CrownedDragonModel<IceDragonEntity>(
            TabulaModelHandlerHelper.getContainer(IafRenderers.ICE_DRAGON.withPrefix("models/tabula/").withSuffix(".tbl")),
            new MemorizeSupplier<>(IceDragonTabulaModelAnimator::new), manager, "stardust");
    }

    public static TabulaModel<LightningDragonEntity> radium(ResourceManager manager) {
        return new CrownedDragonModel<LightningDragonEntity>(
            TabulaModelHandlerHelper.getContainer(IafRenderers.LIGHTNING_DRAGON.withPrefix("models/tabula/").withSuffix(".tbl")),
            new MemorizeSupplier<>(LightningTabulaDragonAnimator::new), manager, "radium");
    }

    private CrownedDragonModel(TabulaModelContainer container, MemorizeSupplier<com.iafenvoy.uranus.client.model.ITabulaModelAnimator<T>> animator,
            ResourceManager manager, String species) {
        super(container,animator);
        this.species=species;
        var head = getCube("Head");
        // Multiple direct siblings share the name HornR4 on the legacy ice rig.
        for (var child:head.childModels)
            if(child instanceof AdvancedModelBox horn && horn.boxName!=null && horn.boxName.startsWith("Horn"))
                nativeHorns.add(horn);
        Gson gson = new Gson();
        for (int age=1; age<=5; age++) {
            var location=IceAndFire.id("dragon_crowns/"+species+"_"+age+".json");
            try (var reader=manager.openAsReader(location)) {
                List<AdvancedModelBox> parts=new ArrayList<>();
                for (Segment def : gson.fromJson(reader,Segment[].class)) {
                    var p = def.position; var r = def.rotation; var s = def.scale;
                    var box=new AdvancedModelBox(this,def.name);
                    box.setTextureOffset(def.txOffset[0],def.txOffset[1]);
                    box.mirror=def.txMirror;
                    box.setRotationPoint(p[0],p[1],p[2]);
                    box.addBox(-1,-1,-.2f,2,2,4,0,def.txMirror);
                    box.setScale(s[0],s[1],s[2]);
                    box.rotateAngleX=r[0]*Mth.DEG_TO_RAD;
                    box.rotateAngleY=r[1]*Mth.DEG_TO_RAD;
                    box.rotateAngleZ=r[2]*Mth.DEG_TO_RAD;
                    box.updateDefaultPose();
                    head.addChild(box);
                    parts.add(box);
                }
                crowns.add(new Set(age,parts));
            } catch (IOException | RuntimeException ex) {
                IceAndFire.LOGGER.warn("Unable to read {}. Keeping native horns for this age.",location,ex);
            }
        }
    }
    @Override
    public void setupAnim(T dragon,float stride,float intensity,float age,float yaw,float pitch) {
        super.setupAnim(dragon,stride,intensity,age,yaw,pitch);
        int active=species.equals(dragon.dragonType.name()) && !(dragon.isModelDead() && dragon.isSkeletal()) ? dragon.getDragonStage() : 0;
        boolean replacement=false;
        for (Set set:crowns) {
            boolean show=active==set.age;
            for (var part:set.parts) part.showModel=show;
            replacement |= show;
        }
        for (var horn:nativeHorns) horn.showModel=!replacement;
        if(active>0 && (dragon.isBreathingFire() || dragon.getAnimation()==DragonBaseEntity.ANIMATION_FIRECHARGE)){
            boolean ice=species.equals("stardust");
            socket(getCube("HeadFront"),1.32f,ice?-5:-6,upper);
            socket(getCube("Jaw"),-.35f,ice?-5.5f:-6.1f,lower);
            upper.lerp(lower,.48f);
            float partial=Mth.clamp(age-dragon.tickCount,0f,1f);
            float turn=Mth.lerp(partial,dragon.prevDragonPitch,dragon.getDragonPitch());
            var origin=dragon.getPosition(partial).add(com.iafenvoy.iceandfire.entity.util.dragon.AbyssMotion.rotate(
                    dragon.getRenderSize(),turn,bodyYaw,upper.x,1.501f-upper.y,-upper.z));
            com.iafenvoy.iceandfire.client.spectra.DragonEffects.muzzle(dragon,origin);
        }
    }
}
