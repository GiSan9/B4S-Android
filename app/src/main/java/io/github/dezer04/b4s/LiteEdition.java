package io.github.dezer04.b4s;

import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Launcher helpers for B4S Lite (BuildConfig.LITE).
 */
final class LiteEdition {
    static final String TIPS_KEY = "lite_tips";
    static final String PREF_LITE_AUTO_APPLIED = "lite_auto_preset_applied";
    static final int LITE_FPS_CAP = 30;

    /** Urutan tercepat dulu: Sama dengan game, 540p, 720p. */
    static final int[] DISPLAY_ORDER = {AppFiles.DISPLAY_GAME, 1, 0};

    private LiteEdition() {}

    static boolean tipsShown(LauncherActivity a) {
        return AppFiles.prefs(a).getBoolean(TIPS_KEY, true);
    }

    static TextView badge(LauncherActivity a) {
        final TextView pill = Ui.text(a, "LITE", 10.5f, Ui.ON_ACCENT);
        pill.setTypeface(Ui.BOLD);
        pill.setLetterSpacing(0.16f);
        pill.setPadding(a.dp(9), a.dp(2), a.dp(9), a.dp(2));
        pill.setBackground(Ui.box(a, Ui.ACCENT, Ui.GOLD2, Ui.RADIUS_PILL));
        final LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        p.bottomMargin = a.dp(4);
        pill.setLayoutParams(p);
        return pill;
    }

    // --- Suggested settings ----------------------------------------------------------------------

    private static String gpu(LauncherActivity a) {
        final String cached = AppFiles.prefs(a).getString("gpu_name", null);
        if (cached != null && !cached.isEmpty()) {
            return cached;
        }
        // Fallback aman bila GPU belum sempat tersimpan di prefs.
        return "Mali-G57";
    }

    static String suggestionLine(LauncherActivity a) {
        final String gpuName = gpu(a);
        final int preset = AppFiles.recommendedPreset(gpuName);
        if (preset < 0) {
            return Lang.t(R.string.lite_suggestion_line, AppFiles.presetName(0));
        }
        return Lang.t(R.string.lite_suggestion_line, AppFiles.presetName(preset));
    }

    static boolean suggestionApplied(LauncherActivity a) {
        return AppFiles.recommendedApplied(a, gpu(a));
    }

    /** Terapkan preset Lite sekali saat pertama kali (jika belum pernah diterapkan). */
    static void ensureDefaultLitePreset(LauncherActivity a) {
        final SharedPreferences prefs = AppFiles.prefs(a);
        if (prefs.getBoolean(PREF_LITE_AUTO_APPLIED, false)) {
            return;
        }
        final String gpuName = gpu(a);
        final int preset = AppFiles.recommendedPreset(gpuName);
        SharedPreferences.Editor ed = prefs.edit()
                .putBoolean(PREF_LITE_AUTO_APPLIED, true)
                .putInt("fps_lock", LITE_FPS_CAP);

        if (!prefs.contains("display")) {
            ed.putInt("display", AppFiles.DISPLAY_GAME);
        }
        ed.apply();

        if (preset >= 0 && !AppFiles.recommendedApplied(a, gpuName)) {
            AppFiles.applyRecommended(a, gpuName);
        }
    }

    static Runnable suggestionSheet(LauncherActivity a) {
        return () -> {
            final String gpuName = gpu(a);
            final Recommendation rec = Recommendation.forThisPhone(gpuName);
            if (rec == null) {
                return;
            }
            a.home().recommendationSheet(gpuName, rec);
        };
    }

    // --- Pengaturan › Grafis ---------------------------------------------------------------------

    static View.OnClickListener displaySheet(LauncherActivity a, String about) {
        return v -> {
            final int selected = AppFiles.displayChoice(a);
            final Sheet s = new Sheet(a, Lang.t(R.string.lite_display_title), about);
            for (int i : DISPLAY_ORDER) {
                final int pick = i;
                s.option(Lang.t(AppFiles.DISPLAY_NAMES[i]), i == selected, () -> {
                    if (pick == selected) {
                        return;
                    }
                    AppFiles.prefs(a).edit()
                            .putInt("display", pick)
                            .putInt("fps_lock", LITE_FPS_CAP)
                            .apply();
                    a.refresh();
                });
            }
            s.action(Lang.t(R.string.common_close), null, false, false, null).show();
        };
    }
}
