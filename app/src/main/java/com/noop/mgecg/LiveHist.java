package com.noop.mgecg;

// FILE VERSION 0.133.0 (12 Dec 2026): NEW. Pure Java (no Android). What the live heart-rate page shows besides LiveCalc's minute (his picks 12 Dec 12:30 "Can't really see the values" and
//   12:44 "Build it", after the mix of mock-ups A-D): (1) a short in-memory history of the page's numbers, one snapshot every 5 s for up to 20 min (heart rate, HRV, breathing, signal,
//   early beats), refilled from the frames LiveCalc holds when the page opens; (2) the words and numbers of the six tiles (value, unit, small change text), the state line under the ring
//   ("Resting . steady . +3 vs a minute ago"), the 5-minute graph (5 s mean line, early-beat ticks, movement spells) and the Calm tab (6 breaths a minute pacer: 4 s in, 6 s out; HRV since
//   the start). Display only: nothing here is stored or sent; no strap data other than what LiveCalc and LiveSecs already hold.

import java.util.ArrayList;
import java.util.List;

final class LiveHist {
    private LiveHist() {}

    static final long STEP_MS = 5000L, KEEP_MS = 20L * 60000L, GRAPH_MS = 300000L;
    static final double MOVE_G = 0.10;                 // the strap's movement above this = moving (the same limit LiveCalc.build uses for STILL / MOVING)
    static final long PACE_IN_MS = 4000L, PACE_OUT_MS = 6000L;      // Calm: 6 breaths a minute
    static final double TREND_BPM = 5.0;               // heart rate this far above / below a minute ago = rising / falling

    /** One snapshot of the page's numbers: phone time, heart rate, signal share (0-100, -1 none), early beats in the minute, HRV (ms, NaN none), breathing (a minute, NaN none), moving. */
    static final class Snap {
        final long ms; final int hr, sig, early; final double rmssd, br; final boolean moving;
        Snap(long ms, int hr, int sig, int early, double rmssd, double br, boolean moving) { this.ms = ms; this.hr = hr; this.sig = sig; this.early = early; this.rmssd = rmssd; this.br = br; this.moving = moving; }
    }

    private static final Object LOCK = new Object();
    private static final ArrayList<Snap> snaps = new ArrayList<>();

    static void clear() { synchronized (LOCK) { snaps.clear(); } }

    /** Adds a snapshot of a live build at most once per STEP_MS (a build a second); a build while not live, or older than the newest snapshot, is ignored. True when added. */
    static boolean note(long nowMs, LiveCalc.Out o) {
        if (o == null || !o.live || nowMs <= 0L) return false;
        synchronized (LOCK) {
            Snap last = snaps.isEmpty() ? null : snaps.get(snaps.size() - 1);
            if (last != null && (nowMs <= last.ms || nowMs - last.ms < STEP_MS - 400L)) return false;
            snaps.add(new Snap(nowMs, o.hr, o.sigPct, o.early, o.rmssd, o.br, "MOVING".equals(o.move)));
            trim(nowMs);
        }
        return true;
    }

    private static void trim(long nowMs) { while (!snaps.isEmpty() && snaps.get(0).ms < nowMs - KEEP_MS) snaps.remove(0); }

    /** The numbers of the minute that ended at t, from the frames LiveCalc holds (no breathing: its estimate has a state of its own); null when no frame came within LIVE_GAP_MS before t. */
    static Snap at(long t) {
        List<LiveCalc.Frame> fr = LiveCalc.frames(t - 75000L, t);
        if (fr.isEmpty()) return null;
        LiveCalc.Frame last = fr.get(fr.size() - 1);
        if (t - last.ms > LiveCalc.LIVE_GAP_MS) return null;
        long w0 = t - LiveCalc.WINDOW_MS;
        List<LiveCalc.Frame> win = new ArrayList<>(); for (LiveCalc.Frame f : fr) if (f.ms > w0) win.add(f);
        List<LiveCalc.Beat> bw = new ArrayList<>(); for (LiveCalc.Beat b : LiveCalc.beats(fr)) if (b.endMs > w0 && b.endMs <= t) bw.add(b);
        return new Snap(t, last.hr, LiveCalc.signalPct(win), LiveCalc.earlyBeats(bw), LiveCalc.rmssd(bw), Double.NaN, false);
    }

