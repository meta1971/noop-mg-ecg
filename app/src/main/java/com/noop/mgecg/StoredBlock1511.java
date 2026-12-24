package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) a session the app ended within 30 s while the strap went on recording: finds how long the stored ECG really is, so StoredReading can offer it.

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class StoredBlock1511 {
    private StoredBlock1511() { }

    static final int SHORT_S = 30, CAP_S = 620, GAP_S = 5, LOOK = 6;
    private static final Pattern OF = Pattern.compile("(\\d+) of (\\d+) seconds");

    static boolean isShort(StoredReading.Sess s) { return s.stop - s.start < SHORT_S; }

    /** Offer it: at least 30 s stored, at least twice the page and at least 30 s more than the page (0 = no page). Pure. */
    static boolean offer(int storedS, int pageS) { return storedS >= SHORT_S && storedS >= 2 * pageS && storedS - pageS >= SHORT_S; }

    /** {seconds stored, time of the last} of the unbroken block that begins within 10 s of start; times in order, one per stored second. Pure. */
    static long[] block(long[] t, long start) {
        int n = 0; long last = 0;
        for (long u : t) { if (u < start || u == last) continue; if (n == 0 ? u > start + 10 : u - last > GAP_S) break; n++; last = u; }
        return new long[] { n, last };
    }

    /** The newest few short sessions: each look reads hours of history files. */
    static Set<Long> newest(Map<Long, StoredReading.Sess> m) {
        java.util.ArrayList<Long> k = new java.util.ArrayList<>(); for (Map.Entry<Long, StoredReading.Sess> e : m.entrySet()) if (isShort(e.getValue())) k.add(e.getKey());
        return new HashSet<>(k.subList(Math.max(0, k.size() - LOOK), k.size()));
    }

    /** The session with its real end, or null when there is nothing longer than its page. next = start of the next session (0 = none). */
    static StoredReading.Sess grow(File dir, StoredReading.Sess s, long next) {
        try {
            long to = s.start + CAP_S; if (next > s.start) to = Math.min(to, next - 1);
            List<byte[]> r = ReadingFrames.collect(dir, s.start, to).r16; long[] t = new long[r.size()]; int n = 0;
            for (byte[] f : r) { long u = ProAnalysis.u32(f, 15); if (EcgWhoopSpec.r16Count(f) > 0 && u <= to) t[n++] = u; }
            long[] b = block(java.util.Arrays.copyOf(t, n), s.start); int page = page(dir, s.start);
            if (!offer((int) b[0], page)) return null;
            StoredReading.Sess o = new StoredReading.Sess(); o.start = s.start; o.stop = b[1]; return o;
        } catch (Throwable e) { return null; }
    }

    /** Seconds on the page saved for this reading, 0 when there is none. */
    static int page(File dir, long start) {
        int best = 0; File[] fs = dir.listFiles(); if (fs == null) return 0;
        for (File f : fs) {
            String n = f.getName(); if (!n.startsWith("ecg_report_") || !n.endsWith(".html")) continue;
            try { if (Math.abs(Long.parseLong(n.substring(11, n.length() - 5)) - start) > 30) continue; best = Math.max(best, seconds(new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8"))); } catch (Exception ignored) { }
        }
        return best;
    }
    static int seconds(String html) { Matcher m = OF.matcher(html); try { return m.find() ? Integer.parseInt(m.group(2)) : 0; } catch (NumberFormatException e) { return 0; } }
}
