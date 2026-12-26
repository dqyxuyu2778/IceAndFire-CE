package com.iafenvoy.iceandfire.entity;

import com.iafenvoy.iceandfire.api.DragonBreathReceiver;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonUtils;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager;
import com.iafenvoy.iceandfire.event.DragonFireDamageWorldEvent;
import com.iafenvoy.iceandfire.item.block.entity.DragonForgeInputBlockEntity;
import com.iafenvoy.iceandfire.network.payload.DragonCast;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.ArrayList;
import java.util.List;

/** Native breath controls and native charge entities, with specialised contact behaviour. */
public final class DragonSpectra {
    public static final int NONE=0, STAR=1, RADIUM=2, ABYSS=3;
    private record Field(Vec3 point,long start,int stage,int kind) {}
    private final List<Field> fields=new ArrayList<>();
    private long lastBeam=Long.MIN_VALUE;
    private final int kind;
    private DragonSpectra(int kind){this.kind=kind;}
    public static int kind(String species) {
        return switch(species) {
            case "stardust" -> STAR;
            case "radium" -> RADIUM;
            case "abyss" -> ABYSS;
            default -> NONE;
        };
    }
    static DragonSpectra of(String species){
        int k=kind(species);
        return k==NONE?null:new DragonSpectra(k);
    }

    public boolean applies(DragonBaseEntity d){return kind!=ABYSS || d.getDragonStage()==5;}

    public boolean stream(DragonBaseEntity d,Vec3 aim) {
        if(!applies(d))return false;
        if(!(d.level() instanceof ServerLevel level))return true;
        if(!Double.isFinite(aim.lengthSqr()))return true;
        long now=level.getGameTime();
        if(lastBeam==now)return true;
        // A machine requesting breath has priority over a simultaneous AI shot.
        if(d.burningTarget!=null && !d.burningTarget.equals(BlockPos.containing(aim)))return true;
        lastBeam=now;
        d.getNavigation().stop();
        d.burnParticleX=aim.x;d.burnParticleY=aim.y;d.burnParticleZ=aim.z;
        Vec3 head=d.getHeadPosition();
        if(head.distanceToSqr(aim)<.001)return true;
        var focus=d.burningTarget;
        boolean automatic=focus!=null && focus.equals(BlockPos.containing(aim)) && level.isLoaded(focus);
        var contact=level.clip(new ClipContext(head,aim,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,d));
        boolean stopped=contact.getType()!=HitResult.Type.MISS;
        if(automatic && stopped && !focus.equals(contact.getBlockPos()))return true;
        Vec3 end=stopped?contact.getLocation():aim;
        BlockPos block=automatic?focus:(stopped?contact.getBlockPos():BlockPos.containing(end));
        if(!level.isLoaded(block))return true;
        float fraction=Math.min(1f,d.burnProgress/40f);
        Vec3 point=head.lerp(end,fraction);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(d,new DragonCast(d.getId(),kind,d.getDragonStage(),DragonCast.BEAM,point));
        if(fraction<1)return true;
        var target=level.getBlockEntity(block);
        if(automatic || target instanceof DragonBreathReceiver || target instanceof DragonForgeInputBlockEntity) {
            // Keep the native exposed-face and species checks. Never create a new field at machinery.
            if (target instanceof DragonForgeInputBlockEntity forge) {
                if (forge.isAssembled() && forge.breathPoint(d)!=null && allowed(d,point)) forge.onHitWithFlame(d);
            } else if (target instanceof DragonBreathReceiver receiver && receiver.wantsBreath(d)
                       && (automatic ? DragonBreathReceiver.reachable(level,block,d) : DragonBreathReceiver.exposed(level,block,d))
                       && allowed(d,point)) receiver.onBreathContact(d);
            return true;
        }
        if(kind==ABYSS) {
            IafDragonDestructionManager.destroyAreaBreath(level,block,d);
        } else if(now%(kind==STAR?5:10)==0 && allowed(d,point)) {
            int age=d.getDragonStage();
            float amount=baseDamage(kind)*age;
            // Star ribbons pierce along the beam, decay bursts pulse around the endpoint.
            if(kind==STAR) {
                var box=new AABB(head,point).inflate(.6+age*.3);
                for(var mob:level.getEntitiesOfClass(LivingEntity.class,box,e->enemy(d,e))) {
                    if(mob.getBoundingBox().inflate(.44+.22*age).clip(head,point).isPresent() || mob.distanceToSqr(point)<2.25)
                        mob.hurt(source(d,kind),amount);
                }
            } else pulse(d,point,1.6+age*.65,amount,kind);
        }
        return true;
    }