    /** Fills the last GRAPH_MS before nowMs with snapshots worked out from the held frames, where none exists within half a step. Returns how many were added. */
    static int backfill(long nowMs) {
        int n = 0;
        for (long t = nowMs - GRAPH_MS; t < nowMs - STEP_MS; t += STEP_MS) {
            synchronized (LOCK) { if (near(t)) continue; }
            Snap s = at(t);
            if (s == null) continue;
            synchronized (LOCK) {
                if (near(t)) continue;
                int i = snaps.size(); while (i > 0 && snaps.get(i - 1).ms > t) i--;
                snaps.add(i, s); n++;
            }
        }
        synchronized (LOCK) { trim(nowMs); }
        return n;
    }

    private static boolean near(long t) { for (Snap s : snaps) if (Math.abs(s.ms - t) <= STEP_MS / 2) return true; return false; }

    /** Snapshots at or after fromMs, oldest first. */
    static List<Snap> since(long fromMs) {
        List<Snap> out = new ArrayList<>();
        synchronized (LOCK) { for (Snap s : snaps) if (s.ms >= fromMs) out.add(s); }
        return out;
    }

    // ------------------------------------------------------------------ the tiles
    static final String[] NAMES = LiveCalc.WORDS;      // HEART RATE, RHYTHM, BREATHING, HRV, SIGNAL, MOVEMENT (the band order, inside out)

    /** One tile: band number, name, big value, unit after it, the small change text at the right of the name. */
    static final class Tile {
        final int lane; final String name; String value = "—", unit = "", delta = "";
        Tile(int lane) { this.lane = lane; this.name = NAMES[lane]; }
    }

    static final class HrStats { int n, min, max; double avg = Double.NaN; }

    /** Lowest, mean and highest rate of the frames (the 5-minute range). */
    static HrStats hrStats(List<LiveCalc.Frame> fr) {
        HrStats s = new HrStats(); s.min = Integer.MAX_VALUE; double sum = 0;
        for (LiveCalc.Frame f : fr) { s.n++; s.min = Math.min(s.min, f.hr); s.max = Math.max(s.max, f.hr); sum += f.hr; }
        if (s.n == 0) { s.min = 0; s.max = 0; } else s.avg = sum / s.n;
        return s;
    }

    /** "+3 vs a minute ago", "-2 vs 5 min", "same as start" (the difference rounds to 0); "" for NaN. ASCII hyphen as the minus sign. */
    static String change(double d, String ref) {
        if (Double.isNaN(d)) return "";
        long r = Math.round(d);
        if (r == 0) return "same as " + ref;
        return (r > 0 ? "+" : "-") + Math.abs(r) + " vs " + ref;
    }

