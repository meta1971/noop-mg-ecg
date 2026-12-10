package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/** DailyData.fill: the phone's lists (HealthModel.Data) into the daily sphere's input, on 7 synthetic days. NOT a check against his days. */
public final class DailyDataTest {
    private DailyDataTest() {}

    static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    static final long T0 = DailySphereTest.T0, A0 = DailySphereTest.A0, NOW = DailySphereTest.NOW, DS = A0 + 86400L;

    static StressV3.Minute min(long t, int steps, float hr, int score) {
        StressV3.Minute m = new StressV3.Minute(); m.t = t; m.sec = 60; m.hrN = 45; m.steps = steps; m.hr = hr; m.score = score; m.awake = true; return m;
    }

    static HealthModel.Data data() {
        HealthModel.Data d = new HealthModel.Data();
        StressV3.Result sr = new StressV3.Result();
        for (long t = A0 - 6 * 86400L; t <= NOW; t += 60L) {
            int ch = DailySphere.clockHour(t, UTC), steps = 0; float hr = 60f; int score = -1;
            boolean yday = t >= A0 && t < DS;
            if (yday && ch == 10) hr = 72f;                         // yesterday 10:00: 12 bpm over usual
            if (yday && ch == 14) steps = 50;                       // yesterday 14:00: walking, no still minutes
            if (t >= DS && ch == 10) hr = 66f;
            if (ch >= 7 && ch <= 22) score = 10;                    // waking hours scored, low
            if (ch == 11 && DailySphere.dow(t, UTC) >= 0) { long mm = (t / 60L) % 60L; score = mm < 30 ? 60 : 30; }       // 11:00-11:30 high, 11:30-12:00 medium
            sr.all.add(min(t, steps, hr, score));
        }
        d.stress3 = sr;
        d.dayLoads = new ArrayList<>();
        for (int k = 0; k <= 6; k++) {
            DayLoad.Row r = new DayLoad.Row(); r.day = A0 - k * 86400L; r.nRec = 1000; r.steps = 9000 + k; r.effort = 20 + k; r.stressMean = 30 + k;
            r.loadH[5] = 10; r.loadH[6] = 10; r.loadH[7] = 8; d.dayLoads.add(r);
        }
        d.day = new TodayModel.Day(); d.day.dayStart = DS; d.day.newestTs = NOW; d.day.trimpHour[5] = 7; d.day.steps = 4321; d.day.effort = 33;
        d.nights = new ArrayList<>();
        for (int k = 0; k < 5; k++) {
            TodayModel.NightStat s = new TodayModel.NightStat(); s.bed = T0 - 5400L - k * 86400L; s.end = s.bed + 8 * 3600L; s.tstH = k == 0 ? 6.5 : 7.0; d.nights.add(s);
        }
        d.rings[0] = new LaneRingLayout.Model(); d.rings[0].big = "67"; d.rings[0].sub = "recovered"; d.rings[0].frac = 0.67f; d.rings[0].col = LaneRingLayout.CALM;
        d.rings[5] = new LaneRingLayout.Model(); d.rings[5].big = "23"; d.rings[5].sub = "low"; d.rings[5].frac = 0.23f; d.rings[5].col = LaneRingLayout.CALM;
        HealthModel.Reading in1 = new HealthModel.Reading(); in1.timeMs = (T0 + 9 * 3600L) * 1000L; in1.hr = "72";
        HealthModel.Reading out1 = new HealthModel.Reading(); out1.timeMs = (A0 - 100L) * 1000L;
        d.readings.add(in1); d.readings.add(out1);
        return d;
    }

