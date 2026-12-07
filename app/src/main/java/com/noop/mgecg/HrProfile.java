package com.noop.mgecg;

// FILE VERSION 0.122.0 (7 Dec 2026): NEW (B122-R). ONE profile for every heart-rate figure that depends on the person, read by the zones (Today, Health, the heart graph), Activity
//   and Healthspan alike (AUD-REC 4: three formulas, three ages and a stored 167 that never aged).
//   - year of birth (the age is worked out from it every day, from the middle of that year); older installs: from the age typed in Healthspan / Rockport, else Activity's, else 53;
//   - sex (Healthspan's existing setting);
//   - a MEASURED peak heart rate (0 = none). A maximum typed before 0.122.0 on Today / Health ('today' maxhr) is kept as this peak unless it was 167 (= 220 - 53, the old default);
//   - maximum heart rate = the measured peak when there is one, else Tanaka 2001: 208 - 0.7 x age (meta-analysis of 351 studies, 18,712 adults; SEE about 10 bpm);
//   - the switch 'I take a medicine that lowers heart rate' (default off): every heart-rate-based fitness figure (VO2 max and fitness age from heart rate, zones from the
//     formula) is then labelled MED_LABEL; zones use the measured peak when one is saved. Rate-lowering medicines (beta blockers, diltiazem, verapamil) lower resting AND
//     maximal heart rate, so formula maxima and heart-rate ratios read wrong (Yeung 1999: diltiazem, resting HR 89 -> 82).

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.Locale;

final class HrProfile {
    private HrProfile() {}

    static final String PREFS = "healthspan";                 // age and sex were already kept here (Healthspan, Rockport, step test, HRV screen, ECG report)
    static final String K_BIRTH = "birth_year", K_PEAK = "peak_hr", K_MED = "hr_med", K_MALE = "male";
    static final int DEFAULT_AGE = 53, OLD_DEFAULT_MAX = 167;
    static final String MED_LABEL = "not reliable with heart-rate-lowering medicine";

    // ------------------------------------------------------------------ pure
    /** Calendar year plus the fraction of it gone at nowMs (local clock). */
    static double yearFraction(long nowMs) {
        Calendar c = Calendar.getInstance(); c.setTimeInMillis(nowMs);
        int y = c.get(Calendar.YEAR); double len = c.getActualMaximum(Calendar.DAY_OF_YEAR);
        return y + (c.get(Calendar.DAY_OF_YEAR) - 1 + (c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0) / 24.0) / len;
    }

    /** Age in years at nowMs for someone born in birthYear, counted from the middle of that year (the unbiased guess without a birthday), so it moves a little every day. */
    static double ageAt(int birthYear, long nowMs) { return yearFraction(nowMs) - (birthYear + 0.5); }

    /** The birth year of someone aged `age` (whole years completed) at nowMs: the year holding the middle of the possible birth dates. */
    static int birthYearFor(double age, long nowMs) { return (int) Math.floor(yearFraction(nowMs) - Math.floor(age) - 0.5); }

    /** Tanaka, Monahan and Seals 2001 (J Am Coll Cardiol 37:153): 208 - 0.7 x age. */
    static double tanaka(double age) { return 208.0 - 0.7 * age; }

    /** Maximum heart rate in whole bpm: the measured peak when there is one (> 0), else Tanaka at this age. */
    static int maxHr(int peak, double age) { return peak > 0 ? peak : (int) Math.round(tanaka(age)); }

    // ------------------------------------------------------------------ stored
    static SharedPreferences sp(Context c) { return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    static int birthYear(Context c) {
        SharedPreferences p = sp(c);
        if (p.contains(K_BIRTH)) return p.getInt(K_BIRTH, 0);
        double age = DEFAULT_AGE;
        try {
            if (p.contains("age")) age = p.getFloat("age", DEFAULT_AGE);
            else { SharedPreferences ap = c.getApplicationContext().getSharedPreferences(ActivityStore.PREFS, Context.MODE_PRIVATE); if (ap.contains("age")) age = ap.getInt("age", DEFAULT_AGE); }
        } catch (Throwable ignored) { }
        int y = birthYearFor(age, System.currentTimeMillis());
        p.edit().putInt(K_BIRTH, y).apply();
        return y;
    }

    static void setBirthYear(Context c, int year) { sp(c).edit().putInt(K_BIRTH, year).putFloat("age", (float) Math.floor(ageAt(year, System.currentTimeMillis()))).apply(); }

    /** For screens that ask for an age (Rockport, Activity): keeps the birth year when the typed age is the one it already gives. */
    static void setAge(Context c, double age) {
        long now = System.currentTimeMillis();
        if (Math.floor(ageAt(birthYear(c), now)) == Math.floor(age)) return;
        setBirthYear(c, birthYearFor(age, now));
    }

    static double age(Context c) {
        double a = ageAt(birthYear(c), System.currentTimeMillis());
        try { SharedPreferences p = sp(c); if (p.getFloat("age", -1f) != (float) Math.floor(a)) p.edit().putFloat("age", (float) Math.floor(a)).apply(); } catch (Throwable ignored) { }      // keeps the old key current for its readers (HRV screen)
        return a;
    }

    static boolean male(Context c) { return sp(c).getBoolean(K_MALE, true); }

    /** The measured peak heart rate (0 = none). */
    static int peak(Context c) {
        SharedPreferences p = sp(c);
        if (p.contains(K_PEAK)) return p.getInt(K_PEAK, 0);
        int v = 0;
        try { SharedPreferences t = c.getApplicationContext().getSharedPreferences("today", Context.MODE_PRIVATE); if (t.contains("maxhr")) { int m = t.getInt("maxhr", OLD_DEFAULT_MAX); if (m != OLD_DEFAULT_MAX && m >= 120 && m <= 230) v = m; } } catch (Throwable ignored) { }
        p.edit().putInt(K_PEAK, v).apply();
        return v;
    }

    static void setPeak(Context c, int bpm) { sp(c).edit().putInt(K_PEAK, bpm >= 120 && bpm <= 230 ? bpm : 0).apply(); }

    static boolean onMedicine(Context c) { return sp(c).getBoolean(K_MED, false); }

    static void setMedicine(Context c, boolean on) { sp(c).edit().putBoolean(K_MED, on).apply(); }

    /** THE maximum heart rate of the app. */
    static int maxHr(Context c) { return maxHr(peak(c), age(c)); }

    /** True when the zones come from the age formula while the medicine switch is on. */
    static boolean zonesUnreliable(Context c) { return onMedicine(c) && peak(c) <= 0; }

    /** "measured peak" or "Tanaka: 208 - 0.7 x age 53", plus the medicine label when that applies. */
    static String source(Context c) {
        int pk = peak(c);
        if (pk > 0) return "your measured peak";
        String s = String.format(Locale.UK, "208 - 0.7 x age %.0f (Tanaka)", Math.floor(age(c)));
        return onMedicine(c) ? s + "; " + MED_LABEL : s;
    }
}
