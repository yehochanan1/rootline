package lab.ayah.hairjournal;
final class AutoCaptureGateTest {
    private static final AutoCaptureGate g=new AutoCaptureGate();
    private static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError("expected "+expected+", got "+actual);}
    private static int good(long t){return g.update(t,true,true,true,true,true);}
    public static void main(String[] args){
        eq(0,good(0));g.arm(0,false);
        eq(1,good(1599));eq(4,good(1600));eq(4,good(2249));eq(5,good(2250));
        eq(2,g.count(2250));eq(1,g.count(2500));
        eq(5,good(3449));eq(6,good(3450));eq(0,good(3460));
        g.arm(5000,false);eq(4,good(6600));eq(5,good(7250));
        eq(4,g.update(7700,true,true,true,true,false));
        eq(4,good(7800));eq(5,good(8460));eq(6,good(9650));eq(0,good(9660));
        g.arm(20000,false);eq(2,g.update(22100,true,true,false,true,true));
        eq(3,g.update(22500,true,true,true,false,true));
        eq(8,g.update(24100,true,false,true,true,true));
        eq(7,good(48000));eq(0,good(49000));
        g.arm(50000,true);eq(4,g.update(51600,true,true,true,false,true));
        eq(5,g.update(52250,true,true,true,false,true));g.cancel();eq(0,good(56000));
        System.out.println("PASS: ready-frame capture at 3.45 seconds; movement, light and angle still gate the shot. Timer and cancellation also passed.");
    }
}
