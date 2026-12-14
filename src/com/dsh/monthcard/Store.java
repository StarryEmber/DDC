package com.dsh.monthcard;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Store {

    public static class Game {
        public String name = "";
        public String reward = "";
        public String pkg = "";
        public int color = 0xFF4C8DFF;
        public long startDay;
        public long expiryDay;
        public boolean hasCard = true;   // 有月卡
        public boolean hasTask = false;  // 有每日任务
        public long boughtDay;           // 买卡那天
        public int days = 30;            // 买了多少天
        public List<Long> done = new ArrayList<Long>();      // 月卡领过的天
        public List<Long> taskDone = new ArrayList<Long>();  // 任务做完的天

        public boolean isDone(long day) {
            return done.contains(Long.valueOf(day));
        }

        public boolean isTaskDone(long day) {
            return taskDone.contains(Long.valueOf(day));
        }

        public void toggle(long day) {
            toggleIn(done, day);
        }

        public void toggleTask(long day) {
            toggleIn(taskDone, day);
        }

        private static void toggleIn(List<Long> list, long day) {
            Long key = Long.valueOf(day);
            if (!list.remove(key)) {
                list.add(key);
                Collections.sort(list);
            }
        }

        public long left(long today) {
            return Calc.left(expiryDay, today);
        }

        public int streak(long today) {
            return Calc.streak(done, today);
        }

        public int taskStreak(long today) {
            return Calc.streak(taskDone, today);
        }

        public int missed(long today) {
            return Calc.missed(done, startDay, today);
        }

        public int taskMissed(long today) {
            return Calc.missed(taskDone, startDay, today);
        }
    }

    private static final String KEY = "games";
    private final SharedPreferences sp;

    public Store(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("monthcard", Context.MODE_PRIVATE);
    }

    public static long today() {
        return Calc.epochDay(System.currentTimeMillis());
    }

    public static long epochDay(long millis) {
        return Calc.epochDay(millis);
    }

    public List<Game> games() {
        List<Game> out = new ArrayList<Game>();
        try {
            JSONArray arr = new JSONArray(sp.getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Game g = new Game();
                g.name = o.optString("name", "");
                g.reward = o.optString("reward", "");
                g.pkg = o.optString("pkg", "");
                g.color = o.optInt("color", 0xFF4C8DFF);
                g.startDay = o.optLong("start", 0);
                g.expiryDay = o.optLong("expiry", 0);
                g.hasCard = o.optBoolean("hasCard", true);
                g.hasTask = o.optBoolean("hasTask", false);
                g.days = o.optInt("days", 30);
                g.boughtDay = o.optLong("bought", g.expiryDay - g.days + 1);
                readDays(o.optJSONArray("done"), g.done);
                readDays(o.optJSONArray("task"), g.taskDone);
                out.add(g);
            }
        } catch (Exception e) {
            // 数据坏了就当空表
        }
        return out;
    }

    private static void readDays(JSONArray arr, List<Long> into) {
        if (arr == null) return;
        for (int i = 0; i < arr.length(); i++) into.add(Long.valueOf(arr.optLong(i)));
    }

    public void save(List<Game> list) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < list.size(); i++) {
            Game g = list.get(i);
            try {
                JSONObject o = new JSONObject();
                o.put("name", g.name);
                o.put("reward", g.reward);
                o.put("pkg", g.pkg);
                o.put("color", g.color);
                o.put("start", g.startDay);
                o.put("expiry", g.expiryDay);
                o.put("hasCard", g.hasCard);
                o.put("hasTask", g.hasTask);
                o.put("days", g.days);
                o.put("bought", g.boughtDay);
                o.put("done", toJson(g.done));
                o.put("task", toJson(g.taskDone));
                arr.put(o);
            } catch (Exception e) {
                // 跳过坏数据
            }
        }
        sp.edit().putString(KEY, arr.toString()).apply();
    }

    private static JSONArray toJson(List<Long> days) {
        JSONArray a = new JSONArray();
        for (int i = 0; i < days.size(); i++) a.put(days.get(i).longValue());
        return a;
    }

    public int hour() {
        return sp.getInt("hour", 21);
    }

    public int minute() {
        return sp.getInt("minute", 0);
    }

    /** 0 = 跟随系统，1 = 浅色，2 = 深色 */
    public int themeMode() {
        return sp.getInt("theme", 0);
    }

    public void setThemeMode(int m) {
        sp.edit().putInt("theme", m).apply();
    }

    public void setRemind(int h, int m) {
        sp.edit().putInt("hour", h).putInt("minute", m).apply();
    }
}
