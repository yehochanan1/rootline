package lab.ayah.hairjournal;

public final class CrownCaptureGateTest {
    private static void eq(int got,int want) {
        if(got!=want)throw new AssertionError("stage "+got+" expected "+want);
    }
    public static void main(String[] args) {
        CrownCaptureGate g=new CrownCaptureGate();
        g.arm(0);
        eq(g.update(100,false,true,true,true,true),g.FACE);
        eq(g.update(200,true,true,true,true,true),g.FACE);
        eq(g.update(380,false,true,true,true,true),g.FACE);
        eq(g.update(400,true,true,true,true,true),g.FACE);
        eq(g.update(700,true,true,true,true,true),g.LIFT);
        eq(g.update(750,false,false,true,true,true),g.LIFT);
        eq(g.update(1000,true,true,false,true,true),g.LIFT);
        eq(g.update(1300,false,true,true,false,true),g.LIFT);
        eq(g.update(1500,false,true,true,true,true),g.HOLD);
        eq(g.update(1830,false,true,true,true,false),g.LIFT);
        eq(g.update(1900,false,true,true,true,true),g.HOLD);
        eq(g.update(2549,false,true,true,true,true),g.HOLD);
        eq(g.update(2550,false,true,true,true,true),g.FIRE);
        g.arm(3000);
        eq(g.update(23000,true,true,true,true,true),g.TIMEOUT);
        g.arm(30000);g.cancel();
        eq(g.update(31000,true,true,true,true,true),g.OFF);
        System.out.println("Crown capture gate passed: face-only, lift, fresh preview, light, movement reset, hold, timeout, cancel.");
    }
}
