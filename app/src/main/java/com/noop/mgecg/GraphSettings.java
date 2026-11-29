package com.noop.mgecg;

// FILE VERSION 0.101.0 (29 Nov 2026): the gain is also used by the saved strips (StripActivity); the note says so. Nothing else changed.
// FILE VERSION 0.100.0 (29 Nov 2026): NEW. The live graph's display settings (gain in mm per mV, low-pass, baseline stabiliser), one stored setting, same pattern as EcgScenario.
// Defaults leave the graph exactly as before (automatic window, no filter). Display only: the saved ECG, the exports and every analysis are unchanged.

import android.content.Context;
import android.content.SharedPreferences;

final class GraphSettings {
    private GraphSettings() {}

    static final String PREFS = "graph_view";
    static final int[] GAINS = { 0, 5, 10, 20, 40 };      // 0 = automatic window (as before); 10 mm per mV = the reference window of 3 mV
    static final int[] LPS = { 0, 40, 30, 20 };
    static volatile int gainMm = 0, lpHz = 0;
    static volatile boolean stab = false;

    private static SharedPreferences sp(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    static void load(Context c) {
        try {
            SharedPreferences p = sp(c);
            gainMm = clean(p.getInt("gain", 0), GAINS); lpHz = clean(p.getInt("lp", 0), LPS); stab = p.getBoolean("stab", false);
        } catch (Throwable ignored) { }
    }
    private static int clean(int v, int[] ok) { for (int x : ok) if (x == v) return v; return 0; }
    private static int nextOf(int v, int[] list) { for (int i = 0; i < list.length; i++) if (list[i] == v) return list[(i + 1) % list.length]; return list[0]; }
    private static void save(Context c) { try { sp(c).edit().putInt("gain", gainMm).putInt("lp", lpHz).putBoolean("stab", stab).apply(); } catch (Throwable ignored) { } }

    static void nextGain(Context c) { gainMm = nextOf(gainMm, GAINS); save(c); }
    static void nextLp(Context c) { lpHz = nextOf(lpHz, LPS); save(c); }
    static void toggleStab(Context c) { stab = !stab; save(c); }

    static String gainLabel() { return gainMm == 0 ? "Auto" : gainMm + " mm/mV"; }
    static String lpLabel() { return lpHz == 0 ? "Off" : lpHz + " Hz"; }
    static String stabLabel() { return stab ? "On (0.5 Hz)" : "Off"; }
    static String note() {
        return "Live graph and saved strips (the gain only; the strips have their own low-pass and speed buttons). The saved ECG and every analysis stay as recorded. Gain: Auto keeps the peaks in the box; a fixed gain shows " + (gainMm == 0 ? "5, 10, 20 or 40 mm per mV (10 = a 3 mV window)" : "a window of " + String.format(java.util.Locale.US, "%.1f", 30.0 / gainMm) + " mV") + ". A low-pass calms muscle noise but rounds the R wave; the stabiliser holds the baseline still but bends the ST segment, so leave both off to judge shapes.";
    }
}
