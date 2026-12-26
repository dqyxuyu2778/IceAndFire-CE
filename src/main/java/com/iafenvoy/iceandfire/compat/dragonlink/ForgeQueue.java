package com.iafenvoy.iceandfire.compat.dragonlink;

import java.util.function.ToIntFunction;

/**
 * One hot chamber, at most one prepaid batch on the feed side.
 * A batch belongs to the forge only after the complete delivery was accepted.
 * The native provider's return inventory owns any units it has accepted.
 */
final class ForgeQueue<B extends ForgeQueue.Batch> {
    static class Batch {
        int remaining, pending;
        Batch(int remaining, int pending) {
            if (remaining < 0 || pending < 1) throw new IllegalArgumentException("Invalid forge order");
            this.remaining=remaining;
            this.pending=pending;
        }
    }
    private B current, staged;
    private boolean transferring;
    B current() { return current; }
    B staged() { return staged; }
    boolean accepts(boolean blocking) {
        return !transferring && (current==null || (!blocking && staged==null && current.remaining>0));
    }
    boolean offer(B batch, boolean blocking) {
        if (batch==null || !accepts(blocking)) return false;
        if (current==null) current=batch;
        else staged=batch;
        return true;
    }
    void restore(B first, B next) {
        // The blocking setting can change after accepting a second batch.
        current=first==null ? next : first;
        staged=first==null ? null : next;
    }
    /** False = no state changed. Never advance the following order on the same tick. */
    boolean advance(boolean poweredAndFormed, ToIntFunction<B> returnToProvider) {
        if (!poweredAndFormed || current==null || transferring) return false;
        boolean running = current.remaining>0;
        if (running && --current.remaining>0) return true;
        transferring=true;
        try {
            int accepted=returnToProvider.applyAsInt(current);
            if (accepted<0 || accepted>current.pending) throw new IllegalStateException("Invalid return count");
            if ((current.pending-=accepted)==0) {
                current=staged;
                staged=null;
            }
            return running || accepted>0;
        } finally { transferring=false; }
    }
}
