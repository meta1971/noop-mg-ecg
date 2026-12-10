package com.noop.mgecg;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.TimeZone;
import java.util.regex.Pattern;

/**
 * XREF (0.129.0, builder X): the five 'More from your data' estimates (XrefMetrics) on SYNTHETIC strap records with planted truth (no real data in the repository):
 * planted night / day heart rates (dip), planted heart-rate surges with and without a move or a pulse-strength drop (arousal: lag, merge, asleep rule, per hour, hour bins),
 * a planted breathing swing in the beat intervals (RSA), planted work bursts with known settling times, a planted ECG-to-wrist delay (pulse arrival); the edge cases (gaps, no
 * sleep, pulse lock lost, a clock-change night, nothing at all); the R18 / R16 / R20 decoders; the cache file; the card's and the detail page's words. Run from the repository root.
 * Review (10 Dec, REVIEW_X): section review() kills the surviving mutants (pulse drop 6 -> 7, breaths >= 1 s, asleep 50 %, settle band 8 bpm, next-second move, even median) and checks
 * the fixes: a cached day redone when its stored row count changes, lead runs and set-aside readings left out, the words (at night, under the strap, inferred, PEAK vs FOOT).
 */
public final class XrefMetricsTest {
    private XrefMetricsTest() {}

    static final TimeZone UK = TimeZone.getTimeZone("Europe/London");

    static long at(TimeZone tz, int y, int mo, int d, int h, int mi) { Calendar c = new GregorianCalendar(tz, Locale.UK); c.clear(); c.set(y, mo - 1, d, h, mi, 0); return c.getTimeInMillis() / 1000L; }

    /** One synthetic R18 record (124 bytes): hr (0 = none), beat intervals (ms, up to 4), acceleration step g, sleep state, pulse-strength index (-128 = lock lost). */
    static byte[] rec(long ts, int hr, int[] ibi, float mv, int state, int p8) {
        byte[] b = new byte[124]; b[8] = 47; b[9] = 18;
        for (int i = 0; i < 4; i++) b[15 + i] = (byte) (ts >> (8 * i));
        b[22] = (byte) hr; int n = ibi == null ? 0 : Math.min(4, ibi.length); b[23] = (byte) n;
        for (int j = 0; j < n; j++) { b[24 + 2 * j] = (byte) ibi[j]; b[25 + 2 * j] = (byte) (ibi[j] >> 8); }
        int f = Float.floatToIntBits(mv); for (int i = 0; i < 4; i++) b[41 + i] = (byte) (f >> (8 * i));
        b[81] = (byte) ((state & 3) << 4); b[108] = (byte) p8;
        return b;
    }

    /** A grid filled second by second by a filler (via the 22..108 slice the data class reads, as on the phone). */
    interface Fill { byte[] at(long ts); }
    static XrefMetrics.Grid grid(long t0, int n, Fill f) {
        XrefMetrics.Grid g = new XrefMetrics.Grid(t0, n);
        for (int i = 0; i < n; i++) { byte[] r = f.at(t0 + i); if (r != null) XrefMetrics.put(g, t0 + i, Arrays.copyOfRange(r, 22, 109), 22); }
        return g;
    }

    public static void main(String[] args) throws Exception {
        T.suite("XrefMetricsTest");
        decode();
        dip();
        arousal();
        rsa();
        settling();
        pat();
        frames();
        units();
        cache();
        words();
        guards();
        review();
        System.exit(T.done());
    }

    // ------------------------------------------------------------------ 0. the R18 reader
    static void decode() {
        long ts = 1796860000L;
        byte[] r = rec(ts, 58, new int[] { 1016, 990, 333 }, 0.0625f, 2, -7);
        XrefMetrics.Grid a = new XrefMetrics.Grid(ts, 1), b = new XrefMetrics.Grid(ts, 1);
        XrefMetrics.put(a, ts, r, 0); XrefMetrics.put(b, ts, Arrays.copyOfRange(r, 22, 109), 22);
        T.near("R18 hr byte 22", 58, a.hr[0], 0); T.eq("beat count byte 23", 3, a.cnt[0]); T.eq("slot 1 (ms)", 1016, a.slot[0]); T.eq("slot 3", 333, a.slot[2]);
        T.near("accel step f32 @41", 0.0625, a.mv[0], 0); T.eq("sleep state byte 81 bits 4-5", 2, a.st[0]); T.near("pulse strength int8 @108", -7, a.p8[0], 0); T.ok("lock held", !a.lost[0]);
        T.ok("whole record and the 22..108 slice decode the same", a.hr[0] == b.hr[0] && a.cnt[0] == b.cnt[0] && a.slot[1] == b.slot[1] && a.mv[0] == b.mv[0] && a.st[0] == b.st[0] && a.p8[0] == b.p8[0]);
        XrefMetrics.Grid c = new XrefMetrics.Grid(ts, 2);
        XrefMetrics.put(c, ts, rec(ts, 0, null, 0.01f, 0, -128), 0);
        T.ok("hr 0 = none", Double.isNaN(c.hr[0])); T.ok("-128 = pulse lock lost", c.lost[0] && Double.isNaN(c.p8[0]));
        T.ok("second without a record: state -1, no values", c.st[1] == -1 && Double.isNaN(c.hr[1]) && Double.isNaN(c.mv[1]) && !c.has[1]);
        XrefMetrics.put(c, ts + 5, r, 0); T.eq("record outside the grid ignored", 1, c.records());
        XrefMetrics.put(c, ts + 1, new byte[40], 0); T.eq("short record ignored", 1, c.records());
        byte[] five = rec(ts, 60, new int[] { 900, 900, 900, 900 }, 0f, 0, 0); five[23] = 9;
        XrefMetrics.Grid d = new XrefMetrics.Grid(ts, 1); XrefMetrics.put(d, ts, five, 0); T.eq("beat count capped at 4", 4, d.cnt[0]);
    }

    // ------------------------------------------------------------------ 1. dip
    static void dip() {
        final long d0 = at(UK, 2026, 12, 9, 7, 0), n0 = at(UK, 2026, 12, 9, 23, 0), n1 = at(UK, 2026, 12, 10, 7, 0);
        int n = (int) (n1 + 600 - d0 + 1);
        XrefMetrics.Grid g = grid(d0, n, new Fill() { public byte[] at(long t) {
            if (t >= n0) return rec(t, (t / 7) % 2 == 0 ? 54 : 56, null, 0.005f, 2, 20);              // night: 55 on average in every 5 minutes
            boolean still = ((t - d0) / 3600) % 2 == 0;                                                 // still hours 07, 09, ... at 60; moving hours at 80
            return rec(t, still ? 60 : 80, null, still ? 0.01f : 0.2f, 0, 20);
        } });
        XrefMetrics.Dip r = XrefMetrics.dip(g, n0, n1, d0, n0);
        T.near("planted night 55 bpm", 55, r.night, 0.05); T.near("planted still day 60 bpm (moving hours left out)", 60, r.day, 1e-9);
        T.near("dip = (60 - 55) / 60", 100.0 * 5 / 60, r.value, 0.1); T.eq("96 five-minute stretches", 96, r.nWin); T.eq("still minutes = the 8 still hours", 480, r.nStill); T.ok("enough", r.enough);
        // the night with the pulse lock lost half of each 5 minutes at 40 bpm (those seconds left out), and lock lost everywhere
        XrefMetrics.Grid h = grid(d0, n, new Fill() { public byte[] at(long t) {
            if (t >= n0) return (t % 300) < 100 ? rec(t, 40, null, 0.005f, 2, -128) : rec(t, 55, null, 0.005f, 2, 20);
            return rec(t, 60, null, 0.01f, 0, 20);
        } });
        T.near("lock-lost seconds left out of the night", 55, XrefMetrics.dip(h, n0, n1, d0, n0).night, 1e-9);
        XrefMetrics.Grid lost = grid(d0, n, new Fill() { public byte[] at(long t) { return t >= n0 ? rec(t, 55, null, 0.005f, 2, -128) : rec(t, 60, null, 0.01f, 0, 20); } });
        XrefMetrics.Dip rl = XrefMetrics.dip(lost, n0, n1, d0, n0);
        T.ok("pulse lock lost all night: not enough data, no number", !rl.enough && Double.isNaN(rl.value) && rl.nWin == 0);
        // gaps: only 1 h 55 of the night recorded = 23 stretches < 24
        XrefMetrics.Grid gap = grid(d0, n, new Fill() { public byte[] at(long t) { if (t >= n0 && t < n0 + 23 * 300) return rec(t, 55, null, 0.005f, 2, 20); if (t >= n0) return null; return rec(t, 60, null, 0.01f, 0, 20); } });
        XrefMetrics.Dip rg = XrefMetrics.dip(gap, n0, n1, d0, n0);
        T.eq("gap: 23 stretches", 23, rg.nWin); T.ok("under 2 h of night: not enough", !rg.enough && Double.isNaN(rg.value));
        // a stretch with 149 locked seconds does not count, 150 does
        XrefMetrics.Grid edge = grid(d0, n, new Fill() { public byte[] at(long t) { if (t >= n0) { long k = (t - n0) % 300, w = (t - n0) / 300; return rec(t, 55, null, 0.005f, 2, k < (w % 2 == 0 ? 149 : 150) ? 20 : -128); } return rec(t, 60, null, 0.01f, 0, 20); } });
        T.eq("150 locked seconds needed per stretch", 48, XrefMetrics.dip(edge, n0, n1, d0, n0).nWin);
        // day minutes: asleep (state 2) by day, 54 still seconds, or 39 locked seconds are not still awake minutes
        XrefMetrics.Grid day = grid(d0, n, new Fill() { public byte[] at(long t) {
            if (t >= n0) return rec(t, 55, null, 0.005f, 2, 20);
            long m = (t - d0) / 60, s = (t - d0) % 60;
            if (m < 100) return rec(t, 62, null, s < 54 ? 0.01f : 0.2f, 0, 20);             // 54 still seconds: no
            if (m < 200) return rec(t, 62, null, 0.01f, 0, s < 39 ? 20 : -128);             // 39 locked: no
            if (m < 300) return rec(t, 62, null, 0.01f, 2, 20);                             // asleep by day: no
            if (m < 320) return rec(t, 61, null, 0.01f, 1, 20);                             // settling counts as awake (state 1)
            return rec(t, 61, null, s < 55 ? 0.01f : 0.2f, 0, s < 40 ? 20 : -128);          // exactly 55 still, 40 locked: yes
        } });
        XrefMetrics.Dip rd = XrefMetrics.dip(day, n0, n1, d0, n0);
        T.eq("still awake minutes counted by the rule", 960 - 300, rd.nStill); T.near("day = 61", 61, rd.day, 1e-9);
        XrefMetrics.Dip none = XrefMetrics.dip(new XrefMetrics.Grid(d0, n), n0, n1, d0, n0);
        T.ok("no records: not enough, NaN", !none.enough && Double.isNaN(none.value) && Double.isNaN(none.night));
    }

