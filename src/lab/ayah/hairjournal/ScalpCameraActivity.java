package lab.ayah.hairjournal;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.ImageFormat;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Paint;
import android.graphics.RectF;
import android.hardware.Camera;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Private, repeatable photos. The tilt check compares device gravity to the
 * user's own saved baseline; it cannot measure distance, heading, or scalp pose.
 */
@SuppressWarnings("deprecation")
public final class ScalpCameraActivity extends Activity
        implements SurfaceHolder.Callback, SensorEventListener {
    private static final int CAMERA_PERMISSION = 173;
    private static final int BG = 0xff101b1b;
    private static final int TEXT = 0xfff2f7f3;
    private static final int MUTED = 0xffa8bdb5;
    private static final int GREEN = 0xff9be0b7;
    private static final int AMBER = 0xffffca86;
    private static final double MATCH_TOLERANCE = 10.0;
    private Camera camera;
    private SurfaceView surface;
    private ImageView review, crownReference;
    private FrameLayout finder;
    private Guide guide;
    private TextView title, status, stepLabel, timerLabel, voiceLabel;
    private Button capture, other;
    private SensorManager sensorManager;
    private Sensor motionSensor;
    private int cameraId, facing, sensorOrientation, previewRotation;
    private int pictureLeft, pictureTop, pictureRight, pictureBottom;
    private int previewWidth, previewHeight;
    private boolean active, ready, busy, requested, wasStable;
    private String zone, slug;
    private String error;
    private long lastSignal, lastStatus;
    private float[] tilt, reference, shotTilt;
    private long steadySince;
    private Bitmap pending;
    private long shotTime;
    private String shotAlignment;
    private double shotDeviation;
    private final Handler guidedHandler = new Handler(Looper.getMainLooper());
    private final AutoCaptureGate gate = new AutoCaptureGate();
    private MediaPlayer instruction;
    
    private int guideState = AutoCaptureGate.OFF, remaining = 2;
    private int lastLum = 0;
    private double frameShift = 100.0;
    private long lastFrame, lastSample;
    private byte[] previousLuma;
    private boolean cues, timedShot;
    private final Runnable guidanceTick = new Runnable() {
        @Override public void run() { runGuidance(); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        zone = getIntent().getStringExtra("zone");
        if (zone == null || zone.trim().isEmpty()) zone = "Crown";
        zone = zone.trim();
        if (zone.length() > 40) zone = zone.substring(0, 40);
        slug = zone.toLowerCase(Locale.US).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (slug.isEmpty()) slug = "scalp";
        setResult(RESULT_CANCELED);
        cues = getSharedPreferences("rootline", MODE_PRIVATE).getBoolean("camera_cues", true);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            motionSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
            if (motionSensor == null) motionSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
        cameraId = getLens(Camera.CameraInfo.CAMERA_FACING_FRONT);
        if (cameraId < 0) cameraId = getLens(Camera.CameraInfo.CAMERA_FACING_BACK);
        if (cameraId < 0 && Camera.getNumberOfCameras() > 0) cameraId = 0;
        if (cameraId >= 0) loadLens();
        ui();
    }

    private void ui() {
        LinearLayout root = new LinearLayout(this);
        root.setBackgroundColor(BG);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(10), dp(16), dp(10));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(dp(16)+insets.getSystemWindowInsetLeft(), dp(10)+insets.getSystemWindowInsetTop(),
                    dp(16)+insets.getSystemWindowInsetRight(), dp(10)+insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button back = button("Back");
        back.setOnClickListener(v -> finish());
        header.addView(back, new LinearLayout.LayoutParams(dp(74), dp(48)));
        title = label(zone + " photo", 20, TEXT);
        title.setGravity(Gravity.CENTER);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(45), 1f));
        View shim = new View(this);
        header.addView(shim, new LinearLayout.LayoutParams(dp(74), 1));
        root.addView(header);

        TextView tip = label(positionTip(), 14, MUTED);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(dp(4), dp(2), dp(4), dp(10));
        root.addView(tip);
        LinearLayout helpers=new LinearLayout(this);
        helpers.setGravity(Gravity.CENTER);
        voiceLabel=label(cues?"Cues: on":"Cues: off",13,GREEN);
        voiceLabel.setGravity(Gravity.CENTER);
        voiceLabel.setMinHeight(dp(45));
        voiceLabel.setOnClickListener(v->{
            cues=!cues;
            getSharedPreferences("rootline",MODE_PRIVATE).edit().putBoolean("camera_cues",cues).apply();
            voiceLabel.setText(cues?"Cues: on":"Cues: off");
            if(!cues)stopCue();
        });
        helpers.addView(voiceLabel,new LinearLayout.LayoutParams(0,dp(45),1f));
        timerLabel=label("Timer without tilt",13,MUTED);
        timerLabel.setGravity(Gravity.CENTER);timerLabel.setMinHeight(dp(45));
        timerLabel.setOnClickListener(v->{if (!gate.armed() && ready && pending==null) confirmTimer();});
        helpers.addView(timerLabel,new LinearLayout.LayoutParams(0,dp(45),1f));
        root.addView(helpers);

        finder = new FrameLayout(this);
        finder.setBackgroundColor(0xff050908);
        finder.setClipChildren(true);
        root.addView(finder, new LinearLayout.LayoutParams(-1, 0, 1f));
        surface = new SurfaceView(this);
        finder.addView(surface, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        surface.getHolder().addCallback(this);
        finder.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
            if (r-l != or-ol || b-t != ob-ot) sizePreview();
        });
        guide = new Guide();
        guide.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        finder.addView(guide, new FrameLayout.LayoutParams(-1, -1));
        if (zone.equalsIgnoreCase("Crown")) addCrownReference(finder);
        review = new ImageView(this);
        review.setContentDescription("Scalp photo to review");
        review.setScaleType(ImageView.ScaleType.FIT_CENTER);
        review.setBackgroundColor(0xff050908);
        review.setVisibility(View.GONE);
        finder.addView(review, new FrameLayout.LayoutParams(-1, -1));

        stepLabel=label("1   POSITION THE PHONE",13,GREEN);
        stepLabel.setGravity(Gravity.CENTER);
        stepLabel.setPadding(0,dp(7),0,0);
        stepLabel.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        root.addView(stepLabel);
        status = label("Preparing camera…", 15, MUTED);
        status.setMinHeight(dp(66));
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(5), dp(7), dp(5), dp(5));
        root.addView(status);

        LinearLayout row = new LinearLayout(this);
        other = button("Flip camera");
        other.setOnClickListener(v -> { if (pending != null) retake(); else switchLens(); });
        capture = button("Start capture");
        capture.setTextColor(0xff10201a);
        capture.setBackgroundTintList(android.content.res.ColorStateList.valueOf(GREEN));
        capture.setOnClickListener(v -> {
            if (pending != null) saveClick();
            else if (!hasPermission()) askForCamera(true);
            else if (gate.armed()) { stopGuide(); error=null; refreshUi(); }
            else if (motionSensor==null) confirmTimer();
            else beginGuide(false);
        });
        LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, dp(55), 1f);
        a.rightMargin = dp(5);
        row.addView(other, a);
        row.addView(capture, new LinearLayout.LayoutParams(0, dp(55), 1.4f));
        root.addView(row);
        TextView privacy = label("Photos stay on this device. Tilt is a guide, not a scalp or growth measurement.", 12, MUTED);
        privacy.setGravity(Gravity.CENTER);
        privacy.setPadding(0, dp(5), 0, 0);
        root.addView(privacy);
        setContentView(root);
        refreshUi();
    }

    private TextView label(String value, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(sp); t.setTextColor(color);
        return t;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value); b.setAllCaps(false); b.setTextColor(TEXT);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff254138));
        return b;
    }

    private int dp(int n) {
        return (int) (getResources().getDisplayMetrics().density * n + .5f);
    }

    private int getLens(int want) {
        Camera.CameraInfo info = new Camera.CameraInfo();
        for (int i = 0; i < Camera.getNumberOfCameras(); i++) {
            Camera.getCameraInfo(i, info);
            if (info.facing == want) return i;
        }
        return -1;
    }

    private void loadLens() {
        Camera.CameraInfo info = new Camera.CameraInfo();
        Camera.getCameraInfo(cameraId, info);
        facing = info.facing; sensorOrientation = info.orientation;
        SharedPreferences p = getSharedPreferences("scalp_tilt_baselines", MODE_PRIVATE);
        String key = baselineKey();
        if (p.contains(key + ".x")) {
            reference = new float[]{p.getFloat(key + ".x", 0), p.getFloat(key + ".y", 0),
                    p.getFloat(key + ".z", 0)};
        } else reference = null;
    }

    private String baselineKey() {
        return slug + "." + cameraId;
    }

    @Override protected void onResume() {
        super.onResume();
        active = true;
        if (motionSensor != null) sensorManager.registerListener(this, motionSensor, SensorManager.SENSOR_DELAY_GAME);
        if (hasPermission()) maybeOpenCamera();
        else askForCamera(false);
        refreshUi();
    }

    @Override protected void onPause() {
        active = false;
        stopGuide();
        if (sensorManager != null) sensorManager.unregisterListener(this);
        tilt = null; steadySince = 0; lastSignal = 0;
        if (pending == null) busy = false;
        closeCamera();
        super.onPause();
    }

    @Override protected void onDestroy() {
        stopGuide();
        
        closeCamera();
        super.onDestroy();
    }

    private boolean hasPermission() {
        return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    private void askForCamera(boolean userAsked) {
        if (hasPermission() || (requested && !userAsked)) return;
        if (userAsked && requested && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            new AlertDialog.Builder(this).setTitle("Camera access is off")
                    .setMessage("Allow camera access in Android's app settings to take private scalp photos.")
                    .setNegativeButton("Not now", null)
                    .setPositiveButton("Open settings", (d,w) -> startActivity(new Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:" + getPackageName())))).show();
            return;
        }
        requested = true;
        requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(requestCode, permissions, grants);
        if (requestCode != CAMERA_PERMISSION) return;
        if (hasPermission()) maybeOpenCamera();
        refreshUi();
    }

    @Override public void surfaceCreated(SurfaceHolder holder) { maybeOpenCamera(); }
    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) { maybeOpenCamera(); }
    @Override public void surfaceDestroyed(SurfaceHolder holder) { closeCamera(); }

    private int screenDegrees() {
        switch (getWindowManager().getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90: return 90;
            case Surface.ROTATION_180: return 180;
            case Surface.ROTATION_270: return 270;
            default: return 0;
        }
    }

    private int jpegRotation() {
        return facing == Camera.CameraInfo.CAMERA_FACING_FRONT
                ? (sensorOrientation + screenDegrees()) % 360
                : (sensorOrientation - screenDegrees() + 360) % 360;
    }

    private static Camera.Size chooseSize(List<Camera.Size> choices, int targetArea) {
        if (choices == null || choices.isEmpty()) return null;
        Camera.Size best = null; double bestScore = Double.POSITIVE_INFINITY;
        for (Camera.Size s : choices) {
            double ratio = (double) Math.max(s.width, s.height) / Math.min(s.width, s.height);
            double score = Math.abs(Math.log((double) s.width * s.height / targetArea))
                    + 5.0 * Math.abs(ratio - 4.0 / 3.0);
            if (score < bestScore) { best = s; bestScore = score; }
        }
        return best;
    }

    private void maybeOpenCamera() {
        if (!active || camera != null || cameraId < 0 || pending != null || !hasPermission()
                || surface == null || !surface.getHolder().getSurface().isValid()) return;
        try {
            error = null;
            camera = Camera.open(cameraId);
            Camera.Parameters params = camera.getParameters();
            Camera.Size ps = chooseSize(params.getSupportedPreviewSizes(), 800_000);
            Camera.Size js = chooseSize(params.getSupportedPictureSizes(), 2_000_000);
            List<String> modes = params.getSupportedFocusModes();
            if (modes != null && modes.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))
                params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            if (ps != null) params.setPreviewSize(ps.width, ps.height);
            if (js != null) params.setPictureSize(js.width, js.height);
            params.setJpegQuality(89);
            List<Integer> formats=params.getSupportedPreviewFormats();
            if(formats!=null && formats.contains(ImageFormat.NV21))params.setPreviewFormat(ImageFormat.NV21);
            // Keep sensor-native pixels; we rotate them into the file ourselves.
            params.setRotation(0);
            camera.setParameters(params);
            ps = params.getPreviewSize();
            previewWidth = ps.width; previewHeight = ps.height;
            previewRotation = jpegRotation();
            if (facing == Camera.CameraInfo.CAMERA_FACING_FRONT) previewRotation = (360-previewRotation)%360;
            camera.setDisplayOrientation(previewRotation);
            camera.setPreviewDisplay(surface.getHolder());
            camera.startPreview();
            ready = true;
            sizePreview();
        } catch (Exception e) {
            closeCamera();
            error = "Camera unavailable. Close other camera apps, or try the other lens.";
        }
        refreshUi();
    }

    private void sizePreview() {
        if (previewWidth <= 0 || previewHeight <= 0 || finder == null) return;
        int boxW = finder.getWidth(), boxH = finder.getHeight();
        if (boxW <= 0 || boxH <= 0) return;
        double ratio = previewRotation % 180 == 0 ? (double)previewWidth/previewHeight : (double)previewHeight/previewWidth;
        int w = Math.min(boxW, (int) Math.round(boxH * ratio));
        int h = Math.min(boxH, (int) Math.round(w / ratio));
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) surface.getLayoutParams();
        if (p.width != w || p.height != h) {
            p.width = w; p.height = h;
            surface.setLayoutParams(p);
        }
        pictureLeft = (boxW-w)/2;
        pictureRight = pictureLeft+w;
        pictureTop = (boxH-h)/2;
        pictureBottom = pictureTop+h;
        guide.invalidate();
    }

    private void closeCamera() {
        ready = false;
        Camera c = camera; camera = null;
        if (c != null) {
            try { c.setPreviewCallback(null); } catch (RuntimeException ignored) {}
            try { c.stopPreview(); } catch (RuntimeException ignored) {}
            try { c.release(); } catch (RuntimeException ignored) {}
        }
    }

    private boolean canSwitch() {
        return cameraId >= 0 && getLens(facing == Camera.CameraInfo.CAMERA_FACING_FRONT
                ? Camera.CameraInfo.CAMERA_FACING_BACK : Camera.CameraInfo.CAMERA_FACING_FRONT) >= 0;
    }

    private void switchLens() {
        if (busy || !canSwitch()) return;
        stopGuide();
        int next = getLens(facing == Camera.CameraInfo.CAMERA_FACING_FRONT
                ? Camera.CameraInfo.CAMERA_FACING_BACK : Camera.CameraInfo.CAMERA_FACING_FRONT);
        if (next < 0) return;
        closeCamera();
        cameraId = next;
        loadLens();
        error = null;
        maybeOpenCamera();
    }

    private boolean stable() {
        long now = SystemClock.elapsedRealtime();
        return tilt != null && lastSignal != 0 && now - lastSignal < 700
                && steadySince != 0 && now - steadySince >= 400L;
    }

    private double deviation() {
        if (tilt == null || reference == null) return Double.NaN;
        return degrees(tilt, reference);
    }

    private static double degrees(float[] a, float[] b) {
        double dot = a[0]*b[0] + a[1]*b[1] + a[2]*b[2];
        return Math.toDegrees(Math.acos(Math.min(1.0, Math.max(-1.0, dot))));
    }

    @Override public void onSensorChanged(SensorEvent e) {
        if (pending != null || busy) return;
        float x=e.values[0], y=e.values[1], z=e.values[2];
        double n = Math.sqrt(x*x+y*y+z*z);
        if (n < 1 || Double.isNaN(n)) return;
        long now = SystemClock.elapsedRealtime();
        float[] next = new float[]{(float)(x/n), (float)(y/n), (float)(z/n)};
        // Orientation is considered steady only after consistent readings.
        boolean moving = tilt == null || degrees(tilt, next) > 3.0
                || (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER && Math.abs(n-9.81)>1.35);
        if (moving) steadySince = now;
        if (steadySince == 0) steadySince = now;
        if (tilt != null) {
            for (int i=0;i<3;i++) next[i] = .30f*next[i] + .70f*tilt[i];
            float norm = (float)Math.sqrt(next[0]*next[0]+next[1]*next[1]+next[2]*next[2]);
            if (norm>.0001f) for (int i=0;i<3;i++) next[i] /= norm;
        }
        tilt = next; lastSignal = now;
        if (now-lastStatus > 125) { lastStatus = now; refreshUi(); }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    private String positionTip(){
        if(zone.equalsIgnoreCase("Crown"))return "Sit down. Use the front camera and lift the phone just above your forehead, screen toward you. Tuck your chin until the swirl on top is in the oval.";
        if(zone.equalsIgnoreCase("Left temple"))return "Turn your head a little to the right. Center your left temple in the outline.";
        if(zone.equalsIgnoreCase("Right temple"))return "Turn your head a little to the left. Center your right temple in the outline.";
        return "Face forward in even light. Hold the phone slightly above eye level. Center your hairline.";
    }

    private void addCrownReference(FrameLayout box){
        File[] photos=new File(getFilesDir(),"scalp_photos").listFiles();
        if(photos==null)return;
        File first=null;
        for(File f:photos)if(f.getName().matches("crown_[0-9]+\\.jpg")&&f.isFile()
            &&(first==null||f.getName().compareTo(first.getName())<0))first=f;
        if(first==null)return;
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inJustDecodeBounds=true;BitmapFactory.decodeFile(first.getAbsolutePath(),opts);
        opts.inSampleSize=1;while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>300)opts.inSampleSize*=2;
        opts.inJustDecodeBounds=false;Bitmap mini=BitmapFactory.decodeFile(first.getAbsolutePath(),opts);
        if(mini==null)return;
        LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(dp(4),dp(4),dp(4),dp(3));
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xe01a3228);bg.setCornerRadius(dp(10));tile.setBackground(bg);
        crownReference=new ImageView(this);crownReference.setImageBitmap(mini);
        crownReference.setScaleType(ImageView.ScaleType.FIT_CENTER);
        crownReference.setContentDescription("Your first saved crown photo, for framing reference");
        tile.addView(crownReference,new LinearLayout.LayoutParams(-1,dp(62)));
        TextView caption=label("Baseline",10,TEXT);caption.setGravity(Gravity.CENTER);
        tile.addView(caption,new LinearLayout.LayoutParams(-1,-2));
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(dp(78),-2,Gravity.TOP|Gravity.END);
        pos.setMargins(dp(7),dp(7),dp(7),0);box.addView(tile,pos);
    }

    private void playCue(int clip){
        if(!cues || !active)return;
        stopCue();
        try{
            instruction=MediaPlayer.create(this,clip);
            if(instruction==null)return;
            instruction.setVolume(.67f,.67f);
            instruction.setOnCompletionListener(v->{if(instruction==v){v.release();instruction=null;}});
            instruction.start();
        }catch(RuntimeException e){stopCue();}
    }

    private void stopCue(){
        if(instruction!=null){try{instruction.release();}catch(RuntimeException ignored){}instruction=null;}
    }

    private void confirmTimer(){
        new AlertDialog.Builder(this).setTitle("Use a timer without tilt?")
            .setMessage("If tilt matching isn't practical, the timer can still wait for a well-lit, steady preview. Review the framing before saving.")
            .setNegativeButton("Cancel",null).setPositiveButton("Start timer",(d,w)->beginGuide(true)).show();
    }

    private void beginGuide(boolean timer){
        if(camera==null || !active || !ready || busy || pending!=null)return;
        stopGuide();
        error=null;lastFrame=lastSample=0;lastLum=0;previousLuma=null;frameShift=100.0;
        gate.arm(SystemClock.elapsedRealtime(),timer);
        guideState=AutoCaptureGate.PREP;
        try{camera.setPreviewCallback(this::previewSample);}
        catch(RuntimeException ex){stopGuide();error="Unable to read the preview. Try reopening the camera.";refreshUi();return;}
        refreshUi();guidedHandler.postDelayed(guidanceTick,150);
    }

    private void stopGuide(){
        guidedHandler.removeCallbacks(guidanceTick);gate.cancel();guideState=AutoCaptureGate.OFF;
        stopCue();
        if(camera!=null)try{camera.setPreviewCallback(null);}catch(RuntimeException ignored){}
    }

    private void previewSample(byte[] data,Camera viewCamera){
        long now=SystemClock.elapsedRealtime();
        if(!gate.armed() || data==null || now-lastSample<145L || previewWidth<16 || previewHeight<16
            || data.length<previewWidth*previewHeight)return;
        lastSample=now;
        byte[] points=new byte[96];int j=0,sum=0,diff=0;
        for(int y=1;y<=8;y++)for(int x=1;x<=12;x++){
            int yy=previewHeight*(4+y)/17, xx=previewWidth*(4+x)/21;
            int v=data[yy*previewWidth+xx]&255;
            points[j]=(byte)v;sum+=v;
            if(previousLuma!=null)diff+=Math.abs(v-(previousLuma[j]&255));
            j++;
        }
        lastLum=sum/points.length;frameShift=previousLuma==null?100.0:diff/(double)points.length;
        previousLuma=points;lastFrame=now;
    }

    private void runGuidance(){
        if(!active || !gate.armed())return;
        long now=SystemClock.elapsedRealtime();
        boolean has=(lastFrame>0 && now-lastFrame<750L);
        double d=deviation();
        boolean tiltHealthy=tilt!=null && now-lastSignal<650L && (reference==null || (!Double.isNaN(d)&&d<=MATCH_TOLERANCE));
        boolean timer=gate.timedFallback();
        boolean resting=frameShift<7.5 && (timer || stable());
        int state=gate.update(now,ready && camera!=null,has,lastLum>=30,tiltHealthy,resting);
        if(state==AutoCaptureGate.FIRE){
            timedShot=timer;stopGuide();takePhoto();return;
        }
        if(state==AutoCaptureGate.TIMEOUT){
            stopGuide();error="Couldn’t lock a steady frame. Try more light, or use the timer without tilt.";refreshUi();return;
        }
        if(state==AutoCaptureGate.COUNT){
            if(guideState!=AutoCaptureGate.COUNT)playCue(R.raw.cue_lock);
            remaining=gate.count(now);
        } else if(guideState==AutoCaptureGate.COUNT) stopCue();
        guideState=state;
        refreshUi();guidedHandler.postDelayed(guidanceTick,150);
    }

    private void refreshUi() {
        if (status == null) return;
        int accent = MUTED;
        String line;
        if (cameraId < 0) line = "No camera is available on this device.";
        else if (!hasPermission()) line = "Camera access is off. Allow it to take a photo.";
        else if (pending != null) {
            line = shotAlignment + "\nReview framing, lighting and scalp visibility before saving.";
            accent = "Tilt match".equals(shotAlignment) ? GREEN : TEXT;
        } else if (busy) line = "Preparing your private photo…";
        else if (error != null) { line=error; accent=AMBER; }
        else if (!ready) line = "Preparing camera…";
        else if (gate.armed()) {
            switch(guideState){
                case AutoCaptureGate.PREP: line="Line up the scalp area inside the outline."; break;
                case AutoCaptureGate.CHECKING: line="Checking the live preview…"; break;
                case AutoCaptureGate.DARK: line="Move toward brighter, even light."; accent=AMBER; break;
                case AutoCaptureGate.TILT: line=reference==null?"Waiting for a phone tilt reading. Hold the phone steady."
                    :"Tip the phone slowly back toward your saved angle. Keep the same area in the outline.";accent=AMBER;break;
                case AutoCaptureGate.COUNT: line="Hold still  ·  "+remaining;accent=GREEN;break;
                default: line="Hold your head and the phone still. The countdown starts when the frame steadies.";accent=GREEN;break;
            }
        }
        else if (motionSensor == null) line = "No tilt sensor. Use the guided timer and review your framing.";
        else if (!stable()) line = "Hold the phone still and center the same scalp area.";
        else if (reference == null) { line = "First steady photo sets your phone-tilt baseline."; accent=GREEN; }
        else {
            double d = deviation();
            boolean match = d <= MATCH_TOLERANCE;
            line = String.format(Locale.US, "%s · %.0f° from your baseline\nPhone tilt only; match framing by eye.",
                    match ? "Tilt match" : "Adjust phone tilt", d);
            accent = match ? GREEN : AMBER;
        }
        if(!line.contentEquals(status.getText()))status.setText(line);
        status.setTextColor(accent);
        String stage=pending!=null?"3   REVIEW AND SAVE":gate.armed()&&guideState!=AutoCaptureGate.PREP?"2   HOLD STILL":"1   POSITION THE PHONE";
        if(!stage.contentEquals(stepLabel.getText()))stepLabel.setText(stage);
        if(crownReference!=null)((View)crownReference.getParent()).setVisibility(pending==null?View.VISIBLE:View.INVISIBLE);
        timerLabel.setVisibility(!gate.armed()&&pending==null?View.VISIBLE:View.INVISIBLE);
        guide.accent = accent; guide.invalidate();
        other.setText(pending != null ? "Retake" : "Flip camera");
        other.setEnabled(!busy && !gate.armed() && (pending != null || canSwitch()));
        capture.setText(pending != null ? "Save photo" : gate.armed() ? "Cancel capture" : hasPermission() ? "Start capture" : "Allow camera");
        capture.setEnabled(!busy && cameraId >= 0 && (pending != null || !hasPermission() || ready));
    }

    private void takePhoto() {
        if (camera == null || !ready || busy) return;
        busy = true; error = null;
        wasStable = !timedShot && stable();
        timedShot=false;
        shotTilt = wasStable ? tilt.clone() : null;
        shotDeviation = wasStable ? deviation() : Double.NaN;
        shotTime = System.currentTimeMillis();
        shotAlignment = !wasStable ? "Tilt not checked"
                : reference == null ? "First tilt baseline"
                : shotDeviation <= MATCH_TOLERANCE ? "Tilt match" : "Tilt differs from baseline";
        int rotation = jpegRotation();
        refreshUi();
        try {
            camera.takePicture(null, null, (jpeg, cam) -> {
                closeCamera();
                new Thread(() -> {
                    Bitmap decoded = decode(jpeg, rotation);
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) { if (decoded!=null) decoded.recycle(); return; }
                        busy = false;
                        if (decoded == null) {
                            error = "Couldn't read that photo. Try another.";
                            maybeOpenCamera();
                        } else {
                            pending = decoded;
                            review.setImageBitmap(decoded);
                            surface.setVisibility(View.INVISIBLE);
                            guide.setVisibility(View.GONE);
                            review.setVisibility(View.VISIBLE);
                            playCue(R.raw.cue_taken);
                        }
                        refreshUi();
                    });
                }, "scalp-photo-decode").start();
            });
        } catch (RuntimeException e) {
            busy = false;
            error = "Couldn't take that photo. Try again.";
            closeCamera(); maybeOpenCamera(); refreshUi();
        }
    }

    private Bitmap decode(byte[] jpeg, int rotation) {
        if (jpeg == null || jpeg.length < 8) return null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
            o.inSampleSize = 1;
            while (Math.max(o.outWidth,o.outHeight) / o.inSampleSize > 2050)
                o.inSampleSize *= 2;
            o.inJustDecodeBounds = false;
            Bitmap b = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
            if (b == null || rotation==0) return b;
            Matrix m = new Matrix(); m.postRotate(rotation);
            Bitmap out = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            if (out != b) b.recycle();
            return out;
        } catch (RuntimeException | OutOfMemoryError e) { return null; }
    }

    private void retake() {
        if (pending == null || busy) return;
        Bitmap prior = pending; pending = null;
        review.setImageDrawable(null);
        prior.recycle();
        review.setVisibility(View.GONE);
        guide.setVisibility(View.VISIBLE);
        surface.setVisibility(View.VISIBLE);
        maybeOpenCamera(); refreshUi();
    }

    private void saveClick() {
        if (pending == null || busy) return;
        if (!Double.isNaN(shotDeviation) && shotDeviation > MATCH_TOLERANCE) {
            new AlertDialog.Builder(this).setTitle("Phone tilt is different")
                    .setMessage("For a fairer comparison, retake at a tilt closer to your baseline. You can still save this photo.")
                    .setNegativeButton("Retake", (d,w) -> retake())
                    .setPositiveButton("Save anyway", (d,w) -> saveNow())
                    .show();
            return;
        }
        saveNow();
    }

    private void saveNow() {
        if (pending == null || busy) return;
        busy = true;
        refreshUi();
        try {
            File dir = new File(getFilesDir(), "scalp_photos");
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("photo directory");
            File file = new File(dir, slug + "_" + shotTime + ".jpg");
            File tmp = File.createTempFile("capture-", ".tmp", dir);
            try {
                try (FileOutputStream stream = new FileOutputStream(tmp)) {
                    if (!pending.compress(Bitmap.CompressFormat.JPEG, 90, stream))
                        throw new IOException("JPEG encoding failed");
                }
                if (file.exists() || !tmp.renameTo(file)) throw new IOException("photo move failed");
            } finally {
                if (tmp.exists()) tmp.delete();
            }
            if (reference == null && shotTilt != null) {
                String k=baselineKey();
                getSharedPreferences("scalp_tilt_baselines", MODE_PRIVATE).edit()
                   .putFloat(k + ".x",shotTilt[0]).putFloat(k + ".y",shotTilt[1])
                   .putFloat(k + ".z",shotTilt[2]).putLong(k + ".time",shotTime).apply();
            }
            Intent result = new Intent().putExtra("photo_path", file.getAbsolutePath()).putExtra("zone", zone)
                    .putExtra("photo_time", shotTime).putExtra("alignment_status", shotAlignment)
                    .putExtra("tilt_degrees", shotDeviation);
            setResult(RESULT_OK, result); finish();
        } catch (IOException e) {
            busy = false; refreshUi();
            new AlertDialog.Builder(this).setTitle("Photo not saved")
                    .setMessage("The device could not save this photo. Check available space and try again.")
                    .setPositiveButton("OK", null).show();
        }
    }

    private final class Guide extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int accent = MUTED;
        Guide() { super(ScalpCameraActivity.this); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float l = pictureRight>pictureLeft ? pictureLeft : 0,
                    r = pictureRight>pictureLeft ? pictureRight : getWidth(),
                    t = pictureBottom>pictureTop ? pictureTop : 0,
                    b = pictureBottom>pictureTop ? pictureBottom : getHeight();
            float cx=(r+l)*.5f, cy=t+(b-t)*.50f;
            float rx=Math.min((r-l)*(zone.equalsIgnoreCase("Crown")?.41f:.37f), (b-t)*.38f);
            float ry=Math.min((b-t)*.36f, rx*1.25f);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2));
            p.setColor(accent);
            c.drawOval(new RectF(cx-rx,cy-ry,cx+rx,cy+ry),p);
            float notch=dp(11);
            c.drawLine(cx,cy-ry,cx,cy-ry+notch,p);
            c.drawLine(cx,cy+ry,cx,cy+ry-notch,p);
            c.drawLine(cx-rx,cy,cx-rx+notch,cy,p);
            c.drawLine(cx+rx,cy,cx+rx-notch,cy,p);
            p.setStrokeWidth(dp(1));
            c.drawLine(cx-dp(6),cy,cx+dp(6),cy,p);
            c.drawLine(cx,cy-dp(6),cx,cy+dp(6),p);
            if(guideState==AutoCaptureGate.COUNT){
                float wx=cx, wy=Math.min(b-dp(27),cy+ry+dp(30));
                p.setStyle(Paint.Style.FILL);p.setColor(0xe41d3d30);
                c.drawCircle(wx,wy,dp(21),p);
                p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(23));
                p.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));p.setColor(GREEN);
                c.drawText(Integer.toString(remaining),wx,wy-(p.ascent()+p.descent())/2,p);
            }
        }
    }
}
