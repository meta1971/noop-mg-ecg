package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026, review fixes E2): clock-change days: no bar past the ring's end (a 25-h day keeps the Active ring's 24-h circle), a day is over at its real end,
//   the usual-day chip compares the bins the usual day has; the bar scale is capped (SCALE_MAX) and skips numbers that are not finite; words: the heart rate is kept at 30 s or more
//   (StressV3.MIN_HR_SEC), the resting rate's spread is said as it is (8 %, never more than 20 % off), and a profile whose heart rate cannot be used says so (HR_OFF).
// FILE VERSION 0.127.0 (9 Dec 2026): NEW (agent E). THE BURN-RATE RING (owner's choice E2, 9 Dec 20:58) and its words, for the Activity page's energy card and its detail page. The Rest circle's
//   layout (LaneRingLayout: StageRingLayout geometry, SphereRing sphere with his beat trace, gap at 12 o'clock, 04:00 right of it, 'now' left of it, clock ticks); no lanes: one RADIAL BAR per
//   10 minutes from the inner lane edge outward, height = kcal per hour (scale circles 200 / 400 kcal/h, numbers at 12 o'clock; the scale grows past 420 only when a bar or the usual line
//   does), colour = what he was doing (the Active ring's lanes: moving CALM, still SAND, asleep SLP; no record PALE, dim), STRIPED where the pulse lock was lost in half or more of it (energy
//   from steps or movement), DOTTED LINE = his usual workday at the same 10 minutes (Mon-Fri median of the 14 days before). Sphere amber, big = kcal so far (with food), lit to so far / need.
//   Every number is an ESTIMATE (EnergyModel); none has ground truth. Pure Java (no Android).

import java.util.Locale;
import java.util.TimeZone;

final class EnergyRing {
    private EnergyRing() {}

    static final int AMBER = 0xFFFF9F45;
    static final int[] PART_COL = { LaneRingLayout.PALE, LaneRingLayout.CALM, LaneRingLayout.SAND, LaneRingLayout.SLP };
    static final String[] PART_NAME = { "No record", "Moving", "Still", "Asleep" };
    static final float NONE_ALPHA = 0.30f;
    static final double SCALE_MIN = 420.0, SCALE_STEP = 200.0, SCALE_MAX = 2020.0;      // E2: never more than 10 scale circles (2,000 kcal/h)
    static final String MED = "Heart rate is blunted by medicine; estimate less certain.";
    static final String NOT_ADVICE = "'Need' = the energy that keeps your weight steady (maintenance), worked out from your own days. It is not advice to eat more or less.";
    static final String HR_OFF = "Heart rate not used: your awake resting rate and maximum heart rate are too close (or the resting rate is outside 35-110 bpm), so moving minutes come from steps and wrist movement.";
    static final String ESTIMATE = "An estimate from the strap's own records; the range is where 95 of 100 runs of its uncertain factors fall. Never checked against a lab measurement on you.";

    static String kcal(double v) { return Double.isNaN(v) ? "—" : String.format(Locale.UK, "%,d", Math.round(v / 10.0) * 10L); }
    static String rate(double v) { return Double.isNaN(v) ? "—" : String.format(Locale.UK, "%,d", Math.round(v / 10.0) * 10L); }
    static String clock(long dayStart, int minAfter, TimeZone tz) { return StageRingLayout.clock(dayStart + 60L * minAfter, tz); }

    /** E2: the day's real end (its minutes: 1,380 / 1,440 / 1,500 on the clock-change days). */
    static long dayEnd(EnergyModel.Day d) { return d.in.dayStart + 60L * (d.in.mins != null && d.in.mins.length > 0 ? d.in.mins.length : 1440); }
    /** E2: the day is over at its real end (not 24 h after its start). */
    static boolean whole(EnergyModel.Day d, long nowTs) { return nowTs >= dayEnd(d); }
    /** The ring's end on the axis: now, clamped to 24 h from 04:00 as LaneRingLayout.active (the Active ring above it); a finished day = the whole circle. */
    static long axisEnd(EnergyModel.Day d, long nowTs) { long ds = d.in.dayStart; return whole(d, nowTs) ? ds + 86400L : Math.min(Math.max(nowTs, ds + 60L), ds + 86400L); }

