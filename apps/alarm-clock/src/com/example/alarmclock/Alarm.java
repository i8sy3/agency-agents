package com.example.alarmclock;

import org.json.JSONException;
import org.json.JSONObject;

/** One alarm. days is a bitmask: bit 0 = Monday ... bit 6 = Sunday. 0 = one-shot. */
public class Alarm {
    public int id;
    public int hour;
    public int minute;
    public String label = "";
    public int days;
    public boolean enabled = true;

    static final String[] DAY_SHORT = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    public boolean isRepeating() { return days != 0; }

    public boolean hasDay(int index) { return (days & (1 << index)) != 0; }

    public String daysText() {
        if (days == 0) return "Once";
        if (days == 0x7F) return "Every day";
        if (days == 0x1F) return "Weekdays";
        if (days == 0x60) return "Weekends";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if (hasDay(i)) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(DAY_SHORT[i]);
            }
        }
        return sb.toString();
    }

    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("hour", hour);
        o.put("minute", minute);
        o.put("label", label);
        o.put("days", days);
        o.put("enabled", enabled);
        return o;
    }

    static Alarm fromJson(JSONObject o) {
        Alarm a = new Alarm();
        a.id = o.optInt("id");
        a.hour = o.optInt("hour");
        a.minute = o.optInt("minute");
        a.label = o.optString("label", "");
        a.days = o.optInt("days");
        a.enabled = o.optBoolean("enabled", true);
        return a;
    }
}
