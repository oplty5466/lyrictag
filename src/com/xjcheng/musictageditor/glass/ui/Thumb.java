package com.xjcheng.musictageditor.glass.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Thumb {
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(16777216) {

        @Override
        public int sizeOf(String str, Bitmap bitmap) {
            return bitmap.getByteCount();
        }
    };
    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Loader {
        Bitmap load();
    }

    private Thumb() {
    }

    public static Bitmap memGet(String str) {
        return CACHE.get(str);
    }

    public static void memPut(String str, Bitmap bitmap) {
        if (bitmap != null) {
            CACHE.put(str, bitmap);
        }
    }

    public static void load(final String str, final ImageView imageView, final Loader loader) {
        if (str == null) {
            imageView.setTag(null);
            imageView.setImageDrawable(null);
            return;
        }
        Bitmap bitmap = CACHE.get(str);
        imageView.setTag(str);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            imageView.setImageBitmap(null);
            POOL.execute(new Runnable() {
                @Override
                public void run() {
                    Bitmap loaded = null;
                    try {
                        loaded = loader.load();
                    } catch (Throwable unused) {
                    }
                    final Bitmap bitmap2 = loaded;
                    if (bitmap2 != null) {
                        Thumb.CACHE.put(str, bitmap2);
                    }
                    Thumb.MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!str.equals(imageView.getTag()) || bitmap2 == null) {
                                return;
                            }
                            imageView.setImageBitmap(bitmap2);
                        }
                    });
                }
            });
        }
    }

    public static void loadUrl(ImageView imageView, final String str) {
        if (str == null || str.isEmpty()) {
            imageView.setTag(null);
            return;
        }
        load("url:" + str, imageView, new Loader() {
            @Override
            public Bitmap load() {
                return Thumb.fetchUrl(str);
            }
        });
    }

    /** 优先加载主链接，失败时自动回退到备份链接；两者都失败时保留原有占位图。 */
    public static void loadUrlWithFallback(ImageView imageView, final String primary, final String fallback) {
        if ((primary == null || primary.isEmpty()) && (fallback == null || fallback.isEmpty())) {
            imageView.setTag(null);
            return;
        }
        if (primary == null || primary.isEmpty()) {
            loadUrl(imageView, fallback);
            return;
        }
        load("urlfb:" + primary + "|" + fallback, imageView, new Loader() {
            @Override
            public Bitmap load() {
                Bitmap b = Thumb.fetchUrl(primary);
                if (b == null && fallback != null && !fallback.isEmpty()) {
                    b = Thumb.fetchUrl(fallback);
                }
                return b;
            }
        });
    }

    private static Bitmap fetchUrl(String str) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(str).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) Chrome/120 Mobile Safari/537.36");
            InputStream inputStream = conn.getInputStream();
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = inputStream.read(buf)) > 0) {
                byteArrayOutputStream.write(buf, 0, n);
            }
            inputStream.close();
            return decode(byteArrayOutputStream.toByteArray(), 160);
        } catch (Throwable unused) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public static Bitmap decode(byte[] bArr, int i) {
        if (bArr != null && bArr.length != 0) {
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                int i2 = 1;
                options.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(bArr, 0, bArr.length, options);
                while (true) {
                    int i3 = i * 2;
                    if (options.outWidth / i2 <= i3 || options.outHeight / i2 <= i3) {
                        break;
                    }
                    i2 *= 2;
                }
                BitmapFactory.Options options2 = new BitmapFactory.Options();
                options2.inSampleSize = i2;
                return BitmapFactory.decodeByteArray(bArr, 0, bArr.length, options2);
            } catch (Throwable unused) {
            }
        }
        return null;
    }
}
