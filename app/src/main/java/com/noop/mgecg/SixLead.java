package com.noop.mgecg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// FILE VERSION 0.150.0 (22 Dec 2026): (X4) a P-wave placement check beside the R-sign rule (agent MULTILEAD option 3): after the join and its waves, a frontal P axis (good or fair confidence; SixWave hides it on an irregular rhythm) beyond +-90 degrees by more than its own SD (the P points down in lead I: swapped arm straps, a clasp touched by the wrong hand) adds a CHECK line (MULTILEAD's 'below +30' limit is not used: it would warn on 25 % of normal PTB-XL ECGs); the R-sign rule's lead III expectation is this user's own, so with the card's frontal axis above +30 degrees (where lead III's R points up in anyone) its line is reworded as a note, not a placement error. expectedSignForRole and the live check are unchanged.
// FILE VERSION 0.150.0 (22 Dec 2026): (T) text only (NORMSECG P2-8; integrator, the item B150TEXT left for B150SIX): the P-wave placement line gives the usual P axis of people in their 50s (men +3 to +81, women -1 to +80 degrees, Rijnbeek 2014). The check itself (beyond +-90 by more than its SD) is unchanged.
// FILE VERSION 0.119.0 (6 Dec 2026): Result.waves (NEW, SixWave): P / QRS / T axes and the frontal QRS-T angle, global QRS / QT / QTc across the leads beside the single-lead values, P and PR from the
// lead with the largest P, signal to noise per lead. Measured after the join is complete; nothing the join computed before changes (a failure there leaves waves null).
// FILE VERSION 0.114.0 (5 Dec 2026): runs L7 (closure, no wires) and L8 (gain match, three straps on lead I). leadOf already reads the roles of both (I, II, III, minus I); L7 joins as L5 (join, unchanged).
// sameLead(packets) (NEW, run L8): every packet records the same lead (I or minus I, turned upright); each averaged beat is laid over strap A's (best correlation, then a 0.25 ms grid) and its gain against A is the least
// squares factor over the QRS (-60..+60 ms) and the ratio of the R peaks; the beat check and the averaged beats rebuilt from the beats every strap saw are join's own; the spread over beats is the middle half of the
// single-beat R ratios of beats paired within 40 ms (LeadPacket.rAmpUv, version 2). join() is not changed.
// FILE VERSION 0.108.0 (2 Dec 2026): (1) the beat check: after the clock offsets every clean beat of every strap is put on the anchor's clock and paired one to one with the other straps' beats within BOTH_S (40 ms);
// a heart beat is "seen by every strap", "by some" (three straps) or "by one only" (Result.seenAll / seenSome / seenOnly); the rhythm line (rate, RMSSD, share of intervals more than 15 % from the median) comes
// from consecutive beats seen by every strap. (2) When at least CONFIRMED_MIN (30) beats were seen by every strap and every packet carries its beat windows (LeadPacket version 2), each strap's averaged beat is
// rebuilt as the median of ONLY those beats (Result.avgFrom "confirmed"); else the packets' own median beats are used as before ("all", avgWhy says why). (3) join(packets, divide): each packet's amplitudes are
// divided by divide[k] (the strap gains of a closure run, LeadGains) before anything else; the stored packets are never changed. (4) Result.gainCond: the condition figure of the closure gains (trusted above 0.02).
// FILE VERSION 0.104.0 (1 Dec 2026): joins the LeadPackets of two or three copies of one lead run into the six limb leads (and a Wilson chest lead). Pure Java 8, no Android classes (tested off the phone).
// A strap reads (skin under the strap) minus (what touches the clasp). I = LA - RA, II = LL - RA, III = LL - LA, II = I + III, aVR = -(I + II) / 2, aVL = (I - III) / 2, aVF = (II + III) / 2,
// Wilson V = (V - LA) + (I - III) / 3.
// WHAT THE BEAT TIMES CAN AND CANNOT DO. Each strap has its own clock. The constant offset found from the beat times (offsetMs) is clock offset PLUS the true apex-time difference between the two leads; the two
// cannot be separated by beat times. The offset therefore only proves that the packets hold the SAME heart beats (matchedBeats). How the median beats are laid over each other (apexShiftMs) comes from the SHAPES:
//   three limb leads measured: the two shifts that minimise the closure residual I + III - II over the QRS (gain-corrected once by the total-least-squares gains);
//   two limb leads (and any chest packet): ASSUMPTION, a common QRS energy centre (centroid of |x| over -60..+60 ms). Derived leads can be off by 10-30 ms when shapes differ;
//   twin (I and minus I): best correlation of the two shapes.
public final class SixLead {
    static final int FS = 500, MIN_BEATS = 20;
    static final double MATCH_S = 0.025, SEARCH_S = 3.0, BIN_S = 0.002, MAX_SHIFT_MS = 40.0;
    static final String NOTE_ENERGY = "aligned by QRS energy: derived leads can be off by 10-30 ms when shapes differ";
    static final double BOTH_S = 0.040, GAP_X = 1.75, IRREG = 0.15;      // 0.108.0: the beat check's pairing window, an interval this many times the median is a gap (a beat no strap kept), the irregularity limit
    static final int CONFIRMED_MIN = 30;

    private SixLead() { }

    /** "I", "II", "III", "-III", "-I", "V-LA", or "" if unknown. The role text starts with the lead name (TriGo.role); what follows a colon or " at " is ignored. */
    public static String leadOf(String role) {
        if (role == null) return "";
        String s = role;
        int k = s.indexOf(':');
        if (k >= 0) s = s.substring(0, k);
        s = s.trim().replaceAll("\\s+", " ");
        if (s.equals("V minus LA") || s.startsWith("V minus LA ") || s.equals("V-LA")) return "V-LA";
        if (s.equals("minus III") || s.equals("-III")) return "-III";
        if (s.equals("minus I") || s.equals("-I")) return "-I";
        if (s.equals("III")) return "III";
        if (s.equals("II")) return "II";
        if (s.equals("I")) return "I";
        return "";
    }

    /** Expected R sign AS RECORDED for this user: I +1, II +1, III -1 (his lead III R is negative, frontal axis about -3 to -25 degrees), minus III +1, minus I -1, chest and unknown 0 (no expectation). */
    public static int expectedSignForRole(String role) {
        String l = leadOf(role);
        if (l.equals("I") || l.equals("II") || l.equals("-III")) return 1;
        if (l.equals("III") || l.equals("-I")) return -1;
        return 0;
    }

    public static int expectedSign(String run, String letter) { return expectedSignForRole(TriGo.role(run, letter)); }

    public static final class Result {
        public boolean ok; public java.util.List<String> problems;        // plain sentences
        public java.util.Map<String, float[]> leads;   // "I","II","III","aVR","aVL","aVF" (and the chest lead, see chestName), microvolts, 500 Hz, pre samples before the anchor (lead I) apex
        public java.util.Map<String, String> kind;     // "measured" / "derived" per lead
        public int pre; public int matchedBeats; public double offsetMs[]; // strap-clock offset (plus apex-time difference) of each packet against the anchor, from the beat times; 0 for the anchor, NaN when not found
        public double apexShiftMs[];                    // apex time of each packet's median beat minus the anchor's, from the SHAPES (see the header); 0 for the anchor
        public double axisDeg;                          // frontal QRS axis from net QRS areas of I and aVF
        public boolean closure; public double closureRmsUv; public double closureRelPct; // I + III - II over the cycle when three limb leads were measured
        public double gainII_I, gainIII_I;              // total-least-squares gain ratios from the closure (NaN when not available)
        public double rI, rII, rIII;                    // R (largest |deflection| in -60..+60 ms) per limb lead, signed
        // extra fields (0.104.0)
        public int anchor = -1;                         // index of the anchor packet in the array given to join
        public String[] packetLead;                     // true lead of each packet after the sign conversion: "I", "II", "III", "V", or "" (not used)
        public int[] matched;                           // matched beats of each packet against the anchor (anchor: its own beat count)
        public double[] matchSdMs;                      // SD (about the median) of the matched beat-time differences per packet, ms
        public String chestName = "";                   // key of the chest lead in leads: the site ("V1" .. "V6") when the role or run names one, else "V"; "" without a chest packet
        public boolean energyAligned;                   // true when a template was placed by the QRS energy centre (the assumption)
        public double axisPqDeg = Double.NaN;           // the same axis with the baseline taken just before the QRS (median of -80..-60 ms) instead of -150..-100 ms, where this user's P wave sits (1 Dec: -26 against -8 degrees)
        public boolean twin; public double twinCorr = Double.NaN, twinGain = Double.NaN, twinRmsUv = Double.NaN; // I and minus I: correlation, gain of the second strap against the first, rms of the difference
        // 0.108.0
        public double gainCond = Double.NaN;            // condition figure of gainII_I / gainIII_I (tlsGains): the ratios are trusted above 0.02
        public boolean beatCheck;                       // the beat check ran (every packet's clock offset was found)
        public int seenAll, seenSome; public int[] seenOnly; // heart beats seen by every strap, by more than one strap but not all (three straps), by one strap only (per packet, 0 for a packet left out)
        public String avgFrom = "all";                  // "confirmed": the averaged beats are the medians of the beats seen by every strap only; "all": each packet's own median beat (all its clean beats)
        public String avgWhy = "";                      // why not "confirmed" (plain words), "" when it is
        public int avgBeats;                            // beats in each rebuilt averaged beat (the smallest over the packets) when avgFrom is "confirmed"
        public int rhythmIntervals, rhythmGaps; public double rhythmHr = Double.NaN, rhythmRmssdMs = Double.NaN, rhythmIrregPct = Double.NaN; // from consecutive beats seen by every strap (anchor clock)
        public double[] divided;                        // the divisors the packets' amplitudes were divided by (join(packets, divide)); null = as recorded
        public SixWave.Waves waves;                     // 0.119.0: the waves across the leads (SixWave); null when not a six-lead result or when it failed
        public java.util.List<Integer> rSignIii150 = new ArrayList<Integer>();      // 0.150.0 X4: where in problems the R-sign lines of lead III / minus III stand (this user's own expectation; placement150 may reword them)
    }

