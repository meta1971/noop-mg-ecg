package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (K) NEW. TrendChange ('What changed' on the Trends screen): the comparison of two means in units of the measure's own wobble, its floors and minimums,
//   nights on whole local days, ECG readings as day means with their own cut (2.3), the stale rule, the ranking, the words (no diagnosis), the 'Early beats' ECG series, the calibration
//   on synthetic steady nights (false alarms near the nominal 5 %), and source guards on TrendsScreen (WHAT CHANGED on top, the range chips under it, the card lines, the trust card,
//   no database read added on the main thread). Synthetic data only.
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;

public final class TrendsKTest {
    private TrendsKTest() {}

    static final double D0 = 20800.0;      // unix days (2026-12-11), a night's bed at 22:00 UTC = D0 + 22/24

    static TrendSeries.Series night(String name, double[] v, double minSpread, int good) {
        TrendSeries.Series s = new TrendSeries.Series(name, "bpm", "NIGHTS", 0, 0, good, minSpread, 0.7, false);
        int n = v.length; s.day = new double[n]; s.v = v.clone(); s.ts = new long[n]; s.bucket = new int[n];
        for (int i = 0; i < n; i++) { s.day[i] = D0 - (n - 1 - i) + 22.0 / 24.0; s.ts[i] = Math.round(s.day[i] * 86400); s.bucket[i] = -1; }
        return s;
    }

    static TrendSeries.Series ecg(String name, double[] day, double[] v, int[] bucket, double minSpread) {
        TrendSeries.Series s = new TrendSeries.Series(name, "bpm", "ECG READINGS", 0, 0, -1, minSpread, 1.0, true);
        int n = v.length; s.day = day.clone(); s.v = v.clone(); s.ts = new long[n]; s.bucket = bucket.clone(); s.pos = new int[n]; s.br = new Baseline.Reading[n];
        for (int i = 0; i < n; i++) { s.ts[i] = Math.round(day[i] * 86400); s.pos[i] = -1; }
        return s;
    }

    public static void main(String[] a) throws Exception {
        T.suite("TrendsKTest");
        TimeZone keep = TimeZone.getDefault();
        try { TimeZone.setDefault(TimeZone.getTimeZone("UTC")); run(); } finally { TimeZone.setDefault(keep); }
        System.exit(T.done());
    }

