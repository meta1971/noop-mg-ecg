package com.noop.mgecg;

// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) Recovery's weights list only the parts with weight (HR settling: 'settling shown, not counted'); the breathing lane names its source (beats, and wrist movement where the beats are unclear) and its stripe rule (RecoveryV2.BR_SHARE_FULL).
// FILE VERSION 0.129.0 (10 Dec 2026, review): Fatigue's group points are 'up to N when every part is there' (FatigueV2 shares a missing part's weight out over the parts present,
//   so a lane can add more than N). Words only.
// FILE VERSION 0.129.0 (10 Dec 2026): NEW (builder M). WHAT THE NUMBERS MEAN (Ame 10 Dec, "Build" to mock2/plan.html): every ring page keeps its sphere / ring and chips exactly as they are
//   and gets one card under them that explains each number the page shows, with the page's own live values. Pure Java (no Android): one function per ring page takes the objects the page
//   already holds (DailySphere.In; Recovery v2's ring nights; TodayModel.Day; the Active ring's model; the StressSource; Fatigue v2's days; AlertEngine.Result; TrendsRing.Model) and returns
//   rows: value, small sub, label, meaning, colour. No data read, no new number: each value is printed with the formatter call the page itself uses (RingMeaningTest checks every row
//   against the ring models' own strings). Cut-offs from RingRules, Recovery v2's weights from RecoveryV2.WEIGHT, Fatigue's group points from FatigueV2.WEIGHT, Effort's curve from
//   TodayModel.effortOf, 'usual' as 0.128.0 works it out (Asleep: the newest 14 nights in the 30 days before; Stress ring: the plain 7-day average). Missing = the page's own dash.
//   Words: plain and short; the person's own usual only, no population figures, no medical claims. Estimates from the strap's own records; no ground truth.

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class RingMeaning {
    private RingMeaning() {}

    static final String TITLE = "WHAT THE NUMBERS MEAN";
    static final String RING = "THE RING";
    static final String DASH = "—";      // the dash every ring page prints for 'no value'
    static final int INK = HealthViews.INK, MUT = HealthViews.MUT;

    /** One row of the card. value / sub: the number as the page prints it and a small line under it; label + text: what it means. col: the value's colour (0 = ink); dot: a lane
     *  swatch of col before the label (the chip's colour); ring: the last row, 'THE RING' (no value), how to read the ring of lanes. */
    static final class Row {
        final String value, sub, label, text; final int col; final boolean dot, ring;
        Row(String value, String sub, String label, String text, int col, boolean dot, boolean ring) {
            this.value = value == null ? DASH : value; this.sub = sub == null ? "" : sub; this.label = label == null ? "" : label; this.text = text == null ? "" : text;
            this.col = col; this.dot = dot; this.ring = ring;
        }
        /** For TalkBack: the row in one line. */
        String spoken() { return ring ? RING + ". " + text : value + (sub.isEmpty() ? "" : ", " + sub) + ". " + label + ": " + text; }
    }
    static Row num(String value, String sub, String label, String text, int col) { return new Row(value, sub, label, text, col, false, false); }
    static Row lane(String value, String sub, String label, String text, int col) { return new Row(value, sub, label, text, col, true, false); }
    static Row ring(String text) { return new Row("", "", "", text, 0, false, true); }

    // ------------------------------------------------------------------ shared words (from the app's own rules)
    static int ri(double v) { return (int) Math.round(v); }
    static String n1(double v) { return Double.isNaN(v) ? DASH : String.format(Locale.UK, "%.1f", v); }
    static String pct(double w) { return Math.round(100.0 * w) + " %"; }

    /** "67 and over recovered, 34 to 66 partly, under 34 not" (RingRules). */
    static String recBands() {
        int hi = ri(RingRules.REC_HIGH_FROM), lo = ri(RingRules.REC_LOW_FROM);
        return hi + " and over recovered, " + lo + " to " + (hi - 1) + " partly, under " + lo + " not";
    }
    /** "low under 30, moderate 30 to 59, high 60 and over" (RingRules). */
    static String fatBands() {
        int lo = ri(RingRules.FAT_LOW_BELOW), hi = ri(RingRules.FAT_HIGH_FROM);
        return "low under " + lo + ", moderate " + lo + " to " + (hi - 1) + ", high " + hi + " and over";
    }
    static final String[] REC_WORD = { "HRV", "sleeping heart rate", "time asleep", "breathing", "skin temperature", "settling" };
    // was: /** "HRV 35 %, sleeping heart rate 25 %, ..." (RecoveryV2.WEIGHT, the six counted parts). */      // 0.141.0 SLEEPPOLISH (was)
    /** "HRV 37 %, sleeping heart rate 26 %, ...; settling shown, not counted" (RecoveryV2.WEIGHT, the parts with weight, then the weight-0 ones). */      // 0.141.0 SLEEPPOLISH
    static String recWeights() {
        StringBuilder b = new StringBuilder();
        // was: for (int p = 0; p < RecoveryV2.N_COUNTED; p++) { if (p > 0) b.append(", "); b.append(REC_WORD[p]).append(' ').append(pct(RecoveryV2.WEIGHT[p])); }      // 0.141.0 SLEEPPOLISH (was)
        for (int p = 0; p < RecoveryV2.N_COUNTED; p++) { if (!RecoveryV2.counts(p)) continue; if (b.length() > 0) b.append(", "); b.append(REC_WORD[p]).append(' ').append(pct(RecoveryV2.WEIGHT[p])); }      // 0.141.0 SLEEPPOLISH (C): parts with weight only
        for (int p = 0; p < RecoveryV2.N_COUNTED; p++) if (!RecoveryV2.counts(p)) b.append("; ").append(REC_WORD[p]).append(" shown, not counted");      // 0.141.0 SLEEPPOLISH (C)
        return b.toString();
    }
    /** Fatigue points a group can add at most (the sum of its parts' weights, x 100). */
    static int fatGroupPts(int g) { double w = 0; for (int p = 0; p < FatigueV2.PARTS; p++) if (FatigueV2.GROUP[p] == g) w += FatigueV2.WEIGHT[p]; return ri(100.0 * w); }
    static final String[] FAT_GROUP_WHAT = {
            "sleep debt against your sleep goal, time awake, how regular your bed and wake times are, late to bed, deep + REM share",
            "today's effort so far, and this week's load against your month",
            "the last 3 nights' resting heart rate and HRV, their 7-day averages, and illness signs on the same night",
            "the last 3 finished days' stress against your usual for that kind of day" };

    static String recoveryText(boolean scored) {
        return "how recovered you are after last night, against your own nights in the " + ri(UsualRule.DAYS) + " days before (never other people's). "
                + recBands() + ". Made from " + recWeights() + "."
                + (scored ? "" : " Not scored yet: it needs last night's HRV and sleeping heart rate and " + UsualRule.MIN_N + " earlier nights.");
    }
    static String fatigueText(boolean sphere, double addedToday) {
        StringBuilder b = new StringBuilder("how worn down you are now, worked out at this clock time against your own usual: 0 = nothing worse than your usual. ");
        b.append(cap1(fatBands())).append(". Four groups add up to it: sleep up to ").append(fatGroupPts(FatigueV2.G_SLEEP)).append(" points, work load ").append(fatGroupPts(FatigueV2.G_LOAD))
                .append(", body signs ").append(fatGroupPts(FatigueV2.G_BODY)).append(", day stress ").append(fatGroupPts(FatigueV2.G_STRESS))
                .append(" when every part is there (a part with no value hands its weight to the parts present, so a group can add more)").append(sphere ? "; tap the sphere to see them." : ".");
        if (!Double.isNaN(addedToday)) b.append(" Today alone has added ").append(n1(addedToday)).append(" points (effort, time awake).");
        return b.toString();
    }
    static String cap1(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
    static String effortCurve() { return "Effort = 21 x (1 - e^(-load / " + ri(TodayModel.TRIMP_SCALE) + "))"; }

    // ------------------------------------------------------------------ RECOVERY: the daily sphere (Recovery v2 left, Fatigue v2 right, lanes A H L S)
    static List<Row> sphere(DailySphere.In in) {
        List<Row> r = new ArrayList<>();
        if (in == null) in = new DailySphere.In();
        r.add(num(in.recBig, in.recScored ? in.recSub : "not scored", "Recovery", recoveryText(in.recScored), in.recCol));
        r.add(num(in.fatBig, in.fatScored ? in.fatSub : "not scored", "Fatigue", fatigueText(true, Double.NaN), in.fatCol));
        int[] col = DailySphere.COL;
        // Asleep (chip: "6 h 15 asleep · usual 6 h 52")
        boolean a = !Double.isNaN(in.asleepMin);
        r.add(lane(a ? DailySphere.hm(in.asleepMin) : DASH, a ? "usual " + DailySphere.hm(in.usualAsleepMin) : "no sleep seen", DailySphere.NAME[DailySphere.ASLEEP],
                "last night's time asleep, against your usual: the middle of your newest " + DailySphere.USUAL_NIGHTS_MAX + " nights in the " + ri(DailySphere.USUAL_NIGHT_DAYS)
                        + " days before it (needs " + DailyData.MIN_USUAL_DAYS + ").", col[DailySphere.ASLEEP]));
        // Heart (chip: "55 bpm still · usual 58")
        boolean h = !Double.isNaN(in.heartNow);
        r.add(lane(h ? String.valueOf(Math.round(in.heartNow)) : DASH, h ? "bpm" + (Double.isNaN(in.heartUsualNow) ? "" : " · usual " + Math.round(in.heartUsualNow)) : "not enough still minutes",
                DailySphere.NAME[DailySphere.HEART], "your heart rate in the newest hour with " + DailyData.MIN_STILL_MIN + " or more still, pulse-locked minutes, against your usual for that clock hour "
                        + "(the middle of up to " + StressV3.WINDOW_DAYS + " earlier days). The further above your usual, the brighter the H lane (full at " + ri(DailySphere.HEART_FULL_BPM) + " bpm above).",
                col[DailySphere.HEART]));
        // Load (chip: "9.0 load points so far · usual 13.5")
        boolean l = !Double.isNaN(in.loadSoFar);
        r.add(lane(l ? n1(in.loadSoFar) : DASH, l ? "usual " + n1(in.loadUsualSoFar) : "no load yet today", DailySphere.NAME[DailySphere.LOAD],
                "load points so far today: each minute adds its heart-rate zone (1 in zone 1 up to 5 in zone 5), against your usual by this hour (the middle of your earlier days, needs "
                        + DailyData.MIN_USUAL_DAYS + "). Not Effort: " + effortCurve() + (l ? ", so " + n1(in.loadSoFar) + " load points = Effort " + n1(TodayModel.effortOf(in.loadSoFar)) + "." : "."),
                col[DailySphere.LOAD]));
        // Stress (chip: "5 min high · usual 6")
        boolean s = in.stressHighMin >= 0;
        r.add(lane(s ? in.stressHighMin + " min" : DASH, s ? "usual " + (Double.isNaN(in.stressHighUsual) ? DASH : String.valueOf(Math.round(in.stressHighUsual))) : "not scored yet today",
                DailySphere.NAME[DailySphere.STRESS], "minutes today with a stress score of 50 or more (high), against your usual for the same hours (the middle of up to "
                        + StressV3.WINDOW_DAYS + " earlier days, needs " + DailyData.MIN_USUAL_DAYS + ").", col[DailySphere.STRESS]));
        r.add(ring("From " + (in.a0 > 0 ? DailySphere.startWord(in.a0, in.tz == null ? TimeZone.getDefault() : in.tz) : "yesterday 04:00") + " (just right of 12 o'clock) round to now (just left), "
                + "the weekday at each midnight. Lanes from the sphere out: A asleep, H heart, L load, S stress; one block = half an hour. Brighter = more of it (H: further above your usual); "
                + "striped = less certain; dotted line = when you usually have it; dots on the rim = your markers and ECG readings (tap one for its name)."));
        return r;
    }

    // ------------------------------------------------------------------ RECOVERY: the 30-night ring (the pill 'Show the 30-night ring', or until the sphere has loaded)
    static final String[] REC_PART_TEXT = {
            "last night's HRV (RMSSD) from the wrist's beat intervals, pulse-locked seconds only. Higher than your usual counts better.",
            "last night's lowest 5-minute heart rate asleep. Lower than your usual counts better.",
            "last night's light + deep + REM. More than your usual counts better.",
            // was: "last night's breaths a minute (its middle value). Higher than your usual counts worse; lower gets no credit.",      // 0.141.0 SLEEPPOLISH (was)
            "last night's breaths a minute (its middle value), from your beats and, where those are unclear, from wrist movement. Higher than your usual counts worse; lower gets no credit.",      // 0.141.0 SLEEPPOLISH (E): the source of the night value
            "last night's wrist skin temperature asleep, after the warm-up; relative only (room and bedding move it). Warmer than your usual counts worse; cooler gets no credit." };

    static List<Row> recovery30(List<RecoveryV2.RingNight> nights, int span) {
        List<Row> r = new ArrayList<>();
        int n = nights == null ? 0 : nights.size(); int[] cnt = new int[4];
        for (int i = 0; i < n; i++) cnt[nights.get(i).band]++;
        RecoveryV2.RingNight last = n > 0 ? nights.get(n - 1) : null;
        boolean sc = last != null && last.res.scored();
        r.add(num(sc ? Math.round(last.res.score) + "%" : DASH, sc ? RecoveryV2.bandName(last.band).toLowerCase(Locale.UK) : "not scored", "Recovery", recoveryText(sc), DailyViews.RING_RECOVERY));
        r.add(lane(cnt[3] + " / " + cnt[2] + " / " + cnt[1], "nights", "R, the nights",
                "recovered / partly / not recovered nights of the last " + span + " (" + recBands() + "). Nearest the sphere, each night in its band's colour.", INK));
        for (int q = 0; q < RecoveryV2.LANE_PART.length; q++) {
            RecoveryV2.Part P = last == null ? null : last.res.parts[RecoveryV2.LANE_PART[q]];
            boolean v = P != null && !Double.isNaN(P.value);
            String sub = !v ? "no value" : (P.id == RecoveryV2.SLEEP ? "" : RecoveryV2.UNIT[P.id]) + (P.hasUsual() ? (P.id == RecoveryV2.SLEEP ? "" : " · ") + LaneRingLayout.shortTier(P) : "");
            int c = last == null ? LaneRingLayout.PALE : LaneRingLayout.catCol(last.cat[q]);
            r.add(lane(v ? RecoveryV2.valueText(P.id, P.value) : DASH, sub, LaneRingLayout.REC_LANE[q + 1],
                    REC_PART_TEXT[q] + " " + pct(RecoveryV2.WEIGHT[RecoveryV2.LANE_PART[q]]) + " of the score.", c));
        }
        r.add(ring("The last " + span + " nights, oldest just right of 12 o'clock, last night just left; dates on Mondays. R (nearest the sphere): each night's band. "
                + "V H S B T: each input against your usual of the " + ri(UsualRule.DAYS) + " days before that night: faint grey within, green better, magenta worse, rust lower but not counted; "
                // was: + "brighter = clearly outside, dimmer = a little. Striped = less certain (part of the night missing, or beats on under " + ri(RecoveryV2.COVER_HALF) + " % of it)."));      // 0.141.0 SLEEPPOLISH (was)
                + "brighter = clearly outside, dimmer = a little. Striped = less certain (part of the night missing, beats on under " + ri(RecoveryV2.COVER_HALF) + " % of it, or B with breathing found in under " + ri(100 * RecoveryV2.BR_SHARE_FULL) + " % of it)."));      // 0.141.0 SLEEPPOLISH (D)
        return r;
    }

    /** The Research switch's Recovery version 1 (a dot ring: no lanes, no chips). */
    static List<Row> recoveryV1(String big, String cap) {
        List<Row> r = new ArrayList<>();
        r.add(num(big, cap, "Recovery (version 1)", "the older rule, on while the Research switch says so: last night's resting heart rate and HRV against your " + TodayModel.MIN_BASELINE
                + " to " + TodayModel.MAX_BASELINE + " earlier nights. " + cap1(recBands()) + ".", DailyViews.RING_RECOVERY));
        return r;
    }

    // ------------------------------------------------------------------ EFFORT: zone minutes from waking (or 04:00) to now
    static final int[] ZONE_LO = { 0, 50, 60, 70, 80, 90 };      // % of your maximum heart rate (= the Effort page's zone rows)
    /** Zones of Effort lane k: 0 = zones 4-5, 1 = zone 3, 2 = zone 2, 3 = zone 1. */
    static int[] laneZones(int k) { return k == 0 ? new int[] { 4, 5 } : new int[] { 4 - k, 4 - k }; }
    /** "70 to 79 % of your maximum heart rate (120 to 136 bpm)", as the Effort page's rows round them. */
    static String zoneWords(int zLo, int zHi, int maxHr) {
        String b = maxHr > 0 ? " (" + Math.round(ZONE_LO[zLo] * maxHr / 100f) + (zHi == 5 ? " bpm and over)" : " to " + (Math.round(ZONE_LO[zHi + 1] * maxHr / 100f) - 1) + " bpm)") : "";
        return zHi == 5 ? ZONE_LO[zLo] + " % of your maximum heart rate or more" + b : ZONE_LO[zLo] + " to " + (ZONE_LO[zHi + 1] - 1) + " % of your maximum heart rate" + b;
    }

    static List<Row> effort(TodayModel.Day day, TimeZone tz) {
        List<Row> r = new ArrayList<>();
        if (day == null) return plain(1, DASH, "of 21 today");
        tz = tz == null ? TimeZone.getDefault() : tz;
        String t0 = StageRingLayout.clock(day.dayStart, tz);
        r.add(num(String.format(Locale.UK, "%.1f", day.effort), "of 21 today", "Effort", "how hard your heart has worked since " + t0 + " (waking, or 04:00), 0 to 21. Today: "
                + String.format(Locale.UK, "%.1f", day.trimp) + " load points (each minute adds its zone number). " + effortCurve() + ": the top flattens, so twice the work is not twice the number.",
                DailyViews.RING_EFFORT));
        double[] load = new double[4]; int[] mins = new int[4];
        byte[] z = day.zoneByMin; int n = z == null ? 0 : z.length;
        for (int i = 0; i < n; i++) { int ln = LaneRingLayout.laneOfZone(z[i]); if (ln < 0) continue; mins[ln]++; load[ln] += z[i]; }
        // was: double tot = Math.max(1.0, day.trimp);      // 0.155.0 SHARE100 (was)
        double tot = Math.max(1.0, Math.max(day.trimp, load[0] + load[1] + load[2] + load[3]));      // 0.155.0 SHARE100
        String[] name = { "Zone 4–5", "Zone 3", "Zone 2", "Zone 1" }; int[] col = { LaneRingLayout.HOT, LaneRingLayout.MID, LaneRingLayout.CALM, LaneRingLayout.SAND };
        for (int k = 0; k < 4; k++) {
            int[] zz = laneZones(k);
            r.add(lane(LaneRingLayout.hm(mins[k] * 60L), Math.round(100.0 * load[k] / tot) + " % of the load", name[k],
                    "minutes at " + zoneWords(zz[0], zz[1], day.maxHr) + "; each adds " + (zz[0] == zz[1] ? zz[0] + (zz[0] == 1 ? " load point." : " load points.") : "4 or 5 load points."), col[k]));
        }
        r.add(ring("From " + t0 + " (waking, or 04:00; just right of 12 o'clock) round to now; ticks are clock hours. One lane per zone, zones 4 and 5 nearest the sphere; "
                + "zone 0" + (day.maxHr > 0 ? " (under " + Math.round(0.50 * day.maxHr) + " bpm)" : "") + " adds nothing and stays empty. Striped = walking minutes (" + MgCalibrations.WALK_SPM
                + " or more steps), zoned at heart rate minus 24 (the wrist reads high when walking)."));
        return r;
    }

    // ------------------------------------------------------------------ ACTIVE: moving / still / asleep by the minute from 04:00 (the page's own lane model)
    static final String[] ACT_TEXT = { "minutes the Activity detector called moving.", "awake minutes without moving.", "minutes the strap called asleep since 04:00." };

    static List<Row> active(LaneRingLayout.Model m) {
        List<Row> r = new ArrayList<>();
        if (m == null) return plain(2, DASH, "no data");
        r.add(num(m.big, m.sub, "Active", "your moving time today (all day, not workouts), hours:minutes, against your goal (Activity > Settings). A minute is moving when your heart rate is "
                + "more than 10 % of the way from resting to maximum and the wrist moves, or the wrist clearly moves. Sleep is left out.", DailyViews.RING_ACTIVE));
        int nl = Math.min(3, m.lanes.length); int[] mins = new int[3];
        for (LaneRingLayout.Blk b : m.blocks) if (b.lane >= 0 && b.lane < 3) mins[b.lane] += (int) Math.round((b.e - b.s) / 60.0);
        int tot = mins[0] + mins[1] + mins[2];
        for (int k = 0; k < nl; k++)
            r.add(lane(LaneRingLayout.hm(mins[k] * 60L), Math.round(100.0 * mins[k] / Math.max(1, tot)) + " % of logged", m.lanes[k].name, ACT_TEXT[k], m.lanes[k].col));
        r.add(ring("From 04:00 (just right of 12 o'clock) round to now; ticks are clock hours. Each minute in its own lane: moving nearest the sphere, then still, then asleep. "
                + "No stripes (the detector gives no certainty); empty = no records."));
        return r;
    }

    // ------------------------------------------------------------------ SLEEP: the night ring (NightRingView) and its stage chips
    static final String[] STAGE_TEXT = { "awake time inside the night.", "light sleep, as estimated; waking the estimate is unsure of counts here.", "deep sleep, as estimated.", "REM sleep, as estimated." };

    static List<Row> sleep(String big, String cap, long[] stageSecs, double goalH) {
        List<Row> r = new ArrayList<>();
        r.add(num(big, cap, "Sleep", "last night plus naps (20 minutes or more) as a share of your sleep goal" + (goalH > 0 ? " of " + String.format(Locale.UK, "%.1f", goalH) + " h" : "")
                + " (You > Your numbers). Hours asleep are the firm number; the stages below are estimates from heart rate and movement, not brain waves.", DailyViews.RING_SLEEP));
        long[] secs = stageSecs == null || stageSecs.length < 4 ? new long[4] : stageSecs;
        int[] p = StageRingLayout.percents(secs);
        for (int k = 0; k < 4; k++) {
            int st = StageRingLayout.LANE_STAGE[k];
            r.add(lane(StageRingLayout.hmShort(secs[st]), p[st] + "% of the night", StageRingLayout.NAME[st], STAGE_TEXT[st], StageRingLayout.COL[st]));
        }
        r.add(ring("Bedtime just right of 12 o'clock, round to waking just left; ticks are clock hours. Lanes from the sphere out: deep, light, REM, awake. "
                + "Striped = the stage estimate is less certain there (under " + ri(100 * StageRingLayout.SURE_MIN) + " %)."));
        return r;
    }

    // ------------------------------------------------------------------ STRESS: high / medium / low from 04:00 (the StressSource the ring is drawn from)
    static final String[] STRESS_LANE_TEXT = { "minutes scored 50 or more.", "minutes scored 20 to 49; hard work is held here at most.", "minutes scored under 20." };

    static List<Row> stress(StressSource src) {
        List<Row> r = new ArrayList<>();
        if (src == null) return plain(4, DASH, "not scored");
        int t = src.today();
        r.add(num(t >= 0 ? String.valueOf(t) : DASH, LaneRingLayout.stressSub(t, src.week(), src.level()), "Stress", "today's average stress so far, 0 to 100 (needs "
                + StressV3.MIN_TODAY_MIN + " scored minutes): how far your heart rate sat above what yours usually is for the same steps, arm work, wrist position and time of day. "
                + "Low under 20, medium 20 to 49, high 50 and over. The " + LaneRingLayout.STRESS_WEEK + " is the plain average of the 7 days before yesterday. It says 'above your usual for this load', not why.",
                DailyViews.RING_STRESS));
        long ds = src.dayStart(), now = Math.max(src.now(), ds + 60L); long[] secs = new long[3];
        for (long[] q : src.runs(ds, now)) { int ln = (int) q[2]; if (ln < 0 || ln > 2) continue; secs[ln] += Math.max(0L, Math.min(q[1], now) - q[0]); }
        long tot = secs[0] + secs[1] + secs[2];
        String[] name = { "High", "Medium", "Low" }; int[] col = { LaneRingLayout.HOT, LaneRingLayout.MID, LaneRingLayout.CALM };
        for (int k = 0; k < 3; k++) r.add(lane(LaneRingLayout.hm(secs[k]), Math.round(100.0 * secs[k] / Math.max(1L, tot)) + " % of the ring", name[k], STRESS_LANE_TEXT[k], col[k]));
        boolean v3 = src.version() >= 3;
        r.add(ring("From 04:00 (just right of 12 o'clock) round to now; ticks are clock hours. Lanes from the sphere out: high, medium, low"
                + (v3 ? ", drawn in runs of 3 minutes or more. Striped = less certain (hard work, recovering after it, walking, a patchy minute). " : ", per 5 minutes. ")
                + "Faint track only = not scored: asleep and the first hour after waking."));
        return r;
    }

    // ------------------------------------------------------------------ FATIGUE: the last 14 days at this clock time, lanes = its four groups
    static List<Row> fatigue(FatigueV2.Result[] days) {
        List<Row> r = new ArrayList<>();
        int n = days == null ? 0 : days.length;
        FatigueV2.Result f = n > 0 ? days[n - 1] : null;
        boolean sc = f != null && f.scored();
        r.add(num(sc ? String.valueOf(f.rounded()) : DASH, sc ? f.level() : "not scored", "Fatigue", fatigueText(false, f == null ? Double.NaN : f.addedToday), DailyViews.RING_FATIGUE));
        for (int k = 0; k < 4; k++) {
            int g = LaneRingLayout.FAT_LANE_GROUP[k];
            double lv = f == null ? Double.NaN : f.lane[g], pts = f == null ? Double.NaN : f.lanePts[g];
            boolean has = !Double.isNaN(lv);
            r.add(lane(has ? String.valueOf(Math.round(lv)) : DASH, !has ? "not worked out" : sc && !Double.isNaN(pts) ? n1(pts) + " pts" : "",
                    FatigueV2.GROUP_NAME[g], "up to " + fatGroupPts(g) + " points when every part is there (more when a part has no value: its weight goes to the parts present), from " + FAT_GROUP_WHAT[g] + ". 0 to 100 = how far worse than your usual; the points are what it adds to Fatigue.",
                    LaneRingLayout.FAT_COL[k]));
        }
        r.add(ring((n > 0 ? "The last " + n + " days" : "Up to the last " + HealthModel.FAT_DAYS + " days") + ", the oldest just right of 12 o'clock, today (now) just left; each day judged at this same clock time. Lanes from the sphere out: sleep, work load, "
                + "body signs, day stress. Brighter = more worse than your usual; thin line = worked out and 0; empty = not worked out; striped = fewer data. The dot on the tick circle = that "
                + "day's level: teal under " + ri(RingRules.FAT_LOW_BELOW) + ", olive " + ri(RingRules.FAT_LOW_BELOW) + " to " + (ri(RingRules.FAT_HIGH_FROM) - 1) + ", magenta "
                + ri(RingRules.FAT_HIGH_FROM) + " and over."));
        return r;
    }

    // ------------------------------------------------------------------ HEART WATCH: rest windows of the last 24 h
    static String tierWord(int t) { return t == AlertEngine.CHECK ? "CHECK" : t == AlertEngine.WATCH ? "WATCH" : t == AlertEngine.GREEN ? "usual" : "not enough data"; }      // = the Heart Watch page's words

    static List<Row> heartWatch(AlertEngine.Result a) {
        List<Row> r = new ArrayList<>();
        int tier = a == null ? AlertEngine.NONE : a.tier;
        r.add(num(a == null ? DASH : a.big(), a == null ? "not scored" : a.caption(), "Heart Watch", "the highest of three checks against your own record: pulse rhythm at rest (last "
                + (AlertEngine.SPAN_S / 3600L) + " hours), heart rate at rest now, night signs against your usual. OK = nothing unusual, WATCH = worth watching, CHECK = take a closer look. "
                + "It never names a condition." + (a == null ? "" : " Now: pulse rhythm " + tierWord(a.rhythm.tier) + ", heart rate at rest " + tierWord(a.rest.tier) + ", night signs " + tierWord(a.drift.tier) + "."),
                DailyViews.heartColor(tier)));
        int[] cnt = new int[3];
        if (a != null) for (long[] w : a.win24) { int fl = (int) w[4], ln = (fl & 2) != 0 ? 0 : (fl & 16) != 0 ? 1 : (fl & 4) != 0 ? 2 : -1; if (ln >= 0) cnt[ln]++; }
        String[] name = { "Irregular", "Early beats", "Regular" }; int[] col = { LaneRingLayout.HOT, LaneRingLayout.MID, LaneRingLayout.CALM };
        String[] what = { "5-minute rest windows with an irregular pulse in the last 24 hours. Over " + (AlertEngine.SPAN_S / 3600L) + " hours: " + AlertEngine.WATCH_IRR + " or more = WATCH; "
                + AlertEngine.CHECK_RUN + " in a row or " + AlertEngine.CHECK_IRR + " or more = CHECK.", "rest windows with an early-beat pattern; shown, not counted.", "still, clean rest windows with a regular pulse." };
        for (int k = 0; k < 3; k++) r.add(lane(String.valueOf(cnt[k]), (cnt[k] == 1 ? "window" : "windows") + " · " + LaneRingLayout.hm(cnt[k] * (long) AlertEngine.WIN_S), name[k], what[k], col[k]));
        r.add(ring("The last 24 hours, just right of 12 o'clock round to now; ticks are clock hours. Each 5-minute rest window with a clean enough pulse in its own lane: irregular nearest the "
                + "sphere, then early beats, then regular. Empty = not judged (moving, poor signal). A screen from the pulse, not an ECG."));
        return r;
    }

    // ------------------------------------------------------------------ TRENDS: the big Trends ring (TrendsScreen opened from Today's ring)
    static List<Row> trends(TrendsRing.Model m) {
        List<Row> r = new ArrayList<>();
        r.add(num(TrendsRing.big(m), TrendsRing.cap(m), "Trends", "how many of your measures are clearly outside your usual now: more than one band width beyond the middle half of your own values "
                + "in the " + ri(TrendStats.USUAL_DAYS) + " days before (ECG: the middle 80 % of comparable readings, and beyond the reading's own error), of those that could be judged.", TrendsRing.COLOR));
        boolean k = m != null;
        int inside = k ? m.judged - m.clear - m.slight : 0, not = k ? m.learning + m.old + m.none : 0;
        r.add(lane(k ? String.valueOf(inside) : DASH, "inside", "Inside your usual", "dots on the rim (white): measures inside the middle of your own values.", INK));
        r.add(lane(k ? String.valueOf(m.slight) : DASH, "not counted", "Slightly outside", "up to one band width beyond your usual: drawn softer, not counted.", HealthViews.GOLD));
        r.add(lane(k ? String.valueOf(not) : DASH, "not judged", "Hollow", "still learning your usual (" + TrendStats.USUAL_MIN + " values in the " + ri(TrendStats.USUAL_DAYS)
                + " days before), newest value not recent (nights over 3 days, ECG over 10), or no values yet. Not counted.", MUT));
        r.add(ring("One dot per measure, always in the same place (names round the ring). On the rim = inside your usual; inward = below it, outward = above it, by up to "
                + ri(TrendsRing.CAP) + " band widths. Green the better way, amber the other way, grey-teal where neither way is better, white inside; softer = only slightly outside; hollow = not counted."));
        return r;
    }

    // ------------------------------------------------------------------ a page that still shows the dot ring (no lane model yet): its number only
    static final String[] PLAIN_TEXT = {
            null,
            "how hard your heart has worked since you woke (or 04:00), 0 to 21. Load points: each minute adds its heart-rate zone; " + effortCurve() + ".",
            "your moving time today (all day, not workouts), hours:minutes, against your goal (Activity > Settings).",
            "last night plus naps as a share of your sleep goal (You > Your numbers). Hours asleep are the firm number.",
            "today's average stress so far, 0 to 100: how far your heart rate sat above what yours usually is for the same movement and time of day. Low under 20, medium 20 to 49, high 50 and over.",
            null,
            "the highest of three checks against your own record: pulse rhythm at rest, heart rate at rest now, night signs against your usual. It never names a condition." };
    static final String[] PLAIN_LABEL = { "Recovery", "Effort", "Active", "Sleep", "Stress", "Fatigue", "Heart Watch" };

    /** Ring i (0 recovery .. 6 heart watch) drawn as the dot ring with only its number and caption (big / cap as the page passes them to the ring view). */
    static List<Row> plain(int i, String big, String cap) {
        List<Row> r = new ArrayList<>();
        i = Math.max(0, Math.min(6, i));
        String t = i == 0 ? recoveryText(big != null && !DASH.equals(big)) : i == 5 ? fatigueText(false, Double.NaN) : PLAIN_TEXT[i];
        r.add(num(big == null ? DASH : big, cap == null ? "" : cap, PLAIN_LABEL[i], t, DailyViews.RING_COLORS[i]));
        return r;
    }

    /** Every string of the rows (tests: no NaN, no 'null', no stray format codes). */
    static String all(List<Row> rows) { StringBuilder b = new StringBuilder(); for (Row x : rows) b.append(x.value).append('|').append(x.sub).append('|').append(x.label).append('|').append(x.text).append('\n'); return b.toString(); }
}
