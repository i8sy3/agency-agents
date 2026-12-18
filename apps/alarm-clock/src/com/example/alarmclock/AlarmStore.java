package com.example.alarmclock;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Persists alarms as JSON in SharedPreferences. */
public final class AlarmStore {
    private static final String PREFS = "alarms";
    private static final String KEY = "list";
    private static final String KEY_NEXT_ID = "next_id";

    private AlarmStore() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<Alarm> load(Context c) {
        List<Alarm> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(c).getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) list.add(Alarm.fromJson(arr.getJSONObject(i)));
        } catch (JSONException ignored) {
        }
        Collections.sort(list, new Comparator<Alarm>() {
            @Override public int compare(Alarm a, Alarm b) {
                return (a.hour * 60 + a.minute) - (b.hour * 60 + b.minute);
            }
        });
        return list;
    }

    public static void save(Context c, List<Alarm> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Alarm a : list) arr.put(a.toJson());
        } catch (JSONException ignored) {
        }
        prefs(c).edit().putString(KEY, arr.toString()).apply();
    }

    public static Alarm find(Context c, int id) {
        for (Alarm a : load(c)) if (a.id == id) return a;
        return null;
    }

    public static void put(Context c, Alarm alarm) {
        List<Alarm> list = load(c);
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == alarm.id) { list.set(i, alarm); replaced = true; break; }
        }
        if (!replaced) list.add(alarm);
        save(c, list);
    }

    public static void remove(Context c, int id) {
        List<Alarm> list = load(c);
        for (int i = list.size() - 1; i >= 0; i--) if (list.get(i).id == id) list.remove(i);
        save(c, list);
    }

    public static int newId(Context c) {
        int id = prefs(c).getInt(KEY_NEXT_ID, 1);
        prefs(c).edit().putInt(KEY_NEXT_ID, id + 1).apply();
        return id;
    }
}
