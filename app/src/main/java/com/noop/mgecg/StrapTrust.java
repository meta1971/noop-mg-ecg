package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (A) In.optHow (copied by StrapDecode.trustIn) and the trust row says how the wrist pulse was made: '(median of N optical intervals, ...)' / '(the strap's per-second pulse rate, its N optical intervals too uneven to average, ...)'. Rules unchanged.
// FILE VERSION 0.147.0 (19 Dec 2026): (TV) 'first 30-s window' where a row named the strap's 30 s window without saying which.
// FILE VERSION 0.147.0 (19 Dec 2026): (S4) E is the typical (median) beat height. (S9) result-2 reasons: bit 0 likely about 176 uV (INFERRED, ECGSTAT 1), bits 1-3 best guesses. (C3) A = likely the end of the first accepted interval.
// FILE VERSION 0.147.0 (19 Dec 2026): (M2, S3) result 2: 'not released' with the held count (93 of 93) and that a value sent after the verdict is not used, so this line and the strap HRV row tell one story; stale 29-of-29 / 16-of-29 counts dropped; the HRV-release constant named as the superseded rule.
// FILE VERSION 0.147.0 (19 Dec 2026): (M3) In.end118 / secs118 (event 118 b39 / b3): C / E and D / E never from a placeholder E (0x7FFF / 0x8000 / 0xFFFF), so a stopped window no longer gives the false 'misplaced detection' headline (30 of 30 held stopped-with-B readings had it); the HRV words say when the strap's window was stopped or failed.
// FILE VERSION 0.147.0 (19 Dec 2026): (T2) the strap HRV rule in words is StrapBeatCheck.HRV_RULE (the last 31 kept beat intervals, rounded, a new value every 15 beats, the first after about 31 beats; within about 1 ms of a chest strap on clean readings): the superseded '31 adjacent-pair differences from B, beat B + 32 + D119' text replaced.
// FILE VERSION 0.110.1 (4 Dec 2026, F1): with event 118 present the Z1 noise flag alone no longer sets the level, headline or 'less reliable' words (Z1_NEEDS_DIRECT: it needs a
// direct sign, Verdict.direct); HRV-only direct sign (HRV_DIRECT, Verdict.hrvOff): strap HRV vs our RMSSD over its window (In.ourRmssdWin); its measure is named 'trust-check noise' (not the 'noise between beats' figure under the grade); 'Shown instead' names ours over the strap's window.
// FILE VERSION 0.109.0 (3 Dec 2026, B4): NEW, pure Java 8 (no Android). How far to trust the strap's own per-reading fields (R16 bytes 23 / 26 / 27 / 29-30,
// events 118 / 119) on this reading, with plain-English report lines. DISPLAY ONLY: nothing here is sent to the strap and no capture path changes.
//   (1) Z1 I1 strap-field trust flag: verdict-run 8-25 Hz inter-beat noise > 26.56 uV OR second-D1-lobe share > 0.04186 (cuts frozen 21:11 UTC on DEV, TEST once:
//       flagged TEST heart readings had strap-dropped intervals 24 of 30, unflagged 2 of 19). Both measures are ported here: windowNoise (M1 feat.py n825_ib),
//       secondLobeShare (Z1 z1_morph.py d1_dbl_share).
//   (2) X4-R1 118 C / E < 0.85 = extra or misplaced strap detections (TEST faults 23 of 30, false 2 of 19); X4-R3 D / E >= 1.20 = intervals left out of its rhythm check (TEST 17 of 26, false 2 of 23); "counted extra beats" only when its n1 is above ours (Y3).
//   (3) X6 finding 7 / I4: the wrist's optical pulse over [B, B + 29 s] against the strap's HR byte.
//   (4) X2 I1: our beats in [B, 30289) >= 1.5 x strap n1 = the strap missed beats (LabD 2 of 2, false 0 of 36, post hoc).
//   (5) byte 26 reason bits in words (rev21 s100.1: bit 0 low amplitude, 1 significant noise, 2 unstable signal, 3 not enough data).
//   (6) 118 B / A on the lead-on clock (A604.5: strap ms of sample k = 541 + 2k - 2(c - 1)).
// was: //   (7) HRV missing: released at the beat that completes the 31st adjacent pair of accepted intervals from B, beat B + 32 + D119 (A604.6).      // 0.147.0 T2 (was)
//   (7) HRV missing: the strap HRV is StrapBeatCheck.HRV_RULE (last 31 kept intervals; the first value about 31 kept intervals after A).      // 0.147.0 T2
// Labels: CONFIRMED = registered and scored once on held data; INFERRED = fitted or post hoc; OPEN = not settled.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class StrapTrust {
    private StrapTrust() {}

    static final int FS = 500;
    /** Z1 I1 (frozen 21:11 UTC): verdict-run 8-25 Hz noise between beats, uV. */
    static final double NOISE_UV = 26.56;
    /** Z1 I1 (frozen 21:11 UTC): share of beats with a second D1 peak >= 0.5 x the main one at +40..+160 ms. */
    static final double LOBE_SHARE = 0.04186;
    /** X4-R1 / X4-R3 (registered 20:38 / 21:14 UTC, TEST once). */
    static final double CE_EXTRA = 0.85, DE_DROP = 1.20;
    /** X2 I1: our beats in the strap's n1 window at least this many times its n1. */
    static final double UNDERCOUNT = 1.5;
    /** B4 guards on X2 I1: the strap's HR byte at least this factor under ours (or absent), our rate within this share of a regular optical pulse. */
    static final double UNDER_HR = 1.25, UNDER_OPT = 0.10;
    /** X6 finding 7 / I4: strap HR byte above the optical pulse by more than this, optical beat-to-beat spread under OPT_CV_MAX, at least OPT_MIN_N optical intervals. */
    static final double OPT_GAP_BPM = 2.0, OPT_CV_MAX = 0.10; static final int OPT_MIN_N = 10;
    /** A604.5 / A602.2: strap ms of stream sample 0 for contact from the first sample; the n1 window end. */
    static final double MS0 = 541.0, N1_END_MS = 30289.0;
    // was: /** A604.6: HRV released at beat B + RELEASE_BASE + D119. */      // 0.147.0 M2 (was)
    /** Superseded (A604.6 rule B + 32 + D119; ECGH10B 1: the first value comes about 31 kept intervals after A): kept as a number only. */      // 0.147.0 M2
    static final int RELEASE_BASE = 32;
    static final long NONE32 = 0xFFFFFFFFL;
    static final int TRUST_NA = -1, TRUST_OK = 0, TRUST_LOW = 1;
    /** 0.109.0 (X7b-5a, XR4 / crossref #27 HOLD): X6 opticalExtra and X2 underCount are post hoc; false = they are computed and their numbers shown, but they set no level,
     *  no 'show ours', no headline and no wording. */
    static final boolean OPT_UNDER_ACT = false;
    /** 0.109.0 (X7b-5c): 'likely counted extra beats' only when the strap's n1 is at least 2 above ours, or above ours with C / E < 0.85; exactly one above is stated as a count. */
    static final boolean EXTRA_WORD_RULE = true;
    /** 0.109.0 round 3 (X7d, V1 K14 / crossref 25b): no trust headline ("Strap trust" row, reliability-card line) on a reading the app judges not a heartbeat (notHeart)
     *  or gives no heart rate (In.noHeart): the strap card shows its rows only. false = the headline on every reading. */
    static final boolean HEADLINE_NEEDS_HEART = true;
    /** 0.110.1 (F1): with event 118 present (beats and B), the Z1 noise flag alone sets no level, headline or 'less reliable' words (a number row only); it acts only with a
     *  DIRECT sign: 118 n2 < n1 - 1, C / E < 0.85, D / E >= 1.20, n1 >= ours + 2 (or above ours with C / E < 0.85), or the strap's HR byte more than HR_DIRECT_BPM off ours
     *  over its window. Without event 118 it acts as in 0.110.0. false = as 0.110.0 (pull 1796366944: noise 34.9 alone, n2 25 = n1 - 1, C / E 0.88, D / E 1.16, n1 26 = ours, HR 66 = ours). */
    static final boolean Z1_NEEDS_DIRECT = true;
    static final double HR_DIRECT_BPM = 2.0;
    /** 0.110.1 (F1): HRV-only direct sign: the strap's released HRV (bytes 29-30) differs from our RMSSD over its window B to B + 29 s (our NN set) by more than
     *  max(HRV_DIRECT_MS, HRV_DIRECT_FRAC x ours). It marks only its HRV less reliable (its HR keeps the 2 bpm rule) and does not let the Z1 flag act. false = off. */
    static final boolean HRV_DIRECT = false;      // 0.110.1 review F2 B1: OFF. It compared the strap's LAST released HRV (refreshed through the reading) with ours over B to B + 29 s, two different spans; on his own heart the strap agreed with the H10 over its own spans (5 of 5). Re-enable only with like-for-like spans (needs per-record HRV bytes).
    static final double HRV_DIRECT_MS = 3.0, HRV_DIRECT_FRAC = 0.20;
    static final String[] TRUST_LABELS = { "Strap trust", "Noise and double peaks", "Strap beat heights", "Strap heart rate vs your pulse", "Beat count" };

    // ======================================================================== inputs and verdict

    /** Everything the verdict needs. -1 / NaN = not known. Fill what the reading has; nothing is required. */
    static final class In {
        // R16 verdict record
        int result;                 // byte 23 (0 = no verdict)
        int mask = -1;              // byte 26 reason bits (result 2)
        int hrByte = -1;            // byte 27 at the verdict (0 on result 2)
        // was: int hrvByte = -1;           // bytes 29-30 LE, the last released value; 65535 / -1 = never released      // 0.147.0 S3 (was)
        int hrvByte = -1;           // bytes 29-30 LE, the value of the verdict (StrapDecode.hrvPick); 65535 / -1 = not released      // 0.147.0 S3
        // event 118
        boolean has118; long a = NONE32, b = NONE32; int c = -1, d = -1, e = -1; long n = -1, n1 = -1, n2 = -1;
        int beatsBA147 = -1;      // 0.147.0 M2 (review NIT 6): our beats from B to A (-1 unknown)
        int end118 = -1, secs118 = -1;      // 0.147.0 M3: event 118 byte 39 (2 complete, 0 stopped, 3 failed; -1 unknown) and byte 3 (seconds of its window done); has118 = a complete window only (StrapDecode.trustIn)
        // event 119
        boolean has119; long n119 = -1, n1x119 = -1, n2x119 = -1;
        // the strap's lead-on index c (A604.5; 1 = contact from the first sample)
        int leadOnC = -1;
        // ours
        int ourN1 = -1;                         // our beats in [B, 30289) on the lead-on clock
        double ourHr = Double.NaN;              // our heart rate over [B, B + 29 s] (or the reading's)
        boolean ourHrWindow;                    // 0.110.1 (F1): ourHr is ours over the strap's window (StrapDecode.Win), not the reading's
        double ourRmssdWin = Double.NaN;        // 0.110.1 (F1): our RMSSD over the strap's window B to B + 29 s, our NN set (StrapDecode.windowRmssd)
        int ourRmssdWinPairs = -1;
        double ourRmssd = Double.NaN;           // our RMSSD (NN set)
        double noiseUv = Double.NaN;            // windowNoise(): verdict-run 8-25 Hz noise between beats
        double lobeShare = Double.NaN;          // secondLobeShare()
        double optHr = Double.NaN, optCv = Double.NaN; int optN = -1;      // R18 optical pulse over [B, B + 29 s]
        int optHow, optKept;      // 0.148.0 A: StrapDecode.OPT_HOW_MEAN / MEDIAN / STRAP_HR (how optHr was made); FIX ROUND NIT-1: the intervals the median used (stand-ins left out)
        int ourBeatsAfterB = -1;                // our beats after B inside unbroken contact (HRV release text)
        boolean noHeart;                        // 0.109.0 round 3 (X7d): the app judged the reading not a heartbeat or found no heart rate (HEADLINE_NEEDS_HEART)

        boolean noBeats() { return has118 && a == NONE32 && b == NONE32; }
        boolean ok118() { return has118 && !noBeats() && b != NONE32; }
        boolean realE() { return e > 0 && e != 0xFFFF && e != 0x7FFF && e != 0x8000; }      // 0.147.0 M3: not a placeholder
    }

    static final class Verdict {
        int level = TRUST_NA;
        boolean z1, z1Noise, z1Lobe;            // Z1 I1 as registered (noise OR lobe); only z1Noise acts alone (Y2: a second lobe alone is not sufficient)
        boolean z1Acts;                         // 0.110.1 (F1): z1Noise that may act (no usable event 118, or a direct sign beside it; Z1_NEEDS_DIRECT)
        boolean hrvOff;                         // 0.110.1 (F1): HRV-only direct sign: strap HRV vs ours over its window (HRV_DIRECT); sets 'less reliable' for its HRV, not its HR
        boolean n2Short, n1Extra, hrOff, direct; // 0.110.1 (F1): direct signs: 118 n2 < n1 - 1, n1 above ours (EXTRA rule), HR byte off ours over its window; direct = any of them or C / E, D / E
        boolean ceExtra, deDrop;                // X4-R1, X4-R3
        boolean underCount;                     // X2 I1
        boolean opticalExtra;                   // X6 I4: strap above a regular optical pulse that our ECG matches
        boolean opticalAgrees;                  // strap HR byte, a regular optical pulse and our ECG all within 2 bpm (as 1795902605: its 6 is not a rate effect)
        double ce = Double.NaN, de = Double.NaN, optGap = Double.NaN;
        int checks;                             // how many of the four checks (Z1, X4, X6, X2) had their inputs
        boolean showOurHr, showOurHrv;          // display rule: put ours first, the strap's value as "less reliable here"
        boolean strapHrOk, strapHrvOk;          // the strap's value may be shown as is
        boolean extraBeatsWords;                // the report says "the strap likely counted extra beats"
        String headline = "";
        final List<String[]> rows = new ArrayList<>();      // {label, text}

        /** "label: text" lines. */
        List<String> lines() { List<String> o = new ArrayList<>(); for (String[] r : rows) o.add(r[0] + ": " + r[1]); return o; }
        /** Only the trust rows (checks 1-4: Strap trust, Noise and double peaks, Strap beat heights, Strap heart rate vs your pulse, Beat count), for a card that already
         *  explains byte 26, the clock and the HRV release itself (StrapDecode.rows). */
        List<String[]> trustRows() { List<String[]> o = new ArrayList<>(); for (String[] r : rows) if (Arrays.asList(TRUST_LABELS).contains(r[0])) o.add(r); return o; }
    }

    // ======================================================================== the verdict

    /** Never throws; a failure gives level TRUST_NA and one row saying so. */
    static Verdict evaluate(In in) {
        Verdict v = new Verdict();
        if (in == null) { v.headline = "No strap fields for this reading."; return v; }
        try { decide(in, v); text(in, v); }
        catch (Throwable t) { v.level = TRUST_NA; v.rows.clear(); v.headline = ""; v.rows.add(new String[] { "Strap trust", "not available (" + t.getClass().getSimpleName() + ")" }); }
        return v;
    }

    static void decide(In in, Verdict v) {
        v.z1Noise = !Double.isNaN(in.noiseUv) && in.noiseUv > NOISE_UV;
        v.z1Lobe = !Double.isNaN(in.lobeShare) && in.lobeShare > LOBE_SHARE;
        v.z1 = v.z1Noise || v.z1Lobe;
        // was: if (in.ok118() && in.e > 0 && in.e != 0xFFFF) {      // 0.147.0 M3 (was)
        if (in.ok118() && in.realE() && in.end118 != 0 && in.end118 != 3) {      // 0.147.0 M3: never from a placeholder E or a stopped / failed window
            if (in.c >= 0) { v.ce = in.c / (double) in.e; v.ceExtra = v.ce < CE_EXTRA; }
            if (in.d >= 0) { v.de = in.d / (double) in.e; v.deDrop = v.de >= DE_DROP; }
        }
        boolean regular = opticalOk(in) && !Double.isNaN(in.optCv) && in.optCv < OPT_CV_MAX;
        if (opticalOk(in) && in.hrByte > 0) {
            v.optGap = in.hrByte - in.optHr;
            boolean oursAgree = !Double.isNaN(in.ourHr) && Math.abs(in.ourHr - in.optHr) <= OPT_GAP_BPM;
            v.opticalExtra = v.optGap > OPT_GAP_BPM && regular && oursAgree;
            v.opticalAgrees = Math.abs(v.optGap) <= OPT_GAP_BPM && regular && oursAgree;
        }
        // X2 I1, with two B4 guards (post hoc on the corpus: X2's rule alone fires on 2 of 96 heart readings, both false, LabD unchanged 2 of 2 / 0 of 36):
        // the strap's own HR byte must be low too or absent (it is 60000 / its mean beat gap, A603.4), and a regular optical pulse, where there is one, must confirm our rate
        v.underCount = in.ok118() && in.n1 > 0 && in.ourN1 >= 0 && in.ourN1 >= UNDERCOUNT * in.n1
                && (in.hrByte <= 1 || Double.isNaN(in.ourHr) || in.hrByte < in.ourHr / UNDER_HR)
                && (!regular || (!Double.isNaN(in.ourHr) && Math.abs(in.ourHr / in.optHr - 1) <= UNDER_OPT));
        boolean hrRel = in.hrByte > 0 && in.result != 2;
        boolean hrvRel = hrvReleased(in.hrvByte);
        // 0.110.1 (F1): the direct signs in event 118 / our window; with a usable 118 the Z1 noise flag acts only beside one of them (Z1_NEEDS_DIRECT)
        v.n2Short = in.ok118() && in.n1 > 0 && in.n2 >= 0 && in.n2 < in.n1 - 1;
        v.n1Extra = in.ok118() && in.ourN1 >= 0 && (in.n1 >= in.ourN1 + 2 || (in.n1 > in.ourN1 && v.ceExtra));
        v.hrOff = hrRel && in.ourHrWindow && !Double.isNaN(in.ourHr) && Math.abs(in.hrByte - in.ourHr) > HR_DIRECT_BPM;
        v.direct = v.n2Short || v.ceExtra || v.deDrop || v.n1Extra || v.hrOff;
        v.z1Acts = v.z1Noise && (!Z1_NEEDS_DIRECT || !in.ok118() || v.direct);
        v.hrvOff = HRV_DIRECT && hrvRel && !Double.isNaN(in.ourRmssdWin) && Math.abs(in.hrvByte - in.ourRmssdWin) > Math.max(HRV_DIRECT_MS, HRV_DIRECT_FRAC * in.ourRmssdWin);
        // C / E is the extra-beat flag to rely on (X4-R1; X5: extras are not mainly near-QRS); the second-lobe share alone does not act (Y2), it only adds words
        final boolean uc = OPT_UNDER_ACT && v.underCount, oe = OPT_UNDER_ACT && v.opticalExtra;      // 0.109.0 (X7b-5a)
        v.showOurHr = v.z1Acts || v.ceExtra || uc || oe;
        v.showOurHrv = v.z1Acts || v.ceExtra || v.deDrop || uc || v.hrvOff;
        v.strapHrOk = hrRel && !v.showOurHr;
        v.strapHrvOk = hrvRel && !v.showOurHrv;
        // "counted extra beats" only where the 118 record (C / E) or the optical pulse points to them AND its n1 is above our count (Y3: a 118 n2 deficit on clean
        // readings is a hidden interval drop with no detection change, 8 of 9), never against a matching pulse (1795902605)
        v.extraBeatsWords = !uc && !v.opticalAgrees && (v.ceExtra || oe) && moreThanOurs(in) && extraAllowed(in, v);
        boolean any = v.z1Acts || v.ceExtra || v.deDrop || uc || oe || v.hrvOff;
        v.checks = (Double.isNaN(in.noiseUv) && Double.isNaN(in.lobeShare) ? 0 : 1) + (Double.isNaN(v.ce) && Double.isNaN(v.de) ? 0 : 1)
                + (Double.isNaN(v.optGap) ? 0 : 1) + (in.ok118() && in.n1 > 0 && in.ourN1 >= 0 ? 1 : 0);
        v.level = any ? TRUST_LOW : v.checks > 0 && (hrRel || hrvRel) ? TRUST_OK : TRUST_NA;
    }

    /** The strap's n1 above our beat count in the same window (ours known). */
    static boolean moreThanOurs(In in) { return in.ok118() && in.ourN1 >= 0 && in.n1 > in.ourN1; }

    /** 0.109.0 (X7b-5c): 'extra beats' words allowed: n1 >= ours + 2, or n1 > ours with C / E < 0.85; never when the strap's HR = a regular optical pulse = ours. */
    static boolean extraAllowed(In in, Verdict v) {
        if (!EXTRA_WORD_RULE) return true;
        if (v.opticalAgrees) return false;
        return in.ok118() && in.ourN1 >= 0 && (in.n1 >= in.ourN1 + 2 || (in.n1 > in.ourN1 && v.ceExtra));
    }

    static boolean opticalOk(In in) { return !Double.isNaN(in.optHr) && in.optHr > 0 && (in.optN < 0 || in.optN >= OPT_MIN_N); }
    static boolean hrvReleased(int hrv) { return hrv > 0 && hrv != 0xFFFF; }

    // ======================================================================== words

    static void text(In in, Verdict v) {
        Locale L = Locale.UK;
        List<String> why = new ArrayList<>();
        if (v.z1Acts) why.add("trust-check noise over its limit");      // 0.110.1 (F1): its own name; not the 'noise between beats' figure under the grade
        if (v.z1Lobe && (v.z1Acts || v.ceExtra || v.deDrop)) why.add("a second sharp peak after the QRS on some beats");
        if (v.ceExtra) why.add("its smallest beat far below its average (" + (moreThanOurs(in) && extraAllowed(in, v) ? "extra detections" : "a misplaced detection") + ")");
        if (v.deDrop) why.add("its largest beat far above its average (intervals left out of its rhythm check)");
        if (v.hrvOff) why.add(String.format(L, "its HRV differs from ours over its window: %d vs %.0f ms", in.hrvByte, in.ourRmssdWin));      // 0.110.1 (F1)
        if (OPT_UNDER_ACT && v.opticalExtra) why.add("its heart rate above your wrist pulse");
        if (OPT_UNDER_ACT && v.underCount) why.add("it counted far fewer beats than we did");
        String ours = oursText(in);

        // headline
        if (in.result == 2) {
            String r = reasons(in.mask);
            v.headline = "The strap said unreadable (2)" + (r.isEmpty() ? "" : ": " + r) + "." + (v.level == TRUST_LOW ? " Its fields are also less reliable here (" + join(why) + ")." : "");
        } else if (v.level == TRUST_LOW) {
            String lead = OPT_UNDER_ACT && v.underCount ? "The strap missed beats" : v.extraBeatsWords ? "The strap likely counted extra beats"
                    : v.showOurHr ? "The strap's own heart rate and HRV are less reliable on this reading" : v.deDrop ? "The strap left some intervals out of its rhythm check, so its HRV is less reliable on this reading"
                    : "The strap's own HRV is less reliable on this reading";      // 0.110.1 (F1): HRV-only sign (hrvOff)
            if (!v.showOurHr && !v.deDrop && v.hrvOff) v.headline = lead + " (" + join(why) + ")." + (in.hrByte > 0 && in.result != 2 ? " Its heart rate, " + in.hrByte + " bpm, can be used." : "");
            else v.headline = lead + " (" + join(why) + ")." + (ours.isEmpty() ? " Our own values are not available." : " Shown instead: " + ours + ".");
        } else if (v.level == TRUST_OK) {
            v.headline = "No sign that the strap's beat count went wrong on this reading" + strapValues(in) + ".";
        } else if (in.result != 0 || in.has118) {
            v.headline = v.checks == 0 ? "The strap's own fields could not be checked on this reading (no clean run and no event 118 to compare)." : "The strap released no heart rate or HRV to check.";
        } else v.headline = "No strap fields for this reading.";
        if (HEADLINE_NEEDS_HEART && in.noHeart) { v.headline = ""; v.extraBeatsWords = false; }      // 0.109.0 round 3 (X7d): no headline without a heart
        else v.rows.add(new String[] { "Strap trust", v.headline });

        // (1) Z1
        if (!Double.isNaN(in.noiseUv) || !Double.isNaN(in.lobeShare)) {
            StringBuilder s = new StringBuilder();
            if (!Double.isNaN(in.noiseUv)) s.append(String.format(L, "trust-check noise (8-25 Hz RMS between beats over the strap's last 30 s run; not the 'noise between beats' figure under the grade) %.1f uV (%s %.2f)", in.noiseUv, v.z1Noise ? "over" : "limit", NOISE_UV));
            if (!Double.isNaN(in.lobeShare)) s.append(s.length() > 0 ? "; " : "").append(String.format(L, "beats with a second sharp peak 40-160 ms after the QRS %.2f %% (%s %.2f %%)", 100 * in.lobeShare, v.z1Lobe ? "over" : "limit", 100 * LOBE_SHARE));
            if (v.z1Noise && !v.z1Acts) { String nd = noDirectText(in); s.append(". No direct sign beside it").append(nd.isEmpty() ? "" : " (" + nd + ")").append(", so on its own it sets no trust warning here."); }      // 0.110.1 (F1): a number row only
            else if (v.z1Noise) s.append(". Either one over its limit goes with the strap leaving intervals out of its rhythm check: on earlier readings with this flag it had left some out 24 of 30 times (2 of 19 without); its heart rate was within 1 bpm of a chest strap 2 of 10 times (ours 10 of 10), its HRV within 2 ms 2 of 7 (ours 7 of 9).");
            else if (v.z1Lobe) s.append(v.ceExtra || v.deDrop ? ". The second peaks fit the strap's own beat-height record below." : ". Trust-check noise under its limit: a second peak on its own does not show that the strap went wrong.");
            else s.append(". Both under their limits: on earlier unflagged readings the strap's heart rate and HRV were within 1 bpm / 2 ms of a chest strap 7 of 10 times.");
            v.rows.add(new String[] { "Noise and double peaks", cap(s.toString()) });
        }
        // (2) X4 C / E, D / E
        if (!Double.isNaN(v.ce) || !Double.isNaN(v.de)) {
            // was: StringBuilder s = new StringBuilder(String.format(L, "smallest / average / largest beat in event 118: C %d, E %d, D %d uV", in.c, in.e, in.d));      // 0.147.0 S4 (was)
            StringBuilder s = new StringBuilder(String.format(L, "smallest / typical (median) / largest beat in event 118: C %d, E %d, D %d uV", in.c, in.e, in.d));      // 0.147.0 S4
            if (!Double.isNaN(v.ce)) s.append(String.format(L, "; C / E %.2f", v.ce));
            if (!Double.isNaN(v.de)) s.append(String.format(L, ", D / E %.2f", v.de));
            if (v.ceExtra) s.append(String.format(L, ". C / E under %.2f: %s%s (such faults 23 of 30 flagged, 2 of 19 false; every 6 flagged, 7 of 7)", CE_EXTRA,
                    moreThanOurs(in) ? String.format(L, "it counted extra beats (n1 %d, ours %d)", in.n1, in.ourN1)
                            : in.ok118() && in.ourN1 >= 0 ? "one of the beats it measured sits off the QRS (a misplaced detection); its beat count is not above ours" : "an extra or misplaced detection in its beat set",
                    v.opticalAgrees ? "; its heart rate still matches your pulse and our ECG here" : moreThanOurs(in) ? ", so its heart rate is likely too high" : ""));
            if (v.deDrop) s.append(String.format(L, ". D / E %.2f or more: it left some intervals out of its rhythm check, so its HRV uses fewer of them and comes late (17 of 26 found, 2 of 23 false; its HRV within 2 ms of ours 5 of 14 flagged vs 19 of 28 not)", DE_DROP));
            if (!v.ceExtra && !v.deDrop) s.append(" (both inside their limits: no sign in its own record of extra beats or intervals left out)");
            v.rows.add(new String[] { "Strap beat heights", s.append('.').toString() });
        }
        // (3) X6 optical
        if (opticalOk(in) && in.hrByte > 0 && in.result != 2) {
            String how148 = in.optHow == StrapDecode.OPT_HOW_STRAP_HR ? "the strap's per-second pulse rate, its " : in.optHow == StrapDecode.OPT_HOW_MEDIAN ? "median of " : "";      // 0.148.0 A
            String uneven148 = in.optHow == StrapDecode.OPT_HOW_STRAP_HR ? " too uneven to average" : "";      // 0.148.0 A
            String base = String.format(L, "your wrist pulse %.1f bpm over the strap's window B to B + 29 s%s; the strap's heart rate %d (%+.1f)",
                    // was: in.optHr, in.optN > 0 || !Double.isNaN(in.optCv) ? " (" + (in.optN > 0 ? in.optN + " optical intervals" : "") + (in.optN > 0 && !Double.isNaN(in.optCv) ? ", " : "") + (!Double.isNaN(in.optCv) ? String.format(L, "spread %.1f %%", 100 * in.optCv) : "") + ")" : "", in.hrByte, v.optGap);      // 0.148.0 A (was)
                    in.optHr, in.optN > 0 || !Double.isNaN(in.optCv) ? " (" + how148 + (in.optN > 0 ? (in.optHow == StrapDecode.OPT_HOW_MEDIAN && in.optKept > 0 ? in.optKept + " of " + in.optN : String.valueOf(in.optN)) + " optical intervals" + uneven148 : "") + (in.optN > 0 && !Double.isNaN(in.optCv) ? ", " : "") + (!Double.isNaN(in.optCv) ? String.format(L, "spread %.1f %%", 100 * in.optCv) : "") + ")" : "", in.hrByte, v.optGap);      // 0.148.0 A: how the pulse was made (OPT2); FIX ROUND NIT-1 (REVIEW148C): the median counts the intervals it used (optKept of optN)
            String tail;
            if (!OPT_UNDER_ACT && v.opticalExtra) tail = String.format(L, ". Your pulse %.0f bpm, our ECG %.0f bpm", in.optHr, in.ourHr);      // 0.109.0 (X7b-5a): numbers only
            else if (v.opticalExtra) tail = String.format(L, ". Your pulse and our ECG agree (%.0f and %.0f bpm), the strap is above both%s (with a chest strap this test caught every strap rate above it, 5 of 5, 1 false of 15)", in.optHr, in.ourHr,
                    moreThanOurs(in) ? ": it counted extra beats" : ": its rate is too high");
            else if (v.optGap > OPT_GAP_BPM) tail = !Double.isNaN(in.optCv) && in.optCv >= OPT_CV_MAX ? ". The optical pulse itself was uneven, so it does not settle which is right" : ". Our ECG rate does not match the pulse either, so it does not settle which is right";
            else if (v.optGap < -OPT_GAP_BPM) tail = ". The strap is below your pulse: missed beats or an uneven optical pulse";
            else tail = String.format(L, ". They agree within %.0f bpm (sinus readings: median -0.2 bpm, over 2 bpm 6 of 67; inconclusive 6: +6.3, 11 of 12)", OPT_GAP_BPM);
            v.rows.add(new String[] { "Strap heart rate vs your pulse", cap(base + tail) + "." });
        }
        // (4) X2 undercount
        if (in.ok118() && in.n1 > 0 && in.ourN1 >= 0) {
            String s = String.format(L, "beats from B to 30.3 s on its clock: strap n1 %d, ours %d", in.n1, in.ourN1);
            if (!OPT_UNDER_ACT && v.underCount) s += String.format(L, ". Ours are %.1f times its count", in.ourN1 / (double) in.n1);      // 0.109.0 (X7b-5a): numbers only
            else if (EXTRA_WORD_RULE && in.n1 == in.ourN1 + 1) s += ". The strap's beat count is one above ours";      // 0.109.0 (X7b-5c)
            else if (v.underCount) s += String.format(L, ". Ours are %.1f times its count (limit %.1f): the strap missed beats, most likely small ones between big ones, so its heart rate, verdict and HRV are replaced by ours (the lab test with small alternate beats: 2 of 2 found, 0 false of 36)", in.ourN1 / (double) in.n1, UNDERCOUNT);
            else if (in.n1 - in.ourN1 >= 2) s += String.format(L, ". The strap counted %d more: extra detections%s", in.n1 - in.ourN1, in.result == 6 ? ", which give the 6 (each one splits a beat gap into two uneven ones)" : "");
            v.rows.add(new String[] { "Beat count", cap(s) + "." });
        }
        // (5) byte 26
        if (in.result == 2 || in.mask > 0) v.rows.addAll(reasonRows(in.mask));
        // (6) lead-on clock
        v.rows.addAll(clockRows(in));
        // (7) HRV
        v.rows.add(new String[] { "Strap HRV", hrvText(in, v) });
    }

    static String oursText(In in) {
        Locale L = Locale.UK;
        if (in.ourHrWindow && !Double.isNaN(in.ourHr)) {      // 0.110.1 (F1): say which span, so it does not look like a second headline rate
            // was: String h = String.format(L, "ours over the strap's 30 s window, %.0f bpm", in.ourHr);      // 0.147.0 TV (was)
            String h = String.format(L, "ours over the strap's first 30-s window, %.0f bpm", in.ourHr);      // 0.147.0 TV: which window (audit text S17)
            return Double.isNaN(in.ourRmssd) ? h : h + String.format(L, ", and the report's RMSSD, %.0f ms", in.ourRmssd);
        }
        String h = Double.isNaN(in.ourHr) ? "" : String.format(L, "%.0f bpm", in.ourHr);
        String r = Double.isNaN(in.ourRmssd) ? "" : String.format(L, "RMSSD %.0f ms", in.ourRmssd);
        String s = h.isEmpty() ? r : r.isEmpty() ? h : h + ", " + r;
        return s.isEmpty() ? "" : "ours, " + s;
    }

    /** 0.110.1 (F1): the direct checks that were made and found nothing, for the Z1 row when Z1 alone does not act. */
    static String noDirectText(In in) {
        Locale L = Locale.UK;
        List<String> o = new ArrayList<>();
        if (in.n1 > 0 && in.n2 >= 0) o.add(String.format(L, "event 118 n2 %d of n1 %d: no interval left out", in.n2, in.n1));
        // was: if (in.e > 0 && in.e != 0xFFFF && in.c >= 0 && in.d >= 0) o.add("C / E and D / E inside their limits");      // 0.147.0 M3 (was)
        if (in.realE() && in.c >= 0 && in.d >= 0) o.add("C / E and D / E inside their limits");      // 0.147.0 M3
        if (in.ourN1 >= 0) o.add(String.format(L, "its beat count %d, ours %d", in.n1, in.ourN1));
        if (in.ourHrWindow && in.hrByte > 0 && in.result != 2 && !Double.isNaN(in.ourHr)) o.add(String.format(L, "its heart rate %d, ours %.0f over its window (within %.0f bpm)", in.hrByte, in.ourHr, HR_DIRECT_BPM));
        return String.join("; ", o);
    }

    static String strapValues(In in) {
        String h = in.hrByte > 0 && in.result != 2 ? "its heart rate " + in.hrByte + " bpm" : "";
        String r = hrvReleased(in.hrvByte) ? "HRV " + in.hrvByte + " ms" : "";
        String s = h.isEmpty() ? r : r.isEmpty() ? h : h + ", " + r;
        return s.isEmpty() ? "" : ": " + s + " can be used";
    }

    // ======================================================================== (5) byte 26

    static final String[] REASON = { "low amplitude", "significant noise", "unstable signal", "not enough data" };
    static final String[] REASON_PLAIN = {
        // was: "the beats were too small (median 5-25 Hz beat peak under about 126 uV, 88 of 90)",      // 0.147.0 S9 (was)
        // was: "too much noise for the size of the beats (86 of 90; fast rates also involved)",      // 0.147.0 S9 (was)
        // was: "the signal kept changing (on lab inputs only; both natural ankle readings missed)",      // 0.147.0 S9 (was)
        // was: "too few beats or no settled quality in its run (8 of 8 had N = 0; needs its own beat list)" };      // 0.147.0 S9 (was)
        "the beats were too small (likely: the median 5-25 Hz swing of its last 30 s under about 176 uV; seen clear at 254 and above, 355 of 355 held)",      // 0.147.0 S9 (ECGSTAT 1, INFERRED)
        "too much noise for the size of the beats (not settled; best guess: its smallest beat at or under about 585 uV, 94 %)",      // 0.147.0 S9
        "the signal kept changing (not settled; best guess: 8 or fewer accepted intervals, 93 %)",      // 0.147.0 S9
        "too few beats in its run (not settled; best guess: its beats under about a fifth of N, 98 %)" };      // 0.147.0 S9

    /** "low amplitude, significant noise" or "" for no bit. */
    static String reasons(int mask) {
        if (mask <= 0) return "";
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 4; i++) if ((mask & (1 << i)) != 0) s.append(s.length() > 0 ? ", " : "").append(REASON[i]);
        if ((mask & ~15) != 0) s.append(s.length() > 0 ? ", " : "").append("other bits 0x").append(Integer.toHexString(mask & ~15));
        return s.toString();
    }

    static List<String[]> reasonRows(int mask) {
        List<String[]> o = new ArrayList<>();
        // was: if (mask <= 0) { o.add(new String[] { "Why unreadable", "no reason bit set in byte 26 (every earlier 2 had one, 29 of 29)." }); return o; }      // 0.147.0 M2 (was)
        if (mask <= 0) { o.add(new String[] { "Why unreadable", "no reason bit set in byte 26 (a 2 has always come with a reason bit so far)." }); return o; }      // 0.147.0 M2
        for (int i = 0; i < 4; i++) if ((mask & (1 << i)) != 0)
            o.add(new String[] { "Why unreadable: " + REASON[i], cap(REASON_PLAIN[i]) + ". Bit " + i + " of byte 26, named in OpenStrap (rev21 s100.1)." });
        if ((mask & ~15) != 0) o.add(new String[] { "Why unreadable: other bits", "0x" + Integer.toHexString(mask & ~15) + ", never seen before." });
        // was: o.add(new String[] { "Which run", "the reasons describe the strap's LAST 30 s run, which starts later than the window of events 118 / 119 after a contact reset (16 of 29)." });      // 0.147.0 M2 (was)
        o.add(new String[] { "Which run", "the reasons describe the strap's LAST 30 s run, which starts later than the window of events 118 / 119 after a contact reset." });      // 0.147.0 M2
        return o;
    }

    // ======================================================================== (6) lead-on clock

    /** A604.5: strap ms (118 clock) of stream sample k for lead-on index c. */
    static double strapMs(double k, int c) { return MS0 + 2.0 * k - 2.0 * (Math.max(1, c) - 1); }
    /** The stream sample of strap ms t. */
    static double streamSample(double ms, int c) { return (ms - MS0) / 2.0 + (Math.max(1, c) - 1); }
    /** Seconds after the first stored sample of strap ms t. */
    static double secondsAfterFirst(double ms, int c) { return 2.0 * streamSample(ms, c) / 1000.0; }

    static List<String[]> clockRows(In in) {
        List<String[]> o = new ArrayList<>();
        if (!in.ok118() || in.leadOnC < 1) return o;
        Locale L = Locale.UK;
        String lead = in.leadOnC > 1 ? String.format(L, "contact settled %.2f s after the first sample (c = %d), so its clock starts %.2f s late", 2.0 * (in.leadOnC - 1) / 1000.0, in.leadOnC, 2.0 * (in.leadOnC - 1) / 1000.0)
                : "contact from the first sample (c = 1), no shift";
        o.add(new String[] { "The strap's clock", "starts when contact settles: strap ms of sample k = 541 + 2k - 2(c - 1); " + lead + "." });
        // was: String b = String.format(L, "B = %d ms on its clock = %.2f s after the first sample: the first beat of its 30 s window", in.b, secondsAfterFirst(in.b, in.leadOnC));      // 0.147.0 TV (was)
        String b = String.format(L, "B = %d ms on its clock = %.2f s after the first sample: the first beat of its first 30-s window", in.b, secondsAfterFirst(in.b, in.leadOnC));      // 0.147.0 TV
        if (in.a != NONE32 && in.a >= in.b) {
            // was: b += String.format(L, "; A = %d ms = %.2f s, %d ms after B: the end of its first ACCEPTED interval", in.a, secondsAfterFirst(in.a, in.leadOnC), in.a - in.b);      // 0.147.0 C3 (was)
            b += String.format(L, "; A = %d ms = %.2f s, %d ms after B: likely the end of its first ACCEPTED interval", in.a, secondsAfterFirst(in.a, in.leadOnC), in.a - in.b);      // 0.147.0 C3: INFERRED
            if (!Double.isNaN(in.ourHr) && in.ourHr > 0) {
                long skip = Math.round((in.a - in.b) / (60000.0 / in.ourHr)) - 1;
                b += skip > 0 ? String.format(L, ", so it left out about %d leading interval%s (estimated at our rate)", skip, skip == 1 ? "" : "s") : " (none left out at the start)";
            }
        }
        o.add(new String[] { "B and A", b + "." });
        return o;
    }

    // ======================================================================== (7) HRV

    /** D119 = (118 n1 - 2) - 119 n2 (lost adjacent pairs); -1 when unknown. */
    static long d119(In in) { return in.ok118() && in.has119 && in.n1 >= 2 && in.n2x119 >= 0 ? Math.max(0, (in.n1 - 2) - in.n2x119) : -1; }

    static String hrvText(In in, Verdict v) {
        Locale L = Locale.UK;
        long dd = d119(in);
        if (hrvReleased(in.hrvByte)) {
            // was: String s = in.hrvByte + " ms: the RMSSD of 31 adjacent-pair differences of the intervals it accepted, first released at beat B + 32 + D119" + (dd >= 0 ? " (D119 = " + dd + ")" : "") + "";      // 0.147.0 T2 (was)
            String s = in.hrvByte + " ms: " + StrapBeatCheck.HRV_RULE;      // 0.147.0 T2: the superseded rule text replaced (ECGH10B 1)
            if (v.hrvOff) s += String.format(L, "; less reliable here: ours over its window %.0f ms (%d pairs)", in.ourRmssdWin, in.ourRmssdWinPairs);      // 0.110.1 (F1)
            else if (v.showOurHrv) s += !Double.isNaN(in.ourRmssd) ? String.format(L, "; less reliable here, ours %.0f ms", in.ourRmssd) : "; less reliable here";
            return s + ".";
        }
        // was: if (in.result == 2) return "not released (65535): a 2 always carries HRV 65535 in its verdict record (29 of 29).";      // 0.147.0 M2 (was)
        if (in.result == 2) return "not released (65535): a 2 always carries HRV 65535 in its verdict record (93 of 93 held); a value it sends after the verdict is not used.";      // 0.147.0 M2 / S3
        // was: if (!in.has118) return "not released (65535); no event 118 to say why.";      // 0.147.0 M3 (was)
        if (!in.has118) return in.end118 == 0 ? "not released (65535): the strap's window was stopped after " + Math.max(0, in.secs118) + " s, before its check finished." : in.end118 == 3 ? "not released (65535): the strap's window failed (no contact run long enough to start it)." : "not released (65535); no event 118 to say why.";      // 0.147.0 M3
        if (in.noBeats()) return "not released (65535): the strap found no first beat B.";
        // was: long need = RELEASE_BASE + Math.max(0, dd);      // 0.147.0 T2 (was)
        long need = StrapDecode.hrvNeed147(in.beatsBA147);      // 0.147.0 T2 / M2: about 31 kept intervals after A (the same helper as StrapDecode.hrvRows, review NIT 6): no D119 in the rule
        // was: String s = "not released (65535). It comes at the beat that completes the 31st adjacent pair of accepted intervals counted from B, beat B + 32 + D119; "      // 0.147.0 T2 (was)
        String s = "not released (65535). The first value comes about 31 kept beat intervals after A, the end of its first accepted interval (about beat B + 32 when none is left out)"      // 0.147.0 T2
                // was: + (dd >= 0 ? String.format(L, "D119 = (n1 - 2) - 119 n2 = (%d - 2) - %d = %d, so beat B + %d", in.n1, in.n2x119, dd, need) : "D119 unknown (no event 119), at least beat B + 32")      // 0.147.0 T2 (was)
                + (dd >= 0 ? String.format(L, "; D119 %d (what it counts is OPEN)", dd) : "")      // 0.147.0 T2
                // was: + ". Each interval left out costs two pairs (never early in 75 readings)";      // 0.147.0 T2 (was)
                + ". " + Character.toUpperCase(StrapBeatCheck.HRV_RULE.charAt(0)) + StrapBeatCheck.HRV_RULE.substring(1);      // 0.147.0 T2
        if (in.ourBeatsAfterB >= 0) s += in.ourBeatsAfterB >= need
                ? String.format(L, ". Contact held for %d beats after B, enough, yet none came: it left more intervals out after its window", in.ourBeatsAfterB)
                : String.format(L, ". Contact held for only %d beats after B; it needed %d", in.ourBeatsAfterB, need);
        return s + ".";
    }

    // ======================================================================== (1) the two measures

    /** scipy butter(2, [8, 25] Hz, 'band', fs 500) as second-order sections {b0, b1, b2, 1, a1, a2}. */
    static final double[][] BP_8_25 = {
        { 0.009884183769069532, 0.019768367538139063, 0.009884183769069532, 1.0, -1.738070250524083, 0.8074498208819249 },
        { 1.0, -2.0, 1.0, 1.0, -1.9031643937077067, 0.9155541480081073 } };
    /** scipy iirnotch(50, 30, fs 500). */
    static final double[][] NOTCH_50 = { { 0.9896361753628921, -1.6012649682336106, 0.9896361753628921, 1.0, -1.6012649682336106, 0.9792723507257841 } };
    /** scipy butter(1, [12, 40] Hz, 'band', fs 500): the D1 band (K3 det3). */
    static final double[][] BP_12_40 = { { 0.1509356344814382, 0.0, -0.1509356344814382, 1.0, -1.6335091435108535, 0.6981287310371236 } };
    static final double CLIP_UV = 8000;

    /**
     * M1 feat.py n825_ib: 8-25 Hz noise between beats over stream samples [i0, i1) (the strap's verdict run, progress start to the verdict record), x in uV.
     * x - median clipped to +-8000 uV, 50 Hz notch Q 30 and Butterworth-2 8-25 Hz, both zero-phase (scipy filtfilt / sosfiltfilt, odd padding); RMS over the samples
     * outside -150..+300 ms of every beat that lies at least 0.1 s inside the run (whole-run RMS when 500 or fewer samples are left). beats = sample indices on x's grid.
     * NaN samples are joined by straight lines. NaN when the run is under 1000 samples. Pure.
     */
    static double windowNoise(double[] x, int i0, int i1, int[] beats) {
        if (x == null) return Double.NaN;
        i0 = Math.max(0, i0); i1 = Math.min(x.length, i1);
        int n = i1 - i0;
        if (n < 1000) return Double.NaN;
        double[] xs = Arrays.copyOfRange(x, i0, i1);
        if (!fillNaN(xs)) return Double.NaN;
        double med = median(xs);
        for (int k = 0; k < n; k++) xs[k] = Math.max(-CLIP_UV, Math.min(CLIP_UV, xs[k] - med));
        double[] y = filtfilt(BP_8_25, filtfilt(NOTCH_50, xs));
        boolean[] keep = new boolean[n]; Arrays.fill(keep, true);
        if (beats != null) for (int bk : beats) {
            if (bk < i0 + FS / 10 || bk > i1 - 1 - FS / 10) continue;
            int k = bk - i0;
            for (int j = Math.max(0, k - 75); j < Math.min(n, k + 150); j++) keep[j] = false;
        }
        double ss = 0, sa = 0; int m = 0;
        for (int k = 0; k < n; k++) { double q = y[k] * y[k]; sa += q; if (keep[k]) { ss += q; m++; } }
        return m > 500 ? Math.sqrt(ss / m) : Math.sqrt(sa / n);
    }

    /**
     * Z1 z1_morph.py d1_dbl_share: the share of beats whose D1 feature has a second peak >= 0.5 x the main one at +40..+160 ms. D1 = (x - median, clipped +-8000 uV)
     * minus its first sample -> 10-sample moving average -> causal Butterworth-1 12-40 Hz -> negative first difference (K3 det3.feat). Main peak = argmax of D1 in
     * beat -20..+60 ms; beats whose main D1 value is not positive are left out. Beats used: more than 260 samples from either end and (contact given) contact over
     * -300..+298 ms. NaN with fewer than 8 such beats. x = the whole reading on one sample grid (uV), beats = indices on it, contact may be null. Pure.
     */
    static double secondLobeShare(double[] x, int[] beats, boolean[] contact) {
        if (x == null || beats == null) return Double.NaN;
        int n = x.length;
        int[] b = new int[beats.length]; int nb = 0;
        for (int j : beats) {
            if (j <= 260 || j >= n - 260) continue;
            if (contact != null) {
                boolean ok = true;
                for (int k = j - 150; k < j + 150; k++) if (k >= contact.length || !contact[k]) { ok = false; break; }
                if (!ok) continue;
            }
            b[nb++] = j;
        }
        if (nb < 8) return Double.NaN;
        double[] xc = x.clone();
        if (!fillNaN(xc)) return Double.NaN;
        double med = median(xc);
        for (int k = 0; k < n; k++) xc[k] = Math.max(-CLIP_UV, Math.min(CLIP_UV, xc[k] - med));
        double[] f = d1Feature(xc);
        int tot = 0, dbl = 0;
        for (int i = 0; i < nb; i++) {
            int j = b[i], jj = j - 10;
            for (int k = j - 10; k <= j + 30; k++) if (f[k] > f[jj]) jj = k;
            double fv = f[jj];
            if (!(fv > 0)) continue;
            tot++;
            double mx = Double.NEGATIVE_INFINITY;
            for (int k = jj + 20; k < jj + 80; k++) mx = Math.max(mx, f[k]);
            if (mx >= 0.5 * fv) dbl++;
        }
        return tot == 0 ? Double.NaN : dbl / (double) tot;
    }

    /** K3 det3.feat: causal 10-sample moving average of x - x[0] (zero state), Butterworth-1 12-40 Hz (zero state), negative first difference (f[0] = 0). */
    static double[] d1Feature(double[] x) {
        int n = x.length; double[] ma = new double[n];
        if (n == 0) return ma;
        double x0 = x[0];
        for (int k = 0; k < n; k++) { double s = 0; for (int i = Math.max(0, k - 9); i <= k; i++) s += 0.1 * (x[i] - x0); ma[k] = s; }
        double[] y = sosfilt(BP_12_40, ma, null);
        double[] f = new double[n];
        for (int k = 1; k < n; k++) f[k] = -(y[k] - y[k - 1]);
        return f;
    }

    // ======================================================================== helpers for the integrator (pure)

    /** The strap's verdict run in records {s, j}: j = the last record where the result byte turns non-zero; s = the last progress start (progress > 0 after 0) at or
     *  before j, or j - 29 when there is none or prog is null (A603.3: verdict = last progress start + 29 records, 172 of 172). null when there is no verdict. */
    static int[] verdictRun(int[] prog, int[] res) {
        if (res == null) return null;
        int j = -1;
        for (int k = 1; k < res.length; k++) if (res[k] != 0 && res[k] != res[k - 1]) j = k;
        if (j < 0) return null;
        int s = -1;
        if (prog != null) for (int k = 1; k <= j && k < prog.length; k++) if (prog[k] > 0 && prog[k - 1] == 0) s = k;
        if (s < 0) s = Math.max(0, j - 29);
        return new int[] { s, j };
    }

    /** Stream samples [i0, i1) of records s..j (inclusive) from the per-record stream start and count (records without samples skipped); null when none. */
    static int[] runSamples(int[] run, int[] recStream0, int[] recCount) {
        if (run == null || recStream0 == null || recCount == null) return null;
        int i0 = -1, i1 = -1;
        for (int r = Math.max(0, run[0]); r <= run[1] && r < recStream0.length; r++) {
            if (recStream0[r] < 0 || recCount[r] <= 0) continue;
            if (i0 < 0) i0 = recStream0[r];
            i1 = recStream0[r] + recCount[r];
        }
        return i0 < 0 ? null : new int[] { i0, i1 };
    }

    /** Strip indices (record * 500 + offset in the record) to stream indices; indices in no record are dropped. */
    static int[] stripToStream(int[] strip, int[] recStream0, int[] recCount) {
        if (strip == null || recStream0 == null || recCount == null) return new int[0];
        int[] o = new int[strip.length]; int m = 0;
        for (int i : strip) {
            int r = i / FS, off = i - r * FS;
            if (i < 0 || r >= recStream0.length || recStream0[r] < 0 || off >= recCount[r]) continue;
            o[m++] = recStream0[r] + off;
        }
        return Arrays.copyOf(o, m);
    }

    /** Contact per sample from head flags: bit 0 = contact off, bit 3 = no sample (StrapDecode.HF_OFF / HF_NONE). */
    static boolean[] contactFromFlags(byte[] hf) {
        if (hf == null) return null;
        boolean[] c = new boolean[hf.length];
        for (int k = 0; k < hf.length; k++) c[k] = (hf[k] & 9) == 0;
        return c;
    }

    // ======================================================================== filters (scipy-exact forms)

    /** Direct form II transposed second-order sections {b0, b1, b2, 1, a1, a2}; zi = per-section initial state {z0, z1} or null for zero. */
    static double[] sosfilt(double[][] sos, double[] x, double[][] zi) {
        double[] y = x.clone();
        for (int s = 0; s < sos.length; s++) {
            double b0 = sos[s][0], b1 = sos[s][1], b2 = sos[s][2], a1 = sos[s][4], a2 = sos[s][5];
            double z0 = zi == null ? 0 : zi[s][0], z1 = zi == null ? 0 : zi[s][1];
            for (int k = 0; k < y.length; k++) {
                double xi = y[k], yo = b0 * xi + z0;
                z0 = b1 * xi - a1 * yo + z1;
                z1 = b2 * xi - a2 * yo;
                y[k] = yo;
            }
        }
        return y;
    }

    /** scipy sosfilt_zi: steady-state initial conditions for a unit step. */
    static double[][] sosfiltZi(double[][] sos) {
        double[][] zi = new double[sos.length][2]; double scale = 1;
        for (int s = 0; s < sos.length; s++) {
            double b0 = sos[s][0], b1 = sos[s][1], b2 = sos[s][2], a1 = sos[s][4], a2 = sos[s][5];
            double B0 = b1 - a1 * b0, B1 = b2 - a2 * b0;
            double z0 = (B0 + B1) / (1 + a1 + a2), z1 = B1 - a2 * z0;
            zi[s][0] = scale * z0; zi[s][1] = scale * z1;
            scale *= (b0 + b1 + b2) / (1 + a1 + a2);
        }
        return zi;
    }

    /** scipy sosfiltfilt / filtfilt with the defaults: odd extension of 3 x (2 x sections + 1) samples, steady-state initial conditions, forward then backward. */
    static double[] filtfilt(double[][] sos, double[] x) {
        int n = x.length, zb = 0, za = 0;
        for (double[] s : sos) { if (s[2] == 0) zb++; if (s[5] == 0) za++; }
        int edge = 3 * (2 * sos.length + 1 - Math.min(zb, za));
        if (n <= edge) return x.clone();
        double[] e = new double[n + 2 * edge];
        for (int i = 0; i < edge; i++) e[i] = 2 * x[0] - x[edge - i];
        System.arraycopy(x, 0, e, edge, n);
        for (int i = 0; i < edge; i++) e[edge + n + i] = 2 * x[n - 1] - x[n - 2 - i];
        double[][] zi = sosfiltZi(sos);
        double[] y = sosfilt(sos, e, scaled(zi, e[0]));
        double[] r = new double[y.length];
        for (int i = 0; i < y.length; i++) r[i] = y[y.length - 1 - i];
        double[] z = sosfilt(sos, r, scaled(zi, r[0]));
        double[] o = new double[n];
        for (int i = 0; i < n; i++) o[i] = z[z.length - 1 - edge - i];
        return o;
    }

    static double[][] scaled(double[][] zi, double v) { double[][] o = new double[zi.length][2]; for (int s = 0; s < zi.length; s++) { o[s][0] = zi[s][0] * v; o[s][1] = zi[s][1] * v; } return o; }

    /** NaN samples joined by straight lines (ends held); false when every sample is NaN. */
    static boolean fillNaN(double[] x) {
        int n = x.length, first = -1;
        for (int k = 0; k < n; k++) if (!Double.isNaN(x[k])) { first = k; break; }
        if (first < 0) return false;
        for (int k = 0; k < first; k++) x[k] = x[first];
        int i = first;
        while (i < n) {
            if (!Double.isNaN(x[i])) { i++; continue; }
            int j = i; while (j < n && Double.isNaN(x[j])) j++;
            double a = x[i - 1], c = j < n ? x[j] : a;
            for (int k = i; k < j; k++) x[k] = a + (c - a) * (k - i + 1) / (j - i + 1);
            i = j;
        }
        return true;
    }

    /** numpy median (mean of the two middle values for an even count). */
    static double median(double[] v) {
        double[] a = v.clone(); Arrays.sort(a); int m = a.length / 2;
        return a.length == 0 ? Double.NaN : a.length % 2 == 1 ? a[m] : (a[m - 1] + a[m]) / 2.0;
    }

    static String join(List<String> w) {
        if (w.isEmpty()) return "";
        if (w.size() == 1) return w.get(0);
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < w.size(); i++) s.append(i == 0 ? "" : i == w.size() - 1 ? " and " : ", ").append(w.get(i));
        return s.toString();
    }

    static String cap(String s) { return s == null || s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
}
