package com.noop.mgecg;

// FILE VERSION 0.154.0 (24 Dec 2026): (PADS) the result lines of the gel-pad runs (padLines): P wave and S dip per lead, straps, H10.
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// FILE VERSION 0.136.0 (12 Dec 2026, part L): NEW. The result card of a Bridge run (LBV1 .. LBV6, TriGo), lying on the back with three straps and the Polar H10:
//  - the six limb leads come from straps A (lead I, left upper arm) and C (lead III, on the left thigh; 13 Dec placement) ONLY, through SixLead.join of those two packets, exactly as for run L1 (II = I + III, aVR, aVL, aVF
//    worked out; the two-strap energy-centre alignment and its note are SixLead's own). SixLead and HandLeads are not changed and not copied: SixLead.join / place / matchClocks are reused as they are;
//  - strap B (V<k> minus RA, its pod taped at V<k>) is shown RAW: its own averaged beat laid at its own beat mark (no time alignment, no Wilson). The Wilson lead V<k> = B - (2 A + C) / 3 needs the clocks
//    aligned from the shared-contact noise and the 2 s fingertip press: lbscore.py does that in Termux, not the phone (the energy-centre chest alignment of SixLead / HandLeads errs 18-31 % at V1 / V2);
//  - B's beats against A's (SixLead.matchClocks: how many beats both saw, the offset of the strap clocks plus the apex difference), the clean beats and the posture verdict of every strap, the H10 line
//    (H10Control.status, part H) and the Termux line of lbscore.py.
// Review L: h10Line (copy A's note at the run's start, else the status now; no doubled "H10"), postureFromStraps (the home copy's note of every strap's check, after a restart).
// Integration fix M6 (13 Dec): TERMUX runs the newest lbscore*.py under Downloads (lbscore12.py, 'lbscore (1).py' ...; find -printf '%T@ %p', sort -nr), not find's first hit, between termux-wake-lock and termux-wake-unlock.
// Pure Java (tested off the phone). Research display, not a diagnosis.
final class LeadBridge {
    private LeadBridge() { }

    static final String NOT_WILSON = "not Wilson: lbscore.py makes the Wilson lead";
    /** The Termux line of the phone scorer (text only; the app never runs it). Integration fix M6 (13 Dec): the NEWEST lbscore*.py under Downloads (lbscore12.py; Android saves a second download of the same
     *  name as 'lbscore (1).py'; find's first hit could be an old copy), under a Termux wake lock. */
    static final String TERMUX = "termux-wake-lock; cd ~/storage/downloads; python3 -I \"$(find -L . -name 'lbscore*.py' -printf '%T@ %p\\n' | sort -nr | head -1 | cut -d' ' -f2-)\"; termux-wake-unlock";
    static final String LBSCORE_LINE = "Wilson chest lead, axis and QRS-T angle on one beat, the R2 / R4 repeat (straps and H10): lbscore.py in Termux:\n" + TERMUX;

    /** What the card shows. leads: I, II, III, aVR, aVL, aVF (from A + C) and B's raw beat (bName), on one time base with pre samples before lead I's apex (B's own beat mark when there is no limb join). */
    static final class Result {
        String run = "", site = "", bName = "";
        LeadPacket a, b, c;
        SixLead.Result limb;      // SixLead.join(A, C); null without both packets
        final Map<String, float[]> leads = new LinkedHashMap<>();
        final Map<String, String> kind = new LinkedHashMap<>();      // "measured" / "derived" / "raw"
        int pre;
        int bShared = -1, bOf; double bOffsetMs = Double.NaN, bSdMs = Double.NaN;      // B's beats against A's
        final List<String> problems = new ArrayList<>();
        boolean ok() { return limb != null && limb.ok; }
    }

    /** The panel name of B's raw beat: "V2-RA raw". */
    static String bName(String site) { return (site.isEmpty() ? "V" : site) + "-RA raw"; }

