package com.khi.buttons;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor proximity;
    private TextView sensorText;
    private TextView statusText;
    private TextView shapeWarn;
    private ShapePreviewView preview;
    private boolean loading = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            proximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFF2F3F5);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Util.dp(this, 14);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("قفل الشاشة");
        title.setTextSize(24);
        title.setTextColor(0xFF111827);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("إيقاظ بالقرب أو برسم شكل، قفل بلمسة — كل ميزة مستقلة");
        subtitle.setTextSize(13);
        subtitle.setTextColor(0xFF6B7280);
        root.addView(subtitle);

        // ---- Status card ----
        LinearLayout statusCard = card(root);
        statusText = new TextView(this);
        statusText.setTextSize(13);
        statusText.setTextColor(0xFF374151);
        statusText.setLineSpacing(0f, 1.25f);
        statusCard.addView(statusText);

        // ---- Unlock method card ----
        LinearLayout unlockCard = card(root);
        unlockCard.addView(sectionTitle("طريقة فتح الشاشة"));

        final RadioGroup modeGroup = new RadioGroup(this);
        modeGroup.setOrientation(RadioGroup.VERTICAL);
        final RadioButton rbShape = new RadioButton(this);
        rbShape.setText("رسم الشكل");
        rbShape.setId(View.generateViewId());
        final RadioButton rbWave = new RadioButton(this);
        rbWave.setText("زوج الضربات (حساس القرب)");
        rbWave.setId(View.generateViewId());
        final RadioButton rbBoth = new RadioButton(this);
        rbBoth.setText("الاثنين معاً");
        rbBoth.setId(View.generateViewId());
        modeGroup.addView(rbShape);
        modeGroup.addView(rbWave);
        modeGroup.addView(rbBoth);
        unlockCard.addView(modeGroup);

        String mode = Prefs.mode(this);
        if (Prefs.MODE_SHAPE.equals(mode)) modeGroup.check(rbShape.getId());
        else if (Prefs.MODE_BOTH.equals(mode)) modeGroup.check(rbBoth.getId());
        else modeGroup.check(rbWave.getId());

        // ---- Shape selector (inside unlock card) ----
        final LinearLayout shapeBox = new LinearLayout(this);
        shapeBox.setOrientation(LinearLayout.VERTICAL);
        shapeBox.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int top6 = Util.dp(this, 6);
        shapeBox.setPadding(0, top6, 0, 0);

        shapeBox.addView(sectionTitle("شكل الفتح"));

        final RadioGroup shapeGroup = new RadioGroup(this);
        shapeGroup.setOrientation(RadioGroup.VERTICAL);
        final RadioButton rbCircle = new RadioButton(this);
        rbCircle.setText("دائرة");
        rbCircle.setId(View.generateViewId());
        final RadioButton rbV = new RadioButton(this);
        rbV.setText("V");
        rbV.setId(View.generateViewId());
        final RadioButton rbZ = new RadioButton(this);
        rbZ.setText("Z");
        rbZ.setId(View.generateViewId());
        shapeGroup.addView(rbCircle);
        shapeGroup.addView(rbV);
        shapeGroup.addView(rbZ);
        shapeBox.addView(shapeGroup);

        String sh = Prefs.shape(this);
        if ("v".equals(sh)) shapeGroup.check(rbV.getId());
        else if ("z".equals(sh)) shapeGroup.check(rbZ.getId());
        else shapeGroup.check(rbCircle.getId());

        preview = new ShapePreviewView(this);
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Util.dp(this, 110));
        prevLp.topMargin = Util.dp(this, 4);
        shapeBox.addView(preview, prevLp);
        preview.setShape(sh);

        shapeWarn = new TextView(this);
        shapeWarn.setTextSize(12);
        shapeWarn.setTextColor(0xFFB45309);
        shapeWarn.setText("لازم تسمح بـ«الظهور فوق التطبيقات» باش يخدم الرسم فوق شاشة القفل — من الإعداد الأول");
        shapeWarn.setVisibility(View.GONE);
        shapeBox.addView(shapeWarn);

        TextView testBtn = makeButton("تجربة رسم الشكل", 0xFFE5F3EA, 0xFF11622D);
        testBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, DrawUnlockActivity.class);
                i.putExtra("test", true);
                startActivity(i);
            }
        });
        shapeBox.addView(testBtn);

        shapeBox.setVisibility(Prefs.isShape(this) ? View.VISIBLE : View.GONE);
        unlockCard.addView(shapeBox);

        // ---- Other toggles card ----
        LinearLayout otherCard = card(root);
        otherCard.addView(sectionTitle("مفاتيح أخرى (مستقلة)"));

        final Switch swDouble = new Switch(this);
        swDouble.setText("القفل بالنقر المزدوج على أي زر");
        swDouble.setChecked(Prefs.doubleClick(this));
        otherCard.addView(swDouble);

        final Switch swOverlay = new Switch(this);
        swOverlay.setText("الزر العائم و الشريط الأخضر");
        swOverlay.setChecked(Prefs.overlay(this));
        otherCard.addView(swOverlay);

        final Switch swCover = new Switch(this);
        swCover.setText("القفل بتغطية الحساس (1.2 ثانية)");
        swCover.setChecked(Prefs.coverLock(this));
        otherCard.addView(swCover);

        // ---- Setup card ----
        LinearLayout setupCard = card(root);
        setupCard.addView(sectionTitle("الإعداد الأول"));

        TextView btnAdmin = makeButton("صلاحية القفل (Device Admin)", 0xFFE8EEF7, 0xFF1D4ED8);
        btnAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestAdmin();
            }
        });
        setupCard.addView(btnAdmin);

        TextView btnBattery = makeButton("منع إيقاف التطبيق للبطارية", 0xFFE8EEF7, 0xFF1D4ED8);
        btnBattery.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestIgnoreBattery();
            }
        });
        setupCard.addView(btnBattery);

        TextView btnAcc = makeButton("إمكانية الوصول (النقر المزدوج)", 0xFFE8EEF7, 0xFF1D4ED8);
        btnAcc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAccessibility();
            }
        });
        setupCard.addView(btnAcc);

        TextView btnOverlay = makeButton("الظهور فوق التطبيقات (رسم الشكل و الزر العائم)", 0xFFE8EEF7, 0xFF1D4ED8);
        btnOverlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openOverlaySettings();
            }
        });
        setupCard.addView(btnOverlay);

        // ---- Quick actions card ----
        LinearLayout quickCard = card(root);
        quickCard.addView(sectionTitle("إجراءات سريعة"));

        TextView btnLock = makeButton("قفل الشاشة الآن", 0xFFE53935, Color.WHITE);
        btnLock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.lock(MainActivity.this);
            }
        });
        quickCard.addView(btnLock);

        TextView btnVolUp = makeButton("صوت +", 0xFFE5E7EB, 0xFF111827);
        btnVolUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.volume(MainActivity.this, 1);
            }
        });
        quickCard.addView(btnVolUp);

        TextView btnVolDown = makeButton("صوت −", 0xFFE5E7EB, 0xFF111827);
        btnVolDown.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Util.volume(MainActivity.this, -1);
            }
        });
        quickCard.addView(btnVolDown);

        // ---- Sensor test card ----
        LinearLayout sensorCard = card(root);
        sensorCard.addView(sectionTitle("اختبار الحساس"));
        sensorText = new TextView(this);
        sensorText.setTextSize(15);
        sensorText.setTextColor(0xFF374151);
        sensorText.setText("قرّب يدك من الحساس...");
        sensorCard.addView(sensorText);

        scroll.addView(root);
        setContentView(scroll);

        // ---- Listeners ----
        modeGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (loading) return;
                String m;
                if (checkedId == rbShape.getId()) m = Prefs.MODE_SHAPE;
                else if (checkedId == rbBoth.getId()) m = Prefs.MODE_BOTH;
                else m = Prefs.MODE_WAVE;
                Prefs.setMode(MainActivity.this, m);
                shapeBox.setVisibility(Prefs.isShape(MainActivity.this) ? View.VISIBLE : View.GONE);
                Services.refresh(MainActivity.this);
                refreshStatus();
            }
        });

        shapeGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (loading) return;
                String k;
                if (checkedId == rbV.getId()) k = "v";
                else if (checkedId == rbZ.getId()) k = "z";
                else k = "circle";
                Prefs.setShape(MainActivity.this, k);
                preview.setShape(k);
            }
        });

        swDouble.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (loading) return;
                Prefs.setDoubleClick(MainActivity.this, isChecked);
            }
        });

        swOverlay.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (loading) return;
                Prefs.setOverlay(MainActivity.this, isChecked);
                Services.refresh(MainActivity.this);
                if (isChecked && !Util.canOverlay(MainActivity.this)) {
                    openOverlaySettings();
                }
            }
        });

        swCover.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (loading) return;
                Prefs.setCoverLock(MainActivity.this, isChecked);
                Services.refresh(MainActivity.this);
            }
        });

        loading = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        Services.refresh(this);
        if (sensorManager != null && proximity != null) {
            try {
                sensorManager.registerListener(this, proximity, SensorManager.SENSOR_DELAY_NORMAL);
            } catch (Exception e) {
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            try {
                sensorManager.unregisterListener(this);
            } catch (Exception e) {
            }
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (sensorText == null || proximity == null || event == null || event.values == null || event.values.length == 0) return;
        float v = event.values[0];
        float max = proximity.getMaximumRange();
        boolean near = v < Math.max(max / 2f, 0.5f);
        sensorText.setText((near ? "قريب" : "بعيد") + " — القيمة: " + v + " / المدى: " + max);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void refreshStatus() {
        boolean admin = Util.isAdminActive(this);
        boolean acc = isAccessibilityEnabled();
        boolean over = Util.canOverlay(this);
        boolean batt = false;
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            batt = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Exception e) {
        }
        if (statusText != null) {
            String s = "صلاحية القفل: " + yn(admin) + "\n"
                    + "إمكانية الوصول: " + yn(acc) + "\n"
                    + "فوق التطبيقات: " + yn(over) + "\n"
                    + "البطارية (بلا إيقاف): " + yn(batt);
            statusText.setText(s);
        }
        if (shapeWarn != null) {
            boolean need = Prefs.isShape(this) && !over;
            shapeWarn.setVisibility(need ? View.VISIBLE : View.GONE);
        }
    }

    private String yn(boolean b) {
        return b ? "✓" : "✗";
    }

    private boolean isAccessibilityEnabled() {
        try {
            String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (enabled == null) return false;
            String full = getPackageName() + "/" + ClickService.class.getName();
            String shortName = getPackageName() + "/." + ClickService.class.getSimpleName();
            return enabled.contains(full) || enabled.contains(shortName);
        } catch (Exception e) {
            return false;
        }
    }

    private void requestAdmin() {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName cn = new ComponentName(this, AdminReceiver.class);
            if (dpm != null && dpm.isAdminActive(cn)) {
                Toast.makeText(this, "صلاحية القفل مفعّلة ✓", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn);
            i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "باش التطبيق يقدر يقفل الشاشة");
            startActivity(i);
        } catch (Exception e) {
        }
    }

    private void requestIgnoreBattery() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())) {
                Toast.makeText(this, "معفى من البطارية ✓", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception e2) {
            }
        }
    }

    private void openAccessibility() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception e2) {
            }
        }
    }

    private void openOverlaySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            } catch (Exception e2) {
            }
        }
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = Util.dp(this, 14);
        card.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(Util.dp(this, 14));
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Util.dp(this, 12);
        parent.addView(card, lp);
        return card;
    }

    private TextView sectionTitle(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(17);
        t.setTextColor(0xFF111827);
        t.setPadding(0, 0, 0, Util.dp(this, 4));
        return t;
    }

    private TextView makeButton(String text, int bgColor, int textColor) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(15);
        b.setTextColor(textColor);
        b.setGravity(Gravity.CENTER);
        int p = Util.dp(this, 12);
        b.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(Util.dp(this, 10));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Util.dp(this, 8);
        b.setLayoutParams(lp);
        return b;
    }
}
