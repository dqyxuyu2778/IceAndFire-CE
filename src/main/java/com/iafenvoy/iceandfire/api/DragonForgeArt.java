package com.iafenvoy.iceandfire.api;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;

/** Low-priority defaults for scripted dragons. The common UI chrome, slot masks, timing
 * and button hit areas stay native. More specific resource packs override each PNG. */
public final class DragonForgeArt {
    private DragonForgeArt() {}

    public static byte[] forMachine(byte[] source, DragonDefinition dragon, boolean breathSprite) {
        return palette(source, dragon, false, breathSprite);
    }

    static byte[] palette(byte[] source, DragonDefinition dragon, boolean gui) {
        return palette(source, dragon, gui, false);
    }

    private static byte[] palette(byte[] source, DragonDefinition dragon, boolean gui, boolean breathSprite) {
        int body = dragon.tint(), breath = dragon.breath().hasColor() ? dragon.breath().color() : body;
        try (var in = new ByteArrayInputStream(source); var bytes = new ByteArrayOutputStream()) {
            var ref = ImageIO.read(in);
            if (ref == null) throw new IOException("Invalid dragonforge atlas");
            var out = new BufferedImage(ref.getWidth(),ref.getHeight(),BufferedImage.TYPE_INT_ARGB);
            for (int y=0; y<ref.getHeight(); y++) for (int x=0; x<ref.getWidth(); x++) {
                int c=ref.getRGB(x,y), r=(c>>16)&255, g=(c>>8)&255, b=c&255;
                int lo=Math.min(r, Math.min(g,b)), hi=Math.max(r,Math.max(g,b));
                boolean metal = x>=55 && x<91 && y>=176 && y<194;
                if (c>>>24 != 0 && (!gui || y>=166 && x<100 && !metal && hi-lo>14)) {
                    // Separate dragon and breath ramps without touching the neutral elements.
                    int key = breathSprite || (gui && x >= 34) ? breath : body;
                    float light = (hi + lo) / 510f;
                    float chroma = gui ? .89f : .42f + (hi-lo)/510f;
                    c = (c&0xff000000) | (tint(key>>16&255,light,chroma)<<16)
                            | (tint(key>>8&255,light,chroma)<<8) | tint(key&255,light,chroma);
                }
                out.setRGB(x,y,c);
            }
            if (!ImageIO.write(out,"png",bytes)) throw new IOException("Missing PNG support");
            return bytes.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to generate dragonforge art for "+dragon.id(),ex);
        }
    }

    private static int tint(int channel, float light, float saturation) {
        float ink = saturation * channel + (1f-saturation)*126;
        return Math.round(light<.5f ? ink*light*2f : ink+(255f-ink)*(light*2f-1f));
    }
}
