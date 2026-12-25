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
        return clamp(prefs(c).getInt(SHADOW_QUALITY_KEY, 0), SHADOW_QUALITY_SIZES.length);
    }

    static int shadowSizeFromEnv() {
        final String value = readEnvFile().get("B4S_SHADOW_SIZE");
        if (value == null) return -1;
        final String v = value.trim().toLowerCase(Locale.ROOT);
        if (v.equals("auto") || v.equals("otomatis") || v.equals("0")) return 0;
        for (int size : SHADOW_QUALITY_SIZES) if (size > 0 && v.equals(String.valueOf(size))) return size;
        Log.w(TAG, "env.txt: unknown B4S_SHADOW_SIZE " + value);
        return -1;
    }

    static int presetShadowSize(String patchName) {
        if (patchName.contains("shadow512")) return 512;
        if (patchName.contains("shadow1024")) return 1024;
        return 2048;
    }

    static int shadowSize(Context c) {
        final int forced = shadowSizeFromEnv();
        final int size = forced >= 0 ? forced : SHADOW_QUALITY_SIZES[shadowQualityChoice(c)];
        return size > 0 ? size : presetShadowSize(patchName(c));
    }

    static int shadowBiasFromEnv() {
        final String value = readEnvFile().get("B4S_SHADOW_BIAS");
        if (value == null) return -1;
        final String v = value.trim().toLowerCase(Locale.ROOT);
        if (v.equals("0") || v.equals("off") || v.equals("mati")) return 0;
        if (v.equals("1") || v.equals("on") || v.equals("aktif")) return 1;
        Log.w(TAG, "env.txt: unknown B4S_SHADOW_BIAS " + value);
        return -1;
    }

    static boolean shadowBias(Context c) {
        final int forced = shadowBiasFromEnv();
        return shadowSize(c) < 2048 && (forced >= 0 ? forced == 1 : SHADOW_BIAS_DEFAULT);
    }

    static String shadowLayer(Context c) {
        if (!shadows(c)) return null;
        final int size = shadowSize(c);
        final boolean bias = shadowBias(c);
        if (size == presetShadowSize(patchName(c)) && !bias) return null;
        return SHADOW_PATCH_PREFIX + size + (bias ? "-bias" : "") + ".bin";
    }

    static String shadowQualityDescription(Context c) {
        final int forced = shadowSizeFromEnv();
        final String chosen = forced >= 0 ? (forced == 0 ? "auto" : String.valueOf(forced)) + " from env.txt B4S_SHADOW_SIZE"
                : Lang.indonesian(SHADOW_QUALITY_NAMES[shadowQualityChoice(c)]);
        if (!shadows(c)) return "; Kualitas bayangan " + chosen + " not applied (shadows off)";
        final int size = shadowSize(c);
        final String layer = shadowLayer(c);
        final int biasForced = shadowBiasFromEnv();
        return "; shadow maps " + size + "x" + size + " (Kualitas bayangan " + chosen
                + (layer == null ? ", the preset's own" : ", + " + layer)
                + (shadowBias(c) ? "; caster bias x" + 2048 / size : size < 2048 ? "; caster bias as the game's" : "")
                + (biasForced >= 0 && size < 2048 ? " from env.txt B4S_SHADOW_BIAS" : "") + ")";
    }

    static byte[] shadowPatch(int size, boolean bias) {
        if (size != 512 && size != 1024 && size != 2048) throw new IllegalArgumentException("shadow map size " + size);
        final boolean scaled = bias && size < 2048;
        final java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(256).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.put("G3PATCH2".getBytes(StandardCharsets.US_ASCII)).putLong(0x400000L).putLong(scaled ? 3 : 2);
        b.putLong(0xb48a12L).putLong(4).putInt(size);
        b.putLong(0xb4a151L).putLong(6);
        if (size == 2048) b.put(hex("83c61f83e6e0"));
        else b.put((byte) 0xbe).putInt(size).put((byte) 0x90);
        if (scaled) {
            final long code = 0xb4b21aL, constant = size == 512 ? 0x109702cL : 0x1066130L;
            b.putLong(code).putLong(41);
            b.put(hex("c4c17b1086ec000000c5f85905")).putInt((int) (constant - (code + 17)));
            b.put(hex("c5fb1100c4c17a1086fc000000c5fa114008660f1f440000"));
        }
        return java.util.Arrays.copyOf(b.array(), b.position());
    }

    static boolean wideChoice(Context c) {
        return prefs(c).getBoolean("widescreen", false);
    }

    static int wideFromEnv() {
        final String value = readEnvFile().get("B4S_WIDE");
        if (value == null) return -1;
        final String v = value.toLowerCase(Locale.ROOT);
        if (v.equals("0") || v.equals("off") || v.equals("mati")) return 0;
        if (v.equals("1") || v.equals("on") || v.equals("aktif")) return 1;
        Log.w(TAG, "env.txt: unknown B4S_WIDE " + value);
        return -1;
    }

    static boolean wideOn(Context c) {
        final int forced = wideFromEnv();
        return forced >= 0 ? forced == 1 : wideChoice(c);
    }

    static final int[][] RENDER_TIERS = {{500, 280}, {640, 360}, {860, 480}, {960, 540}, {1280, 720}, {1920, 1080},
            {2560, 1440}};
    static final boolean WIDE_TIER_LOWER_DEFAULT = false;
    static final String WIDE_TIER_KEY = "wide_tier";
    static final int[] WIDE_TIER_NAMES = {R.string.opt_wide_tier_preset, R.string.opt_wide_tier_lower};
    static final int[] WIDE_TIER_ABOUT = {R.string.opt_wide_tier_preset_about, R.string.opt_wide_tier_lower_about};

    static int wideTierChoice(Context c) {
        return clamp(prefs(c).getInt(WIDE_TIER_KEY, WIDE_TIER_LOWER_DEFAULT ? 1 : 0), WIDE_TIER_NAMES.length);
    }

    static int wideTierFromEnv() {
        final String value = readEnvFile().get("B4S_WIDE_TIER");
        if (value == null) return -1;
        final String v = value.trim().toLowerCase(Locale.ROOT);
        if (v.equals("same") || v.equals("sama")) return 0;
        if (v.equals("lower") || v.equals("bawah")) return 1;
        Log.w(TAG, "env.txt: unknown B4S_WIDE_TIER " + value);
        return -1;
    }

    static boolean wideTierLower(Context c) {
        final int forced = wideTierFromEnv();
        return forced >= 0 ? forced == 1 : wideTierChoice(c) == 1;
    }

    static int[] wideTier(int[] base, boolean lower) {
        if (!lower) return base;
        int[] below = base;
        for (int[] tier : RENDER_TIERS) if (tier[1] < base[1]) below = tier;
        return below;
    }

    static int[] wideSize(Context c) {
        return wideSize(c, wideTierLower(c));
    }

    static int[] wideSize(Context c, boolean lower) {
        if (!wideOn(c)) return null;
        final int[] base = baseRenderSize(c);
        if (preset(c) == PRESET_CUSTOM || patchName(c).isEmpty()) return null;
        final int[] screen = screenSides(c);
        return wideSizeFor(base, lower, screen[0], screen[1]);
    }

    static int[] wideSizeFor(int[] base, boolean lower, int w, int h) {
        if (!widerThan16x9(w, h)) return null;
        final int[] tier = wideTier(base, lower);
        final int wide = Math.min(Math.round(tier[1] * (float) w / h / 20f) * 20, WIDE_MAX_WIDTH);
        return wide > tier[0] ? new int[] {wide, tier[1]} : null;
    }

    static final int WIDE_MAX_WIDTH = 3820;

    static int[] screenSides(Context c) {
        try {
            final android.graphics.Rect r = c.getSystemService(android.view.WindowManager.class).getMaximumWindowMetrics().getBounds();
            return new int[] {Math.max(r.width(), r.height()), Math.min(r.width(), r.height())};
        } catch (RuntimeException e) {
            Log.w(TAG, "screen size: " + e);
            return new int[] {0, 0};
        }
    }

    static boolean widerThan16x9(int longSide, int shortSide) {
        return longSide > 0 && shortSide > 0 && longSide * 9 > shortSide * 16 + shortSide / 10;
    }

    static final int[] FIT_NAMES = {R.string.opt_fit_bars, R.string.opt_fit_stretch};
    static final int[] FIT_ABOUT = {R.string.opt_fit_bars_about, R.string.opt_fit_stretch_about};
    static final int FIT_BARS = 0, FIT_STRETCH = 1;
    static final String FIT_KEY = "fit_mode";
    static final int STRETCH_OK = 0, STRETCH_WIDE = 1, STRETCH_NARROW = 2;

    static int fitChoice(Context c) {
        return clamp(prefs(c).getInt(FIT_KEY, FIT_BARS), FIT_NAMES.length);
    }

    static int fitFromEnv() {
        final String value = readEnvFile().get("B4S_FIT");
        if (value == null) return -1;
        final String v = value.toLowerCase(Locale.ROOT);
        if (v.equals("stretch") || v.equals("regang") || v.equals("1")) return FIT_STRETCH;
        if (v.equals("fit") || v.equals("pas") || v.equals("bars") || v.equals("0")) return FIT_BARS;
        Log.w(TAG, "env.txt: unknown B4S_FIT " + value);
        return -1;
    }

    static int fit(Context c) {
        final int forced = fitFromEnv();
        return forced >= 0 ? forced : fitChoice(c);
    }

    static int stretchBlock(Context c) {
        if (wideSize(c) != null) return STRETCH_WIDE;
        final int[] screen = screenSides(c);
        return widerThan16x9(screen[0], screen[1]) ? STRETCH_OK : STRETCH_NARROW;
    }

    static boolean stretch(Context c) {
        return fit(c) == FIT_STRETCH && stretchBlock(c) == STRETCH_OK;
    }

    static String fitDescription(Context c) {
        final boolean chosen = fit(c) == FIT_STRETCH;
        final int block = chosen ? stretchBlock(c) : STRETCH_OK;
        return (chosen && block == STRETCH_OK ? "stretch (Regang penuh)" : "bars (Pas)")
                + (fitFromEnv() >= 0 ? " from env.txt B4S_FIT" : "")
                + (block == STRETCH_WIDE ? ", stretch chosen but off: Layar lebar in force"
                        : block == STRETCH_NARROW ? ", stretch chosen but off: screen not wider than 16:9" : "");
    }

    static byte[] widePatch(int w, int h) {
        final java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(1024).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.put("G3PATCH2".getBytes(StandardCharsets.US_ASCII)).putLong(0x400000L).putLong(13);
        final java.util.function.BiConsumer<Long, byte[]> put = (off, data) -> b.putLong(off).putLong(data.length).put(data);
        final byte[] wb = java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(w).array();
        final byte[] hb = java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(h).array();
        final byte[] pair = java.nio.ByteBuffer.allocate(8).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(w).putInt(h).array();
        put.accept(0xdbc322L, wb);
        put.accept(0xdbc32dL, hb);
        put.accept(0xdbc362L, pair);
        put.accept(0xdbcbebL, pair);
        put.accept(0xdbd21dL, wb);
        put.accept(0xdbd227L, hb);
        put.accept(0xdbd28aL, wb);
        put.accept(0xdbd294L, hb);
        put.accept(0xaea909L, hex("c57828c4c5f828ecc57828cac57828d2c57828dac57828e2c5f828fac5f828da0f1f840000000000"));
        put.accept(0x1d8f35L, hex("c5f970e344c5e1fae4c5f85be4c5d85e2d4ebded00c5f970f5b4c5d05df6c4e279183d3cbded00c5c85ff7" +
                "c5d85ee6c5d812ccc5f970dcff6690"));
        put.accept(0xb3954cL, hex("c5fa1005f4a85200c4c17a590ec4c17a110ec4c17a594614c4c17a11461490909090909090909090909090"));
        put.accept(0x1063e48L, hex("398ee33f"));
        put.accept(0xaec2d0L, hex(
                "8b068b4e088b5604448b460c29c14129d0c5f22ac8c5ea2ad1c5e22adac4c15a2ae0b80000003fc5f96ec0c5ea59e8c5" +
                "f258edc5da59f0c5e258f6c5c057ff488d059af086004839077444488d050e9d86004839077438488b87000100004885" +
                "c0742c8b888400000085c97e22c53a2a8080000000c5322ac9c4413a5ec1c53a59c4c4416a5cc0c53a59c0c5ba5fffc5" +
                "f258d2c5e258e4c5f258ff48c787d001000000000000c5fa11bfd8010000c5fa119fdc010000c5fa11afe0010000c5fa" +
                "119fe4010000c5fa1197e8010000c5fa119fec010000c5fa118ff0010000c5fa11b7f4010000c5fa11aff8010000c5fa" +
                "11b7fc010000c5fa119700020000c5fa11b704020000c5fa118f08020000c5fa11a70c020000c5fa11af10020000c5fa" +
                "11a714020000c5fa119718020000c5fa11a71c020000c3cccccccccccccccccccccccccccccccccccccccccccccccccc"));
        return java.util.Arrays.copyOf(b.array(), b.position());
    }

    private static byte[] hex(String s) {
        final byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return out;
    }

    static boolean cheats(Context c) {
        return prefs(c).getBoolean("cheats", false);
    }

    static boolean cheat(Context c, int k) {
        return cheatMode(c, k) != CHEAT_OFF;
    }

    static int cheatMode(Context c, int k) {
        final SharedPreferences p = prefs(c);
        final boolean on = p.getBoolean("cheat_" + CHEAT_KEYS[k], false);
        if (!CHEAT_HAS_MODES[k]) return on ? CHEAT_UNLIMITED : CHEAT_OFF;
        final int mode = p.getInt("cheat_" + CHEAT_KEYS[k] + "_mode", on ? CHEAT_UNLIMITED : CHEAT_OFF);
        return mode >= CHEAT_OFF && mode <= CHEAT_TRIGGER ? mode : CHEAT_OFF;
    }

    static void setCheatMode(Context c, int k, int mode) {
        final SharedPreferences.Editor e = prefs(c).edit().putBoolean("cheat_" + CHEAT_KEYS[k], mode != CHEAT_OFF);
        if (CHEAT_HAS_MODES[k]) e.putInt("cheat_" + CHEAT_KEYS[k] + "_mode", mode);
        e.apply();
    }

    static String cheatList(Context c) {
        final StringBuilder s = new StringBuilder();
        for (int k = 0; k < CHEAT_KEYS.length; k++) {
            final int mode = cheatMode(c, k);
            if (mode == CHEAT_OFF) continue;
            s.append(s.length() > 0 ? "," : "").append(CHEAT_KEYS[k]).append(mode == CHEAT_TRIGGER ? "_trigger" : "");
        }
        return s.length() > 0 ? s.toString() : "none";
    }

    static boolean cheatsInForce(Context c) {
        final List<String> layers = patchLayers(c);
        return layeredPatchFile(c, patchName(c), layers).isFile();
    }

    static String cheatDescription(Context c) {
        if (!cheatsInForce(c)) return CHEAT_PATCH + " could not be laid over the preset (no cheats in the menu)";
        final String list = cheats(c) ? cheatList(c) : "none";
        return CHEAT_PATCH + " in force; at the start: " + (list.equals("none") ? "none on" : list)
                + (cheats(c) ? "" : " (the launcher's switch is off)") + " (B4S_CHEATS; switchable in the in-game menu)";
    }

    static String cheatsAtStart(Context c) {
        return cheats(c) ? cheatList(c) : "none";
    }

    static boolean liteHud(Context c) {
        return prefs(c).getBoolean(LITE_HUD_KEY, HUD_MINIMAL_DEFAULT);
    }

    static String liteHudAtStart(Context c) {
        return liteHud(c) ? "dialog,notice" : "none";
    }

    static int displayChoice(Context c) {
        if (BuildConfig.LITE) {
            final int saved = prefs(c).getInt("display", DISPLAY_GAME);
            return liteDisplayShown(saved) ? saved : DISPLAY_GAME;
        }
        return clamp(prefs(c).getInt("display", DISPLAY_GAME), DISPLAY_LINES.length);
    }

    static boolean liteDisplayShown(int display) {
        return display == DISPLAY_GAME || display == 1 || display == 0;
    }

    static final int[] LAUNCHER_ORIENTATION_NAMES = {R.string.opt_launcher_orientation_follow,
            R.string.opt_launcher_orientation_landscape, R.string.opt_launcher_orientation_portrait};
    static final int LAUNCHER_FOLLOW = 0, LAUNCHER_LANDSCAPE = 1, LAUNCHER_PORTRAIT = 2;

    static int launcherOrientation(Context c) {
        return clamp(prefs(c).getInt("launcher_orientation", LAUNCHER_FOLLOW), LAUNCHER_ORIENTATION_NAMES.length);
    }

    static final String[] DISPLAY_KEYS = {"720", "540", "1080", "screen", "game"};

    static int display(Context c) {
        final String value = readEnvFile().get("B4S_DISPLAY");
        if (value != null) {
            for (int i = 0; i < DISPLAY_KEYS.length; i++) {
                if (DISPLAY_KEYS[i].equals(value.toLowerCase(Locale.ROOT))) return i;
            }
            Log.w(TAG, "env.txt: unknown B4S_DISPLAY " + value);
        }
        return displayChoice(c);
    }

    static final int MALI_SURFACE_MAX_LINES = 1080;

    static boolean maliNativeSurface(Context c) {
        final String value = readEnvFile().get("B4S_MALI_SURFACE");
        if (value == null) return maliSurfaceSafeDriver(effectiveDriver(c));
        final String v = value.toLowerCase(Locale.ROOT);
        return v.equals("native") || v.equals("off") || v.equals("0") || v.equals("mati");
    }

    static boolean maliSurfaceSafeDriver(String driver) {
        return driver != null && driver.toLowerCase(Locale.ROOT).contains("g925");
    }

    static boolean jimVulkanR10(String driver) {
        return driver != null && driver.toLowerCase(Locale.ROOT).contains("mali-panvk-27.0.0-devel-r10");
    }

    static int fpsChoice(Context c) {
        return clamp(prefs(c).getInt("fps", 0), FPS_NAMES.length);
    }

    static boolean gameFps30(Context c) {
        return prefs(c).getBoolean("game_fps30", false);
    }

    static boolean frameCap30(Context c) {
        return frameCap(c) == 30;
    }

    static int fpsLockSaved(Context c) {
        final SharedPreferences p = prefs(c);
        if (p.contains(FPS_LOCK_KEY)) return FpsLock.clamp(p.getInt(FPS_LOCK_KEY, FpsLock.DEFAULT));
        return p.contains("fps") && p.getInt("fps", FPS_SAVED_30) == FPS_SAVED_60 ? 60 : FpsLock.DEFAULT;
    }

    static void setFpsLock(Context c, int fps) {
        final int lock = FpsLock.clamp(fps);
        prefs(c).edit().putInt(FPS_LOCK_KEY, lock).putInt("fps", lock >= 60 ? FPS_SAVED_60 : FPS_SAVED_30)
                .putBoolean(FPS_AUTO_KEY, false).apply();
    }

    static final String FPS_AUTO_KEY = "fps_auto";

    static boolean fpsAutoSaved(Context c) {
        return prefs(c).getBoolean(FPS_AUTO_KEY, false);
    }

    static void setFpsAuto(Context c, int ceiling) {
        final int lock = ceiling >= 60 ? 60 : 30;
        prefs(c).edit().putInt(FPS_LOCK_KEY, lock).putInt("fps", lock >= 60 ? FPS_SAVED_60 : FPS_SAVED_30)
                .putBoolean(FPS_AUTO_KEY, true).apply();
    }

    static int fpsAutoFromEnv() {
        final String value = readEnvFile().get("B4S_FPS_AUTO");
        if (value == null) return -1;
        return "1".equals(value.trim()) ? 1 : 0;
    }

    static boolean fpsAuto(Context c) {
        if (gameFps30(c)) return false;
        final int env = fpsAutoFromEnv();
        return env >= 0 ? env == 1 : fpsAutoSaved(c);
    }

    static int fpsLimitFromEnv() {
        final String value = readEnvFile().get("B4S_FPS_LIMIT");
        if (value == null) return -1;
        try {
            final int fps = Integer.parseInt(value.trim());
            if (fps >= FpsLock.MIN && fps <= FpsLock.MAX) return fps;
        } catch (NumberFormatException ignored) {
        }
        Log.w(TAG, "env.txt: B4S_FPS_LIMIT " + value + " is not a whole number from " + FpsLock.MIN + " to " + FpsLock.MAX);
        return -1;
    }

    static int fpsLimit(Context c) {
        final int forced = fpsLimitFromEnv();
        return forced >= 0 ? forced : fpsLockSaved(c);
    }

    static int frameCap(Context c) {
        return gameFps30(c) ? 30 : fpsLimit(c);
    }

    static float[] panelRates(Context c) {
        try {
            final android.hardware.display.DisplayManager dm = c.getSystemService(android.hardware.display.DisplayManager.class);
            final android.view.Display d = dm != null ? dm.getDisplay(android.view.Display.DEFAULT_DISPLAY) : null;
            if (d == null) return new float[0];
            final android.view.Display.Mode now = d.getMode();
            final android.view.Display.Mode[] modes = d.getSupportedModes();
            final float[] same = new float[modes.length], any = new float[modes.length];
            int n = 0;
            for (int i = 0; i < modes.length; i++) {
                any[i] = modes[i].getRefreshRate();
                if (modes[i].getPhysicalWidth() == now.getPhysicalWidth() && modes[i].getPhysicalHeight() == now.getPhysicalHeight()) {
                    same[n++] = modes[i].getRefreshRate();
                }
            }
            return FpsLock.distinct(n > 0 ? java.util.Arrays.copyOf(same, n) : any);
        } catch (RuntimeException e) {
            Log.w(TAG, "display modes: " + e);
            return new float[0];
        }
    }

    static float panelRateNow(Context c) {
        try {
            final android.hardware.display.DisplayManager dm = c.getSystemService(android.hardware.display.DisplayManager.class);
            final android.view.Display d = dm != null ? dm.getDisplay(android.view.Display.DEFAULT_DISPLAY) : null;
            return d != null ? d.getRefreshRate() : 0f;
        } catch (RuntimeException e) {
            return 0f;
        }
    }

    static String frameRateDescription(Context c) {
        final int cap = frameCap(c);
        final StringBuilder s = new StringBuilder();
        if (gameFps30(c)) {
            s.append("the game's own 30 fps mode (B4S_FPS30: its 29.97 fps limiter, variable time step) + 30 fps cap");
            if (fpsLimit(c) != 30) s.append(" (lock ").append(fpsLimit(c)).append(" not used with that mode)");
        } else if (fpsAuto(c)) {
            s.append(cap).append(" fps lock as the ceiling of ").append(FpsLock.autoDescription(panelRates(c), cap))
                    .append(" (B4S_FRAME_CAP=").append(cap).append(" at the start; the game's own 60/29.97 fps choice per scene, ")
                    .append("variable time step)");
            if (fpsAutoFromEnv() >= 0) s.append(" from env.txt B4S_FPS_AUTO");
            final Map<String, String> env = readEnvFile();
            if (env.containsKey("B4S_FRAME_CAP")) s.append("; env.txt B4S_FRAME_CAP=").append(env.get("B4S_FRAME_CAP")).append(" wins");
            if (env.containsKey("B4S_FRAME_RATE")) s.append("; env.txt B4S_FRAME_RATE=").append(env.get("B4S_FRAME_RATE")).append(" wins");
            return s.toString();
        } else {
            final int lock = fpsLimit(c);
            final boolean preset = java.util.Arrays.binarySearch(FpsLock.PRESETS, lock) >= 0;
            s.append(lock).append(" fps lock (B4S_FRAME_CAP=").append(lock).append(preset ? ", preset" : ", custom")
                    .append("; the game's own 60/29.97 fps choice per scene, variable time step)");
            if (fpsLimitFromEnv() >= 0) s.append(" from env.txt B4S_FPS_LIMIT");
        }
        s.append("; ").append(FpsLock.panelDescription(panelRates(c), cap));
        final Map<String, String> env = readEnvFile();
        if (env.containsKey("B4S_FRAME_CAP")) s.append("; env.txt B4S_FRAME_CAP=").append(env.get("B4S_FRAME_CAP")).append(" wins");
        if (env.containsKey("B4S_FRAME_RATE")) s.append("; env.txt B4S_FRAME_RATE=").append(env.get("B4S_FRAME_RATE")).append(" wins");
        return s.toString();
    }

    static boolean menuTarget(Context c) {
        return prefs(c).getBoolean("menu_target", true);
    }

    static boolean imageSharpener(Context c) {
        if (BuildConfig.LITE) return false;
        return prefs(c).getBoolean("gsr", false);
    }

    static boolean lowLatency(Context c) {
        return prefs(c).getBoolean("low_latency", true);
    }

    static String lowLatencyPartsOff(String gpu) {
        return DeviceInfo.isMali(gpu) && !DeviceInfo.bigNewMali(gpu) ? "swapchain" : "";
    }

    static boolean hud(Context c) {
        return prefs(c).getBoolean("hud", false);
    }

    static final int[] TEX_MEM_NAMES = {R.string.opt_tex_mem_auto, R.string.opt_tex_mem_low, R.string.opt_tex_mem_full};
    static final String[] TEX_MEM_KEYS = {"auto", "low", "full"};
    static final int[] TEX_MEM_ABOUT = {R.string.opt_tex_mem_auto_about, R.string.opt_tex_mem_low_about, R.string.opt_tex_mem_full_about};

    static int texMemChoice(Context c) {
        return clamp(prefs(c).getInt("tex_mem", 0), TEX_MEM_KEYS.length);
    }

    static int texMemFromEnv() {
        final String value = readEnvFile().get("B4S_TEX_MEM");
        if (value == null) return -1;
        for (int i = 0; i < TEX_MEM_KEYS.length; i++) {
            if (TEX_MEM_KEYS[i].equals(value.trim().toLowerCase(Locale.ROOT))) return i;
        }
        Log.w(TAG, "env.txt: unknown B4S_TEX_MEM " + value);
        return -1;
    }

    static String texMemDescription(Context c) {
        final int forced = texMemFromEnv();
        final int choice = forced >= 0 ? forced : texMemChoice(c);
        return Lang.indonesian(TEX_MEM_NAMES[choice]) + " (B4S_TEX_MEM=" + TEX_MEM_KEYS[choice] + (forced >= 0 ? " from env.txt)" : ")");
    }

    static boolean thermalGovernor(Context c) {
        final SharedPreferences p = prefs(c);
        return p.getBoolean("thermal_gov", thermalGovernorDefault(p.getString("gpu_name", "")));
    }

    static boolean thermalGovernorDefault(String gpu) {
        final int model = DeviceInfo.adrenoModel(gpu);
        return model >= 600 && model < 700;
    }

    static int thermalGovernorFromEnv(Context c) {
        final String value = readEnvFile().get("B4S_THERMAL_GOV");
        if (value == null) return -1;
        if (value.isEmpty()) return thermalGovernorDefault(prefs(c).getString("gpu_name", "")) ? 1 : 0;
        return value.startsWith("1") ? 1 : 0;
    }

    static String thermalGovernorDescription(Context c) {
        final boolean on = thermalGovernor(c);
        final String who = prefs(c).contains("thermal_gov") ? "player" : on ? "default on an Adreno 6xx" : "default off on this GPU";
        final int forced = thermalGovernorFromEnv(c);
        if (forced < 0) return (on ? "on" : "off") + " (" + who + "; B4S_THERMAL_GOV=" + (on ? "1" : "0") + ")";
        return (forced == 1 ? "on" : "off") + " (env.txt B4S_THERMAL_GOV=" + readEnvFile().get("B4S_THERMAL_GOV")
                + " wins; the launcher's switch: " + (on ? "on" : "off") + ", " + who + ")";
    }

    static boolean safeMode(Context c) {
        return prefs(c).getBoolean("safe_mode", false);
    }

    static int[] gameRenderSize(Context c) {
        final int[] base = baseRenderSize(c);
        final int[] wide = wideSize(c);
        return wide != null ? wide : base;
    }

    static int[] baseRenderSize(Context c) {
        return renderSizeOf(patchName(c));
    }

    static int[] renderSizeOf(String name) {
        if (name.isEmpty()) return new int[] {1920, 1080};
        if (name.contains("1440p")) return new int[] {2560, 1440};
        if (name.contains("1080p")) return new int[] {1920, 1080};
        if (name.contains("270p")) return new int[] {500, 280};
        if (name.contains("360p")) return new int[] {640, 360};
        if (name.contains("480p")) return new int[] {860, 480};
        if (name.contains("540p")) return new int[] {960, 540};
        if (name.contains("720p")) return new int[] {1280, 720};
        return new int[] {1920, 1080};
    }

    static final String MENU_TARGET = "nativePS4/movie/RenderTargetTexture_ps4.rtex";

    static File prepareMenuTargetMod(Context c) {
        final int[] size = gameRenderSize(c);
        if (size[1] >= 1080) return null;
        final byte[] d = new byte[16];
        try (RandomAccessFile f = new RandomAccessFile(new File(app0Dir(c), MENU_TARGET), "r")) {
            f.readFully(d);
        } catch (IOException e) {
            Log.w(TAG, "menu target: " + e);
            return null;
        }
        if (d[0] != 'R' || d[1] != 'T' || d[2] != 'X' || d[3] != 0 || (d[4] & 0xff) != 0x9e) {
            Log.w(TAG, "menu target: unexpected header");
            return null;
        }
        final int dims = (le32(d, 8) & 0x3f) | size[0] << 6 | size[1] << 19;
        for (int i = 0; i < 4; ++i) d[8 + i] = (byte) (dims >>> (8 * i));
        final File mods = new File(c.getFilesDir(), "mods");
        final File out = new File(mods, MENU_TARGET);
        try {
            final File dir = out.getParentFile();
            if (dir != null && !dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
            try (OutputStream o = new FileOutputStream(out)) {
                o.write(d);
            }
        } catch (IOException e) {
            Log.w(TAG, "menu target: " + e);
            return null;
        }
        return mods;
    }

    static boolean touchControls(Context c) {
        return prefs(c).getBoolean("touch", true);
    }

    static final String TWO_PLAYER_KEY = "two_player_touch", TWO_PLAYER_TOUCH_KEY = "two_player_touch_player";

    static boolean twoPlayer(Context c) {
        return prefs(c).getBoolean(TWO_PLAYER_KEY, false);
    }

    static int twoPlayerTouch(Context c) {
        return prefs(c).getInt(TWO_PLAYER_TOUCH_KEY, 1) == 2 ? 2 : 1;
    }

    static int touchPort(Context c) {
        return twoPlayer(c) ? twoPlayerTouch(c) : 0;
    }

    static int touchPortFromEnv() {
        final String value = readEnvFile().get("B4S_TOUCH_PORT");
        if (value == null) return -1;
        final String v = value.trim();
        return v.equals("1") ? 1 : v.equals("2") ? 2 : 0;
    }

    static String twoPlayerDescription(int touchPort, boolean fromEnv) {
        final String what = touchPort == 0 ? "off" : "on: on-screen controls -> Player " + touchPort + " (user " + touchPort
                + "), gamepad -> Player " + (3 - touchPort) + " (user " + (3 - touchPort) + ")";
        return what + (fromEnv ? " (env.txt B4S_TOUCH_PORT)" : "");
    }

    static boolean swapConfirm(Context c) {
        return prefs(c).getBoolean("swap_confirm", false);
    }

    static boolean gpuStats(Context c) {
        return prefs(c).getBoolean("gpu_stats", false);
    }

    static boolean memoryWarning(Context c) {
        return prefs(c).getBoolean("memory_warn", true);
    }

    static String driverChoice(Context c) {
        return prefs(c).getString("driver", DRIVER_AUTO);
    }

    static String effectiveDriver(Context c) {
        final String choice = driverChoice(c);
        if (!DRIVER_AUTO.equals(choice)) return choice;
        final String gpu = DeviceInfo.gpuName(c);
        if (DeviceInfo.turnipVerified(gpu)) return DRIVER_BUNDLED;
        if (!DeviceInfo.systemVulkanUsable(c) && DeviceInfo.isAdreno(gpu)) return DRIVER_BUNDLED;
        return DRIVER_SYSTEM;
    }

    private static int clamp(int v, int n) {
        return v < 0 || v >= n ? 0 : v;
    }

    static List<String> missingBootFiles() {
        final List<String> missing = new ArrayList<>();
        for (String name : new String[] {"boot-linked.bin", "import_names.txt"}) {
            if (!new File(bootDir(), name).isFile()) missing.add("boot/" + name);
        }
        return missing;
    }

    static File contentProfile() {
        final File dlc = dlcProfile();
        final String[] installed = dlcDir().list();
        if (dlc.isFile() && installed != null && installed.length > 0) return dlc;
        final File nodlc = new File(bootDir(), "content-nodlc.bin");
        return nodlc.isFile() ? nodlc : null;
    }

    static File patchFile(Context c) {
        final String name = patchName(c);
        final File f = name.isEmpty() ? null : new File(bootDir(), name);
        final File base = f != null && f.isFile() ? f : null;
        final List<String> layers = patchLayers(c);
        if (layers.isEmpty()) return base;
        final File layered = layeredPatchFile(c, name, layers);
        return layered.isFile() ? layered : base;
    }

    static List<String> patchLayers(Context c) {
        final List<String> layers = new ArrayList<>();
        if (!shadows(c)) layers.add(NO_SHADOW_PATCH);
        final String shadowLayer = shadowLayer(c);
        if (shadowLayer != null) layers.add(shadowLayer);
        final int[] wide = wideSize(c);
        if (wide != null) layers.add(WIDE_PATCH_PREFIX + wide[0] + "x" + wide[1] + ".bin");
        if (menuResLayer(patchName(c), wide != null)) layers.add(MENU_RES_PATCH);
        if (!BuildConfig.LITE || cheats(c)) layers.add(CHEAT_PATCH);
        layers.add(LITE_HUD_PATCH);
        return layers;
    }

    static final String WIDE_PATCH_PREFIX = "patches-wide-";
    static final String MENU_RES_PATCH = "patches-menures.bin";

    static boolean menuResLayer(String presetFile, boolean wide) {
        return wide && PRESET_FILES[PRESET_2K].equals(presetFile);
    }

    static byte[] menuResPatch() {
        final java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(64).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.put("G3PATCH2".getBytes(StandardCharsets.US_ASCII)).putLong(0x400000L).putLong(1);
        final byte[] code = hex("81bb0c010000800700007550488b05f2f97c00");
        b.putLong(0xd5230bL).putLong(code.length).put(code);
        return java.util.Arrays.copyOf(b.array(), b.position());
    }

    private static byte[] layerBytes(Context c, String layer) throws IOException {
        if (layer.startsWith(WIDE_PATCH_PREFIX)) {
            final String[] wh = stemOf(layer).substring(WIDE_PATCH_PREFIX.length()).split("x");
            return widePatch(Integer.parseInt(wh[0]), Integer.parseInt(wh[1]));
        }
        if (layer.equals(MENU_RES_PATCH)) return menuResPatch();
        if (layer.startsWith(SHADOW_PATCH_PREFIX)) {
            final String spec = stemOf(layer).substring(SHADOW_PATCH_PREFIX.length());
            return shadowPatch(Integer.parseInt(spec.replace("-bias", "")), spec.endsWith("-bias"));
        }
        try (InputStream in = c.getAssets().open(io.github.dezer04.b4s.boot.BootFiles.ASSET_DIR + "/" + layer)) {
            return readBytes(in);
        }
    }

    static File layeredPatchFile(Context c, String name, List<String> layers) {
        final StringBuilder stem = new StringBuilder(name.isEmpty() ? "none" : stemOf(name));
        for (String layer : layers) stem.append('+').append(stemOf(layer).replaceFirst("^patches-", ""));
        return new File(new File(c.getFilesDir(), "patches"), stem + ".bin");
    }

    private static String stemOf(String name) {
        return name.endsWith(".bin") ? name.substring(0, name.length() - 4) : name;
    }

    static void layerPatches(File base, byte[][] layers, File out) throws IOException {
        final byte[] b = base != null ? readBytes(base) : null;
        final List<byte[]> files = new ArrayList<>();
        if (b != null) files.add(b);
        for (byte[] layer : layers) files.add(layer);
        if (files.isEmpty() || layers.length == 0) throw new IOException("no patch layer");
        long patchBase = 0, count = 0;
        for (int i = 0; i < files.size(); i++) {
            final byte[] d = files.get(i);
            final String magic = d.length >= 24 ? new String(d, 0, 8, StandardCharsets.US_ASCII) : "";
            if (!magic.equals("G3PATCH2") && !magic.equals("BBPATCH2")) throw new IOException("not a patch file");
            final java.nio.ByteBuffer h = java.nio.ByteBuffer.wrap(d, 8, 16).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            final long fileBase = h.getLong();
            if (i > 0 && fileBase != patchBase) throw new IOException("patch files with different bases");
            patchBase = fileBase;
            count += h.getLong();
        }
        final java.nio.ByteBuffer head = java.nio.ByteBuffer.allocate(24).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        head.put(files.get(0), 0, 8).putLong(patchBase).putLong(count);
        final File dir = out.getParentFile();
        if (dir != null && !dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
        try (OutputStream o = new FileOutputStream(out)) {
            o.write(head.array());
            for (byte[] d : files) o.write(d, 24, d.length - 24);
        }
    }

    private static byte[] readBytes(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            return readBytes(in);
        }
    }

    private static byte[] readBytes(InputStream in) throws IOException {
        final java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        final byte[] buf = new byte[1 << 14];
        for (int n; (n = in.read(buf)) > 0; ) {
            o.write(buf, 0, n);
            if (o.size() > (1 << 20)) throw new IOException("patch file too large");
        }
        return o.toByteArray();
    }

    static void installPatchFile(Context c) {
        final String name = patchName(c);
        final File out = new File(bootDir(), name);
        if (!name.isEmpty() && !out.isFile()) {
            try (InputStream in = c.getAssets().open(io.github.dezer04.b4s.boot.BootFiles.ASSET_DIR + "/" + name)) {
                copy(in, out);
                Log.i(TAG, "patch file copied from the APK: " + out);
            } catch (IOException e) {
                Log.w(TAG, "patch file " + name + ": " + e);
            }
        }
        final List<String> layers = patchLayers(c);
        if (layers.isEmpty()) return;
        final File layered = layeredPatchFile(c, name, layers);
        if (layered.exists() && !layered.delete()) Log.w(TAG, "cannot delete " + layered);
        if (!name.isEmpty() && !out.isFile()) {
            Log.w(TAG, "patch layers " + layers + ": no " + name + " to lay them over (shadows stay on, no cheats)");
            return;
        }
        try {
            final byte[][] data = new byte[layers.size()][];
            for (int i = 0; i < data.length; i++) data[i] = layerBytes(c, layers.get(i));
            layerPatches(name.isEmpty() ? null : out, data, layered);
            Log.i(TAG, "patch layers: " + layered + " = " + (name.isEmpty() ? "" : name + " + ") + String.join(" + ", layers));
        } catch (IOException e) {
            if (layered.exists() && !layered.delete()) Log.w(TAG, "cannot delete " + layered);
            Log.w(TAG, "patch layers " + layers + " could not be laid over " + name + ": " + e + " (shadows stay on, no cheats)");
        }
    }

    static String[] readParamSfo() {
        final File sfo = new File(gameDir(), "sce_sys/param.sfo");
        try (RandomAccessFile f = new RandomAccessFile(sfo, "r")) {
            final int length = (int) Math.min(f.length(), 65536);
            final byte[] d = new byte[length];
            f.readFully(d);
            if (length < 20 || d[0] != 0 || d[1] != 'P' || d[2] != 'S' || d[3] != 'F') return null;
            final int keys = le32(d, 8), values = le32(d, 12), count = le32(d, 16);
            String title = null, version = null;
            for (int i = 0; i < count && 20 + i * 16 + 16 <= length; ++i) {
                final int e = 20 + i * 16;
                final int keyOffset = (d[e] & 0xff) | (d[e + 1] & 0xff) << 8;
                final int len = le32(d, e + 4), off = le32(d, e + 12);
                final String key = cString(d, keys + keyOffset);
                if (values + off + len > length) continue;
                if (key.equals("TITLE_ID")) title = cString(d, values + off);
                if (key.equals("APP_VER")) version = cString(d, values + off);
            }
            return new String[] {title, version};
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static int le32(byte[] d, int at) {
        return (d[at] & 0xff) | (d[at + 1] & 0xff) << 8 | (d[at + 2] & 0xff) << 16 | (d[at + 3] & 0xff) << 24;
    }

    private static String cString(byte[] d, int at) {
        int end = at;
        while (end < d.length && d[end] != 0) ++end;
        return new String(d, at, end - at, StandardCharsets.UTF_8);
    }

    static String driverDescription(Context c) {
        final String used = effectiveDriver(c);
        if (DRIVER_SYSTEM.equals(used)) return "the phone's own driver (system)";
        if (DRIVER_BUNDLED.equals(used)) return "bundled Turnip (" + bundledDriverName(c) + ")";
        final DriverManager.Installed d = DriverManager.find(used);
        return d != null ? "custom: " + d.logLabel() + (d.vendor.isEmpty() ? "" : ", vendor " + d.vendor)
                : "custom " + used + " (missing: the bundled Turnip or the system driver is used)";
    }

    static String bundledDriverName(Context c) {
        try {
            final String[] names = c.getAssets().list("gpu_driver");
            if (names != null) {
                for (String n : names) {
                    if (n.endsWith(".so")) return n;
                }
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    static File stageDriver(Context c) throws IOException {
        final String choice = effectiveDriver(c);
        if (DRIVER_SYSTEM.equals(choice)) return null;
        final File dir = new File(c.getFilesDir(), "gpu_driver");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
        if (DRIVER_BUNDLED.equals(choice)) {
            final String name = bundledDriverName(c);
            if (name == null) return null;
            final File out = new File(dir, name);
            long stamp = 0;
            try {
                stamp = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime;
            } catch (android.content.pm.PackageManager.NameNotFoundException ignored) {
            }
            final File mark = new File(dir, name + ".stamp");
            if (!out.isFile() || !String.valueOf(stamp).equals(readText(mark))) {
                try (InputStream in = c.getAssets().open("gpu_driver/" + name)) {
                    copy(in, out);
                }
                writeText(mark, String.valueOf(stamp));
            }
            return out;
        }
        final DriverManager.Installed custom = DriverManager.find(choice);
        if (custom == null) return null;
        final File src = custom.library;
        final String id = choice.startsWith(DriverManager.DIR_PREFIX) ? choice.substring(DriverManager.DIR_PREFIX.length()) + "_" : "";
        final File out = new File(dir, "custom_" + id + src.getName());
        if (out.length() != src.length() || out.lastModified() < src.lastModified()) {
            try (InputStream in = new FileInputStream(src)) {
                copy(in, out);
            }
        }
        return out;
    }

    static Map<String, String> readEnvFile() {
        final Map<String, String> env = new LinkedHashMap<>();
        final String text = readText(envFile());
        if (text == null) return env;
        for (String line : text.split("\n")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            final int eq = line.indexOf('=');
            if (eq <= 0) continue;
            env.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
        }
        return env;
    }

    static String logTail(int lines) {
        final File log = gameLog();
        if (!log.isFile()) return null;
        try (RandomAccessFile f = new RandomAccessFile(log, "r")) {
            final long size = f.length();
            final int chunk = (int) Math.min(size, 16384);
            final byte[] d = new byte[chunk];
            f.seek(size - chunk);
            f.readFully(d);
            final String[] all = new String(d, StandardCharsets.UTF_8).split("\n");
            final StringBuilder sb = new StringBuilder();
            for (int i = Math.max(1, all.length - lines); i < all.length; ++i) sb.append(all[i]).append('\n');
            return sb.toString();
        } catch (IOException e) {
            return null;
        }
    }

    static void keepPrivateLog(Context c, String name, String as) {
        final File from = new File(c.getFilesDir(), name);
        if (!from.isFile()) return;
        try (InputStream in = new FileInputStream(from)) {
            copy(in, new File(logDir(), as));
        } catch (IOException e) {
            Log.w(TAG, "cannot copy " + from + ": " + e);
            return;
        }
        if (!from.delete()) Log.w(TAG, "cannot delete " + from);
    }

    static void rotateLog() {
        final File log = gameLog();
        if (log.isFile()) {
            final File prev = new File(logDir(), "game-prev.log");
            if (prev.exists() && !prev.delete()) Log.w(TAG, "cannot delete " + prev);
            if (!log.renameTo(prev)) Log.w(TAG, "cannot rename " + log);
        }
    }

    static String readText(File f) {
        try (InputStream in = new FileInputStream(f)) {
            final byte[] d = new byte[(int) Math.min(f.length(), 1 << 20)];
            int n = 0;
            while (n < d.length) {
                final int r = in.read(d, n, d.length - n);
                if (r < 0) break;
                n += r;
            }
            return new String(d, 0, n, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    static void writeText(File f, String text) throws IOException {
        try (OutputStream out = new FileOutputStream(f)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void copy(InputStream in, File out) throws IOException {
        final File tmp = new File(out.getPath() + ".tmp");
        try (OutputStream o = new FileOutputStream(tmp)) {
            final byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        }
        if (!tmp.renameTo(out)) throw new IOException("cannot rename " + tmp + " to " + out);
    }
}
