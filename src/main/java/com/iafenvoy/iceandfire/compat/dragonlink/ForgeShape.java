package com.iafenvoy.iceandfire.compat.dragonlink;

/** Coordinate convention is centred on the ME core. Only cardinal middle-layer slots may be IO. */
final class ForgeShape {
    enum Part { CORNER, WALL, BREATH, INTERFACE, CORE, OTHER }
    interface Read { Part at(int x, int y, int z); }
    static boolean valid(Read read) {
        int inputs = 0, interfaces = 0;
        for (int y=-1; y<=1; ++y) for (int z=-1; z<=1; ++z) for (int x=-1; x<=1; ++x) {
            Part p = read.at(x,y,z);
            if (x == 0 && y == 0 && z == 0) {
                if (p != Part.CORE) return false;
            } else if (x*y*z != 0) {
                if (p != Part.CORNER) return false;
            } else if (y == 0 && Math.abs(x)+Math.abs(z)==1) {
                if (p == Part.INTERFACE) interfaces++;
                else if (p == Part.BREATH) inputs++;
                else if (p != Part.WALL) return false;
            } else if (p != Part.WALL) return false;
        }
        return inputs == 1 && interfaces == 1;
    }
    private ForgeShape() {}
}
