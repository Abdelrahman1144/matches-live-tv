package com.abdo.livetv;

import android.content.Context;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.zip.GZIPInputStream;

public class Net {
    public static final String UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";

    public static byte[] getBytes(String url) throws IOException {
        HttpURLConnection c = null;
        for (int hop = 0; hop < 5; hop++) {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(10000); c.setReadTimeout(20000);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "gzip");
            int code = c.getResponseCode();
            if (code >= 300 && code < 400 && c.getHeaderField("Location") != null) {
                url = new URL(new URL(url), c.getHeaderField("Location")).toString();
                c.disconnect();
                continue;
            }
            break;
        }
        InputStream in;
        try {
            in = c.getInputStream();
        } catch (IOException e) {
            throw e;
        }
        if ("gzip".equalsIgnoreCase(c.getContentEncoding())) in = new GZIPInputStream(in);
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
            return bos.toByteArray();
        } finally {
            in.close(); c.disconnect();
        }
    }

    public static String get(String url) throws IOException {
        return new String(getBytes(url), "UTF-8");
    }

    /* Cached text fetch: returns fresh or cached copy; null when nothing available. */
    public static String cachedGet(Context ctx, String file, String url, boolean force) {
        File f = new File(ctx.getFilesDir(), file);
        if (!force && f.exists()) {
            try { return read(f); } catch (IOException ignored) {}
        }
        try {
            String s = get(url);
            if (s != null && s.length() > 200) {
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(s.getBytes("UTF-8")); fos.close();
                return s;
            }
        } catch (Exception ignored) {}
        if (f.exists()) {
            try { return read(f); } catch (IOException ignored) {}
        }
        return null;
    }

    private static String read(File f) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        FileInputStream in = new FileInputStream(f);
        byte[] b = new byte[16384]; int n;
        while ((n = in.read(b)) != -1) bos.write(b, 0, n);
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }
}
