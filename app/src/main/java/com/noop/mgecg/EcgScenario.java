package com.noop.mgecg;

// FILE VERSION 0.116.0 (6 Dec 2026): the strap corner per copy (audit item 7, N3). Each copy keeps its own strap high-pass corner (key copy_fc_<A|B|C>; default by copy:
// A 0.393 Hz measured from its start-ups, B and C 0.40 until their cell steps), written on the first run only. A stored headline of exactly 0.40 (the old default) moves to
// the copy's corner once on that first run; any other stored headline (as recorded, another model, a custom corner) is the owner's and is kept. setCopyCorner (Settings row,
// 0.20-0.60 Hz) stores the copy's corner and makes it the headline. The copy's corner is a row of the scenario list (EcgIntervals.COPY_FC_HZ), so stepping the model and the
// custom corner work as before. Every corner prints with 3 decimals (note(): 0.393 was "0.39").
// FILE VERSION 0.79.0 (23 Nov 2026): NEW. Which strap high-pass model the headline QT / T / ST of a report use, the custom corner of the scenario table,
// and the roll-off correction of the detail beat, as one stored setting (same pattern as ScaleSetting). The models themselves and the maths are in EcgIntervals
// (pure Java). Default: the 0.40 Hz strap input pole undone (addendum 414), roll-off correction on. A stored 0 means as recorded. Every report lists ALL models whatever is chosen here (addenda 413, 414).

import android.content.Context;
import android.content.SharedPreferences;

final class EcgScenario {
    private EcgScenario() {}

    static final String PREFS = "ecg_scenario";
    private static volatile boolean loaded;

    private static SharedPreferences sp(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    /** 0.116.0 (N3): the copy's corner may be set between these (Hz). */
    static final double COPY_MIN_HZ = 0.20, COPY_MAX_HZ = 0.60;
    /** The corner the strap pole had before 0.116.0 for every copy (the stored headline default). */
    static final double OLD_DEFAULT_HZ = 0.40;

    /** "A", "B" or "C": which copy of the app this is (BuildConfig through CopyB). */
    static String letter() { return CopyB.C ? "C" : (CopyB.B ? "B" : "A"); }

    /** 0.116.0 (audit item 7): the copy's corner before anything is stored. A: 0.393 Hz (start-up decay ts 0.405 s); B and C: 0.40 until their cell steps fill them. */
    static double copyDefault() { return CopyB.C ? 0.40 : (CopyB.B ? 0.40 : 0.393); }

    static String copyKey() { return "copy_fc_" + letter(); }

    static boolean copyOk(double hz) { return hz >= COPY_MIN_HZ - 1e-9 && hz <= COPY_MAX_HZ + 1e-9; }

    /** Rounds to the 3 decimals the row shows and stores (the float store would otherwise turn 0.393 into 0.39300001). */
    static double r3(double hz) { return Math.round(hz * 1000.0) / 1000.0; }

    /** 0.116.0 (audit item 7): the copy's corner and the headline from what is stored. Pure (tested off the phone). copyStored / fcStored are NaN when the key is absent.
     *  First run (no copy key): the copy's corner = its default; a missing headline, or the old default 0.40, becomes that corner; any other stored headline is kept.
     *  Later runs: both as stored (the copy's corner falls back to the default only when out of range). Returns {copy corner, headline (0 = as recorded)}. */
    static double[] decide(double copyStored, double fcStored, double copyDefault) {
        boolean first = Double.isNaN(copyStored);
        double cp = first ? copyDefault : r3(copyStored);
        if (!copyOk(cp)) cp = copyDefault;
        double fc = Double.isNaN(fcStored) ? cp : fcStored;      // no headline stored: the copy's corner
        if (first && Math.abs(fc - OLD_DEFAULT_HZ) < 1e-4) fc = cp;      // the old default (0.40 for every copy) becomes this copy's corner, once
        return new double[] { cp, (fc > 0.005 && fc <= 3.0) ? fc : 0 };
    }

    static void load(Context c) {
        try {
            SharedPreferences p = sp(c);
            String key = copyKey();
            boolean first = !p.contains(key);      // 0.116.0: first run of a build with the per-copy corner
            double[] d = decide(first ? Double.NaN : p.getFloat(key, (float) copyDefault()), p.contains("fc") ? p.getFloat("fc", (float) OLD_DEFAULT_HZ) : Double.NaN, copyDefault());
            double cu = p.getFloat("custom", 0f);
            EcgIntervals.COPY_FC_HZ = d[0];
            EcgIntervals.SCEN_CUSTOM_HZ = (cu > 0.005 && cu <= 3.0) ? cu : 0;
            EcgIntervals.STRAP_HP_FC_HZ = d[1];
            EcgIntervals.HF_COMP = p.getBoolean("hf", true);
            if (first) save(c);      // written once, so a value the owner sets later is never replaced by the default
        } catch (Throwable ignored) { }
        loaded = true;
    }

    /** Any thread, before an activity has called load(): read the setting through the process's Application. */
    static synchronized void ensure() {
        if (loaded) return;
        try { Object app = Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null); if (app instanceof Context) load((Context) app); } catch (Throwable ignored) { }
        loaded = true;
    }