    public static Result join(LeadPacket[] packets) { return join(packets, null); }

    /** 0.108.0: the same join with packet k's amplitudes divided by divide[k] first (its strap's gain against strap A; a missing, non-finite or non-positive value counts as 1). null = as recorded. */
    public static Result join(LeadPacket[] packets, double[] divide) {
        Result r = new Result();
        r.problems = new ArrayList<String>();
        r.leads = new LinkedHashMap<String, float[]>();
        r.kind = new LinkedHashMap<String, String>();
        r.axisDeg = r.closureRmsUv = r.closureRelPct = r.gainII_I = r.gainIII_I = r.rI = r.rII = r.rIII = Double.NaN;
        int n = packets == null ? 0 : packets.length;
        r.offsetMs = new double[n]; r.apexShiftMs = new double[n]; r.matchSdMs = new double[n]; r.matched = new int[n]; r.packetLead = new String[n];
        Arrays.fill(r.offsetMs, Double.NaN); Arrays.fill(r.apexShiftMs, Double.NaN); Arrays.fill(r.matchSdMs, Double.NaN); Arrays.fill(r.packetLead, "");
        double[] dv = new double[n]; Arrays.fill(dv, 1.0);
        if (divide != null) { for (int k = 0; k < n && k < divide.length; k++) if (divide[k] > 0 && !Double.isInfinite(divide[k])) dv[k] = divide[k]; r.divided = dv.clone(); }
        try { joinInto(r, packets, n, dv); }
        catch (RuntimeException e) { r.ok = false; r.leads.clear(); r.kind.clear(); r.problems.add("The readings could not be joined (" + e.getClass().getSimpleName() + ")."); }
        try { placement150(r); } catch (Throwable ignored) { }      // 0.150.0 X4: the P-wave placement check and the lead III R-sign note, after everything above
        return r;
    }

    // 0.150.0 X4 begin
    /** The R-sign rule's lead III expectation (expectedSignForRole: III -1) is this user's own: with a frontal axis above R_III_AXIS_DEG lead III's R points up in anyone.
     *  The P-wave check (agent MULTILEAD option 3): a sinus P wave with the limb leads where the run says points down-left (frontal P axis about 0 to +80 degrees; PTB-XL men 50-59: +3 to +81). A P axis beyond
     *  +-P_HI_DEG (the P points down in lead I) is the classic sign of swapped arm leads or a clasp touched by the wrong hand (Ho and Ho 2001; Batchvarov et al., Europace 2007). MULTILEAD's second limit (below +30
     *  degrees, P larger in I than in II: an arm and leg swap) is NOT used: on 1,200 PTB-XL test records through the app's own two-strap chain it would warn on 25 % of the NORM ECGs (12SL itself puts 20 % of
     *  these P axes below +30). Beyond +-90 by more than the axis' own SD: 0.7 % of NORM, 2.0 % of all PTB-XL records; his 24 held L1 runs (P axis +44 to +75): none. */
    static final double R_III_AXIS_DEG = 30, P_HI_DEG = 90;

    /** After the join and its waves: a lead III R-sign line becomes a note when the card's frontal axis (LeadText.axisCard) is above R_III_AXIS_DEG; then the P-wave check's line, if any. A join that
     *  failed or is not six-lead keeps every line as it was. */
    static void placement150(Result r) {
        if (r == null || r.problems == null || !r.ok || r.leads == null || !r.leads.containsKey("II")) return;
        double ax = LeadText.axisCard(r);
        if (!Double.isNaN(ax) && ax > R_III_AXIS_DEG) for (int i : r.rSignIii150) {
            if (i < 0 || i >= r.problems.size()) continue;
            String s = r.problems.get(i); int k = s.indexOf(" shows its R ");
            if (k > 0) r.problems.set(i, s.substring(0, k) + ": lead III's R points upward. The app expects it downward for you, but upward is normal with a frontal axis above +30° (this run: about " + Math.round(ax) + "°), so it is not taken as a placement error on its own.");
        }
        String p = pCheck(r.waves); if (!p.isEmpty()) r.problems.add(p);
    }

    /** The P-wave placement check: "" unless the frontal P axis is measured with a good or fair confidence (SixWave hides it on an irregular rhythm) and lies beyond +-P_HI_DEG by more than its own SD. */
    static String pCheck(SixWave.Waves w) {
        if (w == null || !w.ok || Double.isNaN(w.pAxisDeg) || !("good".equals(w.pAxisConf) || "fair".equals(w.pAxisConf))) return "";
        double p = w.pAxisDeg, sd = Double.isNaN(w.pAxisSd) ? 0 : w.pAxisSd;
        if (Math.abs(p) - sd <= P_HI_DEG) return "";
        // was: return "The P wave's frontal axis is " + Math.round(p) + "°: the P points down in lead I, a sign of swapped arm straps or a clasp touched by the wrong hand (a sinus P wave with the straps where the run says lies between about 0° and +80°). Check which strap is where and which hand touches each clasp.";      // 0.150.0 T (was)
        return "The P wave's frontal axis is " + Math.round(p) + "°: the P points down in lead I, a sign of swapped arm straps or a clasp touched by the wrong hand (a sinus P wave with the straps where the run says lies between about 0° and +80°: in healthy people in their 50s, +3° to +81° in men and -1° to +80° in women in 96 of 100, Rijnbeek 2014). Check which strap is where and which hand touches each clasp.";      // 0.150.0 T: NORMSECG P2-8 (text only): the P-axis numbers behind X4 (2nd-98th centiles, men / women 50-59)
    }
    // 0.150.0 X4 end
    // ---------------------------------------------------------------- the join

