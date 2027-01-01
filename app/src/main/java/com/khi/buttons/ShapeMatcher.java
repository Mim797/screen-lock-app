package com.khi.buttons;

import java.util.List;

public class ShapeMatcher {

    public static final int N = 64;
    public static final float THRESHOLD = 0.16f;

    private static float[] refCircle;
    private static float[] refV;
    private static float[] refZ;

    public static String shapeLabel(String key) {
        if ("v".equals(key)) return "V";
        if ("z".equals(key)) return "Z";
        return "دائرة";
    }

    public static float[] getReferencePoints(String key) {
        float[] raw = rawShape(key);
        if (raw == null) return null;
        float[] res = resample(raw, N);
        if (res == null) return null;
        return toUnitBox(res);
    }

    private static float[] rawShape(String key) {
        if ("v".equals(key)) {
            return new float[] {
                    0.15f, 0.12f,
                    0.50f, 0.88f,
                    0.85f, 0.12f
            };
        }
        if ("z".equals(key)) {
            return new float[] {
                    0.15f, 0.15f,
                    0.85f, 0.15f,
                    0.15f, 0.85f,
                    0.85f, 0.85f
            };
        }
        int m = 128;
        float[] pts = new float[m * 2];
        for (int i = 0; i < m; i++) {
            double ang = -Math.PI / 2.0 + 2.0 * Math.PI * i / (m - 1);
            pts[i * 2] = (float) (0.5 + 0.35 * Math.cos(ang));
            pts[i * 2 + 1] = (float) (0.5 + 0.35 * Math.sin(ang));
        }
        return pts;
    }

    public static float[] resample(float[] pts, int n) {
        if (pts == null) return null;
        int m = pts.length / 2;
        if (m < 2) return null;
        float[] cum = new float[m];
        for (int i = 1; i < m; i++) {
            float dx = pts[i * 2] - pts[(i - 1) * 2];
            float dy = pts[i * 2 + 1] - pts[(i - 1) * 2 + 1];
            cum[i] = cum[i - 1] + (float) Math.sqrt(dx * dx + dy * dy);
        }
        float total = cum[m - 1];
        if (total <= 0.0001f) return null;
        float[] out = new float[n * 2];
        int j = 0;
        for (int i = 0; i < n; i++) {
            float target = total * i / (float) (n - 1);
            while (j < m - 2 && cum[j + 1] < target) j++;
            float seg = cum[j + 1] - cum[j];
            float t = seg <= 0f ? 0f : (target - cum[j]) / seg;
            out[i * 2] = pts[j * 2] + (pts[(j + 1) * 2] - pts[j * 2]) * t;
            out[i * 2 + 1] = pts[j * 2 + 1] + (pts[(j + 1) * 2 + 1] - pts[j * 2 + 1]) * t;
        }
        return out;
    }

