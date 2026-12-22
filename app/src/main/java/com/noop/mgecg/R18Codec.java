package com.noop.mgecg;
// FILE VERSION 0.149.0 (21 Dec 2026): (D) comments only: the R-R words are milliseconds (as rr() says since 0.11.1); byte 35's bit 4 / bit 7 / low nibble as the held data shows them. No code change.
// 0.129.1 (10 Dec 2026, SPO2MARK): spo2Window = both SpO2 LED current steps active (low nibble of bytes 78 and 80 in 1-11), not the exact 11,114,7 (missed every window from 6 Dec).
// 0.123.0 (8 Dec 2026, EXPORTFIX): scanFile(file, v, chunk, sel): frames are looked at in place and only the wanted ones copied (export: stored ECG and pulse packets).
// 0.69.0 (17 Nov 2026): CSV header column 'cadence' renamed 'step_interval' (the field is an interval, about x 5 ms, decode log 205.4); no reader by that name exists in the repo. Exports made before 0.69.0 keep the old name.

import java.util.Locale;
import java.util.zip.CRC32;

/**
 * Decoder for the strap's per-second summary record (history record type 47, layout 18, 124 bytes) and a scanner
 * for the history capture files. Fields follow the public OpenStrap gen5 map and NOOP's R18 layout, re-checked on this project's own data (Oct 2026):
 * byte 10 = flags (bit 7 SET = optical front end at 25 Hz, clear = 50 Hz, which is why it clears while an ECG runs); bytes 19-20 = sub-second (1/32768 s);
 // was: * bytes 24-31 = four R-R slots (u16, 1024 = 1 s; byte 31 is the high byte of slot 4); byte 63 = activity class (0 none, 1 walk, 2 run);      // 0.149.0 D (was)
 * bytes 24-31 = four R-R slots (u16 in milliseconds, see rr(); byte 31 is the high byte of slot 4); byte 63 = activity class (0 none, 1 walk, 2 run);      // 0.149.0 D: comment only: the words are milliseconds (rr(), 0.11.1)
 * bytes 69-70 = cell temperature and 71-72 = ambient temperature (i16, tenths of a degree C; bytes 70 and 72 are their high bytes, 1 once the value reaches 25.6 C);
 * bytes 73-74 = skin temperature (i16, hundredths of a degree C; -5000 = unavailable); bytes 75/77/79 = packed per-channel AGC state words;
 * byte 81 bits 4-5 = strap sleep state, byte 82 = SpO2 estimate/status; byte 40 = optical quality score (255 clean); bytes 113-116 = a per-second signal-quality float32
 * (byte 116 is only its top byte, so its 192 to 191 changes mean nothing by themselves); bytes 78-80 mark the sleep-only byte-82 window (11,114,7 or 11,98,6 to 4 Dec,
 * 11,178,7 / 7,178,7 from 6 Dec; 0.129.1: the window is the low nibbles of 78 and 80 both in 1-11, see spo2Window);
 * bytes 38-39 are extra HR estimates that went to zero after 26 Sep 2026.
 // was: * Census of 48,745 records (18 Oct 2026): byte 35 bits 6:5 repeat the sleep state of byte 81 (100%), its bits 3:0 look random (0-15, not a counter), bit 4 never set;      // 0.149.0 D (was)
 * Census of 48,745 records (18 Oct 2026): byte 35 bits 6:5 repeat the sleep state of byte 81 (100%), bit 4 is set in 468 records of the held data (recount 21 Dec), bit 7 is a 1-s pulse every 462 records and bits 3:0 are a 460-nibble stream that restarts at each bit-7 marker (decode log s115, 15 Dec);      // 0.149.0 D: comment only: byte 35 as the held data shows it
 * byte 34 is a fixed 5.02 s cycle (0.1991 Hz on two runs two days apart; not physiological, not locked to the 1 s record clock); byte 105 is non-zero
 * almost only while pulse SNR (byte 108 as int8) sits at its floor of -128, i.e. pulse lock lost; AGC word 1 (75-76) is the only live one, words 2 and 3
 * (77-78, 79-80) are 3073 and 3074 except in the sleep-only window (low nibbles of 78 and 80 not 12); constant bytes: 0-9, 14, 18, 21, 38, 39, 60-62, 64-68, 77, 83-104, 110-112, 117-119.
 * Pure Java on purpose, so it can be tested off the phone. RESEARCH ONLY.
 */