    private static void joinInto(Result r, LeadPacket[] packets, int n, double[] dv) {
        // 1. validate
        int present = 0; String key = null; boolean keyClash = false;
        double[][] x = new double[n][]; double[][] beats = new double[n][];
        int iI = -1, iII = -1, iIII = -1, iV = -1, iTwin = -1;
        for (int k = 0; k < n; k++) {
            LeadPacket p = packets[k];
            if (p == null) continue;
            present++;
            String who = "Copy " + (p.letter == null || p.letter.isEmpty() ? "?" : p.letter);
            if (key == null) key = p.key(); else if (!key.equals(p.key())) keyClash = true;
            String lead = leadOf(p.role);
            if (lead.isEmpty()) { r.problems.add(who + " has no known lead role (\"" + (p.role == null ? "" : p.role) + "\"), it is left out."); continue; }
            if (p.fs != FS) { r.problems.add(who + " is sampled at " + p.fs + " Hz, not 500 Hz, it is left out."); continue; }
            if (p.avgUv == null || p.pre < 100 || p.avgUv.length < p.pre + 150 || p.avgUv.length > LeadPacket.MAX_SAMPLES) { r.problems.add(who + " has no usable median beat, it is left out."); continue; }
            double[] b = cleanTimes(p.beatS);
            if (b.length < MIN_BEATS) { r.problems.add(who + " has only " + b.length + " clean beats (" + MIN_BEATS + " are needed), it is left out."); continue; }
            // 2. true lead sign
            double sg = lead.startsWith("-") ? -1.0 : 1.0;
            double[] t = new double[p.avgUv.length];
            boolean bad = false;
            for (int i = 0; i < t.length; i++) { t[i] = sg * p.avgUv[i] / dv[k]; if (Double.isNaN(t[i]) || Double.isInfinite(t[i])) bad = true; }
            if (bad) { r.problems.add(who + " has a damaged median beat, it is left out."); continue; }
            removeBaseline(t, p.pre);
            int exp = expectedSignForRole(p.role);
            int got = p.rSign != 0 ? p.rSign : (peak(t, p.pre) * sg >= 0 ? 1 : -1);
            if (exp != 0 && got != 0 && got != exp)
                r.problems.add(who + " (" + lead + ") shows its R " + (got > 0 ? "upward" : "downward") + " where " + (exp > 0 ? "upward" : "downward") + " is expected for this lead: check which strap is where and which hand touches the clasp.");
            if (exp != 0 && got != 0 && got != exp && (lead.equals("III") || lead.equals("-III"))) r.rSignIii150.add(r.problems.size() - 1);      // 0.150.0 X4: lead III's expectation is this user's own
            String tl = lead.equals("-III") ? "III" : lead.equals("-I") ? "I" : lead.equals("V-LA") ? "V" : lead;
            int slot = tl.equals("I") ? iI : tl.equals("II") ? iII : tl.equals("III") ? iIII : iV;
            if (slot >= 0) {
                if (tl.equals("I") && iTwin < 0 && !lead.equals(leadOf(packets[iI].role))) { iTwin = k; r.packetLead[k] = "I"; x[k] = t; beats[k] = b; }
                else r.problems.add(who + " measures lead " + tl + " a second time, it is left out.");
                continue;
            }
            if (tl.equals("I")) iI = k; else if (tl.equals("II")) iII = k; else if (tl.equals("III")) iIII = k; else iV = k;
            r.packetLead[k] = tl; x[k] = t; beats[k] = b;
        }
        if (present < 2) r.problems.add("At least two readings are needed, " + present + " arrived.");
        if (keyClash) { r.problems.add("The readings do not belong to the same run (different run code or start time)."); r.ok = false; return; }
        // 3. anchor
        int a = iI >= 0 ? iI : iII >= 0 ? iII : iIII;
        if (a < 0) { if (present >= 2) r.problems.add("No limb lead (I, II or III) among the readings."); r.ok = false; return; }
        r.anchor = a;
        LeadPacket pa = packets[a];
        // 4. clock offsets from the beat times
        r.offsetMs[a] = 0; r.apexShiftMs[a] = 0; r.matched[a] = beats[a].length; r.matchSdMs[a] = 0;
        int minMatched = Integer.MAX_VALUE; boolean any = false;
        for (int k = 0; k < n; k++) {
            if (k == a || x[k] == null) continue;
            double[] m = matchClocks(beats[a], pa.strapStart, beats[k], packets[k].strapStart);
            int cnt = (int) m[0];
            r.matched[k] = cnt; any = true;
            if (cnt > 0) { r.offsetMs[k] = m[1]; r.matchSdMs[k] = m[2]; }
            minMatched = Math.min(minMatched, cnt);
            int smaller = Math.min(beats[a].length, beats[k].length);
            if (cnt < 0.6 * smaller)
                r.problems.add("Copy " + packets[k].letter + " and copy " + pa.letter + " share only " + cnt + " of " + smaller + " beats: the two readings may not be of the same minute, treat the joined leads with care.");
        }
        r.matchedBeats = any ? minMatched : 0;
        // 4b. 0.108.0: the beat check, the rhythm of the beats every strap saw, and (when it can) the averaged beats rebuilt from those beats only; pk = each template's samples before its apex
        int[] pk = new int[n];
        for (int k = 0; k < n; k++) pk[k] = packets[k] == null ? 0 : packets[k].pre;
        beatCheckInto(r, packets, x, a, n, dv, pk);
        int pre = pk[a], len = x[a].length;
        r.pre = pre;
        int limb = (iI >= 0 ? 1 : 0) + (iII >= 0 ? 1 : 0) + (iIII >= 0 ? 1 : 0);
        // twin: the same lead twice
        if (iTwin >= 0) {
            r.twin = true;
            double d = bestCorrShift(x[a], pre, x[iTwin], pk[iTwin]);
            r.apexShiftMs[iTwin] = d;
            double[] tw = place(x[iTwin], pk[iTwin], d, pre, len);
            int lo = Math.max(0, pre - 125), hi = Math.min(len, pre + 226);
            double sab = 0, saa = 0, sbb = 0, sd = 0;
            for (int i = lo; i < hi; i++) { sab += x[a][i] * tw[i]; saa += x[a][i] * x[a][i]; sbb += tw[i] * tw[i]; sd += (x[a][i] - tw[i]) * (x[a][i] - tw[i]); }
            r.twinCorr = saa > 0 && sbb > 0 ? sab / Math.sqrt(saa * sbb) : Double.NaN;
            r.twinGain = saa > 0 ? Math.sqrt(sbb / saa) : Double.NaN;
            r.twinRmsUv = Math.sqrt(sd / Math.max(1, hi - lo));
            if (limb < 2) {
                r.leads.put("I", toFloat(x[a])); r.kind.put("I", "measured");
                r.leads.put("I twin", toFloat(tw)); r.kind.put("I twin", "measured");
                r.rI = peak(x[a], pre);
                r.problems.add("Twin run: both straps measure lead I, so only lead I can be shown, not six leads.");
                r.ok = false; return;
            }
        }
        if (limb < 2) { if (present >= 2) r.problems.add("Two different limb leads (of I, II, III) are needed for six leads."); r.ok = false; return; }
        // 5. apex shifts from the shapes, 6. the leads on the anchor's time base
        double[] L1 = iI >= 0 ? x[iI] : null, L2 = null, L3 = null;
        if (limb == 3) {
            double g2 = 1, g3 = 1; double[] sh = null;
            for (int pass = 0; pass < 3; pass++) {
                sh = closureShifts(L1, pre, x[iII], pk[iII], g2, x[iIII], pk[iIII], g3);
                L2 = place(x[iII], pk[iII], sh[0], pre, len);
                L3 = place(x[iIII], pk[iIII], sh[1], pre, len);
                double[] g = tlsGains(L1, L2, L3, pre);
                if (pass < 2 && g[2] > 0.02 && g[0] > 0.5 && g[0] < 2.0 && g[1] > 0.5 && g[1] < 2.0) { g2 = g[0]; g3 = g[1]; } else break;
            }
            r.apexShiftMs[iII] = sh[0]; r.apexShiftMs[iIII] = sh[1];
            double[] g = tlsGains(L1, L2, L3, pre);
            r.gainII_I = g[0]; r.gainIII_I = g[1]; r.gainCond = g[2];
            if (!(g[2] > 0.02)) r.problems.add("Leads I and III are too alike in shape for the gain ratios to be trusted.");
            double ss = 0, s2 = 0;
            for (int i = 0; i < len; i++) { double e = L1[i] + L3[i] - L2[i]; ss += e * e; s2 += L2[i] * L2[i]; }
            r.closure = true;
            r.closureRmsUv = Math.sqrt(ss / len);
            r.closureRelPct = s2 > 0 ? 100.0 * Math.sqrt(ss / s2) : Double.NaN;
            if (r.closureRelPct > 50.0) r.problems.add("I + III does not add up to II (residual " + Math.round(r.closureRelPct) + " % of II): a strap is probably not where its role says.");
            r.kind.put("I", "measured"); r.kind.put("II", "measured"); r.kind.put("III", "measured");
        } else {
            int o = a == iI ? (iII >= 0 ? iII : iIII) : iIII;       // the other limb packet
            double d = energyShift(x[a], pre, x[o], pk[o]);
            r.apexShiftMs[o] = d; r.energyAligned = true;
            double[] other = place(x[o], pk[o], d, pre, len);
            if (a == iI && o == iII) { L2 = other; L3 = sub(L2, L1); }
            else if (a == iI) { L3 = other; L2 = add(L1, L3); }
            else { L2 = x[a]; L3 = other; L1 = sub(L2, L3); }
            r.kind.put("I", iI >= 0 ? "measured" : "derived"); r.kind.put("II", iII >= 0 ? "measured" : "derived"); r.kind.put("III", iIII >= 0 ? "measured" : "derived");
        }
        double[] aVR = new double[len], aVL = new double[len], aVF = new double[len];
        for (int i = 0; i < len; i++) { aVR[i] = -(L1[i] + L2[i]) / 2; aVL[i] = (L1[i] - L3[i]) / 2; aVF[i] = (L2[i] + L3[i]) / 2; }
        r.leads.put("I", toFloat(L1)); r.leads.put("II", toFloat(L2)); r.leads.put("III", toFloat(L3));
        r.leads.put("aVR", toFloat(aVR)); r.leads.put("aVL", toFloat(aVL)); r.leads.put("aVF", toFloat(aVF));
        r.kind.put("aVR", "derived"); r.kind.put("aVL", "derived"); r.kind.put("aVF", "derived");
        if (iV >= 0) {
            double d = energyShift(x[a], pre, x[iV], pk[iV]);
            r.apexShiftMs[iV] = d; r.energyAligned = true;
            double[] v = place(x[iV], pk[iV], d, pre, len);
            for (int i = 0; i < len; i++) v[i] += (L1[i] - L3[i]) / 3;
            String site = chestSite(packets[iV]);
            r.chestName = site.isEmpty() ? "V" : site;
            r.leads.put(r.chestName, toFloat(v)); r.kind.put(r.chestName, "derived");
        }
        if (r.energyAligned) r.problems.add(NOTE_ENERGY);
        // 7. axis
        double aI = netArea(L1, pre), aF = netArea(aVF, pre);
        r.axisDeg = Math.toDegrees(Math.atan2(aF * 2.0 / Math.sqrt(3.0), aI));
        r.axisPqDeg = Math.toDegrees(Math.atan2(netArea(aVF, pre, 40, 30) * 2.0 / Math.sqrt(3.0), netArea(L1, pre, 40, 30)));
        // 9. R
        r.rI = peak(L1, pre); r.rII = peak(L2, pre); r.rIII = peak(L3, pre);
        r.ok = true;
        try { r.waves = SixWave.of(r, packets); } catch (Throwable t) { r.waves = null; }      // 0.119.0: after everything above, which it never changes
    }

