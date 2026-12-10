package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;

/** The daily Recovery sphere (DailySphere): the lane rules, your usual, the model it makes, and that the ring engine draws it (split sphere, hairlines, spokes, dots). Synthetic days only; NOT checked on a phone. */
public final class DailySphereTest {
    private DailySphereTest() {}

    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final long T0 = 1_790_035_200L;                 // a midnight UTC
    static final long A0 = T0 + 4 * 3600L - 86400L;        // 04:00 yesterday
    static final long NOW = T0 + 15 * 3600L;               // 15:00 today

    static DailySphere.In base() {
        DailySphere.In in = new DailySphere.In();
        in.tz = UTC; in.a0 = A0; in.now = NOW;
        int mins = (int) ((NOW - A0) / 60L) + 1, hours = (int) ((NOW - A0) / 3600L) + 1;
        in.sleep = new byte[mins]; in.stress = new byte[mins];
        in.stillHr = DailySphere.nan(hours); in.loadH = DailySphere.nan(hours);
        Arrays.fill(in.usualHr, 60.0); Arrays.fill(in.usualHrDays, 14);
        in.recScored = true; in.recBig = "67"; in.recSub = "recovered"; in.recFrac = 0.67f; in.recCol = LaneRingLayout.CALM;
        in.fatScored = true; in.fatBig = "23"; in.fatSub = "low"; in.fatFrac = 0.23f; in.fatCol = LaneRingLayout.CALM;
        return in;
    }

    static long at(TimeZone tz, int y, int mo, int d, int h, int mi) { GregorianCalendar c = new GregorianCalendar(tz); c.clear(); c.set(y, mo - 1, d, h, mi, 0); return c.getTimeInMillis() / 1000L; }

    static DailySphere.In baseAt(TimeZone tz, long a0, long now) {
        DailySphere.In in = new DailySphere.In();
        in.tz = tz; in.a0 = a0; in.now = now;
        int mins = (int) ((now - a0) / 60L) + 2, hours = (int) ((now - a0) / 3600L) + 1;
        in.sleep = new byte[mins]; in.stress = new byte[mins];
        in.stillHr = DailySphere.nan(hours); in.loadH = DailySphere.nan(hours);
        in.recScored = true; in.recBig = "67"; in.recSub = "recovered"; in.recFrac = 0.67f; in.recCol = LaneRingLayout.CALM;
        in.fatScored = true; in.fatBig = "23"; in.fatSub = "low"; in.fatFrac = 0.23f; in.fatCol = LaneRingLayout.CALM;
        return in;
    }

    static List<LaneRingLayout.Blk> lane(LaneRingLayout.Model m, int k) { List<LaneRingLayout.Blk> o = new ArrayList<>(); for (LaneRingLayout.Blk b : m.blocks) if (b.lane == k) o.add(b); return o; }

