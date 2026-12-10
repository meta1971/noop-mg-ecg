package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;
import java.util.regex.Pattern;

/**
 * ENERGY (0.127.0, agent E): EnergyModel = the design model t4/energy/energy_model.py to 1e-6 per minute on its synthetic workday (fixture energy_day.txt, written by
 * energy_model.py: synth_day('work', 11, 1.0) with a night gap 00:30-00:40, flex and walk factor from that day), hand-checked minutes (a sleep minute, a Keytel minute, an ACSM walking
 * minute, a movement minute, no record), food (TEF), the range's order, the medicine switch, lock gating (only lock-lost minutes change), the two movement scales, the day assembly
 * (need, usual workday, bins, parts) and the work-hours parser. Run from the repository root.
 * E2 (review fixes, 9 Dec): section 12 - the Activity page's load gate (the review's race), the London clock-change days (25 h: Sat 24 Oct 2026; 23 h: the 04:00 day of Sat 28 Mar 2026,
 * which ends Sun 29 Mar 04:00 BST), the heart-rate guards (rest 35-110, max 20 above it; profile max 90 / rest 90), the capped bar scale, the floored lock-lost minute (= energy_model.py),
 * the words, and the guards the review's surviving mutants showed untested.
 */
public final class EnergyModelTest {
    private EnergyModelTest() {}

    static final String FIXTURE = "app/src/test/java/com/noop/mgecg/energy_day.txt";

    /** The fixture: P, F, R lines and one M line per minute. */
    static final class Fix {
        double w, h, age, hrMax, rhr, vo2; boolean male, vo2Est, med;
        double flex, hiRest, loEx, walkCal; int walkN; double rmrDay, rmr, modelFlex, base, total;
        EnergyModel.Minute[] mins = new EnergyModel.Minute[1440]; double[] c = new double[1440]; String[] src = new String[1440]; boolean[] lost = new boolean[1440];
    }

    static double d(String s) { return "nan".equals(s) ? Double.NaN : Double.parseDouble(s); }

    static Fix fixture() throws Exception {
        Fix f = new Fix();
        for (String ln : T.lines(FIXTURE)) {
            String[] a = ln.trim().split(" ");
            if (a[0].equals("P")) { f.w = d(a[1]); f.h = d(a[2]); f.age = d(a[3]); f.male = a[4].equals("1"); f.hrMax = d(a[5]); f.rhr = d(a[6]); f.vo2 = d(a[7]); f.vo2Est = a[8].equals("1"); f.med = a[9].equals("1"); }
            else if (a[0].equals("F")) { f.flex = d(a[1]); f.hiRest = d(a[2]); f.loEx = d(a[3]); f.walkCal = d(a[4]); f.walkN = Integer.parseInt(a[5]); }
            else if (a[0].equals("R")) { f.rmrDay = d(a[1]); f.rmr = d(a[2]); f.modelFlex = d(a[3]); }
            else if (a[0].equals("T")) { f.base = d(a[1]); f.total = d(a[2]); }
            else if (a[0].equals("M")) {
                int i = Integer.parseInt(a[1]); EnergyModel.Minute m = new EnergyModel.Minute();
                m.n = Integer.parseInt(a[2]); m.hr = d(a[3]); m.hrN = Integer.parseInt(a[4]); m.lost = d(a[5]); m.steps = Integer.parseInt(a[6]); m.mot = d(a[7]); m.asleep = a[8].equals("1"); m.night = a[9].equals("1");
                f.mins[i] = m; f.c[i] = d(a[10]); f.src[i] = a[11]; f.lost[i] = a[12].equals("1");
            }
        }
        return f;
    }

    static List<EnergyModel.Minute> list(EnergyModel.Minute[] a) { List<EnergyModel.Minute> l = new ArrayList<>(); for (EnergyModel.Minute m : a) l.add(m); return l; }
    static EnergyModel.Minute[] copy(EnergyModel.Minute[] a) {
        EnergyModel.Minute[] o = new EnergyModel.Minute[a.length];
        for (int i = 0; i < a.length; i++) { EnergyModel.Minute m = a[i], c = new EnergyModel.Minute(); c.n = m.n; c.hr = m.hr; c.hrN = m.hrN; c.lost = m.lost; c.steps = m.steps; c.mot = m.mot; c.asleep = m.asleep; c.night = m.night; o[i] = c; }
        return o;
    }
    static EnergyModel.Minute mn(int n, double hr, int hrN, double lost, int steps, double mot, boolean asleep) {
        EnergyModel.Minute m = new EnergyModel.Minute(); m.n = n; m.hr = hr; m.hrN = hrN; m.lost = lost; m.steps = steps; m.mot = mot; m.asleep = asleep; return m;
    }
    static EnergyModel.Profile profile(Fix f) { return EnergyModel.profile(f.w, f.h, f.age, f.male, f.hrMax, f.rhr, f.vo2Est ? Double.NaN : f.vo2, f.med); }

    /** 14 finished copies of the fixture day (weekday k % 7, Monday 0) and the fixture day to 20:00 as today: the days EnergyModel.compute reads. */
    static EnergyModel.In inOf(Fix f, long day0, int upto) {
        EnergyModel.In in = new EnergyModel.In(); in.p = profile(f); in.sc = EnergyModel.G; in.rhrSrc = "test";
        for (int k = 0; k < 15; k++) {
            EnergyModel.DayIn d = new EnergyModel.DayIn(); d.dayStart = day0 + 86400L * k; d.mins = copy(f.mins); d.weekday = k % 7; d.finished = k < 14; d.today = k == 14; d.upto = k < 14 ? 1440 : upto;
            in.days.add(d); if (k < 14) for (EnergyModel.Minute m : d.mins) in.window.add(m);
        }
        in.nowTs = day0 + 86400L * 14 + 60L * upto + 30;
        return in;
    }