    // ------------------------------------------------------------------ 2. arousal
    static final class Plant { long t; boolean move, weak; Plant(long t, boolean m, boolean w) { this.t = t; move = m; weak = w; } }

    /** A night all asleep at 55 bpm, pulse strength 20, still; each plant = the true (ECG) surge onset t: byte 22 shows 72 bpm from t + 7 for 15 s. */
    static XrefMetrics.Grid night(long d0, int n, final long n0, final List<Plant> pl, final int stateAll, final boolean lostAll) {
        return grid(d0, n, new Fill() { public byte[] at(long t) {
            int hr = 55; float mv = 0.01f; int p8 = lostAll ? -128 : 20;
            for (Plant p : pl) {
                if (t >= p.t + XrefMetrics.LAG_S && t < p.t + XrefMetrics.LAG_S + 15) hr = 72;
                if (p.move && t == p.t + 4) mv = 0.3f;
                if (p.weak && t >= p.t + 3 && t <= p.t + 6) p8 = 10;
            }
            int st = t >= n0 - 3600 ? stateAll : 0;
            return rec(t, hr, null, mv, st, p8);
        } });
    }

    static void arousal() {
        final long d0 = at(UK, 2026, 12, 9, 7, 0), n0 = at(UK, 2026, 12, 9, 23, 0), n1 = at(UK, 2026, 12, 10, 7, 0);
        int n = (int) (n1 + 600 - d0 + 1);
        List<Plant> pl = new ArrayList<>();
        pl.add(new Plant(n0 + 1800, true, true)); pl.add(new Plant(n0 + 3 * 3600 + 100, true, false)); pl.add(new Plant(n0 + 3 * 3600 + 900, false, true));
        pl.add(new Plant(n0 + 5 * 3600 + 50, false, false)); pl.add(new Plant(n0 + 5 * 3600 + 2000, true, true)); pl.add(new Plant(n0 + 7 * 3600 + 3000, true, true));
        XrefMetrics.Grid g = night(d0, n, n0, pl, 2, false);
        XrefMetrics.Arousal a = XrefMetrics.arousal(g, n0, n1);
        T.eq("planted surges found", 6, a.surges);
        boolean times = a.list.size() == 6; for (int i = 0; i < Math.min(6, a.list.size()); i++) times &= a.list.get(i).t == pl.get(i).t;
        T.ok("surge times = planted onsets (byte 22's 7 s lag taken back)", times);
        T.eq("with a move or a weaker pulse", 5, a.with); T.eq("both", 3, a.both); T.eq("move only", 1, a.moveOnly); T.eq("weaker pulse only", 1, a.weakOnly); T.eq("neither", 1, a.neither);
        T.near("8 h asleep with heart rate", 8.0, a.hoursAsleep, 1e-9); T.near("per hour asleep = 5 / 8", 5 / 8.0, a.perHour, 1e-12); T.ok("enough", a.enough);
        T.eq("8 hour bins", 8, a.hAll.length);
        T.ok("hour bins", a.hAll[0] == 1 && a.hAll[3] == 2 && a.hAll[5] == 2 && a.hAll[7] == 1 && a.hBoth[0] == 1 && a.hOne[3] == 2 && a.hNone[5] == 1 && a.hBoth[5] == 1);
        T.ok("asleep minutes per bin", a.hAsleepMin[0] == 60 && a.hAsleepMin[7] == 60);
        T.near("typical jump = 72 - 55", 17, a.riseMed, 1e-9);
        T.ok("chance at quiet sleeping moments is low", a.chancePct >= 0 && a.chancePct < 5);
        // merge: a second rise 20 s after the first is the same surge
        List<Plant> mp = new ArrayList<>(); mp.add(new Plant(n0 + 7200, true, false)); mp.add(new Plant(n0 + 7200 + 20, true, false)); mp.add(new Plant(n0 + 7200 + 200, true, false));
        XrefMetrics.Arousal am = XrefMetrics.arousal(night(d0, n, n0, mp, 2, false), n0, n1);
        T.eq("surges under 30 s apart are one", 2, am.surges);
        // asleep 30 s before: a surge while the strap says awake is not counted
        List<Plant> one = new ArrayList<>(); one.add(new Plant(n0 + 7200, true, true));
        XrefMetrics.Arousal aw = XrefMetrics.arousal(night(d0, n, n0, one, 0, false), n0, n1);
        T.ok("no sleep: 0 h asleep, not enough, no number, no surge counted", aw.hoursAsleep == 0 && !aw.enough && Double.isNaN(aw.perHour) && aw.surges == 0);
        // pulse lock lost all night: every surge counts as 'weaker pulse'
        XrefMetrics.Arousal al = XrefMetrics.arousal(night(d0, n, n0, pl, 2, true), n0, n1);
        T.eq("lock lost: all 6 with a weaker pulse", 6, al.with); T.eq("lock lost: the 4 with a move have both", 4, al.both);
        // a rise of 9 bpm is not a surge; one held 2 s is not either
        final long q = n0 + 7200;
        XrefMetrics.Grid small = grid(d0, n, new Fill() { public byte[] at(long t) { int hr = 55; if (t >= q + 7 && t < q + 27) hr = 64; if (t >= q + 4000 && t < q + 4002) hr = 80; return rec(t, hr, null, 0.3f, t >= n0 - 3600 ? 2 : 0, 20); } });
        T.eq("+9 bpm or held 2 s: no surge", 0, XrefMetrics.arousal(small, n0, n1).surges);
        // gaps: 3 hours without records -> 5 h asleep; a surge at the edge of the gap is not found from missing seconds
        XrefMetrics.Grid gp = grid(d0, n, new Fill() { public byte[] at(long t) { if (t >= n0 + 3600 && t < n0 + 4 * 3600) return null; return rec(t, 55, null, 0.01f, t >= n0 - 3600 ? 2 : 0, 20); } });
        XrefMetrics.Arousal ag = XrefMetrics.arousal(gp, n0, n1);
        T.near("gap: hours asleep = recorded hours (5)", 5.0, ag.hoursAsleep, 0.01); T.eq("gap: no surge invented", 0, ag.surges); T.ok("5 h: enough", ag.enough);
        // a clock-change night (Sat 24 Oct 2026, 23:00 BST to 07:00 GMT = 9 h): 9 hour bins, hours asleep 9
        XrefData.Unit u = XrefData.bounds("2026-10-24", UK);
        T.eq("clock-change night (autumn) is 9 h", 9 * 3600L, u.n1 - u.n0);
        XrefMetrics.Grid dst = night(u.d0, (int) (u.end - u.d0 + 1), u.n0, new ArrayList<Plant>(), 2, false);
        XrefMetrics.Arousal ad = XrefMetrics.arousal(dst, u.n0, u.n1);
        T.eq("9 hour bins", 9, ad.hAll.length); T.near("9 h asleep", 9.0, ad.hoursAsleep, 1e-9); T.near("no surge: 0 /h", 0.0, ad.perHour, 0);
        XrefData.Unit sp = XrefData.bounds("2027-03-27", UK);
        T.eq("clock-change night (spring) is 7 h", 7 * 3600L, sp.n1 - sp.n0);
        T.eq("spring night: 7 hour bins", 7, XrefMetrics.arousal(night(sp.d0, (int) (sp.end - sp.d0 + 1), sp.n0, new ArrayList<Plant>(), 2, false), sp.n0, sp.n1).hAll.length);
        T.eq("hour labels on the autumn night repeat 01", "23 00 01 01 02 03 04 05 06", hourLabels(u, ad));
        // the night strip
        String tl = XrefMetrics.timeline(g, n0 - 3600, n1);
        T.eq("strip: one character a minute", 540, tl.length()); T.ok("strip: asleep minutes, moves marked", tl.charAt(100) == '2' && tl.charAt(60 + 30) == 'C');
        T.eq("strip: no records", "--", XrefMetrics.timeline(new XrefMetrics.Grid(n0, 200), n0, n0 + 120));
        // surges(): the hr_surges rules on a hand series
        long[] t = new long[300]; double[] v = new double[300]; for (int i = 0; i < 300; i++) { t[i] = 1000 + i; v[i] = i >= 100 && i < 110 ? 66 : 55; }
        XrefMetrics.SurgeRun s1 = XrefMetrics.surges(t, v, 300);
        T.ok("+11 bpm held 10 s: one event at its first second", s1.ev.length == 1 && s1.ev[0] == 1100);
        v[101] = 64; T.ok("a dip inside the hold moves the crossing to the next held 3 s", XrefMetrics.surges(t, v, 300).ev[0] == 1102);
        T.eq("under 120 points: nothing", 0, XrefMetrics.surges(t, v, 119).ev.length);
        long[] tg = t.clone(); for (int i = 150; i < 300; i++) tg[i] = t[i] + 5;
        XrefMetrics.SurgeRun sg = XrefMetrics.surges(tg, v, 300);
        T.ok("a 6-s gap is not valid, a 1-s step is", !sg.valid[(int) (tg[150] - sg.x0)] && sg.valid[(int) (tg[149] - sg.x0)]);
    }

