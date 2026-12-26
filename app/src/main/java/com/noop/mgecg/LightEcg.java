package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHTECG) NEW. What the light pages 'One lead, close up', 'S dip clock', 'Every part named', 'The beat clock', 'Faster, slower' and 'The steady arrow' show, one JSON object a page.
//   Pure Java (no Android; tested in Build155MTest). LightEcgRead reads the phone and calls this off the UI thread. Nothing is stored, nothing leaves the phone, no raw reading is analysed again.
//   WHAT AN OLD READING LEFT BEHIND: its report's averaged beat (meta ecg-beat, 4 ms steps, every report since 0.101.0 and the older ones filled in then). LightBeats.rec puts it on one grid (-300 to +600 ms, uV at the
//   scale in use now). The waves are found on it by the report's own segment rules (EcgSegments.fid) after a straight-line step to 2 ms and with
//   the strap's own slow filter undone (the stored beat is as recorded: left in, it pulls the ST level and the S dip down after a tall spike; as SixWave does for a lead run); many readings together are weighted by WeightBeat, a reading counting as a beat.
//   LEVEL ZERO = just before the main beat. Local clock everywhere. Only readings whose rhythm word is Regular.
//   EVERY NUMBER ON THESE PAGES IS WORKED OUT ON THE PHONE from its own stored readings: no study result, coefficient or range is written in the app. Headlines come from the numbers, so other data gets other words.
// lead:    ms0, step, lead {name: uV[]}, parts {name: [[word, index, colour]]}, first = the lead the page opens with
// dip:     r [[hour, spike uV, dip uV (0 or more)]..], bins [[from hour, readings, dip uV, spike uV]..]
// parts:   ms0, step, sets [{n, head, note, w[], parts [[word, ms, uV, colour, big, small]]}]
// clock:   p [[hour, hour from the shape]..] oldest first, d [date]
// faster:  ms0, step, w[], top, base {pr, qrs, rec, rr ms}, slope [pr, qrs, rec, rest: ms per 100 ms], on, off, te ms, bpm, lo, hi
// arrow:   v [[QRS size, degrees, T size, degrees, sum size, degrees]..] uV s, oldest first, d [date]

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class LightEcg {
    private LightEcg() {}

    static final int MIN_DIP = 20, MIN_SIDE = 5, MIN_SET = 5, MIN_ARROW = 2, MIN_FAST = 30, MIN_FAST_DAYS = 10; static final double MIN_FAST_MS = 100;
    static final double DIP_UV = 20, LOW = 0.6;
    static final int ONE_N = 451, ONE_R = 150;                              // a grid beat on 2 ms steps: -300 to +600 ms
    static final String NEED = "This page needs %d clear ECG readings at rest. You have %d so far.", STRAP_A = "This page knows the beat of the strap on your left wrist only. Open it in copy A (MG Heart).";

    // ------------------------------------------------------------------ one stored beat
    /** A stored beat (LightBeats.rec) with its waves; hour = its local clock hour with minutes. */
    static final class Read { long ts; double[] g, b; double hour, hr, rr = Double.NaN, r, dip = Double.NaN, noise; EcgSegments.Fid f; }
    static double hourOf(long ts, TimeZone tz) { Calendar c = Calendar.getInstance(tz, Locale.UK); c.setTimeInMillis(ts * 1000L); return c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0; }
    /** Straight lines between the 4 ms points. */
    static double[] fine(double[] g) { double[] b = new double[ONE_N]; for (int i = 0; i < ONE_N; i++) b[i] = i % 2 == 0 ? g[i / 2] : 0.5 * (g[i / 2] + g[i / 2 + 1]); return b; }
    /** The last value held for 80 ms more: the U wave's rule looks to 640 ms; a flat end adds no bump. */
    static double[] held(double[] b) { double[] o = java.util.Arrays.copyOf(b, ONE_N + 40); java.util.Arrays.fill(o, ONE_N, o.length, b[ONE_N - 1]); return o; }
    static Read read(LightBeats.Rec q, TimeZone tz) {
        Read r = new Read(); r.ts = q.ts; r.g = q.g; r.hour = hourOf(q.ts, tz); r.hr = q.hr; r.r = q.r; r.noise = q.noise; r.b = held(EcgIntervals.undoHighPass(fine(q.g), SixWave.UNDO_FC_HZ)); r.rr = q.hr > 30 && q.hr < 200 ? 60000.0 / q.hr : Double.NaN;
        try { r.f = EcgSegments.fid(r.b, ONE_R, Double.isNaN(r.rr) ? 900 : r.rr); } catch (RuntimeException e) { r.f = null; }
        if (r.f != null) { r.r = r.f.r; r.dip = Math.max(0, -r.f.s); }
        return r;
    }
    static List<Read> reads(List<LightBeats.Rec> l, TimeZone tz) { List<Read> o = new ArrayList<>(); if (l != null) for (LightBeats.Rec q : l) if (q != null && q.g != null && q.g.length == OwnBeat.GN) o.add(read(q, tz)); return o; }

    // ------------------------------------------------------------------ words and small sums
    static double med(List<Double> v) { return LightBeats.med(v); }
    static String mv(double uv) { return String.format(Locale.UK, "%.2f mV", uv / 1000.0).replace("-", "\u2212"); }
    static String day(long ts, TimeZone tz) { return LightLeads.fmt(ts * 1000L, tz, "d MMMM"); }
    static String shortDay(long ts, TimeZone tz) { return LightLeads.fmt(ts * 1000L, tz, "d MMM, HH:mm"); }
    static String span(long a, long b, TimeZone tz) { String x = day(a, tz), y = day(b, tz); return x.equals(y) ? x : x + " to " + y; }
    static String count(int n, String w) { return n + " more " + w + (n == 1 ? "" : "s"); }
    static String hhmm(double h) { int m = ((int) Math.round(h * 60) % 1440 + 1440) % 1440; return String.format(Locale.UK, "%02d:%02d", m / 60, m % 60); }
    static double[] thin(double[] v, int a, int step, int n) { double[] o = new double[n]; for (int i = 0; i < n; i++) o[i] = v[a + i * step]; return o; }
    private static LightData.J head(String id, String title, String h) { return new LightData.J().n("v", 1).s("page", id).s("title", title).raw("ok", "true").s("head", h); }
    private static String row(Object... x) { StringBuilder b = new StringBuilder("["); for (Object o : x) { if (b.length() > 1) b.append(','); if (o instanceof String) LightData.q(b, (String) o); else LightData.num(b, ((Number) o).doubleValue(), 2); } return b.append(']').toString(); }
    private static String list(List<String> l) { StringBuilder b = new StringBuilder("["); for (String s : l) { if (b.length() > 1) b.append(','); b.append(s); } return b.append(']').toString(); }

    // ------------------------------------------------------------------ one lead, close up
    static final int L_N = LightLeads.N;
    /** SD (uV) of the quiet stretch 440 to 560 ms after the spike of a joined lead, slow bend off. */
    static double quiet(float[] v, int pre) { int a = pre + 220, n = 60; double sx = 0, sy = 0, sxx = 0, sxy = 0; for (int i = 0; i < n; i++) { double y = v[a + i]; sx += i; sy += y; sxx += i * i; sxy += i * y; } double b = (n * sxy - sx * sy) / (n * sxx - sx * sx), c = (sy - b * sx) / n, s = 0; for (int i = 0; i < n; i++) { double d = v[a + i] - c - b * i; s += d * d; } return Math.sqrt(s / n); }
    /** The parts of one lead's beat (uV every STEP ms from MS0) that stand out of its noise: {word, index, colour}. */
    static List<Object[]> named(double[] w, double noise) {
        List<Object[]> o = new ArrayList<>(); double no = Math.max(4 * noise, 12); int z = -LightLeads.MS0 / LightLeads.STEP;
        int up = z, dn = z; for (int i = z - 12; i <= z + 14; i++) { if (w[i] > w[up]) up = i; } for (int i = z - 12; i <= z + 18; i++) if (w[i] < w[dn]) dn = i;
        int p = far(w, z - 48, z - 18, true), t = far(w, z + 35, z + 90, false); double big = Math.max(w[up], -w[dn]);
        if (p > 0 && Math.abs(w[p] - 0.5 * (w[z - 48] + w[z - 18])) >= no) o.add(new Object[] { "P wave", p, "TEAL" });
        if (-w[dn] > w[up]) {
            o.add(new Object[] { "main dip", dn, "GOLD" }); int r = z; for (int i = dn; i <= dn + 12 && i < w.length; i++) if (w[i] > w[r] || r < dn) r = i; if (w[r] > Math.max(no, 0.08 * big)) o.add(new Object[] { "end peak", r, "BLUE" });
        } else {
            o.add(new Object[] { "spike", up, "GOLD" }); int s = up; for (int i = up; i <= z + 18; i++) if (w[i] < w[s]) s = i; if (-w[s] > Math.max(no, 0.03 * big)) o.add(new Object[] { "S dip", s, "BLUE" });
        }
        if (t > 0 && Math.abs(w[t]) >= no) o.add(new Object[] { "T wave", t, "VIO" });
        return o;
    }
    /** The point of w in [a, b] furthest from zero (tilt = from the straight line between the ends); -1 when it sits on an edge. */
    private static int far(double[] w, int a, int b, boolean tilt) { int k = a; double best = -1; for (int i = a; i <= b; i++) { double d = Math.abs(tilt ? w[i] - (w[a] + (w[b] - w[a]) * (i - a) / (b - a)) : w[i]); if (d > best) { best = d; k = i; } } return k == a || k == b ? -1 : k; }

    // 0.155.0 CHEST3 begin
    /** The guided recording's chest lead when it is newer than the newest single run. */
    static Object[] newestChest(List<LeadPacket> all, String v, Lead12.Result clip) { Object[] j = Lead12.chest(clip, v), o = newestChest(all, v); return j == null || o != null && (Long) o[2] >= (Long) j[2] ? o : j; }
    // 0.155.0 CHEST3 end
    /** The newest gel-pad run that gives this chest light: {float[] uV, Integer pre, Long ms}; null = none (as LightLeads.twelve takes it). */
    static Object[] newestChest(List<LeadPacket> all, String v) {
        java.util.TreeMap<Long, List<LeadPacket>> by = new java.util.TreeMap<>(java.util.Collections.reverseOrder()); java.util.HashSet<String> seen = new java.util.HashSet<>();
        for (LeadPacket p : all) if (("PD" + v).equals(p.run) && seen.add(p.key())) { List<LeadPacket> ps = LeadStore.keyOf(all, p.key()); long t = 0; for (LeadPacket x : ps) t = Math.max(t, x.triAt > 0L ? x.triAt : x.startMs); by.put(t, ps); }
        for (java.util.Map.Entry<Long, List<LeadPacket>> e : by.entrySet()) { Object[] c = LightLeads.chest(e.getValue(), v); if (c != null) return new Object[] { c[0], c[1], e.getKey() }; }
        return null;
    }
    static String lead(List<LeadPacket> all, List<LightLeads.Run> runs, TimeZone tz) {
        if (runs == null || runs.isEmpty()) return null; LightLeads.Run q = runs.get(0); LightData.J lead = new LightData.J(), parts = new LightData.J(), when = new LightData.J(); String first = "I", least = "", dip = ""; double deep = 0, small = 1e9; int n = 0;
        Lead12.Result clip = Lead12.clips(all);      // 0.155.0 CHEST3
        for (int k = 0; k < 12; k++) {
            // was: boolean ch = k >= 6; String l = ch ? LightLeads.CHEST[k - 6] : LightLeads.LIMB[k]; float[] v; int pre; if (ch) { Object[] c = newestChest(all, l); if (c == null) continue; v = (float[]) c[0]; pre = (Integer) c[1]; when.s(l, LightLeads.fmt((Long) c[2], tz, "d MMMM, HH:mm")); } else { v = q.r.leads.get(l); pre = q.r.pre; }      // 0.155.0 CHEST3 (was)
            boolean ch = k >= 6; String l = ch ? LightLeads.CHEST[k - 6] : LightLeads.LIMB[k]; float[] v; int pre; if (ch) { Object[] c = newestChest(all, l, clip); if (c == null) continue; v = (float[]) c[0]; pre = (Integer) c[1]; when.s(l, LightLeads.fmt((Long) c[2], tz, "d MMMM, HH:mm")); } else { v = q.r.leads.get(l); pre = q.r.pre; }      // 0.155.0 CHEST3
            double[] w = LightLeads.beat(v, pre); List<String> o = new ArrayList<>(); double hi = 0, lo = 0; for (double x : w) { hi = Math.max(hi, x); lo = Math.min(lo, x); }
            for (Object[] p : named(w, quiet(v, pre))) { o.add(row(p)); if ("S dip".equals(p[0]) && -w[(Integer) p[1]] > deep) { deep = -w[(Integer) p[1]]; dip = l; } }
            lead.a(l, w, 0); parts.raw(l, list(o)); n++; if (hi - lo < small) { small = hi - lo; least = l; }
        }
        if (!dip.isEmpty()) first = dip; String at = LightLeads.when(q.ms, tz);
        return head("lead", at + ", average of " + LightLeads.beats(q) + " beats", "One view, close up").n("ms0", LightLeads.MS0).n("step", LightLeads.STEP).s("first", first).raw("lead", lead.end()).raw("parts", parts.end()).raw("when", when.end())
            .s("note", (dip.isEmpty() ? "" : "The S dip is deepest in lead " + dip + ", " + mv(deep) + ". ") + (least.isEmpty() || least.equals(dip) ? "" : "Lead " + least + " is the smallest view of this beat. ") + "Only parts that stand out of the noise have a name." + (n < 12 ? " V1 to V6 join the row after the gel-pad session." : ""))
            .sheet(new String[][] {
                { "Which beat", "The same lead run as Twelve lights, " + at + ". Tap a light there and it opens here." },
                { "P wave", "The upper chambers of your heart starting the beat." }, { "Spike", "The main chambers firing. In a view from the other side it points down: that is the main dip." }, { "S dip", "The end of the firing, turning away from this view." }, { "T wave", "The main chambers recovering." },
                { "Size", "Each view fills the picture, so compare the numbers and not the heights. Up and down are measured from the level just before the main beat." },
                { "Keep in mind", "A picture from wrist straps, not a hospital 12-lead ECG and not a check." } }).end();
    }

    // ------------------------------------------------------------------ the S dip round the clock
    static final int[] BIN = { 0, 4, 8, 11, 14, 16, 18, 20, 22, 24 };
    /** The headline: 04:00 to 14:00 against 19:00 and later (to 04:00), the hours between them only for the word 'fades'. */
    static String dipHead(List<Read> l) {
        List<Double> a = new ArrayList<>(), m = new ArrayList<>(), z = new ArrayList<>(); for (Read r : l) if (!Double.isNaN(r.dip)) { if (r.hour >= 4 && r.hour < 14) a.add(r.dip); else if (r.hour >= 14 && r.hour < 19) m.add(r.dip); else if (r.hour >= 19 || r.hour < 4) z.add(r.dip); }
        if (a.size() < MIN_SIDE || z.size() < MIN_SIDE) return "Your S dip, round the clock"; double x = med(a), y = med(z), c = med(m);
        if (Math.max(x, y) < 15) return "Your S dip is small all day";
        if (y <= LOW * x) return m.size() >= MIN_SIDE && c < x && c >= y ? "Your S dip fades through the afternoon" : "Your S dip is smaller in the evening";
        if (x <= LOW * y) return "Your S dip is deeper in the evening";
        return "Your S dip stays about the same all day";
    }
    static double share(List<Read> l, double from, double to) { int n = 0, k = 0; for (Read r : l) if (!Double.isNaN(r.dip) && in(r.hour, from, to)) { n++; if (r.dip >= DIP_UV) k++; } return n < MIN_SIDE ? Double.NaN : 100.0 * k / n; }
    /** Hour in [from, to); to may lie past midnight (28 = 04:00). */
    static boolean in(double h, double from, double to) { return h >= from && h < to || h + 24 >= from && h + 24 < to; }
    static double midDip(List<Read> l, double from, double to) { List<Double> v = new ArrayList<>(); for (Read r : l) if (!Double.isNaN(r.dip) && in(r.hour, from, to)) v.add(r.dip); return v.size() < MIN_SIDE ? Double.NaN : med(v); }
    static String dip(List<Read> all, TimeZone tz, boolean wrist) {
        List<Read> l = new ArrayList<>(); for (Read r : all) if (!Double.isNaN(r.dip)) l.add(r); if (l.size() < MIN_DIP) return null;
        List<String> p = new ArrayList<>(), b = new ArrayList<>(); for (Read r : l) p.add(row(r.hour, Math.rint(r.r), Math.rint(r.dip)));
        for (int k = 0; k + 1 < BIN.length; k++) { List<Double> d = new ArrayList<>(), s = new ArrayList<>(); for (Read r : l) if (in(r.hour, BIN[k], BIN[k + 1])) { d.add(r.dip); s.add(r.r); } b.add(row(BIN[k], BIN[k + 1], d.size(), Math.rint(med(d)), Math.rint(med(s)))); }
        double a = share(l, 4, 14), z = share(l, 19, 28), da = midDip(l, 4, 14), dz = midDip(l, 19, 28); String where = wrist ? "wrist" : "ankle";
        String n = "Each ray is one reading, at its hour. Gold is the height of the spike, blue the depth of the dip after it." + (Double.isNaN(a) || Double.isNaN(z) ? "" : " Before 14:00 the middle dip is " + mv(da) + " and " + Math.round(a) + " of every 100 readings have one; after 19:00 it is " + (dz < 5 ? "close to zero" : mv(dz)) + " and " + Math.round(z) + " of 100.") + " The cause is not known.";
        return head("sdip", l.size() + " " + where + " readings, " + span(l.get(0).ts, l.get(l.size() - 1).ts, tz), dipHead(l)).raw("r", list(p)).raw("bins", list(b)).s("note", n)
            .sheet(new String[][] {
                { "The S dip", "The small dip right after the main spike. Its depth is measured from the level just before the beat. A reading 'has one' from " + mv(DIP_UV) + " on." },
                { "The dial", "Midnight at the top, noon at the bottom, on your phone's clock. Longer rays are bigger." },
                { "The slider", "Goes round the day. The number is the middle dip of the readings in those hours." },
                { "Which readings", "Clear readings at rest, grade A or B, from the " + where + ". Tests, lead runs and readings after exercise are left out." },
                { "Why it moves", "How the " + where + " sees the heart changes with the hour. Whether that is posture, blood volume or something else is not known." },
                { "Keep in mind", "A picture of your readings, not a check." } }).end();
    }

    // ------------------------------------------------------------------ every part named
    static final class Set155 { String n = "", when = ""; int k; EcgSegments.Result r; double rr; }
    /** The readings of some hours as one beat: each reading counts as a beat of WeightBeat, so an odd or noisy one counts less. Null under MIN_SET readings. */
    static Set155 pool(List<Read> l, String n, String when, double from, double to) {
        List<double[]> b = new ArrayList<>(); List<Double> rr = new ArrayList<>(); for (Read r : l) if (in(r.hour, from, to) && r.f != null) { b.add(r.b); if (!Double.isNaN(r.rr)) rr.add(r.rr); }
        if (b.size() < MIN_SET) return null; Set155 s = new Set155(); s.n = n; s.when = when; s.k = b.size(); s.rr = rr.isEmpty() ? 900 : med(rr);
        List<double[]> x = b; if (b.size() < 10) { x = new ArrayList<>(b); while (x.size() < 10) x.addAll(b); }      // the segment table wants ten beats: a few readings are counted again, which moves nothing
        s.r = EcgSegments.measure(x, s.rr / 1000.0, x.size() > 1 ? WeightBeat.noise(x, ONE_R, s.rr) : Double.NaN, ONE_R, true, false); return s.r.valid ? s : null;
    }
    static String ms(double v) { return Math.round(v) + " ms"; }
    /** The parts of one pooled beat: {word, ms from the spike, uV, colour, number, words}. leadI: P-R and QRS are the app's estimates for wrist and ankle together. */
    static List<Object[]> parts(Set155 s, boolean leadI) {
        EcgSegments.Result r = s.r; List<Object[]> o = new ArrayList<>(); double z = r.avg[r.rIdx] - r.rUv;
        if (r.pPresent) o.add(new Object[] { "P wave", r.pPeakMs, at(r, r.pPeakMs, z), "TEAL", mv(r.pAmpUv), "the upper chambers start the beat, " + (leadI ? "about " + ms(LeadEstimate.pr(r.prMs)) : ms(r.prMs)) + " before the main ones" });
        if (r.qUv < -10) { int k = r.rIdx; for (int i = r.rIdx + (int) (r.qrsOnMs / 2); i <= r.rIdx; i++) if (r.avg[i] < r.avg[k]) k = i; o.add(new Object[] { "Q", (k - r.rIdx) * 2.0, r.avg[k] - z, "GOLD", mv(r.qUv), "a small dip before the spike" }); }
        o.add(new Object[] { "spike (R)", 0.0, r.rUv, "GOLD", mv(r.rUv), "the main chambers fire, " + (leadI ? "about " + ms(LeadEstimate.qrs(r.qrsMs)) : ms(r.qrsMs)) + " from start to end" });
        if (r.sUv < -10) { int k = r.rIdx; for (int i = r.rIdx; i <= r.rIdx + (int) (r.qrsOffMs / 2); i++) if (r.avg[i] < r.avg[k]) k = i; o.add(new Object[] { "S dip", (k - r.rIdx) * 2.0, r.avg[k] - z, "GOLD", mv(r.sUv), "the end of the firing" }); }
        double st = r.qrsOffMs + 60; if (!Double.isNaN(r.st60Uv)) o.add(new Object[] { "ST", st, at(r, st, z), "ROSE", mv(r.st60Uv), "the level between spike and T wave" });
        if (!Double.isNaN(r.tPeakMs)) o.add(new Object[] { "T wave", r.tPeakMs, at(r, r.tPeakMs, z), "VIO", mv(r.tAmpUv), "the main chambers recover" + (Double.isNaN(r.tEndMs) ? "" : ", done " + ms(r.tEndMs) + " after the spike") });
        double u = uUv(r), ut = r.uPresent ? r.uPeakMs : r.tEndMs + 135; if (!Double.isNaN(u)) o.add(new Object[] { "U wave", ut, at(r, ut, z), "BLUE", String.format(Locale.UK, "%.3f mV", u / 1000), "a tiny bump after the T wave" });
        return o;
    }
    /** Height of the U wave over the places 100 ms either side; NaN unless it stands three errors out of the readings' spread (EcgSegments.uPlace) or is a clear peak. */
    static double uUv(EcgSegments.Result r) { return r.uPresent ? r.uPromUv : r.uState == EcgSegments.U_MAYBE ? r.uBumpUv : Double.NaN; }
    private static double at(EcgSegments.Result r, double t, double z) { int i = r.rIdx + (int) Math.rint(t / 2); return r.avg[Math.max(0, Math.min(r.avg.length - 1, i))] - z; }
    /** Evening against morning, in one sentence each for the spike and the T wave; "" without both. */
    static String apart(Set155 e, Set155 m) {
        if (e == null || m == null || !(m.r.rUv > 0)) return ""; double q = e.r.rUv / m.r.rUv, t = m.r.tAmpUv > 0 && e.r.tAmpUv > 0 ? e.r.tAmpUv / m.r.tAmpUv : Double.NaN;
        String s = q >= 1.7 && q < 2.4 ? "In the evening your spike is about twice its morning height" : q >= 1.2 ? "In the evening your spike is about " + String.format(Locale.UK, "%.1f", q) + " times its morning height" : q > 0.85 ? "Your spike is about as tall in the morning as in the evening" : "Your spike is taller in the morning than in the evening";
        String w = Double.isNaN(t) ? "" : t > 0.8 && t < 1.25 ? "; the T wave stays about the same" : t >= 1.25 ? "; the T wave is larger in the evening" : "; the T wave is smaller in the evening"; return s + w + ". ";
    }
    static String parts(List<Read> l, TimeZone tz, boolean leadI) {
        Set155 e = pool(l, "Evening", "19:00 to 04:00", 19, 28), m = pool(l, "Morning", "04:00 to 12:00", 4, 12); if (e == null && m == null) return null; List<String> sets = new ArrayList<>(); String ap = apart(e, m); boolean u = false; for (Set155 s : new Set155[] { e, m }) if (s != null && !Double.isNaN(uUv(s.r))) u = true;
        for (Set155 s : new Set155[] { e, m }) {
            if (s == null) continue; List<String> p = new ArrayList<>(); for (Object[] x : parts(s, leadI)) p.add(row(x)); double z = s.r.avg[s.r.rIdx] - s.r.rUv; int a = s.r.rIdx - 125, n = Math.min(205, (s.r.avg.length - 1 - a) / 2 + 1); double[] w = thin(s.r.avg, a, 2, n); for (int i = 0; i < n; i++) w[i] -= z;
            sets.add(new LightData.J().s("n", s.n).s("title", "Average of " + s.k + " readings, " + s.when).n("k", s.k).a("w", w, 1).raw("parts", list(p)).n("pOn", s.r.pOnMs).n("pOff", s.r.pOffMs).n("on", s.r.qrsOnMs).n("off", s.r.qrsOffMs).n("te", s.r.tEndMs)
                .s("note", ap + (!Double.isNaN(uUv(s.r)) ? "The tiny U wave is only about " + Math.round(uUv(s.r)) + " millionths of a volt, so it needs many readings. " : u ? "The tiny U wave does not stand out in this one. " : "A U wave does not stand out here. ") + (e == null ? "An evening beat needs " + MIN_SET + " readings after 19:00." : m == null ? "A morning beat needs " + MIN_SET + " readings before noon." : "")).end());
        }
        return head("parts", span(l.get(0).ts, l.get(l.size() - 1).ts, tz), "Every part of your heartbeat, named").n("ms0", -250).n("step", 4).raw("sets", list(sets)).s("note", "")
            .sheet(new String[][] {
                { "The beat", "All your clear readings of those hours averaged into one beat. A reading that is noisy or unlike the others counts less." },
                { "The sizes", "Measured on that beat by the same rules as your reports, from the level just before the main beat." },
                { "About", leadI ? "One wrist lead does not see the first part of the P wave and the very end of the spike. So the two times that say 'about' are the app's estimates for wrist and ankle together, a little longer than what it measures." : "Times are what this one lead shows. Other leads can show a little more." },
                { "ST", "The level 60 ms after the spike has ended." },
                { "Keep in mind", "A picture of your readings, not a check." } }).end();
    }

    // ------------------------------------------------------------------ the beat clock
    /** Distance between two clock hours, the short way round. */
    static double apart(double a, double b) { double d = Math.abs(a - b) % 24; return Math.min(d, 24 - d); }
    /** Most readings may come from one part of the day, so the rule must show its worth on the ones before 14:00. */
    static String clockHead(LightClock.Fit f) {
        return f.corr < 0.4 || f.errEarly >= 0.8 * f.baseEarly || f.err > 5 ? "The shape of your beat does not tell the time" : f.err <= 2.5 && f.errEarly <= 0.5 * f.baseEarly ? "The shape of your beat roughly tells the time of day" : "The shape of your beat hints at the time of day";
    }
    private static String h1(double h) { return String.format(Locale.UK, "%.1f", h); }
    /** The stored beats that have a shape, for the clock. */
    static List<Read> shaped(List<Read> all) { List<Read> l = new ArrayList<>(); for (Read r : all) if (LightClock.shape(r.g) != null) l.add(r); return l; }
    static long dayOf(long ts, TimeZone tz) { return Math.floorDiv(ts * 1000L + tz.getOffset(ts * 1000L), 86400000L); }
    static double[] hours(List<Read> l) { double[] h = new double[l.size()]; for (int i = 0; i < h.length; i++) h[i] = l.get(i).hour; return h; }
    static long[] days(List<Read> l, TimeZone tz) { long[] d = new long[l.size()]; for (int i = 0; i < d.length; i++) d[i] = dayOf(l.get(i).ts, tz); return d; }
    static String clockMore(List<Read> all, TimeZone tz) { List<Read> l = shaped(all); return LightClock.more(hours(l), days(l, tz)); }
    static String clock(List<Read> all, TimeZone tz, NightChest.Stop stop) {
        List<Read> l = shaped(all); double[][] x = new double[l.size()][]; for (int i = 0; i < x.length; i++) x[i] = LightClock.shape(l.get(i).g); LightClock.Fit f = LightClock.fit(x, hours(l), days(l, tz), stop); if (f == null) return null;
        List<String> p = new ArrayList<>(), d = new ArrayList<>(); for (int i = 0; i < x.length; i++) { p.add(row(l.get(i).hour, f.guess[i])); StringBuilder q = new StringBuilder(); LightData.q(q, shortDay(l.get(i).ts, tz)); d.add(q.toString()); }
        return head("clock", f.n + " wrist readings, " + span(l.get(0).ts, l.get(l.size() - 1).ts, tz), clockHead(f)).raw("p", list(p)).raw("d", list(d))
            .s("note", "Gold is when you took the reading, blue the hour guessed from the shape of the beat alone. Each guess uses only what the app learned from your other days. Half of the guesses are within " + h1(f.err) + " hours. For readings before 14:00 it is " + h1(f.errEarly) + "; always saying the same hour would miss those by " + h1(f.baseEarly) + ".")
            .sheet(new String[][] {
                { "The rule", "Worked out on this phone from your " + f.n + " clear readings on " + f.days + " days, and again when new ones come. It sees only the shape: the height is taken out first." },
                { "A fair try", "For each guess, all readings of that day are left out of the learning. So no guess has seen its own answer." },
                { "Is that good?", "Always saying your middle hour misses by " + h1(f.base) + " hours, over all readings. " + (f.base <= f.err ? "That is no worse than the rule, because most of your readings come from the same part of the day. The rule shows its worth on the others." : "The rule does better than that.") },
                { "A long line", "The beat looked like another time of day. Often that is noise, or where the strap sat." },
                { "Keep in mind", "A curiosity about shape, not a check." } }).end();
    }

    // ------------------------------------------------------------------ faster, slower
    /** The reading's P start, spike and T end are all found. */
    static boolean timed(Read r) { EcgSegments.Fid f = r.f; return f != null && f.hasP && f.hasT && !f.pEdge && f.pAmp >= 0.03 * f.r && f.pr >= 60 && f.pr <= 260 && f.qrsMs >= 50 && f.qrsMs <= 160 && !Double.isNaN(f.tEnd) && f.tEnd - f.qrsOff > 150 && !Double.isNaN(r.rr) && r.rr - f.pr - f.qt > 40; }
    /** What a beat that is 100 ms shorter takes from P to spike, spike, recovery and rest (ms; they add up to 100): straight lines through all timed readings, with the error (SD) from drawing whole days again. */
    static final class Give { double[] ms = new double[4], err = new double[4]; int n, days, lo, hi; double range; }
    private static double[] slopes(List<double[]> q) {
        double[] m = new double[5], s = new double[5]; for (double[] v : q) for (int k = 0; k < 5; k++) m[k] += v[k] / q.size(); for (double[] v : q) for (int k = 0; k < 5; k++) s[k] += (v[0] - m[0]) * (v[k] - m[k]); double[] o = new double[4]; for (int k = 0; k < 4; k++) o[k] = s[0] > 0 ? 100 * s[k + 1] / s[0] : Double.NaN; return o;
    }
    static Give give(List<Read> l, TimeZone tz) {
        java.util.TreeMap<Long, List<double[]>> by = new java.util.TreeMap<>(); List<double[]> q = new ArrayList<>(); for (Read r : l) if (timed(r)) { double[] v = { r.rr, r.f.pr, r.f.qrsMs, r.f.tEnd - r.f.qrsOff, r.rr - r.f.pr - r.f.qt }; q.add(v); long d = dayOf(r.ts, tz); if (!by.containsKey(d)) by.put(d, new ArrayList<double[]>()); by.get(d).add(v); }
        Give g = new Give(); g.n = q.size(); g.days = by.size(); if (g.n < 2) return g; double[] rr = new double[g.n]; for (int i = 0; i < rr.length; i++) rr[i] = q.get(i)[0]; java.util.Arrays.sort(rr); double a = rr[(int) (0.05 * (rr.length - 1))], b = rr[(int) (0.95 * (rr.length - 1))]; g.range = b - a; g.lo = (int) Math.round(60000 / b); g.hi = (int) Math.round(60000 / a);
        g.ms = slopes(q); List<List<double[]>> ds = new ArrayList<>(by.values()); java.util.Random rnd = new java.util.Random(155); int N = 200; double[][] t = new double[N][];
        for (int i = 0; i < N; i++) { List<double[]> x = new ArrayList<>(); for (int k = 0; k < ds.size(); k++) x.addAll(ds.get(rnd.nextInt(ds.size()))); t[i] = slopes(x); }
        for (int k = 0; k < 4; k++) { double m = 0, s = 0; int c = 0; for (double[] v : t) if (!Double.isNaN(v[k])) { m += v[k]; c++; } m /= Math.max(1, c); for (double[] v : t) if (!Double.isNaN(v[k])) s += (v[k] - m) * (v[k] - m); g.err[k] = c > 1 ? Math.sqrt(s / (c - 1)) : Double.NaN; }
        return g;
    }
    /** What is still missing for the split, "" = enough. */
    static String fasterMore(Give g) {
        if (g.n < MIN_FAST || g.days < MIN_FAST_DAYS) { List<String> m = new ArrayList<>(); if (g.n < MIN_FAST) m.add(count(MIN_FAST - g.n, "clear reading")); if (g.days < MIN_FAST_DAYS) m.add(count(MIN_FAST_DAYS - g.days, "day")); return "This page compares your slower and faster beats. It still needs " + LightLeads.names(m) + ", at rest, with every part of the beat timed."; }
        if (g.range < MIN_FAST_MS) return "Your heart rate was nearly the same in all your readings, so there is nothing to compare yet. A few readings at a calmer or a livelier time will fill this page.";
        return g.err[3] > 15 ? "Your readings do not agree well enough yet to say which part of the beat gives way. More clear readings will settle it." : "";
    }
    static String fasterHead(Give g) { return g.ms[3] >= 60 ? "When your heart speeds up, the rest gives way" : g.ms[3] >= 40 ? "When your heart speeds up, rest and recovery both give way" : "When your heart speeds up, the whole beat shortens"; }
    /** The newest reading whose P start, spike and T end are all found. */
    static Read whole(List<Read> l) { for (int i = l.size() - 1; i >= 0; i--) if (timed(l.get(i)) && l.get(i).f.qrsMs >= 70) return l.get(i); return null; }
    private static String about(double ms, double err) { long v = Math.round(ms); return (v < 0 ? "\u2212" : "") + Math.abs(v) + " (give or take " + Math.max(1, Math.round(2 * err)) + ")"; }
    static String faster(List<Read> l, Give g, TimeZone tz) {
        Read r = whole(l); if (r == null || !fasterMore(g).isEmpty()) return null; EcgSegments.Fid f = r.f; double z = f.base; double[] w = thin(r.b, 0, 2, r.g.length); for (int i = 0; i < w.length; i++) w[i] -= z; double rest = r.rr - f.pr - f.qt; int bpm = (int) Math.round(r.hr), lo = Math.min(g.lo, bpm), hi = Math.max(g.hi, bpm);
        boolean calm = Math.abs(g.ms[0]) + Math.abs(g.ms[1]) < 10; double fast = 60000.0 / hi; for (; hi > lo + 1 && rest - g.ms[3] / 100 * (r.rr - fast) < 40; fast = 60000.0 / hi) hi--;
        return head("faster", "Your beat of " + shortDay(r.ts, tz), fasterHead(g)).n("ms0", OwnBeat.G0).n("step", OwnBeat.GSTEP).a("w", w, 0).n("top", f.r).n("bpm", bpm).n("lo", lo).n("hi", hi).n("rr", r.rr)
            .raw("base", row(f.pr, f.qrsMs, f.tEnd - f.qrsOff, rest)).raw("slope", row(g.ms[0], g.ms[1], g.ms[2], g.ms[3])).n("on", f.qrsOn).n("off", f.qrsOff).n("te", f.tEnd)
            .s("note", "A beat that gets 100 ms shorter takes about " + Math.round(g.ms[3]) + " from the rest at the end and " + Math.round(g.ms[2]) + " from the recovery. " + (calm ? "The start of the beat hardly changes. " : "") + "This comes from " + g.n + " of your readings, " + span(l.get(0).ts, l.get(l.size() - 1).ts, tz) + ".")
            .sheet(new String[][] {
                { "The beat", "The average beat of your newest reading in which every part could be timed, " + shortDay(r.ts, tz) + ", at " + bpm + " bpm." },
                { "The slider", "Moves the heart rate over the range of your readings, " + lo + " to " + hi + " bpm. At " + bpm + " the times are measured; at other rates they are worked out from the rule." },
                { "The rule", "Worked out on this phone from " + g.n + " readings on " + g.days + " days. A beat 100 ms shorter takes, in ms: rest " + about(g.ms[3], g.err[3]) + ", recovery " + about(g.ms[2], g.err[2]) + ", spike " + about(g.ms[1], g.err[1]) + ", P to spike " + about(g.ms[0], g.err[0]) + "." },
                { "Recovery", "From the end of the spike to the end of the T wave." }, { "Rest", "From the end of the T wave to the next P wave." },
                { "One lead", "Times are what this one lead sees. With wrist and ankle together some parts are a little longer." },
                { "Keep in mind", "Readings at rest, taken at different times. Exercise can be different. Not a check." } }).end();
    }

    // ------------------------------------------------------------------ the steady arrow
    /** One run's arrows: size (uV s) and direction of the QRS area, of the ST-T area and of their sum, front view, with the strap's own slow filter undone first (as SixWave). Null when the beat is too short. */
    static double[] arrows(SixLead.Result r) {
        float[] a = r.leads.get("I"), f = r.leads.get("aVF"); int p = r.pre; if (a == null || f == null || p < 60 || p + 200 > a.length || f.length != a.length) return null;
        double[][] v = new double[2][a.length]; for (int i = 0; i < a.length; i++) { v[0][i] = a[i]; v[1][i] = f[i] * 2 / Math.sqrt(3); } double[] q = new double[2], t = new double[2];
        for (int k = 0; k < 2; k++) { double[] x = SixWave.UNDO_FC_HZ > 0 ? EcgIntervals.undoHighPass(v[k], SixWave.UNDO_FC_HZ) : v[k]; double z = EcgSegments.median(x, p - 38, p - 24); for (int i = p - 30; i < p + 40; i++) q[k] += (x[i] - z) * 0.002; for (int i = p + 40; i < p + 190; i++) t[k] += (x[i] - z) * 0.002; }
        double[] s = { q[0] + t[0], q[1] + t[1] }; return new double[] { Math.hypot(q[0], q[1]), deg(q), Math.hypot(t[0], t[1]), deg(t), Math.hypot(s[0], s[1]), deg(s) };
    }
    private static double deg(double[] v) { return Math.toDegrees(Math.atan2(v[1], v[0])); }
    /** Spread of a size over the runs: SD / mean, percent. */
    static double cv(List<double[]> v, int k) { double m = 0, s = 0; for (double[] x : v) m += x[k] / v.size(); for (double[] x : v) s += (x[k] - m) * (x[k] - m); return v.size() < 2 ? Double.NaN : 100 * Math.sqrt(s / (v.size() - 1)) / m; }
    static String arrowHead(double q, double t, double s, int n) {
        if (n < 5) return "The spike, the T wave and their sum, run by run"; double m = Math.min(q, t);
        if (s <= 5 && s <= 0.5 * m) return "Two parts of the beat change. Their sum hardly does.";
        return s <= 0.8 * m ? "Two parts of the beat change. Their sum changes less." : s < m ? "The spike, the T wave and their sum change alike" : "Here the sum changes as much as its parts";
    }
    static String arrow(List<LightLeads.Run> newestFirst, TimeZone tz) {
        List<double[]> v = new ArrayList<>(); List<String> r = new ArrayList<>(), d = new ArrayList<>(); long t0 = 0, t1 = 0;
        for (int i = newestFirst.size() - 1; i >= 0; i--) { LightLeads.Run q = newestFirst.get(i); double[] x = arrows(q.r); if (x == null) continue; v.add(x); r.add(row(x[0], x[1], x[2], x[3], x[4], x[5])); StringBuilder b = new StringBuilder(); LightData.q(b, shortDay(q.ms / 1000L, tz)); d.add(b.toString()); if (t0 == 0) t0 = q.ms / 1000L; t1 = q.ms / 1000L; }
        int n = v.size(); if (n < MIN_ARROW) return null; double a = cv(v, 0), b = cv(v, 2), c = cv(v, 4);
        return head("arrow", n + " lead runs, " + span(t0, t1, tz), arrowHead(a, b, c, n)).raw("v", list(r)).raw("d", list(d))
            .s("note", "Gold arrows are the spike, one for each run. Violet is the T wave, white both added together. From run to run the size of the spike differs by about " + Math.round(a) + " %, the T wave by " + Math.round(b) + " %, the sum by " + Math.round(c) + " %.")
            .sheet(new String[][] {
                { "An arrow", "The whole push of that part of the beat, added up over its time: how strong it is and where it points. Seen from the front: right of the picture is your left side." },
                { "The sum", "Spike and T wave together. It is known to depend less on the order in which the heart fires, so it can stay steady while the parts change." },
                { "The number", "Millivolts times thousandths of a second (mV ms). Only useful to compare your own runs." },
                { "Which runs", "Every stored run whose straps could be joined into the six limb leads. The app keeps the newest " + LeadStore.KEEP + " strap records, about " + LeadStore.KEEP / 2 + " runs." },
                { "What is missing", "Front to back. And with two straps the timing between the leads is assumed, so directions are roughly right." },
                { "Keep in mind", "A picture of your runs, not a check." } }).end();
    }
}