    static double headlineHz() { return EcgIntervals.STRAP_HP_FC_HZ; }
    static boolean hf() { return EcgIntervals.HF_COMP; }

    private static void save(Context c) {
        try {
            SharedPreferences.Editor e = sp(c).edit().putFloat("fc", (float) EcgIntervals.STRAP_HP_FC_HZ).putFloat("custom", (float) EcgIntervals.SCEN_CUSTOM_HZ).putBoolean("hf", EcgIntervals.HF_COMP);
            if (EcgIntervals.COPY_FC_HZ > 0) e.putFloat(copyKey(), (float) EcgIntervals.COPY_FC_HZ);      // 0.116.0 (N3): stored with the copy letter
            e.apply();
        } catch (Throwable ignored) { }
    }

    /** Steps the headline model to the next one in the list (the custom corner, if set, is the last), then back to "as recorded". */
    static void next(Context c) {
        double[] f = EcgIntervals.scenarioFcs();
        int at = 0;
        for (int i = 0; i < f.length; i++) if (Math.abs(f[i] - EcgIntervals.STRAP_HP_FC_HZ) < 1e-6) at = i;
        EcgIntervals.STRAP_HP_FC_HZ = f[(at + 1) % f.length];
        save(c);
    }

    /** Sets the custom corner (0 removes it). If the headline was the old custom corner it falls back to as recorded. */
    static boolean setCustom(Context c, double hz) {
        if (!(hz == 0 || (hz > 0.005 && hz <= 3.0))) return false;
        if (Math.abs(EcgIntervals.STRAP_HP_FC_HZ - EcgIntervals.SCEN_CUSTOM_HZ) < 1e-6 && EcgIntervals.SCEN_CUSTOM_HZ > 0
                && !(EcgIntervals.COPY_FC_HZ > 0 && Math.abs(EcgIntervals.STRAP_HP_FC_HZ - EcgIntervals.COPY_FC_HZ) < 1e-6)) EcgIntervals.STRAP_HP_FC_HZ = 0;      // 0.116.0: the copy's corner stays a model
        EcgIntervals.SCEN_CUSTOM_HZ = hz;
        save(c);
        return true;
    }

    static void toggleHf(Context c) { EcgIntervals.HF_COMP = !EcgIntervals.HF_COMP; save(c); }

    /** 0.116.0 (N3): sets this copy's strap corner (COPY_MIN_HZ..COPY_MAX_HZ, 3 decimals), stores it with the copy letter and makes it the headline. False = out of range. */
    static boolean setCopyCorner(Context c, double hz) {
        if (Double.isNaN(hz)) return false;
        double v = r3(hz);
        if (!copyOk(v)) return false;
        EcgIntervals.COPY_FC_HZ = v;
        EcgIntervals.STRAP_HP_FC_HZ = v;
        save(c);
        return true;
    }

    static String headlineShort() {
        double fc = EcgIntervals.STRAP_HP_FC_HZ;
        return fc <= 0 ? "As recorded" : String.format(java.util.Locale.UK, "%.3f Hz undone", fc);
    }

    static String customShort() {
        return EcgIntervals.SCEN_CUSTOM_HZ > 0 ? String.format(java.util.Locale.UK, "%.3f Hz", EcgIntervals.SCEN_CUSTOM_HZ) : "None";
    }

    /** 0.116.0 (N3): the copy's corner for the Settings row. */
    static String copyShort() { return String.format(java.util.Locale.UK, "%.3f Hz", EcgIntervals.COPY_FC_HZ > 0 ? EcgIntervals.COPY_FC_HZ : copyDefault()); }

    /** 0.116.0 (N3): the one-line explanation under the Settings row. */
    static String copyNote() {
        return "Copy " + letter() + ". 0.393 = strap A measured; B and C stay at 0.400 until their cell steps are measured, then set it here. Setting it makes it the headline corner of new readings and of the strip. 0.20 to 0.60 Hz.";
    }

    static String status() {
        double fc = EcgIntervals.STRAP_HP_FC_HZ;
        boolean own = EcgIntervals.COPY_FC_HZ > 0 && Math.abs(fc - EcgIntervals.COPY_FC_HZ) < 1e-6;
        return (fc <= 0 ? "Headline QT, T and ST are measured on the beat as recorded (as in builds before 0.79.0)."
                : "Headline QT, T and ST of NEW reports, and the report strip and replay, undo a " + String.format(java.util.Locale.UK, "%.3f", fc) + " Hz strap high-pass: " + EcgIntervals.scenarioName(fc) + (own ? " (the default)" : "") + ". On the wrist this reads QT about 10 ms longer than as recorded, so it is not comparable with readings made before 0.79.0.")
                + " Every report lists all models side by side and prints the as-recorded value. Tap to change.";
    }

    /** For the reading note: the corner the headline of this reading used (3 decimals from 0.116.0). */
    static String note() { return String.format(java.util.Locale.US, "%.3f", EcgIntervals.STRAP_HP_FC_HZ); }
}
