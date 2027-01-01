package com.khi.buttons;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

public class ShapePreviewView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float[] pts = null;

    public ShapePreviewView(Context c) {
        super(c);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(0xFF1B8A3A);
        paint.setStrokeWidth(Util.dp(c, 4));
        paint.setPathEffect(new DashPathEffect(new float[] { Util.dp(c, 6), Util.dp(c, 7) }, 0));
    }

    public void setShape(String key) {
        pts = ShapeMatcher.getReferencePoints(key);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (pts == null) return;
        float size = Math.min(getWidth(), getHeight());
        float ox = (getWidth() - size) / 2f;
        float oy = (getHeight() - size) / 2f;
        Path p = new Path();
        for (int i = 0; i < pts.length; i += 2) {
            float x = ox + pts[i] * size;
            float y = oy + pts[i + 1] * size;
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        canvas.drawPath(p, paint);
    }
}