    static String hourLabels(XrefData.Unit u, XrefMetrics.Arousal a) {
        StringBuilder b = new StringBuilder(); for (int i = 0; i < a.hAll.length; i++) { if (i > 0) b.append(' '); b.append(XrefCard.clock(u.n0 + 3600L * i, UK).substring(0, 2)); } return b.toString();
    }

    // ------------------------------------------------------------------ 3. RSA
    /** Beats of a heart rate 60 + amp sin(2 pi f t) bpm from t0 for n seconds, put into per-second records (the strap's way: intervals of the beats that ended in that second). */
    static XrefMetrics.Grid rsaNight(long d0, int n, final long from, final long to, final double amp, final double f, final float mv, final int st, final boolean noBeats) {
        final List<List<Integer>> per = new ArrayList<>(); for (int i = 0; i < n; i++) per.add(new ArrayList<Integer>());
        double t = from - 600, prev = t;
        while (t < to + 600) {
            double hr = 60 + amp * Math.sin(2 * Math.PI * f * t);
            t += 60.0 / hr;
            long sec = (long) Math.ceil(t); int k = (int) (sec - d0);
            if (k >= 0 && k < n) per.get(k).add((int) Math.round((t - prev) * 1000));
            prev = t;
        }
        return grid(d0, n, new Fill() { public byte[] at(long s) {
            List<Integer> b = per.get((int) (s - d0)); int[] iv = new int[Math.min(4, b.size())]; for (int i = 0; i < iv.length; i++) iv[i] = b.get(i);
            return rec(s, 60, noBeats ? null : iv, mv, s >= from - 3600 ? st : 0, 20);
        } });
    }

    static void rsa() {
        final long d0 = at(UK, 2026, 12, 9, 7, 0), n0 = at(UK, 2026, 12, 9, 23, 0), n1 = at(UK, 2026, 12, 10, 7, 0);
        int n = (int) (n1 + 600 - d0 + 1);
        // planted: each beat's own heart rate = 60 + A sin(2 pi f t) exactly. The 4 Hz series is drawn by straight lines between beats about 1 s apart, which keeps
        // sinc^2(f x 1 s) of a breathing swing (0.81 at 15 a minute, 0.88 at 12): rise to fall expected 2 A x that.
        XrefMetrics.Rsa r = XrefMetrics.rsa(rsaNight(d0, n, n0, n1, 3.0, 0.25, 0.01f, 2, false), n0, n1);
        double s25 = Math.pow(Math.sin(Math.PI * 0.25) / (Math.PI * 0.25), 2), s20 = Math.pow(Math.sin(Math.PI * 0.2) / (Math.PI * 0.2), 2);
        T.eq("all 96 still asleep stretches", 96, r.windows); T.near("planted 3 bpm each way at 15 a minute", 6.0 * s25, r.value, 0.35); T.near("15 breaths a minute", 15.0, r.breathsPerMin, 0.5); T.ok("enough", r.enough);
        XrefMetrics.Rsa r2 = XrefMetrics.rsa(rsaNight(d0, n, n0, n1, 1.0, 0.2, 0.01f, 2, false), n0, n1);
        T.near("planted 1 bpm each way at 12 a minute", 2.0 * s20, r2.value, 0.15); T.near("12 a minute", 12.0, r2.breathsPerMin, 0.5);
        XrefMetrics.Rsa r3 = XrefMetrics.rsa(rsaNight(d0, n, n0, n1, 1.0, 0.25, 0.01f, 2, false), n0, n1);
        T.near("3 times the swing, 3 times the number (same breathing)", 3.0, r.value / r3.value, 0.15);
        System.out.printf(Locale.UK, "xref: breathing swing planted 3 bpm at 15/min -> %.3f bpm (expected %.3f), 1 bpm at 12/min -> %.3f (%.3f)%n", r.value, 6.0 * s25, r2.value, 2.0 * s20);
        T.eq("moving (0.05 g): no stretch", 0, XrefMetrics.rsa(rsaNight(d0, n, n0, n1, 3.0, 0.25, 0.05f, 2, false), n0, n1).windows);
        XrefMetrics.Rsa ns = XrefMetrics.rsa(rsaNight(d0, n, n0, n1, 3.0, 0.25, 0.01f, 0, false), n0, n1);
        T.ok("no sleep: no stretch, not enough, no number", ns.windows == 0 && !ns.enough && Double.isNaN(ns.value));
        T.eq("no beat intervals: no stretch", 0, XrefMetrics.rsa(rsaNight(d0, n, n0, n1, 3.0, 0.25, 0.01f, 2, true), n0, n1).windows);
        // breathing outside 6-30 a minute (0.05 Hz) is filtered away
        T.ok("a 3-a-minute swing is outside the band", !(XrefMetrics.rsa(rsaNight(d0, n, n0, n1, 3.0, 0.05, 0.01f, 2, false), n0, n1).value >= 1.0));
        // the band-pass itself: a 0.25 Hz sine passes, a 1 Hz sine and a constant do not (1200 points at 4 Hz: the Bluestein path)
        double[] x = new double[1200]; for (int i = 0; i < x.length; i++) x[i] = 7 + 2 * Math.sin(2 * Math.PI * 0.25 * i / 4.0) + Math.sin(2 * Math.PI * 1.0 * i / 4.0);
        double[] y = XrefMetrics.bandPass(x, 4.0, 0.1, 0.5); double err = 0; for (int i = 0; i < y.length; i++) err = Math.max(err, Math.abs(y[i] - 2 * Math.sin(2 * Math.PI * 0.25 * i / 4.0)));
        T.near("brick-wall band-pass keeps 0.25 Hz, drops 1 Hz and the mean", 0, err, 1e-9);
        double[] p2 = new double[1024]; for (int i = 0; i < p2.length; i++) p2[i] = Math.cos(2 * Math.PI * 64 * i / 1024.0);
        double[] y2 = XrefMetrics.bandPass(p2, 1024, 60, 70); double e2 = 0; for (int i = 0; i < 1024; i++) e2 = Math.max(e2, Math.abs(y2[i] - p2[i]));
        T.near("power-of-two path the same", 0, e2, 1e-9);
        double[] re = { 1, 2, 3, 4, 5 }, im = new double[5]; XrefMetrics.dft(re, im, false);
        T.near("DFT of 1..5: bin 0 = 15", 15, re[0], 1e-9); T.near("bin 1 real = -2.5", -2.5, re[1], 1e-9); T.near("bin 1 imag = 3.4409548", 3.440954801177933, im[1], 1e-9);
        // beats(): times chained from the record stamps
        XrefMetrics.Grid bg = new XrefMetrics.Grid(1000, 3);
        XrefMetrics.put(bg, 1000, rec(1000, 60, new int[] { 1000 }, 0f, 2, 20), 0); XrefMetrics.put(bg, 1001, rec(1001, 60, new int[] { 400, 600 }, 0f, 2, 20), 0); XrefMetrics.put(bg, 1002, rec(1002, 60, new int[] { 990 }, 0f, 2, 20), 0);
        double[][] B = XrefMetrics.beats(bg, 1000, 1002);
        T.ok("beat times: chained from the stamps", B[0].length == 4 && Math.abs(B[0][0] - 1000) < 1e-9 && Math.abs(B[0][1] - 1000.4) < 1e-9 && Math.abs(B[0][2] - 1001.0) < 1e-9 && Math.abs(B[0][3] - 1001.99) < 1e-9);
        T.ok("intervals in ms", B[1][1] == 400 && B[1][3] == 990);
    }

