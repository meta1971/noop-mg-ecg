package com.noop.mgecg;

// FILE VERSION 0.117.0 (6 Dec 2026): Simple / Research mode (plan117 F4). research(c), setResearch(c, on), initMode(c) and the pure decideResearch(...). The key research_mode in prefs "ux"
//   is written ONCE, when it is absent (initMode, called first thing in NewLookActivity.onCreate and HealthActivity.onCreate): Research when labrador_ecg_control already holds keys or
//   the app was updated (firstInstallTime != lastUpdateTime) or this is copy B / C; else Simple. Copies B and C are always Research. The switch (You > Settings) writes it after that.
//   Not part of the FollowerLink sync. Display only: no measurement, note, command or permission depends on it.
// FILE VERSION 0.61.0 (15 Nov 2026): NEW. The Android side of the 0.61.0 screen work: three display settings kept in SharedPreferences "ux" (text_step 0 to 2, contrast, big_taps) and the helper that applies the text size to an
// activity (attachBaseContext: the system font scale times 1.0, 1.15 or 1.3, capped at 1.6). Applies to the activities that call scaled(): Today, Heart, ECG list, Rest, You and the wellbeing page. The live ECG reading screen
// (EcgPage inside MainActivity) is not scaled: its fixed-height controls were laid out for the default size and were not re-tested at larger sizes.

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.pm.PackageInfo;

final class UxKit {
    private UxKit() {}

    static final String PREFS = "ux";
    static final int MUT_HI = 0xFFD3DBE6;      // HealthViews.MUT is 0xFF98A3B3; this is the higher-contrast replacement for muted text

    static SharedPreferences sp(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static int textStep(Context c) { try { return Math.max(0, Math.min(UxLogic.STEPS - 1, sp(c).getInt("text_step", 0))); } catch (RuntimeException e) { return 0; } }
    static boolean contrast(Context c) { try { return sp(c).getBoolean("contrast", false); } catch (RuntimeException e) { return false; } }
    static boolean bigTaps(Context c) { try { return sp(c).getBoolean("big_taps", false); } catch (RuntimeException e) { return false; } }

    /** For attachBaseContext. Returns [base] unchanged at the normal step or on any error. */
    static Context scaled(Context base) {
        try {
            int st = textStep(base);
            if (st <= 0) return base;
            Configuration cfg = new Configuration(base.getResources().getConfiguration());
            cfg.fontScale = Math.min(1.6f, cfg.fontScale * UxLogic.factor(st));
            return base.createConfigurationContext(cfg);
        } catch (Throwable t) { return base; }
    }

    static int muted(Context c, int col) { return col == HealthViews.MUT && contrast(c) ? MUT_HI : col; }

    // ------------------------------------------------------------------ 0.117.0: Simple / Research mode
    static final String KEY_RESEARCH = "research_mode";
    static final String LABRADOR = "labrador_ecg_control";
    static boolean copyBC() { return BuildConfig.COPY_B || BuildConfig.COPY_C; }

    /** The first-run decision, pure: Research for an existing setup (the ECG settings already hold keys, or the app was updated rather than freshly installed) and for copies B and C. */
    static boolean decideResearch(boolean labradorPrefs, boolean updatedInstall, boolean copyBC) { return labradorPrefs || updatedInstall || copyBC; }

    /** True in Research mode (every 0.116.0 row shown). Copies B and C always. Before initMode has run the same decision is taken without writing. On any error: true (nothing hidden). */
    static boolean research(Context c) {
        try {
            if (copyBC()) return true;
            SharedPreferences p = sp(c);
            if (p.contains(KEY_RESEARCH)) return p.getBoolean(KEY_RESEARCH, true);
            return decideResearch(labradorHasKeys(c), updatedInstall(c), false);
        } catch (Throwable t) { return true; }
    }

    /** The switch in You > Settings. Copies B and C stay in Research mode whatever is stored. */
    static void setResearch(Context c, boolean on) { try { sp(c).edit().putBoolean(KEY_RESEARCH, on).apply(); } catch (Throwable ignored) { } }

    /** Once per install: writes research_mode only when it is absent; never rewrites it. Call before anything writes labrador_ecg_control. */
    static void initMode(Context c) {
        try { initOnce(sp(c), labradorHasKeys(c), updatedInstall(c), copyBC()); } catch (Throwable ignored) { }
    }

    /** The write-once step on a given preferences file (tested off the phone with a map-backed SharedPreferences). Returns the value now stored. */
    static boolean initOnce(SharedPreferences p, boolean labradorPrefs, boolean updatedInstall, boolean copyBC) {
        if (p.contains(KEY_RESEARCH)) return p.getBoolean(KEY_RESEARCH, true);
        boolean on = decideResearch(labradorPrefs, updatedInstall, copyBC);
        p.edit().putBoolean(KEY_RESEARCH, on).apply();
        return on;
    }

    private static boolean labradorHasKeys(Context c) {
        try { return !c.getApplicationContext().getSharedPreferences(LABRADOR, Context.MODE_PRIVATE).getAll().isEmpty(); } catch (Throwable t) { return true; }
    }

    private static boolean updatedInstall(Context c) {
        try { PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0); return pi.firstInstallTime != pi.lastUpdateTime; } catch (Throwable t) { return true; }
    }
}
