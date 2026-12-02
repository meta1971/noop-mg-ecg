package com.noop.mgecg;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

// FILE VERSION 0.105.0 (1 Dec 2026): NEW. The result of one copy's meter run (Scale lab, LabOne) as it travels to the other copies for the board "Straps A / B / C" (LabLink, LabShare).
// Numbers only: the copy letter, the time of the run, K with the corner it was worked out with and its block spread, S and P with their percent against the reference, the strap corner from the meter
// with its uncertainty, the ladder deviation and its span, the three box states and two flags. No strap serial, no address, no free text.
// Pure Java 8, no Android classes (tested off the phone). Wire format (DataOutputStream, big endian), ALWAYS 113 bytes: "MGLR", int version (1), byte letter ('A', 'B' or 'C'), long ts (phone ms of the run),
// int has (bit i set = number i is present), 11 doubles in the order of the H_ constants (a number that is not present is written 0.0), byte stGain, byte stCorner, byte stLadder (0 not measured, 1 with a caveat, 2 checked),
// byte flags (bit 0 volume was low, bit 1 a passed gate). Nothing may follow.
// fromBytes refuses: a wrong length, magic or version, a letter outside A-C, a time outside 2020..2100, unknown bits, a number that is NaN, infinite or outside its range, a missing number that is not 0.0, a state over 2.
public final class LabRecord {
    public static final int H_K = 0, H_FAPP = 1, H_SPREAD = 2, H_S = 3, H_P = 4, H_DS = 5, H_DP = 6, H_F2 = 7, H_F2U = 8, H_LAD = 9, H_SPAN = 10, N = 11;
    public static final int BYTES = 4 + 4 + 1 + 8 + 4 + 8 * N + 3 + 1;      // 113
    private static final int MAGIC = 0x4D474C52;   // "MGLR"
    private static final long TS_MIN = 1577836800000L, TS_MAX = 4102444800000L;      // 1 Jan 2020 .. 1 Jan 2100
    /** Allowed range of each number (inclusive): K uV per count, app corner Hz, spread %, S, P, dS %, dP %, meter corner Hz, its uncertainty % (999 = more than can be said), ladder %, span dB. */
    private static final double[] LO = { 0.0001, 0.001, 0, 0, 0, -100000, -100000, 0.0001, 0, 0, 0 };
    private static final double[] HI = { 10, 100, 100000, 1000, 1000, 100000, 100000, 100, 999, 100000, 200 };
    private static final String[] KEY = { "one_K", "one_fapp", "one_spread", "one_S", "one_P", "one_dS", "one_dP", "one_f2", "one_f2u", "one_lad", "one_span" };
    private static final int[] DEC = { 5, 3, 2, 4, 5, 2, 2, 4, 1, 2, 0 };

    public int version = 1;
    public String letter;                       // "A", "B" or "C": the copy that measured
    public long ts;                             // phone ms of the run
    public final double[] v = new double[N];    // NaN = not present
    public int stGain, stCorner, stLadder;      // 0, 1, 2
    public boolean volLow, gated;

    public LabRecord() { java.util.Arrays.fill(v, Double.NaN); }

    public static boolean letterOk(String l) { return l != null && l.length() == 1 && l.charAt(0) >= 'A' && l.charAt(0) <= 'C'; }
    private static boolean finite(double d) { return !Double.isNaN(d) && !Double.isInfinite(d); }
    private static int st(int s) { return s < 0 ? 0 : Math.min(s, 2); }

    /** What this record can hold and carry: a letter A-C, a time, states 0..2, every present number finite and inside its range. */
    public boolean valid() {
        if (version != 1 || !letterOk(letter) || ts < TS_MIN || ts > TS_MAX) return false;
        if (stGain < 0 || stGain > 2 || stCorner < 0 || stCorner > 2 || stLadder < 0 || stLadder > 2) return false;
        for (int i = 0; i < N; i++) if (!Double.isNaN(v[i]) && (!finite(v[i]) || v[i] < LO[i] || v[i] > HI[i])) return false;
        return true;
    }

