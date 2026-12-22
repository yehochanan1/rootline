package lab.ayah.hairjournal;

import android.graphics.Bitmap;
import android.graphics.PointF;
import android.media.FaceDetector;

/** Low-resolution, local-only preview analysis; does not retain a face image or an identity. */
final class CrownFaceProbe {
    static final int SHORT=144;
    static final class Signal {
        final boolean visible, centered;
        Signal(boolean v, boolean c) { visible=v; centered=c; }
    }

    // Called on the camera callback. Only the small grayscale sample outlives the callback.
    static int[] sample(byte[] y, int width, int height, int rotation, int outW, int outH) {
        boolean sideways = rotation==90 || rotation==270;
        int rw=sideways?height:width, rh=sideways?width:height;
        int[] pixels=new int[outW*outH];
        for (int row=0;row<outH;row++) for (int col=0;col<outW;col++) {
            int x=col*rw/outW, z=row*rh/outH, sx=x, sy=z;
            if (rotation==90) { sx=z; sy=height-1-x; }
            else if (rotation==180) { sx=width-1-x; sy=height-1-z; }
            else if (rotation==270) { sx=width-1-z; sy=x; }
            int v=y[sy*width+sx]&255;
            pixels[row*outW+col]=0xff000000|v<<16|v<<8|v;
        }
        return pixels;
    }

    // Called on the single background worker. The transient bitmap is always recycled.
    static Signal analyze(int[] pixels, int w, int h) {
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.RGB_565);
        try {
            b.setPixels(pixels,0,w,0,0,w,h);
            FaceDetector.Face[] faces=new FaceDetector.Face[2];
            int n=new FaceDetector(w,h,2).findFaces(b,faces);
            if (n==0 || faces[0]==null) return new Signal(false,false);
            FaceDetector.Face f=faces[0];
            PointF eyes=new PointF();
            f.getMidPoint(eyes);
            boolean centered=n==1 && f.confidence()>=0.46f
                    && Math.abs(f.pose(FaceDetector.Face.EULER_Y))<24
                    && Math.abs(f.pose(FaceDetector.Face.EULER_Z))<20
                    && eyes.x>=w*.30f && eyes.x<=w*.70f && eyes.y>=h*.23f && eyes.y<=h*.62f
                    && f.eyesDistance()>=w*.14f && f.eyesDistance()<=w*.46f;
            return new Signal(true,centered);
        } finally { b.recycle(); }
    }
}
