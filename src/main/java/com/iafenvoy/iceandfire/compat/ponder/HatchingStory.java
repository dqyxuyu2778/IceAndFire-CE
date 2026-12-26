package com.iafenvoy.iceandfire.compat.ponder;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.item.block.entity.EggInIceBlockEntity;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

final class HatchingStory {
    private HatchingStory() {}
    private static final BlockPos CENTER=new BlockPos(3,1,3);

    static void register(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        for (var name:List.of("fire","ice","lightning","abyss","stardust","radium")) {
            var type=IafRegistries.DRAGON_TYPE.get(IceAndFire.id(name));
            if (type==null) continue;
            for (var color:type.colors()) {
                helper.forComponents(BuiltInRegistries.ITEM.getKey(color.getEggItem()))
                        .addStoryBoard(IceAndFire.id("incubation_"+name),(scene,util)->show(scene,util,color));
            }
        }
    }
    private static void describe(SceneBuilder scene,String text,int duration) {
        scene.overlay().showText(duration).text(text).attachKeyFrame().placeNearTarget()
                .pointAt(Vec3.atCenterOf(CENTER));
    }
    private static void show(SceneBuilder scene,SceneBuildingUtil util,DragonColor color) {
        var species=color.getType();
        var name=species.name();
        boolean ice=name.equals("ice");
        var id="incubation_"+name;
        scene.title(id,"Hatching "+name+" dragons");
        scene.configureBasePlate(0,0,7);
        scene.removeShadow();
        scene.world().showSection(util.select().layer(0),Direction.UP);
        scene.idle(8);
        var egg=scene.world().createEntity(level -> HatchModels.egg(level,color));
        describe(scene,"Place the egg on level ground.",32);
        scene.idle(35);
        scene.world().showSection(util.select().position(CENTER),Direction.DOWN);
        var fx=scene.effects();
        var center=Vec3.atCenterOf(CENTER);
        if (name.equals("fire")||name.equals("abyss")) {
            scene.world().setBlock(CENTER,Blocks.FIRE.defaultBlockState(),false);
            fx.emitParticles(center,fx.particleEmitterWithinBlockSpace(ParticleTypes.FLAME,new Vec3(0,.04,0)),.4f,65);
        } else if(ice) {
            scene.world().setBlock(CENTER,Blocks.WATER.defaultBlockState(),false);
            fx.emitParticles(center,fx.particleEmitterWithinBlockSpace(ParticleTypes.BUBBLE,Vec3.ZERO),.8f,28);
        } else if (name.equals("lightning")) {
            for (int dx=-1;dx<=1;dx++)
                fx.emitParticles(center.add(dx,3.1,0),fx.particleEmitterWithinBlockSpace(ParticleTypes.RAIN,new Vec3(0,-.62,0)),1.4f,64);
        } else {
            var particle=name.equals("radium")?ParticleTypes.HAPPY_VILLAGER:ParticleTypes.END_ROD;
            fx.emitParticles(center,fx.particleEmitterWithinBlockSpace(particle,new Vec3(0,.04,0)),.7f,64);
        }
        describe(scene,"Provide the correct hatching condition.",33);
        scene.idle(35);
        if(ice){
            scene.world().modifyEntity(egg,Entity::discard);
            scene.world().setBlock(CENTER,IafBlocks.EGG_IN_ICE.get().defaultBlockState(),false);
            scene.world().modifyBlockEntity(CENTER,EggInIceBlockEntity.class,e -> e.type=color);
        } else {
            scene.world().modifyEntity(egg,e->((com.iafenvoy.iceandfire.entity.DragonEggEntity)e).setLocationValid(true));
        }
        describe(scene,"Let the egg incubate.",37);
        scene.idle(40);
        if(!ice)scene.world().modifyEntity(egg,Entity::discard);
        scene.world().setBlock(CENTER,Blocks.AIR.defaultBlockState(),true);
        fx.indicateSuccess(CENTER);
        scene.world().createEntity(level -> HatchModels.baby(level,color));
        scene.idle(5);
        describe(scene,"A hatchling emerges.",38);
        scene.idle(42);
        scene.markAsFinished();
    }
}
