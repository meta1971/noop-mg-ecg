package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026, review fixes E2): a lock-lost minute with a few steps and little movement is floored at awake rest (here and in energy_model.py); heart rate used only
//   when the awake resting rate is 35-110 bpm and the maximum is 20 bpm or more above it (else steps and movement: Profile.hrOk); hours by the day's real clock hours (23 / 24 / 25 on
//   the clock-change days, Day.hourKcal); the usual day summed over the 10 minutes it has, with the viewed day over the same ones (Result.usualViewToNow).
// FILE VERSION 0.127.0 (9 Dec 2026): NEW (agent E). ENERGY, an ESTIMATE in kcal per minute, for the Activity page's burn-rate ring (owner's choice E2, 9 Dec 20:58). A port of the design model
//   t4/energy/energy_model.py (9 Dec, SPEC.txt): Java = Python to 1e-6 per minute on its synthetic workday (EnergyModelTest, fixture energy_day.txt). Nothing here was checked against
//   calorimetry or doubly labelled water; every constant is a design choice written below. Pure Java (no Android).
//   PER MINUTE (04:00 day; asleep from the strap's state 2):
//     no record (under 30 s)            -> 1.2 x RMR awake, SMR inside the night (a gap between asleep minutes)
//     asleep                            -> SMR = 0.95 x RMR
//     awake, still, or HR <= flex HR    -> awake rest 1.15 x RMR (raised but still is rest too)
//     awake, moving, HR trusted > flex  -> mean of Keytel 2005 (with VO2 max) and the %HRR = %VO2R line (Swain 1997), floored at awake rest
//     HR not trusted, walking           -> (RMR + ACSM walking, speed = corrected cadence x 0.415 x height) x his walk factor
//     HR not trusted, few steps         -> the median of trusted moving minutes within 5 min, else RMR + 1.5 / 2.5 / 3.5 net METs by wrist movement
//     day                               -> sum / (1 - 0.10): food (digestion, TEF) about 10 % (5-15 %)
//   HR TRUSTED = 20 s or more of heart rate (in the app 30 s: stress_min keeps a minute's heart rate only at StressV3.MIN_HR_SEC = 30 s or more), pulse lock lost (R18 byte 108 = -128) in under 20 % of the seconds, and the HR not following the step cadence (within 8 bpm of a cadence of 90 or more).
//   RMR = Mifflin-St Jeor 1990. FLEX HR = mean of the 90th percentile HR of trusted still awake minutes and the 10th percentile of trusted moving minutes (Spurr 1988; 60 of each, else awake
//   resting HR + 15). WALK FACTOR = median of HR branch / cadence branch over trusted walking minutes (30 or more, clamped 0.8-1.5, else 1). RANGE = a fixed-seed Monte Carlo of the uncertain
//   factors (as the Python draw(); java.util.Random, so the band is not Python's numbers, only its method); with the heart-rate-lowering medicine switch on the HR branch is widened by 1.0-1.3.
//   ADAPTED TO THE APP'S STORED MINUTES (stress_min, no new table): the wrist movement there is the SHARE of seconds with an acceleration step of 0.05 g or more, not the mean step in g that
//   the Python model uses; Scale.SHARE holds the lines for it (still under 0.15 = StressV3's quiet line; clearly moving 0.50, hard 0.85, neighbours alike within 0.30): DESIGN VALUES, not fitted
//   (OPEN: check against a day of per-second mean steps). Scale.G = the Python / ActivityDetector lines in g.
//   E2: the Python quirk (a lock-lost minute with 5-39 steps and movement under the still line got RMR, 1.0 x, under awake rest) is fixed in both: never under awake rest.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

final class EnergyModel {
    private EnergyModel() {}