    /** The burn-rate ring of the viewed day. */
    static LaneRingLayout.Model model(EnergyModel.Result R, long nowTs, TimeZone tz) {
        LaneRingLayout.Model m = new LaneRingLayout.Model(); m.tz = tz == null ? TimeZone.getDefault() : tz;
        EnergyModel.Day d = R.view; long ds = d.in.dayStart; boolean whole = whole(d, nowTs);
        m.name = "Energy"; m.a0 = ds; m.a1 = axisEnd(d, nowTs); m.clock = true; m.t0 = StageRingLayout.clock(ds, m.tz); m.t1 = whole ? m.t0 : "now";
        m.lanes = new LaneRingLayout.Lane[0]; m.steps = false;
        int axisBins = (int) Math.min(Integer.MAX_VALUE, (((long) m.a1 - ds) / 60L + EnergyModel.BIN_MIN - 1) / EnergyModel.BIN_MIN);
        double top = 0;
        for (int b = 0; b < d.bins; b++) if (finite(d.binRate[b])) top = Math.max(top, d.binRate[b]);
        if (R.usual != null) for (int b = 0; b < Math.min(axisBins, R.usual.length); b++) if (finite(R.usual[b])) top = Math.max(top, R.usual[b]);
        m.barMax = Math.min(SCALE_MAX, top <= SCALE_MIN ? SCALE_MIN : Math.ceil(top / SCALE_STEP) * SCALE_STEP + 20.0);      // E2: capped (a taller bar is drawn to the edge)
        int nt = (int) Math.floor((m.barMax - 1.0) / SCALE_STEP); m.barTicks = new double[nt]; for (int k = 0; k < nt; k++) m.barTicks[k] = SCALE_STEP * (k + 1);
        int upto = d.run == null ? 0 : d.run.upto;
        for (int b = 0; b < d.bins; b++) {
            if (!finite(d.binRate[b])) continue;
            long s = ds + 60L * b * EnergyModel.BIN_MIN, e = ds + 60L * Math.min((b + 1) * EnergyModel.BIN_MIN, upto);
            if (s >= (long) m.a1) continue;                                                // E2: the 25th hour of a clock-change day is past the 24-h circle (no sliver at its end)
            byte pt = d.binPart[b];
            m.bars.add(new LaneRingLayout.Bar(s, Math.min(e, (long) m.a1), d.binRate[b], PART_COL[pt], !d.binLost[b], pt == EnergyModel.P_NONE ? NONE_ALPHA : Float.NaN));
        }
        if (R.usual != null)
            for (int b = 0; b < Math.min(axisBins, R.usual.length); b++) {
                if (!finite(R.usual[b])) continue;
                long s = ds + 60L * b * EnergyModel.BIN_MIN, e = Math.min(ds + 60L * (b + 1) * EnergyModel.BIN_MIN, (long) m.a1);
                if (e > s) m.usual.add(new LaneRingLayout.Bar(s, e, R.usual[b], 0, true));
            }
        m.col = AMBER; m.big = kcal(d.total); m.label = whole ? "KCAL THAT DAY" : "KCAL SO FAR";
        m.frac = !Double.isNaN(R.need) && R.need > 0 && !Double.isNaN(d.total) ? (float) Math.max(0.0, Math.min(1.0, d.total / R.need)) : 0f;
        m.sub = sphereSub(R, nowTs, tz);
        m.legend = legend(R, whole);
        m.desc = "Energy " + (whole ? "that day " : "so far today ") + kcal(d.total) + " kilocalories, an estimate" + (Double.isNaN(R.need) ? "." : ", of a daily need of about " + kcal(R.need) + ".");
        return m;
    }

