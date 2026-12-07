package com.noop.mgecg;

// FILE VERSION 0.117.0 (6 Dec 2026): FIX text only: "You > Research and tests > Restart strap" (Restart strap moved to the top of Research and tests, both modes). Analysis, note values and states unchanged.
// FILE VERSION 0.116.0 (6 Dec 2026): new. Sensor-chip (MAX86176 AFE) health from the strap's own console. Strap A, 5 Dec ~13:08 to 6 Dec 14:02: "SIGPROC: received AFE settings
//   don't match requested for CH0! CH_EN = a/r LEDA = a/r ..." every 20 s, and no "MAX86176: Set ECG ON" / "SENSORS: AFE configuration changed" at ECG start, while B and C
//   printed them at every start; the 0.115.0 Restart strap (REBOOT_STRAP 29) cleared it (console boot counter 36 -> 37). Reads console text in the firmware_console.txt form
//   (' <boot>, <ms since boot>: <text>' lines, "[frames missing]" markers, pieces cut at frame edges) or the unknown_frames_*.hex capture lines. Sends nothing. Pure Java (no Android).

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class AfeHealth {
    private AfeHealth() {}

    /** Set ECG ON and AFE configuration changed must come within this after an ECG start. Measured on the held consoles of 6 Dec (B 5 starts, C 6, A after the reboot 1):
     *  Set ECG ON +0 ms after "ECG and HeartKey Enabled" in 12 of 12 (10-20 ms before the ECG_CONTROL_AO line); AFE configuration changed +40 to +940 ms (median 450 ms). 3 s = 3.2 x the longest. */
    static final long WINDOW_MS = 3000L;
    /** Set ECG ON may sit this far before the first start line seen (it comes before ECG_CONTROL_AO when the HeartKey line was lost). */
    static final long PRE_MS = 1000L;
    /** Start lines this close together (same boot) are one ECG start ("ECG and HeartKey Enabled" and "ECG_CONTROL_AO: ECG Enabled" come 10-20 ms apart). */
    static final long GROUP_MS = 1000L;
    static final String GAP = "[frames missing]";
    static final String NOTE_KEY = "afe_health";
    static final String FIX = "You > Research and tests > Restart strap";      // 0.117.0: Restart strap sits at the top of Research and tests in both modes
    static final String[] PAIR_KEYS = { "CH_EN", "LEDA", "LEDB", "OSA", "OSB", "RNGA", "RNGB", "LCA", "LCB", "PDCA", "PDCB", "AVG" };
    static final String README_DOC = "afe_health (0.116.0): the strap's sensor chip (MAX86176) health from firmware_console.txt: OK, AFE_NOT_APPLYING (lines \"received AFE settings don't match requested for CH<n>\" in the current boot, "
        + "or an ECG start with no \"MAX86176: Set ECG ON\" within 3 s while the console has no gap there) or UNKNOWN (no console). Boot = the console line prefix (the strap's boot counter), up = ms since that boot; "
        + "lines of an earlier boot are not counted; pairs are applied/requested as the strap prints them. Fix for AFE_NOT_APPLYING: " + FIX + ".\n";

    enum State { OK, AFE_NOT_APPLYING, UNKNOWN }

    static final long NONE = Long.MIN_VALUE;

    /** One ECG start seen in the console. Delays are from the first start line (ms on the strap's clock); NONE = not seen within the window. */
    static final class EcgStart {
        int boot = -1; long ms = -1, phoneMs = -1;
        boolean currentBoot, setEcgOn, afeChanged, covered;
        long setEcgOnDelayMs = NONE, afeChangedDelayMs = NONE;
        @Override public String toString() {
            return "boot " + boot + " ms " + ms + (currentBoot ? " (this boot)" : "") + ": Set ECG ON " + (setEcgOn ? "yes " + setEcgOnDelayMs + " ms" : "no")
                + ", AFE configuration changed " + (afeChanged ? "yes " + afeChangedDelayMs + " ms" : "no") + ", window " + (covered ? "covered" : "not covered");
        }
    }

    static final class Result {
        State state = State.UNKNOWN;
        /** "mismatch", "no_set_ecg_on", "mismatch+no_set_ecg_on" for AFE_NOT_APPLYING; "" otherwise. */
        String reason = "";
        int bootCount = -1; long uptimeMs = -1, newestPhoneMs = -1;
        boolean bootChanged; int prevBoot = -1; long bootFirstMs = -1, bootFirstPhoneMs = -1;
        int lines, gaps, joined, orphans;
        /** Mismatch lines of the CURRENT boot only. */
        int mismatchCount; long mismatchFirstMs = -1, mismatchLastMs = -1, mismatchFirstPhoneMs = -1, mismatchLastPhoneMs = -1;
        TreeSet<Integer> mismatchChannels = new TreeSet<>();
        /** Mismatch lines of earlier boots in the input (not counted). */
        int mismatchOtherBoots;
        /** key -> {applied, requested} of the newest current-boot mismatch line (the newest whole one when the newest is cut). */
        LinkedHashMap<String, long[]> pairs = new LinkedHashMap<>();
        long pairsMs = -1; int pairsChannel = -1; boolean pairsComplete;
        List<EcgStart> starts = new ArrayList<>();
        int startsNow, startsNowCovered, startsNowSetOn, startsNowAfeChanged, startsNowCoveredNoSetOn;

        /** Strap-clock ms to phone time: from the capture's phone time where known, else from newestWallMs (phone time of the newest console line), else -1. */
        long wallOf(long strapMs, long knownPhoneMs, long newestWallMs) {
            if (knownPhoneMs > 0) return knownPhoneMs;
            long anchor = newestPhoneMs > 0 ? newestPhoneMs : newestWallMs;
            if (anchor <= 0 || strapMs < 0 || uptimeMs < 0) return -1;
            return anchor - (uptimeMs - strapMs);
        }

        /** Keys whose applied value differs from the requested one, "LEDA 11500/17500 LEDB 23000/35000". */
        String differing() {
            StringBuilder b = new StringBuilder();
            for (Map.Entry<String, long[]> e : pairs.entrySet()) if (e.getValue()[0] != e.getValue()[1]) b.append(b.length() == 0 ? "" : " ").append(e.getKey()).append(' ').append(e.getValue()[0]).append('/').append(e.getValue()[1]);
            return b.toString();
        }

        /** Plain words for a banner; empty unless AFE_NOT_APPLYING. strap = "A", "B" or "C"; newestWallMs = phone time of the newest console line (0 = unknown); tz null = phone zone. */
        String banner(String strap, long newestWallMs, TimeZone tz) {
            if (state != State.AFE_NOT_APPLYING) return "";
            String chip = (strap == null || strap.isEmpty() ? "The strap's" : "Strap " + strap + "'s") + " sensor chip";
            long nowWall = newestPhoneMs > 0 ? newestPhoneMs : newestWallMs;
            String noOn = startsNowCoveredNoSetOn + " of " + startsNowCovered + " ECG start" + (startsNowCovered == 1 ? "" : "s");
            if (mismatchCount > 0) {
                long w = wallOf(mismatchFirstMs, mismatchFirstPhoneMs, newestWallMs);
                String when = w > 0 ? "since " + clock(w, nowWall, tz) : "in the last " + dur(Math.max(0L, uptimeMs - mismatchFirstMs));
                return chip + " is not taking its settings (seen " + mismatchCount + (mismatchCount == 1 ? " time " : " times ") + when
                    + (startsNowCoveredNoSetOn > 0 ? "; ECG switch-on not confirmed at " + noOn : "") + "). Readings may be affected. Fix: " + FIX + ".";
            }
            EcgStart first = null; for (EcgStart s : this.starts) if (s.currentBoot && s.covered && !s.setEcgOn) { first = s; break; }
            long w = first == null ? -1 : wallOf(first.ms, first.phoneMs, newestWallMs);
            return chip + " did not confirm the ECG switch-on at " + noOn + (w > 0 ? " (first at " + clock(w, nowWall, tz) + ")" : "") + ". Readings may be affected. Fix: " + FIX + ".";
        }

        /** Short value for a status row: "taking its settings", "NOT taking its settings", "no console yet". */
        String status() { return state == State.OK ? "taking its settings" : state == State.AFE_NOT_APPLYING ? "NOT taking its settings" : "no console yet"; }

        /** One line for reading_notes (key afe_health): no commas (ReadingNotes turns them into ';'). */
        String note() {
            StringBuilder b = new StringBuilder(state.name());
            if (state == State.UNKNOWN) return b.append(" no_console").toString();
            b.append(" reason=").append(reason.isEmpty() ? "none" : reason).append(" boot=").append(bootCount).append(" up_ms=").append(uptimeMs);
            b.append(" boot_change=").append(bootChanged ? prevBoot + ">" + bootCount : "no");
            b.append(" mism=").append(mismatchCount);
            if (mismatchCount > 0) {
                b.append(" mism_ch=").append(chans()).append(" mism_first_ms=").append(mismatchFirstMs).append(" mism_last_ms=").append(mismatchLastMs);
                b.append(" newest_ar=");
                StringBuilder p = new StringBuilder(); for (Map.Entry<String, long[]> e : pairs.entrySet()) p.append(p.length() == 0 ? "" : ";").append(e.getKey()).append(':').append(e.getValue()[0]).append('/').append(e.getValue()[1]);
                b.append(p.length() == 0 ? "none" : p.toString()).append(pairsComplete ? "" : ";cut");
            }
            if (mismatchOtherBoots > 0) b.append(" mism_old_boots=").append(mismatchOtherBoots);
            b.append(" ecg_starts=").append(startsNow).append(" set_on=").append(startsNowSetOn).append('/').append(startsNow).append(" afe_chg=").append(startsNowAfeChanged).append('/').append(startsNow);
            b.append(" covered=").append(startsNowCovered).append(" no_set_on_covered=").append(startsNowCoveredNoSetOn);
            long maxAfe = -1; for (EcgStart s : starts) if (s.currentBoot && s.afeChanged) maxAfe = Math.max(maxAfe, s.afeChangedDelayMs);
            if (maxAfe >= 0) b.append(" afe_chg_max_ms=").append(maxAfe);
            EcgStart ls = newestStart();
            b.append(" last_start=").append(ls == null ? "none" : "ms:" + ls.ms + ";set_on:" + (ls.setEcgOn ? ls.setEcgOnDelayMs + "ms" : "no") + ";afe_chg:" + (ls.afeChanged ? ls.afeChangedDelayMs + "ms" : "no") + ";covered:" + (ls.covered ? "yes" : "no"));
            b.append(" win_s=").append(WINDOW_MS / 1000).append(" lines=").append(lines).append(" gaps=").append(gaps);
            return b.toString();
        }

        /** One line for the Full pull README (strap = copy letter). */
        String readmeLine(String strap) {
            StringBuilder b = new StringBuilder("afe_health" + (strap == null || strap.isEmpty() ? "" : " (strap " + strap + ")") + ": " + state.name());
            if (state == State.UNKNOWN) return b.append(": no firmware console in this pull.").toString();
            b.append(". Boot ").append(bootCount).append(", up ").append(dur(uptimeMs)).append(" at the newest console line");
            if (bootChanged) b.append("; restart seen in this console (boot ").append(prevBoot).append(" -> ").append(bootCount).append(")");
            b.append(". ");
            if (mismatchCount > 0) {
                b.append(mismatchCount).append(" \"AFE settings don't match\" line").append(mismatchCount == 1 ? "" : "s").append(" in this boot (").append(chans()).append(", strap ms ").append(mismatchFirstMs).append(" to ").append(mismatchLastMs).append(")");
                String d = differing(); if (!d.isEmpty()) b.append("; newest applied/requested ").append(d).append(pairsComplete ? " (other fields equal)" : " (line cut)");
                b.append(". ");
            } else b.append("No \"AFE settings don't match\" lines in this boot. ");
            if (mismatchOtherBoots > 0) b.append(mismatchOtherBoots).append(" such line").append(mismatchOtherBoots == 1 ? "" : "s").append(" of an earlier boot not counted. ");
            b.append("ECG starts in this boot ").append(startsNow).append(": Set ECG ON ").append(startsNowSetOn).append(", AFE configuration changed ").append(startsNowAfeChanged);
            long maxAfe = -1; for (EcgStart s : starts) if (s.currentBoot && s.afeChanged) maxAfe = Math.max(maxAfe, s.afeChangedDelayMs);
            if (maxAfe >= 0) b.append(" (latest after ").append(maxAfe).append(" ms)");
            b.append("; ").append(startsNowCovered).append(" fully in the console window (").append(WINDOW_MS / 1000).append(" s, no gap).");
            return b.toString();
        }

        /** The newest ECG start of the current boot (the reading just made, at ECG stop), or null. */
        EcgStart newestStart() { EcgStart n = null; for (EcgStart s : starts) if (s.currentBoot) n = s; return n; }

        private String chans() { StringBuilder c = new StringBuilder(); for (Integer x : mismatchChannels) c.append(c.length() == 0 ? "" : "+").append("CH").append(x); return c.toString(); }
    }

    // ------------------------------------------------------------------ entry points

    /** Console text as firmware_console.txt holds it (or as the Full pull builds it in memory). */
    static Result analyse(String text) { return run(text == null ? "" : text, null, null); }

    /** Console lines (one string per line; "[frames missing]" lines allowed). */
    static Result analyse(List<String> lines) {
        StringBuilder b = new StringBuilder(); if (lines != null) for (String s : lines) if (s != null) b.append(s).append('\n');
        return run(b.toString(), null, null);
    }

    /** unknown_frames_*.hex lines (phone ms, channel, length, hex) as FrameMonitor writes them; only console frames (type 50) are used; phone times give the wall clock. */
    static Result analyseHex(List<String> hexLines) { Joined j = joinHex(hexLines); return run(j.text, j.start, j.phone); }

    /** The console text exactly as ReadingPull.build joins it (before masking): frame pieces in order, "\n[frames missing]\n" at a sequence gap. */
    static String consoleFromHex(List<String> hexLines) { return joinHex(hexLines).text; }

    /** The console frames (type 50) of unknown_frames_<day>.hex in dir for each day given (yyyyMMdd), in file order. Files over maxBytes are skipped. */
    static List<String> readHexFiles(File dir, long maxBytes, String... days) {
        List<String> out = new ArrayList<>();
        if (dir == null || days == null) return out;
        for (String d : days) {
            if (d == null) continue;
            File f = new File(dir, "unknown_frames_" + d + ".hex"); if (!f.exists() || f.length() > maxBytes) continue;
            try (BufferedReader br = new BufferedReader(new FileReader(f))) { String ln; while ((ln = br.readLine()) != null) if (isConsoleHex(ln)) out.add(ln); } catch (Exception ignored) { }
        }
        return out;
    }

    /** The days to read for a console that ends at nowMs: yesterday and today (yyyyMMdd, phone zone). */
    static String[] days(long nowMs) {
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.UK);
        return new String[] { f.format(new Date(nowMs - 86400000L)), f.format(new Date(nowMs)) };
    }

    // ------------------------------------------------------------------ hex frames

    static final class Joined { String text = ""; int[] start = new int[0]; long[] phone = new long[0]; }

    static boolean isConsoleHex(String ln) {
        if (ln == null) return false;
        String[] c = ln.split(" "); return c.length >= 4 && c[3].length() == 152 && c[3].regionMatches(true, 16, "32", 0, 2);
    }

    static Joined joinHex(List<String> hexLines) {
        StringBuilder con = new StringBuilder(); int lastC = -1;
        int[] st = new int[16]; long[] ph = new long[16]; int n = 0;
        if (hexLines != null) for (String ln : hexLines) {
            if (ln == null) continue;
            String[] c = ln.split(" "); if (c.length < 4 || c[3].length() != 152) continue;
            byte[] b = new byte[76];
            try { for (int i = 0; i < 76; i++) b[i] = (byte) Integer.parseInt(c[3].substring(2 * i, 2 * i + 2), 16); } catch (NumberFormatException e) { continue; }
            if ((b[8] & 0xFF) != 50) continue;
            long pm; try { pm = Long.parseLong(c[0]); } catch (NumberFormatException e) { pm = -1; }
            int cc = b[9] & 0xFF; if (lastC >= 0 && ((cc - lastC) & 0xFF) != 1) con.append("\n" + GAP + "\n"); lastC = cc;
            int e = 21; while (e < 71 && b[e] != 0) e++;
            if (n == st.length) { st = Arrays.copyOf(st, n * 2); ph = Arrays.copyOf(ph, n * 2); }
            st[n] = con.length(); ph[n] = pm; n++;
            for (int i = 21; i < e; i++) con.append((char) (b[i] & 0xFF));      // ISO-8859-1, as ReadingPull
        }
        Joined j = new Joined(); j.text = con.toString(); j.start = Arrays.copyOf(st, n); j.phone = Arrays.copyOf(ph, n); return j;
    }

    // ------------------------------------------------------------------ parser

    /** One console record: a head line plus the pieces that continue it (a line cut at a frame edge or at "[frames missing]"). */
    static final class Rec {
        final StringBuilder raw = new StringBuilder();
        long phoneMs = -1; boolean lead, cleanCtx, gapBefore, gapInside, gapInPrefix, orphan, first;
        int boot = -1; long ms = -1; String text = ""; boolean bootOk, msOk;
        int effBoot = -1; long effMs = -1;
    }

    /** A line that starts a record: [spaces] 1-3 digits, comma, [space], a digit. */
    static final Pattern HEAD_LIKE = Pattern.compile("^\\s*\\d{1,3},\\s?\\d");
    /** A head cut inside its prefix (" 36," / " 2"): only with leading space. */
    static final Pattern PARTIAL = Pattern.compile("^\\s+\\d{1,3},?\\s?$");
    static final Pattern PREFIX_DONE = Pattern.compile("^\\s*\\d{1,3},\\s?\\d+:");
    static final Pattern FULL = Pattern.compile("^\\s*(\\d{1,3}),\\s?(\\d{1,15}):\\s?(.*)$", Pattern.DOTALL);
    /** A second record glued to a line without a newline (as ConsoleCatalog.NEXT). */
    static final Pattern NEXT = Pattern.compile("\\d{1,3}, ?\\d{4,}: ");
    static final Pattern MISMATCH = Pattern.compile("AFE settings don.?t match requested for CH(\\d+)");
    static final Pattern PAIR = Pattern.compile("([A-Z][A-Z_]*)\\s*=\\s*(-?\\d+)\\s*/\\s*(-?\\d+)");
    static final String[] START = { "ECG and HeartKey Enabled", "ECG_CONTROL_AO: ECG Enabled" };
    static final String SET_ON = "Set ECG ON", AFE_CHG = "AFE configuration changed";

    private static long phoneAt(int off, int[] st, long[] ph) {
        if (st == null || st.length == 0) return -1;
        int lo = 0, hi = st.length - 1, k = -1;
        while (lo <= hi) { int mid = (lo + hi) >>> 1; if (st[mid] <= off) { k = mid; lo = mid + 1; } else hi = mid - 1; }
        return k < 0 ? -1 : ph[k];
    }

    /** Cut points of a line where a second record prefix starts (after the line's own prefix). */
    private static List<Integer> cuts(String s) {
        List<Integer> out = new ArrayList<>();
        Matcher own = PREFIX_DONE.matcher(s); int from = own.lookingAt() ? own.end() : 1;
        Matcher m = NEXT.matcher(s);
        int p = from;
        while (p < s.length() && m.find(p)) {
            int d = m.start();
            if (d > 0 && !Character.isDigit(s.charAt(d - 1))) { int cut = Character.isWhitespace(s.charAt(d - 1)) ? d - 1 : d; if (cut > 0) out.add(cut); }
            p = m.end();
        }
        return out;
    }

    static Result run(String text, int[] pStart, long[] pPhone) {
        Result r = new Result();
        List<Rec> recs = new ArrayList<>();
        boolean gap = false, start = true;      // gap = a "[frames missing]" line since the last piece; start = nothing is known before the first line
        Rec prev = null;
        int n = text.length(), i = 0;
        while (i < n) {
            int j = i; while (j < n && text.charAt(j) != '\n' && text.charAt(j) != '\r') j++;
            String line = text.substring(i, j); int base = i; i = j + 1;
            if (line.trim().isEmpty()) continue;
            if (line.trim().equals(GAP)) { gap = true; r.gaps++; continue; }
            List<Integer> cs = cuts(line); int a = 0;
            for (int k = 0; k <= cs.size(); k++) {
                int b = k < cs.size() ? cs.get(k) : line.length();
                String s = line.substring(a, b); int off = base + a; a = b;
                if (s.trim().isEmpty()) continue;
                boolean lead = Character.isWhitespace(s.charAt(0));
                boolean headLike = HEAD_LIKE.matcher(s).lookingAt() || PARTIAL.matcher(s).matches();
                boolean prevDone = prev != null && !prev.orphan && PREFIX_DONE.matcher(prev.raw).lookingAt();
                boolean newHead = headLike && (lead || prev == null || prev.orphan || prevDone);
                if (newHead) {
                    Rec q = new Rec(); q.raw.append(s); q.lead = lead; q.gapBefore = gap; q.first = start; q.cleanCtx = !gap && !start && prevDone; q.phoneMs = phoneAt(off, pStart, pPhone);
                    recs.add(q); prev = q; r.lines++;
                } else if (prev != null) {
                    if (gap) { prev.gapInside = true; if (!PREFIX_DONE.matcher(prev.raw).lookingAt()) prev.gapInPrefix = true; r.joined++; }
                    prev.raw.append(s);
                } else {
                    Rec q = new Rec(); q.orphan = true; q.raw.append(s); q.gapBefore = gap; recs.add(q); prev = q; r.orphans++;
                }
                gap = false; start = false;
            }
        }
        // prefixes
        int firstOk = -1;
        for (Rec q : recs) {
            if (q.orphan) { q.text = q.raw.toString(); continue; }
            Matcher m = FULL.matcher(q.raw);
            if (m.matches()) {
                q.boot = Integer.parseInt(m.group(1)); q.ms = Long.parseLong(m.group(2)); q.text = m.group(3);
                q.msOk = !q.gapInPrefix; q.bootOk = q.msOk && (q.lead || q.cleanCtx);
                if (q.bootOk && firstOk < 0) firstOk = q.boot;
            } else q.text = "";
        }
        int lastBoot = -1; long lastMs = -1; int newest = -1;
        for (int k = 0; k < recs.size(); k++) {
            Rec q = recs.get(k); if (q.orphan) continue;
            if (q.bootOk) { if (q.boot != lastBoot) lastMs = -1; lastBoot = q.boot; }
            q.effBoot = q.bootOk ? q.boot : (lastBoot >= 0 ? lastBoot : (firstOk >= 0 ? firstOk : q.boot));
            if (q.msOk && (q.bootOk || lastMs < 0 || q.ms >= lastMs)) { q.effMs = q.ms; lastMs = q.ms; newest = k; } else q.effMs = lastMs;
        }
        if (newest < 0) { r.state = State.UNKNOWN; return r; }
        Rec nw = recs.get(newest);
        r.bootCount = nw.effBoot; r.uptimeMs = nw.effMs; r.newestPhoneMs = nw.phoneMs;
        // the current boot = the run of records at the end with the newest boot
        int seg = recs.size();
        for (int k = recs.size() - 1; k >= 0; k--) { Rec q = recs.get(k); if (q.orphan) { seg = k; continue; } if (q.effBoot != r.bootCount) break; seg = k; }
        for (int k = seg - 1; k >= 0; k--) { Rec q = recs.get(k); if (q.orphan) continue; r.prevBoot = q.effBoot; break; }
        r.bootChanged = r.prevBoot >= 0 && r.prevBoot < r.bootCount;
        for (int k = seg; k < recs.size(); k++) { Rec q = recs.get(k); if (!q.orphan && q.effMs >= 0) { r.bootFirstMs = q.effMs; r.bootFirstPhoneMs = q.phoneMs; break; } }
        // mismatch lines
        int newestMis = -1, newestWhole = -1;
        for (int k = 0; k < recs.size(); k++) {
            Rec q = recs.get(k); if (q.orphan) continue;
            Matcher m = MISMATCH.matcher(q.text); int c = 0; int ch = -1;
            while (m.find()) { c++; try { ch = Integer.parseInt(m.group(1)); } catch (NumberFormatException ignored) { } }
            if (c == 0) continue;
            if (k < seg) { r.mismatchOtherBoots += c; continue; }
            r.mismatchCount += c; if (ch >= 0) r.mismatchChannels.add(ch);
            if (r.mismatchFirstMs < 0) { r.mismatchFirstMs = q.effMs; r.mismatchFirstPhoneMs = q.phoneMs; }
            r.mismatchLastMs = q.effMs; r.mismatchLastPhoneMs = q.phoneMs;
            newestMis = k; if (pairsOf(q.text).size() == PAIR_KEYS.length) newestWhole = k;
        }
        int pk = newestWhole >= 0 ? newestWhole : newestMis;
        if (pk >= 0) {
            Rec q = recs.get(pk); r.pairs = pairsOf(q.text); r.pairsMs = q.effMs; r.pairsComplete = r.pairs.size() == PAIR_KEYS.length;
            Matcher m = MISMATCH.matcher(q.text); while (m.find()) r.pairsChannel = Integer.parseInt(m.group(1));
        }
        // ECG starts
        EcgStart last = null;
        for (int k = 0; k < recs.size(); k++) {
            Rec q = recs.get(k); if (q.orphan || q.effMs < 0) continue;
            boolean st = false; for (String s : START) if (q.text.contains(s)) st = true;
            if (!st) continue;
            if (last != null && last.boot == q.effBoot && q.effMs - last.ms <= GROUP_MS && q.effMs >= last.ms) continue;
            EcgStart s = new EcgStart(); s.boot = q.effBoot; s.ms = q.effMs; s.phoneMs = q.phoneMs; s.currentBoot = k >= seg;
            int b = k; while (b - 1 >= 0 && !recs.get(b - 1).orphan && recs.get(b - 1).effBoot == s.boot && recs.get(b - 1).effMs >= s.ms - PRE_MS) b--;
            boolean gapSeen = false, past = false;
            for (int j = b; j < recs.size(); j++) {
                Rec x = recs.get(j); if (x.orphan || x.effBoot != s.boot) break;
                if (x.gapBefore || (x.first && j == k)) gapSeen = true;      // a start line that opens the input may have lost its Set ECG ON before it
                if (x.msOk && x.effMs > s.ms + WINDOW_MS) { past = true; break; }
                if (x.gapInside) gapSeen = true;
                if (!s.setEcgOn && x.text.contains(SET_ON)) { s.setEcgOn = true; s.setEcgOnDelayMs = x.effMs - s.ms; }
                if (!s.afeChanged && j >= k && x.text.contains(AFE_CHG)) { s.afeChanged = true; s.afeChangedDelayMs = x.effMs - s.ms; }
            }
            s.covered = past && !gapSeen;
            r.starts.add(s); last = s;
            if (s.currentBoot) {
                r.startsNow++; if (s.covered) r.startsNowCovered++; if (s.setEcgOn) r.startsNowSetOn++; if (s.afeChanged) r.startsNowAfeChanged++;
                if (s.covered && !s.setEcgOn) r.startsNowCoveredNoSetOn++;
            }
        }
        boolean mis = r.mismatchCount > 0, noOn = r.startsNowCoveredNoSetOn > 0;
        r.state = mis || noOn ? State.AFE_NOT_APPLYING : State.OK;
        r.reason = mis && noOn ? "mismatch+no_set_ecg_on" : mis ? "mismatch" : noOn ? "no_set_ecg_on" : "";
        return r;
    }

    /** The applied/requested pairs after the last mismatch phrase of a line, in the strap's order. */
    static LinkedHashMap<String, long[]> pairsOf(String text) {
        LinkedHashMap<String, long[]> out = new LinkedHashMap<>();
        Matcher mm = MISMATCH.matcher(text); int from = -1; while (mm.find()) from = mm.end();
        if (from < 0) return out;
        Matcher m = PAIR.matcher(text); int p = from;
        while (m.find(p)) {
            String k = m.group(1);
            if (Arrays.asList(PAIR_KEYS).contains(k) && !out.containsKey(k)) { try { out.put(k, new long[] { Long.parseLong(m.group(2)), Long.parseLong(m.group(3)) }); } catch (NumberFormatException ignored) { } }
            p = m.end();
        }
        return out;
    }

    // ------------------------------------------------------------------ words

    /** "3 h 04 min", "69 d 17 h", "12 min", "40 s". */
    static String dur(long ms) {
        if (ms < 0) return "?";
        long s = ms / 1000L, d = s / 86400L, h = (s % 86400L) / 3600L, m = (s % 3600L) / 60L;
        if (d > 0) return d + " d " + h + " h";
        if (h > 0) return String.format(Locale.UK, "%d h %02d min", h, m);
        if (m > 0) return m + " min";
        return s + " s";
    }

    /** "14:02" on the same day as nowWall, else "Sat 5 Dec 13:08". */
    static String clock(long wallMs, long nowWall, TimeZone tz) {
        TimeZone z = tz == null ? TimeZone.getDefault() : tz;
        SimpleDateFormat day = new SimpleDateFormat("yyyyMMdd", Locale.UK); day.setTimeZone(z);
        boolean same = nowWall > 0 && day.format(new Date(wallMs)).equals(day.format(new Date(nowWall)));
        SimpleDateFormat f = new SimpleDateFormat(same ? "HH:mm" : "EEE d MMM HH:mm", Locale.UK); f.setTimeZone(z);
        return f.format(new Date(wallMs));
    }
}
