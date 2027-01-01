package com.khi.buttons;

import android.content.Context;
import android.content.Intent;

public class Services {

    public static void refresh(Context context) {
        Context c = context.getApplicationContext();
        boolean wave = Prefs.isWave(c) || Prefs.coverLock(c);
        toggle(c, WaveService.class, wave);
        toggle(c, OverlayService.class, Prefs.overlay(c) && Util.canOverlay(c));
        toggle(c, ShapeService.class, Prefs.isShape(c));
    }

    private static void toggle(Context c, Class<?> cls, boolean on) {
        try {
            Intent intent = new Intent(c, cls);
            if (on) {
                c.startService(intent);
            } else {
                c.stopService(intent);
            }
        } catch (Exception e) {
        }
    }
}