    static final double KJ_PER_KCAL = 4.184;
    static final double KCAL_PER_L_O2 = 5.0;                                       // ACSM convention (Weir 1949: about 4.7 to 5.05)
    static final double K_SLEEP = 0.95, K_SLEEP_LO = 0.90, K_SLEEP_HI = 1.00;     // SMR / RMR
    static final double K_REST = 1.15, K_REST_LO = 1.00, K_REST_HI = 1.35;        // awake still / RMR
    static final double K_NODATA = 1.20, K_NODATA_LO = 1.00, K_NODATA_HI = 2.00;  // awake minutes with no record
    static final double TEF = 0.10, TEF_LO = 0.05, TEF_HI = 0.15;
    static final double LOST_MAX = 0.20;                                            // lock lost in this share of seconds or more: HR not used
    static final int CAPTURE_SPM = 90; static final double CAPTURE_TOL = 8.0;       // HR within 8 bpm of a cadence of 90 or more: it follows the steps
    static final double WALK_SPM_COR = 40.0;                                        // corrected steps a minute for the walking branch
    static final int NEIGH_MIN = 5, MIN_SEC = 30, MIN_HR_N = 20;
    static final double[] MOTION_NET_MET = { 1.5, 2.5, 3.5 };                      // net METs at the still / clear / hard lines
    static final int FLEX_MIN_EACH = 60, WALK_MIN_N = 30;
    static final double WALK_CAL_LO = 0.8, WALK_CAL_HI = 1.5, FLEX_DEFAULT_ABOVE_REST = 15.0;
    static final double RHR_LO = 35.0, RHR_HI = 110.0, HRR_MIN = 20.0;             // E2: heart rate used only with an awake resting rate 35-110 and a maximum 20 or more above it

    // ------------------------------------------------------------------ wrist movement scale
    static final class Scale {
        final double still, clear, hard, sim; final String name;
        Scale(double still, double clear, double hard, double sim, String name) { this.still = still; this.clear = clear; this.hard = hard; this.sim = sim; this.name = name; }
    }
    /** The Python model's and ActivityDetector's lines: mean acceleration step of the minute in g. */
    static final Scale G = new Scale(0.03, 0.12, 0.30, 0.15, "mean wrist acceleration step (g)");
    /** stress_min's mot: share of the minute's seconds with an acceleration step of 0.05 g or more (design values, see the header). */
    static final Scale SHARE = new Scale(0.15, 0.50, 0.85, 0.30, "share of seconds with wrist movement");

    // ------------------------------------------------------------------ inputs
    static final class Profile {
        double weightKg, heightCm, age; boolean male = true;
        double hrMax, rhrAwake, vo2max, vo2Lo, vo2Hi; boolean vo2Est, rateMed; double stepLenM;
        boolean hrOk = true;                                                        // E2: false = the heart-rate branch is off (see hrUsable); moving minutes come from steps and movement
    }

    /** E2: the heart-rate branch needs an awake resting rate of 35-110 bpm and a maximum 20 bpm or more above it (else (HR - rest) / (max - rest) blows up). */
    static boolean hrUsable(double hrMax, double rhrAwake) {
        return !Double.isNaN(rhrAwake) && !Double.isInfinite(rhrAwake) && rhrAwake >= RHR_LO && rhrAwake <= RHR_HI && !Double.isNaN(hrMax) && !Double.isInfinite(hrMax) && hrMax - rhrAwake >= HRR_MIN;
    }

    /** vo2Saved NaN = estimate it as Healthspan does (Voutilainen factor x maximum / awake resting rate, +-15 %). */
    static Profile profile(double weightKg, double heightCm, double age, boolean male, double hrMax, double rhrAwake, double vo2Saved, boolean rateMed) {
        Profile p = new Profile();
        p.weightKg = weightKg; p.heightCm = heightCm; p.age = age; p.male = male; p.hrMax = hrMax; p.rhrAwake = rhrAwake; p.rateMed = rateMed;
        p.vo2Est = Double.isNaN(vo2Saved) || vo2Saved <= 0; p.hrOk = hrUsable(hrMax, rhrAwake);
        p.vo2max = p.vo2Est ? (p.hrOk ? Healthspan.factor(age) * hrMax / rhrAwake : Double.NaN) : vo2Saved;
        p.vo2Lo = p.vo2Est ? (1 - Healthspan.EST_RANGE) * p.vo2max : p.vo2max; p.vo2Hi = p.vo2Est ? (1 + Healthspan.EST_RANGE) * p.vo2max : p.vo2max;
        p.stepLenM = (male ? 0.415 : 0.413) * heightCm / 100.0;
        return p;
    }

    /** One minute. n = records (seconds), hr = the minute's median strap heart rate at face value (NaN = none), hrN = seconds with a heart rate, lost = share of seconds with the
     *  pulse lock lost (0..1), steps = the counter's rise (the app's step rule), mot = wrist movement on the model's Scale, night = a minute with no record inside the night. */
    static final class Minute {
        int n, hrN, steps; double hr = Double.NaN, lost, mot; boolean asleep, night;
        static Minute none() { return new Minute(); }
    }