    static boolean finite(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    static String sphereSub(EnergyModel.Result R, long nowTs, TimeZone tz) {
        EnergyModel.Day d = R.view; long ds = d.in.dayStart;
        if (whole(d, nowTs)) return d.band == null || Double.isNaN(d.band.p2) ? "" : "range " + kcal(d.band.p2) + "–" + kcal(d.band.p97);
        if (d.lastMin < 0) return "no record yet";
        long last = ds + 60L * (d.lastMin + 1);
        if (nowTs - last > 20 * 60L) return "to " + StageRingLayout.clock(last, tz) + " (last record)";
        return "now about " + rate(d.nowRate) + " kcal/h";
    }

    static String legend(EnergyModel.Result R, boolean whole) {
        return "From 04:00, just right of 12 o'clock, clockwise " + (whole ? "round the whole day" : "to now") + "; the ticks are clock hours. One bar per 10 minutes: height = kcal per hour "
                + "(a faint circle every 200), colour = what you were doing (the Active ring's lanes: moving green-teal, still rust, asleep violet; grey = no record, filled in). "
                + "Striped: in half or more of it the pulse lock was lost (or the heart rate sat on the step rhythm), so that energy comes from your steps or movement, not your heart rate. Dotted line: your usual workday at the same time "
                + "(the median of your Monday to Friday days of the last 14). Sphere: kcal " + (whole ? "that day" : "so far") + " with food (digestion) added, lit to the share of your daily need. "
                + (R.p != null && R.p.rateMed ? MED + " " : "") + (R.p != null && !R.p.hrOk ? HR_OFF + " " : "") + ESTIMATE;
    }

    // ------------------------------------------------------------------ the four chips under the ring: {name, value, second line, colour}
    static String[][] chips(EnergyModel.Result R, long nowTs, TimeZone tz, int workFrom, int workTo) {
        EnergyModel.Day d = R.view; long ds = d.in.dayStart; String[][] c = new String[4][];
        c[0] = R.peakHour < 0 ? new String[] { "Peak hour", "—", "no hour yet", colOf(LaneRingLayout.CALM) }
                : new String[] { "Peak hour", kcal(R.peakHourKcal) + " kcal", clock(ds, R.peakHour * 60, tz) + "–" + clock(ds, R.peakHour * 60 + 60, tz), colOf(LaneRingLayout.CALM) };
        if (workFrom >= 0 && workTo > workFrom) {
            double w = EnergyModel.kcalBetween(d, workFrom, workTo); int n = Math.max(0, Math.min(workTo, d.run == null ? 0 : d.run.upto) - workFrom);
            c[1] = new String[] { "Work hours", Double.isNaN(w) ? "—" : kcal(w) + " kcal", clock(ds, workFrom, tz) + "–" + clock(ds, workTo, tz) + " · " + n + " min", colOf(LaneRingLayout.SAND) };
        } else c[1] = new String[] { "Moving", kcal(d.partKcal[EnergyModel.P_MOVE]) + " kcal", d.partMin[EnergyModel.P_MOVE] + " min", colOf(LaneRingLayout.CALM) };
        boolean whole = whole(d, nowTs);
        if (R.usual == null) c[2] = new String[] { "Usual day", "—", "needs 3 workdays with 18 h of records; " + R.usualDays + " so far", colOf(LaneRingLayout.INK) };
        else if (Double.isNaN(R.usualToNow)) c[2] = new String[] { "Usual day", "—", "no usual value for these hours yet", colOf(LaneRingLayout.INK) };
        else c[2] = new String[] { whole ? "Usual day" : "Usual day to now", kcal(R.usualToNow) + " kcal", "Mon–Fri, " + R.usualDays + " days · " + (whole ? "that day " : "today ")
                + String.format(Locale.UK, "%+d %%", Math.round(100.0 * (R.usualViewToNow / R.usualToNow - 1.0))), colOf(LaneRingLayout.INK) };      // E2: the same bins on both sides
        c[3] = new String[] { "Lock lost", d.lostMin + " min", d.lostMin == 0 ? "heart rate used throughout" : "striped · " + d.lostWalkMin + " min walking, from steps", colOf(LaneRingLayout.HOT) };
        return c;
    }
    static String colOf(int col) { return String.valueOf(col); }

    // ------------------------------------------------------------------ the detail page's words
    /** {name, kcal, minutes, colour} for moving, still, asleep, no record, food. */
    static String[][] parts(EnergyModel.Day d) {
        int[] order = { EnergyModel.P_MOVE, EnergyModel.P_STILL, EnergyModel.P_SLEEP, EnergyModel.P_NONE };
        String[][] out = new String[5][];
        for (int k = 0; k < 4; k++) { int p = order[k]; out[k] = new String[] { PART_NAME[p], kcal(d.partKcal[p]), d.partMin[p] + " min", String.valueOf(PART_COL[p]) }; }
        out[4] = new String[] { "Food (digestion)", kcal(d.food), "about " + Math.round(100 * d.tef) + " % of the day", String.valueOf(LaneRingLayout.MID) };
        return out;
    }

    static String needText(EnergyModel.Result R) {
        if (Double.isNaN(R.need)) return "Your daily need is worked out from 3 or more finished days with 18 hours of records in the last 14; so far " + R.needDays + ". " + NOT_ADVICE;
        StringBuilder s = new StringBuilder(String.format(Locale.UK, "About %s kcal a day (range %s–%s), the mean of your last %d finished days with 18 hours of records.",
                kcal(R.need), kcal(R.needLo), kcal(R.needHi), R.needDays));
        if (R.needWorkDays > 0 && R.needRestDays > 0) s.append(String.format(Locale.UK, " Workdays %s (%d), other days %s (%d).", kcal(R.needWork), R.needWorkDays, kcal(R.needRest), R.needRestDays));
        if (R.rmrDay > 0) s.append(String.format(Locale.UK, " That is %.2f times your resting rate (%s kcal a day).", R.need / R.rmrDay, kcal(R.rmrDay)));
        return s.append(" ").append(NOT_ADVICE).toString();
    }

    static String lockText(EnergyModel.Day d, TimeZone tz) {
        if (d.lostMin == 0) return "The pulse lock held in every awake minute with a record, so the heart rate was used throughout.";
        StringBuilder s = new StringBuilder(String.format(Locale.UK, "Lost, or the heart rate sat on the step rhythm, in %d awake minutes (%d of them walking). There the wrist heart rate is not used; "
                + "the energy comes from your steps, from the minutes around it, or from wrist movement.", d.lostMin, d.lostWalkMin));
        double extra = d.ungatedTotal - d.total;
        if (!Double.isNaN(extra) && Math.abs(extra) >= 5) s.append(String.format(Locale.UK, " Taking the wrist heart rate at face value there would have %s %s kcal (%+.0f %%).",
                extra > 0 ? "added" : "taken off", kcal(Math.abs(extra)), 100.0 * extra / d.total));
        return s.toString();
    }

    /** One line per stretch where the lock was lost: 'HH:MM-HH:MM  12 min  from steps 9, nearby 2, movement 1'. */
    static String[] lockStretches(EnergyModel.Day d, TimeZone tz, int max) {
        int n = Math.min(max, d.lost.size()); String[] out = new String[n];
        for (int k = 0; k < n; k++) {
            EnergyModel.Stretch x = d.lost.get(d.lost.size() - 1 - k);
            StringBuilder b = new StringBuilder(clock(d.in.dayStart, x.from, tz) + "–" + clock(d.in.dayStart, x.to, tz) + "   " + (x.to - x.from) + " min");
            String sep = "   ";
            if (x.walkMin > 0) { b.append(sep).append("from steps ").append(x.walkMin); sep = ", "; }
            if (x.borrowMin > 0) { b.append(sep).append("from nearby minutes ").append(x.borrowMin); sep = ", "; }
            if (x.motionMin > 0) { b.append(sep).append("from movement ").append(x.motionMin); }
            out[k] = b.toString();
        }
        return out;
    }

    /** How it is worked out, with his own numbers. */
    static String how(EnergyModel.Result R) {
        EnergyModel.Profile p = R.p; StringBuilder s = new StringBuilder();
        s.append(String.format(Locale.UK, "Resting rate (Mifflin-St Jeor 1990): 10 x %.1f kg + 6.25 x %.0f cm - 5 x %.1f years %s = %,.0f kcal a day (about +-10 %% for most people). "
                + "Asleep: 0.95 x that. Awake and still%s: 1.15 x that. ", p.weightKg, p.heightCm, p.age, p.male ? "+ 5" : "- 161", R.rmrDay,
                p.hrOk ? String.format(Locale.UK, ", or a heart rate at or under %.0f bpm", R.flex) : ""));
        if (!p.hrOk) s.append(HR_OFF).append(String.format(Locale.UK, " (Awake resting rate %.0f, maximum %.0f.) ", p.rhrAwake, p.hrMax));
        else s.append(R.flexFit == null ? String.format(Locale.UK, "That line (flex heart rate) is your awake resting rate %.0f + 15 until 60 still and 60 moving minutes with a trusted heart rate are logged. ", p.rhrAwake)
                : String.format(Locale.UK, "That line (flex heart rate) is the mean of the 90th percentile of your still awake minutes (%.0f bpm) and the 10th percentile of your moving minutes (%.0f bpm), "
                + "%,d and %,d minutes with a trusted heart rate over the last 14 days. ", R.flexFit[1], R.flexFit[2], (int) R.flexFit[3], (int) R.flexFit[4]));
        if (p.hrOk) s.append(String.format(Locale.UK, "Above it, while moving with a trusted heart rate: the mean of Keytel 2005 (heart rate, weight, age, VO2 max) and the heart-rate-reserve line (Swain 1997), "
                + "never under awake rest. VO2 max %.1f ml/kg/min (%s); maximum heart rate %.0f; awake resting heart rate %.0f (%s). ", p.vo2max,
                p.vo2Est ? String.format(Locale.UK, "estimated from heart rate as on Healthspan, %.1f-%.1f", p.vo2Lo, p.vo2Hi) : "your saved value", p.hrMax, p.rhrAwake, R.rhrSrc));
        if (p.hrOk) s.append(String.format(Locale.UK, "A heart rate is trusted with %d seconds or more of it in the minute (the app keeps a minute's heart rate only then), the pulse lock lost in under 20 %% of the seconds, "
                + "and the rate not sitting within 8 bpm of a step cadence of 90 or more. ", StressV3.MIN_HR_SEC));
        s.append(String.format(Locale.UK, "Pulse lock lost while walking: the ACSM walking equation from your corrected cadence x a step of %.2f m (0.415 x height), times your own walk factor %.2f "
                + "(%s). Lost with few steps: the median of trusted moving minutes within 5 minutes, else 1.5 / 2.5 / 3.5 METs above rest by wrist movement, never under awake rest. ", p.stepLenM, R.walkCal,
                R.walkFit != null && R.walkFit[1] >= EnergyModel.WALK_MIN_N ? String.format(Locale.UK, "your heart-rate energy over your step energy, median of %,d trusted walking minutes", (int) R.walkFit[1])
                        : String.format(Locale.UK, "1 until 30 trusted walking minutes are logged; %d so far", R.walkFit == null ? 0 : (int) R.walkFit[1])));
        s.append(String.format(Locale.UK, "Wrist movement is the %s of each minute%s (still under %.2f, clearly moving from %.2f, hard from %.2f: design values). ", R.sc.name,
                R.sc == EnergyModel.SHARE ? ", as the stress screen keeps it" : "", R.sc.still, R.sc.clear, R.sc.hard));
        s.append("No record in a minute: 1.2 x the resting rate awake, 0.95 x inside the night. Food (digestion): the day's sum divided by 0.9 (5 to 15 %). ");
        EnergyModel.Band b = R.view == null ? null : R.view.band;
        if (b != null && b.runs > 0) s.append(String.format(Locale.UK, "Range: %d runs with every factor above drawn within its own range (the resting rate spread by 8 %% either way and never more than 20 %% off, VO2 max, the formula mix, heart rate +-4, "
                + "the flex line +-5, the step length +-10 %%, food 5-15 %%); 95 of 100 fall in %s–%s. ", b.runs, kcal(b.p2), kcal(b.p97)));
        if (p.rateMed) s.append(MED).append(" The heart-rate part of the range is widened (1.0 to 1.3 times). ");
        s.append("Consumer wrist energy figures are often 27 to 93 % off for a single activity (Shcherbina 2017); a whole day from heart rate is often within 10 to 20 % for one person. ");
        return s.append(ESTIMATE).toString();
    }
}
