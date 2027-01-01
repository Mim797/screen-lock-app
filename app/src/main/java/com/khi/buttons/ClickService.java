package com.khi.buttons;

import android.accessibilityservice.AccessibilityService;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;

public class ClickService extends AccessibilityService {

    private long lastClickAt = 0L;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        if (!Prefs.doubleClick(this)) return;
        if (event.getEventType() != AccessibilityEvent.TYPE_VIEW_CLICKED) return;
        long now = SystemClock.uptimeMillis();
        long diff = now - lastClickAt;
        if (lastClickAt > 0L && diff >= 90L && diff <= 600L) {
            lastClickAt = 0L;
            Util.lock(this);
        } else {
            lastClickAt = now;
        }
    }

    @Override
    public void onInterrupt() {
    }
}
