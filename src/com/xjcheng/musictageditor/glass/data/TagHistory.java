package com.xjcheng.musictageditor.glass.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.xjcheng.musictageditor.glass.EditorActivity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public final class TagHistory {
    private static final String KEY = "items";
    private static final int MAX = 300;
    private static final String SP = "glass_tag_history";

    private TagHistory() {
    }

    private static SharedPreferences sp(Context context) {
        return context.getApplicationContext().getSharedPreferences(SP, 0);
    }

    private static JSONArray load(Context context) {
        try {
            return new JSONArray(sp(context).getString(KEY, "[]"));
        } catch (Throwable unused) {
            return new JSONArray();
        }
    }

    public static void add(Context context, String str, String str2) {
        if (str == null) {
            return;
        }
        try {
            JSONArray load = load(context);
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("t", System.currentTimeMillis());
            jSONObject.put(EditorActivity.EXTRA_PATH, str);
            if (str2 == null) {
                str2 = "";
            }
            jSONObject.put("msg", str2);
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

    public static List<String> list(Context context, String str) {
        ArrayList arrayList = new ArrayList();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);
        JSONArray load = load(context);
        for (int i = 0; i < load.length(); i++) {
            JSONObject optJSONObject = load.optJSONObject(i);
            if (optJSONObject != null && (str == null || str.equals(optJSONObject.optString(EditorActivity.EXTRA_PATH)))) {
                arrayList.add(simpleDateFormat.format(new Date(optJSONObject.optLong("t"))) + "\u3000" + optJSONObject.optString("msg"));
            }
        }
        return arrayList;
    }

    public static void clear(Context context) {
        sp(context).edit().remove(KEY).apply();
    }
}
