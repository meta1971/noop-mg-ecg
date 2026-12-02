package com.noop.mgecg;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import java.io.File;
import java.io.FileWriter;
import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// FILE VERSION 0.108.0 (2 Dec 2026): the status of a recording copy carries contact_s (seconds recorded WITH contact so far, LeadRun.CONTACT_TIMED; kept per letter here, contactS()); a copy that made its
// automatic Full pull (LeadPull) tells the home copy with state "pulled" on the same LEAD_STATUS action (extras pull_ok, pull_name, pull_bytes, pull_why; sendPulled / pulled(); logs LEAD_PULL_SENT and LEAD_PULL_RX).
// "pulled" is taken apart BEFORE the status check, so it never reaches the Peer model (LeadText.STATES is unchanged); a 0.107 home copy refuses it (LEAD_STATUS_RX_REFUSED), which is harmless.
// FILE VERSION 0.107.0 (2 Dec 2026): send(c, p, home) sends a packet only to the run's straps and the home copy (TriGo.sendTo; LEAD_PACKET_SENT keeps its format, its to= list now names only those). The status channel:
// action ACTION_STATUS (com.noop.mgecg.action.LEAD_STATUS), same permission, same receiver component, sent ONLY to the home copy (sendStatus: extras letter, run, tri_at, state armed | ready | recording | contact_lost |
// done | dropped, contact, open_s, clean, el_s, t_ms, packet). The home copy keeps the newest status per letter (peer(), static, with its receive time) and logs LEAD_STATUS_RX on a change of state only; the sender
// logs LEAD_STATUS_SENT on a change of state only. receive() dispatches by action; every other action (LabLink's) is ignored here.
// FILE VERSION 0.104.0 (1 Dec 2026): NEW. The private channel between the three copies of the app (A com.noop.mgecg, B .b, C .c) for lead runs.
// At the end of a lead run a copy sends its LeadPacket (a few KB) to every other installed copy as an EXPLICIT broadcast (the component is set: nothing else can receive it) and asks that the receiver
// holds the signature permission PERM; the receiving copy's manifest receiver is itself guarded by PERM, so the sender must hold it too. PERM is declared with the SAME name in all three copies
// (the manifest writes the name out in full; it does not use the applicationId, which differs per copy); the copies are signed with one key, so whichever copy is installed first defines it and the others get it.
// The packet is checked (LeadPacket.fromBytes, LeadStore.valid) before it is stored in this app's private files. No network, no new permission the user has to grant.
// NOT RUN ON A DEVICE: the signature permission across the three copies, delivery to a copy that is not running, and delivery to a copy the user has force-stopped (FLAG_INCLUDE_STOPPED_PACKAGES is set for that).
final class LeadLink {
    private LeadLink() { }

    static final String PERM = "com.noop.mgecg.permission.LEAD_LINK";
    static final String ACTION = "com.noop.mgecg.action.LEAD_PACKET";
    static final String RECEIVER = "com.noop.mgecg.LeadLinkReceiver";      // the namespace is the same in all three copies
    static final String X_PACKET = "lead_packet";
    static final int MAX_BYTES = 262144;

    /** Called on the main thread after a packet was stored (the result card listens). */
    static volatile Runnable onChange;
    private static volatile WeakReference<NewLookActivity> sink = new WeakReference<>(null);
    static void attach(NewLookActivity a) { sink = new WeakReference<>(a); }

    static File dir(Context c) { return new File(c.getFilesDir(), LeadStore.DIR); }
    static String letter(Context c) { return TriGo.suffix(c.getPackageName()); }

