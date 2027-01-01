package com.khi.buttons;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    public static final String NAME = "prefs";

    public static final String MODE_SHAPE = "shape";
    public static final String MODE_WAVE = "wave";
    public static final String MODE_BOTH = "both";

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static String mode(Context c) {
        String m = get(c).getString("unlock_mode", MODE_WAVE);
        if (MODE_SHAPE.equals(m) || MODE_BOTH.equals(m) || MODE_WAVE.equals(m)) return m;
        return MODE_WAVE;
    }

    public static void setMode(Context c, String m) {
        get(c).edit().putString("unlock_mode", m).apply();
    }

    public static boolean isWave(Context c) {
        String m = mode(c);
        return MODE_WAVE.equals(m) || MODE_BOTH.equals(m);
    }

    public static boolean isShape(Context c) {
        String m = mode(c);
        return MODE_SHAPE.equals(m) || MODE_BOTH.equals(m);
    }

    public static String shape(Context c) {
        String s = get(c).getString("shape", "circle");
        if ("v".equals(s) || "z".equals(s)) return s;
        return "circle";
    }

    public static void setShape(Context c, String s) {
        get(c).edit().putString("shape", s).apply();
    }

    public static boolean coverLock(Context c) {
        return get(c).getBoolean("cover_lock", false);
    }

    public static void setCoverLock(Context c, boolean b) {
        get(c).edit().putBoolean("cover_lock", b).apply();
    }

    public static boolean doubleClick(Context c) {
        return get(c).getBoolean("double_click_lock", true);
    }

    public static void setDoubleClick(Context c, boolean b) {
        get(c).edit().putBoolean("double_click_lock", b).apply();
    }

    public static boolean overlay(Context c) {
        return get(c).getBoolean("overlay", false);
    }

    public static void setOverlay(Context c, boolean b) {
        get(c).edit().putBoolean("overlay", b).apply();
    }

    public static String guideShape(Context c) {
        return get(c).getString("guide_shape", "");
    }

    public static void setGuideShape(Context c, String s) {
        get(c).edit().putString("guide_shape", s).apply();
    }
}
