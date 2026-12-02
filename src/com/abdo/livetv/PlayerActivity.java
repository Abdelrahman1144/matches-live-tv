package com.abdo.livetv;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.Handler;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.HashMap;
import java.util.Map;

public class PlayerActivity extends Activity implements SurfaceHolder.Callback {
    MediaPlayer mp;
    SurfaceView surface;
    ProgressBar spin;
    FrameLayout root, topBar;
    boolean prepared, muted, controlsOn = true;
    int vw, vh;
    ImageView playBtn, muteBtn, fsBtn;
    TextView muteTxt;
    LinearLayout bottom;
    Handler hand = new Handler();
    Runnable hider = () -> showControls(false);
    boolean forcedLand;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.apply(this);
        getWindow().setStatusBarColor(0xFF000000);
        String url = getIntent().getStringExtra("url");
        String name = getIntent().getStringExtra("name");
        String ua = getIntent().getStringExtra("ua");

        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        surface = new SurfaceView(this);
        surface.getHolder().addCallback(this);
        FrameLayout.LayoutParams sl = new FrameLayout.LayoutParams(-1, -1);
        sl.gravity = Gravity.CENTER;
        root.addView(surface, sl);
        root.addOnLayoutChangeListener((v, a, b2, c, d, e, f, g, h) -> fit());

