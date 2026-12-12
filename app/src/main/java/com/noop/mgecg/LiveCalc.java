package com.noop.mgecg;

// FILE VERSION 0.133.0 (12 Dec 2026): Out also carries the heart-rate zone and the mean rate of the last 10 s and of 55-65 s earlier (the live page's state line, LiveHist). Nothing else changed.
// FILE VERSION 0.132.0 (12 Dec 2026): NEW. Pure Java (no Android). The numbers and the ring of the live heart-rate screen (his pick 12 Dec 10:28: screen 4 of the
//   mock-ups, A778): six bands in the Rest-ring layout over the last 60 s, inside out HEART RATE, RHYTHM, BREATHING, HRV, SIGNAL, MOVEMENT, each band's word and live
//   number, double taps as dots on the ring. Input = the live heart-rate frames the app already gets (type 40: heart rate + 0-4 beat intervals in ms, LiveHr), the
//   newest per-second records of the history pull (LiveSecs) and the strap's double-tap events. Display only: nothing here is stored or sent.

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

final class LiveCalc {
    private LiveCalc() {}

    static final long WINDOW_MS = 60000L, KEEP_MS = 6L * 60000L, LIVE_GAP_MS = 10000L;
    static final double ODD_FRAC = 0.20;          // a beat interval that differs from the one before by more than 20 % = early or late (amber tick)
    static final double KEEP_FRAC = 0.12;         // successive differences kept for HRV: under 12 % of the interval (the app's optical rule, rev21 s34)
    static final int C_HR = 0xFF4CB4FF, C_RHY = 0xFFFF7A93, C_BR = 0xFF9B8CFF, C_HRV = 0xFF2EE0B8, C_SIG = 0xFFC9D4E2, C_MOV = 0xFFFF9F43;
    static final int C_ODD = 0xFFF2B35B, C_TAP = 0xFFFFD166, C_BALL = 0xFFFF7A93, C_OFF = 0xFF6B7890;
    static final String[] WORDS = { "HEART RATE", "RHYTHM", "BREATHING", "HRV", "SIGNAL", "MOVEMENT" };

    /** Heart-rate zone of a rate (HealthModel.zoneOfHr with the person's maximum, passed in by the screen). */
    interface Zone { int of(int hr); }

    /** One live frame: phone time it arrived, heart rate, the beat intervals it carried (ms, oldest first). */
    static final class Frame { final long ms; final int hr; final int[] rr; Frame(long ms, int hr, int[] rr) { this.ms = ms; this.hr = hr; this.rr = rr == null ? new int[0] : rr; } }

    /** One beat rebuilt from the intervals: the phone time its interval ended, the interval, and how it relates to the beat before. */
    static final class Beat {
        long endMs; int rr; boolean joined; boolean odd; boolean early;
        int hr() { return rr > 0 ? (int) Math.round(60000.0 / rr) : 0; }
    }

    // ------------------------------------------------------------------ the frame buffer (kept while the app runs, so the ring is full when the screen opens again)
    private static final Object LOCK = new Object();
    private static final ArrayDeque<Frame> frames = new ArrayDeque<>();

    static void clear() { synchronized (LOCK) { frames.clear(); } }

    /** Adds a frame; frames older than the newest held, out of range rates and repeats are ignored. True when kept. */
    static boolean add(long ms, int hr, int[] rr) {
        if (hr <= 0 || hr > 250 || ms <= 0) return false;
        int[] ok = clean(rr);
        synchronized (LOCK) {
            Frame last = frames.peekLast();
            if (last != null && ms <= last.ms) {
                if (ms < last.ms - 1500L) return false;      // an old frame
                ms = last.ms + 1L;                           // review: two frames in one BLE burst can carry the same phone millisecond; both are kept
            }
            frames.addLast(new Frame(ms, hr, ok));
            while (!frames.isEmpty() && frames.peekFirst().ms < ms - KEEP_MS) frames.pollFirst();
        }
        return true;
    }

