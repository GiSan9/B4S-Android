package io.github.dezer04.b4s;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class AppFiles {
    private static final String TAG = "B4S";

    static final String TITLE_ID = "CUSA01159";
    static final String PREFS = "b4s";

    static final int[] PATCH_NAMES = {R.string.opt_patch_540p_shadow512, R.string.opt_patch_540p_shadow1024,
            R.string.opt_patch_540p_views, R.string.opt_patch_540p, R.string.opt_patch_720p, R.string.opt_patch_480p,
            R.string.opt_patch_none};
    static final String[] PATCH_FILES = {"patches-540p-shadow512.bin", "patches-540p-shadow1024.bin",
            "patches-540p-views.bin", "patches-540p.bin", "patches-720p.bin", "patches-480p.bin", ""};

    static final String[] PRESET_NAMES = {"Kualitas", "Seimbang", "Ringan", "Kustom", "Tinggi", "Super Ringan", "Ultra Ringan",
            "1080p", "2K (eksperimen)", "Kentang"};
    static final int[] PRESET_LABELS = {R.string.opt_preset_kualitas_name, R.string.opt_preset_seimbang_name,
            R.string.opt_preset_ringan_name, R.string.opt_preset_kustom_name, R.string.opt_preset_tinggi_name,
            R.string.opt_preset_superringan_name, R.string.opt_preset_ultraringan_name, R.string.opt_preset_1080p_name,
            R.string.opt_preset_2k_name, R.string.opt_preset_kentang_name};
    static final int[] PRESET_ABOUT = {R.string.opt_preset_kualitas_about, R.string.opt_preset_seimbang_about,
            R.string.opt_preset_ringan_about, R.string.opt_preset_kustom_about, R.string.opt_preset_tinggi_about,
            R.string.opt_preset_superringan_about, R.string.opt_preset_ultraringan_about, R.string.opt_preset_1080p_about,
            R.string.opt_preset_2k_about, R.string.opt_preset_kentang_about};
    static final int[] PRESET_ABOUT_GSR = {0, 0, R.string.opt_preset_ringan_about_gsr, 0, 0,
            R.string.opt_preset_superringan_about_gsr, R.string.opt_preset_ultraringan_about_gsr, 0, 0, 0};

    static String presetName(int preset) {
        return Lang.t(PRESET_LABELS[preset]);
    }

    static String presetAbout(int preset) {
        final String about = Lang.t(PRESET_ABOUT[preset]);
        return BuildConfig.LITE || PRESET_ABOUT_GSR[preset] == 0 ? about : about + " " + Lang.t(PRESET_ABOUT_GSR[preset]);
    }

    static final String[] PRESET_FILES = {"patches-540p-shadow512.bin", "patches-540p-shadow512-mobile.bin",
            "patches-480p-shadow512-mobile-max.bin", null, "patches-720p.bin", "patches-360p-shadow512-mobile-max.bin",
            "patches-270p-shadow512-mobile-max.bin", "patches-1080p.bin", "patches-1440p.bin", "patches-270p-shadow512-kentang.bin"};
    static final String[] PRESET_KEYS = {"kualitas", "seimbang", "ringan", "kustom", "tinggi", "superringan", "ultraringan",
            "1080p", "2k", "kentang"};
    static final int PRESET_BALANCED = 1, PRESET_LIGHT = 2, PRESET_CUSTOM = 3, PRESET_HIGH = 4, PRESET_SUPER_LIGHT = 5,
            PRESET_ULTRA_LIGHT = 6, PRESET_1080 = 7, PRESET_2K = 8, PRESET_POTATO = 9;
    static final int PRESET_DEFAULT = BuildConfig.LITE ? PRESET_SUPER_LIGHT : 0;
    static final boolean SHADOWS_DEFAULT = !BuildConfig.LITE;
    static final int[] PRESET_ORDER = BuildConfig.LITE ? new int[] {PRESET_BALANCED, PRESET_LIGHT, PRESET_SUPER_LIGHT,
            PRESET_ULTRA_LIGHT, PRESET_POTATO} : new int[] {PRESET_2K, PRESET_1080, PRESET_HIGH, 0, PRESET_BALANCED, PRESET_LIGHT,
            PRESET_SUPER_LIGHT, PRESET_ULTRA_LIGHT, PRESET_POTATO, PRESET_CUSTOM};

    static boolean litePresetShown(int preset) {
        return preset == PRESET_BALANCED || preset == PRESET_LIGHT || preset == PRESET_SUPER_LIGHT || preset == PRESET_ULTRA_LIGHT
                || preset == PRESET_POTATO;
    }

    static boolean potato(Context c) {
        return preset(c) == PRESET_POTATO;
    }

    static boolean highResPreset(int preset) {
        return preset == PRESET_1080 || preset == PRESET_2K;
    }

    static final String HIGH_RES_ANY_KEY = "hires_any_gpu";
    static final long HIGH_RES_MIN_RAM_MB = 7000;
    static final long TWO_K_MIN_RAM_MB = 10500;

    static boolean highResAnyGpu(Context c) {
        return !BuildConfig.LITE && prefs(c).getBoolean(HIGH_RES_ANY_KEY, false);
    }

    static boolean presetOffered(Context c, int preset) {
        if (!highResPreset(preset)) return !BuildConfig.LITE || litePresetShown(preset);
        if (BuildConfig.LITE) return false;
        final String gpu = prefs(c).getString("gpu_name", "");
        if (preset == PRESET_2K && DeviceInfo.isArmGpu(gpu) && !twoKDriverOk(gpu, effectiveDriver(c))) return false;
        return highResAnyGpu(c) || presetRuleMet(preset, gpu, DeviceInfo.ramMb(c));
    }

    static boolean presetRuleMet(int preset, String gpu, long ramMb) {
        if (preset == PRESET_2K) return DeviceInfo.twoKGpu(gpu) && (ramMb <= 0 || ramMb >= TWO_K_MIN_RAM_MB);
        return highResRuleMet(gpu, ramMb);
    }

    static boolean highResRuleMet(String gpu, long ramMb) {
        return DeviceInfo.highResGpu(gpu) && (ramMb <= 0 || ramMb >= HIGH_RES_MIN_RAM_MB);
    }

    static boolean twoKDriverOk(String gpu, String driver) {
        return !DeviceInfo.isArmGpu(gpu) || maliSurfaceSafeDriver(driver);
    }

    static int savedPresetInForce(int saved, String gpu, String driver) {
        return saved == PRESET_2K && !twoKDriverOk(gpu, driver) ? PRESET_1080 : saved;
    }

    static boolean presetListed(Context c, int preset, int selected) {
        return !highResPreset(preset) || preset == selected || presetOffered(c, preset);
    }

    static String highResDescription(Context c) {
        final String gpu = prefs(c).getString("gpu_name", "");
        final long ram = DeviceInfo.ramMb(c);
        if (BuildConfig.LITE) return "1080p/2K not offered (B4S Lite)";
        final String driver = DeviceInfo.isArmGpu(gpu) ? effectiveDriver(c) : "";
        return "1080p " + (presetOffered(c, PRESET_1080) ? "offered" : "not offered") + " (GPU rule "
                + (DeviceInfo.highResGpu(gpu) ? "met" : "not met") + ", RAM " + ram + " MB"
                + (ram > 0 && ram < HIGH_RES_MIN_RAM_MB ? " under " + HIGH_RES_MIN_RAM_MB : "") + "), 2K "
                + (presetOffered(c, PRESET_2K) ? "offered" : "not offered") + " (GPU rule " + (DeviceInfo.twoKGpu(gpu) ? "met" : "not met")
                + ", RAM " + ram + " MB" + (ram > 0 && ram < TWO_K_MIN_RAM_MB ? " under " + TWO_K_MIN_RAM_MB : "")
                + (twoKDriverOk(gpu, driver) ? "" : "; Mali driver " + driver + " is not the PanVK G925 build") + ")"
                + (highResAnyGpu(c) ? "; Lanjutan switch on" : "");
    }

    static boolean surfaceFollowsGame(Context c) {
        return gameRenderSize(c)[1] > 1080;
    }

    static int surfaceLines(Context c) {
        return surfaceFollowsGame(c) ? -1 : DISPLAY_LINES[display(c)];
    }

    static final String NO_SHADOW_PATCH = "patches-noshadow.bin";
    static final String CHEAT_PATCH = "patches-cheats.bin";
    static final String[] CHEAT_KEYS = {"onehit", "basara", "drive", "invincible"};
    static final int CHEAT_INVINCIBLE = 3;
    static final int[] CHEAT_NAMES = {R.string.opt_cheat_onehit_name, R.string.opt_cheat_basara_name, R.string.opt_cheat_drive_name,
            R.string.opt_cheat_invincible_name};
    static final boolean[] CHEAT_HAS_MODES = {false, true, true, false};
    static final int CHEAT_OFF = 0, CHEAT_UNLIMITED = 1, CHEAT_TRIGGER = 2;
    static final int[] CHEAT_MODES = {R.string.opt_cheat_mode_off, R.string.opt_cheat_mode_unlimited, R.string.opt_cheat_mode_trigger};
    static final int[] CHEAT_ABOUT = {R.string.opt_cheat_onehit_about, R.string.opt_cheat_basara_about, R.string.opt_cheat_drive_about,
            R.string.opt_cheat_invincible_about};
    static final int[][] CHEAT_MODE_ABOUT = {
            null,
            {R.string.opt_cheat_basara_mode_off_about, R.string.opt_cheat_basara_mode_unlimited_about,
                    R.string.opt_cheat_basara_mode_trigger_about},
            {R.string.opt_cheat_drive_mode_off_about, R.string.opt_cheat_drive_mode_unlimited_about,
                    R.string.opt_cheat_drive_mode_trigger_about},
            null};

    static final String LITE_HUD_PATCH = "patches-litehud.bin";
    static final String LITE_HUD_KEY = "lite_hud";
    static final int LITE_HUD_ABOUT = R.string.opt_hud_minimal_about;
    static final boolean HUD_MINIMAL_DEFAULT = BuildConfig.HUD_MINIMAL_DEFAULT;

    static final int[] DISPLAY_NAMES = {R.string.opt_display_720p, R.string.opt_display_540p, R.string.opt_display_1080p,
            R.string.opt_display_screen, R.string.opt_display_game};
    static final int[] DISPLAY_LINES = {720, 540, 1080, 0, -1};
    static final int DISPLAY_GAME = 4;

    static final int[] FPS_NAMES = {R.string.opt_fps_game, R.string.opt_fps_lock30};
    static final int FPS_SAVED_30 = 1, FPS_SAVED_60 = 2;
    static final String FPS_LOCK_KEY = "fps_lock";

    static final String DRIVER_BUNDLED = "bundled";
    static final String DRIVER_SYSTEM = "system";
    static final String DRIVER_AUTO = "auto";

    private AppFiles() {
    }

    static File dataDir() {
        return new File(Environment.getExternalStorageDirectory(), BuildConfig.DATA_DIR);
    }

    static File gameDir() {
        return new File(dataDir(), TITLE_ID);
    }

    static File folderDir(Context c) {
        final String p = prefs(c).getString("game_folder", "");
        return p.isEmpty() ? gameDir() : new File(p);
    }

    static File bootDir() {
        return new File(dataDir(), "boot");
    }

    static File userDir() {
        return new File(dataDir(), "user");
    }

    static File logDir() {
        return new File(dataDir(), "logs");
    }

    static File gameLog() {
        return new File(logDir(), "game.log");
    }

    static File envFile() {
        return new File(dataDir(), "env.txt");
    }

    static File configFile() {
        return new File(dataDir(), "basara.ini");
    }

    static File customDriverDir() {
        return new File(dataDir(), "driver");
    }

    static File dlcDir() {
        return new File(dataDir(), "dlc");
    }

    static File dlcProfile() {
        return new File(bootDir(), "content-dlc.bin");
    }

    static File pkgDir(Context c) {
        return new File(c.getFilesDir(), "pkg");
    }

    static File pkgIndex(Context c) {
        return new File(pkgDir(c), "game.idx");
    }

    static File smallDir(Context c) {
        return new File(pkgDir(c), "app0");
    }

    static File iconFile(Context c) {
        return new File(pkgDir(c), "icon0.png");
    }

    static File app0Dir(Context c) {
        final GameSource s = GameSource.load(c);
        if (s.kind() == GameSource.Kind.FOLDER) return folderDir(c);
        if (s.kind() == GameSource.Kind.MIXED) return smallDir(c);
        return s.kind() == GameSource.Kind.PACKAGES && s.mode == io.github.dezer04.b4s.pkg.GamePreparer.MODE_READ
                ? smallDir(c) : gameDir();
    }

    static boolean hasFileAccess() {
        return Environment.isExternalStorageManager();
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @SuppressWarnings("deprecation")
    static SharedPreferences freshPrefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_MULTI_PROCESS);
    }

    static int patchChoice(Context c) {
        return clamp(prefs(c).getInt("patch", 0), PATCH_FILES.length);
    }

    static int presetChoice(Context c) {
        final SharedPreferences p = prefs(c);
        if (BuildConfig.LITE) {
            final int saved = p.getInt("preset", -1);
            return litePresetShown(saved) ? saved : PRESET_DEFAULT;
        }
        if (!p.contains("preset")) return patchChoice(c) != 0 ? PRESET_CUSTOM : PRESET_DEFAULT;
        final int saved = clamp(p.getInt("preset", 0), PRESET_NAMES.length);
        final String gpu = p.getString("gpu_name", "");
        return saved == PRESET_2K && DeviceInfo.isArmGpu(gpu) ? savedPresetInForce(saved, gpu, effectiveDriver(c)) : saved;
    }

    static String twoKBlocked(Context c) {
        if (BuildConfig.LITE || presetFromEnv() >= 0) return null;
        final SharedPreferences p = prefs(c);
        if (!p.contains("preset") || p.getInt("preset", 0) != PRESET_2K) return null;
        final String gpu = p.getString("gpu_name", "");
        if (!DeviceInfo.isArmGpu(gpu)) return null;
        final String driver = effectiveDriver(c);
        if (twoKDriverOk(gpu, driver)) return null;
        return "2K saved, 1080p in force: on a Mali 2K needs the PanVK G925 driver (driver in use: " + driver + ")";
    }

    static int presetFromEnv() {
        final String value = readEnvFile().get("B4S_PRESET");
        if (value == null) return -1;
        final String key = value.toLowerCase(Locale.ROOT).replaceAll("[\\s_-]", "");
        if (key.equals("1440p")) return PRESET_2K;
        for (int i = 0; i < PRESET_KEYS.length; i++) {
            if (PRESET_KEYS[i].equals(key)) return i;
        }
        Log.w(TAG, "env.txt: unknown B4S_PRESET " + value);
        return -1;
    }

    static int preset(Context c) {
        final int forced = presetFromEnv();
        return forced >= 0 ? forced : presetChoice(c);
    }

    static int recommendedPreset(String gpu) {
        final int preset = normalRecommendedPreset(gpu);
        return BuildConfig.LITE ? litePreset(preset) : preset;
    }

    static int litePreset(int normal) {
        switch (normal) {
            case PRESET_HIGH:
            case 0:
                return PRESET_BALANCED;
            case PRESET_BALANCED:
                return PRESET_LIGHT;
            case PRESET_LIGHT:
                return PRESET_SUPER_LIGHT;
            case PRESET_SUPER_LIGHT:
            case PRESET_ULTRA_LIGHT:
                return PRESET_ULTRA_LIGHT;
            case PRESET_POTATO:
                return PRESET_POTATO;
            default:
                return -1;
        }
    }

    private static int normalRecommendedPreset(String gpu) {
        return Recommendation.normalPreset(gpu);
    }

    static boolean anisoCap4(Context c) {
        final int preset = preset(c);
        return preset == PRESET_LIGHT || preset == PRESET_SUPER_LIGHT || preset == PRESET_ULTRA_LIGHT || preset == PRESET_POTATO;
    }

    static boolean recommendedShadows(String gpu) {
        return Recommendation.shadows(gpu, recommendedPreset(gpu));
    }

    static void applyRecommended(Context c, String gpu) {
        final int preset = recommendedPreset(gpu);
        if (preset < 0) return;
        final boolean shadows = !BuildConfig.LITE && recommendedShadows(gpu);
        final SharedPreferences.Editor e = prefs(c).edit();
        if (BuildConfig.LITE) e.putBoolean(LITE_HUD_KEY, true);
        e.putInt(SHADOW_QUALITY_KEY, 0)
                .putInt("preset", preset)
                .putBoolean("shadows", shadows)
                .putInt("tex_mem", BuildConfig.LITE ? 1 : 0)
                .putInt("fps", FPS_SAVED_30)
                .putInt(FPS_LOCK_KEY, 30)
                .putBoolean(FPS_AUTO_KEY, false)
                .putBoolean("game_fps30", false)
                .putBoolean("safe_mode", false)
                .putBoolean("low_latency", true)
                .putInt("display", DISPLAY_GAME)
                .putBoolean("gsr", false)
                .putBoolean("framegen", false)
                .apply();
    }

    static boolean recommendedApplied(Context c, String gpu) {
        final int preset = recommendedPreset(gpu);
        if (preset < 0) return false;
        if (BuildConfig.LITE && !liteHud(c)) return false;
        if (shadowQualityChoice(c) != 0) return false;
        final SharedPreferences p = prefs(c);
        return presetChoice(c) == preset && p.getBoolean("shadows", SHADOWS_DEFAULT) == recommendedShadows(gpu)
                && texMemChoice(c) == (BuildConfig.LITE ? 1 : 0) && fpsLockSaved(c) == 30 && !p.getBoolean(FPS_AUTO_KEY, false)
                && !p.getBoolean("game_fps30", false)
                && !p.getBoolean("safe_mode", false) && p.getBoolean("low_latency", true)
                && p.getInt("display", DISPLAY_GAME) == DISPLAY_GAME && !p.getBoolean("gsr", false)
                && !p.getBoolean("framegen", false);
    }

    static String patchName(Context c) {
        return patchName(c, preset(c));
    }

    private static String patchName(Context c, int preset) {
        return preset == PRESET_CUSTOM ? PATCH_FILES[patchChoice(c)] : PRESET_FILES[preset];
    }

    static String presetDescription(Context c) {
        final int forced = presetFromEnv();
        final int preset = forced >= 0 ? forced : presetChoice(c);
        final String name = patchName(c, preset);
        final int shadowsForced = shadowsFromEnv();
        return PRESET_NAMES[preset] + " (" + (name.isEmpty() ? "no patch" : name) + ")"
                + (forced >= 0 ? " from env.txt B4S_PRESET" : "")
                + (shadows(c) ? "; shadows on" : "; shadows off (+ " + NO_SHADOW_PATCH + ")")
                + (shadowsForced >= 0 ? " from env.txt B4S_SHADOWS" : "")
                + shadowQualityDescription(c)
                + wideDescription(c)
                + (highResPreset(preset) ? "; " + highResDescription(c) : "")
                + (twoKBlocked(c) != null ? "; " + twoKBlocked(c) : "");
    }

    static String wideDescription(Context c) {
        final int[] wide = wideSize(c);
        if (wide == null) return "";
        final int[] base = baseRenderSize(c);
        return "; wide " + wide[0] + "x" + wide[1] + " (Layar lebar" + (wideFromEnv() >= 0 ? ", env.txt B4S_WIDE" : "")
                + "; tier " + (wideTierLower(c) ? "lower" : "same") + (wideTierFromEnv() >= 0 ? " from env.txt B4S_WIDE_TIER"
                        : ", Resolusi layar lebar " + Lang.indonesian(WIDE_TIER_NAMES[wideTierChoice(c)]))
                + (wide[1] < base[1] ? ": one tier below the preset's " + base[0] + "x" + base[1] : ": the preset's height") + ")";
    }

    static boolean shadowsChoice(Context c) {
        return prefs(c).getBoolean("shadows", SHADOWS_DEFAULT);
    }

    static int shadowsFromEnv() {
        final String value = readEnvFile().get("B4S_SHADOWS");
        if (value == null) return -1;
        final String v = value.toLowerCase(Locale.ROOT);
        if (v.equals("0") || v.equals("off") || v.equals("mati")) return 0;
        if (v.equals("1") || v.equals("on") || v.equals("aktif")) return 1;
        Log.w(TAG, "env.txt: unknown B4S_SHADOWS " + value);
        return -1;
    }

    static boolean shadows(Context c) {
        final int forced = shadowsFromEnv();
        return forced >= 0 ? forced == 1 : shadowsChoice(c) && !potato(c);
    }

    static final int[] SHADOW_QUALITY_NAMES = {R.string.opt_shadow_quality_auto, R.string.opt_shadow_quality_low,
            R.string.opt_shadow_quality_medium, R.string.opt_shadow_quality_high};
    static final int[] SHADOW_QUALITY_SIZES = {0, 512, 1024, 2048};
    static final int[] SHADOW_QUALITY_ABOUT = {R.string.opt_shadow_quality_auto_about, R.string.opt_shadow_quality_low_about,
            R.string.opt_shadow_quality_medium_about, R.string.opt_shadow_quality_high_about};
    static final String SHADOW_QUALITY_KEY = "shadow_size";
    static final String SHADOW_PATCH_PREFIX = "patches-shadow";
    static final boolean SHADOW_BIAS_DEFAULT = true;

    static int shadowQualityChoice(Context c) {
        return clamp(prefs(c).getInt(SHADOW_QUALITY_KEY, 0), 