final class R18Codec {
    private R18Codec() {}

    static final String HEADER = "ts,sub_s,rec_idx,raw_active,hr,rr_n,rr1_ms,rr2_ms,rr3_ms,rr4_ms,alt_hr,b33,b36,"
            + "dyn_g,grav_x,grav_y,grav_z,steps,step_interval,activity,therm1_c,therm2_c,skin_c,w75,onwrist,wake_q,state,"
            + "b81_hi,b82,spo2_window,b35_state,b34,b40,b105,opt106,opt107,opt108,opt109,f113,b32,hr38,hr39,"
            + "flags10,optical_hz,w77,w79,activity_name,skin_ok";

    interface Visitor { void frame(byte[] f); }

    static int u8(byte[] f, int o) { return f[o] & 0xff; }
    static int u16(byte[] f, int o) { return (f[o] & 0xff) | ((f[o + 1] & 0xff) << 8); }
    static int i16(byte[] f, int o) { return (short) u16(f, o); }
    static long u32(byte[] f, int o) {
        return (f[o] & 0xffL) | ((f[o + 1] & 0xffL) << 8) | ((f[o + 2] & 0xffL) << 16) | ((f[o + 3] & 0xffL) << 24);
    }
    static float f32(byte[] f, int o) { return Float.intBitsToFloat((int) u32(f, o)); }

    static boolean isR18(byte[] f) { return f != null && f.length == 124 && u8(f, 8) == 47 && u8(f, 9) == 18; }
    static long ts(byte[] f) { return u32(f, 15); }
    static int hr(byte[] f) { return u8(f, 22); }
    static int state(byte[] f) { return (u8(f, 81) >> 4) & 3; }
    /** Skin temperature in degrees C, read as a SIGNED 16-bit value (the older unsigned reading turned the 'unavailable' code -5000 into 605 C). Unavailable gives -50.0; test with skinOk(). */
    static double skinC(byte[] f) { return i16(f, 73) / 100.0; }
    static boolean skinOk(byte[] f) { return i16(f, 73) != -5000; }
    static String activityName(int code) { return code == 0 ? "none" : code == 1 ? "walk" : code == 2 ? "run" : "code" + code; }
    /** 0.129.1: an SpO2 window second = both red / infrared LED current steps active (low nibble of bytes 78 and 80 in 1-11; 12 = channel idle, the value outside
     *  every window). Until 0.129.0 this matched only 11,114,7 exactly; from the night of 6 Dec (after strap A's reboot) the strap uses 11,178,7 and 7,178,7, so the app
     *  saw no SpO2 window on copy A from 6 Dec (A739-A740: 0627 export, 3,532 byte-82 seconds, the nibble rule = byte 82 non-zero second for second, 0 others). */
    static boolean spo2Window(byte[] f) { int a = u8(f, 78) & 0x0F, b = u8(f, 80) & 0x0F; return a >= 1 && a <= 11 && b >= 1 && b <= 11; }
    static boolean rawActive(byte[] f) { return (u8(f, 10) & 0x80) == 0; }
    /** 0.53.6: byte 10 bit 1 = the battery pack is attached (25,039 s, all inside pack sessions; decode log 169.1). */
    static boolean packAttached(byte[] f) { return (u8(f, 10) & 0x02) != 0; }
    static int steps(byte[] f) { return u16(f, 57); }
    /** Extra heart-rate estimates (0 = none). On the 141 h of records examined they were present in most seconds until 26 Sep 2026 07:25 UTC and are zero in
     *  every record since (about 330,000), so this is NOT a per-second validity signal. Whenever present they were within about 1 bpm of the main HR (byte 22).
     *  They stopped around the time the 16-flag batch copied from the official app (hr_ch_switching, ir_hw_switching, make_hrfm_visible ...) was written
     *  to the strap on 26 Sep 09:28 UTC; the records from that window are missing, so which flag did it is not yet known. */
    static int hrAlt2(byte[] f) { return u8(f, 38); }
    static int hrAlt3(byte[] f) { return u8(f, 39); }
    /** Byte 32: 0 in 95.5% of seconds, 128 (bit 7) in 4.4%, only while the wrist is stationary (never with activity class above 0; median max accel delta 0.009 vs 0.036 g): a stillness flag candidate. Rare low values 1, 2, 4, 6, 16, 24 (59 records). Exported raw. */
    static int b32(byte[] f) { return u8(f, 32); }

