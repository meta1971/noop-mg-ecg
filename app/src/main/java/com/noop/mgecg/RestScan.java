package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) NEW. Heart Watch's heart rate at rest from EVERY ten-minute block since the last check (at most 24 h), not only the ten minutes before a sync; and when a night counts as finished.
// The quiet rule and the limits (AlertEngine.HI_ / LO_) are the old ones; the words name the time of an older block and say so when nothing quiet was found. Pure Java, no Android.

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

final class RestScan {
    private RestScan() {}

    static final long BLOCK_S = 600L, SPAN_S = 24L * 3600L, HOLD_S = AlertEngine.REST_MAX_AGE_S;
    static final long NIGHT_OVER_S = 1200L, NIGHT_LATE_S = 3L * 3600L;

    // ------------------------------------------------------------------ the finished night
    /** True when the newest sleep is over: 20 minutes of RECORDS after the last SLEEP second (a sync lags, so the phone's clock alone looks like waking), or no sync for so long that the last SLEEP second is over 3 h old. */
    static boolean nightOver(long nowTs, long newestTs, long maxSleepTs) {
        if (maxSleepTs <= 0L) return false;
        return newestTs - maxSleepTs >= NIGHT_OVER_S || nowTs - maxSleepTs > NIGHT_LATE_S;
    }

    // ------------------------------------------------------------------ the scan
    /** The records to read: ts above this and up to newest. Whole blocks back from newest, reaching the last checked record (seen; 0 or later than newest = nothing checked), at most 24 h. */
    static long from(long seenTs, long newestTs) {
        long span = seenTs <= 0L ? SPAN_S : seenTs >= newestTs ? BLOCK_S : Math.min(SPAN_S, newestTs - seenTs);
        return newestTs - (span + BLOCK_S - 1L) / BLOCK_S * BLOCK_S;
    }

    /** Fed the records in time order. hr / ts = the newest quiet block (median, its end), chk / chkTs = the newest one at the CHECK limits. */
    static final class Scan {
        final long newest; double hr = Double.NaN, chk = Double.NaN; long ts, chkTs; int quietBlocks;
        private long k = -1L; private int tot, quiet, mo, n; private boolean act; private int[] h = new int[700];
        Scan(long newestTs) { newest = newestTs; }

        void add(long t, byte[] f) {
            if (t > newest || !R18Codec.isR18(f)) return;
            long b = (newest - t) / BLOCK_S;
            if (b != k) { close(); k = b; }
            tot++;
            int st = R18Codec.state(f); if (st == 1 || st == 2) quiet++;
            if (R18Codec.f32(f, 41) >= 0.05f) mo++;
            if (R18Codec.u8(f, 63) > 0) act = true;
            int v = R18Codec.hr(f);
            if (v > 30 && (byte) R18Codec.u8(f, 108) != -128) { if (n == h.length) h = Arrays.copyOf(h, n * 2); h[n++] = v; }
        }
        /** Ends the open block (call once after the last record). The quiet rule of 0.56.0: 500 records, 90 % still or asleep, movement in at most 10 %, no activity, a heart rate in at least 70 %. */
        void close() {
            if (k >= 0L && tot >= 500 && quiet >= 0.9 * tot && mo <= 0.10 * tot && !act && n >= 0.7 * tot) {
                Arrays.sort(h, 0, n);
                double m = n % 2 == 1 ? h[n / 2] : 0.5 * (h[n / 2 - 1] + h[n / 2]);
                hr = m; ts = newest - k * BLOCK_S; quietBlocks++;
                if (tier(m) == AlertEngine.CHECK) { chk = m; chkTs = ts; }
            }
            k = -1L; tot = 0; quiet = 0; mo = 0; n = 0; act = false;
        }
    }

    static int tier(double hr) {
        if (Double.isNaN(hr)) return AlertEngine.NONE;
        return hr >= AlertEngine.HI_CHECK || hr < AlertEngine.LO_CHECK ? AlertEngine.CHECK : hr >= AlertEngine.HI_WATCH || hr < AlertEngine.LO_WATCH ? AlertEngine.WATCH : AlertEngine.GREEN;
    }

