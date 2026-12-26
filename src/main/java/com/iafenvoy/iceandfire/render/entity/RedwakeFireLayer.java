package com.iafenvoy.iceandfire.render.entity;

import com.iafenvoy.iceandfire.IceAndFire;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.lwjgl.opengl.GL11;

/** No scene copy, texture sheet or post-process. Only the opaque heart can
 * write depth. Everything, including the filaments, obeys scene depth. */
@EventBusSubscriber(modid=IceAndFire.MOD_ID, value=Dist.CLIENT)
public final class RedwakeFireLayer extends RenderType {
    private static ShaderInstance shader;
    private static final TransparencyStateShard EMBERS = new TransparencyStateShard("redwake_embers", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_ONE,GL11.GL_ONE_MINUS_SRC_ALPHA);
    }, () -> {
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    });
    private static final RenderType HEART=layer(true), FLAME=layer(false);

    private RedwakeFireLayer(String name, VertexFormat format, VertexFormat.Mode mode, int size,
                             boolean breaking, boolean sort, Runnable start, Runnable end) {
        super(name,format,mode,size,breaking,sort,start,end);
    }

    @SubscribeEvent public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(IceAndFire.MOD_ID,"redwake_fire"),
                DefaultVertexFormat.POSITION_TEX_COLOR), value -> shader=value);
    }
    static boolean ready() { return shader!=null; }

    private static RenderType layer(boolean mask) {
        return create(mask ? "iceandfire_redwake_shadow":"iceandfire_redwake_fire",
                DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,8192,false,false,
                CompositeState.builder().setShaderState(new ShaderStateShard(() -> shader))
                        .setTransparencyState(mask ? NO_TRANSPARENCY : EMBERS)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(mask ? DEPTH_WRITE : COLOR_WRITE)
                        .setCullState(NO_CULL).createCompositeState(false));
    }
    static RedwakeEffects.FlameSink pass(PoseStack pose, MultiBufferSource buffers, boolean mask) {
        var out=buffers.getBuffer(mask?HEART:FLAME);
        var p=pose.last();
        return (x,y,z,u,v,color) -> out.addVertex(p,x,y,z).setUv(u,v).setColor(color);
    }
}
