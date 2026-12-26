package com.iafenvoy.iceandfire.render.model;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * A bind-pose mesh exported from an articulated Redwake rig. Coordinates are in
 * vanilla renderer units, before the normal dragon age scale. Only the sails
 * need a second set of vertices. The same data is reused for every entity.
 */
public final class DragonStageMesh {
    public static final int STRIDE = 15; // normal and four xyz positions
    public final Bone[] bones;
    public final int neckCount, tailCount;
    public record Bone(String name, int parent, float x, float y, float z, byte[] flags,
                       float[] rest, float[] spread, float[] uv) {}

    private DragonStageMesh(Bone[] bones, int neckCount, int tailCount) {
        this.bones = bones;
        this.neckCount = neckCount;
        this.tailCount = tailCount;
    }

    public static DragonStageMesh read(InputStream input) throws IOException {
        var data = new DataInputStream(new BufferedInputStream(input));
        if (data.readInt() != 0x52574432) throw new IOException("Unknown dragon mesh version");
        int count = data.readUnsignedShort(), remaining = data.readInt();
        if (count < 1 || count > 256 || remaining < 1 || remaining > 65536)
            throw new IOException("Invalid dragon mesh dimensions");
        Bone[] bones = new Bone[count];
        Set<String> names = new HashSet<>();
        int necks = 0, tails = 0;
        for (int n = 0; n < count; n++) {
            String name = data.readUTF();
            int parent = data.readShort();
            float x = data.readFloat(), y = data.readFloat(), z = data.readFloat();
            int faces = data.readInt();
            boolean flexible = data.readBoolean();
            if (parent >= n || parent < (n == 0 ? -1 : 0) || !names.add(name)
                    || name.length() > 64 || (n == 0 && !"root".equals(name))
                    || !Float.isFinite(x+y+z) || faces < 0 || faces > remaining)
                throw new IOException("Invalid dragon bone " + name);
            remaining -= faces;
            if (name.startsWith("neck_")) necks++;
            if (name.startsWith("tail_")) tails++;
            byte[] flags = new byte[faces];
            float[] rest = new float[STRIDE*faces], spread = flexible ? new float[STRIDE*faces] : rest;
            float[] uv = new float[8*faces];
            for (int f = 0; f < faces; f++) {
                int flag = data.readUnsignedByte();
                if ((flag >> 3) > 4 || (flag & 7) > 3) throw new IOException("Unknown surface");
                flags[f] = (byte) flag;
                readFace(data, rest, f*STRIDE);
                if (flexible) readFace(data, spread, f*STRIDE);
                for (int v = 0; v < 8; v++) uv[8*f+v] = data.readUnsignedShort()/65535f;
            }
            bones[n] = new Bone(name, parent, x, y, z, flags, rest, spread, uv);
        }
        if (remaining != 0 || data.read() >= 0 || necks == 0 || tails == 0 ||
                !names.containsAll(Set.of("chest", "spine", "skull", "jaw", "wing_L", "wing_R")))
            throw new IOException("Incomplete dragon rig");
        return new DragonStageMesh(bones, necks, tails);
    }

    private static void readFace(DataInputStream in, float[] out, int off) throws IOException {
        for (int i = 0; i < 3; i++) out[off+i] = in.readByte()/127f;
        for (int i = 3; i < STRIDE; i++) out[off+i] = in.readShort()/8192f;
    }
}