    // ------------------------------------------------------------------ the uncertain factors
    static final class Q {
        double rmrF = 1.0, kSleep = K_SLEEP, kRest = K_REST, kNodata = K_NODATA, vo2F = 1.0, mix = 0.5, hrOff = 0.0, flexOff = 0.0, stepF = 1.0, walkF = 1.0, motionF = 1.0, medF = 1.0, tef = TEF;
    }
    static Q central() { return new Q(); }
    static double uni(Random r, double a, double b) { return a + (b - a) * r.nextDouble(); }
    /** One Monte Carlo draw, the same distributions as energy_model.draw(). */
    static Q draw(Random r, boolean rateMed) {
        Q q = new Q();
        q.rmrF = Math.max(0.8, Math.min(1.2, 1.0 + 0.08 * r.nextGaussian()));
        q.kSleep = uni(r, K_SLEEP_LO, K_SLEEP_HI); q.kRest = uni(r, K_REST_LO, K_REST_HI); q.kNodata = uni(r, K_NODATA_LO, K_NODATA_HI);
        q.vo2F = uni(r, 0.85, 1.15); q.mix = uni(r, 0.0, 1.0); q.hrOff = uni(r, -4.0, 4.0); q.flexOff = uni(r, -5.0, 5.0);
        q.stepF = uni(r, 0.9, 1.1); q.walkF = uni(r, 0.9, 1.1); q.motionF = uni(r, 0.6, 1.5);
        q.medF = rateMed ? uni(r, 1.0, 1.3) : 1.0; q.tef = uni(r, TEF_LO, TEF_HI);
        return q;
    }

    // ------------------------------------------------------------------ equations
    /** Mifflin et al. 1990: kcal/day = 10 W + 6.25 H - 5 A + 5 (men) / - 161 (women). */
    static double mifflin(Profile p) { return 10.0 * p.weightKg + 6.25 * p.heightCm - 5.0 * p.age + (p.male ? 5.0 : -161.0); }

    /** Keytel et al. 2005: gross kJ/min; vo2 NaN = the form without VO2 max. */
    static double keytelKjMin(double hr, Profile p, double vo2) {
        double w = p.weightKg, a = p.age;
        if (Double.isNaN(vo2)) return p.male ? (-55.0969 + 0.6309 * hr + 0.1988 * w + 0.2017 * a) : (-20.4022 + 0.4472 * hr - 0.1263 * w + 0.074 * a);
        if (p.male) return -59.3954 - 36.3781 + 0.634 * hr + 0.404 * vo2 + 0.394 * w + 0.271 * a;
        return -59.3954 + 0.450 * hr + 0.380 * vo2 + 0.103 * w + 0.274 * a;
    }

    /** %HRR = %VO2R (Swain and Leutholtz 1997): gross kcal/min. */
    static double hrrKcalMin(double hr, Profile p, double vo2, double vo2rest) {
        double f = (hr - p.rhrAwake) / (p.hrMax - p.rhrAwake);
        return (vo2rest + f * (vo2 - vo2rest)) * p.weightKg / 1000.0 * KCAL_PER_L_O2;
    }

    /** ACSM walking, net of rest: VO2 = 0.1 S (ml/kg/min, S m/min, level ground). */
    static double acsmWalkNetKcalMin(double speedMMin, double kg) { return 0.1 * speedMMin * kg / 1000.0 * KCAL_PER_L_O2; }

    /** Net METs (3.5 ml/kg/min each) in kcal/min. */
    static double netMetKcalMin(double netMet, double kg) { return netMet * 3.5 * kg / 1000.0 * KCAL_PER_L_O2; }

    static double cadence(int steps) { return steps * MgCalibrations.stepFactor(steps); }

    /** HR following the step cadence: a cadence of 90 or more (raw or corrected) and HR within 8 bpm of it. */
    static boolean captured(Minute m) {
        int raw = m.steps; double cor = cadence(raw);
        return (raw >= CAPTURE_SPM && Math.abs(m.hr - raw) <= CAPTURE_TOL) || (cor >= CAPTURE_SPM && Math.abs(m.hr - cor) <= CAPTURE_TOL);
    }

    static boolean trusted(Minute m) { return m.hrN >= MIN_HR_N && !Double.isNaN(m.hr) && m.lost < LOST_MAX && !captured(m); }

    /** A minute with a record, awake, whose heart rate is not used (lock lost or following the steps): striped on the ring. */
    static boolean lockLost(Minute m) { return m.n >= MIN_SEC && !m.asleep && (m.lost >= LOST_MAX || captured(m)); }

