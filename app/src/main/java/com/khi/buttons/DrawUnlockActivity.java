package com.khi.buttons;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.util.List;

public class DrawUnlockActivity extends Activity implements DrawView.Listener {

    public static boolean isShowing = false;

    private DrawView drawView;
    private TextView hintView;
    private TextView subView;
    private Handler handler = new Handler();
    private String shapeKey = "circle";
    private boolean testMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = getIntent();
        testMode = intent != null && intent.getBooleanExtra("test", false);
        shapeKey = Prefs.shape(this);

        if (!testMode) {
            if (Build.VERSION.SDK_INT >= 27) {
                setShowWhenLocked(true);
                setTurnScreenOn(true);
            } else {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
            }
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0A0C10);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        drawView = new DrawView(this);
        drawView.setListener(this);
        drawView.setShape(shapeKey);
        root.addView(drawView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        hintView = new TextView(this);
        hintView.setTextColor(Color.WHITE);
        hintView.setTextSize(21);
        hintView.setGravity(Gravity.CENTER);
        hintView.setText((testMode ? "جرّب: ارسم " : "ارسم الشكل: ") + ShapeMatcher.shapeLabel(shapeKey));
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Util.dp(this, 54);
        root.addView(hintView, hp);

        subView = new TextView(this);
        subView.setTextColor(0xFF9AA4B2);
        subView.setTextSize(15);
        subView.setGravity(Gravity.CENTER);
        subView.setText("ارسم بالإصبع بضربة واحدة");
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Util.dp(this, 92);
        root.addView(subView, sp);

        TextView skipBtn = new TextView(this);
        skipBtn.setText(testMode ? "إغلاق" : "تخطي (شاشة القفل العادية)");
        skipBtn.setTextColor(Color.WHITE);
        skipBtn.setTextSize(16);
        skipBtn.setGravity(Gravity.CENTER);
        int padH = Util.dp(this, 22);
        int padV = Util.dp(this, 12);
        skipBtn.setPadding(padH, padV, padH, padV);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x33FFFFFF);
        bg.setCornerRadius(Util.dp(this, 24));
        skipBtn.setBackground(bg);
        skipBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bp.bottomMargin = Util.dp(this, 40);
        root.addView(skipBtn, bp);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        isShowing = true;
    }

    @Override
    protected void onPause() {
        super.onPause();
        isShowing = false;
    }

    @Override
    protected void onDestroy() {
        isShowing = false;
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        finish();
    }

    @Override
    public void onStrokeFinished(List<float[]> stroke) {
        if (stroke == null || stroke.size() < 4) {
            drawView.clear();
            return;
        }
        float len = 0f;
        for (int i = 1; i < stroke.size(); i++) {
            float dx = stroke.get(i)[0] - stroke.get(i - 1)[0];
            float dy = stroke.get(i)[1] - stroke.get(i - 1)[1];
            len += (float) Math.sqrt(dx * dx + dy * dy);
        }
        if (len < Util.dp(this, 60)) {
            drawView.clear();
            return;
        }
        boolean ok = ShapeMatcher.matches(shapeKey, stroke);
        if (ok) {
            drawView.setStrokeColor(0xFF35D07F);
            vibrate(60);
            subView.setTextColor(0xFF35D07F);
            if (testMode) {
                subView.setText("تطابق ✓ (" + ShapeMatcher.shapeLabel(shapeKey) + ")");
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        drawView.setStrokeColor(Color.WHITE);
                        drawView.clear();
                    }
                }, 900);
            } else {
                subView.setText("تم ✓");
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        unlock();
                    }
                }, 250);
            }
        } else {
            drawView.setStrokeColor(0xFFFF5252);
            vibrate(30);
            subView.setTextColor(0xFFFF8A80);
            subView.setText("ما تطابقش — عاود ارسم " + ShapeMatcher.shapeLabel(shapeKey));
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    drawView.setStrokeColor(Color.WHITE);
                    drawView.clear();
                }
            }, 700);
        }
    }

    private void vibrate(int ms) {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(ms);
        } catch (Exception e) {
        }
    }

    private void unlock() {
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (km == null) {
            finish();
            return;
        }
        if (!km.isKeyguardLocked()) {
            finish();
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override
                public void onDismissSucceeded() {
                    finish();
                }

                @Override
                public void onDismissCancelled() {
                    subView.setTextColor(0xFFFFD54F);
                    subView.setText("أدخل الرمز أو البصمة، أو اضغط تخطي");
                }

                @Override
                public void onDismissError() {
                    finish();
                }
            });
        } else {
            try {
                KeyguardManager.KeyguardLock lock = km.newKeyguardLock("qfl");
                lock.disableKeyguard();
            } catch (Exception e) {
            }
            finish();
        }
    }
}
