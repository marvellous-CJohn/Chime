package com.duration.alarm;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class AlarmStore {
    private static final String PREF = "alarms";
    private static final String KEY_ITEMS = "items";
    private static final String KEY_NEXT_ID = "next_id";

    private AlarmStore() {
    }

    public static int nextId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        int id = prefs.getInt(KEY_NEXT_ID, 1);
        prefs.edit().putInt(KEY_NEXT_ID, id + 1).apply();
        return id;
    }

    public static List<AlarmItem> load(Context context) {
        ArrayList<AlarmItem> items = new ArrayList<>();
        String raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_ITEMS, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                items.add(new AlarmItem(
                        o.getInt("id"),
                        o.optString("name", ""),
                        o.getLong("durationSeconds"),
                        o.getLong("plannedAt"),
                        o.getInt("soundIndex"),
                        o.getBoolean("enabled")
                ));
            }
        } catch (Exception ignored) {
        }
        return items;
    }

    public static void save(Context context, List<AlarmItem> items) {
        JSONArray array = new JSONArray();
        try {
            for (AlarmItem item : items) {
                JSONObject o = new JSONObject();
                o.put("id", item.id);
                o.put("name", item.name == null ? "" : item.name);
                o.put("durationSeconds", item.durationSeconds);
                o.put("plannedAt", item.plannedAt);
                o.put("soundIndex", item.soundIndex);
                o.put("enabled", item.enabled);
                array.put(o);
            }
        } catch (Exception ignored) {
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ITEMS, array.toString())
                .apply();
    }

    public static AlarmItem find(Context context, int id) {
        for (AlarmItem item : load(context)) {
            if (item.id == id) return item;
        }
        return null;
    }

    public static void upsert(Context context, AlarmItem item) {
        List<AlarmItem> items = load(context);
        boolean found = false;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == item.id) {
                items.set(i, item);
                found = true;
                break;
            }
        }
        if (!found) items.add(0, item);
        save(context, items);
    }

    public static void setEnabled(Context context, int id, boolean enabled) {
        List<AlarmItem> items = load(context);
        for (AlarmItem item : items) {
            if (item.id == id) {
                item.enabled = enabled;
                if (enabled) {
                    item.plannedAt = System.currentTimeMillis() + item.durationSeconds * 1000L;
                }
            }
        }
        save(context, items);
    }

    public static void delete(Context context, int id) {
        List<AlarmItem> items = load(context);
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).id == id) {
                items.remove(i);
            }
        }
        save(context, items);
    }
}
