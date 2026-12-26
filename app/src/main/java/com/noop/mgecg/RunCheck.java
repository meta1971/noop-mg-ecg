package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (RUNCHECK) the pure part of the run-to-run check: one record per lead run started in copy A (run, shared start, tag, H10, missing straps, each strap's 10-second mean
//   gravity vector and tilt from the posture check at seconds 16 to 26), its text form, and the one line that sets a run beside the one before it. No Android classes; tested off the phone (Runs151Test).
//   The angle is between two gravity vectors: a turn about the vertical (a wrist turned flat on the table) is not seen.

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class RunCheck {
    private RunCheck() { }

    static final int KEEP = 60;
    /** The strap turn is compared, and a repeat offered, only against a run of the last 3 hours. */
    static final long NEAR_MS = 3L * 3600000L;

    static final class Rec {
        String run = "", tag = "", missing = "", step = ""; long triAt; int h10 = -1;      // h10: 1 recording at the check, 0 not, -1 not known
        final Map<String, double[]> g = new LinkedHashMap<>(); final Map<String, Double> tilt = new LinkedHashMap<>();
        String key() { return run + "|" + triAt; }
        String site(String l) { String s = PostureCheck.siteOf(run, l); return PostureCheck.ANKLE_L.equals(s) && RunsToDo.rightAnkle(tag) ? "ANKLE_R" : s; }
    }

    private static String clean(String s) { return s == null ? "" : s.replaceAll("[;\\n=|]", " ").trim(); }

    static String encode(Rec r) {
        StringBuilder sb = new StringBuilder();
        sb.append(r.triAt).append(';').append(clean(r.run)).append(';').append(clean(r.tag)).append(';').append(clean(r.step)).append(';').append(r.h10).append(';').append(clean(r.missing));
        for (Map.Entry<String, double[]> e : r.g.entrySet()) { Double t = r.tilt.get(e.getKey()); sb.append(';').append(e.getKey()).append('=').append(PostureCheck.note(e.getValue())).append(',').append(t == null || t.isNaN() ? "-" : String.format(Locale.US, "%.1f", t)); }
        return sb.toString();
    }

    static Rec decode(String line) {
        try {
            String[] p = line.split(";", -1); if (p.length < 6) return null;
            Rec r = new Rec(); r.triAt = Long.parseLong(p[0].trim()); r.run = p[1]; r.tag = p[2]; r.step = p[3]; r.h10 = Integer.parseInt(p[4].trim()); r.missing = p[5];
            if (r.triAt <= 0L || !TriGo.isRun(r.run)) return null;
            for (int i = 6; i < p.length; i++) {
                int k = p[i].indexOf('='), c = p[i].lastIndexOf(','); if (k != 1 || c < k) continue;
                double[] g = PostureCheck.parse(p[i].substring(2, c)); if (g == null) continue;
                String l = p[i].substring(0, 1), t = p[i].substring(c + 1); r.g.put(l, g); r.tilt.put(l, "-".equals(t) ? Double.NaN : Double.parseDouble(t));
            }
            return r;
        } catch (Throwable e) { return null; }
    }

    static List<Rec> decodeAll(String text) { List<Rec> l = new ArrayList<>(); if (text != null) for (String s : text.split("\n")) { Rec r = decode(s); if (r != null) l.add(r); } return l; }

    /** The stored text with r added (a record of the same run is replaced), the newest KEEP kept, oldest first. */
    static String add(String text, Rec r) {
        List<Rec> l = decodeAll(text), o = new ArrayList<>(); for (Rec x : l) if (!x.key().equals(r.key())) o.add(x);
        o.add(r); StringBuilder sb = new StringBuilder();
        for (int i = 0; i < o.size() - 1 && o.size() > KEEP; ) if (o.get(i).tag.isEmpty()) o.remove(i); else i++;      // plain runs go first (never the one just added): a tag must outlive his 20 newest runs of the code
        for (int i = Math.max(0, o.size() - KEEP); i < o.size(); i++) sb.append(sb.length() == 0 ? "" : "\n").append(encode(o.get(i)));
        return sb.toString();
    }

    /** The packets of plain runs only: a run with a tag (right ankle, breath-hold) is no ordinary repeat and never counts in 'your earlier runs' or his band. */
    static List<LeadPacket> plain(List<LeadPacket> all, List<Rec> recs) {
        List<LeadPacket> o = new ArrayList<>(); if (all == null) return o;
        for (LeadPacket p : all) { Rec r = p == null ? null : find(recs, p.key()); if (p != null && (r == null || r.tag.isEmpty())) o.add(p); }
        return o;
    }

    static Rec find(List<Rec> l, String key) { for (Rec r : l) if (r.key().equals(key)) return r; return null; }
    /** The newest run that started before triAt. */
    static Rec before(List<Rec> l, long triAt) { Rec b = null; for (Rec r : l) if (r.triAt < triAt && (b == null || r.triAt > b.triAt)) b = r; return b; }
    /** The newest start of a run made with this step id (0 = none). */
    static long lastStep(List<Rec> l, String step) { long t = 0L; for (Rec r : l) if (r.step.equals(step)) t = Math.max(t, r.triAt); return t; }

    static String ago(long ms) {
        long m = Math.max(0L, ms) / 60000L;
        if (m < 120L) return m + " min";
        if (m < 48L * 60L) return (m / 60L) + " h";
        return (m / 1440L) + " days";
    }
    static String name(Rec r) { return r.run + (r.tag.isEmpty() ? "" : " (" + r.tag + ")"); }

    /** Before the start: "Last run: L1, 12 min ago." */
    static String beforeLine(Rec prev, long now) { return prev == null ? "" : "Last run: " + name(prev) + ", " + ago(now - prev.triAt) + " ago."; }

    /** The turn of strap l between two runs in degrees; NaN when one of them has no vector or the strap sat on another part of the body. */
    static double turn(Rec a, Rec b, String l) {
        if (a == null || b == null || !a.site(l).equals(b.site(l))) return Double.NaN;
        return PostureCheck.angDeg(a.g.get(l), b.g.get(l));
    }
    private static String part(String site) {
        return PostureCheck.WRIST_L.equals(site) ? "wrist" : PostureCheck.WRIST_R.equals(site) ? "right wrist" : PostureCheck.ANKLE_L.equals(site) ? "ankle" : "ANKLE_R".equals(site) ? "right ankle" : PostureCheck.THIGH_L.equals(site) ? "thigh strap" : PostureCheck.UARM_L.equals(site) ? "upper arm" : "strap";
    }
    /** "wrist 3 degrees, ankle 12 degrees"; "" when nothing can be compared. */
    static String turns(Rec prev, Rec cur) {
        StringBuilder sb = new StringBuilder();
        for (String l : TriGo.LETTERS) { double d = turn(prev, cur, l); if (!Double.isNaN(d)) sb.append(sb.length() == 0 ? "" : ", ").append(part(cur.site(l))).append("strap".equals(part(cur.site(l))) ? " " + l : "").append(' ').append(Math.round(d)).append(" degrees"); }
        return sb.toString();
    }

    /** After the check: the one line against the run before. */
    static String line(Rec prev, Rec cur) {
        StringBuilder sb = new StringBuilder();
        if (prev == null) sb.append("First run kept here: nothing to compare with yet.");
        else {
            sb.append(ago(cur.triAt - prev.triAt)).append(" after ").append(name(prev)).append('.');
            if (cur.triAt - prev.triAt <= NEAR_MS) { String t = turns(prev, cur); if (!t.isEmpty()) sb.append(" Turned since then: ").append(t).append('.'); }
        }
        if (!cur.missing.isEmpty()) sb.append(cur.missing.length() == 1 ? " Strap " : " Straps ").append(TriGo.names(cur.missing)).append(" missing.");
        if (cur.h10 == 0) sb.append(" H10 missing.");
        return sb.toString();
    }

    /** " Ankle was tilted 31 degrees: compare with care."; "" when every ankle or thigh strap lay within the posture check's limit. */
    static String tiltText(Rec r) {
        for (String l : TriGo.LETTERS) {
            Double t = r.tilt.get(l); if (t == null || t.isNaN()) continue; String s = r.site(l);
            if ((PostureCheck.ANKLE_L.equals(s) || "ANKLE_R".equals(s)) && t > PostureCheck.ANKLE_TILT_MAX) return String.format(Locale.UK, " Ankle was tilted %d degrees: compare with care.", Math.round(t));
            if (PostureCheck.THIGH_L.equals(s) && t > PostureCheck.THIGH_TILT_MAX) return String.format(Locale.UK, " Thigh strap was tilted %d degrees: compare with care.", Math.round(t));
        }
        return "";
    }

    /** True when a repeat is worth offering: a strap is missing, the H10 is missing but recorded last time, or a strap turned past the posture check's own limits (ankle 15, wrist 30 degrees). */
    static boolean offer(Rec prev, Rec cur) {
        if (cur == null) return false;
        if (!cur.missing.isEmpty()) return true;
        if (prev == null || cur.triAt - prev.triAt > NEAR_MS) return false;
        if (cur.h10 == 0 && prev.h10 == 1) return true;
        if (LeadPads.is(cur.run)) return false; // 0.155.0 GELREPEAT: the session itself turns the wrists and the belt
        for (String l : TriGo.LETTERS) {
            double d = turn(prev, cur, l); String s = cur.site(l); boolean strict = PostureCheck.ANKLE_L.equals(s) || "ANKLE_R".equals(s) || PostureCheck.THIGH_L.equals(s);
            if (d > (strict ? PostureCheck.REF_ANKLE_MAX : PostureCheck.REF_WRIST_MAX)) return true;
        }
        return false;
    }
}
