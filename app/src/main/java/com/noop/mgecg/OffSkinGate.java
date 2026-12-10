package com.noop.mgecg;

// FILE VERSION 0.127.0 (9 Dec 2026): NEW. The OFF-SKIN GATE of the Scale lab (optional, 3 minutes, record only): the strap OFF the wrist, a 1 Mohm resistor from the
//   clasp contact to foil taped on the back pad (no body). Does a reading start at all, and what do lead on, the rail and fast recovery show? Pure Java: three facts from
//   the reading's live R16 frames (LabQuick.decode), after its first 5 s. If it starts with lead on and off the rail, the off-skin cell step (R2 straight across both
//   electrodes: per-edge scatter about 0.08 % against 1-1.6 % on skin, synthetic) becomes possible. Nothing is applied; notes offskin_*.

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class OffSkinGate {
    private OffSkinGate() {}

    static final char MODE = 'X';
    static final long PLAN_MS = 180_000L;
    static final double SKIP_S = 5.0, RAIL = 126900;

    static final class Out { boolean started; int secs, samples; double leadOn = Double.NaN, rail = Double.NaN, fast = Double.NaN; int frRuns, railRuns; String word = ""; final List<String> card = new ArrayList<>(); final Map<String, String> notes = new LinkedHashMap<>(); }

    static String cue(int s) { int left = (int) Math.max(0, PLAN_MS / 1000 - s); return String.format(Locale.UK, "Off-skin gate: strap off the wrist, 1 Mohm clasp to back pad. Hands off, keep it still  ·  %d:%02d left", left / 60, left % 60); }

    /** R = the decoded live R16 of the reading (null: no frames at all). */
    static Out analyse(LabQuick.Rec R) {
        Out o = new Out();
        if (R != null) {
            int from = (int) (SKIP_S * LabQuick.FS), on = 0, tot = 0, rl = 0, fr = 0; boolean inF = false, inR = false; o.secs = R.secs;
            for (int i = from; i < R.c.length; i++) {
                if (!R.have[i]) { inF = false; inR = false; continue; } tot++; if (R.contact(i)) on++;
                boolean f = R.fr(i), r = Math.abs(R.c[i]) >= RAIL; if (f) { fr++; if (!inF) o.frRuns++; } if (r) { rl++; if (!inR) o.railRuns++; } inF = f; inR = r;
            }
            o.samples = tot; o.started = tot >= 5 * LabQuick.FS;
            if (tot > 0) { o.leadOn = on / (double) tot; o.rail = rl / (double) tot; o.fast = fr / (double) tot; }
        }
        boolean usable = o.started && o.leadOn >= 0.95 && o.rail <= 0.001 && o.frRuns <= 1;
        o.word = !o.started ? "NO START" : usable ? "STARTS, LEAD ON, OFF THE RAIL" : "STARTS, NOT CLEAN";
        o.card.add("OFF-SKIN GATE: " + o.word + ".");
        o.card.add("1. Did a reading start: " + (o.started ? String.format(Locale.UK, "yes, %d s of 500 Hz ECG (%,d samples after the first 5 s).", o.secs, o.samples) : R == null ? "no: the strap sent no live ECG frames." : String.format(Locale.UK, "no: only %,d samples after the first 5 s.", o.samples)));
        o.card.add("2. Lead on: " + pct(o.leadOn) + " of the samples (the strap's own contact flag).");
        o.card.add("3. Rail and fast recovery: " + pct(o.rail) + " of the samples at the rail in " + o.railRuns + " runs; fast recovery " + pct(o.fast) + " in " + o.frRuns + " runs.");
        o.card.add(usable ? "The strap reads a 1 Mohm source without skin: the off-skin cell step (R2 straight across both electrodes) is possible. It is a separate run; this gate only records." : "Not clean enough for an off-skin cell step as it is. Record only: nothing else follows from it.");
        o.notes.put("offskin_started", o.started ? "yes " + o.secs + " s" : "no"); o.notes.put("offskin_lead_on", f(o.leadOn)); o.notes.put("offskin_rail", f(o.rail) + " runs " + o.railRuns); o.notes.put("offskin_fast", f(o.fast) + " runs " + o.frRuns); o.notes.put("offskin_word", o.word);
        return o;
    }
    private static String pct(double v) { return Double.isNaN(v) ? "n/a" : String.format(Locale.UK, "%.1f %%", 100 * v); }
    private static String f(double v) { return Double.isNaN(v) ? "n/a" : String.format(Locale.US, "%.4f", v); }
}