    // ------------------------------------------------------------------ sources
    static final byte S_NODATA = 0, S_SLEEP = 1, S_REST = 2, S_ELEV = 3, S_HR = 4, S_STEPS = 5, S_BORROW = 6, S_MOTION = 7;
    static final String[] SRC = { "nodata", "sleep", "rest", "elev", "hr", "steps", "borrow", "motion" };

    // ------------------------------------------------------------------ the model
    static final class Model {
        final Profile p; final Q q; final Scale sc; final double walkCal, rmrDay, rmr, vo2rest, flex, vo2;

        /** flex NaN or 0 = awake resting HR + 15. */
        Model(Profile p, double flex, Q q, double walkCal, Scale sc) {
            this.p = p; this.q = q == null ? central() : q; this.walkCal = walkCal; this.sc = sc == null ? G : sc;
            rmrDay = mifflin(p) * this.q.rmrF; rmr = rmrDay / 1440.0;
            vo2rest = rmr / KCAL_PER_L_O2 * 1000.0 / p.weightKg;
            this.flex = ((Double.isNaN(flex) || flex == 0.0) ? p.rhrAwake + FLEX_DEFAULT_ABOVE_REST : flex) + this.q.flexOff;
            vo2 = p.vo2max * (p.vo2Est ? this.q.vo2F : 1.0);
        }

        /** Gross kcal/min above flex: mix x Keytel (with VO2 max) + (1 - mix) x the %HRR line, floored at awake rest. */
        double hrBranch(double hr) {
            hr = hr + q.hrOff;
            double k = keytelKjMin(hr, p, vo2) / KJ_PER_KCAL, h = hrrKcalMin(hr, p, vo2, vo2rest);
            return Math.max(q.kRest * rmr, (q.mix * k + (1 - q.mix) * h) * q.medF);
        }

        boolean still(Minute m) { return m.mot < sc.still && cadence(m.steps) < 5; }

        /** E2: trusted, and the heart-rate branch is on for this profile. */
        boolean trusts(Minute m) { return p.hrOk && trusted(m); }

        /** kcal/min of one minute; nbMedian = the median kcal of the trusted moving few-step minutes within 5 min (NaN = none); src[0] = the source. */
        double minute(Minute m, double nbMedian, byte[] src) {
            double r = rmr;
            if (m.n < MIN_SEC) { src[0] = S_NODATA; return (m.night ? q.kSleep : q.kNodata) * r; }
            if (m.asleep) { src[0] = S_SLEEP; return q.kSleep * r; }
            double cad = cadence(m.steps); boolean still = m.mot < sc.still && cad < 5; double rest = q.kRest * r;
            if (trusts(m)) {
                if (still) { src[0] = m.hr > flex ? S_ELEV : S_REST; return rest; }
                if (m.hr <= flex) { src[0] = S_REST; return rest; }
                src[0] = S_HR; return hrBranch(m.hr);
            }
            if (still) { src[0] = S_REST; return rest; }
            if (cad >= WALK_SPM_COR) {
                double net = acsmWalkNetKcalMin(cad * p.stepLenM * q.stepF, p.weightKg);
                src[0] = S_STEPS; return Math.max(q.kRest * r, (r + net) * walkCal * q.walkF);
            }
            if (!Double.isNaN(nbMedian)) { src[0] = S_BORROW; return nbMedian; }
            double net = 0.0;
            if (m.mot >= sc.still) net = MOTION_NET_MET[0];
            if (m.mot >= sc.clear) net = MOTION_NET_MET[1];
            if (m.mot >= sc.hard) net = MOTION_NET_MET[2];
            src[0] = S_MOTION; return Math.max(rest, r + netMetKcalMin(net, p.weightKg) * q.motionF);      // E2: never under awake rest (a few steps, little movement)
        }

        /** The HR branch with the wrist HR at face value in every awake moving minute (comparison only); NaN where energy_model.ungated gives None. */
        double ungated(Minute m) {
            if (!p.hrOk || m.n < MIN_SEC || m.asleep || Double.isNaN(m.hr)) return Double.NaN;
            if (still(m) || m.hr <= flex) return q.kRest * rmr;
            return hrBranch(m.hr);
        }
    }

