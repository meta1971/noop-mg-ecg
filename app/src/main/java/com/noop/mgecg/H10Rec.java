package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (H10MEMFIX) an old recording that cannot be read whole no longer blocks the memory backup: the bytes that came are kept on the phone (h10_mem_raw_<name>.bin, H10MemRaw), and at START such a recording (its fetch ran past its listed size into filler, or all its listed bytes came and it failed the same way on 2 connections) is removed with the existing remove request and a new one starts; the belt is told to stop sending first (the existing interrupt frame) and a reply that begins with left-over frames is asked again; note151 says it in plain words. A failed link never counts.
// FILE VERSION 0.147.0 (19 Dec 2026): (H1) NAMED for this build (19 Dec H10MEM failure, audit_stable M5 + M6): (1) every reconnect of a recording session asks the recording status (before, a reconnect under 60 s assumed the H10 recorded on; 19 Dec it had ended its recording at a 3-s link loss, and STOP found 60 B); the existing branch 'the H10 stopped this session's recording by itself' then fetches it and starts a new one; under 60 s nothing is fetched while it records (unchanged). The first link after a START (also after a process start) already asked it. (2) a GET that receives more than its file's listed size plus one frame fails ('reply longer than the file'); the first 3 MORE frames of a GET, the frame-timeout line and the STOP-limit line now say frames / bytes received. Nothing else changed (DayLogActivity untouched). (H1FIX, REVIEW) the GET size rule only for a recording that has ended (STOP, or stopped by itself), not for the mid-recording fetch (REVIEW-FREEZE F6: the file may grow); the listed sizes cleared at each new listing (REVIEW-CODE NIT-16).
// FILE VERSION 0.139.0 (14 Dec 2026, H10 memory backup): NEW, the owner's go-ahead of 14 Dec 10:56. THE PROBLEM: he cannot keep the phone on him at work, and the H10 sends its ECG,
// accelerometer and R-R live only, so whatever it measures while the phone is out of range is lost. THE FIX: the H10 can record ONE exercise (R-R intervals, or heart rate every 1 s)
// to its own memory, which goes on while the link is down; this class runs that recording over the H10's file-transfer service (H10Psftp: frames, messages, protobuf):
//   START (after the ECG stream is up and the accelerometer has settled; not in a preview): status query; an old exercise on the H10 is fetched first (stopped first when an app
//     recording 'MGH...' is still running; written, read back and, when it is this app's own, removed); then an R-R recording is started (exercise id 'MGH<unix s>'; heart rate
//     every 1 s when the H10 refuses R-R). Every step is one 'H10MEM' line in h10_log.
//   RECONNECT after a gap of 60 s or more without live data: status query; the exercise is fetched (the H10 may refuse that while it records: then it is left for STOP) and the
//     beats not yet in the file are appended. Nothing is removed while it records.
//   STOP (the link still up): stop the recording, list, fetch, write h10_rr_rec_<exercise start s>.csv, read it back (same samples, values and times), then remove the
//     exercise from the H10; at most STOP_MS, then the recorder closes the link as before. STOP with the H10 out of reach: the recording runs on and the next START fetches it.
//   Nothing else on the phone is touched: the live files (h10_ecg_, h10_rr_, h10_acc_, h10_events_, h10_log_) are written as before; the new file sits beside them and is only
//     ever appended to (FileWriter with append): it is never emptied, renamed or deleted.
// THE FILE: h10_rr_rec_<s>.csv, <s> = the exercise's start (phone clock when the H10 accepted the start; for an older app exercise the second in its id 'MGH<s>').
//   R-R: phone_ms,rr_ms,source   one line per beat: phone_ms = start + the sum of the R-R intervals up to and including this one, rr_ms as recorded, source = rec.
//   HR:  phone_ms,bpm,source     one line per sample: phone_ms = start + i x the recording interval.
//   Start unknown (not this app's exercise and no id to read it from): first column ms_from_start, file named after the fetch second.
//   The last column is text, so the readers of h10_rr_ files (H10Hrv, NightHrvCheck, SummaryExport: phone_ms first, rr_ms LAST) skip every line of it: the recorded beats never mix
//   with the live ones by accident; a tool that wants to fill the gaps reads the new file on purpose.
// Pure Java (no Android classes; the recorder supplies the link through Port), tested off the phone (H10RecTest). Every method is called inside the recorder's lock.
// NOT RUN ON AN H10: the protocol is the Polar SDK's (H10Psftp's header); the first real session's h10_log lines decide.

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.UUID;

final class H10Rec {

    /** What the recorder gives this class: the H10 link, the log, the files folder, the saved settings. */
    interface Port {
        /** Switch on notifications of characteristic ch of the file service (its notification switch is written). False = not taken now (tried again on the next tick). */
        boolean notifyOn(UUID ch);
        /** Write one frame to the request characteristic (withResponse: the interrupt frame). False = not taken now (tried again on the next tick). */
        boolean write(byte[] frame, boolean withResponse);
        void log(String s);
        File dir();
        String get(String key);
        void put(String key, String value);
        /** The STOP sequence is over (done, failed or out of time): the recorder may close the link now. */
        void stopDone();
    }

    static final String PREFIX = "h10_rr_rec_", SUFFIX = ".csv", SOURCE = "rec", ID_PREFIX = "MGH";
    /** A reconnect after at least this long without live data fetches the exercise. */
    static final long GAP_MS = 60000L;
    /** The STOP sequence gets at most this long before the recorder closes the link anyway. */
    static final long STOP_MS = 120000L;
    /** The STOP sequence starts this long after STOP, so the ECG / ACC stop writes go first (the 0.137.0 recorder closed the link 600 ms after STOP). */
    static final long STOP_DELAY_MS = 600L;
    /** A write / notification switch must call back within this; a response frame must come within FRAME_MS of the previous one. */
    static final long WRITE_MS = 5000L, FRAME_MS = 30000L;      // the SDK waits 90 s per frame (A BlePsFtpClient.kt:800); 30 s keeps a stalled step well inside the 120-s STOP limit
    /** A write Android does not take is tried again on each tick, this many times, then the step fails (the link is busy). */
    static final int BUSY_TRIES = 10;
    /** START sequences per recording session (one per link at most); then the H10 memory is given up for the session. */
    static final int MAX_TRIES = 4;
    /** Recorder: begin this long after the ECG stream came up, once the accelerometer is not mid-setup (at most READY_MAX_MS). */
    static final long READY_MS = 4000L, READY_MAX_MS = 20000L;
    static final String K_ID = "rec_id", K_START = "rec_start_ms", K_KIND = "rec_kind";
    static final String K_FAIL = "rec_fail", K_NOTE = "rec_note";      // 0.151.0 H10MEMFIX: the last failed fetch (H10MemRaw.key), the plain words for the H10 card
    /** review 139: an exercise read as 0 samples is removed only when it is no bigger than this (an empty one: interval + empty R-R list = 7 bytes). */
    static final int EMPTY_MAX = 64;

    static final int OFF = 0, WAIT = 1, SETUP = 2, BUSY = 3, REC = 4, IDLE = 5, NOSUP = 6, PAIR = 7, REFUSED = 8, FOREIGN = 9, DONE = 10;
    static final String[] STATE_NAMES = { "off", "wait", "setup", "busy", "recording", "idle", "not supported", "needs pairing", "refused", "another recording", "done" };
    /** Sequences and their steps. */
    static final int PH_ENSURE = 1, PH_MID = 2, PH_STOP = 3;
    static final int ST_STATUS = 1, ST_STOPREC = 2, ST_LIST = 3, ST_GET = 4, ST_REMOVE = 5, ST_START_RR = 6, ST_START_HR = 7;

    private final Port port;
    private final TimeZone tz;