    // ------------------------------------------------------------------ 4. settling
    /** A still day at 60 bpm; bursts at each start s (from d0): 60 s moving at 0.3 g with heart rate 90, then rest at 90 for lat[i] s, then 64. */
    static XrefMetrics.Grid workDay(long d0, int n, final long[] starts, final int[] lat, final boolean lostAfter) {
        return grid(d0, n, new Fill() { public byte[] at(long t) {
            int hr = 60; float mv = 0.01f; int p8 = 20;
            for (int i = 0; i < starts.length; i++) {
                long a = d0 + starts[i], b = a + 60;
                if (t >= a && t < b) { mv = 0.3f; hr = 70 + (int) (t - a) / 3; }
                if (t >= b && t < b + lat[i]) hr = 90;
                if (t >= b + lat[i] && t < b + 300) hr = 64;
                if (lostAfter && t >= b && t < b + 60) p8 = -128;
            }
            return rec(t, hr, null, mv, 0, p8);
        } });
    }

    static XrefMetrics.Grid shortBurst(long d0, int n, final long a, final int len) {
        return grid(d0, n, new Fill() { public byte[] at(long t) { boolean mvOn = t >= a && t < a + len; boolean up = t >= a && t < a + len + 20; return rec(t, up ? 90 : 60, null, mvOn ? 0.3f : 0.01f, 0, 20); } });
    }

    static void settling() {
        final long d0 = at(UK, 2026, 12, 9, 7, 0), s1 = at(UK, 2026, 12, 9, 21, 0);
        int n = (int) (s1 - d0);
        // the 5-second average runs 1 s either side of the movement, so a burst moving for 60 s from a is timed from a + 61: planted rest of L s at 90 bpm = L - 1 s
        XrefMetrics.Settle s = XrefMetrics.settling(workDay(d0, n, new long[] { 3600, 7200, 10800 }, new int[] { 21, 31, 41 }, false), d0, s1);
        T.eq("3 planted bursts", 3, s.bursts); T.eq("all timed", 3, s.timed);
        T.ok("planted settling 20 / 30 / 40 s", s.list.size() == 3 && s.list.get(0).lat == 20 && s.list.get(1).lat == 30 && s.list.get(2).lat == 40);
        T.near("median 30 s", 30, s.value, 0); T.eq("burst length = 60 s moving + the average's edges", 62, s.list.get(0).dur); T.near("start 60 bpm", 60, s.list.get(0).base, 0); T.ok("enough", s.enough);
        T.eq("burst time = its start", d0 + 3600 - 1, s.list.get(0).t);
        T.ok("middle half", s.q25 == 25 && s.q75 == 35);
        XrefMetrics.Settle one = XrefMetrics.settling(workDay(d0, n, new long[] { 3600 }, new int[] { 20 }, false), d0, s1);
        T.ok("one timed burst: not enough, no number", one.timed == 1 && !one.enough && Double.isNaN(one.value));
        XrefMetrics.Settle lost = XrefMetrics.settling(workDay(d0, n, new long[] { 3600, 7200 }, new int[] { 20, 30 }, true), d0, s1);
        T.eq("pulse lock lost for the first minute after the stop: no burst", 0, lost.bursts);
        XrefMetrics.Settle never = XrefMetrics.settling(workDay(d0, n, new long[] { 3600, 7200 }, new int[] { 200, 200 }, false), d0, s1);
        T.ok("not back within 3 minutes: found, not timed", never.bursts == 2 && never.timed == 0 && Double.isNaN(never.list.get(0).lat));
        // a burst 30 s long counts, 29 s does not; one too near the start of the window does not
        final long a = d0 + 5000;
        T.eq("27 s of movement (a 29-s run of the 5-s average): no burst", 0, XrefMetrics.settling(shortBurst(d0, n, a, 27), d0, s1).bursts);
        T.eq("28 s of movement (a 30-s run): a burst", 1, XrefMetrics.settling(shortBurst(d0, n, a, 28), d0, s1).bursts);
        T.eq("burst in the first 2 minutes of the window: left out", 0, XrefMetrics.settling(workDay(d0, n, new long[] { 60 }, new int[] { 20 }, false), d0, s1).bursts);
        // two bursts 15 s apart are one
        XrefMetrics.Grid merged = grid(d0, n, new Fill() { public byte[] at(long t) { long b = d0 + 9000; boolean mvOn = (t >= b && t < b + 40) || (t >= b + 55 && t < b + 95); int hr = t >= b && t < b + 95 + 25 ? 90 : 60; return rec(t, hr, null, mvOn ? 0.3f : 0.01f, 0, 20); } });
        XrefMetrics.Settle sm = XrefMetrics.settling(merged, d0, s1);
        T.ok("gaps under 20 s join one burst", sm.bursts == 1 && sm.list.get(0).dur >= 90);
        T.ok("no records: nothing", XrefMetrics.settling(new XrefMetrics.Grid(d0, n), d0, s1).bursts == 0);
    }

    // ------------------------------------------------------------------ 5. pulse arrival
    static final class Reading { double[] et, ex, ot, ox; boolean[] bad; double[] r; }

    /** 120 s of ECG (R spikes, 500 Hz) and green light (50 Hz) whose pulse foot comes delayMs after each R. More blood = less light. */
    static Reading reading(double delayMs, double t0, long seed, boolean gapOptical) { return reading(delayMs, 0, t0, seed, gapOptical); }

    /** jitterMs: each beat's own delay = delayMs +- up to jitterMs (uniform). */
    static Reading reading(double delayMs, double jitterMs, double t0, long seed, boolean gapOptical) {
        Random rnd = new Random(seed); Reading R = new Reading();
        List<Double> r = new ArrayList<>(); double t = t0 + 0.5; while (t < t0 + 120) { r.add(t); t += 0.9 + 0.15 * rnd.nextDouble(); }
        R.r = new double[r.size()]; for (int i = 0; i < R.r.length; i++) R.r[i] = r.get(i);
        int ne = 120 * 500; R.et = new double[ne]; R.ex = new double[ne]; R.bad = new boolean[ne];
        for (int i = 0; i < ne; i++) { double tt = t0 + i / 500.0; R.et[i] = tt; double v = 20 * Math.sin(2 * Math.PI * 0.3 * tt) + 5 * rnd.nextGaussian();
            for (double rr : R.r) { double d = (tt - rr) / 0.008; if (Math.abs(d) < 6) v += 1500 * Math.exp(-0.5 * d * d); } R.ex[i] = v; }
        int no = 120 * 50; List<double[]> o = new ArrayList<>();
        double[] dl = new double[R.r.length]; Random jr = new Random(seed + 77); for (int i = 0; i < dl.length; i++) dl[i] = delayMs + (jitterMs == 0 ? 0 : jitterMs * (2 * jr.nextDouble() - 1));
        for (int i = 0; i < no; i++) {
            double tt = t0 + i / 50.0; if (gapOptical && tt > t0 + 40 && tt < t0 + 60) continue;
            double blood = 0;
            for (int bi = 0; bi < R.r.length; bi++) { double f = R.r[bi] + dl[bi] / 1000.0, d = tt - f; if (d > 0 && d < 0.12) blood += d / 0.12; else if (d >= 0.12 && d < 0.8) blood += Math.exp(-(d - 0.12) / 0.25); }
            o.add(new double[] { tt, 300000 - 2000 * blood + 50 * Math.sin(2 * Math.PI * 0.05 * tt) });
        }
        R.ot = new double[o.size()]; R.ox = new double[o.size()]; for (int i = 0; i < o.size(); i++) { R.ot[i] = o.get(i)[0]; R.ox[i] = o.get(i)[1]; }
        return R;
    }

