package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (FIXA) NEW. The 0.147.0 fix round A (decoders, battery, events, BLE-side logic, exports): one block per item, synthetic bytes only (no serial,
//   no health data). BAT63: event 63 currents named the right way round (bytes 1-2 now, 3-4 smoothed), remaining = battery % x full capacity (K), event 3 / 29 byte 9 = the battery pack.

import java.util.ArrayList;
import java.util.List;

public final class FixA147Test {
    private FixA147Test() {}

    static final String SRC = "app/src/main/java/com/noop/mgecg/";
    static void le(byte[] b, int o, long v, int n) { for (int i = 0; i < n; i++) b[o + i] = (byte) (v >>> (8 * i)); }
    static String[] find(List<String[]> rows, String label) { for (String[] x : rows) if (label.equals(x[1])) return x; return null; }
    static String all(List<String[]> rows) { StringBuilder b = new StringBuilder(); for (String[] x : rows) b.append(x[1]).append(" | ").append(x[2]).append(" | ").append(x[3]).append('\n'); return b.toString(); }
    /** The text without its 0.147.0 was-lines (what the app holds now). */
    static String noWas(String t) { StringBuilder b = new StringBuilder(); for (String l : t.split("\n", -1)) if (!(l.contains("// was: ") && l.matches(".*      // 0\\.147\\.0 [A-Z0-9]+ \\(was\\)$"))) b.append(l).append('\n'); return b.toString(); }
    static byte[] payload(long ts, byte[] in) { byte[] p = new byte[9 + in.length]; le(p, 1, ts, 4); le(p, 7, in.length, 2); System.arraycopy(in, 0, p, 9, in.length); return p; }

    public static void main(String[] a) throws Exception {
        T.suite("FixA147Test");
        bat63();
        evtxt();
        sdrows();
        dc20();
        cap124();
        id119();
        sxcols();
        spo2rate();
        afewin();
        pulldrop();
        rssi();
        fgs();
        packcap();
        texts();
        ev112();
        risk6();
        e1review();
        h1fix();
        k112();
        smoke1();
        final147();      // FINAL (REVIEW-FREEZE-2 / REVIEW-CODE-2, 20 Dec)
        System.exit(T.done());
    }

    /** Code lines only: comment lines dropped, an inline '      // ' comment cut (was-lines go with the comment lines). */
    static String code147(String t) { StringBuilder b = new StringBuilder(); for (String l : t.split("\n", -1)) { String x = l.trim(); if (x.startsWith("//") || x.startsWith("*") || x.startsWith("/*")) continue; int k = l.indexOf("      // "); b.append(k >= 0 ? l.substring(0, k) : l).append('\n'); } return b.toString(); }
    /** FINAL round (REVIEW-FREEZE-2 F4, REVIEW-CODE-2 BUG-1 / RISK-1 / NITs in FIX-A's files). */
    static void final147() throws Exception {
        // F4: ExportAll.onReply takes only copy B / C
        T.ok("F4 replyLetter: 'B' and 'C' only (not A, H, lower case, empty, null, a path)", ExportAll.replyLetter("B") && ExportAll.replyLetter("C") && !ExportAll.replyLetter("A") && !ExportAll.replyLetter("H")
                && !ExportAll.replyLetter("b") && !ExportAll.replyLetter("") && !ExportAll.replyLetter(null) && !ExportAll.replyLetter("B/..") && !ExportAll.replyLetter("BC"));
        String ea = noWas(T.text(SRC + "ExportAll.java"));
        T.ok("F4 onReply drops any other letter as late before it makes a REPLIES entry", ea.contains("if (req != REQ || !replyLetter(l)) { LeadLink.log(c, \"EXPORT_ALL_LATE req=\" + req + \" letter=\" + l); return; }")
                && ea.indexOf("!replyLetter(l)") < ea.indexOf("Reply r = REPLIES.get(l); if (r == null) { r = new Reply(); REPLIES.put(l, r); }") && !ea.contains("if (req != REQ || l == null)"));
        bug1();
        nit1();
        wrist30();
        // CAT (TESTS-2 note): mg_rhythm_screen.csv has its catalogue line, naming the columns IrregularWatch writes
        { String w = ExportCatalog.what(ExportCatalog.shortName("mg_rhythm_screen.csv")); String iw = T.text(SRC + "IrregularWatch.java");
          T.ok("CAT: the rhythm-screen file is described, with every column of its header and the flag bits of flagsOf", !w.isEmpty() && iw.contains("out.append(\"start_unix,n,nr_x1000,hr,flags,snr,mot_x1000,lost_x1000,sleep_x1000\\n\");")
                  && w.contains("start_unix") && w.contains("nr_x1000") && w.contains("hr = median heart rate") && w.contains("flags (1 at rest, 2 irregular, 4 every quality gate passed, 8 asleep, 16 isolated early beats)") && w.contains("snr = median pulse SNR (byte 108; -999 none)") && w.contains("mot / lost / sleep")
                  && iw.contains("static int flagsOf(Win w) { return (w.rest ? 1 : 0) | (w.flag ? 2 : 0) | (w.gate ? 4 : 0) | (w.sleep >= SLEEP_SHARE ? 8 : 0) | (w.ecto ? 16 : 0); }"));
          T.eq("CAT: its time column is start_unix (seconds)", "[0, 0, 1]", java.util.Arrays.toString(ExportCatalog.timeCols("rhythm_screen.csv"))); }
        // KWORD (TESTS-2 note): a K above 0 outside 1900-2030 is not called learnt
        { byte[] in = new byte[12]; in[0] = 3; le(in, 1, 13712, 2); le(in, 3, 11182, 2); le(in, 5, 312, 2); le(in, 7, 287, 2); le(in, 9, 1285, 2); int dk = StrapData.defaultK();
          String usual = String.format(java.util.Locale.UK, "(this strap: K %d, full capacity %.1f mAh, the usual value for this copy)", dk, dk / 10.0); boolean all = true;
          for (int k : new int[] { 1, 1899, 2031, 5000, 0, -1 }) all &= find(StrapData.battery63Rows(in, 1765400000L, 1765400060L, 65.6, 0L, k), "Remaining capacity")[3].endsWith(usual);
          T.ok("KWORD: K 1 / 1899 / 2031 / 5000 / 0 / -1 -> the copy's usual K, 'the usual value for this copy' (never 'learnt')", all);
          T.ok("KWORD: K 1900 / 2030 -> learnt", find(StrapData.battery63Rows(in, 1765400000L, 1765400060L, 65.6, 0L, 1900), "Remaining capacity")[3].endsWith("(this strap: K 1900, full capacity 190.0 mAh, learnt by the decode check)")
                  && find(StrapData.battery63Rows(in, 1765400000L, 1765400060L, 65.6, 0L, 2030), "Remaining capacity")[3].endsWith("learnt by the decode check)")); }
        // NIT-2 (REVIEW-CODE-2): CrossChecks.ev118 keeps a stopped / failed / placeholder reason when there is no mean beat
        java.util.Map<String, String> st0 = CrossChecks.ev118(in118(40, 0x8000, 0), null), fl3 = CrossChecks.ev118(in118(40, 0x7FFF, 3), null), ph2 = CrossChecks.ev118(in118(40, 0xFFFF, 2), null), ok2 = CrossChecks.ev118(in118(40, 700, 2), null);
        T.eq("NIT-2: no mean beat on a stopped / failed / placeholder window keeps the reason; a complete one says no_mean_beat with its E", "stopped;no_mean_beat|failed;no_mean_beat|placeholder_E;no_mean_beat|no_mean_beat 700",
                st0.get("ev118_skipped") + "|" + fl3.get("ev118_skipped") + "|" + ph2.get("ev118_skipped") + "|" + ok2.get("ev118_skipped") + " " + ok2.get("ev118_E"));
        // NIT-6 (REVIEW-CODE-2): dr34_free once per data-range answer
        { byte[] d = new byte[84]; d[0] = (byte) 0xAA; d[8] = 0x24; d[10] = 34; d[12] = 1; le(d, 22, 74706, 4); le(d, 26, 74586, 4); le(d, 34, 131072, 4); le(d, 42, 1964280, 4);
          java.util.zip.CRC32 c = new java.util.zip.CRC32(); c.update(d, 8, 72); le(d, 80, c.getValue(), 4);
          List<DecodeCheck.Result> p1 = DecodeCheck.run(null, null), p2 = DecodeCheck.run(null, null), p3 = DecodeCheck.run(null, null), p4 = DecodeCheck.run(null, null);
          boolean b1 = DecodeCheck.dataRangeOnce(p1, d), b2 = DecodeCheck.dataRangeOnce(p2, d.clone());
          byte[] e = d.clone(); le(e, 22, 74716, 4); le(e, 42, 1964280 - 150, 4); c = new java.util.zip.CRC32(); c.update(e, 8, 72); le(e, 80, c.getValue(), 4);
          boolean b3 = DecodeCheck.dataRangeOnce(p3, e), b4 = DecodeCheck.dataRangeOnce(p4, null);
          T.eq("NIT-6: the first answer is checked (1 / 0), the same answer on the next pull is not (0 / 0), a new answer is (1 / 0), none is not", "true 1/0 false 0/0 true 1/0 false 0/0",
                  b1 + " " + nb(p1, "dr34_free") + " " + b2 + " " + nb(p2, "dr34_free") + " " + b3 + " " + nb(p3, "dr34_free") + " " + b4 + " " + nb(p4, "dr34_free")); }
        T.ok("NIT-3: FrameMonitor checks the day cap before the unique set grows", noWas(T.text(SRC + "FrameMonitor.java")).contains("else if (kind == 2) { if (capPuf >= PACK_DAY_CAP147 || !packSeen147.add(packKey147(f))) return; capPuf++; }"));
        T.ok("NIT-2: no fill value is stored on those (no ev118_E / our_p2p_uV without a mean beat)", !st0.containsKey("ev118_E") && !fl3.containsKey("ev118_E") && !ph2.containsKey("ev118_E") && !st0.containsKey("our_p2p_uV"));
        // RISK-1 (REVIEW-CODE-2): ExportService.end147 decides, hands over and stops under the lock; every start counts its job (with its start id) before startForeground
        String es = noWas(T.text(SRC + "ExportService.java"));
        int e0 = es.indexOf("private void end147(Context c, boolean all) {"), e1 = es.indexOf("\n    }\n", e0); String end = e0 > 0 && e1 > e0 ? es.substring(e0, e1) : "";
        int sy = end.indexOf("synchronized (JOBS147) {");
        T.ok("RISK-1: end147's stopForeground / stop sit inside synchronized (JOBS147), after the count and the decision", sy > 0 && end.indexOf("next147(usualJobs147, allJobs147, all)") > sy && end.indexOf("stopForeground(true);") > sy
                && end.indexOf("stopSelfResult(lastStartId147);") > end.indexOf("stopForeground(true);") && end.trim().endsWith("}") && !end.contains("stopSelf();"));
        T.ok("RISK-1: the stop is stopSelfResult(the newest start id); begin147 records it under the same lock", es.contains("private void begin147(boolean all, int startId) { synchronized (JOBS147) { if (all) allJobs147++; else usualJobs147++; lastStartId147 = startId; } }")
                && es.contains("private static int lastStartId147;") && !code147(es).contains("stopSelf(") && code147(es).split("stopSelfResult\\(", -1).length == 2);
        int u0 = es.indexOf("begin147(false, startId);"), u1 = es.indexOf("startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)");
        int a0 = es.indexOf("begin147(true, startId);"), a1 = es.indexOf("startForeground(ID_ALL147, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)");
        T.ok("RISK-1: both starts count their job before startForeground (usual 4110, everything 4113)", u0 > 0 && u1 > u0 && a0 > 0 && a1 > a0);
        T.eq("NIT-4: hand-over text: copy A's export of everything / a B / C part for copy A", "Making the MG export of everything|Still writing the zip\u2026|Making this copy's files for copy A|Still making this copy's files for copy A\u2026",
                String.join("|", ExportService.handText147(true)) + "|" + String.join("|", ExportService.handText147(false)));
        T.ok("NIT-4: end147 hands over with the running job's kind (set at its start, before begin147)", end.contains("String[] h = handText147(allA147); fg147(ID_ALL147, build(c, h[0], h[1], true, null, null));") && !end.contains("\"Still writing the zip\u2026\"")
                && es.indexOf("allA147 = a;") > 0 && es.indexOf("allA147 = a;") < es.indexOf("begin147(true, startId);"));
        { int gL1 = end.indexOf("if (!\"stop\".equals(next)) {"), rL1 = end.indexOf("return;", gL1), sL1 = end.indexOf("stopForeground(true);");
          T.ok("L1 (REVIEW-FINAL): end147 hands over inside 'if (!stop)' and returns whether or not the hand-over threw; stopForeground / stopSelfResult only on the 'stop' path",
                  gL1 > 0 && end.indexOf("fg147(ID,", gL1) > gL1 && end.indexOf("fg147(ID_ALL147,", gL1) > gL1 && rL1 > end.indexOf("} catch (Throwable ignored) { }", gL1) && sL1 > rL1 && end.indexOf("stopSelfResult(lastStartId147);") > rL1
                  && end.substring(gL1, rL1).indexOf("stopForeground") < 0 && end.substring(gL1, rL1).indexOf("stopSelf") < 0); }
        T.ok("RISK-1: a refused startForeground gives the count back through end147 in both catch paths", es.indexOf("end147(c, false);", u1) < es.indexOf("new Thread(new Runnable() {", es.indexOf("return START_NOT_STICKY;", u1)) && es.indexOf("end147(c, true);", a1) > a1);
    }

    /** FINAL WRIST30 (SMOKE-2 optional guard): a wrist event is judged only when the strap kept recording about 30 s after it. */
    static void wrist30() throws Exception {
        long r0 = 1797700000L; List<Long> s4 = new ArrayList<Long>(); List<long[]> ses = new ArrayList<long[]>();
        long[] all = new long[2000]; for (int i = 0; i < all.length; i++) all[i] = r0 + i;                           // records every second
        long[] ends = new long[501]; for (int i = 0; i <= 500; i++) ends[i] = r0 + i;                                   // recording stops at r0 + 500
        long[] later = new long[1000]; for (int i = 0; i < 501; i++) later[i] = r0 + i; for (int i = 501; i < 1000; i++) later[i] = r0 + 20000 + i;      // stops at r0 + 500, records again 5.5 h later
        List<Long> wr = new ArrayList<Long>(); wr.add(r0 + 500);
        AfeWatch.State s = new AfeWatch.State(); AfeWatch.Win w = new AfeWatch.Win(); AfeWatch.Out o = new AfeWatch.Out();
        AfeWatch.wristStep(s, w, wr, s4, ses, all, r0 + 1999, 5000L, 0L, o);
        T.ok("WRIST30: a wrist event with no sub 4 on a strap that kept recording -> flag (as before)", s.flagged && "wrist".equals(o.why));
        s = new AfeWatch.State(); w = new AfeWatch.Win(); o = new AfeWatch.Out();
        AfeWatch.wristStep(s, w, wr, s4, ses, ends, r0 + 500, 5000L, 0L, o);
        T.ok("WRIST30: at the last recorded second: waits (newest under t + 30), nothing judged yet", !s.flagged && w.lastWrist == 0L);
        AfeWatch.wristStep(s, w, wr, s4, ses, later, r0 + 20999, 6000L, 0L, o);
        T.ok("WRIST30: the strap records again hours later with nothing about 30 s after the event -> never judged, no flag (the 23 Nov case)", !s.flagged && w.lastWrist == r0 + 500 && o.lines.get(o.lines.size() - 1).startsWith("AFE_WATCH wrist_not_judged ts=" + (r0 + 500)));
        AfeWatch.wristStep(s, w, wr, s4, ses, all, r0 + 1999, 7000L, 0L, new AfeWatch.Out());
        T.ok("WRIST30: ... and not judged again later", !s.flagged);
        s = new AfeWatch.State(); w = new AfeWatch.Win();
        AfeWatch.wristStep(s, w, wr, s4, ses, all, r0 + 529, 5000L, 0L, new AfeWatch.Out());
        T.ok("WRIST30: newest 29 s after the event -> waits", !s.flagged && w.lastWrist == 0L);
        AfeWatch.wristStep(s, w, wr, s4, ses, all, r0 + 530, 5000L, 0L, new AfeWatch.Out());
        T.ok("WRIST30: newest 30 s after it, records there -> judged (flag)", s.flagged);
        T.ok("WRIST30: keptRecording: a record in t + 25 .. t + 35; none -> false; no list -> true", AfeWatch.keptRecording(new long[] { 100, 125 }, 100) && AfeWatch.keptRecording(new long[] { 135 }, 100) && !AfeWatch.keptRecording(new long[] { 124, 136 }, 100)
                && !AfeWatch.keptRecording(new long[0], 100) && AfeWatch.keptRecording(null, 100) && AfeWatch.WRIST_AFTER_S == 30);
        List<Long> ok1 = new ArrayList<Long>(); ok1.add(r0 + 500); List<Long> s4ok = new ArrayList<Long>(); s4ok.add(r0 + 502);
        AfeWatch.State f = new AfeWatch.State(); f.flagged = true; f.flagTs = r0 + 10; AfeWatch.Out oc = new AfeWatch.Out();
        AfeWatch.wristStep(f, new AfeWatch.Win(), ok1, s4ok, ses, ends, r0 + 500 + 20000, 5000L, 0L, oc);
        T.ok("WRIST30: a healthy wrist event at the last recorded second does not clear a flag either (not judged)", f.flagged && !oc.cleared);
        List<byte[]> fr = new ArrayList<byte[]>(); fr.add(r18dc(1L, r0 + 7)); fr.add(r18dc(2L, r0 + 3)); fr.add(r18dc(3L, r0 + 7)); fr.add(new byte[10]);
        T.eq("WRIST30: recSeconds = the R18 strap seconds, sorted, once each", "[" + (r0 + 3) + ", " + (r0 + 7) + "]", java.util.Arrays.toString(AfeWatch.recSeconds(fr)));
    }
    /** An event 118 inner body of len bytes: type 2, E u16 at 17, end state b39. */
    static byte[] in118(int len, int e, int end) { byte[] b = new byte[len]; b[0] = 2; b[17] = (byte) (e & 0xFF); b[18] = (byte) ((e >> 8) & 0xFF); if (len >= 40) b[39] = (byte) end; return b; }
    /** A zip of STORED entries {name, bytes} (offsets of each entry's data known). */
    static byte[] storedZip(String[] names, byte[][] data) throws Exception {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(bo);
        for (int i = 0; i < names.length; i++) { java.util.zip.ZipEntry e = new java.util.zip.ZipEntry(names[i]); e.setMethod(java.util.zip.ZipEntry.STORED); e.setSize(data[i].length); e.setCompressedSize(data[i].length);
            java.util.zip.CRC32 c = new java.util.zip.CRC32(); c.update(data[i]); e.setCrc(c.getValue()); zo.putNextEntry(e); zo.write(data[i]); zo.closeEntry(); }
        zo.close(); return bo.toByteArray();
    }
    /** The offset of the k-th local header (PK 3 4), k from 0. */
    static int localHeader(byte[] z, int k) { for (int i = 0; i + 3 < z.length; i++) if (z[i] == 'P' && z[i + 1] == 'K' && z[i + 2] == 3 && z[i + 3] == 4 && k-- == 0) return i; return -1; }
    /** An input that throws after max bytes (a transfer that breaks there). */
    static java.io.InputStream breaksAt(final byte[] b, final int max) { return new java.io.InputStream() { int p = 0;
        @Override public int read() throws java.io.IOException { if (p >= max) throw new java.io.IOException("link gone"); return p < b.length ? b[p++] & 0xFF : -1; }
        @Override public int read(byte[] o, int off, int n) throws java.io.IOException { if (p >= max) throw new java.io.IOException("link gone"); int k = Math.min(n, Math.min(max, b.length) - p); if (k <= 0) return p >= b.length ? -1 : 0; System.arraycopy(b, p, o, off, k); p += k; return k; } }; }
    /** FINAL NIT-1 (REVIEW-CODE-2): ExportAll.transfer's entry copy: 'partial' only for an entry left open; the md5 keeps the first path. */
    static void nit1() throws Exception {
        byte[] a1 = new byte[3000], b1 = new byte[3000]; new java.util.Random(1).nextBytes(a1); new java.util.Random(2).nextBytes(b1);
        byte[] zip = storedZip(new String[] { "x.bin", "y.bin" }, new byte[][] { a1, b1 });
        int h2 = localHeader(zip, 1);
        // a break inside the second entry's header (between entries): x.bin was written whole -> no 'partial' row, 'after B/x.bin'
        { ExportAll.Index ix = new ExportAll.Index(); String[] at = { "", "" }; java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(new java.io.ByteArrayOutputStream()); String res = null;
          try { ExportAll.copyEntries(new java.util.zip.ZipInputStream(breaksAt(zip, h2 + 10)), zo, "B", ix, at); } catch (java.io.IOException e) { res = ExportAll.broken(zo, ix, at, e); }
          T.ok("NIT-1: a break in the next entry's header -> no 'partial' row for the entry written whole; the result says 'after' it (" + res + ")", res != null && ix.leftOut.isEmpty() && "".equals(at[0]) && "B/x.bin".equals(at[1])
                  && res.startsWith("TRANSFER BROKEN after B/x.bin (") && ix.rows.size() == 1 && ix.rows.get(0).startsWith("B/x.bin,3000,")); }
        // a break inside the second entry's data: y.bin is open -> its 'partial' row, 'at B/y.bin'
        { ExportAll.Index ix = new ExportAll.Index(); String[] at = { "", "" }; java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(new java.io.ByteArrayOutputStream()); String res = null;
          try { ExportAll.copyEntries(new java.util.zip.ZipInputStream(breaksAt(zip, h2 + 30 + 5 + 1000)), zo, "B", ix, at); } catch (java.io.IOException e) { res = ExportAll.broken(zo, ix, at, e); }
          T.ok("NIT-1: a break inside an entry's bytes -> that entry is 'partial: transfer broken', the result says 'at' it (" + res + ")", res != null && "[B/y.bin: partial: transfer broken]".equals(ix.leftOut.toString()) && res.startsWith("TRANSFER BROKEN at B/y.bin (link gone"));
          T.ok("NIT-1: ... and the entry written before it keeps its FILES row only", ix.rows.size() == 1 && ix.rows.get(0).startsWith("B/x.bin,")); }
        // a break before any entry
        { ExportAll.Index ix = new ExportAll.Index(); String[] at = { "", "" }; java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(new java.io.ByteArrayOutputStream()); String res = null;
          try { ExportAll.copyEntries(new java.util.zip.ZipInputStream(breaksAt(zip, 5)), zo, "C", ix, at); } catch (java.io.IOException e) { res = ExportAll.broken(zo, ix, at, e); }
          T.ok("NIT-1: a break at the start -> 'at start', nothing listed", res != null && res.startsWith("TRANSFER BROKEN at start (") && ix.leftOut.isEmpty() && ix.rows.isEmpty()); }
        // the whole zip: both written; a duplicate of a file A wrote is written, listed, and the md5 still points at A's path
        { ExportAll.Index ix = new ExportAll.Index(); String md5a = (String) ExportAll.stream(new java.io.ByteArrayInputStream(a1), null, Long.MAX_VALUE)[1];
          ix.wrote("A/raw/x.bin", 3000, md5a, "raw history", "");
          String[] at = { "", "" }; java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(); java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(out);
          int n = ExportAll.copyEntries(new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(zip)), zo, "B", ix, at); zo.close();
          T.ok("NIT-1: a whole zip: 2 entries, nothing open, nothing left out", n == 2 && "".equals(at[0]) && "B/y.bin".equals(at[1]) && ix.leftOut.isEmpty() && ix.rows.size() == 3);
          T.ok("NIT-1: B's copy of A's bytes is written and listed as a duplicate; the md5 still points at A's path (was re-pointed at B's)", "[B/x.bin (written) = A/raw/x.bin]".equals(ix.dups.toString()) && "A/raw/x.bin".equals(ix.seen(md5a))); }
        ExportAll.Index ix = new ExportAll.Index(); ix.wrote("p1", 1, "m", "s", ""); ix.wrote("p2", 1, "m", "s", "");
        T.ok("NIT-1: Index.wrote: the first path written keeps the md5 (both rows kept)", "p1".equals(ix.seen("m")) && ix.rows.size() == 2);
        String ea = noWas(T.text(SRC + "ExportAll.java"));
        T.ok("NIT-1: transfer copies through copyEntries and ends a break through broken()", ea.contains("ZipInputStream zi = new ZipInputStream(din); int n = copyEntries(zi, z, letter, ix, at);") && ea.contains("} catch (Throwable t) { return broken(z, ix, at, t); }"));
    }
    /** FINAL BUG-1 (REVIEW-CODE-2): a window flag from its two misses to its clear is short, so its readings are untagged; one more miss before the clear (3,600 s) is not. */
    static void bug1() throws Exception {
        long t0 = 1797650000L; long[] slots = { t0 + 1200, t0 + 2400, t0 + 3600, t0 + 4800 };
        AfeWatch.State s = new AfeWatch.State(); AfeWatch.Win w = new AfeWatch.Win(); AfeWatch.Out o1 = new AfeWatch.Out();
        AfeWatch.windowStep(s, w, slots, sleepRecs(t0, 3100), 1000L, o1, null);
        long flagTs = s.flagged ? s.flagTs : 0L;
        T.ok("BUG-1: misses at T and T + 1,200 raise the window flag since T", s.flagged && "windows".equals(o1.why) && flagTs == t0 + 1200);
        AfeWatch.Out o2 = new AfeWatch.Out();
        AfeWatch.windowStep(s, w, slots, sleepRecs(t0, 4300, t0 + 3600), 2000L, o2, null);
        T.ok("BUG-1: the window at T + 2,400 ran -> cleared at T + 2,400 (gap 2,400 s)", o2.cleared && !s.flagged && o2.clearedTs == t0 + 3600 && o2.clearedTs - flagTs == 2400L);
        T.ok("BUG-1: that window flag is short (was never: 2,400 is not under 2,400)", AfeWatch.shortFlag(flagTs, o2.clearedTs));
        java.util.Map<Long, java.util.Map<String, String>> notes = new java.util.HashMap<Long, java.util.Map<String, String>>();
        java.util.Map<String, String> r1 = new java.util.HashMap<String, String>(); r1.put("afe_health", "AFE_NOT_APPLYING source=afe_watch since=" + flagTs); notes.put(t0 + 1500, r1);
        java.util.Map<String, String> r2 = new java.util.HashMap<String, String>(); r2.put("afe_health", "AFE_NOT_APPLYING source=afe_watch since=" + flagTs); notes.put(t0 + 3000, r2);
        T.eq("BUG-1: its readings (tagged from the onset) are untagged", "[" + (t0 + 1500) + ", " + (t0 + 3000) + "]", AfeWatch.toUntag(notes, flagTs, Math.max(o2.clearedTs, t0 + 3100)).toString());
        AfeWatch.State s2 = new AfeWatch.State(); AfeWatch.Win w2 = new AfeWatch.Win();
        AfeWatch.windowStep(s2, w2, slots, sleepRecs(t0, 4300), 1000L, new AfeWatch.Out(), null);
        long f2 = s2.flagTs; AfeWatch.Out o3 = new AfeWatch.Out();
        AfeWatch.windowStep(s2, w2, slots, sleepRecs(t0, 5500, t0 + 4800), 2000L, o3, null);
        T.ok("BUG-1: misses at T, T + 1,200, T + 2,400 and a run at T + 3,600 -> cleared 3,600 s after the onset: not short (kept out)", o3.cleared && f2 == t0 + 1200 && o3.clearedTs - f2 == 3600L && !AfeWatch.shortFlag(f2, o3.clearedTs));
        T.ok("BUG-1: MainActivity untags with the flag before the pull (flagTs147) and says 'within'", noWas(T.text(SRC + "MainActivity.java")).contains("if (o.cleared && !st.flagged && AfeWatch.shortFlag(flagTs147 > 0L ? flagTs147 : o.sinceTs, o.clearedTs)) afeUntag147(c, flagTs147 > 0L ? flagTs147 : o.sinceTs, o.clearedTs);")
                && T.text(SRC + "MainActivity.java").contains("\" (within \" + AfeWatch.SHORT_FLAG_S + \" s: short or false)\""));
    }

    /** BAT63 (AUDIT-DECODE M1-M3, AUDIT-BODY M1 / M3 / S6, AUDIT-DECODE S13, COULD C1). */
    static void bat63() throws Exception {
        // event 63 body: i16@1 = +13,712 (instant), i16@3 = +11,182 (smoothed), board 31.2, cell 28.7, remaining 1285 at 65.6 % (= floor(656 x 1960 / 1000))
        byte[] in = new byte[12]; in[0] = 3; le(in, 1, 13712, 2); le(in, 3, 11182, 2); le(in, 5, 312, 2); le(in, 7, 287, 2); le(in, 9, 1285, 2);
        T.eq("A K: 1285 = floor(656 x 1960 / 1000)", 1285, (int) (656L * 1960L / 1000L));
        List<String[]> r = StrapData.battery63Rows(in, 1765400000L, 1765400060L, 65.6, 1765399990L, 0);
        String[] now = find(r, "Current now"), sm = find(r, "Current, smoothed (about 16 s)");
        T.ok("row 'Current now' = bytes 1-2 (+137.12 mA)", now != null && "+137.12 mA".equals(now[2]) && now[3].startsWith("bytes 1-2"));
        T.ok("row 'Current, smoothed (about 16 s)' = bytes 3-4 (+111.82 mA)", sm != null && "+111.82 mA".equals(sm[2]) && sm[3].startsWith("bytes 3-4"));
        T.ok("no 'Average' / 'Present' current row; no row says average for bytes 1-2", find(r, "Average current") == null && find(r, "Present current") == null && !now[1].contains("Average"));
        String[] ratio = find(r, "Remaining / battery %");
        int dk = StrapData.defaultK();
        T.ok("ratio row 19.59 = 1285 / 65.6 (the strap rounds down), the note gives K / 100 for this copy's usual K (A 19.60 for 1960, B / C 19.70 for 1970)", ratio != null && "19.59".equals(ratio[2]) && ratio[3].contains(String.format(java.util.Locale.UK, "%.2f for K %d", dk / 100.0, dk)));
        T.ok("no row text holds '21.9' or 'not a fixed factor' (M3)", !all(r).contains("21.9") && !all(r).contains("not a fixed factor"));
        String[] rem = find(r, "Remaining capacity");
        T.ok("remaining note: 0.1 mAh = battery % x full capacity, the copy's usual K when not learnt", rem != null && rem[3].contains("battery % x full capacity") && rem[3].contains("K " + StrapData.defaultK()) && rem[3].contains("the usual value for this copy") && !rem[3].contains("INFERRED"));
        List<String[]> rb = StrapData.battery63Rows(in, 1765400000L, 1765400060L, 65.6, 1765399990L, 1970);
        T.ok("a learnt K (1970) is named in the notes", find(rb, "Remaining capacity")[3].contains("K 1970, full capacity 197.0 mAh, learnt by the decode check") && find(rb, "Remaining / battery %")[3].contains("19.70 for K 1970"));
        T.ok("a K outside 1900-2030 falls back to the copy's usual", find(StrapData.battery63Rows(in, 1L, 2L, 65.6, 1L, 5), "Remaining capacity")[3].contains("K " + StrapData.defaultK()));
        T.eq("copy default K (A 1960, B / C 1970)", BuildConfig.COPY_B || BuildConfig.COPY_C ? 1970 : 1960, StrapData.defaultK());
        T.eq("Ev63TempTest's six rows without a condition report stay six", 6, StrapData.battery63Rows(in, 1L, 2L).size());
        // the stored text from 0.147.0 and the STATUS line rebuilt from the bytes
        String t63 = StrapEvents.decode(63, payload(1765400000L, in));
        T.ok("event 63 text from 0.147.0 starts 'current 137.12 mA now, 111.82 mA smoothed'", t63.startsWith("current 137.12 mA now, 111.82 mA smoothed (about 16 s) (positive = charging)") && t63.endsWith("remaining 1285 (x0.1 mAh = battery % x full capacity)"));
        T.eq("ev63Text = the stored text from 0.147.0", t63, StrapEvents.ev63Text(in));
        T.ok("a charger-pause tick (B 19 Dec shape: instant 1.76, smoothed 111.82) reads 'now 1.76'", StrapEvents.ev63Text(new byte[] { 3, (byte) 176, 0, (byte) 0xAE, 0x2B, 0, 0, 0, 0, 0, 0 }).startsWith("current 1.76 mA now, 111.82 mA smoothed"));
        T.ok("ev63Text never holds the old order 'average, ... now'", !StrapEvents.ev63Text(in).contains("average"));
        T.ok("StrapData STATUS 'Strap battery current' is built from the stored bytes (ev63Status), its note says now / smoothed", T.text(SRC + "StrapData.java").contains("row(\"STATUS\", \"Strap battery current\", ev63Status(a, b63), \"Event 63: the current now and the same current smoothed over about 16 s"));
        // event 3 / 29 byte 9 = the battery pack
        byte[] e29 = new byte[12]; le(e29, 0, 120, 4); le(e29, 6, 656, 2); e29[8] = 11; e29[9] = 1; e29[10] = 0;
        T.ok("event 29 text from 0.147.0: 'pack on 1'", StrapEvents.decode(29, payload(1765400000L, e29)).contains(", pack on 1, wrist 0"));
        List<String[]> ev = new ArrayList<String[]>();
        ev.add(new String[] { "1765400600", "29", "Condition report", "backlog 120 pages (0.9 %), battery 65.6 %, flash status 11, pack on 1, wrist 0" });
        T.eq("battery line, new stored text, charging unknown", "66 %, on the battery pack", StrapData.batteryText(ev, 1765400700L));
        List<String[]> old = new ArrayList<String[]>();
        old.add(new String[] { "1765400600", "29", "Condition report", "backlog 120 pages (0.9 %), battery 65.6 %, flash status 11, charging 1, wrist 0" });
        T.eq("battery line, a row stored before 0.147.0 ('charging 1' = the pack) reads the same", "66 %, on the battery pack", StrapData.batteryText(old, 1765400700L));
        T.eq("battery line, charging (event 110 byte 2)", "66 %, charging on the battery pack", StrapData.batteryText(ev, 1765400700L, 1));
        T.eq("battery line, pack on but charge done", "66 %, on the battery pack, not charging", StrapData.batteryText(ev, 1765400700L, 0));
        T.ok("battery line never says 'charging' from byte 9 alone", !StrapData.batteryText(old, 1765400700L).contains("charging"));
        // charging flag from events 110 / 117
        byte[] i110on = { 1, 1, 1, 2, 0, 3, 0, 0 }, i110off = { 1, 1, 0, 4, 0, 0, 0, 0 }, i117cc = { 0, 2 }, i117done = { 0, 4 }, i117cv = { 0, 3 };
        T.eq("110 byte 2 = 1 newest -> charging", 1, StrapData.chargingFlag(i110on, 1000L, i117done, 900L, 1100L));
        T.eq("117 state 4 newest -> not charging", 0, StrapData.chargingFlag(i110on, 900L, i117done, 1000L, 1100L));
        T.eq("117 state 3 (constant voltage) -> charging", 1, StrapData.chargingFlag(null, 0L, i117cv, 1000L, 1100L));
        T.eq("117 state 2 (constant current) -> charging", 1, StrapData.chargingFlag(null, 0L, i117cc, 1000L, 1100L));
        T.eq("110 byte 2 = 0 -> not charging", 0, StrapData.chargingFlag(i110off, 1000L, null, 0L, 1100L));
        T.eq("newest over 30 min old -> unknown", -1, StrapData.chargingFlag(i110on, 1000L, null, 0L, 1000L + 1801L));
        T.eq("none held -> unknown", -1, StrapData.chargingFlag(null, 0L, null, 0L, 1100L));
        // event 3 in words (C1): 65.1 %, 4007 mV, pack off, T = 4 d 22 h 27 min (b13 4, b12 22, b11 27), F = 50 min (b15)
        byte[] e3 = new byte[20]; e3[0] = 2; le(e3, 1, 651, 4); le(e3, 5, 4007, 4); e3[11] = 0x1B; e3[12] = 0x16; e3[13] = 4; e3[15] = 0x32;
        T.eq("event 3 in words (pack off): the strap's own time left and a charge's time to full", "battery 65.1 %, 4007 mV, battery pack off; the strap's own estimate: 4 d 22 h 27 min left, a charge to full would take about 50 min", StrapData.ev3Text(e3));
        e3[9] = 1;
        T.eq("event 3 in words (pack on)", "battery 65.1 %, 4007 mV, on the battery pack; the strap's own estimate: 4 d 22 h 27 min left, 50 min to full", StrapData.ev3Text(e3));
        T.eq("event 3 text from 0.147.0: byte 9 'pack on'", "battery 65.1 %, 4007 mV, pack on 1", StrapEvents.decode(3, payload(1765400000L, e3)));
        T.eq("dhm 50 min", "50 min", StrapData.dhm(50)); T.eq("dhm 1 h", "1 h 0 min", StrapData.dhm(60)); T.eq("dhm 1 d", "1 d 0 h 0 min", StrapData.dhm(1440));
        T.eq("short event 3 body: empty", "", StrapData.ev3Text(new byte[5]));
    }
    /** EVTXT (AUDIT-DECODE S10-S12, S22, COULD C2-C4): event names and decoder text going forward. */
    static void evtxt() throws Exception {
        T.eq("115 name: data source on (probably)", "Data source on (probably; ECG, raw or motion)", StrapEvents.name(115));
        T.eq("116 name: data source off (probably)", "Data source off (probably; ECG, raw or motion)", StrapEvents.name(116));
        T.eq("120 name: wear-detect report", "Wear-detect report", StrapEvents.name(120));
        T.eq("117 name: no '(inferred)'", "Charging state", StrapEvents.name(117));
        T.eq("112 name", "Battery health", StrapEvents.name(112));
        byte[] s4 = { 0, 4, 0, 0, 0 };
        T.eq("123 sub 4 = AFE configuration changed", "sub-id 4: AFE configuration changed", StrapEvents.decode(123, payload(1765400000L, s4)));
        // 124: 01 01 01 03 | 532 | 00 00 | f32 0.4 (= floor(1000 x 532 / 131072) / 10)
        byte[] e124 = new byte[12]; e124[0] = 1; e124[1] = 1; e124[2] = 1; e124[3] = 3; le(e124, 4, 532, 2); le(e124, 8, Float.floatToIntBits(0.4f) & 0xFFFFFFFFL, 4);
        T.ok("124: unread pages 532 (probably), backlog 0.4 %", StrapEvents.decode(124, payload(1765400000L, e124)).endsWith("unread pages 532 (probably), backlog 0.4 %"));
        T.eq("124 f32 identity on the fixture: floor(1000 x 532 / 131072) / 10 = 0.4", 0.4, Math.floor(1000.0 * 532 / 131072) / 10.0);
        byte[] off = e124.clone(); off[1] = 2; off[3] = 5;
        T.ok("124 act 2 stream 5 = raw stream off", StrapEvents.decode(124, payload(1L, off)).startsWith("act 2 (raw stream off), stream 5") && StrapEvents.rawStreamOff(off) && !StrapEvents.rawStreamOff(e124));
        byte[] on = e124.clone(); on[1] = 3; on[3] = 5;
        T.ok("124 act 3 stream 5 = raw stream on, not off", StrapEvents.decode(124, payload(1L, on)).startsWith("act 3 (raw stream on), stream 5") && !StrapEvents.rawStreamOff(on));
        T.ok("no 124 text says 'meaning open' or 'ECG pair' any more", !StrapEvents.decode(124, payload(1L, e124)).contains("meaning open") && !StrapEvents.decode(124, payload(1L, e124)).contains("ECG pair"));
        T.eq("117 state 2 named", "state 2 (constant current)", StrapEvents.decode(117, payload(1L, new byte[] { 0, 2 })));
        T.eq("117 state 4 named", "state 4 (done)", StrapEvents.decode(117, payload(1L, new byte[] { 0, 4 })));
        T.eq("110 decoded: charging, charger state, hot pause", "Ten-minute report: charging 0, charger state 0 (off or paused), hot pause", StrapEvents.decode(110, payload(1L, new byte[] { 1, 1, 0, 0, 12, 0, 8, 0 })));
        T.eq("110 short body keeps the name", "Ten-minute report", StrapEvents.decode(110, payload(1L, new byte[] { 1, 1, 1 })));
        T.ok("Strap data 118 note: b39 / b3 / median E / placeholders, no 'only partly decoded'", StrapData.EV118_NOTE.contains("2 complete / 0 stopped / 3 failed") && StrapData.EV118_NOTE.contains("typical (median)") && StrapData.EV118_NOTE.contains("placeholders") && !noWas(T.text(SRC + "StrapData.java")).contains("A to E and n2 are only partly decoded"));
        T.ok("StrapEvents javadoc: the E = 1.326 x R-S - 107 fit only in its was-line", !UpdateCheckTest.un147(T.text(SRC + "StrapEvents.java")).equals(T.text(SRC + "StrapEvents.java")) && T.text(SRC + "StrapEvents.java").contains("// was: * amplitude (E = 1.326"));
        String ma = T.text(SRC + "MainActivity.java");
        T.ok("MainActivity log names 115 / 116 / 120", ma.contains("case 115: return \"DATA_SOURCE_ON_115?\";") && ma.contains("case 116: return \"DATA_SOURCE_OFF_116?\";") && ma.contains("case 120: return \"WEAR_DETECT_REPORT_120\";"));
    }
    /** A 124-byte R18 (layout 18) with the given bytes set; CRC not needed by the row builders. */
    static byte[] r18(int b32, int b33, int b76, float f113) { byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[8] = 47; f[9] = 18; f[32] = (byte) b32; f[33] = (byte) b33; f[76] = (byte) b76; le(f, 113, Float.floatToIntBits(f113) & 0xFFFFFFFFL, 4); le(f, 15, 1765400000L, 4); return f; }

    /** SDROWS (AUDIT-DECODE S14-S16, S23, COULD C6). */
    static void sdrows() throws Exception {
        List<String[]> r = StrapData.nowRows(r18(0x80, 0x08, 0x06, -5.287f));
        String[] f113 = find(r, "Heart-rate tracker uncertainty (ln P)");
        T.ok("f113 row = the tracker's ln P, B's floor named; no 'Signal-quality value' row", f113 != null && "-5.287".equals(f113[2]) && f113[3].contains("-4.614") && find(r, "Signal-quality value") == null);
        String[] b33 = find(r, "Cardiac flags");
        T.ok("byte 33 note: bit 3 = fit flag 2 (exact), bit 7 doubtful interval (INFERRED), no 'bits 1-3 never set'", b33 != null && b33[3].contains("bit 3 = the fit check's flag 2") && b33[3].contains("bit 7 marks a doubtful beat interval (INFERRED") && !b33[3].contains("bits 1-3 never set"));
        String[] b32 = find(r, "Byte 32 bit 7");
        T.ok("byte 32 bit 7: set / clear, not 'still' / 'moving or unset'", b32 != null && "set".equals(b32[2]) && find(r, "Stillness flag") == null && "clear".equals(find(StrapData.nowRows(r18(0, 0, 0x06, -5f)), "Byte 32 bit 7")[2]));
        T.ok("green LED step 6 = 11.5 mA, 5 = 9.0, 7 = 14.0, 8 = 17.5, 11 = 33.5, 12 paused, 13 'step 13'", find(r, "Green LED and offsets")[2].startsWith("11.5 mA")
                && find(StrapData.nowRows(r18(0, 0, 0x05, 0f)), "Green LED and offsets")[2].startsWith("9.0 mA") && find(StrapData.nowRows(r18(0, 0, 0x07, 0f)), "Green LED and offsets")[2].startsWith("14.0 mA")
                && find(StrapData.nowRows(r18(0, 0, 0x08, 0f)), "Green LED and offsets")[2].startsWith("17.5 mA") && find(StrapData.nowRows(r18(0, 0, 0x0B, 0f)), "Green LED and offsets")[2].startsWith("33.5 mA")
                && find(StrapData.nowRows(r18(0, 0, 0x0C, 0f)), "Green LED and offsets")[2].startsWith("green paused") && find(StrapData.nowRows(r18(0, 0, 0x0D, 0f)), "Green LED and offsets")[2].startsWith("step 13"));
        // a GET_DATA_RANGE answer (synthetic; CRC over 8-79 at 80): ring 131,072, write 74,706, read 74,586 (behind 120), oldest 74,752, room = 15 x (131,072 - 120) = 1,964,280, unsent 348
        byte[] v = new byte[84]; v[0] = (byte) 0xAA; v[8] = 0x24; v[10] = 34; v[12] = 1; v[13] = 1;
        le(v, 14, 74752, 4); le(v, 18, 74586, 4); le(v, 22, 74706, 4); le(v, 26, 74586, 4); le(v, 30, 18, 4); le(v, 34, 131072, 4); le(v, 38, 348, 4); le(v, 42, 1964280, 4);
        le(v, 46, 1765000000L, 4); le(v, 54, 1765390000L, 4); le(v, 62, 1765390000L, 4); le(v, 70, 1765400000L, 4);
        java.util.zip.CRC32 c = new java.util.zip.CRC32(); c.update(v, 8, 72); le(v, 80, c.getValue(), 4);
        DataRange.Info d = DataRange.parse(v);
        T.ok("synthetic data-range answer parses (behind 120)", d != null && d.behind == 120);
        List<String[]> s = StrapData.storageRows(d, null, 1765400100000L);
        String[] room = find(s, "Room left"), uns = find(s, "Records not yet sent"), old = find(s, "Oldest page pointer");
        T.ok("Room left = 130,952 pages (bytes 42-45 / 15, exact identity holds)", room != null && room[2].startsWith("130,952 pages") && !room[3].contains("does not fit"));
        T.ok("Records not yet sent 348 (probably)", uns != null && "348".equals(uns[2]) && uns[3].contains("probably"));
        T.ok("Oldest page pointer 74,752 (bytes 14-17)", old != null && "74,752".equals(old[2]));
        T.ok("no 'Undecoded bytes ... meaning open' row", find(s, "Undecoded bytes") == null && !all(s).contains("38-45 undecoded"));
        le(v, 42, 1964281, 4); c = new java.util.zip.CRC32(); c.update(v, 8, 72); le(v, 80, c.getValue(), 4);
        T.ok("an answer off the identity says so", find(StrapData.storageRows(DataRange.parse(v), null, 1765400100000L), "Room left")[3].contains("does not fit"));
    }
    static DecodeCheck.Result res(List<DecodeCheck.Result> rs, String id) { for (DecodeCheck.Result r : rs) if (r.id.equals(id)) return r; return null; }
    static String nb(List<DecodeCheck.Result> rs, String id) { DecodeCheck.Result r = res(rs, id); return r == null ? "none" : r.n + "/" + r.bad; }
    static byte[] r18dc(long idx, long ts) { byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 18; le(f, 11, idx, 4); le(f, 15, ts, 4); f[108] = (byte) -128; f[109] = (byte) -128; return f; }
    /** An R16 frame: q b21, flags b22, result b23, state b24, progress b25, mask b26, hr b27, hrv u16 @29, samples u16 @32 (250 unless idle). */
    static byte[] r16(long idx, long ts, int q, int b22, int res, int st, int pg, int mask, int hr, int hrv) {
        byte[] f = new byte[1584]; f[0] = (byte) 0xAA; f[8] = 47; f[9] = 16; f[10] = 0x03; le(f, 11, idx, 4); le(f, 15, ts, 4);
        f[21] = (byte) q; f[22] = (byte) b22; f[23] = (byte) res; f[24] = (byte) st; f[25] = (byte) pg; f[26] = (byte) mask; f[27] = (byte) hr; le(f, 29, hrv, 2); le(f, 32, 250, 2); return f;
    }
    static List<DecodeCheck.Result> runE(List<byte[]> fr, DecodeCheck.Ev... e) { return DecodeCheck.run(fr, java.util.Arrays.asList(e)); }

    /** DC20 (AUDIT-DECODE S2, AUDIT-BODY S9 in DecodeCheckTest): the 20 identities of 0.147.0, each holding on a fixture built to the rule and failing when one byte breaks it. */
    static void dc20() throws Exception {
        long t = 1797600000L;
        T.ok("IDS: the 16 of 0.146.0 then the 20 of 0.147.0 (36)", DecodeCheck.IDS.length == 36 && "r18_lock_pair".equals(DecodeCheck.IDS[16]) && "dr34_free".equals(DecodeCheck.IDS[35]));
        // 1 r18_lock_pair
        List<byte[]> l = new ArrayList<byte[]>(); l.add(r18dc(1, t)); byte[] b = r18dc(2, t + 1); b[108] = 5; b[109] = 7; l.add(b);
        T.eq("r18_lock_pair: both lost / both held -> 0 bad", "2/0", nb(DecodeCheck.run(l, null), "r18_lock_pair"));
        b[109] = (byte) -128; T.eq("r18_lock_pair: b108 5 with b109 -128 -> bad", "2/1", nb(DecodeCheck.run(l, null), "r18_lock_pair"));
        // 2 ev63_fixed
        byte[] e63 = new byte[12]; e63[0] = 3;
        T.eq("ev63_fixed: b0 3, b11 0", "1/0", nb(runE(null, new DecodeCheck.Ev(63, t, e63)), "ev63_fixed"));
        byte[] e63b = e63.clone(); e63b[0] = 2; T.eq("ev63_fixed: b0 2 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(63, t, e63b)), "ev63_fixed"));
        // 3 / 4 ev3_pack / ev29_pack: byte 9 = R18 byte 10 bit 1 of the same second
        byte[] f = r18dc(10, t); f[10] = 0x02; List<byte[]> one = new ArrayList<byte[]>(); one.add(f);
        byte[] e3 = new byte[14]; e3[9] = 1; byte[] e29 = new byte[12]; e29[8] = 11; e29[9] = 1;
        List<DecodeCheck.Result> rp = runE(one, new DecodeCheck.Ev(3, t, e3), new DecodeCheck.Ev(29, t, e29));
        T.eq("ev3_pack / ev29_pack: pack bit set, byte 9 = 1", "1/0 1/0", nb(rp, "ev3_pack") + " " + nb(rp, "ev29_pack"));
        f[10] = 0; rp = runE(one, new DecodeCheck.Ev(3, t, e3), new DecodeCheck.Ev(29, t, e29));
        T.eq("ev3_pack / ev29_pack: pack bit 0 with byte 9 = 1 -> bad", "1/1 1/1", nb(rp, "ev3_pack") + " " + nb(rp, "ev29_pack"));
        T.eq("ev3_pack: no R18 of that second -> not checked", "0/0", nb(runE(one, new DecodeCheck.Ev(3, t + 7, e3)), "ev3_pack"));
        // 5 / 6 ev110_fixed / ev110_b3_117
        byte[] i110 = { 1, 1, 1, 2, 0, 3, 0, 0 }, i117 = { 0, 2 };
        List<DecodeCheck.Result> r110 = runE(null, new DecodeCheck.Ev(117, t - 3600, i117), new DecodeCheck.Ev(110, t, i110));
        T.eq("ev110_fixed / ev110_b3_117: charging 1 with state 2 after a 117 of state 2", "1/0 1/0", nb(r110, "ev110_fixed") + " " + nb(r110, "ev110_b3_117"));
        byte[] j110 = { 1, 1, 1, 4, 0, 3, 0, 0 };
        T.eq("ev110_fixed: charging 1 with state 4 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(110, t, j110)), "ev110_fixed"));
        T.eq("ev110_fixed: the hot pause (b6 8, b4 bit 3) is the exception", "1/0", nb(runE(null, new DecodeCheck.Ev(110, t, new byte[] { 1, 1, 1, 0, 8, 1, 8, 0 })), "ev110_fixed"));
        T.eq("ev110_fixed: b4 bit 3 without b6 8 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(110, t, new byte[] { 1, 1, 0, 0, 8, 0, 0, 0 })), "ev110_fixed"));
        byte[] k110 = { 1, 1, 0, 0, 0, 0, 0, 0 };
        T.eq("ev110_b3_117: 117 = 2 then 110 b3 = 0 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(117, t - 60, i117), new DecodeCheck.Ev(110, t, k110)), "ev110_b3_117"));
        T.eq("ev110_b3_117: no 117 held -> not checked", "0/0", nb(runE(null, new DecodeCheck.Ev(110, t, k110)), "ev110_b3_117"));
        // 7 ev124_layout
        byte[] e124 = new byte[12]; e124[0] = 1; e124[1] = 1; e124[2] = 1; e124[3] = 3; le(e124, 4, 532, 2); le(e124, 8, Float.floatToIntBits(0.4f) & 0xFFFFFFFFL, 4);
        T.eq("ev124_layout: u16 532, f32 0.4 = floor(1000 x 532 / 131072) / 10", "1/0", nb(runE(null, new DecodeCheck.Ev(124, t, e124)), "ev124_layout"));
        byte[] g124 = e124.clone(); le(g124, 8, Float.floatToIntBits(0.5f) & 0xFFFFFFFFL, 4);
        T.eq("ev124_layout: f32 0.5 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(124, t, g124)), "ev124_layout"));
        byte[] h124 = e124.clone(); h124[3] = 5; T.eq("ev124_layout: act 1 with stream 5 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(124, t, h124)), "ev124_layout"));
        byte[] s124 = e124.clone(); s124[1] = 2; s124[3] = 5; T.eq("ev124_layout: act 2 stream 5", "1/0", nb(runE(null, new DecodeCheck.Ev(124, t, s124)), "ev124_layout"));
        // 8-10 event 120 b19 / b20, b25, b16
        byte[] g0 = r18dc(20, t), g1 = r18dc(19, t - 1); le(g0, 45, Float.floatToIntBits(0.5f) & 0xFFFFFFFFL, 4); le(g1, 45, Float.floatToIntBits(0.4f) & 0xFFFFFFFFL, 4); le(g0, 49, Float.floatToIntBits(-0.2f) & 0xFFFFFFFFL, 4);
        List<byte[]> gg = new ArrayList<byte[]>(); gg.add(g0); gg.add(g1);
        byte[] i120 = new byte[32]; i120[19] = 32; i120[20] = 0; le(i120, 17, 70, 2);
        T.eq("ev120_b19: b19 = floor(64 x 0.5) of second t, b20 = max(0, floor(64 x -0.2)) = 0", "2/0", nb(runE(gg, new DecodeCheck.Ev(120, t, i120)), "ev120_b19"));
        i120[19] = 25; T.eq("ev120_b19: b19 = floor(64 x 0.4) of second t - 1 (sub-second not stored)", "2/0", nb(runE(gg, new DecodeCheck.Ev(120, t, i120)), "ev120_b19"));
        i120[19] = 30; T.eq("ev120_b19: b19 30 fits neither -> bad", "2/1", nb(runE(gg, new DecodeCheck.Ev(120, t, i120)), "ev120_b19"));
        byte[] j120 = new byte[32]; j120[22] = 7; j120[25] = 18; le(j120, 17, 70, 2);
        T.eq("ev120_b25: b22 7, b25 18 = floor(128 x 1 / 7)", "1/0", nb(runE(null, new DecodeCheck.Ev(120, t, j120)), "ev120_b25"));
        j120[25] = 20; T.eq("ev120_b25: b25 20 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(120, t, j120)), "ev120_b25"));
        byte[] k120 = new byte[32]; le(k120, 17, 55, 2); k120[16] = 1;
        T.eq("ev120_b16: u17 55, b16 1 <= 1 + floor(4 / 5)", "1/0", nb(runE(null, new DecodeCheck.Ev(120, t, k120)), "ev120_b16"));
        k120[16] = 3; T.eq("ev120_b16: u17 55, b16 3 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(120, t, k120)), "ev120_b16"));
        // 11-16 R16: a clean reading: contact q 0 -> 1 -> 2 -> 3, progress 0, 3, 6 ... verdict at 100 (result 1, hr 64, hrv 31), then the idle frame (q drops to 0)
        List<byte[]> rr = new ArrayList<byte[]>(); long ix = 5000;
        rr.add(r16(ix++, t, 0, 0x02, 0, 1, 0, 0, 0, 0)); rr.add(r16(ix++, t + 1, 1, 0x0A, 0, 1, 0, 0, 0, 0)); rr.add(r16(ix++, t + 2, 2, 0x0A, 0, 1, 3, 0, 0, 0));
        for (int n = 2; n <= 29; n++) rr.add(r16(ix++, t + 1 + n, 3, 0x0A, 0, 1, 100 * n / 30, 0, 0, 0));
        rr.add(r16(ix++, t + 31, 3, 0x0C, 1, 2, 100, 0, 64, 31));
        byte[] idle = r16(ix++, t + 32, 0, 0x00, 0, 0, 0, 0, 0, 0); idle[10] = (byte) 0x83; le(idle, 32, 0, 2); rr.add(idle);
        List<DecodeCheck.Result> r16 = DecodeCheck.run(rr, null);
        T.eq("R16 clean reading: b22 / mask / progress / verdict / q-step 0 bad", "0 0 0 0 0", res(r16, "r16_b22").bad + " " + res(r16, "r16_mask_res2").bad + " " + res(r16, "r16_progress").bad + " " + res(r16, "r16_verdict").bad + " " + res(r16, "r16_q_step").bad);
        T.ok("R16: checked (b22 32 frames, not the idle one; verdict 1; q steps 31, the drop into idle skipped)", res(r16, "r16_b22").n == 32 && res(r16, "r16_verdict").n == 1 && res(r16, "r16_q_step").n == 31 && res(r16, "r16_mask_res2").n == 33);
        rr.get(5)[22] = 0x02; T.eq("r16_b22: bit 3 clear with q 3 -> bad", "1", "" + res(DecodeCheck.run(rr, null), "r16_b22").bad); rr.get(5)[22] = 0x0A;
        rr.get(5)[26] = 1; T.eq("r16_mask_res2: mask with result 0 -> bad", "1", "" + res(DecodeCheck.run(rr, null), "r16_mask_res2").bad); rr.get(5)[26] = 0;
        int keep = rr.get(10)[25]; rr.get(10)[25] = (byte) (keep + 3); T.ok("r16_progress: a skipped step -> bad", res(DecodeCheck.run(rr, null), "r16_progress").bad >= 1); rr.get(10)[25] = (byte) keep;
        List<byte[]> rs0 = new ArrayList<byte[]>(); int[] pgs = { 0, 3, 6, 0, 3, 255, 0, 3 }; for (int k = 0; k < pgs.length; k++) rs0.add(r16(9000 + k, t + k, 1, 0x0A, 0, 1, pgs[k], 0, 0, 0));
        T.eq("r16_progress: resets to 0 (any lead-off sample) and 255 are steps", "15/0", nb(DecodeCheck.run(rs0, null), "r16_progress"));
        rr.get(10)[25] = 51; T.ok("r16_progress: 51 is not floor(100 n / 30) -> bad", res(DecodeCheck.run(rr, null), "r16_progress").bad >= 1); rr.get(10)[25] = (byte) keep;
        byte[] v = rr.get(rr.size() - 2);
        v[27] = 0; T.eq("r16_verdict: result 1 with hr 0 -> bad", 1, res(DecodeCheck.run(rr, null), "r16_verdict").bad);
        v[23] = 2; v[26] = 1; T.eq("r16_verdict: result 2 with hr 0 holds; its HRV must be 65535 at the verdict frame -> bad (31)", "0 1", res(DecodeCheck.run(rr, null), "r16_verdict").bad + " " + res(DecodeCheck.run(rr, null), "r16_verdict_hrv").bad);
        le(v, 29, 65535, 2); T.eq("r16_verdict_hrv: 65535 at a result-2 verdict", "1/0", nb(DecodeCheck.run(rr, null), "r16_verdict_hrv"));
        v[23] = 5; v[26] = 0; v[27] = 92; T.eq("r16_verdict: result 5 with hr 92 -> bad", 1, res(DecodeCheck.run(rr, null), "r16_verdict").bad);
        v[23] = 1; v[27] = 45; T.eq("r16_verdict: hr 45 with result 1 -> bad (1-49 = result 3)", 1, res(DecodeCheck.run(rr, null), "r16_verdict").bad);
        v[23] = 3; T.eq("r16_verdict: hr 45 with result 3 holds", 0, res(DecodeCheck.run(rr, null), "r16_verdict").bad); v[23] = 1; v[27] = 64; le(v, 29, 31, 2);
        rr.get(2)[21] = 0; rr.get(2)[22] = 0x02; T.ok("r16_q_step: 3 -> 0 on a frame with samples -> bad", res(DecodeCheck.run(rr, null), "r16_q_step").bad >= 1); rr.get(2)[21] = 2; rr.get(2)[22] = 0x0A;
        rr.get(1)[21] = 2; T.ok("r16_q_step: 0 -> 2 -> bad", res(DecodeCheck.run(rr, null), "r16_q_step").bad >= 1); rr.get(1)[21] = 1;
        T.eq("R16 restored: 0 bad", 0, res(DecodeCheck.run(rr, null), "r16_q_step").bad + res(DecodeCheck.run(rr, null), "r16_progress").bad);
        // 17-19 events 118 / 119: a stopped reading (b1 1, b3 22 s, progress 73, A FFFFFFFF, B 6624, C 58, D 176, E 0x8000, N 0, b39 0) and a complete one with its 119
        byte[] s118 = new byte[40]; s118[0] = 2; s118[1] = 1; s118[2] = 73; s118[3] = 22; le(s118, 5, 0xFFFFFFFFL, 4); le(s118, 9, 6624, 4); le(s118, 13, 58, 2); le(s118, 15, 176, 2); le(s118, 17, 0x8000, 2);
        T.eq("ev118_header: a stopped reading (E 0x8000, N 0, progress floor(100 x 22 / 30))", "1/0", nb(runE(null, new DecodeCheck.Ev(118, t, s118)), "ev118_header"));
        byte[] s118b = s118.clone(); le(s118b, 17, 58, 2); T.eq("ev118_header: stopped with E 58 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(118, t, s118b)), "ev118_header"));
        byte[] f118 = new byte[40]; f118[0] = 2; f118[2] = (byte) 255; f118[3] = 12; le(f118, 5, 0xFFFFFFFFL, 4); le(f118, 9, 0xFFFFFFFFL, 4); le(f118, 13, 0x7FFF, 2); le(f118, 15, 0x8000, 2); le(f118, 17, 0x7FFF, 2); f118[39] = 3;
        T.eq("ev118_header: a failed reading (progress 255, A = B = FFFFFFFF, N 0)", "1/0", nb(runE(null, new DecodeCheck.Ev(118, t, f118)), "ev118_header"));
        byte[] c118 = new byte[40]; c118[0] = 2; c118[2] = 100; c118[3] = 30; le(c118, 5, 1200, 4); le(c118, 9, 6400, 4); le(c118, 13, 900, 2); le(c118, 15, 1300, 2); le(c118, 17, 1100, 2);
        le(c118, 19, 40, 4); le(c118, 23, 10, 4); le(c118, 27, 4, 4); le(c118, 31, Float.floatToIntBits(25.0f) & 0xFFFFFFFFL, 4); le(c118, 35, Float.floatToIntBits(10.0f) & 0xFFFFFFFFL, 4); c118[39] = 2;
        byte[] c119 = new byte[40]; c119[0] = 1; le(c119, 21, Float.floatToIntBits(10.0f) & 0xFFFFFFFFL, 4); le(c119, 25, Float.floatToIntBits(20.0f) & 0xFFFFFFFFL, 4); le(c119, 29, Float.floatToIntBits(30.0f) & 0xFFFFFFFFL, 4); le(c119, 33, Float.floatToIntBits(40.0f) & 0xFFFFFFFFL, 4);
        List<DecodeCheck.Result> rc = runE(null, new DecodeCheck.Ev(118, t, c118), new DecodeCheck.Ev(119, t, c119));
        T.eq("ev118_header / ev118_pct / ev119_tail on a complete reading (pct 25 / 10 of N 40, q sum 100)", "1/0 1/0 2/0", nb(rc, "ev118_header") + " " + nb(rc, "ev118_pct") + " " + nb(rc, "ev119_tail"));
        byte[] c118b = c118.clone(); le(c118b, 31, Float.floatToIntBits(26.0f) & 0xFFFFFFFFL, 4); T.eq("ev118_pct: pct1 26 for 10 / 40 -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(118, t, c118b)), "ev118_pct"));
        byte[] c119b = c119.clone(); le(c119b, 33, Float.floatToIntBits(30.0f) & 0xFFFFFFFFL, 4); T.eq("ev119_tail: q sum 90 with a complete 118 -> bad", "2/1", nb(runE(null, new DecodeCheck.Ev(118, t, c118), new DecodeCheck.Ev(119, t, c119b)), "ev119_tail"));
        T.eq("ev119_tail: q sum not checked with a stopped 118", "1/0", nb(runE(null, new DecodeCheck.Ev(118, t, s118), new DecodeCheck.Ev(119, t, c119b)), "ev119_tail"));
        byte[] c119c = c119.clone(); c119c[38] = 1; T.eq("ev119_tail: a non-zero tail byte -> bad", "1/1", nb(runE(null, new DecodeCheck.Ev(119, t, c119c)), "ev119_tail"));
        // 20 dr34_free
        byte[] d = new byte[84]; d[0] = (byte) 0xAA; d[8] = 0x24; d[10] = 34; d[12] = 1; le(d, 22, 74706, 4); le(d, 26, 74586, 4); le(d, 34, 131072, 4); le(d, 42, 1964280, 4);
        java.util.zip.CRC32 c = new java.util.zip.CRC32(); c.update(d, 8, 72); le(d, 80, c.getValue(), 4);
        T.eq("dr34_free: u32 @42 = 15 x (131,072 - 120)", "1/0", nb(DecodeCheck.run(null, null, null, null, d), "dr34_free"));
        List<DecodeCheck.Result> rd = DecodeCheck.run(null, null); DecodeCheck.dataRange(rd, d); T.eq("dataRange(rs, answer) = the same check (MainActivity's path)", "1/0", nb(rd, "dr34_free"));
        le(d, 42, 1964281, 4); c = new java.util.zip.CRC32(); c.update(d, 8, 72); le(d, 80, c.getValue(), 4);
        T.eq("dr34_free: off by one -> bad", "1/1", nb(DecodeCheck.run(null, null, null, null, d), "dr34_free"));
        byte[] d2 = d.clone(); d2[10] = 35; T.eq("dr34_free: not a command-34 answer -> not checked", "0/0", nb(DecodeCheck.run(null, null, null, null, d2), "dr34_free"));
        T.eq("dr34_free: no answer -> not checked", "0/0", nb(DecodeCheck.run(null, null), "dr34_free"));
        // MainActivity glue (one fetch line, one data-range line; nothing sent)
        String ma = T.text(SRC + "MainActivity.java");
        // FINAL NIT-6 (REVIEW-CODE-2) renewed on purpose (diff read): dataRangeOnce, each answer once (was "DecodeCheck.dataRange(rs, dr == null ? null : dr.raw);")
        T.ok("MainActivity.decodeCheck146 fetches 110 / 117 / 118 / 119 / 124 and checks the newest data-range answer (once per answer)", ma.contains("for (int id : new int[] { 3, 11, 12, 29, 63, 120, 123, 110, 117, 118, 119, 124 })") && ma.contains("DecodeCheck.dataRangeOnce(rs, dr == null ? null : dr.raw);"));
        T.ok("DecodeCheck stays pure (no Android)", !T.text(SRC + "DecodeCheck.java").contains("android."));
    }
    /** CAP124 (AUDIT-DECODE S18): event 108 marks the ECG session; a timed capture ends with live event 124 act 2 stream 5. */
    static void cap124() throws Exception {
        String ma = noWas(T.text(SRC + "MainActivity.java"));
        // FINAL F1 (REVIEW-FREEZE-2) renewed on purpose (diff read): the closing line gains '&& !capMotion' (was "if (capRunning(now) && now - capStartMs > 30000L) { cap108 = true; capClose(\"event124\"); }")
        T.ok("live event 124 act 2 stream 5 -> on124_147 (CATCH_EV124, closes a capture running > 30 s that is not a MOTION capture)", ma.contains("if (id == 124 && StrapEvents.rawStreamOff(StrapEvents.inner(payload))) mainH.post(() -> on124_147());") && ma.contains("if (capRunning(now) && now - capStartMs > 30000L && !capMotion) { cap108 = true; capClose(\"event124\"); }"));
        { int a = ma.indexOf("private void on124_147() {"), b = ma.indexOf("\n    }", a); String body = a > 0 && b > a ? ma.substring(a, b) : "";
          T.ok("FINAL F1: on124_147's only close holds !capMotion (a MOTION capture keeps its closer: 106 [01 00] then 82, as 0.146.1)", body.contains("&& !capMotion) { cap108 = true;") && body.split("capClose\\(", -1).length == 2);
          int c = ma.indexOf("private void capClose(String why) {"), d = ma.indexOf("\n    }\n", c); String cc = c > 0 && d > c ? ma.substring(c, d) : "";
          T.ok("FINAL F1: capClose still sends 106 [01 00] (TOGGLE_IMU_MODE_OFF) for a motion capture after the cap108 return", cc.indexOf("if (cap108 && !\"user\".equals(why))") > 0 && cc.indexOf("if (capMotion) {\n                sendPuffinPayload(106, new byte[] { 1, 0 }, \"TOGGLE_IMU_MODE_OFF \" + label);") > cc.indexOf("if (cap108 && !\"user\".equals(why))")); }
        T.ok("event 108 no longer closes a capture (logged only)", !ma.contains("capClose(\"event108\")") && ma.contains("logRaw(\"CATCH_EV108 rate=\""));
        T.ok("the capture-end and forced-stop lines name event 124", ma.contains("ended by the strap (live event 124: raw stream off)") && ma.contains("(no live event 124 'raw stream off' by start + 120 s)"));
        byte[] p = payload(1797600000L, new byte[] { 1, 2, 1, 5, 0x14, 0x02, 0, 0, 0, 0, 0, 0 });
        T.ok("rawStreamOff on a live payload's inner (01 02 01 05)", StrapEvents.rawStreamOff(StrapEvents.inner(p)) && !StrapEvents.rawStreamOff(StrapEvents.inner(payload(1L, new byte[] { 1, 1, 1, 3, 0, 0, 0, 0 }))) && !StrapEvents.rawStreamOff(null));
        T.ok("Spo2Glue comment: 108 = the ECG session (113 / 114), a capture ends with 124", noWas(T.text(SRC + "Spo2Glue.java")).contains("at the ECG session start (with") && noWas(T.text(SRC + "Spo2Glue.java")).contains("a capture ends with event 124 act 2 stream 5"));
    }
    /** ID119 (AUDIT-DECODE S19): id119_q is anchored at the first R16 frame with q > 0, + 1. */
    static void id119() {
        // frames: an empty one (q 0, no samples), two with samples but q 0 (contact not yet), then q 1, 2, 2, 3 ... ; the 119 counts the 30 frames after the first q > 0 frame
        List<byte[]> f16 = new ArrayList<byte[]>(); long c0 = 4000;
        int[] qs = new int[40]; for (int i = 0; i < 40; i++) qs[i] = i < 3 ? 0 : i == 3 ? 1 : i < 6 ? 2 : 3;
        for (int i = 0; i < 40; i++) { byte[] f = new byte[1584]; f[0] = (byte) 0xAA; f[8] = 47; f[9] = 16; le(f, 11, c0 + i, 4); f[21] = (byte) qs[i]; le(f, 32, i == 0 ? 0 : 250, 2); f16.add(f); }
        int[] cnt = new int[4]; for (int i = 4; i <= 33; i++) cnt[qs[i]]++;
        byte[] e119 = new byte[40]; e119[0] = 1; for (int i = 0; i < 4; i++) le(e119, 21 + 4 * i, Float.floatToIntBits((float) (100.0 * cnt[i] / 30.0)) & 0xFFFFFFFFL, 4);
        T.eq("id119_q holds from the first frame with q > 0 (+ 1), with two q-0 sample frames before it", "1", CrossChecks.ids119(e119, null, f16).get("id119_q"));
        int[] old = new int[4]; for (int i = 2; i <= 31; i++) old[qs[i]]++;
        byte[] o119 = new byte[40]; o119[0] = 1; for (int i = 0; i < 4; i++) le(o119, 21 + 4 * i, Float.floatToIntBits((float) (100.0 * old[i] / 30.0)) & 0xFFFFFFFFL, 4);
        T.eq("the 0.146.0 anchor (first frame with samples) no longer passes there", "0", CrossChecks.ids119(o119, null, f16).get("id119_q"));
    }
    /** SXCOLS / TOKENS147 (AUDIT-DECODE S21, AUDIT-STABLE S3). */
    static void sxcols() {
        T.ok("v26 header: r18_det106 kept, r18_b106 / r18_b107 added at the end", SummaryExport.Rows.V26_HEADER.endsWith(",r18_hr,r18_det106,r18_psnr108,r18_psnr109,r18_b106,r18_b107"));
        T.eq("b106107: det 0x3A2C -> b106 44, b107 58", ",44,58", SummaryExport.b106107(0x3A2CL));
        T.eq("b106107: no record bytes -> two empty columns", ",,", SummaryExport.b106107(-1L));
        java.util.TreeMap<Long, String> v26 = new java.util.TreeMap<Long, String>(); v26.put(1765400000L * 65536L, "row1"); v26.put(1765400005L * 65536L, "row2");
        final long[][] rows = { { 1765400000L, 61, 0x3A2C, -20, -18 } }; final int[] at = { 0 };
        java.util.Map<String, String> files = new java.util.LinkedHashMap<String, String>();
        SummaryExport.joinV26(v26, new SummaryExport.SecondSource() {
            public boolean next() { at[0]++; return at[0] < rows.length; } public boolean valid() { return at[0] < rows.length; } public long ts() { return rows[at[0]][0]; }
            public long hr() { return rows[at[0]][1]; } public long det() { return rows[at[0]][2]; } public long p8() { return rows[at[0]][3]; } public long p9() { return rows[at[0]][4]; } }, files);
        String csv = files.get("mg_v26.csv");
        T.ok("joined row: hr, det106 (as before), psnr108 / 109, then b106 / b107; a row without its second gets 6 empty columns", csv != null && csv.contains("row1,61,14892,-20,-18,44,58\n") && csv.contains("row2,,,,,,\n"));
        java.util.List<String> tok = java.util.Arrays.asList(SummaryExport.LOG_TOKENS);
        T.ok("key-line tokens MAIN_STALL, STRAP_RESTART, EXPORT_ALL (and the old ones)", tok.contains("MAIN_STALL") && tok.contains("STRAP_RESTART") && tok.contains("EXPORT_ALL") && tok.contains("AFE_WATCH") && tok.contains("SENDGATE"));
    }
    /** A synthetic R20 frame at fs samples a second (red block 1, infrared block 2: n = fs samples of a 1.2 Hz pulse; as GuidedSynth.r20 with the rate as a parameter). */
    static byte[] r20(long idx, long ts, int fs, double r, int sample0) {
        byte[] f = new byte[AuxSummary.R20_LEN]; f[8] = 47; f[9] = 20; le(f, 11, idx, 4); le(f, 15, ts, 4);
        int[] rng = { 32, 16, 32, 32, 32 }; double dcR = 10, dcI = 20, acI = 0.4, acR = r * (acI / dcI) * dcR, offI = 8;
        for (int b = 0; b < 5; b++) { int o = AuxSummary.R20_BLOCK[b]; f[o] = (byte) (b == 1 || b == 2 ? fs : 50); le(f, o + 15, rng[b], 4); }
        le(f, AuxSummary.R20_BLOCK[2] + 19, (int) Math.round(offI * 100), 2);
        double scR = 16 / 524288.0, scI = 32 / 524288.0;
        for (int k = 0; k < fs; k++) {
            double w = Math.sin(2 * Math.PI * 1.2 * (sample0 + k) / (double) fs), red = dcR + acR / 2 * w, ir = dcI + acI / 2 * w;
            le(f, AuxSummary.R20_BLOCK[1] + 221 + 4 * k, Math.round(red / scR) & 0xFFFFFFL, 3); le(f, AuxSummary.R20_BLOCK[2] + 221 + 4 * k, Math.round((ir - offI) / scI) & 0xFFFFFFL, 3);
        }
        return f;
    }

    /** SPO2RATE (AUDIT-BODY S1): the run's rate from its block count; the same R gives the same % at 25 and 50 a second; a rate change splits the run. */
    static void spo2rate() {
        for (double r : new double[] { 0.6, 0.75, 0.9 }) {
            List<byte[]> a25 = new ArrayList<byte[]>(), a50 = new ArrayList<byte[]>();
            for (int i = 0; i < 12; i++) { a25.add(r20(100 + i, 1796300000L + i, 25, r, 25 * i)); a50.add(r20(500 + i, 1796301000L + i, 50, r, 50 * i)); }
            Spo2Calc.Result x25 = Spo2Calc.compute(a25), x50 = Spo2Calc.compute(a50);
            double w25 = 0; for (int i = 3; i < x25.secs.size(); i++) w25 = Math.max(w25, Math.abs(x25.secs.get(i).r4 - r));
            T.ok("R " + r + " at 25 a second: 4-s mean R within 0.005 of the set R (" + w25 + "), 9 estimates", w25 < 0.005 && x25.estimates() == 9);
            T.eq("R " + r + ": the same % at 25 and 50 a second", x50.median, x25.median);
        }
        List<byte[]> mix = new ArrayList<byte[]>();
        for (int i = 0; i < 8; i++) mix.add(r20(700 + i, 1796302000L + i, 50, 0.75, 50 * i));
        for (int i = 8; i < 16; i++) mix.add(r20(700 + i, 1796302000L + i, 25, 0.75, 25 * i));
        Spo2Calc.Result xm = Spo2Calc.compute(mix);
        T.eq("50 then 25 a second with no index gap: two runs, 5 + 5 estimates", "2 10", xm.runs + " " + xm.estimates());
        T.ok("bandpass(50) = bandpass(); bandpass(25) is its own design (cached)", Spo2Calc.bandpass(50) == Spo2Calc.bandpass() && Spo2Calc.bandpass(25) == Spo2Calc.bandpass(25) && Spo2Calc.bandpass(25)[1][1] != Spo2Calc.bandpass()[1][1]);
        List<byte[]> slow = new ArrayList<byte[]>(); for (int i = 0; i < 8; i++) slow.add(r20(900 + i, 1796303000L + i, 8, 0.75, 8 * i));
        T.eq("a run under 10 a second gives seconds but no value", "8 0", Spo2Calc.compute(slow).secs.size() + " " + Spo2Calc.compute(slow).estimates());
    }
    /** Sleep records [ts0, ts0 + n): state 2, optical at 25 a second (byte 10 bit 7), byte 82 = 95 for 26 s from each 'ran' second. */
    static List<byte[]> sleepRecs(long ts0, int n, long... ran) {
        List<byte[]> fr = new ArrayList<byte[]>();
        for (int i = 0; i < n; i++) { byte[] f = r18dc(8000000L + i, ts0 + i); f[81] = (byte) (2 << 4); f[10] = (byte) 0x80; for (long w : ran) if (ts0 + i >= w + 2 && ts0 + i <= w + 28) { f[82] = (byte) 95; f[78] = 11; f[79] = (byte) 178; f[80] = 7; } fr.add(f); }      // SMOKE-1 F1a: a ran window shows its window words
        return fr;
    }

    /** AFEWIN (AUDIT-BODY M4 + S2, AUDIT-STABLE S5). */
    static void afewin() throws Exception {
        long t0 = 1797650000L; long[] slots = { t0 + 1200, t0 + 2400, t0 + 3600, t0 + 4800 };
        // M4: two genuine misses flag; a capture / ECG span at the window is not a miss; byte 10 bit 7 clear (50 a second) is not a miss; a window run up to 600 s late is healthy
        AfeWatch.State s = new AfeWatch.State(); AfeWatch.Win w = new AfeWatch.Win(); AfeWatch.Out o = new AfeWatch.Out();
        AfeWatch.windowStep(s, w, slots, sleepRecs(t0, 3100), 1000L, o, null);
        T.ok("M4: miss + miss (records to t + 630) -> flag why=windows", s.flagged && "windows".equals(o.why) && w.miss == 2);
        s = new AfeWatch.State(); w = new AfeWatch.Win(); List<long[]> busy = new ArrayList<long[]>(); busy.add(new long[] { t0 + 2400 - 25, t0 + 2400 + 100 });      // a catch from T - 20
        AfeWatch.windowStep(s, w, slots, sleepRecs(t0, 3100), 1000L, new AfeWatch.Out(), busy);
        T.ok("M4: miss + capture at T -> no flag (the capture skips the window; SMOKE-1 F1b: for good, w.lastT moves on)", !s.flagged && w.miss == 1 && w.lastT == t0 + 2400);
        AfeWatch.windowStep(s, w, slots, sleepRecs(t0, 5500), 2000L, new AfeWatch.Out(), busy);
        T.ok("M4: capture-at-T is neutral: the next two genuine misses flag at the second", s.flagged && s.flagTs == t0 + 1200 && w.miss == 3);
        s = new AfeWatch.State(); w = new AfeWatch.Win(); List<byte[]> ecg = sleepRecs(t0, 3100); for (byte[] f : ecg) { long ts = AfeWatch.u32(f, 15); if (ts >= t0 + 2390 && ts <= t0 + 2440) f[10] = 0; }
        AfeWatch.windowStep(s, w, slots, ecg, 1000L, new AfeWatch.Out(), null);
        T.ok("M4: records at 50 a second (an ECG or a raw capture) at the window -> not judged", !s.flagged && w.miss == 1);
        s = new AfeWatch.State(); w = new AfeWatch.Win();
        AfeWatch.windowStep(s, w, slots, sleepRecs(t0, 3100, t0 + 1200 + 400, t0 + 2400 + 590), 1000L, new AfeWatch.Out(), null);
        T.ok("M4: windows run 400 / 590 s after the predicted times are healthy (FAULTRISK: within 600 s)", !s.flagged && w.miss == 0 && w.lastT == t0 + 2400);
        s = new AfeWatch.State(); w = new AfeWatch.Win();
        AfeWatch.windowStep(s, w, slots, sleepRecs(t0, 3000), 1000L, new AfeWatch.Out(), null);
        T.ok("M4: records not yet at t + 630 -> the window waits", w.lastT == t0 + 1200 && w.miss == 1);
        T.ok("busy(): overlap test", AfeWatch.busy(busy, t0 + 2400 - 20, t0 + 2400 + 30) && !AfeWatch.busy(busy, t0, t0 + 100) && !AfeWatch.busy(null, 0, 1));
        // S2: the wrist path
        long r0 = 1797700000L; List<Long> wr = new ArrayList<Long>(), s4 = new ArrayList<Long>(); List<long[]> ses = new ArrayList<long[]>();
        wr.add(r0 + 100); s4.add(r0 + 103); wr.add(r0 + 500);
        s = new AfeWatch.State(); w = new AfeWatch.Win(); o = new AfeWatch.Out();
        AfeWatch.wristStep(s, w, wr, s4, ses, r0 + 1000, 5000L, 0L, o);
        T.ok("S2: a wrist event with sub 4 at +3 s is healthy; one without sub 4 outside sessions flags why=wrist since it", s.flagged && "wrist".equals(o.why) && s.flagTs == r0 + 500 && w.lastWrist == r0 + 500 && o.lines.get(o.lines.size() - 1).startsWith("AFE_WATCH not_applying why=wrist ts=" + (r0 + 500)));
        s = new AfeWatch.State(); w = new AfeWatch.Win(); List<long[]> ev = new ArrayList<long[]>(); ev.add(new long[] { r0 + 450, 113 }); ev.add(new long[] { r0 + 560, 114 });
        AfeWatch.wristStep(s, w, wr, s4, AfeWatch.sessions(ev, r0 + 2000), r0 + 1000, 5000L, 0L, new AfeWatch.Out());
        T.ok("S2: inside an ECG session (113 -> 114) not judged", !s.flagged && w.lastWrist == r0 + 500);
        s = new AfeWatch.State(); s.ignoreBefore = r0 + 600; w = new AfeWatch.Win();
        AfeWatch.wristStep(s, w, wr, s4, ses, r0 + 1000, 5000L, 0L, new AfeWatch.Out());
        T.ok("S2: before the last Restart strap (ignoreBefore) not judged", !s.flagged);
        s = new AfeWatch.State(); w = new AfeWatch.Win();
        AfeWatch.wristStep(s, w, wr, s4, ses, r0 + 505, 5000L, 0L, new AfeWatch.Out());
        T.ok("S2: a wrist event in the pull's last 10 s waits for the next pull", !s.flagged && w.lastWrist == r0 + 100);
        s = new AfeWatch.State(); s.flagged = true; s.flagTs = r0; w = new AfeWatch.Win(); o = new AfeWatch.Out();
        List<Long> ok1 = new ArrayList<Long>(); ok1.add(r0 + 100);
        AfeWatch.wristStep(s, w, ok1, s4, ses, r0 + 1000, 5000L, 0L, o);
        T.ok("S2: a healthy wrist event clears a flag (ok_again)", !s.flagged && o.cleared);
        List<long[]> se = new ArrayList<long[]>(); se.add(new long[] { 100, 115 }); se.add(new long[] { 200, 116 }); se.add(new long[] { 300, 113 });
        List<long[]> sp = AfeWatch.sessions(se, 999);
        T.ok("sessions: 115 -> 116 closed (5 s either side), an open 113 runs to openTo", sp.size() == 2 && sp.get(0)[0] == 95 && sp.get(0)[1] == 205 && sp.get(1)[0] == 295 && sp.get(1)[1] == 999);
        AfeWatch.Win e0 = new AfeWatch.Win(); e0.lastT = 7; e0.miss = 2; e0.firstMissT = 5; e0.lastWrist = 11; AfeWatch.Win e1 = AfeWatch.Win.decode(e0.encode());
        T.ok("Win encode '2,...' keeps lastWrist; the 0.147.0 R4 form '1,lastT,miss,first' still decodes", e1.lastWrist == 11 && e1.miss == 2 && AfeWatch.Win.decode("1,7,2,5").lastT == 7 && AfeWatch.Win.decode("1,7,2,5").lastWrist == 0L);
        // S5: no catch while flagged
        AfeWatch.State fl = new AfeWatch.State(); T.ok("blocksCatch: only while flagged", !AfeWatch.blocksCatch(fl) && !AfeWatch.blocksCatch(null)); fl.flagged = true; T.ok("blocksCatch: flagged -> true", AfeWatch.blocksCatch(fl));
        String ma = noWas(T.text(SRC + "MainActivity.java"));
        T.ok("S5: jobStart146 skips a catch / report capture while flagged (CATCH_SKIP why)", ma.contains("else if ((j.kind == Spo2Glue.J_CATCH || j.kind == Spo2Glue.J_EV120) && afeFlagged147(c)) why = \"the sensor chip is not taking its settings (AfeWatch flag): no catch until Restart strap\";"));
        T.ok("M4: every timed capture, the raw capture's sends and each ECG reading mark a busy span", ma.contains("sendPuffinPayload(81, Spo2Catch.body(ms), \"START_RAW_DATA rev2 \" + ms + \" ms \" + label);\n        { long s147 = strapNowFloor(this); markBusy147(s147 - 5L, s147 + ms / 1000L + 15L); }")
                && ma.contains("sendPuffinPayload(81, RawCapture.body81(ms), \"START_RAW_DATA rev2 \" + ms + \" ms \" + RawCapture.LABEL);\n            { long s147 = strapNowFloor(this); markBusy147(s147 - 5L, s147 + ms / 1000L + 15L); }")
                && ma.contains("ecgSessionRunning = true; ecgStopSent = false;      // 0.108.1\n        try { long s147 = strapNowFloor(this); markBusy147(s147 - 10L, s147 + 620L); }"));
        // FINAL WRIST30 (SMOKE-2) renewed on purpose (diff read): wrist147 passes the pull's R18 seconds (was "AfeWatch.wristStep(st, w, wr, s4, ses, span[1], System.currentTimeMillis(), judgeFrom, o);")
        T.ok("S2: winStep147 runs the wrist path (events 9 / 10, 123 sub 4, 113-116) before the window path", ma.contains("try { wrist147(st, w, snap, busy, o); }") && ma.contains("AfeWatch.wristStep(st, w, wr, s4, ses, AfeWatch.recSeconds(snap), span[1], System.currentTimeMillis(), judgeFrom, o);"));
    }
    /** SMOKE-1 F1 (R4 window path): ran = the window words (bytes 78-80 leave 12 / 2 / 12), not byte 82; a capture begun before the window skips it for good (remembered across
     *  pulls), one from t + 3 on does not excuse a window with no words before it; a miss run only over the next slots of the same plan. Synthetic records only. */
    static byte[] r20at(long ts) { byte[] f = new byte[2140]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 20; le(f, 15, ts, 4); return f; }
    static void words(List<byte[]> fr, long from, long to, int b82) { for (byte[] f : fr) { long ts = AfeWatch.u32(f, 15); if (ts >= from && ts <= to) { f[78] = 11; f[79] = (byte) 178; f[80] = 7; f[82] = (byte) b82; } } }
    static void smoke1() throws Exception {
        long t0 = 1797650000L, A = t0 + 1200, B = t0 + 2400; long[] slots = { A, B, t0 + 3600, t0 + 4800 };
        AfeWatch.State s = new AfeWatch.State(); AfeWatch.Win w = new AfeWatch.Win(); AfeWatch.Out o = new AfeWatch.Out();
        List<byte[]> fr = sleepRecs(t0, 3100); words(fr, A, A + 29, 168); words(fr, B, B + 29, 8);
        AfeWatch.windowStep(s, w, slots, fr, 1000L, o, null);
        T.ok("F1a: windows with their words and an invalid SpO2 byte (168 / 8) ran (18 Dec 01:20:52 / 01:40:52)", !s.flagged && w.miss == 0 && w.lastT == B && o.lines.isEmpty());
        s = new AfeWatch.State(); w = new AfeWatch.Win(); fr = sleepRecs(t0, 3100); for (byte[] f : fr) { long ts = AfeWatch.u32(f, 15); if ((ts >= A + 2 && ts <= A + 28) || (ts >= B + 2 && ts <= B + 28)) f[82] = (byte) 95; }
        AfeWatch.windowStep(s, w, slots, fr, 1000L, new AfeWatch.Out(), null);
        T.ok("F1a: SpO2 values without the window words are not a ran window (two such flag)", s.flagged && w.miss == 2);
        s = new AfeWatch.State(); w = new AfeWatch.Win(); fr = sleepRecs(t0, 3100); words(fr, A + 600, A + 629, 0); words(fr, B, B + 5, 0);
        AfeWatch.windowStep(s, w, slots, fr, 1000L, new AfeWatch.Out(), null);
        T.ok("F1a: words 600 s late ran (C 22 / 28 Nov); 6 s of words with no capture is a miss (WORDS_MIN 10)", !s.flagged && w.miss == 1 && w.firstMissT == B && AfeWatch.WORDS_MIN == 10);
        s = new AfeWatch.State(); w = new AfeWatch.Win(); o = new AfeWatch.Out(); fr = sleepRecs(t0, 3100); fr.add(r20at(A + 4)); fr.add(r20at(B + 4));
        AfeWatch.windowStep(s, w, slots, fr, 1000L, o, null);
        T.ok("F1b: a catch at t + 4 with no words before it does not excuse the window: two flag (19 Dec 04:16:44 / 04:36:44)", s.flagged && "windows".equals(o.why) && s.flagTs == A);
        s = new AfeWatch.State(); w = new AfeWatch.Win(); fr = sleepRecs(t0, 3100); words(fr, A, A + 3, 0); words(fr, B, B + 2, 0); fr.add(r20at(A + 4)); fr.add(r20at(B + 4));
        AfeWatch.windowStep(s, w, slots, fr, 1000L, new AfeWatch.Out(), null);
        T.ok("F1b: a catch at t + 4 after 3-4 s of words: ran", !s.flagged && w.miss == 0 && w.lastT == B);
        s = new AfeWatch.State(); w = new AfeWatch.Win(); fr = sleepRecs(t0, 3100); words(fr, A, A + 90, 0); words(fr, B, B + 90, 0); for (byte[] f : fr) { long ts = AfeWatch.u32(f, 15); if ((ts >= A + 4 && ts <= A + 94) || (ts >= B + 4 && ts <= B + 94)) f[10] = 0; }
        AfeWatch.windowStep(s, w, slots, fr, 1000L, new AfeWatch.Out(), null);
        T.ok("F1b: a healthy catch (50 a second from t + 4, words on through it, as 3 Dec 14:27) ran", !s.flagged && w.miss == 0 && w.lastT == B);
        s = new AfeWatch.State(); w = new AfeWatch.Win(); w.lastT = t0;
        fr = sleepRecs(t0, 2000, A); fr.add(r20at(B - 10));
        AfeWatch.windowStep(s, w, slots, fr, 1000L, new AfeWatch.Out(), null);
        boolean kept = w.caps.containsKey(B) && w.caps.get(B) == B - 10 && w.lastT == A && w.miss == 0;
        AfeWatch.Win wd = AfeWatch.Win.decode(w.encode());
        o = new AfeWatch.Out(); AfeWatch.windowStep(s, wd, slots, sleepRecs(t0, 4300), 2000L, o, null);
        T.ok("F1b: raw frames from t - 10 seen while the window waits are kept in 'win' and skip it in a later pull without them", kept && wd.caps.isEmpty() && !s.flagged && wd.miss == 1 && wd.firstMissT == t0 + 3600
                && o.lines.get(0).startsWith("AFE_WATCH window_skipped t=" + B));
        s = new AfeWatch.State(); w = new AfeWatch.Win();
        AfeWatch.windowStep(s, w, new long[] { A }, sleepRecs(t0, 1900), 1000L, new AfeWatch.Out(), null);
        AfeWatch.windowStep(s, w, new long[] { t0 + 2500 }, sleepRecs(t0, 3200), 2000L, new AfeWatch.Out(), null);
        T.ok("F1c: a miss in a new SLEEP run's plan (its first slot, 1,300 s on) does not continue the old run (C 12 Dec 20:57 / 22:36)", !s.flagged && w.miss == 1 && w.firstMissT == t0 + 2500);
        s = new AfeWatch.State(); w = new AfeWatch.Win(); List<long[]> busy = new ArrayList<long[]>(); busy.add(new long[] { B - 25, B + 100 }); busy.add(new long[] { t0 + 3600 - 25, t0 + 3600 + 100 });
        AfeWatch.windowStep(s, w, slots, sleepRecs(t0, 5500), 1000L, new AfeWatch.Out(), busy);
        T.ok("F1c: miss, two skipped slots, miss -> a new run (one skipped slot between still continues it)", !s.flagged && w.miss == 1 && w.firstMissT == t0 + 4800
                && AfeWatch.nextSlot(slots, A, t0 + 3600) && !AfeWatch.nextSlot(slots, A, t0 + 4800) && !AfeWatch.nextSlot(slots, A + 600, B) && !AfeWatch.nextSlot(null, A, B));
        AfeWatch.Win e0 = new AfeWatch.Win(); e0.lastT = 9; e0.miss = 1; e0.firstMissT = 9; e0.lastWrist = 4; e0.lastMissT = 9; e0.caps.put(20L, 24L); e0.caps.put(30L, 25L);
        AfeWatch.Win e1 = AfeWatch.Win.decode(e0.encode()), e2 = AfeWatch.Win.decode("2,7,2,5,11");
        T.ok("F1: Win '3,...' keeps lastMissT and the remembered captures; '2,...' still decodes (its newest window = the run's newest miss)", e0.encode().equals("3,9,1,9,4,9,20:24;30:25") && e1.caps.size() == 2 && e1.caps.get(30L) == 25L && e1.lastMissT == 9
                && e2.lastMissT == 7 && e2.lastWrist == 11 && AfeWatch.Win.decode("3,1,0,0,0,0,").caps.isEmpty() && AfeWatch.Win.decode("3,1,0,0,0,0,x").miss == 0);
        String aw = T.text(SRC + "AfeWatch.java");
        String ha = T.text(SRC + "HealthActivity.java"), ea = T.text(SRC + "ExportAll.java");
        T.ok("SMOKE-1: the You screen's three ExportAll pref reads sit in a try; ExportAll reads them through pref() (\"\" on a wrong type)", ha.contains("try { eaLine = ExportAll.uiLine(this); eaU = ExportAll.lastUri(this); eaN = ExportAll.lastName(this); } catch (RuntimeException e) { }")
                && ea.contains("static String lastUri(Context c) { return pref(c, \"last_uri\"); }") && ea.contains("static String lastName(Context c) { return pref(c, \"last_name\"); }") && ea.contains("String l = pref(c, \"last_line\");") && ea.contains("catch (RuntimeException e) { return \"\"; } }"));
        T.ok("F1a: windowVerdict counts the window words (R18Codec.spo2Window) and no longer byte 82", aw.contains("if (r != null && R18Codec.spo2Window(r)) { words++;") && !aw.contains("int v = r[82] & 0xFF; run = v >= 70"));
    }
    /** PULLDROP (AUDIT-STABLE M4): a pull ends with its link; the stall check runs while disconnected. Source guards (the BLE callback has no pure core). */
    static void pulldrop() throws Exception {
        String ma = noWas(T.text(SRC + "MainActivity.java"));
        int d = ma.indexOf("logRaw(\"GATT_DISCONNECTED\");"), e = ma.indexOf("ecgEverRunThisConnection = false;", d);
        String disc = d > 0 && e > d ? ma.substring(d, e) : "";
        T.ok("DISCONNECTED ends a running pull (pullAckActive false, generation + 1, PULL_LINK_LOST, the usual pull end on the main thread)", disc.contains("if (pullAckActive) { pullAckActive = false; pullGeneration++; logRaw(\"PULL_LINK_LOST ") && disc.contains("mainH.post(() -> { try { recordPullOutcomeAndSummarize(); }"));
        T.ok("the stale ack loop stops on the generation check (unchanged)", ma.contains("if (!pullAckActive || myGeneration != pullGeneration) {"));
        int c = ma.indexOf("        if (!connected) {\n");
        T.ok("the day-log tick runs the stall check while disconnected", c > 0 && ma.indexOf("pullStallCheck147(now);", c) == c + "        if (!connected) {\n".length() + 12);
        String m = ma.substring(ma.indexOf("    private void pullStallCheck147(long now) {"), ma.indexOf("    // 0.147.0 PULLDROP end"));
        T.ok("pullStallCheck147 acts only with no link and a pull marked running; sends nothing", m.contains("if (!pullAckActive || gatt != null) return;") && !m.contains("send") && !m.contains("Puffin") && m.contains("recordPullOutcomeAndSummarize();"));
    }
    /** RSSI (AUDIT-STABLE S6): the RSSI log line only on a move over 5 dB, once a minute or a failed read; the 1-s read and the live HR frame lines unchanged. */
    static void rssi() throws Exception {
        int M = Integer.MIN_VALUE;
        T.ok("first line always; failed read always", MainActivity.rssiLogDue147(-60, 0, M, 0L, 1000L) && MainActivity.rssiLogDue147(-60, 133, -60, 1000L, 1500L));
        T.ok("same or within 5 dB inside a minute: no line", !MainActivity.rssiLogDue147(-60, 0, -60, 1000L, 2000L) && !MainActivity.rssiLogDue147(-65, 0, -60, 1000L, 2000L) && !MainActivity.rssiLogDue147(-55, 0, -60, 1000L, 60999L));
        T.ok("6 dB or more: a line; 60 s: a line", MainActivity.rssiLogDue147(-66, 0, -60, 1000L, 2000L) && MainActivity.rssiLogDue147(-54, 0, -60, 1000L, 2000L) && MainActivity.rssiLogDue147(-60, 0, -60, 1000L, 61000L));
        String ma = noWas(T.text(SRC + "MainActivity.java"));
        T.ok("the 1-s RSSI read is still re-armed every second; the line goes through rssiLogDue147", ma.contains("if (rssiLogDue147(rssi, status, lastRssiLogged147, lastRssiLogMs147, nowR)) { logRaw(\"RSSI value=\" + rssi + \" status=\" + status);") && ma.contains("                        gatt.readRemoteRssi();\n                    }\n                }, 1000);"));
    }
    /** FGS / CRASHLOG / E1 log (AUDIT-STABLE E1 risk, S3). */
    static void fgs() throws Exception {
        T.eq("next147: the last job ends -> stop", "stop", ExportService.next147(0, 0, true));
        T.eq("next147: E1 ends while the usual export runs -> the foreground to 4110", "usual", ExportService.next147(1, 0, true));
        T.eq("next147: the usual export ends while E1 runs -> the foreground to 4113", "all", ExportService.next147(0, 1, false));
        T.eq("next147: the usual export ends, another usual runs", "usual", ExportService.next147(1, 0, false));
        String es = noWas(T.text(SRC + "ExportService.java"));
        // FINAL RISK-1 (REVIEW-CODE-2) renewed on purpose (diff read): begin147 takes the start id; a refused foreground start gives its count back through end147 (was 'if (jobs147() == 0) stopSelf();')
        T.ok("ExportService: both paths count themselves and end through end147 (no bare stopForeground / stopSelf at their ends)", es.contains("begin147(false, startId);") && es.contains("begin147(true, startId);") && es.contains("end147(c, false);") && es.contains("end147(c, true);")
                && es.indexOf("stopForeground(true);") == es.lastIndexOf("stopForeground(true);") && !es.contains("if (jobs147() == 0) stopSelf"));
        T.ok("CrashLog.install at the lead-link receiver and each ExportService start", T.text(SRC + "LeadLinkReceiver.java").contains("        CrashLog.install(c);      // 0.147.0 CRASHLOG") && es.contains("        CrashLog.install(getApplicationContext());      // 0.147.0 CRASHLOG"));
        String ea = T.text(SRC + "ExportAll.java");
        T.ok("E1 done / failed lines go to the copy's app log too (logApp)", ea.contains("static void logApp(Context c, String s) { LeadLink.log(c, s); MainActivity.appLog(s); }") && ea.contains("logApp(c, \"EXPORT_ALL_SERVE_FAILED req=\" + req + \" why=\" + clean(String.valueOf(t)));") && ea.contains("try { logApp(c, \"EXPORT_ALL_FAILED why="));
    }
    static int hexLines(java.io.File dir, String day) throws Exception { java.io.File f = new java.io.File(dir, "unknown_frames_" + day + ".hex"); return f.isFile() ? java.nio.file.Files.readAllLines(f.toPath()).size() : 0; }

    /** PACKCAP (AUDIT-DATA S1): battery-pack frames (types 53-55) once per frame a day, cap 1,000 unique; type 54 named. */
    static void packcap() throws Exception {
        java.io.File dir = java.nio.file.Files.createTempDirectory("fixa_pack").toFile();
        try {
            FrameMonitor.captureTo(dir);
            long day1 = 1797000000000L + 3600000L; String d1 = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.UK).format(new java.util.Date(day1));
            for (int i = 0; i < 450; i++) {
                byte[] fr = new byte[28]; fr[0] = (byte) 0xAA; fr[1] = 1; fr[8] = 54; fr[9] = (byte) i; le(fr, 12, 1797000000L + i, 4);
                FrameMonitor.note(day1 + i * 10L, "fd4b0004", fr); FrameMonitor.note(day1 + i * 10L + 5L, "fd4b0005", fr.clone());      // the live frame and its pulled copy
            }
            T.eq("450 live frames + their 450 byte-identical pulled copies -> 450 stored (was 400, both counted)", 450, hexLines(dir, d1));
            for (int i = 450; i < 1200; i++) { byte[] fr = new byte[28]; fr[0] = (byte) 0xAA; fr[1] = 1; fr[8] = 54; fr[9] = (byte) i; le(fr, 12, 1797000000L + i, 4); FrameMonitor.note(day1 + 10000L + i, "fd4b0005", fr); }
            T.eq("the day cap: 1,000 unique frames", 1000, hexLines(dir, d1));
            T.eq("packToday147 = 1,000", 1000, FrameMonitor.packToday147());
            T.eq("FINAL NIT-3: the unique set stops at the cap (1,200 unique frames offered, 1,000 held)", 1000, FrameMonitor.packSeen147());
            long day2 = day1 + 86400000L; String d2 = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.UK).format(new java.util.Date(day2));
            byte[] again = new byte[28]; again[0] = (byte) 0xAA; again[1] = 1; again[8] = 54; le(again, 12, 1797000000L, 4);
            FrameMonitor.note(day2, "fd4b0004", again);
            T.eq("a new day: the same bytes are kept again (the set and the cap start again)", 1, hexLines(dir, d2));
            T.eq("FINAL NIT-3: the set was cleared with the day caps (1 frame today)", 1, FrameMonitor.packSeen147());
        } finally { FrameMonitor.captureTo(dir); for (java.io.File x : dir.listFiles()) x.delete(); dir.delete(); }
        T.eq("type 54 named the battery pack", "54 battery pack, 28 B", FrameMonitor.nameOf((54 << 24) | 28));
    }
    /** TEXTS (AUDIT-TEXT M3 / M6 / S6 / S7 / S15 / S18, AUDIT-DECODE S17) in FIX-A's files. */
    static void texts() throws Exception {
        String lb = noWas(T.text(SRC + "Labels.java")), ha = noWas(T.text(SRC + "HealthActivity.java")), ma = noWas(T.text(SRC + "MainActivity.java"));
        T.ok("Labels: the opcode probes no longer list 62 as a read; the in-reading probe is off since 0.146.1", !lb.contains("98, 62 x 132)") && lb.contains("Opcode 62 is no longer sent: it set off the sensor-chip fault 3 times out of 3.") && lb.contains("\"Off since 0.146.1: its 1-second reads were opcode 62, which set off the sensor-chip fault.\""));
        // MERGE (renewed on purpose): one verdict-time figure everywhere: Labels code 0 uses StrapVerdict.VERDICT_TIME (FIX-B T6), the same 40 s / last 30 s as FIX-A's M6 sentence
        T.ok("Labels: no verdict = StrapVerdict.VERDICT_TIME (about 40 s from first contact, the last 30 s unbroken)", Labels.strapCheck(0, 70, 0).equals("The strap's rhythm check did not finish: it needs " + StrapVerdict.VERDICT_TIME + ".")
                && StrapVerdict.VERDICT_TIME.startsWith("about 40 s from first contact, the last 30 s without a break in contact"));
        T.ok("HealthActivity: the opcode probe skips 62 (fault 3 / 3; no 0.146.1 text: Build1461Test UNTOUCHED), no '132 reads of 62 (AFE parameters'", !ha.contains("and 132 reads of 62 (AFE parameters: 6 channels x 22 settings)") && ha.contains("Opcode 62 (AFE parameters) is no longer sent: it set off the sensor-chip fault 3 times out of 3"));
        T.ok("HealthActivity: the next pull or reading checks the chip again; a reading of at least a minute; the probe62 file named after the old probe", ha.contains("the next pull or reading checks it again.") && ha.contains("2. Take an ECG reading of at least a minute (ECG tab, START ECG)") && ha.contains("(named after the old probe: no opcode 62 is sent; this read is GET 151)"));
        T.ok("MainActivity: the legacy note says the strap's own analysis", ma.contains("Strap verdict = the strap's own analysis") && !ma.contains("the band's own analysis (official mapping"));
    }
    /** EV112 (AUDIT-DECODE COULD C2): event 112 battery health rows (fixture = the decoded A boot values: 86.0 %, 196.0 mAh, 27 cycles, 4.472 / 2.677 V, 45.1 / 10.4 C, +141.14 / -125.98 mA). */
    static void ev112() {
        byte[] in = new byte[20]; in[0] = 1; le(in, 1, 860, 2); le(in, 3, 1960, 2); le(in, 5, 270, 2); le(in, 7, 4472, 2); le(in, 9, 2677, 2); le(in, 11, 451, 2); le(in, 13, 104, 2); le(in, 15, 14114, 2); le(in, 17, -12598 & 0xFFFF, 2);
        List<String[]> r = StrapData.ev112Rows(in, 1797667880L, 1797670000L, 1960);
        T.ok("event 112 rows: health 86.0 %, 196.0 mAh (= event 63's K), 27.0 cycles, 2.677 to 4.472 V, 10.4 to 45.1 C, -125.98 to +141.14 mA",
                "86.0 %".equals(find(r, "Battery health")[2]) && "196.0 mAh".equals(find(r, "Full capacity")[2]) && find(r, "Full capacity")[3].contains("the same as event 63's K (1960)") && "27.0".equals(find(r, "Charge cycles")[2])
                && "2.677 to 4.472 V".equals(find(r, "Cell voltage seen")[2]) && "10.4 to 45.1 C".equals(find(r, "Cell temperature seen")[2]) && "-125.98 to +141.14 mA".equals(find(r, "Current seen")[2]));
        T.ok("event 112: another K is named; a short or other body gives no rows", find(StrapData.ev112Rows(in, 1L, 2L, 1970), "Full capacity")[3].contains("event 63's K is 1970") && StrapData.ev112Rows(new byte[10], 1L, 2L, 0).isEmpty() && StrapData.ev112Rows(new byte[20], 1L, 2L, 0).isEmpty());
    }
    /** RISK-6 (REVIEW-CODE): a short / false flag gives its readings back. */
    static void risk6() throws Exception {
        // FINAL BUG-1 (REVIEW-CODE-2) renewed on purpose (diff read): 2,700 s and 'at most' (was "cleared under 2,400 s after the onset": shortFlag(1000, 3399) && !shortFlag(1000, 3400))
        T.ok("shortFlag: cleared at most 2,700 s (2 x 1,200 + 300) after the onset", AfeWatch.shortFlag(1000L, 3700L) && !AfeWatch.shortFlag(1000L, 3701L) && !AfeWatch.shortFlag(0L, 5L) && AfeWatch.SHORT_FLAG_S == 2700L && AfeWatch.SHORT_FLAG_S == AfeWatch.WIN_GAP_MAX_S);
        java.util.Map<Long, java.util.Map<String, String>> notes = new java.util.HashMap<Long, java.util.Map<String, String>>();
        java.util.Map<String, String> a = new java.util.HashMap<String, String>(); a.put("afe_health", "AFE_NOT_APPLYING source=afe_watch since=1000"); notes.put(1500L, a);
        java.util.Map<String, String> b = new java.util.HashMap<String, String>(); b.put("afe_health", "AFE_NOT_APPLYING reason=console boot=3"); notes.put(1600L, b);
        java.util.Map<String, String> d = new java.util.HashMap<String, String>(); d.put("afe_health", "AFE_NOT_APPLYING source=afe_watch since=1000"); notes.put(900L, d);
        T.eq("toUntag: only afe_watch's own tags from the onset on (the console check's note stays)", "[1500]", AfeWatch.toUntag(notes, 1000L, 2000L).toString());
        Baseline.Reading r = new Baseline.Reading(); r.afe = AfeWatch.UNTAG_PREFIX + " since=1000 cleared=2000";
        T.ok("the untag note is not a sensor-chip fault for Baseline", !r.afeFault() || Baseline.inAfeWindow(r.copy, r.ts));
        T.ok("MainActivity untags after a short clear (afeUntag147)", noWas(T.text(SRC + "MainActivity.java")).contains("if (o.cleared && !st.flagged && AfeWatch.shortFlag(") && T.text(SRC + "MainActivity.java").contains("private void afeUntag147(Context c, long flagTs, long clearedTs) {"));
        AfeWatch.State st = new AfeWatch.State(); st.flagged = true; st.flagTs = 500L; AfeWatch.Win w = new AfeWatch.Win(); AfeWatch.Out o = new AfeWatch.Out();
        java.util.List<Long> wr = new java.util.ArrayList<Long>(); wr.add(400L); java.util.List<Long> s4 = new java.util.ArrayList<Long>(); s4.add(402L);
        AfeWatch.wristStep(st, w, wr, s4, new java.util.ArrayList<long[]>(), 1000L, 1L, 0L, o);
        T.ok("BUG-2 for the wrist path: a healthy wrist event before the onset does not clear", st.flagged && !o.cleared);
    }
    /** E1 review fixes (REVIEW-FREEZE F1 / F2 / F3, REVIEW-CODE BUG-1, RISK-1 / 2 / 5 / 8, NIT-8 / 9 / 10 / 11). */
    static void e1review() throws Exception {
        T.ok("windowOk: both set, t1 after t0, at most 7 days + 1 h (a 0 window = since 1970 is refused)", ExportAll.windowOk(1000L, 1000L + 86400L) && !ExportAll.windowOk(0L, 5000L) && !ExportAll.windowOk(5000L, 5000L) && !ExportAll.windowOk(1000L, 1000L + 7L * 86400L + 3601L) && ExportAll.windowOk(1000L, 1000L + 7L * 86400L + 3600L));
        T.ok("serviceWhy names the battery setting of that copy (and survives clean())", ExportAll.clean(ExportAll.serviceWhy("C")).equals("no_service: set MG Heart C Battery to Unrestricted"));
        T.ok("fits: a part fits only when the reserve stays free; unknown free space = go on", ExportAll.fits(-1L, 1L << 40) && ExportAll.fits(KeepRules.RESERVE + 100L, 100L) && !ExportAll.fits(KeepRules.RESERVE + 100L, 101L));
        T.ok("partFolder: copy B / C keep their part zips in their own Download folder", "Download/MGexportB/".equals(ExportAll.partFolder("B")) && "Download/MGexportC/".equals(ExportAll.partFolder("C")));
        T.ok("running(): false when no export of everything runs", !ExportAll.running());
        String ea = T.text(SRC + "ExportAll.java"); int put = ea.indexOf("synchronized (REPLIES) { REPLIES.put(l, r); }"), send = ea.indexOf("c.sendBroadcast(it, LeadLink.PERM); LeadLink.log(c, \"EXPORT_ALL_SENT");
        T.ok("RISK-1: A's reply entry is put before the request goes out", put > 0 && send > put);
        T.ok("F1 / NIT-9: runA and serve forget the URI before publishing (Uri done = out; out = null;)", ea.indexOf("Uri done = out; out = null;") > 0 && ea.indexOf("Uri done = out; out = null;") != ea.lastIndexOf("Uri done = out; out = null;") && ea.contains("sp.edit().remove(\"pending_uri\").commit();\n            publish(c, done);"));
        T.ok("F2 / RISK-2: packed entries are checked and folder files opened before the entry header", ea.indexOf("if (it.packed != null && !checked) ArchiveRead.copy(it.packed, new NullOut());") < ea.indexOf("z.putNextEntry(new ZipEntry(path)); open = true;") && ea.indexOf("if (it.packed == null) fin = new FileInputStream(it.file);") < ea.indexOf("z.putNextEntry(new ZipEntry(path)); open = true;"));
        // FINAL NIT-1 (REVIEW-CODE-2) renewed on purpose (diff read): the 'partial' row names the open entry at[0] (was "ix.left(at, \"partial: transfer broken\");")
        T.ok("RISK-8 / F3 / RISK-5 / NIT-8 / NIT-11 in runA / transfer / the screen line", ea.contains("copies.append(fits(fr, r.bytes) ? transfer(c, z, l, r, ix) :") && ea.contains("; its part zip stays in copy ") && ea.contains("set MG Heart \").append(l).append(\" > Battery > Unrestricted, then export again.")
                && ea.contains("ix.left(at[0], \"partial: transfer broken\");") && ea.contains("\"MG_everything_\" + new java.text.SimpleDateFormat(\"yyyyMMdd_HHmmss\"") && ea.contains("copies B and C also keep their own part zips in Download/MGexportB and Download/MGexportC"));
        String es = noWas(T.text(SRC + "ExportService.java"));
        // FINAL RISK-1 renewed on purpose (diff read): begin147(true, startId) (was begin147(true))
        T.ok("BUG-1: the job counts are static; a second export of everything (or one during a usual export) is refused after the foreground start and ends through end147", es.contains("private static int usualJobs147, allJobs147;") && es.contains("if (a && (ExportAll.running() || ExportJob.snapshot().running)) {") && es.indexOf("begin147(true, startId);") < es.indexOf("if (a && (ExportAll.running() || ExportJob.snapshot().running)) {"));
        T.ok("BUG-1: the button refuses while an export runs", T.text(SRC + "HealthActivity.java").contains("if (ExportAll.running() || ExportJob.snapshot().running) { android.widget.Toast.makeText(this, ExportAll.running() ?"));
    }
    /** H1FIX (REVIEW-FREEZE F6, REVIEW-CODE NIT-16). */
    static void h1fix() throws Exception {
        T.ok("the size rule: on for the STOP fetch and the ensure fetch (recording ended), off for the mid-recording fetch", H10Rec.sizeRule147(H10Rec.PH_STOP) && H10Rec.sizeRule147(H10Rec.PH_ENSURE) && !H10Rec.sizeRule147(H10Rec.PH_MID));
        String h = T.text(SRC + "H10Rec.java");
        T.ok("tooLong147 goes through sizeRule147; both listing starts clear the listed sizes", h.contains("private boolean tooLong147() { long s = listed147(); return sizeRule147(phase) && ") && h.contains("found.clear(); foundAt = 0; size147.clear(); state = BUSY; advance(now); }") && h.contains("                size147.clear();      // 0.147.0 H1FIX"));
    }
    /** RISK-7 (REVIEW-CODE): the re-learn exists (DecodeCheckTest S9 cases); the learnt K is put beside event 112's full capacity. */
    static void k112() throws Exception {
        byte[] in = new byte[20]; in[0] = 1; le(in, 3, 1960, 2);
        T.eq("k112: the same", " event 112 full capacity 1960 (the same)", DecodeCheck.k112(1960, in));
        T.eq("k112: differs", " event 112 full capacity 1960 (differs)", DecodeCheck.k112(1970, in));
        T.ok("k112: nothing without a learnt K or a usable event 112", DecodeCheck.k112(0, in).isEmpty() && DecodeCheck.k112(1960, new byte[3]).isEmpty() && DecodeCheck.k112(1960, new byte[20]).isEmpty());
        DecodeCheck.K63 k = DecodeCheck.K63.decode("1960"); java.util.List<DecodeCheck.Ev> ev = new java.util.ArrayList<DecodeCheck.Ev>(); String[] ln = new String[1];
        for (int i = 0; i < 12; i++) { int p = 600 + 3 * i, u = p * 1950 / 1000; byte[] e3 = new byte[14]; le(e3, 1, p, 4); byte[] e63 = new byte[12]; e63[0] = 3; le(e63, 9, u, 2); ev.add(new DecodeCheck.Ev(3, 1797600000L + 720L * i, e3)); ev.add(new DecodeCheck.Ev(63, 1797600000L + 720L * i, e63)); }
        java.util.List<DecodeCheck.Result> rs = DecodeCheck.run(null, ev, k, ln);
        T.ok("RISK-7: K 1960 then 12 pairs of K 1950 -> re-learnt 1950 (DECODE_K_CHANGED), the misses before it bad", k.k == 1950 && ln[0] != null && ln[0].startsWith("DECODE_K_CHANGED K 1960 -> 1950") && nb(rs, "ev63_u9").startsWith("12/"));
        T.ok("MainActivity adds the event 112 comparison to the learnt / changed line", T.text(SRC + "MainActivity.java").contains("learnt[0] += DecodeCheck.k112(k63.k, e112.in);"));
    }
}