    private static float[] toUnitBox(float[] pts) {
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < pts.length; i += 2) {
            minX = Math.min(minX, pts[i]);
            maxX = Math.max(maxX, pts[i]);
            minY = Math.min(minY, pts[i + 1]);
            maxY = Math.max(maxY, pts[i + 1]);
        }
        float w = maxX - minX;
        float h = maxY - minY;
        if (w < 0.0001f) w = 1f;
        if (h < 0.0001f) h = 1f;
        float[] out = new float[pts.length];
        for (int i = 0; i < pts.length; i += 2) {
            out[i] = (pts[i] - minX) / w;
            out[i + 1] = (pts[i + 1] - minY) / h;
        }
        return out;
    }

    private static float[] center(float[] pts) {
        int n = pts.length / 2;
        float sx = 0f, sy = 0f;
        for (int i = 0; i < n; i++) {
            sx += pts[i * 2];
            sy += pts[i * 2 + 1];
        }
        sx /= n;
        sy /= n;
        float[] out = new float[pts.length];
        for (int i = 0; i < n; i++) {
            out[i * 2] = pts[i * 2] - sx;
            out[i * 2 + 1] = pts[i * 2 + 1] - sy;
        }
        return out;
    }

    private static float[] normalize(float[] pts) {
        float[] box = toUnitBox(pts);
        for (int i = 0; i < box.length; i += 2) {
            box[i] -= 0.5f;
            box[i + 1] -= 0.5f;
        }
        return center(box);
    }

    private static float[] rotate(float[] pts, float deg) {
        double a = Math.toRadians(deg);
        float c = (float) Math.cos(a);
        float s = (float) Math.sin(a);
        float[] out = new float[pts.length];
        for (int i = 0; i < pts.length; i += 2) {
            out[i] = pts[i] * c - pts[i + 1] * s;
            out[i + 1] = pts[i] * s + pts[i + 1] * c;
        }
        return out;
    }

    private static float meanDist(float[] a, float[] b, int shift) {
        int n = a.length / 2;
        float sum = 0f;
        for (int i = 0; i < n; i++) {
            int j = (i + shift) % n;
            float dx = a[i * 2] - b[j * 2];
            float dy = a[i * 2 + 1] - b[j * 2 + 1];
            sum += (float) Math.sqrt(dx * dx + dy * dy);
        }
        return sum / n;
    }

    private static float[] reverse(float[] pts) {
        int n = pts.length / 2;
        float[] out = new float[pts.length];
        for (int i = 0; i < n; i++) {
            out[i * 2] = pts[(n - 1 - i) * 2];
            out[i * 2 + 1] = pts[(n - 1 - i) * 2 + 1];
        }
        return out;
    }

    private static float[] mirrorX(float[] pts) {
        float[] out = new float[pts.length];
        for (int i = 0; i < pts.length; i += 2) {
            out[i] = -pts[i];
            out[i + 1] = pts[i + 1];
        }
        return out;
    }

    private static float[] ref(String key) {
        if ("v".equals(key)) {
            if (refV == null) refV = normalize(resample(rawShape("v"), N));
            return refV;
        }
        if ("z".equals(key)) {
            if (refZ == null) refZ = normalize(resample(rawShape("z"), N));
            return refZ;
        }
        if (refCircle == null) refCircle = normalize(resample(rawShape("circle"), N));
        return refCircle;
    }

    public static boolean matches(String key, List<float[]> strokePoints) {
        if (strokePoints == null || strokePoints.size() < 4) return false;
        if (!"v".equals(key) && !"z".equals(key)) key = "circle";

        int m = strokePoints.size();
        float[] raw = new float[m * 2];
        for (int i = 0; i < m; i++) {
            float[] p = strokePoints.get(i);
            raw[i * 2] = p[0];
            raw[i * 2 + 1] = p[1];
        }

        if ("circle".equals(key)) {
            float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
            float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            for (int i = 0; i < m; i++) {
                minX = Math.min(minX, raw[i * 2]);
                maxX = Math.max(maxX, raw[i * 2]);
                minY = Math.min(minY, raw[i * 2 + 1]);
                maxY = Math.max(maxY, raw[i * 2 + 1]);
            }
            float size = Math.max(maxX - minX, maxY - minY);
            if (size <= 0f) return false;
            float gx = raw[0] - raw[(m - 1) * 2];
            float gy = raw[1] - raw[(m - 1) * 2 + 1];
            float gap = (float) Math.sqrt(gx * gx + gy * gy);
            if (gap > size * 0.35f) return false;
        }

        float[] smoothed = resample(raw, N);
        if (smoothed == null) return false;
        float[] user = normalize(smoothed);
        float[] reference = ref(key);
        if (reference == null) return false;

        float best = 10f;
        if ("circle".equals(key)) {
            float[] rev = reverse(reference);
            for (int deg = -20; deg <= 20; deg += 10) {
                float[] u = deg == 0 ? user : rotate(user, deg);
                for (int shift = 0; shift < N; shift += 2) {
                    float d1 = meanDist(u, reference, shift);
                    if (d1 < best) best = d1;
                    float d2 = meanDist(u, rev, shift);
                    if (d2 < best) best = d2;
                }
            }
        } else {
            float[] rev = reverse(reference);
            float[] mir = mirrorX(reference);
            float[] mirRev = reverse(mir);
            float[][] variants = new float[][] { reference, rev, mir, mirRev };
            for (int deg = -20; deg <= 20; deg += 5) {
                float[] u = deg == 0 ? user : rotate(user, deg);
                for (int v = 0; v < variants.length; v++) {
                    float d = meanDist(u, variants[v], 0);
                    if (d < best) best = d;
                }
            }
        }
        return best <= THRESHOLD;
    }
}
