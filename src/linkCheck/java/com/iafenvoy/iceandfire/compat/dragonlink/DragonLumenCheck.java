package com.iafenvoy.iceandfire.compat.dragonlink;

import hellfirepvp.astralsorcery.common.util.VectorUtil;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/** Run against the built jar and the installed Astral version, without a client or a level. */
public final class DragonLumenCheck {
    private static void check(boolean ok, String detail) {
        if (!ok) throw new AssertionError(detail);
    }

    public static void main(String[] args) throws Exception {
        var lumen = new DragonLumen();
        var colors = new HashSet<Integer>();
        for (int t = 0; t < 80; t++) {
            var tint = lumen.getColor(t);
            check(tint.getAlpha() == 255, "opacity");
            check(tint == lumen.getColor(t - 80) && tint == lumen.getColor(t + 80), "cycle/cache");
            colors.add(tint.getColor());
        }
        check(colors.size() >= 72, "colour ramp");
        check(lumen.getColor(0).getColor() == 0xFFAC2330, "ember");
        check(lumen.getColor(20).getColor() == 0xFFE96E4D, "old dragon colour");
        check(lumen.getColor(40).getColor() == 0xFFFFD977, "gold");

        check(DragonLumenFx.count(0, false) == 0 && DragonLumenFx.count(1, true) == 0, "empty path");
        check(DragonLumenFx.count(1000, false) == 16 && DragonLumenFx.count(1000, true) == 8, "bounds");
        var start = new Vector3(0, 2, 0);
        var bend = new Vector3(0, 10, 0);
        var end = new Vector3(8, 10, -3);
        check(DragonLumenFx.sample(List.of(start, start), 0, 0, 0) == null, "zero length");
        var path = new ArrayList<>(VectorUtil.iteratePoints(start, bend, 0.35F));
        path.addAll(VectorUtil.iteratePoints(bend, end, 0.35F));
        for (int i = 0; i < path.size(); i++) {
            var f = DragonLumenFx.sample(path, i, i, i);
            check(f != null && Double.isFinite(f.velocity().lengthSqr()), "motion at " + i);
            check(f.size() > 0.1F && f.size() < 0.18F, "scale size at " + i);
            var radius = f.pos().distanceTo(path.get(i).toVector3d());
            check(radius >= 0.1999 && radius <= 0.3001, "radius at " + i);
        }
        for (int size = 2; size <= 1024; size++) {
            int prev = -1;
            int count = DragonLumenFx.count(size, false);
            for (int i = 0; i < count; i++) {
                int idx = DragonLumenFx.sampleIndex(i, count, size);
                check(idx > prev && idx < size, "ordered emission");
                prev = idx;
            }
        }
        verifyTransferHook();
        System.out.println("Dragon lumen: " + colors.size() + " colours / 80 ticks, path and Astral hook OK");
    }

    // Guard the two MixinExtras local captures against changes in Astral's transfer scheduler.
    private static void verifyTransferHook() throws Exception {
        var node = new ClassNode();
        try (var in = DragonLumenCheck.class.getResourceAsStream(
                "/hellfirepvp/astralsorcery/common/visual/type/LumenTransferEffect.class")) {
            new ClassReader(in).accept(node, 0);
        }
        var method = node.methods.stream().filter(m -> "playEffect".equals(m.name) &&
                "(Lnet/minecraft/util/RandomSource;)V".equals(m.desc)).findFirst().orElseThrow();
        var tail = method.instructions.getLast();
        while (tail.getOpcode() != Opcodes.RETURN) tail = tail.getPrevious();
        int at = method.instructions.indexOf(tail);
        var live = method.localVariables.stream().filter(v -> method.instructions.indexOf(v.start) <= at
                && at < method.instructions.indexOf(v.end)).sorted(Comparator.comparingInt(v -> v.index)).toList();
        check(live.stream().filter(v -> "Ljava/util/List;".equals(v.desc)).map(v -> v.name)
                .toList().equals(List.of("pointPath")), "Astral path local");
        check("pointsPerTick".equals(live.stream().filter(v -> "I".equals(v.desc)).toList().get(2).name),
                "Astral clock local");
    }
}