    /** From the stored result line of a meter run (prefs labq_ONE). null when the line holds no meter run, or the letter is not A, B or C. A number outside its range is left out (not sent), never bent. */
    public static LabRecord fromLine(String letter, String line) {
        if (!letterOk(letter) || line == null || line.length() > 20000) return null;
        Map<String, String> m = new LinkedHashMap<>();
        for (String part : line.split(";")) { int q = part.indexOf('='); if (q > 0) m.put(part.substring(0, q), part.substring(q + 1)); }
        String s = m.get("one_st"); if (s == null) return null;
        LabRecord r = new LabRecord(); r.letter = letter;
        try { r.ts = Long.parseLong(m.get("ts").trim()); } catch (Throwable e) { return null; }
        String[] q = s.trim().split(" ");
        try { r.stGain = st(Integer.parseInt(q[0])); r.stCorner = st(Integer.parseInt(q[1])); r.stLadder = st(Integer.parseInt(q[2])); } catch (Throwable e) { return null; }
        for (int i = 0; i < N; i++) {
            double d; try { d = Double.parseDouble(m.get(KEY[i]).trim()); } catch (Throwable e) { d = Double.NaN; }
            if (i == H_F2U && d > 999) d = 999;
            r.v[i] = finite(d) && d >= LO[i] && d <= HI[i] ? d : Double.NaN;
        }
        r.volLow = "LOW".equals(m.get("one_vol")); String g = m.get("gated"); r.gated = "PASS".equals(g) || "CHECK".equals(g);
        return r.valid() ? r : null;
    }

    /** The record as a result line LabOne.board() reads. Built from the checked numbers only: nothing of a received text is passed on. */
    public String toLine() {
        StringBuilder sb = new StringBuilder("ts=" + ts + ";gated=" + (gated ? "PASS" : "NONE"));
        for (int i = 0; i < N; i++) if (!Double.isNaN(v[i])) sb.append(';').append(KEY[i]).append('=').append(String.format(Locale.US, "%." + DEC[i] + "f", v[i]));
        sb.append(";one_vol=").append(volLow ? "LOW" : "OK").append(";one_st=").append(stGain).append(' ').append(stCorner).append(' ').append(stLadder);
        return sb.toString();
    }

    /** Never throws; an empty array when the record is not valid. */
    public byte[] toBytes() {
        try {
            if (!valid()) return new byte[0];
            ByteArrayOutputStream bo = new ByteArrayOutputStream(BYTES); DataOutputStream o = new DataOutputStream(bo);
            o.writeInt(MAGIC); o.writeInt(version); o.writeByte(letter.charAt(0)); o.writeLong(ts);
            int has = 0; for (int i = 0; i < N; i++) if (!Double.isNaN(v[i])) has |= 1 << i;
            o.writeInt(has);
            for (int i = 0; i < N; i++) o.writeDouble(Double.isNaN(v[i]) ? 0.0 : v[i]);
            o.writeByte(stGain); o.writeByte(stCorner); o.writeByte(stLadder); o.writeByte((volLow ? 1 : 0) | (gated ? 2 : 0));
            o.flush(); return bo.toByteArray();
        } catch (Throwable e) { return new byte[0]; }
    }

    /** null on any input that is not exactly one valid record (see the head of this file); never throws. */
    public static LabRecord fromBytes(byte[] b) {
        if (b == null || b.length != BYTES) return null;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
            if (in.readInt() != MAGIC) return null;
            LabRecord r = new LabRecord(); r.version = in.readInt(); if (r.version != 1) return null;
            int l = in.readUnsignedByte(); if (l < 'A' || l > 'C') return null;
            r.letter = l == 'A' ? "A" : l == 'B' ? "B" : "C";
            r.ts = in.readLong(); int has = in.readInt(); if ((has & ~((1 << N) - 1)) != 0) return null;
            for (int i = 0; i < N; i++) {
                double d = in.readDouble(); boolean on = (has & (1 << i)) != 0;
                if (!finite(d)) return null;
                if (on) { if (d < LO[i] || d > HI[i]) return null; r.v[i] = d; } else if (Double.doubleToLongBits(d) != 0L) return null;
            }
            r.stGain = in.readUnsignedByte(); r.stCorner = in.readUnsignedByte(); r.stLadder = in.readUnsignedByte();
            int f = in.readUnsignedByte(); if ((f & ~3) != 0) return null;
            r.volLow = (f & 1) != 0; r.gated = (f & 2) != 0;
            if (in.available() != 0) return null;
            return r.valid() ? r : null;
        } catch (Throwable t) { return null; }
    }

    /** True when r should replace old (the store keeps the newest run per letter; the same run sent again, after new meter numbers, replaces itself). */
    public static boolean newer(LabRecord r, LabRecord old) { return r != null && (old == null || r.ts >= old.ts); }

    /** File name of a letter's record; from the fixed list, never from a received string. null for anything but A, B, C. */
    public static String fileName(String letter) { return "A".equals(letter) ? "strap_A.bin" : "B".equals(letter) ? "strap_B.bin" : "C".equals(letter) ? "strap_C.bin" : null; }

    /** The three marks in one line, for the row of the chooser: "gain, corner, ladder" each with its mark. */
    public String marks() { return mark(stGain) + "gain  " + mark(stCorner) + "corner  " + mark(stLadder) + "ladder"; }
    private static String mark(int s) { return s == 2 ? "\u25cf " : s == 1 ? "\u25d0 " : "\u25cb "; }
}
