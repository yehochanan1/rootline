package lab.ayah.hairjournal;

/** Face alignment can never fire the shutter. Facing down and a fresh, face-free preview are required. */
final class CrownCaptureGate {
    static final int OFF=0, FACE=1, LIFT=2, HOLD=3, FIRE=4, TIMEOUT=5;
    private int stage=OFF;
    private long deadline, faceSince=-1, holdSince=-1;
    void arm(long now) { stage=FACE; deadline=now+20_000; faceSince=holdSince=-1; }
    void cancel() { stage=OFF; faceSince=holdSince=-1; }
    int stage() { return stage; }
    boolean armed() { return stage==FACE || stage==LIFT || stage==HOLD; }
    int update(long now, boolean centeredEyes, boolean crownPose, boolean freshFaceFree,
               boolean wellLit, boolean steady) {
        if (!armed()) return stage;
        if (now>=deadline) return stage=TIMEOUT;
        if (stage==FACE) {
            if (!centeredEyes || !wellLit) faceSince=-1;
            else if (faceSince<0) faceSince=now;
            else if (now-faceSince>=300) { stage=LIFT; deadline=now+30_000; }
            return stage;
        }
        if (!crownPose || !freshFaceFree || !wellLit || !steady) {
            holdSince=-1;
            return stage=LIFT;
        }
        if (holdSince<0) { holdSince=now; return stage=HOLD; }
        return stage=now-holdSince>=650 ? FIRE : HOLD;
    }
}
