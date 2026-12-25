package io.github.dezer04.b4s;

import java.util.Arrays;
import java.util.Locale;

final class FpsLock {
    static final int MIN = 15;
    static final int MAX = 120;
    static final int DEFAULT = 30;
    static final int[] PRESETS = {20, 24, 30, 40, 45, 50, 60, 72, 90, 120};

    private FpsLock() {
    }

    static int clamp(int fps) {
        if (fps < MIN) return MIN;
        if (fps > MAX) return MAX;
        return fps;
    }

    static float[] distinct(float[] rates) {
        if (rates == null || rates.length == 0) return new float[0];
        float[] copy = Arrays.copyOf(rates, rates.length);
        Arrays.sort(copy);
        float[] out = new float[copy.length];
        int n = 0;
        for (float r : copy) {
            if (r <= 0f) continue;
            if (n == 0 || Math.abs(r - out[n - 1]) > 0.25f) {
                out[n++] = r;
            }
        }
        return Arrays.copyOf(out, n);
    }

    static String autoDescription(float[] rates, int ceiling) {
        float[] d = distinct(rates);
        if (d.length == 0) return "auto (ceiling " + ceiling + " fps)";
        float max = d[d.length - 1];
        int effective = Math.min(ceiling, Math.round(max));
        return String.format(Locale.ROOT, "auto (panel max %.0fHz, ceiling %d fps)", max, effective);
    }

    static String panelDescription(float[] rates, int cap) {
        float[] d = distinct(rates);
        if (d.length == 0) return "panel refresh unknown (cap " + cap + " fps)";
        StringBuilder sb = new StringBuilder("panel rates:");
        for (int i = 0; i < d.length; i++) {
            sb.append(i == 0 ? " " : ", ").append(String.format(Locale.ROOT, "%.0fHz", d[i]));
        }
        sb.append(" (cap ").append(cap).append(" fps)");
        return sb.toString();
    }
}