    static void run() throws Exception {
        // ---- compare(): the standard error of a difference of two means, the floor, the minimums
        double[] day = new double[30], v = new double[30];
        for (int i = 0; i < 30; i++) { day[i] = i; v[i] = i < 23 ? (i % 2 == 0 ? 50 : 54) : 56; }      // baseline 23 values alternating 50 / 54, recent 7 at 56
        TrendChange.Change c = TrendChange.compare(day, v, 23, 29, 30, 4, 10, 0.5);
        double mb = 0; for (int i = 0; i < 23; i++) mb += v[i]; mb /= 23; double ss = 0; for (int i = 0; i < 23; i++) ss += (v[i] - mb) * (v[i] - mb); double sd = Math.sqrt(ss / 22);
        T.eq("compare: 7 recent and 23 baseline values", "7/23", c.k + "/" + c.n);
        T.near("compare: recent mean 56", 56.0, c.recent, 1e-12);
        T.near("compare: baseline mean", mb, c.base, 1e-12);
        T.near("compare: noise unit = SD (n - 1) of the baseline", sd, c.sd, 1e-12);
        T.near("compare: z = delta / (SD x sqrt(1/k + 1/n))", (56 - mb) / (sd * Math.sqrt(1.0 / 7 + 1.0 / 23)), c.z, 1e-12);
        T.near("compare: the shift that would count = 2 x SE", 2.0 * sd * Math.sqrt(1.0 / 7 + 1.0 / 23), c.detect, 1e-12);
        T.ok("compare: z > 2 -> higher (dir +1)", c.known && c.dir == 1 && c.changed());
        TrendChange.Change cf = TrendChange.compare(day, v, 23, 29, 30, 4, 10, 10.0);
        T.near("compare: the floor binds when the SD is smaller (unit 10)", 10.0, cf.sd, 1e-12);
        T.ok("compare: with the big floor the same shift is steady", cf.known && cf.dir == 0 && !cf.changed());
        TrendChange.Change ck = TrendChange.compare(day, v, 27, 29, 30, 4, 10, 0.5);
        T.ok("compare: 3 recent values < 4 -> not known, says what is missing (" + ck.why + ")", !ck.known && ck.why.contains("needs 4") && ck.why.contains("3 so far"));
        TrendChange.Change cn = TrendChange.compare(day, v, 23, 29, 5, 4, 10, 0.5);
        T.ok("compare: 5 baseline values < 10 -> not known (" + cn.why + ")", !cn.known && cn.why.contains("needs 10"));
        double[] vn = v.clone(); vn[25] = Double.NaN; vn[3] = Double.POSITIVE_INFINITY;
        TrendChange.Change cnan = TrendChange.compare(day, vn, 23, 29, 30, 4, 10, 0.5);
        T.eq("compare: NaN and infinite values are skipped", "6/22", cnan.k + "/" + cnan.n);
        TrendChange.Change cz = TrendChange.compare(day, v, 23, 29, 30, 4, 10, 0.5, 99.0);
        T.ok("compare: its own cut (99) -> steady", cz.known && cz.dir == 0);

        // ---- of(): nights on whole local days (the last 7 nights = 7 beds), stale rule, long term
        Random rnd = new Random(148);
        double[] base = new double[60]; for (int i = 0; i < 60; i++) base[i] = 54 + 2.0 * rnd.nextGaussian();
        double[] up = base.clone(); for (int i = 53; i < 60; i++) up[i] += 6.0;
        TrendSeries.Series sUp = night("Resting HR", up, 2.7, -1);
        double now = D0 + 1.3;
        TrendChange.Change k7 = TrendChange.of(sUp, now, false);
        T.eq("of: the last 7 nights are the 7 newest beds", 7, k7.k);
        T.ok("of: baseline = the nights in the 30 days before them (30)", k7.n == 30);
        T.ok("of: +6 bpm on 7 nights against SD ~2 -> higher than your usual (z " + Math.round(k7.z * 10) / 10.0 + ")", k7.dir == 1 && k7.z > 3);
        T.eq("dirWord short", "higher than your usual", TrendChange.dirWord(k7));
        String ln = TrendChange.line(k7);
        T.ok("line: names it plainly, the 7 nights, the 30 days before, the signed difference, the size word (" + ln + ")",
                ln.startsWith("Resting heart rate is higher than your usual: ") && ln.contains(" on average over the last 7 nights, against ") && ln.contains(" in the 30 days before (+") && ln.contains("well beyond its normal night-to-night wobble."));
        TrendChange.Change st = TrendChange.of(night("Resting HR", base, 2.7, -1), now, false);
        T.ok("of: the same nights without the shift -> steady (z " + Math.round(st.z * 100) / 100.0 + ")", st.known && st.dir == 0);
        T.ok("cardShort steady: the shift that would count", TrendChange.cardShort(st).startsWith("Last 7 nights: ") && TrendChange.cardShort(st).contains("steady (a shift of ") && TrendChange.cardShort(st).endsWith(" or more would count)."));
        T.ok("cardShort changed: the signed difference", TrendChange.cardShort(k7).contains("higher than your usual (+"));
        TrendChange.Change old = TrendChange.of(sUp, D0 + 5.0, false);
        T.ok("of: newest night older than 3 days -> not known (" + old.why + ")", !old.known && old.why.contains("newest value 4 days ago"));
        TrendChange.Change lt = TrendChange.of(sUp, now, true);
        T.ok("of long term: the last 30 nights against the 60 days before (" + lt.k + " / " + lt.n + ")", lt.known && lt.k == 30 && lt.n == 30 && lt.longTerm);
        T.eq("dirWord long term", lt.dir == 0 ? "steady" : lt.dir > 0 ? "drifting up" : "drifting down", TrendChange.dirWord(lt));
        T.ok("cardLong: names the windows", TrendChange.cardLong(lt).startsWith("Long term (30 nights vs the 60 days before): "));
        double[] drift = new double[90]; for (int i = 0; i < 90; i++) drift[i] = 54 + 2.0 * rnd.nextGaussian() + (i >= 60 ? 4.0 : 0.0);
        TrendChange.Change ld = TrendChange.of(night("Resting HR", drift, 2.7, -1), now, true);
        T.ok("of long term: +4 bpm over the last 30 nights -> drifting up", ld.dir == 1 && TrendChange.dirWord(ld).equals("drifting up") && TrendChange.cardLong(ld).contains(" \u2192 "));
        TrendChange.Change sh = TrendChange.of(night("Resting HR", java.util.Arrays.copyOfRange(base, 50, 60), 2.7, -1), now, false);
        T.ok("of: 10 nights in all -> baseline too short, says so (" + sh.why + ")", !sh.known && sh.why.startsWith("nights: needs 10 before them"));

        // ---- ranking and the summary lines
        List<TrendSeries.Series> all = new ArrayList<>();
        double[] hrv = base.clone(); for (int i = 0; i < 60; i++) hrv[i] = 15 + 1.5 * rnd.nextGaussian(); for (int i = 53; i < 60; i++) hrv[i] -= 3.5;
        all.add(night("HRV", hrv, 3.0, 1)); all.add(sUp); all.add(night("Breathing", base, 0.94, 0)); all.add(night("Not a measure", up, 1.0, 0));
        List<TrendChange.Change> cs = TrendChange.all(all, now, false);
        T.eq("all: only the listed measures, in the screen's order", "Resting HR,HRV,Breathing", cs.get(0).name + "," + cs.get(1).name + "," + cs.get(2).name);
        List<TrendChange.Change> ch = TrendChange.changed(cs);
        T.ok("changed: the moved ones, largest |z| first", ch.size() >= 1 && (ch.size() == 1 || Math.abs(ch.get(0).z) >= Math.abs(ch.get(1).z)) && ch.get(0).changed());
        T.ok("steadyLine names the steady ones", TrendChange.steadyLine(cs).startsWith("Steady, within their normal wobble: ") && TrendChange.steadyLine(cs).contains("Breathing"));
        List<TrendChange.Change> u1 = new ArrayList<>(); TrendChange.Change uk = new TrendChange.Change(); uk.name = "QTc"; uk.why = "days with readings: needs 2"; u1.add(uk);
        T.eq("unknownLine", "Not enough recent values to judge: QTc.", TrendChange.unknownLine(u1));

        // ---- ECG: day means, the same time of day, the cut 2.3
        List<Double> dd = new ArrayList<>(), vv = new ArrayList<>(); List<Integer> bb = new ArrayList<>();
        for (int d = 0; d < 40; d++) for (int r = 0; r < 4; r++) { dd.add(D0 - 39 + d + (20.0 + r * 0.1) / 24.0); vv.add(64 + (d % 2 == 0 ? -2.0 : 2.0) + (d >= 34 ? 3.0 : 0.0) + 0.1 * r); bb.add(2); }
        double[] ed = new double[dd.size()], ev = new double[dd.size()]; int[] eb = new int[dd.size()];
        for (int i = 0; i < ed.length; i++) { ed[i] = dd.get(i); ev[i] = vv.get(i); eb[i] = bb.get(i); }
        TrendSeries.Series es = ecg("ECG heart rate", ed, ev, eb, 2.5);
        TrendSeries.Series dm = TrendChange.dayMeans(es);
        T.eq("dayMeans: one value per local day (40 days of 4 readings)", 40, dm.size());
        T.near("dayMeans: the mean of the day's readings", 64 - 2.0 + 0.15, dm.v[0], 1e-9);
        TrendChange.Change e7 = TrendChange.of(es, D0 + 0.9, false);
        T.ok("ECG: counted in days with readings (7 recent days, " + e7.n + " baseline days)", e7.known && e7.k == 7 && e7.n == 30);
        double se = e7.sd * Math.sqrt(1.0 / e7.k + 1.0 / e7.n);
        T.near("ECG: the cut is 2.3 (Z_ECG)", TrendChange.Z_ECG * se, e7.detect, 1e-9);
        T.ok("ECG: wording says days and day-to-day wobble", TrendChange.line(e7).contains("days with readings") || !e7.changed());
        T.ok("ECG: cardShort says 'Last 7 days'", TrendChange.cardShort(e7).startsWith("Last 7 days: "));
        double[] mix = ev.clone(); int[] mb2 = eb.clone(); for (int i = 0; i < mb2.length; i += 4) { mb2[i] = 0; mix[i] = 80; }
        TrendSeries.Series em = ecg("ECG heart rate", ed, mix, mb2, 2.5);
        TrendSeries.Series cm = TrendChange.comparable(em);
        T.ok("comparable: only the newest reading's time of day when 8 or more (the 80 bpm mornings left out)", cm.size() == 120 && maxOf(cm.v) < 75);
        TrendChange.Change eOld = TrendChange.of(es, D0 + 12.0, false);
        T.ok("ECG: newest reading older than 10 days -> not known", !eOld.known && eOld.why.startsWith("newest value"));

        // ---- calibration: steady synthetic nights (normal, SD 2) -> the 7-night rule fires near the nominal 5 % (shuffled-null check of the report, here on Gaussian nights)
        int fire = 0, tot = 0; Random g = new Random(7);
        for (int run = 0; run < 150; run++) {
            double[] x = new double[50]; for (int i = 0; i < 50; i++) x[i] = 54 + 2.0 * g.nextGaussian();
            TrendChange.Change q = TrendChange.of(night("Resting HR", x, 0.0, -1), now, false);
            if (q.known) { tot++; if (q.changed()) fire++; }
        }
        double rate = fire / (double) tot;
        T.ok("calibration: steady Gaussian nights fire on " + Math.round(rate * 1000) / 10.0 + " % (2 % to 9 %)", tot == 150 && rate >= 0.02 && rate <= 0.09);

        // ---- words: every measure has a lay line, trust words and common causes; no diagnosis
        for (String m : TrendChange.MEASURES) {
            T.ok("what(" + m + ") present", !TrendChange.what(m).isEmpty());
            String[] tr = TrendChange.trust(m); T.ok("trust(" + m + ") word and sentence", !tr[0].isEmpty() && tr[1].length() > 30);
            for (int dir = -1; dir <= 1; dir += 2) { String cw = TrendChange.causes(m, dir); T.ok("causes(" + m + ", " + dir + ") present, no diagnosis words", !cw.isEmpty() && noClaim(cw)); }
            T.ok("trust and what of " + m + " carry no diagnosis words", noClaim(TrendChange.what(m)) && noClaim(TrendChange.trust(m)[1]));
        }
        T.ok("NOTE says not a diagnosis", TrendChange.NOTE.contains("not a diagnosis"));
        T.ok("RING_NOTE: single values, the measured 1 night in 3 by chance, the 7-night averages", TrendChange.RING_NOTE.contains("single newest values") && TrendChange.RING_NOTE.contains("1 night in 3") && TrendChange.RING_NOTE.contains("7-night averages"));
        T.ok("trust(Resting HR) quotes the H10 check", TrendChange.trust("Resting HR")[1].contains("0.15 bpm") && TrendChange.trust("Resting HR")[1].contains("6 of 6"));
        T.ok("trust(HRV) says about 40 % strap error and the 7-night line", TrendChange.trust("HRV")[1].contains("40 %") && TrendChange.trust("HRV")[1].contains("7-night line"));
        String nl = TrendChange.noiseLine(sUp, now);
        T.ok("noiseLine: wobble, one night, 7 nights, 30 days (" + nl.substring(0, Math.min(90, nl.length())) + "...)", nl.startsWith("Its normal night-to-night wobble over your last 30 days: ") && nl.contains("the average of 7 nights shows a shift of about") && nl.endsWith("7-night line is the one to watch."));
        T.eq("noiseLine: empty under 5 values", "", TrendChange.noiseLine(night("Resting HR", new double[] { 50, 51, 52 }, 2.7, -1), now));

        // ---- the Early beats ECG series (TrendSeries): per minute, 0 kept, band floor 1.2
        List<TrendSeries.EcgPoint> pts = new ArrayList<>();
        for (int i = 0; i < 5; i++) { TrendSeries.EcgPoint p = new TrendSeries.EcgPoint(); p.ts = 1797100000L + i * 3600L; p.grade = "A"; p.hr = 60; p.rmssd = 12; p.early148 = i == 0 ? 1.5 : 0.0; pts.add(p); }
        TrendSeries.EcgPoint nn = new TrendSeries.EcgPoint(); nn.ts = 1797200000L; nn.grade = "A"; nn.hr = 61; pts.add(nn);
        TrendSeries.Series eb2 = null; for (TrendSeries.Series s : TrendSeries.ecg(pts)) if (s.name.equals("Early beats")) eb2 = s;
        T.ok("TrendSeries: an 'Early beats' series exists", eb2 != null);
        T.ok("Early beats: 5 readings with a rate (0 kept), the one without left out", eb2 != null && eb2.size() == 5 && eb2.v[1] == 0.0 && eb2.v[0] == 1.5);
        T.ok("Early beats: per min, 1 decimal, no better direction, band floor 1.2", eb2 != null && eb2.unit.equals("per min") && eb2.dec == 1 && eb2.good == 0 && eb2.minSpread == 1.2);
        int nEcg = TrendSeries.ecg(pts).size();
        T.eq("TrendSeries.ecg: 14 series (13 + Early beats)", 14, nEcg);
        T.ok("Trends ring: 'Early beats' is not a ring slot (the ring is unchanged)", TrendsRing.slotOf("Early beats") < 0);

        // ---- source guards (TrendsScreen, TrendSeries, TrendChange)
        String ts = T.text("app/src/main/java/com/noop/mgecg/TrendsScreen.java");
        T.ok("TrendsScreen: WHAT CHANGED card, the old 3-day sentence hidden", ts.contains("weekCard.addView(HeartGraph.label(a, \"WHAT CHANGED\", 11, MUT, 400)); weekCard.addView(weekBody, HeartGraph.lp(a, -1, -2, 8)); weekBody.setVisibility(View.GONE);"));
        T.ok("TrendsScreen: the range chips come after WHAT CHANGED", ts.lastIndexOf("col.addView(seg, HeartGraph.lp(a, -1, -2, 16));      // 0.148.0 K") > ts.indexOf("col.addView(weekCard, HeartGraph.lp(a, -1, -2, 14));"));
        T.ok("TrendsScreen: render fills the section, each card its K lines, the detail its trust card", ts.contains("try { fillChanged148(a, kBox148, all); }") && ts.contains("try { addKLines148(a, c, s); }") && ts.contains("View tc148 = trustCard148(a, s0);"));
        T.ok("TrendsScreen: the ring note under the legend", ts.contains("TrendChange.RING_NOTE"));
        // FIX ROUND ring text (coordinator's decision): display only; the ring's rule unchanged
        String ha148 = T.text("app/src/main/java/com/noop/mgecg/HealthActivity.java"), tr148 = T.text("app/src/main/java/com/noop/mgecg/TrendsRing.java");
        T.ok("ring text: 'Two or more at once is the stronger sign.' under the big ring's count line (Trends) and under the Today rings ('Trends ring: two or more ...'); TrendsRing untouched (CLEAR 1.0, no 0.148.0 line)",
                TrendChange.RING_TWO.equals("Two or more at once is the stronger sign.") && ts.contains("rc.addView(HeartGraph.label(a, TrendChange.RING_TWO, 12.5f, INK, 500), HeartGraph.lp(a, -1, -2, 4));")
                && ts.indexOf("rc.addView(HeartGraph.label(a, TrendChange.RING_TWO") > ts.indexOf("TextView ot = HeartGraph.label(a, \"\", 13, INK, 400);") && ts.indexOf("rc.addView(HeartGraph.label(a, TrendChange.RING_TWO") < ts.indexOf("TrendsRing.LEGEND, 11, MUT, 400)")
                && ha148.contains("tv(\"Trends ring: \" + TrendChange.RING_TWO.substring(0, 1).toLowerCase(Locale.UK) + TrendChange.RING_TWO.substring(1), 11, MUT, 400)") && TrendsRing.CLEAR == 1.0 && !tr148.contains("0.148.0"));
        T.ok("TrendsScreen: K reads no database or file (no rhythm / loadEcg / rows call in its lines)", !kLines(ts).contains("rhythm(") && !kLines(ts).contains("loadEcg(") && !kLines(ts).contains("rows(") && !kLines(ts).contains("getSharedPreferences"));
        String tc = T.text("app/src/main/java/com/noop/mgecg/TrendChange.java");
        T.ok("TrendChange: pure Java (no android import), writes nothing", !tc.contains("import android") && !tc.contains("SharedPreferences") && !tc.contains("FileOutputStream") && !tc.contains("SQLite"));
        T.ok("UsualRule, TrendsRing, TodayModel untouched by K", !T.text("app/src/main/java/com/noop/mgecg/UsualRule.java").contains("0.148.0") && !T.text("app/src/main/java/com/noop/mgecg/TrendsRing.java").contains("0.148.0") && !T.text("app/src/main/java/com/noop/mgecg/TodayModel.java").contains("0.148.0"));
    }

    static double maxOf(double[] a) { double m = -1e300; for (double x : a) m = Math.max(m, x); return m; }

    static boolean noClaim(String s) {
        String l = s.toLowerCase(java.util.Locale.UK);
        for (String w : new String[] { "diagnos", "you have ", "disease", "afib", "arrhythmia", "heart attack", "dangerous", "see a doctor" }) if (l.contains(w)) return false;
        return true;
    }

    /** The code of the K lines of a file (tagged lines and begin .. end block). */
    static String kLines(String t) {
        StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) {
            if (l.matches("\\s*// 0\\.148\\.0 K begin\\s*")) { in = true; continue; }
            if (l.matches("\\s*// 0\\.148\\.0 K end\\s*")) { in = false; continue; }
            if (l.contains("// 0.148.0 K (was)")) continue;
            if (in || l.contains("// 0.148.0 K")) b.append(l).append('\n');
        }
        return b.toString();
    }
}