    public static void main(String[] args) throws Exception {
        T.suite("EnergyModelTest");
        Fix f = fixture();
        EnergyModel.Profile p = profile(f);

        // 1. the profile and the calibration = Python
        T.near("VO2 max estimate = energy_model (Voutilainen factor x HRmax / RHR)", f.vo2, p.vo2max, 1e-9);
        T.near("step length 0.415 x height", 0.747, p.stepLenM, 1e-12);
        double[] fx = EnergyModel.flexFrom(list(f.mins), EnergyModel.G);
        T.ok("flex HR found", fx != null);
        T.near("flex HR = energy_model", f.flex, fx[0], 1e-9); T.near("90th pct still = energy_model", f.hiRest, fx[1], 1e-9); T.near("10th pct moving = energy_model", f.loEx, fx[2], 1e-9);
        EnergyModel.Model m0 = new EnergyModel.Model(p, fx[0], EnergyModel.central(), 1.0, EnergyModel.G);
        double[] wc = EnergyModel.walkCalFrom(m0, list(f.mins));
        T.near("walk factor = energy_model", f.walkCal, wc[0], 1e-9); T.eq("walk factor minutes = energy_model", f.walkN, (int) wc[1]);
        EnergyModel.Model md = new EnergyModel.Model(p, fx[0], EnergyModel.central(), wc[0], EnergyModel.G);
        T.near("RMR kcal/day (Mifflin) = 1605", 1605.0, md.rmrDay, 1e-9); T.near("RMR kcal/min = energy_model", f.rmr, md.rmr, 1e-12); T.near("model flex = energy_model", f.modelFlex, md.flex, 1e-12);

        // 2. Java = Python per minute on the synthetic workday
        EnergyModel.Run r = EnergyModel.run(md, f.mins, 1440);
        int same = 0, sameSrc = 0, sameLost = 0; double worst = 0;
        for (int i = 0; i < 1440; i++) {
            double e = Math.abs(r.kcal[i] - f.c[i]); worst = Math.max(worst, e); if (e <= 1e-6) same++;
            if (EnergyModel.SRC[r.src[i]].equals(f.src[i])) sameSrc++; if (r.lost[i] == f.lost[i]) sameLost++;
        }
        System.out.println(String.format(java.util.Locale.ROOT, "energy: Java vs Python, largest difference %.3g kcal/min over 1440 minutes", worst));
        T.eq("minutes within 1e-6 kcal of energy_model", 1440, same);
        T.eq("minutes with the same source as energy_model", 1440, sameSrc);
        T.eq("minutes with the same lock-lost flag as energy_model", 1440, sameLost);
        T.near("day sum (no food) = energy_model", f.base, r.base, 1e-6 * 1440);
        int[] cnt = new int[EnergyModel.SRC.length]; for (int i = 0; i < 1440; i++) cnt[r.src[i]]++;
        T.ok("the day uses sleep, rest, hr, steps, borrow and nodata minutes", cnt[EnergyModel.S_SLEEP] > 0 && cnt[EnergyModel.S_REST] > 0 && cnt[EnergyModel.S_HR] > 0 && cnt[EnergyModel.S_STEPS] > 0 && cnt[EnergyModel.S_BORROW] > 0 && cnt[EnergyModel.S_NODATA] > 0);

        // 3. hand-checked minutes
        byte[] s = new byte[1];
        T.near("sleep minute = 1605 / 1440 x 0.95", 1605.0 / 1440.0 * 0.95, md.minute(mn(60, 53, 60, 0, 0, 0.005, true), Double.NaN, s), 1e-12); T.eq("sleep source", (int) EnergyModel.S_SLEEP, (int) s[0]);
        double vo2rest = 1605.0 / 1440.0 / 5.0 * 1000.0 / 74.0;
        double keytel = (-95.7735 + 0.634 * 110 + 0.404 * f.vo2 + 0.394 * 74 + 0.271 * 53) / 4.184, hrr = (vo2rest + (110 - 60) / 111.0 * (f.vo2 - vo2rest)) * 74 / 1000.0 * 5.0;
        T.near("Keytel minute (HR 110, moving, trusted) = mean of Keytel and the %HRR line", 0.5 * (keytel + hrr), md.minute(mn(60, 110, 60, 0, 30, 0.15, false), Double.NaN, s), 1e-9);
        T.eq("Keytel minute source", (int) EnergyModel.S_HR, (int) s[0]);
        T.near("dry run's hand check 3: 6.928 kcal/min", 6.928, 0.5 * (keytel + hrr), 0.0005);
        double cad = 114 * 0.80, speed = cad * 0.747, acsm = (1605.0 / 1440.0 + 0.1 * speed * 74 / 1000.0 * 5.0) * wc[0];
        T.near("ACSM walking minute (114 steps, HR = cadence, lock lost)", acsm, md.minute(mn(60, 114, 60, 0.8, 114, 0.15, false), Double.NaN, s), 1e-9);
        T.eq("walking minute source = steps", (int) EnergyModel.S_STEPS, (int) s[0]);
        T.near("dry run's hand check 2 before the walk factor: 3.635 kcal/min", 3.635, acsm / wc[0], 0.0005);
        T.near("lock-lost, few steps, clear movement: RMR + 2.5 METs", 1605.0 / 1440.0 + 2.5 * 3.5 * 74 / 1000.0 * 5.0, md.minute(mn(60, 95, 60, 0.5, 10, 0.20, false), Double.NaN, s), 1e-12);
        T.eq("movement source", (int) EnergyModel.S_MOTION, (int) s[0]);
        T.near("the same minute borrows its neighbours' median when there is one", 5.5, md.minute(mn(60, 95, 60, 0.5, 10, 0.20, false), 5.5, s), 0);
        T.near("no record, awake: 1.2 x RMR", 1.2 * 1605.0 / 1440.0, md.minute(mn(0, Double.NaN, 0, 0, 0, 0, false), Double.NaN, s), 1e-12);
        EnergyModel.Minute gap = mn(0, Double.NaN, 0, 0, 0, 0, false); gap.night = true;
        T.near("no record inside the night: SMR", 0.95 * 1605.0 / 1440.0, md.minute(gap, Double.NaN, s), 1e-12);
        T.near("raised but still = awake rest", 1.15 * 1605.0 / 1440.0, md.minute(mn(60, 95, 60, 0, 0, 0.01, false), Double.NaN, s), 1e-12); T.eq("raised-still source", (int) EnergyModel.S_ELEV, (int) s[0]);
        T.ok("HR branch never under awake rest", md.hrBranch(40) >= 1.15 * md.rmr - 1e-12);

        // 4. night gaps
        EnergyModel.Minute[] g = new EnergyModel.Minute[9];
        g[0] = mn(60, 55, 60, 0, 0, 0, true); g[3] = mn(60, 55, 60, 0, 0, 0, true); g[4] = mn(60, 70, 60, 0, 0, 0, false); g[7] = mn(60, 70, 60, 0, 0, 0, false);
        EnergyModel.markNightGaps(g);
        T.ok("a gap between asleep minutes is night", g[1].night && g[2].night);
        T.ok("a gap between awake minutes, or after the last awake one, is not night", !g[5].night && !g[6].night && !g[8].night);

        // 5. food, the day assembly
        EnergyModel.DayIn di = new EnergyModel.DayIn(); di.mins = copy(f.mins); di.upto = 1440; di.finished = true;
        EnergyModel.Day day = EnergyModel.day(md, di);
        T.near("TEF: day = sum / 0.9", f.base / 0.9, day.total, 1e-6 * 1440);
        T.near("food = a ninth of the sum", day.base / 9.0, day.food, 1e-6);
        double ps = 0; for (double v : day.partKcal) ps += v;
        T.near("the parts add up to the sum", day.base, ps, 1e-6);
        int bm = 0; for (int b = 0; b < day.bins; b++) bm += Math.min(10, 1440 - b * 10);
        T.eq("144 ten-minute bins", 144, day.bins); T.eq("bins cover the day", 1440, bm);
        double hs = 0; for (double v : day.hourKcal) hs += v; T.near("hours add up to the sum", day.base, hs, 1e-6);
        T.ok("lock lost in some minutes, some of them walking", day.lostMin > 0 && day.lostWalkMin > 0 && !day.lost.isEmpty());
        T.ok("ungated (wrist HR at face value) reads higher than gated", day.ungatedTotal > day.total);

        // 6. the range, the medicine switch
        EnergyModel.Band b = EnergyModel.band(p, fx[0], wc[0], EnergyModel.G, f.mins, 1440, 200, 7L);
        T.ok("range in order p2 <= p10 <= p50 <= p90 <= p97", b.p2 <= b.p10 && b.p10 <= b.p50 && b.p50 <= b.p90 && b.p90 <= b.p97);
        T.ok("the central day lies inside the 95 % range", b.p2 <= day.total && day.total <= b.p97);
        double lo = b.p2 / day.total - 1, hi = b.p97 / day.total - 1;
        System.out.println(String.format(java.util.Locale.ROOT, "energy: synthetic workday %.0f kcal, 95 %% range %.0f-%.0f (%+.1f / %+.1f %%)", day.total, b.p2, b.p97, 100 * lo, 100 * hi));
        T.ok("range roughly -14 / +16 % (between -25 and -5, +5 and +30)", lo > -0.25 && lo < -0.05 && hi > 0.05 && hi < 0.30);
        EnergyModel.Band b2 = EnergyModel.band(p, fx[0], wc[0], EnergyModel.G, f.mins, 1440, 200, 7L);
        T.ok("the range is the same on a second run (fixed seed)", b2.p2 == b.p2 && b2.p97 == b.p97);
        EnergyModel.Profile pm = EnergyModel.profile(f.w, f.h, f.age, f.male, f.hrMax, f.rhr, Double.NaN, true);
        EnergyModel.Band bmed = EnergyModel.band(pm, fx[0], wc[0], EnergyModel.G, f.mins, 1440, 200, 7L);
        T.near("medicine switch: the central day is unchanged", day.base, EnergyModel.run(new EnergyModel.Model(pm, fx[0], EnergyModel.central(), wc[0], EnergyModel.G), f.mins, 1440).base, 1e-9);
        T.ok("medicine switch: the range is wider", bmed.p97 - bmed.p2 > b.p97 - b.p2);

        // 7. lock gating changes only the lock-lost minutes
        EnergyModel.Minute[] held = copy(f.mins); for (EnergyModel.Minute m : held) m.lost = 0;
        EnergyModel.Run rh = EnergyModel.run(md, held, 1440);
        int changedOther = 0, changedLost = 0, lostOnly = 0;
        for (int i = 0; i < 1440; i++) {
            boolean ch = Math.abs(rh.kcal[i] - r.kcal[i]) > 1e-12;
            if (r.lost[i] && f.mins[i].lost >= EnergyModel.LOST_MAX) { lostOnly++; if (ch) changedLost++; } else if (!r.lost[i] && ch) changedOther++;
        }
        T.eq("minutes with the lock held keep their energy when the lock is held everywhere", 0, changedOther);
        T.ok("lock-lost minutes change when the lock is held (" + changedLost + " of " + lostOnly + ")", changedLost > 0);

        // 8. the two movement scales
        T.eq("mot 0.10 is still on the share scale (stress_min): raised but still", (int) EnergyModel.S_ELEV, (int) codeOf(new EnergyModel.Model(p, fx[0], EnergyModel.central(), wc[0], EnergyModel.SHARE), mn(60, 95, 60, 0, 0, 0.10, false)));
        T.eq("mot 0.10 g is moving on the g scale (energy_model)", (int) EnergyModel.S_HR, (int) codeOf(md, mn(60, 95, 60, 0, 0, 0.10, false)));

        // 9. the Activity page's view: need, usual workday, now rate, chips
        long day0 = 1_790_049_600L;
        EnergyModel.Result R = EnergyModel.compute(inOf(f, day0, 960));
        T.near("compute: flex from the window = energy_model's", f.flex, R.flex, 1e-9);
        T.near("compute: walk factor from the window = energy_model's", f.walkCal, R.walkCal, 1e-9);
        T.near("need = the mean of the last 7 complete days", day.total, R.need, 1e-6);
        T.eq("need from 7 days", 7, R.needDays);
        T.ok("need range around it", R.needLo < R.need && R.need < R.needHi);
        T.ok("usual workday from 3 or more Mon-Fri days", R.usual != null && R.usualDays >= 3 && R.usualDays <= 10);
        T.near("usual bin = that bin of the (identical) days", day.binRate[50], R.usual[50], 1e-9);
        double so = 0; for (int i = 0; i < 960; i++) so += r.kcal[i];
        T.near("today so far (to 20:00) with food", so / 0.9, R.view.total, 1e-6);
        T.near("usual day to now = the same minutes of the usual day", so / 0.9, R.usualToNow, 1e-6);
        T.eq("today's bins to 20:00", 96, R.view.bins);
        T.ok("the peak hour is a work hour (07:30-15:30 = hours 3 to 11 after 04:00)", R.peakHour >= 3 && R.peakHour <= 11);
        T.eq("the week holds 7 days", 7, R.week.size());
        java.util.TimeZone utc = java.util.TimeZone.getTimeZone("UTC");
        String[][] ch = EnergyRing.chips(R, in(R), utc, 210, 690);
        T.eq("four chips", 4, ch.length); T.eq("work hours chip", "Work hours", ch[1][0]);
        T.near("work hours = the window's minutes", EnergyModel.kcalBetween(R.view, 210, 690), sum(r.kcal, 210, 690), 1e-9);
        T.ok("need text says it is not advice", EnergyRing.needText(R).contains("not advice to eat more or less"));
        T.ok("how-it-works text carries his numbers", EnergyRing.how(R).contains("5 x 53.0 years + 5 = 1,605 kcal a day") && EnergyRing.how(R).contains("(73 bpm)") && EnergyRing.how(R).contains("(84 bpm)"));
        R.p.rateMed = true; T.ok("medicine words, no medicine named", EnergyRing.how(R).contains(EnergyRing.MED) && !EnergyRing.how(R).toLowerCase(java.util.Locale.ROOT).contains("blocker")); R.p.rateMed = false;

        // 10. the app's stored minutes -> the model (synthetic R18 seconds through StressV3.MinuteAgg, as stress_min is made, then EnergyStore.minute)
        StressV3.MinuteAgg agg = new StressV3.MinuteAgg(); long t0 = 1_790_000_040L / 60L * 60L; int ctr = 1000;
        for (int k = 0; k < 60; k++) { ctr += k <= 51 ? 2 : 1; agg.feed(r18(t0 + k, 120, 0, ctr, k % 2 == 0, k < 45 ? 0.08f : 0.01f)); }      // walking: 110 steps, HR 120, lock lost half the time
        for (int k = 0; k < 60; k++) agg.feed(r18(t0 + 60 + k, 52, 2, ctr, false, 0.005f));                                                // asleep
        List<StressV3.Minute> sm = agg.finish();
        T.eq("two stored minutes", 2, sm.size());
        T.ok("stress_min keeps HR minus 24 in a walking minute (the app's walking correction)", sm.get(0).walkCorr && Math.abs(sm.get(0).hr - 96f) < 1e-6);
        EnergyModel.Minute e0 = EnergyStore.minute(sm.get(0)), e1 = EnergyStore.minute(sm.get(1));
        T.near("the energy model reads the HR at face value", 120.0, e0.hr, 1e-9);
        T.eq("steps by the app's rule", 110, e0.steps);
        T.near("lock lost share 0..1", 0.5, e0.lost, 1e-6);
        T.near("movement = share of seconds at 0.05 g or more", 0.75, e0.mot, 1e-6);
        T.ok("awake walking minute, asleep minute", !e0.asleep && e1.asleep && e1.n == 60 && e0.n == 60 && e0.hrN == 60);
        EnergyModel.Model share = new EnergyModel.Model(p, fx[0], EnergyModel.central(), wc[0], EnergyModel.SHARE);
        T.eq("the walking minute with the lock lost half the time takes the steps branch", (int) EnergyModel.S_STEPS, (int) codeOf(share, e0));
        T.ok("and is striped", EnergyModel.lockLost(e0));

        // 11. work hours, purity
        T.ok("work hours 07:30-15:30 = minutes 210-690 after 04:00", java.util.Arrays.equals(new int[] { 210, 690 }, EnergyStore.workWindow("07:30-15:30")));
        T.ok("work hours over 04:00 are refused", EnergyStore.workWindow("22:00-06:00") == null);
        T.ok("work hours nonsense refused", EnergyStore.workWindow("soon") == null);
        Pattern andr = Pattern.compile("(^|[^A-Za-z0-9_.\"/])android\\.[a-z]+\\.[A-Z*]", Pattern.MULTILINE);
        for (String cls : new String[] { "EnergyModel", "EnergyRing" }) T.ok(cls + " has no android. reference", !andr.matcher(T.text("app/src/main/java/com/noop/mgecg/" + cls + ".java")).find());

        // 12. review fixes E2
        T.near("an asleep minute keeps its stored HR (+24 only on walking minutes of 100 steps or more)", 52.0, e1.hr, 1e-9);
        T.ok("and that minute was not marked walking", !sm.get(1).walkCorr);
        e2(f, p, md, r, day, R, day0, utc);
        System.exit(T.done());
    }

