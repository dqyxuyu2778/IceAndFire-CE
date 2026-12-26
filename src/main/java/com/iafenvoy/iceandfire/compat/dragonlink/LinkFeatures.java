package com.iafenvoy.iceandfire.compat.dragonlink;

import net.neoforged.fml.ModList;
import java.util.function.Predicate;

/** Presence checks must not resolve classes from any of the optional mods. */
record LinkFeatures(boolean ae, boolean nest, boolean astral, boolean thaumaturge) {
    LinkFeatures {
        if (nest && !ae) throw new IllegalArgumentException("The ME dragon nest requires AE2");
    }

    static LinkFeatures detect(Predicate<String> loaded) {
        boolean ae = loaded.test("ae2");
        return new LinkFeatures(ae, ae && loaded.test("ldlib2"),
                loaded.test("astralsorcery"), loaded.test("thaumaturge"));
    }

    static LinkFeatures detect() {
        return detect(ModList.get()::isLoaded);
    }
}
