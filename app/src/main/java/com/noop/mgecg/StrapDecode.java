package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (A) OPTICAL TIER (agent OPT2): measureOptical keeps a regular window's mean; uneven (CV 0.10-0.25) = 60000 / median of the intervals without the 333 / 2400 stand-ins; very uneven (CV >= 0.25) = mean of the strap's own per-second pulse rate (R18 b22) over the same rows (>= 10 rows / intervals, else the mean); optCv / optN unchanged; optHow + wording, the stand-in count on the row; the 'within 2 bpm' text no longer said when the strap is > 2 bpm below. Display only; supersedes b1471 STANDIN.
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL S-1, SMOKE-2, 20 Dec) trustIn, eRows and the extra-word rule take C / D / E from a complete window with a real E whatever N (StrapBeatCheck.Ev118.ampReal147), so an N = 0 window's C / E is judged again (held L16 417: back to 'less reliable', C / E 0.847).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-5, REVIEW-CODE-2, 20 Dec) hrvPick: a record that did not arrive (state -1 in mapRecords; was 0, read as 'state 0') right after the verdict no longer ends the search for the strap HRV sent after the verdict while its check still runs (state 2), so 'not released' is not shown when a later state-2 record holds a value.
// FILE VERSION 0.147.0 (19 Dec 2026): (S1) beat-B slack 30 ms on R-up leads (B_SLACK_MS, was 4; held n1 equal 163 -> 190 of 224). (S2) 'Heart rate its way' gives the held numbers (191 of 227 result 1, 1 of 43 result 6) and says the HR byte covers the last 30 s before the verdict. (S4) E = the typical (median) beat height; ours stays the mean (it agreed more often). (S9) result-2 reasons: bit 0 likely about 176 uV (INFERRED), bits 1-3 best guesses, no 'press more firmly'. (C3) A = likely.
// FILE VERSION 0.147.0 (19 Dec 2026): (S3) the strap HRV the report shows is the value AT the strap's verdict record, else the first one it sends after the verdict while its check still runs (state 2); never one from state 0 after an abort (11 held readings took it from there) or a later run; on a result 2 none (the verdict record always holds 65535, 93 of 93; a later value, 27 of 93, is named, not used); hrvPick says which (mapRecords sets Strip.strapRmssd from it). (K7) earlyInHrvWindow: our early beat inside the strap's last 31 kept intervals -> 'may be raised by an early beat' (INFERRED wording). (M2) the not-released words: also when the reading stopped or the check aborted first, or the verdict was 2; the 29-of-29 / earlier-record counts replaced.
// FILE VERSION 0.147.0 (19 Dec 2026): (M3) event 118 end state (b39): a stopped or failed strap window is said so (window why, no n1 / E comparison), eRows only from a complete window with a real E (no 0x7FFF / 0x8000 placeholder shown as microvolts), trustIn passes event 118 to StrapTrust only from a complete window (has118) and never a placeholder E, plus the end state and its seconds for the HRV words.
// FILE VERSION 0.147.0 (19 Dec 2026): (T2) the strap HRV rule in words is StrapBeatCheck.HRV_RULE (the last 31 kept beat intervals, rounded, a new value every 15 beats, the first after about 31 beats; within about 1 ms of a chest strap on clean readings): the superseded '31 adjacent-pair differences from B, beat B + 32 + D119' text replaced.
// FILE VERSION 0.116.0 (6 Dec 2026): stripIdx places a short record (the first, 245 samples) at the END of its second, as the 0.116.0 report strip does (500 - n offset);
// windowRmssd takes the intervals from the fractional beat times (Result.rrFineMs), so our RMSSD over the strap's window matches the report's HRV method (placement unchanged).
// FILE VERSION 0.110.1 (4 Dec 2026, F1): trustIn() marks when the heart rate it passes is ours over the strap's window (StrapTrust.In.ourHrWindow) and passes our RMSSD over
// that window from the analysis's NN set (windowRmssd, In.ourRmssdWin) for StrapTrust's HRV-only direct sign.
// FILE VERSION 0.109.0 (3 Dec 2026, X7): NEW, pure Java (no Android). What the strap decided at the end of its 30 s window, explained from the decodes settled in addenda 602-605.
// Display and report only: nothing here is sent to the strap and no measurement of ours changes. Each feature is one method, so later items slot in beside them:
//   (a) verdictWhy / reasonRows      result 2: the reason bits of R16 byte 26 in words (bit 0 low amplitude, 1 significant noise, 2 unstable signal, 3 not enough data; rev21 s100.1, A604.0 / A604.1)
//   (b) extraBeatRows                result 6 on regular beats: the strap's n1 and HR byte against ours (A603.2, A605.2: on his heart a 6 came from strap double detections)
//   (c) mapRecords / window          the 118 B / A on the lead-on clock (A604.5: strap ms of stream sample k = 541 + 2k - 2(c - 1), c = first contact run of at least 63 samples)
//   (d) measureE                     118 E beside ours: mean R-to-S over [6100, 30289) strap ms after a causal 1.5 Hz Q 0.60 high-pass, 40 Hz low-pass, 50 Hz notch (A605.1, M10d)
// was: //   (e) hrvRows                      strap HRV missing: released at the beat that completes the 31st adjacent pair of accepted intervals from B, B + 32 + D119 (A604.6)      // 0.147.0 T2 (was)
//   (e) hrvRows                      strap HRV missing: StrapBeatCheck.HRV_RULE (the first value about 31 kept intervals after A).      // 0.147.0 T2
//   (f) qualityDrops                 each quality fall from 3 labelled contact loss (a contact-off sample in that second, A604.4) or other; a contact loss with the wrist moving
//                                    (R18 accel step > 0.03 g in that second: 89 of 93 contact drops, 2.4 % of steady seconds, X6 finding 8 / I2) is said so
//   (h) trustIn / headBeats          inputs of B4's StrapTrust (Z1 noise / second lobe, X4 C/E and D/E, X2 undercount, X6 optical) for the trust rows
//   (g) attachR18 / measureOptical   the R18 optical pulse rate over the strap's window [B, B + 29 s] beside its HR byte on a result 6 (X6 finding 7 / I4)
// Labels in the texts: what is OBSERVED / CONFIRMED on held data is said plainly; INFERRED parts say so.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class StrapDecode {
    private StrapDecode() {}

    static final int FS = 500;
    /** A604.5 (M5, DEV 6/6, TEST 8/10): a contact run must last this many samples to start the strap's clock (25 < M <= 121 bracketed; 63 = the fast-recovery start timer). */
    static final int LEADON_RUN = 63;
    /** Record-0 samples 241-244 read 0 in every pull (packing glitch, M5): counted as contact. */
    static final int REC0_GLITCH_FROM = 241, REC0_GLITCH_TO = 244;
    /** Strap ms of stream sample 0 for a reading with contact from the first sample (A602 / K4 origin: first sample - 0.541 s). */
    static final double MS0 = 541.0;
    /** Seconds of the stream kept for the strap-window measures (the window ends at 30.3 s strap time; HRV release can come later). */
    static final double HEAD_S = 150.0;
    /** The n1 / E window end on the strap clock (A602.2, A603.3: consistent 84 of 97) and the E window start (A605.1 / M10: 6100). */
    static final double N1_END_MS = 30289.0, E_START_MS = 6100.0;
    /** HR bytes under this are codes (1 = below about 35-40 bpm, A602.2), not rates. */
    static final int HR_CODE_MAX = 30;
    /** XR3 row 26e (Y2 I2 range 54-88 ms): slack at B for counting our beats when the lead is inverted. */
    static final double B_SLACK_INV_MS = 64;
    static final double B_SLACK_MS = 30;      // 0.147.0 S1: R-up leads: our fiducial may sit up to about 27 ms before B (B is 23.2 ms before the lead I apex, 8-ms grid, about 1 ms jitter; ECGX D4): held result-1 n1 equal 163 -> 190 of 224 (was 4 ms)
    /** 0.109.0 (X7-7f; switch added by X7b): a quality fall counts as contact loss also when the next record is contact-off from its first sample (XR1). false = own record only. */
    static final boolean NEXT_REC_OFF = true;
    /** Y2 finding 9 (INFERRED, post hoc, 3 of 4 readings): with a late lead-on of 4 s or more the n1 window ends inside (29514, 29708) lead-on ms; the middle is used. */
    static final double N1_END_LATE_MS = 29611.0;
    /** XR4 / crossref U-c: the late end holds only for large lead-on shifts (4488-7590 ms); with shifts of 96-1290 ms 30289 stays exact (our n1 = strap n1 7 / 9 with 30289, 3 / 9 with the late end). */
    static final double LATE_SHIFT_MS = 4000;
    static double n1EndMs(int c) { return 2.0 * (c - 1) >= LATE_SHIFT_MS ? N1_END_LATE_MS : N1_END_MS; }
    /** The strap's result-6 count: intervals in [B, B + 30 s] off the window median by more than this (A602.2 / A604.3: 0.10-0.12; 5 or more -> 6). */
    static final double OFF_MEDIAN = 0.115; static final int OFF_COUNT_6 = 5;
    /** Strap fiducial against our apex (K4 / R4 constants): lead I R up -18.2 ms, R down (ankle) +8.1 ms. */
    static final double FID_UP_MS = -18.2, FID_DOWN_MS = 8.1;
    // was: /** A604.6: HRV is released at the beat B + RELEASE_BASE + D119, D119 = (118 n1 - 2) - 119 n2. */      // 0.147.0 M2 (was)
    /** Superseded (A604.6 rule B + 32 + D119; ECGH10B 1: the first value comes about 31 kept intervals after A): kept as a number only. */      // 0.147.0 M2
    static final int RELEASE_BASE = 32;

    static final byte HF_OFF = 1, HF_RAIL = 2, HF_FR = 4, HF_NONE = 8;      // headFlag bits
    /** X6 finding 2 (R18W, CONFIRMED location on TEST): an R18 row of second j lists the optical intervals whose ECG beat falls in [j + R18_C, j + R18_C + 1) s of the strip. */
    static final double R18_C = -0.66;
    /** X6 imp3: at least this many optical intervals in [B, B + 29 s] for an optical heart rate. */
    static final int OPT_MIN_N = 10;
    /** X6 finding 7 (post hoc): strap HR above the optical one by more than this; shown as numbers only. OPT_CV_MAX: a beat-to-beat spread above it is called uneven. */
    static final double OPT_GAP_BPM = 2.0, OPT_CV_MAX = 0.10;
    // 0.148.0 A begin
    /** 0.148.0 (A, OPT2): an optical window this uneven or more (raw CV) shows the strap's own per-second pulse rate (R18 byte 22) averaged over the same rows instead of its intervals
     *  (OPT2: the result is flat for 0.15-0.30; leave-one-strap-out picks 0.15-0.25). OPT_HOW_*: how the shown value was made. */
    static final double OPT_HR_CV = 0.25;
    static final int OPT_HOW_MEAN = 0, OPT_HOW_MEDIAN = 1, OPT_HOW_STRAP_HR = 2;
    /** 0.148.0 (A; was b1471 STANDIN): the strap's exact stand-in beat-interval values (ms), decode log s147 (agent HRVSI): filler values on real beats, none within 20 ms of the true H10
     *  interval (333 0 of 15, 2400 0 of 54). 500 is kept (DOPT: neutral in reading windows, 15 / 17). Used only by measureOptical's median tier and its count; no stored value uses it. */
    static final int[] STAND_IN_MS = { 333, 2400 };
    /** 0.148.0 (A): v is one of STAND_IN_MS. */
    static boolean standIn(int v) { for (int x : STAND_IN_MS) if (v == x) return true; return false; }
    // 0.148.0 A end
    /** X6 finding 8 / I2: wrist accel step (R18 float at byte 41) above this in the drop second = the wrist moved. */
    static final double WRIST_MOVE_G = 0.03;

    // ======================================================================== (g) R18 on the strip

    /** Lays the R18 per-second records (124 B, type 47, layout 18) on the strip, index = R18 time stamp - startUnix. Returns true when any fell inside. Pure. */
    static boolean attachR18(EcgR16Analyzer.Strip s, List<byte[]> recs) {
        int nRec = s.mv.length / FS;
        if (nRec <= 0 || recs == null) return false;
        int[] hr = new int[nRec]; int[][] rr = new int[nRec][]; double[] st = new double[nRec];
        Arrays.fill(hr, -1); Arrays.fill(st, Double.NaN);
        boolean any = false;
        for (byte[] f : recs) {
            if (!R18Codec.isR18(f)) continue;
            long j = R18Codec.ts(f) - s.startUnix;
            if (j < 0 || j >= nRec) continue;
            hr[(int) j] = R18Codec.hr(f);
            int n = Math.min(R18Codec.u8(f, 23), 4); int[] v = new int[n];
            for (int k = 0; k < n; k++) v[k] = (int) R18Codec.rr(f, k);
            rr[(int) j] = v;
            float g = R18Codec.f32(f, 41); st[(int) j] = Float.isNaN(g) ? Double.NaN : g;
            any = true;
        }
        if (any) { s.r18Hr = hr; s.r18Rr = rr; s.r18StepG = st; }
        return any;
    }

    /** X6 imp3: optical heart rate = 60000 / the mean of the R18 intervals of the rows whose window lies in [B, B + 29.5 s] (strip seconds of B on the lead-on clock); CV = SD / mean. */
    // 0.148.0 A begin
    /** 0.148.0 (A, OPT2 TIER): an UNEVEN window (raw CV >= OPT_CV_MAX) no longer shows that mean, which skipped / split optical beats and the 333 / 2400 ms stand-ins pull off
     *  (OPT2: |optical - ECG| > 5 bpm in 45 of 93 uneven heart readings, 0 of 217 regular ones). CV in [OPT_CV_MAX, OPT_HR_CV) -> 60000 / the MEDIAN of the intervals without the
     *  stand-ins (at least OPT_MIN_N of them, else the mean); CV >= OPT_HR_CV -> the mean of the strap's own per-second pulse rate (R18 byte 22) over the same rows (at least OPT_MIN_N rows
     *  with a rate, else the mean). optCv / optN stay those of ALL the intervals, so 'uneven' and every StrapTrust rule read as before; a regular window is unchanged to the bit.
     *  OPT2 (310 heart-like windows, both halves): mean |error| vs our ECG 2.73 -> 0.76 bpm, > 5 bpm 14.5 % -> 1.9 %; vs the H10 (127) 2.41 -> 0.78 bpm. Display only. */
    // 0.148.0 A end
    static void measureOptical(Win w, EcgR16Analyzer.Strip s) {
        if (s.r18Rr == null || s.r18Rr.length == 0 || Double.isNaN(w.bMs) || w.c < 1) return;
        int xb = stripIdx(s, Math.round(streamAt(w.bMs, w.c)));
        if (xb < 0) return;
        double tb = xb / (double) FS;
        double sum = 0, sum2 = 0; int n = 0;
        double hrSum = 0; int hrN = 0; int[] kept = new int[64]; int nk = 0, nsi = 0;      // 0.148.0 A: the strap's per-second pulse rate; the intervals without the exact 333 / 2400 stand-ins, and their count
        for (int j = 0; j < s.r18Rr.length; j++) {
            if (s.r18Rr[j] == null || j + R18_C < tb || j + R18_C + 1 > tb + 29.5) continue;
            if (s.r18Hr != null && j < s.r18Hr.length && s.r18Hr[j] > 0) { hrSum += s.r18Hr[j]; hrN++; }      // 0.148.0 A
            // was: for (int v : s.r18Rr[j]) if (v > 0) { sum += v; sum2 += (double) v * v; n++; }      // 0.148.0 A (was)
            for (int v : s.r18Rr[j]) if (v > 0) {      // 0.148.0 A
                sum += v; sum2 += (double) v * v; n++;      // 0.148.0 A
                if (!standIn(v)) { if (nk == kept.length) kept = Arrays.copyOf(kept, 2 * nk); kept[nk++] = v; } else nsi++;      // 0.148.0 A
            }      // 0.148.0 A
        }
        if (n < OPT_MIN_N) return;
        double m = sum / n;
        w.optHr = 60000.0 / m; w.optCv = Math.sqrt(Math.max(0, sum2 / n - m * m)) / m; w.optN = n;
        w.optHow = OPT_HOW_MEAN; w.optStandIns = nsi;      // 0.148.0 A
        if (w.optCv < OPT_CV_MAX) return;      // 0.148.0 A: regular: unchanged
        if (w.optCv >= OPT_HR_CV && hrN >= OPT_MIN_N) { w.optHr = hrSum / hrN; w.optHow = OPT_HOW_STRAP_HR; return; }      // 0.148.0 A: very uneven: the strap's own pulse rate (>= 10 rows; FIX ROUND NIT-2 (REVIEW148C): fewer -> the median tier below, as OPT2's verified patch)
        if (nk >= OPT_MIN_N) {      // 0.148.0 A: uneven: the median without the stand-ins (>= 10 intervals, else the mean)
            Arrays.sort(kept, 0, nk);      // 0.148.0 A
            double med = nk % 2 == 1 ? kept[nk / 2] : (kept[nk / 2 - 1] + kept[nk / 2]) / 2.0;      // 0.148.0 A
            w.optHr = 60000.0 / med; w.optHow = OPT_HOW_MEDIAN; w.optKept = nk;      // 0.148.0 A
        }      // 0.148.0 A
    }

    // ======================================================================== (c) records, the lead-on clock

    /** Fills the strip's record map (recCount, recStream0, recOff, recQ), the lead-on index c and the stream head (headUv, headFlag). recs sorted by sequence. Pure. */
    static void mapRecords(EcgR16Analyzer.Strip s, List<byte[]> recs, long firstSeq, int nRec) {
        int[] cnt = new int[nRec], st0 = new int[nRec], off = new int[nRec], q = new int[nRec];
        int[] prog = new int[nRec], res = new int[nRec];      // 0.109.0 (B4)
        int[] hv147 = new int[nRec], st147 = new int[nRec]; Arrays.fill(hv147, 0xFFFF); Arrays.fill(st147, -1);      // 0.147.0 S3: per record the HRV bytes 29-30 and the state byte 24 (FINAL NIT-5: -1 = a missing record)
        boolean[] firstOff = new boolean[nRec];
        Arrays.fill(st0, -1);
        int headN = (int) (HEAD_S * FS);
        double[] head = new double[headN]; byte[] hf = new byte[headN];
        Arrays.fill(head, Double.NaN); Arrays.fill(hf, HF_NONE);
        double uv = ScaleSetting.uv();
        int k = 0, run = 0, runStart = -1, c = -1; boolean firstRec = true; long lastSeq = -1;
        for (byte[] f : recs) {
            if (f.length != 1584) continue;
            long seq = EcgR16Analyzer.u32(f, 11) & 0xffffffffL, idx = seq - firstSeq;
            if (idx < 0 || idx >= nRec) continue;
            q[(int) idx] = f[21] & 0xff;
            prog[(int) idx] = f[25] & 0xff; res[(int) idx] = f[23] & 0xff;      // 0.109.0 (B4): before the no-samples skip
            hv147[(int) idx] = (f[29] & 0xff) | ((f[30] & 0xff) << 8); st147[(int) idx] = f[24] & 0xff;      // 0.147.0 S3
            int n = EcgWhoopSpec.r16Count(f);
            if (n <= 0 || st0[(int) idx] >= 0) continue;
            if (lastSeq >= 0 && seq > lastSeq + 1) { k += 500 * (int) Math.min(100, seq - lastSeq - 1); run = 0; }      // a missing record: its second passes on the strap's clock
            cnt[(int) idx] = n; st0[(int) idx] = k;
            for (int i = 0; i < n; i++, k++) {
                boolean glitch = firstRec && i >= REC0_GLITCH_FROM && i <= REC0_GLITCH_TO;
                boolean on = EcgWhoopSpec.r16LeadOn(f, i) || glitch;
                if (!on) { off[(int) idx]++; if (i == 0) firstOff[(int) idx] = true; }
                if (c < 0) { if (on) { if (run == 0) runStart = k; if (++run >= LEADON_RUN) c = Math.max(1, runStart); } else run = 0; }
                if (k < headN) {
                    int v = EcgWhoopSpec.r16Sample(f, i);
                    head[k] = v * uv;
                    byte b = 0;
                    if (!on) b |= HF_OFF;
                    if (Math.abs(v) >= EcgWhoopSpec.R16_RAIL) b |= HF_RAIL;
                    if (EcgWhoopSpec.r16FastRecovery(f, i)) b |= HF_FR;
                    hf[k] = b;
                }
            }
            firstRec = false; lastSeq = seq;
        }
        s.recCount = cnt; s.recStream0 = st0; s.recOff = off; s.recQ = q; s.leadOnC = c;
        s.recProg = prog; s.recRes = res; s.recFirstOff = firstOff;
        try { int[] pk = hrvPick(resAcross147(res, st147), st147, hv147); HRV_PICK.put(s, pk); s.strapRmssd = pk[0]; } catch (Throwable ignored) { }      // 0.147.0 S3: the strap HRV of the verdict (was the last value of the whole reading); FINAL NIT-5: across missing records
        int used = Math.min(headN, k);
        s.headUv = Arrays.copyOf(head, used); s.headFlag = Arrays.copyOf(hf, used);
    }

    // 0.147.0 S3 begin
    static final int HRV_NONE = 0, HRV_AT = 1, HRV_AFTER = 2, HRV_RES2 = 3, HRV_LEFT = 4, HRV_NOVERDICT = 5;
    static final java.util.Map<EcgR16Analyzer.Strip, int[]> HRV_PICK = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<EcgR16Analyzer.Strip, int[]>());
    static boolean hrvOk(int v) { return v > 0 && v != 0xFFFF; }
    /** The strap HRV of a reading: {value or -1, source, record, a later value (result 2) or -1, records after the verdict}. Source HRV_AT = in the verdict record; HRV_AFTER = the first value
     *  after it while the state byte stays 2 (the strap's check still running); HRV_RES2 = a result 2 (its verdict record always holds 65535; a later value is not used); HRV_LEFT = the check
     *  stopped or contact broke before one came; HRV_NOVERDICT = no verdict: the last value in state 1 or 2 (never state 0, where values reappear after an abort); HRV_NONE = none at all.
     *  The verdict record = the record where the result byte turns non-zero (StrapTrust.verdictRun). Pure.
     *  FINAL (REVIEW-CODE-2 NIT-5): st -1 = a record that did not arrive (mapRecords); the search after the verdict passes over it (it ended there, so a later state-2 value was missed). */
    static int[] hrvPick(int[] res, int[] st, int[] hv) {
        int n = Math.min(res == null ? 0 : res.length, Math.min(st == null ? 0 : st.length, hv == null ? 0 : hv.length));
        int[] run = StrapTrust.verdictRun(null, res); int j = run == null ? -1 : run[1];
        if (j < 0 && n > 0 && res[0] != 0) j = 0;
        if (j < 0 || j >= n) {
            int v = -1, k0 = -1; for (int k = 0; k < n; k++) if ((st[k] == 1 || st[k] == 2) && hrvOk(hv[k])) { v = hv[k]; k0 = k; }
            return new int[] { v, v > 0 ? HRV_NOVERDICT : HRV_NONE, k0, -1, -1 };
        }
        if (res[j] == 2) { int later = -1; for (int k = j + 1; k < n && (st[k] == 2 || st[k] == -1); k++) if (st[k] == 2 && hrvOk(hv[k])) { later = hv[k]; break; } return new int[] { -1, HRV_RES2, j, later, -1 }; }
        if (hrvOk(hv[j])) return new int[] { hv[j], HRV_AT, j, -1, 0 };
        for (int k = j + 1; k < n && (st[k] == 2 || st[k] == -1); k++) if (st[k] == 2 && hrvOk(hv[k])) return new int[] { hv[k], HRV_AFTER, k, -1, k - j };      // FINAL NIT-5: a missing record (-1) is passed over, not an end
        return new int[] { -1, HRV_LEFT, j, -1, -1 };
    }
    /** FINAL (REVIEW-CODE-2 NIT-5): the result bytes for hrvPick with a missing record (st -1) carrying the one before it, so a gap after the verdict is not read as a new verdict
     *  (StrapTrust.verdictRun takes the last change to a non-zero result); s.recRes keeps the bytes as they came. Pure. */
    static int[] resAcross147(int[] res, int[] st) {
        if (res == null) return null; int[] o = res.clone();
        for (int k = 1; k < o.length && st != null && k < st.length; k++) if (st[k] == -1) o[k] = o[k - 1];
        return o;
    }
    /** The pick mapRecords made for this strip, or null (a strip built another way). */
    static int[] hrvPick(EcgR16Analyzer.Strip s) { return s == null ? null : HRV_PICK.get(s); }
    /** Words for where the shown strap HRV came from ("" for none). */
    static String hrvSource(int[] pk) {
        if (pk == null) return "";
        switch (pk[1]) {
            case HRV_AT: return "the value in its verdict record";
            case HRV_AFTER: return "its first value after the verdict (" + pk[4] + " s later, its check still running)";
            case HRV_RES2: return pk[3] > 0 ? "not released with its unreadable verdict (65535 there); it sent " + pk[3] + " ms afterwards, which is not used" : "not released with its unreadable verdict (65535 there)";
            case HRV_LEFT: return "not released: its check stopped or contact broke after the verdict before a value came";
            case HRV_NOVERDICT: return "the last value it sent before the reading stopped (no verdict)";
            default: return "";
        }
    }
    /** K7 (INFERRED wording): true when one of our early beats (RhythmRule timing) lies inside the strap's last 31 kept intervals before the record the shown HRV came from
     *  (they end at least 0.7 s before that record's end; 33 median intervals back, for the intervals it left out). An early beat inside them can raise it (11 -> 50 ms on one reading). Never throws. */
    static boolean earlyInHrvWindow(EcgR16Analyzer.Strip s, EcgR16Analyzer.Result r) {
        try {
            int[] pk = hrvPick(s);
            if (pk == null || pk[0] <= 0 || pk[2] < 0 || r == null || r.timing == null || r.timing.early == null || r.rrTimeS == null || r.rrMs == null || r.rrMs.length < 5) return false;
            int stripRecs = s.rawUv == null ? 0 : s.rawUv.length / FS;
            int off = r.settleDroppedS > 0 && r.secondStates != null ? stripRecs - r.secondStates.length : 0;
            double[] rr = r.rrMs.clone(); Arrays.sort(rr); double med = rr[rr.length / 2] / 1000.0;
            double te = pk[2] + 1 - 0.7, ts = te - 33 * med;
            for (double e : RhythmRule.earlyTimes(r.timing.early, r.rrTimeS)) { double t = e + off; if (t >= ts && t <= te) return true; }
            return false;
        } catch (Throwable t) { return false; }
    }
    /** Review NIT 6: the beat (counted from B) at which the strap's first HRV value can come: A + 31 kept intervals; beatsBA = beats from B to A (-1 unknown: A taken as B + 1). One helper for both cards. */
    static int hrvNeed147(int beatsBA) { return (beatsBA > 0 ? beatsBA : 1) + 31; }
    static final String K7_NOTE = "the strap's HRV may be raised by an early beat inside its window (one early beat lifted it from 11 to 50 ms on one reading)";
    // 0.147.0 S3 end
    /** Strap ms (118 clock) of stream sample k for lead-on index c. */
    static double strapMs(double k, int c) { return MS0 + 2.0 * k - 2.0 * (Math.max(1, c) - 1); }
    /** Stream sample of strap ms t for lead-on index c. */
    static double streamAt(double ms, int c) { return (ms - MS0) / 2.0 + (Math.max(1, c) - 1); }
    /** The strip index (sample grid of rawUv / mv) of stream sample k; -1 when no record holds it. 0.116.0: a short record (the first, 245) sits at the END of its second
     *  in the strip (EcgR16Analyzer.strip, audit item 4), so its samples are offset by 500 - n. */
    static int stripIdx(EcgR16Analyzer.Strip s, long k) {
        int[] st = s.recStream0, cn = s.recCount; if (st == null) return -1;
        for (int i = 0; i < st.length; i++) if (st[i] >= 0 && k >= st[i] && k < st[i] + cn[i]) return i * FS + (cn[i] < FS ? FS - cn[i] : 0) + (int) (k - st[i]);
        return -1;
    }

    // ======================================================================== the strap's window, measured our way

    static final class Win {
        boolean ok; String why = "";
        int c = -1; double shiftMs;                        // lead-on index and the clock shift -2(c - 1) ms
        double bMs = Double.NaN, aMs = Double.NaN;         // 118 B / A (strap ms)
        boolean inverted;
        int[] beatK = new int[0];                          // our beats (stream index of the apex) in the unbroken stretch around B
        double[] fidMs = new double[0];                    // their strap-clock fiducial (ms, before the 8 ms tick)
        int k0 = -1, k1 = -1;                              // the stretch (stream samples)
        int iB = -1, iA = -1; double dB = Double.NaN, dA = Double.NaN;      // our beat nearest B / A and its offset (fid - B, ms)
        int n1 = -1;                                       // our beats in [B, 30289)
        double hr = Double.NaN; int hrBeats;               // our HR the strap's way: 60000 / mean RR from B to B + 29 s
        int offCount = -1, offOf;                          // intervals in [B, B + 30 s] off the window median by > 11.5 %
        double cUv = Double.NaN, dUv = Double.NaN, eUv = Double.NaN; int eBeats;      // C / D / E our way (min / max / mean)
        double optHr = Double.NaN, optCv = Double.NaN; int optN;                    // R18 optical pulse rate over [B, B + 29 s] (X6)
        int optHow, optStandIns, optKept;      // 0.148.0 A: OPT_HOW_MEAN / MEDIAN / STRAP_HR; the 333 / 2400 stand-ins in the window; the intervals the median used
    }

    /** Our beats and measures in the strap's own window. e may be null (then only the clock is set). Never throws. */
    static Win window(EcgR16Analyzer.Strip s, StrapBeatCheck.Ev118 e, boolean inverted) {
        Win w = new Win();
        try {
            w.inverted = inverted;
            w.c = s.leadOnC; w.shiftMs = w.c >= 1 ? -2.0 * (w.c - 1) : 0;
            if (w.c < 1) { w.why = "no contact run of " + LEADON_RUN + " samples in the record"; return w; }
            if (e == null) { w.why = "no event 118"; return w; }
            if (!e.done()) { w.why = "the strap's window " + e.endText(); return w; }      // 0.147.0 M3: stopped / failed (b39 0 / 3): its B, n1 and E are not a finished window
            if (e.noBeats) { w.why = "the strap found no beats"; return w; }
            w.bMs = e.b; w.aMs = e.a;
            try { measureOptical(w, s); } catch (Throwable ignored) { }      // (g) needs only B and c
            double[] x = s.headUv; byte[] hf = s.headFlag; int n = x == null ? 0 : x.length;
            int kb = (int) Math.round(streamAt(e.b, w.c));
            if (kb < 0 || kb >= n) { w.why = "B lies outside the stored head of the record"; return w; }
            int a = kb, z = kb;
            while (a > 0 && hf[a - 1] == 0) a--;
            while (z < n && hf[z] == 0) z++;
            if (hf[kb] != 0) { w.why = "contact, the rail or the amplifier recovery at the strap's B"; return w; }
            int k0 = a + FS, k1 = Math.min(z, kb + 120 * FS);      // 1 s in from the stretch start (filter edge)
            if (kb - k0 < FS / 2) k0 = Math.max(a, kb - FS / 2);
            if (k1 - k0 < 10 * FS) { w.why = "the unbroken stretch around B is under 10 s"; return w; }
            w.k0 = k0; w.k1 = k1;
            double[] seg = Arrays.copyOfRange(x, k0, k1);
            List<Integer> pk = EcgR16Analyzer.peaks(seg);
            w.beatK = new int[pk.size()]; w.fidMs = new double[pk.size()];
            double fo = inverted ? FID_DOWN_MS : FID_UP_MS;
            for (int i = 0; i < pk.size(); i++) { w.beatK[i] = k0 + pk.get(i); w.fidMs[i] = strapMs(w.beatK[i], w.c) + fo; }
            w.iB = nearest(w.fidMs, e.b); if (w.iB >= 0) w.dB = w.fidMs[w.iB] - e.b;
            if (e.a != 0xFFFFFFFFL) { w.iA = nearest(w.fidMs, e.a); if (w.iA >= 0) w.dA = w.fidMs[w.iA] - e.a; }
            // n1: beats in [B, 30289) (A602.2); half a tick of slack at B
            // was: final double bSlack = inverted ? B_SLACK_INV_MS : 4;      // XR3 26e: on R-down leads the strap's B sits 56-64 ms after our fiducial (later lobe) in 3 of 12      // 0.147.0 S1 (was)
            final double bSlack = inverted ? B_SLACK_INV_MS : B_SLACK_MS;      // 0.147.0 S1: 30 ms on R-up leads (was 4: beat B lost in 32 of 224 result-1 readings); n1, HR its way and the off count alike
            double n1End = n1EndMs(w.c);
            int n1 = 0; for (double t : w.fidMs) if (t >= e.b - bSlack && t < n1End) n1++;
            w.n1 = z < n && strapMs(z, w.c) < n1End ? -1 : n1;      // a stretch that ends inside the window gives no count
            // HR the strap's way (A602.2 / A603.4): 60000 / mean RR from B to about B + 29 s
            int f0 = -1, f1 = -1; for (int i = 0; i < w.fidMs.length; i++) { double t = w.fidMs[i]; if (t >= e.b - bSlack && t <= e.b + 29000) { if (f0 < 0) f0 = i; f1 = i; } }
            if (f0 >= 0 && f1 - f0 >= 5) { w.hr = 60000.0 / ((w.fidMs[f1] - w.fidMs[f0]) / (f1 - f0)); w.hrBeats = f1 - f0 + 1; }
            // the strap's result-6 count on our intervals (A602.2 / A604.3)
            List<Double> rr = new ArrayList<>();
            for (int i = 1; i < w.fidMs.length; i++) if (w.fidMs[i - 1] >= e.b - bSlack && w.fidMs[i] <= e.b + 30000) rr.add(w.fidMs[i] - w.fidMs[i - 1]);
            if (rr.size() >= 10) { double m = median(rr); int off = 0; for (double v : rr) if (Math.abs(v / m - 1) > OFF_MEDIAN) off++; w.offCount = off; w.offOf = rr.size(); }
            measureE(w, x, hf);
            w.ok = true;
        } catch (Throwable t) { w.ok = false; w.why = "error " + t.getClass().getSimpleName(); }
        return w;
    }

    // ======================================================================== (d) E our way

    /** A605.1 / M10d (CONFIRMED, marginal on TEST): the stream minus its first sample, causal from sample 0 with zero state through a second-order high-pass 1.5 Hz Q 0.60 (bilinear of
     *  the analog prototype), a Butterworth low-pass 40 Hz order 3 and a 50 Hz notch Q 30; per beat max - min over apex -40..+70 ms; beats with apex at [6100, 30289) strap ms; E = mean, C = min, D = max. */
    static void measureE(Win w, double[] head, byte[] hf) {
        int end = (int) Math.min(head.length, Math.ceil(streamAt(33000, w.c)) + 60);
        if (end < 100) return;
        double[] x = Arrays.copyOf(head, end);
        fillNaN(x);
        double x0 = x[0]; for (int i = 0; i < end; i++) x[i] -= x0;
        double[] y = ProDsp.sos(x, eChain(), 0.0);
        List<Double> v = new ArrayList<>();
        for (int bk : w.beatK) {
            double ms = strapMs(bk, w.c);
            if (ms < E_START_MS || ms >= N1_END_MS || bk - 20 < 0 || bk + 35 >= end) continue;
            double mx = -1e18, mn = 1e18; for (int i = bk - 20; i <= bk + 35; i++) { mx = Math.max(mx, y[i]); mn = Math.min(mn, y[i]); }
            v.add(mx - mn);
        }
        if (v.size() < 3) return;
        double sum = 0, lo = 1e18, hi = -1e18; for (double d : v) { sum += d; lo = Math.min(lo, d); hi = Math.max(hi, d); }
        w.eUv = sum / v.size(); w.cUv = lo; w.dUv = hi; w.eBeats = v.size();
    }

    /** The E filter chain as biquads {b0, b1, b2, a1, a2}. */
    static double[][] eChain() {
        return new double[][] { hpAnalog2(1.5, 0.60, FS), lp1(40, FS), ProDsp.lp2(40, FS, 1.0), iirNotch(50, 30, FS) };
    }
    /** Bilinear transform (no pre-warp) of s^2 / (s^2 + (w0/q) s + w0^2), as scipy.signal.bilinear. */
    static double[] hpAnalog2(double f0, double q, double fs) {
        double w0 = 2 * Math.PI * f0, K = 2 * fs, a0 = K * K + w0 / q * K + w0 * w0;
        return new double[] { K * K / a0, -2 * K * K / a0, K * K / a0, (2 * w0 * w0 - 2 * K * K) / a0, (K * K - w0 / q * K + w0 * w0) / a0 };
    }
    /** First-order Butterworth low-pass (bilinear with pre-warp, as scipy butter). */
    static double[] lp1(double fc, double fs) {
        double K = Math.tan(Math.PI * fc / fs);
        return new double[] { K / (1 + K), K / (1 + K), 0, (K - 1) / (K + 1), 0 };
    }
    /** scipy.signal.iirnotch(f0, Q, fs). */
    static double[] iirNotch(double f0, double q, double fs) {
        double w0 = 2 * Math.PI * f0 / fs, beta = Math.tan(w0 / q / 2), g = 1 / (1 + beta);
        return new double[] { g, -2 * g * Math.cos(w0), g, -2 * g * Math.cos(w0), 2 * g - 1 };
    }

    // ======================================================================== (f) quality drops

    static final class Drop { int idx; double tS; int from, to; boolean contact; double stepG = Double.NaN; }
    /** The drop's second moved the wrist (R18 accel step above WRIST_MOVE_G); false when there is no R18 record for it. */
    static boolean wristMoved(Drop d) { return !Double.isNaN(d.stepG) && d.stepG > WRIST_MOVE_G; }

    /** Every record where the quality byte falls from 3, with contact = a contact-off sample in that record (A604.4: 3 -> 1 in exactly the frame whose last 1000 ms hold the first contact-off sample, TEST 47/47). */
    static List<Drop> qualityDrops(EcgR16Analyzer.Strip s) {
        List<Drop> out = new ArrayList<>();
        if (s == null || s.recQ == null) return out;
        int prev = -1;
        for (int i = 0; i < s.recQ.length; i++) {
            if (s.recCount[i] <= 0) { prev = -1; continue; }
            int q = s.recQ[i];
            if (prev == 3 && q < 3) {
                Drop d = new Drop(); d.idx = i; d.tS = s.recStream0[i] / (double) FS; d.from = prev; d.to = q;
                d.contact = s.recOff[i] > 0 || (NEXT_REC_OFF && s.recFirstOff != null && i + 1 < s.recFirstOff.length && s.recFirstOff[i + 1]);      // XR1: off from the next record's first sample counts too
                if (s.r18StepG != null && i < s.r18StepG.length) d.stepG = s.r18StepG[i];      // X6 finding 8: the same second
                out.add(d);
            }
            prev = q;
        }
        return out;
    }

    // ======================================================================== (a) result 2 explained

    static final String[] REASON = { "low amplitude", "significant noise", "unstable signal", "not enough data" };
    static final String[] REASON_WORDS = {
        // was: "the beats were too small for it: press the fingertip a little more firmly, or moisten the skin",      // 0.147.0 S9 (was)
        "the beats were too small against the noise: small beats are common on the wrist before evening (pressing harder does not make them bigger); try later in the day or another placement",      // 0.147.0 S9 (ECGCONTACT D1 / D5)
        "too much noise between the beats: rest the forearm, relax the hand and keep still",
        "the signal kept changing: hold still with steady, even contact",
        "it did not get enough beats in its window: keep contact unbroken for the whole first minute" };
    static final String[] REASON_RESEARCH = {
        // was: "Set when the median per-second 5-25 Hz peak stays under about 126 uV",      // 0.147.0 S9 (was)
        // was: "Set when the smallest beat is under about 53 times the 12-40 Hz derivative background; fast rates also involved",      // 0.147.0 S9 (was)
        // was: "Seen on lab inputs (broadband SNR under about 6.4); missed both natural ankle readings",      // 0.147.0 S9 (was)
        // was: "N = 0, no quality 3, sparse large events or no strap detections" };      // 0.147.0 S9 (was)
        "Likely set when the median 5-25 Hz swing of its last 30 s stays under about 176 uV (seen clear at 254 uV and above; 355 of 355 held readings, INFERRED)",      // 0.147.0 S9 (ECGSTAT 1)
        "Not settled; best guess so far: its smallest beat C at or under about 585 uV (94 % of held readings)",      // 0.147.0 S9
        "Not settled; best guess so far: 8 or fewer accepted intervals (n2; 93 % of held readings)",      // 0.147.0 S9
        "Not settled; best guess so far: its beats in the window under about a fifth of N (n1 / N at or under 0.21; 98 % of held readings)" };      // 0.147.0 S9

    /** One line for the reading page: empty unless the strap said 2. */
    static String verdictWhy(int code, int mask) {
        if (code != 2) return "";
        if (mask <= 0) return "Why unreadable: the strap gave no reason bit.";
        StringBuilder b = new StringBuilder("Why unreadable (the strap's own reasons): ");
        int n = 0;
        for (int i = 0; i < 4; i++) if ((mask & (1 << i)) != 0) b.append(n++ > 0 ? "; " : "").append(REASON[i]).append(": ").append(REASON_WORDS[i]);
        if ((mask & ~15) != 0) b.append(n > 0 ? "; " : "").append("other bits 0x").append(Integer.toHexString(mask & ~15));
        return b.append('.').toString();
    }

    /** Report rows for result 2. */
    static List<String[]> reasonRows(int code, int mask) {
        List<String[]> o = new ArrayList<>();
        if (code != 2) return o;
        // was: if (mask <= 0) { o.add(new String[] { "Why unreadable", "no reason bit set (byte 26 = 0; on 181 of 181 earlier verdicts a 2 always came with a bit, so this is new)" }); return o; }      // 0.147.0 M2 (was)
        if (mask <= 0) { o.add(new String[] { "Why unreadable", "no reason bit set (byte 26 = 0; a 2 has always come with a reason bit so far, so this is new)" }); return o; }      // 0.147.0 M2 (audit text S5: no stale count)
        for (int i = 0; i < 4; i++) if ((mask & (1 << i)) != 0)
            o.add(new String[] { "Why unreadable: " + REASON[i], REASON_WORDS[i] + ". Bit " + i + " of byte 26 (named in OpenStrap labrador.dart, rev21 s100.1); " + REASON_RESEARCH[i] + "." });
        if ((mask & ~15) != 0) o.add(new String[] { "Why unreadable: other bits", "0x" + Integer.toHexString(mask & ~15) + " (never seen before)" });
        // was: o.add(new String[] { "Which run the reasons describe", "the strap's LAST 30 s analysis run; after a contact reset that run starts later than the window of events 118 / 119 (in 16 of 29 result-2 readings). Its verdict record always carries heart rate 0 and HRV 65535 (29 of 29); an HRV shown elsewhere comes from an earlier record." });      // 0.147.0 M2 (was)
        o.add(new String[] { "Which run the reasons describe", "the strap's LAST 30 s analysis run; after a contact reset that run starts later than the window of events 118 / 119. Its verdict record always carries heart rate 0 and HRV 65535 (479 of 479 and 93 of 93 held verdicts); a value it sends later, after the verdict (27 of 93), is not used here." });      // 0.147.0 M2 (S3: later, not earlier)
        return o;
    }

    // ======================================================================== (b) result 6 on regular beats

    /** Our rhythm in words, from the analysis (null-safe). */
    static String ourRhythm(EcgR16Analyzer.Result r) {
        if (r == null) return "not analysed";
        String[] rt = EcgReport.rhythmTile(r);
        return rt[0] + (r.early > 0 ? ", " + r.early + " early beat" + (r.early == 1 ? "" : "s") : "");
    }

    /** 2 = the strap counted extra beats (n1 at least 2 above ours, or 1 above with its HR byte more than 1.5 bpm above our rate), -2 = it missed beats (mirror), 1 = counts one apart
     *  without the rate to back it (window edge), 0 = equal or our count not available. */
    static int countKind(long extra, int strapHr, Win w) {
        if (extra == Long.MIN_VALUE || extra == 0) return 0;
        double dHr = strapHr > 0 && !Double.isNaN(w.hr) ? strapHr - w.hr : 0;
        if (extra >= 2 || (extra == 1 && dHr > 1.5)) return 2;
        if (extra <= -2 || (extra == -1 && dHr < -1.5)) return -2;
        return 1;
    }

    /** Our beats in the window miss beats: our rate is more than 5 bpm under BOTH the strap's HR byte and the optical pulse, or (no optical) under 0.85 x the strap's.
     *  1795274963: ours 38, strap 61, optical 57 (our detector found every other beat there). A replay (optical = his own pulse) keeps ours = strap, so it is not flagged. */
    static boolean oursIncomplete(Win w, int strapHr) {
        if (w == null || Double.isNaN(w.hr) || strapHr <= 0) return false;
        if (!Double.isNaN(w.optHr)) return w.hr < strapHr - 5 && w.hr < w.optHr - 5;
        return w.hr < 0.85 * strapHr;
    }

    /** True when our beats in the strap's window are regular by the strap's own rule (fewer than 5 intervals off the median by more than 11.5 %). */
    static boolean regularInWindow(Win w) { return w != null && w.ok && w.offCount >= 0 && w.offCount < OFF_COUNT_6; }

    static List<String[]> extraBeatRows(int code, int strapHr, StrapBeatCheck.Ev118 e, Win w, EcgR16Analyzer.Result r) {
        List<String[]> o = new ArrayList<>();
        if (code != 6 || e == null || e.noBeats || w == null || !w.ok) return o;
        Locale L = Locale.UK;
        if (oursIncomplete(w, strapHr)) {
            o.add(new String[] { "Inconclusive (6), our view", String.format(L, "not compared: our beats in the strap's window are incomplete (our rate %.0f bpm against the strap's %d%s), so our count cannot judge its count. Our rhythm reading: %s.",
                    w.hr, strapHr, Double.isNaN(w.optHr) ? "" : String.format(L, " and your optical pulse %.0f", w.optHr), ourRhythm(r)) });
            o.addAll(opticalRows(strapHr, w));
            return o;
        }
        if (!regularInWindow(w)) {
            o.add(new String[] { "Inconclusive (6), our view", String.format(L, "our beats in the strap's window were uneven too: %d of %d intervals off their median by more than %.1f %% (its decoded rule gives 6 from about %d). Our rhythm reading: %s.", w.offCount, w.offOf, 100 * OFF_MEDIAN, OFF_COUNT_6, ourRhythm(r)) });
            return o;
        }
        long extra = w.n1 >= 0 ? e.n1 - w.n1 : Long.MIN_VALUE;
        String hrPart = strapHr > 0 && !Double.isNaN(w.hr) ? String.format(L, "; its heart rate %d against our %.0f bpm over the same span (%+.1f)", strapHr, w.hr, strapHr - w.hr) : "";
        int kind = countKind(extra, strapHr, w);
        // was: if (StrapTrust.EXTRA_WORD_RULE && kind == 2 && extra == 1 && !(e.e > 0 && e.e != 0xFFFF && e.c >= 0 && e.c / (double) e.e < StrapTrust.CE_EXTRA)) kind = 1;      // 0.109.0 (X7b-5c): +1 needs C / E < 0.85      // 0.147.0 M3 (was)
        if (StrapTrust.EXTRA_WORD_RULE && kind == 2 && extra == 1 && !(e.ampReal147() && e.c >= 0 && e.c / (double) e.e < StrapTrust.CE_EXTRA)) kind = 1;      // 0.147.0 M3: C / E only from a real E (FINAL S-1: whatever N)
        if (kind == 2) {
            o.add(new String[] { "Inconclusive (6) on regular beats", String.format(L, "the strap counted %d more beat%s than we found: n1 %d where we found %d in its window%s. Our beats there were regular (%d of %d intervals off the median by more than %.1f %%; its decoded rule needs about %d). Our rhythm reading: %s.",
                    extra, extra == 1 ? "" : "s", e.n1, w.n1, hrPart, w.offCount, w.offOf, 100 * OFF_MEDIAN, OFF_COUNT_6, ourRhythm(r)) });
            // was: o.add(new String[] { "Why that gives a 6", "each extra detection splits a beat gap into two that are off the median; about 5 such gaps give a 6 (the registered form of this rule failed its held-out test, 62 of 74). On his heart with an H10, 3 of the 4 result-6 readings had strap n1 above the H10 count (the 4th was a strap miss). Where in the beat the extras sit is not settled." });      // 0.147.0 C2 (was)
            o.add(new String[] { "Why that gives a 6", "each extra detection splits a beat gap into two that are off the median; about 5 such gaps give a 6 (the registered form of this rule failed its held-out test, 62 of 74). On your heart with an H10, 3 of the 4 result-6 readings had strap n1 above the H10 count (the 4th was a strap miss). Where in the beat the extras sit is not settled." });      // 0.147.0 C2: second person
        } else if (kind == -2) {
            o.add(new String[] { "Inconclusive (6) on regular beats", String.format(L, "our beats there were regular (%d of %d intervals off the median by more than %.1f %%) but the strap counted FEWER beats than we did (n1 %d, ours %d)%s: it missed %d, and each miss makes a long gap (a strap miss, as 1793996623). Our rhythm reading: %s.",
                    w.offCount, w.offOf, 100 * OFF_MEDIAN, e.n1, w.n1, hrPart, -extra, ourRhythm(r)) });
        } else if (kind == 1) {
            o.add(new String[] { "Inconclusive (6) on regular beats", String.format(L, "our beats there were regular (%d of %d intervals off the median by more than %.1f %%); the beat counts differ by one (n1 %d, ours %d)%s, which the window edge can explain (its n1 end held in 84 of 97), so the count does not explain its 6 here. Our rhythm reading: %s.",
                    w.offCount, w.offOf, 100 * OFF_MEDIAN, e.n1, w.n1, hrPart, ourRhythm(r)) });
        } else {
            o.add(new String[] { "Inconclusive (6) on regular beats", String.format(L, "our beats there were regular (%d of %d intervals off the median by more than %.1f %%) and %s%s. With the count kept, its 6 comes from MISPLACED detections, not extra ones (as 1795902605: n1 and HR byte equal to the truth). Our rhythm reading: %s.",
                    w.offCount, w.offOf, 100 * OFF_MEDIAN, w.n1 >= 0 ? String.format(L, "the strap's beat count matches ours (n1 %d)", e.n1) : String.format(L, "our count over its whole window is not available (contact or signal broke before 30.3 s; strap n1 %d)", e.n1), hrPart, ourRhythm(r)) });
        }
        o.addAll(opticalRows(strapHr, w));
        return o;
    }

    /** (g) The wrist's optical pulse over the strap's window beside its HR byte and our ECG, on a result 6. X6 finding 7 (90 heart readings): result 1 strap - optical median -0.2 bpm,
     *  result 6 +6.3 (over 2 bpm in 11 of 12); with an H10 the test 'strap above optical by 2' found every strap HR above the H10 (TP 5, FP 1, FN 0, TN 14; post hoc). */
    static List<String[]> opticalRows(int strapHr, Win w) {
        List<String[]> o = new ArrayList<>();
        if (w == null || Double.isNaN(w.optHr)) return o;
        Locale L = Locale.UK;
        // was: String base = String.format(L, "%.1f bpm from %d optical beat intervals of the strap's per-second record over B to B + 29 s (beat-to-beat spread %.1f %%)", w.optHr, w.optN, 100 * w.optCv);      // 0.148.0 A (was)
        String base = w.optHow == OPT_HOW_STRAP_HR ? String.format(L, "%.1f bpm, the strap's own per-second pulse rate over B to B + 29 s: its %d optical beat intervals there were too uneven to average (beat-to-beat spread %.1f %%)", w.optHr, w.optN, 100 * w.optCv)      // 0.148.0 A
                : w.optHow == OPT_HOW_MEDIAN ? String.format(L, "%.1f bpm from the median of %d optical beat intervals of the strap's per-second record over B to B + 29 s (uneven, beat-to-beat spread %.1f %% over all %d, so not their mean)", w.optHr, w.optKept, 100 * w.optCv, w.optN)      // 0.148.0 A
                : String.format(L, "%.1f bpm from %d optical beat intervals of the strap's per-second record over B to B + 29 s (beat-to-beat spread %.1f %%)", w.optHr, w.optN, 100 * w.optCv);      // 0.148.0 A
        if (w.optStandIns > 0) base += String.format(L, "; %d stand-in value%s (333 / 2400 ms) %s", w.optStandIns, w.optStandIns == 1 ? "" : "s", w.optHow == OPT_HOW_MEDIAN ? "left out" : w.optHow == OPT_HOW_STRAP_HR ? "among the intervals, not used" : "among them");      // 0.148.0 A: the stand-in count
        boolean regular = w.optCv < OPT_CV_MAX;
        boolean strapHigh = strapHr > 0 && strapHr - w.optHr > OPT_GAP_BPM;
        boolean oursAgree = !Double.isNaN(w.hr) && Math.abs(w.hr - w.optHr) <= OPT_GAP_BPM;
        String verdict;      // numbers only: X6's "strap above optical -> extra beats" test is post hoc (X6 I4, not registered), so no conclusion is drawn from it here
        if (strapHigh) verdict = String.format(L, ". The strap's %d is %.1f bpm above it%s%s", strapHr, strapHr - w.optHr, oursAgree ? String.format(L, "; our ECG %.0f bpm agrees with your pulse", w.hr) : "",
                !regular ? "; the optical pulse itself was uneven" : "");
        else if (strapHr > 0 && w.optHr - strapHr > OPT_GAP_BPM) verdict = String.format(L, ". The strap's %d is %.1f bpm below it", strapHr, w.optHr - strapHr);      // 0.148.0 A: OPT2 option 6: 'within 2 bpm' was said also when the strap was more than 2 bpm BELOW
        else if (strapHr > 0) verdict = String.format(L, ". The strap's %d is within %.0f bpm of it", strapHr, OPT_GAP_BPM);
        else verdict = "";
        if (strapHigh) verdict += ". On earlier readings the strap's rate was above the optical pulse by over 2 bpm in 11 of 12 result-6 readings and in 6 of 67 result-1 readings (measured after the fact)";
        o.add(new String[] { "Your pulse at the wrist (optical)", base + verdict + "." });
        return o;
    }

    // ======================================================================== (c) B / A on the lead-on clock, n1 and HR

    static List<String[]> clockRows(StrapBeatCheck.Ev118 e, Win w) {
        List<String[]> o = new ArrayList<>();
        if (e == null || e.noBeats || w == null || w.c < 1) return o;
        Locale L = Locale.UK;
        double bFirst = (e.b - MS0 - w.shiftMs) / 1000.0;      // 2k ms: seconds after the first stored sample
        String lead = w.c > 1 ? String.format(L, "contact came %.2f s after the first sample (c = %d), so the strap's clock starts %.2f s late", 2.0 * (w.c - 1) / 1000.0, w.c, -w.shiftMs / 1000.0) : "contact from the first sample: no shift";
        o.add(new String[] { "The strap's clock (118 B / A)", "starts at lead-on: strap ms of sample k = 541 + 2k - 2(c - 1); " + lead });
        String bOurs = w.iB >= 0 && Math.abs(w.dB) <= 40 ? String.format(L, "; our beat %d of the stretch, fiducial %+.0f ms from B", w.iB + 1, w.dB) : w.ok ? "; no beat of ours within 40 ms of it" : "";
        o.add(new String[] { "First beat the strap used (B)", String.format(L, "%.2f s after the first sample (B = %d ms on the strap's clock)%s", bFirst, e.b, bOurs) });
        if (e.a != 0xFFFFFFFFL) {
            String aOurs = w.iA >= 0 && Math.abs(w.dA) <= 40 ? String.format(L, "; our beat %d, %+.0f ms", w.iA + 1, w.dA) : "";
            // was: o.add(new String[] { "First accepted interval ends (A)", String.format(L, "%.2f s after the first sample, %.0f ms after B (A = the end of the first ACCEPTED interval; a skip is a run of leading drops)%s", (e.a - MS0 - w.shiftMs) / 1000.0, (double) (e.a - e.b), aOurs) });      // 0.147.0 C3 (was)
            o.add(new String[] { "First accepted interval ends (A)", String.format(L, "%.2f s after the first sample, %.0f ms after B (A = likely the end of the first ACCEPTED interval; a skip is a run of leading drops)%s", (e.a - MS0 - w.shiftMs) / 1000.0, (double) (e.a - e.b), aOurs) });      // 0.147.0 C3: INFERRED, so 'likely'
        }
        if (w.ok && w.n1 >= 0) o.add(new String[] { "Beats in its window, strap / ours", String.format(L, "n1 %d / %d (B to %.1f s on its clock; %+d)", e.n1, w.n1, n1EndMs(w.c) / 1000.0, e.n1 - w.n1) });
        // was: if (w.ok && !Double.isNaN(w.hr)) o.add(new String[] { "Heart rate its way", String.format(L, "ours %.1f bpm = 60000 / mean beat gap from B to B + 29 s (%d beats; the strap's HR byte follows this rule, exact 50 of 51)", w.hr, w.hrBeats) });      // 0.147.0 S2 (was)
        if (w.ok && !Double.isNaN(w.hr)) o.add(new String[] { "Heart rate its way", String.format(L, "ours %.1f bpm = 60000 / mean beat gap from B to B + 29 s (%d beats). The strap's heart-rate byte matched this rule exactly in 191 of 227 result-1 readings (1 of 43 result 6); it covers the last 30 s before its verdict, which after a progress reset is a different span", w.hr, w.hrBeats) });      // 0.147.0 S2: the held numbers, not 'exact 50 of 51'
        if (!w.ok && !w.why.isEmpty()) o.add(new String[] { "Our beats in its window", "not compared: " + w.why });
        return o;
    }

    // ======================================================================== (d) E beside ours

    static List<String[]> eRows(StrapBeatCheck.Ev118 e, Win w) {
        List<String[]> o = new ArrayList<>();
        // was: if (e == null || e.noBeats || e.e <= 0 || e.e == 0xFFFF) return o;      // 0.147.0 M3 (was)
        if (e == null || !e.ampReal147()) return o;      // 0.147.0 M3: a complete window with a real E only (stopped 0x8000, failed / no beats 0x7FFF are placeholders); FINAL S-1: whatever N
        Locale L = Locale.UK;
        // was: String ours = w != null && !Double.isNaN(w.eUv) ? String.format(L, "; ours the strap's way %.0f uV (%d beats, %+.1f %%); C / D (smallest / largest beat) strap %d / %d, ours %.0f / %.0f", w.eUv, w.eBeats, 100 * (w.eUv / e.e - 1), e.c, e.d, w.cUv, w.dUv) : "; ours not measured";      // 0.147.0 S4 (was)
        String ours = w != null && !Double.isNaN(w.eUv) ? String.format(L, "; ours the strap's way %.0f uV (the mean of %d beats; on held readings our mean agreed within 1 %% more often than our median, 196 vs 158 of 361; %+.1f %%); C / D (smallest / largest beat) strap %d / %d, ours %.0f / %.0f", w.eUv, w.eBeats, 100 * (w.eUv / e.e - 1), e.c, e.d, w.cUv, w.dUv) : "; ours not measured";      // 0.147.0 S4
        // was: o.add(new String[] { "The strap's beat height (E)", String.format(L, "%d uV = the MEAN R-trough-to-S-peak height of its beats over 6.1-30.3 s after a 1.5 Hz high-pass%s. Clean readings agree within 1 %% (18 of 18); a gap over 3 %% has always been a different beat set (21 of 21).", e.e, ours) });      // 0.147.0 S4 (was)
        o.add(new String[] { "The strap's beat height (E)", String.format(L, "%d uV = the TYPICAL R-trough-to-S-peak height of its beats over 6.1-30.3 s after a 1.5 Hz high-pass (the median in the settled decode)%s. Clean readings agree within 1 %% (18 of 18); a gap over 3 %% has always been a different beat set (21 of 21).", e.e, ours) });      // 0.147.0 S4: typical (median), not the mean
        return o;
    }

    // ======================================================================== (e) HRV release

    static List<String[]> hrvRows(int strapRmssd, StrapBeatCheck.Ev118 e, StrapBeatCheck.Ev119 e9, Win w, double recordS) {
        List<String[]> o = new ArrayList<>();
        Locale L = Locale.UK;
        // was: if (strapRmssd > 0) { o.add(new String[] { "Strap HRV", strapRmssd + " ms (RMSSD of 31 adjacent-pair differences of its accepted intervals, released at beat B + 32 + D119)" }); return o; }      // 0.147.0 T2 (was)
        if (strapRmssd > 0) { o.add(new String[] { "Strap HRV", strapRmssd + " ms (" + StrapBeatCheck.HRV_RULE + ")" }); return o; }      // 0.147.0 T2: the superseded rule text replaced (ECGH10B 1)
        // was: if (e == null || e.noBeats) { o.add(new String[] { "Strap HRV", "not released (65535): the strap found no first beat B" }); return o; }      // 0.147.0 M2 (was)
        if (e != null && !e.done()) { o.add(new String[] { "Strap HRV", "not released (65535): the strap's window " + e.endText() }); return o; }      // 0.147.0 M2: stopped / failed first
        if (e == null || e.noBeats) { o.add(new String[] { "Strap HRV", "not released (65535): " + (e == null ? "no event 118 to say why" : "the strap found no first beat B") }); return o; }      // 0.147.0 M2
        int d119 = e9 == null ? 0 : (int) ((e.n1 - 2) - e9.n2);
        // was: int need = RELEASE_BASE + Math.max(0, d119);      // 0.147.0 T2 (was)
        int need = hrvNeed147(w != null && w.ok && w.iA > w.iB && w.iB >= 0 ? w.iA - w.iB : -1);      // 0.147.0 T2: the first value about 31 kept intervals after A (one helper with StrapTrust, review NIT 6)
        // was: String rule = String.format(L, "it is released at the beat that completes the 31st ADJACENT PAIR of accepted intervals counted from B: beat B + 32 + D119, D119 = (118 n1 - 2) - 119 n2 = %s (each dropped interval costs two pairs; never early in 75)", e9 == null ? "unknown (no event 119), taken as 0" : String.valueOf(d119));      // 0.147.0 T2 (was)
        String rule = "the first value comes about 31 kept beat intervals after A, the end of its first accepted interval (" + StrapBeatCheck.HRV_RULE + "; D119 = " + (e9 == null ? "unknown, no event 119" : String.valueOf(d119)) + ", what it counts is OPEN)";      // 0.147.0 T2: the first value about 31 kept intervals after A (D119 only as a number)
        String where;
        if (w != null && w.ok && w.iB >= 0) {
            int after = w.beatK.length - 1 - w.iB;
            if (after >= need) where = String.format(L, "Our beats reach beat B + %d at %.1f s after the first sample, inside unbroken contact, yet the strap gave none: not settled (it may have dropped more intervals after its window).", need, (w.beatK[w.iB + need]) / (double) FS);
            else where = String.format(L, "It needed beat B + %d; the unbroken contact from B held only %d more beat%s (to %.1f s), so it never got there.", need, after, after == 1 ? "" : "s", w.k1 / (double) FS);
        } else where = String.format(L, "It needed beat B + %d (about %.0f s after B at 60 bpm); this record is %.0f s long.", need, need * 1.0, recordS);
        o.add(new String[] { "Strap HRV", "not released (65535): " + rule + ". " + where });
        return o;
    }

    // ======================================================================== the report card

    /** Rows of the card "The strap's verdict, explained" (research). Never throws. */
    static List<String[]> rows(EcgR16Analyzer.Strip s, StrapBeatCheck.Result c, EcgR16Analyzer.Result r) {
        List<String[]> o = new ArrayList<>();
        try {
            if (s == null || c == null) return o;
            int code = c.strapResult, mask = s.strapMask;
            o.addAll(reasonRows(code, mask));
            o.addAll(extraBeatRows(code, s.strapHr, c.e118, c.win, r));
            o.addAll(clockRows(c.e118, c.win));
            o.addAll(eRows(c.e118, c.win));
            // was: o.addAll(hrvRows(c.strapRmssd, c.e118, c.e119, c.win, s.rawUv.length / (double) FS));      // 0.147.0 S3 (was)
            int[] pk147 = hrvPick(s); if (pk147 != null && (pk147[1] == HRV_RES2 || pk147[1] == HRV_LEFT)) o.add(new String[] { "Strap HRV", hrvSource(pk147) + "." }); else o.addAll(hrvRows(c.strapRmssd, c.e118, c.e119, c.win, s.rawUv.length / (double) FS));      // 0.147.0 S3: result 2 / check ended first: one consistent line
            if (c.strapRmssd > 0 && earlyInHrvWindow(s, r)) o.add(new String[] { "Strap HRV and early beats", Character.toUpperCase(K7_NOTE.charAt(0)) + K7_NOTE.substring(1) + "." });      // 0.147.0 K7
            o.addAll(dropRows(s));
        } catch (Throwable t) { o.add(new String[] { "Strap verdict explained", "not available (" + t.getClass().getSimpleName() + ")" }); }
        return o;
    }

    static List<String[]> dropRows(EcgR16Analyzer.Strip s) {
        List<String[]> o = new ArrayList<>();
        List<Drop> ds = qualityDrops(s);
        if (ds.isEmpty()) return o;
        o.add(new String[] { "Quality falls from 3", dropSentence(ds) });
        return o;
    }

    /** "Strap quality fell from 3 three times: 2 contact loss (12 s, 40 s), 1 other (25 s)." */
    static String dropSentence(List<Drop> ds) {
        int nc = 0, nm = 0, nk = 0; StringBuilder tc = new StringBuilder(), to = new StringBuilder();
        for (Drop d : ds) {
            StringBuilder t = d.contact ? tc : to;
            if (d.contact) { nc++; if (!Double.isNaN(d.stepG)) { nk++; if (wristMoved(d)) nm++; } }
            if (t.length() < 60) t.append(t.length() > 0 ? ", " : "").append(String.format(Locale.UK, "%.0f s (to %d%s)", d.tS, d.to, d.contact && wristMoved(d) ? ", wrist moving" : ""));
        }
        int no = ds.size() - nc;
        StringBuilder b = new StringBuilder(String.format(Locale.UK, "%d time%s: ", ds.size(), ds.size() == 1 ? "" : "s"));
        if (nc > 0) {
            b.append(nc).append(" contact loss (a finger came off in that second: ").append(tc).append(")");
            if (nk > 0) b.append(String.format(Locale.UK, ", %d of them while the wrist moved (accel step over %.2f g in that second; on earlier readings 89 of 93 contact losses came with wrist movement)", nm, WRIST_MOVE_G));
        }
        if (no > 0) b.append(nc > 0 ? "; " : "").append(no).append(" other (contact held: ").append(to).append("; a moving ECG baseline goes with these more than wrist movement, the strap's trigger is not settled)");
        return b.append(". A fall with contact loss comes in the second of the first contact-off sample or at the next record start.").toString();
    }

    // ======================================================================== B4 StrapTrust inputs

    /** 0.109.0 (B4): StrapTrust inputs from the strip, the strap events and our analysis. Never throws. */
    static StrapTrust.In trustIn(EcgR16Analyzer.Strip s, StrapBeatCheck.Result c, EcgR16Analyzer.Result r) {
        StrapTrust.In in = new StrapTrust.In();
        try {
            if (s == null) return in;
            in.result = s.strapResult; in.mask = s.strapMask; in.hrByte = s.strapHr; in.hrvByte = s.strapRmssd; in.leadOnC = s.leadOnC;
            if (s.strapHr >= 0 && s.strapHr < HR_CODE_MAX) { in.hrByte = -1; in.hrvByte = -1; }      // X7: HR byte 1 = the strap's 'too slow' code, not a rate (A602.2; LabD 27 / 28 result 3, HR byte 1, HRV 1-2)
            // was: if (c != null && c.e118 != null) { StrapBeatCheck.Ev118 e = c.e118; in.has118 = true; in.a = e.a; in.b = e.b; in.c = e.c; in.d = e.d; in.e = e.e; in.n = e.n; in.n1 = e.n1; in.n2 = e.n2; }      // 0.147.0 M3 (was)
            if (c != null && c.e118 != null) { StrapBeatCheck.Ev118 e = c.e118; in.end118 = e.end; in.secs118 = e.secs; if (e.done()) { in.has118 = true; in.a = e.a; in.b = e.b; in.n = e.n; in.n1 = e.n1; in.n2 = e.n2; if (e.ampReal147()) { in.c = e.c; in.d = e.d; in.e = e.e; } } }      // 0.147.0 M3: a complete window only; C / D / E only when E is real (FINAL S-1: whatever N, so C / E is judged on an N = 0 window too)
            if (c != null && c.e119 != null) { in.has119 = true; in.n119 = c.e119.n; in.n1x119 = c.e119.n1; in.n2x119 = c.e119.n2; }
            Win w = c == null ? null : c.win;
            // was: if (w != null) { in.optHr = w.optHr; in.optCv = w.optCv; in.optN = w.optN; }      // 0.148.0 A (was)
            if (w != null) { in.optHr = w.optHr; in.optCv = w.optCv; in.optN = w.optN; in.optHow = w.optHow; in.optKept = w.optKept; }      // 0.148.0 A; FIX ROUND NIT-1 (REVIEW148C): the intervals the median used
            if (w != null && w.ok) { in.ourN1 = w.n1; in.ourHr = w.hr; in.ourHrWindow = !Double.isNaN(w.hr); if (w.iB >= 0) in.ourBeatsAfterB = w.beatK.length - 1 - w.iB; }      // 0.110.1 (F1): ourHrWindow
            if (w != null && w.ok && w.iB >= 0 && w.iA > w.iB) in.beatsBA147 = w.iA - w.iB;      // 0.147.0 M2 (review NIT 6): beats from B to A for the HRV words
            if (w != null && w.ok && r != null) { double[] wr = windowRmssd(s, w, r); in.ourRmssdWin = wr[0]; in.ourRmssdWinPairs = (int) wr[1]; }      // 0.110.1 (F1): StrapTrust HRV sign
            if (Double.isNaN(in.ourHr) && r != null) in.ourHr = r.hr;
            if (r != null) in.noHeart = r.notHeart != null || Double.isNaN(EcgReport.reportHr(r));      // 0.109.0 round 3 (X7d, StrapTrust.HEADLINE_NEEDS_HEART)
            if (r != null) in.ourRmssd = r.rmssd;                  // the X11 H1 NN RMSSD (applyX11 sets r.rmssd = r.nn.rmssd); never a raw RMSSD
            double[] x = s.headUv;
            if (x != null && x.length > 0) {
                int[] beats = headBeats(x);                        // our detector over the whole stream head (see NOTE A)
                int[] run = StrapTrust.runSamples(StrapTrust.verdictRun(s.recProg, s.recRes), s.recStream0, s.recCount);
                if (run != null) in.noiseUv = StrapTrust.windowNoise(x, run[0], Math.min(run[1], x.length), beats);
                in.lobeShare = StrapTrust.secondLobeShare(x, beats, StrapTrust.contactFromFlags(s.headFlag));
            }
        } catch (Throwable ignored) { }
        return in;
    }
    /** 0.110.1 (F1): pairs of our NN set needed for our RMSSD over the strap's window (the strap uses 31). */
    static final int HRV_WIN_MIN_PAIRS = 10;
    /** 0.110.1 (F1): slack (s) at both ends of the window for our beat times against the strap's B (its fiducial sits up to about 64 ms from our apex). */
    static final double HRV_WIN_SLACK_S = 0.15;

    /**
     * 0.110.1 (F1): our RMSSD over the strap's window B to B + 29 s from the analysis's own NN set (r.rrMs, r.rrTimeS, r.nn.keep): adjacent kept intervals that both lie
     * in the window. {rmssd, pairs}; rmssd NaN under HRV_WIN_MIN_PAIRS pairs or when B cannot be placed. r.rrTimeS counts seconds from the first ANALYSED record and the strip
     * from its first record; they differ only by the records the settling switch leaves out at the start (strip records - r.secondStates.length). Pure, never throws.
     */
    static double[] windowRmssd(EcgR16Analyzer.Strip s, Win w, EcgR16Analyzer.Result r) {
        double[] none = { Double.NaN, 0 };
        try {
            if (s == null || w == null || !w.ok || r == null || r.nn == null || r.nn.keep == null || r.rrMs == null || r.rrTimeS == null || Double.isNaN(w.bMs)) return none;
            int iB = stripIdx(s, Math.round(streamAt(w.bMs, w.c)));
            if (iB < 0) return none;
            int stripRecs = s.rawUv == null ? 0 : s.rawUv.length / FS;
            int off = r.settleDroppedS > 0 ? stripRecs - r.secondStates.length : 0;
            if (off < 0) return none;
            double t0 = iB / (double) FS - off - HRV_WIN_SLACK_S, t1 = iB / (double) FS - off + 29.0 + HRV_WIN_SLACK_S;
            double[] rr = r.rrFineMs != null && r.rrFineMs.length == r.rrMs.length ? r.rrFineMs : r.rrMs;      // 0.116.0: the fractional-time intervals the report's HRV uses (audit item 9)
            int n = Math.min(rr.length, Math.min(r.rrTimeS.length, r.nn.keep.length));
            double ss = 0; int np = 0;
            for (int i = 0; i + 1 < n; i++) {
                if (!r.nn.keep[i] || !r.nn.keep[i + 1]) continue;
                double e0 = r.rrTimeS[i], s0 = e0 - r.rrMs[i] / 1000.0, e1 = r.rrTimeS[i + 1], s1 = e1 - r.rrMs[i + 1] / 1000.0;      // placement and adjacency on the whole-sample times, as before
                if (s0 < t0 || e1 > t1 || Math.abs(s1 - e0) > 0.02) continue;      // both in the window and adjacent (no run break between them)
                double d = rr[i + 1] - rr[i]; ss += d * d; np++;
            }
            return new double[] { np >= HRV_WIN_MIN_PAIRS ? Math.sqrt(ss / np) : Double.NaN, np };
        } catch (Throwable t) { return none; }
    }

    /** EcgR16Analyzer.peaks on each stretch of the head free of NaN, at least 5 s long (rail and fast-recovery samples kept, as in M1's window). */
    static int[] headBeats(double[] x) {
        List<Integer> o = new ArrayList<>(); int n = x.length, i = 0;
        while (i < n) { if (Double.isNaN(x[i])) { i++; continue; } int j = i; while (j < n && !Double.isNaN(x[j])) j++;
            if (j - i >= 5 * FS) for (int p : EcgR16Analyzer.peaks(Arrays.copyOfRange(x, i, j))) o.add(i + p);
            i = j; }
        int[] b = new int[o.size()]; for (int k = 0; k < b.length; k++) b[k] = o.get(k); return b;
    }

    // ======================================================================== small helpers

    static int nearest(double[] t, double v) { int best = -1; double bd = Double.MAX_VALUE; for (int i = 0; i < t.length; i++) { double d = Math.abs(t[i] - v); if (d < bd) { bd = d; best = i; } } return best; }
    static double median(List<Double> v) { double[] a = new double[v.size()]; for (int i = 0; i < a.length; i++) a[i] = v.get(i); Arrays.sort(a); int m = a.length / 2; return a.length % 2 == 1 ? a[m] : (a[m - 1] + a[m]) / 2.0; }
    static void fillNaN(double[] x) {
        int n = x.length, i = 0; int first = -1; for (int k = 0; k < n; k++) if (!Double.isNaN(x[k])) { first = k; break; }
        if (first < 0) { Arrays.fill(x, 0); return; }
        for (int k = 0; k < first; k++) x[k] = x[first];
        i = first;
        while (i < n) {
            if (!Double.isNaN(x[i])) { i++; continue; }
            int j = i; while (j < n && Double.isNaN(x[j])) j++;
            double a = x[i - 1], b = j < n ? x[j] : a;
            for (int k = i; k < j; k++) x[k] = a + (b - a) * (k - i + 1) / (j - i + 1);
            i = j;
        }
    }
}
