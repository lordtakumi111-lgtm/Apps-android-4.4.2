package com.lite.ytclient;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Cargador de miniaturas mínimo, con caché pequeña para tablets de poca RAM. */
final class Thumbs {
    private Thumbs() {}

    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>(3 * 1024 * 1024) {
                @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
            };
    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);
    private static final Handler UI = new Handler(Looper.getMainLooper());

    static void load(final ImageView v, final String url) {
        v.setTag(url);
        v.setImageBitmap(null);
        if (url == null) return;
        Bitmap cached = CACHE.get(url);
        if (cached != null) { v.setImageBitmap(cached); return; }
        POOL.execute(new Runnable() {
            @Override public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(15000);
                    InputStream in = c.getInputStream();
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inPreferredConfig = Bitmap.Config.RGB_565;
                    final Bitmap b = BitmapFactory.decodeStream(in, null, o);
                    in.close();
                    c.disconnect();
                    if (b == null) return;
                    CACHE.put(url, b);
                    UI.post(new Runnable() {
                        @Override public void run() {
                            if (url.equals(v.getTag())) v.setImageBitmap(b);
                        }
                    });
                } catch (Throwable ignored) { }
            }
        });
    }
}
