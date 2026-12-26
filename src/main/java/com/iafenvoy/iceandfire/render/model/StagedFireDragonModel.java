package com.iafenvoy.iceandfire.render.model;

import com.iafenvoy.iceandfire.api.DragonCatalog;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.item.DragonArmorItem;
import com.iafenvoy.iceandfire.registry.IafRenderers;
import com.iafenvoy.iceandfire.render.model.animator.FireDragonTabulaModelAnimator;
import com.iafenvoy.uranus.client.model.AdvancedModelBox;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.IdentityHashMap;

/** Reuse the native animation controller. Bind-pose vertices and sockets are age-specific. */
public final class StagedFireDragonModel extends TabulaModel<FireDragonEntity> {
    private record Rig(DragonStagePose pose, AdvancedModelBox[] drivers) {}
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final Vector3f mouth = new Vector3f(), lower = new Vector3f();
    private float bodyAngle;

    public void setBodyAngle(float yaw) { this.bodyAngle = yaw; }
    public org.joml.Vector3fc mouth() { return mouth; }
    public org.joml.Matrix4fc headMatrix() { return socket(DragonStagePose.Kind.HEAD); }
    public org.joml.Matrix4fc jawMatrix() { return socket(DragonStagePose.Kind.JAW); }
    private org.joml.Matrix4fc socket(DragonStagePose.Kind kind) {
        if (pose != null) for (int i=0;i<pose.joints.length;i++)
            if (pose.joints[i].kind()==kind) return pose.transforms[i];
        return null;
    }
    private final Rig[] stages = new Rig[5];
    private final int[] armor = new int[5];
    private final Matrix4f position = new Matrix4f();
    private final Matrix3f normal = new Matrix3f(), rotation = new Matrix3f();
    private final Vector3f point = new Vector3f(), direction = new Vector3f();
    private DragonStagePose pose;
    private float spread, heat;
    private boolean eyes, skeleton;

    public StagedFireDragonModel(DragonStageMesh[] forms) {
        // Uranus getContainer takes the full resource key. Only getModel expands short names.
        super(TabulaModelHandlerHelper.getContainer(IafRenderers.FIRE_DRAGON.withPrefix("models/tabula/").withSuffix(".tbl")),
                new MemorizeSupplier<>(FireDragonTabulaModelAnimator::new));
        var cache = new IdentityHashMap<DragonStageMesh,Rig>();
        for (int i = 0; i < stages.length; i++) {
            stages[i] = cache.computeIfAbsent(forms[i], mesh -> {
                var p = new DragonStagePose(mesh);
                var sockets = new AdvancedModelBox[p.joints.length];
                for (int bone = 0; bone < sockets.length; bone++) {
                    String name = p.joints[bone].source();
                    sockets[bone] = getCube(name);
                    if (sockets[bone] == null) throw new IllegalArgumentException("Missing native dragon bone " + name);
                }
                return new Rig(p, sockets);
            });
        }
    }

    private final SovereignPose sovereign = new SovereignPose();

    @Override
    public void setupAnim(FireDragonEntity dragon, float stride, float strength, float age, float yaw, float pitch) {
        super.setupAnim(dragon, stride, strength, age, yaw, pitch);
        skeleton = dragon.isModelDead() && dragon.isSkeletal();
        if (skeleton) return;
        var rig = stages[Mth.clamp(dragon.getDragonStage(), 1, 5)-1];
        pose = rig.pose();
        eyes = dragon.shouldRenderEyes();
        float partial = Mth.clamp(age - dragon.tickCount, 0f, 1f);
        float fly = Mth.lerp(partial, dragon.prevAnimationProgresses[3], dragon.flyProgress);
        float hover = Mth.lerp(partial, dragon.prevAnimationProgresses[2], dragon.hoverProgress);
        float rest = Mth.clamp(Math.max(dragon.sleepProgress, dragon.modelDeadProgress)/20f, 0f, 1f);
        float breath = Mth.clamp(Mth.lerp(partial, dragon.prevAnimationProgresses[4], dragon.fireBreathProgress)*.1f, 0f, 1f);
        float air = Mth.clamp((fly + hover)*.05f, 0f, 1f);
        var motion = dragon.abyssMotion;
        if (motion != null) {
            // This is the same phase as the native Tabula flight1..6 interpolation.
            air = motion.spread(partial);
            pose.flightPose.frame(dragon.flightCycle + partial*2f, air, motion.hover(partial),
                    Math.max(motion.glide(partial), Mth.clamp(Mth.lerp(partial, dragon.prevDiveProgress,dragon.diveProgress)*.1f,0,1)),
                    motion.bank(partial),dragon.getControllingPassenger() instanceof net.minecraft.world.entity.player.Player);
        } else pose.flightPose.clear();
        if (dragon.getAnimation() == DragonBaseEntity.ANIMATION_WINGBLAST ||
                dragon.getAnimation() == DragonBaseEntity.ANIMATION_EPIC_ROAR) {
            float tick = dragon.getAnimationTick() + partial;
            air = Math.max(air, Mth.clamp(Math.min(tick, dragon.getAnimation().getDuration()-tick)*.15f, 0f, 1f));
        }
        spread = air * air * (3f - 2f * air);
        heat = dragon.isModelDead() ? 0f : Mth.clamp(.68f + .12f*Mth.sin(age*.18f) + .26f*breath - .42f*rest, 0f, 1f);
        for (int i = 0; i < SLOTS.length; i++) {
            var piece = dragon.getItemBySlot(SLOTS[i]).getItem();
            armor[i+1] = piece instanceof DragonArmorItem barding ? steel(barding.type.name()) : 0;
        }
        boolean awakened=sovereign.prepare(dragon,partial,rest,breath);
        for (int i = 0; i < rig.drivers().length; i++) {
            var source = rig.drivers()[i];
            if(awakened) sovereign.apply(pose, i, angle(source.rotateAngleX-source.defaultRotationX),
                    angle(source.rotateAngleY-source.defaultRotationY), angle(source.rotateAngleZ-source.defaultRotationZ),
                    (source.rotationPointY-source.defaultPositionY)/16f, spread, rest, age, breath);
            else pose.apply(i, angle(source.rotateAngleX-source.defaultRotationX),
                    angle(source.rotateAngleY-source.defaultRotationY), angle(source.rotateAngleZ-source.defaultRotationZ),
                    (source.rotationPointY-source.defaultPositionY)/16f, spread, rest, age, breath);
        }
        pose.flightPose.align(pose.transforms);
        pose.plant(1f - spread, rest);
        if(awakened) sovereign.align(pose,dragon,partial,bodyAngle);
        if (motion != null && (dragon.isBreathingFire() || dragon.getAnimation()==DragonBaseEntity.ANIMATION_FIRECHARGE)) {
            // Rest-space centre between the upper and lower teeth of each distinct mesh.
            float h = switch (dragon.getDragonStage()) {
                case 1 -> .685f; case 2 -> .795f; case 5 -> .561f; default -> .54f;
            };
            pose.mouth(h, mouth, lower);
            AbyssMuzzle.remember(dragon,mouth,bodyAngle,partial);
        }
    }

