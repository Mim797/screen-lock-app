package com.khi.buttons;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.media.AudioManager;
import android.provider.Settings;
import android.widget.Toast;

public class Util {

    public static boolean isAdminActive(Context c) {
        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName cn = new ComponentName(c, AdminReceiver.class);
        return dpm != null && dpm.isAdminActive(cn);
    }

    public static void lock(Context c) {
        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName cn = new ComponentName(c, AdminReceiver.class);
        if (dpm != null && dpm.isAdminActive(cn)) {
            try {
                dpm.lockNow();
            } catch (Exception e) {
            }
        } else {
            try {
                Toast.makeText(c.getApplicationContext(), "فعّل صلاحية القفل من التطبيق أولًا", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
            }
        }
    }

    public static void volume(Context c, int dir) {
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI);
        } catch (Exception e) {
        }
    }

    public static boolean canOverlay(Context c) {
        try {
            return Settings.canDrawOverlays(c);
        } catch (Exception e) {
            return false;
        }
    }

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