    // ------------------------------------------------------------------ calibration from his own minutes
    /** Flex HR {flex, 90th pct still, 10th pct moving, n still, n moving}, or null with under 60 of either. */
    static double[] flexFrom(List<Minute> mins, Scale sc) {
        double[] still = new double[mins.size()], moving = new double[mins.size()]; int ns = 0, nm = 0;
        for (Minute m : mins) {
            if (m == null || m.n < MIN_SEC || m.asleep || !trusted(m)) continue;
            double cad = cadence(m.steps);
            if (m.mot < sc.still && cad < 5) still[ns++] = m.hr;
            else if (m.mot >= sc.clear || cad >= 60) moving[nm++] = m.hr;
        }
        if (ns < FLEX_MIN_EACH || nm < FLEX_MIN_EACH) return null;
        double hi = pct(still, ns, 90), lo = pct(moving, nm, 10);
        return new double[] { 0.5 * (hi + lo), hi, lo, ns, nm };
    }

    /** Walk factor {factor, n, 25th, 75th}: median of HR branch / cadence branch over trusted walking minutes above flex (30 or more, clamped 0.8-1.5), else {1, n, NaN, NaN}. */
    static double[] walkCalFrom(Model md, List<Minute> mins) {
        double[] v = new double[mins.size()]; int n = 0;
        if (!md.p.hrOk) return new double[] { 1.0, 0, Double.NaN, Double.NaN };
        for (Minute m : mins) {
            if (m == null || m.n < MIN_SEC || m.asleep || !trusted(m) || m.hr <= md.flex) continue;
            double cad = cadence(m.steps);
            if (cad >= WALK_SPM_COR) v[n++] = md.hrBranch(m.hr) / (md.rmr + acsmWalkNetKcalMin(cad * md.p.stepLenM, md.p.weightKg));
        }
        if (n < WALK_MIN_N) return new double[] { 1.0, n, Double.NaN, Double.NaN };
        return new double[] { Math.max(WALK_CAL_LO, Math.min(WALK_CAL_HI, median(v, n))), n, pct(v, n, 25), pct(v, n, 75) };
    }

    // ------------------------------------------------------------------ one day
    static final class Run { double[] kcal; byte[] src; boolean[] lost; int upto; double base; }

    /** Minutes 0..upto-1 of day (index = minute after the day start; null = no record); as energy_model.run_day: lock-lost few-step moving minutes borrow the median of the
     *  trusted moving few-step minutes within +-5 min whose movement is alike. */
    static Run run(Model md, Minute[] day, int upto) {
        Run R = new Run(); int n = Math.max(0, Math.min(upto, day.length)); R.upto = n;
        R.kcal = new double[day.length]; R.src = new byte[day.length]; R.lost = new boolean[day.length]; Arrays.fill(R.kcal, Double.NaN);
        byte[] s = new byte[1]; double[] nb = new double[2 * NEIGH_MIN + 1];
        for (int i = 0; i < n; i++) {
            Minute m = day[i] == null ? Minute.none() : day[i];
            double med = Double.NaN;
            if (m.n >= MIN_SEC && !m.asleep && !md.trusts(m) && md.p.hrOk) {
                int k = 0;
                for (int j = Math.max(0, i - NEIGH_MIN); j < Math.min(n, i + NEIGH_MIN + 1); j++) {
                    Minute x = day[j]; if (j == i || x == null) continue;
                    if (x.n >= MIN_SEC && !x.asleep && md.trusts(x) && x.hr > md.flex && x.mot >= md.sc.still && cadence(x.steps) < WALK_SPM_COR && Math.abs(x.mot - m.mot) < md.sc.sim)
                        nb[k++] = md.minute(x, Double.NaN, s);
                }
                if (k > 0) med = median(nb, k);
            }
            R.kcal[i] = md.minute(m, med, s); R.src[i] = s[0]; R.lost[i] = lockLost(m); R.base += R.kcal[i];
        }
        return R;
    }

    /** Minutes with no record between asleep minutes are night (SMR); at either end of the day the one known side decides. */
    static void markNightGaps(Minute[] day) {
        int n = day.length, i = 0;
        while (i < n) {
            if (day[i] != null && day[i].n >= MIN_SEC) { i++; continue; }
            int j = i; while (j < n && (day[j] == null || day[j].n < MIN_SEC)) j++;
            Boolean before = i > 0 ? day[i - 1].asleep : null, after = j < n ? day[j].asleep : null;
            boolean night = before != null && after != null ? before && after : before != null ? before : after != null && after;
            for (int k = i; k < j; k++) { if (day[k] == null) day[k] = Minute.none(); day[k].night = night; }
            i = j;
        }
    }

    // ------------------------------------------------------------------ the range
    static final class Band { double p2 = Double.NaN, p10 = Double.NaN, p50 = Double.NaN, p90 = Double.NaN, p97 = Double.NaN; int runs; }

