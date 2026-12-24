package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) the late tail of a reading (its last few stored records, analysed again after Stop) never replaces the reading's result: one rule for the history row, the result card and what is built from them.

/** After Stop the strap is asked once more and hands over the last one to three stored records. They were analysed as a reading of their own and their empty result took the place of the good one. */
final class EcgTail1511 {
    private EcgTail1511() { }

    /** Under this many records a second analysis of the same reading is a tail unless the first was as short (EcgReport.isLateTail has the same number). */
    static final int MIN_RECORDS = 20;
    /** The analyses run one after the other: the short tail must not overtake the reading it belongs to. */
    private static final Object ONE = new Object();

    /**
     * True when the new analysis is only the tail of the reading already held (same start) and the held result stays.
     * heldUsable: clean seconds of the held result (0 = none, then anything replaces it); heldRecords: its records (0 or less = not known, then its clean seconds count);
     * records: records of the new analysis; af: the new one says AF-like or irregular, which is never thrown away. Pure.
     */
    static boolean late(int heldUsable, int heldRecords, int records, boolean af) {
        if (heldUsable <= 0 || af) return false;
        int held = Math.max(heldRecords, heldUsable);
        return records < held && (records < MIN_RECORDS || records * 2 < held);
    }
    static boolean late(int[] held, int records, EcgR16Analyzer.Result r) {
        return late(held[0], held[1], records, r != null && (r.afState == AfScreen.AF_LIKE || r.afState == AfScreen.IRREGULAR || r.blockedUneven || EcgReport.rhythmTile(r)[0].startsWith("AF-like")));
    }

    /** {clean seconds, records} of the stored analysis in the history row that starts at start; {0, 0} when there is none. */
    static int[] held(android.content.Context c, long start) {
        try {
            org.json.JSONArray a = new org.json.JSONArray(c.getSharedPreferences("labrador_ecg_control", android.content.Context.MODE_PRIVATE).getString("ecg_history_json", "[]"));
            for (int i = a.length() - 1; i >= 0; i--) {
                org.json.JSONObject o = a.optJSONObject(i), s = o == null || o.optLong("start") != start ? null : o.optJSONObject("stored");
                if (s != null) return new int[] { s.optInt("usableS"), s.optInt("records") };
            }
        } catch (Throwable ignored) { }
        return new int[2];
    }

    static String logLine(long start, int records, int[] held) {
        return "STORED_ECG_LATE_TAIL start=" + start + " records=" + records + " held_records=" + held[1] + " held_usableS=" + held[0] + ": the reading's result stays";
    }

    static Runnable inOrder(final Runnable r) { return new Runnable() { @Override public void run() { synchronized (ONE) { r.run(); } } }; }
}