    // ---------------------------------------------------------------- 0.108.0: the beat check

    /** What the beat check found. Indices of confirmed are those of each packet's beatS (unsorted input allowed). */
    static final class Seen {
        int straps, all, some; int[] only; boolean[][] confirmed;
        int intervals, gaps; double hr = Double.NaN, rmssdMs = Double.NaN, irregPct = Double.NaN;
    }

    /** The beat check of packets (x[k] null = left out of the join), into r; may replace x[k] / pk[k] by the median of the confirmed beats' windows (divided by dv[k], sign-converted, baseline removed). */
    private static void beatCheckInto(Result r, LeadPacket[] packets, double[][] x, int a, int n, double[] dv, int[] pk) {
        double[][] t = new double[n][]; double[] sh = new double[n];
        for (int k = 0; k < n; k++) {
            if (x[k] == null) continue;
            if (k != a && (Double.isNaN(r.offsetMs[k]) || r.matched[k] <= 0)) { r.avgWhy = "a strap's clock was not found"; return; }
            t[k] = packets[k].beatS;
            sh[k] = k == a ? 0.0 : (packets[k].strapStart - packets[a].strapStart) - r.offsetMs[k] / 1000.0;      // the starts first: unix seconds would cost precision
        }
        Seen s = seen(t, sh, a, BOTH_S);
        if (s == null) { r.avgWhy = "fewer than two straps"; return; }
        r.beatCheck = true; r.seenAll = s.all; r.seenSome = s.some; r.seenOnly = s.only;
        r.rhythmIntervals = s.intervals; r.rhythmGaps = s.gaps; r.rhythmHr = s.hr; r.rhythmRmssdMs = s.rmssdMs; r.rhythmIrregPct = s.irregPct;
        if (s.all < CONFIRMED_MIN) { r.avgWhy = "fewer than " + CONFIRMED_MIN + " beats were seen by every strap"; return; }
        float[][][] w = new float[n][][]; int least = Integer.MAX_VALUE;
        for (int k = 0; k < n; k++) {
            if (x[k] == null) continue;
            w[k] = packets[k].windows();
            if (w[k] == null || packets[k].winPre < 100 || packets[k].winLen < packets[k].winPre + 150) { r.avgWhy = "strap " + packets[k].letter + "'s packet carries no single beats (sent by a version before 0.108.0)"; return; }
            int c = 0;
            for (int i = 0; i < w[k].length && i < s.confirmed[k].length; i++) if (s.confirmed[k][i]) c++;
            if (c < CONFIRMED_MIN) { r.avgWhy = "strap " + packets[k].letter + "'s packet holds the windows of only " + c + " of the beats seen by every strap"; return; }
            least = Math.min(least, c);
        }
        double[][] nx = new double[n][];
        for (int k = 0; k < n; k++) {
            if (x[k] == null) continue;
            double sg = leadOf(packets[k].role).startsWith("-") ? -1.0 : 1.0;
            int l = packets[k].winLen; List<float[]> use = new ArrayList<float[]>();
            for (int i = 0; i < w[k].length && i < s.confirmed[k].length; i++) if (s.confirmed[k][i]) use.add(w[k][i]);
            double[] m = new double[l], col = new double[use.size()];
            for (int j = 0; j < l; j++) { for (int g = 0; g < col.length; g++) col[g] = use.get(g)[j]; m[j] = sg * median(col) / dv[k]; if (Double.isNaN(m[j]) || Double.isInfinite(m[j])) { r.avgWhy = "a rebuilt beat was damaged"; return; } }
            removeBaseline(m, packets[k].winPre);
            nx[k] = m;
        }
        for (int k = 0; k < n; k++) if (nx[k] != null) { x[k] = nx[k]; pk[k] = packets[k].winPre; }
        r.avgFrom = "confirmed"; r.avgWhy = ""; r.avgBeats = least;
    }