    /** Day totals (with food) over runs draws of the uncertain factors from a fixed seed; flex and the walk factor stay his (energy_model.mc_band). */
    static Band band(Profile p, double flex, double walkCal, Scale sc, Minute[] day, int upto, int runs, long seed) {
        Band b = new Band(); if (runs <= 0) return b;
        Random rnd = new Random(seed); double[] tot = new double[runs];
        for (int k = 0; k < runs; k++) { Q q = draw(rnd, p.rateMed); Model md = new Model(p, flex, q, walkCal, sc); tot[k] = run(md, day, upto).base / (1 - q.tef); }
        b.runs = runs; b.p2 = pct(tot, runs, 2.5); b.p10 = pct(tot, runs, 10); b.p50 = pct(tot, runs, 50); b.p90 = pct(tot, runs, 90); b.p97 = pct(tot, runs, 97.5);
        return b;
    }

    // ------------------------------------------------------------------ small maths (energy_model.pct: linear between order statistics)
    static double pct(double[] v, int n, double q) {
        double[] s = Arrays.copyOf(v, n); Arrays.sort(s);
        double k = (n - 1) * q / 100.0; int f = (int) Math.floor(k), c = Math.min(f + 1, n - 1);
        return s[f] + (s[c] - s[f]) * (k - f);
    }
    static double median(double[] v, int n) {
        double[] s = Arrays.copyOf(v, n); Arrays.sort(s);
        return n % 2 == 1 ? s[n / 2] : 0.5 * (s[n / 2 - 1] + s[n / 2]);
    }

    // ================================================================== the Activity page's view of it
    /** What each minute is on the ring (= the Active ring's lanes): none, moving, still, asleep. */
    static final byte P_NONE = 0, P_MOVE = 1, P_STILL = 2, P_SLEEP = 3;
    static final int BIN_MIN = 10;
    static final int COMPLETE_MIN = 1080;                       // a day with 18 h of records counts for the need and the usual day

    /** One day in: minutes by index after its 04:00 start, how many are worked out, its weekday (Monday 0), whether it is over. */
    static final class DayIn {
        long dayStart; Minute[] mins; int upto; int weekday; boolean finished, today; byte[] part;      // part: the Active ring's states (DotRing.S_*), may be null
    }

    static final class Stretch { int from, to, walkMin, borrowMin, motionMin; }

    /** One day out. */
    static final class Day {
        DayIn in; Run run; int recMin, lostMin, lostWalkMin; double base = Double.NaN, total = Double.NaN, tef = TEF, ungatedTotal = Double.NaN; Band band;
        final double[] partKcal = new double[4]; final int[] partMin = new int[4]; double food;      // by P_* (P_NONE = no record)
        double[] hourKcal = new double[24]; int[] hourMin = new int[24];      // E2: one slot per real hour from 04:00 (23 / 24 / 25 on the clock-change days; day() sizes them)
        double[] binRate; byte[] binPart; boolean[] binLost; int bins;
        double nowRate = Double.NaN; int lastMin = -1;
        final List<Stretch> lost = new ArrayList<>();
        boolean complete() { return in.finished && recMin >= COMPLETE_MIN; }
        boolean has() { return run != null && recMin > 0; }
    }

    /** The class of minute i: the Active ring's state when it has one, else asleep / still / moving from the model. */
    static byte partOf(DayIn d, int i, Minute m, byte src) {
        if (d.part != null && i < d.part.length) {
            byte st = d.part[i];
            if (st == DotRing.S_MOVE) return P_MOVE; if (st == DotRing.S_STILL) return P_STILL; if (st == DotRing.S_SLEEP) return P_SLEEP;
        }
        if (m == null || m.n < MIN_SEC) return P_NONE;
        if (m.asleep) return P_SLEEP;
        return src == S_HR || src == S_STEPS || src == S_BORROW || src == S_MOTION ? P_MOVE : P_STILL;
    }

