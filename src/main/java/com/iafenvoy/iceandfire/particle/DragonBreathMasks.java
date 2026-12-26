package com.iafenvoy.iceandfire.particle;

import com.iafenvoy.iceandfire.api.DragonDefinition;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/** Neutral copies for vertex tinting. The original sprites and their alpha are untouched. */
public final class DragonBreathMasks {
    private DragonBreathMasks() {}

    // Only built-in assets are cached. A higher-priority pack can replace any generated mask.
    private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();

    public static void add(Collection<DragonDefinition> definitions, BiConsumer<String, byte[]> output) {
        var bases = new HashSet<String>();
        for (var definition : definitions) {
            if (!definition.breath().hasColor() || !bases.add(definition.base())) continue;
            switch (definition.base()) {
                case "fire" -> addMask("particle/dragon_flame", output);
                case "ice" -> {
                    addMask("particle/dragon_frost_0", output);
                    addMask("particle/dragon_frost_1", output);
                }
                case "lightning" -> {
                    addMask("entity/lightningdragon/charge", output);
                    addMask("entity/lightningdragon/charge_core", output);
                }
            }
        }
    }

    private static void addMask(String texture, BiConsumer<String, byte[]> output) {
        output.accept("textures/" + texture + "_tint.png", CACHE.computeIfAbsent(texture, DragonBreathMasks::mask));
    }

    private static byte[] mask(String texture) {
        String path = "/assets/iceandfire/textures/" + texture + ".png";
        try (var stream = DragonBreathMasks.class.getResourceAsStream(path)) {
            if (stream == null) throw new FileNotFoundException(path);
            var original = ImageIO.read(stream);
            if (original == null) throw new IOException("Invalid texture " + path);
            var image = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = original.getRGB(x, y);
                    int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
                    // Keep the luminous edges of saturated flames as well as their interior contrast.
                    int luma = (54 * r + 183 * g + 19 * b) >> 8;
                    int light = (luma + Math.max(r, Math.max(g, b)) + 1) >> 1;
                    image.setRGB(x, y, (argb & 0xff000000) | light * 0x010101);
                }
            }
            var result = new ByteArrayOutputStream();
            if (!ImageIO.write(image, "png", result)) throw new IOException("No PNG writer available");
            return result.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create dragon breath mask " + path, e);
        }
    }
}