    /** One log line: the app log when the main screen is alive, the Android log, and lead_link_log.txt beside the packets (capped at 200 KB) so a line written while the screen was closed is not lost. */
    static void log(Context c, String s) {
        try { android.util.Log.i("LEAD_LINK", s); } catch (Throwable ignored) { }
        try { NewLookActivity a = sink.get(); if (a != null && !a.isFinishing() && !a.isDestroyed()) a.triLog(s); } catch (Throwable ignored) { }
        try {
            File d = dir(c); if (!d.isDirectory()) d.mkdirs();
            File f = new File(d, "lead_link_log.txt"); if (f.length() > 200000L) f.delete();
            try (FileWriter w = new FileWriter(f, true)) { w.write(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.UK).format(new Date()) + " " + s + "\n"); }
        } catch (Throwable ignored) { }
    }

    private static boolean installed(Context c, String pkg) { try { c.getPackageManager().getPackageInfo(pkg, 0); return true; } catch (Throwable e) { return false; } }

    /** Stores this copy's own packet. */
    static boolean keep(Context c, LeadPacket p) { return LeadStore.put(dir(c), p); }

    /** Sends the packet to every other installed copy. Returns the letters it was sent to ("B,C"; "" when no other copy is installed). Sent is not received: the other copy logs LEAD_PACKET_RX when it has it. */
    static String send(Context c, LeadPacket p) { return send(c, p, null); }

    /** 0.107.0: the packet goes only to the other installed copies of its run (TriGo.straps) and to the home copy (homePkg, the tapped copy that shows the result); homePkg null = every other installed copy (as 0.104.0). */
    static String send(Context c, LeadPacket p, String homePkg) {
        StringBuilder to = new StringBuilder();
        try {
            byte[] b = p.toBytes();
            if (b.length == 0 || b.length > MAX_BYTES) { log(c, "LEAD_PACKET_SEND_FAILED key=" + p.key() + " bytes=" + b.length); return ""; }
            String self = c.getPackageName(), homeL = homePkg == null ? null : TriGo.suffix(homePkg);
            for (String pkg : TriGo.PKGS) {
                if (pkg.equals(self) || !installed(c, pkg)) continue;
                if (homeL != null && !TriGo.sendTo(p.run, TriGo.suffix(pkg), homeL)) continue;      // 0.107.0: not a strap of this run and not the home copy
                try {
                    Intent it = new Intent(ACTION).setComponent(new ComponentName(pkg, RECEIVER)).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES).putExtra(X_PACKET, b);
                    c.sendBroadcast(it, PERM);
                    if (to.length() > 0) to.append(',');
                    to.append(TriGo.suffix(pkg));
                } catch (Throwable e) { log(c, "LEAD_PACKET_SEND_FAILED to=" + TriGo.suffix(pkg) + " key=" + p.key() + " " + e); }
            }
            log(c, "LEAD_PACKET_SENT to=" + (to.length() == 0 ? "none" : to) + " from=" + p.letter + " key=" + p.key() + " bytes=" + b.length);
        } catch (Throwable e) { log(c, "LEAD_PACKET_SEND_FAILED " + e); }
        return to.toString();
    }

    // ------------------------------------------------------------------ 0.107.0: the status channel (a copy of a lead run tells the home copy how it is doing)
    static final String ACTION_STATUS = "com.noop.mgecg.action.LEAD_STATUS";
    static final String X_LETTER = "letter", X_RUN = "run", X_TRI_AT = "tri_at", X_STATE = "state", X_CONTACT = "contact", X_OPEN_S = "open_s", X_CLEAN = "clean", X_EL_S = "el_s", X_T_MS = "t_ms", X_PKT = "packet";
    private static final java.util.Map<String, LeadText.Peer> PEERS = new java.util.HashMap<>();
    private static String lastSentState = ""; private static long lastSentAt;

    /** Sends this copy's status to the home copy only (nothing when this copy is the home copy or home is not one of the three). Never throws. */
    static void sendStatus(Context c, String homePkg, String run, long triAt, String state, int contact, int openS, int clean, int elS, int packet) { sendStatus(c, homePkg, run, triAt, state, contact, openS, clean, elS, packet, -1); }

    /** 0.108.0: the same with contactS = seconds recorded with contact so far (extra contact_s; -1 = not sent). */
    static void sendStatus(Context c, String homePkg, String run, long triAt, String state, int contact, int openS, int clean, int elS, int packet, int contactS) {
        try {
            if (c == null || !TriGo.isCopy(homePkg) || homePkg.equals(c.getPackageName()) || triAt <= 0L || !LeadText.isState(state)) return;
            Intent it = new Intent(ACTION_STATUS).setComponent(new ComponentName(homePkg, RECEIVER)).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
                    .putExtra(X_LETTER, letter(c)).putExtra(X_RUN, run == null ? "" : run).putExtra(X_TRI_AT, triAt).putExtra(X_STATE, state).putExtra(X_CONTACT, contact)
                    .putExtra(X_OPEN_S, openS).putExtra(X_CLEAN, clean).putExtra(X_EL_S, elS).putExtra(X_T_MS, System.currentTimeMillis()).putExtra(X_PKT, packet);
            if (contactS >= 0) it.putExtra(X_CONTACT_S, contactS);      // 0.108.0
            c.sendBroadcast(it, PERM);
            boolean change; synchronized (PEERS) { change = !state.equals(lastSentState) || triAt != lastSentAt; lastSentState = state; lastSentAt = triAt; }
            if (change) log(c, "LEAD_STATUS_SENT to=" + TriGo.suffix(homePkg) + " state=" + state + " run=" + (run == null || run.isEmpty() ? "-" : run) + " tri_at=" + triAt + " contact=" + contact + " open_s=" + openS + " clean=" + clean + " el_s=" + elS);
        } catch (Throwable e) { log(c, "LEAD_STATUS_SEND_FAILED to=" + TriGo.suffix(homePkg) + " state=" + state + " " + e); }
    }

    /** The newest status of a copy for this shared start, or null (none yet, or only one of another start). Main thread or any. */
    static LeadText.Peer peer(String letter, long triAt) {
        synchronized (PEERS) { LeadText.Peer p = PEERS.get(letter); return p != null && triAt > 0L && p.triAt == triAt ? p : null; }
    }

    /** The receiver's work for a status: check, keep the newest per letter, log a change of state. */
    private static void receiveStatus(Context c, Intent in) {
        String l = in.getStringExtra(X_LETTER), run = in.getStringExtra(X_RUN), st = in.getStringExtra(X_STATE);
        long at = in.getLongExtra(X_TRI_AT, 0L);
        if (run == null) run = "";
        if (l == null || l.length() != 1 || "ABC".indexOf(l) < 0 || l.equals(letter(c)) || at <= 0L || !LeadText.isState(st) || (!run.isEmpty() && !TriGo.isRun(run))) {
            log(c, "LEAD_STATUS_RX_REFUSED from=" + l + " state=" + st + " run=" + run + " tri_at=" + at); return;
        }
        long now = System.currentTimeMillis();
        LeadText.Peer p = new LeadText.Peer();
        p.letter = l; p.run = run; p.state = st; p.triAt = at; p.tMs = in.getLongExtra(X_T_MS, 0L); p.rxMs = now;
        p.contact = in.getIntExtra(X_CONTACT, 0); p.openS = in.getIntExtra(X_OPEN_S, 0); p.clean = in.getIntExtra(X_CLEAN, 0); p.elS = in.getIntExtra(X_EL_S, 0); p.packet = in.getIntExtra(X_PKT, -1);
        String was;
        synchronized (PEERS) { LeadText.Peer old = PEERS.get(l); boolean same = old != null && old.triAt == at; was = same ? old.state : ""; p.firstRxMs = same ? old.firstRxMs : now; PEERS.put(l, p); }
        try { int cs = in.getIntExtra(X_CONTACT_S, -1); synchronized (PEERS) { if (cs >= 0) CONTACT.put(l, new long[] { at, cs, now }); } } catch (Throwable ignored) { }      // 0.108.0
        if (!st.equals(was)) log(c, "LEAD_STATUS_RX from=" + l + " state=" + st + " run=" + (run.isEmpty() ? "-" : run) + " tri_at=" + at + " contact=" + p.contact + " open_s=" + p.openS + " clean=" + p.clean + " el_s=" + p.elS + " lag_ms=" + (p.tMs > 0L ? now - p.tMs : -1));
    }

    // ------------------------------------------------------------------ 0.108.0: contact seconds of the other copies, and their automatic Full pulls
    static final String X_CONTACT_S = "contact_s";
    static final String STATE_PULLED = "pulled", X_PULL_OK = "pull_ok", X_PULL_NAME = "pull_name", X_PULL_BYTES = "pull_bytes", X_PULL_WHY = "pull_why";
    private static final java.util.Map<String, long[]> CONTACT = new java.util.HashMap<>();      // letter -> { tri_at, contact_s, received ms }
    /** One copy's automatic Full pull of one shared start. */
    static final class Pull { String letter = "", name = "", why = ""; long triAt, bytes, rxMs; boolean ok; }
    private static final java.util.Map<String, Pull> PULLS = new java.util.HashMap<>();

    /** The newest contact seconds another copy sent for this shared start; -1 = none (an older copy, or none yet). */
    static int contactS(String letter, long triAt) { synchronized (PEERS) { long[] v = CONTACT.get(letter); return v != null && triAt > 0L && v[0] == triAt ? (int) v[1] : -1; } }

    /** The Full pull another copy reported for this shared start, or null. */
    static Pull pulled(String letter, long triAt) { synchronized (PEERS) { Pull p = PULLS.get(letter); return p != null && triAt > 0L && p.triAt == triAt ? p : null; } }

    /** A copy of a run tells the home copy its automatic Full pull is saved (ok, the zip's file name and size) or failed (why). Same action, permission and receiver as the status. Never throws. */
    static void sendPulled(Context c, String homePkg, String run, long triAt, boolean ok, String name, long bytes, String why) {
        try {
            if (c == null || !TriGo.isCopy(homePkg) || homePkg.equals(c.getPackageName()) || triAt <= 0L) return;
            Intent it = new Intent(ACTION_STATUS).setComponent(new ComponentName(homePkg, RECEIVER)).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
                    .putExtra(X_LETTER, letter(c)).putExtra(X_RUN, run == null ? "" : run).putExtra(X_TRI_AT, triAt).putExtra(X_STATE, STATE_PULLED).putExtra(X_T_MS, System.currentTimeMillis())
                    .putExtra(X_PULL_OK, ok ? 1 : 0).putExtra(X_PULL_NAME, name == null ? "" : name).putExtra(X_PULL_BYTES, bytes).putExtra(X_PULL_WHY, why == null ? "" : why);
            c.sendBroadcast(it, PERM);
            log(c, "LEAD_PULL_SENT to=" + TriGo.suffix(homePkg) + " ok=" + (ok ? 1 : 0) + " name=" + (name == null || name.isEmpty() ? "-" : name) + " bytes=" + bytes + " run=" + (run == null || run.isEmpty() ? "-" : run) + " tri_at=" + triAt + (ok ? "" : " why=" + why));
        } catch (Throwable e) { log(c, "LEAD_PULL_SEND_FAILED to=" + TriGo.suffix(homePkg) + " " + e); }
    }

    private static void receivePulled(Context c, Intent in) {
        String l = in.getStringExtra(X_LETTER), run = in.getStringExtra(X_RUN), name = in.getStringExtra(X_PULL_NAME), why = in.getStringExtra(X_PULL_WHY);
        long at = in.getLongExtra(X_TRI_AT, 0L); boolean ok = in.getIntExtra(X_PULL_OK, 0) == 1;
        if (run == null) run = "";
        if (l == null || l.length() != 1 || "ABC".indexOf(l) < 0 || l.equals(letter(c)) || at <= 0L || (!run.isEmpty() && !TriGo.isRun(run)) || (ok && !LeadCue.pullName(name))) {
            log(c, "LEAD_PULL_RX_REFUSED from=" + l + " ok=" + (ok ? 1 : 0) + " name=" + name + " tri_at=" + at); return;
        }
        Pull p = new Pull(); p.letter = l; p.triAt = at; p.ok = ok; p.name = ok ? name : ""; p.bytes = in.getLongExtra(X_PULL_BYTES, 0L); p.why = why == null ? "" : why.replace(' ', '_'); p.rxMs = System.currentTimeMillis();
        synchronized (PEERS) { PULLS.put(l, p); }
        log(c, "LEAD_PULL_RX from=" + l + " ok=" + (ok ? 1 : 0) + " name=" + (ok ? name : "-") + " bytes=" + p.bytes + " run=" + (run.isEmpty() ? "-" : run) + " tri_at=" + at + (ok ? "" : " why=" + p.why));
    }

    /** The receiver's work: check, store, log, tell the result card. 0.107.0: dispatches by action (a status, a packet); any other action is not this class's (LabLink takes its own). */
    static void receive(Context c, Intent in) {
        if (in == null) return;
        if (ACTION_STATUS.equals(in.getAction())) { if (STATE_PULLED.equals(in.getStringExtra(X_STATE))) receivePulled(c, in); else receiveStatus(c, in); return; }      // 0.108.0: "pulled" first
        if (!ACTION.equals(in.getAction())) return;
        byte[] b = in.getByteArrayExtra(X_PACKET);
        if (b == null || b.length == 0 || b.length > MAX_BYTES) { log(c, "LEAD_PACKET_RX_REFUSED bytes=" + (b == null ? -1 : b.length)); return; }
        LeadPacket p = LeadPacket.fromBytes(b);
        if (!LeadStore.valid(p)) { log(c, "LEAD_PACKET_RX_REFUSED malformed bytes=" + b.length); return; }
        if (p.letter.equals(letter(c))) { log(c, "LEAD_PACKET_RX_REFUSED own_letter=" + p.letter + " key=" + p.key()); return; }      // a copy never takes its own letter from outside
        boolean ok = LeadStore.put(dir(c), p);
        log(c, "LEAD_PACKET_RX from=" + p.letter + " key=" + p.key() + " bytes=" + b.length + " clean=" + p.cleanBeats + " sign=" + p.rSign + " stored=" + ok);
        final Runnable r = onChange;
        if (ok && r != null) try { new android.os.Handler(android.os.Looper.getMainLooper()).post(r); } catch (Throwable ignored) { }
    }
}
