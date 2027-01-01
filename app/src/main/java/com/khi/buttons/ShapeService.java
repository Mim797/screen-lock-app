package com.khi.buttons;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;

public class ShapeService extends Service {

    public static final int NOTIF_ID = 1003;
    public static final String CHANNEL_ID = "shape";

    private Handler handler = new Handler();
    private boolean scheduled = false;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                scheduleShow();
            }
        }
    };

    private final Runnable showRunnable = new Runnable() {
        @Override
        public void run() {
            scheduled = false;
            if (!Prefs.isShape(ShapeService.this)) return;
            if (DrawUnlockActivity.isShowing) return;
            try {
                KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
                if (km == null) return;
                if (!km.isKeyguardLocked()) return;
                Intent i = new Intent(ShapeService.this, DrawUnlockActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_NO_USER_ACTION
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
            } catch (Exception e) {
            }
        }
    };

    private void scheduleShow() {
        if (scheduled) return;
        scheduled = true;
        handler.removeCallbacks(showRunnable);
        handler.postDelayed(showRunnable, 700);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(NOTIF_ID, buildNotification());
        try {
            registerReceiver(receiver, new IntentFilter(Intent.ACTION_SCREEN_ON));
        } catch (Exception e) {
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Prefs.isShape(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            try {
                nm.notify(NOTIF_ID, buildNotification());
            } catch (Exception e) {
            }
        }
        return START_STICKY;
    }

    private Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                        "فتح برسم شكل", NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            return new Notification.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_lock)
                    .setContentTitle("قفل الشاشة")
                    .setContentText("فتح برسم شكل يعمل")
                    .setOngoing(true)
                    .build();
        }
        return new Notification.Builder(this)
                .setSmallIcon(R.drawable.ic_stat_lock)
                .setContentTitle("قفل الشاشة")
                .setContentText("فتح برسم شكل يعمل")
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        try {
            unregisterReceiver(receiver);
        } catch (Exception e) {
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
