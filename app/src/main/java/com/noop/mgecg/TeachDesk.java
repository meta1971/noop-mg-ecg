package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYTEACH) NEW. The desk between the page 'My body, live' and ActionLearner: what is learned is kept in body_actions.json (the app's private files, written whole and then put in place),
//   the minutes of 'Just watch' as one line in the tests' file of the day. It decides nothing about a movement. Runs on the page's work thread.

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class TeachDesk implements BodyTeach {
    static final String FILE = "body_actions.json"; private static final int MOST = 12000000;
    private final File dir; final ActionLearner learner = new ActionLearner(); private String kept = ""; private boolean locked;      // locked = a file is there that could not be read: it is never written over

    TeachDesk(File dir) {
        this.dir = dir; File f = new File(dir, FILE); if (!f.exists()) return;
        try { kept = read(f); int n = learner.load(kept); locked = n < 0; } catch (Exception e) { locked = true; }
        if (locked) { File o = new File(dir, "body_actions_unread.json"); if (!o.exists() && f.renameTo(o)) locked = false; }      // put aside, so that new teaching can be kept
    }
    static String read(File f) throws IOException { long n = f.length(); if (n > MOST) throw new IOException("too long"); byte[] b = new byte[(int) n]; int k = 0; try (FileInputStream in = new FileInputStream(f)) { int r; while (k < b.length && (r = in.read(b, k, b.length - k)) > 0) k += r; } return new String(b, 0, k, StandardCharsets.UTF_8); }
    /** True when it is on the phone. */
    boolean save() {
        try {
            if (locked) return false; String s = learner.save(); if (s.equals(kept)) return true; File t = new File(dir, FILE + ".new"), f = new File(dir, FILE);
            try (FileOutputStream o = new FileOutputStream(t)) { o.write(s.getBytes(StandardCharsets.UTF_8)); o.getFD().sync(); }
            if (!t.renameTo(f)) return false; kept = s; return true;
        } catch (Exception e) { return false; }
    }

    private List<Known> known;      // kept until something changes: the learner compares all examples for the quality, too much for every picture
    @Override public void wear(String letters) { learner.wear(letters); known = null; }
    @Override public List<Known> known() {
        if (known != null) return known; List<Known> l = new ArrayList<>(); for (ActionLearner.Action a : learner.actions()) { Known k = new Known(); k.name = a.name; k.quality = a.quality == null ? "" : a.quality; k.wear = a.wear == null ? "" : a.wear; k.examples = a.examples; k.lastMs = a.lastMs; l.add(k); } known = l; return l;
    }
    /** Where one line about what was taught or tested goes (BodyActivity: to copy A's log, so that the normal export carries the times); null = nowhere. */
    interface Note { void line(String s); }
    static volatile Note note;
    static void say(String s) { Note n = note; if (n != null) try { n.line(s.length() > 900 ? s.substring(0, 900) : s); } catch (RuntimeException e) { /* a note is never in the way */ } }
    private long t0; private String teaching = ""; private final StringBuilder times = new StringBuilder();
    @Override public void begin(String name) { learner.teachStart(name); teaching = name; times.setLength(0); }
    @Override public void rep(long go, long end) { learner.rep(go, end); if (times.length() == 0) { t0 = go; times.append(go); } times.append(' ').append(go - t0).append('+').append(end - go); }
    @Override public Done end() { ActionLearner.Taught t = learner.teachEnd(); known = null; say("teach name=\"" + teaching + "\" kept=" + (t == null ? 0 : t.kept) + " reps=" + times);      // the first beep, then each beep after it + its length, in ms: under the 400 signs an exported log line may have
        Done d = new Done(); if (t == null) { d.text = "Nothing was kept."; return d; } d.ok = t.ok; d.kept = t.kept; d.text = t.text == null ? "" : t.text; if (!save()) d.text = (d.text + " It could not be saved on the phone.").trim(); return d; }
    @Override public Seen guess(long now) { ActionLearner.Guess g = learner.guess(now); if (g == null || g.name == null) return null; Seen s = new Seen(); s.name = g.name; s.text = g.text == null ? "" : g.text; s.sure = g.sure; s.count = g.count; s.fromMs = g.fromMs; s.toMs = g.toMs; return s; }
    @Override public void correct(long at, String name) { learner.correct(at, name); known = null; save(); say("correct at=" + at + " name=\"" + (name == null ? "" : name) + "\""); }
    @Override public void rename(String a, String b) { learner.rename(a, b); known = null; save(); }
    @Override public void forget(String a) { learner.forget(a); known = null; save(); }
    @Override public void watched(long from, long to, String wear, List<Mark> seen) { try { MoveStoreLine.append(MoveStore.file(dir, from), line(from, to, wear, seen)); } catch (Exception e) { /* the list was on the screen; nothing else is lost */ } }

    static String line(long from, long to, String wear, List<Mark> seen) {
        StringBuilder b = new StringBuilder(String.format(Locale.US, "{\"v\":1,\"kind\":\"watch\",\"start\":%d,\"end\":%d,\"wear\":\"%s\",\"seen\":[", from, to, wear)); boolean first = true;
        for (Mark m : seen) { if (!first) b.append(','); first = false; b.append(String.format(Locale.US, "{\"from\":%d,\"to\":%d,\"sure\":%d,\"name\":", m.fromMs, m.toMs, m.sure)); BodyFlow.J.q(b, m.name).append(",\"said\":"); BodyFlow.J.q(b, m.said).append('}'); }
        return b.append("]}").toString();
    }
    /** One whole line at the end of the day's file, as MoveStore writes them: after a line that was cut off it starts a new one. */
    static final class MoveStoreLine {
        static void append(File f, String line) throws IOException {
            boolean cut = false; long n = f.length(); if (n > 0) try (RandomAccessFile r = new RandomAccessFile(f, "r")) { r.seek(n - 1); cut = r.read() != '\n'; }
            try (FileOutputStream o = new FileOutputStream(f, true)) { o.write(((cut ? "\n" : "") + line + "\n").getBytes(StandardCharsets.UTF_8)); o.getFD().sync(); }
        }
    }
}
