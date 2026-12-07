package com.noop.mgecg;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

// FILE VERSION 0.119.0 (6 Dec 2026): two optional fields at the END of the version-2 extension block, written only when set (the hands-only runs L9 to L12; every other packet is byte for byte as 0.118.0):
// noiseBlk (int nBlk, then BLK floats a block: start s on the strap clock from strapStart, RMS uV of the residual (raw minus the median beat at each beat) in 0.5-5 Hz, in 8-25 Hz and in 48-52 Hz, lead-on share;
// NaN = not measured) and the floor trace of a strap with no lead (run L10 B / C: int trFs, int trSec, trSec floats = strap time of each second from strapStart, int zLen, zLen bytes = trSec x trFs samples of the
// 0.67-40 Hz trace in 0.5 uV steps, int16 deltas mod 2^16, -32768 = no sample, deflated). A 0.108.0 to 0.118.0 reader skips them (it stops reading the block after the windows); this reader accepts a block without them.
// The extension block is no longer left after the windows when there are none (wn = 0): the new fields may follow.
// FILE VERSION 0.108.0 (2 Dec 2026): wire version 2 = the version-1 body unchanged, then int extLen and an extension block of extLen bytes: int nAmp, nAmp floats (rAmpUv, the R amplitude of every clean beat, parallel
// to beatS), int winN, int winPre, int winLen, int zLen, zLen bytes (winZ: the windows of the first winN clean beats, int16 microvolts, each window delta-coded, the whole block deflated). A reader takes the fields it
// knows from the block and skips the rest, so a later version can append fields inside it. toBytes writes version 1 (byte for byte as 0.104.0) when neither new field is set. An older copy (0.104.0 to 0.107.0)
// refuses a version-2 packet cleanly (fromBytes returns null; its LeadLink logs LEAD_PACKET_RX_REFUSED); this copy reads versions 1 and 2. All three copies must run 0.108.0 for the new fields to travel.
// FILE VERSION 0.104.0 (1 Dec 2026): one copy's result of one lead run (its clean R apex times on its own strap clock and its median beat AS RECORDED), sent to the home copy, where SixLead joins two or three of them.
// 0.104.0 (review fixes): fromBytes also refuses a NaN or infinite uvPerCount, hr, noiseUv or leadOnShare.
// Pure Java 8, no Android classes (tested off the phone). Wire format (DataOutputStream, big endian): "MGLP", int version, UTF run, UTF letter, UTF role, long triAt, long startMs, double strapStart, double uvPerCount, int fs,
// int nBeats, nBeats doubles, int nAvg, nAvg floats, int pre, int rSign, double hr, int cleanBeats, double noiseUv, double leadOnShare. Nothing may follow.
public final class LeadPacket {
    public int version = 1;   // as read by fromBytes; toBytes writes 1 or 2 by content (0.108.0)
    public String run;        // TriGo run code: L1..L6, L6V1..L6V6, LT (twin), LS (swap) ...
    public String letter;     // "A", "B", "C" (the copy)
    public String role;       // TriGo.role(run, letter) text, starts with the lead name: "I", "II", "III", "minus III", "minus I", "V minus LA"
    public long triAt;        // phone ms of the shared TRI-GO start time (the run id shared by all copies); 0 if started alone
    public long startMs;      // phone ms when this copy's reading started
    public double strapStart; // strap unix seconds (with fraction) of the first sample
    public double uvPerCount;
    public int fs = 500;
    public double[] beatS;    // R apex times, seconds from strapStart, clean beats only
    public float[] avgUv;     // median beat in microvolts AS RECORDED (not flipped), fs Hz, PRE samples before the apex
    public int pre = 200;     // samples before the apex in avgUv (length 576 = 200 + 376)
    public int rSign;         // +1 if the R apex is positive as recorded, -1 if negative
    public double hr; public int cleanBeats; public double noiseUv; public double leadOnShare;
    // 0.108.0 (version 2, optional: null / 0 in a version-1 packet)
    public float[] rAmpUv;    // R amplitude of each clean beat AS RECORDED (signed, uV, from the beat's own baseline), parallel to beatS; its spread (IQR / median) shows how steady the contact was
    public int winN, winPre, winLen; public byte[] winZ;   // the windows of the first winN clean beats (the same order as beatS), winPre samples before the apex, winLen samples each, encoded by setWindows
    // 0.119.0 (optional, at the end of the extension block, only when set)
    public float[] noiseBlk;  // BLK floats per block of BLOCK_S seconds: start s (strap clock, from strapStart), 0.5-5 Hz, 8-25 Hz, 48-52 Hz RMS uV of the residual, lead-on share
    public int trFs; public float[] trSecT; public byte[] trZ;   // the floor trace (a strap with no lead): trFs samples a second, the strap time of each second (s from strapStart, NaN = missing), encoded by setTrace
    public static final int BLK = 5, MAX_BLK = 400, MAX_TR_SEC = 600, TR_Z_MAX = 200000;
    public static final double TR_STEP_UV = 0.5;

