package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.client.AEKeyRendering;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class NetworkPanel implements IGuiTexture {
    private final NetworkUI view;
    private final ResourceLocation panel;
    private static final int DARK=0xff373849, SOFT=0xff575969;
    NetworkPanel(NetworkUI view) {
        this.view=view;
        panel=DragonLink.id("textures/gui/dragon_nest.png");
    }
    private static String tr(String name) { return Component.translatable("gui.iceandfire."+name).getString(); }
    private static void label(GuiGraphics g,Font f,String value,int x,int y,int width,int color,int align) {
        if (value.isBlank()) return;
        int length=f.width(value);
        float scale=Math.min(1f,width/(float)Math.max(1,length));
        g.pose().pushPose();
        g.pose().translate(x-align*(length*scale)*.5f,y,0);
        g.pose().scale(scale,scale,1);
        g.drawString(f,value,0,0,color,false);
        g.pose().popPose();
    }
    @Override public void draw(GuiGraphics g,float mouseX,float mouseY,float x,float y,float w,float h,float frame) {
        Minecraft mc=Minecraft.getInstance();
        Font font=mc.font;
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(w/176,h/182,1);
        g.blit(panel,0,0,0,0,176,182,176,182);
        g.fill(161,9,166,14,view.online?0xff69dd99:0xffcf695b);
        label(g,font,tr("nest"),8,7,68,DARK,0);
        label(g,font,Component.translatable("container.inventory").getString(),8,85,158,DARK,0);
        var key=BreathKey.of(view.dragon);
        int rate=view.online ? view.rate : 0;
        label(g,font,tr(view.online?"online":"offline"),154,7,73,SOFT,2);
        if (key!=null) {
            String name=Component.translatable("entity.iceandfire."+key.dragon.dragonId()).getString();
            label(g,font,name,32,64,53,DARK,1);
            String numeral=new String[]{"","I","II","III","IV","V"}[Math.clamp(view.stage,0,5)];
            label(g,font,tr("stage")+" "+numeral,103,20,62,SOFT,0);
            for(int i=0;i<view.stage && i<5;i++) {
                g.fill(105+12*i,33,113+12*i,37,0xff436fa4);
                g.fill(105+12*i,33,113+12*i,35,0xff78dbf8);
            }
            AEKeyRendering.drawInGui(mc,g,104,44,key);
        }
        label(g,font,rate+" mB/t",125,48,44,DARK,0);
        label(g,font,rate*16+" AE/t",114,66,54,DARK,0);
        g.pose().popPose();
    }
}
