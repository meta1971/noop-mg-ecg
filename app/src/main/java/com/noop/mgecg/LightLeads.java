package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHT6) NEW. What the light pages 'Twelve lights', 'The loop' and 'P wave' show, from the lead packets this copy already holds (LeadStore), one JSON object a page.
//   Pure Java (no Android; tested in Build155LTest). LightMore reads the phone and calls this off the UI thread. Nothing is stored, nothing leaves the phone.
//   THE RUN: the newest lead run whose straps join into the six limb leads (SixLead.join through LeadHistory's cache, the result card's own join) and whose beats belong together.
//   THE AXIS is the result card's (LeadText.axisCard). LEVEL ZERO of every drawn beat is the level just before the main beat (80 to 60 ms before the spike, as SixLead's axisPqDeg).
//   THE CHEST LIGHTS: strap B of a gel-pad run PDV1 .. PDV6 reads V minus the right arm. SixLead (frozen) knows 'V minus LA' and gives V = x + (I - III) / 3; with x = V - RA the Wilson lead is
//   x - (I + II) / 3, which is that value less lead I. So the packet goes in under the known name and lead I is taken off again; the timing is the join's own assumption (the middle of the main beat).
// twelve:  ms0 -280, step 4 | lead {I .. aVF, V1 .. V6: uV} | when {V1: "2 Jan"} | beats
// loop:    I[], F[] uV, ms0, step | on, off = the main beat's start and end (ms) | axis, dir
// pwave:   sets [{n, w [[uV]..] one row a beat, p = index of the P wave, up 1 / -1}] | ms0 -300, step 6 | zero = index of the spike

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;

final class LightLeads {
    private LightLeads() {}

    static final String[] LIMB = { "I", "II", "III", "aVR", "aVL", "aVF" }, CHEST = { "V1", "V2", "V3", "V4", "V5", "V6" };
    static final int MS0 = -280, STEP = 4, N = 200, P_MS0 = -300, P_STEP = 6, P_N = 55, MAX_BEATS = 100, MIN_P_BEATS = 20;
    static final long P_KEEP_MS = 30L * 86400000L;      // after this a newer wrist reading takes the P wave page
    static final String HERE = "In copy A (MG Heart): ECG tab, Lead runs.", OTHER = "Lead runs are kept in copy A (MG Heart). Open this page there.";
    static final String NO_RUN = "This lights up after a lead run with two straps, one on the wrist and one on the ankle. " + HERE;

    /** One run that joined. */
    static final class Run { String key = "", code = ""; long ms; LeadPacket[] ps; SixLead.Result r; }

    static String fmt(long ms, TimeZone tz, String f) { java.text.SimpleDateFormat s = new java.text.SimpleDateFormat(f, Locale.UK); s.setTimeZone(tz); return s.format(new java.util.Date(ms)); }
    static String when(long ms, TimeZone tz) { return fmt(ms, tz, "d MMMM, HH:mm"); }
    private static long startOf(List<LeadPacket> ps) { long t = 0; for (LeadPacket p : ps) t = Math.max(t, p.triAt > 0L ? p.triAt : p.startMs); return t; }

    /** Six limb leads from beats that belong together: 20 or more shared beats, no strap that shares too few, no closure that does not add up. */
    static boolean good(SixLead.Result r) {
        if (r == null || !r.ok || r.leads == null || !r.leads.containsKey("II") || !r.leads.containsKey("aVF") || r.matchedBeats < SixLead.MIN_BEATS) return false;
        if (r.closure && r.closureRelPct > 50) return false;
        if (r.problems != null) for (String s : r.problems) if (s.contains(" share only ")) return false;
        return true;
    }

    /** The runs that joined, newest first, at most max (all = LeadStore.all, any order). */
    static List<Run> runs(List<LeadPacket> all, int max) {
        List<Run> out = new ArrayList<>(); if (all == null) return out;
        TreeMap<Long, String> keys = new TreeMap<>(java.util.Collections.reverseOrder());
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        for (LeadPacket p : all) if (p != null && seen.add(p.key())) { long t = p.triAt > 0L ? p.triAt : p.startMs; while (keys.containsKey(t)) t--; keys.put(t, p.key()); }
        for (Map.Entry<Long, String> e : keys.entrySet()) {
            if (out.size() >= max) break;
            List<LeadPacket> ps = LeadStore.keyOf(all, e.getValue()); if (ps.size() < 2) continue;
            SixLead.Result r = LeadHistory.joined(ps); if (!good(r)) continue;
            Run q = new Run(); q.key = e.getValue(); q.code = ps.get(0).run; q.ms = startOf(ps); q.ps = ps.toArray(new LeadPacket[0]); q.r = r; out.add(q);
        }
        return out;
    }

