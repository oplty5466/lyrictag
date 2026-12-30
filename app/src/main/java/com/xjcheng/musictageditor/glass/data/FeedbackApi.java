package com.xjcheng.musictageditor.glass.data;

import com.xjcheng.musictageditor.glass.AppInfo;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Base64;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/* 用户反馈：自由文字 + 可选错误日志 + 最多 5 张图片（每张压缩/校验到不超过 3MB）。 */
public final class FeedbackApi {
    public static final String FEEDBACK_URL = CardStore.BASE + "/api/feedback";
    private static final int MAX_IMAGE_BYTES = 3 * 1024 * 1024;
    private static final int MAX_IMAGES = 5;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Callback {
        void onResult(boolean ok, String message);
    }

    private FeedbackApi() {
    }

    private static void postResult(final Callback callback, final boolean ok, final String message) {
        if (callback == null) {
            return;
        }
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                callback.onResult(ok, message == null ? "" : message);
            }
        });
    }

    public static void submit(final Context context, final String content, final String logs, final String contact, final List<Uri> images, final Callback callback) {
        if (context == null) {
            postResult(callback, false, "上下文无效");
            return;
        }
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject root = new JSONObject();
                    root.put("type", "feedback");
                    root.put("app", "歌词标签");
                    root.put("version", versionName(app));
                    root.put("device", CardStore.deviceId(app));
                    root.put("android", Build.VERSION.RELEASE == null ? "" : Build.VERSION.RELEASE);
                    root.put("sdk", String.valueOf(Build.VERSION.SDK_INT));
                    root.put("time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new Date()));
                    root.put("content", content == null ? "" : content);
                    root.put("logs", logs == null ? "" : logs);
                    root.put("contact", contact == null ? "" : contact);
                    JSONArray arr = new JSONArray();
                    if (images != null && !images.isEmpty()) {
                        if (images.size() > MAX_IMAGES) {
                            postResult(callback, false, "最多只能附带 5 张图片");
                            return;
                        }
                        for (int i = 0; i < images.size(); i++) {
                            Uri uri = images.get(i);
                            if (uri == null) {
                                continue;
                            }
                            byte[] raw = readAll(app.getContentResolver(), uri);
                            if (raw == null || raw.length == 0) {
                                postResult(callback, false, "第 " + (i + 1) + " 张图片读取失败");
                                return;
                            }
                            String mime = detectMime(raw);
                            String originalName = displayName(app, uri, i);
                            byte[] finalBytes;
                            String finalMime;
                            String finalName = originalName;
                            if (isDirectImage(mime) && raw.length <= MAX_IMAGE_BYTES) {
                                finalBytes = raw;
                                finalMime = mime;
                            } else {
                                byte[] compressed = compressToLimit(raw);
                                if (compressed == null || compressed.length == 0) {
                                    if (mime == null) {
                                        postResult(callback, false, "第 " + (i + 1) + " 张图片格式不支持或已损坏，请更换 JPG、PNG 等普通图片");
                                    } else {
                                        postResult(callback, false, "第 " + (i + 1) + " 张图片过大或已损坏，无法压缩到 3MB 以内，请更换图片");
                                    }
                                    return;
                                }
                                if (compressed.length > MAX_IMAGE_BYTES) {
                                    postResult(callback, false, "第 " + (i + 1) + " 张图片过大，无法压缩到 3MB 以内，请更换图片");
                                    return;
                                }
                                finalBytes = compressed;
                                finalMime = "image/jpeg";
                                finalName = jpegName(originalName, i);
                            }
                            if (finalBytes.length > MAX_IMAGE_BYTES) {
                                postResult(callback, false, "第 " + (i + 1) + " 张图片超过 3MB");
                                return;
                            }
                            JSONObject o = new JSONObject();
                            o.put("name", finalName);
                            o.put("mime", finalMime);
                            o.put("data", Base64.encodeToString(finalBytes, Base64.NO_WRAP));
                            arr.put(o);
                        }
                    }
                    root.put("images", arr);
                    byte[] payload = root.toString().getBytes(StandardCharsets.UTF_8);
                    HttpURLConnection conn = null;
                    try {
                        conn = (HttpURLConnection) new URL(FEEDBACK_URL).openConnection();
                        conn.setConnectTimeout(15000);
                        conn.setReadTimeout(120000);
                        conn.setRequestMethod("POST");
                        conn.setDoOutput(true);
                        conn.setFixedLengthStreamingMode(payload.length);
                        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                        conn.setRequestProperty("User-Agent", AppInfo.USER_AGENT);
                        OutputStream out = conn.getOutputStream();
                        out.write(payload);
                        out.flush();
                        out.close();
                        int code = conn.getResponseCode();
                        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                        String resp = "";
                        if (in != null) {
                            ByteArrayOutputStream baos = new ByteArrayOutputStream();
                            byte[] buf = new byte[8192];
                            int n;
                            while ((n = in.read(buf)) > 0) {
                                baos.write(buf, 0, n);
                            }
                            in.close();
                            resp = new String(baos.toByteArray(), StandardCharsets.UTF_8);
                        }
                        String msg = "";
                        boolean ok = false;
                        try {
                            JSONObject rj = new JSONObject(resp);
                            ok = rj.optBoolean("ok", false);
                            msg = rj.optString("message", "");
                        } catch (Throwable ignored) {
                        }
                        if (code == 413) {
                            postResult(callback, false, "图片体积过大，请减少图片数量或使用更小的图片");
                            return;
                        }
                        if (ok) {
                            postResult(callback, true, msg.length() > 0 ? msg : "反馈已收到，感谢您的反馈。");
                        } else {
                            if (msg.length() == 0) {
                                msg = code == 429 ? "提交过于频繁，请稍后再试" : "提交失败（HTTP " + code + "）";
                            }
                            postResult(callback, false, msg);
                        }
                    } catch (Throwable th) {
                        postResult(callback, false, "网络连接失败，请检查网络后重试");
                    } finally {
                        if (conn != null) {
                            conn.disconnect();
                        }
                    }
                } catch (Throwable th) {
                    postResult(callback, false, "提交失败：" + (th.getMessage() == null ? "未知错误" : th.getMessage()));
                }
            }
        }, "mtg-feedback").start();
    }

    private static String versionName(Context context) {
        try {
            String v = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
            return v == null ? AppInfo.VERSION_NAME : v;
        } catch (Throwable th) {
            return AppInfo.VERSION_NAME;
        }
    }

    private static byte[] readAll(ContentResolver resolver, Uri uri) {
        InputStream in = null;
        try {
            in = resolver.openInputStream(uri);
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            int total = 0;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 40 * 1024 * 1024) {
                    return null;
                }
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        } catch (Throwable th) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static boolean isDirectImage(String mime) {
        return "image/jpeg".equals(mime) || "image/png".equals(mime) || "image/gif".equals(mime) || "image/webp".equals(mime);
    }

    private static String jpegName(String name, int index) {
        String base = name == null ? "" : name.trim();
        int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        int dot = base.lastIndexOf('.');
        if (dot > 0) {
            base = base.substring(0, dot);
        }
        if (base.length() == 0) {
            base = "image_" + (index + 1);
        }
        return base + ".jpg";
    }

    private static String detectMime(byte[] b) {
        if (b == null || b.length < 4) {
            return null;
        }
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47 && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "image/png";
        }
        if (b.length >= 4 && b[0] == 0x47 && b[1] == 0x49 && b[2] == 0x46 && b[3] == 0x38) {
            return "image/gif";
        }
        if (b.length >= 12 && b[0] == 0x52 && b[1] == 0x49 && b[2] == 0x46 && b[3] == 0x46 && b[8] == 0x57 && b[9] == 0x45 && b[10] == 0x42 && b[11] == 0x50) {
            return "image/webp";
        }
        if (b.length >= 14 && b[0] == 0x42 && b[1] == 0x4D) {
            return "image/bmp";
        }
        if (b.length >= 12 && b[4] == 0x66 && b[5] == 0x74 && b[6] == 0x79 && b[7] == 0x70) {
            String brand = new String(b, 8, 4, StandardCharsets.US_ASCII).toLowerCase(Locale.ROOT);
            if ("avif".equals(brand) || "avis".equals(brand)) {
                return "image/avif";
            }
            if ("heic".equals(brand) || "heix".equals(brand) || "hevc".equals(brand) || "hevx".equals(brand)
                    || "heim".equals(brand) || "heis".equals(brand) || "hevm".equals(brand) || "hevs".equals(brand)
                    || "mif1".equals(brand) || "msf1".equals(brand)) {
                return "image/heic";
            }
        }
        if (b.length >= 4 && ((b[0] == 0x49 && b[1] == 0x49 && b[2] == 0x2A && b[3] == 0x00)
                || (b[0] == 0x4D && b[1] == 0x4D && b[2] == 0x00 && b[3] == 0x2A))) {
            return "image/tiff";
        }
        return null;
    }

    private static byte[] compressToLimit(byte[] raw) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(raw, 0, raw.length, bounds);
            int w = bounds.outWidth;
            int h = bounds.outHeight;
            if (w <= 0 || h <= 0) {
                return null;
            }
            int maxSide = 2400;
            int sample = 1;
            while (Math.max(w, h) / sample > maxSide) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length, opts);
            if (bmp == null) {
                return null;
            }
            for (int attempt = 0; attempt < 6; attempt++) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                int quality = attempt == 0 ? 88 : (attempt == 1 ? 80 : (attempt == 2 ? 72 : (attempt == 3 ? 64 : 55)));
                bmp.compress(Bitmap.CompressFormat.JPEG, quality, baos);
                byte[] out = baos.toByteArray();
                if (out.length <= MAX_IMAGE_BYTES) {
                    bmp.recycle();
                    return out;
                }
                if (attempt >= 3) {
                    int nw = Math.max(320, bmp.getWidth() * 3 / 4);
                    int nh = Math.max(320, bmp.getHeight() * 3 / 4);
                    Bitmap scaled = Bitmap.createScaledBitmap(bmp, nw, nh, true);
                    if (scaled != bmp) {
                        bmp.recycle();
                        bmp = scaled;
                    }
                }
            }
            bmp.recycle();
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String displayName(Context context, Uri uri, int index) {
        String name = "";
        Cursor c = null;
        try {
            c = context.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                name = c.getString(0);
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                c.close();
            }
        }
        if (name == null || name.trim().length() == 0) {
            name = "image_" + (index + 1) + ".jpg";
        }
        return name;
    }
}
