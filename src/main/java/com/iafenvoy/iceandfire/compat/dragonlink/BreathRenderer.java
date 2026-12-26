package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.client.*;
import appeng.client.gui.style.Blitter;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public final class BreathRenderer implements AEKeyRenderHandler<BreathKey> {
    static void install(IEventBus bus) {
        bus.addListener(BreathRenderer::setup);
        NeoForge.EVENT_BUS.addListener(ForgeProviderScreen::opening);
    }

    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            AEKeyRendering.register(BreathKey.TYPE,BreathKey.class,new BreathRenderer());
            DragonAe.CELLS.forEach((size,item) -> StorageCellModels.registerModel(item.get(),
                    ResourceLocation.fromNamespaceAndPath("ae2","block/drive/cells/" + size + "k_fluid_cell")));
        });
    }

    // Read the current atlas at draw time. Do not pin stale atlas sprites through resource reloads.
    static TextureAtlasSprite sprite(BreathKey key) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(key.sprite);
    }
    @Override public net.minecraft.network.chat.Component getDisplayName(BreathKey key) { return key.getDisplayName(); }
    @Override public void drawInGui(Minecraft mc, GuiGraphics gui, int x, int y, BreathKey key) {
        // Opaque 16x16 atlas tiles, as used by Ars Énergistique, Applied Botanical Machinery and AppliedFlux.
        // Stack size, units and tooltip belong to AE2, including when embedded in a processing pattern.
        Blitter.sprite(sprite(key)).blending(false).dest(x,y,16,16).blit(gui);
    }
    @Override public void drawOnBlockFace(PoseStack stack, MultiBufferSource buffer, BreathKey key,
                                          float size, int light, Level level) {
        var s = sprite(key);
        var pose = stack.last();
        var out = buffer.getBuffer(RenderType.solid());
        float r = (size - .05f) * .5f;
        vertex(out,pose,-r,-r,s.getU0(),s.getV1(),light);
        vertex(out,pose, r,-r,s.getU1(),s.getV1(),light);
        vertex(out,pose, r, r,s.getU1(),s.getV0(),light);
        vertex(out,pose,-r, r,s.getU0(),s.getV0(),light);
    }
    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v, int light) {
        out.addVertex(pose.pose(),x,y,.01f).setColor(-1).setUv(u,v).setLight(light).setNormal(pose,0,0,1);
    }
}
