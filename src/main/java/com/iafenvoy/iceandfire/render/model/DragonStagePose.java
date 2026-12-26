package com.iafenvoy.iceandfire.render.model;

import org.joml.Matrix4f;

import java.util.Locale;

/**
 * Retarget fire dragon animation deltas onto an age-specific rest mesh.
 * The native rig has two legs and two wing-arms. The front feet of the
 * quadruped follow the contralateral hind feet, not the flapping wings.
 */
public final class DragonStagePose {
    public record Joint(String source, float weight, Kind kind, int side) {}
    public enum Kind { ROOT, PELVIS, CHEST, NECK, HEAD, JAW, TAIL, FORE, ELBOW, WRIST, THIGH, SHIN, HOCK, FOOT, WING, AFT }
    public final DragonStageMesh mesh;
    public final Joint[] joints;
    public final Matrix4f[] transforms;
    private final boolean fourWings;
    public final AbyssFlight flightPose;

    public DragonStagePose(DragonStageMesh mesh) {
        this.mesh = mesh;
        this.fourWings = java.util.Arrays.stream(mesh.bones).anyMatch(b -> b.name().equals("aft_L"));
        this.flightPose = new AbyssFlight(mesh, fourWings);
        this.joints = new Joint[mesh.bones.length];
        this.transforms = new Matrix4f[joints.length];
        for (int i = 0; i < joints.length; i++) {
            transforms[i] = new Matrix4f();
            joints[i] = bind(mesh.bones[i].name());
        }
    }

    public void mouth(float height, org.joml.Vector3f upper, org.joml.Vector3f lower) {
        upper.set(0,1.501f-height,-1.514f);
        lower.set(0,1.501f-height,-1.464f);
        for (int i=0; i<joints.length; i++) {
            if (joints[i].kind()==Kind.HEAD) transforms[i].transformPosition(upper);
            if (joints[i].kind()==Kind.JAW) transforms[i].transformPosition(lower);
        }
        upper.lerp(lower,.48f);
    }

    /**
     * Plant the toes on the common ground plane in the renderer's downward Y
     * space. Bend in the sagittal plane about the shoulder/hip and elbow/knee;
     * keep all bone lengths, paw orientation and the animated horizontal stride.
     */
    public void plant(float weight, float rest) {
        if (weight <= 0f) return;
        for (int i = 0; i < joints.length; i++) {
            if (joints[i].kind() != Kind.WRIST && joints[i].kind() != Kind.FOOT) continue;
            var foot = mesh.bones[i];
            var m = transforms[i];
            float deepest = -Float.MAX_VALUE;
            float[] q = foot.rest();
            for (int v = 0; v < q.length; v += DragonStageMesh.STRIDE) {
                for (int j = v + 3; j < v + 15; j += 3)
                    deepest = Math.max(deepest, m.m01()*q[j]+m.m11()*q[j+1]+m.m21()*q[j+2]+m.m31());
            }
            float depth = (deepest - 1.501f)*weight;
            if (depth < 0) depth *= rest;
            if (Math.abs(depth) < .0001f) continue;
            int mid = foot.parent();
            if (joints[mid].kind() == Kind.HOCK) mid = mesh.bones[mid].parent();
            int top = mesh.bones[mid].parent();
            float ay = py(top), az = pz(top), by = py(mid), bz = pz(mid), cy = py(i), cz = pz(i);
            float uy = by-ay, uz = bz-az, vy = cy-by, vz = cz-bz;
            float l2 = uy*uy+uz*uz, r2 = vy*vy+vz*vz;
            float y = cy - ay - depth, z = cz - az, d2 = y*y + z*z;
            if (d2 < .00001f || l2 < .00001f || r2 < .00001f) continue;
            float outer = (float) (Math.sqrt(l2)+Math.sqrt(r2)) - .0001f;
            if (d2 > outer*outer) {
                if (Math.abs(z) >= outer) continue;
                y = (float) Math.sqrt(outer*outer-z*z);
                depth = cy-ay-y;
                d2 = y*y+z*z;
            }
            float t = (l2 + d2 - r2)/(2*d2);
            float h = (float) Math.sqrt(Math.max(0f, l2/d2 - t*t));
            if (uy*vz - uz*vy > 0) h = -h;
            float ny = t*y - h*z, nz = t*z + h*y;
            float u = (float) (Math.atan2(nz,ny) - Math.atan2(uz,uy));
            float v = (float) (Math.atan2(z-nz,y-ny) - Math.atan2(vz,vy));
            transforms[top].translateLocal(0,-ay,-az).rotateLocalX(u).translateLocal(0,ay,az);
            for (int j = foot.parent(); j != top; j = mesh.bones[j].parent())
                transforms[j].translateLocal(0,-by,-bz).rotateLocalX(v).translateLocal(0,ay+ny,az+nz);
            m.translateLocal(0,-depth,0);
        }
    }

    private float py(int i) {
        var b = mesh.bones[i];
        var m = transforms[i];
        return m.m01()*b.x()+m.m11()*b.y()+m.m21()*b.z()+m.m31();
    }
    private float pz(int i) {
        var b = mesh.bones[i];
        var m = transforms[i];
        return m.m02()*b.x()+m.m12()*b.y()+m.m22()*b.z()+m.m32();
    }

