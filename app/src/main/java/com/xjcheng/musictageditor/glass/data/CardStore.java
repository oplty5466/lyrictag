package com.xjcheng.musictageditor.glass.data;

import com.xjcheng.musictageditor.glass.AppInfo;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONObject;

/* 卡密验证与加密验证文件（存放于 /storage/emulated/0/.LyricTagData/verify.dat，卸载后保留） */
public final class CardStore {
    public static final String BASE = Endpoint.base();
    public static final String DIR_NAME = ".LyricTagData";
    public static final String FILE_NAME = "verify.dat";

    public static class Result {
        public boolean ok;
        public boolean networkError;
        public String message = "";
        public long expireAt = 0L;
        public String expireText = "";
        public String code = "";
    }

    private CardStore() {
    }

    public static String deviceId(Context context) {
        try {
            String id = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (id != null && id.length() >= 6) {
                return id;
            }
        } catch (Throwable ignored) {
        }
        try {
            return "dev-" + Build.MANUFACTURER + "-" + Build.MODEL + "-" + Build.ID;
        } catch (Throwable ignored2) {
            return "dev-unknown";
        }
    }

    private static File dir(Context context) {
        File d = new File(Environment.getExternalStorageDirectory(), DIR_NAME);
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static File verifyFile(Context context) {
        return new File(dir(context), FILE_NAME);
    }

    private static File backupFile(Context context) {
        return new File(context.getFilesDir(), "verify_backup.dat");
    }

    public static void saveCode(Context context, String code) {
        try {
            context.getSharedPreferences("card_store", Context.MODE_PRIVATE).edit().putString("card_code", code == null ? "" : code).apply();
        } catch (Throwable ignored) {
        }
    }

    public static String savedCode(Context context) {
        try {
            return context.getSharedPreferences("card_store", Context.MODE_PRIVATE).getString("card_code", "");
        } catch (Throwable th) {
            return "";
        }
    }

    public static boolean hasSaved(Context context) {
        try {
            if (verifyFile(context).isFile() && verifyFile(context).length() > 8) {
                return true;
            }
            File bk = backupFile(context);
            return bk.isFile() && bk.length() > 8;
        } catch (Throwable th) {
            return false;
        }
    }

    private static String readVerifyFile(Context context) {
        String raw = null;
        try {
            File f = verifyFile(context);
            if (f.isFile() && f.length() > 8) {
                raw = readText(f);
            }
        } catch (Throwable ignored) {
        }
        if (isValidVerifyJson(raw)) {
            return raw;
        }
        try {
            File bk = backupFile(context);
            if (bk.isFile() && bk.length() > 8) {
                String braw = readText(bk);
                if (isValidVerifyJson(braw)) {
                    try {
                        writeText(verifyFile(context), braw);
                    } catch (Throwable ignored2) {
                    }
                    return braw;
                }
            }
        } catch (Throwable ignored3) {
        }
        return raw;
    }

    private static boolean isValidVerifyJson(String raw) {
        if (raw == null || raw.length() == 0) {
            return false;
        }
        try {
            JSONObject fo = new JSONObject(raw);
            return fo.optString("code", "").length() > 0 && fo.optString("blob", "").length() > 8;
        } catch (Throwable th) {
            return false;
        }
    }

    private static void writeText(File f, String text) throws Exception {
        File parent = f.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        FileOutputStream fos = new FileOutputStream(f, false);
        try {
            fos.write(text.getBytes(StandardCharsets.UTF_8));
            fos.flush();
            try {
                fos.getFD().sync();
            } catch (Throwable ignored) {
            }
        } finally {
            try {
                fos.close();
            } catch (Throwable ignored) {
            }
        }
    }

    public static Result verifyAndSave(Context context, String code, String device) {
        Result r = new Result();
        try {
            JSONObject body = new JSONObject();
            body.put("code", code);
            body.put("device", device);
            String resp = httpPost(BASE + "/api/card/verify", body.toString());
            if (resp == null) {
                r.networkError = true;
                r.message = "无法连接验证服务器，请检查网络后重试";
                return r;
            }
            JSONObject j = new JSONObject(resp);
            r.code = j.optString("code", "");
            if (!j.optBoolean("ok", false)) {
                r.message = j.optString("message", "卡密验证失败");
                return r;
            }
            String keyHex = j.optString("key", "");
            String token = j.optString("token", "");
            long expireAt = j.optLong("expireAt", 0L);
            boolean savedOk = false;
            try {
                saveCode(context, code);
                JSONObject payload = new JSONObject();
                payload.put("code", code);
                payload.put("device", device);
                payload.put("token", token);
                payload.put("expireAt", expireAt);
                byte[] key = hexToBytes(keyHex);
                byte[] iv = new byte[16];
                new SecureRandom().nextBytes(iv);
                byte[] cipherText = aes(Cipher.ENCRYPT_MODE, key, iv, payload.toString().getBytes(StandardCharsets.UTF_8));
                byte[] merged = new byte[iv.length + cipherText.length];
                System.arraycopy(iv, 0, merged, 0, iv.length);
                System.arraycopy(cipherText, 0, merged, iv.length, cipherText.length);
                JSONObject fileObj = new JSONObject();
                fileObj.put("code", code);
                fileObj.put("blob", Base64.encodeToString(merged, Base64.NO_WRAP));
                String fileText = fileObj.toString();
                File f = verifyFile(context);
                try {
                    writeText(f, fileText);
                    savedOk = f.isFile() && f.length() > 8;
                } catch (Throwable ignoredWrite) {
                }
                try {
                    File bk = backupFile(context);
                    writeText(bk, fileText);
                    if (bk.isFile() && bk.length() > 8) {
                        savedOk = true;
                    }
                } catch (Throwable ignoredBackup) {
                }
            } catch (Throwable ignored) {
            }
            r.ok = true;
            r.expireAt = expireAt;
            r.expireText = j.optString("expireText", "");
            r.message = savedOk ? j.optString("message", "验证成功") : "验证成功，但本地授权文件写入失败，请授予存储权限";
            return r;
        } catch (Throwable th) {
            r.networkError = true;
            r.message = "验证失败：网络异常，请稍后重试";
            return r;
        }
    }

    public static Result checkSaved(Context context, String device) {
        Result r = new Result();
        try {
            String raw = readVerifyFile(context);
            if (raw == null || raw.length() == 0) {
                r.message = "未找到本地验证文件";
                return r;
            }
            JSONObject fo = new JSONObject(raw);
            String code = fo.optString("code", "");
            String blob = fo.optString("blob", "");
            if (code.length() == 0 || blob.length() == 0) {
                r.message = "本地验证文件无效";
                return r;
            }
            JSONObject body = new JSONObject();
            body.put("code", code);
            body.put("device", device);
            body.put("blob", blob);
            String resp = httpPost(BASE + "/api/card/check", body.toString());
            if (resp == null) {
                r.networkError = true;
                r.message = "无法连接验证服务器";
                return r;
            }
            JSONObject j = new JSONObject(resp);
            r.ok = j.optBoolean("ok", false);
            r.code = j.optString("code", "");
            r.message = j.optString("message", "");
            r.expireAt = j.optLong("expireAt", 0L);
            r.expireText = j.optString("expireText", "");
            return r;
        } catch (Throwable th) {
            r.message = "本地验证文件读取失败";
            return r;
        }
    }

    static byte[] aes(int mode, byte[] key, byte[] iv, byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(mode, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        return cipher.doFinal(data);
    }

    public static byte[] hexToBytes(String hex) {
        if (hex == null) {
            return new byte[0];
        }
        String h = hex.trim();
        int len = h.length() / 2;
        byte[] out = new byte[len];
        for (int i = 0; i < len; i++) {
            out[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    static String readText(File file) throws Exception {
        FileInputStream fis = new FileInputStream(file);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = fis.read(buf)) > 0) {
            baos.write(buf, 0, n);
        }
        fis.close();
        return new String(baos.toByteArray(), StandardCharsets.UTF_8);
    }

    public static String httpGet(String url, int connectTimeout, int readTimeout) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setRequestProperty("User-Agent", AppInfo.USER_AGENT);
            if (conn.getResponseCode() != 200) {
                return null;
            }
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            in.close();
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable th) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public static String httpPost(String url, String json) {
        HttpURLConnection conn = null;
        try {
            byte[] payload = json.getBytes(StandardCharsets.UTF_8);
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(8000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("User-Agent", AppInfo.USER_AGENT);
            OutputStream out = conn.getOutputStream();
            out.write(payload);
            out.flush();
            out.close();
            int code = conn.getResponseCode();
            InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            in.close();
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable th) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