    public static void main(String[] a) {
        T.suite("DailySphereTest");

        // ---- your usual
        double[][] days = new double[6][24];
        for (double[] d : days) Arrays.fill(d, Double.NaN);
        for (int i = 0; i < 6; i++) { days[i][9] = 5 + i % 2; days[i][10] = 10; days[i][11] = 9; days[i][14] = 2; days[i][15] = 0; }
        boolean[] busy = DailySphere.busyHours(days, 3);
        T.ok("busy: the heaviest hour is on", busy[10]);
        T.ok("busy: 9 (median 5.5, at least half of 10) is on", busy[9]);
        T.ok("busy: 14 (median 2, under half of 10) is off", !busy[14]);
        T.ok("busy: a zero hour is off", !busy[15]);
        T.ok("busy: an hour with no value is off", !busy[3]);
        T.ok("busy: fewer days than needed = nothing", !DailySphere.busyHours(days, 7)[10]);
        T.ok("busy: no days = nothing", !DailySphere.busyHours(new double[0][], 1)[10]);
        double[] uh = DailySphere.nan(24); for (int h = 12; h <= 16; h++) uh[h] = 60; uh[17] = 63.9; uh[18] = 64; uh[19] = 70; uh[20] = Double.NaN;
        boolean[] bump = DailySphere.bumpHours(uh);
        T.ok("bump: +3.9 is not a bump, +4 is, +10 is", !bump[17] && bump[18] && bump[19]);
        T.ok("bump: no value = off", !bump[20]);
        double[] uh2 = uh.clone(); uh2[12] = uh2[13] = uh2[14] = Double.NaN;
        T.ok("bump: fewer than 3 afternoon hours = no baseline = none", !DailySphere.bumpHours(uh2)[19]);
        long[] bed = new long[5], end = new long[5];
        for (int i = 0; i < 5; i++) { bed[i] = T0 + i * 86400L + 22 * 3600L + 30 * 60L + (i == 2 ? 3600L : 0); end[i] = bed[i] + 8 * 3600L; }
        long[] w = DailySphere.usualSleepWindow(bed, end, 5, UTC);
        T.eq("usual bed 22:30 = 10 h 30 after noon", 37800L, w[0]); T.eq("usual time in bed 8 h", 28800L, w[1]);
        long[] bed2 = { T0 + 600, T0 + 86400L + 1800, T0 + 2 * 86400L + 3000 }, end2 = { bed2[0] + 25000, bed2[1] + 25000, bed2[2] + 25000 };
        long[] w2 = DailySphere.usualSleepWindow(bed2, end2, 3, UTC);
        T.eq("a bed after midnight is counted after the noon before (00:30 = 12 h 30)", 45000L, w2[0]);
        T.eq("fewer than 3 nights = unknown", -1L, DailySphere.usualSleepWindow(bed, end, 2, UTC)[0]);
        long[] bed3 = { bed[0], bed[1], bed[2] }, end3 = { bed[0] + 20 * 3600L, bed[1] + 8 * 3600L, bed[2] + 8 * 3600L };
        T.eq("a 20 h 'night' is left out (2 left = unknown)", -1L, DailySphere.usualSleepWindow(bed3, end3, 3, UTC)[0]);

        // ---- asleep lane
        DailySphere.In in = base();
        for (int i = (int) ((T0 + 22 * 3600L - 86400L - A0) / 60L); i < (int) ((T0 + 6 * 3600L - A0) / 60L); i++) in.sleep[i] = 2;       // yesterday 22:00 to 06:00 asleep
        for (int i = 0; i < in.sleep.length; i++) if (in.sleep[i] == 0 && i < (int) ((NOW - A0) / 60L)) in.sleep[i] = 1;
        LaneRingLayout.Model m = DailySphere.model(in);
        List<LaneRingLayout.Blk> asl = lane(m, DailySphere.ASLEEP);
        T.eq("asleep: 16 half hours from 22:00 to 06:00", 16, asl.size());
        T.near("asleep: all full share = the brightest", DailySphere.A_HI, asl.get(0).alpha, 1e-6);
        T.eq("asleep: first block starts at 22:00 yesterday", (double) (T0 - 2 * 3600L), asl.get(0).s);
        T.ok("asleep: a block is sure when it has its minutes", asl.get(0).sure);
        // a partly asleep half hour: 12 of 30 minutes
        DailySphere.In in2 = base();
        int p0 = (int) ((T0 + 8 * 3600L - A0) / 60L); for (int i = 0; i < 30; i++) in2.sleep[p0 + i] = (byte) (i < 12 ? 2 : 1);
        List<LaneRingLayout.Blk> b2 = lane(DailySphere.model(in2), 0);
        T.eq("asleep: 12 of 30 minutes = one block", 1, b2.size());
        T.near("asleep: brightness follows the share (0.4)", DailySphere.alpha(0.4), b2.get(0).alpha, 1e-6);
        for (int i = 0; i < 30; i++) in2.sleep[p0 + i] = (byte) (i < 5 ? 2 : 1);
        T.eq("asleep: 5 of 30 minutes (17 %, under 20 %) = no block", 0, lane(DailySphere.model(in2), 0).size());
        DailySphere.In in3 = base(); for (int i = 0; i < 5; i++) in3.sleep[p0 + i] = 2;
        T.eq("asleep: only 5 minutes of records = not drawn", 0, lane(DailySphere.model(in3), 0).size());
        DailySphere.In in4 = base(); for (int i = 0; i < 12; i++) in4.sleep[p0 + i] = 2;
        List<LaneRingLayout.Blk> b4 = lane(DailySphere.model(in4), 0);
        T.ok("asleep: 12 minutes of records, all asleep = drawn but striped (under 70 % of the half hour)", b4.size() == 1 && !b4.get(0).sure);

        // ---- heart lane
        DailySphere.In h = base();
        int hh = (int) ((T0 + 10 * 3600L - A0) / 3600L);
        h.stillHr[hh] = 72;                       // usual 60: +12 = full
        h.stillHr[hh + 1] = 66;                   // +6 = half
        h.stillHr[hh + 2] = 55;                   // under usual = faint
        h.stillHr[hh + 3] = 60;                   // at usual = faint
        List<LaneRingLayout.Blk> hl = lane(DailySphere.model(h), DailySphere.HEART);
        T.eq("heart: 4 hours = 8 half-hour blocks", 8, hl.size());
        T.near("heart: +12 bpm = the brightest", DailySphere.A_HI, hl.get(0).alpha, 1e-6);
        T.near("heart: +6 bpm = half way", DailySphere.alpha(0.5), hl.get(2).alpha, 1e-6);
        T.near("heart: under usual = faint", DailySphere.A_LO, hl.get(4).alpha, 1e-6);
        T.near("heart: at usual = faint", DailySphere.A_LO, hl.get(6).alpha, 1e-6);
        T.near("heart: +30 bpm is capped at the brightest", DailySphere.A_HI, lane(modelWith(h, 10, 90.0), 1).get(0).alpha, 1e-6);
        h.usualHrDays[10] = 4;
        T.ok("heart: usual from 4 days = striped", !lane(DailySphere.model(h), 1).get(0).sure);
        h.usualHr[11] = Double.NaN;
        List<LaneRingLayout.Blk> hn = lane(DailySphere.model(h), 1);
        T.ok("heart: no usual for the hour = faint and striped", !hn.get(2).sure && hn.get(2).alpha == DailySphere.A_LO);

        // ---- load lane
        DailySphere.In ld = base();
        int lh = (int) ((T0 + 9 * 3600L - A0) / 3600L);
        ld.loadHeavy = 10; ld.loadH[lh] = 10; ld.loadH[lh + 1] = 5; ld.loadH[lh + 2] = 0; ld.loadH[lh + 3] = 25;
        List<LaneRingLayout.Blk> ll = lane(DailySphere.model(ld), DailySphere.LOAD);
        T.eq("load: a zero hour has no block (3 hours = 6 blocks)", 6, ll.size());
        T.near("load: the heavy hour = the brightest", DailySphere.A_HI, ll.get(0).alpha, 1e-6);
        T.near("load: half the heavy hour = half way", DailySphere.alpha(0.5), ll.get(2).alpha, 1e-6);
        T.near("load: more than heavy is capped", DailySphere.A_HI, ll.get(4).alpha, 1e-6);
        ld.loadHeavy = Double.NaN;
        List<LaneRingLayout.Blk> ln = lane(DailySphere.model(ld), 2);
        T.ok("load: no heavy hour known = a middle striped block", ln.size() == 6 && !ln.get(0).sure && ln.get(0).alpha == DailySphere.alpha(0.5));

        // ---- stress lane
        DailySphere.In st = base();
        int s0 = (int) ((T0 + 11 * 3600L - A0) / 60L);
        for (int i = 0; i < 30; i++) st.stress[s0 + i] = 3;                                  // a high half hour
        for (int i = 0; i < 30; i++) st.stress[s0 + 30 + i] = (byte) (i % 2 == 0 ? 2 : 1);   // medium / low alternating: share 0.25
        for (int i = 0; i < 30; i++) st.stress[s0 + 60 + i] = 1;                             // all low
        for (int i = 0; i < 8; i++) st.stress[s0 + 90 + i] = 3;                              // 8 minutes only
        List<LaneRingLayout.Blk> sl = lane(DailySphere.model(st), DailySphere.STRESS);
        T.eq("stress: high, mixed = 2 blocks (all low and 8 minutes are not drawn)", 2, sl.size());
        T.near("stress: all high = the brightest", DailySphere.A_HI, sl.get(0).alpha, 1e-6);
        T.near("stress: 15 medium of 30 = share 0.25", DailySphere.alpha(0.25), sl.get(1).alpha, 1e-6);

        // ---- the model
        DailySphere.In f = base();
        f.usualBedAfterNoon = 37800L; f.usualSleepLen = 28800L;
        Arrays.fill(f.usualLoadHrs, 9, 12, true); Arrays.fill(f.usualHeartHrs, 18, 20, true);
        f.marks.add(new DailySphere.Mark(T0 + 8 * 3600L, "Caffeine", LaneRingLayout.MID));
        f.marks.add(new DailySphere.Mark(A0 - 10, "too early", LaneRingLayout.MID));
        f.marks.add(new DailySphere.Mark(NOW + 100, "in the future", LaneRingLayout.MID));
        f.marks.add(new DailySphere.Mark(T0 + 9 * 3600L, "ECG 09:00", LaneRingLayout.PALE));
        LaneRingLayout.Model fm = DailySphere.model(f);
        T.ok("model: clock axis, 4 lanes, split sphere", fm.clock && fm.lanes.length == 4 && fm.split && fm.words);
        T.eq("model: start word", "Mon 04:00", fm.t0.length() == 9 ? fm.t0 : fm.t0);
        T.eq("model: end word", "now", fm.t1);
        T.eq("model: one midnight in the window", 1, fm.spokes.size());
        T.eq("model: the midnight's tick word is the weekday", DailySphere.DOW[DailySphere.dow(T0, UTC)], fm.tickWord.get(T0));
        T.eq("model: dots inside the window only", 2, fm.dots.size());
        T.eq("model: a dot is named with its weekday, time and what it is", DailySphere.DOW[DailySphere.dow(T0 + 8 * 3600L, UTC)] + " 08:00  Caffeine", fm.dots.get(0).name);
        T.near("model: left half fills to Recovery", 0.67, fm.frac, 1e-6); T.near("model: right half fills to Fatigue", 0.23, fm.frac2, 1e-6);
        T.eq("model: big words", "67", fm.big); T.eq("model: right big words", "23", fm.big2);
        T.eq("model: labels", "RECOVERY", fm.label); T.eq("model: right label", "FATIGUE", fm.label2);
        int asleepHair = 0, loadHair = 0, heartHair = 0;
        for (LaneRingLayout.Blk b : fm.hairs) { if (b.lane == 0) asleepHair++; if (b.lane == 2) loadHair++; if (b.lane == 1) heartHair++; }
        T.eq("hairlines: usual bed to wake on both evenings that touch the axis (yesterday's, last night's end)", 2, asleepHair);
        LaneRingLayout.Blk hb = null, hf = null; for (LaneRingLayout.Blk b : fm.hairs) if (b.lane == 0) { if (hf == null) hf = b; hb = b; }
        T.eq("hairline: the night before yesterday ends at 06:30 and is cut at the start of the window", (double) A0, hf.s);
        T.eq("hairline: ... and ends at 06:30 yesterday", (double) (T0 - 86400L + 6 * 3600L + 1800L), hf.e);
        T.eq("hairline: a bed at 22:30 starts at 22:30", (double) (T0 - 86400L + 22 * 3600L + 1800L), hb.s);
        T.eq("hairline: the hours of load he usually has: 09-12 yesterday and today = 2 runs", 2, loadHair);
        T.eq("hairline: heart evening hours 18-20 on yesterday and today (to 15:00 = yesterday only)", 1, heartHair);
        DailySphere.In unk = base(); T.eq("hairlines: nothing known = none", 0, DailySphere.model(unk).hairs.size());
        DailySphere.In few = base(); for (int i = 0; i < 80; i++) few.marks.add(new DailySphere.Mark(T0 + 3600L + i, "x" + i, 0));
        T.eq("dots: at most MAX_DOTS", DailySphere.MAX_DOTS, DailySphere.model(few).dots.size());
        DailySphere.In unsc = base(); unsc.recScored = false; unsc.recBig = "—"; LaneRingLayout.Model um = DailySphere.model(unsc);
        T.near("an unscored recovery lights nothing", 0.0, um.frac, 1e-9);

        // ---- the ring engine draws it
        List<LaneRingLayout.Op> ops = LaneRingLayout.render(fm, 288, 2.6f, true, RingOpsTest.MS, 0xFFE8EDF3, 0xFF8A93A0, 0xFF6F7886);
        int sph = 0, left = 0, right = 0, hair = 0, texts = 0; boolean rec = false, fat = false, wd = false;
        for (LaneRingLayout.Op o : ops) {
            if (o.kind == LaneRingLayout.SPHERE) { sph++; if (o.half == 1) left++; if (o.half == 2) right++; }
            if (o.kind == LaneRingLayout.ARC && o.on > 0f && o.w < 3f) hair++;
            if (o.kind == LaneRingLayout.TEXT) { texts++; if ("RECOVERY".equals(o.text)) rec = true; if ("FATIGUE".equals(o.text)) fat = true; if (fm.tickWord.get(T0).equals(o.text)) wd = true; }
        }
        T.eq("render: two sphere halves", 2, sph); T.ok("render: one left, one right", left == 1 && right == 1);
        T.ok("render: dotted hairline arcs drawn", hair >= fm.hairs.size());
        T.ok("render: both sphere words", rec && fat);
        T.ok("render: the weekday is drawn at midnight", wd);
        int hourTexts = 0; for (LaneRingLayout.Op o : ops) if (o.kind == LaneRingLayout.TEXT && o.text != null && o.text.matches("\\d\\d")) hourTexts++;
        T.ok("render: hour ticks are numbered over a 35 hour window", hourTexts >= 8);
        float[] xy = LaneRingLayout.dotXY(fm, 288, 2.6f, true, RingOpsTest.MS, 0);
        T.ok("dotXY: inside the square, on the tick circle", xy != null && xy[0] > 0 && xy[0] < 288 && xy[1] > 0 && xy[1] < 288 && Math.hypot(xy[0] - 144, xy[1] - 144) > 100);
        T.ok("dotXY: out of range = null", LaneRingLayout.dotXY(fm, 288, 2.6f, true, RingOpsTest.MS, 99) == null);
        List<LaneRingLayout.Op> small = LaneRingLayout.render(LaneRingLayout.gridOf(fm), 100, 2.6f, false, RingOpsTest.MS, 0xFFE8EDF3, 0xFF8A93A0, 0xFF6F7886);
        T.ok("render: the small ring of a split model still draws", !small.isEmpty());

        // ---- words and Z
        String[] ch = DailySphere.chips(f);
        T.eq("chips: 4", 4, ch.length);
        f.asleepMin = 405; f.usualAsleepMin = 430; f.heartNow = 62.4; f.heartUsualNow = 60.2; f.loadSoFar = 7.25; f.loadUsualSoFar = 9; f.stressHighMin = 35; f.stressHighUsual = 41.6;
        ch = DailySphere.chips(f);
        T.eq("chip asleep", "6 h 45 asleep · usual 7 h 10", ch[0]); T.eq("chip heart", "62 bpm still · usual 60", ch[1]);
        T.eq("chip load (0.128.0: names its unit)", "7.3 load points so far · usual 9.0", ch[2]); T.eq("chip stress", "35 min high · usual 42", ch[3]);
        T.eq("chips: no sleep", "no sleep seen in this window", DailySphere.chips(base())[0]);
        DailySphere.DayCol d1 = new DailySphere.DayCol(), d2 = new DailySphere.DayCol(); d1.label = "Yesterday"; d2.label = "Today"; d1.steps = 12034.4; d1.stillHr = 61.5; d1.ecg = 2; d2.steps = 4000; d1.effort = 9.34;
        List<String[]> td = DailySphere.twoDays(d1, d2);
        T.eq("two days: 6 rows", 6, td.size()); T.eq("two days: steps", "12034", td.get(1)[1]); T.eq("two days: unknown effort", "—", td.get(2)[2]); T.eq("two days: effort with one decimal (0.128.0, as the ring and page)", "9.3", td.get(2)[1]);
        T.eq("two days: still heart rate", "62 bpm", td.get(4)[1]); T.eq("two days: no ECG count", "—", td.get(5)[2]);
        List<String[]> fl = DailySphere.fatLanes(new String[] { "Sleep", "Work load" }, new double[] { 63.4, Double.NaN }, new double[] { 12.44, Double.NaN });
        T.eq("fatigue lane row", "63  ·  12.4 pts", fl.get(0)[1]); T.eq("fatigue lane not worked out", "not worked out", fl.get(1)[1]);
        List<DailySphere.Mark> mk = new ArrayList<>(); mk.add(new DailySphere.Mark(T0 + 9 * 3600L, "Meal", 0)); mk.add(new DailySphere.Mark(T0 + 8 * 3600L, "Caffeine", 0)); mk.add(new DailySphere.Mark(T0 - 100, "Old", 0));
        List<String> ms = DailySphere.marksSince(mk, T0, UTC);
        T.eq("marks today: 2, in time order", 2, ms.size()); T.eq("marks today: first", "08:00  Caffeine", ms.get(0));
        T.ok("legend says it is an estimate with no ground truth", DailySphere.legend().contains("no ground truth"));

        // ---- 0.128.0: the nights behind the Asleep 'usual' (chip and dotted line): the newest 14 in the 30 days before last night's bed
        long ref = T0 - 5400L;                                        // last night's bed, 22:30
        long[] beds = new long[64]; int nb = 0;
        for (int k = 60; k >= 1; k--) { if (k >= 3 && k <= 5) continue; beds[nb++] = ref - k * 86400L; }       // oldest first, as HealthModel sorts them; a 3-night gap (k = 3, 4, 5)
        beds[nb++] = ref; beds[nb++] = ref + 86400L;                  // last night itself and a later one: never in its own usual
        int[] pick = DailySphere.usualNights(beds, nb, ref);
        T.eq("usual nights: 14 (USUAL_NIGHTS_MAX)", 14, pick.length);
        T.eq("usual nights: the newest first (1 day before)", ref - 86400L, beds[pick[0]]);
        T.eq("usual nights: the gap is skipped (2nd = 2 days, 3rd = 6 days before)", ref - 6 * 86400L, beds[pick[2]]);
        T.eq("usual nights: the 14th is 17 days before (1, 2, 6..17)", ref - 17 * 86400L, beds[pick[13]]);
        boolean noOld = true, noSelf = true; for (int p : pick) { if (beds[p] < ref - 30 * 86400L) noOld = false; if (beds[p] >= ref) noSelf = false; }
        T.ok("usual nights: none older than 30 days", noOld); T.ok("usual nights: not last night or later", noSelf);
        long[] fewN = { ref - 45 * 86400L, ref - 40 * 86400L, ref - 30 * 86400L, ref - 30 * 86400L - 1, ref - 2 * 86400L, ref - 86400L };
        int[] fp = DailySphere.usualNights(fewN, fewN.length, ref);
        T.eq("usual nights: only 3 in 30 days -> 3 (no older night tops it up)", 3, fp.length);
        T.ok("usual nights: exactly 30 days before is in, a second more is out", fp.length == 3 && fewN[fp[2]] == ref - 30 * 86400L);
        T.eq("usual nights: all older than 30 days -> none", 0, DailySphere.usualNights(new long[] { ref - 31 * 86400L, ref - 50 * 86400L }, 2, ref).length);
        T.eq("usual nights: n limits the array", 1, DailySphere.usualNights(new long[] { ref - 86400L, ref - 2 * 86400L }, 1, ref).length);
        T.eq("usual nights: an unknown bed (0) is left out", 1, DailySphere.usualNights(new long[] { 0L, ref - 86400L }, 2, ref).length);


        // ---- clock changes and half-hour zones (the review of 8 Dec: midnights were taken as a0's midnight + 24 h)
        TimeZone LON = TimeZone.getTimeZone("Europe/London"), KOL = TimeZone.getTimeZone("Asia/Kolkata");
        LaneRingLayout.Model dm = DailySphere.model(baseAt(LON, at(LON, 2026, 10, 25, 4, 0), at(LON, 2026, 10, 26, 10, 0)));
        T.eq("London autumn change (Sun 25 Oct is 25 h): one midnight in the window", 1, dm.spokes.size());
        T.near("London autumn: the midnight is Mon 00:00", at(LON, 2026, 10, 26, 0, 0), dm.spokes.get(0), 0.5);
        T.eq("London autumn: its word is Mon", "Mon", dm.tickWord.get(at(LON, 2026, 10, 26, 0, 0)));
        dm = DailySphere.model(baseAt(LON, at(LON, 2026, 3, 29, 4, 0), at(LON, 2026, 3, 30, 10, 0)));
        T.eq("London spring change (Sun 29 Mar is 23 h): one midnight", 1, dm.spokes.size());
        T.near("London spring: the midnight is Mon 00:00", at(LON, 2026, 3, 30, 0, 0), dm.spokes.get(0), 0.5);
        T.eq("London spring: its word is Mon", "Mon", dm.tickWord.get(at(LON, 2026, 3, 30, 0, 0)));
        dm = DailySphere.model(baseAt(LON, at(LON, 2026, 3, 28, 4, 0), at(LON, 2026, 3, 29, 12, 0)));
        T.near("London, window across the spring change: the midnight is Sun 00:00", at(LON, 2026, 3, 29, 0, 0), dm.spokes.get(0), 0.5);
        T.eq("London, window across the spring change: its word is Sun", "Sun", dm.tickWord.get(at(LON, 2026, 3, 29, 0, 0)));
        dm = DailySphere.model(baseAt(LON, at(LON, 2026, 10, 24, 4, 0), at(LON, 2026, 10, 25, 12, 0)));
        T.near("London, window across the autumn change: the midnight is Sun 00:00", at(LON, 2026, 10, 25, 0, 0), dm.spokes.get(0), 0.5);
        dm = DailySphere.model(baseAt(KOL, at(KOL, 2026, 12, 8, 4, 0), at(KOL, 2026, 12, 9, 10, 0)));
        T.eq("Kolkata (+5:30): one midnight", 1, dm.spokes.size());
        T.near("Kolkata: the midnight is local 00:00", at(KOL, 2026, 12, 9, 0, 0), dm.spokes.get(0), 0.5);
        // the hour ticks survive a 49 h window (Mon 03:00-04:00 after the autumn change)
        dm = DailySphere.model(baseAt(LON, at(LON, 2026, 10, 24, 4, 0), at(LON, 2026, 10, 26, 3, 30)));
        T.ok("a 48.5 h window across the autumn change still gets hour ticks", !StageRingLayout.ticks(at(LON, 2026, 10, 24, 4, 0), at(LON, 2026, 10, 26, 3, 30), LON, 176400L).isEmpty());
        T.ok("... and the old 48 h cap gave none (why the cap was raised)", StageRingLayout.ticks(at(LON, 2026, 10, 24, 4, 0), at(LON, 2026, 10, 26, 3, 30), LON, 172800L).isEmpty());
        try { T.ok("the ring layout lets the sphere window be 49 h (hour ticks)", T.text("app/src/main/java/com/noop/mgecg/LaneRingLayout.java").contains("StageRingLayout.ticks(a0, a1, m.tz, 176400L)")); } catch (Exception e) { T.ok("read LaneRingLayout: " + e, false); }
        // the newest MAX_DOTS marks are kept, markers and ECG readings in two lists
        DailySphere.In many = base();
        for (int i = 0; i < 60; i++) many.marks.add(new DailySphere.Mark(A0 + 3600L + i * 10L, "x" + i, 0));
        many.marks.add(new DailySphere.Mark(NOW - 100L, "ECG reading, 61 bpm", LaneRingLayout.PALE));
        LaneRingLayout.Model mm = DailySphere.model(many);
        boolean sawEcg = false, sawFirst = false;
        for (LaneRingLayout.Dot dt : mm.dots) { if (dt.name.endsWith("ECG reading, 61 bpm")) sawEcg = true; if (dt.name.endsWith("  x0")) sawFirst = true; }
        T.eq("many marks: MAX_DOTS dots", DailySphere.MAX_DOTS, mm.dots.size());
        T.ok("many marks: the latest reading is kept", sawEcg);
        T.ok("many marks: the oldest tap is the one dropped", !sawFirst);
        for (int i = 1; i < mm.dots.size(); i++) if (mm.dots.get(i).at < mm.dots.get(i - 1).at) { T.ok("many marks: dots are in time order", false); break; }
        System.exit(T.done());
    }

    static LaneRingLayout.Model modelWith(DailySphere.In h, int hourOfDay, double v) {
        DailySphere.In c = base(); c.stillHr = h.stillHr.clone(); c.stillHr[(int) ((T0 + hourOfDay * 3600L - A0) / 3600L)] = v; return DailySphere.model(c);
    }
}