    private Joint bind(String name) {
        if (name.startsWith("neck_") || name.startsWith("tail_")) {
            boolean neck = name.startsWith("neck_");
            int index = Integer.parseInt(name.substring(5)) - 1;
            int count = neck ? mesh.neckCount : mesh.tailCount;
            int track = neck ? 3 : 5;
            if (index < 0 || index >= count) throw new IllegalArgumentException("Invalid joint " + name);
            int driver = index * track / count;
            int copies = ((driver + 1) * count + track - 1) / track - (driver * count + track - 1) / track;
            return new Joint((neck ? "Neck" : "Tail") + (driver + 1), 1f / copies, neck ? Kind.NECK : Kind.TAIL, 0);
        }
        int pos = name.lastIndexOf('_');
        if (pos < 0) return new Joint(switch (name) {
            case "root", "chest" -> "BodyUpper";
            case "spine" -> "BodyLower";
            case "skull" -> "Head";
            case "jaw" -> "Jaw";
            default -> throw new IllegalArgumentException("Unknown joint " + name);
        }, 1f, switch (name) {
            case "spine" -> Kind.PELVIS;
            case "skull" -> Kind.HEAD;
            default -> Kind.valueOf(name.toUpperCase(Locale.ROOT));
        }, 0);
        String side = name.substring(pos+1);
        int s = side.equals("L") ? 1 : -1;
        String reverse = s > 0 ? "R" : "L";
        return switch (name.substring(0, pos)) {
            case "wing" -> new Joint("arm" + side + "1", 1f, Kind.WING, s);
            case "aft" -> new Joint("arm" + side + "1", 1f, Kind.AFT, s);
            case "arm" -> new Joint("Thigh" + reverse, 1f, Kind.FORE, s);
            case "lower_arm" -> new Joint("Leg" + reverse, 1f, Kind.ELBOW, s);
            case "palm_arm" -> new Joint("Thigh" + reverse, 1f, Kind.WRIST, s);
            case "leg" -> new Joint("Thigh" + side, 1f, Kind.THIGH, s);
            case "lower_leg" -> new Joint("Leg" + side, 1f, Kind.SHIN, s);
            case "hock_leg" -> new Joint("Leg" + side, 1f, Kind.HOCK, s);
            case "palm_leg" -> new Joint("Thigh" + side, 1f, Kind.FOOT, s);
            default -> throw new IllegalArgumentException("Unknown joint " + name);
        };
    }

    public void apply(int i, float dx, float dy, float dz, float vertical,
                      float flight, float rest, float age, float breath) {
        var bone = mesh.bones[i];
        var m = transforms[i];
        var joint = joints[i];
        if (bone.parent() < 0) {
            float dyRoot = Math.max(-.21f, Math.min(.34f, vertical)) * (.42f + .48f * flight) * (mesh.neckCount == 3 ? .52f : 1f);
            m.translation(0, flightPose.lift(dyRoot), 0);
            return;
        }
        m.set(transforms[bone.parent()]);
        float x = dx * joint.weight(), y = dy * joint.weight(), z = dz * joint.weight();
        switch (joint.kind()) {
            case PELVIS -> { x *= .42f; y *= .5f; z *= .42f; }
            case CHEST -> { x *= .72f; y *= .8f; z *= .78f; }
            case NECK -> { x *= .84f; y *= .92f + .8f*rest; z *= .72f; }
            case HEAD -> { x *= .75f - .4f*rest; z *= .72f; }
            case JAW -> x = Math.max(breath*.33f, Math.max(-.1f, Math.min(1.22f, x)));
            case TAIL -> { x = x*.64f + rest*.32f/mesh.tailCount; z *= .65f; }
            case FORE -> { x = (.78f*x - .44f*flight)*(1f-rest) + .48f*rest; y *= .38f; z *= .4f; }
            case ELBOW -> { x = (-.57f*x + .28f*flight)*(1f-rest) - .92f*rest; y *= .25f; z *= .25f; }
            case WRIST -> { x = (-.46f*x+.22f*flight)*(1f-rest) + .34f*rest; y = z = 0; }
            case THIGH -> { x = x*.84f*(1f-rest)-.55f*rest; y *= .5f; z *= .55f; }
            case SHIN -> { x = x*.65f*(1f-rest) + .81f*rest; y *= .35f; z *= .3f; }
            case HOCK -> { x = -.34f*x*(1-rest) + .43f*rest; y = z = 0; }
            case FOOT -> { x = -.64f*x*(1-rest) + .84f*flight - .63f*rest; y = z = 0; }
            case WING, AFT -> {
                boolean aft = joint.kind() == Kind.AFT;
                float amplitude = .11f + .89f * flight;
                x *= amplitude * .17f;
                y *= amplitude * .11f;
                z = -z * amplitude * (aft ? .47f : .67f) - joint.side() * flight * (aft ? .14f : .21f);
                if (aft) z -= joint.side() * .11f * flight * (float)Math.cos(age*.20944f);
            }
            default -> {}
        }
        m.translate(bone.x(), bone.y(), bone.z());
        if (flightPose.active()) {
            if (joint.kind() == Kind.WING || joint.kind() == Kind.AFT) {
                flightPose.wing(i, bone, m, joint.side(), joint.kind() == Kind.AFT, flight, x, y, z);
                return;
            }
            x = flightPose.pitch(joint, i, x);
            z = flightPose.bank(joint, z);
        }
        if (fourWings && (joint.kind() == Kind.WING || joint.kind() == Kind.AFT))
            m.rotateY(joint.side() * flight * (joint.kind() == Kind.AFT ? -.42f : .36f));
        m.rotateZYX(z,y,x)
                .translate(-bone.x(), -bone.y(), -bone.z());
    }
}
