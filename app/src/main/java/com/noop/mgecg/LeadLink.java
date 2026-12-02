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
    static String send(Context c, LeadPacket p) {
        StringBuilder to = new StringBuilder();
        try {
            byte[] b = p.toBytes();
            if (b.length == 0 || b.length > MAX_BYTES) { log(c, "LEAD_PACKET_SEND_FAILED key=" + p.key() + " bytes=" + b.length); return ""; }
            String self = c.getPackageName();
            for (String pkg : TriGo.PKGS) {
                if (pkg.equals(self) || !installed(c, pkg)) continue;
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

    /** The receiver's work: check, store, log, tell the result card. */
    static void receive(Context c, Intent in) {
        if (in == null || !ACTION.equals(in.getAction())) return;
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