    private static boolean allowed(DragonBaseEntity dragon, Vec3 p) {
        BlockPos b=BlockPos.containing(p);
        return !NeoForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon,b.getX(),b.getY(),b.getZ())).isCanceled();
    }
    private static boolean enemy(DragonBaseEntity d,LivingEntity e) {
        return e!=d && e.isAlive() && e!=d.getOwner() && !d.hasPassenger(e) && !d.isPart(e)
                && !d.isAlliedTo(e) && !DragonUtils.onSameTeam(d,e);
    }
    private static float baseDamage(int kind) {
        var cfg=IafCommonConfig.INSTANCE.dragon;
        return (kind==STAR?cfg.attackDamageIce:cfg.attackDamageLightning).getValue().floatValue();
    }
    private static DamageSource source(DragonBaseEntity d,int kind){
        var owner=d.getRidingPlayer();
        if(kind==STAR)return owner==null?IafDamageTypes.causeDragonIceDamage(d):IafDamageTypes.causeIndirectDragonIceDamage(d,owner);
        return owner==null?IafDamageTypes.causeDragonLightningDamage(d):IafDamageTypes.causeIndirectDragonLightningDamage(d,owner);
    }
    private static void pulse(DragonBaseEntity d,Vec3 origin,double radius,float amount,int kind) {
        var level=d.level(); var source=source(d,kind);
        for(var mob:level.getEntitiesOfClass(LivingEntity.class,new AABB(origin,origin).inflate(radius),e->enemy(d,e))) {
            if(mob.getBoundingBox().distanceToSqr(origin)>radius*radius)continue;
            Vec3 to=mob.getBoundingBox().getCenter();
            var ray=level.clip(new ClipContext(origin.lerp(to,.016),to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,d));
            if(ray.getType()==HitResult.Type.MISS)mob.hurt(source,amount);
        }
    }

    /** Called once after the original friendly-fire filters, also for direct airborne impacts. */
    boolean detonate(DragonBaseEntity d,HitResult hit) {
        if(!applies(d)||!(d.level() instanceof ServerLevel level))return false;
        Vec3 center=hit.getLocation();
        if(!level.isLoaded(BlockPos.containing(center)))return true;
        int stage=d.getDragonStage();
        boolean air=hit.getType()!=HitResult.Type.BLOCK &&
                level.clip(new ClipContext(center,center.add(0,-4.0,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,d)).getType()==HitResult.Type.MISS;
        if(kind!=ABYSS&&!allowed(d,center))return true;
        PacketDistributor.sendToPlayersNear(level,null,center.x,center.y,center.z,stage==5?174:91,
                new DragonCast(d.getId(),kind,stage,air?DragonCast.SKY:DragonCast.LAND,center));
        if(kind==ABYSS)return false; // fire impact, ignition, block protection and damage remain native
        if(fields.size()>=4)fields.removeFirst();
        fields.add(new Field(center,level.getGameTime(),stage,kind));
        return true;
    }
    void tick(DragonBaseEntity d) {
        if(fields.isEmpty() || !(d.level() instanceof ServerLevel world))return;
        if(d.isModelDead() || !d.isAlive()){fields.clear();return;}
        for(int i=fields.size()-1;i>=0;i--) {
            var field=fields.get(i); long t=world.getGameTime()-field.start;
            int stage=field.stage;
            boolean ultimate=stage==5;
            if(t<0 || t>(kind==STAR?(ultimate?58:24):(ultimate?102:62)) || !world.isLoaded(BlockPos.containing(field.point))) {
                fields.remove(i);continue;
            }
            float dmg=2f*Math.max(1,stage-1);
            if(t==3) pulse(d,field.point,ultimate?12:2+stage,dmg,kind);
            if(kind==RADIUM && t>=15 && t%15==0) {
                pulse(d,field.point,ultimate?10:1.5+stage,dmg*.5f*(1-t/150f),kind);
            } else if(kind==STAR && t>=12 && (t-12)%8==0) {
                int n=(int)((t-12)/8);
                double a=n*2.39996;
                double r=(ultimate?4.6:1.5)+.64*n;
                pulse(d,field.point.add(r*Math.cos(a),.45,r*Math.sin(a)),ultimate?4:2.7,dmg*.6f,kind);
            }
        }
    }
}
