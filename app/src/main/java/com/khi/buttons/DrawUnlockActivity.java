package com.khi.buttons;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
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
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.BLACK));

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        drawView = new DrawView(this);
        drawView.setListener(this);
        drawView.setShape(shapeKey);
        drawView.setShowReference(false);
        drawView.setDrawTrail(false);
        root.addView(drawView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        hintView = new TextView(this);
        hintView.setTextColor(0x66FFFFFF);
        hintView.setTextSize(18);
        hintView.setGravity(Gravity.CENTER);
        hintView.setVisibility(View.GONE);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Util.dp(this, 54);
        root.addView(hintView, hp);

        if (testMode) {
            drawView.setDrawTrail(true);
            drawView.setShowReference(true);
            hintView.setVisibility(View.VISIBLE);
            hintView.setTextColor(Color.WHITE);
            hintView.setTextSize(21);
            hintView.setText("جرّب: ارسم " + ShapeMatcher.shapeLabel(shapeKey));
            Prefs.setGuideShape(this, shapeKey);

            TextView skipBtn = new TextView(this);
            skipBtn.setText("إغلاق");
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
                    finishSilently();
                }
            });
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            bp.bottomMargin = Util.dp(this, 40);
            root.addView(skipBtn, bp);
        } else {
            showGuideIfFirstTime();
        }

        setContentView(root);
    }

    private void showGuideIfFirstTime() {
        if (shapeKey.equals(Prefs.guideShape(this))) return;
        drawView.setShowReference(true);
        hintView.setVisibility(View.VISIBLE);
        hintView.setText("ارسم: " + ShapeMatcher.shapeLabel(shapeKey));
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                drawView.setShowReference(false);
                hintView.setVisibility(View.GONE);
                Prefs.setGuideShape(DrawUnlockActivity.this, shapeKey);
            }
        }, 3500);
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
        finishSilently();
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
            if (testMode) {
                drawView.setStrokeColor(0xFF35D07F);
                vibrate(60);
                hintView.setTextColor(0xFF35D07F);
                hintView.setText("تطابق ✓ (" + ShapeMatcher.shapeLabel(shapeKey) + ")");
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        drawView.setStrokeColor(Color.WHITE);
                        drawView.clear();
                    }
                }, 900);
            } else {
                unlock();
            }
        } else {
            if (testMode) {
                drawView.setStrokeColor(0xFFFF5252);
                vibrate(30);
                hintView.setTextColor(0xFFFF8A80);
                hintView.setText("ما تطابقش — عاود ارسم " + ShapeMatcher.shapeLabel(shapeKey));
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        drawView.setStrokeColor(Color.WHITE);
                        drawView.clear();
                    }
                }, 700);
            } else {
                drawView.clear();
            }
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
            finishSilently();
            return;
        }
        if (!km.isKeyguardLocked()) {
            finishSilently();
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override
                public void onDismissSucceeded() {
                    finishSilently();
                }

                @Override
                public void onDismissCancelled() {
                    drawView.clear();
                }

                @Override
                public void onDismissError() {
                    finishSilently();
                }
            });
        } else {
            try {
                KeyguardManager.KeyguardLock lock = km.newKeyguardLock("qfl");
                lock.disableKeyguard();
            } catch (Exception e) {
            }
            finishSilently();
        }
    }

    private void finishSilently() {
        finish();
        overridePendingTransition(0, 0);
    }
}
