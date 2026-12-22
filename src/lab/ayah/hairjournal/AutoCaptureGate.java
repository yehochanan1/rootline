package lab.ayah.hairjournal;

/** Pure state machine. Both shot readiness and countdown reset on any bad frame. */
final class AutoCaptureGate {
    static final int OFF=0, PREP=1, DARK=2, TILT=3, HOLD=4, COUNT=5, FIRE=6, TIMEOUT=7, CHECKING=8;
    private static final long PREP_MS=1600L, HOLD_MS=650L, COUNT_MS=1200L, TIMEOUT_MS=28000L;
    private long start=-1, goodSince=-1;
    private boolean unchecked=false;
    void arm(long now, boolean allowNoTilt) {
        start=now; goodSince=-1; unchecked=allowNoTilt;
    }
    void cancel(){ start=-1; goodSince=-1; unchecked=false; }
    boolean armed(){return start>=0;}
    boolean timedFallback(){return unchecked;}
    int update(long now, boolean previewReady, boolean hasFrame, boolean bright,
               boolean tiltHealthy, boolean still) {
        if(start<0)return OFF;
        if(now-start>=TIMEOUT_MS){cancel();return TIMEOUT;}
        if(now-start<PREP_MS)return PREP;
        if(!previewReady||!hasFrame){goodSince=-1;return CHECKING;}
        if(!bright){goodSince=-1;return DARK;}
        if(!unchecked&&!tiltHealthy){goodSince=-1;return TILT;}
        if(!still){goodSince=-1;return HOLD;}
        if(goodSince<0)goodSince=now;
        if(now-goodSince<HOLD_MS)return HOLD;
        if(now-goodSince<HOLD_MS+COUNT_MS)return COUNT;
        cancel();
        return FIRE;
    }
    int count(long now){return goodSince<0?3:Math.max(1,(int)Math.ceil((HOLD_MS+COUNT_MS-(now-goodSince))/1000.0));}
}