    public static final int MAX_BEATS = 20000, MAX_SAMPLES = 4096;
    public static final int MAX_WIN = 2000, MAX_EXT = 262144, WIN_CLAMP_UV = 16000;      // 0.108.0
    private static final int MAGIC = 0x4D474C50;   // "MGLP"
    private static final int MAX_TEXT = 300;       // characters per string (writeUTF allows 65535 bytes; a role is under 100)

    /** Never throws. Arrays longer than the caps are cut to the caps (fromBytes refuses anything longer), null strings and arrays are written empty. */
    public byte[] toBytes() {
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream(64 + 8 * len(beatS) + 4 * len(avgUv));
            DataOutputStream o = new DataOutputStream(bo);
            o.writeInt(MAGIC);
            o.writeInt(hasExt() ? 2 : 1);      // 0.108.0: the wire version follows the content (version 1 when no new field is set)
            o.writeUTF(text(run)); o.writeUTF(text(letter)); o.writeUTF(text(role));
            o.writeLong(triAt); o.writeLong(startMs);
            o.writeDouble(strapStart); o.writeDouble(uvPerCount);
            o.writeInt(fs);
            int nb = Math.min(len(beatS), MAX_BEATS);
            o.writeInt(nb);
            for (int i = 0; i < nb; i++) o.writeDouble(beatS[i]);
            int na = Math.min(len(avgUv), MAX_SAMPLES);
            o.writeInt(na);
            for (int i = 0; i < na; i++) o.writeFloat(avgUv[i]);
            o.writeInt(pre); o.writeInt(rSign);
            o.writeDouble(hr); o.writeInt(cleanBeats); o.writeDouble(noiseUv); o.writeDouble(leadOnShare);
            if (hasExt()) {      // 0.108.0: version 2, the extension block
                byte[] ext = ext(nb);
                if (ext.length > MAX_EXT) return new byte[0];
                o.writeInt(ext.length); o.write(ext);
            }
            o.flush();
            return bo.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    /** null on any malformed, truncated, over-long or oversized input, and on any NaN or infinite number (strapStart, uvPerCount, hr, noiseUv, leadOnShare, a beat time, a sample, an R amplitude); never throws.
     *  0.108.0: versions 1 and 2..LAST_READ are accepted (a version above 2 is read as 2: the fields this copy knows, the rest of the extension block skipped). */
    public static LeadPacket fromBytes(byte[] b) {
        if (b == null || b.length < 8) return null;
        if (b.length > 64 + 3 * (2 + 3 * MAX_TEXT) + 8 * MAX_BEATS + 4 * MAX_SAMPLES + 64 + 4 + MAX_EXT) return null;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
            if (in.readInt() != MAGIC) return null;
            LeadPacket p = new LeadPacket();
            p.version = in.readInt();
            if (p.version < 1 || p.version > LAST_READ) return null;
            p.run = in.readUTF(); p.letter = in.readUTF(); p.role = in.readUTF();
            if (p.run.length() > MAX_TEXT || p.letter.length() > MAX_TEXT || p.role.length() > MAX_TEXT) return null;
            p.triAt = in.readLong(); p.startMs = in.readLong();
            p.strapStart = in.readDouble(); p.uvPerCount = in.readDouble();
            p.fs = in.readInt();
            if (p.fs <= 0 || p.fs > 100000) return null;
            int nb = in.readInt();
            if (nb < 0 || nb > MAX_BEATS || (long) nb * 8L > in.available()) return null;
            p.beatS = new double[nb];
            for (int i = 0; i < nb; i++) { double v = in.readDouble(); if (Double.isNaN(v) || Double.isInfinite(v)) return null; p.beatS[i] = v; }
            int na = in.readInt();
            if (na < 0 || na > MAX_SAMPLES || (long) na * 4L > in.available()) return null;
            p.avgUv = new float[na];
            for (int i = 0; i < na; i++) { float v = in.readFloat(); if (Float.isNaN(v) || Float.isInfinite(v)) return null; p.avgUv[i] = v; }
            p.pre = in.readInt();
            if (p.pre < 0 || p.pre > MAX_SAMPLES) return null;
            p.rSign = in.readInt();
            if (p.rSign < -1 || p.rSign > 1) return null;
            p.hr = in.readDouble(); p.cleanBeats = in.readInt(); p.noiseUv = in.readDouble(); p.leadOnShare = in.readDouble();
            if (!finite(p.strapStart) || !finite(p.uvPerCount) || !finite(p.hr) || !finite(p.noiseUv) || !finite(p.leadOnShare)) return null;      // review fix: no NaN or infinite number reaches the join or the card
            if (p.version >= 2) {      // 0.108.0: the extension block
                int el = in.readInt();
                if (el < 0 || el > MAX_EXT || el > in.available()) return null;
                byte[] ext = new byte[el]; in.readFully(ext);
                if (!readExt(p, ext, nb)) return null;
            }
            if (in.available() != 0) return null;
            return p;
        } catch (Throwable t) {
            return null;
        }
    }

