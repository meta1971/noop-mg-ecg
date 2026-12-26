package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) what the five light pages show, as one JSON object per page. Pure Java (no Android; tested in Light151Test); LightBuild reads the phone and calls this off the UI thread.
//
// RULE: a number on a light page is the number the app already shows. The source of each is named beside it below. Nothing is stored, no score is worked out here, nothing leaves the phone.
//
// EVERY PAGE:  v 1 | page | ok true/false | title small line | head headline (a rule below) | miss (ok false: one calm sentence) | foot | sheet [[word, sentence]...] behind the "i"
// TIME:        m0 minutes after local midnight of slot 0 | step 5 (minutes a slot) | dst [slot, minutes] only when the clocks change inside
// today:       hr[] bpm a slot, null = no record (TodayModel.Day.hrT / hrV: the 5-minute medians of the 24-hour graph) | us[] your usual still heart rate at that clock hour, few[] 1 = from under 5 days
//              (DailySphere.In.usualHr / usualHrDays, the Recovery sphere's) | dim[] 1 = moving or no pulse lock (StressV3.Minute) | st[] steps, per steps a spark | wake slot of getting up (Night.endTs)
//              aT / bT the two end labels | big, bigLab (Day.recovery as the ring prints it) | rows [{n, v, u, has}] (DailyViews.monitor = KEY STATISTICS; Asleep = the Rest page) | beat[] the
//              average beat of the newest reading (EcgBoard.Lite.avg) or null | start 1 = the Start ECG button | turn the sheet's heading
// night:       hr[], rv[] ms (SleepNight.Series, the Rest page's night chart) | us[], usRv, null without a usual | mv[] % of seconds the wrist moved (StressV3.Minute.mot) | st[] stage word and sway[]
//              -1 deep, 1 REM (the Rest ring's blocks) | up [[from, to] slots] awake 5 minutes or more | big, bigSub (Night.rmssd against KEY STATISTICS' usual) | end the last label
// recovery:    hr[], hv[], us[], usv, dim[] as night | big, sub, swing (the ordinary night-to-night change of the score: TrendChange.trust) | bpm | rows [[name, value, unit, words, colour]]
// ecg:         uv[] the strip every 8 ms in uV, null = no signal (EcgR16Analyzer.stripQuiet) | rows [[start ms, gap ms, early 0/1, sooner by ms, R uV, next R uV]] (Result.rrMs / rrTimeS; early =
//              EarlyType's CHECKED beats only) | mid the middle gap | hr, hrU (the report's figure) | word (the report's rhythm word) | head (RhythmStatement's own headline or the early-beat count)
// trends:      weeks[] labels, oldest first | marks [[week, month]] | ser [{n, ecg, wk[{t, y, lim, out}|null], b[[..]|null]}]: each week judged by TrendChange.compare, the newest = WHAT CHANGED's
//              short term; y = the shift, lim = the edge (y beyond lim = TrendChange says it changed), b = the 30 days before on the same scale

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class LightData {
    private LightData() {}

    static final int TODAY = 0, NIGHT = 1, RECOVERY = 2, ECG = 3, TRENDS = 4;
    static final String[] PAGE = { "today", "night", "recovery", "ecg", "trends" };
    static final long SLOT = 300L;
    static final int MIN_SLOTS = 12;                 // an hour of day, an hour of night: less is not drawn
    static final int SWING = 15;                     // points the recovery score moves from one ordinary night to the next: the figure TrendChange.trust("Recovery") prints
    static final int WEEKS = 12;

    // ------------------------------------------------------------------ a small JSON writer (org.json is a stub off the phone); '<' escaped so the text can sit inside a script tag
    static final class J {
        final StringBuilder b = new StringBuilder("{");
        private void k(String k) { if (b.length() > 1) b.append(','); q(b, k); b.append(':'); }
        J s(String k, String v) { k(k); if (v == null) b.append("null"); else q(b, v); return this; }
        J n(String k, double v) { k(k); num(b, v, 3); return this; }
        J raw(String k, String json) { k(k); b.append(json == null ? "null" : json); return this; }
        J a(String k, double[] v, int dec) { k(k); if (v == null) { b.append("null"); return this; } b.append('['); for (int i = 0; i < v.length; i++) { if (i > 0) b.append(','); num(b, v[i], dec); } b.append(']'); return this; }
        J a(String k, String[] v) { k(k); b.append('['); for (int i = 0; i < v.length; i++) { if (i > 0) b.append(','); q(b, v[i]); } b.append(']'); return this; }
        J sheet(String[][] r) { k("sheet"); b.append('['); boolean f = true; for (String[] x : r) { if (x == null) continue; if (!f) b.append(','); f = false; b.append('['); q(b, x[0]); b.append(','); q(b, x[1]); b.append(']'); } b.append(']'); return this; }
        String end() { return b.append('}').toString(); }
    }
    static void q(StringBuilder b, String s) {
        b.append('"');
        for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c == '"' || c == '\\') b.append('\\').append(c); else if (c < 32 || c == '<' || c == '\u2028' || c == '\u2029') b.append(String.format(Locale.US, "\\u%04x", (int) c)); else b.append(c); }
        b.append('"');
    }
    static void num(StringBuilder b, double v, int dec) {
        if (Double.isNaN(v) || Double.isInfinite(v)) { b.append("null"); return; }
        double f = Math.pow(10, dec); long r = Math.round(v * f);
        if (dec == 0 || r % (long) f == 0) b.append((long) (r / f)); else b.append(r / f);
    }
    private static J page(int p, String title) { return page(PAGE[p], title); }
    private static J page(String id, String title) { return new J().n("v", 1).s("page", id).s("title", title); }
    static String miss(int p, String title, String head, String why) { return miss(PAGE[p], title, head, why); }
    static String miss(String id, String title, String head, String why) { return page(id, title).raw("ok", "false").s("head", head).s("miss", why).end(); }

    // ------------------------------------------------------------------ time
    private static String fmt(long t, TimeZone tz, String f) { java.text.SimpleDateFormat s = new java.text.SimpleDateFormat(f, Locale.UK); s.setTimeZone(tz); return s.format(new java.util.Date(t * 1000L)); }
    static int minuteOf(long t, TimeZone tz) { GregorianCalendar c = new GregorianCalendar(tz); c.setTimeInMillis(t * 1000L); return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE); }
    /** m0, step and, when the clocks change between slot 0 and slot n - 1, the slot and the minutes. */
    private static void clock(J j, long t0, int n, TimeZone tz) {
        j.n("m0", minuteOf(t0, tz)).n("step", SLOT / 60);
        int o0 = tz.getOffset(t0 * 1000L);
        for (int k = 1; k < n; k++) { int o = tz.getOffset((t0 + k * SLOT) * 1000L); if (o != o0) { j.raw("dst", "[" + k + "," + (o - o0) / 60000 + "]"); return; } }
    }

    // ------------------------------------------------------------------ the usual, in the app's words
    /** Where a value sits in the pale band: -1 .. 1 inside it, beyond it one more for every half band width (UsualRule.over), held at 2.6. */
    static double place(double now, double lo, double hi, double minWidth, int n) {
        UsualRule.Band b = new UsualRule.Band(); b.n = n; b.enough = n >= UsualRule.MIN_N && !Double.isNaN(lo) && !Double.isNaN(hi); b.p25 = lo; b.med = (lo + hi) / 2; b.p75 = hi;
        double o = UsualRule.over(now, b, minWidth); if (Double.isNaN(o)) return Double.NaN;
        double u = o == 0 ? (hi > lo ? (now - (lo + hi) / 2) / ((hi - lo) / 2) : 0) : o > 0 ? 1 + 2 * o : -1 + 2 * o;
        return Math.max(-2.6, Math.min(2.6, u));
    }
    /** The short tier: 'within usual', 'a little lower', 'clearly higher' (UsualRule.words without 'than usual'). */
    static String tier(int level, boolean has) { return !has ? "no usual yet" : level == 0 ? "within usual" : UsualRule.words(level).replace(" than usual", ""); }

    /** One figure of last night against its usual, as KEY STATISTICS (DailyViews.monitor) and the Rest page (UxLogic.nightRange) judge it. */
    static final class Fig { String name, val = "\u2013", unit = ""; double u = Double.NaN, over = Double.NaN, lo = Double.NaN, hi = Double.NaN, med = Double.NaN; int level, n; boolean has; }
    static Fig fig(DailyViews.Metric m, String name) {
        Fig f = new Fig(); f.name = name; f.unit = m.unit; f.n = m.n;
        if (Double.isNaN(m.now)) return f;
        f.val = String.format(Locale.UK, "%." + m.dec + "f", m.now);
        f.u = place(m.now, m.lo, m.hi, m.minWidth, m.n); f.has = !Double.isNaN(f.u); f.lo = m.lo; f.hi = m.hi; f.med = m.med;
        if (f.has) { f.level = UsualRule.level(m.now, m.band(), m.dec, m.minWidth); f.over = UsualRule.over(m.now, m.band(), m.minWidth); }
        return f;
    }
    /** Resting heart, skin, HRV, breathing, time asleep of the latest night (the order of the picture). Null without a night. */
    static Fig[] figs(HealthModel.Data d) {
        if (d == null || d.day == null || d.day.night == null) return null;
        List<DailyViews.Metric> m = DailyViews.monitor(d); SleepNight.Night n = d.day.night;
        Fig r = fig(m.get(0), "Resting"), h = fig(m.get(1), "HRV"), b = fig(m.get(2), "Breaths"), s = fig(m.get(4), "Skin");
        if (!Double.isNaN(m.get(4).now)) s.val += "\u00b0";
        Fig a = new Fig(); a.name = "Asleep";
        if (!Double.isNaN(n.tstH)) {
            a.val = HealthModel.hm(n.tstH);
            List<TodayModel.NightStat> all = Trends.allNights(d); int k = -1; for (int i = all.size() - 1; i >= 0; i--) if (Math.abs(all.get(i).bed - n.bedTs) < 3600L) { k = i; break; }
            UxLogic.Range g = UxLogic.nightRange(all, k, 0, n.tstH); a.n = g.n;
            if (g.tiered) { double fl = UsualRule.floor(UsualRule.SLEEP, Double.NaN); a.u = place(n.tstH, g.lo, g.hi, fl, g.n); a.has = !Double.isNaN(a.u); a.level = g.level; a.lo = g.lo; a.hi = g.hi; a.med = g.med;
                UsualRule.Band q = new UsualRule.Band(); q.enough = true; q.n = g.n; q.p25 = g.lo; q.p75 = g.hi; q.med = g.med; a.over = UsualRule.over(n.tstH, q, fl); }
        }
        return new Fig[] { r, s, h, b, a };
    }

    // ------------------------------------------------------------------ TODAY
    /** The headline: the figure furthest beyond its usual when any is clearly out; how many when more than one is; else within / close to your usual. */
    static String todayHead(Fig[] f) {
        if (f == null) return "Your day so far";
        String[] w = { "Resting heart", "Skin", "HRV", "Breathing", "Sleep" };
        int has = 0, little = 0, clear = 0, big = -1;
        for (int i = 0; i < f.length; i++) { if (!f[i].has) continue; has++; int l = Math.abs(f[i].level); if (l == 1) little++; if (l == 2) { clear++; if (big < 0 || Math.abs(f[i].over) > Math.abs(f[big].over)) big = i; } }
        if (has == 0) return "Your night and day so far";
        if (clear == 1) return w[big] + " clearly " + (f[big].level > 0 ? "above" : "below") + " usual";
        if (clear > 1) return clear + " of " + has + " clearly off your usual";
        return little == 0 ? "Last night within your usual" : "Last night close to your usual";
    }

    static String today(HealthModel.Data d, DailySphere.In use, float[] beat, boolean start, TimeZone tz) {
        TodayModel.Day y = d == null ? null : d.day;
        if (y == null || y.newestTs <= 0 || y.hrT == null || y.hrT.length == 0) return miss(TODAY, "Today", "Nothing logged yet", "No heart rate from the last 24 hours is on the phone. Wear the strap with the day logger on; the picture fills in after the next history pull.");
        String title = fmt(y.newestTs, tz, "EEEE d MMMM");
        SleepNight.Night n = y.night != null && y.night.endTs > y.newestTs - 86400L ? y.night : null;
        long from = n != null ? n.bedTs - 150L : TodayModel.dayStartOf(y.newestTs);
        int i0 = 0; while (i0 < y.hrT.length && y.hrT[i0] < from) i0++;
        int last = y.hrT.length - 1;
        if (i0 > last) return miss(TODAY, title, "Your day has just begun", "There is not an hour of heart rate since " + fmt(from, tz, "HH:mm") + " yet. The picture fills in as the strap's history comes in.");
        long t0 = y.hrT[i0]; int N = (int) ((y.hrT[last] - t0) / SLOT) + 1;
        if (N < MIN_SLOTS) return miss(TODAY, title, "Your day has just begun", "There is not an hour of heart rate since " + fmt(t0, tz, "HH:mm") + " yet. The picture fills in as the strap's history comes in.");
        double[] hr = DailySphere.nan(N), us = DailySphere.nan(N), few = new double[N], dim = new double[N], st = new double[N]; int have = 0, usDays = 99; boolean anyUs = false, anyFew = false;
        for (int i = i0; i <= last && i < y.hrV.length; i++) { int k = (int) ((y.hrT[i] - t0) / SLOT); if (k >= 0 && k < N && !Float.isNaN(y.hrV[i])) { if (Double.isNaN(hr[k])) have++; hr[k] = y.hrV[i]; } }
        if (have < MIN_SLOTS) return miss(TODAY, title, "Your day has just begun", "There is less than an hour of heart rate to draw. The picture fills in as the strap's history comes in.");
        for (int k = 0; k < N; k++) { int ch = DailySphere.clockHour(t0 + k * SLOT, tz); if (use != null && !Double.isNaN(use.usualHr[ch])) { us[k] = use.usualHr[ch]; anyUs = true; usDays = Math.min(usDays, use.usualHrDays[ch]); if (use.usualHrDays[ch] < DailySphere.HEART_USUAL_DAYS) { few[k] = 1; anyFew = true; } } }
        long steps = 0;
        if (d.stress3 != null) {
            int[] c = new int[N], bad = new int[N];
            for (StressV3.Minute m : d.stress3.all) { int k = (int) Math.floorDiv(m.t + 30 - (t0 - 150L), SLOT); if (k < 0 || k >= N) continue; c[k]++; st[k] += m.steps; steps += m.steps; if (m.steps > 20 || (!Float.isNaN(m.lostPct) && m.lostPct > StressV3.LOST_UNSURE_PCT)) bad[k]++; }
            for (int k = 0; k < N; k++) if (c[k] > 0 && 2 * bad[k] >= c[k]) dim[k] = 1;
        }
        int per = 4; while (steps / per > 3000) per += 2;
        int wake = 0; if (n != null) while (wake < N && t0 + wake * SLOT < n.endTs) wake++;
        Fig[] f = n == null ? null : figs(d);
        StringBuilder rows = new StringBuilder("["); int un = 0;
        if (f != null) for (Fig x : f) { if (rows.length() > 1) rows.append(','); rows.append(new J().s("n", x.name).s("v", x.val).n("u", x.has ? x.u : 0).n("has", x.has ? 1 : 0).end()); un = Math.max(un, x.n); }
        rows.append(']');
        boolean rec = !Double.isNaN(y.recovery);
        double[] bt = null; if (beat != null && beat.length > 20) { bt = new double[beat.length]; for (int i = 0; i < bt.length; i++) bt[i] = beat[i] * 1000.0; }
        J j = page(TODAY, title).raw("ok", "true").s("head", todayHead(f)); clock(j, t0, N, tz);
        j.a("hr", hr, 1).a("us", us, 1).a("few", few, 0).a("dim", dim, 0).a("st", st, 0).n("per", per).n("wake", wake);
        j.s("aT", fmt(n != null && n.bedTs >= t0 - 450L ? n.bedTs : t0, tz, "HH:mm")).s("bT", fmt(y.newestTs, tz, "HH:mm"));
        j.s("big", rec ? String.valueOf(Math.round(y.recovery)) : "\u2013").s("bigLab", rec ? "Recovery" : "not scored yet").raw("rows", rows.toString()).a("beat", bt, 0).n("start", start ? 1 : 0);
        j.s("turn", n != null ? "One turn is bed to now" : "One turn is your day so far").s("foot", "Your numbers, " + fmt(n != null && n.bedTs >= t0 - 450L ? n.bedTs : t0, tz, "d MMM HH:mm") + " to " + fmt(y.newestTs, tz, "d MMM HH:mm"));
        j.sheet(new String[][] {
            { "Rays", "Your heart rate every 5 minutes from the strap, clockwise from the top. Longer is faster. " + (n != null ? "Violet is the night, gold is after you got up." : "No night is on the phone for today, so it starts with the day.") + " Dimmer: you were moving or the strap had lost the pulse, so the rate is less certain. A gap is a gap in the record." },
            anyUs ? new String[] { "White line", "Your usual at each hour of the clock: the middle still heart rate of the days before, up to 14." + (anyFew ? " Broken where it rests on fewer than " + DailySphere.HEART_USUAL_DAYS + " days." : "") } : new String[] { "Usual", "Not enough days yet to draw your usual by the hour." },
            { "Sparks", steps > 0 ? "One for about each " + per + " steps the strap counted." : "One for every few steps; none were counted here." },
            { "Dust", "One grain for about every 10 heartbeats." },
            f == null ? null : new String[] { "Small spheres", (un >= UsualRule.MIN_N ? "Last night's figures, as in KEY STATISTICS. The pale band is your usual: the middle half of your last " + un + " nights within 30 days. Further from the band is bigger and brighter." : "Last night's figures. Your usual needs " + UsualRule.MIN_N + " earlier nights.") },
            { "Keep in mind", "One night off your usual does not show that anything has changed." } });
        return j.end();
    }

    // ------------------------------------------------------------------ the night in 5-minute slots (NIGHT and RECOVERY)
    static final class Slots {
        int n; long t0; double[] hr, rv, mv, us; int[] stage; int rvN, usN; boolean anyMv; double hourDays = 99;
    }
    /** The night chart's own minutes (SleepNight.Series: heart rate a minute, RMSSD in its 5-minute windows, whose grid starts 20 minutes before bed) cut into 5-minute slots from bed. Null when there is under an hour. */
    static Slots slots(HealthModel.Data d, SleepNight.Series s, DailySphere.In use, TimeZone tz) {
        if (d == null || d.day == null || d.day.night == null || s == null || s.n <= 0) return null;
        SleepNight.Night n = d.day.night; int off = (int) ((n.bedTs / 60L * 60L - s.t0) / 60L); off = Math.max(0, off / 5 * 5);
        Slots o = new Slots(); o.t0 = s.t0 + off * 60L; o.n = (int) Math.min(240, (n.endTs - o.t0 + SLOT - 1) / SLOT); if (o.n < MIN_SLOTS) return null;
        o.hr = DailySphere.nan(o.n); o.rv = DailySphere.nan(o.n); o.mv = new double[o.n]; o.us = DailySphere.nan(o.n); o.stage = new int[o.n]; int hrN = 0;
        List<StageRingLayout.Block> bl = blocks(d);
        double[] mv = new double[o.n]; int[] mc = new int[o.n];
        if (d.stress3 != null) for (StressV3.Minute m : d.stress3.all) { int k = (int) Math.floorDiv(m.t + 30 - o.t0, SLOT); if (k >= 0 && k < o.n && !Float.isNaN(m.mot)) { mv[k] += 100.0 * m.mot; mc[k]++; o.anyMv = true; } }
        for (int k = 0; k < o.n; k++) {
            double[] v = new double[5]; int c = 0; for (int q = 0; q < 5; q++) { int i = off + 5 * k + q; if (i < s.n && !Float.isNaN(s.hr[i])) v[c++] = s.hr[i]; }
            if (c >= 3) { o.hr[k] = DailySphere.median(v, c); hrN++; }
            int i = off + 5 * k + 2; if (i < s.n && !Float.isNaN(s.rmssd[i])) { o.rv[k] = s.rmssd[i]; o.rvN++; }
            if (mc[k] > 0) o.mv[k] = mv[k] / mc[k];
            long mid = o.t0 + k * SLOT + 150L; int ch = DailySphere.clockHour(mid, tz);
            if (use != null && !Double.isNaN(use.usualHr[ch])) { o.us[k] = use.usualHr[ch]; o.usN++; o.hourDays = Math.min(o.hourDays, use.usualHrDays[ch]); }
            o.stage[k] = -1; for (StageRingLayout.Block b : bl) if (mid >= b.start && mid < b.end) { o.stage[k] = b.stage; break; }
        }
        return hrN < MIN_SLOTS ? null : o;
    }
    /** The blocks of the Rest ring (HealthActivity.nightBlocks' rule: V3's when it drives the night, else the five-minute bins). */
    static List<StageRingLayout.Block> blocks(HealthModel.Data d) {
        try {
            if (d.stagesFromV3 && d.stagesV3 != null && !d.stagesV3.segs.isEmpty()) return StageRingLayout.fromV3(d.stagesV3);
            if (d.binStage != null && d.binStage.length > 0) return StageRingLayout.fromBins(d.binStage, d.binSure, d.binStart, d.day.night.endTs > d.binStart ? d.day.night.endTs : 0L);
        } catch (Throwable ignored) { }
        return new ArrayList<StageRingLayout.Block>();
    }

    /** 1 rose, -1 fell, 0 neither / not known: the night's last 3 hours against its first 3 (Night.rmFirst3 / rmLast3, a quarter and 3 ms). */
    static int hrvMove(SleepNight.Night n) {
        if (Double.isNaN(n.rmFirst3) || Double.isNaN(n.rmLast3) || n.rmFirst3 <= 0) return 0;
        double r = n.rmLast3 / n.rmFirst3, x = n.rmLast3 - n.rmFirst3; return r >= 1.25 && x >= 3 ? 1 : r <= 0.80 && x <= -3 ? -1 : 0;
    }
    static String nightHead(SleepNight.Night n) {
        int m = hrvMove(n); if (m != 0) return m > 0 ? "HRV rose through the night" : "HRV fell through the night";
        if (Double.isNaN(n.hrFirst3) || Double.isNaN(n.hrLast3)) return "Your night, five minutes a line";
        double x = n.hrLast3 - n.hrFirst3;
        return x <= -3 ? "Heart slowed through the night" : x >= 3 ? "Heart quickened through the night" : "Steady from start to end";
    }
    private static final String NO_NIGHT = "No complete night in the records yet. A night needs the strap worn through sleep with the day logger on; it shows here after the morning history pull.";
    private static String nightTitle(SleepNight.Night n, long now, TimeZone tz) { return now - n.endTs < 24L * 3600L ? "Last night" : "Night of " + fmt(n.bedTs, tz, "EEEE d MMMM"); }
    private static String nightFoot(SleepNight.Night n, TimeZone tz) { return "Your numbers, " + fmt(n.bedTs, tz, "d MMM HH:mm") + " to " + fmt(n.endTs, tz, "d MMM HH:mm"); }

    static String night(HealthModel.Data d, SleepNight.Series s, DailySphere.In use, long now, TimeZone tz) {
        if (d == null || d.day == null || d.day.night == null) return miss(NIGHT, "Night", "No night yet", NO_NIGHT);
        SleepNight.Night n = d.day.night; String title = nightTitle(n, now, tz); Slots o = slots(d, s, use, tz);
        if (o == null) return miss(NIGHT, title, "Too short to draw", "Under an hour of this night's heart rate is on the phone. The Rest page shows what there is.");
        if (o.rvN < o.n / 3 || Double.isNaN(n.rmssd)) return miss(NIGHT, title, "Too few clear beats", "The strap gave clear beat gaps in too little of this night to draw its HRV. The Rest page shows the rest of it.");
        Fig hv = figs(d)[2]; boolean us = o.usN >= o.n / 2 && hv.has;
        String[] st = new String[o.n]; double[] sway = new double[o.n]; String[] nm = { "Awake", "Light", "Deep", "REM" }; boolean staged = false;
        for (int k = 0; k < o.n; k++) { int g = o.stage[k]; st[k] = g < 0 || g > 3 ? "" : nm[g]; sway[k] = g == HealthModel.REM ? 1 : g == HealthModel.DEEP ? -1 : 0; if (g >= 0) staged = true; }
        // awake for 5 minutes or more after falling asleep and before the end, the six longest, in time order
        List<long[]> up = new ArrayList<long[]>();
        for (StageRingLayout.Block b : blocks(d)) if (b.stage == HealthModel.WAKE && b.secs() >= 300L && b.start > n.firstSleepTs + 60L && b.end < n.endTs - 60L) up.add(new long[] { b.start, b.end });
        while (up.size() > 6) { int w = 0; for (int i = 1; i < up.size(); i++) if (up.get(i)[1] - up.get(i)[0] < up.get(w)[1] - up.get(w)[0]) w = i; up.remove(w); }
        StringBuilder u = new StringBuilder("["); for (long[] x : up) { if (u.length() > 1) u.append(','); u.append('['); num(u, (x[0] - o.t0) / (double) SLOT, 2); u.append(','); num(u, (x[1] - o.t0) / (double) SLOT, 2); u.append(']'); } u.append(']');
        J j = page(NIGHT, title).raw("ok", "true").s("head", nightHead(n)); clock(j, o.t0, o.n, tz);
        j.a("hr", o.hr, 1).a("rv", o.rv, 1).a("us", us ? o.us : null, 1).raw("usRv", us ? String.valueOf(UsualRule.round(hv.med, 1)) : "null").a("mv", o.mv, 1).a("st", st).a("sway", sway, 0).raw("up", u.toString());
        j.s("big", hv.val).s("bigSub", hv.has ? "HRV last night, usual " + Math.round(hv.lo) + " to " + Math.round(hv.hi) : "HRV last night, no usual yet").s("end", fmt(n.endTs, tz, "HH:mm")).s("foot", nightFoot(n, tz));
        j.sheet(new String[][] {
            { "Ridge height", "Heart rate, one slice every 5 minutes, bed nearest to you." },
            { "Ridge width", "HRV (RMSSD). A narrow blade is a steady beat, a broad hill is a varied one. Faint slices: too few clear beats." },
            us ? new String[] { "Blue arches", "Your usual: the still heart rate you usually have at that hour, and your usual HRV for a night, " + Math.round(hv.med) + " ms, from " + hv.n + " nights." } : new String[] { "Usual", "Not drawn yet: it needs " + UsualRule.MIN_N + " earlier nights." },
            us ? new String[] { "Gold", "Heart rate 3 or more above your usual for that hour." + (up.isEmpty() ? "" : " Gold posts: awake for 5 minutes or more.") } : up.isEmpty() ? null : new String[] { "Gold posts", "Awake for 5 minutes or more." },
            staged ? new String[] { "Bends", "Sleep stages, an estimate: the ridge leans right in REM and left in deep sleep, as on the Rest page's ring." } : new String[] { "Stages", "Not worked out for this night, so the ridge runs straight." },
            { "Specks", "Your beats: one speck for every three, spread as far as the HRV." },
            { "Strip below", o.anyMv ? "How much your wrist moved in each 5 minutes." : "No movement record for this night." },
            { "Keep in mind", "HRV from 5 minutes is rough: read the shape, not one slice. The big number is the whole night's." } });
        return j.end();
    }

    // ------------------------------------------------------------------ RECOVERY
    /** Two short sentences: the heart against your usual by the hour, then the HRV (its move through the night first, then against your usual). */
    static String recoveryHead(Slots o, double usv, SleepNight.Night n) {
        int lo = 0, hi = 0, c = 0, above = 0, v = 0;
        for (int k = 0; k < o.n; k++) { if (!Double.isNaN(o.hr[k]) && !Double.isNaN(o.us[k])) { c++; if (o.hr[k] < o.us[k] - 0.5) lo++; else if (o.hr[k] > o.us[k] + 0.5) hi++; } if (!Double.isNaN(o.rv[k])) { v++; if (o.rv[k] > usv) above++; } }
        String a = c < o.n / 2 ? "" : lo >= 0.65 * c ? "Slower heart most of the night. " : hi >= 0.65 * c ? "Faster heart most of the night. " : "Heart close to your usual. ";
        int m = hrvMove(n);
        String b = m > 0 ? "HRV climbed late." : m < 0 ? "HRV fell late." : v == 0 || Double.isNaN(usv) ? "" : above >= 0.65 * v ? "HRV above usual." : above <= 0.35 * v ? "HRV below usual." : "HRV near usual.";
        return (a + b).trim();
    }
    static String recovery(HealthModel.Data d, SleepNight.Series s, DailySphere.In use, long now, TimeZone tz) {
        if (d == null || d.day == null || d.day.night == null) return miss(RECOVERY, "Recovery", "No night yet", NO_NIGHT);
        SleepNight.Night n = d.day.night; double sc = d.day.recovery;
        if (Double.isNaN(sc)) return miss(RECOVERY, "Recovery", "Not scored yet", "Recovery compares last night with your own nights of the 30 days before. It needs " + TodayModel.recoveryNeeds() + " of them; there are " + d.day.baselineNights + " so far.");
        Slots o = slots(d, s, use, tz); Fig[] f = figs(d);
        if (o == null || o.rvN < o.n / 3 || !f[2].has) return miss(RECOVERY, "Recovery", "Recovery " + Math.round(sc), "The score is there, but too little of the night has clear beats to open it here. The Recovery page shows how it is made.");
        double[] dim = new double[o.n]; for (int k = 0; k < o.n; k++) dim[k] = o.mv[k] > 20 ? 1 : 0;
        int big = (int) Math.round(sc); String cl[] = { "#FF8CA2", "#8E93E8", "#DCE8F5" }; Fig[] r = { f[0], f[2], f[4] }; String[] nm = { "Resting", "HRV", "Asleep" };
        StringBuilder rows = new StringBuilder("["); for (int i = 0; i < 3; i++) { if (i > 0) rows.append(','); rows.append('['); String[] c = { nm[i], r[i].val, i == 2 ? "" : r[i].unit, tier(r[i].level, r[i].has), cl[i] }; for (int q = 0; q < c.length; q++) { if (q > 0) rows.append(','); q(rows, c[q]); } rows.append(']'); } rows.append(']');
        J j = page(RECOVERY, "Recovery").raw("ok", "true").s("head", recoveryHead(o, f[2].med, n)); clock(j, o.t0, o.n, tz);
        j.a("hr", o.hr, 1).a("hv", o.rv, 1).a("us", o.us, 1).n("usv", UsualRule.round(f[2].med, 1)).a("dim", dim, 0);
        j.n("big", big).s("sub", "of 100").n("swing", SWING).n("bpm", Double.isNaN(n.hrMean) ? 60 : n.hrMean).raw("rows", rows.toString()).s("foot", nightFoot(n, tz));
        j.sheet(new String[][] {
            { "The sphere", "Fills to " + big + " of 100. The score moves by about " + SWING + " points from one ordinary night to the next, so the grains thin out from " + Math.max(0, big - SWING) + " to " + Math.min(100, big + SWING) + ". The rim is bright up to " + big + "." },
            { "Heart trace", (Double.isNaN(n.hrMean) ? "Runs at 60 beats a minute; no average for the night." : "Runs at " + Math.round(n.hrMean) + " beats a minute, your average for the night.") + " Open, it runs at the rate of the moment you touch. The shape is a drawing, not your ECG." },
            { "The two crowns", "Your night, one blade for every 5 minutes. Rose is heart rate, violet is HRV. The white rail is your usual: for heart rate the usual of each hour" + (o.hourDays < DailySphere.HEART_USUAL_DAYS ? " (some hours rest on few days)" : "") + ", for HRV " + Math.round(f[2].med) + " ms for a whole night, from " + f[2].n + " nights." },
            { "Blades", "Hanging is below your usual, standing is above. Dim: you were moving. No blade: no clear value." },
            { "How " + big + " is made", "From HRV, resting heart rate, time asleep, breathing and skin temperature of the night, each against your own usual" + (RingRules.recoveryV1 ? " (the old rule uses the first two only)" : "") + ". The Recovery page shows every part." },
            { "Resting", "The lowest 5 minutes of the night, so it is under most of the blades' rates." } });
        return j.end();
    }

    // ------------------------------------------------------------------ ECG
    static final int UV_STEP = 4;                    // 500 Hz strip -> one sample every 8 ms; the R waves are sent apart, at full rate
    static final String[] COUNT = { "No", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten" };
    /** The app's rhythm word as the ECG page prints it (HealthActivity.rhythmLine). */
    static String rhythmLine(String w) { return w == null || "-".equals(w) || w.isEmpty() ? "no rhythm word in this report" : "Regular".equals(w) ? "Regular timing" : w; }
    /** The checked early beats (EarlyType: on the trace, not ruled out, not 'cannot tell'). */
    static boolean checked(EarlyType.Beat b) { return b.type == EarlyType.UPPER || b.type == EarlyType.LOWER || b.type == EarlyType.UNCLEAR; }
    /** The app's own statement; only when that calls the rhythm regular or regular with early beats does the count of checked early beats lead. Never a judgement of its own. */
    static String ecgHead(RhythmStatement.Statement st, String word, int early) {
        if (st == null) return word == null || "-".equals(word) ? "Rhythm not judged" : rhythmLine(word);
        if (early > 0 && (st.kind == RhythmStatement.REGULAR || st.kind == RhythmStatement.EARLY_BEATS)) return (early < COUNT.length ? COUNT[early] : String.valueOf(early)) + (early == 1 ? " beat" : " beats") + " came early";
        return st.headline;
    }
    /** r = the report's own analysis with its early beats checked (EcgReport.checkEarly148), s = the strip, word / hr / early = the report's stored rhythm word, heart rate and early count. */
    static String ecg(EcgR16Analyzer.Result r, EcgR16Analyzer.Strip s, RhythmStatement.Statement st, String word, String hr, String storedEarly, long unix, TimeZone tz) {
        String title = "ECG, " + fmt(unix, tz, "d MMMM, HH:mm");
        if (r == null || s == null || s.mv == null || s.mv.length < 1500) return miss(ECG, title, "Too short to draw", "This reading holds too little of the trace to draw beat by beat. The report shows what there is.");
        String gd = r.hrGuard != null ? r.hrGuard : st != null && st.in149 != null ? st.in149.guard151 : null;      // HrGuards stopped it (now, or in the saved report): the gaps would give the hidden rate away
        if (gd != null) return miss(ECG, title, st != null && st.kind != RhythmStatement.REGULAR && st.kind != RhythmStatement.EARLY_BEATS ? st.headline : "Rhythm not judged", "The beats could not be counted safely, so they are not drawn. " + gd + " " + SafeWords151.NOT_CLEAR);
        int n = Math.min(r.rrMs.length, r.rrTimeS.length); double[] g = new double[n]; int m = 0, early = 0; StringBuilder rows = new StringBuilder("[");
        for (int i = 0; i < n; i++) {
            // was: double d = r.rrMs[i], t1 = r.rrTimeS[i] * 1000.0; if (!(d >= 300 && d <= 2000) || (r.rrBad != null && i < r.rrBad.length && r.rrBad[i]) || t1 - d < 0) continue;      // 0.155.0 STRIPCLOCK (was)
            double d = r.rrMs[i], t1 = r.rrTimeS[i] * 1000.0 + EcgReport.stripOff155(r, s) * 1000.0; if (!(d >= 300 && d <= 2000) || (r.rrBad != null && i < r.rrBad.length && r.rrBad[i]) || t1 - d < 0) continue;      // 0.155.0 STRIPCLOCK
            double a = peak(s.mv, t1 - d), b = peak(s.mv, t1); if (Double.isNaN(a) || Double.isNaN(b)) continue;
            double soon = 0; boolean e = false;
            // was: if (r.early148 != null) for (EarlyType.Beat x : r.early148.beats) if (checked(x) && Math.abs(x.tS * 1000.0 - t1) < 20) { e = true; soon = x.p > 0 && x.p < 1 ? d * (1 / x.p - 1) : 0; }      // 0.155.0 STRIPCLOCK (was)
            if (r.early148 != null) for (EarlyType.Beat x : r.early148.beats) if (checked(x) && Math.abs(x.tS * 1000.0 - r.rrTimeS[i] * 1000.0) < 20) { e = true; soon = x.p > 0 && x.p < 1 ? d * (1 / x.p - 1) : 0; }      // 0.155.0 STRIPCLOCK
            if (e) early++; g[m++] = d;
            if (rows.length() > 1) rows.append(','); rows.append('['); num(rows, t1 - d, 0); rows.append(','); num(rows, d, 0); rows.append(',').append(e ? 1 : 0).append(','); num(rows, soon, 0); rows.append(','); num(rows, a, 0); rows.append(','); num(rows, b, 0); rows.append(']');
        }
        rows.append(']');
        if (m < 3) return miss(ECG, title, r.notHeart != null ? "Not a heartbeat" : "Too few clear beats", "Fewer than three clean beat gaps in a row are in this reading, so there are no ranks to draw. Sit still with a steady finger and take another.");
        double[] uv = new double[(s.mv.length + UV_STEP - 1) / UV_STEP]; for (int i = 0; i < uv.length; i++) uv[i] = s.mv[i * UV_STEP] * 1000.0;
        double mid = DailySphere.median(g, m); boolean calm = st != null && (st.kind == RhythmStatement.REGULAR || st.kind == RhythmStatement.EARLY_BEATS);
        String h = hr == null || "-".equals(hr) ? "\u2013" : hr;
        J j = page(ECG, title).raw("ok", "true").s("head", ecgHead(st, word, early)).a("uv", uv, 0).raw("rows", rows.toString()).n("mid", mid).s("hr", h).s("hrU", "beats a minute").s("word", "This app: " + rhythmLine(word)).s("foot", "Your numbers, " + fmt(unix, tz, "d MMM yyyy"));
        String rep = storedEarly == null || "-".equals(storedEarly) ? "" : storedEarly.equals(String.valueOf(early)) ? "" : " By timing alone the report counted " + storedEarly + ".";
        j.sheet(new String[][] {
            { "Each line", "Your ECG from one beat to the next. Oldest at the back, newest in front. Taller and nearer is brighter." + (m > 110 ? " A long reading: only some lines are drawn, the early ones always." : "") },
            { "Left ridge", "The beat each line starts from, all lined up." },
            { "Right ridge", "The next beat. The further left it lands, the sooner it came." },
            { "White rail", "The middle gap of this reading, " + String.format(Locale.UK, "%.2f", mid / 1000) + " s." },
            { "Blue", (early == 0 ? "Early beats that passed the app's check on the trace; there are none here." : "The " + (early == 1 ? "beat" : early + " beats") + " that came early and passed the app's check on the trace. The seconds are how much sooner than the beats around it.") + rep },
            { "Bars", "All " + m + " clean gaps, from zero. Slide along them to pull a line forward. Drag the picture to turn it." },
            { "Scale", "Ticks along the front are 0.1 s. The upright scale at front left is 1 mV (turn the picture to see it); the strap's scale is provisional." },
            st == null || st.sources.isEmpty() ? null : new String[] { "The checks", st.sources },
            { "Limits", "One short reading from one lead. It is not an all-clear and cannot say why a beat was early." + (calm ? "" : " " + RhythmStatement.SAFETY) } });
        return j.end();
    }
    /** The trace's own height of the beat at t ms (uV): the largest swing within 16 ms; NaN without signal there. */
    static double peak(double[] mv, double ms) {
        int c = (int) Math.round(ms / 2.0); double b = Double.NaN;
        for (int i = Math.max(0, c - 8); i <= Math.min(mv.length - 1, c + 8); i++) if (!Double.isNaN(mv[i]) && (Double.isNaN(b) || Math.abs(mv[i]) > Math.abs(b))) b = mv[i];
        return b * 1000.0;
    }

    // ------------------------------------------------------------------ TRENDS
    static final String[][] STREAM = { { "Resting HR", "Resting heart" }, { "HRV", "HRV asleep" }, { "Sleep", "Asleep, hours" }, { "Breathing", "Breaths" }, { "Skin temp", "Skin \u00b0C" }, { "ECG heart rate", "ECG heart" } };
    static final double SCALE = Math.sqrt(1.0 / 7 + 1.0 / 30);
    static final class Week { TrendChange.Change c; double y, lim; double[] base; }

    /** Week `back` weeks before the newest of one measure: back 0 is exactly TrendChange.of(s, nowDay, false) (the short term of WHAT CHANGED); earlier ones the same rule on the 7 local days before. Null when it cannot be judged. */
    static Week week(TrendSeries.Series s0, double nowDay, int back) {
        if (s0 == null || s0.size() == 0) return null;
        TrendChange.Change now = TrendChange.of(s0, nowDay, false); if (now.why.startsWith("newest value")) return null;      // stale: no 'now'
        TrendSeries.Series s = TrendChange.comparable(s0); if (s0.ecg) s = TrendChange.dayMeans(s);
        double end = s.day[s.size() - 1], r0 = TrendStats.windowStart(end, 7, !s0.ecg); int e = s0.ecg ? 1 : 0;
        for (int b = 0; b < back; b++) { end = r0 - 1e-6; r0 = TrendStats.windowStart(end, 7, !s0.ecg); }
        TrendChange.Change c = back == 0 ? now : TrendChange.compare(s.day, s.v, r0, end, TrendChange.SHORT_BASE_DAYS, TrendChange.SHORT_MIN[e], TrendChange.SHORT_BASE_MIN[e], s0.minSpread / TrendChange.SD_PER_BAND, s0.ecg ? TrendChange.Z_ECG : TrendChange.Z);
        if (!c.known) return null;
        c.name = s0.name; c.unit = s0.unit; c.dec = s0.dec; c.ecg = s0.ecg;
        Week w = new Week(); w.c = c; double unit = c.sd * SCALE * (s0.ecg ? TrendChange.Z_ECG : TrendChange.Z); w.y = c.delta / unit; w.lim = Math.sqrt(1.0 / c.k + 1.0 / c.n) / SCALE;
        double[] b = new double[s.size()]; int n = 0; for (int i = 0; i < s.size(); i++) if (!Double.isNaN(s.v[i]) && s.day[i] < r0 && s.day[i] >= r0 - TrendChange.SHORT_BASE_DAYS) b[n++] = (s.v[i] - c.base) / unit;
        w.base = Arrays.copyOf(b, n); return w;
    }
    /** From the newest week alone, by TrendChange: nothing out, one named, or how many. */
    static String trendsHead(List<TrendChange.Change> now) {
        int known = 0, out = 0; TrendChange.Change big = null; for (TrendChange.Change c : now) if (c != null && c.known) { known++; if (c.changed()) { out++; if (big == null || Math.abs(c.z) > Math.abs(big.z)) big = c; } }
        if (known == 0) return "Not enough this week to judge";
        if (out == 0) return "Nothing has left its usual stream";
        if (out > 1) return COUNT[Math.min(10, out)] + " streams outside their usual";
        return TrendChange.plainName(big.name).replace("Resting heart rate", "Resting heart") + (big.dir > 0 ? " above" : " below") + " its usual stream";
    }
    static String trends(List<TrendSeries.Series> all, double nowDay, TimeZone tz) {
        StringBuilder ser = new StringBuilder("["); List<TrendChange.Change> now = new ArrayList<TrendChange.Change>(); int any = 0; double end = Double.NaN; int nights = 0, days = 0;
        for (String[] m : STREAM) {
            TrendSeries.Series s = null; for (TrendSeries.Series x : all) if (x != null && m[0].equals(x.name)) { s = x; break; }
            if (s != null && s.size() > 0) { if (!s.ecg) { nights = Math.max(nights, s.size()); if (Double.isNaN(end) || s.day[s.size() - 1] > end) end = s.day[s.size() - 1]; } else days = TrendChange.dayMeans(TrendChange.comparable(s)).size(); }
            StringBuilder wk = new StringBuilder("["), bs = new StringBuilder("[");
            for (int w = 0; w < WEEKS; w++) {
                Week k = week(s, nowDay, WEEKS - 1 - w); if (w > 0) { wk.append(','); bs.append(','); }
                if (k == null) { wk.append("null"); bs.append("null"); if (w == WEEKS - 1) now.add(null); continue; }
                any++; if (w == WEEKS - 1) now.add(k.c);
                TrendChange.Change nu = new TrendChange.Change(); nu.dec = k.c.dec; nu.delta = k.c.delta; nu.recent = k.c.recent; nu.base = k.c.base;      // the average as WHAT CHANGED prints it, without its unit
                wk.append(new J().s("t", TrendChange.fmtA(nu, k.c.recent)).n("n", k.c.k).n("y", k.y).n("lim", k.lim).n("out", k.c.changed() ? 1 : 0).end());
                bs.append('['); for (int i = 0; i < k.base.length; i++) { if (i > 0) bs.append(','); num(bs, k.base[i], 2); } bs.append(']');
            }
            if (ser.length() > 1) ser.append(','); ser.append(new J().s("n", m[1]).raw("ecg", s != null && s.ecg || m[0].startsWith("ECG") ? "true" : "false").raw("wk", wk.append(']').toString()).raw("b", bs.append(']').toString()).end());
        }
        ser.append(']');
        if (any == 0) return miss(TRENDS, "Trends", "Still learning your usual", "A stream needs a week with " + TrendChange.SHORT_MIN[0] + " nights and " + TrendChange.SHORT_BASE_MIN[0] + " nights in the 30 days before it. There " + (nights == 1 ? "is 1 night" : "are " + nights + " nights") + " so far.");
        if (Double.isNaN(end)) end = nowDay;
        long ld = TrendStats.localDay(end, true) + 1; String[] lab = new String[WEEKS]; TimeZone utc = TimeZone.getTimeZone("UTC");      // the morning the newest week ends
        for (int w = 0; w < WEEKS; w++) lab[w] = "7 nights to " + fmt((ld - 7L * (WEEKS - 1 - w)) * 86400L, utc, "d MMM");
        StringBuilder mk = new StringBuilder("[");
        for (long x = ld - 7L * (WEEKS - 1); x <= ld; x++) if ("1".equals(fmt(x * 86400L, utc, "d"))) { if (mk.length() > 1) mk.append(','); mk.append('['); num(mk, WEEKS - 1 - (ld - x) / 7.0, 2); mk.append(','); q(mk, fmt(x * 86400L, utc, "MMM")); mk.append(']'); }
        mk.append(']');
        J j = page(TRENDS, "Trends").raw("ok", "true").s("head", trendsHead(now)).a("weeks", lab).raw("marks", mk.toString()).raw("ser", ser.toString()).s("foot", "Your numbers, 12 weeks to " + fmt(ld * 86400L, utc, "d MMM") + ". Drag to go back.");
        j.sheet(new String[][] {
            { "White comet", "Your real weeks, flying towards you. Up is higher, down is lower. Each bright point is the average of 7 nights (ECG: 7 days)." },
            { "Fine edges", "Your usual, worked out as WHAT CHANGED on the Trends page does it: the week against the 30 days before it. Past an edge is hard to put down to chance; the comet turns gold there." },
            { "Specks", "Weeks made by chance: nights of those same 30 days dealt out at random. Sideways is only for depth." },
            { "Wider stream", "Less certain: weeks with missing nights swing more. A dim stretch had too few nights; nothing is filled in." },
            { "Blue", "Measured while you sleep, " + nights + " nights on the phone." },
            { "Teal", "From your ECG readings, one average a day" + (days > 0 ? ", " + days + " days" : "") + "; readings at one time of day where there are enough." },
            { "Keep in mind", "Six streams over many weeks: now and then one leaves by chance. It is not good or bad on its own." } });
        return j.end();
    }
}
