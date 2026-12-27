package com.xjcheng.musictageditor.glass.data;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/* 反馈服务接口：http://hu.wwszxc.tax:42378 */
public final class FeedbackApi {
    public static final String BASE = "http://hu.wwszxc.tax:42378";
    public static final String FEEDBACK_URL = BASE + "/api/feedback";

    public interface Callback {
        void onResult(boolean ok, String message);
    }

    private FeedbackApi() {
    }

    public static void submit(final Context context, final String type, final String content, final String contact, final Callback callback) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                String message = "网络连接失败，请稍后重试";
                HttpURLConnection conn = null;
                try {
                    JSONObject json = new JSONObject();
                    json.put("type", type == null ? "feedback" : type);
                    json.put("content", content == null ? "" : content);
                    json.put("contact", contact == null ? "" : contact);
                    json.put("app", "歌词标签");
                    json.put("version", "6.2.15Beta");
                    json.put("device", Build.MANUFACTURER + " " + Build.MODEL);
                    json.put("android", Build.VERSION.RELEASE);
                    json.put("sdk", Build.VERSION.SDK_INT);
                    json.put("time", System.currentTimeMillis());
                    byte[] payload = json.toString().getBytes(StandardCharsets.UTF_8);
                    conn = (HttpURLConnection) new URL(FEEDBACK_URL).openConnection();
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(12000);
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    conn.setRequestProperty("User-Agent", "LyricTag/" + "6.2.6");
                    OutputStream out = conn.getOutputStream();
                    out.write(payload);
                    out.flush();
                    out.close();
                    int code = conn.getResponseCode();
                    InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                    String body = "";
                    if (in != null) {
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            baos.write(buf, 0, n);
                        }
                        in.close();
                        body = new String(baos.toByteArray(), StandardCharsets.UTF_8);
                    }
                    if (code == 200 && body.contains("\"ok\":true")) {
                        ok = true;
                        message = "提交成功，感谢您的反馈";
                    } else if (code == 429) {
                        message = "提交过于频繁，请稍后再试";
                    } else {
                        message = "提交失败（" + code + "），请稍后重试";
                    }
                } catch (Throwable th) {
                    ok = false;
                    message = "网络连接失败，请检查网络后重试";
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
                final boolean finalOk = ok;
                final String finalMsg = message;
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (callback != null) {
                            callback.onResult(finalOk, finalMsg);
                        }
                    }
                });
            }
        }, "mtg-feedback").start();
    }
}