    /** The beat check. t[k] = packet k's beat times (s, its own strap clock; null = left out), shiftS[k] = what puts them on the anchor's clock, tolS = the pairing window. Each pair of straps is paired one to one
     *  (nearest first) within tolS; pairs are joined into heart beats. Counts: seen by every strap, by some (not all, not one), by one only (per strap). The rhythm: intervals between consecutive heart beats seen by
     *  every strap (anchor times) of 0.3 to 2 s; one longer than GAP_X times the median is a gap (a beat no strap kept) and is left out; rate = 60 / mean, RMSSD over adjacent kept intervals, irregularity = share of
     *  kept intervals more than IRREG from their median. null with fewer than two straps or no anchor. */
    static Seen seen(double[][] t, double[] shiftS, int anchor, double tolS) {
        int n = t == null ? 0 : t.length, straps = 0, full = 0;
        if (anchor < 0 || anchor >= n || t[anchor] == null) return null;
        int[] base = new int[n + 1];
        for (int k = 0; k < n; k++) {
            boolean in = t[k] != null && shiftS != null && k < shiftS.length && !Double.isNaN(shiftS[k]) && !Double.isInfinite(shiftS[k]);
            if (!in) t[k] = null; else { straps++; full |= 1 << k; }
            base[k + 1] = base[k] + (t[k] == null ? 0 : t[k].length);
        }
        if (straps < 2 || t[anchor] == null || n > 30) return null;
        int nodes = base[n];
        int[] par = new int[nodes];
        for (int i = 0; i < nodes; i++) par[i] = i;
        double[][] ct = new double[n][]; int[][] ord = new int[n][];
        for (int k = 0; k < n; k++) {
            if (t[k] == null) continue;
            ct[k] = new double[t[k].length]; int m = 0; Integer[] o = new Integer[t[k].length];
            for (int i = 0; i < t[k].length; i++) { ct[k][i] = t[k][i] + shiftS[k]; if (!Double.isNaN(ct[k][i]) && !Double.isInfinite(ct[k][i])) o[m++] = i; }
            final double[] c = ct[k];
            Integer[] oo = Arrays.copyOf(o, m);
            Arrays.sort(oo, new java.util.Comparator<Integer>() { @Override public int compare(Integer p, Integer q) { return Double.compare(c[p], c[q]); } });
            ord[k] = new int[m]; for (int i = 0; i < m; i++) ord[k][i] = oo[i];
        }
        for (int j = 0; j < n; j++) for (int k = j + 1; k < n; k++) {
            if (t[j] == null || t[k] == null) continue;
            int i = 0, q = 0; int[] oj = ord[j], ok = ord[k]; double[] cj = ct[j], ck = ct[k];
            while (i < oj.length && q < ok.length) {
                double e = ck[ok[q]] - cj[oj[i]];
                if (Math.abs(e) <= tolS) {
                    if (q + 1 < ok.length && Math.abs(ck[ok[q + 1]] - cj[oj[i]]) < Math.abs(e)) { q++; continue; }
                    if (i + 1 < oj.length && Math.abs(ck[ok[q]] - cj[oj[i + 1]]) < Math.abs(e)) { i++; continue; }
                    union(par, base[j] + oj[i], base[k] + ok[q]); i++; q++;
                } else if (e < 0) q++; else i++;
            }
        }
        int[] mask = new int[nodes]; double[] tA = new double[nodes], tMin = new double[nodes];
        Arrays.fill(tA, Double.NaN); Arrays.fill(tMin, Double.POSITIVE_INFINITY);
        boolean[] real = new boolean[nodes];
        for (int k = 0; k < n; k++) {
            if (t[k] == null) continue;
            for (int i : ord[k]) {
                int rt = find(par, base[k] + i); real[rt] = true;
                mask[rt] |= 1 << k; tMin[rt] = Math.min(tMin[rt], ct[k][i]);
                if (k == anchor && Double.isNaN(tA[rt])) tA[rt] = ct[k][i];
            }
        }
        Seen s = new Seen(); s.straps = straps; s.only = new int[n]; s.confirmed = new boolean[n][];
        for (int k = 0; k < n; k++) {
            s.confirmed[k] = new boolean[t[k] == null ? 0 : t[k].length];
            if (t[k] == null) continue;
            for (int i : ord[k]) s.confirmed[k][i] = mask[find(par, base[k] + i)] == full;
        }
        List<double[]> cl = new ArrayList<double[]>();      // { time, every strap 1/0, anchor time }
        for (int v = 0; v < nodes; v++) {
            if (!real[v] || par[v] != v) continue;
            int bits = Integer.bitCount(mask[v]);
            if (mask[v] == full) s.all++;
            else if (bits == 1) s.only[Integer.numberOfTrailingZeros(mask[v])]++;
            else s.some++;
            cl.add(new double[] { Double.isNaN(tA[v]) ? tMin[v] : tA[v], mask[v] == full ? 1 : 0, tA[v] });
        }
        java.util.Collections.sort(cl, new java.util.Comparator<double[]>() { @Override public int compare(double[] p, double[] q) { return Double.compare(p[0], q[0]); } });
        // the rhythm: intervals between consecutive heart beats that every strap saw
        double[] rr = new double[cl.size()]; int[] at = new int[cl.size()]; int m = 0;
        for (int i = 1; i < cl.size(); i++) {
            double[] p = cl.get(i - 1), q = cl.get(i);
            if (p[1] != 1 || q[1] != 1) continue;
            double d = q[2] - p[2];
            if (d >= 0.3 && d <= 2.0) { rr[m] = d; at[m] = i; m++; }
        }
        if (m > 0) {
            double med = median(Arrays.copyOf(rr, m));
            double[] kr = new double[m]; int[] ka = new int[m]; int kn = 0;
            for (int i = 0; i < m; i++) { if (rr[i] > GAP_X * med) s.gaps++; else { kr[kn] = rr[i]; ka[kn] = at[i]; kn++; } }
            s.intervals = kn;
            if (kn >= 2) {
                double sum = 0; for (int i = 0; i < kn; i++) sum += kr[i];
                s.hr = 60.0 / (sum / kn);
                double md = median(Arrays.copyOf(kr, kn)); int irr = 0;
                for (int i = 0; i < kn; i++) if (Math.abs(kr[i] - md) > IRREG * md) irr++;
                s.irregPct = 100.0 * irr / kn;
                double ss = 0; int sn = 0;
                for (int i = 1; i < kn; i++) if (ka[i] == ka[i - 1] + 1) { double e = kr[i] - kr[i - 1]; ss += e * e; sn++; }
                s.rmssdMs = sn == 0 ? Double.NaN : 1000.0 * Math.sqrt(ss / sn);
            }
        }
        return s;
    }

    private static int find(int[] par, int v) { int r = v; while (par[r] != r) r = par[r]; while (par[v] != r) { int nx = par[v]; par[v] = r; v = nx; } return r; }
    private static void union(int[] par, int p, int q) { int a = find(par, p), b = find(par, q); if (a != b) { if (a < b) par[b] = a; else par[a] = b; } }

    // ---------------------------------------------------------------- beat times

    private static double[] cleanTimes(double[] b) {
        if (b == null) return new double[0];
        double[] t = new double[Math.min(b.length, LeadPacket.MAX_BEATS)]; int m = 0;
        for (int i = 0; i < b.length && m < t.length; i++) if (!Double.isNaN(b[i]) && !Double.isInfinite(b[i])) t[m++] = b[i];
        t = Arrays.copyOf(t, m);
        Arrays.sort(t);
        return t;
    }

    /** {matched, offset ms (other minus anchor, median of the matched pairs), SD ms}. Both arrays sorted, seconds from their strap starts. */
    static double[] matchClocks(double[] a, double startA, double[] b, double startB) {
        double d0 = startB - startA;                                  // the starts are subtracted first: unix seconds would cost precision
        int bins = (int) Math.round(2 * SEARCH_S / BIN_S) + 1;
        int[] h = new int[bins];
        int j0 = 0;
        for (int i = 0; i < a.length; i++) {
            while (j0 < b.length && b[j0] + d0 - a[i] < -SEARCH_S) j0++;
            for (int j = j0; j < b.length; j++) {
                double d = b[j] + d0 - a[i];
                if (d > SEARCH_S) break;
                int q = (int) Math.round((d + SEARCH_S) / BIN_S);
                if (q >= 0 && q < bins) h[q]++;
            }
        }
        int w = (int) Math.floor(MATCH_S / BIN_S);                    // coarse score: pairs within +-25 ms of the bin (0.119.0: floor, was round = 13 bins = 26 ms, wider than MATCH_S; with exact beat times it could miss the true lag; held runs change by ~1e-11 ms)
        int[] s = new int[bins]; int run = 0;
        for (int q = 0; q < bins + w; q++) {
            if (q < bins) run += h[q];
            if (q - 2 * w - 1 >= 0) run -= h[q - 2 * w - 1];
            int c = q - w;
            if (c >= 0 && c < bins) s[c] = run;
        }
        double[] best = { 0, Double.NaN, Double.NaN };
        List<double[]> cand = new ArrayList<double[]>();
        boolean[] used = new boolean[bins];
        int guard = 50;                                               // 100 ms each side of a taken candidate
        for (int c = 0; c < 16; c++) {
            int top = -1;
            for (int q = 0; q < bins; q++) if (!used[q] && s[q] > 0 && (top < 0 || s[q] > s[top] || (s[q] == s[top] && Math.abs(q - bins / 2) < Math.abs(top - bins / 2)))) top = q;
            if (top < 0) break;
            for (int q = Math.max(0, top - guard); q <= Math.min(bins - 1, top + guard); q++) used[q] = true;
            double off = top * BIN_S - SEARCH_S;
            double[] m = null;
            for (int it = 0; it < 3; it++) { m = pairUp(a, b, d0, off); if (m[0] == 0) break; off = m[1]; }
            if (m != null && m[0] > 0) cand.add(m);
        }
        int maxN = 0;
        for (double[] m : cand) maxN = Math.max(maxN, (int) m[0]);
        int slack = Math.max(2, (int) Math.round(0.03 * maxN));      // a wrong whole-beat lag of a steady rhythm matches almost as many beats: the tightest of the near-best wins
        for (double[] m : cand) {
            if (m[0] < maxN - slack) continue;
            if (best[0] == 0 || m[2] < best[2] - 1e-9 || (Math.abs(m[2] - best[2]) <= 1e-9 && Math.abs(m[1]) < Math.abs(best[1]))) best = m;
        }
        return new double[] { best[0], best[1] * 1000.0, best[2] * 1000.0 };
    }

    /** One-to-one pairs within 25 ms at this offset: {count, median difference s, SD s}. */
    private static double[] pairUp(double[] a, double[] b, double d0, double off) {
        double[] d = new double[Math.min(a.length, b.length)]; int m = 0, i = 0, j = 0;
        while (i < a.length && j < b.length) {
            double e = b[j] + d0 - off - a[i];
            if (Math.abs(e) <= MATCH_S) {
                if (j + 1 < b.length && Math.abs(b[j + 1] + d0 - off - a[i]) < Math.abs(e)) { j++; continue; }
                d[m++] = e + off; i++; j++;
            } else if (e < 0) j++; else i++;
        }
        if (m == 0) return new double[] { 0, off, Double.NaN };
        double[] v = Arrays.copyOf(d, m);
        double med = median(v), ss = 0;
        for (int q = 0; q < m; q++) ss += (v[q] - med) * (v[q] - med);
        return new double[] { m, med, Math.sqrt(ss / m) };            // SD about the median (a MAD reads 0 on times quantised to 2 ms)
    }

