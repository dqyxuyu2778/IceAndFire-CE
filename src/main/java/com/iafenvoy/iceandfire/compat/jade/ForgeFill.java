package com.iafenvoy.iceandfire.compat.jade;
import net.minecraft.client.Minecraft;
import com.iafenvoy.iceandfire.compat.client.LocalClip;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.IDisplayHelper;
public final class ForgeFill extends Element {
    private final ResourceLocation texture;
    public ForgeFill(ResourceLocation texture) { this.texture = texture; }
    @Override public Vec2 getSize() { return new Vec2(16,16); }
    @Override public void render(GuiGraphics g, float left, float top, float width, float height) {
        int x=Math.round(left), y=Math.round(top), w=Math.round(width), h=Math.round(height);
        if(w<=0 || h<=0) return;
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        if(sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
            g.fill(x,y,x+w,y+h,0xff426078);
            return;
        }
        float tint = .68F;
        float alpha = IDisplayHelper.get().opacity();
        LocalClip.push(g, x,y,x+w,y+h);
        try {
            for(int dy=0;dy<h;dy+=16) for(int dx=0;dx<w;dx+=16)
                g.blit(x+dx,y+dy,0,16,16,sprite,tint,tint,tint,alpha);
        } finally {g.disableScissor();}
    }
}