    static void pat() {
        double t0 = 1796852688.0;
        Reading a = reading(180, t0, 1, false), b = reading(220, t0, 1, false);
        XrefMetrics.Pat pa = XrefMetrics.pat(a.et, a.ex, a.bad, a.ot, a.ox, t0, new HashSet<Integer>());
        XrefMetrics.Pat pb = XrefMetrics.pat(b.et, b.ex, b.bad, b.ot, b.ox, t0, new HashSet<Integer>());
        T.eq("every planted R peak found", a.r.length, pa.rPeaks);
        T.near("planted 180 ms foot found (tangent foot, band-passed light)", 180, pa.value, 12);
        T.near("planted +40 ms moves the number by 40 ms", 40, pb.value - pa.value, 2);
        System.out.printf(Locale.UK, "xref: pulse arrival planted 180 / 220 ms -> %.1f / %.1f ms (%d / %d beats)%n", pa.value, pb.value, pa.beats, pb.beats);
        T.ok("enough; middle half around the median", pa.enough && pa.q25 <= pa.value && pa.value <= pa.q75 && pa.q75 - pa.q25 < 10);
        T.ok("every beat but the last one or two used when nothing moves", pa.beats >= a.r.length - 2 && pa.beats <= a.r.length - 1);
        Set<Integer> mov = new HashSet<>(); for (int s = 0; s < 60; s++) mov.add(s);
        XrefMetrics.Pat pm = XrefMetrics.pat(a.et, a.ex, a.bad, a.ot, a.ox, t0, mov);
        T.ok("moving seconds 0-59: those beats left out", pm.beats < pa.beats * 0.6 && pm.beats > pa.beats * 0.4);
        boolean noneEarly = true; for (double x : pm.at) if (x - t0 < 60) noneEarly = false; T.ok("no used beat in a moving second (or the one before)", noneEarly);
        Set<Integer> allMov = new HashSet<>(); for (int s = -1; s < 130; s++) allMov.add(s);
        XrefMetrics.Pat pn = XrefMetrics.pat(a.et, a.ex, a.bad, a.ot, a.ox, t0, allMov);
        T.ok("always moving: not enough data, no number", pn.beats == 0 && !pn.enough && Double.isNaN(pn.value));
        Reading g = reading(180, t0, 2, true);
        XrefMetrics.Pat pg = XrefMetrics.pat(g.et, g.ex, g.bad, g.ot, g.ox, t0, new HashSet<Integer>());
        boolean inGap = false; for (double x : pg.at) if (x - t0 >= 39.4 && x - t0 <= 59.9) inGap = true;
        T.ok("beats over a gap in the light record left out", !inGap && pg.beats > 50); T.near("the rest still 180", 180, pg.value, 12);
        Reading w = reading(250, 150, t0, 3, false);
        XrefMetrics.Pat pw = XrefMetrics.pat(w.et, w.ex, w.bad, w.ot, w.ox, t0, null);
        T.ok("beats that disagree (each 100-400 ms): not enough data, no number", pw.beats > 100 && pw.q75 - pw.q25 > XrefMetrics.MAX_PAT_IQR_MS && !pw.enough && Double.isNaN(pw.value));
        boolean[] allBad = new boolean[a.bad.length]; Arrays.fill(allBad, true);
        XrefMetrics.Pat pbad = XrefMetrics.pat(a.et, a.ex, allBad, a.ot, a.ox, t0, null);
        T.ok("lead off all the time: no beats", pbad.beats == 0 && !pbad.enough);
        T.ok("no light record: no number", !XrefMetrics.pat(a.et, a.ex, a.bad, new double[0], new double[0], t0, null).enough);
        T.ok("too little ECG: no number", !XrefMetrics.pat(new double[10], new double[10], new boolean[10], a.ot, a.ox, t0, null).enough);
        // inverted ECG: the R peak is found on its own polarity
        double[] neg = a.ex.clone(); for (int i = 0; i < neg.length; i++) neg[i] = -neg[i];
        T.near("inverted ECG gives the same", pa.value, XrefMetrics.pat(a.et, neg, a.bad, a.ot, a.ox, t0, null).value, 0.5);
        // a long reading takes the chunked band-pass and still finds every beat
        int L = 300000; double[] lt = new double[L], lx = new double[L]; boolean[] lb = new boolean[L]; int beats = 0;
        for (int i = 0; i < L; i++) { lt[i] = t0 + i / 500.0; double ph = (i % 500) - 250; lx[i] = 1500 * Math.exp(-0.5 * (ph / 4.0) * (ph / 4.0)); if (i % 500 == 250) beats++; }
        T.eq("10-minute ECG: every R peak", beats, XrefMetrics.rPeaks(lt, lx, lb, L).length);
    }

    // ------------------------------------------------------------------ the R16 / R20 frame readers
    static void frames() {
        byte[] f = new byte[1584]; f[8] = 47; f[9] = 16; f[32] = 3; f[33] = 0;
        int[] vals = { 1000, -2000, 130000 & 0x3FFFF }; boolean[] lead = { true, true, false };
        for (int k = 0; k < 3; k++) { int r = vals[k] & 0x3FFFF; f[34 + 3 * k] = (byte) (((r >> 16) & 3) | (lead[k] ? 0x80 : 0)); f[35 + 3 * k] = (byte) (r >> 8); f[36 + 3 * k] = (byte) r; }
        List<byte[]> fr = new ArrayList<>(); fr.add(f);
        XrefData.Ecg e = XrefData.ecg(fr, new double[] { 100.0 });
        T.eq("R16: n samples from u16 @32", 3, e.x.length); T.near("R16 sample 1", 1000, e.x[0], 0); T.near("R16 negative sample", -2000, e.x[1], 0); T.near("R16 time = clock + k / 500", 100.004, e.t[2], 1e-9);
        T.ok("R16 bad = lead off or rail", !e.bad[0] && !e.bad[1] && e.bad[2]);
        // R20: a run of counters 10..13 (10 = the 25-sample start record), record 12 stamped one 10-ms tick late; a 25 Hz record; a new run at counter 20
        long ts = 1796852690L; List<byte[]> r20 = new ArrayList<>();
        r20.add(r20(10, ts - 1, 0, 25, 7)); r20.add(r20(11, ts, 0, 50, 100)); r20.add(r20(12, ts + 1, 328, 50, 200)); r20.add(r20(13, ts + 2, 0, 50, 300));
        byte[] slow = r20(14, ts + 3, 0, 25, 9); slow[23] = 25; r20.add(slow);
        r20.add(r20(20, ts + 10, 16384, 50, -5));
        double[][] gr = XrefData.green(r20);
        T.eq("R20: start record and 25 Hz record left out", 200, gr[0].length);
        T.near("R20 on the sample clock: record 11 sample 0 at its stamp", ts, gr[0][0], 1e-9);
        T.near("R20 on the sample clock: the 10-ms late stamp of record 12 does not move its samples", ts + 1.0, gr[0][50], 1e-9);
        T.near("R20 k / 50 inside a record", ts + 2 + 49 / 50.0, gr[0][149], 1e-9);
        T.near("R20 a new run keeps its own stamp (+ sub-second)", ts + 10.5, gr[0][150], 1e-9);
        T.near("R20 green slot A value", 200, gr[1][50], 0); T.near("R20 signed 24-bit", -5, gr[1][150], 0);
        T.eq("moving seconds note", new HashSet<Integer>(Arrays.asList(34, 35, 42)), XrefData.movingSet("34;35;42"));
        T.eq("empty note", 0, XrefData.movingSet("").size());
        List<BpCapture.Cap> caps = new ArrayList<>();
        BpCapture.Cap c1 = new BpCapture.Cap(); c1.ms = (ts - 1200) * 1000L; c1.sys = 140; c1.dia = 90; caps.add(c1);
        BpCapture.Cap c2 = new BpCapture.Cap(); c2.ms = (ts + 300) * 1000L; c2.sys = 128; c2.dia = 80; caps.add(c2);
        T.ok("cuff for a reading: the one 5 min after, not 20 min before", XrefData.cuffNear(caps, ts) == c2);
        T.ok("no cuff in the window: none", XrefData.cuffNear(caps, ts + 7200) == null);
    }

    /** A synthetic layout-20 record: counter, stamp (u32 + u16 / 32768), n samples in block 0 slot A all = v. */
    static byte[] r20(long counter, long ts, int sub, int n, int v) {
        byte[] g = new byte[2140]; g[8] = 47; g[9] = 20;
        for (int i = 0; i < 4; i++) { g[11 + i] = (byte) (counter >> (8 * i)); g[15 + i] = (byte) (ts >> (8 * i)); }
        g[19] = (byte) sub; g[20] = (byte) (sub >> 8); g[23] = 50; g[26] = (byte) n;
        for (int k = 0; k < n; k++) { int q = 26 + 21 + 4 * k, r = v & 0xFFFFFF; g[q] = (byte) r; g[q + 1] = (byte) (r >> 8); g[q + 2] = (byte) (r >> 16); }
        return g;
    }

    // ------------------------------------------------------------------ units and their bounds
    static void units() {
        long t = at(UK, 2026, 12, 10, 6, 59);
        String[] k = XrefData.unitKeys(t, UK, 14);
        T.eq("15 unit keys", 15, k.length); T.eq("06:59 belongs to the day before", "2026-12-09", k[14]); T.eq("oldest key", "2026-11-25", k[0]);
        T.eq("07:00 starts a new unit", "2026-12-10", XrefData.unitKeys(at(UK, 2026, 12, 10, 7, 0), UK, 1)[1]);
        XrefData.Unit u = XrefData.bounds("2026-12-09", UK);
        T.ok("unit bounds 07 / 21 / 23 / 07 + 10 min", u.d0 == at(UK, 2026, 12, 9, 7, 0) && u.s1 == at(UK, 2026, 12, 9, 21, 0) && u.n0 == at(UK, 2026, 12, 9, 23, 0) && u.n1 == at(UK, 2026, 12, 10, 7, 0) && u.end == u.n1 + 600);
        T.ok("bad key: null", XrefData.bounds("x", UK) == null);
        // work(): the night is worked out only once its records reach its end
        XrefMetrics.Grid g = grid(u.d0, (int) (u.end - u.d0 + 1), new Fill() { public byte[] at(long s) { return rec(s, 60, null, 0.01f, 0, 20); } });
        XrefData.Unit a = XrefData.bounds("2026-12-09", UK); XrefData.work(g, a, u.n0 + 3600);
        T.ok("night not over: no night numbers yet, settling yes", a.dip == null && a.ar == null && a.rsa == null && a.se != null && !a.fin);
        XrefData.Unit b = XrefData.bounds("2026-12-09", UK); XrefData.work(g, b, u.end + 3 * 3600);
        T.ok("night over: all four, final 2 h later", b.dip != null && b.ar != null && b.rsa != null && b.se != null && b.fin && b.tl.length() == 540);
    }