    int state = OFF;
    String why = "";
    private boolean link = false;                 // the file service's notifications are on, on this link
    private int mtu = H10Psftp.ATT_MTU_DEFAULT;
    private long gapMs = -1L;
    // this session's exercise
    String sessionId = null; long sinceMs = 0L; boolean sessionRr = true;
    // the result shown on the panel
    int fetchedValues = -1; String fetchedKind = ""; String lastFile = ""; long lastFetchMs = 0L; boolean lastRemoved = false; String lastNote = "";
    // the running sequence
    private int phase = 0, step = 0, tries = 0;
    private boolean startAfter = false, mayRemove = false;
    private final List<String> dirs = new ArrayList<String>();
    private final List<String> found = new ArrayList<String>();
    private int foundAt = 0;
    private H10Psftp.Status status = null;
    private boolean oursKnown = false; private long oursStartMs = 0L; private boolean oursStartKnown = false; private String oursWhy = "";
    // the running transaction (one at a time)
    private List<byte[]> txFrames = null; private int txAt = 0, txBusy = 0; private H10Psftp.Rx rx = null; private long txDeadline = 0L; private String txWhat = "";
    private boolean writeOpen = false; private long writeAt = 0L;
    private UUID cccdWant = null; private boolean cccdOpen = false; private long cccdAt = 0L; private int cccdBusy = 0, cccdStage = 0;      // stage 0: the request characteristic's switch is due, 1: device-to-host's, 2: both done
    private int strays = 0, d2h = 0;
    // STOP
    boolean stopActive = false; private long stopDeadline = 0L, stopNotBefore = 0L, stopAckMs = 0L; private boolean stopSeqStarted = false;
    private boolean pairFailed = false;

    /** tz: the zone of the panel's HH:MM (null = the phone's zone at each call). */
    H10Rec(Port port, TimeZone tz) { this.port = port; this.tz = tz; }

    // ------------------------------------------------------------------ pure rules the recorder uses

    /** Begin on this link? The ECG stream has been up READY_MS and the accelerometer is not mid-setup, or it has been up READY_MAX_MS. */
    static boolean ready(long upMs, long now, boolean accBusy) { return upMs > 0L && (now - upMs >= READY_MAX_MS || (now - upMs >= READY_MS && !accBusy)); }
    /** Does a reconnect after this gap fetch the exercise? (gap -1 = the first link of the session.) */
    static boolean fetchAfterGap(long gap) { return gap >= GAP_MS; }
    /** An authentication / encryption refusal (Android's GATT status numbers): the H10 wants to be paired. */
    static boolean authStatus(int s) { return s == 5 || s == 8 || s == 15 || s == 137; }
    static String newId(long nowMs) { return ID_PREFIX + (nowMs / 1000L); }
    /** The unix second in an id 'MGH<s>' (2023-2031), or -1. */
    static long idSecond(String id) {
        if (id == null || !id.startsWith(ID_PREFIX)) return -1L;
        try { long s = Long.parseLong(id.substring(ID_PREFIX.length())); return s >= 1672531200L && s <= 1924992000L ? s : -1L; } catch (Exception e) { return -1L; }
    }

    // ------------------------------------------------------------------ the recorder's calls

    /** START of a recording session (or a preview turned into one): nothing is sent until begin(). */
    void start(long now) {
        reset();
        state = WAIT;
        if (H10MemRaw.cleared(nz(port.get(K_NOTE)))) put151(K_NOTE, "");      // 0.151.0 H10MEMFIX: said for one session
        log("ON (setting 'H10 memory backup'): after the ECG is up the H10 records R-R to its own memory; fetched after a gap of " + (GAP_MS / 1000) + " s or more and at STOP");
    }

    /** Everything back to OFF (no session). */
    void reset() {
        state = OFF; why = ""; link = false; mtu = H10Psftp.ATT_MTU_DEFAULT; gapMs = -1L;
        sessionId = null; sinceMs = 0L; sessionRr = true;
        fetchedValues = -1; fetchedKind = ""; lastFile = ""; lastFetchMs = 0L; lastRemoved = false; lastNote = "";
        endSeq(); tries = 0; abortTx(); writeOpen = false; cccdWant = null; cccdOpen = false; cccdStage = 0; cccdBusy = 0; strays = 0; d2h = 0;
        stopActive = false; stopDeadline = 0L; stopNotBefore = 0L; stopAckMs = 0L; stopSeqStarted = false; pairFailed = false;
    }

    boolean active() { return state != OFF; }

    /** The link carries the ECG and the accelerometer has settled: start (or check) the H10 memory on this link. gap = ms without live data before this link (-1: first link). */
    void begin(long now, boolean hasService, int attMtu, long gap, boolean bonded) {
        if (state == OFF || state == NOSUP || state == REFUSED || state == FOREIGN || state == DONE || stopActive) return;
        mtu = attMtu; gapMs = gap; link = false; cccdStage = 0; cccdBusy = 0;
        againN151 = 0;      // 0.151.0 H10MEMFIX
        if (state == PAIR && !bonded) { log("not tried on this link: the H10 is still not paired with the phone"); return; }
        if (!hasService) { give(NOSUP, "the H10 has no file service (0xFEEE)"); return; }
        // was: if (state == REC && gap >= 0L && !fetchAfterGap(gap)) { log("back after " + (gap / 1000) + " s without live data: nothing to fetch (under " + (GAP_MS / 1000) + " s); the H10 records on"); return; }      // 0.147.0 H1 (was)
        if (state == REC && gap >= 0L && !fetchAfterGap(gap)) log("back after " + (gap / 1000) + " s without live data: asking the recording status (under " + (GAP_MS / 1000) + " s nothing is fetched while it records)");      // 0.147.0 H1: always asked after a reconnect: 19 Dec the H10 ended its recording at a 3-s link loss and the app assumed it recorded on (audit_stable M5)
        if (state != REC && ++tries > MAX_TRIES) { give(REFUSED, "gave up after " + MAX_TRIES + " tries in this session (" + why + ")"); return; }
        log("link ready (ATT MTU " + mtu + ", frames of " + H10Psftp.frameSize(mtu) + " bytes" + (gap >= 0 ? ", " + (gap / 1000) + " s without live data before it" : ", first link") + (bonded ? ", paired" : ", not paired") + ")");
        phase = PH_ENSURE; step = 0; state = SETUP;
        setup(now);
    }

    /** The notification switch of ch called back. */
    void onNotifySwitch(UUID ch, int st, long now) {
        if (!cccdOpen || cccdWant == null || !cccdWant.equals(ch)) return;
        cccdOpen = false; cccdWant = null;
        boolean mtuCh = H10Psftp.MTU.equals(ch);
        if (st != 0) {
            if (authStatus(st)) { pairFailed = true; give(PAIR, "the H10 refused the file service's notifications (status " + st + "): it wants to be paired with this phone (accept Android's pairing request, or pair it in the Bluetooth settings)"); return; }
            if (mtuCh) { failSeq("notifications of the request characteristic refused (status " + st + ")"); return; }
            log("device-to-host notifications refused (status " + st + "): not needed, carrying on");
        }
        if (mtuCh) { cccdStage = 1; setup(now); return; }
        cccdStage = 2; link = true;
        log("file service ready");
        advance(now);
    }

    /** A write on the request characteristic called back. */
    void onWritten(int st, long now) {
        if (!writeOpen) return;
        writeOpen = false;
        if (txFrames == null) return;                                       // the interrupt frame, or a transaction that has already ended
        if (st != 0) {
            if (authStatus(st)) { pairFailed = true; abortTx(); give(PAIR, "the H10 refused a request (write status " + st + "): it wants to be paired with this phone"); return; }
            txFail(200, "write status " + st, now); return;
        }
        if (txAt < txFrames.size()) pump(now);
        else txDeadline = now + FRAME_MS;
    }