    /** The card of one Bridge run from its packets (any order; letters A, B, C). */
    static Result of(LeadPacket[] ps) {
        Result r = new Result();
        if (ps != null) for (LeadPacket p : ps) {
            if (p == null || p.letter == null) continue;
            if ("A".equals(p.letter) && r.a == null) r.a = p; else if ("B".equals(p.letter) && r.b == null) r.b = p; else if ("C".equals(p.letter) && r.c == null) r.c = p;
            if (r.run.isEmpty() && p.run != null) r.run = p.run;
        }
        r.site = TriGo.lbSite(r.run); r.bName = bName(r.site);
        final boolean pads = LeadPads.is(r.run); if (pads) { r.site = LeadPads.site(r.run); r.bName = LeadPads.rawName(r.run); }      // 0.154.0 PADS
        // was: if (r.a == null) r.problems.add("No packet from strap A (lead I, left upper arm): no limb leads.");      // 0.154.0 PADS (was)
        if (r.a == null) r.problems.add("No packet from strap A (lead I, " + (pads ? "left wrist" : "left upper arm") + "): no limb leads.");      // 0.154.0 PADS
        if (r.c == null) r.problems.add("No packet from strap C (lead III, on the left thigh): no limb leads.");
        if (r.b == null) r.problems.add("No packet from strap B (the chest at " + (r.site.isEmpty() ? "V" : r.site) + ").");
        if (r.a != null && r.c != null) {
            try { r.limb = SixLead.join(new LeadPacket[] { r.a, r.c }); } catch (RuntimeException e) { r.limb = null; r.problems.add("The limb leads could not be joined (" + e.getClass().getSimpleName() + ")."); }
            if (r.limb != null) {
                for (String n : new String[] { "I", "II", "III", "aVR", "aVL", "aVF" }) { float[] v = r.limb.leads == null ? null : r.limb.leads.get(n); if (v != null) { r.leads.put(n, v); r.kind.put(n, r.limb.kind != null && "measured".equals(r.limb.kind.get(n)) ? "measured" : "derived"); } }
                r.pre = r.limb.pre;
                if (r.limb.problems != null) r.problems.addAll(r.limb.problems);
            }
        }
        if (r.b != null) {
            double[] x = template(r.b);
            if (x == null) r.problems.add("Strap B has no usable averaged beat.");
            else {
                removeBaseline(x, r.b.pre);
                int len = r.leads.isEmpty() ? 0 : r.leads.values().iterator().next().length;
                if (len > 0) r.leads.put(r.bName, toFloat(SixLead.place(x, r.b.pre, 0.0, r.pre, len)));      // at its own beat mark: raw, not time-aligned
                else { r.leads.put(r.bName, toFloat(x)); r.pre = r.b.pre; }
                r.kind.put(r.bName, "raw");
            }
            if (r.a != null) {
                double[] ta = clean(r.a.beatS), tb = clean(r.b.beatS);
                r.bOf = Math.min(ta.length, tb.length);
                if (ta.length > 0 && tb.length > 0) {
                    double[] m = SixLead.matchClocks(ta, r.a.strapStart, tb, r.b.strapStart);
                    r.bShared = (int) m[0];
                    if (m[0] > 0) { r.bOffsetMs = m[1]; r.bSdMs = m[2]; }
                    if (r.bShared < 0.6 * r.bOf) r.problems.add("Strap B and strap A share only " + r.bShared + " of " + r.bOf + " beats: B's contact or the run's minute may differ.");
                }
            }
        }
        return r;
    }

    private static double[] template(LeadPacket p) {
        if (p.avgUv == null || p.fs != SixLead.FS || p.pre < 100 || p.avgUv.length < p.pre + 150 || p.avgUv.length > LeadPacket.MAX_SAMPLES) return null;
        double[] x = new double[p.avgUv.length];
        for (int i = 0; i < x.length; i++) { x[i] = p.avgUv[i]; if (Double.isNaN(x[i]) || Double.isInfinite(x[i])) return null; }
        return x;
    }
    /** Baseline = median of -150..-100 ms before the beat mark (as SixLead's own). */
    private static void removeBaseline(double[] x, int pre) {
        int lo = Math.max(0, pre - 75), hi = Math.min(x.length, Math.max(lo + 1, pre - 50 + 1));
        double[] w = Arrays.copyOfRange(x, lo, hi); Arrays.sort(w);
        double b = w.length == 0 ? 0 : w.length % 2 == 1 ? w[w.length / 2] : (w[w.length / 2 - 1] + w[w.length / 2]) / 2.0;
        for (int i = 0; i < x.length; i++) x[i] -= b;
    }
    private static double[] clean(double[] b) {
        if (b == null) return new double[0];
        double[] t = new double[Math.min(b.length, LeadPacket.MAX_BEATS)]; int m = 0;
        for (int i = 0; i < b.length && m < t.length; i++) if (!Double.isNaN(b[i]) && !Double.isInfinite(b[i])) t[m++] = b[i];
        t = Arrays.copyOf(t, m); Arrays.sort(t); return t;
    }
    private static float[] toFloat(double[] x) { float[] y = new float[x.length]; for (int i = 0; i < y.length; i++) y[i] = (float) x[i]; return y; }

