package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (BEATS) the data of the light pages onebeat.html and everybeat.html: pure builders (everyJson, oneJson, place, pullOf: tested in LightBeats151Test) and a thin reader
//   (everyBeat, oneBeat: worker thread only). Reads files this copy already holds; writes one small cache in the app's cache folder; stores no night value, sends nothing, asks no strap anything.
//
// WHICH READINGS (both pages): the Readings page's own rules (ReadingsData / ReadingsIndex): kind Ordinary (so no lead run, no Lab run and nothing LabMark keeps out), grade A or B, not tagged After
//   exercise, the strap at its usual place (one lead only), an averaged beat in the report (meta ecg-beat, OwnBeat), upright. uV at the scale in use now (as OwnBeat.history).
// NOISE of an averaged beat: the spread (SD, uV) of its quiet stretch 440 to 600 ms after the spike round a smooth curve. The page draws a noisier beat fainter; no beat is hidden for it.
//
// everybeat: v 1 | page | ok | title | head | foot | miss | sheet [[word, sentence]] | xs[] ms from the spike | b[] {t label, d local day number, c clock hour 0..24, r spike uV, n noise uV, y[] uV at xs}
//            oldest first | mid[] the middle beat (point-by-point median) | same = the middle likeness (correlation with it) | hrs[24] {n, r middle spike uV or null} | am, pm {n, r}: 04 to 11 and 17 to 22
//            (ReadingsIndex.slotOfHour) | headH the headline by the clock
// onebeat:   v 1 | page | ok | title | head | foot | miss | sheet | slow (times slower) | t date | bpm | from, step, y[] the averaged beat, uV | p 1 = the report timed a P wave (ecg-pr) and prMs |
//            wrist, ankle: null or {ms, lo, hi (middle half of the beats), n beats, rl, rh, rn (lowest and highest middle over all steady readings, how many), w[] the averaged pulse every 10 ms from -100, 0..1}
//            | big, unit, say: the figure and words the finished picture rests on | dl, dh, dn: ankle minus wrist over the runs that have both
// PULSE ARRIVAL = XrefMetrics.pat (the app's own: the foot of the green-light pulse after each ECG spike of the SAME strap, so no two clocks are compared). Shown only when STEADY: 30 or more beats and their
//   middle half within 30 ms, at 80 to 450 ms. A run whose pulse seems to reach the ankle more than EARLY_MS BEFORE the wrist points to a timing fault: wrist only, out of the ankle's range and out of dl / dh / dn. The wrist comes from this copy's own files; the ankle only from a lead run's one zip (MG_run_*.zip, which copy A makes and therefore may read), both places from the same run.

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class LightBeats {
    private LightBeats() {}

    static final int MIN_READINGS = 20, MAX_READINGS = 700, MIN_SLOT = 5;
    static final double STEADY_MS = 30.0, SAME = 0.95, SLOW = 25.0, EARLY_MS = 10.0;
    static final int W_FROM = -100, W_STEP = 10, W_N = 81;                 // the averaged pulse: -100 to +700 ms
    private static volatile String whyEvery = "", whyOne = "";
    /** Why the last everyBeat / oneBeat gave null ("" = it did not): one calm sentence for the caller. */
    static String why(String page) { return "onebeat".equals(page) ? whyOne : whyEvery; }

    // ------------------------------------------------------------------ one averaged beat
    // was: static final class Rec { long ts; double[] g; double hr = Double.NaN, r = Double.NaN, noise = Double.NaN; String place = ""; }      // 0.155.0 LIGHTECG (was)
    static final class Rec { long ts; double[] g; double hr = Double.NaN, r = Double.NaN, noise = Double.NaN; String place = ""; boolean regular155; }      // 0.155.0 LIGHTECG
    private static int ix(double ms) { return (int) Math.round((ms - OwnBeat.G0) / OwnBeat.GSTEP); }

    /** The averaged beat of a report head on OwnBeat's grid, at the scale in use now; null = none, not whole, or not upright. */
    static Rec rec(long ts, String head, double uvNow) {
        OwnBeat.Beat b = OwnBeat.parse(OwnRange.meta(head, "ecg-beat")); if (b == null) return null;
        double uv = OwnBeat.num(OwnRange.meta(head, "ecg-uv"));
        Rec r = new Rec(); r.ts = ts; r.g = OwnBeat.toGrid(b, Double.isNaN(uv) || uv <= 0 ? 1.0 : uvNow / uv); r.hr = OwnBeat.num(OwnRange.meta(head, "ecg-hr"));
        double hi = 0, lo = 0;
        for (double v : r.g) if (Double.isNaN(v)) return null;
        for (int i = ix(-60); i <= ix(100); i++) { if (Math.abs((i - ix(0)) * OwnBeat.GSTEP) <= 40) hi = Math.max(hi, r.g[i]); lo = Math.min(lo, r.g[i]); }
        if (!(hi > 100) || hi < -lo) return null;                          // no clear upright spike: another lead, or upside down
        r.r = hi; r.noise = noise(r.g); return r;
    }

    /** SD (uV) of 440 to 600 ms after the spike round its best parabola. */
    static double noise(double[] g) {
        int a = ix(440), n = g.length - a; double[][] m = new double[3][4];
        for (int i = 0; i < n; i++) { double x = 2.0 * i / (n - 1) - 1; double[] p = { 1, x, x * x }; for (int j = 0; j < 3; j++) { for (int k = 0; k < 3; k++) m[j][k] += p[j] * p[k]; m[j][3] += p[j] * g[a + i]; } }
        for (int c = 0; c < 3; c++) for (int j = 0; j < 3; j++) if (j != c) { double f = m[j][c] / m[c][c]; for (int k = c; k < 4; k++) m[j][k] -= f * m[c][k]; }
        double s = 0; for (int i = 0; i < n; i++) { double x = 2.0 * i / (n - 1) - 1, d = g[a + i] - m[0][3] / m[0][0] - m[1][3] / m[1][1] * x - m[2][3] / m[2][2] * x * x; s += d * d; }
        return Math.sqrt(s / n);
    }

    /** The points of a beat the page draws (ms from the spike): close together where the beat is steep. */
    static double[] xs() {
        List<Double> l = new ArrayList<>(); double t = -300;
        while (t <= 600) { l.add(t); t += t < -152 ? 16 : t < -40 ? 8 : t < 60 ? 4 : t < 440 ? 12 : 20; }
        double[] o = new double[l.size()]; for (int i = 0; i < o.length; i++) o[i] = l.get(i); return o;
    }

    /** "Wrist", "Ankle L" ... from a stored tag ("Table @ Wrist"); "" when it names no place. */
    static String place(String tag) { String t = tag == null ? "" : tag; int i = t.indexOf("@ "); return i < 0 ? "" : t.substring(i + 2).trim(); }

    /** One place only, so one lead: the most common one stays (no place named = the copy's own: the ankle on C, else the wrist). */
    static List<Rec> onePlace(List<Rec> all, boolean ankleCopy) {
        Map<String, Integer> n = new HashMap<>(); String best = "";
        for (Rec r : all) { if (r.place.isEmpty()) r.place = ankleCopy ? "Ankle L" : "Wrist"; Integer c = n.get(r.place); n.put(r.place, c == null ? 1 : c + 1); }
        for (Map.Entry<String, Integer> e : n.entrySet()) if (best.isEmpty() || e.getValue() > n.get(best) || (e.getValue().equals(n.get(best)) && e.getKey().compareTo(best) < 0)) best = e.getKey();
        List<Rec> o = new ArrayList<>(); for (Rec r : all) if (r.place.equals(best)) o.add(r);
        Collections.sort(o, new Comparator<Rec>() { @Override public int compare(Rec a, Rec b) { return Long.compare(a.ts, b.ts); } });
        return o.size() > MAX_READINGS ? new ArrayList<Rec>(o.subList(o.size() - MAX_READINGS, o.size())) : o;
    }

    static double med(List<Double> v) { double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); return a.length == 0 ? Double.NaN : ProDsp.median(a); }

    static String fewWords(int n) { return "This page needs " + MIN_READINGS + " clear ECG readings at rest. You have " + n + " so far."; }

    /** everybeat.html's object, or null with fewer than MIN_READINGS (fewWords says so). */
    static String everyJson(List<Rec> rs, TimeZone tz, boolean ankleCopy) {
        if (rs == null || rs.size() < MIN_READINGS) return null;
        List<double[]> gs = new ArrayList<>(); for (Rec r : rs) gs.add(r.g);
        double[] m = OwnBeat.median(gs), xs = xs(); int a = ix(-252);
        double[] mt = Arrays.copyOfRange(m, a, m.length);
        List<Double> same = new ArrayList<>(); List<List<Double>> hr = new ArrayList<>(); for (int i = 0; i < 24; i++) hr.add(new ArrayList<Double>());
        List<Double> am = new ArrayList<>(), pm = new ArrayList<>();
        StringBuilder b = new StringBuilder("["); Calendar c = Calendar.getInstance(tz, Locale.UK);
        for (int i = 0; i < rs.size(); i++) {
            Rec r = rs.get(i); c.setTimeInMillis(r.ts * 1000L); int h = c.get(Calendar.HOUR_OF_DAY);
            same.add(ProDsp.corr(Arrays.copyOfRange(r.g, a, m.length), mt)); hr.get(h).add(r.r);
            int s = ReadingsIndex.slotOfHour(h); if (s == ReadingsIndex.MORNING) am.add(r.r); else if (s == ReadingsIndex.EVENING) pm.add(r.r);
            double[] y = new double[xs.length]; for (int k = 0; k < y.length; k++) y[k] = r.g[ix(xs[k])];
            if (i > 0) b.append(',');
            b.append(new J().s("t", ReadingsIndex.fmt("EEE d MMM, HH:mm", r.ts * 1000L, tz)).n("d", Math.floorDiv(r.ts * 1000L + tz.getOffset(r.ts * 1000L), 86400000L), 0).n("c", h + c.get(Calendar.MINUTE) / 60.0, 2)
                    .n("r", r.r, 0).n("n", r.noise, 1).a("y", y, 0).end());
        }
        StringBuilder hb = new StringBuilder("["); for (int h = 0; h < 24; h++) { if (h > 0) hb.append(','); hb.append(new J().n("n", hr.get(h).size(), 0).n("r", med(hr.get(h)), 0).end()); }
        double[] my = new double[xs.length]; for (int k = 0; k < my.length; k++) my[k] = m[ix(xs[k])];
        double sm = med(same), ra = med(am), rp = med(pm); String where = ankleCopy ? "ankle" : "wrist";
        long t0 = rs.get(0).ts * 1000L, t1 = rs.get(rs.size() - 1).ts * 1000L;
        return new J().n("v", 1, 0).s("page", "everybeat").raw("ok", "true").s("title", "Every beat since " + ReadingsIndex.fmt("d MMMM", t0, tz))
                .s("head", sm >= SAME ? "It looks like itself" : "Every reading, side by side").s("headH", headHour(am.size(), ra, pm.size(), rp)).n("same", sm, 3)
                .a("xs", xs, 0).raw("b", b.append(']').toString()).a("mid", my, 0).raw("hrs", hb.append(']').toString())
                .raw("am", new J().n("n", am.size(), 0).n("r", ra, 0).end()).raw("pm", new J().n("n", pm.size(), 0).n("r", rp, 0).end())
                .s("foot", "Your " + rs.size() + " readings, " + ReadingsIndex.fmt("d MMM", t0, tz) + " to " + ReadingsIndex.fmt("d MMM", t1, tz) + ", " + where + " strap")
                .sheet(new String[][] {
                    { "One strand", "One ECG reading: all its clean beats averaged into one. The tall point is the heartbeat's main spike." },
                    // was: { "Which ones", "Readings at rest, grade A or B, from the same place on your body. Tests, lead runs and readings after exercise are left out." },      // 0.155.0 RVFIX (was)
                    { "Which ones", "Readings at rest, grade A or B, with a regular rhythm, from the same place on your body. Tests, lead runs and readings after exercise are left out." },      // 0.155.0 RVFIX
                    { "Depth", "The newest reading is in front. A wider gap means days without a reading." },
                    { "Colour", "The clock: gold is morning (04 to 11), teal is day, violet is evening and night." },
                    { "Faint", "A noisier reading. Its small wobbles are noise, so it is drawn fainter. That is not a change in your heart." },
                    { "Same shape", "Only the shape is compared, not the height. It says the beats are alike, not that they are good or bad." },
                    { "By the hour", "The same strands in clock order. The number under each hour is how many readings stand behind it. Few readings mean a rough height." },
                    { "Why it moves", "How tall the spike looks depends on how the " + where + " sees the heart. In your own tests the chest belt's spike stayed level when the wrist's was small. So the " + where + "'s view changes; the cause is not known." },
                    { "Not a check", "This is a picture of your readings, not an all-clear." } })
                .end();
    }

    /** The headline by the clock: morning against evening, only with MIN_SLOT readings in both. */
    static String headHour(int na, double ra, int np, double rp) {
        if (na < MIN_SLOT || np < MIN_SLOT || !(rp > 0)) return "The same beats by the clock";
        double q = ra / rp;
        return q <= 0.6 && q >= 0.4 ? "Mornings, about half as tall" : q < 0.85 ? "The spike is smaller in the morning" : q > 1.18 ? "The spike is taller in the morning" : "About the same height all day";
    }

    // ------------------------------------------------------------------ one beat, three places
    static final class Place {
        double ms = Double.NaN, q25 = Double.NaN, q75 = Double.NaN; int n; double[] w = new double[0];
        boolean steady() { return n >= XrefMetrics.MIN_PAT_BEATS && q75 - q25 <= STEADY_MS && ms >= 80 && ms <= 450 && w.length == W_N; }
    }
    static final class Shot { String key = ""; long ts; String beat = "", grade = ""; double uv = Double.NaN, hr = Double.NaN, pr = Double.NaN; Place wrist, ankle; boolean again; }

    /** The pulse arrival (XrefMetrics.pat) and the averaged pulse of one strap: its ECG, its green light, the seconds with movement. null = no pulse record. */
    static Place place(XrefData.Ecg e, double[][] gr, double t0, Set<Integer> moving) {
        if (e == null || gr == null || gr[0].length < 150) return null;
        XrefMetrics.Pat p = XrefMetrics.pat(e.t, e.x, e.bad, gr[0], gr[1], t0, moving);
        Place o = new Place(); o.n = p.beats; o.q25 = p.q25; o.q75 = p.q75; if (p.beats > 0) o.ms = ProDsp.median(p.ms);
        if (p.beats < 10) return o;
        int n = gr[0].length; double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = -gr[1][i];
        x = ProDsp.filtfilt(x, ProDsp.bandPass(0.5, 8, 50));
        double[] s = new double[W_N]; int k = 0;
        for (double at : p.at) {
            double[] y = new double[W_N]; boolean ok = true;
            for (int j = 0; j < W_N && ok; j++) {
                double t = at + (W_FROM + j * W_STEP) / 1000.0; int i = Arrays.binarySearch(gr[0], t); if (i < 0) i = -i - 2;
                if (i < 0 || i + 1 >= n || gr[0][i + 1] - gr[0][i] > 0.05) { ok = false; break; }
                double f = (t - gr[0][i]) / (gr[0][i + 1] - gr[0][i]); y[j] = x[i] * (1 - f) + x[i + 1] * f;
            }
            if (ok) { k++; for (int j = 0; j < W_N; j++) s[j] += y[j]; }
        }
        if (k < 10) return o;
        double lo = 1e18, hi = -1e18; for (double v : s) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        if (hi > lo) { for (int j = 0; j < W_N; j++) s[j] = (s[j] - lo) / (hi - lo); o.w = s; }
        return o;
    }

    private static boolean ok(Place p) { return p != null && p.steady(); }

    /** Ankle minus wrist of a run in whole ms, NaN without both places steady. */
    static double diff(Shot s) { return ok(s.wrist) && ok(s.ankle) ? Math.rint(s.ankle.ms) - Math.rint(s.wrist.ms) : Double.NaN; }
    /** The pulse seems to reach the ankle more than EARLY_MS before the wrist: a timing fault, not a finding. */
    static boolean tooEarly(Shot s) { return diff(s) < -EARLY_MS; }
    /** The ankle of this run may be drawn and counted. */
    private static boolean ankleOk(Shot s) { return ok(s.ankle) && !tooEarly(s); }

    /** The reading to show: the newest with both places steady, else the newest with one, else the newest with a beat. */
    static Shot pick(List<Shot> all) {
        Shot b = null; int bs = -1;
        for (Shot s : all) { if (OwnBeat.parse(s.beat) == null) continue; int v = (ok(s.wrist) ? 1 : 0) + (ankleOk(s) ? 1 : 0); if (v > bs || (v == bs && s.ts > b.ts)) { b = s; bs = v; } }
        return b;
    }

    static String aRound(double v) { return String.valueOf(Math.round(v)); }

    /** onebeat.html's object, or null without a usable averaged beat. */
    static String oneJson(List<Shot> all, TimeZone tz, double uvNow) {
        Shot s = all == null ? null : pick(all); if (s == null) return null;
        OwnBeat.Beat b = OwnBeat.parse(s.beat); double f = Double.isNaN(s.uv) || s.uv <= 0 ? 1.0 : uvNow / s.uv; double[] y = b.v.clone(); for (int i = 0; i < y.length; i++) y[i] *= f;
        boolean w = ok(s.wrist), k = ankleOk(s), p = s.pr >= 60 && s.pr <= 300;
        List<Double> d = new ArrayList<>(); int out = 0; for (Shot q : all) if (tooEarly(q)) out++; else if (!Double.isNaN(diff(q))) d.add(diff(q));
        String say; double df = k && w ? diff(s) : Double.NaN;
        if (w && k) say = Math.abs(df) < 10 ? "apart: wrist and ankle almost together" : df > 0 ? "later at the ankle than at the wrist" : "earlier at the ankle than at the wrist";
        else if (w) say = "from the spike to your wrist";
        else if (k) say = "from the spike to your ankle";
        else say = "in this reading";
        double big = w && k ? Math.abs(df) : w ? s.wrist.ms : k ? s.ankle.ms : s.hr;
        J j = new J().n("v", 1, 0).s("page", "onebeat").raw("ok", "true").s("title", "One heartbeat, " + Math.round(SLOW) + " times slower")
                .s("head", w && k ? "One beat, three places" : w ? "One beat, chest to wrist" : k ? "One beat, chest to ankle" : "One beat, slowed right down")
                .n("slow", SLOW, 0).s("t", ReadingsIndex.fmt("EEE d MMM, HH:mm", s.ts * 1000L, tz)).n("bpm", s.hr, 0).n("from", b.start, 0).n("step", b.step, 0).a("y", y, 0).n("p", p ? 1 : 0, 0).n("prMs", p ? s.pr : Double.NaN, 0)
                .raw("wrist", w ? side(s.wrist, all, true) : null).raw("ankle", k ? side(s.ankle, all, false) : null).n("big", big, 0).s("unit", w || k ? "ms" : "bpm").s("say", say);
        if (!d.isEmpty()) j.n("dl", Collections.min(d), 0).n("dh", Collections.max(d), 0).n("dn", d.size(), 0);
        List<String[]> sh = new ArrayList<>();
        sh.add(new String[] { "The beat", "All the clean beats of one reading averaged into one, " + ReadingsIndex.fmt("EEE d MMM, HH:mm", s.ts * 1000L, tz) + ", played " + Math.round(SLOW) + " times slower." });
        if (p) sh.add(new String[] { "Upper chambers", "The small wave before the spike. The report timed it " + aRound(s.pr) + " ms before the main spike begins." });
        sh.add(new String[] { "The spike", "The main chambers' electrical signal. All times here count from its tip." });
        if (w || k) {
            sh.add(new String[] { "The pulse", "Each strap times its own ECG spike and the start of its own green-light pulse. Measured on " + (w ? s.wrist.n + " beats at the wrist" : "") + (w && k ? " and " : "") + (k ? s.ankle.n + " at the ankle" : "") + "." });
            sh.add(new String[] { "The spread", "Half of the beats fell within " + (w ? aRound(s.wrist.q25) + " to " + aRound(s.wrist.q75) + " ms at the wrist" : "") + (w && k ? " and " : "") + (k ? aRound(s.ankle.q25) + " to " + aRound(s.ankle.q75) + " ms at the ankle" : "") + ". A reading is shown only when this is 30 ms or less." });
            if (d.size() > 1) sh.add(new String[] { "It varies", "Ankle minus wrist went from " + aRound(Collections.min(d)) + " to " + aRound(Collections.max(d)) + " ms over " + d.size() + " runs. Arm height, posture, warmth and how the strap sits all move these times." });
            else sh.add(new String[] { "It varies", "Arm height, posture, warmth and how the strap sits all move these times. One reading says little on its own." });
        } else sh.add(new String[] { "No pulse yet", "The page adds the pulse when a reading's pulse times agree within 30 ms. The strap sends that record with a later sync." });
        if (out > 0) sh.add(new String[] { "Left out", (out == 1 ? "In 1 run" : "In " + out + " runs") + " the pulse seemed to reach the ankle more than " + Math.round(EARLY_MS) + " ms before the wrist. That points to a timing fault, so " + (out == 1 ? "its ankle is" : "their ankles are") + " not drawn and not in the range." });
        sh.add(new String[] { "The figure", "Drawn, not measured. Only the points with a time are measured: the way between them is a picture." });
        sh.add(new String[] { "Not a check", "This shows timing only. It says nothing about whether the timing is good or bad." });
        return j.s("foot", "Your reading, " + ReadingsIndex.fmt("EEE d MMM, HH:mm", s.ts * 1000L, tz)).sheet(sh.toArray(new String[0][])).end();
    }

    private static String side(Place p, List<Shot> all, boolean wrist) {
        double lo = 1e9, hi = -1e9; int n = 0;
        for (Shot q : all) { Place x = wrist ? q.wrist : q.ankle; if (wrist ? ok(x) : ankleOk(q)) { lo = Math.min(lo, x.ms); hi = Math.max(hi, x.ms); n++; } }
        return new J().n("ms", p.ms, 0).n("lo", p.q25, 0).n("hi", p.q75, 0).n("n", p.n, 0).n("rl", lo, 0).n("rh", hi, 0).n("rn", n, 0).a("w", p.w, 3).end();
    }

    // ------------------------------------------------------------------ the lead run's one zip
    static final class Pull { long ts; String tag = "", head = ""; Place at; }

    /** One copy's Full pull zip (ReadingPull.build's files) from a stream that the caller owns: its tag, its report head and its pulse arrival. */
    static Pull pullOf(InputStream in, long ts) throws IOException {
        Pull p = new Pull(); p.ts = ts; ZipInputStream z = new ZipInputStream(in); ZipEntry e;
        XrefData.Ecg live = null, stored = null; double[][] gr = null; Set<Long> mov = new HashSet<>();
        while ((e = z.getNextEntry()) != null) {
            String n = e.getName();
            if (n.equals("manifest.txt")) { for (String l; (l = line(z)) != null; ) if (l.startsWith("position or activity tag: ")) p.tag = l.substring(26).trim(); }
            else if (n.equals("ecg_report_" + ts + ".html")) { byte[] b = new byte[16000]; int o = 0, k; while (o < b.length && (k = z.read(b, o, b.length - o)) > 0) o += k; p.head = new String(b, 0, o, "UTF-8"); }
            else if (n.equals("ecg_500hz_live.csv")) live = ecgCsv(new BufferedReader(new InputStreamReader(z, "UTF-8"), 65536), 7);
            else if (n.equals("ecg_500hz_stored_r16.csv") && (live == null || live.t.length < 10000)) stored = ecgCsv(new BufferedReader(new InputStreamReader(z, "UTF-8"), 65536), 3);
            else if (n.equals("per_second_r18.csv")) { BufferedReader r = new BufferedReader(new InputStreamReader(z, "UTF-8")); for (String l; (l = r.readLine()) != null; ) { String[] c = l.split(","); if (c.length > 7) try { if (Double.parseDouble(c[7]) > XrefMetrics.MOVE_G) mov.add(Long.parseLong(c[0])); } catch (NumberFormatException ignored) { } } }
            else if (n.equals("optical_50hz_r20.csv")) gr = greenCsv(new BufferedReader(new InputStreamReader(z, "UTF-8"), 65536));
        }
        XrefData.Ecg ecg = live != null && live.t.length >= 10000 ? live : stored;
        if (ecg != null && ecg.t.length > 0 && gr != null) { long t0 = (long) ecg.t[0]; Set<Integer> m = new HashSet<>(); for (long t : mov) m.add((int) (t - t0)); p.at = place(ecg, gr, t0, m); }
        return p;
    }

    private static String line(InputStream in) throws IOException { StringBuilder b = new StringBuilder(); int c; while ((c = in.read()) >= 0 && c != '\n') if (b.length() < 2000) b.append((char) c); return c < 0 && b.length() == 0 ? null : b.toString(); }

    /** unix_time_s, sample, microvolts ... counts (column cc); the live file also carries lead_on (3) and rail (5). */
    static XrefData.Ecg ecgCsv(BufferedReader r, int cc) throws IOException {
        double[] t = new double[70000], x = new double[70000]; boolean[] b = new boolean[70000]; int n = 0;
        for (String l; (l = r.readLine()) != null && n < 2000000; ) {
            String[] c = l.split(","); if (c.length <= cc) continue;
            try {
                double tt = Double.parseDouble(c[0]), v = Double.parseDouble(c[cc]);
                if (n == t.length) { t = Arrays.copyOf(t, 2 * n); x = Arrays.copyOf(x, 2 * n); b = Arrays.copyOf(b, 2 * n); }
                t[n] = tt; x[n] = v; b[n] = Math.abs(v) >= 126900 || (cc == 7 && c[3].equals("0")); n++;
            } catch (NumberFormatException ignored) { }
        }
        XrefData.Ecg e = new XrefData.Ecg(); e.t = Arrays.copyOf(t, n); e.x = Arrays.copyOf(x, n); e.bad = Arrays.copyOf(b, n); return e;
    }

    /** The green light (block 0, slot A) at 50 Hz on the strap's sample clock: runs of whole records a second apart, each run on the median of its stamps (XrefData.green's rule, which has the record counter). */
    static double[][] greenCsv(BufferedReader r) throws IOException {
        List<double[]> rec = new ArrayList<>(); double[] cur = null; int n = 0;
        for (String l; (l = r.readLine()) != null; ) {
            String[] c = l.split(","); if (c.length < 5 || !c[1].equals("0") || !c[2].equals("A") || (c.length > 8 && !c[8].trim().equals("50"))) continue;
            try {
                int k = Integer.parseInt(c[3]); double v = Double.parseDouble(c[4]);
                if (k == 0) { cur = new double[51]; cur[0] = Double.parseDouble(c[0]); rec.add(cur); n = 0; }
                if (cur != null && k == n && k < 50) { cur[1 + k] = v; n++; if (k == 0) Arrays.fill(cur, 2, 51, Double.NaN); }
            } catch (NumberFormatException ignored) { }
        }
        List<double[]> full = new ArrayList<>(); for (double[] q : rec) if (!Double.isNaN(q[50])) full.add(q);      // a short start record is left out
        Collections.sort(full, new Comparator<double[]>() { @Override public int compare(double[] a, double[] b) { return Double.compare(a[0], b[0]); } });
        double[][] o = { new double[full.size() * 50], new double[full.size() * 50] }; int i = 0, w = 0;
        while (i < full.size()) {
            int j = i; while (j + 1 < full.size() && Math.abs(full.get(j + 1)[0] - full.get(j)[0] - 1.0) < 0.05) j++;
            double[] off = new double[j - i + 1]; for (int k = i; k <= j; k++) off[k - i] = full.get(k)[0] - (k - i);
            double an = ProDsp.median(off); if (w > 0) an = Math.max(an, o[0][w - 1] + 0.02);
            for (int k = i; k <= j; k++) for (int q = 0; q < 50; q++) { o[0][w] = an + (k - i) + q / 50.0; o[1][w++] = full.get(k)[1 + q]; }
            i = j + 1;
        }
        return o;
    }

    /** A lead run as one shot: the wrist (strap A first) and the ankle, each by its own place tag; the beat of the wrist strap. null without both the wrist strap and a grade A or B report. */
    static Shot shotOf(String key, Map<String, Pull> by) {
        Pull w = null, a = null;
        for (String l : new String[] { "A", "B", "C" }) { Pull p = by.get(l); if (p == null) continue; String q = place(p.tag); if (q.equals("Wrist") && w == null) w = p; if (q.startsWith("Ankle") && a == null) a = p; }
        if (w == null) return null;
        Shot s = shot(key, w.ts, w.head); s.wrist = w.at; s.ankle = a == null ? null : a.at; return s;
    }
    static Shot shot(String key, long ts, String head) {
        Shot s = new Shot(); s.key = key; s.ts = ts; String g = OwnRange.meta(head, "ecg-grade"); s.grade = g == null ? "" : g.trim();
        // was: String b = OwnRange.meta(head, "ecg-beat"); s.beat = b != null && (s.grade.startsWith("A") || s.grade.startsWith("B")) && rec(ts, head, 1.0) != null ? b : "";      // 0.155.0 RVFIX (was)
        String b = OwnRange.meta(head, "ecg-beat"); s.beat = b != null && (s.grade.startsWith("A") || s.grade.startsWith("B")) && regular155(OwnRange.meta(head, "ecg-rhythm")) && rec(ts, head, 1.0) != null ? b : "";      // 0.155.0 RVFIX
        s.uv = OwnBeat.num(OwnRange.meta(head, "ecg-uv")); s.hr = OwnBeat.num(OwnRange.meta(head, "ecg-hr")); s.pr = OwnBeat.num(OwnRange.meta(head, "ecg-pr")); return s;
    }

    /** The whole run zip: A/MG_full_pull_<s>.zip, B/..., C/... */
    static Shot runOf(String key, InputStream in) throws IOException {
        Map<String, Pull> by = new HashMap<>(); ZipInputStream z = new ZipInputStream(in); ZipEntry e;
        while ((e = z.getNextEntry()) != null) {
            String n = e.getName(); if (n.length() < 3 || n.charAt(1) != '/' || "ABC".indexOf(n.charAt(0)) < 0 || !LeadCue.pullName(n.substring(2))) continue;
            by.put(n.substring(0, 1), pullOf(z, Long.parseLong(n.substring(2).replaceAll("[^0-9]", ""))));
        }
        return shotOf(key, by);
    }

    // ------------------------------------------------------------------ the cache of worked-out readings (numbers only; the cache folder, which Android may empty)
    // was: static final int CACHE_V = 1, CACHE_MAX = 60;      // 0.155.0 RVFIX (was)
    static final int CACHE_V = 2, CACHE_MAX = 60;      // 0.155.0 RVFIX
    private static void wp(DataOutputStream o, Place p) throws IOException { o.writeBoolean(p != null); if (p == null) return; o.writeDouble(p.ms); o.writeDouble(p.q25); o.writeDouble(p.q75); o.writeInt(p.n); o.writeInt(p.w.length); for (double v : p.w) o.writeFloat((float) v); }
    private static Place rp(DataInputStream i) throws IOException { if (!i.readBoolean()) return null; Place p = new Place(); p.ms = i.readDouble(); p.q25 = i.readDouble(); p.q75 = i.readDouble(); p.n = i.readInt(); int n = i.readInt(); if (n != 0 && n != W_N) throw new IOException("len"); p.w = new double[n]; for (int k = 0; k < n; k++) p.w[k] = i.readFloat(); return p; }
    static void write(File f, List<Shot> l) {
        try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(f)))) {
            int n = Math.min(l.size(), CACHE_MAX); o.writeInt(CACHE_V); o.writeInt(n);
            for (int k = 0; k < n; k++) { Shot s = l.get(k); o.writeUTF(s.key); o.writeLong(s.ts); o.writeUTF(s.beat); o.writeUTF(s.grade); o.writeDouble(s.uv); o.writeDouble(s.hr); o.writeDouble(s.pr); wp(o, s.wrist); wp(o, s.ankle); }
        } catch (Throwable ignored) { }
    }
    static Map<String, Shot> read(File f) {
        Map<String, Shot> m = new LinkedHashMap<>(); if (f == null || !f.exists()) return m;
        try (DataInputStream i = new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
            if (i.readInt() != CACHE_V) return m; int n = i.readInt();
            for (int k = 0; k < n && k < CACHE_MAX; k++) { Shot s = new Shot(); s.key = i.readUTF(); s.ts = i.readLong(); s.beat = i.readUTF(); s.grade = i.readUTF(); s.uv = i.readDouble(); s.hr = i.readDouble(); s.pr = i.readDouble(); s.wrist = rp(i); s.ankle = rp(i); m.put(s.key, s); }
        } catch (Throwable t) { return new LinkedHashMap<>(); }
        return m;
    }

    // ------------------------------------------------------------------ the phone (worker thread only)
    private static final Object LOCK = new Object();
    private static final HashMap<String, Rec> HELD = new HashMap<>();      // name|length|time -> its averaged beat (null = none); under LOCK

    /** The readings both pages may use, oldest first. */
    private static List<Rec> recs(Context c) {
        ReadingsData.Snap s = ReadingsData.load(c); List<Rec> o = new ArrayList<>(); if (s == null) return o;
        double uv = ScaleSetting.uv(); if (HELD.size() > 3000) HELD.clear();
        for (ReadingsIndex.Item it : s.items) {
            if (!takes(it) || it.file == null) continue;
            String k = it.file.getName() + "|" + it.file.length() + "|" + it.file.lastModified() + "|" + uv; Rec r;
            if (HELD.containsKey(k)) r = HELD.get(k); else { r = rec(it.ts, OwnBeat.readHead(it.file, 16000), uv); HELD.put(k, r); }
            // was: if (r == null) continue; r.place = place(it.tag); if (r.place.isEmpty()) r.place = ReadingsIndex.s(it.pos).startsWith("Wrist") || ReadingsIndex.s(it.pos).startsWith("Ankle") ? it.pos.trim() : ""; o.add(r);      // 0.155.0 RVFIX (was)
            if (r == null) continue; r.regular155 = "Regular".equals(ReadingsIndex.s(it.rhythm).trim()); r.place = place(it.tag); if (CopyB.C && ReadingsIndex.s(it.pos).trim().isEmpty()) r.place = ""; if (r.place.isEmpty()) r.place = ReadingsIndex.s(it.pos).startsWith("Wrist") || ReadingsIndex.s(it.pos).startsWith("Ankle") ? it.pos.trim() : ""; o.add(r);      // 0.155.0 RVFIX
        }
        return onePlace(o, CopyB.C);
    }
    // was: /** Ordinary, grade A or B, nothing LabMark keeps out, not after exercise. */      // 0.155.0 RVFIX (was)
    /** Ordinary, grade A or B, nothing LabMark keeps out, not after exercise, rhythm word Regular. */      // 0.155.0 RVFIX
    // was: static boolean takes(ReadingsIndex.Item it) { return it != null && it.kind == ReadingsIndex.ORDINARY && it.ab() && ReadingsIndex.s(it.labWhy).isEmpty() && !ReadingsIndex.s(it.tag).contains("After exercise"); }      // 0.155.0 RVFIX (was)
    static boolean takes(ReadingsIndex.Item it) { return it != null && it.kind == ReadingsIndex.ORDINARY && it.ab() && ReadingsIndex.s(it.labWhy).isEmpty() && !ReadingsIndex.s(it.tag).contains("After exercise") && regular155(it.rhythm); }      // 0.155.0 RVFIX
    // 0.155.0 RVFIX begin
    /** Only a reading whose rhythm word is Regular feeds an averaged beat or the QT rule: an average of uneven beats can show a P wave that is not there. */
    static boolean regular155(String word) { return ReadingSummary.rhythmOf(word) == ReadingSummary.REGULAR; }
    // 0.155.0 RVFIX end
    // 0.155.0 LIGHT6 begin
    /** The newest n readings these pages may use (worker thread). */
    static List<Rec> newest155(Context c, int n) { synchronized (LOCK) { List<Rec> l = recs(c), o = new ArrayList<>(); for (int i = l.size() - 1; i >= 0 && o.size() < n; i--) o.add(l.get(i)); return o; } }
    // 0.155.0 LIGHT6 end
    // 0.155.0 LIGHTECG begin
    /** The readings LightEcg's pages may use, oldest first (worker thread): these pages' rule and the rhythm word Regular. */
    static List<Rec> regular155(Context c) { synchronized (LOCK) { List<Rec> o = new ArrayList<>(); for (Rec r : recs(c)) if (r.regular155) o.add(r); return o; } }
    // 0.155.0 LIGHTECG end

    /** everybeat.html's data. Null = why("everybeat"). */
    static org.json.JSONObject everyBeat(Context c) {
        whyEvery = "";
        try { synchronized (LOCK) { List<Rec> r = recs(c); String j = everyJson(r, TimeZone.getDefault(), CopyB.C); if (j != null) return new org.json.JSONObject(j); whyEvery = fewWords(r.size()); return null; } }
        catch (Throwable t) { whyEvery = "Your readings could not be read just now."; return null; }
    }

    /** onebeat.html's data. Null = why("onebeat"). New readings are worked out for at most 8 seconds a call, newest first; the rest wait for the next. */
    static org.json.JSONObject oneBeat(Context c) {
        whyOne = "";
        try { synchronized (LOCK) {
            long end = System.currentTimeMillis() + 8000L; File dir = c.getExternalFilesDir(null), cache = new File(c.getCacheDir(), "light_beats.bin");
            Map<String, Shot> have = read(cache); List<Shot> all = new ArrayList<>();
            if (!CopyB.B && !CopyB.C) runs(c, have, all, end);
            List<Rec> rs = recs(c); int k = 0;
            for (int i = rs.size() - 1; i >= 0 && k < 14 && dir != null; i--, k++) {
                Rec r = rs.get(i); File bin = ProReportMaker.findBin(dir, r.ts); String key = "r" + r.ts + "|" + (bin == null ? 0 : bin.length()); Shot s = have.get(key);
                boolean fresh = System.currentTimeMillis() / 1000L - r.ts < 3 * 86400L;
                if (s == null || (fresh && s.wrist == null && s.ankle == null)) {
                    s = shot(key, r.ts, OwnBeat.readHead(new File(dir, "ecg_report_" + r.ts + ".html"), 16000)); s.again = System.currentTimeMillis() > end;
                    if (bin != null && !s.again) try { Place p = own(dir, bin); if (r.place.startsWith("Ankle")) s.ankle = p; else if (r.place.equals("Wrist")) s.wrist = p; } catch (Throwable ignored) { }
                }
                all.add(s);
            }
            List<Shot> keep = new ArrayList<>(); for (Shot s : all) if (!s.again) keep.add(s); write(cache, keep);
            String j = oneJson(all, TimeZone.getDefault(), ScaleSetting.uv()); if (j != null) return new org.json.JSONObject(j);
            whyOne = "This page needs one clear ECG reading at rest."; return null;
        } } catch (Throwable t) { whyOne = "Your readings could not be read just now."; return null; }
    }

    /** This copy's own reading, as XrefData.patOf reads it (live ECG, stored green light, the strap's movement records). */
    private static Place own(File dir, File bin) throws IOException {
        if (bin.length() > 40L * 1024 * 1024) return null;
        List<byte[]> f16 = new ArrayList<>(); for (byte[] f : ProAnalysis.frames(Files.readAllBytes(bin.toPath()))) if (f.length == 1584 && ProAnalysis.crcOk(f)) f16.add(f);
        if (f16.size() < 20) return null;
        double t0 = ProAnalysis.u32(f16.get(0), 15); ReadingFrames.Sets S = ReadingFrames.collect(dir, t0, ProAnalysis.u32(f16.get(f16.size() - 1), 15));
        Set<Integer> m = new HashSet<>(); for (byte[] f : S.r18) if (R18Codec.f32(f, 41) > XrefMetrics.MOVE_G) m.add((int) (R18Codec.ts(f) - (long) t0));
        return place(XrefData.ecg(f16, ReadingPull.sampleClock(f16)), XrefData.green(S.r20), (long) t0, m);
    }

    /** The newest lead-run zips this copy made (its own Download entries, so no permission is needed); Android 10 and later. */
    private static void runs(Context c, Map<String, Shot> have, List<Shot> out, long end) {
        if (android.os.Build.VERSION.SDK_INT < 29) return;
        try (Cursor q = c.getContentResolver().query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, new String[] { "_id", MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE },
                MediaStore.MediaColumns.DISPLAY_NAME + " LIKE 'MG_run_%.zip'", null, MediaStore.MediaColumns.DATE_ADDED + " DESC")) {
            int k = 0;
            while (q != null && q.moveToNext() && k++ < 20) {
                String key = "z" + q.getString(1) + "|" + q.getLong(2); Shot s = have.get(key);
                if (s == null && q.getLong(2) < 60L * 1024 * 1024 && System.currentTimeMillis() < end) {
                    Uri u = Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, String.valueOf(q.getLong(0)));
                    try (InputStream in = c.getContentResolver().openInputStream(u)) { if (in != null) s = runOf(key, new BufferedInputStream(in, 65536)); if (s == null) { s = new Shot(); s.key = key; } } catch (IOException e) { s = new Shot(); s.key = key; }
                }
                if (s != null) out.add(s);
            }
        } catch (Throwable ignored) { }
    }

    // ------------------------------------------------------------------ a small JSON writer (org.json is a stub off the phone)
    static final class J {
        final StringBuilder b = new StringBuilder("{");
        private J k(String k) { if (b.length() > 1) b.append(','); q(k); b.append(':'); return this; }
        private void q(String s) { b.append('"'); for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c == '"' || c == '\\') b.append('\\').append(c); else if (c < 32 || c == '<') b.append(String.format(Locale.US, "\\u%04x", (int) c)); else b.append(c); } b.append('"'); }
        private void v(double v, int dec) { if (Double.isNaN(v) || Double.isInfinite(v)) { b.append("null"); return; } double f = Math.pow(10, dec); long r = Math.round(v * f); if (r % (long) f == 0) b.append(r / (long) f); else b.append(r / f); }
        J s(String k, String v) { k(k); if (v == null) b.append("null"); else q(v); return this; }
        J n(String k, double v, int dec) { k(k); v(v, dec); return this; }
        J raw(String k, String json) { k(k); b.append(json == null ? "null" : json); return this; }
        J a(String k, double[] a, int dec) { k(k); b.append('['); for (int i = 0; i < a.length; i++) { if (i > 0) b.append(','); v(a[i], dec); } b.append(']'); return this; }
        J sheet(String[][] r) { k("sheet"); b.append('['); for (int i = 0; i < r.length; i++) { if (i > 0) b.append(','); b.append('['); q(r[i][0]); b.append(','); q(r[i][1]); b.append(']'); } b.append(']'); return this; }
        String end() { return b.append('}').toString(); }
    }
}