    /** The six tiles for a build. hist = snapshots (oldest first), fr5 = the frames of the last 5 min, spells = movement spells (moveSpans), tick5 = early beats in the 5 min. */
    static Tile[] tiles(LiveCalc.Out o, List<Snap> hist, List<LiveCalc.Frame> fr5, List<double[]> spells, int tick5, long nowMs) {
        Tile[] t = new Tile[6]; for (int k = 0; k < 6; k++) t[k] = new Tile(k);
        if (o == null || !o.live) return t;
        t[0].value = o.hr > 0 ? String.valueOf(o.hr) : "—"; t[0].unit = o.hr > 0 ? "bpm" : "";
        HrStats hs = hrStats(fr5); if (hs.n > 0) t[0].delta = hs.min + "–" + hs.max;
        String rh = o.vals[1];
        if (rh == null || "—".equals(rh)) { t[1].value = "—"; }
        else if (o.early == 0) { t[1].value = "0"; t[1].unit = "early beats"; }      // not "Regular": the pulse sensor cannot say the rhythm is regular (a late beat is not counted as early)
        else { t[1].value = String.valueOf(o.early); t[1].unit = o.early == 1 ? "early beat" : "early beats"; }
        if (tick5 > 0) t[1].delta = tick5 + " in 5 min";
        if (!Double.isNaN(o.br)) {
            t[2].value = String.valueOf(Math.round(o.br)); t[2].unit = "/min";
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE; int n = 0;
            for (Snap s : hist) if (!Double.isNaN(s.br)) { lo = Math.min(lo, s.br); hi = Math.max(hi, s.br); n++; }
            if (n >= 2) t[2].delta = Math.round(lo) == Math.round(hi) ? "steady" : Math.round(lo) + "–" + Math.round(hi);
        }
        if (!Double.isNaN(o.rmssd)) {
            t[3].value = String.valueOf(Math.round(o.rmssd)); t[3].unit = "ms";
            Snap ref = null; for (Snap s : hist) if (!Double.isNaN(s.rmssd) && s.ms >= nowMs - GRAPH_MS - 12000L) { ref = s; break; }
            if (ref != null && nowMs - ref.ms >= 60000L) t[3].delta = change(o.rmssd - ref.rmssd, Math.round((nowMs - ref.ms) / 60000.0) + " min");
        }
        if (o.sigPct >= 0) {
            t[4].value = String.valueOf(o.sigPct); t[4].unit = "% timed";
            double sum = 0; int n = 0; for (Snap s : hist) if (s.sig >= 0) { sum += s.sig; n++; }
            if (n >= 2) t[4].delta = "avg " + Math.round(sum / n) + " %";
        }
        t[5].value = "MOVING".equals(o.move) ? "Moving" : "STILL".equals(o.move) ? "Still" : "—";
        if (!"—".equals(o.move)) t[5].delta = spells.isEmpty() ? "none in 5 min" : spells.size() + (spells.size() == 1 ? " spell" : " spells");
        return t;
    }

    // ------------------------------------------------------------------ the state line
    /** A word for the state from the heart-rate zone (HealthModel.zoneOfHr) and the strap's movement ("MOVING" / "STILL" / "—"). Zone -1 = unknown. */
    static String stateWord(int zone, String move) {
        boolean moving = "MOVING".equals(move), still = "STILL".equals(move);
        if (zone < 0) return "";
        if (zone <= 1) return moving ? "Light activity" : "Resting";
        if (zone == 2) return moving ? "Moderate" : still ? "Raised, arm still" : "Moderate";
        return zone == 3 ? "Hard" : "Maximum";
    }

    static String trendWord(double d) { return Double.isNaN(d) ? "" : d >= TREND_BPM ? "rising" : d <= -TREND_BPM ? "falling" : "steady"; }

    /** "Resting  .  steady  .  +3 vs a minute ago"; "" when not live. */
    static String stateLine(LiveCalc.Out o) {
        if (o == null || !o.live) return "";
        String w = stateWord(o.zone, o.move);
        double d = Double.isNaN(o.hrNow10) || Double.isNaN(o.hrAgo) ? Double.NaN : o.hrNow10 - o.hrAgo;
        StringBuilder sb = new StringBuilder(w);
        String tw = trendWord(d); if (tw.length() > 0) sb.append(sb.length() > 0 ? "  ·  " : "").append(tw);
        String ch = change(d, "a minute ago"); if (ch.length() > 0) sb.append(sb.length() > 0 ? "  ·  " : "").append(ch);
        return sb.toString();
    }

    // ------------------------------------------------------------------ the strips and the graph
    static final int F_BR = 0, F_HRV = 1, F_SIG = 2;

    /** {seconds before now, value} of one field of the snapshots (missing values left out), oldest first. */
    static List<double[]> series(List<Snap> hist, long nowMs, int field) {
        List<double[]> out = new ArrayList<>();
        for (Snap s : hist) {
            double v = field == F_BR ? s.br : field == F_HRV ? s.rmssd : s.sig < 0 ? Double.NaN : s.sig;
            if (!Double.isNaN(v)) out.add(new double[] { (s.ms - nowMs) / 1000.0, v });
        }
        return out;
    }