    // ------------------------------------------------------------------ the words
    /** The posture word of a strap from its verdict state (PostureCheck) and site key: "posture passed (THIGH_L)"; state PENDING = not known here. */
    static String postureWord(int state, String site) {
        String s = site == null || site.isEmpty() ? "" : " (" + site + ")";
        if (state == PostureCheck.PENDING) return "posture not known in this copy" + s;
        return "posture " + PostureCheck.checkWord(state).replace('_', ' ') + s;
    }
    /** The same from a reading's notes (posture_check, posture_site: LeadRun); "" when the notes hold none. */
    static String postureFromNotes(Map<String, String> notes) {
        if (notes == null) return "";
        String c = notes.get("posture_check"), s = notes.get("posture_site");
        if (c == null || c.trim().isEmpty()) return "";
        return "posture " + c.trim().replace('_', ' ') + (s == null || s.trim().isEmpty() ? "" : " (" + s.trim() + ")");
    }

    /** Review L (low L4): one strap's word from the home copy's own note lead_posture_straps ("A:passed;B:failed;C:not_checked", LeadRun; ',' or ';' between entries), for when the live message
     *  is gone (an app restart); "" when the note has no entry for the strap. */
    static String postureFromStraps(String note, String letter, String site) {
        if (note == null || letter == null || letter.isEmpty()) return "";
        for (String e : note.split("[;,]")) {
            String t = e.trim(); int k = t.indexOf(':');
            if (k <= 0 || !t.substring(0, k).trim().equals(letter)) continue;
            String w = t.substring(k + 1).trim();
            if (w.isEmpty()) return "";
            return "posture " + w.replace('_', ' ') + (site == null || site.isEmpty() ? "" : " (" + site + ")");
        }
        return "";
    }
    /** Review L (lows L2, L3): the card's H10 line. atStart = copy A's note lead_h10_status (written at the run's start, LeadRun), now = H10Control.status at the card; the status's own "H10"
     *  is not doubled. "" when neither is known. */
    static String h10Line(String atStart, String now) {
        String s = atStart == null ? "" : atStart.trim(), n = now == null ? "" : now.trim();
        if (!s.isEmpty()) return "H10 at the run's start: " + bareH10(s);
        if (!n.isEmpty()) return "H10 now: " + bareH10(n);
        return "";
    }
    private static String bareH10(String s) { return s.startsWith("H10 ") ? s.substring(4) : s; }

    /** The big line: the limb ratio and axis (LeadText.headline of the A + C join), or B's site when there is no limb result. */
    static String headline(Result r) {
        if (r == null) return "";
        String h = r.limb == null ? "" : LeadText.headline(r.limb);
        return h.isEmpty() ? "" : h;
    }

    /** The lines of the card. posture: the word of each strap A, B, C (null or "" = not known); h10 = the H10 line (h10Line, or a status that starts with "H10"); tag = ScaleSetting.tag(). */
    static List<String> lines(Result r, String[] posture, String h10, String tag) {
        List<String> out = new ArrayList<>();
        if (r == null) return out;
        if (LeadPads.is(r.run)) return padLines(r, posture, h10, tag);      // 0.154.0 PADS
        String t = tag == null ? "" : tag, k = r.site.isEmpty() ? "V" : r.site;
        out.add("Limb leads from strap A (lead I, left upper arm) and strap C (lead III, on the left thigh) only: II = I + III, aVR, aVL and aVF are worked out on the phone, as for run L1.");
        if (r.limb != null && r.a != null && r.c != null) out.addAll(LeadText.resultLines(new LeadPacket[] { r.a, r.c }, r.limb));
        if (r.b != null) {
            StringBuilder sb = new StringBuilder("Strap B  ·  " + k + " minus RA, raw (" + NOT_WILSON + ")  ·  " + r.b.cleanBeats + " clean beats");
            if (r.bShared >= 0) sb.append("  ·  beats seen by A and B ").append(r.bShared).append(" of ").append(r.bOf);
            if (!Double.isNaN(r.bOffsetMs)) sb.append(String.format(Locale.UK, "  ·  clock of B against A %+.1f ms (strap clocks plus the apex difference)", r.bOffsetMs));
            out.add(sb.toString());
            if (r.b.rSign != 0 || !Double.isNaN(r.b.noiseUv)) out.add(String.format(Locale.UK, "Strap B  ·  R points %s as recorded  ·  noise %.0f uV%s", r.b.rSign > 0 ? "up" : r.b.rSign < 0 ? "down" : "neither way", r.b.noiseUv, t));
        }
        LeadPacket[] by = { r.a, r.b, r.c }; String[] L = { "A", "B", "C" }, what = { "lead I, left upper arm", k + " minus RA, chest", "lead III, on the left thigh" };
        for (int i = 0; i < 3; i++) {
            String pw = posture != null && i < posture.length && posture[i] != null && !posture[i].isEmpty() ? posture[i] : "posture not known in this copy";
            out.add("Strap " + L[i] + "  ·  " + what[i] + "  ·  " + (by[i] == null ? "no packet" : by[i].cleanBeats + " clean beats") + "  ·  " + pw);
        }
        out.add(h10 == null || h10.isEmpty() ? "H10  ·  status not known" : h10.startsWith("H10") ? h10 : "H10  ·  " + h10);      // review L: no doubled "H10"
        out.add(LBSCORE_LINE);
        return out;
    }

