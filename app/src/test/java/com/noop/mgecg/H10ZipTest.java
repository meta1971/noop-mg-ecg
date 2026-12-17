package com.noop.mgecg;

// FILE VERSION 0.143.0 (16 Dec 2026, H10ZIP): NEW. Round trip of a lead-run bundle written the way LeadPull.bundle / h10Part write it after 0.143.0: one ZipOutputStream
// at Deflater.NO_COMPRESSION for every entry (no level switch), a ~3 MB 'pull' entry copied through a 64 KB buffer, then an ~830 KB CSV-like H10 slice written with
// ByteArrayOutputStream.writeTo in one large write, then the small H10/h10_run.txt and run_bundle.txt; every entry read back with ZipInputStream and ZipFile, byte for byte.
// LIMIT: this runs on the desktop JDK's zlib, not the phone's (Android 11), so it proves only that the stored-level path LeadPull now uses is a valid zip; the 16 Dec
// failure (deflate level switched mid-stream) was OBSERVED on the phone and its zlib cause is INFERRED, not reproduced here.

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class H10ZipTest {
    private H10ZipTest() {}

    public static void main(String[] a) throws Exception {
        T.suite("H10ZipTest");
        Random rnd = new Random(143L);
        byte[] pull = new byte[3 * 1024 * 1024]; rnd.nextBytes(pull);      // a pull zip: incompressible
        ByteArrayOutputStream slice = new ByteArrayOutputStream(850000);      // the H10 slice: phone_ms,h10_ns,uv rows, ~830 KB
        long t = 1797450000000L, ns = 599000000000000000L; int rows = 0;
        while (slice.size() < 830 * 1024) { String row = t + "," + ns + "," + (rnd.nextInt(4001) - 2000) + "\n"; slice.write(row.getBytes(StandardCharsets.UTF_8)); t += 8; ns += 7692307L; rows++; }
        byte[] runTxt = ("Polar H10 of one lead run\nrows: " + rows + "\n").getBytes(StandardCharsets.UTF_8), idx = "One lead run\n".getBytes(StandardCharsets.UTF_8);
        Map<String, byte[]> want = new LinkedHashMap<>();
        want.put("A/MG_pull_A.zip", pull); want.put("H10/h10_ecg_slice_1797450000000.csv", slice.toByteArray()); want.put("H10/h10_run.txt", runTxt); want.put("run_bundle.txt", idx);

        File f = File.createTempFile("h10zip", ".zip"); f.deleteOnExit();
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
            z.setLevel(Deflater.NO_COMPRESSION);      // as LeadPull.bundle: set once, before the pulls
            byte[] buf = new byte[65536];
            z.putNextEntry(new ZipEntry("A/MG_pull_A.zip"));
            for (int off = 0; off < pull.length; off += buf.length) { int r = Math.min(buf.length, pull.length - off); System.arraycopy(pull, off, buf, 0, r); z.write(buf, 0, r); }
            z.closeEntry();
            try {      // as LeadPull.h10Part after 0.143.0: no level switch
                z.putNextEntry(new ZipEntry("H10/h10_ecg_slice_1797450000000.csv")); slice.writeTo(z); z.closeEntry();
                z.putNextEntry(new ZipEntry("H10/h10_run.txt")); z.write(runTxt); z.closeEntry();
            } finally { z.setLevel(Deflater.NO_COMPRESSION); }
            z.putNextEntry(new ZipEntry("run_bundle.txt")); z.write(idx); z.closeEntry();
        }

        // ZipInputStream (the streaming reader: it needs each data-descriptor entry's deflate stream to end where it says)
        Map<String, byte[]> gotS = new LinkedHashMap<>();
        try (ZipInputStream zi = new ZipInputStream(new java.io.FileInputStream(f))) {
            ZipEntry e; while ((e = zi.getNextEntry()) != null) { gotS.put(e.getName(), readAll(zi)); T.eq(e.getName() + ": written as deflate (method 8), as LeadPull writes", ZipEntry.DEFLATED, e.getMethod()); }
        }
        T.eq("ZipInputStream: the four entries in order", Arrays.asList(want.keySet().toArray()), Arrays.asList(gotS.keySet().toArray()));
        for (Map.Entry<String, byte[]> w : want.entrySet()) T.ok("ZipInputStream: " + w.getKey() + " byte for byte (" + w.getValue().length + " bytes)", Arrays.equals(w.getValue(), gotS.get(w.getKey())));

        // ZipFile (the central directory: sizes and CRC as declared)
        try (ZipFile zf = new ZipFile(f)) {
            T.eq("ZipFile: four entries", 4, zf.size());
            for (Map.Entry<String, byte[]> w : want.entrySet()) {
                ZipEntry e = zf.getEntry(w.getKey());
                T.ok("ZipFile: " + w.getKey() + " present", e != null);
                if (e == null) continue;
                T.eq("ZipFile: " + w.getKey() + " declared size = its bytes", (long) w.getValue().length, e.getSize());
                T.ok("ZipFile: " + w.getKey() + " stored-level deflate is not smaller than the data (no compression)", e.getCompressedSize() >= e.getSize());
                byte[] got; try (InputStream in = zf.getInputStream(e)) { got = readAll(in); }
                T.ok("ZipFile: " + w.getKey() + " byte for byte", Arrays.equals(w.getValue(), got));
                java.util.zip.CRC32 c = new java.util.zip.CRC32(); c.update(w.getValue()); T.eq("ZipFile: " + w.getKey() + " CRC-32", c.getValue(), e.getCrc());
            }
            int n = 0; for (Enumeration<? extends ZipEntry> en = zf.entries(); en.hasMoreElements(); en.nextElement()) n++;
            T.eq("ZipFile: no extra entries", 4, n);
        }
        byte[] back = gotS.get("H10/h10_ecg_slice_1797450000000.csv");
        String csv = back == null ? "" : new String(back, StandardCharsets.UTF_8);
        T.ok("read back: the slice entry starts at its first row (not mid-row, as on 16 Dec)", csv.startsWith("1797450000000,599000000000000000,"));
        T.eq("read back: the slice entry holds every row", rows, csv.split("\n", -1).length - 1);
        System.exit(T.done());
    }

    static byte[] readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[65536]; int r;
        while ((r = in.read(b)) > 0) o.write(b, 0, r);
        return o.toByteArray();
    }
}
