package com.abdo.livetv;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.*;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LogoCache {
    static LruCache<String, Bitmap> mem = new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 8)) {
        protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    static ExecutorService ex = Executors.newFixedThreadPool(8);
    static Handler main = new Handler(Looper.getMainLooper());
    static Map<String, Drawable> letters = new HashMap<>();
    static Context app;

    public static void init(Context c) { app = c.getApplicationContext(); }

    public static Drawable letter(Context c, String name) {
        String key = "؟";
        if (name != null && !name.trim().isEmpty()) {
            String[] w = name.trim().split("\\s+");
            key = w.length >= 2 && !Character.isDigit(w[0].charAt(0)) ? w[0].substring(0, 1) + w[1].substring(0, 1) : w[0].substring(0, 1);
            key = key.toUpperCase(java.util.Locale.ROOT);
        }
        Drawable d = letters.get(key);
        if (d != null) return d;
        GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.PUR_L);
        g.setCornerRadius(Ui.dp(c, 10));
        final String k = key;
        d = new Drawable() {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            { p.setColor(Theme.PUR); p.setTextAlign(Paint.Align.CENTER); p.setTypeface(Typeface.DEFAULT_BOLD); }
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Theme.PUR_L); bg.setCornerRadius(b.width() / 5f); bg.setBounds(b); bg.draw(canvas);
                p.setTextSize(b.height() * (k.length() > 1 ? 0.38f : 0.5f));
                Paint.FontMetrics fm = p.getFontMetrics();
                canvas.drawText(k, b.centerX(), b.centerY() - (fm.ascent + fm.descent) / 2, p);
            }
            public void setAlpha(int a) {}
            public void setColorFilter(ColorFilter cf) {}
            public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
        letters.put(key, d);
        return d;
    }

    public static void into(final ImageView v, final String url, final String name) {
        v.setTag(url);
        if (url == null || url.isEmpty()) { v.setImageDrawable(letter(v.getContext(), name)); return; }
        Bitmap m = mem.get(url);
        if (m != null) { v.setImageBitmap(m); return; }
        v.setImageDrawable(letter(v.getContext(), name));
        ex.execute(() -> {
            try {
                Bitmap b = mem.get(url);
                if (b == null) {
                    File f = diskFile(url);
                    try {
                        InputStream as = app.getAssets().open("logos/" + f.getName());
                        b = BitmapFactory.decodeStream(as); as.close();
                    } catch (Exception ignored) {}
                    if (b == null && f.exists()) {
                        b = BitmapFactory.decodeFile(f.getAbsolutePath());
                    }
                    if (b == null) {
                        byte[] data = null;
                        for (int t = 0; t < 2 && b == null; t++) {
                            try { data = Net.getBytes(url); } catch (Exception e2) { continue; }
                            BitmapFactory.Options o = new BitmapFactory.Options();
                            o.inJustDecodeBounds = true;
                            BitmapFactory.decodeByteArray(data, 0, data.length, o);
                            o.inJustDecodeBounds = false;
                            int big = Math.max(o.outWidth, o.outHeight);
                            o.inSampleSize = big > 600 ? Math.max(1, big / 300) : 1;
                            b = BitmapFactory.decodeByteArray(data, 0, data.length, o);
                            if (b == null) break; // unsupported format (svg): keep letter tile
                        }
                        if (b != null) {
                            FileOutputStream fos = new FileOutputStream(f);
                            b.compress(Bitmap.CompressFormat.PNG, 90, fos); fos.close();
                        }
                    }
                    if (b != null) mem.put(url, b);
                }
                final Bitmap fb = b;
                main.post(() -> { if (url.equals(v.getTag())) { if (fb != null) v.setImageBitmap(fb); } });
            } catch (Exception ignored) {}
        });
    }

    static File diskFile(String url) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] h = md.digest(url.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : h) sb.append(String.format("%02x", x));
            File dir = new File(app.getCacheDir(), "logos"); dir.mkdirs();
            return new File(dir, sb.toString() + ".png");
        } catch (Exception e) { return new File(app.getCacheDir(), "x.png"); }
    }
}