        spin = new ProgressBar(this);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48));
        slp.gravity = Gravity.CENTER;
        root.addView(spin, slp);

        topBar = new FrameLayout(this);
        topBar.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xCC000000, 0x00000000}));
        LinearLayout row = Ui.row(this);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 14));
        ImageView close = Ui.icon(this, R.drawable.ic_close, 28);
        close.setOnClickListener(v -> finish());
        TextView title = Ui.tv(this, name != null ? name : "", 16, 0xFFFFFFFF, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        title.setGravity(Gravity.CENTER);
        row.addView(close); row.addView(title); row.addView(Ui.space(this, 28, 1));
        topBar.addView(row);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(-1, -2);
        tlp.gravity = Gravity.TOP;
        root.addView(topBar, tlp);

        // center: big round play/pause (like Dailymotion)
        playBtn = new ImageView(this);
        playBtn.setImageDrawable(new Ico(Ico.PAUSE));
        playBtn.setBackground(Ui.round(0x80000000, 36, this));
        playBtn.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20));
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 72));
        pl.gravity = Gravity.CENTER;
        playBtn.setOnClickListener(v -> togglePlay());
        root.addView(playBtn, pl);

        // bottom: mute pill on one side, fullscreen pill on the other, over a soft gradient
        bottom = Ui.row(this);
        bottom.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        bottom.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0xCC000000, 0x00000000}));
        bottom.setPadding(Ui.dp(this, 12), Ui.dp(this, 20), Ui.dp(this, 12), Ui.dp(this, 12));
        LinearLayout pill = Ui.row(this);
        pill.setBackground(Ui.round(0x99000000, 20, this));
        pill.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
        muteBtn = new ImageView(this);
        muteBtn.setImageDrawable(new Ico(Ico.VOL));
        muteBtn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        muteTxt = Ui.tv(this, "كتم", 13, 0xFFFFFFFF, true);
        muteTxt.setPadding(Ui.dp(this, 6), 0, 0, 0);
        pill.addView(muteBtn); pill.addView(muteTxt);
        pill.setOnClickListener(v -> toggleMute());
        View gap = new View(this);
        gap.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1));
        fsBtn = new ImageView(this);
        fsBtn.setImageDrawable(new Ico(Ico.FULL));
        fsBtn.setBackground(Ui.round(0x99000000, 20, this));
        fsBtn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
        fsBtn.setPadding(Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9));
        fsBtn.setOnClickListener(v -> toggleLandscape());
        bottom.addView(pill); bottom.addView(gap); bottom.addView(fsBtn);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, -2);
        blp.gravity = Gravity.BOTTOM;
        root.addView(bottom, blp);
        root.setOnClickListener(v -> showControls(!controlsOn));
        surface.setOnClickListener(v -> showControls(!controlsOn));
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            topBar.setPadding(0, ins.getSystemWindowInsetTop(), 0, 0);
            bottom.setPadding(Ui.dp(this, 12), Ui.dp(this, 20), Ui.dp(this, 12), Ui.dp(this, 12) + ins.getSystemWindowInsetBottom());
            return ins;
        });
        setContentView(root);
        root.requestApplyInsets();

        mp = new MediaPlayer();
        try {
            Map<String, String> headers = new HashMap<>();
            headers.put("User-Agent", ua != null && !ua.isEmpty() ? ua : Net.UA);
            String ref = getIntent().getStringExtra("ref");
            if (ref != null && !ref.isEmpty()) headers.put("Referer", ref);
            mp.setDataSource(this, Uri.parse(url), headers);
            mp.setOnPreparedListener(p -> { prepared = true; spin.setVisibility(View.GONE); p.start();
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                vw = p.getVideoWidth(); vh = p.getVideoHeight(); fit(); showControls(true); });
            mp.setOnErrorListener((p, what, extra) -> {
                spin.setVisibility(View.GONE);
                Toast.makeText(this, "تعذر تشغيل القناة، جرب قناة أخرى", Toast.LENGTH_LONG).show();
                finish();
                return true;
            });
            mp.setOnVideoSizeChangedListener((p, w, h) -> { vw = w; vh = h; fit(); });
            mp.prepareAsync();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تشغيل القناة", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    void fit() {
        int W = root.getWidth(), H = root.getHeight();
        if (W == 0 || H == 0 || vw == 0 || vh == 0) return;
        int w = W, h = W * vh / vw;
        if (h > H) { h = H; w = H * vw / vh; }
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) surface.getLayoutParams();
        if (lp.width != w || lp.height != h) { lp.width = w; lp.height = h; surface.setLayoutParams(lp); }
    }

    void showControls(boolean on) {
        controlsOn = on;
        int vis = on ? View.VISIBLE : View.GONE;
        topBar.setVisibility(vis); bottom.setVisibility(vis); playBtn.setVisibility(vis);
        hand.removeCallbacks(hider);
        if (on && mp != null && prepared && mp.isPlaying()) hand.postDelayed(hider, 4000);
        applyImmersive();
    }

    void applyImmersive() {
        boolean land = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        if (land || !controlsOn) f |= View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        getWindow().getDecorView().setSystemUiVisibility(f);
    }

    void togglePlay() {
        if (mp == null || !prepared) return;
        if (mp.isPlaying()) { mp.pause(); playBtn.setImageDrawable(new Ico(Ico.PLAY)); getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); hand.removeCallbacks(hider); }
        else { mp.start(); playBtn.setImageDrawable(new Ico(Ico.PAUSE)); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); showControls(true); }
    }

    void toggleMute() {
        if (mp == null) return;
        muted = !muted;
        mp.setVolume(muted ? 0f : 1f, muted ? 0f : 1f);
        muteBtn.setImageDrawable(new Ico(muted ? Ico.MUTE : Ico.VOL));
        muteTxt.setText(muted ? "إلغاء الكتم" : "كتم");
        showControls(true);
    }

    void toggleLandscape() {
        boolean land = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        // manual choice; SENSOR keeps auto-rotate working afterwards
        setRequestedOrientation(land ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT : ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        hand.postDelayed(() -> setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR), 1500);
    }

    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        applyImmersive();
        root.post(this::fit);
    }

    protected void onPause() {
        super.onPause();
        if (mp != null && prepared && mp.isPlaying()) { mp.pause(); playBtn.setImageDrawable(new Ico(Ico.PLAY)); }
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    public void surfaceCreated(SurfaceHolder h) { if (mp != null) mp.setDisplay(h); }
    public void surfaceChanged(SurfaceHolder h, int f, int w, int ht) {}
    public void surfaceDestroyed(SurfaceHolder h) {}

    protected void onDestroy() {
        super.onDestroy();
        hand.removeCallbacks(hider);
        if (mp != null) { try { mp.release(); } catch (Exception ignored) {} mp = null; }
    }

    static class Ico extends android.graphics.drawable.Drawable {
        static final int PLAY = 0, PAUSE = 1, VOL = 2, MUTE = 3, FULL = 4;
        final int k;
        final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        Ico(int kind) { k = kind; p.setColor(0xFFFFFFFF); }
        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float s = Math.min(b.width(), b.height()), x = b.centerX() - s / 2, y = b.centerY() - s / 2;
            p.setStyle(android.graphics.Paint.Style.FILL); p.setStrokeCap(android.graphics.Paint.Cap.ROUND); p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            p.setStrokeWidth(s * 0.09f);
            if (k == PLAY) {
                android.graphics.Path q = new android.graphics.Path();
                q.moveTo(x + s * .25f, y + s * .15f); q.lineTo(x + s * .85f, y + s * .5f); q.lineTo(x + s * .25f, y + s * .85f); q.close();
                c.drawPath(q, p);
            } else if (k == PAUSE) {
                c.drawRoundRect(new android.graphics.RectF(x + s * .22f, y + s * .15f, x + s * .42f, y + s * .85f), s * .05f, s * .05f, p);
                c.drawRoundRect(new android.graphics.RectF(x + s * .58f, y + s * .15f, x + s * .78f, y + s * .85f), s * .05f, s * .05f, p);
            } else if (k == VOL || k == MUTE) {
                android.graphics.Path q = new android.graphics.Path();
                q.moveTo(x + s * .12f, y + s * .38f); q.lineTo(x + s * .30f, y + s * .38f); q.lineTo(x + s * .52f, y + s * .18f);
                q.lineTo(x + s * .52f, y + s * .82f); q.lineTo(x + s * .30f, y + s * .62f); q.lineTo(x + s * .12f, y + s * .62f); q.close();
                c.drawPath(q, p);
                p.setStyle(android.graphics.Paint.Style.STROKE);
                if (k == VOL) {
                    c.drawArc(new android.graphics.RectF(x + s * .50f, y + s * .34f, x + s * .72f, y + s * .66f), -55, 110, false, p);
                    c.drawArc(new android.graphics.RectF(x + s * .50f, y + s * .20f, x + s * .90f, y + s * .80f), -55, 110, false, p);
                } else {
                    c.drawLine(x + s * .64f, y + s * .38f, x + s * .90f, y + s * .62f, p);
                    c.drawLine(x + s * .90f, y + s * .38f, x + s * .64f, y + s * .62f, p);
                }
            } else {
                p.setStyle(android.graphics.Paint.Style.STROKE);
                float a = s * .12f, e = s * .88f, l = s * .28f;
                c.drawLine(a, y + a, a + l, y + a, p); c.drawLine(a, y + a, a, y + a + l, p);
                c.drawLine(e, y + a, e - l, y + a, p); c.drawLine(e, y + a, e, y + a + l, p);
                c.drawLine(a, y + e, a + l, y + e, p); c.drawLine(a, y + e, a, y + e - l, p);
                c.drawLine(e, y + e, e - l, y + e, p); c.drawLine(e, y + e, e, y + e - l, p);
            }
        }
        public void setAlpha(int a) {}
        public void setColorFilter(android.graphics.ColorFilter cf) {}
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }
}
