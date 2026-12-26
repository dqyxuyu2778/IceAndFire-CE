package com.iafenvoy.iceandfire.compat.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix4fc;

/** MC 1.21.1 scissors use GUI screen coordinates, independently of the current pose.
 * Both callers enter with a translated, axis-aligned GUI pose, before any 3-D rotations. */
public final class LocalClip {
    private LocalClip() {}

    public static ScreenRectangle bounds(Matrix4fc pose, int left, int top, int right, int bottom) {
        float x0 = pose.m30() + left * pose.m00(), x1 = pose.m30() + right * pose.m00();
        float y0 = pose.m31() + top * pose.m11(), y1 = pose.m31() + bottom * pose.m11();
        int x = (int)Math.floor(Math.min(x0,x1)), y = (int)Math.floor(Math.min(y0,y1));
        int endX = (int)Math.ceil(Math.max(x0,x1)), endY = (int)Math.ceil(Math.max(y0,y1));
        return new ScreenRectangle(x,y,endX-x,endY-y);
    }

    public static void push(GuiGraphics graphics, int left, int top, int right, int bottom) {
        var rect = bounds(graphics.pose().last().pose(),left,top,right,bottom);
        graphics.enableScissor(rect.left(),rect.top(),rect.right(),rect.bottom());
    }
}