    /** A notification of the file service (the request characteristic: response frames; device-to-host: logged, not used). */
    void onNotify(UUID ch, byte[] v, long now) {
        if (H10Psftp.D2H.equals(ch)) { if (d2h++ < 3) log("device-to-host notification (not used): " + H10Psftp.hex(v, 24)); return; }
        if (clr151) clrLast151 = now;      // 0.151.0 H10MEMFIX: the belt is still sending
        if (rx == null) { if (strays++ < 3) log("frame with no request waiting (dropped): " + H10Psftp.hex(v, 16)); return; }
        int r = rx.feed(v);
        // was: if (r == H10Psftp.Rx.MORE) { txDeadline = now + FRAME_MS; return; }      // 0.147.0 H1 (was)
        if (r == H10Psftp.Rx.MORE) { txDeadline = now + FRAME_MS; more147(v); if (tooLong147()) txFail(200, "reply longer than the file (" + rx.size() + " bytes in " + rx.frames + " frames for a file listed at " + listed147() + " bytes)", now); return; }      // 0.147.0 H1: a GET may not run past its listed size + one frame (audit_stable M6)
        if (r == H10Psftp.Rx.DONE) { txDone(now); return; }
        if (again151(v, now)) return;      // 0.151.0 H10MEMFIX: a reply that begins with a left-over frame of an earlier fetch: asked again
        if (rx.interrupt && !writeOpen) { if (port.write(H10Psftp.INTERRUPT.clone(), true)) { writeOpen = true; writeAt = now; log("interrupt frame sent (a response frame was lost)"); } }
        txFail(rx.error, rx.why, now);
    }

    /** Once a second while the session runs: timeouts, writes that were not taken, the STOP start and the STOP time limit. */
    void tick(long now) {
        if (state == OFF) return;
        if (writeOpen && now - writeAt > WRITE_MS) { writeOpen = false; if (txFrames != null) { txFail(200, "a write did not call back in " + (WRITE_MS / 1000) + " s", now); return; } }
        if (cccdOpen && now - cccdAt > WRITE_MS) { cccdOpen = false; cccdWant = null; failSeq("the notification switch did not call back in " + (WRITE_MS / 1000) + " s"); return; }
        // was: if (stopActive && now > stopDeadline) { abortTx(); finishStop("not finished in " + (STOP_MS / 1000) + " s: what is on the H10 stays there; the next START fetches it"); return; }      // 0.147.0 H1 (was)
        if (stopActive && now > stopDeadline) partial151("the STOP limit");      // 0.151.0 H10MEMFIX
        if (stopActive && now > stopDeadline) { String got = rxInfo147(); abortTx(); finishStop("not finished in " + (STOP_MS / 1000) + " s" + got + ": what is on the H10 stays there; the next START fetches it"); return; }      // 0.147.0 H1: the STOP-limit line says what the running step had received (audit_stable M6)
        if (clr151) { clear151(now); return; }      // 0.151.0 H10MEMFIX
        if (stopActive && !stopSeqStarted && phase == 0 && txFrames == null && !cccdOpen && now >= stopNotBefore) { startStopSeq(now); return; }
        if (state == SETUP && !cccdOpen && !link) { setup(now); return; }
        if (txFrames != null && !writeOpen && txAt < txFrames.size()) { pump(now); return; }
        // was: if (rx != null && txFrames != null && txAt >= txFrames.size() && !writeOpen && now > txDeadline) txFail(108, "no response in " + (FRAME_MS / 1000) + " s", now);      // 0.147.0 H1 (was)
        if (rx != null && txFrames != null && txAt >= txFrames.size() && !writeOpen && now > txDeadline) txFail(108, "no response in " + (FRAME_MS / 1000) + " s" + rxInfo147(), now);      // 0.147.0 H1: with frames / bytes received
    }

    /** The link closed (reconnect, STOP, failure). True when a STOP sequence was cut off by it (the recorder then closes as before). */
    boolean linkGone(long now) {
        partial151("the link closed");      // 0.151.0 H10MEMFIX: what had come is kept (a closed link never counts against the recording)
        boolean wasBusy = txFrames != null || cccdOpen || state == SETUP || state == BUSY;
        abortTx(); writeOpen = false; cccdWant = null; cccdOpen = false; cccdStage = 0; cccdBusy = 0; link = false;
        mtu = H10Psftp.ATT_MTU_DEFAULT;      // review 139: the next link's MTU is not known until begin(); a STOP before it sends 20-byte frames (safe on any link)
        if (stopActive) { stopActive = false; endSeq(); state = DONE; lastNote = "link closed before the STOP sequence ended: what is on the H10 stays there; the next START fetches it"; log("STOP: " + lastNote); return true; }
        if (wasBusy) { log("link closed during a step: tried again on the next link"); endSeq(); state = sessionId != null ? REC : IDLE; }
        return false;
    }

    /** STOP pressed with the link up. True = this class runs the STOP sequence and calls port.stopDone() when it is over; false = nothing to do (close as before). */
    boolean atStop(long now) {
        if (stopActive) return true;
        boolean ours = sessionId != null && (state == REC || state == BUSY || state == SETUP || state == IDLE);
        boolean inFlight = state == BUSY || state == SETUP;
        if (!ours && !inFlight) {
            if (state != OFF) log("STOP: nothing to stop on the H10 (" + STATE_NAMES[state] + ")");
            return false;
        }
        stopActive = true; stopDeadline = now + STOP_MS; stopNotBefore = now + STOP_DELAY_MS; stopSeqStarted = false;
        log("STOP: " + (ours ? "stopping the H10 memory recording and fetching it" : "letting the running step end") + " before the link closes (at most " + (STOP_MS / 1000) + " s)");
        return true;
    }

    /** The recorder stopped by another path (a failure) while this session's recording runs on the H10: one log line; the next START fetches it. A STOP sequence is left to linkGone. */
    void recorderStopped() {
        if (stopActive || state == OFF || state == DONE) return;
        if (sessionId != null) { lastNote = "the recorder stopped with " + sessionId + " still recording on the H10: the next START fetches it"; log(lastNote); }
        endSeq(); abortTx(); state = DONE;
    }

    /** STOP with the H10 out of reach (no link): one log line. */
    void unreachableAtStop() {
        if (sessionId != null) { lastNote = "STOP with the H10 out of reach: its memory recording " + sessionId + " runs on; the next START fetches it"; log(lastNote); }
        state = DONE;
    }

    // ------------------------------------------------------------------ the panel line

    boolean show() { return state != OFF; }

    String statusLine(long now) {
        String fetched = fetchedValues < 0 ? "" : "fetched " + fetchedValues + ("R-R".equals(fetchedKind) ? " beats" : " HR samples") + (lastFetchMs > 0 ? " at " + hhmm(lastFetchMs) : "");
        switch (state) {
            case WAIT: return "H10 memory: waiting for the ECG link";
            case SETUP: case BUSY:
                if (stopActive) return "H10 memory: STOP: saving the H10's recording (" + stepName() + ")";
                return "H10 memory: " + stepName() + (sessionId != null ? " (recording since " + hhmm(sinceMs) + ")" : "");
            case REC: return "H10 memory: recording since " + hhmm(sinceMs) + (sessionRr ? "" : " (HR every 1 s)") + (fetched.isEmpty() ? "" : "; " + fetched);
            case IDLE: return "H10 memory: " + (sessionId != null ? "recording since " + hhmm(sinceMs) + "; " : "") + "tried again on the next link (" + why + ")";
            case NOSUP: return "H10 memory: not supported (" + why + ")";
            case PAIR: return "H10 memory: not supported until the H10 is paired with this phone";
            case REFUSED: return "H10 memory: refused (" + why + ")";
            case FOREIGN: return "H10 memory: another recording is running on the H10: left alone (" + why + ")";
            case DONE: return "H10 memory: " + (fetched.isEmpty() ? "nothing fetched" : fetched + (lastFile.isEmpty() ? "" : " to " + lastFile) + (lastRemoved ? ", removed from the H10" : ", kept on the H10"))
                    + (lastNote.isEmpty() ? "" : " (" + lastNote + ")");
            default: return "H10 memory: off";
        }
    }

