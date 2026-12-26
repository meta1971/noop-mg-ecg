package com.noop.mgecg;

// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): VO2 max's awake still heart rate = stress VERSION 2's still baseline (HealthModel.Data.stressV2), as before, now that the Stress ring runs v3.
// FILE VERSION 0.150.0 (22 Dec 2026): (T) (N9, agent NORMSBODY) sleep duration '7 to 9 h is the recommended range for adults' (National Sleep Foundation), was 'the lowest-risk range'. Text only, not scored as before.
// FILE VERSION 0.122.0 (7 Dec 2026): (REV122) the medicine switch reads yes / no in the same case; heart-rate figures with such a medicine "can read wrong" (was "reads wrong").
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R, AUD-REC 1 and 9) VO2 max from heart rate = Voutilainen 2020's factor for the age (12.79 at 42 .. 11.32 at 60) x the profile's
//   maximum (HrProfile: measured peak, else Tanaka) / the AWAKE resting heart rate (the stress screen's still baseline), +-15 %; a saved VO2 (entered, Rockport, step test) first;
//   none of them = not scored ('enter or test'). The resting-heart-rate term uses the awake rate too (the cohorts' measure; the night's lowest 5 minutes read it 6-9 bpm low).
//   Sleep regularity = the regularity screen's index (SleepRegularity, minute SRI, 14 days) scored with Cribb 2023 (median 60); the bed / wake proxy against Windred's 81 is gone.
//   Details: year of birth (age from it each day), sex, a measured peak heart rate and 'I take a medicine that lowers heart rate' (HrProfile); with it on every heart-rate-based
//   figure is labelled HrProfile.MED_LABEL and greyed. Pace of aging: the earlier half's awake rate is moved by the change of the nights' resting heart rate.
//   Review: the fitness age is age + the VO2 term of the age equivalent (one risk model, reference 36), not the HUNT healthy-Norwegian curve (it read 65-90 beside an age equivalent of 53-54).
// FILE VERSION 0.28.0 (31 Oct 2026): "Healthspan (research)": full screen. Age equivalent and pace of aging from the nights the app holds, fitness age, VO2 max (entered, from the Rockport walk test, or estimated),
// what moves the estimate, and the irregular rhythm watch. NOT the vendor's number; research only. Sources are listed under "How this is worked out".

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import static com.noop.mgecg.HealthViews.*;

final class Healthspan {
    private Healthspan() {}
    static final double YPL = 8.0 / Math.log(2.0);       // years of age per unit of ln(hazard), mortality doubling time about 8 years (standard demographic constant)

    /** 0.122.0 (B122-R): what the estimate is made from. */
    static final class In {
        double age = HrProfile.DEFAULT_AGE; boolean male = true;
        double vo2Saved = Double.NaN; String vo2Src = "";       // a saved VO2 max (entered, Rockport walk test, step test), NaN = none
        double restAwake = Double.NaN;                           // awake resting heart rate (the stress screen's still baseline), NaN = none
        int hrMax = 171; boolean hrMaxMeasured;                  // HrProfile.maxHr and whether it is a measured peak
        boolean med;                                             // 'I take a medicine that lowers heart rate'
        double sri = Double.NaN;                                 // the sleep regularity index of the regularity screen (SleepRegularity.analyse, last 14 days)
        In copy() { In c = new In(); c.age = age; c.male = male; c.vo2Saved = vo2Saved; c.vo2Src = vo2Src; c.restAwake = restAwake; c.hrMax = hrMax; c.hrMaxMeasured = hrMaxMeasured; c.med = med; c.sri = sri; return c; }
    }

    static final class Out {
        int nights; double rhr = Double.NaN, rhrNight = Double.NaN, sleepH = Double.NaN, sri = Double.NaN, vo2 = Double.NaN, vo2Lo = Double.NaN, vo2Hi = Double.NaN, factor = Double.NaN; boolean vo2Manual;
        boolean vo2Estimated;        // 0.122.0: from the heart-rate ratio (no VO2 saved)
        boolean vo2HrBased;          // 0.122.0: the VO2 rests on heart rate (the estimate, the Rockport walk or the step test)
        boolean med;                 // 0.122.0: the medicine switch is on (heart-rate-based figures are labelled)
        String vo2Src = ""; int hrMax; boolean hrMaxMeasured;
        double fitLo = Double.NaN, fitHi = Double.NaN;   // 0.122.0 (review): fitness age = age + the VO2 part of the age equivalent (the same risk model, the same reference 36)
        double yRhrLo, yRhrHi, yVo2Lo, yVo2Hi, ySri, totalLo, totalHi, pace = Double.NaN; String paceNote = "";
    }

    /** Maximal heart rate 211 - 0.64 x age (HUNT Fitness Study, Nes 2013). 0.122.0: no longer used here: the app has one maximum (HrProfile.maxHr: a measured peak, else Tanaka). */
    static double hrmax(double age) { return 211.0 - 0.64 * age; }

    /** The age at which the HUNT reference line equals this VO2 max (mean VO2peak at 20 to 29: men 54.0, women 42.9; about 6 % of that lower per decade). Clamped to 20 to 90.
     *  0.122.0 (review): NOT the shown fitness age any more. HUNT's healthy Norwegians average about 45 at 53, while the age equivalent centres VO2 on 36 (typical for men 50 to 59):
     *  the same VO2 34 read 'age 85' here and '+1 year' there. The fitness age is now age + the VO2 term of the age equivalent (Out.fitLo / fitHi). */
    static double fitnessAge(double vo2, boolean male) {
        double young = male ? 54.0 : 42.9;
        return Math.max(20, Math.min(90, 25 + 10 * (1 - vo2 / young) / 0.06));
    }