    /** Frames from elsewhere (the stored live heart rate, LiveHr's in-memory list) merged in by time: frames at a time already held are skipped. Returns how many were added. */
    static int prefill(List<Frame> more) {
        if (more == null || more.isEmpty()) return 0;
        int n = 0;
        synchronized (LOCK) {
            java.util.TreeMap<Long, Frame> m = new java.util.TreeMap<>();
            for (Frame f : frames) m.put(f.ms, f);
            for (Frame f : more) { if (f == null || f.hr <= 0 || f.hr > 250 || m.containsKey(f.ms)) continue; m.put(f.ms, new Frame(f.ms, f.hr, clean(f.rr))); n++; }
            frames.clear();
            long newest = m.isEmpty() ? 0L : m.lastKey();
            for (Frame f : m.values()) if (f.ms >= newest - KEEP_MS) frames.addLast(f);
        }
        return n;
    }

    static List<Frame> frames(long fromMs, long toMs) {
        List<Frame> out = new ArrayList<>();
        synchronized (LOCK) { for (Frame f : frames) if (f.ms >= fromMs && f.ms <= toMs) out.add(f); }
        return out;
    }

    static Frame newest() { synchronized (LOCK) { return frames.peekLast(); } }

    private static int[] clean(int[] rr) {
        if (rr == null) return new int[0];
        int n = 0; for (int v : rr) if (v >= 250 && v <= 2500) n++;
        int[] o = new int[n]; int k = 0; for (int v : rr) if (v >= 250 && v <= 2500) o[k++] = v;
        return o;
    }

    // ------------------------------------------------------------------ beats and numbers
    /**
     * Beats rebuilt from the frames. The strap sends each interval once, in the frame of the second it ended (checked on 1,381,188 frames, LiveHr), so while
     * frames with intervals follow each other (gap at most 1.6 s) the beats are chained by their own intervals: each beat ends one interval after the one
     * before, and the chain is the true beat-to-beat timing. A frame without intervals (beats the strap did not time) breaks the chain; the next frame's last
     * interval is then put to end at the frame's arrival, and so is a chain that would end after its frame arrived or more than 2.5 s before it. Time order.
     * odd = more than 20 % off the median of up to 8 beats before it (at least 3); early = more than 20 % shorter than that median.
     */
    static List<Beat> beats(List<Frame> fr) {
        List<Beat> out = new ArrayList<>();
        long clock = 0L, prevMs = -1L; boolean chain = false;
        for (Frame f : fr) {
            if (f.rr.length == 0) { chain = false; prevMs = f.ms; continue; }
            long sum = 0; for (int v : f.rr) sum += v;
            boolean cont = chain && prevMs > 0 && f.ms - prevMs <= 1600L;
            if (cont) { long end = clock + sum; if (end > f.ms + 300L || end < f.ms - 2500L) cont = false; }
            long t = cont ? clock : f.ms - sum;
            for (int k = 0; k < f.rr.length; k++) { t += f.rr[k]; Beat b = new Beat(); b.endMs = t; b.rr = f.rr[k]; b.joined = k > 0 || cont; out.add(b); }
            clock = t; chain = true; prevMs = f.ms;
        }
        for (int i = 0; i < out.size(); i++) {
            int n = 0; int[] w = new int[8];
            for (int j = i - 1; j >= 0 && n < 8 && out.get(i).endMs - out.get(j).endMs <= 20000L; j--) w[n++] = out.get(j).rr;
            if (n < 3) continue;
            int[] c = java.util.Arrays.copyOf(w, n); java.util.Arrays.sort(c);
            double med = n % 2 == 1 ? c[n / 2] : 0.5 * (c[n / 2 - 1] + c[n / 2]);
            double ch = (out.get(i).rr - med) / med;
            out.get(i).odd = Math.abs(ch) > ODD_FRAC; out.get(i).early = ch < -ODD_FRAC;
        }
        return out;
    }

    /** RMSSD (ms) of joined successive differences kept by the 12 % rule, beats next to an early or late one left out; NaN under 10 differences. */
    static double rmssd(List<Beat> b) {
        double ss = 0; int n = 0;
        for (int i = 1; i < b.size(); i++) {
            Beat p = b.get(i - 1), q = b.get(i);
            if (!q.joined || q.odd || p.odd) continue;
            double d = q.rr - p.rr;
            if (Math.abs(d) >= KEEP_FRAC * p.rr) continue;
            ss += d * d; n++;
        }
        return n < 10 ? Double.NaN : Math.sqrt(ss / n);
    }