    private String stepName() {
        if (state == SETUP) return "switching on the file service";
        switch (step) {
            case ST_STATUS: return "asking the recording status";
            case ST_STOPREC: return "stopping the recording";
            case ST_LIST: return "listing the H10's files";
            case ST_GET: return "fetching the exercise";
            case ST_REMOVE: return "removing the fetched exercise";
            case ST_START_RR: case ST_START_HR: return "starting the recording";
            default: return "working";
        }
    }

    String hhmm(long ms) { SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.UK); f.setTimeZone(tz != null ? tz : TimeZone.getDefault()); return f.format(new Date(ms)); }

    // ------------------------------------------------------------------ the notification switches

    /** The two notification switches (request characteristic, then device-to-host, as the SDK switches both on), one at a time; then the sequence goes on. */
    private void setup(long now) {
        if (state != SETUP || cccdOpen) return;
        if (link) { advance(now); return; }
        UUID want = cccdStage == 0 ? H10Psftp.MTU : H10Psftp.D2H;
        if (port.notifyOn(want)) { cccdWant = want; cccdOpen = true; cccdAt = now; cccdBusy = 0; return; }
        if (++cccdBusy > BUSY_TRIES) { cccdBusy = 0; failSeq("the notification switch was not taken (" + BUSY_TRIES + " tries)"); }
    }

    // ------------------------------------------------------------------ the sequences

    /** Next step of the running sequence (or its start). */
    private void advance(long now) {
        if (txFrames != null) return;
        if (stopActive && phase == PH_ENSURE && step == 0) { endSeq(); state = sessionId != null ? REC : IDLE; afterSeq(now); return; }      // STOP came before the sequence began
        if (!link) { state = SETUP; setup(now); return; }
        state = BUSY;
        if (phase == PH_STOP) { stopSeqStarted = true; }
        if (step == 0) {
            if (phase == PH_STOP) { step = ST_STOPREC; query(H10Psftp.Q_STOP_RECORDING, null, "stop recording", now); }
            else { step = ST_STATUS; query(H10Psftp.Q_RECORDING_STATUS, null, "recording status", now); }
            return;
        }
        if (step == ST_LIST) {
            if (!dirs.isEmpty()) { String d = dirs.remove(0); request(H10Psftp.OP_GET, d, "list " + d, now); return; }
            afterList(now); return;
        }
        if (step == ST_GET) {
            if (foundAt < found.size() && known151(found.get(foundAt), now)) return;      // 0.151.0 H10MEMFIX: known from an earlier connection to run on past its size, raw copy on the phone: not fetched again
            if (foundAt < found.size()) { request(H10Psftp.OP_GET, found.get(foundAt), "fetch " + found.get(foundAt), now); return; }
            afterFetches(now); return;
        }
    }

    private void txDone(long now) {
        byte[] b = rx.bytes(); String what = txWhat; int frames = rx.frames;
        last151 = b; lastWhy151 = "";      // 0.151.0 H10MEMFIX
        endTx();
        try { onResult(true, 0, b, what, frames, now); }
        catch (H10Psftp.PbError e) { onResult(false, H10Psftp.E_INVALID_CONTENT, b, what + " (unreadable reply: " + e.getMessage() + ")", frames, now); }
    }

    private void txFail(int err, String w, long now) {
        String what = txWhat; int frames = rx == null ? 0 : rx.frames;
        last151 = rx == null ? new byte[0] : rx.bytes(); lastWhy151 = w;      // 0.151.0 H10MEMFIX
        endTx();
        log("error: " + what + ": " + w);
        onResult(false, err, null, what, frames, now);
    }

    /** One transaction's result drives the sequence. */
    private void onResult(boolean ok, int err, byte[] b, String what, int frames, long now) {
        switch (step) {
            case ST_STATUS: {
                if (!ok) {
                    if (err == H10Psftp.E_NOT_IMPLEMENTED) { give(NOSUP, "the H10 does not record to its memory (status query: NOT_IMPLEMENTED)"); return; }
                    failSeq("status query: " + H10Psftp.errName(err)); return;
                }
                status = H10Psftp.parseStatus(b);
                ended151 = !status.on;      // 0.151.0 H10MEMFIX: only a recording that has ended may be removed
                log("status: recording " + (status.on ? "ON" : "off") + (status.id.isEmpty() ? "" : ", exercise " + status.id) + (b.length == 0 ? " (empty reply)" : ""));
                decideAfterStatus(now); return;
            }
            case ST_STOPREC: {
                stopAckMs = now;
                if (ok) ended151 = true;      // 0.151.0 H10MEMFIX
                if (ok) log("recording stopped" + (sessionId != null ? " (" + sessionId + ")" : ""));
                else log("stop recording answered " + H10Psftp.errName(err) + ": listing the files anyway");
                step = ST_LIST; dirs.clear(); dirs.add("/"); found.clear(); foundAt = 0;
                size147.clear();      // 0.147.0 H1FIX (REVIEW-CODE NIT-16): a new listing starts with no listed sizes
                advance(now); return;
            }
            case ST_LIST: {
                if (!ok) {
                    if (err == H10Psftp.E_NO_SUCH_FILE) { advance(now); return; }
                    listFailed("listing the files: " + H10Psftp.errName(err), now); return;
                }
                String dir = what.startsWith("list ") ? what.substring(5) : "/";
                List<H10Psftp.Entry> es = H10Psftp.parseDir(b);
                StringBuilder sb = new StringBuilder();
                for (H10Psftp.Entry e : es) {
                    sb.append(' ').append(e.name).append(e.dir() ? "" : "(" + e.size + " B" + (e.created.isEmpty() ? "" : ", created " + e.created) + ")");
                    if (e.dir() && dir.length() + e.name.length() < 120 && depth(dir) < 3 && dirs.size() < 32) dirs.add(dir + e.name);
                    // was: else if (!e.dir() && "SAMPLES.BPB".equals(e.name)) found.add(dir + e.name);      // 0.147.0 H1 (was)
                    else if (!e.dir() && "SAMPLES.BPB".equals(e.name)) { found.add(dir + e.name); size147.put(dir + e.name, e.size); }      // 0.147.0 H1: the listed size kept for the GET's size rule
                }
                log("files in " + dir + ":" + (es.isEmpty() ? " none" : sb.toString()));
                advance(now); return;
            }
            case ST_GET: {
                String path = found.get(foundAt);
                if (!ok) { fetchFailed(path, err, now); return; }
                H10Psftp.Samples s = H10Psftp.parseSamples(b);
                saveAndMaybeRemove(path, b.length, frames, s, now); return;
            }
            case ST_REMOVE: {
                String path = found.get(foundAt);
                if (raw151) { removed151(ok || err == H10Psftp.E_NO_SUCH_FILE, err, path, now); return; }      // 0.151.0 H10MEMFIX
                if (ok) {
                    lastRemoved = true; log("removed " + path + " from the H10 (fetched and checked first)");
                    if (oursKnown && port.get(K_ID) != null && !port.get(K_ID).isEmpty()) port.put(K_ID, "");
                } else log("error: " + path + " not removed: " + H10Psftp.errName(err) + " (the file on the phone is complete)");
                foundAt++; step = ST_GET; advance(now); return;
            }
            case ST_START_RR: case ST_START_HR: {
                boolean rr = step == ST_START_RR;
                if (ok) {
                    sessionId = pendingId; sinceMs = now; sessionRr = rr; state = REC; why = "";
                    port.put(K_ID, sessionId); port.put(K_START, Long.toString(now)); port.put(K_KIND, rr ? "RR" : "HR");
                    log("started: " + (rr ? "R-R" : "heart rate every 1 s") + " recording " + sessionId + " in the H10's memory at " + hhmm(now));
                    endSeq(); afterSeq(now); return;
                }
                if (rr && (err == H10Psftp.E_INVALID_PARAMETER || err == H10Psftp.E_NOT_IMPLEMENTED || err == H10Psftp.E_INVALID_COMMAND || err == H10Psftp.E_INVALID_CONTENT)) {
                    log("refused: R-R recording (" + H10Psftp.errName(err) + "): trying heart rate every 1 s");
                    step = ST_START_HR; startRecording(false, now); return;
                }
                String w = H10Psftp.errName(err) + (err == H10Psftp.E_DISK_FULL ? ": the H10's memory is full" : err == H10Psftp.E_BATTERY_LOW ? ": the H10's battery is low" : "");
                log("refused: the H10 did not start the recording (" + w + "); the ECG goes on without it");
                endSeq(); give(REFUSED, w); afterSeq(now); return;
            }
            default: return;
        }
    }

    private String pendingId = null;

    private void decideAfterStatus(long now) {
        H10Psftp.Status s = status;
        String prefId = nz(port.get(K_ID));
        boolean appId = idSecond(s.id) > 0L;
        if (phase == PH_ENSURE) {
            if (s.on && sessionId != null && sessionId.equals(s.id)) {
                state = REC;
                if (fetchAfterGap(gapMs) && !stopActive) { log("back after " + (gapMs / 1000) + " s without live data: fetching what the H10 recorded meanwhile"); phase = PH_MID; listFrom(now); return; }
                endSeq(); afterSeq(now); return;
            }
            if (s.on && (appId || (!prefId.isEmpty() && prefId.equals(s.id)))) {
                log("an older app recording (" + s.id + ") is still running: it is stopped, fetched and saved before a new one starts");
                ownership(s.id, prefId);
                startAfter = true; mayRemove = true; step = ST_STOPREC; query(H10Psftp.Q_STOP_RECORDING, null, "stop recording", now); return;
            }
            if (s.on) { log("another recording (" + (s.id.isEmpty() ? "no id" : s.id) + ") is running on the H10: left alone; no memory backup in this session"); endSeq(); give(FOREIGN, s.id.isEmpty() ? "no id" : s.id); afterSeq(now); return; }
            // not recording
            if (sessionId != null) { log("the H10 stopped this session's recording " + sessionId + " by itself (memory full or restarted): fetching it, then a new one starts"); ownership(sessionId, prefId); }
            else ownership(s.id, prefId);
            startAfter = true; mayRemove = true; listFrom(now); return;
        }
        endSeq(); afterSeq(now);
    }

    /** Who owns what the listing will find: this session's exercise (start = when the H10 accepted it), the app's saved one (prefs; start saved then), an app id 'MGH<s>'
     *  (start from the id), or nobody known (kept on the H10, start unknown). */
    private void ownership(String id, String prefId) {
        oursKnown = false; oursStartKnown = false; oursStartMs = 0L; oursWhy = "";
        if (sessionId != null && sessionId.equals(id)) { oursKnown = true; oursStartKnown = sinceMs > 0L; oursStartMs = sinceMs; oursWhy = "this session's exercise " + sessionId; return; }
        if (!prefId.isEmpty() && (id == null || id.isEmpty() || prefId.equals(id))) {
            long saved = parseLong(port.get(K_START));
            oursKnown = true; oursStartKnown = saved > 0L; oursStartMs = saved; oursWhy = "the app's exercise " + prefId + " (saved at its start)";
            if (!oursStartKnown && idSecond(prefId) > 0L) { oursStartKnown = true; oursStartMs = idSecond(prefId) * 1000L; }
            return;
        }
        if (idSecond(id) > 0L) { oursKnown = true; oursStartKnown = true; oursStartMs = idSecond(id) * 1000L; oursWhy = "the app's exercise " + id + " (start from its id)"; return; }
        oursWhy = "not this app's exercise (no saved record; id '" + nz(id) + "')";
    }

    // was: private void listFrom(long now) { step = ST_LIST; dirs.clear(); dirs.add("/"); found.clear(); foundAt = 0; state = BUSY; advance(now); }      // 0.147.0 H1FIX (was)
    private void listFrom(long now) { step = ST_LIST; dirs.clear(); dirs.add("/"); found.clear(); foundAt = 0; size147.clear(); state = BUSY; advance(now); }      // 0.147.0 H1FIX (NIT-16): a new listing starts with no listed sizes

    private void afterList(long now) {
        step = ST_GET; foundAt = 0;
        if (found.isEmpty()) {
            log("no exercise on the H10");
            if (phase == PH_MID) { log("nothing to fetch while it records: left for STOP"); }
            afterFetches(now); return;
        }
        if (found.size() > 1) { log(found.size() + " exercises on the H10: each is fetched and saved, none is removed"); oursKnown = false; }
        advance(now);
    }

    private void listFailed(String w, long now) {
        if (phase == PH_MID) { log("error: " + w + ": the fetch is left for STOP"); endSeq(); state = REC; afterSeq(now); return; }
        if (phase == PH_STOP) { endSeq(); finishStop(w + ": what is on the H10 stays there"); return; }
        failSeq(w + " (no new recording is started over an exercise that could not be listed)");
    }

    private void fetchFailed(String path, int err, long now) {
        if (heal151(path, H10MemRaw.kind(err, lastWhy151), now)) return;      // 0.151.0 H10MEMFIX
        if (phase == PH_MID) {
            log("the H10 refused the fetch of " + path + " while it records (" + H10Psftp.errName(err) + "): deferred to STOP");
            endSeq(); state = REC; afterSeq(now); return;
        }
        if (phase == PH_STOP) { log("error: fetch of " + path + " failed (" + H10Psftp.errName(err) + "): it stays on the H10"); foundAt++; advance(now); return; }
        failSeq("fetch of the old exercise " + path + " failed (" + H10Psftp.errName(err) + "); no new recording is started over it");
    }

    private void afterFetches(long now) {
        if (phase == PH_MID) { endSeq(); state = REC; afterSeq(now); return; }
        if (phase == PH_STOP) { endSeq(); finishStop(""); return; }
        if (startAfter && !stopActive) { step = ST_START_RR; startRecording(true, now); return; }
        endSeq(); state = sessionId != null ? REC : IDLE; afterSeq(now);
    }

    private void startRecording(boolean rr, long now) {
        pendingId = newId(now);
        query(H10Psftp.Q_START_RECORDING, H10Psftp.startParams(rr ? H10Psftp.SAMPLE_RR : H10Psftp.SAMPLE_HR, 1, pendingId), "start " + (rr ? "R-R" : "HR 1 s") + " recording " + pendingId, now);
    }

    /** The fetched exercise is written, read back, and removed only when it is the app's own and the file holds every sample (MID: never removed). */
    private void saveAndMaybeRemove(String path, int bytes, int frames, H10Psftp.Samples s, long now) {
        boolean ours = phase == PH_STOP ? (sessionId != null && found.size() == 1) : (oursKnown && found.size() == 1);
        long start; boolean startKnown;
        if (phase == PH_STOP || phase == PH_MID) { start = sinceMs; startKnown = sessionId != null && sinceMs > 0L; }
        else { start = oursStartMs; startKnown = oursStartKnown; }
        int[] v = s.values();
        long sum = 0L; for (int x : v) sum += x;
        long ref = phase == PH_STOP && stopAckMs > 0L ? stopAckMs : now;
        String cover = "";
        if (s.hasRr && startKnown && ref > start) cover = String.format(Locale.UK, "; R-R sum %s over %s since the start (%s not covered: strap off the skin, or beats the H10 did not keep)", dur(sum), dur(ref - start), dur(Math.max(0L, ref - start - sum)));
        log("fetched " + path + ": " + bytes + " bytes in " + frames + " frames, " + s.kind() + ", " + v.length + (s.hasRr ? " beats" : " samples") + ", interval " + s.intervalMs + " ms"
                + (s.hrOffline > 0 ? ", " + s.hrOffline + " offline ranges" : "") + (s.pauses > 0 ? ", " + s.pauses + " pauses" : "") + (s.lists > 0 ? ", " + s.lists + " extra sample lists (not read)" : "") + cover);
        Saved sv = save(port.dir(), s, start, startKnown, now);
        fetchedValues = v.length; fetchedKind = s.kind(); lastFetchMs = now; lastRemoved = false;
        // review 139: 0 samples read from a file that holds more than an empty exercise (sample lists this class does not read, or more than EMPTY_MAX bytes): nothing of it is on the phone
        boolean unread = v.length == 0 && (s.lists > 0 || bytes > EMPTY_MAX);
        if (!sv.ok || unread) {
            String w = !sv.ok ? "the file could not be written (" + sv.why + ")" : "no samples read from " + bytes + " bytes (a format this app does not read)";
            lastNote = "not removed: " + w;
            log("error: " + w + ": the exercise is NOT removed from the H10");
            // review 139: START must not start a new recording over an old exercise that is not safely on the phone (the H10 holds one exercise), as for a failed fetch
            if (sv.ok && heal151(path, "format", now)) return;      // 0.151.0 H10MEMFIX
            if (phase == PH_ENSURE) { failSeq("the old exercise " + path + " is not saved on the phone; no new recording is started over it"); return; }
            foundAt++; step = ST_GET; advance(now); return;
        }
        lastFile = sv.file;
        if (phase != PH_MID) { put151(K_FAIL, ""); if (!H10MemRaw.cleared(nz(port.get(K_NOTE)))) put151(K_NOTE, ""); }      // 0.151.0 H10MEMFIX: read whole and saved: nothing to say any more
        log(v.length == 0 ? "the exercise holds no samples: no file written" : "written " + sv.file + ": " + sv.appended + " new lines, " + sv.rows + " lines read back = " + v.length + " samples" + (startKnown ? "" : " (start unknown: first column = ms from the start)"));
        boolean removeOk = phase != PH_MID && mayRemoveNow() && ours && sv.rows == v.length;
        if (!removeOk) {
            String w = phase == PH_MID ? "it records on" : !ours ? (found.size() > 1 ? "more than one exercise" : oursWhy.isEmpty() ? "not this app's exercise" : oursWhy) : "the file does not hold every sample";
            if (phase != PH_MID) { lastNote = "kept on the H10: " + w; log("kept on the H10: " + w); }
            foundAt++; step = ST_GET; advance(now); return;
        }
        step = ST_REMOVE; request(H10Psftp.OP_REMOVE, path, "remove " + path, now);
    }

    private boolean mayRemoveNow() { return phase == PH_STOP || (phase == PH_ENSURE && mayRemove); }

    private void startStopSeq(long now) {
        stopSeqStarted = true; lastNote = "";
        if (sessionId == null) { finishStop("no recording of this session on the H10"); return; }
        phase = PH_STOP; step = 0; oursKnown = true; oursStartKnown = true; oursStartMs = sinceMs; oursWhy = "this session's exercise " + sessionId;
        advance(now);
    }

    /** A sequence ended normally: with STOP waiting, the STOP sequence starts now. */
    private void afterSeq(long now) {
        if (stopActive && !stopSeqStarted && now >= stopNotBefore) startStopSeq(now);
    }

    private void finishStop(String note) {
        endSeq();
        if (!note.isEmpty()) lastNote = note;
        state = DONE; stopActive = false;
        log("STOP sequence over" + (note.isEmpty() ? "" : ": " + note));
        port.stopDone();
    }

    /** A step failed: tried again on the next link (with STOP waiting: the STOP sequence follows on the next tick, or ends here when it was the one failing). */
    private void failSeq(String w) {
        why = w; endSeq(); abortTx();
        state = sessionId != null ? REC : IDLE;
        log("error: " + w + (state == IDLE ? ": tried again on the next link" : ""));
        if (stopActive && stopSeqStarted) finishStop(w);
    }

    private void give(int st, String w) {
        state = st; why = w; endSeq();
        log((st == NOSUP ? "not supported: " : st == PAIR ? "not available: " : st == REFUSED ? "refused: " : st == FOREIGN ? "left alone: " : "") + w + "; the ECG recording carries on without it");
        if (stopActive) finishStop(w);
    }

    // was: private void endSeq() { phase = 0; step = 0; startAfter = false; mayRemove = false; dirs.clear(); found.clear(); foundAt = 0; status = null; }      // 0.151.0 H10MEMFIX (was)
    private void endSeq() { phase = 0; step = 0; startAfter = false; mayRemove = false; dirs.clear(); found.clear(); foundAt = 0; status = null; clr151 = false; raw151 = false; ended151 = false; }      // 0.151.0 H10MEMFIX

    // ------------------------------------------------------------------ one transaction at a time

    private void query(int id, byte[] params, String what, long now) { send(H10Psftp.queryMsg(id, params), what, now); }
    private void request(int op, String path, String what, long now) { send(H10Psftp.requestMsg(H10Psftp.op(op, path)), what, now); }

    private void send(byte[] msg, String what, long now) {
        txFrames = H10Psftp.frames(msg, H10Psftp.frameSize(mtu)); txAt = 0; txBusy = 0; rx = new H10Psftp.Rx(); txWhat = what; txDeadline = now + FRAME_MS;
        msg151 = msg;      // 0.151.0 H10MEMFIX
        log("TX " + what + ": " + H10Psftp.hex(msg, 40) + " (" + txFrames.size() + " frame" + (txFrames.size() == 1 ? "" : "s") + ")");
        pump(now);
    }

    private void pump(long now) {
        if (txFrames == null || writeOpen || txAt >= txFrames.size()) return;
        if (port.write(txFrames.get(txAt), false)) { writeOpen = true; writeAt = now; txAt++; txBusy = 0; return; }
        if (++txBusy > BUSY_TRIES) txFail(202, "the link stayed busy (" + BUSY_TRIES + " tries)", now);
    }

    // 0.147.0 H1 begin
    /** The listed sizes of the SAMPLES.BPB files of the running listing (path -> bytes; -1 = not listed). */
    private final java.util.Map<String, Long> size147 = new java.util.HashMap<String, Long>();
    /** The listed size of the file the running GET fetches, or -1. */
    private long listed147() { if (step != ST_GET || foundAt >= found.size()) return -1L; Long s = size147.get(found.get(foundAt)); return s == null ? -1L : s; }
    /** A GET that has received more than its file's listed size plus one frame: the H10 is not sending that file (19 Dec: 118 s of MORE frames for a 60-B file hid until the STOP limit). */
    private boolean tooLong147() { long s = listed147(); return sizeRule147(phase) && rx != null && s >= 0L && rx.size() > s + H10Psftp.frameSize(mtu); }
    /** FIX-A (REVIEW-FREEZE F6): the 'longer than listed' rule applies only to a recording that has ended (the STOP fetch, or the fetch after the H10 stopped by itself); a fetch while it
     *  still records (PH_MID) may see the file grow between the listing and the GET, so there the rule is off. Pure. */
    static boolean sizeRule147(int phase) { return phase != PH_MID; }
    /** The first 3 MORE frames of a GET: one log line each with the frame header. */
    private void more147(byte[] v) { if (step == ST_GET && rx != null && rx.frames <= 3) log("RX " + txWhat + ": frame " + rx.frames + " MORE (" + H10Psftp.hex(v, 4) + "), " + rx.size() + " bytes so far" + (listed147() >= 0L ? " of " + listed147() + " listed" : "")); }
    /** " (fetch x: n frames, m bytes received)" for the running transaction, "" when none. */
    private String rxInfo147() { return rx == null ? "" : " (" + txWhat + ": " + rx.frames + " frames, " + rx.size() + " bytes received)"; }
    // 0.147.0 H1 end
    // 0.151.0 H10MEMFIX begin
    /** The belt is quiet when nothing came for QUIET_MS; it gets CLEAR_MS at most to become quiet. */
    static final long QUIET_MS = 1500L, CLEAR_MS = 10000L;
    /** A reply that begins with left-over frames is asked again at most this often in one sequence of a link. */
    static final int AGAIN_MAX = 2;
    private byte[] last151 = new byte[0]; private String lastWhy151 = "";      // what the last transaction received, and why it failed
    private boolean ended151 = false;             // the H10 said it is not recording (status off, or the stop accepted)
    private boolean raw151 = false;               // the running REMOVE is for a recording only its raw copy is kept of
    private int rawBytes151 = 0;
    private boolean clr151 = false, clrSent151 = false; private long clrAt151 = 0L, clrLast151 = 0L; private int againN151 = 0;
    private byte[] clrMsg151 = null; private String clrWhat151 = "";

    private void put151(String k, String v) { if (!nz(port.get(k)).equals(v)) port.put(k, v); }

    /** A GET cut short by the link or the STOP limit: its bytes are kept, nothing is counted. */
    private void partial151(String why) {
        if (rx == null || step != ST_GET || foundAt >= found.size() || rx.size() == 0) return;
        keep151(found.get(foundAt), rx.bytes(), why);
    }
    /** The raw copy on the phone, with its log line. */
    private H10MemRaw.Saved keep151(String path, byte[] b, String why) {
        H10MemRaw.Saved r = H10MemRaw.save(port.dir(), H10MemRaw.exerciseName(path), b);
        log(r.ok ? "raw copy of " + path + " (" + why + "): " + b.length + " bytes in " + r.file + (r.had ? " (already there)" : ", size and content checked") : "no raw copy of " + path + " (" + why + "): " + r.why);
        return r;
    }

    /** A fetch of an ended recording failed, or gave a format this app does not read: the bytes are kept in a file of their own; at START a recording that can never be fetched whole
     *  (H10MemRaw.mayClear) is then removed so that a new one can start. True = the removal has begun; false = the caller goes on as before (the recording stays on the H10). */
    private boolean heal151(String path, String kind, long now) {
        byte[] b = last151; last151 = new byte[0]; long size = listed147(); boolean past = "long".equals(kind);
        if (past && !H10MemRaw.filler(b, size)) kind = "more";      // what came past the listed size is not filler: it could be beats, so the recording is never removed for it
        H10MemRaw.Saved r = keep151(path, b, kind);
        boolean told = "format".equals(kind) || "unreadable".equals(kind);      // a whole reply: nothing more is coming
        if (past && !writeOpen && port.write(H10Psftp.INTERRUPT.clone(), true)) { writeOpen = true; writeAt = now; told = true; log("interrupt frame sent (the H10 sends more than the file)"); }
        if (phase == PH_MID) return false;
        String name = H10MemRaw.exerciseName(path), key = H10MemRaw.key(name, kind, b.length), prev = nz(port.get(K_FAIL));
        put151(K_FAIL, H10MemRaw.fault(kind) ? key : "");
        String when = when151(name);
        boolean ours = oursKnown && found.size() == 1;
        if (phase == PH_ENSURE && mayRemove && startAfter && !stopActive && H10MemRaw.mayClear(ours, ended151, r.ok, b.length, size, kind, prev, key)) {
            log("the recording cannot be fetched whole (" + kind + ("long".equals(kind) ? "" : ", the same on 2 connections") + "): its raw copy is on the phone; it is removed from the H10, then a new one starts");
            put151(K_NOTE, H10MemRaw.noteKept(when, b.length));
            step = ST_REMOVE; raw151 = true; rawBytes151 = b.length;
            startClear151(H10Psftp.requestMsg(H10Psftp.op(H10Psftp.OP_REMOVE, path)), "remove " + path, told, now);
            return true;
        }
        put151(K_NOTE, H10MemRaw.noteKept(when, r.ok ? b.length : 0));
        return false;
    }

    /** A recording whose fetch ran past its listed size on an earlier connection, still listed no bigger than the raw copy on the phone, is removed without a new fetch (the belt may
     *  go on sending until the link closes). The same conditions as heal151. */
    private boolean known151(String path, long now) {
        if (phase != PH_ENSURE || !mayRemove || !startAfter || stopActive || !ended151 || !oursKnown || found.size() != 1) return false;
        String name = H10MemRaw.exerciseName(path); int n = H10MemRaw.longBytes(nz(port.get(K_FAIL)), name); long size = listed147();
        if (n <= 0 || size < 0L || size > n || !H10MemRaw.held(port.dir(), name, n)) return false;
        log("the fetch of " + path + " ran past its size before; its raw copy (" + n + " bytes) is on the phone: it is removed from the H10, then a new one starts");
        step = ST_REMOVE; raw151 = true; rawBytes151 = n;
        request(H10Psftp.OP_REMOVE, path, "remove " + path, now);
        return true;
    }

    /** The H10 answered the removal of a recording whose raw copy is on the phone. */
    private void removed151(boolean ok, int err, String path, long now) {
        raw151 = false;
        String when = when151(H10MemRaw.exerciseName(path));
        if (!ok) {
            put151(K_NOTE, H10MemRaw.noteRefused(when, rawBytes151));
            failSeq(path + " not removed: " + H10Psftp.errName(err) + " (its raw copy is on the phone); no new recording is started over it"); return;
        }
        lastRemoved = true; put151(K_NOTE, H10MemRaw.noteCleared(when, rawBytes151)); put151(K_FAIL, ""); put151(K_ID, "");
        log("removed " + path + " from the H10 (it could not be read whole; raw copy kept)");
        foundAt++; step = ST_GET; advance(now);
    }

    /** "19 Dec 13:03" from an id 'MGH<s>', else "". */
    private String when151(String name) {
        long sec = idSecond(name); if (sec <= 0L) return "";
        SimpleDateFormat f = new SimpleDateFormat("d MMM HH:mm", Locale.UK); f.setTimeZone(tz != null ? tz : TimeZone.getDefault()); return f.format(new Date(sec * 1000L));
    }

    /** The first frame of a reply is not a first frame (23 Dec: a left-over frame of the fetch before, 3 min and one connection later): the belt is cleared and the same request goes
     *  out again, at most AGAIN_MAX times on a link. Status, listing, fetch and remove can be asked twice without harm; stop and start are not repeated. */
    private boolean again151(byte[] v, long now) {
        H10Psftp.Frame f = H10Psftp.parseFrame(v);
        if (f == null || rx == null || rx.frames != 1 || rx.error != H10Psftp.E_LOST_FRAME && rx.error != 200 || (f.seq == 0 && f.next == 0) || againN151 >= AGAIN_MAX || msg151 == null) return false;
        if (step != ST_STATUS && step != ST_LIST && step != ST_GET && step != ST_REMOVE) return false;
        againN151++;
        byte[] m = msg151; String what = txWhat;
        log("a left-over frame came before the reply (sequence " + f.seq + "): the belt is cleared and " + what + " is asked again");
        endTx(); startClear151(m, what, false, now);
        return true;
    }
    private byte[] msg151 = null;      // the message of the running transaction

    /** Tell the H10 to stop sending (the interrupt frame), wait until it is quiet, then send this message. */
    private void startClear151(byte[] msg, String what, boolean told, long now) { clr151 = true; clrSent151 = told; clrAt151 = now; clrLast151 = now; clrMsg151 = msg; clrWhat151 = what; state = BUSY; clear151(now); }
    private void clear151(long now) {
        if (!clrSent151 && !writeOpen && now - clrAt151 < CLEAR_MS) {
            if (port.write(H10Psftp.INTERRUPT.clone(), true)) { clrSent151 = true; writeOpen = true; writeAt = now; clrLast151 = now; log("interrupt frame sent (the belt is asked to stop sending)"); }
            return;
        }
        if (writeOpen) return;
        if (now - clrLast151 < QUIET_MS && now - clrAt151 < CLEAR_MS) return;
        if (now - clrLast151 < QUIET_MS) { failSeq("the H10 did not stop sending in " + (CLEAR_MS / 1000) + " s"); return; }
        clr151 = false; byte[] m = clrMsg151; String what = clrWhat151; clrMsg151 = null;
        send(m, what, now);
    }
    // 0.151.0 H10MEMFIX end
    private void endTx() { txFrames = null; rx = null; txAt = 0; txBusy = 0; txWhat = ""; }
    private void abortTx() { endTx(); }

    // ------------------------------------------------------------------ the file

    static final class Saved { boolean ok; String file = ""; int rows, appended; String why = ""; }

    /** The times of the samples: R-R = start + the running sum (this beat included); HR = start + i x interval. */
    static long[] times(int[] v, boolean rr, long intervalMs, long start) {
        long[] t = new long[v.length]; long acc = 0L;
        for (int i = 0; i < v.length; i++) { if (rr) { acc += v[i]; t[i] = start + acc; } else t[i] = start + i * intervalMs; }
        return t;
    }

    static String header(boolean rr, boolean startKnown) { return (startKnown ? "phone_ms" : "ms_from_start") + "," + (rr ? "rr_ms" : "bpm") + "," + "source"; }

    /** The file name for this exercise: h10_rr_rec_<start s>.csv (or the fetch second when the start is unknown), then _2 .. _9 when a file of that name holds other beats. */
    static String name(long stampS, int k) { return PREFIX + stampS + (k <= 1 ? "" : "_" + k) + SUFFIX; }

    /**
     * Writes the samples to h10_rr_rec_<s>.csv: a new file whole, or only the lines a file of the same exercise does not hold yet (its lines must be the first lines of this
     * fetch, value and time; else the next name _2 .. _9 is used). Only appends (FileWriter with append). Then the file is read back: ok only when it holds exactly these samples.
     */
    static Saved save(File dir, H10Psftp.Samples s, long start, boolean startKnown, long fetchMs) {
        Saved r = new Saved();
        int[] v = s.values();
        if (v.length == 0) { r.ok = true; return r; }
        boolean rr = s.hasRr;
        String head = header(rr, startKnown);
        long[] t = times(v, rr, s.intervalMs, startKnown ? start : 0L);
        long stampS = (startKnown ? start : fetchMs) / 1000L;
        for (int k = 1; k <= 9; k++) {
            File f = new File(dir, name(stampS, k));
            Read had = read(f);
            int from;
            if (had.missing || had.empty) from = -1;
            else if (!had.ok || !head.equals(had.head) || had.n > v.length) continue;
            else { boolean same = true; for (int i = 0; i < had.n && same; i++) same = had.t[i] == t[i] && had.v[i] == v[i]; if (!same) continue; from = had.n; }
            try {
                BufferedWriter w = new BufferedWriter(new FileWriter(f, true), 1 << 16);
                try {
                    int a = Math.max(0, from);
                    if (from < 0) w.write(head + "\n");
                    StringBuilder sb = new StringBuilder(32 * 256);
                    for (int i = a; i < v.length; i++) {
                        sb.append(t[i]).append(',').append(v[i]).append(',').append(SOURCE).append('\n');
                        if (sb.length() > 30000) { w.write(sb.toString()); sb.setLength(0); }
                    }
                    w.write(sb.toString());
                    r.appended = v.length - a;
                } finally { w.close(); }
            } catch (Throwable e) { r.ok = false; r.file = f.getName(); r.why = "could not write " + f.getName() + ": " + e; return r; }
            Read back = read(f);
            r.file = f.getName(); r.rows = back.ok ? back.n : -1;
            boolean match = holds(back, head, t, v);
            r.ok = match;
            if (!match) r.why = "read back " + f.getName() + ": " + (back.ok ? back.n + " lines for " + v.length + " samples, or other values" : back.why);
            return r;
        }
        r.ok = false; r.why = "no free file name for " + name(stampS, 1) + " (files _2 .. _9 hold other beats)";
        return r;
    }

    /** The read-back check: the file is well formed, has this header and holds exactly these samples (count, every time, every value). */
    static boolean holds(Read back, String head, long[] t, int[] v) {
        if (back == null || !back.ok || !head.equals(back.head) || back.n != v.length) return false;
        for (int i = 0; i < v.length; i++) if (back.t[i] != t[i] || back.v[i] != v[i]) return false;
        return true;
    }

    static final class Read { boolean missing, empty, ok; String head = "", why = ""; int n; long[] t = new long[0]; int[] v = new int[0]; }

    /** Reads an h10_rr_rec_ file: header, then 'time,value,rec' lines; ok = every line well formed. */
    static Read read(File f) {
        Read r = new Read();
        if (!f.exists()) { r.missing = true; return r; }
        if (f.length() == 0L) { r.empty = true; return r; }
        List<long[]> rows = new ArrayList<long[]>();
        try {
            BufferedReader br = new BufferedReader(new FileReader(f), 1 << 16);
            try {
                String ln = br.readLine(); r.head = ln == null ? "" : ln;
                while ((ln = br.readLine()) != null) {
                    if (ln.isEmpty()) continue;
                    int a = ln.indexOf(','), b = ln.indexOf(',', a + 1);
                    if (a <= 0 || b <= a + 1 || !SOURCE.equals(ln.substring(b + 1))) { r.why = "bad line " + (rows.size() + 2); return r; }
                    rows.add(new long[] { Long.parseLong(ln.substring(0, a)), Long.parseLong(ln.substring(a + 1, b)) });
                }
            } finally { br.close(); }
        } catch (Throwable e) { r.why = "unreadable: " + e; return r; }
        r.n = rows.size(); r.t = new long[r.n]; r.v = new int[r.n];
        for (int i = 0; i < r.n; i++) { r.t[i] = rows.get(i)[0]; r.v[i] = (int) rows.get(i)[1]; }
        r.ok = true;
        return r;
    }

    // ------------------------------------------------------------------ small helpers

    private void log(String s) { port.log("H10MEM " + s); }
    private static int depth(String dir) { int n = 0; for (int i = 0; i < dir.length(); i++) if (dir.charAt(i) == '/') n++; return n - 1; }
    private static String nz(String s) { return s == null ? "" : s; }
    private static long parseLong(String s) { try { return s == null || s.isEmpty() ? 0L : Long.parseLong(s); } catch (Exception e) { return 0L; } }
    static String dur(long ms) { long m = Math.max(0L, ms) / 60000L; return m >= 60 ? (m / 60) + " h " + (m % 60) + " min" : m + " min"; }
}