    // 0.122.0 (B122-R, AUD-REC 1): VO2 max from heart rate = factor x HRmax / awake resting HR with the factor for the person's age (Voutilainen, Ould Setti, Tuomainen 2020,
    // World J Mens Health 39:666: 634 men of the Kuopio study, 49.4 +- 6.4 years, measured VO2max; factor 12.79 / 12.55 / 11.99 / 11.32 in the age groups 42 / 48 / 54 / 60 years,
    // 12.11 overall), not Uth 2004's 15.3 (well-trained men 21-51). Uth's and Voutilainen's resting heart rate is taken AWAKE and lying at rest: the night's lowest five minutes
    // read it 6 to 9 bpm low and the estimate high (his figures: night low 51.6 -> VO2 52.5; awake rest 60 -> 45.2 with 15.3, 34.2 with 12). HR-based estimates are good to
    // about +-15 % at best (day-to-day heart rate; Davies 1968 via Voutilainen), so the estimate carries a +-15 % range. Fitted in men; for women the same factor, labelled.
    static final double[] VOUT_AGE = { 42, 48, 54, 60 }, VOUT_F = { 12.79, 12.55, 11.99, 11.32 };
    static final double EST_RANGE = 0.15;

    static double factor(double age) {
        if (age <= VOUT_AGE[0]) return VOUT_F[0];
        for (int i = 1; i < VOUT_AGE.length; i++) if (age <= VOUT_AGE[i]) return VOUT_F[i - 1] + (age - VOUT_AGE[i - 1]) / (VOUT_AGE[i] - VOUT_AGE[i - 1]) * (VOUT_F[i] - VOUT_F[i - 1]);
        return VOUT_F[VOUT_F.length - 1];
    }

    // 0.122.0 (B122-R, AUD-REC 9): ONE sleep regularity index, the regularity screen's (SleepRegularity.analyse: minute SRI, -100 + 200 x the chance of the same state 24 h apart),
    // scored on the scale it was published on: Cribb et al. 2023 (eLife 12:RP88359, UK Biobank, 88,975 adults, the same SRI from wrist accelerometry; median 60, SD 10): all-cause
    // mortality hazard against the median SRI 1.53 at the 5th percentile (SRI 41) and 0.90 at the 95th (SRI 75), non-linear. ln(hazard) is taken linear between those three points
    // and held flat outside them. The bed / wake proxy (wake = bed + 1.15 x asleep) scored against Windred 2024's median 81 is gone: Windred's hazard belongs to Windred's processing.
    static final double SRI_P5 = 41.0, SRI_MED = 60.0, SRI_P95 = 75.0, HR_P5 = 1.53, HR_P95 = 0.90;

    static double sriLnHazard(double sri) {
        if (Double.isNaN(sri)) return 0.0;
        if (sri <= SRI_P5) return Math.log(HR_P5);
        if (sri <= SRI_MED) return Math.log(HR_P5) * (SRI_MED - sri) / (SRI_MED - SRI_P5);
        if (sri <= SRI_P95) return Math.log(HR_P95) * (sri - SRI_MED) / (SRI_P95 - SRI_MED);
        return Math.log(HR_P95);
    }

