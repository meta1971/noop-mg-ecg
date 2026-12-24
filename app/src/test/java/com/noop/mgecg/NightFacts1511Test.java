package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) NEW. The three night facts and their limits, the skin range from 90 minutes after bed, time asleep left out on the ankle copy, and the HRV page's corrected text. Synthetic only.

import java.util.*;

public final class NightFacts1511Test {
    private NightFacts1511Test() {}

    static final long H = 3600L, D = 86400L;

    /** A night of secs seconds from t0: heart rate hr0 for 30 min, then hr1; intervals alternate by +-d0 ms in the first half and +-d1 in the second. */
    static List<byte[]> night(long t0, int secs, int hr0, int hr1, int d0, int d1) {
        List<byte[]> o = new ArrayList<>();
        for (int s = 0; s < secs; s++) { int d = s < secs / 2 ? d0 : d1; o.add(IrwConfirm148Test.frame(t0 + s, s < 600 ? 1 : 2, s < 1800 ? hr0 : hr1, new int[] {1000 + (s % 2 == 0 ? d : -d) / 2}, 0, 40)); }
        return o;
    }
    static NightFacts.Vals v(double a, double b, double c, double d) { NightFacts.Vals v = new NightFacts.Vals(); v.hr0 = a; v.hr3 = b; v.hrv0 = c; v.hrv1 = d; return v; }
    /** good and bad nights spread evenly over the time. */
    static List<NightFacts.Vals> mix(int good, NightFacts.Vals g, int bad, NightFacts.Vals b) { List<NightFacts.Vals> o = new ArrayList<>(); int n = good + bad, done = 0; for (int i = 0; i < n; i++) { if ((i + 1) * bad / n > done) { o.add(b); done++; } else o.add(g); } return o; }
    static NightFacts.Night n(long first, long end) { return new NightFacts.Night(first, first, end, false, 1); }