    // ------------------------------------------------------------------ what is kept between checks
    static final class Held {
        double hr = Double.NaN, chk = Double.NaN; long ts, found, chkTs, chkFound, seen;
        void take(Scan s, long nowTs) {
            if (!Double.isNaN(s.hr)) { hr = s.hr; ts = s.ts; found = nowTs; }
            if (!Double.isNaN(s.chk) && s.chkTs > chkTs) { chk = s.chk; chkTs = s.chkTs; chkFound = nowTs; }
            seen = s.newest;
        }
        String text() { return hr + "," + ts + "," + found + "," + chk + "," + chkTs + "," + chkFound + "," + seen; }
        static Held of(String s) {
            Held h = new Held(); String[] a = s == null ? new String[0] : s.split(",");
            if (a.length != 7) return h;
            try {
                Held g = new Held(); g.hr = Double.parseDouble(a[0]); g.ts = Long.parseLong(a[1]); g.found = Long.parseLong(a[2]); g.chk = Double.parseDouble(a[3]); g.chkTs = Long.parseLong(a[4]); g.chkFound = Long.parseLong(a[5]); g.seen = Long.parseLong(a[6]);
                return g;
            } catch (NumberFormatException e) { return h; }
        }
    }

    /** "14:10", with the weekday when it is not the day of nowTs. */
    static String clock(long ts, long nowTs) {
        SimpleDateFormat d = new SimpleDateFormat("yyyyMMdd", Locale.UK); Date t = new Date(ts * 1000L);
        return new SimpleDateFormat(d.format(t).equals(d.format(new Date(nowTs * 1000L))) ? "HH:mm" : "EEE HH:mm", Locale.UK).format(t);
    }

    /** Fills the 'heart rate at rest' stage. A block counts for half an hour after the check that found it (a sync can bring it late); one at the CHECK limits goes before a newer usual one for that time. */
    static void judge(AlertEngine.Result R, Held h, long nowTs) {
        AlertEngine.Stage S = R.rest;
        boolean chk = !Double.isNaN(h.chk) && nowTs - h.chkFound <= HOLD_S, fresh = !Double.isNaN(h.hr) && nowTs - h.found <= HOLD_S;
        double v = chk ? h.chk : fresh ? h.hr : Double.NaN; long at = chk ? h.chkTs : h.ts;
        R.restHr = v;
        String earlier = !Double.isNaN(h.chk) && h.chkTs != at && nowTs - h.chkTs <= SPAN_S ? String.format(Locale.UK, " Earlier, in the ten minutes to %s, it was %.0f bpm.", clock(h.chkTs, nowTs), h.chk) : "";
        if (Double.isNaN(v)) {
            boolean last = !Double.isNaN(h.hr) && nowTs - h.ts <= SPAN_S;
            S.line = "Heart rate at rest could not be checked: no quiet ten minutes in the newest records." + (last ? String.format(Locale.UK, " The last one ended at %s: %.0f bpm.", clock(h.ts, nowTs), h.hr) : "") + earlier;
            return;
        }
        S.tier = tier(v);
        S.raw = v >= 100 ? (v - 80.0) / 60.0 : v < 50 ? (60.0 - v) / 40.0 : 0.0;
        String word = S.tier == AlertEngine.GREEN ? "is as expected" : (nowTs - at > HOLD_S ? "was " : "is ") + (v >= AlertEngine.HI_WATCH ? "high" : "low");
        S.line = String.format(Locale.UK, "Heart rate at rest %s: %.0f bpm over %s ten minutes%s.", word, v, chk && h.ts > h.chkTs ? "quiet" : "the last quiet", nowTs - at > HOLD_S ? " (to " + clock(at, nowTs) + ")" : "")
                + (chk && h.ts > h.chkTs ? String.format(Locale.UK, " The newest quiet ten minutes, to %s: %.0f bpm.", clock(h.ts, nowTs), h.hr) : earlier);
    }
}
