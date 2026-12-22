package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (B) NEW. The strap verdict's HR band comes from R17 byte 27 (the strap's 30-s average, as WHOOP maps code + byte 27), not byte 28 (live HR):
//   StrapVerdict.categoryHr148, MainActivity.historyCategory148 (saved rows shown re-derived, never rewritten), the four ECGCHK W1 rows, and source guards on the live screen,
//   the STRAP_VERDICT log line, the history save and list, and EcgBoard. Synthetic numbers only (the four rows' code / byte 27 / byte 28 as ECGCHK lists them).

public final class VerdictHr148Test {
    private VerdictHr148Test() {}

    public static void main(String[] a) throws Exception {
        T.suite("VerdictHr148Test");
        // the HR the band is taken from
        T.eq("byte 27 when above 0 (70 avg, 112 live)", 70, StrapVerdict.categoryHr148(70, 112));
        T.eq("byte 27 when above 0 (57 avg, 49 live)", 57, StrapVerdict.categoryHr148(57, 49));
        T.eq("byte 28 only when byte 27 is 0", 49, StrapVerdict.categoryHr148(0, 49));
        T.eq("0 when both are 0", 0, StrapVerdict.categoryHr148(0, 0));
        T.eq("never negative", 0, StrapVerdict.categoryHr148(0, -3));
        // ECGCHK W1: the four copy-A rows (code, byte 27, byte 28) -> WHOOP's band
        int[][] rows = { { 1, 70, 112 }, { 5, 114, 93 }, { 1, 57, 49 }, { 3, 46, 114 } };
        String[] want = { "Sinus rhythm", "High heart rate (no AFib)", "Sinus rhythm", "Low heart rate" };
        for (int i = 0; i < rows.length; i++) {
            int[] r = rows[i];
            T.eq("W1 row " + i + ": byte-28 band was " + MainActivity.strapCategory(r[0], r[2]), "Unreadable", MainActivity.strapCategory(r[0], r[2]));
            T.eq("W1 row " + i + ": byte-27 band = WHOOP's", want[i], MainActivity.strapCategory(r[0], StrapVerdict.categoryHr148(r[1], r[2])));
            T.eq("W1 row " + i + ": a stored 'Unreadable' row is shown re-derived", want[i], MainActivity.historyCategory148("Unreadable", true, r[0], r[1]));
        }
        // stored rows: when not to re-derive
        T.eq("no avgHr / liveHr pair stored: the stored text", "Sinus rhythm", MainActivity.historyCategory148("Sinus rhythm", false, 1, 140));
        T.eq("code 0 (no verdict): the stored text", "No verdict", MainActivity.historyCategory148("No verdict", true, 0, 70));
        T.eq("byte 27 = 0 (result 2 keeps it 0): the stored text", "Unreadable", MainActivity.historyCategory148("Unreadable", true, 2, 0));
        T.eq("null stored text with no pair stays null (EcgBoard)", null, MainActivity.historyCategory148(null, false, 1, 70));
        T.eq("result 2 with a byte 27: still Unreadable", "Unreadable", MainActivity.historyCategory148("Unreadable", true, 2, 70));
        T.eq("result 4 at 120 from byte 27: the stored key strings (category keys unchanged)", "AFib with high heart rate", MainActivity.historyCategory148("Unreadable", true, 4, 120));
        // source guards
        String mac = T.text("app/src/main/java/com/noop/mgecg/MainActivity.java"), eb = T.text("app/src/main/java/com/noop/mgecg/EcgBoard.java");
        String live = UpdateCheckTest.un148(mac);
        T.ok("MainActivity: the old byte-28-first rule is only in was-lines now", !noWas(mac).contains("ecgStrapLiveHr > 0 ? ecgStrapLiveHr : ecgStrapHr") && live.contains("ecgStrapLiveHr > 0 ? ecgStrapLiveHr : ecgStrapHr"));
        T.ok("history save: hrShown from categoryHr148(ecgStrapHr, ecgStrapLiveHr)", mac.contains("int hrShown = StrapVerdict.categoryHr148(ecgStrapHr, ecgStrapLiveHr);      // 0.148.0 B"));
        T.ok("screen: hrForScreen from categoryHr148, live shown beside it", mac.contains("int hrForScreen = StrapVerdict.categoryHr148(ecgStrapHr, ecgStrapLiveHr);      // 0.148.0 B") && mac.contains(".append(\", live \").append(ecgStrapLiveHr)"));
        T.ok("log: STRAP_VERDICT category from categoryHr148(hr, liveHr)", mac.contains("strapCategory(result, StrapVerdict.categoryHr148(hr, liveHr))"));
        T.ok("history list: re-derived category and byte 27 first", mac.contains("String cat = historyCategory148(e.optString(\"category\", \"No verdict\"), e.has(\"avgHr\") && e.has(\"liveHr\"), e.optInt(\"code\"), e.optInt(\"avgHr\"));") && mac.contains("int hr = StrapVerdict.categoryHr148(e.optInt(\"avgHr\"), e.optInt(\"liveHr\"));"));
        T.ok("EcgBoard: strapCat re-derived the same way", eb.contains("l.strapCat = MainActivity.historyCategory148(o.optString(\"category\", null), o.has(\"avgHr\") && o.has(\"liveHr\"), l.strapCode, o.optInt(\"avgHr\"));"));
        T.ok("history rows never rewritten: no 0.148.0 B line writes the history pref", !tagged(mac, "B").contains("putString(ECG_HISTORY_KEY") && !tagged(eb, "B").contains("putString("));
        // FIX ROUND S6 (REVIEW148C SHOULD-6): ProReportMaker.statementFor's history fallback (old reports without the ecg-strap meta) takes byte 27 first
        String prm = T.text("app/src/main/java/com/noop/mgecg/ProReportMaker.java");
        T.ok("S6: ProReportMaker history fallback = StrapVerdict.categoryHr148(avg, live) (byte 27 first; none -> -1); the byte-28-first line only as a was-line", prm.contains("h148 = StrapVerdict.categoryHr148(avg, live); hist[2] = h148 > 0 ? h148 : -1;")
                && !UpdateCheckTest.un148(prm).equals(prm) && !prm.replaceAll("(?m)^\\s*// was: .*$", "").contains("hist[2] = live > 0 ? live : avg > 0 ? avg : -1;")
                && StrapVerdict.categoryHr148(74, 90) == 74 && StrapVerdict.categoryHr148(0, 90) == 90 && StrapVerdict.categoryHr148(0, 0) == 0);
        System.exit(T.done());
    }
    static String noWas(String t) { StringBuilder b = new StringBuilder(); for (String l : t.split("\n", -1)) if (!l.contains("// was: ")) b.append(l).append('\n'); return b.toString(); }
    static String tagged(String t, String item) { StringBuilder b = new StringBuilder(); boolean in = false;
        for (String l : t.split("\n", -1)) { if (l.matches("\\s*// 0\\.148\\.0 " + item + " begin\\s*")) { in = true; continue; } if (l.matches("\\s*// 0\\.148\\.0 " + item + " end\\s*")) { in = false; continue; }
            if (l.contains("(was)")) continue; if (in || l.contains("// 0.148.0 " + item)) b.append(l).append('\n'); } return b.toString(); }
}
