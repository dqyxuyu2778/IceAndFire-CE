package com.iafenvoy.iceandfire.compat.dragonlink;

import java.util.*;
import java.util.function.*;

/** The planner and the handoff share this decision. The validator cannot mutate AE's counters. */
final class ExactBatch {
    private ExactBatch() {}

    static <T> void add(Map<T,Long> counts, T key, long count) {
        if (key == null || count <= 0) throw new IllegalArgumentException("Non-positive stack or missing resource");
        counts.merge(key, count, Math::addExact);
    }

    static <T> boolean accepts(String assembled, String recipe, boolean installed, boolean busy,
                               boolean connected, Map<T,Long> expected, Map<T,Long> encoded,
                               Map<T,Long> offered, Map<T,Long> outputs, Map<T,Long> advertised) {
        return !busy && connected && installed && assembled != null && assembled.equals(recipe)
                && !expected.isEmpty() && !outputs.isEmpty()
                && expected.values().stream().allMatch(v -> v > 0)
                && outputs.values().stream().allMatch(v -> v > 0)
                && expected.equals(encoded) && expected.equals(offered) && outputs.equals(advertised);
    }

    // The power debit is provisional until the network actually accepts the gas.
    static long transfer(int stage, LongUnaryOperator capacity, DoubleUnaryOperator simulatePower,
                         DoubleUnaryOperator pay, LongUnaryOperator deliver, DoubleConsumer refund) {
        if (stage < 1 || stage > 5) return 0;
        long room = Math.clamp(capacity.applyAsLong(stage), 0L, stage);
        if (room == 0) return 0;
        long canAfford = (long)Math.floor(simulatePower.applyAsDouble(room * 16.0) / 16.0);
        long count = Math.min(canAfford,room);
        if (count <= 0) return 0;
        double debit = pay.applyAsDouble(count * 16.0);
        long usable = Math.min(count,(long)Math.floor(debit/16.0)), sent = 0;
        try {
            if (usable > 0) sent = Math.clamp(deliver.applyAsLong(usable),0L,usable);
            return sent;
        } finally {
            if (debit > sent*16.0) refund.accept(debit - sent*16.0);
        }
    }
}
