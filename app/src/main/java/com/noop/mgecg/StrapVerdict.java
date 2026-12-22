package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (C) describe() shows StrapWords.label (IFU-aligned words); category(), display147 and label147 unchanged.
// FILE VERSION 0.148.0 (21 Dec 2026): (B) categoryHr148: the HR a verdict's band is taken from = byte 27 (30-s average), byte 28 only when 27 is 0.
// FILE VERSION 0.147.0 (19 Dec 2026): (TN) display147: one display label for result 5 (High heart rate (readable), 100-200 bpm; label147); category() unchanged (its strings are keys); VERDICT_TIME, the one figure for the verdict time (about 40 s from first contact, the last 30 s unbroken; any lead-off sample restarts the count).
// FILE VERSION 0.144.0 (17 Dec 2026): (HRTEXT) describe(code, hr, mask, ourHr): the research line adds '; strap HR byte 70 vs ECG 35 bpm' when they differ by more than 5 bpm (Labels.strapHrOff). Text only; category() unchanged.
// FILE VERSION 0.27.1 (31 Oct 2026): the strap's own ECG verdict, decoded.
// Result code (ECG status byte 23) and the strap's heart rate (byte 27) map to a category exactly as the WHOOP app does it
// (WHOOP 5.469.0, aj1.c.b(code, hr)); the four unreadable reasons (byte 26) as named by OpenStrap/protocol labrador.dart.
// Research use only: this is the strap's built-in classification, shown for comparison, not a diagnosis.

final class StrapVerdict {
    private StrapVerdict() {}

    /** WHOOP's category for a result code and heart rate (bpm). */
    static String category(int code, int hr) {
        switch (code) {
            case 1: return hr >= 51 && hr <= 99 ? "Sinus rhythm" : "Unreadable";
            case 3: return hr <= 50 ? "Low heart rate" : "Unreadable";
            case 4:
                if (hr >= 51 && hr <= 99) return "Possible AFib";
                if (hr >= 100 && hr <= 150) return "AFib with high heart rate";
                if (hr >= 151 && hr <= 200) return "High heart rate";
                return "Unreadable";
            case 5:
                if (hr >= 100 && hr <= 150) return "High heart rate, no AFib detected";
                if (hr >= 151 && hr <= 200) return "High heart rate";
                return "Unreadable";
            case 6: return "Inconclusive";
            default: return "Unreadable";       // 0, 2 and any other code
        }
    }

    // 0.147.0 TN begin
    /** One display label for result 5 (it had four names): "High heart rate (readable)" (SPEC X1). category() stays as it is, because its strings are matched as keys (EcgBoard, MainActivity: "Sinus rhythm", contains("AFib")). */
    static final String HIGH_READABLE = "High heart rate (readable)";
    static String display147(String category) { return "High heart rate, no AFib detected".equals(category) ? HIGH_READABLE : category; }
    /** The display label by code and heart rate: result 5 at 100-200 bpm is always HIGH_READABLE (category() gives two strings there, one shared with result 4); an HR byte outside it stays as category() says (Unreadable). */
    static String label147(int code, int hr) { return code == 5 && hr >= 100 && hr <= 200 ? HIGH_READABLE : display147(category(code, hr)); }
    /** One figure for when the strap gives its verdict (KNOWLEDGE 8 / ECGSTAT 3: progress starts 7-8 frames after the first, verdict at 30 progress frames; any lead-off sample resets the count in that frame, 74 of 74). */
    static final String VERDICT_TIME = "about 40 s from first contact, the last 30 s without a break in contact (any lead-off sample, however short, restarts its count)";
    // 0.147.0 TN end
    // 0.148.0 B begin
    /** The heart rate a verdict's HR band is taken from (ECGCHK W1): byte 27, the strap's 30-s average (HeartKey), as WHOOP's app maps code + byte 27; byte 28
     *  (live HR, about the last 11 beats) only when byte 27 is 0. OBSERVED (ECGCHK s2): at the verdict frame byte 28 - byte 27 was 3 bpm or more in 31 of 144 readings. */
    static int categoryHr148(int hr27, int hr28) { return hr27 > 0 ? hr27 : Math.max(0, hr28); }
    // 0.148.0 B end
    /** The unreadable-reason bits by name, or "" when none are set. */
    static String reasons(int mask) {
        StringBuilder s = new StringBuilder();
        if ((mask & 1) != 0) s.append("low amplitude");
        if ((mask & 2) != 0) s.append(s.length() > 0 ? ", " : "").append("significant noise");
        if ((mask & 4) != 0) s.append(s.length() > 0 ? ", " : "").append("unstable signal");
        if ((mask & 8) != 0) s.append(s.length() > 0 ? ", " : "").append("not enough data");
        if ((mask & ~15) != 0) s.append(s.length() > 0 ? ", " : "").append("other bits 0x").append(Integer.toHexString(mask & ~15));
        return s.toString();
    }

    /** "Sinus rhythm (strap code 1, heart rate 64)" plus reasons when the strap gave any. */
    static String describe(int code, int hr, int mask, int ourHr) { return describe(code, hr, mask) + (code != 0 && Labels.strapHrOff(hr, ourHr) ? "; strap HR byte " + hr + " vs ECG " + ourHr + " bpm" : ""); }      // 0.144.0 HRTEXT: the ECG's own heart rate beside the strap's byte (text only)
    static String describe(int code, int hr, int mask) {
        String r = reasons(mask);
        // was: return category(code, hr) + " (strap code " + code + ", heart rate " + hr + ")" + (r.isEmpty() ? "" : "; reasons: " + r);      // 0.147.0 TN (was)
        // was: return label147(code, hr) + " (strap code " + code + ", heart rate " + hr + ")" + (r.isEmpty() ? "" : "; reasons: " + r);      // 0.147.0 TN: the display label (category() stays the key)      // 0.148.0 C (was)
        return StrapWords.label(code, hr) + " (strap code " + code + ", heart rate " + hr + ")" + (r.isEmpty() ? "" : "; reasons: " + r);      // 0.148.0 C: the IFU-aligned label (category() stays the key)
    }
}
