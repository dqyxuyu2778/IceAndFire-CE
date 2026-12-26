package com.iafenvoy.iceandfire.render.model;

import com.iafenvoy.iceandfire.entity.util.dragon.AbyssMotion;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Flight retargeting for a four-legged dragon. A single native six-pose cycle drives
 * the shoulders, delayed carpus, trailing membrane and (in stage five) pelvic wings.
 * A scratch pose is local to the active render rig, never shared as entity history. */
public final class AbyssFlight {
    static final float FLOOR = 1.501f;
    private final boolean four;
    private final int saddleJoint;
    private final float[] reach;
    private final Matrix4f[] tip;
    private final float[][] tipWeights;
    private final Vector3f anchor = new Vector3f();
    private final Vector3f flexPoint = new Vector3f();
    private static final float TAU = 6.2831853f;
    private float phase, power, heave, pitch, roll, air, hover, coast, seatLift, drive;
    private boolean pilot, active;

    public AbyssFlight(DragonStageMesh mesh, boolean four) {
        this.four = four;
        int seat = -1;
        reach = new float[mesh.bones.length];
        tip = new Matrix4f[mesh.bones.length];
        tipWeights = new float[mesh.bones.length][];
        for (int i = 0; i < mesh.bones.length; ++i) {
            var b = mesh.bones[i];
            if (b.name().equals("neck_02")) seat = i;
            if (b.rest() == b.spread()) continue;
            float radius=.05f;
            float[] positions=b.spread();
            for (int j=0; j<b.flags().length; ++j) for (int k=0;k<4;k++)
                radius=Math.max(radius,Math.abs(positions[j*DragonStageMesh.STRIDE+3+k*3]-b.x()));
            reach[i]=radius;
            tip[i]=new Matrix4f();
            float[] weights=tipWeights[i]=new float[b.flags().length*4];
            for (int j=0; j<b.flags().length; ++j) for (int k=0;k<4;k++) {
                float span=Math.abs(positions[j*DragonStageMesh.STRIDE+3+k*3]-b.x()) / radius;
                // Equal positions receive equal weights on both sides of each membrane seam.
                weights[j*4+k]=smooth((span-.28f)/.36f);
            }
        }
        saddleJoint=seat;
    }
    public void clear() { active = false; pilot = false; }
    private static float smooth(float x) {
        x=Math.clamp(x,0f,1f);
        return x*x*(3f-2f*x);
    }
    private static float sin(float t) { return (float)Math.sin(t); }
    private static float lerp(float a, float b, float t) { return a+(b-a)*t; }
    public void frame(float cycle, float lift, float stationary, float glide, float steering, boolean mounted) {
        active = true;
        pilot = mounted;
        air = lift;
        hover = stationary;
        coast = glide;
        // Ice and Fire advances by 2 per tick and wraps at 60. Flight1 is the downbeat.
        phase = (cycle-24f)*TAU/60f;
        drive = air * (1f-.91f*coast);
        power = sin(phase);
        seatLift = AbyssMotion.lift(air,hover);
        heave = -.046f*sin(phase-.84f)*drive;
        roll = steering*air;
        pitch = (-.16f*hover + .046f*coast)*air-.033f*drive*sin(phase-1.08f);
    }
    boolean active() { return active; }
    public boolean mounted() { return active && pilot; }
    boolean bends(int i) { return active && air>.0001f && tip[i] != null; }
    public float lift(float fallback) {
        return active && air>0 ? lerp(fallback, -seatLift-heave, air) : fallback;
    }
    // Native turn_buffer, attack and breath deltas are retained along the head and tail chains.
    float pitch(DragonStagePose.Joint joint, int index, float nativePitch) {
        float t=air;
        return switch (joint.kind()) {
            case PELVIS -> lerp(nativePitch,pitch*.42f,t);
            case CHEST -> lerp(nativePitch,pitch*.58f,t);
            // Lower the mounted cervical arch to clear the first-person sightline.
            // Counter-rotate at the skull to preserve the fire-breath pose.
            case NECK -> nativePitch*(1f-.43f*t) - pitch*.17f * joint.weight()
                    + (pilot && index==saddleJoint ? (four ? .21f : .045f) : 0f);
            case HEAD -> nativePitch*(1f-.18f*t) - (pilot ? (four ? .16f : .035f) : 0f);
            case FORE -> lerp(nativePitch,.94f-.69f*hover+.21f*coast+.061f*power*drive,t);
            case ELBOW -> lerp(nativePitch,-.61f+.32f*hover-.16f*coast,t);
            case WRIST -> lerp(nativePitch,.63f-.24f*hover,t);
            case THIGH -> lerp(nativePitch,1.04f-.62f*hover+.19f*coast+.036f*power*drive,t);
            case SHIN -> lerp(nativePitch,-.50f-.20f*hover,t);
            case HOCK -> lerp(nativePitch,.46f-.09f*hover,t);
            case FOOT -> lerp(nativePitch,.33f-.18f*hover,t);
            case TAIL -> nativePitch*(1f-.32f*t) + drive*(.024f*sin(phase-index*.46f)-.011f*hover);
            default -> nativePitch;
        };
    }
    float bank(DragonStagePose.Joint j, float original) {
        return switch (j.kind()) {
            case PELVIS -> original*(1f-.72f*air)+roll*.63f;
            case CHEST -> original*(1f-.78f*air)+roll*.37f;
            case HEAD -> original-roll*.54f;
            case NECK -> original-roll*.13f*j.weight();
            default -> original;
        };
    }
    void wing(int index, DragonStageMesh.Bone b, Matrix4f parent, int side, boolean rear, float open,
              float nativeX, float nativeY, float nativeZ) {
        float lag=rear?.72f:0f;
        float theta=phase-lag;
        float beat=sin(theta);
        float upstroke=(1f+sin(theta+1.5707964f))*.5f;
        float activeStroke=(1f-.93f*coast);
        float correction=rear?-.06f:(four?-.17f:-.115f);
        float amplitude=(rear?.47f:.66f) + hover*.135f;
        // Top of recovery is held briefly. Downbeat extends the elbow before the wrist follows.
        float stroke=beat+.094f*sin(2f*theta-1.3f);
        float sweep=(four?(rear?-.50f:.224f):0f) + (.075f-.218f*upstroke)*activeStroke
                - (rear?.11f:.20f)*coast + .048f*hover;
        float y=lerp(nativeY,side*sweep,air);
        float z=lerp(nativeZ,-side*(correction+amplitude*stroke*activeStroke+.084f*coast),air);
        float x=lerp(nativeX,-.07f+(.135f*sin(theta+.66f)-.075f*hover)*activeStroke,air);
        // Retain the scripted wingblast / epic roar on the ground.
        if (four && air<1f) parent.rotateY(side*open*(rear?-.42f:.36f)*(1-air));
        parent.rotateZYX(z,y,x).translate(-b.x(),-b.y(),-b.z());
        if (tip[index]==null || air<=0f) return;
        float bend=air*((.48f*sin(theta+1.52f)+.20f*upstroke-.012f)*activeStroke+.09f*coast);
        float wrist=b.x()+side*.406f*reach[index], end=b.z()+(rear?.1f:.015f);
        tip[index].identity().translate(wrist,b.y(),end)
                .rotateZ(side*bend*(rear?.80f:1f))
                .rotateY(-side*air*(.127f*upstroke*activeStroke+.13f*coast))
                .translate(-wrist,-b.y(),-end);
    }
    public void flex(int index, int vertex, Vector3f v) {
        float alpha=tipWeights[index][vertex];
        if (alpha <= 0f) return;
        tip[index].transformPosition(v,flexPoint);
        v.lerp(flexPoint,alpha);
    }
    public void flexNormal(int index, int face, Vector3f v) {
        float[] w=tipWeights[index]; int offset=face*4;
        float a=(w[offset]+w[offset+1]+w[offset+2]+w[offset+3])*.25f;
        if (a>0) {
            tip[index].transformDirection(v,flexPoint);
            v.lerp(flexPoint,a);
        }
    }
    /** Keep the passenger anchored while the thorax moves. Settle only the small dorsal spurs
     * in the seat footprint. All unmounted bodies retain the exact original bind silhouette. */
    public void align(Matrix4f[] transforms) {
        if (!mounted() || saddleJoint<0) return;
        float y=FLOOR-AbyssMotion.deck(four), z=-AbyssMotion.SEAT_FORWARD;
        transforms[saddleJoint].transformPosition(0,y,z,anchor);
        float dx=-anchor.x, dy=y-seatLift-anchor.y, dz=z-anchor.z;
        for (var m:transforms) m.translateLocal(dx,dy,dz);
    }
    public float deckY(float x, float y, float z) {
        if (Math.abs(x)>.20f || z>-.39f || z<-1f) return y;
        float limit=FLOOR-AbyssMotion.deck(four);
        if (y>=limit) return y;
        float footprint=smooth((.20f-Math.abs(x))/.066f)*smooth((-z-.39f)/.095f)*smooth((1f+z)/.095f);
        return lerp(y,limit,footprint);
    }
}
