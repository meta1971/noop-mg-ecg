package com.noop.mgecg;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// FILE VERSION 0.104.0 (1 Dec 2026): one copy's result of one lead run (its clean R apex times on its own strap clock and its median beat AS RECORDED), sent to the home copy, where SixLead joins two or three of them.
// 0.104.0 (review fixes): fromBytes also refuses a NaN or infinite uvPerCount, hr, noiseUv or leadOnShare.
// Pure Java 8, no Android classes (tested off the phone). Wire format (DataOutputStream, big endian): "MGLP", int version, UTF run, UTF letter, UTF role, long triAt, long startMs, double strapStart, double uvPerCount, int fs,
// int nBeats, nBeats doubles, int nAvg, nAvg floats, int pre, int rSign, double hr, int cleanBeats, double noiseUv, double leadOnShare. Nothing may follow.
public final class LeadPacket {
    public int version = 1;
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

    public static final int MAX_BEATS = 20000, MAX_SAMPLES = 4096;
    private static final int MAGIC = 0x4D474C50;   // "MGLP"
    private static final int MAX_TEXT = 300;       // characters per string (writeUTF allows 65535 bytes; a role is under 100)

    /** Never throws. Arrays longer than the caps are cut to the caps (fromBytes refuses anything longer), null strings and arrays are written empty. */
    public byte[] toBytes() {
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream(64 + 8 * len(beatS) + 4 * len(avgUv));
            DataOutputStream o = new DataOutputStream(bo);
            o.writeInt(MAGIC);
            o.writeInt(version);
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
            o.flush();
            return bo.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    /** null on any malformed, truncated, over-long or oversized input, and on any NaN or infinite number (strapStart, uvPerCount, hr, noiseUv, leadOnShare, a beat time, a sample); never throws. Only version 1 is accepted. */
    public static LeadPacket fromBytes(byte[] b) {
        if (b == null || b.length < 8) return null;
        if (b.length > 64 + 3 * (2 + 3 * MAX_TEXT) + 8 * MAX_BEATS + 4 * MAX_SAMPLES + 64) return null;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
            if (in.readInt() != MAGIC) return null;
            LeadPacket p = new LeadPacket();
            p.version = in.readInt();
            if (p.version != 1) return null;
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
            if (in.available() != 0) return null;
            return p;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Packets with the same key belong to one run. */
    public String key() { return run + "|" + triAt; }

    private static boolean finite(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }
    private static int len(double[] a) { return a == null ? 0 : a.length; }
    private static int len(float[] a) { return a == null ? 0 : a.length; }
    private static String text(String s) { return s == null ? "" : s.length() > MAX_TEXT ? s.substring(0, MAX_TEXT) : s; }
}
