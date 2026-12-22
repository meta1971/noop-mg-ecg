package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (C) NEW. The strap verdict's words lined up with WHOOP's ECG instructions for use (IFU rev 7, ECG1-041 GB, July 2026; read by agent ECGCHK, pp 5-7, 11-12)
//   and the result-2 / result-4-5 findings of agents ECGCHK (W2-W11) and HYPNOS (options 1-2). Display and log text only: StrapVerdict.category() and MainActivity.strapCategory() keep
//   their strings, which are stored keys. Pure (no Android) except coolDownNow, which reads the ECG history pref (prefs labrador_ecg_control / ecg_history_json) and never writes it.
// FILE VERSION 0.150.0 (22 Dec 2026): (U4) REVIEW149 NIT-2: the ECG_STRAP_OVERCOUNT log line says shown=yes (its sentence is shown since the 0.148.0 FIX ROUND F5: result card, report, one-page PDF, doctor page). Log text only.      // (after the earlier header: Build148Test checks the file starts with its own)

import java.util.Locale;

final class StrapWords {
    private StrapWords() {}

    /** The IFU's 'AFib unable to check' states (AF is judged only at 51-150 bpm). */
    static final String NOT_CHECKED_HIGH = "AFib not checked (rate too high)", NOT_CHECKED_LOW = "AFib not checked (rate too low)";
    /** Result 6: what the strap's class means, in plain words (W6). */
    static final String R6_LABEL = "Inconclusive: the strap could not classify it";
    /** Result 6: WHOOP's own note, so the strap's view is not understated (W6; IFU: usually signal quality, can be an irregularity outside its classes). */
    static final String R6_NOTE = "WHOOP's app adds the note 'possible arrhythmia' to this result: its check could not place the rhythm in one of its classes (WHOOP's instructions say this is usually signal quality)";
    /** W7: the IFU's retake rule (replaces an unsourced 'one retry' line). */
    static final String RETAKE = "WHOOP's instructions: retake the reading after an inconclusive result; after three failed tries, wait 15 minutes and review how to hold the strap";
    /** W8: the mapping line (was 'matches WHOOP's app line for line'). */
    static final String MAPPING = "mapped the way WHOOP's app maps result code and heart rate; WHOOP's own screen words differ";
    /** W10: shown only when the strap itself says possible AFib (result 4 at 51-150 bpm). */
    static final String DOCTOR_AF = "WHOOP's instructions say: after a possible-AFib result, if you have not been diagnosed with AFib, talk to your doctor.";
    /** HYPNOS option 1: result 2 with ONLY the noise bit (mask 0x02). OBSERVED (HYPNOS 5, strap A): an independent CinC-2017 model called 36 of 36 such traces normal (both halves), the H10 9 of 9. */
    static final String NOISE_ONLY = "the strap rejected it for noise; the trace itself may still be readable: see the app's own analysis";
    /** W11: the cool-down hint after three failed tries in 15 minutes. OBSERVED (ECGCHK s3, all straps, both halves): within 15 min of a result-2 reading the next one failed 25 of 36 times,
     *  after more than 60 min 12 of 44. An association, not a cause (contact and time of day persist). */
    static final String COOL_DOWN = "Three tries in 15 minutes did not work. Wait 15 minutes, then review how to hold the strap. On your own readings a retry within 15 minutes of an unsuccessful one failed 25 of 36 times, against 12 of 44 after more than an hour.";
    static final long COOL_WINDOW_S = 900;
    static final int COOL_FAILS = 3;
    /** HYPNOS option 2: result 4 / 5 with the strap's HR byte more than this above our ECG HR = a research log line only ('strap likely over-counted beats'), never a verdict. */
    static final int OVERCOUNT_BPM = 10;

    /** The display label of a result code and the strap's HR byte (27), IFU-aligned (W2-W4, W6). Same bands as StrapVerdict.category(); only the words differ. */
    static String label(int code, int hr) {
        switch (code) {
            case 1: return hr >= 51 && hr <= 99 ? "Sinus rhythm" : "Unreadable";
            case 3: return hr <= 50 ? "Low heart rate, " + NOT_CHECKED_LOW : "Unreadable";
            case 4:
                if (hr >= 51 && hr <= 99) return "Possible AFib";
                if (hr >= 100 && hr <= 150) return "Possible AFib, high heart rate";
                if (hr >= 151 && hr <= 200) return "High heart rate, " + NOT_CHECKED_HIGH;
                return "Unreadable";
            case 5:
                if (hr >= 100 && hr <= 150) return "High heart rate, AFib not detected";
                if (hr >= 151 && hr <= 200) return "High heart rate, " + NOT_CHECKED_HIGH;
                return "Unreadable";
            case 6: return R6_LABEL;
            default: return "Unreadable";
        }
    }

