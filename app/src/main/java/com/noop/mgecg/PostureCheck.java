package com.noop.mgecg;

import java.util.Arrays;
import java.util.Locale;

// FILE VERSION 0.136.0 (12 Dec 2026, part L): two site keys for the Bridge runs LBV1 .. LBV6 (lying on the back): UARM_L (strap A on the left upper arm: stillness only, the wrist's limits) and THIGH_L (strap C,
//   13 Dec: pod skin side DOWN, taped on the bare front of the left thigh: stillness with the ankle's limits and FLATNESS EITHER WAY UP: min(angle to (0, 0, +1), angle to (0, 0, -1)) at most THIGH_TILT_MAX). Review L (H1): the strap
//   frame is INFERRED, not calibrated, and Ame's held ankle reads (+z) fit both 'outer face up' and 'pod on the outer ankle, facing down', so the sign is not known; a pod lying the wrong way up (outer face on the
//   skin) has no ECG contact, which the contact check and the clean-beat count already catch, so the gate needs only flatness (on its edge = about 90 degrees = TILT). The chest pod of B stays OTHER. Every
//   older key, threshold, word and verdict is unchanged.
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): NEW. The posture check of a lead run, ported from the POSTURE agent's posture_check.txt (7 Dec 2026; thresholds from Ame's 7 held runs, 19 strap pulls).
// One vector a second per strap: the per-axis MEAN of the second's 100 R21 accelerometer samples (= the strap's R18 gravity, in g) and the second's step (the largest | |a_k| - |a_(k-1)| |), both from
// LiveMotion, i.e. from the IMU frames the reading already receives (they come about 16 s after the ECG starts, when the IMU is on for the buzz guard as in every reading). NO command is sent for it.
// So the check runs INSIDE the run, on seconds 16 to 26 after the shared start (POSTURE's fallback path 2): each copy checks its own strap, writes the verdict to its reading notes and sends it to the home
// copy with its live contact (LEAD_LIVE). Strap frame (INFERRED by POSTURE): z = out of the pod face (+1 g with the pod up); x, y in the pod plane (not settled: CALIBRATE is not built).
// Gates: stillness on every strap (direction wobble, step p90); ankle tilt from +z (only an ankle strap of a run sat with the left ankle across the right knee: the pods up); no orientation gate on a wrist
// (a limb's roll does not change its potential). Soft (shown, never blocking): against the strap's saved reference of the same run (the first run that passed saves it), two straps on one ankle.
// Pure Java (tested off the phone, with POSTURE's self-test values).
final class PostureCheck {
    private PostureCheck() { }

    static final int WIN_S = 10, MIN_VALID = 8, HOLD_S = 5;
    static final double G_MIN = 0.90, G_MAX = 1.10;
    static final double ANKLE_TILT_MAX = 25, ANKLE_WOBBLE_MAX = 3.0, WRIST_WOBBLE_MAX = 6.0, ANKLE_STEP_P90_MAX = 0.030, WRIST_STEP_P90_MAX = 0.060;
    static final double SAME_ANKLE_MAX = 40, REF_ANKLE_MAX = 15, REF_WRIST_MAX = 30;
    /** The window inside the run: seconds after the shared start. */
    static final long FROM_MS = 16000L, TO_MS = 26000L, LATE_MS = 30000L;
    static final int OK = 0, NO_DATA = 1, MOVING = 2, TILT = 3, OFF_REF = 4, SAME_ANKLE = 5, PENDING = -1;
    static final String ANKLE_L = "ANKLE_L", WRIST_L = "WRIST_L", WRIST_R = "WRIST_R", OTHER = "OTHER";
    /** 0.136.0: the Bridge runs (lying on the back): A on the left upper arm (stillness only), C taped on top of the left thigh, pod skin side down (13 Dec; stillness and flatness either way up). */
    static final String UARM_L = "UARM_L", THIGH_L = "THIGH_L";
    static final double THIGH_TILT_MAX = 25;

    /** One second of one strap. ok = a gravity value arrived for that second. */
    static final class Sec { double gx, gy, gz, stepG; boolean ok; Sec(double x, double y, double z, double st) { gx = x; gy = y; gz = z; stepG = st; ok = true; } Sec() { } }
    /** The verdict of one strap. */
    static final class Verdict { String strap = "", site = "", msg = ""; int state = NO_DATA, n; double tilt = Double.NaN, wobble = Double.NaN, stepP90 = Double.NaN, refDeg = Double.NaN; double[] g; }

