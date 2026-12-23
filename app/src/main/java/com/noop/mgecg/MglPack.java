package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) NEW. Reads and checks a pack of public ECG recordings (assets/af200.mgpack). Pure Java, no Android, no network, writes nothing.

import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Reads and checks one .mgpack (a zip with exactly pack.json, index.csv, signals.i16). Anything unexpected = IOException with the reason; nothing is written. */
final class MglPack {
    static final long MAX_ZIP = 64L << 20, MAX_OUT = 256L << 20;
    static final class Rec { String id, label, refWord; int fs, n, offset; double gain, baseline, refHr = Double.NaN; }
    final List<Rec> recs = new ArrayList<>(); String json = "", sha8 = ""; private byte[] sig;

    static MglPack open(InputStream in, long size) throws IOException {
        if (size > MAX_ZIP) throw new IOException("the pack is larger than 64 MB");
        MglPack p = new MglPack(); Map<String, byte[]> m = new HashMap<>(); long total = 0; MessageDigest all = sha();
        try (ZipInputStream z = new ZipInputStream(new BufferedInputStream(in))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (!n.equals("pack.json") && !n.equals("index.csv") && !n.equals("signals.i16")) throw new IOException("unexpected file in the pack");
                if (m.containsKey(n)) throw new IOException("the same file twice in the pack");
                ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[65536];
                for (int k; (k = z.read(b)) > 0; ) { total += k; if (total > MAX_OUT) throw new IOException("the pack unpacks to more than 256 MB"); o.write(b, 0, k); }
                m.put(n, o.toByteArray());
            }
        } catch (IllegalArgumentException e) { throw new IOException("not a readable pack"); }
        if (m.size() != 3) throw new IOException("the pack is not complete");
        p.json = new String(m.get("pack.json"), "UTF-8"); p.sig = m.get("signals.i16");
        if (!p.json.contains("\"format\": 1,")) throw new IOException("a pack format this app does not know");
        for (String n : new String[] {"index.csv", "signals.i16"}) if (!p.json.contains("\"" + n + "\": \"" + hex(sha().digest(m.get(n))) + "\"")) throw new IOException("the pack is damaged (" + n + ")");
        all.update(m.get("index.csv")); all.update(p.sig); p.sha8 = hex(all.digest()).substring(0, 8);
        String[] l = new String(m.get("index.csv"), "UTF-8").split("\n"); long at = 0; Set<String> ids = new HashSet<>();
        try {
            for (int i = 1; i < l.length; i++) {
                String[] c = l[i].split(",", -1); if (c.length != 11) throw new IOException("line " + (i + 1) + " of the index is not complete");
                Rec r = new Rec(); r.id = c[0]; r.fs = Integer.parseInt(c[3]); r.n = Integer.parseInt(c[4]); r.gain = Double.parseDouble(c[5]); r.baseline = Double.parseDouble(c[6]); r.label = c[7]; r.offset = Integer.parseInt(c[8]); r.refWord = c[9];
                if (!c[10].isEmpty()) r.refHr = Double.parseDouble(c[10]);
                if (!r.id.matches("[A-Za-z0-9_]{1,16}") || !ids.add(r.id)) throw new IOException("a bad recording name in the index");
                if (r.fs < 50 || r.fs > 2000 || r.n < 10 * r.fs || r.n > 1200 * r.fs) throw new IOException("a recording of an unusable length or rate");
                if (!(Math.abs(r.gain) > 1e-6) || Double.isInfinite(r.gain) || Double.isNaN(r.baseline) || Double.isInfinite(r.baseline)) throw new IOException("a recording without a usable scale");
                if (r.offset != at) throw new IOException("the index does not match the signals"); at += 2L * r.n; p.recs.add(r);
            }
        } catch (NumberFormatException e) { throw new IOException("a number in the index cannot be read"); }
        if (at != p.sig.length || p.recs.isEmpty()) throw new IOException("the index does not match the signals");
        return p;
    }
    /** The recording in microvolts. */
    double[] uv(Rec r) { double[] x = new double[r.n]; for (int i = 0; i < r.n; i++) { int o = r.offset + 2 * i; x[i] = ((short) ((sig[o] & 0xFF) | (sig[o + 1] << 8)) - r.baseline) / r.gain * 1000.0; } return x; }
    /** The app's own pack: its size and SHA-256 are fixed in the build, then everything open() checks. */
    static MglPack openPinned(byte[] b, int size, String sha256) throws IOException {
        if (b == null || b.length != size || !sha256.equals(hex(sha().digest(b)))) throw new IOException("the pack in this app is damaged");
        return open(new ByteArrayInputStream(b), b.length);
    }
    /** A text field of pack.json, "" when it is not there. */
    String field(String name) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + java.util.regex.Pattern.quote(name) + "\": \"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }
    private static MessageDigest sha() throws IOException { try { return MessageDigest.getInstance("SHA-256"); } catch (Exception e) { throw new IOException(e.toString()); } }
    static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte v : b) s.append(String.format("%02x", v)); return s.toString(); }
}