    // 0.154.0 PADS begin
    /** The lines of a gel-pad run: P wave and S dip of the measured leads and lead II first, then each strap, then what to do next. */
    static List<String> padLines(Result r, String[] posture, String h10, String tag) {
        List<String> out = new ArrayList<>(); String t = tag == null ? "" : tag;
        for (String n : new String[] { "I", "II", "III", r.bName }) { LeadPads.Waves w = r.leads.get(n) == null ? null : LeadPads.waves(r.leads.get(n), r.pre, r.a != null && r.a.hr > 0 ? r.a.hr : r.b != null ? r.b.hr : 0); String s = LeadPads.waveLine(n.equals(r.bName) ? n : "Lead " + n, w, t); if (!s.isEmpty()) out.add(s); }
        if (!out.isEmpty()) out.add(LeadPads.WAVE_NOTE);
        LeadPacket[] by = { r.a, r.b, r.c }; String[] what = { "lead I, left wrist", LeadPads.lead(r.run) + ", pod at " + r.site, "lead III, left thigh" };
        for (int i = 0; i < 3; i++) {
            String pw = posture != null && i < posture.length && posture[i] != null && !posture[i].isEmpty() ? posture[i] : "posture not known in this copy";
            // was: out.add("Strap " + "ABC".charAt(i) + "  \u00b7  " + what[i] + "  \u00b7  " + (by[i] == null ? "NO PACKET: open that copy and tap Send again" : by[i].cleanBeats + " clean beats" + (Double.isNaN(by[i].noiseUv) ? "" : String.format(Locale.UK, ", noise %.0f uV", by[i].noiseUv))) + "  \u00b7  " + pw);      // 0.155.0 WORDS (was)
            out.add("Strap " + "ABC".charAt(i) + "  \u00b7  " + what[i] + "  \u00b7  " + (by[i] == null ? "NO PACKET: open that copy and tap Send again" : by[i].cleanBeats + " clean beats" + (Double.isNaN(by[i].noiseUv) ? "" : String.format(Locale.UK, ", noise %.0f \u00b5V", by[i].noiseUv))) + "  \u00b7  " + pw);      // 0.155.0 WORDS
        }
        if (r.bShared >= 0) out.add("Beats seen by A and B: " + r.bShared + " of " + r.bOf + ".");
        out.add(h10 == null || h10.isEmpty() ? "H10  \u00b7  status not known" : h10.startsWith("H10") ? h10 : "H10  \u00b7  " + h10);
        return out;
    }
    // 0.154.0 PADS end
    /** The H10 status as one log token (60 characters at most). */
    static String h10Tag(String h10) { if (h10 == null || h10.isEmpty()) return "-"; String t = h10.replaceAll("[^A-Za-z0-9_.:-]", "_"); return t.length() > 60 ? t.substring(0, 60) : t; }

    /** The LEAD_BRIDGE log line (lead_link_log.txt and the app log). */
    static String log(String key, Result r, String h10) {
        if (r == null) return "LEAD_BRIDGE ok=0 key=" + key;
        SixLead.Result j = r.limb;
        return String.format(Locale.US, "LEAD_BRIDGE ok=%d key=%s site=%s a_clean=%d b_clean=%d c_clean=%d b_shared=%d b_of=%d b_off_ms=%.1f b_sd_ms=%.2f limb_matched=%d axis=%.1f rI=%.0f rII=%.0f rIII=%.0f problems=%d h10=%s",
                r.ok() ? 1 : 0, key, r.site.isEmpty() ? "-" : r.site, r.a == null ? -1 : r.a.cleanBeats, r.b == null ? -1 : r.b.cleanBeats, r.c == null ? -1 : r.c.cleanBeats, r.bShared, r.bOf, r.bOffsetMs, r.bSdMs,
                j == null ? -1 : j.matchedBeats, j == null ? Double.NaN : LeadText.axisShown(j), j == null ? Double.NaN : j.rI, j == null ? Double.NaN : j.rII, j == null ? Double.NaN : j.rIII, r.problems.size(),
                h10Tag(h10));
    }
}
