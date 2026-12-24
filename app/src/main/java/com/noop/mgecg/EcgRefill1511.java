package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) once: history rows a late tail had emptied get their heart rate, HRV, rhythm word and clean seconds back from the reading's own saved report on this phone.

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only rows whose stored analysis has 0 clean seconds are filled, only from a report that shows a heart rate. No row is ever removed, a row with clean seconds is never touched, nothing leaves the phone. */
final class EcgRefill1511 {
    private EcgRefill1511() { }

    static final String PREF = "labrador_ecg_control", KEY = "ecg_history_json", DONE = "ecg_history_refill_1511";
    /** As the readers of the history match a report to its row. */
    static final long NEAR_S = 20;
    private static final Pattern CLEAN = Pattern.compile("(\\d+) of (\\d+) seconds were clean"), ROW = Pattern.compile("Clean seconds</span><span>(\\d+) of (\\d+)");

    /** The row's 'stored' values from a saved report; null = nothing safe to take (no heart rate, no clean seconds, a tail under 20 s, a guard hid the rate). Pure.
     *  The gap count is not in the report, so it is left out (= not known). QT is left out too: the row keeps it as recorded, the report by the model. */
    static Map<String, Object> fields(String html) {
        if (html == null) return null;
        int cut = html.indexOf("</head>"); String h = cut < 0 ? html : html.substring(0, cut);
        double hr = num(OwnRange.meta(h, "ecg-hr")); String word = OwnRange.meta(h, "ecg-rhythm");
        if (!(hr > 0) || word == null || word.trim().isEmpty() || word.equals("-") || OwnRange.meta(h, "ecg-guard") != null) return null;
        Matcher m = CLEAN.matcher(html); if (!m.find()) { m = ROW.matcher(html); if (!m.find()) return null; }
        int us, all; try { us = Integer.parseInt(m.group(1)); all = Integer.parseInt(m.group(2)); } catch (NumberFormatException e) { return null; }
        if (us <= 0 || all < EcgTail1511.MIN_RECORDS) return null;
        boolean af = word.startsWith("AF-like"); double hv = num(OwnRange.meta(h, "ecg-hrv")), early = num(OwnRange.meta(h, "ecg-early"));
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("usableS", us); o.put("records", all); o.put("inconclusive", false); o.put("hr", hr);
        if (hv > 0) o.put("rmssd", hv);
        o.put("hrvShown", hv > 0);
        if (early >= 0) o.put("early", (int) early);
        o.put("screenRun", false); o.put("afLike", af); o.put("afState", af ? AfScreen.AF_LIKE : AfScreen.INCONCLUSIVE);
        o.put("word", word.trim()); o.put("fromReport", true);
        return o;
    }
    private static double num(String s) { try { return s == null ? Double.NaN : Double.parseDouble(s.trim()); } catch (NumberFormatException e) { return Double.NaN; } }

    /** The row a report belongs to: the nearest start within 20 s, -1 = none. Pure. */
    static int rowOf(long[] starts, long report) {
        int b = -1; long d = NEAR_S + 1;
        for (int i = 0; i < starts.length; i++) if (Math.abs(starts[i] - report) < d) { d = Math.abs(starts[i] - report); b = i; }
        return b;
    }
    /** A stored analysis may be filled: it is there and says 0 clean seconds. Pure. */
    static boolean empty(boolean hasStored, int usableS) { return hasStored && usableS <= 0; }

    /** What the history list adds to a filled row. */
    static String note(String word) { return word == null || word.isEmpty() ? "" : " &middot; " + SafeWords151.row(word) + " (from the saved report)"; }

    /** Once per app copy, on its own low-priority thread; lock = the owner of saveEcgHistoryEntry (its monitor). */
    static void start(final android.content.Context c, final Object lock) {
        final android.content.Context app = c.getApplicationContext();
        Thread t = new Thread(new Runnable() { @Override public void run() {
            try { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND); String s = refill(app, lock); if (s != null) MainActivity.appLog(s); }
            catch (Throwable e) { MainActivity.appLog("ECG_HISTORY_REFILL failed " + e.getClass().getSimpleName() + " (nothing changed)"); }
        } }, "ecg-refill");
        t.setPriority(Thread.MIN_PRIORITY); t.start();
    }

    private static String refill(android.content.Context c, Object lock) throws Exception {
        android.content.SharedPreferences p = c.getSharedPreferences(PREF, android.content.Context.MODE_PRIVATE);
        if (p.getBoolean(DONE, false)) return null;
        File dir = c.getExternalFilesDir(null); File[] fs = dir == null ? null : dir.listFiles();
        if (fs == null) return null;      // storage not there yet: next start
        org.json.JSONArray a = new org.json.JSONArray(p.getString(KEY, "[]")); long[] st = new long[a.length()]; boolean[] zero = new boolean[st.length]; int zeros = 0;
        for (int i = 0; i < st.length; i++) {
            org.json.JSONObject o = a.optJSONObject(i), s = o == null ? null : o.optJSONObject("stored");
            st[i] = o == null ? Long.MIN_VALUE / 2 : o.optLong("start"); zero[i] = empty(s != null, s == null ? 0 : s.optInt("usableS")); if (zero[i]) zeros++;
        }
        Map<Long, Map<String, Object>> found = new LinkedHashMap<>(); int noRate = 0;
        for (File f : fs) {
            String n = f.getName(); if (!n.startsWith("ecg_report_") || !n.endsWith(".html") || f.length() > 4L * 1024 * 1024) continue;
            long t; try { t = Long.parseLong(n.substring(11, n.length() - 5)); } catch (NumberFormatException e) { continue; }
            int i = rowOf(st, t); if (i < 0 || !zero[i]) continue;
            Map<String, Object> v; try { v = fields(new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8")); } catch (java.io.IOException e) { continue; }
            if (v == null) { noRate++; continue; }
            Map<String, Object> old = found.get(st[i]);
            if (old == null || (Integer) v.get("records") > (Integer) old.get("records")) found.put(st[i], v);
        }
        int done = 0;
        synchronized (lock) {      // read again under the lock: a reading may have been saved meanwhile
            org.json.JSONArray b = new org.json.JSONArray(p.getString(KEY, "[]"));
            for (int i = 0; i < b.length(); i++) {
                org.json.JSONObject o = b.optJSONObject(i), s = o == null ? null : o.optJSONObject("stored"); Map<String, Object> v = o == null ? null : found.get(o.optLong("start"));
                if (v == null || !empty(s != null, s == null ? 0 : s.optInt("usableS"))) continue;
                org.json.JSONObject r = new org.json.JSONObject(); for (Map.Entry<String, Object> e : v.entrySet()) r.put(e.getKey(), e.getValue());
                o.put("stored", r); done++;
            }
            android.content.SharedPreferences.Editor e = p.edit().putBoolean(DONE, true); if (done > 0) e.putString(KEY, b.toString()); e.apply();
        }
        return "ECG_HISTORY_REFILL rows=" + st.length + " empty=" + zeros + " filled=" + done + " reports_without_rate=" + noRate + " left_as_they_are=" + (zeros - done);
    }
}
