package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (CHEST3) NEW. The guided chest recording: every strap stays where it is known to record (A left wrist, B right wrist, C left ankle, pods on the skin), one clip goes from pad to pad.
//   PDT  the test (a minute; the clip is lifted once, after 25 s): the three clasps joined on one pad on the right forearm. A = LA - RA = lead I, C = LL - RA = lead II, B = RA - RA = flat. verdict() says GO, 'something touches skin' or 'use own clip'.
//   PDX  one clip: A = LA - V, B = RA - V, C = LL - V, V = the pad of the moment. PDY  own clip: A = I (clasp on the right forearm), C = LL - LA = III (clasp on the left forearm), only strap B's clasp moves: B = RA - V.
//   CUES (Live, once a second in copy A): a place a minute, 'in 5 seconds', 'now', 'lie still'. A late or missed move spoils only its own place: a strap's recording is cut where its clasp was really open (stretches), and a stretch belongs
//   to the place that was called last when the contact came back (placeAt). Places that failed, and those he asks for, come again at the end while there is time; the rest can be recorded later as a short second recording (plan()).
//   One stretch = one LeadPacket (LeadBeat.build), run code PDX1, PDX2 ...; copies B and C cut their own recordings by their own open seconds. In PDY straps A and C never open: they are cut by the minute.
//   LIFT. The clasps stay joined to each other when the clip is off, so a strap may go on reporting contact. The test lifts the clip once: each strap's packet says whether it noticed (liftOf). A strap that never opens at a called move is cut by the clock
//   (blind); when strap A is such a one the voice says so once and never says 'not moved'.
//   No strap command. Pure Java (Build155CTest). NOT PROVEN: three clasps joined on one pad; the test shows it.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class LeadClip {
    private LeadClip() { }

    static final String TEST = "PDT", ONE = "PDX", OWN = "PDY", TOP = "top", ARM = "arm";
    static boolean guided(String r) { return r != null && r.matches("PD[XY]([1-9][0-9]?)?"); }
    static boolean is(String r) { return TEST.equals(r) || guided(r); }
    static boolean part(String r) { return guided(r) && r.length() > 3; }
    static boolean own(String r) { return r != null && r.startsWith(OWN); }

    /** The places in order, a minute each. The right arm first: leads I and II directly. V2 twice: how well it repeats. */
    static final String[] PLACES = { ARM, "V1", "V2", "V3", "V4", "V5", "V6", "V2", TOP }, OWN_PLACES = { "V1", "V2", "V3", "V4", "V5", "V6", "V2", TOP };
    static final int SLOT_S = 60, SETTLE_S = 12, MIN_FRAMES = 20, EARLY_S = 6, TEST_S = 60, STOP_S = 585, CAP_S = 590, LATE_S = 10, MIN_KEEP_S = 32;
    static String[] places(String run) { return own(run) ? OWN_PLACES : PLACES; }
    static String place(String p) { return TOP.equals(p) ? "the top pad" : ARM.equals(p) ? "the arm pad" : p; }

    // ------------------------------------------------------------------ the plan of the next recording (copy A)
    private static volatile String[] want;      // null = all places
    /** The places the next recording takes; null or empty = all. */
    static void want(String[] p) { want = p == null || p.length == 0 ? null : p.clone(); }
    static String[] plan(String run) { String[] w = want; return w == null ? places(run) : w; }
    /** Seconds with contact each strap records (the existing stop time of a lead run, 30 to 600 s): the whole plan and, for all places, a little more for one place again. */
    static int stopS(String run) { return TEST.equals(run) ? TEST_S : !guided(run) ? TriGo.STOP_S : want == null ? STOP_S : Math.max(75, Math.min(STOP_S, want.length * SLOT_S + 10)); }
    /** The longest a reading of this length may last: the strap itself ends one at 600 s. */
    static int capS(int stop, int usual) { return stop > 300 ? CAP_S : usual; }
    static String join(String[] p) { StringBuilder b = new StringBuilder(); for (String s : p) b.append(b.length() == 0 ? "" : ",").append(s); return b.toString(); }
    static String[] split(String s) { if (s == null || !s.matches("(V[1-6]|top|arm)(,(V[1-6]|top|arm))*")) return null; return s.split(","); }

    // ------------------------------------------------------------------ the cues
    /** Fed once a second in copy A. on = the moving clasp has contact (PDX: this strap; PDY: strap B, by its live word). */
    static final class Live {
        final List<String> plan = new ArrayList<>(); final List<String> again = new ArrayList<>(); final int planned, stopS; final boolean own; int s, open, keptS, at, end = -1; boolean moved = true, checked, over, ever, blind, told; private int secs[] = new int[40]; private int said = -1; final int[] gone = new int[3];
        Live(String[] p, int stopS, boolean own) { plan.addAll(Arrays.asList(p)); planned = p.length; this.stopS = stopS; this.own = own; }
        int slot(int t) { return Math.min(plan.size() - 1, t / SLOT_S); }
        String name(int k) { return place(plan.get(k)); }
        /** Returns what to say at second s ("" = nothing). */
        String step(int sec, boolean on) {
            s = sec; int k = slot(sec), in = sec - k * SLOT_S; boolean call = false;
            if (!on) open++; else { if (open >= 1) { keptS = 0; int kk = open >= 2 ? slot(sec + EARLY_S) : k; if (kk > at) { at = kk; moved = true; } if (sec > 20 && open >= 2) { ever = true; blind = false; } } open = 0; keptS++; if (at < secs.length) secs[at] = Math.max(secs[at], keptS); }
            if (k >= 2 && in == 0 && !ever) blind = true; if (blind && k > at) at = k; if (blind && on && at < secs.length) secs[at] = Math.max(secs[at], in + 1);      // the straps do not notice the lift: the place is the one the voice named
            if (over) return ""; if (blind && !told && sec >= 3 && sec < 20) { told = true; return BLIND; }
            int next = k + 1; if (next >= plan.size() && in == SLOT_S - 5) { String m = more(sec); if (!m.isEmpty()) plan.add(m); }
            if (in == SLOT_S - 5 && next < plan.size()) return "In 5 seconds move the clip to " + place(plan.get(next)) + ".";
            if (k > 0 && in == 0 && said != k) { said = k; if (blind) { String b = told ? "" : " " + BLIND; told = true; return "Now. Move the clip to " + name(k) + "." + b; } if (at == k) return "Lie still."; moved = false; return "Now. Move the clip to " + name(k) + "."; }
            if (k > 0 && in == LATE_S) return at == k && on ? "Lie still." : !on ? "Put the clip on " + name(k) + "." : "The clip has not moved. Move it to " + name(k) + " now.";
            if (k > 0 && in == 2 * LATE_S && at != k) return on ? "Move the clip to " + name(k) + " now." : "Put the clip on " + name(k) + ".";
            if (!on && open == 5 && at == k && in > LATE_S && in < SLOT_S - 8) return "The clip is off. Put it back on " + name(k) + ".";
            if (sec >= plan.size() * SLOT_S - 4 && k == plan.size() - 1) { over = true; return "That is all. Lie still until it stops by itself."; }
            return "";
        }
        /** The place to take again when the plan is through: one he asked for, else the first with under MIN_KEEP_S good seconds; "" = none, or no time left for it. */
        String more(int sec) {
            if (sec + 5 + 45 > CAP_S || stopS < STOP_S) return ""; if (!again.isEmpty()) return again.remove(0);
            for (int i = 0; i < planned; i++) if (secs[i] < MIN_KEEP_S) { boolean ok = false; for (int j = 0; j < plan.size(); j++) if (j != i && plan.get(j).equals(plan.get(i)) && (secs[j] >= MIN_KEEP_S || j >= planned)) ok = true; if (!ok) return plan.get(i); }
            return "";
        }
        /** The button: this place again at the end. Pressed twice = no. */
        void askAgain() { String p = plan.get(at); if (!again.remove(p)) again.add(p); }
        String big() { int k = slot(s), left = (k + 1) * SLOT_S - s; return over ? "All done" : at < k || blind && k > 0 && s - k * SLOT_S < LATE_S ? "Move the clip to " + name(k) : k + 1 < plan.size() && left <= 5 ? "Next: " + name(k + 1) : name(at); }
        String line() { if (over) return "Lie still. It stops by itself."; int k = slot(s), left = Math.max(0, (k + 1) * SLOT_S - s); return "Place " + (k + 1) + " of " + plan.size() + (at < k ? "" : ". Lie still, " + left + " s left here") + (k + 1 < plan.size() ? ". Then " + name(k + 1) + "." : "."); }
        static final String BLIND = "I can not feel the clip come off, so I go by the clock. Move it each time I say now.";
        String cue() { return big() + ". " + line(); }
        /** Seconds of the best unbroken stay on a place, in the order of the plan. */
        int kept(int i) { return secs[i]; }
    }
    /** The word at 30 s: on[i] = strap i in contact. "" = nothing to say. */
    static final int CHECK_S = 30;
    static String check(boolean[] on) { StringBuilder b = new StringBuilder(); int n = 0; for (int i = 0; i < 3; i++) if (!on[i]) { b.append(b.length() == 0 ? "" : " and ").append("ABC".charAt(i)); n++; } return n == 0 ? "All three straps are there." : "No signal from " + (n == 1 ? "strap " : "straps ") + b + ". Check the lead and the foil."; }

    // ------------------------------------------------------------------ one strap's recording cut into its places
    /** Share of a frame's samples with contact; -1 = no samples. */
    static double onShare(byte[] f) { int n = f == null || f.length < 1534 ? 0 : Math.min(500, ProAnalysis.u16(f, 32)), o = 0; if (n <= 0) return -1; for (int k = 0; k < n; k++) if ((f[34 + 3 * k] & 0x80) != 0) o++; return o / (double) n; }
    /** The stretches with contact: { first second used, one past the last, second the contact came back }. A stretch ends at a second that was more than half open, or at two seconds in a row that were not whole. The first SETTLE_S are left out. */
    static List<int[]> stretches(double[] on) {
        List<int[]> o = new ArrayList<>(); int a = -1;
        for (int i = 0; i <= on.length; i++) {
            boolean bad = i == on.length || on[i] < 0.5 || on[i] < 0.98 && (i + 1 >= on.length || on[i + 1] < 0.98 || i > 0 && on[i - 1] < 0.98);
            if (!bad && a < 0) a = i; if (bad && a >= 0) { if (i - a - SETTLE_S >= MIN_FRAMES) o.add(new int[] { a + SETTLE_S, i, a }); a = -1; }
        }
        return o;
    }
    /** The frames by their own second counter: index = seconds after the first one, null = that second never arrived. */
    static List<byte[]> seconds(List<byte[]> l) {
        java.util.TreeMap<Long, byte[]> m = new java.util.TreeMap<>(); for (byte[] f : l) if (f != null && f.length >= 1534) m.put(ProAnalysis.u32(f, 11), f); if (m.isEmpty() || m.lastKey() - m.firstKey() > 1500) return l;
        List<byte[]> o = new ArrayList<>(); for (long c = m.firstKey(); c <= m.lastKey(); c++) o.add(m.get(c)); return o;
    }
    /** True when a strap of a recording over two minutes never reported the clip off round a called move (6 s before the minute to 25 s after it): its clasp is not seen to open, so the clock cuts it. */
    static boolean blind(double[] on) { if (on.length <= 2 * SLOT_S) return false; for (int m = SLOT_S; m < on.length; m += SLOT_S) for (int i = m - EARLY_S; i < Math.min(on.length, m + 25); i++) if (on[i] < 0.5) return false; return true; }
    static List<int[]> minutes(double[] on) { return minutes(on, SETTLE_S); }
    /** The minutes of a strap that never opens, cut at every open second as well. */
    static List<int[]> minutes(double[] on, int settle) {
        List<int[]> o = new ArrayList<>(); for (int[] s : stretches(on)) for (int m = s[0] / SLOT_S; m * SLOT_S < s[1]; m++) { int a = Math.max(s[0], m * SLOT_S + settle), b = Math.min(s[1], (m + 1) * SLOT_S); if (b - a >= MIN_FRAMES) o.add(new int[] { a, b, m * SLOT_S }); } return o;
    }
    /** The place of a stretch whose contact came back at t seconds after the shared start: the one called last. "" = after the plan. */
    static String placeAt(double t, String[] plan) { int k = (int) Math.floor((t + EARLY_S) / SLOT_S); return plan == null || plan.length == 0 ? "" : plan[Math.max(0, Math.min(plan.length - 1, k))]; }
    /** The packets of one strap's recording, one a stretch. startMs of a packet = the moment its contact came back. plan = the places as called (copy A; the others only number their stretches). */
    static List<LeadPacket> build(List<byte[]> frames, String run, String letter, long triAt, long startMs, String[] plan) {
        List<LeadPacket> o = new ArrayList<>(); if (frames == null) return o; frames = seconds(frames); double[] on = new double[frames.size()]; int lost = 0; for (int i = 0; i < on.length; i++) { byte[] fr = frames.get(i); if (fr != null) { on[i] = onShare(fr); lost = 0; } else { lost = 1; for (int q = i - 1; q >= 0 && frames.get(q) == null; q--) lost++; for (int q = i + 1; q < on.length && frames.get(q) == null; q++) lost++; on[i] = lost <= 3 ? 1 : 0; } }
        boolean own = own(run), still = own && !"B".equals(letter) || blind(on); int n = 0; String why = ""; run = own ? OWN : ONE;
        for (int[] s : still ? minutes(on, own && !"B".equals(letter) ? SETTLE_S : SETTLE_S + 8) : stretches(on)) {
            List<byte[]> f = new ArrayList<>(); for (byte[] x : frames.subList(s[0], s[1])) if (x != null) f.add(x); String ro = role(run, letter, "A".equals(letter) && !own ? placeAt((startMs + s[2] * 1000L - triAt) / 1000.0, plan) : "V"); LeadPacket p = null; long at = startMs + s[2] * 1000L; n++;
            if (!own && "B".equals(letter) && s[2] < SLOT_S / 2) p = LeadBeat.buildFloor(f, run + n, letter, ro, triAt, at); else p = LeadBeat.build(f, run + n, letter, ro, triAt, at);      // strap B on the arm pad: flat, so its whole trace instead of beats
            if (p == null) why = LeadBeat.why; else o.add(p); if (n >= 40) break;
        }
        if (o.isEmpty()) LeadBeat.why = why.isEmpty() ? "no stretch of " + (SETTLE_S + MIN_FRAMES) + " s with contact" : why; return o;
    }

    // ------------------------------------------------------------------ the test's one lift of the clip
    static final int LIFT_S = 25, BACK_S = 30, SIDE_BEATS = 8;
    static String testSay(int prev, int s, boolean on) { return prev < LIFT_S && s >= LIFT_S ? "Lift the clip off the arm pad now." : prev < BACK_S && s >= BACK_S ? "Put it back on the arm pad." : prev < BACK_S + 10 && s >= BACK_S + 10 ? on ? "Lie still." : "Put the clip back on the arm pad." : ""; }
    static String testLine(int s) { return s < 0 ? "" : s < LIFT_S ? "Lie still. Lift the clip in " + (LIFT_S - s) + " s." : s < BACK_S ? "Clip OFF the arm pad. Hold it in the air." : s < BACK_S + 10 ? "Clip back ON the arm pad." : "Lie still until it stops by itself."; }
    /** The test's packet of one strap. The seconds round the lift are left out: those reported open (one before, three after), else 24 to 40 s after the start. The role ends with "; lift 26-33 open" (or "none"): seconds of this strap. */
    static LeadPacket buildTest(List<byte[]> frames, String letter, long triAt, long startMs) {
        if (frames == null) return null; frames = seconds(frames); int off = triAt > 0L ? (int) Math.round((startMs - triAt) / 1000.0) : 0, n = frames.size(), a = -1, b = -1;
        for (int i = Math.max(0, LIFT_S - 5 - off); i < Math.min(n, LIFT_S + 20 - off) && a < 0; i++) if (frames.get(i) != null) { double x = onShare(frames.get(i)); if (x >= 0 && x < 0.5) { a = i; b = i; } }
        boolean seen = a >= 0; if (seen) { while (b + 1 < n && (frames.get(b + 1) == null || onShare(frames.get(b + 1)) < 0.98)) b++; a = Math.max(0, a - 1); b += 4; } else { a = Math.max(0, LIFT_S - 1 - off); b = BACK_S + 10 - off; }
        List<byte[]> f = new ArrayList<>(); for (int i = 0; i < n; i++) if (frames.get(i) != null && (i < a || i >= b)) f.add(frames.get(i)); String ro = role(TEST, letter);
        LeadPacket p = HandLeads.isFloor(ro) ? LeadBeat.buildFloor(f, TEST, letter, ro, triAt, startMs) : LeadBeat.build(f, TEST, letter, ro, triAt, startMs); if (p != null) p.role = ro + "; lift " + a + "-" + b + (seen ? " open" : " none"); return p;
    }
    /** { first second left out, one past the last, 1 = the strap reported the lift }; null = a packet without it. */
    static int[] liftOf(LeadPacket p) { java.util.regex.Matcher m = java.util.regex.Pattern.compile(".*; lift (\\d{1,4})-(\\d{1,4}) (open|none)").matcher(p == null || p.role == null ? "" : p.role); return m.matches() ? new int[] { Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), m.group(3).equals("open") ? 1 : 0 } : null; }
    /** Clean beats on both sides of the lift. */
    static boolean bothSides(LeadPacket p) { int[] l = liftOf(p); if (l == null || p.beatS == null) return l == null; int x = 0, y = 0; for (double t : p.beatS) if (t < l[0]) x++; else if (t >= l[1]) y++; return x >= SIDE_BEATS && y >= SIDE_BEATS; }

    // ------------------------------------------------------------------ the words of a strap
    static final String PAD = "the inside of the right forearm", PAD_LEFT = "the inside of the left forearm", MOVES = "each place the voice names";
    static String limb(String letter) { return "A".equals(letter) ? "LA" : "B".equals(letter) ? "RA" : "C".equals(letter) ? "LL" : ""; }
    static String pod(String letter) { return "A".equals(letter) ? "left wrist" : "B".equals(letter) ? "right wrist" : "left ankle"; }
    static String role(String run, String letter) { return role(run, letter, "V"); }
    static String role(String run, String letter, String place) {
        String l = limb(letter); if (l.isEmpty()) return "not used"; String w = ": " + pod(letter) + ", " + LeadPads.WIRED;
        if (TEST.equals(run)) return ("A".equals(letter) ? "I" : "C".equals(letter) ? "II" : "floor") + w + PAD;
        if (own(run)) return "A".equals(letter) ? "I" + w + PAD : "C".equals(letter) ? "III" + w + PAD_LEFT : "RA minus V" + w + MOVES;
        return l + " minus " + place + w + MOVES;
    }
    /** "V3" of "LA minus V3: ..."; "V" = the place is not known; "" = not such a role. */
    static String placeOfRole(String role) { if (role == null) return ""; java.util.regex.Matcher m = java.util.regex.Pattern.compile("(LA|RA|LL) minus (V[1-6]?|top|arm)(:.*)?").matcher(role); return m.matches() ? m.group(2) : ""; }

    // ------------------------------------------------------------------ the test's verdict
    static final int GO = 0, TOUCH = 1, REPEAT = 2, USE_OWN = 3;
    static final double FLAT = 0.05, SMALL = 0.6, TALL = 1.7;
    static final class Verdict { int state = REPEAT; String text = ""; double ratio = Double.NaN, tall = Double.NaN; String blind = ""; }      // blind = the straps that did not report the lift
    /** Height of the main turn of a packet's averaged beat, signed, from the level before it. */
    static double height(LeadPacket p) { if (p == null || p.avgUv == null || p.avgUv.length < p.pre + 40 || p.pre < 80) return Double.NaN; double[] b = new double[31]; for (int i = 0; i < 31; i++) b[i] = p.avgUv[p.pre - 70 + i]; double z = Lead12.med(b), m = 0; for (int i = p.pre - 30; i <= p.pre + 30; i++) if (Math.abs(p.avgUv[i] - z) > Math.abs(m)) m = p.avgUv[i] - z; return m; }
    /** How much of A's beat is in strap B's trace: the trace averaged on A's beats, its clock tried 3 s each way (the straps' clocks differ), against A's own averaged beat. 1 = a full copy, 0 = nothing; NaN = no trace. */
    static double copyIn(LeadPacket a, LeadPacket b) {
        float[] t = b == null ? null : b.trace(); if (t == null || a == null || a.avgUv == null || a.beatS == null || a.beatS.length < 10 || b.trFs <= 0) return Double.NaN; int fs = b.trFs, w = (int) (0.06 * fs), len = 2 * w + 1; double[] m = new double[len]; double mm = 0, mean = 0;
        for (int i = 0; i < len; i++) { int k = a.pre + (int) Math.round((i - w) * 500.0 / fs); m[i] = a.avgUv[k]; mean += m[i] / len; } for (int i = 0; i < len; i++) { m[i] -= mean; mm += m[i] * m[i]; } if (!(mm > 0)) return Double.NaN;
        double best = 0; for (double off = -3; off <= 3; off += 1.0 / fs) { double[] y = new double[len]; int n = 0; for (double bt : a.beatS) { double x = a.strapStart + bt + off - b.strapStart; int sec = -1; for (int q = 0; q < b.trSecT.length; q++) if (!Float.isNaN(b.trSecT[q]) && x >= b.trSecT[q] && x < b.trSecT[q] + 1) { sec = q; break; } if (sec < 0) continue; int c = (int) Math.round((sec + x - b.trSecT[sec]) * fs); if (c - w < 0 || c + w >= t.length) continue; boolean ok = true; for (int i = -w; i <= w && ok; i++) ok = !Float.isNaN(t[c + i]); if (!ok) continue; for (int i = 0; i < len; i++) y[i] += t[c - w + i]; n++; }
            if (n < 10) continue; double s = 0; for (int i = 0; i < len; i++) s += y[i] / n * m[i]; best = Math.max(best, Math.abs(s / mm)); }
        return best;
    }
    /** ps = the test's packets; usual = the height of lead I in his newest ordinary runs (NaN = none kept). */
    static Verdict verdict(List<LeadPacket> ps, double usual) {
        Verdict v = new Verdict(); LeadPacket a = null, b = null, c = null; if (ps != null) for (LeadPacket p : ps) { if (p == null) continue; if ("A".equals(p.letter)) a = p; else if ("B".equals(p.letter)) b = p; else if ("C".equals(p.letter)) c = p; }
        StringBuilder miss = new StringBuilder(); for (int i = 0; i < 3; i++) { LeadPacket p = i == 0 ? a : i == 1 ? b : c; if (p == null || p.leadOnShare < 0.9 || i != 1 && p.cleanBeats < 15) miss.append(miss.length() == 0 ? "" : " and ").append("ABC".charAt(i)); }
        if (miss.length() > 0) { v.text = "No good signal from " + (miss.length() > 1 ? "straps " : "strap ") + miss + ". Check the foil, the leads and the arm pad and test again. If it stays, use Own clip."; return v; }
        if (!bothSides(a) || !bothSides(c)) { v.text = "Too few clean beats before or after the lift on strap " + (bothSides(a) ? "C" : bothSides(c) ? "A" : "A and C") + ". Was the clip put back on the arm pad? Test again."; return v; }
        int known = 0; for (LeadPacket p : new LeadPacket[] { a, b, c }) { int[] l = liftOf(p); if (l != null) { known++; if (l[2] == 0) v.blind += p.letter; } }
        double ha = height(a), hc = height(c); v.tall = usual > 0 ? ha / usual : Double.NaN; v.ratio = copyIn(a, b);
        if (Double.isNaN(v.ratio)) { v.text = "Strap B's trace did not arrive. Test again."; return v; }
        String n = String.format(Locale.UK, "Strap B shows %.0f %% of strap A's beat (under 5 is right).", 100 * v.ratio);
        if (!(ha > 0) || !(hc > 0) || v.tall < SMALL || v.tall > TALL) { v.state = USE_OWN; v.text = (!(ha > 0) || !(hc > 0) ? "Strap " + (!(ha > 0) ? "A" : "C") + "'s beat points down, it should point up. " : String.format(Locale.UK, "Strap A's beat is %.0f %% of its usual size. ", 100 * v.tall)) + n + " Check that A is on the left and B on the right wrist and test once more. If it stays, use Own clip."; return v; }
        if (v.ratio < FLAT) { v.state = GO; v.text = "GO. " + n + " The three straps work together. " + (known < 3 ? "" : v.blind.isEmpty() ? "All three noticed the lift. " : "Strap" + (v.blind.length() > 1 ? "s " : " ") + (v.blind.length() == 3 ? "A, B and C" : v.blind.length() == 2 ? v.blind.charAt(0) + " and " + v.blind.charAt(1) : v.blind) + " did not notice the lift. That is all right: the recording is then cut by the clock, so move the clip when the voice says now. If you did not lift the clip, test again. ") + "Go to the next step."; return v; }
        v.state = v.ratio < 0.6 ? TOUCH : USE_OWN; v.text = v.state == TOUCH ? n + " A clasp, a croc or the join touches skin. Tape it well and test again. If it stays, use Own clip." : n + " That is too much. Check the wiring and test once more. If it stays, use Own clip."; return v;
    }
    /** The usual height of lead I: the middle of strap A's last ordinary lead I packets (6 at most). */
    static double usual(List<LeadPacket> all) { List<Double> l = new ArrayList<>(); if (all != null) for (LeadPacket p : all) if (p != null && "A".equals(p.letter) && !is(p.run) && "I".equals(SixLead.leadOf(p.role)) && p.cleanBeats >= 40 && l.size() < 6) { double h = height(p); if (h > 0) l.add(h); } if (l.size() < 2) return Double.NaN; double[] d = new double[l.size()]; for (int i = 0; i < d.length; i++) d[i] = l.get(i); return Lead12.med(d); }

    // ------------------------------------------------------------------ what is held
    /** Chest places of one recording that every strap kept with enough beats (the shortest strap counts; the arm pad is not one of them). */
    static int held(List<LeadPacket> all, long triAt) {
        int[] n = new int[3]; boolean own = false; if (all != null) for (LeadPacket p : all) if (p != null && part(p.run) && p.triAt == triAt && p.cleanBeats >= Lead12.MIN_BEATS) { int k = "ABC".indexOf(p.letter); if (k >= 0) n[k]++; own |= own(p.run); }
        return own ? Math.min(n[1], Math.min(n[0], n[2])) : Math.max(0, Math.min(n[1], Math.min(n[0], n[2]) - 1));
    }
    /** Each guided recording with six chest places or more as one finished run (PDX or PDY) with the step that started it. */
    static List<RunsAsk.Run> finished(List<LeadPacket> all, List<RunCheck.Rec> recs) {
        List<RunsAsk.Run> o = new ArrayList<>(); java.util.TreeMap<Long, String> at = new java.util.TreeMap<>(); if (all != null) for (LeadPacket p : all) if (p != null && p.triAt > 0L && part(p.run)) at.put(p.triAt, own(p.run) ? OWN : ONE);
        for (java.util.Map.Entry<Long, String> e : at.entrySet()) if (held(all, e.getKey()) >= 6) { RunCheck.Rec r = recs == null ? null : RunCheck.find(recs, e.getValue() + "|" + e.getKey()); o.add(new RunsAsk.Run(e.getValue(), r == null ? "" : r.step, e.getKey())); }
        return o;
    }
}