    // ---------------------------------------------------------------- templates

    /** The template x (apex at preX) on a time base with its apex at pre, moved later by shiftMs; linear interpolation, the ends are held. */
    static double[] place(double[] x, int preX, double shiftMs, int pre, int len) {
        double[] y = new double[len];
        double ds = shiftMs * FS / 1000.0;
        for (int i = 0; i < len; i++) y[i] = at(x, (i - pre) - ds + preX);
        return y;
    }

    private static double at(double[] x, double p) {
        if (p <= 0) return x[0];
        if (p >= x.length - 1) return x[x.length - 1];
        int q = (int) Math.floor(p); double f = p - q;
        return x[q] * (1 - f) + x[q + 1] * f;
    }

    /** Baseline = median of -150..-100 ms before the apex. */
    private static void removeBaseline(double[] x, int pre) {
        int lo = Math.max(0, pre - 75), hi = Math.max(lo + 1, pre - 50 + 1);
        double b = median(Arrays.copyOfRange(x, lo, Math.min(x.length, hi)));
        for (int i = 0; i < x.length; i++) x[i] -= b;
    }

    /** Largest |deflection| in -60..+60 ms about the apex index, signed. */
    private static double peak(double[] x, int pre) {
        double m = 0;
        for (int i = Math.max(0, pre - 30); i <= Math.min(x.length - 1, pre + 30); i++) if (Math.abs(x[i]) > Math.abs(m)) m = x[i];
        return m;
    }

    /** Net QRS area (uV * s) over -50..+50 ms, baseline = median of -150..-100 ms. */
    private static double netArea(double[] x, int pre) { return netArea(x, pre, 75, 50); }

    /** The same with the baseline = median of -2 * from .. -2 * to ms (from, to in samples before the apex). */
    private static double netArea(double[] x, int pre, int from, int to) {
        int lo = Math.max(0, pre - from), hi = Math.max(lo + 1, pre - to + 1);
        double b = median(Arrays.copyOfRange(x, lo, Math.min(x.length, hi))), s = 0;
        for (int i = Math.max(0, pre - 25); i <= Math.min(x.length - 1, pre + 25); i++) s += x[i] - b;
        return s / FS;
    }

    /** Centroid of |x| over -60..+60 ms about the template's own apex, ms. */
    private static double centroidMs(double[] x, int pre) {
        double sw = 0, st = 0;
        for (int i = Math.max(0, pre - 30); i <= Math.min(x.length - 1, pre + 30); i++) { double w = Math.abs(x[i]); sw += w; st += w * (i - pre); }
        return sw > 0 ? st / sw * 1000.0 / FS : 0;
    }

    /** ASSUMPTION: the two leads share their QRS energy centre. Shift (ms) of x so that its centroid lands on the anchor's. */
    private static double energyShift(double[] anchor, int preA, double[] x, int preX) {
        double d = centroidMs(anchor, preA) - centroidMs(x, preX);
        return Math.max(-MAX_SHIFT_MS, Math.min(MAX_SHIFT_MS, d));
    }

    /** Twin: the shift (ms, 2 ms steps and a parabola) of x with the largest |correlation| to the anchor over -250..+450 ms. */
    private static double bestCorrShift(double[] anchor, int preA, double[] x, int preX) {
        int steps = (int) Math.round(MAX_SHIFT_MS / 2.0);
        double[] c = new double[2 * steps + 1]; int bi = 0;
        int lo = Math.max(0, preA - 125), hi = Math.min(anchor.length, preA + 226);
        for (int s = -steps; s <= steps; s++) {
            double[] y = place(x, preX, 2.0 * s, preA, anchor.length);
            double sab = 0, sbb = 0;
            for (int i = lo; i < hi; i++) { sab += anchor[i] * y[i]; sbb += y[i] * y[i]; }
            c[s + steps] = sbb > 0 ? sab / Math.sqrt(sbb) : 0;
            c[s + steps] = Math.abs(c[s + steps]);                      // an upside-down twin is laid over its mirror image, its correlation then reads about -1
            if (c[s + steps] > c[bi]) bi = s + steps;
        }
        return 2.0 * (bi - steps + parabola(-c[Math.max(0, bi - 1)], -c[bi], -c[Math.min(c.length - 1, bi + 1)], bi > 0 && bi < c.length - 1));
    }

    /** {shift of II, shift of III} in ms minimising sum (I + III / g3 - II / g2)^2 over -60..+60 ms about the lead I apex: 2 ms grid over -40..+40 ms each, then a 0.25 ms grid +-2 ms about the best
     *  (the two shifts are searched together: their errors are coupled, one parabola per axis is not enough). */
    private static double[] closureShifts(double[] l1, int pre, double[] x2, int pre2, double g2, double[] x3, int pre3, double g3) {
        int lo = pre - 30, w = 61;
        double[] ref = new double[w];
        for (int i = 0; i < w; i++) { int k = lo + i; ref[i] = k < 0 ? l1[0] : k >= l1.length ? l1[l1.length - 1] : l1[k]; }
        double c2 = 0, c3 = 0, span = MAX_SHIFT_MS, step = 2.0;
        for (int level = 0; level < 2; level++) {
            int steps = (int) Math.round(span / step), ns = 2 * steps + 1;
            double[][] s2 = new double[ns][w], s3 = new double[ns][w];
            for (int s = 0; s < ns; s++) {
                double d2 = (c2 + (s - steps) * step) * FS / 1000.0, d3 = (c3 + (s - steps) * step) * FS / 1000.0;
                for (int i = 0; i < w; i++) { s2[s][i] = at(x2, (lo + i - pre) - d2 + pre2) / g2; s3[s][i] = at(x3, (lo + i - pre) - d3 + pre3) / g3; }
            }
            int b2 = steps, b3 = steps; double best = Double.MAX_VALUE;
            for (int p = 0; p < ns; p++) for (int q = 0; q < ns; q++) {
                double ss = 0;
                for (int i = 0; i < w; i++) { double v = ref[i] + s3[q][i] - s2[p][i]; ss += v * v; }
                if (ss < best) { best = ss; b2 = p; b3 = q; }
            }
            c2 += (b2 - steps) * step; c3 += (b3 - steps) * step;
            span = 2.0; step = 0.25;
        }
        return new double[] { Math.max(-MAX_SHIFT_MS, Math.min(MAX_SHIFT_MS, c2)), Math.max(-MAX_SHIFT_MS, Math.min(MAX_SHIFT_MS, c3)) };
    }

    /** Sub-step position (-0.5..0.5) of the minimum of a parabola through three equally spaced values. */
    private static double parabola(double ym, double y0, double yp, boolean inside) {
        if (!inside) return 0;
        double den = ym - 2 * y0 + yp;
        if (!(den > 1e-12)) return 0;
        double f = 0.5 * (ym - yp) / den;
        return f < -0.5 ? -0.5 : f > 0.5 ? 0.5 : f;
    }

    // ---------------------------------------------------------------- closure gains

    /** Recorded m1 = g1 I, m2 = g2 II, m3 = g3 III and II = I + III give m1 / g1 + m3 / g3 - m2 / g2 = 0 at every sample: the right singular vector w of [m1 m3 -m2] with the smallest singular value is
     *  (1 / g1, 1 / g3, 1 / g2) up to scale, so g2 / g1 = w[0] / w[2] and g3 / g1 = w[0] / w[1]. Samples -250..+450 ms. Returns {gainII_I, gainIII_I, condition}; condition = (second smallest / largest
     *  eigenvalue of the 3 x 3 moment matrix): near 0 when two leads have the same shape and the ratios are not defined. */
    static double[] tlsGains(double[] m1, double[] m2, double[] m3, int pre) {
        int lo = Math.max(0, pre - 125), hi = Math.min(m1.length, pre + 226);
        double[][] c = new double[3][3];
        for (int i = lo; i < hi; i++) {
            double[] v = { m1[i], m3[i], -m2[i] };
            for (int p = 0; p < 3; p++) for (int q = 0; q < 3; q++) c[p][q] += v[p] * v[q];
        }
        double[] ev = new double[3]; double[][] vec = new double[3][3];
        jacobi3(c, ev, vec);
        int s = 0, l = 0;
        for (int k = 1; k < 3; k++) { if (ev[k] < ev[s]) s = k; if (ev[k] > ev[l]) l = k; }
        int mid = 3 - s - l;
        if (s == l) return new double[] { Double.NaN, Double.NaN, 0 };
        double w0 = vec[0][s], w1 = vec[1][s], w2 = vec[2][s];
        double cond = ev[l] > 0 ? ev[mid] / ev[l] : 0;
        double g2 = w2 != 0 ? w0 / w2 : Double.NaN, g3 = w1 != 0 ? w0 / w1 : Double.NaN;
        return new double[] { g2, g3, cond };
    }

