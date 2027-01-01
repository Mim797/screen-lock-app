package com.khi.buttons;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;

public class WaveService extends Service implements SensorEventListener {

    public static final int NOTIF_ID = 1001;
    public static final String CHANNEL_ID = "wave";

    private SensorManager sensorManager;
    private Sensor proximity;
    private PowerManager.WakeLock wakeLock;
    private boolean screenOn = false;
    private boolean listening = false;
    private boolean near = false;
    private long nearAt = 0L;
    private long lastTapAt = 0L;
    private Handler handler = new Handler();

    private final Runnable coverRunnable = new Runnable() {
        @Override
        public void run() {
            if (screenOn && near && Prefs.coverLock(WaveService.this)) {
                Util.lock(WaveService.this);
            }
        }
    };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                screenOn = true;
                near = false;
                nearAt = 0L;
                handler.removeCallbacks(coverRunnable);
                updateSensor();
            } else if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                screenOn = false;
                near = false;
                nearAt = 0L;
                handler.removeCallbacks(coverRunnable);
                updateSensor();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            proximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        }
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        screenOn = pm != null && pm.isInteractive();

        registerReceiver(screenReceiver, new IntentFilter(Intent.ACTION_SCREEN_ON));
        registerReceiver(screenReceiver, new IntentFilter(Intent.ACTION_SCREEN_OFF));

        startForeground(NOTIF_ID, buildNotification());
        updateSensor();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Prefs.isWave(this) && !Prefs.coverLock(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        updateSensor();
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            try {
                nm.notify(NOTIF_ID, buildNotification());
            } catch (Exception e) {
            }
        }
        return START_STICKY;
    }

    private void updateSensor() {
        if (proximity == null || sensorManager == null) return;
        boolean need = (screenOn && Prefs.coverLock(this)) || (!screenOn && Prefs.isWave(this));
        if (need && !listening) {
            try {
                sensorManager.registerListener(this, proximity, SensorManager.SENSOR_DELAY_NORMAL);
                listening = true;
            } catch (Exception e) {
            }
        } else if (!need && listening) {
            try {
                sensorManager.unregisterListener(this);
            } catch (Exception e) {
            }
            listening = false;
        }
    }

    private boolean isNear(float value) {
        if (proximity == null) return value < 1f;
        float max = proximity.getMaximumRange();
        if (max <= 0f) return value < 1f;
        return value < max / 2f;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length == 0) return;
        float value = event.values[0];
        boolean nowNear = isNear(value);
        long now = SystemClock.uptimeMillis();
        if (nowNear && !near) {
            near = true;
            nearAt = now;
            if (screenOn && Prefs.coverLock(this)) {
                handler.removeCallbacks(coverRunnable);
                handler.postDelayed(coverRunnable, 1200);
            }
        } else if (!nowNear && near) {
            near = false;
            handler.removeCallbacks(coverRunnable);
            long dur = now - nearAt;
            if (!screenOn && Prefs.isWave(this) && dur >= 80 && dur <= 1500) {
                if (lastTapAt > 0L && now - lastTapAt <= 4000L) {
                    lastTapAt = 0L;
                    wakeScreen();
                } else {
                    lastTapAt = now;
                }
            }
        }
    }

    private void wakeScreen() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                if (wakeLock == null) {
                    wakeLock = pm.newWakeLock(PowerManager.FULL_WAKE_LOCK
                            | PowerManager.ACQUIRE_CAUSES_WAKEUP
                            | PowerManager.ON_AFTER_RELEASE, "qfl:wake");
                    wakeLock.setReferenceCounted(false);
                }
                wakeLock.acquire(3000);
            }
        } catch (Exception e) {
        }
        try {
            Intent i = new Intent(this, WakeActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
            startActivity(i);
        } catch (Exception e) {
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private Notification buildNotification() {
        String text;
        if (Prefs.coverLock(this) && !Prefs.isWave(this)) {
            text = "قفل بتغطية الحساس يعمل";
        } else if (Prefs.coverLock(this)) {
            text = "إيقاظ الشاشة و قفل التغطية يعملان";
        } else {
            text = "إيقاظ الشاشة باليد يعمل";
        }
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                        "إيقاظ الشاشة بالحساس", NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            return new Notification.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_lock)
                    .setContentTitle("قفل الشاشة")
                    .setContentText(text)
                    .setOngoing(true)
                    .build();
        }
        return new Notification.Builder(this)
                .setSmallIcon(R.drawable.ic_stat_lock)
                .setContentTitle("قفل الشاشة")
                .setContentText(text)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (sensorManager != null && listening) {
            try {
                sensorManager.unregisterListener(this);
            } catch (Exception e) {
            }
        }
        listening = false;
        try {
            unregisterReceiver(screenReceiver);
        } catch (Exception e) {
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