    // ------------------------------------------------------------------ the cache file
    static void cache() throws Exception {
        XrefData.Snap s = new XrefData.Snap();
        XrefData.Unit u = XrefData.bounds("2026-12-09", UK); u.rows = 86000; u.fin = true; u.seen = 123;
        u.dip = new XrefMetrics.Dip(); u.dip.value = 1.32; u.dip.night = 59.5; u.dip.day = 60.3; u.dip.nWin = 85; u.dip.nStill = 107; u.dip.enough = true;
        u.ar = new XrefMetrics.Arousal(); u.ar.perHour = 3.47; u.ar.hoursAsleep = 6.6; u.ar.surges = 24; u.ar.with = 23; u.ar.both = 23; u.ar.enough = true; u.ar.hAll = new int[] { 1, 2 }; u.ar.hBoth = new int[] { 1, 1 }; u.ar.hOne = new int[] { 0, 1 }; u.ar.hNone = new int[] { 0, 0 }; u.ar.hAsleepMin = new int[] { 50, 60 };
        XrefMetrics.Surge x = new XrefMetrics.Surge(); x.t = 1796860256L; x.move = true; x.rise = 13.5; u.ar.list.add(x);
        u.rsa = new XrefMetrics.Rsa(); u.rsa.value = 1.3; u.rsa.windows = 28; u.rsa.enough = true;
        u.se = new XrefMetrics.Settle(); u.se.value = 24; u.se.bursts = 4; u.se.timed = 4; u.se.enough = true; XrefMetrics.Burst bu = new XrefMetrics.Burst(); bu.t = 1796839511L; bu.dur = 86; bu.lat = 16; u.se.list.add(bu);
        u.tl = "0012CC"; u.tl0 = u.n0 - 3600;
        s.units.add(u);
        XrefData.Reading r = new XrefData.Reading(); r.unix = 1796852689L; r.file = "realtime_ecg_bin_1796852689.bin"; r.binLen = 586740; r.fin = true; r.pat = new XrefMetrics.Pat(); r.pat.value = 182.4; r.pat.beats = 179; r.pat.enough = true; r.hist = 1796853000L;
        s.readings.add(r);
        ByteArrayOutputStream bo = new ByteArrayOutputStream(); XrefData.write(new DataOutputStream(bo), UK, s);
        XrefData.Cached c = new XrefData.Cached(); XrefData.read(new DataInputStream(new ByteArrayInputStream(bo.toByteArray())), UK, c);
        XrefData.Unit v = c.units.get(0);
        T.ok("cache keeps the unit", v.key.equals("2026-12-09") && v.d0 == u.d0 && v.end == u.end && v.fin && v.rows == 86000 && v.seen == 123);
        T.ok("cache keeps the numbers", v.dip.value == 1.32 && v.dip.nStill == 107 && v.ar.perHour == 3.47 && v.ar.list.get(0).t == 1796860256L && v.ar.list.get(0).move && !v.ar.list.get(0).weak && v.ar.hAsleepMin[1] == 60
                && v.rsa.windows == 28 && v.se.list.get(0).lat == 16 && v.tl.equals("0012CC"));
        T.ok("cache keeps the reading", c.readings.size() == 1 && c.readings.get(0).pat.value == 182.4 && c.readings.get(0).hist == 1796853000L && c.readings.get(0).file.equals(r.file));
        XrefData.Cached other = new XrefData.Cached(); XrefData.read(new DataInputStream(new ByteArrayInputStream(bo.toByteArray())), TimeZone.getTimeZone("America/New_York"), other);
        T.ok("another time zone: the days are dropped (their hours moved), the readings kept", other.units.isEmpty() && other.readings.size() == 1);
        byte[] bytes = bo.toByteArray(); bytes[3] = 99;
        XrefData.Cached old = new XrefData.Cached(); XrefData.read(new DataInputStream(new ByteArrayInputStream(bytes)), UK, old);
        T.ok("another cache version: empty", old.units.isEmpty() && old.readings.isEmpty());
        java.io.File tmp = java.io.File.createTempFile("xref", ".bin"); java.nio.file.Files.write(tmp.toPath(), new byte[] { 0, 0, 0, 1, 0, 5 });
        T.ok("a broken cache file reads as empty", XrefData.readCache(tmp, UK).units.isEmpty()); tmp.delete();
    }

