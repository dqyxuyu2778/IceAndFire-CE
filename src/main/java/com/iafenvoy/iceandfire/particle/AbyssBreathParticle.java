package com.iafenvoy.iceandfire.particle;

import com.iafenvoy.iceandfire.api.DragonBreathStyle;
import com.iafenvoy.iceandfire.render.model.AbyssMuzzle;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/** A compact, depth-tested broken flame and its embers share the native particle sheet. */
public final class AbyssBreathParticle extends TextureSheetParticle {
    private static SpriteSet atlas;
    private final AbyssJet jet;
    private boolean fringe;
    private final SpriteSet sprites;

    public static boolean enabled(String species) {
        return "abyss".equals(species) && "iceandfire:abyss_ember".equals(DragonBreathStyle.forSpecies(species).particle());
    }
    public static ParticleProvider<SimpleParticleType> factory(SpriteSet sprites) {
        atlas=sprites;
        return (option,world,x,y,z,vx,vy,vz) -> new AbyssBreathParticle(world,new Vec3(x,y,z),
                new Vec3(x+vx,y+vy,z+vz),1f,true,sprites);
    }
    static Particle create(DragonFlameParticleType type, ClientLevel world, double x, double y, double z,
                           double vx, double vy, double vz, SpriteSet original) {
        if (atlas==null || !enabled(type.getSpecies())) return new DragonFlameParticle(type,world,x,y,z,vx,vy,vz,original);
        Vec3 from = new Vec3(x,y,z);
        boolean trail = vx*vx+vy*vy+vz*vz < .000001;
        Vec3 end=from.add(vx,vy,vz);
        Vec3 muzzle=trail?null:AbyssMuzzle.sample(world,from,end,type.getScale());
        var particle=new AbyssBreathParticle(world,muzzle==null?from:muzzle,end,type.getScale(),trail,atlas);
        particle.fringe=muzzle!=null && !particle.jet.cinder;
        return particle;
    }
    private AbyssBreathParticle(ClientLevel world, Vec3 from, Vec3 end, float size, boolean trail, SpriteSet sprites) {
        super(world,from.x,from.y,from.z);
        this.sprites=sprites;
        this.jet=new AbyssJet(from,end,size,trail || random.nextFloat()<.51f,random.nextFloat()*Mth.TWO_PI,random.nextFloat());
        this.lifetime=jet.ticks;
        this.hasPhysics=false;
        this.quadSize=jet.width(0);
        this.setSprite(sprites.get(jet.sprite(0),7));
    }
    @Override public void tick() {
        xo=x; yo=y; zo=z;
        if (++age>=lifetime) { remove(); return; }
        Vec3 p=jet.at(age);
        setPos(p.x,p.y,p.z);
        BlockPos location = BlockPos.containing(p);
        if (level.getBlockState(location).isSolidRender(level,location)) { remove(); return; }
        quadSize=jet.width(age);
        setSprite(sprites.get(jet.sprite(age),7));
    }
    @Override public @NotNull ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(float partial) {
        return new net.minecraft.world.phys.AABB(xo,yo,zo,x,y,z).inflate(quadSize*2.3);
    }
    @Override public int getLightColor(float partial) { return LightTexture.FULL_BRIGHT; }
    @Override public void render(@NotNull VertexConsumer out,@NotNull Camera camera,float partial) {
        Vec3 view = camera.getPosition();
        float px=(float)(Mth.lerp(partial,xo,x)-view.x), py=(float)(Mth.lerp(partial,yo,y)-view.y),
                pz=(float)(Mth.lerp(partial,zo,z)-view.z);
        float frame=Math.max(0,age-1+partial);
        Vector3f normal=camera.getLookVector();
        Vector3f axis=jet.direction().toVector3f();
        if (jet.cinder && age>0) axis.set((float)(x-xo),(float)(y-yo),(float)(z-zo));
        axis.fma(-axis.dot(normal), normal);
        if (axis.lengthSquared()<.00001f) axis.set(camera.getLeftVector());
        axis.normalize();
        Vector3f side=axis.cross(normal,new Vector3f()).normalize(jet.width(frame)*(fringe?.117f:1f));
        axis.mul(jet.length(frame)*(fringe?.345f:1f));
        int opacity=Math.round(jet.alpha(frame)*(fringe?.55f:1f));
        vertex(out,px,py,pz,axis,side,opacity, -1,-1,getU0(),getV1());
        vertex(out,px,py,pz,axis,side,opacity,  1,-1,getU1(),getV1());
        vertex(out,px,py,pz,axis,side,opacity,  1, 1,getU1(),getV0());
        vertex(out,px,py,pz,axis,side,opacity, -1, 1,getU0(),getV0());
    }
    private static void vertex(VertexConsumer o,float x,float y,float z,Vector3f axis,Vector3f side,int opacity,int a,int b,float u,float v) {
        o.addVertex(x+a*axis.x+b*side.x,y+a*axis.y+b*side.y,z+a*axis.z+b*side.z)
                .setUv(u,v).setColor(255,255,255,opacity).setLight(LightTexture.FULL_BRIGHT);
    }
}