    public static void main(String[] a) {
        T.suite("DailyDataTest");
        HealthModel.Data d = data();
        List<DailySphere.Mark> mk = new ArrayList<>(); mk.add(new DailySphere.Mark(T0 + 8 * 3600L, "Caffeine", LaneRingLayout.MID));
        byte[] sleep = new byte[(int) ((NOW - A0) / 60L) + 2];
        DailySphere.In in = DailyData.fill(d, A0, NOW, UTC, sleep, mk);
        // heart
        T.near("still heart rate, yesterday 10:00", 72.0, in.stillHr[6], 1e-9);
        T.near("still heart rate, today 10:00", 66.0, in.stillHr[30], 1e-9);
        T.ok("walking hour has no still heart rate", Double.isNaN(in.stillHr[10]));
        T.ok("an hour that has not happened yet has none", Double.isNaN(in.stillHr[in.stillHr.length - 1]) || in.stillHr.length == 36);
        T.near("usual still heart rate at 10:00", 60.0, in.usualHr[10], 1e-9);
        T.eq("usual 10:00 rests on 6 days", 6, in.usualHrDays[10]);
        T.near("heart now = the newest hour with a value (14:00 today: the 15:00 hour has one minute)", 60.0, in.heartNow, 1e-9);
        T.near("heart usual now", 60.0, in.heartUsualNow, 1e-9);
        // stress
        int i11 = (int) ((T0 - 13 * 3600L - A0) / 60L);
        T.eq("stress minute 11:00 yesterday = high", 3, (int) in.stress[i11]); T.eq("stress minute 11:30 = medium", 2, (int) in.stress[i11 + 30]); T.eq("stress minute 12:00 = low", 1, (int) in.stress[i11 + 60]);
        T.ok("unscored minute = none", in.stress[0] == 0);
        T.ok("usual stress hours: 11 only", in.usualStressHrs[11] && !in.usualStressHrs[12] && !in.usualStressHrs[9]);
        T.eq("stress high minutes today", 30, in.stressHighMin); T.near("stress high usual", 30.0, in.stressHighUsual, 1e-9);
        // load
        T.near("yesterday load hour 5", 10.0, in.loadH[5], 1e-9); T.near("today load hour 5 (index 29)", 7.0, in.loadH[29], 1e-9);
        T.near("heavy hour = 90th percentile of hours with load", 10.0, in.loadHeavy, 1e-9);
        T.ok("usual load hours 09-11", in.usualLoadHrs[9] && in.usualLoadHrs[10] && in.usualLoadHrs[11] && !in.usualLoadHrs[12] && !in.usualLoadHrs[8]);
        T.near("load so far today", 7.0, in.loadSoFar, 1e-9); T.near("load usual so far", 28.0, in.loadUsualSoFar, 1e-9);
        // nights
        T.eq("usual bed 22:30", 37800L, in.usualBedAfterNoon); T.eq("usual time in bed 8 h", 28800L, in.usualSleepLen);
        T.near("last night asleep", 390.0, in.asleepMin, 1e-9); T.near("usual asleep", 420.0, in.usualAsleepMin, 1e-9);
        // sphere
        T.ok("recovery scored", in.recScored && "67".equals(in.recBig) && in.recFrac == 0.67f); T.ok("fatigue scored", in.fatScored && "23".equals(in.fatBig));
        DailySphere.In bare = DailyData.fill(new HealthModel.Data(), A0, NOW, UTC, null, new ArrayList<DailySphere.Mark>());
        T.ok("nothing on the phone = nothing scored", !bare.recScored && !bare.fatScored && Double.isNaN(bare.loadHeavy) && bare.stressHighMin < 0);
        T.eq("nothing on the phone still builds a model", 0, DailySphere.model(bare).blocks.size());
        // marks, Z
        T.eq("marks: yours + the one ECG reading in the window", 2, in.marks.size()); T.ok("ECG mark is named with its heart rate", in.marks.get(1).name.equals("ECG reading, 72 bpm"));
        T.eq("Z: yesterday steps", 9000.0, in.dayA.steps); T.eq("Z: today steps", 4321.0, in.dayB.steps); T.eq("Z: yesterday ECG", 0, in.dayA.ecg); T.eq("Z: today ECG", 1, in.dayB.ecg);
        T.ok("Z: today mean stress worked out", in.dayB.stress > 0 && in.dayB.stress < 60); T.near("Z: still heart rate today = median of the hours", 60.0, in.dayB.stillHr, 1e-9);
        // and the model it makes
        LaneRingLayout.Model m = DailySphere.model(in);
        int heart = 0, load = 0, stress = 0; for (LaneRingLayout.Blk b : m.blocks) { if (b.lane == 1) heart++; if (b.lane == 2) load++; if (b.lane == 3) stress++; }
        T.eq("model: heart blocks (34 hours with a value x 2)", 68, heart);
        int bright = 0; for (LaneRingLayout.Blk b : m.blocks) if (b.lane == 1 && b.alpha > DailySphere.A_LO + 0.3f) bright++;
        T.eq("model: the two raised hours are the bright ones (+12 and +6 bpm)", 4, bright); T.eq("model: load blocks (yesterday 9, 10, 11 and today 9 = 4 hours x 2)", 8, load);
        T.eq("model: stress blocks (yesterday and today 11:00-12:00)", 4, stress);

        // 0.128.0: the Asleep 'usual' rests on the NEWEST 14 nights in the 30 days before last night, oldest-first list (as HealthModel sorts it), a 3-night gap, 30 old nights beyond 30 days
        HealthModel.Data hd = new HealthModel.Data(); hd.nights = new ArrayList<>();
        long lastBed = T0 - 5400L;                                                          // last night 22:30-06:30
        for (int k = 60; k >= 0; k--) {
            if (k >= 3 && k <= 5) continue;                                                 // the gap
            if (k >= 21 && k <= 30) continue;                                               // nothing between 21 and 30 days back
            TodayModel.NightStat s = new TodayModel.NightStat();
            boolean old = k > 30;
            s.bed = old ? T0 + 3600L - k * 86400L : lastBed - k * 86400L;                   // old nights: bed 01:00, 9 h in bed; recent: 22:30, 8 h
            s.end = s.bed + (old ? 9 : 8) * 3600L;
            s.tstH = k == 0 ? 6.5 : old ? 9.5 : 6.0 + 0.1 * k;                              // recent nights 6.1, 6.2, 6.6 ... 8.0 h, every one different
            hd.nights.add(s);
        }
        TodayModel.NightStat part = new TodayModel.NightStat(); part.bed = lastBed - 86400L + 600L; part.end = part.bed + 3 * 3600L; part.tstH = 2.0; part.partial = true; hd.nights.add(part);      // a partial night: left out
        DailySphere.In hn = DailyData.fill(hd, A0, NOW, UTC, null, new ArrayList<DailySphere.Mark>());
        T.near("asleep usual: last night 6.5 h", 390.0, hn.asleepMin, 1e-9);
        T.near("asleep usual = median of nights 1, 2, 6..17 days back (7.0 and 7.1 h -> 423 min; the oldest 14 gave 570, all 17 recent 432)", 423.0, hn.usualAsleepMin, 1e-6);
        T.eq("dotted line on the same nights: bed 22:30 (all nights ever stored gave 01:00)", 37800L, hn.usualBedAfterNoon);
        T.eq("dotted line on the same nights: 8 h in bed (all nights gave 9 h)", 28800L, hn.usualSleepLen);
        HealthModel.Data od = new HealthModel.Data(); od.nights = new ArrayList<>();
        for (int k = 45; k >= 0; k -= 1) { if (k > 0 && k < 31) continue; TodayModel.NightStat s = new TodayModel.NightStat(); s.bed = lastBed - k * 86400L; s.end = s.bed + 8 * 3600L; s.tstH = k == 0 ? 6.5 : 9.0; od.nights.add(s); }
        DailySphere.In on = DailyData.fill(od, A0, NOW, UTC, null, new ArrayList<DailySphere.Mark>());
        T.ok("only nights older than 30 days: no usual on the chip and no dotted line", Double.isNaN(on.usualAsleepMin) && on.usualBedAfterNoon == -1L && on.asleepMin == 390.0);
        // review 0.128.0: exactly 3 earlier nights is enough; the 30-day edge counts from last night's bed, not from now; a night over 16 h in bed is not in the chip's usual
        for (int sc = 0; sc < 3; sc++) {
            HealthModel.Data ed = new HealthModel.Data(); ed.nights = new ArrayList<>();
            long xb = sc == 1 ? lastBed - 30 * 86400L + 3600L : lastBed - 4 * 86400L;          // sc 1: inside 30 days of last night's bed, outside 30 days of now
            long[] eb = { xb, lastBed - 3 * 86400L, lastBed - 2 * 86400L, lastBed - 86400L, lastBed };
            double[] et = { 9.0, 7.0, 7.2, 7.4, 6.5 };
            for (int q = 0; q < eb.length; q++) {
                if (sc == 0 && q == 0) continue;
                TodayModel.NightStat s = new TodayModel.NightStat(); s.bed = eb[q]; s.end = s.bed + (sc == 2 && q == 0 ? 17 : 8) * 3600L; s.tstH = et[q]; ed.nights.add(s);
            }
            DailySphere.In en = DailyData.fill(ed, A0, NOW, UTC, null, new ArrayList<DailySphere.Mark>());
            T.near(sc == 0 ? "asleep usual: exactly 3 earlier nights is enough (7.2 h)" : sc == 1 ? "asleep usual: 30 days counted from last night's bed (the 9 h night counts: 7.3 h)"
                    : "asleep usual: a night of 17 h in bed is left out of the chip's usual (7.2 h)", sc == 1 ? 438.0 : 432.0, en.usualAsleepMin, 1e-6);
        }

        // a clock-change day: today's day start is 04:00 LOCAL (25 h after yesterday's 04:00 here), and today's load goes to the hours from there
        TimeZone lon = TimeZone.getTimeZone("Europe/London");
        long ca0 = DailySphereTest.at(lon, 2026, 10, 24, 4, 0), cds = DailySphereTest.at(lon, 2026, 10, 25, 4, 0), cnow = DailySphereTest.at(lon, 2026, 10, 25, 12, 0);
        HealthModel.Data cd = new HealthModel.Data();
        cd.day = new TodayModel.Day(); cd.day.dayStart = cds; cd.day.newestTs = cnow; for (int h = 0; h < 24; h++) cd.day.trimpHour[h] = h + 1;
        DailySphere.In cin = DailyData.fill(cd, ca0, cnow, lon, null, new ArrayList<DailySphere.Mark>());
        T.eq("clock change: today starts 25 h after yesterday's 04:00", 25L, (cds - ca0) / 3600L);
        T.ok("clock change: the hour before today's start has no today's load", Double.isNaN(cin.loadH[24]));
        T.near("clock change: today's first hour of load is at hour 25 of the window", 1.0, cin.loadH[25], 1e-9);
        T.near("clock change: today's 8th hour", 8.0, cin.loadH[32], 1e-9);
        System.exit(T.done());
    }
}