    private static float angle(float value) {
        return Mth.wrapDegrees(value * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }

    private static int steel(String id) {
        return switch (id) {
            case "diamond" -> 0xff65e4da;
            case "iron" -> 0xffc5c7ce;
            case "copper" -> 0xffd18762;
            case "silver" -> 0xffd9e6f8;
            case "gold" -> 0xfff9bf41;
            case "netherite" -> 0xff685963;
            case "dragon_steel_fire" -> 0xffc38370;
            case "dragon_steel_ice" -> 0xffa5cbeb;
            case "dragon_steel_lightning" -> 0xffa186b9;
            default -> id.startsWith("dragon_steel_") ?
                    DragonCatalog.byEntity(id.substring("dragon_steel_".length()) + "_dragon")
                            .map(d -> 0xff000000 | d.tint()).orElse(0xffafb0bf) : 0xffafb0bf;
        };
    }

    @Override
    public void renderToBuffer(PoseStack stack, VertexConsumer out, int packedLight, int overlay, int color) {
        if (skeleton || pose == null) {
            super.renderToBuffer(stack, out, packedLight, overlay, color);
            return;
        }
        var base = stack.last();
        int ember = FastColor.ARGB32.multiply(color, 0xffff0000 | ((int)(85f+170f*heat)<<8) | (int)(68f+187f*heat));
        int chest = (packedLight & 0xffff0000) | Math.max(packedLight & 65535, Math.round(15f*heat)*16);
        for (int i = 0; i < pose.mesh.bones.length; i++) {
            var b = pose.mesh.bones[i];
            if (b.flags().length == 0) continue;
            position.set(base.pose()).mul(pose.transforms[i]);
            normal.set(base.normal()).mul(rotation.set(pose.transforms[i]));
            float[] a = b.rest(), d = b.spread(), uv = b.uv();
            float mix = a == d ? 0 : spread;
            boolean flexible = pose.flightPose.bends(i);
            boolean saddle = pose.flightPose.mounted() && (pose.joints[i].kind() == DragonStagePose.Kind.CHEST
                    || pose.joints[i].kind() == DragonStagePose.Kind.NECK || pose.joints[i].kind() == DragonStagePose.Kind.PELVIS);
            for (int f = 0; f < b.flags().length; f++) {
                int flag = b.flags()[f], kind = flag & 7, plate = armor[flag>>3];
                boolean closed = kind == 1 && !eyes;
                int light = kind == 1 && eyes ? 0xf000f0 : kind == 2 ? chest : packedLight;
                int tint = plate != 0 ? FastColor.ARGB32.multiply(color, plate) : kind == 2 ? ember : color;
                int j = f * DragonStageMesh.STRIDE;
                float nx = blend(a,d,j++,mix), ny = blend(a,d,j++,mix), nz = blend(a,d,j++,mix);
                direction.set(nx,ny,nz);
                if (flexible) pose.flightPose.flexNormal(i, f, direction);
                normal.transform(direction);
                float n2 = direction.lengthSquared();
                if (n2 < 1.e-9f) direction.set(0,1,0);
                else if (n2 < .999f || n2 > 1.001f) direction.mul(Mth.invSqrt(n2));
                for (int v = 0; v < 4; v++) {
                    float x = blend(a,d,j++,mix), y = blend(a,d,j++,mix), z = blend(a,d,j++,mix);
                    if (saddle) y=pose.flightPose.deckY(x,y,z);
                    point.set(x,y,z);
                    if (flexible) pose.flightPose.flex(i, f*4+v, point);
                    position.transformPosition(point);
                    float u = uv[8*f+v*2], w = uv[8*f+v*2+1];
                    if (plate != 0) { u = .875f + u % .125f; w = .875f + w % .125f; }
                    else if (closed) { u = .571f; w = .321f; }
                    out.addVertex(point.x,point.y,point.z,tint,u,w,overlay,light,direction.x,direction.y,direction.z);
                }
            }
        }
    }

    private static float blend(float[] from, float[] to, int i, float weight) {
        return weight == 0f ? from[i] : Mth.lerp(weight,from[i],to[i]);
    }
}