    /** v every STEP ms from MS0, its level just before the main beat taken off. */
    static double[] beat(float[] v, int pre) {
        double z = 0; int n = 0; for (int i = pre - 40; i < pre - 30; i++) if (i >= 0 && i < v.length) { z += v[i]; n++; } z /= Math.max(1, n);
        double[] o = new double[N]; for (int k = 0; k < N; k++) { int i = pre + (MS0 + k * STEP) / 2; o[k] = i < 0 || i >= v.length ? 0 : v[i] - z; } return o;
    }
    static int beats(Run q) { return q.r.avgBeats > 0 && "confirmed".equals(q.r.avgFrom) ? q.r.avgBeats : q.r.matchedBeats; }

    /** The Wilson chest lead of one gel-pad run, or null. {float[] uV, Integer pre}. */
    static Object[] chest(List<LeadPacket> ps, String site) {
        LeadPacket[] a = new LeadPacket[ps.size()]; boolean b = false;
        for (int i = 0; i < a.length; i++) {
            LeadPacket p = ps.get(i); a[i] = p;
            if (p.role != null && p.role.startsWith(site + " minus RA")) { LeadPacket q = LeadPacket.fromBytes(p.toBytes()); if (q == null) return null; q.role = "V minus LA at " + site; a[i] = q; b = true; }
        }
        if (!b) return null;
        SixLead.Result r = SixLead.join(a); if (!good(r)) return null;
        float[] v = r.leads.get(site), i1 = r.leads.get("I"); if (v == null || i1 == null) return null;
        float[] o = new float[v.length]; for (int i = 0; i < o.length; i++) o[i] = v[i] - i1[i];
        return new Object[] { o, r.pre };
    }