    /** Cyclic Jacobi for a symmetric 3 x 3 matrix: eigenvalues into ev, eigenvectors into the COLUMNS of vec. */
    static void jacobi3(double[][] in, double[] ev, double[][] vec) {
        double[][] a = new double[3][3];
        for (int i = 0; i < 3; i++) { for (int j = 0; j < 3; j++) { a[i][j] = in[i][j]; vec[i][j] = i == j ? 1 : 0; } }
        for (int sweep = 0; sweep < 60; sweep++) {
            double off = Math.abs(a[0][1]) + Math.abs(a[0][2]) + Math.abs(a[1][2]);
            double diag = Math.abs(a[0][0]) + Math.abs(a[1][1]) + Math.abs(a[2][2]);
            if (off <= 1e-15 * diag || off == 0) break;
            for (int p = 0; p < 2; p++) for (int q = p + 1; q < 3; q++) {
                if (a[p][q] == 0) continue;
                double theta = (a[q][q] - a[p][p]) / (2 * a[p][q]);
                double t = (theta >= 0 ? 1 : -1) / (Math.abs(theta) + Math.sqrt(theta * theta + 1));
                double cs = 1 / Math.sqrt(t * t + 1), sn = t * cs;
                for (int k = 0; k < 3; k++) { double akp = a[k][p], akq = a[k][q]; a[k][p] = cs * akp - sn * akq; a[k][q] = sn * akp + cs * akq; }
                for (int k = 0; k < 3; k++) { double apk = a[p][k], aqk = a[q][k]; a[p][k] = cs * apk - sn * aqk; a[q][k] = sn * apk + cs * aqk; }
                for (int k = 0; k < 3; k++) { double vkp = vec[k][p], vkq = vec[k][q]; vec[k][p] = cs * vkp - sn * vkq; vec[k][q] = sn * vkp + cs * vkq; }
            }
        }
        for (int i = 0; i < 3; i++) ev[i] = a[i][i];
    }

    // ---------------------------------------------------------------- small helpers

    private static String chestSite(LeadPacket p) {
        String s = TriGo.site(p.run);
        if (!s.isEmpty()) return s;
        String role = p.role == null ? "" : p.role;
        int k = role.indexOf(" at V");
        if (k >= 0 && k + 6 <= role.length()) { char c = role.charAt(k + 5); if (c >= '1' && c <= '6' && (k + 6 == role.length() || !Character.isLetterOrDigit(role.charAt(k + 6)))) return "V" + c; }
        return "";
    }

    private static double median(double[] v) {
        if (v.length == 0) return 0;
        double[] s = v.clone();
        Arrays.sort(s);
        return (s.length & 1) == 1 ? s[s.length / 2] : 0.5 * (s[s.length / 2 - 1] + s[s.length / 2]);
    }

    private static double[] add(double[] p, double[] q) { double[] y = new double[p.length]; for (int i = 0; i < y.length; i++) y[i] = p[i] + q[i]; return y; }
    private static double[] sub(double[] p, double[] q) { double[] y = new double[p.length]; for (int i = 0; i < y.length; i++) y[i] = p[i] - q[i]; return y; }
    private static float[] toFloat(double[] x) { float[] y = new float[x.length]; for (int i = 0; i < y.length; i++) y[i] = (float) x[i]; return y; }

    /** One line for a log or a test print. */
    public static String summary(Result r) {
        if (r == null) return "";
        return String.format(Locale.UK, "ok=%b matched=%d axis=%.1f rI=%.0f rII=%.0f rIII=%.0f closure=%b rel=%.1f%% gII/I=%.3f gIII/I=%.3f problems=%d",
                r.ok, r.matchedBeats, r.axisDeg, r.rI, r.rII, r.rIII, r.closure, r.closureRelPct, r.gainII_I, r.gainIII_I, r.problems == null ? 0 : r.problems.size());
    }

    // ---------------------------------------------------------------- 0.114.0: the gain match (run L8: every strap on the same lead)
    static final double AGREE_PCT = 2.0;

    /** What sameLead found. Arrays are per packet (NaN / null for a packet left out). gainLs, gainR: against the anchor (strap A when present). */
    public static final class Same {
        public boolean ok; public List<String> problems = new ArrayList<String>();
        public int anchor = -1, pre; public String[] letters; public String lead = "";
        public double[] rUv, gainLs, gainR, corr, shiftMs, beatMed, beatLo, beatHi; public int[] beatN;
        public double maxDiffPct = Double.NaN; public int diffA = -1, diffB = -1;      // the largest difference between two straps' gains, % (and which two)
        public Result r;                                  // clock offsets, matched beats, the beat check and avgFrom (LeadText.beatLine / rhythmLine / avgLine read it)
        public Map<String, float[]> leads = new LinkedHashMap<String, float[]>();     // "I (A)", "I (B)" ...: the aligned, sign-corrected averaged beats, anchor time base
    }

    public static Same sameLead(LeadPacket[] packets) {
        Same s = new Same();
        int n = packets == null ? 0 : packets.length;
        s.letters = new String[n]; s.rUv = nan(n); s.gainLs = nan(n); s.gainR = nan(n); s.corr = nan(n); s.shiftMs = nan(n); s.beatMed = nan(n); s.beatLo = nan(n); s.beatHi = nan(n); s.beatN = new int[n];
        try { sameInto(s, packets, n); }
        catch (RuntimeException e) { s.ok = false; s.leads.clear(); s.problems.add("The readings could not be compared (" + e.getClass().getSimpleName() + ")."); }
        return s;
    }

    private static double[] nan(int n) { double[] v = new double[n]; Arrays.fill(v, Double.NaN); return v; }