    /**
     * The R-R words of one record in milliseconds (0 where absent). 0.11.1: the words ARE milliseconds. The old x1000/1024 (read as
     * 1/1024 s ticks) made every interval 2.3% short. Measured 25 Oct on this strap: 999.7 words per elapsed second over 4,804
     * five-minute windows with complete beat coverage (1,024 would be ticks), and 1,001.5 words per beat x HR / 60 over 62,564 windows.
     */
    static double rr(byte[] f, int k) {
        int n = Math.min(u8(f, 23), 4);
        return k < n ? u16(f, 24 + 2 * k) : 0.0;
    }

    static String csv(byte[] f) {
        StringBuilder b = new StringBuilder(200);
        Locale L = Locale.US;
        b.append(ts(f)).append(',').append(String.format(L, "%.4f", u16(f, 19) / 32768.0)).append(',').append(u32(f, 11)).append(',')
                .append(rawActive(f) ? 1 : 0).append(',').append(hr(f)).append(',').append(Math.min(u8(f, 23), 4));
        for (int k = 0; k < 4; k++) b.append(',').append(String.format(L, "%.1f", rr(f, k)));
        b.append(',').append(u8(f, 37)).append(',').append(u8(f, 33)).append(',').append(u8(f, 36))
                .append(',').append(String.format(L, "%.4f", f32(f, 41)))
                .append(',').append(String.format(L, "%.4f", f32(f, 45)))
                .append(',').append(String.format(L, "%.4f", f32(f, 49)))
                .append(',').append(String.format(L, "%.4f", f32(f, 53)))
                .append(',').append(u16(f, 57)).append(',').append(u16(f, 59)).append(',').append(u8(f, 63))
                .append(',').append(String.format(L, "%.1f", i16(f, 69) / 10.0))
                .append(',').append(String.format(L, "%.1f", i16(f, 71) / 10.0))
                .append(',').append(skinOk(f) ? String.format(L, "%.2f", skinC(f)) : "")
                .append(',').append(u16(f, 75))
                .append(',').append(u8(f, 81) & 3).append(',').append((u8(f, 81) >> 2) & 3).append(',').append(state(f))
                .append(',').append((u8(f, 81) >> 6) & 3).append(',').append(u8(f, 82)).append(',').append(spo2Window(f) ? 1 : 0)
                .append(',').append((u8(f, 35) >> 5) & 3).append(',').append(u8(f, 34)).append(',').append(u8(f, 40)).append(',').append(u8(f, 105))
                .append(',').append(u8(f, 106)).append(',').append(u8(f, 107)).append(',').append(u8(f, 108)).append(',').append(u8(f, 109))
                .append(',').append(String.format(L, "%.4f", f32(f, 113)))
                .append(',').append(u8(f, 32)).append(',').append(u8(f, 38)).append(',').append(u8(f, 39))
                .append(',').append(u8(f, 10)).append(',').append((u8(f, 10) & 0x80) != 0 ? 25 : 50).append(',').append(u16(f, 77)).append(',').append(u16(f, 79))
                .append(',').append(activityName(u8(f, 63))).append(',').append(skinOk(f) ? 1 : 0);
        return b.toString();
    }