    /** A stored category key (MainActivity.strapCategory / StrapVerdict.category strings) in the display words; any other text as it is. */
    static String displayKey(String key) {
        if (key == null) return null;
        switch (key) {
            case "AFib with high heart rate": return "Possible AFib, high heart rate";
            case "High heart rate (no AFib)": case "High heart rate, no AFib detected": case "High heart rate (readable)": return "High heart rate, AFib not detected";
            case "High heart rate": return "High heart rate, " + NOT_CHECKED_HIGH;
            case "Low heart rate": return "Low heart rate, " + NOT_CHECKED_LOW;
            case "Inconclusive": return R6_LABEL;
            default: return key;
        }
    }

    /** The strap itself says possible AFib (result 4 inside the band where it judges AF). */
    static boolean saysPossibleAf(int code, int hr) { return code == 4 && hr >= 51 && hr <= 150; }
    /** Result 2 with only the noise bit set. */
    static boolean noiseOnly(int code, int mask) { return code == 2 && mask == 0x02; }
    /** A failed try for the cool-down count: result 2 (unsuccessful) or no verdict (0). */
    static boolean failed(int code) { return code == 0 || code == 2; }

    /** W11: true when this try failed and it is the third failure in a row within COOL_WINDOW_S. rows = earlier readings {startSec, code} in any order; rows within 20 s of thisStart
     *  are this reading itself (saved or not yet) and are skipped; rows after thisStart are ignored. A success in between ends the run. */
    static boolean coolDown(long[][] rows, long thisStart, boolean thisFailed) {
        if (!thisFailed) return false;
        java.util.List<long[]> in = new java.util.ArrayList<>();
        if (rows != null) for (long[] r : rows) if (r != null && r.length >= 2 && r[0] < thisStart - 20 && r[0] >= thisStart - COOL_WINDOW_S) in.add(r);
        java.util.Collections.sort(in, (x, y) -> Long.compare(y[0], x[0]));
        int n = 1;
        for (long[] r : in) { if (!failed((int) r[1])) break; n++; }
        return n >= COOL_FAILS;
    }

    /** coolDown over the saved ECG history (read only). Never throws; false when the history cannot be read. */
    static boolean coolDownNow(android.content.Context c, long thisStart, boolean thisFailed) {
        if (!thisFailed || c == null) return false;
        try {
            org.json.JSONArray arr = new org.json.JSONArray(c.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE).getString("ecg_history_json", "[]"));
            long[][] rows = new long[arr.length()][];
            for (int i = 0; i < arr.length(); i++) { org.json.JSONObject o = arr.optJSONObject(i); rows[i] = o == null ? null : new long[] { o.optLong("start"), o.has("code") ? o.optInt("code") : 0 }; }
            return coolDown(rows, thisStart, true);
        } catch (Throwable t) { return false; }
    }

    /** HYPNOS option 2: the research log line, or null. Result 4 / 5 with the strap's HR byte more than OVERCOUNT_BPM above our ECG HR (OBSERVED: A261, A497 with the byte 13-19 bpm
     *  above; an independent model called both normal; n 3, no H10, so it is logged to be scored later, never shown as a verdict). */
    static String overCountLine(int code, int hr27, double ourHr) {
        if ((code != 4 && code != 5) || hr27 <= 0 || Double.isNaN(ourHr) || ourHr <= 0 || hr27 - ourHr <= OVERCOUNT_BPM) return null;
        // was: return String.format(Locale.US, "ECG_STRAP_OVERCOUNT code=%d hr27=%d ecg_hr=%.1f diff=%.1f research=\"strap likely over-counted beats\" shown=no", code, hr27, ourHr, hr27 - ourHr);      // 0.150.0 U4 (was)
        return String.format(Locale.US, "ECG_STRAP_OVERCOUNT code=%d hr27=%d ecg_hr=%.1f diff=%.1f research=\"strap likely over-counted beats\" shown=yes", code, hr27, ourHr, hr27 - ourHr);      // 0.150.0 U4 (REVIEW149 NIT-2): shown=yes: overCountSay fires on exactly this condition and its sentence is shown (FIX ROUND F5)
    }

    /** FIX ROUND F5 (coordinator's decision): the one sentence shown when ECG_STRAP_OVERCOUNT fires (result 4 / 5, its HR byte more than OVERCOUNT_BPM above our ECG HR), or null.
     *  The IFU doctor line on result 4 stays as it is; this sentence only adds what our ECG read. ourWord = our rhythm word (EcgReport.rhythmTile, plain); none -> 'no rhythm word'. */
    static String overCountSay(int code, int hr27, double ourHr, String ourWord) {
        if (overCountLine(code, hr27, ourHr) == null) return null;
        String w = ourWord == null || ourWord.trim().isEmpty() || ourWord.trim().equals("-") ? null : ourWord.trim();
        return "The strap's heart rate read well above our ECG's, so it probably over-counted beats; our analysis reads " + (w == null ? "no rhythm word on this reading." : "'" + w + "'.");
    }
}