    static Day day(Model md, DayIn in) {
        Day d = new Day(); d.in = in; d.tef = md.q.tef;
        markNightGaps(in.mins);
        Run r = run(md, in.mins, in.upto); d.run = r;
        int n = r.upto; d.base = r.base; d.total = r.base / (1 - md.q.tef); d.food = d.total - d.base;
        double ug = 0;
        int nh = Math.max(1, ((in.mins == null ? 1440 : in.mins.length) + 59) / 60); d.hourKcal = new double[nh]; d.hourMin = new int[nh];
        for (int i = 0; i < n; i++) {
            Minute m = in.mins[i]; boolean rec = m != null && m.n >= MIN_SEC; if (rec) { d.recMin++; d.lastMin = i; }
            byte pt = partOf(in, i, m, r.src[i]);
            d.partKcal[pt] += r.kcal[i]; d.partMin[pt]++;
            int h = Math.min(nh - 1, i / 60); d.hourKcal[h] += r.kcal[i]; d.hourMin[h]++;      // elapsed hour = clock hour (London and every whole-hour change)
            if (r.lost[i]) { d.lostMin++; if (r.src[i] == S_STEPS) d.lostWalkMin++; }
            double u = m == null ? Double.NaN : md.ungated(m); ug += Double.isNaN(u) ? r.kcal[i] : u;
        }
        d.ungatedTotal = ug / (1 - md.q.tef);
        // 10-minute bins: rate (kcal/h), the commonest of moving / still / asleep (in that order on a tie; none = no record), striped when the lock was lost in half or more
        d.bins = (n + BIN_MIN - 1) / BIN_MIN; d.binRate = new double[d.bins]; d.binPart = new byte[d.bins]; d.binLost = new boolean[d.bins];
        for (int b = 0; b < d.bins; b++) {
            int s = b * BIN_MIN, e = Math.min(n, s + BIN_MIN), cnt = e - s, lost = 0; double kc = 0; int[] c = new int[4];
            for (int i = s; i < e; i++) { kc += r.kcal[i]; c[partOf(in, i, in.mins[i], r.src[i])]++; if (r.lost[i]) lost++; }
            d.binRate[b] = cnt > 0 ? kc * 60.0 / cnt : Double.NaN;
            byte dom = P_NONE; int best = 0; for (byte k = P_MOVE; k <= P_SLEEP; k++) if (c[k] > best) { best = c[k]; dom = k; }
            d.binPart[b] = dom; d.binLost[b] = cnt > 0 && 2 * lost >= cnt;
        }
        // the rate now: the last 15 minutes worked out
        if (n > 0) { int a = Math.max(0, n - 15); double s = 0; for (int i = a; i < n; i++) s += r.kcal[i]; d.nowRate = s * 60.0 / (n - a); }
        // where the lock was lost: runs of lock-lost minutes, joined over gaps of up to 2 minutes
        Stretch cur = null;
        for (int i = 0; i < n; i++) {
            if (!r.lost[i]) continue;
            if (cur == null || i - cur.to > 3) { cur = new Stretch(); cur.from = i; d.lost.add(cur); }
            cur.to = i + 1;
            if (r.src[i] == S_STEPS) cur.walkMin++; else if (r.src[i] == S_BORROW) cur.borrowMin++; else if (r.src[i] == S_MOTION) cur.motionMin++;
        }
        return d;
    }

    // ------------------------------------------------------------------ everything for the card and the detail page
    static final class In {
        Profile p; Scale sc = SHARE; String rhrSrc = ""; long nowTs;
        List<Minute> window = new ArrayList<>();                // the 14-day calibration window (flex HR, walk factor)
        List<DayIn> days = new ArrayList<>();                   // oldest first; the last one is the viewed day
        int runsView = 200, runsOther = 100; long seed = 7L;
    }

    static final class Result {
        Profile p; Scale sc; String rhrSrc = ""; double rmrDay; Model md;
        double flex; double[] flexFit; double walkCal; double[] walkFit;
        Day view; final List<Day> days = new ArrayList<>();
        final List<Day> week = new ArrayList<>();               // up to 7 days ending with the viewed day (null = no records)
        double need = Double.NaN, needLo = Double.NaN, needHi = Double.NaN, needWork = Double.NaN, needRest = Double.NaN; int needDays, needWorkDays, needRestDays;
        double[] usual; int usualDays;                          // per 10-minute bin, kcal/h (NaN = none), the median of his Mon-Fri complete days in the 14 before
        double usualToNow = Double.NaN;                         // the usual day's kcal (with food) over the viewed day's bins that have a usual value (E2: not all of them on a 25-h day)
        double usualViewToNow = Double.NaN; int usualBins;      // E2: the viewed day's kcal (with food) over those same bins, and how many
        double peakHourKcal = Double.NaN; int peakHour = -1;
    }