    public static void main(String[] x) throws Exception {
        T.suite("NightFacts1511Test");
        long t0 = 1_800_000_000L;
        // ---- one night
        NightFacts.Vals m = NightFacts.measure(night(t0, 7 * 3600, 52, 60, 20, 30), t0, t0 + 7 * H - 1);
        T.near("pulse in the first 30 minutes, the still minutes at sleep start included", 52, m.hr0, 1e-9); T.near("pulse from 3 to 4 hours in", 60, m.hr3, 1e-9);
        T.near("HRV in the first 2 hours", 20, m.hrv0, 1e-6); T.near("HRV in the last 2 hours", 30, m.hrv1, 1e-6);
        m = NightFacts.measure(night(t0, 4 * 3600 + 1800, 52, 60, 20, 30), t0, t0 + 4 * H + 1799);
        T.ok("a 4.5 hour night gives the pulse, no HRV (the two spans would nearly meet)", m.hr3 == 60 && Double.isNaN(m.hrv0) && Double.isNaN(m.hrv1));
        m = NightFacts.measure(night(t0, 3 * 3600, 52, 60, 20, 30), t0, t0 + 3 * H - 1);
        T.ok("a 3 hour night gives nothing", Double.isNaN(m.hr0) && Double.isNaN(m.hrv0));
        List<byte[]> cut = night(t0, 7 * 3600, 52, 60, 20, 30); cut.subList(3 * 3600 + 1000, 4 * 3600).clear();
        T.ok("a hole in the fourth hour: no pulse for that night", Double.isNaN(NightFacts.measure(cut, t0, t0 + 7 * H - 1).hr0));
        T.ok("no records", Double.isNaN(NightFacts.measure(new ArrayList<byte[]>(), t0, t0 + 7 * H).hr0) && Double.isNaN(NightFacts.measure(null, t0, t0 + 7 * H).hr0));
        // ---- the lines and their limits
        NightFacts.Vals up = v(52, 59, 20, 28), dn = v(60, 57, 28, 20);
        T.eq("pulse line", "PULSE. From 3 to 4 hours into the night your pulse is usually about 7 bpm higher than in your first 30 minutes asleep: on 14 of 20 nights it was higher. Strap estimate.", NightFacts.pulse(mix(14, up, 6, dn)));
        T.eq("HRV line", "HRV. In the last 2 hours of the night it is usually about 1.4 times what it was in the first 2 hours: on 14 of 20 nights it was higher. Strap estimate.", NightFacts.hrv(mix(14, up, 6, dn)));
        T.ok("13 of 20 nights is under 70 %: no line", NightFacts.pulse(mix(13, up, 7, dn)) == null && NightFacts.hrv(mix(13, up, 7, dn)) == null);
        List<NightFacts.Vals> late = new ArrayList<>(); for (int i = 0; i < 20; i++) late.add(i < 4 ? dn : up); T.ok("16 of 20 nights, but only 6 of the older 10: no line", NightFacts.pulse(late) == null && NightFacts.hrv(late) == null);
        T.ok("13 nights are too few", NightFacts.pulse(mix(13, up, 0, dn)) == null && NightFacts.hrv(mix(13, up, 0, dn)) == null);
        T.ok("nights without a value do not count", NightFacts.pulse(mix(13, up, 9, new NightFacts.Vals())) == null && NightFacts.pulse(mix(14, up, 9, new NightFacts.Vals())).contains("14 of 14"));
        T.ok("the other way round is said as it is", NightFacts.pulse(mix(3, up, 17, dn)).contains("3 bpm lower") && NightFacts.pulse(mix(3, up, 17, dn)).contains("17 of 20 nights it was lower"));
        T.ok("a difference too small to print: no line", NightFacts.pulse(mix(20, v(55, 55.5, 20, 20.4), 0, dn)) == null && NightFacts.hrv(mix(20, v(55, 55.5, 20, 20.4), 0, dn)) == null);
        T.ok("no nights: no lines, no error", NightFacts.pulse(null) == null && NightFacts.hrv(new ArrayList<NightFacts.Vals>()) == null && NightFacts.wake(null, TimeZone.getTimeZone("Europe/London")) == null);
        T.eq("nothing holds: the page says what is needed", NightFactsLine.NONE, NightFactsLine.join(null, null));
        // ---- wake
        TimeZone uk = TimeZone.getTimeZone("Europe/London"); Calendar c = Calendar.getInstance(uk); c.clear(); c.set(2027, Calendar.MARCH, 15, 6, 0, 0);      // a Monday; the clocks change on 28 March
        List<NightFacts.Night> w = new ArrayList<>();
        for (int i = 0; i < 21; i++) { int d = c.get(Calendar.DAY_OF_WEEK); long e = c.getTimeInMillis() / 1000L + (d == Calendar.SATURDAY || d == Calendar.SUNDAY ? 5400L : 0L); w.add(n(e - 7 * H, e)); c.add(Calendar.DAY_OF_MONTH, 1); }
        T.eq("two wake times, by the clock on the wall", "You usually wake about 06:00 on Monday to Friday and about 07:30 at weekends (15 and 6 mornings).", NightFacts.wakeText(NightFacts.wake(w, uk)));
        T.ok("four weekend mornings are too few", NightFacts.wake(w.subList(0, 18), uk) == null);
        List<NightFacts.Night> same = new ArrayList<>(); for (NightFacts.Night q : w) same.add(n(q.first, (q.end / D) * D + 6 * H)); T.ok("no difference: no line (the page keeps its one average)", NightFacts.wake(same, uk) == null);
        // ---- which nights count
        List<NightFacts.Night> all = new ArrayList<>(); all.add(n(t0, t0 + 5 * H)); all.add(n(t0 - H, t0 + 6 * H)); all.add(new NightFacts.Night(t0 + D, t0 + D, t0 + D + 7 * H, true, 1)); all.add(n(t0 + 2 * D, t0 + 2 * D + 3 * H)); all.add(n(t0 + 3 * D, t0 + 3 * D + 6 * H)); all.add(null);
        List<NightFacts.Night> us = NightFacts.usable(all); T.ok("an old row of the same night, a part night and a short one are left out", us.size() == 2 && us.get(0).first == t0 - H && us.get(1).first == t0 + 3 * D);
        all.clear(); for (int i = 0; i < 100; i++) all.add(n(t0 + i * D, t0 + i * D + 7 * H)); us = NightFacts.usable(all); T.ok("the newest 90", us.size() == 90 && us.get(89).first == t0 + 99 * D);
        // ---- kept values
        NightFacts.Night k = n(t0, t0 + 7 * H); String s = NightFacts.sign(k, t0 + 7 * H); NightFacts.Vals b = NightFacts.kept(NightFacts.keep(s, v(52, 59.5, Double.NaN, Double.NaN)), s);
        T.ok("kept and read back, a missing value too", b != null && b.hr0 == 52 && b.hr3 == 59.5 && Double.isNaN(b.hrv0));
        NightFacts.Night lateN = new NightFacts.Night(t0, t0, t0 + 7 * H, false, 2);
        T.ok("late records, a newer record or a new rule: worked out again", NightFacts.kept(NightFacts.keep(s, up), NightFacts.sign(lateN, t0 + 7 * H)) == null && NightFacts.kept(NightFacts.keep(s, up), NightFacts.sign(k, t0 + 7 * H + 60)) == null
                && NightFacts.kept("0" + NightFacts.keep(s, up).substring(1), s) == null && NightFacts.kept("junk", s) == null && NightFacts.kept(null, s) == null);
        // ---- skin
        SleepNight.Night g = new SleepNight.Night(); SleepNight.Vit vit = new SleepNight.Vit(); int span = 6 * 3600; vit.skin = new short[span]; boolean[] as = new boolean[span];
        for (int o = 0; o < span; o++) { vit.skin[o] = (short) (o < 4800 ? 2800 : 3400 + o % 100); as[o] = o > 600; }
        SleepNight.skin(g, vit, as); T.ok("the range leaves out the first 90 minutes", g.skinMin == 34.0 && g.skinMax == 34.99);
        double[] ref = new double[span]; int cn = 0; for (int o = 660; o < span; o++) ref[cn++] = vit.skin[o] / 100.0; T.eq("the median still counts them, to the last digit", Double.doubleToLongBits(TodayModel.median(ref, cn)) , Double.doubleToLongBits(g.skinMedian));
        Arrays.fill(as, false); for (int o = 7200; o < 7200 + 7199; o++) as[o] = true; SleepNight.skin(g, vit, as); T.ok("a second under 2 hours asleep: a median, no range", !Double.isNaN(g.skinMedian) && Double.isNaN(g.skinMin) && Double.isNaN(g.skinMax));
        // ---- recovery on the ankle
        List<RecoveryV2.Night> old = new ArrayList<>(); for (int i = 1; i <= 8; i++) old.add(rec(t0 - i * D, i % 3)); RecoveryV2.Night now = rec(t0, 1); now.asleepH = 3;
        RecoveryV2.Result wrist = RecoveryV2.compute(now, old); now.offWrist = true; for (RecoveryV2.Night q : old) q.offWrist = true; RecoveryV2.Result ankle = RecoveryV2.compute(now, old);
        T.ok("wrist: time asleep counts", wrist.parts[RecoveryV2.SLEEP].counted);
        T.ok("ankle: left out with the reason, no usual, the others share its weight", ankle.scored() && !ankle.parts[RecoveryV2.SLEEP].counted && !ankle.parts[RecoveryV2.SLEEP].hasUsual() && RecoveryV2.line(ankle.parts[RecoveryV2.SLEEP]).endsWith("[" + RecoveryV2.OFF_WRIST + "]"));
        double ws = 0; for (RecoveryV2.Part p : ankle.parts) ws += p.weight; T.near("weights add up to 1", 1, ws, 1e-12);
        T.ok("a very short night moved the wrist score, not the ankle one", wrist.score < ankle.score); T.eq("only copy C counts as off the wrist", BuildConfig.COPY_C, RecoveryV2.of(new TodayModel.NightStat()).offWrist);
        // ---- the page
        String hs = strip(T.text(UpdateCheckTest.SRC + "HrvScreen.java"));
        for (String gone : new String[] {"-0.89", "roughly doubles", "8 bpm higher", "8 nights)"}) T.ok("the HRV page no longer says '" + gone + "'", !hs.contains(gone));
        String fl = strip(T.text(UpdateCheckTest.SRC + "NightFactsLine.java"));
        for (String no : new String[] {"INSERT", "UPDATE ", "DELETE", "CREATE", "execSQL"}) T.ok("the reader never writes to the day log: " + no, !fl.contains(no));
        System.exit(T.done());
    }
    static RecoveryV2.Night rec(long bed, int j) { RecoveryV2.Night n = new RecoveryV2.Night(); n.bed = bed; n.end = bed + 7 * H; n.hrv = 14 + j; n.rhr = 52 + j; n.asleepH = 7 + 0.2 * j; n.br = 13 + 0.2 * j; n.skin = 34 + 0.1 * j; n.cover = 85; return n; }
    static String strip(String t) { StringBuilder o = new StringBuilder(); for (String l : t.split("\n")) if (!l.trim().startsWith("//")) o.append(l).append('\n'); return o.toString(); }
}