    static boolean finite(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    static long londonStart(TimeZone tz, int y, int mon, int dom) { GregorianCalendar g = new GregorianCalendar(tz); g.clear(); g.set(y, mon, dom, 4, 0, 0); return g.getTimeInMillis() / 1000L; }
    static long shift(TimeZone tz, long ds, int days) { GregorianCalendar g = new GregorianCalendar(tz); g.setTimeInMillis(ds * 1000L); g.add(Calendar.DAY_OF_MONTH, days); return g.getTimeInMillis() / 1000L; }
    static int weekday(TimeZone tz, long ds) { GregorianCalendar g = new GregorianCalendar(tz); g.setTimeInMillis((ds + 6 * 3600L) * 1000L); return (g.get(Calendar.DAY_OF_WEEK) + 5) % 7; }

    /** The viewed day (finished, its real length in tz) and the 14 before it, every one the fixture day (an extra hour = the fixture's first hour again; a short day is cut). */
    static EnergyModel.In tzIn(Fix f, EnergyModel.Profile p, long view, TimeZone tz) {
        EnergyModel.In in = new EnergyModel.In(); in.p = p; in.sc = EnergyModel.G; in.rhrSrc = "test"; in.runsView = 40; in.runsOther = 20;
        for (int k = 14; k >= 0; k--) {
            long ds = shift(tz, view, -k); int len = (int) ((shift(tz, ds, 1) - ds) / 60L);
            EnergyModel.Minute[] a = copy(f.mins), b = copy(f.mins);
            EnergyModel.DayIn d = new EnergyModel.DayIn(); d.dayStart = ds; d.mins = new EnergyModel.Minute[len];
            for (int i = 0; i < len; i++) d.mins[i] = i < 1440 ? a[i] : b[i - 1440];
            d.weekday = weekday(tz, ds); d.finished = true; d.upto = len;
            in.days.add(d); if (k > 0) for (EnergyModel.Minute m : d.mins) in.window.add(m);
        }
        in.nowTs = shift(tz, view, 2);
        return in;
    }

    static void e2(Fix f, EnergyModel.Profile p, EnergyModel.Model md, EnergyModel.Run r, EnergyModel.Day day, EnergyModel.Result R, long day0, TimeZone utc) throws Exception {
        byte[] s = new byte[1]; double rmr = 1605.0 / 1440.0;

        // MAJOR 1: which finished energy load goes on screen (EnergyStore.showLoad, ActivityActivity's rule)
        for (int order = 0; order < 2; order++) {
            int generation = 2, shownEg = 0; String screen = "Working out";                 // today's slow load (generation 1), a tap to the day before (generation 2)
            int[][] posts = order == 0 ? new int[][] { { 2, 1 }, { 1, 2 } } : new int[][] { { 1, 2 }, { 2, 1 } };      // {generation, load number}: the day before got number 1, today's late load 2
            for (int[] x : posts) if (EnergyStore.showLoad(false, x[0], generation, x[1], shownEg)) { shownEg = x[1]; screen = x[0] == 2 ? "day before" : "today"; }
            T.eq("load gate: the review's race ends with the viewed day's estimate on screen (arrival order " + order + ")", "day before", screen);
        }
        { int shownEg = 0; String screen = "";
          if (EnergyStore.showLoad(false, 3, 3, 5, shownEg)) { shownEg = 5; screen = "after save"; }
          if (EnergyStore.showLoad(false, 3, 3, 4, shownEg)) { shownEg = 4; screen = "before save"; }
          T.eq("load gate: within a generation an older load arriving late does not replace the newer one", "after save", screen); }
        T.ok("load gate: a newer load of the same generation replaces the older one", EnergyStore.showLoad(false, 3, 3, 6, 5));
        T.ok("load gate: an older generation never shows, whatever its number", !EnergyStore.showLoad(false, 2, 3, 99, 0));
        T.ok("load gate: a closing page shows nothing", !EnergyStore.showLoad(true, 3, 3, 9, 0));

        // MINOR 2: the London clock-change days
        TimeZone lon = TimeZone.getTimeZone("Europe/London");
        long oct = londonStart(lon, 2026, Calendar.OCTOBER, 24), mar = londonStart(lon, 2026, Calendar.MARCH, 28), mar29 = londonStart(lon, 2026, Calendar.MARCH, 29);
        T.eq("London: the 04:00 day of Sat 24 Oct 2026 is 25 h", 1500, (int) ((shift(lon, oct, 1) - oct) / 60L));
        T.eq("London: the 04:00 day of Sat 28 Mar 2026 (to Sun 29 Mar 04:00 BST) is 23 h", 1380, (int) ((shift(lon, mar, 1) - mar) / 60L));
        T.eq("London: the 04:00 day of Sun 29 Mar 2026 is 24 h", 1440, (int) ((shift(lon, mar29, 1) - mar29) / 60L));
        T.eq("London: Sat 24 Oct is a Saturday (weekday 5)", 5, weekday(lon, oct));
        // 25 h
        EnergyModel.In io = tzIn(f, p, oct, lon); EnergyModel.Result Ro = EnergyModel.compute(io); EnergyModel.Day vo = Ro.view;
        T.eq("25-h day: 150 ten-minute bins", 150, vo.bins);
        T.eq("25-h day: 25 hour slots", 25, vo.hourKcal.length);
        int maxMin = 0, sumMin = 0; double hs = 0; for (int h = 0; h < vo.hourKcal.length; h++) { maxMin = Math.max(maxMin, vo.hourMin[h]); sumMin += vo.hourMin[h]; hs += vo.hourKcal[h]; }
        T.eq("25-h day: no hour slot holds more than 60 minutes", 60, maxMin);
        T.eq("25-h day: the slots hold all 1,500 minutes", 1500, sumMin);
        T.near("25-h day: the hours add up to the day", vo.base, hs, 1e-6);
        T.eq("25-h day: hour 21 = 01:00 BST", "01:00", EnergyRing.clock(oct, 21 * 60, lon)); T.eq("25-h day: hour 22 = 01:00 GMT (its own slot)", "01:00", EnergyRing.clock(oct, 22 * 60, lon));
        T.eq("25-h day: hour 24 = 03:00 GMT", "03:00", EnergyRing.clock(oct, 24 * 60, lon));
        LaneRingLayout.Model mo = EnergyRing.model(Ro, io.nowTs, lon);
        T.near("25-h day: the circle is 24 h, as the Active ring above it", oct + 86400L, mo.a1, 0);
        T.ok("25-h day: every bar starts before the circle's end and has a length (no sliver)", barsInside(mo));
        T.eq("25-h day: 144 bars on the circle", 144, mo.bars.size());
        T.ok("25-h day: the ring renders", EnergyRingTest.ops(mo, 340, true).size() > 100);
        String[][] cho = EnergyRing.chips(Ro, io.nowTs, lon, -1, -1);
        T.ok("25-h day: the usual-day chip has a value (not 'needs 3 workdays')", "Usual day".equals(cho[2][0]) && !"—".equals(cho[2][1]) && !cho[2][2].startsWith("needs"));
        T.eq("25-h day: usual day from his 10 workdays", 10, Ro.usualDays);
        T.eq("25-h day: the usual day covers the 144 bins it has", 144, Ro.usualBins);
        T.near("25-h day: the day's side of the chip is the same 144 bins", sum(vo.run.kcal, 0, 1440) / 0.9, Ro.usualViewToNow, 1e-6);
        T.near("25-h day: the usual side = the fixture day (identical history)", day.total, Ro.usualToNow, 1e-6);
        T.ok("25-h day: the chip compares like with like (+0 %, not the extra hour): " + cho[2][2], cho[2][2].endsWith("that day +0 %"));
        T.ok("25-h day: over at its real end, not 24 h after its start", EnergyRing.whole(vo, oct + 1500 * 60L) && !EnergyRing.whole(vo, oct + 1499 * 60L));
        T.ok("25-h day: in its 25th hour the circle is full and ends at 'now'", "now".equals(EnergyRing.model(Ro, oct + 1470 * 60L, lon).t1) && EnergyRing.axisEnd(vo, oct + 1470 * 60L) == oct + 86400L);
        // 23 h
        EnergyModel.In im = tzIn(f, p, mar, lon); EnergyModel.Result Rm = EnergyModel.compute(im); EnergyModel.Day vm = Rm.view;
        T.eq("23-h day: 138 ten-minute bins", 138, vm.bins); T.eq("23-h day: 23 hour slots", 23, vm.hourKcal.length);
        int mm = 0, sm2 = 0; for (int h = 0; h < vm.hourKcal.length; h++) { mm = Math.max(mm, vm.hourMin[h]); sm2 += vm.hourMin[h]; }
        T.ok("23-h day: every slot holds 60 minutes, 1,380 in all", mm == 60 && sm2 == 1380);
        T.eq("23-h day: hour 20 = 00:00 GMT", "00:00", EnergyRing.clock(mar, 20 * 60, lon)); T.eq("23-h day: hour 21 = 02:00 BST (01:00 skipped)", "02:00", EnergyRing.clock(mar, 21 * 60, lon));
        LaneRingLayout.Model mmr = EnergyRing.model(Rm, mar + 1380 * 60L, lon);
        T.ok("23-h day: over at its real end (23 h), the whole circle, 'that day'", EnergyRing.whole(vm, mar + 1380 * 60L) && !EnergyRing.whole(vm, mar + 1379 * 60L) && mmr.a1 == mar + 86400L && "KCAL THAT DAY".equals(mmr.label) && mmr.t0.equals(mmr.t1));
        T.ok("23-h day: 138 bars, all inside the circle", mmr.bars.size() == 138 && barsInside(mmr));
        T.ok("23-h day: the ring renders", EnergyRingTest.ops(mmr, 340, true).size() > 100);
        String[][] chm = EnergyRing.chips(Rm, mar + 1380 * 60L, lon, -1, -1);
        T.ok("23-h day: the usual-day chip has a value", "Usual day".equals(chm[2][0]) && !"—".equals(chm[2][1]));
        T.eq("23-h day: the usual day covers all 138 bins", 138, Rm.usualBins);
        T.near("23-h day: the day's side of the chip = the day", vm.total, Rm.usualViewToNow, 1e-9);
        T.ok("peak hour inside the day's slots", Rm.peakHour >= 0 && Rm.peakHour < 23 && Ro.peakHour >= 0 && Ro.peakHour < 25);

        // MINOR 3: guards
        T.ok("heart rate used: rest 60, maximum 171", EnergyModel.hrUsable(171, 60));
        T.ok("heart rate off: maximum only 19 above rest; on at 20", !EnergyModel.hrUsable(79, 60) && EnergyModel.hrUsable(80, 60));
        T.ok("heart rate off: rest under 35 or over 110; on at 35 and 110", !EnergyModel.hrUsable(171, 34.9) && EnergyModel.hrUsable(171, 35) && EnergyModel.hrUsable(171, 110) && !EnergyModel.hrUsable(171, 110.1));
        T.ok("heart rate off: rest or maximum not a number", !EnergyModel.hrUsable(171, Double.NaN) && !EnergyModel.hrUsable(Double.NaN, 60) && !EnergyModel.hrUsable(Double.POSITIVE_INFINITY, 60));
        T.ok("store: a resting rate is taken only at 35-110", EnergyStore.inRest(35) && EnergyStore.inRest(110) && !EnergyStore.inRest(34.9) && !EnergyStore.inRest(110.1) && !EnergyStore.inRest(Double.NaN));
        EnergyModel.Profile bad = EnergyModel.profile(74, 180, 53, true, 90, 90, Double.NaN, false);
        T.ok("profile(74 kg, 180 cm, 53, male, max 90, rest 90): heart rate off", !bad.hrOk);
        EnergyModel.In bi = inOf(f, day0, 960); bi.p = bad; bi.runsView = 40; bi.runsOther = 20;
        EnergyModel.Result Rb = null; Throwable err = null; LaneRingLayout.Model mb = null; String howB = "", legB = ""; String[][] chB = null;
        try { Rb = EnergyModel.compute(bi); mb = EnergyRing.model(Rb, in(Rb), utc); howB = EnergyRing.how(Rb); legB = mb.legend; chB = EnergyRing.chips(Rb, in(Rb), utc, -1, -1); } catch (Throwable t) { err = t; }
        T.ok("heart rate off: no exception (was OutOfMemoryError) " + (err == null ? "" : err.toString()), err == null);
        T.ok("heart rate off: a finite total, need and range", Rb != null && finite(Rb.view.total) && finite(Rb.need) && finite(Rb.view.band.p2) && finite(Rb.view.band.p97));
        boolean allFin = Rb != null; if (Rb != null) for (int i = 0; i < Rb.view.run.upto; i++) allFin &= finite(Rb.view.run.kcal[i]);
        T.ok("heart rate off: every minute finite, and the face-value comparison too", allFin && finite(Rb.view.ungatedTotal));
        T.ok("heart rate off: walk factor 1, no heart-rate minute", Rb != null && Rb.walkCal == 1.0 && codeOf(Rb.md, mn(60, 110, 60, 0, 30, 0.15, false)) == EnergyModel.S_MOTION);
        T.ok("heart rate off: the ring's scale is finite (420-2,020, 10 circles at most)", mb != null && mb.barMax >= 420 && mb.barMax <= EnergyRing.SCALE_MAX && mb.barTicks.length <= 10);
        T.ok("heart rate off: the words say so, no NaN or Infinity", howB.contains(EnergyRing.HR_OFF) && legB.contains(EnergyRing.HR_OFF) && !(howB + legB).contains("NaN") && !(howB + legB).contains("Infinity") && chB != null);
        EnergyModel.In bs = inOf(f, day0, 960); bs.p = EnergyModel.profile(74, 180, 53, true, 90, 90, 40.0, false); bs.runsView = 20; bs.runsOther = 10;
        EnergyModel.Result Rs = EnergyModel.compute(bs);
        T.ok("heart rate off with a saved VO2 max 40: total and face-value comparison finite", !bs.p.hrOk && finite(Rs.view.total) && finite(Rs.view.ungatedTotal) && finite(Rs.need));
        EnergyModel.Result Rc = EnergyModel.compute(inOf(f, day0, 960));
        Rc.view.binRate[5] = Double.POSITIVE_INFINITY; Rc.view.binRate[6] = 1e9;
        LaneRingLayout.Model mc = EnergyRing.model(Rc, in(Rc), utc);
        T.near("bar scale capped at 2,020 kcal/h", 2020.0, mc.barMax, 0); T.eq("10 scale circles at most", 10, mc.barTicks.length);
        T.eq("a bar that is not finite is left out", 95, mc.bars.size());

        // MINOR 4: the lock-lost few-step minute is floored at awake rest (= energy_model.py, 9 Dec E2)
        EnergyModel.Model share = new EnergyModel.Model(p, md.flex, EnergyModel.central(), md.walkCal, EnergyModel.SHARE);
        T.near("lock lost, 20 raw steps, movement share 0.10: awake rest (was 1.115, under rest 1.282)", 1.15 * rmr, share.minute(mn(60, 95, 60, 0.5, 20, 0.10, false), Double.NaN, s), 1e-12);
        T.eq("its source is movement", (int) EnergyModel.S_MOTION, (int) s[0]);
        T.near("0.02 g on the g scale = energy_model.py 1.281770833333333", 1.281770833333333, md.minute(mn(60, 95, 60, 0.5, 20, 0.02, false), Double.NaN, s), 1e-12);
        T.near("0.05 g = energy_model.py 3.0570833333333334 (RMR + 1.5 METs)", 3.0570833333333334, md.minute(mn(60, 95, 60, 0.5, 20, 0.05, false), Double.NaN, s), 1e-12);
        EnergyModel.Q q = EnergyModel.central(); q.kRest = 1.35; q.motionF = 0.6;
        T.near("a draw with rest 1.35 x and movement 0.6 x = energy_model.py 1.5046875", 1.5046875, new EnergyModel.Model(p, md.flex, q, md.walkCal, EnergyModel.G).minute(mn(60, 95, 60, 0.5, 20, 0.02, false), Double.NaN, s), 1e-12);

        // MINOR 5: words
        String how = EnergyRing.how(R);
        T.ok("how: a heart rate is kept at 30 s or more (StressV3.MIN_HR_SEC), not 20", how.contains("trusted with 30 seconds or more") && !how.contains("20 seconds"));
        T.ok("how: the resting rate's spread said as it is", how.contains("spread by 8 % either way and never more than 20 % off") && !how.contains("resting rate +-8"));
        T.ok("how: the movement minute never under awake rest", how.contains("never under awake rest. "));

        // MINOR 6: the guards the review's surviving mutants showed untested
        EnergyModel.Minute[] g2 = new EnergyModel.Minute[8];
        g2[0] = mn(60, 55, 60, 0, 0, 0, true); g2[3] = mn(60, 70, 60, 0, 0, 0, false); g2[4] = mn(60, 70, 60, 0, 0, 0, false); g2[7] = mn(60, 55, 60, 0, 0, 0, true);
        EnergyModel.markNightGaps(g2);
        T.ok("a gap from asleep to awake is not night", !g2[1].night && !g2[2].night);
        T.ok("a gap from awake to asleep is not night", !g2[5].night && !g2[6].night);
        EnergyModel.DayIn sh = new EnergyModel.DayIn(); sh.mins = copy(f.mins); for (int i = 1000; i < 1440; i++) sh.mins[i] = null; sh.upto = 1440; sh.finished = true;
        EnergyModel.Day dsh = EnergyModel.day(md, sh);
        T.ok("a finished day with " + dsh.recMin + " minutes of records (under 18 h) is not complete", dsh.recMin <= 1000 && !dsh.complete());
        T.ok("the full fixture day (" + day.recMin + " minutes) is complete", day.recMin >= EnergyModel.COMPLETE_MIN && day.complete());
        EnergyModel.In i2 = inOf(f, day0, 960); i2.days = new ArrayList<>(i2.days.subList(12, 15)); i2.runsView = 20; i2.runsOther = 10;
        EnergyModel.Result R2 = EnergyModel.compute(i2);
        T.ok("need: 2 finished days are not enough", Double.isNaN(R2.need) && R2.needDays == 0);
        EnergyModel.In i3 = inOf(f, day0, 960); i3.days = new ArrayList<>(i3.days.subList(11, 15)); i3.runsView = 20; i3.runsOther = 10;
        EnergyModel.Result R3 = EnergyModel.compute(i3);
        T.ok("need: 3 finished days are", R3.needDays == 3 && Math.abs(R3.need - day.total) < 1e-6);
        EnergyModel.In iv = inOf(f, day0, 1440); EnergyModel.DayIn last = iv.days.get(14); last.finished = true; last.upto = 1440; for (EnergyModel.Minute m : last.mins) m.lost = 0;
        iv.nowTs = last.dayStart + 2 * 86400L; iv.runsView = 20; iv.runsOther = 10;
        EnergyModel.Result Rv = EnergyModel.compute(iv);
        T.ok("a finished viewed day differs from the days before it", Rv.view.complete() && Math.abs(Rv.view.total - day.total) > 1);
        T.near("need = the 7 finished days before the viewed one, never the viewed day itself", day.total, Rv.need, 1e-6);
        T.eq("29 s of records = no record", (int) EnergyModel.S_NODATA, (int) codeOf(md, mn(29, 70, 29, 0, 0, 0.01, false)));
        T.eq("30 s of records = a record", (int) EnergyModel.S_REST, (int) codeOf(md, mn(30, 70, 30, 0, 0, 0.01, false)));
        T.eq("10 s of heart rate is not trusted: a moving minute with few steps takes movement", (int) EnergyModel.S_MOTION, (int) codeOf(md, mn(60, 110, 10, 0, 30, 0.15, false)));
        EnergyModel.Profile pf = EnergyModel.profile(60, 165, 50, false, 170, 62, 35.0, false);
        T.near("female Mifflin: 10 x 60 + 6.25 x 165 - 5 x 50 - 161 = 1,220.25", 1220.25, EnergyModel.mifflin(pf), 1e-9);
        T.near("female Keytel with VO2 max 35, HR 120, 60 kg, 50 y: 27.7846 kJ/min", 27.7846, EnergyModel.keytelKjMin(120, pf, 35.0), 1e-9);
        T.near("female Keytel without VO2 max: 29.3838 kJ/min", 29.3838, EnergyModel.keytelKjMin(120, pf, Double.NaN), 1e-9);
        T.near("female step 0.413 x height", 0.413 * 1.65, pf.stepLenM, 1e-12);
        T.near("the rate now = the last 15 minutes, per hour", sum(r.kcal, 945, 960) * 4.0, R.view.nowRate, 1e-9);
        java.util.List<EnergyModel.Minute> hi = new ArrayList<>(), lo = new ArrayList<>();
        for (int k = 0; k < 40; k++) { hi.add(mn(60, 170, 60, 0, 70, 0.2, false)); lo.add(mn(60, md.flex + 1, 60, 0, 160, 0.2, false)); }
        double[] wh = EnergyModel.walkCalFrom(md, hi), wl = EnergyModel.walkCalFrom(md, lo);
        T.ok("walk factor clamped to 1.5 above (raw " + wh[2] + ")", wh[0] == 1.5 && wh[2] > 1.5);
        T.ok("walk factor clamped to 0.8 below (raw " + wl[3] + ")", wl[0] == 0.8 && wl[3] < 0.8);
    }

    static boolean barsInside(LaneRingLayout.Model m) {
        for (LaneRingLayout.Bar b : m.bars) if (b.s >= m.a1 || b.e <= b.s || b.e > m.a1 || b.s < m.a0) return false;
        return true;
    }

    /** A 124-byte R18 record: ts, HR (byte 22), state (byte 81 bits 4-5), step counter (57), lock (108 = 0x80 lost), acceleration step (f32 @41), gravity 1 g on z, skin and housing unavailable. */
    static byte[] r18(long ts, int hr, int state, int steps, boolean lost, float dyn) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18;
        for (int i = 0; i < 4; i++) f[15 + i] = (byte) (ts >> (8 * i));
        f[22] = (byte) hr; f[81] = (byte) (state << 4); f[57] = (byte) steps; f[58] = (byte) (steps >> 8);
        if (lost) f[108] = (byte) 0x80;
        put(f, 41, dyn); put(f, 45, 0f); put(f, 49, 0f); put(f, 53, 1f);
        f[73] = (byte) (-5000 & 0xff); f[74] = (byte) ((-5000 >> 8) & 0xff);
        return f;
    }
    static void put(byte[] f, int o, float v) { int b = Float.floatToIntBits(v); for (int i = 0; i < 4; i++) f[o + i] = (byte) (b >> (8 * i)); }

    static long in(EnergyModel.Result R) { return R.view.in.dayStart + 960 * 60L + 30; }
    static double sum(double[] v, int a, int b) { double s = 0; for (int i = a; i < b; i++) s += v[i]; return s; }
    static byte codeOf(EnergyModel.Model md, EnergyModel.Minute m) { byte[] s = new byte[1]; md.minute(m, Double.NaN, s); return s[0]; }
}