    static int earlyBeats(List<Beat> b) { int n = 0; for (Beat x : b) if (x.early) n++; return n; }

    /** {lowest, highest} beat rate (bpm) of the beats that are not early or late; {0, 0} when none. */
    static int[] hrRange(List<Beat> b) {
        int lo = Integer.MAX_VALUE, hi = 0;
        for (int i = 0; i < b.size(); i++) {
            Beat x = b.get(i);
            if (x.odd || (i + 1 < b.size() && b.get(i + 1).odd)) continue;
            int h = x.hr(); if (h <= 0) continue;
            lo = Math.min(lo, h); hi = Math.max(hi, h);
        }
        return hi == 0 ? new int[] { 0, 0 } : new int[] { lo, hi };
    }

    /** Share (0-100) of frames that carried at least one beat interval; -1 with no frames. */
    static int signalPct(List<Frame> fr) {
        if (fr.isEmpty()) return -1;
        int k = 0; for (Frame f : fr) if (f.rr.length > 0) k++;
        return (int) Math.round(100.0 * k / fr.size());
    }

    /**
     * Breaths per minute from the rise and fall of the beat rate with breathing (RSA), made for the pulse sensor's gappy beat times: the beat rates of joined
     * beats (neither early nor late) over the last 64 s, straight-line trend removed, a Lomb-Scargle periodogram (uneven times, no filling of gaps) from 0.10 to
     * 0.50 Hz (6-30 a minute); a peak counts when its normalised power is at least BR_POWER (9) and BR_RATIO (6) x the median of the band. Shown once two estimates a second apart agree
     * within 2 a minute, then smoothed; NaN after 8 s without a clear peak (the same shown / smoothing rules as LiveBreath.Tracker). One tracker for the screen.
     */
    static final double BR_POWER = 9.0, BR_RATIO = 6.0;      // peak rules (normalised Lomb-Scargle power, peak / band median); on simulated pulse-sensor beats: no number in 600 s without breathing swing, shown 97 % of seconds with a 3 bpm swing and 10 % untimed beats
    private static final Object BR_LOCK = new Object();
    private static double brShown = Double.NaN, brPrev = Double.NaN; private static int brMiss, brJump;
    static void resetBreath() { synchronized (BR_LOCK) { brShown = Double.NaN; brPrev = Double.NaN; brMiss = 0; brJump = 0; } }
    static double breathUpdate(List<Beat> all) {
        double e = rsaPerMin(all);
        synchronized (BR_LOCK) {
            if (Double.isNaN(e)) { brPrev = Double.NaN; if (++brMiss >= 8) { brShown = Double.NaN; brJump = 0; } return brShown; }
            brMiss = 0;
            if (Double.isNaN(brShown)) { if (!Double.isNaN(brPrev) && Math.abs(e - brPrev) <= 2.0) brShown = 0.5 * (e + brPrev); brPrev = e; return brShown; }
            if (Math.abs(e - brShown) > 5.0) { if (++brJump >= 5) { brShown = e; brJump = 0; } return brShown; }
            brJump = 0; brShown = 0.7 * brShown + 0.3 * e; brPrev = e; return brShown;
        }
    }

