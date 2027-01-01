package io.github.dezer04.b4s;

import android.content.Context;
import android.content.SharedPreferences;

public final class AppFiles {

    public static final String PREFS_NAME = "b4s_lite_prefs";
    public static final String KEY_PRESET = "graphics_preset";
    public static final String KEY_SHADOWS = "shadows_enabled";
    public static final String KEY_WIDESCREEN = "widescreen_mode";
    public static final String KEY_FRAME_GEN = "frame_generation";
    public static final String KEY_FPS_LIMIT = "fps_limit";
    public static final String KEY_GPU_DRIVER = "gpu_driver";

    public static final String PRESET_POTATO = "Kentang";
    public static final String PRESET_ULTRA_LIGHT = "Ultra Ringan";
    public static final String PRESET_SUPER_LIGHT = "Super Ringan";

    private AppFiles() {}

    public static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void applyLiteDefaults(Context context, boolean force) {
        SharedPreferences p = prefs(context);
        if (!force && p.contains(KEY_FPS_LIMIT)) {
            return;
        }
        String currentDriver = p.getString(KEY_GPU_DRIVER, "malisx2-0.7.0");
        p.edit()
                .putString(KEY_PRESET, PRESET_POTATO)
                .putBoolean(KEY_SHADOWS, false)
                .putInt(KEY_WIDESCREEN, 0)
                .putBoolean(KEY_FRAME_GEN, false)
                .putInt(KEY_FPS_LIMIT, 30)
                .putString(KEY_GPU_DRIVER, currentDriver)
                .apply();
    }

    public static String getPreset(Context context) {
        applyLiteDefaults(context, false);
        return prefs(context).getString(KEY_PRESET, PRESET_POTATO);
    }

    public static int getFpsLimit(Context context) {
        applyLiteDefaults(context, false);
        return prefs(context).getInt(KEY_FPS_LIMIT, 30);
    }

    public static boolean isShadowsEnabled(Context context) {
        return prefs(context).getBoolean(KEY_SHADOWS, false);
    }

    public static int getWidescreenMode(Context context) {
        return prefs(context).getInt(KEY_WIDESCREEN, 0);
    }

    public static boolean isFrameGenerationEnabled(Context context) {
        return prefs(context).getBoolean(KEY_FRAME_GEN, false);
    }

    public static String getGpuDriver(Context context) {
        return prefs(context).getString(KEY_GPU_DRIVER, "malisx2-0.7.0");
    }

    public static String getDataDir(Context context) {
        return "/sdcard/B4S-Lite";
    }

    public static String getShaderCacheDir(Context context) {
        String driver = getGpuDriver(context);
        String safe = (driver == null || driver.trim().isEmpty())
                ? "default"
                : driver.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
        return getDataDir(context) + "/shader_cache_" + safe;
    }
}
