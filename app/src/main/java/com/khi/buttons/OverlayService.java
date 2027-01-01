package com.khi.buttons;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class OverlayService extends Service {

    public static final int NOTIF_ID = 1002;
    public static final String CHANNEL_ID = "overlay";

    private WindowManager wm;
    private View panel;
    private View edgeBar;
    private WindowManager.LayoutParams panelParams;
    private WindowManager.LayoutParams edgeParams;
    private Handler handler = new Handler();
    private long lastLockTap = 0L;
    private long lastBarTap = 0L;

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        if (wm == null || !Util.canOverlay(this)) {
            stopSelf();
            return;
        }
        startForeground(NOTIF_ID, buildNotification());
        try {
            addPanel();
            addEdgeBar();
        } catch (Exception e) {
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Prefs.overlay(this) || !Util.canOverlay(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    private int overlayType() {
        if (Build.VERSION.SDK_INT >= 26) return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        return WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void addPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xCC1E1E1E);
        bg.setCornerRadius(Util.dp(this, 14));
        box.setBackground(bg);
        int p = Util.dp(this, 4);
        box.setPadding(p, p, p, p);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        TextView handle = makeText("⠿");
        handle.setTextSize(18);
        buildDrag(handle);
        box.addView(handle);

        TextView volUp = makeText("🔊+");
        setRepeat(volUp, 1);
        box.addView(volUp);

        TextView volDown = makeText("🔊−");
        setRepeat(volDown, -1);
        box.addView(volDown);

        TextView lockBtn = makeText("🔒");
        lockBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long now = SystemClock.uptimeMillis();
                if (lastLockTap > 0L && now - lastLockTap <= 450L) {
                    lastLockTap = 0L;
                    Util.lock(OverlayService.this);
                } else {
                    lastLockTap = now;
                }
            }
        });
        box.addView(lockBtn);

        panelParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.TOP | Gravity.LEFT;
        panelParams.x = Util.dp(this, 10);
        panelParams.y = Util.dp(this, 120);

        panel = box;
        wm.addView(panel, panelParams);
    }

    private void addEdgeBar() {
        edgeBar = new View(this);
        edgeBar.setBackgroundColor(0x9916A34A);
        edgeParams = new WindowManager.LayoutParams(
                Util.dp(this, 4),
                Util.dp(this, 140),
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        edgeParams.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        edgeParams.x = 0;
        edgeParams.y = 0;
        edgeBar.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    long now = SystemClock.uptimeMillis();
                    if (lastBarTap > 0L && now - lastBarTap <= 600L) {
                        lastBarTap = 0L;
                        Util.lock(OverlayService.this);
                    } else {
                        lastBarTap = now;
                    }
                }
                return true;
            }
        });
        wm.addView(edgeBar, edgeParams);
    }

    private void buildDrag(final View handle) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            float startX, startY, downX, downY;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    startX = panelParams.x;
                    startY = panelParams.y;
                    downX = e.getRawX();
                    downY = e.getRawY();
                    return true;
                } else if (a == MotionEvent.ACTION_MOVE) {
                    panelParams.x = (int) (startX + (e.getRawX() - downX));
                    panelParams.y = (int) (startY + (e.getRawY() - downY));
                    try {
                        if (panel != null) wm.updateViewLayout(panel, panelParams);
                    } catch (Exception ex) {
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private void setRepeat(final TextView btn, final int dir) {
        final boolean[] running = new boolean[] { false };
        final Runnable[] holder = new Runnable[1];
        holder[0] = new Runnable() {
            @Override
            public void run() {
                if (!running[0]) return;
                Util.volume(OverlayService.this, dir);
                handler.postDelayed(holder[0], 180);
            }
        };
        btn.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    running[0] = true;
                    Util.volume(OverlayService.this, dir);
                    handler.postDelayed(holder[0], 180);
                    return true;
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    running[0] = false;
                    handler.removeCallbacks(holder[0]);
                    return true;
                }
                return false;
            }
        });
    }

    private TextView makeText(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(16);
        t.setGravity(Gravity.CENTER);
        int p = Util.dp(this, 6);
        t.setPadding(p, p, p, p);
        return t;
    }

    private Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                        "الزر العائم", NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            return new Notification.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_lock)
                    .setContentTitle("قفل الشاشة")
                    .setContentText("الزر العائم يعمل")
                    .setOngoing(true)
                    .build();
        }
        return new Notification.Builder(this)
                .setSmallIcon(R.drawable.ic_stat_lock)
                .setContentTitle("قفل الشاشة")
                .setContentText("الزر العائم يعمل")
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        try {
            if (panel != null && wm != null) wm.removeView(panel);
        } catch (Exception e) {
        }
        try {
            if (edgeBar != null && wm != null) wm.removeView(edgeBar);
        } catch (Exception e) {
        }
        panel = null;
        edgeBar = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