    /** The highest wire version this copy reads (a later one is read as version 2, see fromBytes). */
    static final int LAST_READ = 99;

    // ------------------------------------------------------------------ 0.108.0: the extension block
    /** True when a version-2 field is set (toBytes then writes version 2). */
    boolean hasExt() { return rAmpUv != null || (winN > 0 && winZ != null) || hasHand(); }
    /** 0.119.0: true when a noise block list or a floor trace is set (they are written after the windows). */
    boolean hasHand() { return (noiseBlk != null && noiseBlk.length >= BLK) || hasTrace(); }
    private boolean hasTrace() { return trFs > 0 && trFs <= 500 && trSecT != null && trSecT.length > 0 && trSecT.length <= MAX_TR_SEC && trZ != null && trZ.length > 0; }

    private byte[] ext(int nb) throws java.io.IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream(64 + 4 * Math.min(nb, len(rAmpUv)) + (winZ == null ? 0 : winZ.length));
        DataOutputStream o = new DataOutputStream(bo);
        int na = rAmpUv == null ? 0 : Math.min(rAmpUv.length, nb);
        if (rAmpUv != null && rAmpUv.length != len(beatS)) na = 0;      // only an array parallel to the beat times travels
        o.writeInt(na);
        for (int i = 0; i < na; i++) o.writeFloat(rAmpUv[i]);
        boolean win = winN > 0 && winZ != null && winN <= nb && winN <= MAX_WIN && winLen > 0 && winLen <= MAX_SAMPLES && winPre >= 0 && winPre < winLen;
        o.writeInt(win ? winN : 0); o.writeInt(win ? winPre : 0); o.writeInt(win ? winLen : 0); o.writeInt(win ? winZ.length : 0);
        if (win) o.write(winZ);
        if (hasHand()) {      // 0.119.0: only when set, so every other packet keeps its 0.118.0 bytes
            int nk = noiseBlk == null ? 0 : Math.min(noiseBlk.length / BLK, MAX_BLK);
            o.writeInt(nk);
            for (int i = 0; i < nk * BLK; i++) o.writeFloat(noiseBlk[i]);
            boolean tr = hasTrace();
            o.writeInt(tr ? trFs : 0); o.writeInt(tr ? trSecT.length : 0);
            if (tr) for (float v : trSecT) o.writeFloat(v);
            o.writeInt(tr ? trZ.length : 0);
            if (tr) o.write(trZ);
        }
        o.flush();
        return bo.toByteArray();
    }

    /** Reads the fields this copy knows from an extension block; trailing bytes (fields of a later version) are skipped. False when what it knows is malformed. */
    private static boolean readExt(LeadPacket p, byte[] ext, int nb) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(ext));
            int na = in.readInt();
            if (na < 0 || (na != 0 && na != nb) || (long) na * 4L > in.available()) return false;
            if (na > 0) { p.rAmpUv = new float[na]; for (int i = 0; i < na; i++) { float v = in.readFloat(); if (Float.isNaN(v) || Float.isInfinite(v)) return false; p.rAmpUv[i] = v; } }
            int wn = in.readInt(), wp = in.readInt(), wl = in.readInt(), zl = in.readInt();
            if (wn == 0) { if (zl != 0) return false; }
            else {
                if (wn < 0 || wn > nb || wn > MAX_WIN || wl <= 0 || wl > MAX_SAMPLES || wp < 0 || wp >= wl || zl <= 0 || zl > in.available()) return false;
                byte[] z = new byte[zl]; in.readFully(z);
                if (inflate(z, wn, wl) == null) return false;      // checked here, decoded again when needed (windows())
                p.winN = wn; p.winPre = wp; p.winLen = wl; p.winZ = z;
            }
            if (in.available() >= 4) return readHand(p, in);      // 0.119.0: the noise blocks and the floor trace; a block that ends after the windows (0.108.0 to 0.118.0) has none
            return true;
        } catch (Throwable t) { return false; }
    }

    /** 0.119.0: the noise blocks and the floor trace after the windows; trailing bytes (a later version) are skipped. False when what it knows is malformed. */
    private static boolean readHand(LeadPacket p, DataInputStream in) throws java.io.IOException {
        int nb = in.readInt();
        if (nb < 0 || nb > MAX_BLK || (long) nb * BLK * 4L > in.available()) return false;
        if (nb > 0) { p.noiseBlk = new float[nb * BLK]; for (int i = 0; i < p.noiseBlk.length; i++) { float v = in.readFloat(); if (Float.isInfinite(v)) return false; p.noiseBlk[i] = v; } }
        if (in.available() < 12) return false;
        int fs = in.readInt(), ns = in.readInt();
        if (fs == 0 && ns == 0) { int z0 = in.readInt(); return z0 == 0; }
        if (fs <= 0 || fs > 500 || ns <= 0 || ns > MAX_TR_SEC || (long) ns * 4L > in.available()) return false;
        float[] st = new float[ns]; for (int i = 0; i < ns; i++) { float v = in.readFloat(); if (Float.isInfinite(v)) return false; st[i] = v; }
        int zl = in.readInt();
        if (zl <= 0 || zl > TR_Z_MAX || zl > in.available()) return false;
        byte[] z = new byte[zl]; in.readFully(z);
        if (inflate(z, ns, fs) == null) return false;
        p.trFs = fs; p.trSecT = st; p.trZ = z;
        return true;
    }

    // ------------------------------------------------------------------ 0.119.0: the floor trace
    /** Stores a trace of whole seconds (x.length = secT.length x fs samples, uV, NaN = no sample): 0.5 uV steps clamped to +-16383 uV, int16 deltas mod 2^16, -32768 = no sample, deflated. When the block is larger
     *  than TR_Z_MAX the later seconds are left out (halved) until it fits. Returns the seconds stored (0: none). */
    public int setTrace(double[] x, float[] secT, int fs) {
        trFs = 0; trSecT = null; trZ = null;
        if (x == null || secT == null || fs <= 0 || fs > 500 || secT.length == 0) return 0;
        int ns = Math.min(Math.min(secT.length, x.length / fs), MAX_TR_SEC);
        while (ns > 0) {
            byte[] raw = new byte[ns * fs * 2]; int last = 0;
            for (int i = 0, q = 0; i < ns * fs; i++) {
                double v = x[i]; int s = Double.isNaN(v) || Double.isInfinite(v) ? -32768 : (int) Math.round(Math.max(-32767.0, Math.min(32767.0, v / TR_STEP_UV)));
                int d = (s - last) & 0xFFFF; last = s;
                raw[q++] = (byte) (d >> 8); raw[q++] = (byte) d;
            }
            Deflater df = new Deflater(Deflater.BEST_COMPRESSION);
            try {
                df.setInput(raw); df.finish();
                ByteArrayOutputStream bo = new ByteArrayOutputStream(raw.length / 2 + 64); byte[] buf = new byte[8192];
                while (!df.finished()) { int k = df.deflate(buf); bo.write(buf, 0, k); if (bo.size() > TR_Z_MAX) break; }
                if (df.finished() && bo.size() <= TR_Z_MAX) { trFs = fs; trSecT = java.util.Arrays.copyOf(secT, ns); trZ = bo.toByteArray(); return ns; }
            } finally { df.end(); }
            ns = ns / 2;
        }
        return 0;
    }

    /** The stored trace in uV (trSecT.length x trFs samples, NaN = no sample), or null. */
    public float[] trace() {
        if (!hasTrace()) return null;
        short[] s = inflate(trZ, trSecT.length, trFs);
        if (s == null) return null;
        float[] out = new float[s.length]; int last = 0;
        for (int i = 0; i < s.length; i++) { int v = (short) (last + s[i]); last = v; out[i] = v == -32768 ? Float.NaN : (float) (v * TR_STEP_UV); }
        return out;
    }

    /** Stores the beat windows (each winLen samples, pre samples before the apex, uV; the first ones of beatS, in its order): clamped to +-WIN_CLAMP_UV, rounded to 1 uV, delta-coded per window, deflated.
     *  When the block is larger than maxZ bytes, the later windows are left out (winN shrinks) until it fits. Returns winN (0: none stored). */
    public int setWindows(java.util.List<double[]> w, int pre, int maxZ) {
        winN = 0; winPre = 0; winLen = 0; winZ = null;
        if (w == null || w.isEmpty() || w.get(0) == null) return 0;
        int l = w.get(0).length, n = Math.min(Math.min(w.size(), MAX_WIN), len(beatS));
        if (l <= 0 || l > MAX_SAMPLES || pre < 0 || pre >= l) return 0;
        for (int g = 0; g < n; g++) if (w.get(g) == null || w.get(g).length != l) return 0;
        while (n > 0) {
            byte[] raw = new byte[n * l * 2];
            for (int g = 0, q = 0; g < n; g++) {
                double[] x = w.get(g); int last = 0;
                for (int j = 0; j < l; j++) {
                    double v = x[j]; int s = Double.isNaN(v) ? 0 : (int) Math.round(Math.max(-WIN_CLAMP_UV, Math.min(WIN_CLAMP_UV, v)));
                    int d = j == 0 ? s : s - last; last = s;
                    raw[q++] = (byte) (d >> 8); raw[q++] = (byte) d;
                }
            }
            Deflater df = new Deflater(Deflater.BEST_COMPRESSION);
            try {
                df.setInput(raw); df.finish();
                ByteArrayOutputStream bo = new ByteArrayOutputStream(raw.length / 3 + 64); byte[] buf = new byte[8192];
                while (!df.finished()) { int k = df.deflate(buf); bo.write(buf, 0, k); if (bo.size() > maxZ) break; }
                if (df.finished() && bo.size() <= maxZ) { winN = n; winPre = pre; winLen = l; winZ = bo.toByteArray(); return n; }
            } finally { df.end(); }
            n = n / 2;
        }
        return 0;
    }

    /** The stored beat windows in uV (winN rows of winLen samples), or null when there are none or they cannot be read. */
    public float[][] windows() {
        if (winN <= 0 || winZ == null) return null;
        short[] s = inflate(winZ, winN, winLen);
        if (s == null) return null;
        float[][] out = new float[winN][winLen];
        for (int g = 0, q = 0; g < winN; g++) { int v = 0; for (int j = 0; j < winLen; j++) { v = j == 0 ? s[q++] : v + s[q++]; out[g][j] = v; } }
        return out;
    }

    /** Exactly n * l shorts from a deflated block, or null (too short, too long, a dictionary, damaged). */
    private static short[] inflate(byte[] z, int n, int l) {
        long want = 2L * n * l;
        if (want <= 0 || want > 2L * MAX_WIN * MAX_SAMPLES) return null;
        Inflater inf = new Inflater();
        try {
            inf.setInput(z);
            byte[] out = new byte[(int) want + 1]; int got = 0;
            while (got < out.length) {
                int k = inf.inflate(out, got, out.length - got);
                if (k <= 0) break;      // finished, needs input (truncated) or a dictionary (refused)
                got += k;
            }
            if (got != want || !inf.finished() || inf.getRemaining() != 0) return null;
            short[] s = new short[n * l];
            for (int i = 0; i < s.length; i++) s[i] = (short) (((out[2 * i] & 0xFF) << 8) | (out[2 * i + 1] & 0xFF));
            return s;
        } catch (DataFormatException e) { return null; } catch (Throwable t) { return null; } finally { inf.end(); }
    }

    /** Packets with the same key belong to one run. */
    public String key() { return run + "|" + triAt; }

    private static boolean finite(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    private static int len(double[] a) { return a == null ? 0 : a.length; }
    private static int len(float[] a) { return a == null ? 0 : a.length; }
    private static String text(String s) { return s == null ? "" : s.length() > MAX_TEXT ? s.substring(0, MAX_TEXT) : s; }
}