    static Result compute(In in) {
        Result R = new Result(); R.p = in.p; R.sc = in.sc; R.rhrSrc = in.rhrSrc;
        double[] fx = flexFrom(in.window, in.sc); R.flexFit = fx;
        double flex = fx == null ? Double.NaN : fx[0];
        Model m0 = new Model(in.p, flex, central(), 1.0, in.sc);
        double[] wc = walkCalFrom(m0, in.window); R.walkFit = wc; R.walkCal = wc[0];
        Model md = new Model(in.p, flex, central(), R.walkCal, in.sc); R.md = md; R.flex = md.flex; R.rmrDay = md.rmrDay;
        int nd = in.days.size(); if (nd == 0) return R;
        for (DayIn di : in.days) R.days.add(day(md, di));
        Day v = R.days.get(nd - 1); R.view = v;
        v.band = band(in.p, flex, R.walkCal, in.sc, v.in.mins, v.in.upto, in.runsView, in.seed);
        // the 7 days ending with the viewed day
        for (int k = Math.max(0, nd - 7); k < nd; k++) R.week.add(R.days.get(k).has() ? R.days.get(k) : null);
        // the need: the mean of the last 7 complete days before the viewed one (3 or more)
        List<Day> nd7 = new ArrayList<>();
        for (int k = nd - 2; k >= 0 && nd7.size() < 7; k--) if (R.days.get(k).complete()) nd7.add(R.days.get(k));
        if (nd7.size() >= 3) {
            double s = 0, lo = 0, hi = 0, sw = 0, sr = 0; int nw = 0, nr = 0;
            for (Day d : nd7) {
                if (d.band == null) d.band = band(in.p, flex, R.walkCal, in.sc, d.in.mins, d.in.upto, in.runsOther, in.seed);
                s += d.total; lo += d.band.p2; hi += d.band.p97;
                if (d.in.weekday < 5) { sw += d.total; nw++; } else { sr += d.total; nr++; }
            }
            R.needDays = nd7.size(); R.need = s / nd7.size(); R.needLo = lo / nd7.size(); R.needHi = hi / nd7.size();
            R.needWorkDays = nw; R.needRestDays = nr; if (nw > 0) R.needWork = sw / nw; if (nr > 0) R.needRest = sr / nr;
        }
        for (Day d : R.week) if (d != null && d.band == null) d.band = band(in.p, flex, R.walkCal, in.sc, d.in.mins, d.in.upto, in.runsOther, in.seed);
        // the usual workday: per 10-minute bin, the median rate of his Mon-Fri complete days among the 14 before the viewed one (3 or more)
        List<Day> wk = new ArrayList<>();
        for (int k = Math.max(0, nd - 15); k < nd - 1; k++) { Day d = R.days.get(k); if (d.complete() && d.in.weekday < 5) wk.add(d); }
        R.usualDays = wk.size();
        if (wk.size() >= 3) {
            int nb = 0; for (Day d : wk) nb = Math.max(nb, d.bins);
            R.usual = new double[nb]; double[] tmp = new double[wk.size()];
            for (int b = 0; b < nb; b++) {
                int c = 0; for (Day d : wk) if (b < d.bins && !Double.isNaN(d.binRate[b]) && (b + 1) * BIN_MIN <= d.run.upto) tmp[c++] = d.binRate[b];
                R.usual[b] = c >= 3 ? median(tmp, c) : Double.NaN;
            }
            double s = 0, sv = 0; int cov = 0;
            for (int b = 0; b < v.bins; b++) {
                if (b >= R.usual.length || Double.isNaN(R.usual[b])) continue;              // E2: summed over the bins it has (a 25-h day has 6 more than a usual workday)
                int from = b * BIN_MIN, to = Math.min(v.run.upto, from + BIN_MIN); if (to <= from) continue;
                s += R.usual[b] * (to - from) / 60.0; for (int i = from; i < to; i++) sv += v.run.kcal[i]; cov++;
            }
            if (cov > 0) { R.usualToNow = s / (1 - TEF); R.usualViewToNow = sv / (1 - TEF); R.usualBins = cov; }
        }
        for (int h = 0; h < v.hourKcal.length; h++) if (v.hourMin[h] > 0 && (R.peakHour < 0 || v.hourKcal[h] > R.peakHourKcal)) { R.peakHour = h; R.peakHourKcal = v.hourKcal[h]; }
        return R;
    }

    /** kcal in minutes [from, to) of the viewed day (the work-hours chip; without food). */
    static double kcalBetween(Day d, int from, int to) {
        if (d == null || d.run == null) return Double.NaN;
        double s = 0; int c = 0;
        for (int i = Math.max(0, from); i < Math.min(to, d.run.upto); i++) { s += d.run.kcal[i]; c++; }
        return c == 0 ? Double.NaN : s;
    }
}
