package com.noop.mgecg;

// FILE VERSION 0.136.0 (12 Dec 2026, H10): NEW. The Polar H10 rows of one lead run, cut out of the H10 recorder's own files (h10_ecg_<unix s>.csv: phone_ms,sample_time_ns,uV;
// phone_ms = when the frame ARRIVED on the phone, shared by the ~73 samples of a frame; sample_time_ns on the H10's own clock). A row is kept when its frame-arrival time is in
// [t0 - 30 s, t1 + 15 s] (phone ms); kept rows are copied BYTE FOR BYTE (nothing is parsed back into text), the header line once at the top. A recording split over several files
// (the recorder starts a new file every 30 minutes and after every reconnect) is read file by file in name order. A last line without its newline (the file is being written) is
// counted, never copied. The source files are only read. Pure Java (no Android classes), so it is tested off the phone (H10Test). h10_run.txt (runText) says what was cut and the
// H10Clock fit of it. NOT RUN ON A DEVICE.
// Review 136H: (F1) with keepTimes the clock fit gets the frames from FIT_MARGIN_MS (10 min) before the slice window to 10 min after it, as far as they are recorded (the files that can hold them are read too),
// while only the slice window is copied (byte for byte, from the same files as before); the fit's lateness figures are taken over the frames inside the slice window only (H10Clock.fit's stat window). The
// times are held in arrays sized once for the widest window (MAX_FIT_ROWS: bounded memory, F6). (F7) a line longer than MAX_LINE (4 KB; a zero-filled tail after a power cut has no newline) is dropped
// and counted, never buffered whole.

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class H10Slice {
    private H10Slice() { }

    /** The slice starts this long before the run's start and ends this long after its end (frame-arrival time, phone ms). */
    static final long BEFORE_MS = 30000L, AFTER_MS = 15000L;
    /** A file can hold rows up to about 30 minutes after its name's second (the recorder's roll); 32 minutes is the look-back for the file that was open at the slice start. */
    static final long ROLL_MS = 32L * 60L * 1000L;
    /** At most this long a run window (a wrong end time cannot make a slice of hours). */
    static final long MAX_WINDOW_MS = 30L * 60L * 1000L;
    /** Review 136H (F1): the clock fit takes the frames this long before and after the slice window (as far as recorded); only [lo, hi] is copied. */
    static final long FIT_MARGIN_MS = 10L * 60L * 1000L;
    /** The most rows whose times a fit keeps: the widest fit window (30-min run window, the slice's 45 s, both margins) at 143 rows a second (10 % over 130 Hz); arrays of this size at most, made once. */
    static final int MAX_FIT_ROWS = (int) ((MAX_WINDOW_MS + BEFORE_MS + AFTER_MS + 2L * FIT_MARGIN_MS) * 143L / 1000L);
    /** Review 136H (F7): a line longer than this is not a row: dropped up to its newline and counted as not a row, never held whole. */
    static final int MAX_LINE = 4096;
    /** Review 136H (F6): the slice's byte buffer is sized up front: the slice window at 131 rows a second and 40 bytes a row (real files: 37 bytes a row, 129.9 Hz), 1 MB to 12 MB. */
    static int bytesHint(long t0, long t1) {
        long[] w = window(t0, t1); long ms = hi(w[1]) - lo(w[0]);
        return (int) Math.max(1L << 20, Math.min(12L << 20, ms * 131L * 40L / 1000L));
    }
    static final String HEADER = "phone_ms,sample_time_ns,uV";
    static final String PREFIX = "h10_ecg_", SUFFIX = ".csv";

    static long lo(long t0) { return t0 - BEFORE_MS; }
    static long hi(long t1) { return t1 + AFTER_MS; }

    /** The unix second in h10_ecg_<s>.csv, or -1 for any other name. */
    static long stamp(String name) {
        if (name == null || !name.startsWith(PREFIX) || !name.endsWith(SUFFIX)) return -1L;
        String d = name.substring(PREFIX.length(), name.length() - SUFFIX.length());
        if (d.isEmpty() || d.length() > 12) return -1L;
        long v = 0L;
        for (int i = 0; i < d.length(); i++) { char ch = d.charAt(i); if (ch < '0' || ch > '9') return -1L; v = v * 10L + (ch - '0'); }
        return v;
    }

    /** The h10_ecg files that can hold rows of [lo(t0), hi(t1)]: name second in [lo - ROLL_MS, hi], oldest first. */
    static List<String> pick(String[] names, long t0, long t1) { long[] w = window(t0, t1); return pickRange(names, lo(w[0]), hi(w[1])); }
    /** Review 136H (F1): the h10_ecg files that can hold rows of the fit window [lo - FIT_MARGIN_MS, hi + FIT_MARGIN_MS], oldest first (pick's files and the ones around them). */
    static List<String> pickFit(String[] names, long t0, long t1) { long[] w = window(t0, t1); return pickRange(names, lo(w[0]) - FIT_MARGIN_MS, hi(w[1]) + FIT_MARGIN_MS); }
    private static List<String> pickRange(String[] names, long lo, long hi) {
        List<String> out = new ArrayList<>();
        if (names == null) return out;
        for (String n : names) { long s = stamp(n); if (s < 0L) continue; long ms = s * 1000L; if (ms >= lo - ROLL_MS && ms <= hi) out.add(n); }
        Collections.sort(out, new Comparator<String>() { @Override public int compare(String a, String b) { int c = Long.compare(stamp(a), stamp(b)); return c != 0 ? c : a.compareTo(b); } });
        return out;
    }

    /** {t0, t1} with t1 >= t0 and t1 - t0 <= MAX_WINDOW_MS. */
    static long[] window(long t0, long t1) { long e = Math.max(t0, t1); if (e - t0 > MAX_WINDOW_MS) e = t0 + MAX_WINDOW_MS; return new long[] { t0, e }; }

    /** What one slice took. phone / ns (when kept) are the parsed times of the rows of the FIT window [fitLo, fitHi] (review 136H, F1), for H10Clock; nIn of them are inside the slice window. */
    static final class Result {
        long t0, t1, lo, hi, fitLo, fitHi, rows, bad, partial, bytes, noTime, firstMs = -1L, lastMs = -1L, timesCut, fitFirstMs = -1L, fitLastMs = -1L;
        boolean header;
        final boolean keep;
        long[] phone, ns; int n, nIn, lineMax;
        final List<String> sources = new ArrayList<>();
        final List<Long> sourceRows = new ArrayList<>();
        /** Files read only for the clock fit (they cannot hold a row of the slice window), with their rows in the fit window. */
        final List<String> fitSources = new ArrayList<>();
        final List<Long> fitSourceRows = new ArrayList<>();
        Result(boolean keep, int cap) { this.keep = keep; if (keep) { int c = Math.max(16, Math.min(MAX_FIT_ROWS, cap)); phone = new long[c]; ns = new long[c]; } }
    }

    static Result begin(long t0, long t1, boolean keepTimes) {
        long[] w = window(t0, t1); long lo = lo(w[0]), hi = hi(w[1]), flo = lo - FIT_MARGIN_MS, fhi = hi + FIT_MARGIN_MS;
        Result r = new Result(keepTimes, (int) Math.min(MAX_FIT_ROWS, (fhi - flo) * 143L / 1000L + 1024L));      // sized once (F6): no doubling, never more than MAX_FIT_ROWS
        r.t0 = w[0]; r.t1 = w[1]; r.lo = lo; r.hi = hi; r.fitLo = flo; r.fitHi = fhi;
        return r;
    }

    /** One source stream: its rows in the window go to out byte for byte (its header line only when no header was written yet). The stream is read to its end, not closed. */
    static void add(Result r, String name, InputStream in, OutputStream out) throws IOException { add(r, name, in, out, true); }
    /** copy = false: a file read only for the clock fit (review 136H, F1): nothing of it is written, its rows of the slice window are not taken, its odd lines are not counted. */
    static void add(Result r, String name, InputStream in, OutputStream out, boolean copy) throws IOException {
        long before = r.rows; int nBefore = r.n;
        byte[] buf = new byte[65536], line = new byte[512];
        int ll = 0, k; boolean first = true, skip = false;
        while ((k = in.read(buf)) > 0) {
            int i = 0;
            while (i < k) {
                int j = i; while (j < k && buf[j] != '\n') j++;
                boolean nl = j < k; int part = (nl ? j + 1 : k) - i;
                if (skip) { i += part; if (nl) { skip = false; first = false; } continue; }      // the rest of an over-long line
                if (ll + part > MAX_LINE) { if (copy) r.bad++; ll = 0; i += part; if (nl) first = false; else skip = true; continue; }      // F7: never buffered whole
                if (ll + part > line.length) line = Arrays.copyOf(line, Math.min(MAX_LINE, Math.max(line.length * 2, ll + part)));
                System.arraycopy(buf, i, line, ll, part); ll += part; i += part; if (ll > r.lineMax) r.lineMax = ll;
                if (nl) { take(r, line, ll, first, copy, out); first = false; ll = 0; }
            }
        }
        if (ll > 0 && copy) r.partial++;      // no newline yet: the recorder is writing it
        if (copy) { r.sources.add(name == null ? "?" : name); r.sourceRows.add(r.rows - before); }
        else { r.fitSources.add(name == null ? "?" : name); r.fitSourceRows.add((long) (r.n - nBefore)); }
    }

    /** Closes the slice: the header when nothing wrote one (an empty slice is the header alone). */
    static void end(Result r, OutputStream out) throws IOException {
        if (!r.header) header(r, out);
    }

    /** One stream, start to end. */
    static Result slice(InputStream in, long t0, long t1, OutputStream out) throws IOException {
        Result r = begin(t0, t1, false); add(r, "stream", in, out); end(r, out); return r;
    }

    /** Every h10_ecg file of dir that can hold rows of the window (pick), read in name order into one slice. With keepTimes also the files that can hold rows of the fit window (pickFit), read for
     *  the clock fit only; the slice's bytes are the same either way. */
    static Result sliceDir(File dir, long t0, long t1, OutputStream out, boolean keepTimes) throws IOException {
        Result r = begin(t0, t1, keepTimes);
        String[] names = dir == null ? null : dir.list();
        List<String> slice = pick(names, t0, t1);
        for (String nm : keepTimes ? pickFit(names, t0, t1) : slice) {
            File f = new File(dir, nm); if (!f.isFile()) continue;
            try (InputStream in = new FileInputStream(f)) { add(r, nm, in, out, slice.contains(nm)); }
        }
        end(r, out);
        return r;
    }

    private static void header(Result r, OutputStream out) throws IOException {
        byte[] h = (HEADER + "\n").getBytes(StandardCharsets.US_ASCII); out.write(h); r.bytes += h.length; r.header = true;
    }

    /** One whole line (with its newline). first = the first line of its stream (a header there is written once, never counted as bad). copy = false: only its time is kept, outside the slice window. */
    private static void take(Result r, byte[] l, int n, boolean first, boolean copy, OutputStream out) throws IOException {
        int i = 0; boolean neg = false;
        if (i < n && l[i] == '-') { neg = true; i++; }
        int d0 = i; long v = 0L;
        while (i < n && l[i] >= '0' && l[i] <= '9' && i - d0 < 19) { v = v * 10L + (l[i] - '0'); i++; }
        if (i == d0 || i >= n || l[i] != ',') {
            if (!copy) return;
            boolean words = n > 1 && ((l[0] >= 'A' && l[0] <= 'Z') || (l[0] >= 'a' && l[0] <= 'z'));
            if (first && words) { if (!r.header) { out.write(l, 0, n); r.bytes += n; r.header = true; } return; }      // the stream's header line
            r.bad++; return;
        }
        if (neg) v = -v;
        boolean in = v >= r.lo && v <= r.hi;      // the time is parsed before the window test (F1): a row of the fit window outside the slice still gives its time
        if (in && !copy) return;      // rows of the slice window come only from the slice's own files (as before)
        if (in) {
            if (!r.header) header(r, out);
            out.write(l, 0, n); r.bytes += n; r.rows++;
            if (r.firstMs < 0L || v < r.firstMs) r.firstMs = v;
            if (v > r.lastMs) r.lastMs = v;
        }
        if (!r.keep || v < r.fitLo || v > r.fitHi) return;
        int j = i + 1; boolean nn = false;
        if (j < n && l[j] == '-') { nn = true; j++; }
        int e0 = j; long t = 0L;
        while (j < n && l[j] >= '0' && l[j] <= '9' && j - e0 < 19) { t = t * 10L + (l[j] - '0'); j++; }
        if (j == e0 || j >= n || l[j] != ',') { if (in) r.noTime++; return; }
        if (r.n == r.phone.length) { r.timesCut++; return; }      // bounded (F6): never grown past the size made in begin()
        r.phone[r.n] = v; r.ns[r.n] = nn ? -t : t; r.n++; if (in) r.nIn++;
        if (r.fitFirstMs < 0L || v < r.fitFirstMs) r.fitFirstMs = v;
        if (v > r.fitLastMs) r.fitLastMs = v;
    }

    // ------------------------------------------------------------------ the run's end (LeadPull)
    /** The run's end on the phone clock and where it came from: the latest of the bundling copy's own stop and the other copies' newest status times (peerMs, 0 = none); the run's cap
     *  after the shared start when none is later than the start. {Long t1, String why}. */
    static Object[] runEnd(long ownEndMs, long[] peerMs, String[] peerWhy, long triAt, long capMs) {
        long t1 = 0L; String why = "";
        if (ownEndMs > t1) { t1 = ownEndMs; why = "own stop"; }
        if (peerMs != null) for (int i = 0; i < peerMs.length; i++) if (peerMs[i] > t1) { t1 = peerMs[i]; why = peerWhy != null && i < peerWhy.length && peerWhy[i] != null ? peerWhy[i] : "copy"; }
        if (t1 <= triAt) { t1 = triAt + Math.max(0L, capMs); why = "the run's cap (no stop known)"; }
        return new Object[] { t1, why };
    }

    // ------------------------------------------------------------------ h10_run.txt
    /** The text of H10/h10_run.txt. f may be null (no rows). t1Why = where the run's end came from; status = the H10 status line when the bundle was made. */
    static String runText(Result r, H10Clock.Fit f, String run, long triAt, String t1Why, String sliceName, String status, String by) {
        StringBuilder s = new StringBuilder();
        s.append("Polar H10 of one lead run: copy A's own H10 recording, the rows whose frame-arrival time (phone clock) is in the slice window, copied byte for byte from the recorder's files.\n");
        s.append("run: ").append(run == null || run.isEmpty() ? "-" : run).append('\n');
        s.append("shared start (phone clock, ms): ").append(triAt).append('\n');
        s.append("bundled by copy: ").append(by == null ? "?" : by).append('\n');
        s.append("H10 when bundled: ").append(status == null ? "?" : status).append('\n');
        s.append("run window (phone ms): ").append(r.t0).append(" .. ").append(r.t1).append("  (end from: ").append(t1Why == null ? "?" : t1Why).append(")\n");
        s.append("slice window (phone ms, frame arrival): ").append(r.lo).append(" .. ").append(r.hi).append("  (run start - ").append(BEFORE_MS / 1000L).append(" s .. run end + ").append(AFTER_MS / 1000L).append(" s)\n");
        s.append("source files read: ").append(r.sources.size()).append('\n');
        for (int i = 0; i < r.sources.size(); i++) s.append("  ").append(r.sources.get(i)).append("  rows in window ").append(r.sourceRows.get(i)).append('\n');
        if (!r.fitSources.isEmpty()) {      // review 136H (F1)
            s.append("files read for the clock fit only: ").append(r.fitSources.size()).append('\n');
            for (int i = 0; i < r.fitSources.size(); i++) s.append("  ").append(r.fitSources.get(i)).append("  rows in the fit window ").append(r.fitSourceRows.get(i)).append('\n');
        }
        if (r.rows <= 0L) {
            s.append(r.sources.isEmpty() ? "NO H10 DATA for this run: copy A has no h10_ecg file that overlaps the slice window (the H10 was not recording, or it records in another copy).\n"
                    : "NO H10 DATA for this run: the h10_ecg files read have no row in the slice window.\n");
            if (r.bad > 0L || r.partial > 0L) s.append("lines that are not a row: ").append(r.bad).append("; unfinished last lines: ").append(r.partial).append('\n');
            return s.toString();
        }
        s.append("slice file: ").append(sliceName).append("  rows ").append(r.rows).append("  bytes ").append(r.bytes).append("  (header line included)\n");
        s.append("first / last frame arrival (phone ms): ").append(r.firstMs).append(" / ").append(r.lastMs).append('\n');
        s.append("lines that are not a row (skipped): ").append(r.bad).append("; unfinished last lines (skipped): ").append(r.partial).append("; rows without a sample time (kept, not fitted): ").append(r.noTime).append('\n');
        if (r.keep) {      // review 136H (F1)
            s.append("clock fit window (phone ms, frame arrival): ").append(r.fitLo).append(" .. ").append(r.fitHi).append("  (slice window - / + ").append(FIT_MARGIN_MS / 60000L).append(" min, as far as recorded): rows ").append(r.n)
                    .append(" (").append(r.nIn).append(" of them in the slice window), first / last arrival ").append(r.fitFirstMs).append(" / ").append(r.fitLastMs).append(r.timesCut > 0L ? ", rows past the bound left out " + r.timesCut : "").append('\n');
        }
        if (f == null || !f.ok) { s.append("clock fit: not made (").append(f == null ? "no rows" : f.why).append(")\n"); return s.toString(); }
        s.append(String.format(Locale.US, "frames: %d (rows %d), frame pairs used for the H10 rate %d, gaps (lost frames or restarts) %d, frames below the envelope left out %d%n", f.frames, f.rows, f.pairs, f.gaps, f.early));
        s.append(String.format(Locale.US, "fs on the H10 clock: %.4f Hz%n", f.fsH10));
        s.append(String.format(Locale.US, "fs on the phone clock: %.4f Hz%n", f.fsPhone));
        s.append(String.format(Locale.US, "phone clock against the H10 clock: %+.1f ppm (phone ms per H10 second %.6f)%n", f.ppm, f.b));
        s.append(String.format(Locale.US, "frame lateness (arrival minus the lower envelope), ms: median %.1f  p90 %.1f  max %.1f%s%n", f.lateMedMs, f.lateP90Ms, f.lateMaxMs,
                f.statLo == Long.MIN_VALUE && f.statHi == Long.MAX_VALUE ? "" : "  (over the " + f.statFrames + " frames that arrive in the slice window)"));
        s.append(String.format(Locale.US, "lower envelope: phone_ms = %d + %.3f + %.6f * (h10_ns - %d) / 1e9  (h10_ns = sample_time_ns of a frame's LAST row; %d hull points)%n", f.refMs, f.a, f.b, f.refNs, f.hull));
        s.append("corrected time of sample i (0 = oldest) of a frame of n rows (rows sharing one phone_ms): the envelope at the frame's last row minus (n - 1 - i) * 1000 / fs_phone ms.\n");
        s.append("The sample_time_ns column steps by the nominal 1/130 s inside a frame (the recorder's rule); only each frame's last row carries the H10's own time.\n");
        s.append("Accuracy (review 136H): on real H10 data a fit of a window of a few minutes is good to about +-10 ms (the 5 ms of the app's test is synthetic data); lbscore.py fits the beats itself.\n");
        return s.toString();
    }
}
