package com.khi.buttons;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class DrawView extends View {

    public interface Listener {
        void onStrokeFinished(List<float[]> stroke);
    }

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint refPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<float[]> current = new ArrayList<float[]>();
    private List<float[]> finished = null;
    private String shapeKey = "circle";
    private boolean showReference = true;
    private boolean drawTrail = true;
    private Listener listener;
    private float[] refPoints = null;
    private int strokeColor = Color.WHITE;

    public DrawView(Context ctx) {
        super(ctx);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setColor(strokeColor);
        strokePaint.setStrokeWidth(Util.dp(ctx, 7));

        refPaint.setStyle(Paint.Style.STROKE);
        refPaint.setStrokeCap(Paint.Cap.ROUND);
        refPaint.setStrokeJoin(Paint.Join.ROUND);
        refPaint.setColor(0x40FFFFFF);
        refPaint.setStrokeWidth(Util.dp(ctx, 4));
        refPaint.setPathEffect(new DashPathEffect(new float[] { Util.dp(ctx, 8), Util.dp(ctx, 10) }, 0));
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setShape(String key) {
        shapeKey = key;
        refPoints = ShapeMatcher.getReferencePoints(key);
        invalidate();
    }

    public void setShowReference(boolean b) {
        showReference = b;
        invalidate();
    }

    public void setDrawTrail(boolean b) {
        drawTrail = b;
        invalidate();
    }

    public void setStrokeColor(int color) {
        strokeColor = color;
        strokePaint.setColor(color);
        invalidate();
    }

    public void clear() {
        current.clear();
        finished = null;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (showReference && refPoints != null) {
            float size = Math.min(getWidth(), getHeight()) * 0.62f;
            float ox = (getWidth() - size) / 2f;
            float oy = (getHeight() - size) / 2f;
            Path path = new Path();
            for (int i = 0; i < refPoints.length; i += 2) {
                float x = ox + refPoints[i] * size;
                float y = oy + refPoints[i + 1] * size;
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            canvas.drawPath(path, refPaint);
        }
        if (!drawTrail) return;
        List<float[]> pts = finished != null ? finished : current;
        if (pts.size() > 1) {
            Path path = new Path();
            path.moveTo(pts.get(0)[0], pts.get(0)[1]);
            for (int i = 1; i < pts.size(); i++) {
                path.lineTo(pts.get(i)[0], pts.get(i)[1]);
            }
            canvas.drawPath(path, strokePaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            current.clear();
            finished = null;
            strokePaint.setColor(strokeColor);
            current.add(new float[] { event.getX(), event.getY() });
            invalidate();
            return true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            int n = event.getHistorySize();
            for (int i = 0; i < n; i++) {
                addPoint(event.getHistoricalX(i), event.getHistoricalY(i));
            }
            addPoint(event.getX(), event.getY());
            invalidate();
            return true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            addPoint(event.getX(), event.getY());
            finished = new ArrayList<float[]>(current);
            current.clear();
            invalidate();
            if (listener != null) listener.onStrokeFinished(finished);
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void addPoint(float x, float y) {
        if (current.isEmpty()) {
            current.add(new float[] { x, y });
            return;
        }
        float[] last = current.get(current.size() - 1);
        float dx = x - last[0];
        float dy = y - last[1];
        if (dx * dx + dy * dy >= 9f) {
            current.add(new float[] { x, y });
        }
    }
}