    private static double med(List<Double> v) { if (v.isEmpty()) return Double.NaN; double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); return ProDsp.median(a); }
    private static double circ(double a, double b) { double d = Math.abs(a - b) % 1440; return Math.min(d, 1440 - d); }

    /** Sleep regularity index proxy from bed times and sleep durations (wake = bed + 1.15 x time asleep). 0.122.0: NOT used any more (one index: SleepRegularity); kept for old tests. */
    static double sri(List<TodayModel.NightStat> ns, TimeZone tz) {
        List<Double> mis = new ArrayList<>();
        for (int i = 1; i < ns.size(); i++) {
            TodayModel.NightStat a = ns.get(i - 1), b = ns.get(i); long gap = b.bed - a.bed; if (gap < 20 * 3600L || gap > 28 * 3600L || Double.isNaN(a.tstH) || Double.isNaN(b.tstH)) continue;
            double ba = ((a.bed + tz.getOffset(a.bed * 1000L) / 1000L) % 86400) / 60.0, bb = ((b.bed + tz.getOffset(b.bed * 1000L) / 1000L) % 86400) / 60.0;
            double wa = (ba + 1.15 * a.tstH * 60) % 1440, wb = (bb + 1.15 * b.tstH * 60) % 1440;
            mis.add((circ(ba, bb) + circ(wa, wb)) / 60.0);
        }
        if (mis.size() < 2) return Double.NaN; double m = 0; for (double x : mis) m += x; m /= mis.size();
        return 100.0 * (1.0 - 2.0 * m / 24.0);
    }

    static boolean hrBasedSource(String src) { return src != null && (src.startsWith("Rockport") || src.startsWith("Queens")); }

    /** Before 0.122.0's signature: age and an entered VO2 only (no awake resting heart rate, no regularity index): the heart-rate terms are left out. */
    static Out compute(List<TodayModel.NightStat> all, double age, double vo2Manual, TimeZone tz) {
        In in = new In(); in.age = age; in.vo2Saved = vo2Manual; in.vo2Src = Double.isNaN(vo2Manual) ? "" : "Entered by you"; in.hrMax = HrProfile.maxHr(0, age); return compute(all, in);
    }

    static Out compute(List<TodayModel.NightStat> all, In in) {
        Out o = new Out(); List<TodayModel.NightStat> ns = new ArrayList<>(); o.med = in.med; o.hrMax = in.hrMax; o.hrMaxMeasured = in.hrMaxMeasured;
        int from = Math.max(0, all.size() - 30); for (int i = from; i < all.size(); i++) if (!Double.isNaN(all.get(i).tstH)) ns.add(all.get(i));
        o.nights = ns.size(); if (ns.size() < 3) return o;
        List<Double> r = new ArrayList<>(), sl = new ArrayList<>(); for (TodayModel.NightStat n : ns) { if (!Double.isNaN(n.hrLow5)) r.add(n.hrLow5); sl.add(n.tstH); }
        o.rhrNight = med(r); double m = 0; for (double x : sl) m += x; o.sleepH = m / sl.size(); o.sri = in.sri;
        o.rhr = in.restAwake;                                                          // 0.122.0: awake resting heart rate, as the cohorts measured it
        o.vo2Manual = !Double.isNaN(in.vo2Saved); o.vo2Src = in.vo2Src == null ? "" : in.vo2Src;
        if (o.vo2Manual) { o.vo2 = o.vo2Lo = o.vo2Hi = in.vo2Saved; o.vo2HrBased = hrBasedSource(o.vo2Src); }
        else if (!Double.isNaN(in.restAwake) && in.restAwake > 30 && in.hrMax > 0) {
            o.factor = factor(in.age); o.vo2 = o.factor * in.hrMax / in.restAwake; o.vo2Lo = (1 - EST_RANGE) * o.vo2; o.vo2Hi = (1 + EST_RANGE) * o.vo2; o.vo2Estimated = true; o.vo2HrBased = true;
        }
        if (!Double.isNaN(o.rhr)) { o.yRhrLo = Math.log(1.09) * (o.rhr - 60) / 10 * YPL; o.yRhrHi = Math.log(1.17) * (o.rhr - 60) / 10 * YPL; }
        if (!Double.isNaN(o.vo2)) {                                                    // the four corners of {VO2 range} x {hazard 0.89 .. 0.83 per MET}
            double[] y = { Math.log(0.89) * (o.vo2Lo - 36) / 3.5 * YPL, Math.log(0.83) * (o.vo2Lo - 36) / 3.5 * YPL, Math.log(0.89) * (o.vo2Hi - 36) / 3.5 * YPL, Math.log(0.83) * (o.vo2Hi - 36) / 3.5 * YPL };
            o.yVo2Lo = Math.min(Math.min(y[0], y[1]), Math.min(y[2], y[3])); o.yVo2Hi = Math.max(Math.max(y[0], y[1]), Math.max(y[2], y[3]));
            o.fitLo = in.age + o.yVo2Lo; o.fitHi = in.age + o.yVo2Hi;
        }
        o.ySri = sriLnHazard(o.sri) * YPL;
        double a = Math.min(o.yRhrLo, o.yRhrHi) + Math.min(o.yVo2Lo, o.yVo2Hi) + o.ySri, b = Math.max(o.yRhrLo, o.yRhrHi) + Math.max(o.yVo2Lo, o.yVo2Hi) + o.ySri; o.totalLo = a; o.totalHi = b;
        return o;
    }

    /** Before 0.122.0's signature. */
    static void pace(Out o, List<TodayModel.NightStat> all, double age, double vo2Manual, TimeZone tz) {
        In in = new In(); in.age = age; in.vo2Saved = vo2Manual; in.hrMax = HrProfile.maxHr(0, age); pace(o, all, in);
    }

    /** Pace of aging: needs 60 nights (the last 30 against the 30 before). 1x = ageing at the calendar rate, 0 = holding steady; limited to the range -1x to 3x.
     *  0.122.0: the awake resting heart rate of the earlier 30 nights = today's moved by the change of the nights' resting heart rate (median hrLow5) between the two halves;
     *  regularity (14 days only) and a saved VO2 max are the same in both halves. */
    static void pace(Out o, List<TodayModel.NightStat> all, In in) {
        // was: if (all.size() < 60) { o.paceNote = "Pace of aging needs 60 nights (the last 30 against the 30 before); you have " + all.size() + "."; return; }      // 0.155.0 WORDS (was)
        if (all.size() < 60) { o.paceNote = "Pace of ageing needs 60 nights (the last 30 against the 30 before); you have " + all.size() + "."; return; }      // 0.155.0 WORDS
        In ib = in.copy();
        Out a = compute(all.subList(all.size() - 30, all.size()), in);
        if (Double.isNaN(a.rhr) && Double.isNaN(a.vo2)) { o.paceNote = "Pace of ageing needs an awake resting heart rate or a VO2 max."; return; }      // 0.155.0 NOPACE
        Out nb = compute(all.subList(all.size() - 60, all.size() - 30), in);
        if (!Double.isNaN(in.restAwake) && !Double.isNaN(a.rhrNight) && !Double.isNaN(nb.rhrNight)) ib.restAwake = in.restAwake + (nb.rhrNight - a.rhrNight);
        Out b = compute(all.subList(all.size() - 60, all.size() - 30), ib);
        double ya = 0.5 * (a.totalLo + a.totalHi), yb = 0.5 * (b.totalLo + b.totalHi); o.pace = Math.max(-1, Math.min(3, 1 + (ya - yb) / (30.0 / 365.25)));
    }

    /** '54' or '51 to 58' (whole years; one number when the range rounds to one). */
    static String fitWords(Out o) {
        long a = Math.round(Math.min(o.fitLo, o.fitHi)), b = Math.round(Math.max(o.fitLo, o.fitHi));
        return a == b ? String.valueOf(a) : a + " to " + b;
    }

    static String medTag(Out o) { return o.med ? " (" + HrProfile.MED_LABEL + ")" : ""; }

    static String text(Out o, double age) {
        if (o.nights < 3) return "Needs at least 3 nights with sleep recorded; you have " + o.nights + ". Wear the strap at night and open this again.";
        StringBuilder s = new StringBuilder();
        s.append(String.format(Locale.UK, "Chronological age %.0f. Estimated age equivalent %.1f to %.1f (about %.1f %s than the calendar).\n\n", Math.floor(age), age + o.totalLo, age + o.totalHi, Math.abs(0.5 * (o.totalLo + o.totalHi)), 0.5 * (o.totalLo + o.totalHi) <= 0 ? "younger" : "older"));
        s.append(String.format(Locale.UK, "Nights used: %d (the last 30 at most)\n", o.nights));
        if (Double.isNaN(o.rhr)) s.append("Resting heart rate awake: not known yet (needs about an hour of still, awake time with the strap on over the last 14 days): not scored\n");
        else s.append(String.format(Locale.UK, "Resting heart rate awake %.0f bpm (your still, awake 5-minute heart rate, 20th percentile over 14 days; the cohorts measured it awake at rest; your nights' lowest five minutes, median, %s): %+.1f to %+.1f years against 60 bpm%s\n",
                o.rhr, Double.isNaN(o.rhrNight) ? "not known" : String.format(Locale.UK, "%.0f bpm", o.rhrNight), Math.min(o.yRhrLo, o.yRhrHi), Math.max(o.yRhrLo, o.yRhrHi), medTag(o)));
        if (Double.isNaN(o.vo2)) s.append("VO2 max: none saved and no awake resting heart rate to estimate it from: enter one or take the Rockport walk test: not scored\n");
        else if (o.vo2Estimated) s.append(String.format(Locale.UK, "VO2 max %.1f ml/kg/min (ESTIMATED from heart rate: %.2f x maximum %d %s / awake resting %.0f, range %.1f to %.1f)%s: %+.1f to %+.1f years against 36 (typical for men 50 to 59)\n",
                o.vo2, o.factor, o.hrMax, o.hrMaxMeasured ? "(measured)" : "(208 - 0.7 x age)", o.rhr, o.vo2Lo, o.vo2Hi, medTag(o), Math.min(o.yVo2Lo, o.yVo2Hi), Math.max(o.yVo2Lo, o.yVo2Hi)));
        else s.append(String.format(Locale.UK, "VO2 max %.1f ml/kg/min (%s)%s: %+.1f to %+.1f years against 36 (typical for men 50 to 59)\n", o.vo2, o.vo2Src.isEmpty() ? "entered by you" : o.vo2Src, o.vo2HrBased ? medTag(o) : "", Math.min(o.yVo2Lo, o.yVo2Hi), Math.max(o.yVo2Lo, o.yVo2Hi)));
        if (!Double.isNaN(o.fitLo)) s.append(String.format(Locale.UK, "Fitness age %s (your age plus the VO2 max part above: the same risk model and reference as the age equivalent)%s\n", fitWords(o), o.vo2HrBased ? medTag(o) : ""));
        s.append(Double.isNaN(o.sri) ? "Sleep regularity: needs 24 hours of minutes one day apart over the last 14 days: not scored\n" : String.format(Locale.UK, "Sleep regularity index %.0f (the regularity screen's; UK Biobank median 60): %+.1f years\n", o.sri, o.ySri));
        // was: s.append(String.format(Locale.UK, "Sleep duration %.1f h a night (7 to 9 h is the lowest-risk range): not scored\n\n", o.sleepH));      // 0.150.0 T (was)
        s.append(String.format(Locale.UK, "Sleep duration %.1f h a night (7 to 9 h is the recommended range for adults, National Sleep Foundation): not scored\n\n", o.sleepH));      // 0.150.0 T: N9: Hirshkowitz 2015
        // was: s.append(Double.isNaN(o.pace) ? o.paceNote : String.format(Locale.UK, "Pace of aging %.1fx (1x = the calendar rate, 0 = holding steady)", o.pace)).append("\n\n");      // 0.155.0 WORDS (was)
        s.append(Double.isNaN(o.pace) ? o.paceNote : String.format(Locale.UK, "Pace of ageing %.1fx (1x = the calendar rate, 0 = holding steady)", o.pace)).append("\n\n");      // 0.155.0 WORDS
        s.append("Not scored yet: steps, time in heart rate zones, strength time, lean body mass (no usable evidence value or no input). Evidence used: resting heart rate, relative risk 1.09 (CMAJ 2016) to 1.17 (Nutr Metab Cardiovasc Dis 2017) per 10 bpm; fitness, 11 to 17 % lower all-cause mortality per MET (Br J Sports Med 2024; Kodama, JAMA 2009); sleep regularity, all-cause mortality hazard 1.53 at SRI 41 and 0.90 at SRI 75 against the median 60 (Cribb, eLife 2023, UK Biobank). Risk is turned into years with a mortality doubling time of about 8 years. A VO2 max estimated from heart rate is the weakest input: enter a measured value or take the Rockport walk test. This is a research estimate and not the vendor's WHOOP Age. Not medical advice.");
        return s.toString();
    }

    /** A horizontal bar on a scale of -6 to +6 years: left (green) = younger, right (rose) = older; the light part is the low-to-high range, the line the middle. */
    static final class YearsBar extends View {
        private double lo, hi; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        YearsBar(Context c) { super(c); }
        void set(double lo, double hi) { this.lo = lo; this.hi = hi; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), mid = w / 2f, sc = (w / 2f) / 6f, r = h / 2f;
            p.setStyle(Paint.Style.FILL); p.setColor(0x14FFFFFF); cv.drawRoundRect(new RectF(0, 0, w, h), r, r, p);
            double m = 0.5 * (lo + hi); int col = m <= 0 ? GREEN : ROSE;
            float x0 = mid + (float) Math.max(-6, Math.min(6, lo)) * sc, x1 = mid + (float) Math.max(-6, Math.min(6, hi)) * sc; if (x1 - x0 < h) { x0 -= h / 2f; x1 += h / 2f; }
            p.setColor(alpha(col, 0.35f)); cv.drawRoundRect(new RectF(x0, 0, x1, h), r, r, p);
            float xm = mid + (float) Math.max(-6, Math.min(6, m)) * sc; p.setColor(col); cv.drawRoundRect(new RectF(xm - dp(getContext(), 2), 0, xm + dp(getContext(), 2), h), 2, 2, p);
            p.setColor(0x55FFFFFF); cv.drawRect(mid - 1, 0, mid + 1, h, p);
        }
    }

    private static EditText field(Context c, String hint, String val) {
        EditText e = new EditText(c); e.setHint(hint); e.setText(val); e.setTextColor(INK); e.setHintTextColor(MUT); e.setTextSize(17);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); e.setBackground(glass(c, 12));
        int pd = Math.round(dp(c, 10)); e.setPadding(pd, pd, pd, pd); return e;
    }

    private static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(glass(c, 18)); int p = Math.round(dp(c, 16)); l.setPadding(p, p, p, p); return l;
    }

    private static String yrs(double lo, double hi) { return String.format(Locale.UK, "%+.1f to %+.1f years", Math.min(lo, hi), Math.max(lo, hi)); }

    static void show(final Activity a, final HealthModel.Data d) {
        final SharedPreferences sp = a.getSharedPreferences("healthspan", Context.MODE_PRIVATE);
        final List<TodayModel.NightStat> all = Trends.allNights(d); final TimeZone tz = TimeZone.getDefault();
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(a); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG);
        int pad = Math.round(dp(a, 16)); root.setPadding(pad, Math.round(dp(a, 30)), pad, Math.round(dp(a, 14)));
        LinearLayout top = new LinearLayout(a); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(HeartGraph.label(a, "Healthspan", 22, INK, 300));
        top.addView(HeartGraph.label(a, "  research", 12, MUT, 400));
        top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView close = HeartGraph.pill(a, "Close", 0x1AFFFFFF, INK); close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } }); top.addView(close);
        root.addView(top);
        final LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(a); sv.addView(col); root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        // hero
        LinearLayout hero = card(a); hero.setGravity(Gravity.CENTER_HORIZONTAL);
        final TextView heroBig = HeartGraph.label(a, "--", 58, INK, 200), heroSub = HeartGraph.label(a, "", 13, MUT, 400), heroPace = HeartGraph.label(a, "", 14, TEAL, 400);
        hero.addView(HeartGraph.label(a, "AGE EQUIVALENT", 11, MUT, 400)); hero.addView(heroBig); heroSub.setGravity(Gravity.CENTER); heroSub.setLineSpacing(0, 1.2f); hero.addView(heroSub); heroPace.setGravity(Gravity.CENTER); hero.addView(heroPace, HeartGraph.lp(a, -2, -2, 8));
        col.addView(hero, HeartGraph.lp(a, -1, -2, 14));

        // fitness age and VO2 max
        LinearLayout fit = new LinearLayout(a); fit.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout c1 = card(a), c2 = card(a);
        final TextView fitBig = HeartGraph.label(a, "--", 34, GOLD, 200), fitSub = HeartGraph.label(a, "", 12, MUT, 400);
        final TextView voBig = HeartGraph.label(a, "--", 34, BLUE, 200), voSub = HeartGraph.label(a, "", 12, MUT, 400);
        c1.addView(HeartGraph.label(a, "FITNESS AGE", 11, MUT, 400)); c1.addView(fitBig); c1.addView(fitSub);
        c2.addView(HeartGraph.label(a, "VO2 MAX", 11, MUT, 400)); c2.addView(voBig); c2.addView(voSub);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, -2, 1f), l2 = new LinearLayout.LayoutParams(0, -2, 1f); l2.leftMargin = Math.round(dp(a, 10));
        fit.addView(c1, l1); fit.addView(c2, l2); col.addView(fit, HeartGraph.lp(a, -1, -2, 10));
        LinearLayout btns = new LinearLayout(a); btns.setOrientation(LinearLayout.HORIZONTAL);
        TextView enter = HeartGraph.pill(a, "Enter VO2 max", 0x1AFFFFFF, INK), rock = HeartGraph.pill(a, "Rockport walk test", BLUE, 0xFF05131E);
        btns.addView(enter); LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2); rp.leftMargin = Math.round(dp(a, 10)); btns.addView(rock, rp);
        // was: TextView stepB = HeartGraph.pill(a, "Step test", 0x1AFFFFFF, INK); stepB.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { StepTest.show(a); } }); LinearLayout.LayoutParams sp2 = new LinearLayout.LayoutParams(-2, -2); sp2.leftMargin = Math.round(dp(a, 10)); btns.addView(stepB, sp2);      // 0.155.0 SCREENS (was)
        TextView stepB = HeartGraph.pill(a, "Step test", 0x1AFFFFFF, INK); stepB.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { StepTest.show(a); } });      // 0.155.0 SCREENS
        col.addView(btns, HeartGraph.lp(a, -2, -2, 10));
        col.addView(stepB, HeartGraph.lp(a, -2, -2, 10));      // 0.155.0 SCREENS: its own row: three did not fit the width

        // what moves it
        LinearLayout mv = card(a);
        mv.addView(HeartGraph.label(a, "WHAT MOVES IT   (left = younger, right = older, 6 years each way)", 11, MUT, 400));
        final TextView[] mt = new TextView[3]; final YearsBar[] mb = new YearsBar[3]; String[] names = { "Resting heart rate", "VO2 max", "Sleep regularity" };
        for (int i = 0; i < 3; i++) {
            mt[i] = HeartGraph.label(a, names[i], 13, INK, 400); mb[i] = new YearsBar(a);
            mv.addView(mt[i], HeartGraph.lp(a, -1, -2, 12)); mv.addView(mb[i], HeartGraph.lp(a, -1, Math.round(dp(a, 10)), 6));
        }
        col.addView(mv, HeartGraph.lp(a, -1, -2, 14));

        // inputs (0.122.0: the one profile, HrProfile: year of birth, sex, a measured peak heart rate, the heart-rate-lowering medicine switch)
        LinearLayout in = card(a);
        in.addView(HeartGraph.label(a, "YOUR DETAILS", 11, MUT, 400));
        final EditText byear = field(a, "Year of birth", String.valueOf(HrProfile.birthYear(a)));
        final TextView ageLine = HeartGraph.label(a, "", 12, MUT, 400);
        final TextView sex = HeartGraph.pill(a, "", 0x1AFFFFFF, INK);
        final EditText peakF = field(a, "Measured peak heart rate (blank = 208 - 0.7 x age)", HrProfile.peak(a) > 0 ? String.valueOf(HrProfile.peak(a)) : "");
        final TextView medP = HeartGraph.pill(a, "", 0x1AFFFFFF, INK);
        final TextView maxLine = HeartGraph.label(a, "", 12, MUT, 400); maxLine.setLineSpacing(0, 1.2f);
        in.addView(HeartGraph.label(a, "Year of birth", 12, MUT, 400), HeartGraph.lp(a, -2, -2, 10)); in.addView(byear, HeartGraph.lp(a, -1, -2, 4)); in.addView(ageLine, HeartGraph.lp(a, -2, -2, 4));
        in.addView(sex, HeartGraph.lp(a, -2, -2, 10));
        in.addView(HeartGraph.label(a, "Measured peak heart rate (from a hard test; blank = the age formula)", 12, MUT, 400), HeartGraph.lp(a, -2, -2, 12)); in.addView(peakF, HeartGraph.lp(a, -1, -2, 4));
        in.addView(medP, HeartGraph.lp(a, -2, -2, 10)); in.addView(maxLine, HeartGraph.lp(a, -1, -2, 6));
        col.addView(in, HeartGraph.lp(a, -1, -2, 14));

        // irregular rhythm watch
        LinearLayout wc = card(a);
        final TextView ws = HeartGraph.label(a, "", 13, MUT, 400); ws.setLineSpacing(0, 1.2f);
        wc.addView(HeartGraph.label(a, "IRREGULAR RHYTHM WATCH", 11, MUT, 400)); wc.addView(ws, HeartGraph.lp(a, -1, -2, 6));
        wc.addView(HeartGraph.label(a, "Open", 13, BLUE, 400), HeartGraph.lp(a, -2, -2, 8));
        wc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { IrregularWatch.show(a); } });
        col.addView(wc, HeartGraph.lp(a, -1, -2, 14));

        // details
        final TextView det = HeartGraph.label(a, "", 12, MUT, 400); det.setLineSpacing(0, 1.25f); det.setVisibility(View.GONE);
        final TextView detBtn = HeartGraph.pill(a, "How this is worked out", 0x1AFFFFFF, INK);
        detBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { det.setVisibility(det.getVisibility() == View.GONE ? View.VISIBLE : View.GONE); } });
        col.addView(detBtn, HeartGraph.lp(a, -2, -2, 14)); col.addView(det, HeartGraph.lp(a, -1, -2, 8));

        // 0.122.0: awake resting heart rate = the stress screen's still baseline (20th percentile of awake, still 5-minute heart rates over 14 days); the regularity index comes from a worker
        final StressModel.Result sv2 = d == null ? null : d.stressV2 != null ? d.stressV2 : d.stress;      // 0.123.0: VO2 max keeps stress v2's still baseline (Ame 7 Dec); d.stress is v3's 5-minute view
        final double restAwake = sv2 != null && !sv2.fallback && sv2.bandN[0] >= StressModel.MIN_BAND_BINS ? sv2.bandBase[0] : Double.NaN;
        final double[] sriBox = { Double.NaN };
        final Runnable refresh = new Runnable() { @Override public void run() {
            double ag = HrProfile.age(a), v = sp.getFloat("vo2", 0f) > 0 ? sp.getFloat("vo2", 0f) : Double.NaN; boolean male = HrProfile.male(a), med = HrProfile.onMedicine(a);
            int pk = HrProfile.peak(a), mx = HrProfile.maxHr(a);
            sex.setText(male ? "Sex: male (tap to change)" : "Sex: female (tap to change)");
            ageLine.setText(String.format(Locale.UK, "Age today %.1f (worked out from the year of birth each day)", ag));
            medP.setText(med ? "I take a medicine that lowers heart rate: yes (tap to change)" : "I take a medicine that lowers heart rate: no (tap to change)");
            maxLine.setText("Maximum heart rate " + mx + " bpm: " + HrProfile.source(a) + ". Used by the zones, effort, Activity and the VO2 estimate.");
            In inp = new In(); inp.age = ag; inp.male = male; inp.vo2Saved = v; inp.vo2Src = Double.isNaN(v) ? "" : sp.getString("vo2_src", "Entered by you"); inp.restAwake = restAwake;
            inp.hrMax = mx; inp.hrMaxMeasured = pk > 0; inp.med = med; inp.sri = sriBox[0];
            Out o = compute(all, inp); pace(o, all, inp);
            double vo = o.vo2;
            if (o.nights < 3) { heroBig.setText("--"); heroSub.setText(text(o, ag)); heroPace.setText(""); for (int i = 0; i < 3; i++) mb[i].set(0, 0); }
            else {
                double mid = 0.5 * (o.totalLo + o.totalHi);
                heroBig.setText(String.format(Locale.UK, "%.1f", ag + mid));
                heroSub.setText(String.format(Locale.UK, "range %.1f to %.1f   |   %.1f years %s than your %.0f", ag + o.totalLo, ag + o.totalHi, Math.abs(mid), mid <= 0 ? "younger" : "older", Math.floor(ag)) + (med && (o.vo2HrBased || !Double.isNaN(o.rhr)) ? "\nUses heart-rate figures: " + HrProfile.MED_LABEL : ""));
                // was: heroPace.setText(Double.isNaN(o.pace) ? o.paceNote : String.format(Locale.UK, "Pace of aging %.1fx   (1x = calendar rate)", o.pace));      // 0.155.0 WORDS (was)
                heroPace.setText(Double.isNaN(o.pace) ? o.paceNote : String.format(Locale.UK, "Pace of ageing %.1fx   (1x = calendar rate)", o.pace));      // 0.155.0 WORDS
                mt[0].setText(Double.isNaN(o.rhr) ? "Resting heart rate (awake): not known yet" : String.format(Locale.UK, "Resting heart rate (awake) %.0f bpm   %s", o.rhr, yrs(o.yRhrLo, o.yRhrHi)) + (med && !Double.isNaN(o.rhr) ? "   " + HrProfile.MED_LABEL : "")); mb[0].set(Math.min(o.yRhrLo, o.yRhrHi), Math.max(o.yRhrLo, o.yRhrHi));
                mt[1].setText(Double.isNaN(o.vo2) ? "VO2 max: enter one or take a walk test" : String.format(Locale.UK, "VO2 max %.1f   %s", o.vo2, yrs(o.yVo2Lo, o.yVo2Hi)) + (med && o.vo2HrBased ? "   " + HrProfile.MED_LABEL : "")); mb[1].set(Math.min(o.yVo2Lo, o.yVo2Hi), Math.max(o.yVo2Lo, o.yVo2Hi));
                mt[2].setText(Double.isNaN(o.sri) ? "Sleep regularity: needs 24 hours of minutes one day apart (last 14 days)" : String.format(Locale.UK, "Sleep regularity %.0f   %+.1f years", o.sri, o.ySri)); mb[2].set(o.ySri, o.ySri);
            }
            int voCol = med && o.vo2HrBased ? MUT : BLUE, fitCol = med && o.vo2HrBased ? MUT : GOLD; voBig.setTextColor(voCol); fitBig.setTextColor(fitCol);
            if (Double.isNaN(vo)) { voBig.setText("--"); voSub.setText(Double.isNaN(restAwake) ? "Needs an hour of still, awake time with the strap on, or enter it" : "Enter it or take the Rockport walk test"); fitBig.setText("--"); fitSub.setText(""); }
            else {
                voBig.setText(String.format(Locale.UK, "%.1f", vo));
                fitBig.setText(fitWords(o).replace(" to ", "-"));      // 0.122.0 (review): age + the VO2 term of the age equivalent, one model with the hero number
                if (!o.vo2Estimated) fitSub.setText(String.format(Locale.UK, "years, against your %.0f (the VO2 part of the age equivalent)", Math.floor(ag)) + (med && o.vo2HrBased ? ". " + HrProfile.MED_LABEL : ""));
                else fitSub.setText(String.format(Locale.UK, "years, against your %.0f, from the heart-rate estimate (+-15 %%). Take the Rockport test", Math.floor(ag)) + (med ? ". " + HrProfile.MED_LABEL : ""));
                String src = !o.vo2Estimated ? sp.getString("vo2_src", "Entered by you") : String.format(Locale.UK, "Estimated from heart rate (%.1f to %.1f)%s", o.vo2Lo, o.vo2Hi, male ? "" : "; the factor was fitted in men");
                long when = sp.getLong("vo2_date", 0L); if (!o.vo2Estimated && when > 0) src += ", " + new java.text.SimpleDateFormat("d MMM yyyy", Locale.UK).format(new java.util.Date(when));
                if (med && o.vo2HrBased) src += ". " + HrProfile.MED_LABEL;
                voSub.setText(src);
            }
            ws.setText(IrregularWatch.statusLine(a));
            StringBuilder s = new StringBuilder(text(o, ag));
            s.append("\n\nFitness age: your age plus the years your VO2 max adds or takes off in the age equivalent (11 to 17 % lower mortality per MET against 36 ml/kg/min, typical for men 50 to 59), so it agrees with the number at the top. Until 0.121.0 it was the age at which the HUNT Fitness Study's healthy Norwegians average your VO2 max (about 45 at 53): they are much fitter than the general population, so the same VO2 read decades older there than here.");
            s.append("\nVO2 max from heart rate when none is saved: factor x maximum heart rate / AWAKE resting heart rate, the factor for your age from Voutilainen 2020 (634 Finnish men, 42 to 60 years: 12.79 at 42, 12.55 at 48, 11.99 at 54, 11.32 at 60; Uth 2004's 15.3 was fitted in well-trained young men), maximum heart rate = your measured peak, else 208 - 0.7 x age (Tanaka 2001). Good to about +-15 % at best. A saved value (entered, the Rockport walk test, the step test) is used first. Rockport walk test: Kline 1987, typical error about 4 to 5 ml/kg/min. With a heart-rate-lowering medicine every heart-rate-based figure here can read wrong.");
            s.append("\nSleep regularity: the index of the regularity screen (minute by minute, asleep or awake 24 hours apart, last 14 days), scored with Cribb 2023 (UK Biobank, the same index: hazard 1.53 at 41, 0.90 at 75, against the median 60).");
            det.setText(s.toString()); } };
        new Thread(new Runnable() { @Override public void run() {
            double v = Double.NaN; try { RhythmData.Bundle bb = RhythmData.bundleCached(a.getApplicationContext()); if (bb != null && bb.sri != null) v = bb.sri.sri; } catch (Throwable ignored) { }
            final double fv = v; a.runOnUiThread(new Runnable() { @Override public void run() { sriBox[0] = fv; refresh.run(); } });
        } }, "healthspan-sri").start();
        byear.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence s, int i, int j, int k) { } public void onTextChanged(CharSequence s, int i, int j, int k) { }
            public void afterTextChanged(Editable e) { try { int y = (int) Double.parseDouble(e.toString().trim()); int now = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR); if (y >= now - 110 && y <= now - 18) { HrProfile.setBirthYear(a, y); refresh.run(); } } catch (Exception ignored) { } } });
        peakF.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence s, int i, int j, int k) { } public void onTextChanged(CharSequence s, int i, int j, int k) { }
            public void afterTextChanged(Editable e) { String t = e.toString().trim(); if (t.isEmpty()) { HrProfile.setPeak(a, 0); refresh.run(); return; } try { int x = (int) Double.parseDouble(t); if (x >= 120 && x <= 230) { HrProfile.setPeak(a, x); refresh.run(); } } catch (Exception ignored) { } } });
        medP.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { HrProfile.setMedicine(a, !HrProfile.onMedicine(a)); refresh.run(); } });
        sex.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { sp.edit().putBoolean("male", !sp.getBoolean("male", true)).apply(); refresh.run(); } });
        enter.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            final EditText e = field(a, "VO2 max in ml/kg/min (blank = estimate)", sp.getFloat("vo2", 0f) > 0 ? String.valueOf(sp.getFloat("vo2", 0f)) : "");
            new AlertDialog.Builder(a).setTitle("VO2 max").setMessage("From a lab or gym test, or a sports watch. Leave blank to use the estimate.").setView(e)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface di, int w) {
                    double x = Double.NaN; try { x = Double.parseDouble(e.getText().toString().trim()); } catch (Exception ignored) { }
                    if (Double.isNaN(x) || x <= 0) sp.edit().putFloat("vo2", 0f).putString("vo2_src", "").putLong("vo2_date", 0L).apply();
                    else if (x >= 15 && x <= 90) sp.edit().putFloat("vo2", (float) x).putString("vo2_src", "Entered by you").putLong("vo2_date", System.currentTimeMillis()).apply();
                    refresh.run(); } }).setNegativeButton("Cancel", null).show(); } });
        rock.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Rockport.show(a); } });
        dlg.setContentView(root);
        dlg.getWindow().getDecorView().getViewTreeObserver().addOnWindowFocusChangeListener(new ViewTreeObserver.OnWindowFocusChangeListener() { @Override public void onWindowFocusChanged(boolean has) { if (has) refresh.run(); } });
        refresh.run(); dlg.show();
    }
}