    static double angDeg(double[] u, double[] v) {
        if (u == null || v == null) return Double.NaN;
        double nu = Math.sqrt(u[0] * u[0] + u[1] * u[1] + u[2] * u[2]), nv = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (!(nu > 0) || !(nv > 0)) return Double.NaN;
        double c = (u[0] * v[0] + u[1] * v[1] + u[2] * v[2]) / (nu * nv);
        return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, c))));
    }
    static double pct(double[] x, int n, double q) { if (n <= 0) return Double.NaN; double[] c = Arrays.copyOf(x, n); Arrays.sort(c); return c[(int) Math.floor(q / 100.0 * (n - 1))]; }

    /** The site of a strap for the check: ANKLE_L for an ankle strap of a run sat with the left ankle across the right knee (the pods up), WRIST_L / WRIST_R for a wrist strap, OTHER (stillness
     *  only, with the wrist's limits) for the legs-crossed ankles of L10 and the hand-held chest pods of L6 / L12. "" = not a strap of the run. */
    static String siteOf(String run, String letter) {
        LeadPlace.Plan p = LeadPlace.of(run); LeadPlace.Strap s = p.get(letter);
        if (s == null) return "";
        if (s.site == LeadPlace.LA && p.posture == LeadPlace.KNEE) return ANKLE_L;
        if (s.site == LeadPlace.LW) return WRIST_L;
        if (s.site == LeadPlace.RW) return WRIST_R;
        if (s.site == LeadPlace.LUA) return UARM_L;      // 0.136.0
        if (s.site == LeadPlace.LTH) return THIGH_L;
        return OTHER;
    }

    /** posture_check.txt's check(), as written there, with the strap's words for the page and the voice. last = the window's seconds; ref = the saved reference (null = none). */
    static Verdict check(String strap, String site, Sec[] last, double[] ref) {
        Verdict v = new Verdict(); v.strap = strap; v.site = site;
        double sx = 0, sy = 0, sz = 0; int n = 0; double[] steps = new double[last == null ? 0 : last.length];
        if (last != null) for (Sec s : last) {
            if (s == null || !s.ok) continue;
            double m = Math.sqrt(s.gx * s.gx + s.gy * s.gy + s.gz * s.gz);
            if (m < G_MIN || m > G_MAX) continue;
            sx += s.gx / m; sy += s.gy / m; sz += s.gz / m; steps[n++] = s.stepG;
        }
        v.n = n;
        if (n < MIN_VALID) { v.state = NO_DATA; v.msg = msgFor(strap, site, NO_DATA, Double.NaN, Double.NaN); return v; }
        double[] mean = { sx / n, sy / n, sz / n }; v.g = mean;
        double wob = 0;
        for (Sec s : last) if (s != null && s.ok) { double a = angDeg(new double[] { s.gx, s.gy, s.gz }, mean); if (a == a) wob = Math.max(wob, a); }
        boolean ankle = ANKLE_L.equals(site), thigh = THIGH_L.equals(site);      // 0.136.0: thigh = the ankle's limits; review L (H1): its tilt = flatness either way up
        v.wobble = wob; v.stepP90 = pct(steps, n, 90); v.tilt = thigh ? Math.min(angDeg(mean, new double[] { 0, 0, 1 }), angDeg(mean, new double[] { 0, 0, -1 })) : angDeg(mean, new double[] { 0, 0, 1 });      // review L (H1): THIGH_L = flat either way up (the frame's sign is INFERRED)
        boolean still = ankle || thigh;
        if (wob > (still ? ANKLE_WOBBLE_MAX : WRIST_WOBBLE_MAX) || v.stepP90 > (still ? ANKLE_STEP_P90_MAX : WRIST_STEP_P90_MAX)) {
            v.state = MOVING; v.msg = msgFor(strap, site, MOVING, v.tilt, Double.NaN); return v;
        }
        if ((ankle && v.tilt > ANKLE_TILT_MAX) || (thigh && v.tilt > THIGH_TILT_MAX)) {
            v.state = TILT; v.msg = msgFor(strap, site, TILT, v.tilt, Double.NaN); return v;
        }
        v.refDeg = ref == null ? Double.NaN : angDeg(mean, ref);
        if (ref != null && v.refDeg > (still ? REF_ANKLE_MAX : REF_WRIST_MAX)) { v.state = OFF_REF; v.msg = msgFor(strap, site, OFF_REF, v.tilt, v.refDeg); return v; }
        v.state = OK; v.msg = "OK"; return v;
    }

    /** The words of a state (the page, the voice, the notes' log): one place, so copy A words another copy's verdict the same way. */
    static String msgFor(String strap, String site, int state, double tilt, double refDeg) {
        boolean ankle = ANKLE_L.equals(site), wrist = WRIST_L.equals(site) || WRIST_R.equals(site);
        boolean thigh = THIGH_L.equals(site), uarm = UARM_L.equals(site);      // 0.136.0
        switch (state) {
            case OK: return ankle && tilt == tilt ? String.format(Locale.UK, "still, shin level (tilt %.0f°)", tilt) : thigh && tilt == tilt ? String.format(Locale.UK, "still, pod flat on the thigh (tilt %.0f°)", tilt) : "still";
            case NO_DATA: return "Strap " + strap + ": no motion data, posture not checked";
            case MOVING: return ankle ? "Ankle strap " + strap + " moves: keep the left leg still" : wrist ? "Wrist strap " + strap + " moves: rest the forearm on the cloth and keep it still"
                    : thigh ? "Thigh strap " + strap + " moves: let the left leg rest still on the bed" : uarm ? "Upper-arm strap " + strap + " moves: rest the drawn-in left arm on the cloth and keep it still" : "Strap " + strap + " moves: keep it still";
            case TILT: if (thigh) return String.format(Locale.UK, "Thigh strap %s is tilted (%.0f°): pod skin side down, taped flat on the front of the thigh, clasp up", strap, tilt);      // 13 Dec placement
                return String.format(Locale.UK, "Ankle strap %s is tilted (%.0f°): rest the shin level across the right knee, strap face up", strap, tilt);
            case OFF_REF: return refDeg == refDeg ? String.format(Locale.UK, "Strap %s is not as in your saved posture (%.0f° off)", strap, refDeg) : "Strap " + strap + " is not as in your saved posture";
            case SAME_ANKLE: return "Straps B and C do not lie the same way on the ankle";
            default: return "checked at seconds 16 to 26 of the run";
        }
    }

    /** Two straps on the same ankle (L2, L7, L9): soft, after both are OK. */
    static boolean sameAnkle(Verdict b, Verdict c) { double a = angDeg(b == null ? null : b.g, c == null ? null : c.g); return !(a > SAME_ANKLE_MAX); }

    /** posture_check.txt's overall(): every strap without a hard state for HOLD_S calls in a row. Kept for a later check before the start; the page does not gate on it (no IMU before the start). */
    static String overall(Verdict[] v, int[] streak) {
        boolean hard = true;
        for (Verdict x : v) if (x == null || x.state == NO_DATA || x.state == MOVING || x.state == TILT) hard = false;
        streak[0] = hard ? streak[0] + 1 : 0;
        return streak[0] >= HOLD_S ? "READY" : "WAIT";
    }

    static boolean hard(int state) { return state == NO_DATA || state == MOVING || state == TILT; }
    static String stateName(int s) { switch (s) { case OK: return "ok"; case NO_DATA: return "no_data"; case MOVING: return "moving"; case TILT: return "tilt"; case OFF_REF: return "off_ref"; case SAME_ANKLE: return "same_ankle"; default: return "pending"; } }
    /** passed | failed | not_checked: the run's mark in the reading notes. */
    static String checkWord(int s) { return s == NO_DATA || s == PENDING ? "not_checked" : s == MOVING || s == TILT ? "failed" : "passed"; }

    /** "0.031,0.139,0.986" (3 decimals); "none". */
    static String note(double[] g) { return g == null ? "none" : String.format(Locale.US, "%.3f,%.3f,%.3f", g[0], g[1], g[2]); }
    static double[] parse(String s) {
        if (s == null) return null; String[] p = s.split(","); if (p.length != 3) return null;
        try { double[] g = { Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]) }; double n = Math.sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]); return n > 0.3 && n < 2.0 ? g : null; } catch (NumberFormatException e) { return null; }
    }

    // ------------------------------------------------------------------ the window of one run in one copy
    /** Collects the seconds 16 to 26 of a run (one Sec per new IMU frame) and gives the verdict once. Pure. */
    static final class Window {
        final Sec[] secs = new Sec[WIN_S]; int n; boolean done; Verdict verdict; final StringBuilder perSec = new StringBuilder();
        /** el = ms since the shared start; frame = a new frame's { gx, gy, gz, step } (null = no new frame this tick). Returns the verdict on the tick it is made, else null. */
        Verdict tick(long el, double[] frame, String strap, String site, double[] ref) {
            if (done || site.isEmpty()) return null;
            if (frame != null && el >= FROM_MS && el <= TO_MS && n < WIN_S) {
                secs[n++] = new Sec(frame[0], frame[1], frame[2], frame[3]);
                perSec.append(perSec.length() == 0 ? "" : ";").append(String.format(Locale.US, "%.0f:%.3f,%.3f,%.3f", el / 1000.0, frame[0], frame[1], frame[2]));
            }
            if (n >= WIN_S || el > TO_MS + 1000L) { done = true; verdict = check(strap, site, Arrays.copyOf(secs, n), ref); return verdict; }
            return null;
        }
    }
}