    static final String[] WORD = { "No", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Eleven", "Twelve" };
    static String litHead(int lit) { return lit >= 12 ? "All twelve lights are lit" : WORD[lit] + " lights are lit. " + WORD[12 - lit] + (12 - lit == 1 ? " is waiting." : " are waiting."); }
    /** "V1, V3 and V4". */
    static String names(List<String> l) { StringBuilder b = new StringBuilder(); for (int i = 0; i < l.size(); i++) b.append(i == 0 ? "" : i == l.size() - 1 ? " and " : ", ").append(l.get(i)); return b.toString(); }

    static String twelve(List<LeadPacket> all, List<Run> runs, TimeZone tz) {
        if (runs.isEmpty()) return null; Run q = runs.get(0);
        LightData.J lead = new LightData.J(), when = new LightData.J(); for (String l : LIMB) lead.a(l, beat(q.r.leads.get(l), q.r.pre), 0);
        List<String> wait = new ArrayList<>(); int lit = 6;
        Lead12.Result clip = Lead12.clips(all);      // the guided recording: V1 to V6 of one recording, when it is newer than the single run      // 0.155.0 CHEST3
        for (String v : CHEST) {
            TreeMap<Long, List<LeadPacket>> by = new TreeMap<>(java.util.Collections.reverseOrder()); java.util.HashSet<String> seen = new java.util.HashSet<>();
            for (LeadPacket p : all) if (("PD" + v).equals(p.run) && seen.add(p.key())) { List<LeadPacket> ps = LeadStore.keyOf(all, p.key()); by.put(startOf(ps), ps); }
            Object[] c = null; long t = 0; for (Map.Entry<Long, List<LeadPacket>> e : by.entrySet()) { c = chest(e.getValue(), v); if (c != null) { t = e.getKey(); break; } }
            { Object[] j = Lead12.chest(clip, v); if (j != null && (Long) j[2] > t) { c = j; t = (Long) j[2]; } }      // 0.155.0 CHEST3
            if (c == null) { wait.add(v); continue; }
            lit++; lead.a(v, beat((float[]) c[0], (Integer) c[1]), 0); when.s(v, fmt(t, tz, "d MMM"));
        }
        String note = "Each light is one view of the same beat. The first six come from one lead run with your straps. " + (wait.size() == 6 ? "V1 to V6 light up one by one in the gel-pad session." : wait.isEmpty() ? "V1 to V6 come from the gel-pad session." : names(wait) + (wait.size() == 1 ? " lights" : " light") + " up after " + (wait.size() == 1 ? "its" : "their") + " gel-pad run.");
        LightData.J j = head("twelve", when(q.ms, tz) + ", " + beats(q) + " beats", litHead(lit)).n("ms0", MS0).n("step", STEP).raw("lead", lead.end()).raw("when", when.end()).s("note", note);
        return j.sheet(new String[][] {
            { "One light", "The average of " + beats(q) + " beats from one lead run, seen from its own direction. Every light has the same scale. Up and down are measured from the level just before the main beat." },
            { "The first six", twoOf(q) + " The others are worked out from those, so they are about right, not exact." },
            { "V1 to V6", lit == 6 ? "The chest views. They stay dark until strap B has been taped there with a gel pad (ECG tab, Lead runs, gel-pad session)." : "The chest views, from strap B with a gel pad. Each comes from its own run, so on another minute. They are lined up by the main beat and can be off by up to 0.03 s." },
            { "Keep in mind", "A picture from wrist straps, not a hospital 12-lead ECG and not a check." } }).end();
    }
    private static String twoOf(Run q) { List<String> m = new ArrayList<>(); for (String l : new String[] { "I", "II", "III" }) if ("measured".equals(q.r.kind.get(l))) m.add(l); return m.size() == 1 ? "Lead " + m.get(0) + " is measured." : "Leads " + names(m) + " are measured."; }
    private static LightData.J head(String id, String title, String h) { return new LightData.J().n("v", 1).s("page", id).s("title", title).raw("ok", "true").s("head", h); }

    /** Where the main direction points, from the wearer's own side: 0 = level to the left, 90 = to the feet. */
    static String dir(double a) {
        a = ((a + 180) % 360 + 360) % 360 - 180; double b = Math.abs(a);
        if (b <= 20) return "to your left, almost level";
        if (b >= 160) return "to your right, almost level";
        if (b >= 70 && b <= 110) return a > 0 ? "straight down" : "straight up";
        return (a > 0 ? "down and " : "up and ") + (b < 90 ? "to your left" : "to your right");
    }

    static String loop(List<Run> runs, TimeZone tz) {
        if (runs.isEmpty()) return null; Run q = runs.get(0); SixWave.Waves w = q.r.waves; double ax = LeadText.axisCard(q.r); if (Double.isNaN(ax)) return null;
        double on = w == null || Double.isNaN(w.qrsOnMs) ? -44 : w.qrsOnMs, off = w == null || Double.isNaN(w.qrsOffMs) ? 56 : w.qrsOffMs;
        return head("loop", when(q.ms, tz) + ", average of " + beats(q) + " beats", "One beat, drawn as the path it takes").n("ms0", MS0).n("step", STEP).a("I", beat(q.r.leads.get("I"), q.r.pre), 0).a("F", beat(q.r.leads.get("aVF"), q.r.pre), 0)
            .n("on", on).n("off", off).n("axis", Math.round(ax)).s("dir", "main direction, roughly " + dir(ax)).s("note", "Seen from the front: right of the picture is your left side. Gold is the main spike, teal the P wave before it, violet the recovery after it.")
            .sheet(new String[][] {
                { "The path", "At every moment the electrical push of your heart has a size and a direction. The line joins those points through one beat. Sideways is lead I, up and down is lead aVF, both from the run of " + when(q.ms, tz) + "." },
                { "Pull it open", "Drag sideways and the beat stretches out in time. The path itself is flat." },
                { "The gold line", "The main direction of the spike: 0\u00b0 is level to your left, 90\u00b0 is down to your feet, a minus is a little upwards. It is the axis of the run's result card" + (LeadText.twoStrap(q.r) ? ", and only about right, because two straps cannot fix the timing between the leads." : ".") },
                { "What is missing", "Front to back. That needs the chest leads." },
                { "Keep in mind", "A picture of one run, not a check." } }).end();
    }

    // ------------------------------------------------------------------ the P wave
    /** One strap's beats for the page: a row a beat, uV every P_STEP ms from P_MS0 before the spike. */
    static final class Beats {      // usual = the sign a P wave has in this lead (1, -1), 0 = not known; edge = the bump stands at an end of the stretch that is searched
        String name = ""; double[][] w; int p, usual; boolean edge; double size, noise;      // p = index of the P wave in the average; size = its height there (signed); noise = how far single beats lie from it (SD)
        /** The P wave against one beat's noise / against the average's. */
        double one() { return noise > 0 ? Math.abs(size) / noise : 0; } double many() { return one() * Math.sqrt(w.length); }
        /** A bump that stands out but not as a P wave: at an end of the stretch, or the other way up than usual. */
        boolean odd() { return !clear() && many() >= 5 && Math.abs(size) >= 10; }
        boolean hidden() { return one() < 1.5; } boolean clear() { return many() >= 5 && Math.abs(size) >= 10 && !edge && (usual == 0 || size * usual > 0); }
    }
    /** shiftMs = this strap's spike after the first lead's; flip turns a strap recorded as minus a lead. Null under MIN_P_BEATS whole beats. */
    static Beats beatsOf(String name, LeadPacket p, double shiftMs, boolean flip) {
        float[][] w = p == null ? null : p.windows(); if (w == null || Double.isNaN(shiftMs)) return null; List<double[]> l = new ArrayList<>(); int sh = (int) Math.round(shiftMs / 2);
        for (float[] b : w) {
            if (l.size() >= MAX_BEATS) break; int c = p.winPre - sh; if (c + P_MS0 / 2 < 0 || c + (P_MS0 + P_STEP * P_N) / 2 >= b.length) continue;
            double z = 0; for (int i = c - 40; i < c - 30; i++) z += b[i] / 10.0;
            double[] o = new double[P_N]; for (int k = 0; k < P_N; k++) o[k] = (flip ? -1 : 1) * (b[c + (P_MS0 + k * P_STEP) / 2] - z); l.add(o);
        }
        if (l.size() < MIN_P_BEATS) return null;
        Beats r = new Beats(); r.name = name; r.w = l.toArray(new double[0][]);
        // the P wave: the point 240 to 72 ms before the spike that stands furthest from the straight line between the ends of that stretch
        double[] m = new double[P_N]; for (double[] b : r.w) for (int k = 0; k < P_N; k++) m[k] += b[k] / r.w.length;
        int a = 10, z = 38; double best = -1; for (int k = a + 1; k < z; k++) { double d = m[k] - (m[a] + (m[z] - m[a]) * (k - a) / (z - a)); if (Math.abs(d) > best) { best = Math.abs(d); r.p = k; r.size = d; } }
        r.edge = r.p <= a + 2 || r.p >= z - 2; double s = 0; for (double[] b : r.w) { double d = b[r.p] - (b[a] + (b[z] - b[a]) * (r.p - a) / (z - a)) - r.size; s += d * d; } r.noise = Math.sqrt(s / (r.w.length - 1));
        return r;
    }
    /** The wrist (lead I) and the ankle (III, else II) of a run; either may be missing. */
    static List<Beats> beatsOf(Run q) {
        Beats wr = null, an = null, two = null;
        for (int k = 0; k < q.ps.length; k++) { String l = SixLead.leadOf(q.ps[k].role); boolean f = l.startsWith("-"); if (f) l = l.substring(1); double s = q.r.apexShiftMs[k]; if (l.equals("I") && wr == null) wr = beatsOf("Wrist", q.ps[k], s, f); else if (l.equals("III") && an == null) an = beatsOf("Ankle", q.ps[k], s, f); else if (l.equals("II") && two == null) two = beatsOf("Ankle", q.ps[k], s, f); }
        if (wr != null) wr.usual = 1; if (two != null) two.usual = 1;      // leads I and II: upright; lead III differs from person to person (pUsual)
        List<Beats> o = new ArrayList<>(); if (wr != null) o.add(wr); if (an == null) an = two; if (an != null) o.add(an); return o;
    }
    /** Runs l, the k-th one for the page: the ankle's P wave (lead III) is held against its usual sign in the other runs: three or more with a clear bump, three in four alike. */
    static List<Beats> pBeats(List<Run> l, int k) {
        List<Beats> o = beatsOf(l.get(k)); if (o.size() < 2 || o.get(1).usual != 0) return o; int up = 0, dn = 0;
        for (int i = 0; i < l.size(); i++) if (i != k) for (Beats b : beatsOf(l.get(i))) if (b.name.equals("Ankle") && b.usual == 0 && b.clear()) { if (b.size > 0) up++; else dn++; }
        if (up + dn >= 3 && Math.max(up, dn) >= 0.75 * (up + dn)) o.get(1).usual = up > dn ? 1 : -1; return o;
    }
    /** The run for this page: the newest with both straps' single beats, not older than P_KEEP_MS; -1 = none. */
    static int pRun(List<Run> runs, long now) { for (int i = 0; i < runs.size(); i++) if (now - runs.get(i).ms <= P_KEEP_MS && beatsOf(runs.get(i)).size() == 2) return i; return -1; }

    /** A lead run carries no rhythm word, so its bump is only called a bump. */
    static String pHead(List<Beats> l, boolean run) { return !run || !l.get(0).clear() && !(l.size() > 1 && l.get(1).clear()) ? pHead(l) : l.get(0).clear() ? "A bump where the P wave usually is" : "A bump where the P wave usually is, at the ankle"; }
    static String pHead(List<Beats> l) {
        Beats a = l.get(0); if (a.clear()) return a.hidden() ? "The P wave, hidden in one beat, clear in many" : a.one() < 3 ? "The P wave, faint in one beat, clear in many" : "The P wave, clear even in single beats";
        if (l.size() > 1 && l.get(1).clear()) return "The P wave, clear at the ankle, faint at the wrist";
        return a.odd() ? "A bump, but not a clear P wave" : "The P wave is too faint to be sure of here";
    }
    static String pLine(Beats b) { String w = "At the " + b.name.toLowerCase(Locale.UK) + " "; return b.odd() ? w + "there is a bump, but not where or not the way up a P wave usually is." : !b.clear() ? w + "it does not stand out, even in the average." : b.hidden() ? w + "single beats hide it: it stands out only after many are added." : b.one() < 3 ? w + "single beats show it faintly." : w + "you can see it in single beats too."; }

    static String pwave(List<Beats> l, long ms, TimeZone tz, boolean run) {
        if (l == null || l.isEmpty()) return null; StringBuilder b = new StringBuilder("["), n = new StringBuilder("Thin lines are single beats, the bright line is their average." + (run ? " On a lead run the app does not judge the rhythm, so this is a bump where the P wave usually is." : ""));
        for (Beats x : l) {
            if (b.length() > 1) b.append(','); LightData.J j = new LightData.J().s("n", x.name).n("p", x.p).n("up", x.size < 0 ? -1 : 1).n("sure", x.clear() ? 1 : 0); StringBuilder w = new StringBuilder("[");
            for (double[] q : x.w) { if (w.length() > 1) w.append(','); w.append('['); for (int k = 0; k < q.length; k++) { if (k > 0) w.append(','); LightData.num(w, q[k], 0); } w.append(']'); }
            b.append(j.raw("w", w.append(']').toString()).end());
        }
        String p0 = pLine(l.get(0)), p1 = l.size() > 1 ? pLine(l.get(1)) : ""; String a0 = "At the wrist ", a1 = "At the ankle ";
        n.append(' ').append(p0.startsWith(a0) && p1.startsWith(a1) && p0.substring(a0.length()).equals(p1.substring(a1.length())) ? "At wrist and ankle alike, " + p0.substring(a0.length()) : p0 + (p1.isEmpty() ? "" : " " + p1));
        return head("pwave", when(ms, tz) + ", " + l.get(0).w.length + " beats", pHead(l, run)).n("run", run ? 1 : 0).n("ms0", P_MS0).n("step", P_STEP).raw("sets", b.append(']').toString()).s("note", n.toString())
            .sheet(new String[][] {
                { "The P wave", "The small bump about 0.15 s before the spike: the upper chambers of your heart starting the beat. It is called clear only when it is upright as usual and stands inside the stretch where a P wave can be." },
                { "Why add beats", "Muscle noise is different in every beat, the P wave is nearly the same. In an average the noise shrinks and the P wave stays." },
                { "The beats", (run ? "Clean beats of one lead run, wrist and ankle at the same time." : l.get(0).name.equals("Ankle") ? "Clean beats of your newest clear reading with a regular rhythm, taken at the ankle." : "Clean beats of your newest wrist reading with a regular rhythm. The ankle comes with a lead run with two straps.") + " At most " + MAX_BEATS + "." },
                { "Slider", "How many beats are added, from the first one on." },
                { "Keep in mind", "Hard to see is usually a matter of noise and of where the strap sits. It is not a check of your rhythm." } }).end();
    }
}