    // ------------------------------------------------------------------ the words of the card and the pages
    static void words() {
        T.eq("night label", "9–10 Dec", XrefCard.nightLabel("2026-12-09")); T.eq("night label over a month", "30 Nov–1 Dec", XrefCard.nightLabel("2026-11-30"));
        T.eq("night label over a year", "31 Dec–1 Jan", XrefCard.nightLabel("2026-12-31")); T.eq("day label", "Wed 9 Dec", XrefCard.dayLabel("2026-12-09"));
        T.eq("negative with a real minus", "−1.7", XrefCard.fmt1(-1.7));
        T.eq("before any load: working", XrefCard.WORKING, XrefCard.rowValue(XrefCard.DIP, null, true)[0]);
        XrefData.Snap s = new XrefData.Snap();
        T.eq("loaded, no night: not enough data", XrefCard.NOT_ENOUGH, XrefCard.rowValue(XrefCard.AROUSAL, s, false)[0]);
        T.eq("no reading: after your next ECG reading", XrefCard.AFTER_ECG, XrefCard.rowValue(XrefCard.PAT, s, false)[0]);
        // 9 nights; the newest with arousal 3.5, the first 8 with 3.0..5.8
        double[] ar = { 5.7, 3.4, 3.8, 5.8, 3.2, 4.0, 3.5, 4.4, 3.47 };
        for (int i = 0; i < ar.length; i++) {
            XrefData.Unit u = XrefData.bounds(String.format(Locale.UK, "2026-12-%02d", i + 1), UK);
            u.dip = new XrefMetrics.Dip(); u.dip.enough = i != 3; u.dip.value = i == 3 ? Double.NaN : 1.0 + i;
            u.ar = new XrefMetrics.Arousal(); u.ar.enough = true; u.ar.perHour = ar[i]; u.ar.hoursAsleep = 6.6; u.ar.surges = 24; u.ar.with = 23; u.ar.both = 23; u.ar.a0 = u.n0;
            u.ar.hAll = new int[8]; u.ar.hBoth = new int[8]; u.ar.hOne = new int[8]; u.ar.hNone = new int[8]; u.ar.hAsleepMin = new int[] { 50, 60, 60, 60, 60, 60, 60, 2 };
            u.rsa = new XrefMetrics.Rsa(); u.rsa.enough = false; u.rsa.windows = 3;
            u.se = new XrefMetrics.Settle(); u.se.enough = i < 8; u.se.value = 10 + i; u.se.timed = i < 8 ? 4 : 1; u.se.bursts = 4;
            s.units.add(u);
        }
        String[] v = XrefCard.rowValue(XrefCard.AROUSAL, s, false); T.ok("arousal row: 3.5 / h", v[0].equals("3.5") && v[1].equals("/ h"));
        T.eq("dip row", "9.0", XrefCard.rowValue(XrefCard.DIP, s, false)[0]);
        T.eq("RSA with too few stretches: not enough data", XrefCard.NOT_ENOUGH, XrefCard.rowValue(XrefCard.RSA, s, false)[0]);
        T.eq("settling: the newest day with a number (one timed burst today is not one)", "17", XrefCard.rowValue(XrefCard.SETTLE, s, false)[0]);
        T.ok("footer names the night", XrefCard.footer(s, false).contains("Numbers from 9–10 Dec."));
        XrefDetail.Page p = XrefDetail.page(XrefCard.AROUSAL, s, UK);
        T.eq("page: 7-night trend", 7, p.trendV.length); T.near("trend ends with this night", 3.47, p.trendV[6], 0);
        T.ok("page: usual band from the 8 nights before (7 or more)", p.band != null && (int) p.band[3] == 8 && p.usualText.startsWith("Grey band: your usual"));
        T.ok("page: sentence counts", p.sentence.startsWith("24 heart-rate surges in 6 h 36 asleep; 23 came with a move or a weaker pulse (23 with both)."));
        T.ok("page: hour note", p.hourNote.startsWith("Asleep 50 min in the 23:00 hour, 2 min in the 06:00 hour."));
        XrefDetail.Page pd = XrefDetail.page(XrefCard.DIP, s, UK);
        T.ok("dip page: 7 nights of the 8 before have a value, so 'needs 7' is not shown", pd.band != null && (int) pd.band[3] == 7);
        s.units.remove(0);
        XrefDetail.Page pd2 = XrefDetail.page(XrefCard.DIP, s, UK);
        T.ok("6 nights with a value: needs 7 nights (6 so far)", pd2.band == null && pd2.usualText.startsWith("Your usual: needs 7 nights (6 so far)"));
        XrefDetail.Page pr = XrefDetail.page(XrefCard.RSA, s, UK);
        T.ok("RSA page: not enough data, and why", pr.bigWords && pr.big.equals(XrefCard.NOT_ENOUGH) && pr.sentence.contains(XrefMetrics.MIN_RSA));
        XrefDetail.Page pp = XrefDetail.page(XrefCard.PAT, s, UK);
        T.ok("pulse arrival page without readings: after your next ECG reading", pp.bigWords && pp.big.equals(XrefCard.AFTER_ECG) && pp.sentence.contains("No ECG reading"));
        XrefData.Reading r = new XrefData.Reading(); r.unix = at(UK, 2026, 12, 9, 21, 44); r.pat = new XrefMetrics.Pat(); r.pat.enough = true; r.pat.value = 182.4; r.pat.q25 = 170.5; r.pat.q75 = 192.0; r.pat.beats = 179; r.sys = 128; r.dia = 80;
        XrefData.Reading r0 = new XrefData.Reading(); r0.unix = r.unix - 86400; r0.why = XrefData.NO_R20; r0.needHist = true;
        s.readings.add(r0); s.readings.add(r);
        T.eq("pulse arrival row", "182", XrefCard.rowValue(XrefCard.PAT, s, false)[0]);
        T.eq("pulse arrival row: the reading and the cuff he typed", "ECG Wed 9 Dec 21:44 \u00b7 cuff 128/80", XrefCard.rowSub(XrefCard.PAT, s, UK));
        T.eq("settling row: its day", "Tue 8 Dec \u00b7 4 bursts timed", XrefCard.rowSub(XrefCard.SETTLE, s, UK));
        T.eq("night rows: no extra line", "", XrefCard.rowSub(XrefCard.DIP, s, UK));
        XrefDetail.Page pq = XrefDetail.page(XrefCard.PAT, s, UK);
        T.ok("pulse arrival page: the reading, the cuff, needs 7 readings", pq.big.equals("182") && pq.over.equals("ECG reading, Wed 9 Dec 21:44") && pq.sentence.contains("Cuff you typed: 128/80") && pq.usualText.contains("needs 7 readings (0 so far)"));
        T.ok("readings list: newest first, the missing pulse-light record said", pq.list.size() == 2 && pq.list.get(0)[1].equals("182 ms") && pq.list.get(1)[1].equals("no pulse-light record yet"));
        T.ok("cuff trend drawn when a cuff was typed", pq.cuffV != null && Double.isNaN(pq.cuffV[0]) && pq.cuffV[1] == 128);
        T.eq("awake note", "Asleep (strap) from 23:00 to 23:20. Not asleep 23:05–23:10.", XrefDetail.awakeNote("22222000002222222222", at(UK, 2026, 12, 9, 23, 0), at(UK, 2026, 12, 9, 23, 0), UK));
        T.ok("every rule line is there", XrefMetrics.HOW_DIP.contains("23:00") && XrefMetrics.HOW_AROUSAL.contains("7 s") && XrefMetrics.HOW_RSA.contains("0.1–0.5 Hz") && XrefMetrics.HOW_SETTLE.contains("0.10 g") && XrefMetrics.HOW_PAT.contains("tangent"));
        T.ok("usual(): fewer than 7 values gives none", XrefMetrics.usual(new long[] { 1, 2, 3, 4, 5, 6 }, new double[] { 1, 2, 3, 4, 5, 6 }, 10, 30) == null);
        double[] ub = XrefMetrics.usual(new long[] { 1, 2, 3, 4, 5, 6, 7, 99 }, new double[] { 1, 2, 3, 4, 5, 6, 7, 100 }, 10, 30);
        T.ok("usual(): middle half of the 7 before the cut (UsualRule)", ub != null && ub[0] == 2.5 && ub[1] == 4 && ub[2] == 5.5 && ub[3] == 7);
    }