    /** Calls the visitor for every CRC-valid frame in a history capture; returns how many it found. */
    static int scan(byte[] d, Visitor v) {
        int i = 0, n = 0;
        while (i + 8 <= d.length) {
            if ((d[i] & 0xff) != 0xAA || d[i + 1] != 1) { i++; continue; }
            int len = (d[i + 2] & 0xff) | ((d[i + 3] & 0xff) << 8);
            int tot = 8 + len;
            if (len < 8 || i + tot > d.length) { i++; continue; }
            CRC32 c = new CRC32();
            c.update(d, i + 8, tot - 12);
            long want = (d[i + tot - 4] & 0xffL) | ((d[i + tot - 3] & 0xffL) << 8) | ((d[i + tot - 2] & 0xffL) << 16) | ((d[i + tot - 1] & 0xffL) << 24);
            if (c.getValue() != want) { i++; continue; }
            byte[] f = new byte[tot];
            System.arraycopy(d, i, f, 0, tot);
            v.frame(f);
            n++;
            i += tot;
        }
        return n;
    }

    /** 0.52.1: the same as scan(byte[]) (same frames, same order), but the file is read in pieces of about 4 MB, so a large history file never has to fit in memory
     *  (the All data export read every history file whole and the app died; decode log 155). */
    static int scanFile(java.io.File file, Visitor v) throws java.io.IOException { return scanFile(file, v, 4 << 20); }

    static int scanFile(java.io.File file, Visitor v, int chunk) throws java.io.IOException { return scanFile(file, v, chunk, null); }

    /** 0.123.0 (EXPORTFIX): which CRC-valid frames to hand over, looked at in place (d[off .. off + len)), before any copy is made. */
    interface Select { boolean want(byte[] d, int off, int len); }

    /** 0.123.0: as scanFile(file, v, chunk), but only frames sel wants are copied and visited (null = all; the same frames, the same order). The export reads only the
     *  stored-ECG and pulse-packet frames of the history files: the per-second records (most frames) are no longer copied one by one for nothing. */
    static int scanFile(java.io.File file, Visitor v, int chunk, Select sel) throws java.io.IOException {
        final int MAXF = 8 + 65535;                                   // the longest frame the length field allows
        byte[] d = new byte[Math.max(chunk, 2 * MAXF) + MAXF]; int have = 0, n = 0; boolean eof = false;
        try (java.io.InputStream in = new java.io.FileInputStream(file)) {
            while (true) {
                while (!eof && have < d.length) { int r = in.read(d, have, d.length - have); if (r < 0) eof = true; else have += r; }
                int i = 0, limit = eof ? have : have - MAXF;       // before limit every frame that starts is wholly in the buffer
                while (i + 8 <= have && (eof || i < limit)) {
                    if ((d[i] & 0xff) != 0xAA || d[i + 1] != 1) { i++; continue; }
                    int len = (d[i + 2] & 0xff) | ((d[i + 3] & 0xff) << 8);
                    int tot = 8 + len;
                    if (len < 8 || i + tot > have) { i++; continue; }
                    CRC32 c = new CRC32();
                    c.update(d, i + 8, tot - 12);
                    long want = (d[i + tot - 4] & 0xffL) | ((d[i + tot - 3] & 0xffL) << 8) | ((d[i + tot - 2] & 0xffL) << 16) | ((d[i + tot - 1] & 0xffL) << 24);
                    if (c.getValue() != want) { i++; continue; }
                    if (sel == null || sel.want(d, i, tot)) {
                        byte[] f = new byte[tot];
                        System.arraycopy(d, i, f, 0, tot);
                        v.frame(f);
                    }
                    n++;
                    i += tot;
                }
                if (eof) break;
                System.arraycopy(d, i, d, 0, have - i); have -= i;
            }
        }
        return n;
    }
}
