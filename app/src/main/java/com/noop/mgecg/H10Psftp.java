package com.noop.mgecg;

// FILE VERSION 0.139.0 (14 Dec 2026, H10 memory backup): NEW, the owner's go-ahead of 14 Dec 10:56. The Polar H10's file-transfer service (Polar calls it PS-FTP / RFC76-RFC77)
// as plain bytes: the frames on its one request characteristic, the request / query messages inside them, and the few protobuf messages the H10 memory recording needs, hand-coded
// (no protobuf library, no new dependency). Pure Java (no Android classes), so it is tested off the phone (H10RecTest). Nothing here sends anything: the H10 recorder
// (DayLogActivity.java, PolarH10, lines tagged '0.139.0 H10REC') writes these bytes to the H10 and hands back what the H10 notifies.
// SOURCE: read from Polar's open-source BLE SDK (github.com/polarofficial/polar-ble-sdk, commit 191a7ad9, 11 Dec 2026; Polar Electro Oy, Polar SDK License); no SDK code is copied,
// only the byte formats are reimplemented. SDK paths below: A = sources/Android/android-communications/library/src/main/java/com/polar/androidcommunications/api/ble/model/gatt/
// client/psftp/, B = sources/Android/android-communications/library/src/main/java/com/polar/androidcommunications/, S = sources/Android/android-communications/library/src/sdk/java/
// com/polar/sdk/, P = sources/Android/android-communications/library/src/sdk/proto/.
//
// THE SERVICE (A BlePsFtpUtils.kt:15-22; A BlePsFtpClient.kt:143-145): service 0xFEEE (0000FEEE-0000-1000-8000-00805F9B34FB); characteristic FB005C51-02E7-F387-1CAD-8ACD2D8DF0C8
//   ("MTU": requests and queries are written to it, without response when it allows that (B enpoints/ble/bluedroid/host/BDDeviceSessionImpl.kt:398-406),
//   and every response frame comes back as a notification of it); FB005C52 (device-to-host notifications, switched on as the SDK does, otherwise unused here); FB005C53 (host-to-device
//   notifications, unused). Their switches get ENABLE_NOTIFICATION when the characteristic offers notify, else ENABLE_INDICATION (B enpoints/ble/bluedroid/host/BDDeviceSessionImpl.kt:432-437). The SDK marks the whole service as needing an encrypted (bonded) link (A BlePsFtpClient.kt:87, the 'true' of BleGattBase): on an H10 that is not paired with
//   the phone the first notification switch or write may be refused with an authentication status (Android may then ask to pair).
// ONE FRAME (A BlePsFtpUtils.kt:24-27, 99-124, 166-195): byte 0 = header: bit 0 'next' (0 = first frame of a message, 1 = a later one), bits 1-2 status (3 = MORE frames follow,
//   1 = LAST frame, 0 = error / bare response: then bytes 1-2 are a 16-bit little-endian error code, 0 = success with no data), bit 3 unused, bits 4-7 sequence number (0 for the
//   first frame of each message, +1 per frame, 15 -> 0). Bytes 1.. = payload. A frame is at most ATT MTU - 3 bytes (B api/ble/model/gatt/BleGattBase.kt:215-218;
//   23 -> 20 bytes before an MTU exchange, :418-419). Host frames: 0x06 | next | seq << 4 while more than (frame size - 1) bytes are left, then 0x02 | next | seq << 4 for the
//   rest (an empty message = the 1-byte header alone). The host's interrupt / cancel frame is 00 00 00 (A BlePsFtpClient.kt:736, 799), written WITH response.
//   NOTE: the SDK reads the error code as packet[1] only (A BlePsFtpUtils.kt:172 masks the high byte to 0); this class reads both bytes as the iOS SDK does
//   (sources/iOS/ios-communications/Sources/iOSCommunications/ble/api/model/gatt/client/psftp/BlePsFtpUtility.swift:300-318; its test vector 00 FE FF -> 0xFFFE).
// ONE RESPONSE (A BlePsFtpClient.kt:710-773): frames in order; the sequence number must be 0, 1, 2 ... (a gap = a lost frame: the SDK sends the interrupt when the lost frame said
//   MORE, and fails with code 303, :734-749); the first frame has next = 0, every later one next = 1 (:752, else 'out of sync'); MORE / LAST frames add their payload (:755-757);
//   a status-0 frame ends the response: error 0 = success, else the error (:759-761); the response ends at the first frame that is not MORE (:771).
// THE MESSAGE (A BlePsFtpUtils.kt:40-88): REQUEST = 2 bytes little-endian length of the operation (bit 15 = 0) + PbPFtpOperation (+ file data for a PUT: not used here);
//   QUERY = 2 bytes: id & 0xFF, ((id >> 8) & 0x7F) | 0x80, then the parameters (protobuf, may be empty).
// PROTOBUF (P pftp_request.proto:8-41, pftp_response.proto:9-24, pftp_error.proto:10-41, types.proto:120-175, 443-461, exercise_samples.proto:1, 162-268,
//   exercise_rr_samples.proto:8-10), proto2, fields written in field-number order as protobuf-java does:
//   PbPFtpOperation          1 command (varint: GET 0, PUT 1, MERGE 2, REMOVE 3; written even when 0), 2 path (string)          GET "/" = 08 00 12 01 2F
//   query ids                REQUEST_START_RECORDING 14, REQUEST_STOP_RECORDING 15, REQUEST_RECORDING_STATUS 16
//   PbPFtpRequestStartRecordingParams  1 sample_type (varint: HEART_RATE 1, RR_INTERVAL 16), 2 recording_interval (PbDuration: 1 hours, 2 minutes, 3 seconds, 4 millis),
//                            3 sample_data_identifier (string)     (S impl/BDBleApiImpl.kt:913-948: interval 1 s unless 5 s is asked; for RR it has no effect but is still sent)
//   PbRequestRecordingStatusResult     1 recording_on (bool), 2 sample_data_identifier (string)   (an EMPTY reply = not recording, S impl/BDBleApiImpl.kt:970-975)
//   PbPFtpDirectory          1 entries (repeated PbPFtpEntry: 1 name, 2 size, 3 created / 4 modified / 5 touched = PbSystemDateTime {1 PbDate {1 year, 2 month, 3 day},
//                            2 PbTime {1 hour, 2 minute, 3 seconds, 4 millis}, 3 trusted}); a name ending '/' is a directory
//   PbExerciseSamples (SAMPLES.BPB)    1 recording_interval (PbDuration), 2 heart_rate_samples (packed uint32), 3 heart_rate_offline (repeated), 28 rr_samples
//                            (PbExerciseRRIntervals {1 rr_intervals packed uint32, ms}), 29 exercise_intervalled_sample_list, 30 pause_times. The SDK takes rr_samples when the
//                            message has it, else heart_rate_samples (S impl/BDBleApiImpl.kt:1061-1072); so does this class. Packed and unpacked repeated fields are both read.
//   PbPFtpError              0 OK, 1 REBOOTING, 2 TRY_AGAIN, 100-108 host errors, 200-210 device errors (201 NOT_IMPLEMENTED, 205 DISK_FULL, 209 BATTERY_TOO_LOW ...)
// NOT RUN ON A DEVICE: the formats are the SDK's; the first real session's h10_log lines decide.

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class H10Psftp {
    private H10Psftp() { }

    static final UUID SERVICE = UUID.fromString("0000FEEE-0000-1000-8000-00805F9B34FB");
    /** Requests / queries are written here; every response frame comes back as a notification of it. */
    static final UUID MTU = UUID.fromString("FB005C51-02E7-F387-1CAD-8ACD2D8DF0C8");
    /** Device-to-host notifications (switched on as the SDK does; not used). */
    static final UUID D2H = UUID.fromString("FB005C52-02E7-F387-1CAD-8ACD2D8DF0C8");
    /** Host-to-device notifications (not used). */
    static final UUID H2D = UUID.fromString("FB005C53-02E7-F387-1CAD-8ACD2D8DF0C8");

    /** Frame status (header bits 1-2). */
    static final int ST_ERROR = 0, ST_LAST = 1, ST_MORE = 3;
    /** The host's interrupt / cancel frame (written with response). */
    static final byte[] INTERRUPT = {0x00, 0x00, 0x00};
    /** Default ATT MTU before an exchange; a frame is ATT MTU - 3 bytes. */
    static final int ATT_MTU_DEFAULT = 23;

    static final int Q_START_RECORDING = 14, Q_STOP_RECORDING = 15, Q_RECORDING_STATUS = 16;
    static final int OP_GET = 0, OP_PUT = 1, OP_MERGE = 2, OP_REMOVE = 3;
    static final int SAMPLE_HR = 1, SAMPLE_RR = 16;
    /** PbPFtpError numbers used by name. */
    static final int E_OK = 0, E_INVALID_COMMAND = 101, E_INVALID_PARAMETER = 102, E_NO_SUCH_FILE = 103, E_NOT_PERMITTED = 106,
            E_NOT_IMPLEMENTED = 201, E_SYSTEM_BUSY = 202, E_INVALID_CONTENT = 203, E_DISK_FULL = 205, E_BATTERY_LOW = 209,
            E_LOST_FRAME = 303;      // the SDK's own code for a lost frame (A BlePsFtpClient.kt:748), not the H10's

    /** PbPFtpError name of a code (pftp_error.proto:10-41), or "code N". */
    static String errName(int c) {
        switch (c) {
            case 0: return "OPERATION_SUCCEEDED"; case 1: return "REBOOTING"; case 2: return "TRY_AGAIN";
            case 100: return "UNIDENTIFIED_HOST_ERROR"; case 101: return "INVALID_COMMAND"; case 102: return "INVALID_PARAMETER";
            case 103: return "NO_SUCH_FILE_OR_DIRECTORY"; case 104: return "DIRECTORY_EXISTS"; case 105: return "FILE_EXISTS";
            case 106: return "OPERATION_NOT_PERMITTED"; case 107: return "NO_SUCH_USER"; case 108: return "TIMEOUT";
            case 200: return "UNIDENTIFIED_DEVICE_ERROR"; case 201: return "NOT_IMPLEMENTED"; case 202: return "SYSTEM_BUSY";
            case 203: return "INVALID_CONTENT"; case 204: return "CHECKSUM_FAILURE"; case 205: return "DISK_FULL";
            case 206: return "PREREQUISITE_NOT_MET"; case 207: return "INSUFFICIENT_BUFFER"; case 208: return "WAIT_FOR_IDLING";
            case 209: return "BATTERY_TOO_LOW"; case 210: return "WAIT_FOR_PAIRING"; case 303: return "LOST_FRAME";
            default: return "code " + c;
        }
    }

    // ------------------------------------------------------------------ messages and frames (host side)

    /** REQUEST message: 2-byte little-endian length of the operation (bit 15 = 0), then the operation. */
    static byte[] requestMsg(byte[] op) {
        int n = op.length;
        byte[] o = new byte[2 + n];
        o[0] = (byte) (n & 0xFF); o[1] = (byte) ((n & 0x7F00) >> 8);
        System.arraycopy(op, 0, o, 2, n);
        return o;
    }

    /** QUERY message: id & 0xFF, ((id >> 8) & 0x7F) | 0x80, then the parameters (may be null). */
    static byte[] queryMsg(int id, byte[] params) {
        int n = params == null ? 0 : params.length;
        byte[] o = new byte[2 + n];
        o[0] = (byte) (id & 0xFF); o[1] = (byte) (((id & 0x7F00) >> 8) | 0x80);
        if (n > 0) System.arraycopy(params, 0, o, 2, n);
        return o;
    }

    /** The frames of one host message for frames of at most maxFrame bytes (ATT MTU - 3; at least 2). */
    static List<byte[]> frames(byte[] msg, int maxFrame) {
        int room = Math.max(2, maxFrame) - 1, at = 0, seq = 0, next = 0;
        List<byte[]> out = new ArrayList<byte[]>();
        do {
            int left = msg.length - at;
            byte[] f;
            if (left > room) { f = new byte[room + 1]; f[0] = (byte) (next | 0x06 | (seq << 4)); System.arraycopy(msg, at, f, 1, room); at += room; }
            else { f = new byte[left + 1]; f[0] = (byte) (next | 0x02 | (seq << 4)); System.arraycopy(msg, at, f, 1, left); at += left; }
            out.add(f);
            next = 1; seq = (seq + 1) & 0x0F;
        } while (at < msg.length);
        return out;
    }

    /** Frame size for an ATT MTU (MTU - 3; 20 for anything unusable). */
    static int frameSize(int attMtu) { return attMtu >= ATT_MTU_DEFAULT ? attMtu - 3 : ATT_MTU_DEFAULT - 3; }

    // ------------------------------------------------------------------ frames and responses (device side)

    static final class Frame {
        int next, status, seq, error = -1;      // error: only for a status-0 frame of 3 bytes or more; -1 = none given
        byte[] payload = new byte[0];
    }

    /** One received frame's header and payload; null for an empty frame. */
    static Frame parseFrame(byte[] v) {
        if (v == null || v.length == 0) return null;
        Frame f = new Frame();
        int h = v[0] & 0xFF;
        f.next = h & 0x01; f.status = (h >> 1) & 0x03; f.seq = (h >> 4) & 0x0F;
        if (f.status == ST_ERROR) { if (v.length >= 3) f.error = (v[1] & 0xFF) | ((v[2] & 0xFF) << 8); }
        else { f.payload = new byte[v.length - 1]; System.arraycopy(v, 1, f.payload, 0, v.length - 1); }
        return f;
    }

    /** Puts one response together, frame by frame (the SDK's suspendReadResponse rules). feed() says MORE (keep feeding), DONE (bytes() is the response) or FAIL (error / why). */
    static final class Rx {
        static final int MORE = 0, DONE = 1, FAIL = 2;
        private final ByteArrayOutputStream buf = new ByteArrayOutputStream();
        private int seq = 0, state = MORE;
        int frames = 0, error = 0;
        /** True when the failure was a lost frame while the device said MORE: the interrupt frame should be written (A BlePsFtpClient.kt:735-744). */
        boolean interrupt = false;
        String why = "";

        int feed(byte[] v) {
            if (state != MORE) return state;
            Frame f = parseFrame(v);
            if (f == null) return fail(E_LOST_FRAME, "empty frame", false);
            frames++;
            if (f.seq != seq) return fail(E_LOST_FRAME, "frame lost (sequence " + f.seq + ", wanted " + seq + ")", f.status == ST_MORE);
            seq = (seq + 1) & 0x0F;
            if (f.next != (frames == 1 ? 0 : 1)) return fail(200, "out of sync (next bit " + f.next + " in frame " + frames + ")", false);
            if (f.status == ST_LAST || f.status == ST_MORE) {
                buf.write(f.payload, 0, f.payload.length);
                if (f.status == ST_LAST) state = DONE;
                return state;
            }
            if (f.status == ST_ERROR) {
                int e = f.error < 0 ? 0 : f.error;
                if (e == 0) { state = DONE; return state; }
                return fail(e, errName(e), false);
            }
            return fail(200, "undefined frame status " + f.status, false);
        }

        private int fail(int e, String w, boolean intr) { state = FAIL; error = e; why = w; interrupt = intr; return state; }
        int state() { return state; }
        byte[] bytes() { return buf.toByteArray(); }
        int size() { return buf.size(); }
    }

    // ------------------------------------------------------------------ minimal protobuf (proto2 wire format)

    /** Writes fields in the order they are added (callers add them in field-number order). */
    static final class PbOut {
        private final ByteArrayOutputStream o = new ByteArrayOutputStream();
        PbOut varint(long v) { while ((v & ~0x7FL) != 0) { o.write((int) ((v & 0x7F) | 0x80)); v >>>= 7; } o.write((int) v); return this; }
        PbOut tag(int field, int wire) { return varint(((long) field << 3) | wire); }
        PbOut u(int field, long v) { tag(field, 0); return varint(v); }
        PbOut bytes(int field, byte[] b) { tag(field, 2); varint(b.length); o.write(b, 0, b.length); return this; }
        PbOut str(int field, String s) { return bytes(field, s.getBytes(StandardCharsets.UTF_8)); }
        byte[] done() { return o.toByteArray(); }
    }

    /** Reads fields one by one; every malformed input ends in a PbError (never another exception). */
    static final class PbIn {
        private final byte[] b; private int p; private final int end;
        int field, wire;
        PbIn(byte[] b) { this(b, 0, b == null ? 0 : b.length); }
        PbIn(byte[] b, int off, int len) { this.b = b == null ? new byte[0] : b; p = off; end = off + len; }
        boolean next() {
            if (p >= end) return false;
            long t = varint();
            field = (int) (t >>> 3); wire = (int) (t & 7);
            if (field <= 0) throw new PbError("field number 0");
            return true;
        }
        long varint() {
            long v = 0; int s = 0;
            while (true) {
                if (p >= end) throw new PbError("varint cut short");
                int x = b[p++] & 0xFF; v |= (long) (x & 0x7F) << s;
                if ((x & 0x80) == 0) return v;
                s += 7; if (s >= 64) throw new PbError("varint too long");
            }
        }
        byte[] bytes() { int n = len(); byte[] o = new byte[n]; System.arraycopy(b, p, o, 0, n); p += n; return o; }
        String str() { return new String(bytes(), StandardCharsets.UTF_8); }
        /** A length-delimited field's reader (the bytes are stepped over here). */
        PbIn sub() { int n = len(); PbIn r = new PbIn(b, p, n); p += n; return r; }
        private int len() { long n = varint(); if (n < 0 || n > end - p) throw new PbError("length past the end"); return (int) n; }
        void skip() {
            switch (wire) {
                case 0: varint(); break;
                case 1: if (end - p < 8) throw new PbError("fixed64 cut short"); p += 8; break;
                case 2: len2(); break;
                case 5: if (end - p < 4) throw new PbError("fixed32 cut short"); p += 4; break;
                default: throw new PbError("wire type " + wire);
            }
        }
        private void len2() { int n = len(); p += n; }
        /** A repeated uint32 field, packed (wire 2) or not (wire 0), added to out. */
        void uints(List<Integer> out) {
            if (wire == 0) { out.add((int) varint()); return; }
            if (wire != 2) { skip(); return; }
            PbIn r = sub(); while (r.p < r.end) out.add((int) r.varint());
        }
    }

    static final class PbError extends RuntimeException { PbError(String m) { super(m); } }

    // ------------------------------------------------------------------ the messages the H10 memory recording needs

    /** PbPFtpOperation {1 command, 2 path} (the command is written even when it is GET = 0). */
    static byte[] op(int command, String path) { return new PbOut().u(1, command).str(2, path).done(); }

    /** PbPFtpRequestStartRecordingParams {1 sample_type, 2 recording_interval {3 seconds}, 3 sample_data_identifier}. */
    static byte[] startParams(int sampleType, int intervalS, String id) {
        byte[] dur = new PbOut().u(3, intervalS).done();
        PbOut o = new PbOut().u(1, sampleType).bytes(2, dur);
        if (id != null) o.str(3, id);
        return o.done();
    }

    static final class Status { boolean on; String id = ""; }

    /** PbRequestRecordingStatusResult; an empty reply = not recording (as the SDK). Throws PbError when unreadable. */
    static Status parseStatus(byte[] v) {
        Status s = new Status();
        PbIn r = new PbIn(v);
        while (r.next()) {
            if (r.field == 1 && r.wire == 0) s.on = r.varint() != 0;
            else if (r.field == 2 && r.wire == 2) s.id = r.str();
            else r.skip();
        }
        return s;
    }

    static final class Entry {
        String name = ""; long size = -1;
        /** created as written by the H10 (yyyy-mm-dd hh:mm:ss, its own clock, zone unknown), "" when absent. */
        String created = "";
        boolean dir() { return name.endsWith("/"); }
    }

    /** PbPFtpDirectory. Throws PbError when unreadable. */
    static List<Entry> parseDir(byte[] v) {
        List<Entry> out = new ArrayList<Entry>();
        PbIn r = new PbIn(v);
        while (r.next()) {
            if (r.field != 1 || r.wire != 2) { r.skip(); continue; }
            PbIn e = r.sub(); Entry x = new Entry();
            while (e.next()) {
                if (e.field == 1 && e.wire == 2) x.name = e.str();
                else if (e.field == 2 && e.wire == 0) x.size = e.varint();
                else if (e.field == 3 && e.wire == 2) x.created = dateTime(e.sub());
                else e.skip();
            }
            out.add(x);
        }
        return out;
    }

    /** PbSystemDateTime as text (its own clock; trusted flag added when false). */
    static String dateTime(PbIn r) {
        long[] d = new long[3], t = new long[3]; boolean trusted = true, any = false;
        while (r.next()) {
            if (r.field == 1 && r.wire == 2) { PbIn x = r.sub(); while (x.next()) { if (x.wire == 0 && x.field >= 1 && x.field <= 3) { d[x.field - 1] = x.varint(); any = true; } else x.skip(); } }
            else if (r.field == 2 && r.wire == 2) { PbIn x = r.sub(); while (x.next()) { if (x.wire == 0 && x.field >= 1 && x.field <= 3) { t[x.field - 1] = x.varint(); any = true; } else x.skip(); } }
            else if (r.field == 3 && r.wire == 0) trusted = r.varint() != 0;
            else r.skip();
        }
        if (!any) return "";
        return String.format(java.util.Locale.UK, "%04d-%02d-%02d %02d:%02d:%02d%s", d[0], d[1], d[2], t[0], t[1], t[2], trusted ? "" : " (untrusted)");
    }

    static final class Samples {
        long intervalMs = 1000L;
        int[] hr = new int[0], rr = new int[0];
        boolean hasRr = false;
        int hrOffline = 0, pauses = 0, lists = 0;
        /** The values the recording holds: rr when the file has rr_samples (as the SDK), else heart rate. */
        int[] values() { return hasRr ? rr : hr; }
        String kind() { return hasRr ? "R-R" : "HR"; }
    }

    /** PbExerciseSamples (SAMPLES.BPB). Throws PbError when unreadable. */
    static Samples parseSamples(byte[] v) {
        Samples s = new Samples();
        List<Integer> hr = new ArrayList<Integer>(), rr = new ArrayList<Integer>();
        PbIn r = new PbIn(v);
        while (r.next()) {
            if (r.field == 1 && r.wire == 2) {
                PbIn d = r.sub(); long h = 0, m = 0, sec = 0, ms = 0;
                while (d.next()) { if (d.wire != 0) { d.skip(); continue; } long x = d.varint(); if (d.field == 1) h = x; else if (d.field == 2) m = x; else if (d.field == 3) sec = x; else if (d.field == 4) ms = x; }
                s.intervalMs = ((h * 60L + m) * 60L + sec) * 1000L + ms;
            } else if (r.field == 2 && (r.wire == 0 || r.wire == 2)) r.uints(hr);
            else if (r.field == 3 && r.wire == 2) { s.hrOffline++; r.skip(); }
            else if (r.field == 28 && r.wire == 2) {
                s.hasRr = true; PbIn x = r.sub();
                while (x.next()) { if (x.field == 1 && (x.wire == 0 || x.wire == 2)) x.uints(rr); else x.skip(); }
            }
            else if (r.field == 29 && r.wire == 2) { s.lists++; r.skip(); }
            else if (r.field == 30 && r.wire == 2) { s.pauses++; r.skip(); }
            else r.skip();
        }
        s.hr = toArray(hr); s.rr = toArray(rr);
        return s;
    }

    static int[] toArray(List<Integer> v) { int[] o = new int[v.size()]; for (int i = 0; i < o.length; i++) o[i] = v.get(i); return o; }

    static String hex(byte[] v, int max) {
        if (v == null) return "null";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length && i < max; i++) { if (i > 0) sb.append(' '); sb.append(String.format("%02X", v[i] & 0xFF)); }
        if (v.length > max) sb.append(" ...(").append(v.length).append(" bytes)");
        return sb.toString();
    }
}