    // ------------------------------------------------------------------ review (REVIEW_X, 10 Dec): mutants that survived, and the fixes
    static void review() {
        // pulse drop: 6 below its 60-s median is 'weaker', 5 is not (the mutant asked for 8)
        final long t = 1796860000L;
        for (final int drop : new int[] { 5, 6 }) {
            XrefMetrics.Grid g = grid(t - 100, 200, new Fill() { public byte[] at(long s) { return rec(s, 55, null, 0.01f, 2, s == t + 3 ? 20 - drop : 20); } });
            T.eq("classify: pulse strength down " + drop + " -> weaker " + (drop >= 6), drop >= 6, XrefMetrics.classify(g, t)[1]);
        }
        XrefMetrics.Grid g7 = grid(t - 100, 200, new Fill() { public byte[] at(long s) { return rec(s, 55, null, 0.01f, 2, s == t + 11 || s == t - 3 ? 0 : 20); } });
        T.ok("classify: drops outside -2..+10 s do not count", !XrefMetrics.classify(g7, t)[1]);
        XrefMetrics.Grid gm = grid(t - 100, 200, new Fill() { public byte[] at(long s) { return rec(s, 55, null, s == t + 11 || s == t - 11 ? 0.3f : s == t + 10 ? 0.049f : 0.01f, 2, 20); } });
        T.ok("classify: 0.049 g, or a move 11 s away, is not a move", !XrefMetrics.classify(gm, t)[0]);
        XrefMetrics.Grid gm2 = grid(t - 100, 200, new Fill() { public byte[] at(long s) { return rec(s, 55, null, s == t - 10 ? 0.06f : 0.01f, 2, 20); } });
        T.ok("classify: 0.06 g 10 s before is a move", XrefMetrics.classify(gm2, t)[0]);
        // breaths: 8 to 40 points (2-10 s) between up-crossings
        T.eq("breaths 8 points apart counted", 9, XrefMetrics.breaths(saw(8, 10)).length); T.near("breath rise to fall", 2.0, XrefMetrics.breaths(saw(8, 10))[0], 0);
        T.eq("breaths 7 points apart (1.75 s) not counted", 0, XrefMetrics.breaths(saw(7, 10)).length);
        T.eq("breaths 4 points apart (1 s) not counted", 0, XrefMetrics.breaths(saw(4, 20)).length);
        T.eq("breaths 40 points apart counted", 2, XrefMetrics.breaths(saw(40, 3)).length); T.eq("41 points apart not", 0, XrefMetrics.breaths(saw(41, 3)).length);
        // RSA: a 5-minute stretch needs 90 % of its seconds asleep: 270 of 300 yes, 269 no
        final long d0 = at(UK, 2026, 12, 9, 7, 0), n0 = at(UK, 2026, 12, 9, 23, 0), n1 = at(UK, 2026, 12, 10, 7, 0);
        int n = (int) (n1 + 600 - d0 + 1);
        T.eq("RSA: 270 s of 300 asleep: every stretch", 96, XrefMetrics.rsa(rsaNightAsleep(d0, n, n0, n1, 270), n0, n1).windows);
        T.eq("RSA: 269 s of 300 asleep: none (half asleep is not enough)", 0, XrefMetrics.rsa(rsaNightAsleep(d0, n, n0, n1, 269), n0, n1).windows);
        // settling: within 5 bpm of the start, not 8: 90 bpm for 10 s, 67 (start + 7) for 30 s, then 64
        final long s1 = at(UK, 2026, 12, 9, 21, 0); final long a = d0 + 3600, b = a + 60;
        XrefMetrics.Grid band = grid(d0, (int) (s1 - d0), new Fill() { public byte[] at(long x) {
            int hr = 60; float mv = 0.01f;
            if (x >= a && x < b) { mv = 0.3f; hr = 80; }
            if (x >= b && x < b + 11) hr = 90; else if (x >= b + 11 && x < b + 41) hr = 67; else if (x >= b + 41 && x < b + 300) hr = 64;
            return rec(x, hr, null, mv, 0, 20);
        } });
        XrefMetrics.Settle sb = XrefMetrics.settling(band, d0, s1);
        T.ok("settling: 67 bpm (start + 7) is not settled; timed from 64 (start + 4): 40 s", sb.list.size() == 1 && sb.list.get(0).lat == 40);
        // pulse arrival: movement noted in the NEXT second also takes the beat out
        double pt0 = 1796852688.0; Reading rd = reading(180, pt0, 1, false);
        Set<Integer> odd = new HashSet<>(); for (int s = -1; s < 130; s += 2) odd.add(s);
        T.eq("PAT: movement in every odd second takes out every beat (its own second or the next)", 0, XrefMetrics.pat(rd.et, rd.ex, rd.bad, rd.ot, rd.ox, pt0, odd).beats);
        // median of an even count = the mean of the middle two
        T.near("median of 4 values", 2.5, XrefMetrics.median(new double[] { 4, 1, 3, 2 }, 4), 0); T.near("median of 2", 1.5, XrefMetrics.median(new double[] { 2, 1 }, 2), 0);
        T.near("median of 3", 2, XrefMetrics.median(new double[] { 3, 1, 2 }, 3), 0); T.ok("median of none", Double.isNaN(XrefMetrics.median(new double[0], 0)));
        // 5: a cached day is redone when its stored rows changed
        XrefData.Unit u = XrefData.bounds("2026-12-09", UK); u.fin = true; u.rows = 86000; u.seen = 5;
        T.ok("redo: final day, same row count: kept", !XrefData.redo(u, 86000, 99)); T.ok("redo: final day, rows added (import / restore): redone", XrefData.redo(u, 86120, 99));
        T.ok("redo: final day, rows gone: redone", XrefData.redo(u, 0, 99));
        u.fin = false; T.ok("redo: unfinished day, nothing newer: kept", !XrefData.redo(u, 1, 5)); T.ok("redo: unfinished day, newer records: redone", XrefData.redo(u, 1, 6)); T.ok("redo: none cached", XrefData.redo(null, 0, 0));
        XrefMetrics.Grid gu = grid(u.d0, (int) (u.end - u.d0 + 1), new Fill() { public byte[] at(long s) { return (s / 60) % 3 == 0 ? null : rec(s, 60, null, 0.01f, 0, 20); } });
        XrefData.Unit w = XrefData.bounds("2026-12-09", UK); XrefData.work(gu, w, u.end + 3 * 3600);
        T.eq("work(): rows = the records the grid holds", gu.records(), w.rows);
        // 4, 6: ordinary readings only; a reading whose report was set aside is left out
        T.ok("use: ordinary", XrefData.use(ReadingsIndex.ORDINARY, false)); T.ok("use: lead run left out", !XrefData.use(ReadingsIndex.LEAD, false));
        T.ok("use: Lab run left out", !XrefData.use(ReadingsIndex.LAB, false)); T.ok("use: set aside left out", !XrefData.use(ReadingsIndex.ORDINARY, true));
        long st = 1796852689L;
        Set<Long> listed = new HashSet<>(), removed = new HashSet<>(); removed.add(st - 1);
        T.ok("aside: report only in removed/ (1 s from the bin): set aside", XrefData.aside(listed, removed, st));
        listed.add(st - 1); T.ok("aside: a report still on the list: not set aside", !XrefData.aside(listed, removed, st));
        T.ok("aside: no report anywhere: not set aside", !XrefData.aside(new HashSet<Long>(), new HashSet<Long>(), st));
        T.ok("aside: a removed report 31 s away is another reading", !XrefData.aside(new HashSet<Long>(), new HashSet<Long>(java.util.Collections.singletonList(st + 31)), st));
        T.eq("report stamp", 1796852688L, XrefData.reportStamp("ecg_report_1796852688.html"));
        T.eq("report stamp of a second copy set aside", 1796852688L, XrefData.reportStamp("1765400000123_ecg_report_1796852688.html"));
        T.eq("not a report", 0L, XrefData.reportStamp("ecg_strip_1796852688.png")); T.eq("short stamp", 0L, XrefData.reportStamp("ecg_report_17968.html"));
        T.eq("report stamps of a folder", 2, XrefData.reportStamps(new java.io.File[] { new java.io.File("ecg_report_1796852688.html"), new java.io.File("x.txt"), new java.io.File("9_ecg_report_1796852000.html") }).size());
        T.eq("no folder", 0, XrefData.reportStamps(null).size());
        // 2, 3, 4, 7: the words
        T.ok("dip: 'at night (23:00-07:00)', not 'asleep'", XrefDetail.WHAT[0].contains("at night (23:00") && !XrefDetail.WHAT[0].contains("asleep"));
        XrefData.Snap sn = new XrefData.Snap(); XrefData.Unit du = XrefData.bounds("2026-12-09", UK);
        du.dip = new XrefMetrics.Dip(); du.dip.enough = true; du.dip.value = 1.3; du.dip.night = 59.5; du.dip.day = 60.3; du.dip.nWin = 85; du.dip.nStill = 107; sn.units.add(du);
        XrefDetail.Page dp = XrefDetail.page(XrefCard.DIP, sn, UK);
        T.ok("dip page sentence: at night (23:00-07:00)", dp.sentence.contains("lower at night (23:00–07:00) than in still, awake minutes") && !dp.sentence.contains("asleep"));
        T.ok("pulse arrival 'at the strap' / 'under the strap', nowhere 'wrist'", XrefCard.ROW[XrefCard.PAT].contains("at the strap") && XrefDetail.WHAT[XrefCard.PAT].contains("under the strap") && noWrist());
        T.ok("timing: inferred, not measured; ECG filter delay may shorten it; 20 ms; own trend", XrefDetail.PAT_OPEN.contains("inferred, not measured") && XrefDetail.PAT_OPEN.contains("filter delay")
                && XrefDetail.PAT_OPEN.contains("may make the number a little short") && XrefDetail.PAT_OPEN.startsWith("Timing within about 20 ms; fine for your own trend."));
        XrefData.Reading r = new XrefData.Reading(); r.unix = st; r.pat = new XrefMetrics.Pat(); r.pat.enough = true; r.pat.value = 181; r.pat.beats = 177; sn.readings.add(r);
        XrefDetail.Page pp = XrefDetail.page(XrefCard.PAT, sn, UK);
        T.ok("PAT page: one line, the Pro report times the PEAK, this page the FOOT", pp.note.equals(XrefDetail.PAT_PEAK) && pp.note.contains("PEAK") && pp.note.contains("FOOT") && pp.note.contains("Pro ECG report"));
        T.ok("PAT page: lead runs and set-aside reports said to be left out", pp.extraHow.contains("lead runs") && pp.extraHow.contains("taken off the list"));
        T.ok("other pages: no PEAK line", XrefDetail.page(XrefCard.DIP, sn, UK).note.isEmpty());
    }

    static boolean noWrist() {
        List<String> all = new ArrayList<>(Arrays.asList(XrefCard.ROW)); all.addAll(Arrays.asList(XrefDetail.WHAT)); all.addAll(Arrays.asList(XrefDetail.BIG_UNIT)); all.addAll(Arrays.asList(XrefDetail.HOW));
        all.addAll(Arrays.asList(XrefDetail.MIN)); all.add(XrefDetail.PAT_OPEN); all.add(XrefDetail.PAT_PEAK.replace("'Pulse arrival at the wrist'", "")); all.add(XrefData.NO_R20);
        for (String x : all) if (x.toLowerCase(Locale.UK).contains("wrist")) return false;
        return true;
    }

    /** reps x (one point at -1, then period - 1 points at +1): up-crossings exactly 'period' points apart, rise to fall 2. */
    static double[] saw(int period, int reps) { double[] h = new double[period * reps + 1]; for (int i = 0; i < h.length; i++) h[i] = i % period == 0 ? -1 : 1; return h; }

    /** rsaNight with each 5-minute stretch from 'from' asleep for its first 'asleep' seconds (awake the rest). */
    static XrefMetrics.Grid rsaNightAsleep(long d0, int n, final long from, final long to, final int asleep) {
        final XrefMetrics.Grid g = rsaNight(d0, n, from, to, 3.0, 0.25, 0.01f, 2, false);
        for (int i = 0; i < g.n; i++) { long s = g.t0 + i; if (s >= from && g.st[i] >= 0) g.st[i] = ((s - from) % 300) < asleep ? 2 : 0; }
        return g;
    }

    // ------------------------------------------------------------------ the class stays pure; no real data in this tree
    static void guards() throws Exception {
        String src = T.text("app/src/main/java/com/noop/mgecg/XrefMetrics.java");
        T.ok("XrefMetrics has no android. reference", !Pattern.compile("(^|[^A-Za-z0-9_.\"/])android\\.[a-z]+\\.[A-Z*]", Pattern.MULTILINE).matcher(src).find());
        for (String f : new String[] { "XrefMetrics", "XrefData", "XrefCard", "XrefDetail" }) {
            String s = T.text("app/src/main/java/com/noop/mgecg/" + f + ".java");
            T.ok(f + ": FILE VERSION header", s.contains("// FILE VERSION 0.129.0"));
            T.ok(f + ": no write to the day log (no INSERT / UPDATE / DELETE / CREATE / ALTER / execSQL)", !Pattern.compile("\\b(INSERT|UPDATE|DELETE|CREATE|ALTER|DROP|REPLACE)\\b|execSQL|\\b(db|d)\\.(insert|update|delete|replace)").matcher(s).find());
            T.ok(f + ": nothing sent to the strap", !s.contains("writeCharacteristic") && !s.contains("BluetoothGatt"));
        }
        String data = T.text("app/src/main/java/com/noop/mgecg/XrefData.java");
        T.ok("XrefData reads table r18 with SELECT only", data.contains("SELECT ts, substr(rec, 23, 87) FROM r18"));
    }
}