    /** The rate line: {seconds before now (0 or less), mean of the frame rates in the 5 s up to that frame} per frame. */
    static List<double[]> hrLine(List<LiveCalc.Frame> fr, long nowMs) {
        List<double[]> out = new ArrayList<>(); int lo = 0;
        for (int i = 0; i < fr.size(); i++) {
            LiveCalc.Frame f = fr.get(i);
            while (fr.get(lo).ms <= f.ms - 5000L) lo++;
            double s = 0; for (int j = lo; j <= i; j++) s += fr.get(j).hr;
            out.add(new double[] { (f.ms - nowMs) / 1000.0, s / (i - lo + 1) });
        }
        return out;
    }

    /** Seconds before now of every early beat in the last GRAPH_MS; fr must reach 20 s further back (the early rule looks at the 8 beats before). */
    static List<Double> earlyTicks(List<LiveCalc.Frame> fr, long nowMs) {
        List<Double> out = new ArrayList<>();
        for (LiveCalc.Beat b : LiveCalc.beats(fr)) if (b.early && b.endMs > nowMs - GRAPH_MS && b.endMs <= nowMs) out.add((b.endMs - nowMs) / 1000.0);
        return out;
    }

    /** Movement spells {start, end} in seconds before now: runs of per-second records above MOVE_G, gaps of up to 3 s bridged. */
    static List<double[]> moveSpans(List<LiveSecs.Sec> secs, long nowMs) {
        List<double[]> out = new ArrayList<>(); double s0 = Double.NaN, e0 = Double.NaN;
        long nowS = nowMs / 1000L;
        for (LiveSecs.Sec q : secs) {
            if (Double.isNaN(q.accelG) || q.accelG <= MOVE_G || q.ts > nowS || q.ts < nowS - GRAPH_MS / 1000L) continue;
            double a = q.ts - nowMs / 1000.0, b = a + 1.0;
            if (Double.isNaN(s0)) { s0 = a; e0 = b; }
            else if (a - e0 <= 3.0) e0 = Math.max(e0, b);
            else { out.add(new double[] { s0, e0 }); s0 = a; e0 = b; }
        }
        if (!Double.isNaN(s0)) out.add(new double[] { s0, e0 });
        return out;
    }

    // ------------------------------------------------------------------ Calm
    /** Share (0 = out, 1 = full) of the pacer ball at sinceMs after the start: 4 s in, 6 s out, cosine ease. */
    static float paceSize(long sinceMs) {
        long c = PACE_IN_MS + PACE_OUT_MS, t = ((sinceMs % c) + c) % c;
        double f = t < PACE_IN_MS ? t / (double) PACE_IN_MS : 1.0 - (t - PACE_IN_MS) / (double) PACE_OUT_MS;
        return (float) (0.5 - 0.5 * Math.cos(Math.PI * f));
    }

    static boolean paceIn(long sinceMs) { long c = PACE_IN_MS + PACE_OUT_MS; return ((sinceMs % c) + c) % c < PACE_IN_MS; }
    static String paceWord(long sinceMs) { return paceIn(sinceMs) ? "Breathe in" : "Breathe out"; }
    /** Whole seconds left of the current in- or out-breath (4 .. 1 in, 6 .. 1 out). */
    static int paceLeft(long sinceMs) {
        long c = PACE_IN_MS + PACE_OUT_MS, t = ((sinceMs % c) + c) % c;
        long left = t < PACE_IN_MS ? PACE_IN_MS - t : c - t;
        return (int) ((left + 999L) / 1000L);
    }

    /** HRV when Calm started: the value of the build at the start, else the first HRV snapshot after it; NaN when none yet. */
    static double baseline(List<Snap> hist, long fromMs, double atStart) {
        if (!Double.isNaN(atStart)) return atStart;
        for (Snap s : hist) if (s.ms >= fromMs && !Double.isNaN(s.rmssd)) return s.rmssd;
        return Double.NaN;
    }

    /** HRV points {seconds before now, ms} of the snapshots since fromMs. */
    static List<double[]> hrvSince(List<Snap> hist, long fromMs, long nowMs) {
        List<double[]> out = new ArrayList<>();
        for (Snap s : hist) if (s.ms >= fromMs && !Double.isNaN(s.rmssd)) out.add(new double[] { (s.ms - nowMs) / 1000.0, s.rmssd });
        return out;
    }
}
