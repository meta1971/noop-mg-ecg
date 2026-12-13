package com.noop.mgecg;

// FILE VERSION 0.136.0 (12 Dec 2026, H10): NEW. H10Slice (exact bytes, window edges, split files, empty, unfinished last line), H10Clock (a SYNTHETIC H10 stream at 129.914 Hz,
// 73-sample frames, 0-190 ms uniform random lateness: fs within 0.01 Hz on both clocks, every sample within 5 ms over fixed seeds; that 5 ms is a synthetic figure, not the accuracy on real
// data; lost frames and early frames), the run's end (H10Slice.runEnd), h10_run.txt, and H10Control's pure parts (the status line, the file name in the recorder's status, the session's log stamp).
// Review 136H: (F1) the clock fit over the slice window +- 10 min (fit-only files, the same slice bytes, the lateness over the slice window) and a resampling of the REAL lateness of 12 Dec
// (wide fit against the window-only fit); (F6) bounded buffers; (F7) a line with no newline is capped at 4 KB; (F8) two frames that arrive in the same ms (one 146-row frame).

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class H10Test {
    private H10Test() {}

    public static void main(String[] a) throws Exception {
        T.suite("H10Test");
        sliceBytes();
        sliceSplit();
        sliceEmpty();
        clockSynthetic();
        clockGapsAndEarly();
        clockThroughSlice();
        clockMerged();
        clockWideFit();
        clockDegenerate();
        sliceBounds();
        runEndAndText();
        controlLines();
        System.exit(T.done());
    }

    static byte[] b(String s) { return s.getBytes(StandardCharsets.US_ASCII); }
    static String s(byte[] x) { return new String(x, StandardCharsets.US_ASCII); }

    // ------------------------------------------------------------------ H10Slice: exact bytes and edges
    static void sliceBytes() throws Exception {
        long t0 = 1765550000000L, t1 = t0 + 120000L, lo = t0 - 30000L, hi = t1 + 15000L;
        String head = "phone_ms,sample_time_ns,uV\n";
        String r1 = (lo - 1) + ",755000000000000001,-12\n";      // just before
        String r2 = lo + ",755000000007692308,  33\n";            // on the lower edge (odd spacing kept)
        String r3 = lo + ",755000000015384615,-1048\r\n";         // same frame, a CR kept
        String bad = "phone_ms,sample_time_ns,uV\n";               // a second header inside the file (two files opened in one second)
        String r4 = (t0 + 5) + ",755000030000000000,7\n";
        String r5 = hi + ",755000165000000000,0\n";                 // on the upper edge
        String r6 = (hi + 1) + ",755000165007692308,1\n";           // just after
        String part = (t0 + 6) + ",755000030007692308,9";           // no newline: being written
        byte[] src = b(head + r1 + r2 + r3 + bad + r4 + r5 + r6 + part);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        H10Slice.Result r = H10Slice.slice(new ByteArrayInputStream(src), t0, t1, out);
        T.eq("slice: exact bytes (header, the rows inside [t0-30 s, t1+15 s] byte for byte)", head + r2 + r3 + r4 + r5, s(out.toByteArray()));
        T.eq("slice: rows", 4L, r.rows);
        T.eq("slice: the inner header line is counted as not a row", 1L, r.bad);
        T.eq("slice: the unfinished last line is counted, not copied", 1L, r.partial);
        T.eq("slice: bytes counted = bytes written", (long) out.size(), r.bytes);
        T.eq("slice: first arrival", lo, r.firstMs);
        T.eq("slice: last arrival", hi, r.lastMs);
        T.eq("slice: window lo", lo, r.lo);
        T.eq("slice: window hi", hi, r.hi);
        // no header in the source: the recorder's header is put first, rows unchanged
        out.reset();
        H10Slice.Result r9 = H10Slice.slice(new ByteArrayInputStream(b(r2 + r4)), t0, t1, out);
        T.eq("slice: a source without header gets the recorder's header", head + r2 + r4, s(out.toByteArray()));
        T.eq("slice: its rows", 2L, r9.rows);
        // a header of other words is kept as it is
        out.reset();
        H10Slice.slice(new ByteArrayInputStream(b("ms,ns,uv\n" + r4)), t0, t1, out);
        T.eq("slice: the source's own header line is kept byte for byte", "ms,ns,uv\n" + r4, s(out.toByteArray()));
        // an empty or numeric first line is not a header: counted, the recorder's header put before the first row
        out.reset();
        H10Slice.Result re = H10Slice.slice(new ByteArrayInputStream(b("\n" + r4)), t0, t1, out);
        T.eq("slice: an empty first line is not taken as the header", head + r4, s(out.toByteArray()));
        T.eq("slice: the empty first line is counted as not a row", 1L, re.bad);
        // a long stream through the 64 KB buffer: every row is cut and copied whole
        StringBuilder big = new StringBuilder(head), want = new StringBuilder(head);
        for (int i = 0; i < 30000; i++) { long ph = lo - 5000L + i * 10L; String row = ph + "," + (755000000000000000L + i * 7692308L) + "," + ((i * 37) % 2001 - 1000) + "\n"; big.append(row); if (ph >= lo && ph <= hi) want.append(row); }
        out.reset();
        H10Slice.Result rb = H10Slice.slice(new ByteArrayInputStream(b(big.toString())), t0, t1, out);
        T.ok("slice: 30,000 rows over many buffers, exact bytes", want.toString().equals(s(out.toByteArray())));
        T.eq("slice: 30,000 rows: rows in the window", 16501L, rb.rows);
        // the window is never longer than MAX_WINDOW_MS, never backwards
        long[] w = H10Slice.window(t0, t0 + 10L * 3600000L);
        T.eq("window: capped at 30 minutes", t0 + H10Slice.MAX_WINDOW_MS, w[1]);
        T.eq("window: an end before the start is the start", t0, H10Slice.window(t0, t0 - 5000L)[1]);
    }

    // ------------------------------------------------------------------ H10Slice: a recording split over several files
    static void sliceSplit() throws Exception {
        File dir = Files.createTempDirectory("h10slice").toFile();
        try {
            long t0 = 1765550000000L, t1 = t0 + 200000L, lo = t0 - 30000L, hi = t1 + 15000L;
            String head = "phone_ms,sample_time_ns,uV\n";
            long sA = (t0 - 25L * 60000L) / 1000L;      // opened 25 min before the run: holds its first part
            long sB = (t0 + 60000L) / 1000L;            // the reconnect file, inside the run
            long sOld = (lo - H10Slice.ROLL_MS - 1000L) / 1000L;      // too old to hold a row of the window
            long sLate = (hi + 2000L) / 1000L;          // opened after the window
            StringBuilder fa = new StringBuilder(head), fb = new StringBuilder(head), want = new StringBuilder(head);
            for (long ph = t0 - 60000L; ph < t0 + 50000L; ph += 560L) { String row = ph + "," + (ph * 1000000L) + ",5\n"; fa.append(row); if (ph >= lo && ph <= hi) want.append(row); }
            for (long ph = sB * 1000L + 300L; ph < t1 + 40000L; ph += 560L) { String row = ph + "," + (ph * 1000000L) + ",-5\n"; fb.append(row); if (ph >= lo && ph <= hi) want.append(row); }
            write(new File(dir, "h10_ecg_" + sA + ".csv"), fa.toString());
            write(new File(dir, "h10_ecg_" + sB + ".csv"), fb.toString());
            write(new File(dir, "h10_ecg_" + sOld + ".csv"), head + (t0 + 1000L) + ",1,1\n");      // a row in the window, but the file is too old to be read (it cannot hold one)
            write(new File(dir, "h10_ecg_" + sLate + ".csv"), head + (hi + 2500L) + ",1,1\n");
            write(new File(dir, "h10_rr_" + sA + ".csv"), "phone_ms,bpm,rr_ms\n" + t0 + ",60,1000.0\n");
            write(new File(dir, "h10_ecg_" + sA + ".csv.part"), head + t0 + ",1,1\n");
            String[] names = dir.list();
            List<String> pk = H10Slice.pick(names, t0, t1);
            T.eq("pick: the two files of the run, oldest first", Arrays.asList("h10_ecg_" + sA + ".csv", "h10_ecg_" + sB + ".csv"), pk);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            H10Slice.Result r = H10Slice.sliceDir(dir, t0, t1, out, true);
            T.ok("split: header once, then file A's rows, then file B's, byte for byte", want.toString().equals(s(out.toByteArray())));
            T.eq("split: two sources", 2, r.sources.size());
            T.eq("split: rows = sum of the sources' rows", r.rows, r.sourceRows.get(0) + r.sourceRows.get(1));
            T.ok("split: both files gave rows", r.sourceRows.get(0) > 0 && r.sourceRows.get(1) > 0);
            // review 136H (F1), updated on purpose: the times are those of the FIT window (slice window +- 10 min), so they include rows outside the slice window
            long fitWant = 0L; for (String f2 : new String[] { fa.toString(), fb.toString() }) for (String ln : f2.split("\n")) { if (ln.startsWith("phone")) continue; long ph = Long.parseLong(ln.substring(0, ln.indexOf(','))); if (ph >= lo - H10Slice.FIT_MARGIN_MS && ph <= hi + H10Slice.FIT_MARGIN_MS) fitWant++; }
            T.eq("split: times kept for every row of the fit window (the late file's row too)", fitWant + 1L, (long) r.n);
            T.eq("split: times of the slice window = the slice's rows", r.rows, (long) r.nIn);
            T.eq("split: the files around the window are read for the fit only (oldest first)", Arrays.asList("h10_ecg_" + sOld + ".csv", "h10_ecg_" + sLate + ".csv"), r.fitSources);
            T.eq("split: a fit-only file gives no row of the slice window (the too-old file's in-window row is not taken), the late file one fit row", Arrays.asList(0L, 1L), r.fitSourceRows);
            ByteArrayOutputStream out2 = new ByteArrayOutputStream();
            H10Slice.Result r2 = H10Slice.sliceDir(dir, t0, t1, out2, false);
            T.ok("split: the slice's bytes are the same with and without the fit window", Arrays.equals(out.toByteArray(), out2.toByteArray()) && r2.rows == r.rows && r2.bad == r.bad && r2.partial == r.partial && r2.fitSources.isEmpty());
            T.eq("pickFit: the window's files and the ones around them", Arrays.asList("h10_ecg_" + sOld + ".csv", "h10_ecg_" + sA + ".csv", "h10_ecg_" + sB + ".csv", "h10_ecg_" + sLate + ".csv"), H10Slice.pickFit(names, t0, t1));
            String rt = H10Slice.runText(r, H10Clock.fit(r.phone, r.ns, r.n, r.lo, r.hi), "L1", t0, "own stop", "H10/x.csv", "H10 off", "A");
            T.ok("h10_run.txt: the fit window and the fit-only files", rt.contains("clock fit window (phone ms, frame arrival): " + (lo - H10Slice.FIT_MARGIN_MS) + " .. " + (hi + H10Slice.FIT_MARGIN_MS)) && rt.contains("files read for the clock fit only: 2") && rt.contains("  h10_ecg_" + sLate + ".csv  rows in the fit window 1"));
            T.eq("split: one header line in the slice", 1, count(s(out.toByteArray()), "phone_ms"));
            T.eq("stamp: h10_ecg_<s>.csv", sA, H10Slice.stamp("h10_ecg_" + sA + ".csv"));
            T.eq("stamp: other names", -1L, H10Slice.stamp("h10_ecg_" + sA + ".csv.part"));
            T.eq("stamp: not digits", -1L, H10Slice.stamp("h10_ecg_12a.csv"));
        } finally { rm(dir); }
    }

    // ------------------------------------------------------------------ H10Slice: nothing to cut
    static void sliceEmpty() throws Exception {
        long t0 = 1765550000000L, t1 = t0 + 120000L;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        H10Slice.Result r = H10Slice.slice(new ByteArrayInputStream(new byte[0]), t0, t1, out);
        T.eq("empty stream: the header alone", "phone_ms,sample_time_ns,uV\n", s(out.toByteArray()));
        T.eq("empty stream: no rows", 0L, r.rows);
        out.reset();
        r = H10Slice.slice(new ByteArrayInputStream(b("phone_ms,sample_time_ns,uV\n")), t0, t1, out);
        T.eq("header only: the header alone", "phone_ms,sample_time_ns,uV\n", s(out.toByteArray()));
        T.eq("header only: no rows, nothing counted as bad", 0L, r.rows + r.bad);
        out.reset();
        r = H10Slice.slice(new ByteArrayInputStream(b("phone_ms,sample_time_ns,uV\n" + (t0 - 31000L) + ",1,1\n" + (t1 + 16000L) + ",1,1\n")), t0, t1, out);
        T.eq("rows outside only: the header alone", "phone_ms,sample_time_ns,uV\n", s(out.toByteArray()));
        File dir = Files.createTempDirectory("h10empty").toFile();
        try {
            out.reset();
            H10Slice.Result rd = H10Slice.sliceDir(dir, t0, t1, out, true);
            T.eq("empty folder: no sources", 0, rd.sources.size());
            T.eq("empty folder: the header alone", "phone_ms,sample_time_ns,uV\n", s(out.toByteArray()));
            String txt = H10Slice.runText(rd, null, "L1", t0, "own stop", "H10/h10_ecg_slice_" + t0 + ".csv", "H10 off", "A");
            T.ok("h10_run.txt says there is no H10 data", txt.contains("NO H10 DATA") && txt.contains("no h10_ecg file"));
            T.ok("h10_run.txt: the window and the status", txt.contains("slice window (phone ms, frame arrival): " + (t0 - 30000L) + " .. " + (t1 + 15000L)) && txt.contains("H10 when bundled: H10 off"));
            T.ok("h10_run.txt: no slice file line when there are no rows", !txt.contains("slice file:"));
            H10Slice.sliceDir(null, t0, t1, new ByteArrayOutputStream(), false);
            T.ok("no folder: no exception", true);
        } finally { rm(dir); }
    }

    // ------------------------------------------------------------------ H10Clock: the synthetic stream
    static final double FS = 129.914, FS_PH = 129.900;
    static final long H0 = 755000000000000000L;      // ns since 2000 on the H10 clock
    static final double P0 = 1765550000000.0;          // phone ms of sample 0
    /** H10 time of sample m (ns). */
    static long h10Ns(long m) { return H0 + Math.round(m * 1e9 / FS); }
    /** True phone time of sample m (ms): the phone clock runs FS / FS_PH times as fast as the H10's. */
    static double truePh(long m) { return P0 + m * 1000.0 / FS_PH; }

    /** The rows a recorder would write: frames of 73 samples, arrival = floor(true time of the frame's last sample + lateness 0-190 ms), sample_time_ns by the recorder's rule. drop = frames not sent; early = frames that arrive 300 ms early. */
    static long[][] stream(int frames, long seed, java.util.Set<Integer> drop, java.util.Set<Integer> early) { return streamX(frames, seed, drop, early, false, 0, new int[1]); }

    /** Review 136H (F1): the frame lateness of the two real recordings of 12 Dec (h10_ecg_1797111907 / _1797115508, 2960 frames, each against its whole-file fit), pooled: quantiles REAL_Q -> REAL_LATE ms.
     *  The floor is sparse (5 frames within 1 ms, 20 within 5 ms), so a fit of a few minutes often has no frame near it. */
    static final double[] REAL_Q = { 0, .002, .005, .01, .02, .03, .05, .075, .1, .15, .2, .3, .4, .5, .6, .7, .8, .9, .95, .98, .99, .995, 1 };
    static final double[] REAL_LATE = { 0.0, 1.3, 4.4, 7.6, 11.5, 14.8, 19.3, 24.4, 28.0, 34.0, 39.0, 47.8, 56.0, 64.1, 72.4, 81.6, 93.5, 109.9, 126.3, 149.8, 162.6, 173.3, 209.4 };
    static double realLate(Random rnd) {
        double u = rnd.nextDouble(); int i = 1; while (i < REAL_Q.length - 1 && REAL_Q[i] < u) i++;
        return REAL_LATE[i - 1] + (u - REAL_Q[i - 1]) / (REAL_Q[i] - REAL_Q[i - 1]) * (REAL_LATE[i] - REAL_LATE[i - 1]);
    }
    /** stream(), with the real lateness (real) and, every mergeEvery-th frame, two frames that arrive in the same ms (frame f takes frame f+1's arrival: the recorder writes them as one 146-row frame);
     *  merged[0] = how many pairs were merged. The draws are the same as stream()'s, so stream() is unchanged. */
    static long[][] streamX(int frames, long seed, java.util.Set<Integer> drop, java.util.Set<Integer> early, boolean real, int mergeEvery, int[] merged) {
        Random rnd = new Random(seed); int n = 73;
        long[] arrF = new long[frames];
        for (int f = 0; f < frames; f++) { double late = real ? realLate(rnd) : rnd.nextDouble() * 190.0; long last = (long) f * n + n - 1; arrF[f] = (long) Math.floor(truePh(last) + (early.contains(f) ? -300.0 : late)); }
        merged[0] = 0;
        if (mergeEvery > 0) for (int f = mergeEvery - 1; f + 1 < frames; f += mergeEvery) if (!drop.contains(f) && !drop.contains(f + 1) && !early.contains(f) && !early.contains(f + 1)) { arrF[f] = arrF[f + 1]; merged[0]++; }
        long[] ph = new long[frames * n], ns = new long[frames * n], m = new long[frames * n]; int k = 0;
        for (int f = 0; f < frames; f++) {
            if (drop.contains(f)) continue;
            long last = (long) f * n + n - 1, tsLast = h10Ns(last);
            for (int i = 0; i < n; i++) { ph[k] = arrF[f]; ns[k] = PolarPmd.sampleNs(tsLast, n, i); m[k] = (long) f * n + i; k++; }
        }
        return new long[][] { Arrays.copyOf(ph, k), Arrays.copyOf(ns, k), Arrays.copyOf(m, k) };
    }

    static double maxErr(H10Clock.Fit f, long[][] st, java.util.Set<Integer> skipFrames) {
        double[] t = H10Clock.corrected(f, st[0].length); double mx = 0;
        for (int r = 0; r < t.length; r++) { if (skipFrames.contains((int) (st[2][r] / 73))) continue; mx = Math.max(mx, Math.abs(t[r] - truePh(st[2][r]))); }
        return mx;
    }

    static void clockSynthetic() {
        java.util.Set<Integer> none = new java.util.HashSet<>();
        int frames = 430;      // about 4 minutes
        long[][] st = stream(frames, 20261212L, none, none);
        H10Clock.Fit f = H10Clock.fit(st[0], st[1], st[0].length);
        T.ok("clock: fitted (" + f.why + ")", f.ok);
        T.eq("clock: frames found", frames, f.frames);
        T.eq("clock: no gaps", 0, f.gaps);
        T.eq("clock: no early frames", 0, f.early);
        T.near("clock: fs on the H10 clock (129.914)", FS, f.fsH10, 0.01);
        T.near("clock: fs on the phone clock (129.900)", FS_PH, f.fsPhone, 0.01);
        double err = maxErr(f, st, none);
        T.ok(String.format(java.util.Locale.US, "clock (synthetic data): every sample's corrected phone time within 5 ms (max %.2f ms)", err), err <= 5.0);
        T.near("clock: median lateness about 95 ms (uniform 0-190)", 95.0, f.lateMedMs, 20.0);
        T.ok("clock: max lateness at most 192 ms", f.lateMaxMs <= 192.0 && f.lateMaxMs > 150.0);
        T.ok("clock: no frame below the envelope", min(f.lateMs) >= -1e-6);
        T.near("clock: ppm of the phone against the H10 (+107.8)", (FS / FS_PH - 1.0) * 1e6, f.ppm, 30.0);
        // several seeds: the rule holds, not one lucky draw
        double worst = 0, worstFs = 0;
        for (long seed = 1; seed <= 12; seed++) {
            long[][] s2 = stream(260 + (int) seed * 20, seed * 7919L, none, none);
            H10Clock.Fit g = H10Clock.fit(s2[0], s2[1], s2[0].length);
            if (!g.ok) { worst = 999; continue; }
            worst = Math.max(worst, maxErr(g, s2, none)); worstFs = Math.max(worstFs, Math.max(Math.abs(g.fsH10 - FS), Math.abs(g.fsPhone - FS_PH)));
        }
        System.out.println(String.format(java.util.Locale.US, "h10 clock (synthetic, uniform 0-190 ms lateness, 12 fixed seeds): worst sample error %.2f ms, worst fs error %.4f Hz", worst, worstFs));
        T.ok(String.format(java.util.Locale.US, "clock (synthetic data, fixed seeds): 12 seeds, 2.4-4.6 min each: every sample within 5 ms (worst %.2f ms)", worst), worst <= 5.0);
        T.ok(String.format(java.util.Locale.US, "clock: 12 seeds: fs within 0.01 Hz on both clocks (worst %.4f Hz)", worstFs), worstFs <= 0.01);
    }

    static void clockGapsAndEarly() {
        java.util.Set<Integer> drop = new java.util.HashSet<>(Arrays.asList(50, 51, 200, 333)), early = new java.util.HashSet<>(Arrays.asList(120, 280));
        long[][] st = stream(430, 4242L, drop, early);
        H10Clock.Fit f = H10Clock.fit(st[0], st[1], st[0].length);
        T.ok("gaps: fitted (" + f.why + ")", f.ok);
        T.eq("gaps: frames found (430 - 4 lost)", 426, f.frames);
        T.eq("gaps: three gaps (50-51, 200, 333)", 3, f.gaps);
        T.eq("gaps: two early frames left out of the envelope", 2, f.early);
        T.near("gaps: fs on the H10 clock", FS, f.fsH10, 0.01);
        T.near("gaps: fs on the phone clock", FS_PH, f.fsPhone, 0.01);
        double err = maxErr(f, st, early);
        T.ok(String.format(java.util.Locale.US, "gaps (synthetic data): every sample (early frames aside) within 5 ms (max %.2f ms)", err), err <= 5.0);
        T.ok("gaps: the early frames show as negative lateness", f.lateMs[idxOfFrame(f, st, 120)] < -100.0);
    }

    static int idxOfFrame(H10Clock.Fit f, long[][] st, int frame) {
        for (int k = 0; k < f.fStart.length; k++) if (st[2][f.fStart[k]] / 73 == frame) return k;
        return 0;
    }

    /** The synthetic stream written as the recorder writes it, read back through H10Slice: the same fit. */
    static void clockThroughSlice() throws Exception {
        java.util.Set<Integer> none = new java.util.HashSet<>();
        long[][] st = stream(300, 99L, none, none);
        StringBuilder csv = new StringBuilder("phone_ms,sample_time_ns,uV\n");
        for (int r = 0; r < st[0].length; r++) csv.append(st[0][r]).append(',').append(st[1][r]).append(',').append((r * 13) % 900 - 450).append('\n');
        long t0 = st[0][0] + 30000L, t1 = st[0][st[0].length - 1] - 15000L;      // the slice window is exactly the whole stream
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        H10Slice.Result r = H10Slice.begin(t0, t1, true);
        H10Slice.add(r, "h10_ecg_x.csv", new ByteArrayInputStream(b(csv.toString())), out); H10Slice.end(r, out);
        T.eq("through the slice: every row", (long) st[0].length, r.rows);
        T.ok("through the slice: the file comes out unchanged", csv.toString().equals(s(out.toByteArray())));
        H10Clock.Fit f = H10Clock.fit(r.phone, r.ns, r.n);
        T.ok("through the slice: fitted", f.ok);
        T.near("through the slice: fs H10", FS, f.fsH10, 0.01);
        T.near("through the slice: fs phone", FS_PH, f.fsPhone, 0.01);
        T.ok("through the slice (synthetic data): every sample within 5 ms", maxErr(f, st, none) <= 5.0);
        String txt = H10Slice.runText(r, f, "L4", t0, "copy C done", "H10/h10_ecg_slice_" + t0 + ".csv", "H10 recording, 5 min, last frame 0.3 s ago", "A");
        T.ok("h10_run.txt: fs lines", txt.contains("fs on the H10 clock: 129.9") && txt.contains("fs on the phone clock: 129."));
        T.ok("h10_run.txt: lateness line", txt.contains("frame lateness (arrival minus the lower envelope), ms: median"));
        T.ok("h10_run.txt: source line with its rows", txt.contains("  h10_ecg_x.csv  rows in window " + st[0].length));
        T.ok("h10_run.txt: slice file line", txt.contains("slice file: H10/h10_ecg_slice_" + t0 + ".csv  rows " + st[0].length + "  bytes " + out.size()));
        T.ok("h10_run.txt: end source", txt.contains("(end from: copy C done)"));
    }

    /** Review 136H (F8): two frames that arrive in the same ms are one 146-row frame; anchored at its LAST row it is timed right (a first-row anchor would be 73 samples off). */
    static void clockMerged() {
        java.util.Set<Integer> none = new java.util.HashSet<>();
        double worst = 0; boolean counts = true; int pairs = 0; boolean len146 = false;
        for (long seed = 1; seed <= 12; seed++) {
            int frames = 260 + (int) seed * 20; int[] mg = new int[1];
            long[][] st = streamX(frames, seed * 7919L, none, none, false, 25, mg);
            H10Clock.Fit g = H10Clock.fit(st[0], st[1], st[0].length);
            if (!g.ok) { worst = 999; continue; }
            counts &= g.frames == frames - mg[0]; pairs += mg[0];
            for (int L : g.fLen) if (L == 146) len146 = true;
            worst = Math.max(worst, maxErr(g, st, none));
        }
        System.out.println(String.format(java.util.Locale.US, "h10 clock (synthetic, merged same-ms pairs every 25th frame, 12 fixed seeds, %d pairs): worst sample error %.2f ms", pairs, worst));
        T.ok("merged (synthetic data): every 25th frame shares its arrival ms with the next one (" + pairs + " pairs over 12 seeds)", pairs > 100);
        T.ok("merged: frames found = frames sent - merged pairs, on every seed", counts);
        T.ok("merged: a merged pair is one frame of 146 rows", len146);
        T.ok(String.format(java.util.Locale.US, "merged (synthetic data, fixed seeds): every sample within 5 ms (worst %.2f ms)", worst), worst <= 5.0);
    }

    /** Review 136H (F1): the real lateness resampled; a 3-minute run window in a 26-minute recording. The slice window alone (as before) against the slice window +- 10 min (as LeadPull now fits). */
    static void clockWideFit() throws Exception {
        java.util.Set<Integer> none = new java.util.HashSet<>();
        int seeds = 8; double[] nar = new double[seeds], wid = new double[seeds]; boolean bytesSame = true, stat = true;
        for (int sd = 0; sd < seeds; sd++) {
            long[][] st = streamX(2780, 31337L + sd * 104729L, none, none, true, 0, new int[1]);      // 2780 frames = 26 min
            long t0 = (long) P0 + 690000L, t1 = t0 + 180000L, lo = H10Slice.lo(t0), hi = H10Slice.hi(t1);
            StringBuilder csv = new StringBuilder("phone_ms,sample_time_ns,uV\n"), inWin = new StringBuilder("phone_ms,sample_time_ns,uV\n");
            int a0 = -1, b0 = -1;      // the slice window's rows in st
            for (int r = 0; r < st[0].length; r++) { String row = st[0][r] + "," + st[1][r] + "," + ((r * 13) % 900 - 450) + "\n"; csv.append(row); if (st[0][r] >= lo && st[0][r] <= hi) { inWin.append(row); if (a0 < 0) a0 = r; b0 = r; } }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            H10Slice.Result r = H10Slice.begin(t0, t1, true);
            H10Slice.add(r, "h10_ecg_x.csv", new ByteArrayInputStream(b(csv.toString())), out); H10Slice.end(r, out);
            bytesSame &= inWin.toString().equals(s(out.toByteArray()));
            int f0 = 0; while (st[0][f0] < r.fitLo) f0++;      // the first row of the fit window (arrivals rise: the lateness spread is below a frame's 562 ms)
            H10Clock.Fit fw = H10Clock.fit(r.phone, r.ns, r.n, r.lo, r.hi);
            long[] np = Arrays.copyOfRange(st[0], a0, b0 + 1), nn = Arrays.copyOfRange(st[1], a0, b0 + 1);
            H10Clock.Fit fn = H10Clock.fit(np, nn, np.length);
            int inFrames = 0; for (int k = 0; k < fw.fArrMs.length; k++) if (fw.fArrMs[k] >= lo && fw.fArrMs[k] <= hi) inFrames++;
            stat &= fw.ok && fn.ok && fw.statFrames == inFrames && fw.frames > fn.frames * 5;
            double[] tw = H10Clock.corrected(fw, r.n), tn = H10Clock.corrected(fn, np.length);
            for (int q = a0; q <= b0; q++) { wid[sd] = Math.max(wid[sd], Math.abs(tw[q - f0] - truePh(st[2][q]))); nar[sd] = Math.max(nar[sd], Math.abs(tn[q - a0] - truePh(st[2][q]))); }
        }
        double[] ws = wid.clone(), ns2 = nar.clone(); Arrays.sort(ws); Arrays.sort(ns2);
        System.out.println(String.format(java.util.Locale.US, "h10 wide fit (real lateness resampled, 3-min run window, 8 fixed seeds): worst sample error per seed, window +- 10 min %s ms; window alone %s ms", fmt(wid), fmt(nar)));
        T.ok("wide fit: the slice's bytes are the slice window's rows only", bytesSame);
        T.ok("wide fit: 10 min each side are fitted, the lateness is over the slice window's frames", stat);
        T.ok(String.format(java.util.Locale.US, "wide fit (real lateness resampled, 8 seeds): worst sample error of the 3-min window %.1f ms (window alone %.1f ms), median %.1f ms (window alone %.1f ms)", ws[seeds - 1], ns2[seeds - 1], (ws[3] + ws[4]) / 2, (ns2[3] + ns2[4]) / 2), ws[seeds - 1] <= WIDE_WORST_MS && (ws[3] + ws[4]) / 2 < (ns2[3] + ns2[4]) / 2);
    }
    static final double WIDE_WORST_MS = 5.0;      // 8 fixed seeds gave 0.2-1.3 ms (the window alone 0.6-20.7 ms)
    static String fmt(double[] v) { StringBuilder b = new StringBuilder(); for (double x : v) b.append(b.length() == 0 ? "" : " ").append(String.format(java.util.Locale.US, "%.1f", x)); return b.toString(); }

    /** Review 136H (F6, F7): bounded buffers. */
    static void sliceBounds() throws Exception {
        long t0 = 1765550000000L, t1 = t0 + 120000L, lo = t0 - 30000L;
        String head = "phone_ms,sample_time_ns,uV\n", r1 = lo + ",755000000007692308,33\n", r2 = (t0 + 5) + ",755000030000000000,7\n";
        // a line over 4 KB with its newline: dropped, counted, the rows after it kept
        StringBuilder longL = new StringBuilder(); for (int i = 0; i < 9000; i++) longL.append('7'); longL.append('\n');
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        H10Slice.Result r = H10Slice.slice(new ByteArrayInputStream(b(head + r1 + longL + r2)), t0, t1, out);
        T.eq("F7: a 9000-byte line is dropped, the rows around it kept", head + r1 + r2, s(out.toByteArray()));
        T.eq("F7: the long line counted as not a row", 1L, r.bad);
        T.ok("F7: never buffered past 4 KB (" + r.lineMax + ")", r.lineMax <= H10Slice.MAX_LINE && H10Slice.MAX_LINE == 4096);
        // a zero-filled tail with no newline (a power cut): 40 MB streamed, never held
        final long tail = 40L << 20; final byte[] pre = b(head + r1 + r2);
        java.io.InputStream zeros = new java.io.InputStream() {
            long pos = 0;
            @Override public int read() { if (pos >= pre.length + tail) return -1; int v = pos < pre.length ? pre[(int) pos] : 0; pos++; return v; }
            @Override public int read(byte[] x, int off, int len) { if (pos >= pre.length + tail) return -1; int k = 0; while (k < len && pos < pre.length + tail) { x[off + k++] = pos < pre.length ? pre[(int) pos] : 0; pos++; } return k; }
        };
        out.reset();
        r = H10Slice.slice(zeros, t0, t1, out);
        T.eq("F7: a 40 MB zero tail with no newline: the rows before it, nothing of the tail", head + r1 + r2, s(out.toByteArray()));
        T.ok("F7: the tail is one dropped line, not an unfinished row, and the buffer stayed at 4 KB (" + r.lineMax + ")", r.bad == 1L && r.partial == 0L && r.lineMax <= 4096);
        // review 136F: an over-long line that crosses read() boundaries (at most 1000 bytes a read) is skipped up to its newline; the row after it is kept
        final byte[] chunked = b(head + r1 + longL + r2);
        java.io.InputStream small = new java.io.InputStream() {
            int pos = 0;
            @Override public int read() { return pos < chunked.length ? chunked[pos++] : -1; }
            @Override public int read(byte[] x, int off, int len) { if (pos >= chunked.length) return -1; int k = Math.min(Math.min(len, 1000), chunked.length - pos); System.arraycopy(chunked, pos, x, off, k); pos += k; return k; }
        };
        out.reset();
        r = H10Slice.slice(small, t0, t1, out);
        T.eq("F7: a 9000-byte line over 10 reads is skipped to its newline, the row after it kept", head + r1 + r2, s(out.toByteArray()));
        T.ok("F7: over 10 reads: one dropped line, no unfinished row, the buffer at 4 KB at most (" + r.lineMax + ")", r.bad == 1L && r.partial == 0L && r.rows == 2L && r.lineMax <= 4096);
        // F6: the time arrays are made once, bounded; the byte buffer is sized for the window
        H10Slice.Result big = H10Slice.begin(t0, t0 + 10L * 3600000L, true);
        T.eq("F6: the times of the widest fit window (30-min cap, 45 s, 2 x 10 min at 143 rows/s)", 435435, H10Slice.MAX_FIT_ROWS);
        T.eq("F6: a capped window's arrays are MAX_FIT_ROWS long, made once", H10Slice.MAX_FIT_ROWS, big.phone.length);
        T.ok("F6: a 2-min run's arrays: 2 min + 45 s + 20 min at 143 rows/s", H10Slice.begin(t0, t1, true).phone.length == (int) ((H10Slice.hi(t1) - H10Slice.lo(t0) + 2L * H10Slice.FIT_MARGIN_MS) * 143L / 1000L + 1024L));
        T.eq("F6: no arrays without keepTimes", null, H10Slice.begin(t0, t1, false).phone);
        int capB = H10Slice.bytesHint(t0, t0 + 10L * 3600000L);
        T.ok("F6: the byte buffer of a capped window holds the measured 30-min slice (9.09 MB, 239,659 rows) without doubling: " + capB, capB >= 9090000 && capB <= (12 << 20));
        T.eq("F6: a short run's byte buffer is 1 MB at least", 1 << 20, H10Slice.bytesHint(t0, t0 + 60000L));
        // the bound holds: rows past MAX_FIT_ROWS are counted, never grown into
        H10Slice.Result tiny = H10Slice.begin(t0, t1, true);
        StringBuilder many = new StringBuilder(head); int over = tiny.phone.length + 50;
        for (int i = 0; i < over; i++) many.append(lo + (i % 1000)).append(',').append(755000000000000000L + i * 7692308L).append(",1\n");
        H10Slice.add(tiny, "x", new ByteArrayInputStream(b(many.toString())), new ByteArrayOutputStream());
        T.ok("F6: times past the arrays' size are counted as cut, the arrays never grow", tiny.timesCut == 50L && tiny.n == tiny.phone.length && tiny.rows == over);
    }

    static void clockDegenerate() {
        H10Clock.Fit f = H10Clock.fit(new long[0], new long[0], 0);
        T.ok("clock: no rows -> not ok, says why", !f.ok && f.why.length() > 0);
        java.util.Set<Integer> none = new java.util.HashSet<>();
        long[][] st = stream(3, 5L, none, none);
        f = H10Clock.fit(st[0], st[1], st[0].length);
        T.ok("clock: 3 frames -> not ok", !f.ok);
        T.ok("clock: corrected of a failed fit is NaN", Double.isNaN(H10Clock.corrected(f, 5)[0]));
        T.ok("clock: null arrays -> not ok, no exception", !H10Clock.fit(null, null, 10).ok);
    }

    // ------------------------------------------------------------------ the run's end and the status line
    static void runEndAndText() {
        long tri = 1765550000000L;
        Object[] e = H10Slice.runEnd(tri + 125000L, new long[] { 0L, tri + 131000L }, new String[] { "copy A", "copy C done" }, tri, 240000L);
        T.eq("runEnd: the later of own stop and a peer's status", tri + 131000L, (Long) e[0]);
        T.eq("runEnd: says where it came from", "copy C done", e[1]);
        e = H10Slice.runEnd(tri + 125000L, new long[] { tri + 90000L }, new String[] { "copy B recording" }, tri, 240000L);
        T.eq("runEnd: own stop when it is later", tri + 125000L, (Long) e[0]);
        T.eq("runEnd: own stop named", "own stop", e[1]);
        e = H10Slice.runEnd(0L, new long[] { 0L, 0L }, new String[] { "copy B", "copy C" }, tri, 240000L);
        T.eq("runEnd: nothing known -> the cap", tri + 240000L, (Long) e[0]);
        T.ok("runEnd: the cap named", String.valueOf(e[1]).contains("cap"));
        e = H10Slice.runEnd(tri - 5000L, null, null, tri, 240000L);
        T.eq("runEnd: a stop before the start is not an end", tri + 240000L, (Long) e[0]);
    }

    static void controlLines() {
        T.eq("line: off", "H10 off", H10Control.line(false, true, -1L, false, -1L, "idle", true));
        T.eq("line: off in copy B / C", "H10 off (the H10 is run by copy A)", H10Control.line(false, true, -1L, false, -1L, "stopped", false));
        T.eq("line: off after a failure (first line of the reason)", "H10 off (stopped: H10 not found. Put the strap on)", H10Control.line(false, true, -1L, false, -1L, "STOPPED: H10 not found. Put the strap on\nmore", true));
        T.ok("line: a long reason is cut", H10Control.line(false, true, -1L, false, -1L, "STOPPED: " + new String(new char[300]).replace('\0', 'x'), true).length() < 120);
        T.eq("line: connecting", "H10 connecting", H10Control.line(true, true, -1L, false, -1L, "found H10, connecting", true));
        T.eq("line: preview", "H10 preview only (nothing is saved)", H10Control.line(true, false, 300L, false, 5000L, "", true));
        T.eq("line: recording", "H10 recording, 2 min, last frame 0.4 s ago", H10Control.line(true, true, 400L, false, 150000L, "", true));
        T.eq("line: recording, session not known", "H10 recording, last frame 1.2 s ago", H10Control.line(true, true, 1200L, false, -1L, "", true));
        T.eq("line: silent", "H10 no data for 12 s, reconnecting", H10Control.line(true, true, 12400L, false, 60000L, "", true));
        T.eq("line: ECG only during readings", "H10 connected, heart rate only (ECG files only during readings)", H10Control.line(true, true, 300L, true, 60000L, "", true));
        T.eq("dur: seconds", "45 s", H10Control.dur(45999L));
        T.eq("dur: minutes", "119 min", H10Control.dur(119L * 60000L + 59000L));
        T.eq("dur: hours", "2 h 05 min", H10Control.dur(125L * 60000L));
        String st = "RECORDING ECG\nrecorded 120 s (15600 samples) in this file\nlast data 0.3 s ago\nsignal GOOD (900 uV)\nfile h10_ecg_1765549000.csv";
        T.eq("fileOf: the file line of the recorder's status", "h10_ecg_1765549000.csv", H10Control.fileOf(st));
        T.eq("fileOf: none", "", H10Control.fileOf("RECORDING ECG\npreview only: nothing is being saved"));
        T.eq("fileOf: not an h10_ecg name", "", H10Control.fileOf("x\nfile something.txt"));
        T.eq("fileOf: null", "", H10Control.fileOf(null));
        long now = 1765550000000L;
        T.eq("session: the newest h10_log not in the future", 1765549000L, H10Control.sessionStampOf(new String[] { "h10_log_1765540000.txt", "h10_log_1765549000.txt", "h10_log_1765560000.txt", "h10_rr_1765549990.csv", "h10_log_x.txt" }, now));
        T.eq("session: none", -1L, H10Control.sessionStampOf(new String[] { "h10_ecg_1765549000.csv" }, now));
        T.eq("session: no list", -1L, H10Control.sessionStampOf(null, now));
        T.eq("panel: the words of copies B and C", "H10 is run by copy A", H10Panel.NOT_HERE);
        T.eq("panel: the Day logger's permission request code", 51, H10Panel.PERM_REQ);
    }

    // ------------------------------------------------------------------ helpers
    static double min(double[] v) { double m = Double.POSITIVE_INFINITY; for (double x : v) m = Math.min(m, x); return m; }
    static int count(String s, String sub) { int n = 0, i = 0; while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); } return n; }
    static void write(File f, String s) throws Exception { try (FileOutputStream o = new FileOutputStream(f)) { o.write(b(s)); } }
    static void rm(File f) { File[] fs = f.listFiles(); if (fs != null) for (File x : fs) rm(x); f.delete(); }
}
