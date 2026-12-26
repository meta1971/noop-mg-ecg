package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (H10STAMP) the sample times inside a frame of the CSV follow the belt's real rate, from the end stamps of neighbouring frames. Only the file's time column changes.      // 0.155.0 H10STAMP
// FILE VERSION 0.151.1 (23 Dec 2026): (DATAFIX) lostNs: the time missing between two frames by the H10's own clock.
// FILE VERSION 0.137.0 (13 Dec 2026, H10 accelerometer): NEW, the owner's request of 13 Dec 15:09. The Polar H10's accelerometer (measurement type 2 = ACC) over the same measurement
// service, control point and data characteristic as its ECG: the 'get measurement settings' request (01 02), its reply (sample rates, resolutions, ranges: [type][count][count values,
// little-endian]), the choice (the lowest sample rate at or above 25 Hz, 16 bit, the largest range up to 8 G = Polar's default, so work-day motion is not clipped; mG output has the same 1 mG step at any range; 25 Hz / 16 bit / 8 G when the reply is missing or unreadable), the start
// (02 02 + one [type][1][u16 LE] triplet each for sample rate 00, resolution 01, range 02) and stop (03 02) commands, the data frames (byte 0 = 02, bytes 1-8 = the H10 time of the
// LAST sample in ns, byte 9 = frame type: 00 / 01 / 02 = x, y, z as signed 8 / 16 / 24-bit little-endian in mG; 0x80 and up = delta-compressed: not decoded, as the ECG frames are
// not), each sample's time (the ECG writer's rule: the last sample at the frame's time, 1 / fs apart before it, at the nominal rate) and the lines of h10_acc_<s>.csv
// (phone_ms,sample_time_ns,x_mg,y_mg,z_mg; <s> = the second of the ECG file it is written beside). The recorder's steps for ACC (asked, started, refused, ...) are decided here too.
// Pure Java (no Android classes), so it is tested off the phone (H10AccTest). Nothing here sends anything: the H10 recorder (DayLogActivity.java) writes these bytes to the H10 only.
// NOT RUN ON A DEVICE: the reply layout and the frame layout are Polar's published measurement-service format, not yet seen from this H10.

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class H10Acc {
    private H10Acc() { }

    /** Measurement type of the accelerometer (the ECG is 0). */
    static final int TYPE = 0x02;
    /** Control point: 'get measurement settings' for ACC. */
    static final byte[] GET_SETTINGS = {0x01, 0x02};
    /** Control point: stop ACC. */
    static final byte[] STOP = {0x03, 0x02};
    /** Setting types (Polar's numbering). */
    static final int SET_RATE = 0, SET_RES = 1, SET_RANGE = 2, SET_RANGE_MILLI = 3, SET_CHANNELS = 4, SET_FACTOR = 5, SET_SECURITY = 6;
    /** The wish: the lowest offered rate at or above MIN_HZ, 16 bit, the largest offered range up to MAX_RANGE (8 G). */
    static final int MIN_HZ = 25, WANT_RES = 16;
    /** Used when the settings reply is missing, refused or unreadable. */
    static final int DEF_HZ = 25, DEF_RES = 16, DEF_RANGE = 8, MAX_RANGE = 8;
    /** A step waits this long for its reply. */
    static final long REPLY_MS = 3000L;
    /** After the watchdog restarted the ECG stream, ACC is started again when it has sent nothing for this long. */
    static final long QUIET_MS = 8000L;
    static final String HEADER = "phone_ms,sample_time_ns,x_mg,y_mg,z_mg";
    static final String PREFIX = "h10_acc_", SUFFIX = ".csv";

    // ------------------------------------------------------------------ the recorder's steps for ACC
    /** IDLE: nothing asked yet on this link; ASK: the settings request is due; ASKED: sent, waiting for the reply; START: the start is due; SENT: sent, waiting for the reply;
     *  ON: the H10 said yes; UNSURE: no reply to the start in REPLY_MS (frames are written if they come); FAILED: refused or not sent (the ECG carries on); STOPPED: stop sent. */
    static final int IDLE = 0, ASK = 1, ASKED = 2, START = 3, SENT = 4, ON = 5, UNSURE = 6, FAILED = 7, STOPPED = 8;

    /** The step after a control-point reply for ACC (op 1 = settings, op 2 = start). A settings reply always leads to the start (a refused or unreadable one with the defaults);
     *  a refused start is FAILED, except when it was a restart of a running ACC (it keeps running: ON). A reply that is not awaited changes nothing. */
    static int afterReply(int step, int op, int status, boolean restart) {
        if (op == 1 && step == ASKED) return START;
        if (op == 2 && step == SENT) return status == 0 || restart ? ON : FAILED;
        return step;
    }

    /** The step when its reply did not come in REPLY_MS: a missing settings reply -> the start with the defaults; a missing start reply -> UNSURE. */
    static int afterTimeout(int step) {
        if (step == ASKED) return START;
        if (step == SENT) return UNSURE;
        return step;
    }

    /** True when STOP must be sent when the ECG stops (a start was sent and not refused). */
    static boolean stopNeeded(int step) { return step == SENT || step == ON || step == UNSURE; }

    /** After the watchdog restarted the ECG stream: start ACC again when it was running and has sent nothing for QUIET_MS (sinceMs < 0 = no ACC frame yet). */
    static boolean restartAfterKick(int step, long sinceMs) { return (step == ON || step == UNSURE) && (sinceMs < 0L || sinceMs >= QUIET_MS); }

    // ------------------------------------------------------------------ settings
    /** What the H10 offers for ACC. status = the reply's status (0 = ok); truncated = the list ended inside a setting (what came before it is kept). */
    static final class Settings {
        int status = -1;
        boolean truncated;
        final List<Integer> rates = new ArrayList<Integer>(), resolutions = new ArrayList<Integer>(), ranges = new ArrayList<Integer>();
        boolean ok() { return status == 0; }
    }

    /** Bytes of one value of a setting type; -1 = not known (the list cannot be read past it). */
    static int fieldSize(int type) {
        switch (type) {
            case SET_RATE: case SET_RES: case SET_RANGE: return 2;
            case SET_RANGE_MILLI: case SET_FACTOR: return 4;
            case SET_CHANNELS: return 1;
            case SET_SECURITY: return 16;
            default: return -1;
        }
    }

    /** The reply to GET_SETTINGS: F0 01 02 status more, then the settings from byte 5. null when v is not that reply. Never throws. */
    static Settings parseSettings(byte[] v) {
        if (v == null || v.length < 4 || (v[0] & 0xFF) != 0xF0 || (v[1] & 0xFF) != 0x01 || (v[2] & 0xFF) != TYPE) return null;
        Settings s = new Settings();
        s.status = v[3] & 0xFF;
        if (s.status != 0) return s;
        int i = 5;
        while (i + 2 <= v.length) {
            int type = v[i] & 0xFF, count = v[i + 1] & 0xFF, size = fieldSize(type);
            if (size < 0 || i + 2 + count * size > v.length) { s.truncated = true; break; }
            i += 2;
            for (int k = 0; k < count; k++) {
                long val = 0;
                for (int b = Math.min(size, 4) - 1; b >= 0; b--) val = (val << 8) | (v[i + b] & 0xFF);
                i += size;
                List<Integer> to = type == SET_RATE ? s.rates : type == SET_RES ? s.resolutions : type == SET_RANGE ? s.ranges : null;
                if (to != null && val > 0 && !to.contains((int) val)) to.add((int) val);
            }
        }
        if (i < v.length && !s.truncated) s.truncated = true;      // one stray byte at the end
        return s;
    }

    /** {sample rate Hz, resolution bits, range G}: the lowest offered rate >= MIN_HZ (none: the highest offered), 16 bit when offered (else the first offered), the largest offered range up to 8 G (none <= 8 G: the smallest).
     *  A setting the reply does not list, and every setting when the reply is missing (null) or not ok, takes its default (25 / 16 / 8). */
    static int[] choose(Settings s) {
        int hz = DEF_HZ, res = DEF_RES, range = DEF_RANGE;
        if (s != null && s.ok()) {
            if (!s.rates.isEmpty()) {
                int best = -1, max = -1;
                for (int r : s.rates) { if (r >= MIN_HZ && (best < 0 || r < best)) best = r; if (r > max) max = r; }
                hz = best > 0 ? best : max;
            }
            if (!s.resolutions.isEmpty()) res = s.resolutions.contains(WANT_RES) ? WANT_RES : s.resolutions.get(0);
            if (!s.ranges.isEmpty()) { int best = -1, lo = Integer.MAX_VALUE; for (int g : s.ranges) { if (g <= MAX_RANGE && g > best) best = g; if (g < lo) lo = g; } range = best > 0 ? best : lo; }
        }
        return new int[] {hz, res, range};
    }

    /** "rates 25 50 100 200 Hz, resolutions 16 bit, ranges 2 4 8 G" (for the log). */
    static String describe(Settings s) {
        if (s == null) return "no settings";
        return "rates " + join(s.rates) + " Hz, resolutions " + join(s.resolutions) + " bit, ranges " + join(s.ranges) + " G" + (s.truncated ? " (list cut short)" : "");
    }

    private static String join(List<Integer> l) {
        if (l.isEmpty()) return "-";
        StringBuilder b = new StringBuilder();
        for (int x : l) { if (b.length() > 0) b.append(' '); b.append(x); }
        return b.toString();
    }

    // ------------------------------------------------------------------ commands
    /** Start ACC: 02 02, then [00][01][hz LE] [01][01][res LE] [02][01][range LE]. */
    static byte[] start(int hz, int res, int range) {
        return new byte[] {0x02, (byte) TYPE,
                (byte) SET_RATE, 0x01, (byte) (hz & 0xFF), (byte) ((hz >> 8) & 0xFF),
                (byte) SET_RES, 0x01, (byte) (res & 0xFF), (byte) ((res >> 8) & 0xFF),
                (byte) SET_RANGE, 0x01, (byte) (range & 0xFF), (byte) ((range >> 8) & 0xFF)};
    }

    // ------------------------------------------------------------------ data frames
    /** Why a frame was not taken: OK, NOT_ACC (byte 0 is not 02), SHORT (no whole sample after the 10-byte head), COMPRESSED (frame type 0x80 and up), UNKNOWN (another frame type). */
    static final int OK = 0, NOT_ACC = 1, SHORT = 2, COMPRESSED = 3, UNKNOWN = 4;

    static final class Frame {
        int why = SHORT, frameType = -1, n, bits;
        long tsNs;
        int[] x = new int[0], y = new int[0], z = new int[0];
        /** Bytes after the last whole sample (a cut frame): left out. */
        int extra;
    }

    static String whyText(int why) {
        switch (why) {
            case OK: return "ok";
            case NOT_ACC: return "not an ACC frame";
            case SHORT: return "too short";
            case COMPRESSED: return "compressed frame, not decoded";
            case UNKNOWN: return "unknown frame type";
            default: return "?";
        }
    }

    /** One ACC notification. Always returns a Frame (why = OK only with at least one whole sample); never throws, whatever the bytes. */
    static Frame parse(byte[] v) {
        Frame f = new Frame();
        if (v == null || v.length < 1) return f;
        if ((v[0] & 0xFF) != TYPE) { f.why = NOT_ACC; return f; }
        if (v.length < 10) return f;
        f.tsNs = le64(v, 1);
        f.frameType = v[9] & 0xFF;
        if (f.frameType >= 0x80) { f.why = COMPRESSED; return f; }
        int step;
        if (f.frameType == 0x00) step = 1; else if (f.frameType == 0x01) step = 2; else if (f.frameType == 0x02) step = 3; else { f.why = UNKNOWN; return f; }
        f.bits = 8 * step;
        int per = 3 * step, n = (v.length - 10) / per;
        f.extra = (v.length - 10) - n * per;
        if (n <= 0) return f;
        f.n = n; f.x = new int[n]; f.y = new int[n]; f.z = new int[n];
        for (int i = 0; i < n; i++) {
            int o = 10 + i * per;
            f.x[i] = signed(v, o, step); f.y[i] = signed(v, o + step, step); f.z[i] = signed(v, o + 2 * step, step);
        }
        f.why = OK;
        return f;
    }

    /** Signed little-endian integer of 1, 2 or 3 bytes at o. */
    static int signed(byte[] v, int o, int bytes) {
        if (bytes == 1) return v[o];
        if (bytes == 2) return (short) ((v[o] & 0xFF) | ((v[o + 1] & 0xFF) << 8));
        int s = (v[o] & 0xFF) | ((v[o + 1] & 0xFF) << 8) | ((v[o + 2] & 0xFF) << 16);
        if ((s & 0x800000) != 0) s |= 0xFF000000;
        return s;
    }

    static long le64(byte[] v, int o) {
        long r = 0;
        for (int k = 7; k >= 0; k--) r = (r << 8) | (v[o + k] & 0xFF);
        return r;
    }

    // 0.151.1 DATAFIX begin
    /** Nanoseconds missing between the last sample of the frame before (prevLastNs, 0 = none) and the first of this one, by the H10's clock; 0 when they follow on (under one and a half samples apart) or the clock went back. */
    static long lostNs(long prevLastNs, Frame f, int hz) {
        if (prevLastNs <= 0L || f == null || f.why != OK) return 0L;
        long step = Math.round(1e9 / Math.max(1, hz)), gap = sampleNs(f.tsNs, f.n, 0, hz) - prevLastNs - step;
        return gap > Math.max(step / 2L, f.n * step / 20L) ? gap : 0L;
    }

    /** ", no samples lost" / ", 3 gaps, about 2.4 s of samples lost" (for the file-closed line). */
    static String lostText(int gaps, long lost) { return gaps == 0 ? ", no samples lost" : String.format(Locale.UK, ", %d gap%s, about %.1f s of samples lost", gaps, gaps == 1 ? "" : "s", lost / 1e9); }
    // 0.151.1 DATAFIX end
    /** Time of sample i (0 = oldest) of a frame of n samples whose last sample is at tsLastNs, at hz samples a second (the ECG writer's rule at the ACC rate). */
    static long sampleNs(long tsLastNs, int n, int i, int hz) {
        return tsLastNs - Math.round((n - 1 - i) * 1e9 / Math.max(1, hz));
    }

    // ------------------------------------------------------------------ the file
    /** The ACC file beside an ECG file: h10_ecg_<s>.csv -> h10_acc_<s>.csv (null when the name is not an h10_ecg file). */
    static String pairName(String ecgName) {
        String p = "h10_ecg_";
        if (ecgName == null || !ecgName.startsWith(p) || !ecgName.endsWith(SUFFIX) || ecgName.length() <= p.length() + SUFFIX.length()) return null;
        String d = ecgName.substring(p.length(), ecgName.length() - SUFFIX.length());
        for (int i = 0; i < d.length(); i++) if (d.charAt(i) < '0' || d.charAt(i) > '9') return null;
        return PREFIX + d + SUFFIX;
    }

    // 0.155.0 H10STAMP begin
    /** H10STAMP: this belt sends about 25.58 samples a second when 25 is asked for, so 40 ms steps back from a frame's end stamp put its first samples up to 31 ms too early. The step inside a frame is
     *  the time between the end stamps of this frame and the one before it, shared over its samples; for a first frame, or after a gap, the rate measured so far (25.6 a second when nothing is measured yet). */
    private static long endNs155 = 0L; private static double sumNs155 = 0; private static long sumN155 = 0L;
    /** Forget what was measured (a new belt; the tests). */
    static synchronized void restart155() { endNs155 = 0L; sumNs155 = 0; sumN155 = 0L; }
    /** Nanoseconds between two samples of this frame. Call once for each frame, in order. */
    static synchronized double stepNs155(Frame f, int hz) {
        double nom = 1e9 / Math.max(1, hz), first = hz == 25 ? 1e9 / 25.6 : nom, d = endNs155 > 0L ? (f.tsNs - endNs155) / (double) f.n : -1;
        endNs155 = f.tsNs;
        if (d > 0.9 * nom && d < 1.1 * nom) { sumNs155 += d * f.n; sumN155 += f.n; return d; }
        double m = sumN155 > 0 ? sumNs155 / sumN155 : first; return m > 0.9 * nom && m < 1.1 * nom ? m : first;
    }
    // 0.155.0 H10STAMP end
    /** The CSV lines of one frame (phone_ms of its arrival on every line, as the ECG file): phone_ms,sample_time_ns,x_mg,y_mg,z_mg. Empty for a frame that is not OK. */
    static String rows(long phoneMs, Frame f, int hz) {
        if (f == null || f.why != OK) return "";
        StringBuilder sb = new StringBuilder(f.n * 48);
        double step155 = stepNs155(f, hz);      // 0.155.0 H10STAMP
        for (int i = 0; i < f.n; i++)
            // was: sb.append(phoneMs).append(',').append(sampleNs(f.tsNs, f.n, i, hz)).append(',').append(f.x[i]).append(',').append(f.y[i]).append(',').append(f.z[i]).append('\n');      // 0.155.0 H10STAMP (was)
            sb.append(phoneMs).append(',').append(f.tsNs - Math.round((f.n - 1 - i) * step155)).append(',').append(f.x[i]).append(',').append(f.y[i]).append(',').append(f.z[i]).append('\n');      // 0.155.0 H10STAMP
        return sb.toString();
    }

    /** The recorder's status line for ACC. */
    static String statusLine(int step, int hz, long samples, boolean fileOpen, String why) {
        switch (step) {
            case ON: case UNSURE: return "accelerometer " + hz + " Hz" + (fileOpen ? ": " + samples + " samples in this file" : ": on (written beside the ECG file)");
            case FAILED: return "accelerometer not running (" + (why == null || why.isEmpty() ? "?" : why) + "); the ECG is not affected";
            case STOPPED: return "accelerometer stopped";
            case IDLE: return "accelerometer: waiting for the ECG to start";
            default: return "accelerometer: starting";
        }
    }

    /** "25 Hz, 16 bit, 8 G". */
    static String cfgText(int[] c) { return String.format(Locale.UK, "%d Hz, %d bit, %d G", c[0], c[1], c[2]); }
}