    /** One estimate (breaths a minute) or NaN; see breathUpdate. */
    static double rsaPerMin(List<Beat> all) {
        if (all.size() < 10) return Double.NaN;
        double[] vt = breathTimes(all);
        double tEnd = vt[vt.length - 1];
        List<double[]> p = new ArrayList<>();
        for (int i = 1; i < all.size(); i++) {
            Beat b = all.get(i);
            if (!b.joined || b.odd || all.get(i - 1).odd || vt[i] < tEnd - 64.0) continue;
            p.add(new double[] { vt[i], 60000.0 / b.rr });
        }
        int n = p.size();
        if (n < 30 || p.get(n - 1)[0] - p.get(0)[0] < 40.0) return Double.NaN;
        double st = 0, sx = 0, stt = 0, stx = 0, t0 = p.get(0)[0];
        for (double[] q : p) { double t = q[0] - t0; st += t; sx += q[1]; stt += t * t; stx += t * q[1]; }
        double den = n * stt - st * st, sl = den != 0 ? (n * stx - st * sx) / den : 0, ic = (sx - sl * st) / n;
        double[] t = new double[n], x = new double[n]; double var = 0;
        for (int i = 0; i < n; i++) { t[i] = p.get(i)[0] - t0; x[i] = p.get(i)[1] - (ic + sl * t[i]); var += x[i] * x[i]; }
        var /= Math.max(1, n - 1);
        if (!(var > 1e-6)) return Double.NaN;
        List<Double> pw = new ArrayList<>(); double best = 0, bestF = Double.NaN;
        for (double f = 0.10; f <= 0.5001; f += 0.0025) {
            double w = 2 * Math.PI * f, s2 = 0, c2 = 0;
            for (int i = 0; i < n; i++) { s2 += Math.sin(2 * w * t[i]); c2 += Math.cos(2 * w * t[i]); }
            double tau = Math.atan2(s2, c2) / (2 * w), yc = 0, ys = 0, cc = 0, ss = 0;
            for (int i = 0; i < n; i++) { double a = w * (t[i] - tau), c = Math.cos(a), s = Math.sin(a); yc += x[i] * c; ys += x[i] * s; cc += c * c; ss += s * s; }
            double pwr = 0.5 * ((cc > 0 ? yc * yc / cc : 0) + (ss > 0 ? ys * ys / ss : 0)) / var;
            pw.add(pwr);
            if (pwr > best) { best = pwr; bestF = f; }
        }
        Collections.sort(pw);
        double med = pw.get(pw.size() / 2);
        if (!(best >= BR_POWER) || best < BR_RATIO * med) return Double.NaN;
        return bestF * 60.0;
    }

    /** Beat times for the breathing estimate: inside a chain each beat is one interval after the one before (the true timing); where the chain breaks (beats the strap did
     *  not time) the gap is snapped to a whole number of median intervals, so the restart's rough anchoring (up to one interval) does not jitter the series.
     *  Beats across a break are not joined, so rsaPerMin leaves their interval out. */
    static double[] breathTimes(List<Beat> all) {
        double[] t = new double[all.size()]; int n = 0;
        if (all.isEmpty()) return t;
        int[] rr = new int[all.size()]; for (int i = 0; i < rr.length; i++) rr[i] = all.get(i).rr;
        java.util.Arrays.sort(rr);
        double med = rr[rr.length / 2] / 1000.0, vt = 0; long prevEnd = 0L;
        for (int i = 0; i < all.size(); i++) {
            Beat b = all.get(i);
            if (i == 0) vt = b.endMs / 1000.0;
            else if (b.joined) vt += b.rr / 1000.0;
            else { double gap = (b.endMs - b.rr - prevEnd) / 1000.0; vt += Math.max(0, Math.round(gap / med)) * med + b.rr / 1000.0; }
            t[n++] = vt; prevEnd = b.endMs;
        }
        return t;
    }

    /** Breathing in for each beat: the beat rate (3-beat average) rising against the beat before. Same length as b. */
    static boolean[] breathingIn(List<Beat> b) {
        boolean[] in = new boolean[b.size()];
        double prev = Double.NaN;
        for (int i = 0; i < b.size(); i++) {
            double s = 0; int k = 0;
            for (int j = Math.max(0, i - 1); j <= Math.min(b.size() - 1, i + 1); j++) { if (j != i && (b.get(j).odd || (j > i ? !b.get(j).joined : !b.get(i).joined))) continue; s += 60000.0 / b.get(j).rr; k++; }
            double v = s / Math.max(1, k);
            in[i] = !Double.isNaN(prev) && b.get(i).joined && v > prev;
            prev = v;
        }
        return in;
    }