    private static void sameInto(Same s, LeadPacket[] packets, int n) {
        Result r = new Result(); s.r = r;
        r.problems = s.problems; r.leads = new LinkedHashMap<String, float[]>(); r.kind = new LinkedHashMap<String, String>();
        r.offsetMs = nan(n); r.apexShiftMs = nan(n); r.matchSdMs = nan(n); r.matched = new int[n]; r.packetLead = new String[n]; Arrays.fill(r.packetLead, "");
        double[][] x = new double[n][]; double[][] beats = new double[n][]; double[] sg = new double[n]; double[] dv = new double[n]; Arrays.fill(dv, 1.0);
        String key = null; int usable = 0;
        for (int k = 0; k < n; k++) {
            LeadPacket p = packets[k];
            if (p == null) continue;
            String who = "Copy " + (p.letter == null || p.letter.isEmpty() ? "?" : p.letter);
            if (key == null) key = p.key(); else if (!key.equals(p.key())) { s.problems.add("The readings do not belong to the same run (different run code or start time)."); return; }
            String lead = leadOf(p.role);
            if (lead.isEmpty()) { s.problems.add(who + " has no known lead role (\"" + (p.role == null ? "" : p.role) + "\"), it is left out."); continue; }
            String tl = lead.startsWith("-") ? lead.substring(1) : lead;
            if (s.lead.isEmpty()) s.lead = tl;
            else if (!s.lead.equals(tl)) { s.problems.add(who + " records lead " + tl + ", not lead " + s.lead + ", it is left out."); continue; }
            if (p.fs != FS) { s.problems.add(who + " is sampled at " + p.fs + " Hz, not 500 Hz, it is left out."); continue; }
            if (p.avgUv == null || p.pre < 100 || p.avgUv.length < p.pre + 150 || p.avgUv.length > LeadPacket.MAX_SAMPLES) { s.problems.add(who + " has no usable median beat, it is left out."); continue; }
            double[] b = cleanTimes(p.beatS);
            if (b.length < MIN_BEATS) { s.problems.add(who + " has only " + b.length + " clean beats (" + MIN_BEATS + " are needed), it is left out."); continue; }
            sg[k] = lead.startsWith("-") ? -1.0 : 1.0;
            double[] t = new double[p.avgUv.length]; boolean bad = false;
            for (int i = 0; i < t.length; i++) { t[i] = sg[k] * p.avgUv[i]; if (Double.isNaN(t[i]) || Double.isInfinite(t[i])) bad = true; }
            if (bad) { s.problems.add(who + " has a damaged median beat, it is left out."); continue; }
            removeBaseline(t, p.pre);
            int exp = expectedSignForRole(p.role), got = p.rSign != 0 ? p.rSign : (peak(t, p.pre) * sg[k] >= 0 ? 1 : -1);
            if (exp != 0 && got != 0 && got != exp)
                s.problems.add(who + " (" + lead + ") shows its R " + (got > 0 ? "upward" : "downward") + " where " + (exp > 0 ? "upward" : "downward") + " is expected for this lead: check which strap is where and which hand touches the clasp.");
            x[k] = t; beats[k] = b; r.packetLead[k] = tl; s.letters[k] = p.letter; usable++;
        }
        if (usable < 2) { s.problems.add("At least two straps on the same lead are needed, " + usable + " usable arrived."); return; }
        int a = -1;
        for (int k = 0; k < n; k++) if (x[k] != null && "A".equals(packets[k].letter)) { a = k; break; }
        if (a < 0) for (int k = 0; k < n; k++) if (x[k] != null) { a = k; break; }
        s.anchor = a; r.anchor = a;
        LeadPacket pa = packets[a];
        r.offsetMs[a] = 0; r.apexShiftMs[a] = 0; r.matched[a] = beats[a].length; r.matchSdMs[a] = 0;
        int minMatched = Integer.MAX_VALUE;
        for (int k = 0; k < n; k++) {
            if (k == a || x[k] == null) continue;
            double[] m = matchClocks(beats[a], pa.strapStart, beats[k], packets[k].strapStart);
            int cnt = (int) m[0]; r.matched[k] = cnt;
            if (cnt > 0) { r.offsetMs[k] = m[1]; r.matchSdMs[k] = m[2]; }
            minMatched = Math.min(minMatched, cnt);
            int smaller = Math.min(beats[a].length, beats[k].length);
            if (cnt < 0.6 * smaller) s.problems.add("Copy " + packets[k].letter + " and copy " + pa.letter + " share only " + cnt + " of " + smaller + " beats: the two readings may not be of the same minute, treat the ratios with care.");
        }
        r.matchedBeats = minMatched == Integer.MAX_VALUE ? 0 : minMatched;
        int[] pk = new int[n];
        for (int k = 0; k < n; k++) pk[k] = packets[k] == null ? 0 : packets[k].pre;
        beatCheckInto(r, packets, x, a, n, dv, pk);
        int pre = pk[a], len = x[a].length; s.pre = pre; r.pre = pre;
        double ra = peak(x[a], pre);
        s.rUv[a] = ra; s.gainLs[a] = 1.0; s.gainR[a] = 1.0; s.corr[a] = 1.0; s.shiftMs[a] = 0.0;
        s.leads.put(s.lead + " (" + pa.letter + ")", toFloat(x[a]));
        int q0 = Math.max(0, pre - 30), q1 = Math.min(len - 1, pre + 30), lo = Math.max(0, pre - 125), hi = Math.min(len, pre + 226);
        for (int k = 0; k < n; k++) {
            if (k == a || x[k] == null) continue;
            double d = fineShift(x[a], pre, x[k], pk[k], bestCorrShift(x[a], pre, x[k], pk[k]));
            double[] y = place(x[k], pk[k], d, pre, len);
            double sab = 0, saa = 0;
            for (int i = q0; i <= q1; i++) { sab += x[a][i] * y[i]; saa += x[a][i] * x[a][i]; }
            s.gainLs[k] = saa > 0 ? sab / saa : Double.NaN;
            s.rUv[k] = peak(y, pre); s.gainR[k] = ra != 0 ? s.rUv[k] / ra : Double.NaN;
            double cab = 0, caa = 0, cbb = 0;
            for (int i = lo; i < hi; i++) { cab += x[a][i] * y[i]; caa += x[a][i] * x[a][i]; cbb += y[i] * y[i]; }
            s.corr[k] = caa > 0 && cbb > 0 ? cab / Math.sqrt(caa * cbb) : Double.NaN;
            s.shiftMs[k] = d; r.apexShiftMs[k] = d;
            s.leads.put(s.lead + " (" + packets[k].letter + ")", toFloat(y));
            if (s.corr[k] < 0.9) s.problems.add("Strap " + packets[k].letter + "'s beat matches strap " + pa.letter + "'s only " + String.format(Locale.UK, "%.2f", s.corr[k]) + ": it may not be on the same lead.");
            beatRatios(s, packets, a, k, sg, r);
        }
        for (int j = 0; j < n; j++) for (int k = j + 1; k < n; k++) {
            double gj = s.gainLs[j], gk = s.gainLs[k];
            if (Double.isNaN(gj) || Double.isNaN(gk) || gj <= 0 || gk <= 0) continue;
            double dpc = 100.0 * (Math.max(gj / gk, gk / gj) - 1.0);
            if (Double.isNaN(s.maxDiffPct) || dpc > s.maxDiffPct) { s.maxDiffPct = dpc; s.diffA = gj < gk ? j : k; s.diffB = gj < gk ? k : j; }
        }
        for (Map.Entry<String, float[]> e : s.leads.entrySet()) { r.leads.put(e.getKey(), e.getValue()); r.kind.put(e.getKey(), "measured"); }
        s.ok = !Double.isNaN(s.maxDiffPct);
        r.ok = s.ok;
    }

    /** The shift (ms) of x near d0 with the largest correlation to the anchor over the QRS (-60..+60 ms): a 0.25 ms grid over +-2 ms. */
    private static double fineShift(double[] anchor, int preA, double[] x, int preX, double d0) {
        int q0 = Math.max(0, preA - 30), q1 = Math.min(anchor.length - 1, preA + 30); double best = d0, bc = Double.NEGATIVE_INFINITY;
        for (int s = -8; s <= 8; s++) {
            double d = d0 + 0.25 * s, ds = d * FS / 1000.0, sab = 0, sbb = 0;
            for (int i = q0; i <= q1; i++) { double y = at(x, (i - preA) - ds + preX); sab += anchor[i] * y; sbb += y * y; }
            double c = sbb > 0 ? sab / Math.sqrt(sbb) : 0;
            if (c > bc) { bc = c; best = d; }
        }
        return Math.max(-MAX_SHIFT_MS, Math.min(MAX_SHIFT_MS, best));
    }

    /** Single-beat R ratios (k against the anchor a) of beats paired one to one within BOTH_S on the anchor's clock; needs rAmpUv parallel to beatS in both packets (version 2). */
    private static void beatRatios(Same s, LeadPacket[] ps, int a, int k, double[] sg, Result r) {
        LeadPacket pa = ps[a], pk = ps[k];
        if (pa.rAmpUv == null || pk.rAmpUv == null || pa.beatS == null || pk.beatS == null || pa.rAmpUv.length != pa.beatS.length || pk.rAmpUv.length != pk.beatS.length || Double.isNaN(r.offsetMs[k])) return;
        double sh = (pk.strapStart - pa.strapStart) - r.offsetMs[k] / 1000.0;
        Integer[] ia = order(pa.beatS, 0.0), ik = order(pk.beatS, sh);
        double[] v = new double[Math.min(ia.length, ik.length)]; int m = 0, i = 0, j = 0;
        while (i < ia.length && j < ik.length) {
            double ta = pa.beatS[ia[i]], tk = pk.beatS[ik[j]] + sh, e = tk - ta;
            if (Math.abs(e) <= BOTH_S) {
                if (j + 1 < ik.length && Math.abs(pk.beatS[ik[j + 1]] + sh - ta) < Math.abs(e)) { j++; continue; }
                double ra = sg[a] * pa.rAmpUv[ia[i]], rk = sg[k] * pk.rAmpUv[ik[j]];
                if (ra != 0 && !Double.isNaN(ra) && !Double.isNaN(rk)) v[m++] = rk / ra;
                i++; j++;
            } else if (e < 0) j++; else i++;
        }
        s.beatN[k] = m;
        if (m < MIN_BEATS) return;
        double[] w = Arrays.copyOf(v, m); Arrays.sort(w);
        s.beatMed[k] = quant(w, 0.5); s.beatLo[k] = quant(w, 0.25); s.beatHi[k] = quant(w, 0.75);
    }

    private static Integer[] order(final double[] t, double sh) {
        Integer[] o = new Integer[t.length]; for (int i = 0; i < o.length; i++) o[i] = i;
        Arrays.sort(o, new java.util.Comparator<Integer>() { @Override public int compare(Integer p, Integer q) { return Double.compare(t[p], t[q]); } });
        return o;
    }

    private static double quant(double[] sorted, double q) { double pos = q * (sorted.length - 1); int i = (int) Math.floor(pos); double f = pos - i; return i + 1 < sorted.length ? sorted[i] * (1 - f) + sorted[i + 1] * f : sorted[i]; }
}
