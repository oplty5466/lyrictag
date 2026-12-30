package com.xjcheng.musictageditor.glass.data;

import com.xjcheng.musictageditor.glass.AppInfo;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import com.xjcheng.musictageditor.glass.EditorActivity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ErrorLog {
    private static final String KEY = "items";
    private static final int MAX = 200;
    private static final String SP = "glass_error_log";

    public static class Entry {
        public long time;
        public String op = "";
        public String path = "";
        public String reason = "";
        public String detail = "";
    }

    private ErrorLog() {
    }

    private static SharedPreferences sp(Context context) {
        return context.getApplicationContext().getSharedPreferences(SP, 0);
    }

    public static void add(Context context, String str, String str2, Throwable th) {
        addRaw(context, str, str2, classify(th), detailOf(th));
    }

    public static void addRaw(Context context, String str, String str2, String str3, String str4) {
        try {
            JSONArray load = load(context);
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("t", System.currentTimeMillis());
            if (str == null) {
                str = "";
            }
            jSONObject.put("op", str);
            if (str2 == null) {
                str2 = "";
            }
            jSONObject.put(EditorActivity.EXTRA_PATH, str2);
            if (str3 == null) {
                str3 = "";
            }
            jSONObject.put("reason", str3);
            if (str4 == null) {
                str4 = "";
            }
            jSONObject.put("detail", str4);
            JSONArray jSONArray = new JSONArray();
            jSONArray.put(jSONObject);
            for (int i = 0; i < load.length() && jSONArray.length() < MAX; i++) {
                JSONObject optJSONObject = load.optJSONObject(i);
                if (optJSONObject != null) {
                    jSONArray.put(optJSONObject);
                }
            }
            sp(context).edit().putString(KEY, jSONArray.toString()).apply();
        } catch (Throwable unused) {
        }
    }

    private static JSONArray load(Context context) {
        try {
            return new JSONArray(sp(context).getString(KEY, "[]"));
        } catch (Throwable unused) {
            return new JSONArray();
        }
    }

    public static List<Entry> list(Context context) {
        ArrayList arrayList = new ArrayList();
        JSONArray load = load(context);
        for (int i = 0; i < load.length(); i++) {
            JSONObject optJSONObject = load.optJSONObject(i);
            if (optJSONObject != null) {
                Entry entry = new Entry();
                entry.time = optJSONObject.optLong("t");
                entry.op = optJSONObject.optString("op");
                entry.path = optJSONObject.optString(EditorActivity.EXTRA_PATH);
                entry.reason = optJSONObject.optString("reason");
                entry.detail = optJSONObject.optString("detail");
                arrayList.add(entry);
            }
        }
        return arrayList;
    }

    public static int count(Context context) {
        return load(context).length();
    }

    public static void clear(Context context) {
        sp(context).edit().remove(KEY).apply();
    }

    private static String detailOf(Throwable th) {
        String str = "";
        if (th == null) {
            return "";
        }
        String message = th.getMessage();
        StringBuilder sb = new StringBuilder();
        sb.append(th.getClass().getSimpleName());
        if (message != null) {
            str = ": " + message;
        }
        sb.append(str);
        return sb.toString();
    }

    public static String classify(Throwable th) {
        if (th == null) {
            return "未知错误";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(th.getClass().getSimpleName());
        sb.append(": ");
        sb.append(th.getMessage() == null ? "" : th.getMessage());
        return classifyMessage(sb.toString().trim());
    }

    public static String classifyMessage(String str) {
        if (str == null) {
            str = "";
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        if (str.contains("只读") || lowerCase.contains("erofs") || lowerCase.contains("read-only file system")) {
            return "文件所在分区是只读的（系统预置文件），无法直接修改";
        }
        if (str.contains("加密") || lowerCase.contains("qmc") || lowerCase.contains("ncm")) {
            return str.contains("加密") ? stripPrefix(str) : "这是音乐平台加密文件，无法修改";
        }
        if (str.contains("暂不支持写回")) {
            return stripPrefix(str);
        }
        if (lowerCase.contains("eacces") || lowerCase.contains("permission denied")) {
            return "没有写入权限（请检查是否开启了「所有文件访问」）";
        }
        if (lowerCase.contains("enospc") || lowerCase.contains("no space left")) {
            return "存储空间不足";
        }
        if (lowerCase.contains("enoent") || lowerCase.contains("no such file") || str.contains("文件不存在")) {
            return "文件不存在，可能已被移动或删除";
        }
        if (str.contains("不是有效") || str.contains("格式异常") || lowerCase.contains("corrupt") || str.contains("moov 大小异常")) {
            return "文件格式异常或已损坏，无法解析标签结构";
        }
        if (str.contains("重名") || str.contains("同名") || lowerCase.contains("rename") || lowerCase.contains("eexist")) {
            return "目标名称已存在或无法重命名";
        }
        if (lowerCase.contains("enoent")) {
            return "文件不存在";
        }
        if (lowerCase.contains("ioexception") || lowerCase.contains("open failed") || lowerCase.contains("eio")) {
            return "读写文件失败（I/O 错误，可能是文件被占用或存储异常）";
        }
        if (lowerCase.contains("outofmemory") || lowerCase.contains("oom")) {
            return "内存不足（文件过大）";
        }
        return "其他错误：" + shortText(str, 90);
    }

    private static String stripPrefix(String str) {
        int i;
        int i2;
        int indexOf = str.indexOf("Exception");
        if (indexOf >= 0 && (i2 = indexOf + 9) < str.length()) {
            str = str.substring(i2).replaceFirst("^:\\s*", "");
        }
        int lastIndexOf = str.lastIndexOf(": ");
        if (lastIndexOf >= 0 && (i = lastIndexOf + 2) < str.length()) {
            str = str.substring(i);
        }
        return shortText(str.trim(), 90);
    }

    private static String shortText(String str, int i) {
        if (str == null) {
            return "";
        }
        String trim = str.replace('\n', ' ').trim();
        if (trim.length() <= i) {
            return trim;
        }
        return trim.substring(0, i) + "...";
    }

    public static String summarize(List<Entry> list) {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (Entry entry : list) {
            Integer num = (Integer) linkedHashMap.get(entry.reason);
            String str = entry.reason;
            int i = 1;
            if (num != null) {
                i = 1 + num.intValue();
            }
            linkedHashMap.put(str, Integer.valueOf(i));
        }
        StringBuilder sb = new StringBuilder();
        for (Object o : linkedHashMap.entrySet()) {
            Map.Entry entry2 = (Map.Entry) o;
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append((String) entry2.getKey());
            sb.append(" ×");
            sb.append(entry2.getValue());
        }
        return sb.toString();
    }

    public static List<Entry> filterSince(Context context, long j) {
        ArrayList arrayList = new ArrayList();
        for (Entry entry : list(context)) {
            if (entry.time >= j) {
                arrayList.add(entry);
            }
        }
        return arrayList;
    }

    /* ===================== 用户行为日志 ===================== */

    public static void event(Context context, String action, String detail, boolean ok) {
        try {
            JSONArray old;
            try {
                old = new JSONArray(sp(context).getString("events", "[]"));
            } catch (Throwable ignored) {
                old = new JSONArray();
            }
            JSONArray next = new JSONArray();
            JSONObject obj = new JSONObject();
            obj.put("t", System.currentTimeMillis());
            obj.put("action", action == null ? "" : action);
            obj.put("detail", detail == null ? "" : detail);
            obj.put("ok", ok);
            next.put(obj);
            for (int i = 0; i < old.length() && next.length() < MAX; i++) {
                JSONObject o = old.optJSONObject(i);
                if (o != null) next.put(o);
            }
            sp(context).edit().putString("events", next.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    private static String buildEvents(Context context) {
        StringBuilder sb = new StringBuilder();
        try {
            JSONArray arr = new JSONArray(sp(context).getString("events", "[]"));
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
            if (arr.length() == 0) return "（暂无行为记录）\n";
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                sb.append(i + 1).append(". ").append(fmt.format(new Date(o.optLong("t"))))
                        .append("  [").append(o.optBoolean("ok") ? "成功" : "失败").append("] ")
                        .append(o.optString("action"));
                String d = o.optString("detail");
                if (d != null && d.length() > 0) sb.append("：").append(d);
                sb.append('\n');
            }
        } catch (Throwable ignored) {
            sb.append("（行为日志读取失败）\n");
        }
        return sb.toString();
    }

    public static String buildReport(Context context) {
        StringBuilder sb = new StringBuilder("歌词标签 v" + AppInfo.VERSION_NAME + " 错误日志\n设备：");
        sb.append(Build.MANUFACTURER);
        sb.append(" ");
        sb.append(Build.MODEL);
        sb.append("\n系统：Android ");
        sb.append(Build.VERSION.RELEASE);
        sb.append("（API ");
        sb.append(Build.VERSION.SDK_INT);
        sb.append("）\n二次重构：洛（UI/前端） & 小林（后端/测试）\n反馈邮箱：3193995466@qq.com\n---- 用户行为日志 ----\n");
        sb.append(buildEvents(context));
        sb.append("---- 错误日志 ----\n");
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
        List<Entry> list = list(context);
        if (list.isEmpty()) {
            sb.append("（暂无错误记录）\n");
        } else {
            int i = 0;
            while (i < list.size()) {
                Entry entry = list.get(i);
                i++;
                sb.append(i);
                sb.append(". ");
                sb.append(simpleDateFormat.format(new Date(entry.time)));
                sb.append("\n   操作：");
                sb.append(entry.op);
                sb.append("\n   文件：");
                sb.append(entry.path);
                sb.append("\n   原因：");
                sb.append(entry.reason);
                sb.append('\n');
                if (entry.detail != null && entry.detail.length() > 0) {
                    sb.append("   原始报错：");
                    sb.append(entry.detail);
                    sb.append('\n');
                }
            }
        }
        return sb.toString();
    }
}