    // ------------------------------------------------------------------ the ring
    /** What the screen shows: the ring model, the six band words and numbers, and the values for the header and the ball. */
    static final class Out {
        LaneRingLayout.Model m;
        String[] words = WORDS.clone(), vals = new String[WORDS.length];
        boolean live; long lastFrameMs, lastBeatMs; int hr; int rrNow; int lo, hi, early, sigPct = -1; double rmssd = Double.NaN, br = Double.NaN; String move = "—";
        int zone = -1; double hrNow10 = Double.NaN, hrAgo = Double.NaN;      // 0.133.0: zone of hr (-1 unknown); mean rate of the frames in the last 10 s and of those 55-65 s before now (NaN when either has none)
    }

    static String hm(long ms, TimeZone tz) {
        java.util.Calendar c = java.util.Calendar.getInstance(tz == null ? TimeZone.getDefault() : tz, Locale.UK); c.setTimeInMillis(ms);
        return String.format(Locale.UK, "%02d:%02d", c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE));
    }

    /**
     * The model of the last 60 s at nowMs. fr = frames from nowMs - 70 s; secs = per-second records (strap seconds); tapsMs = double taps (phone or strap ms);
     * offWrist = the newest wrist event says off. When no frame came for 10 s the ball greys and says so; the bands keep what came before.
     */
    static Out build(long nowMs, List<Frame> fr, List<LiveSecs.Sec> secs, long[] tapsMs, boolean offWrist, Zone zone, TimeZone tz) {
        Out o = new Out();
        LaneRingLayout.Model m = new LaneRingLayout.Model(); o.m = m;
        double w = WINDOW_MS / 1000.0; long w0 = nowMs - WINDOW_MS;
        m.name = "Live heart rate"; m.a0 = 0; m.a1 = w; m.clock = false; m.steps = false; m.unitSteps = new int[] { 1 }; m.tz = tz == null ? TimeZone.getDefault() : tz;
        m.t0 = "60 s ago"; m.t1 = "now";
        for (int k = 1; k < 6; k++) m.ticks.add(new LaneRingLayout.Tk(10 * k, (60 - 10 * k) + " s", k));
        m.lanes = new LaneRingLayout.Lane[] { new LaneRingLayout.Lane("Heart rate", "H", C_HR), new LaneRingLayout.Lane("Rhythm", "R", C_RHY), new LaneRingLayout.Lane("Breathing", "B", C_BR),
                new LaneRingLayout.Lane("HRV", "V", C_HRV), new LaneRingLayout.Lane("Signal", "S", C_SIG), new LaneRingLayout.Lane("Movement", "M", C_MOV) };
        m.page = true; m.words = true;
        Frame last = fr.isEmpty() ? null : fr.get(fr.size() - 1);
        o.lastFrameMs = last == null ? 0L : last.ms;
        o.live = last != null && nowMs - last.ms <= LIVE_GAP_MS;
        List<Frame> win = new ArrayList<>(); for (Frame f : fr) if (f.ms > w0 && f.ms <= nowMs) win.add(f);
        List<Beat> all = beats(fr), bw = new ArrayList<>();
        for (Beat b : all) if (b.endMs > w0 && b.endMs <= nowMs) bw.add(b);
        int[] rg = hrRange(bw); o.lo = rg[0]; o.hi = rg[1];
        int flo = Integer.MAX_VALUE, fhi = 0; for (Frame f : win) { flo = Math.min(flo, f.hr); fhi = Math.max(fhi, f.hr); }
        // lane 0 HEART RATE: one block per frame second, its zone colour, brighter = faster within the minute
        for (int i = 0; i < win.size(); i++) {
            Frame f = win.get(i);
            double s = Math.max(0, (f.ms - 1000L - w0) / 1000.0), e = Math.min(w, (f.ms - w0) / 1000.0);
            if (e <= s) continue;
            float a = fhi > flo ? (float) (0.30 + 0.62 * (f.hr - flo) / (double) (fhi - flo)) : 0.75f;
            if (i == win.size() - 1 && o.live) a = 0.98f;
            m.blocks.add(new LaneRingLayout.Blk(s, e, 0, true, a, zone == null ? C_HR : zoneCol(zone.of(f.hr)), 1f));
        }
        // lane 4 SIGNAL: bright = the frame carried its beat time(s), dark = heart rate only
        for (Frame f : win) {
            double s = Math.max(0, (f.ms - 1000L - w0) / 1000.0), e = Math.min(w, (f.ms - w0) / 1000.0);
            if (e > s) m.blocks.add(new LaneRingLayout.Blk(s, e, 4, true, f.rr.length > 0 ? 0.85f : 0.10f, 0, 1f));
        }
        // lanes 1-3 from the beats
        boolean[] bin = breathingIn(all);
        int newest = -1; for (int i = 0; i < all.size(); i++) if (all.get(i).endMs > w0 && all.get(i).endMs <= nowMs) newest = i;
        for (int i = 0; i < all.size(); i++) {
            Beat b = all.get(i);
            if (b.endMs <= w0 || b.endMs > nowMs) continue;
            double e = (b.endMs - w0) / 1000.0, s = Math.max(0, e - b.rr / 1000.0);
            boolean nw = i == newest && o.live && nowMs - b.endMs < 1500L;
            m.blocks.add(new LaneRingLayout.Blk(Math.max(0, e - 0.16), Math.min(w, e), 1, true, nw ? 1f : Float.NaN, b.odd ? C_ODD : nw ? 0xFFFFFFFF : 0, b.odd ? 1.25f : 1f));
            if (e > s) m.blocks.add(new LaneRingLayout.Blk(s, Math.min(w, e), 2, true, bin[i] ? 0.92f : 0.20f, 0, 1f));
            if (b.joined && i > 0 && e > s) {
                float da = (float) Math.max(0.12, Math.min(1.0, Math.abs(b.rr - all.get(i - 1).rr) / 70.0));
                if (!b.odd) m.blocks.add(new LaneRingLayout.Blk(s, Math.min(w, e), 3, true, da, 0, 1f));
            }
        }
        // lane 5 MOVEMENT: one block per stored second, brighter = more movement (the strap's largest acceleration step, 0.35 g = full)
        double mx = Double.NaN; long newestSec = 0;
        if (secs != null) for (LiveSecs.Sec q : secs) {
            long ems = q.ts * 1000L; double e = Math.min(w, (ems - w0) / 1000.0), s = Math.max(0, e - 1.0);
            if (e <= 0 || e <= s || Double.isNaN(q.accelG)) continue;
            m.blocks.add(new LaneRingLayout.Blk(s, e, 5, true, (float) Math.max(0.10, Math.min(1.0, q.accelG / 0.35)), 0, 1f));
            newestSec = Math.max(newestSec, q.ts);
        }
        if (secs != null) for (LiveSecs.Sec q : secs) if (q.ts >= newestSec - 10 && !Double.isNaN(q.accelG)) mx = Double.isNaN(mx) ? q.accelG : Math.max(mx, q.accelG);
        o.move = Double.isNaN(mx) ? "—" : mx > 0.10 ? "MOVING" : "STILL";
        // taps
        if (tapsMs != null) for (long t : tapsMs) if (t > w0 && t <= nowMs) m.dots.add(new LaneRingLayout.Dot((t - w0) / 1000.0, C_TAP, "tap"));
        // numbers
        o.early = earlyBeats(bw); o.rmssd = rmssd(bw); o.sigPct = signalPct(win);
        if (o.live) o.br = breathUpdate(all); else resetBreath();      // review: no old number after a gap or on reopen
        o.hr = last == null ? 0 : last.hr;
        if (o.live && zone != null && o.hr > 0) o.zone = zone.of(o.hr);
        if (o.live) {
            double s1 = 0, s2 = 0; int n1 = 0, n2 = 0;
            for (Frame f : fr) { long age = nowMs - f.ms; if (age >= 0L && age <= 10000L) { s1 += f.hr; n1++; } else if (age >= 55000L && age <= 65000L) { s2 += f.hr; n2++; } }
            if (n1 > 0 && n2 > 0) { o.hrNow10 = s1 / n1; o.hrAgo = s2 / n2; }
        }
        Beat lb = all.isEmpty() ? null : all.get(all.size() - 1);
        o.rrNow = lb != null && nowMs - lb.endMs < 5000L ? lb.rr : o.hr > 0 ? (int) Math.round(60000.0 / o.hr) : 0;
        o.lastBeatMs = lb == null ? 0L : lb.endMs;
        if (o.live) {
            o.vals[0] = o.hi > 0 ? o.lo + "–" + o.hi + " BPM" : fhi > 0 ? flo + "–" + fhi + " BPM" : "—";
            o.vals[1] = bw.size() < 3 ? "—" : o.early == 0 ? "REGULAR" : o.early + (o.early == 1 ? " EARLY BEAT" : " EARLY BEATS");
            o.vals[2] = Double.isNaN(o.br) ? "—" : Math.round(o.br) + " /MIN";
            o.vals[3] = Double.isNaN(o.rmssd) ? "—" : Math.round(o.rmssd) + " MS";
            o.vals[4] = o.sigPct < 0 ? "—" : "BEATS " + o.sigPct + " %";
            o.vals[5] = o.move;
            m.big = String.valueOf(o.hr); m.label = "HEART RATE"; m.sub = "bpm · live"; m.col = C_BALL; m.frac = 0.85f;
        } else {
            String since = o.lastFrameMs > 0 ? hm(o.lastFrameMs, m.tz) : "";
            for (int k = 0; k < o.vals.length; k++) o.vals[k] = "—";
            o.vals[4] = o.lastFrameMs > 0 ? "STOPPED " + since : "—";
            m.big = "—"; m.label = offWrist ? "OFF WRIST" : "NO LIVE BEATS"; m.sub = o.lastFrameMs > 0 ? "since " + since : "waiting for the strap"; m.col = C_OFF; m.frac = 0.35f;
        }
        m.desc = o.live ? "Live heart rate " + o.hr + " beats per minute; " + (Double.isNaN(o.rmssd) ? "" : "HRV " + Math.round(o.rmssd) + " ms; ") + (Double.isNaN(o.br) ? "" : "breathing " + Math.round(o.br) + " a minute; ") + (o.sigPct >= 0 ? o.sigPct + " % of beats timed" : "")
                : "No live heart rate" + (o.lastFrameMs > 0 ? " since " + hm(o.lastFrameMs, m.tz) : "");
        return o;
    }

    /** HeartGraph.ZONE_COL (copied: HeartGraph is an Android class; LiveCalcTest checks the two stay equal). */
    static final int[] ZONE_COL = { 0xFF6A73F2, 0xFF4CB4FF, 0xFF2EE0B8, 0xFFF2B35B, 0xFFFF6B6B };
    static int zoneCol(int z) { return ZONE_COL[Math.max(0, Math.min(ZONE_COL.length - 1, z))]; }

    /** The strap's own step counter since today's first stored record (R18 u16 @57): a wrap past 65535 is undone when the result is a plausible day (45,000 or fewer), else -1 (a restart of the counter). */
    static int stepsToday(int now, int base) { int d = now - base; if (d >= 0) return d; int w = d + 65536; return w <= 45000 ? w : -1; }      // a wrap gives a day's count (his biggest day 24,831); a counter restart gives -1 (no number)

    // ------------------------------------------------------------------ the pulse
    /** Scale of the ball at a share ph (0..1) of a beat: up 5.5 % by 12 % of the beat, then back (time constant 16 % of the beat). 1 outside the beat. */
    static float pulseScale(double ph) {
        if (!(ph >= 0) || ph >= 1) return 1f;
        double env = ph < 0.12 ? ph / 0.12 : Math.exp(-(ph - 0.12) / 0.16);
        return (float) (1.0 + 0.055 * env);
    }

    /** When the next pulse is due: one beat interval after the last beat; a clock that fell more than two beats behind restarts at now. */
    static long nextPulse(long lastPulseMs, long nowMs, int rrMs) {
        int rr = Math.max(300, Math.min(2000, rrMs));
        long nx = lastPulseMs + rr;
        return nx < nowMs - 2L * rr ? nowMs : nx;
    }
}
