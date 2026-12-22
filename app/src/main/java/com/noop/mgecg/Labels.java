package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (C) strapCheck in the IFU-aligned words (StrapWords): result 6's note and retake rule, result 2 with only the noise bit, the doctor line only when the strap says possible AFib.
// FILE VERSION 0.147.0 (19 Dec 2026): (TN) MERGE of FIX-B's NEEDS: the result-code list says '5 high heart rate (readable)'; strapCheck shows StrapVerdict.label147 (the one result-5 label); code 0 uses StrapVerdict.VERDICT_TIME (one verdict-time figure everywhere).
// FILE VERSION 0.147.0 (19 Dec 2026): (TEXTS) res.opcodes / res.opcodes_reading: opcode 62 is no longer sent / the in-reading probe is off since 0.146.1 (AUDIT-TEXT M3); strapCheck code 0: about 40 seconds, the last 30 with the finger never lifting (M6, the figure FIX-B uses in Explain / EcgPage).
// FILE VERSION 0.144.0 (17 Dec 2026): (HRTEXT) strapCheck(code, hr, mask, ourHr) and strapHrNote / strapHrOff / ecgHr: when the strap's heart-rate byte differs from the ECG's own heart rate by more than 5 bpm, one plain sentence says so (deepecg 17 Dec: 39 of 369 verdict readings, the byte higher in 37). Text only: the category, the result code and the stored strap_hr do not change.
// FILE VERSION 0.117.0 (6 Dec 2026): NEW (UX plan U2; B2 fixes per plan117 section 4: pct "75 %", strapCheck "heart rate N bpm", res.restart "sensor-chip notice", term.noise_825
//   "Your own usual is on Trends > Signal noise", Restart strap at the top of Research and tests; NO_STRAP_T etc. unchanged). Plain words for the technical names the screens show today, in ONE table: id, the 0.115.0 label, the plain label,
//   what it means (for the explain sheet, which keeps the technical name) and whether the row moves behind the Research switch. Also the plain texts of the error and
//   empty states, and one number format per unit (µV, mV, bpm, ms, %, durations; Locale.UK; one dash for a missing value). Pure Java (no Android), tested off the phone.
//   Text only: nothing here changes a measurement, a file, a preference or anything sent to the strap.

import java.util.Locale;

final class Labels {
    private Labels() {}

    static final int ID = 0, TECH = 1, PLAIN = 2, MEANS = 3, WHERE = 4;
    /** "R" = the row moves behind the Research switch in Simple mode; "" = it stays in both modes (only its words change). */
    static final int FLAG = 5;

    /**
     * {id, label as shown in 0.115.0 (or the term), plain label, what it means (explain sheet; the technical name stays here), where it shows, research flag}.
     * Ids are stable keys for code; the second column is matched too, so a screen can look up the words it shows today.
     */
    static final String[][] TABLE = {
        // ---- record and stream names (Strap data, explain sheets, Full pull README)
        {"rec.r16", "R16", "Raw ECG (500 a second)", "The strap's raw ECG record (layout 16): 500 samples a second, the source of every report.", "Strap data, explain sheets", "R"},
        {"rec.r17", "R17", "Strap-filtered ECG (100 a second)", "The strap's own filtered ECG (layout 17): R16 high-passed at 0.5 Hz, mains notches, low-passed, kept every 5th sample.", "Strap data, explain sheets", "R"},
        {"rec.r18", "R18", "Per-second record", "One record a second (layout 18): optical heart rate, beat intervals, motion, skin temperature.", "Strap data", "R"},
        {"rec.r20", "R20", "Pulse-light record", "The raw optical record (layout 20), 50 samples a second: green light (the pulse), dark and infrared readings.", "Strap data", "R"},
        {"rec.r21", "R21", "Motion record", "Accelerometer and gyroscope (layout 21), 100 samples a second, only while live motion is asked for.", "Strap data", "R"},
        {"chip.afe", "AFE", "Sensor chip", "The strap's analogue front end (MAX86176): it measures the ECG and the pulse light.", "Strap data, Research", ""},
        {"chip.max86176", "MAX86176", "Sensor chip", "The analogue front-end chip inside the strap (AFE).", "Strap data", ""},
        {"chip.not_applying", "AFE_NOT_APPLYING", "Sensor chip not taking its settings", "The strap console prints \"SIGPROC: received AFE settings don't match requested\" (every 20 s) or no \"Set ECG ON\" at an ECG start. A strap restart cleared it on 6 Dec.", "Home banner, Strap data", ""},
        {"term.opcode", "opcode", "strap command", "A numbered command the app sends to the strap (for example 29 restarts it).", "Research", "R"},
        {"term.counts", "counts", "raw units", "The strap's own number for the ECG; the app turns it into microvolts with the ECG scale.", "Your numbers, Strap data", "R"},
        {"term.uv", "uV", "µV (microvolts)", "Millionths of a volt. One beat on the wrist is about 1,000 µV.", "every screen", ""},
        {"term.rmssd", "RMSSD", "HRV (beat-to-beat change)", "Root mean square of successive differences between beats, in ms: the usual short-term HRV figure.", "ECG, Heart, Rhythm", ""},
        {"term.qtcf", "QTcF", "QT corrected for heart rate", "QT interval corrected with Fridericia's formula (QT divided by the cube root of the beat gap). Experimental on the wrist.", "Doctor page, ECG tiles", ""},
        {"term.q3", "q3 seconds", "best-signal seconds", "Seconds the strap itself marked quality 3 (its best) with full contact.", "Reading end rule", ""},
        {"term.fast_recovery", "fast recovery", "strap resetting after a jolt", "The strap's own flag while its amplifier recovers from a step (fingers on or off, a knock). Those samples are left out.", "Live coach, Strap data", ""},
        {"term.rail", "rail", "signal too large (clipped)", "The amplifier's limit (about ±126,900 raw units). Clipped samples are left out.", "Live coach, Strap data", ""},
        {"term.lead_off", "lead-off", "finger contact", "The strap's contact bit and its lead-off impedance figure (I, Q).", "Live coach, notes", ""},
        {"term.noise_825", "Noise QRS band 8-25 Hz", "Signal noise", "Noise between the beats in the 8-25 Hz band (the band the beats live in), µV. Your own usual is on Trends > Signal noise.", "ECG reading page", ""},
        {"term.sqi", "SQI", "Signal quality score", "The reading's signal quality index (X12 rules).", "Report", ""},
        {"term.event63", "STRAP BATTERY (EVENT 63)", "STRAP BATTERY", "The strap's battery report (event 63): capacity, currents, temperatures.", "Strap data", ""},
        // ---- the ECG reading page
        {"ecg.strap_check", "STRAP CHECK", "STRAP'S RHYTHM CHECK", "The strap's built-in rhythm classification (status bytes 23-27 of the live frame), the same mapping as the WHOOP app. Research only.", "ECG reading page ring", ""},
        {"ecg.strap_verdict", "Strap verdict", "Strap's rhythm check", "The strap's own result code and heart rate at about 41 s (StrapVerdict).", "ECG result", ""},
        // was: {"ecg.strap_code", "strap code", "result code", "The strap's result byte: 1 sinus rhythm range, 2 unreadable, 3 low heart rate, 4 possible AFib, 5 high heart rate, 6 inconclusive.", "ECG result", ""},      // 0.147.0 TN (was)
        {"ecg.strap_code", "strap code", "result code", "The strap's result byte: 1 sinus rhythm range, 2 unreadable, 3 low heart rate, 4 possible AFib, 5 high heart rate (readable), 6 inconclusive.", "ECG result", ""},      // 0.147.0 TN: the one result-5 label (FIX-B)
        {"ecg.noise_ring", "NOISE", "SIGNAL NOISE", "Noise between the beats, 8-25 Hz band, µV. Under 27 is good.", "ECG reading page ring", ""},
        {"ecg.grade", "GRADE", "READING QUALITY", "The report's quality grade A to D, from the clean time and the beat noise.", "ECG ready page ring, readings list", ""},
        {"ecg.r_wave", "R WAVE", "BEAT HEIGHT", "Height of the R wave of the average beat, mV (scale measured ±5 %).", "ECG tiles", ""},
        {"ecg.auto_stop", "Auto-stop", "Stop when the report is good enough", "Stops the reading when the expected noise on the average beat reaches 3, 4 or 5 µV (strict, normal, relaxed).", "Reading setup", ""},
        {"ecg.auto_3", "3 uV", "Strict", "Auto-stop at an expected 3 µV of noise on the average beat (longest reading).", "Reading setup", ""},
        {"ecg.auto_4", "4 uV", "Normal", "Auto-stop at an expected 4 µV of noise on the average beat.", "Reading setup", ""},
        {"ecg.auto_5", "5 uV", "Relaxed", "Auto-stop at an expected 5 µV of noise on the average beat (shortest reading).", "Reading setup", ""},
        {"ecg.lab", "Lab: tests A to F", "Guided tests", "Timed 45 s research runs A to F (posture, breathing, stand test), each with cues.", "ECG ready page", "R"},
        {"ecg.lead_runs", "3-lead and 6-lead run", "Multi-strap run", "A shared start of two or three straps on different body sites (TRI-GO).", "ECG ready page pill", "R"},
        {"ecg.trigo", "TRI-GO", "Shared start (2 or 3 straps)", "The three app copies (A, B, C) start their straps together.", "ECG page, settings", "R"},
        {"ecg.twelve_lead", "12-lead session: three straps", "Chest-lead session (3 straps)", "A 12-lead style session built from runs of three straps.", "ECG tab", "R"},
        {"ecg.h10", "H10", "Polar H10 chest strap", "The Polar H10 chest strap used as a reference.", "Settings, report", ""},
        // ---- the report screen
        {"rep.send", "Send", "Send data (zip)", "The whole pull of this reading as one zip (raw frames, notes, console): for analysis, not for a doctor.", "Report, ECG tab, ECG result", ""},
        {"rep.pro_pdf", "Pro PDF", "Full PDF report", "The professional report made from the reading's own 500 Hz frames.", "Report", ""},
        {"rep.save_pdf", "Save PDF", "Print or save as PDF", "Prints the report page through Android's print screen (choose Save as PDF).", "Report", ""},
        {"rep.full_pull", "Full pull", "Send data (zip)", "Older name of Send.", "Today sync row", ""},
        // ---- You > Settings
        {"set.liveraw", "Live raw 500 Hz during readings (command 126)", "Live ECG stream during readings", "Asks the strap for its live 500 Hz stream (command 126). Off, On at start (default) or Staged (a test).", "ECG readings", "R"},
        {"set.near_live", "Near-live 500 Hz during readings", "Near-live 500 Hz during readings", "Kept as it is (research row).", "ECG readings", "R"},
        {"set.autorestart", "Auto-restart at the 10-minute cap", "Start again after 10 minutes", "The strap ends a reading at 10 minutes; this starts the next one by itself.", "ECG readings", "R"},
        {"set.pro_display", "ECG pro display", "Steadier live baseline", "Spline baseline and markers on the live graph (display only).", "ECG graph", "R"},
        {"set.view500", "Show the 500 Hz graph when live raw frames arrive", "Show the live 500 Hz graph", "Display only.", "ECG graph", "R"},
        {"set.smooth500", "500 Hz graph smoothing (display only)", "Live graph smoothing", "Smooth, light or off between the beats; the beats keep their shape. Display only.", "ECG graph", "R"},
        {"set.scale", "ECG scale, microvolts per count", "ECG size calibration", "Microvolts per raw unit (0.06358, measured ±5 % on held runs).", "Your numbers", "R"},
        {"set.chain", "What is known about the ECG chain", "How the strap measures the ECG", "Gain table, output limit, high-pass, range, noise.", "Your numbers", "R"},
        {"set.strap_model", "ECG strap model (headline)", "Strap filter model for QT", "Which strap high-pass model the headline QT, T and ST use (every report lists all of them).", "Your numbers", "R"},
        {"set.custom_corner", "Custom corner in the scenario list", "Extra filter corner to compare", "One more high-pass corner in the report's model list.", "Your numbers", "R"},
        {"set.hf", "Detail beat: undo roll-off above 40 Hz", "Sharpen the detail beat", "Undoes the strap's low-pass roll-off above 40 Hz on the detail beat only.", "Your numbers", "R"},
        {"set.graph_lp", "Live graph: low-pass filter", "Live graph: smoothing filter", "Off, 40, 30 or 20 Hz. Display only.", "Your numbers", "R"},
        {"set.graph_stab", "Live graph: baseline stabiliser", "Live graph: steady baseline", "Off or 0.5 Hz. Display only.", "Your numbers", "R"},
        {"res.packets", "Show the packet counters on the screen", "Show data-packet counters", "Counts of the strap's packets on the reading page.", "Research and tests", "R"},
        {"res.settle128", "Research: averaged beat, QT and HRV from 12.8 s", "Early average beat (from 12.8 s)", "Starts the averaged beat, QT and HRV after 12.8 s instead of later.", "Research and tests", "R"},
        {"res.clock_subsec", "Set the strap clock to the sub-second", "Set the strap clock precisely", "Sets the strap clock to the phone's sub-second.", "Research and tests", "R"},
        {"res.reconstructed", "Write reconstructed_waveform files (old pulse-packet rebuild, unused)", "Old waveform rebuild files (unused)", "Old pulse-packet rebuild; unused.", "Research and tests", "R"},
        {"res.imu", "Live motion capture (test)", "Watch arm movement during readings (test)", "Asks the strap for its motion stream during a reading (START_RAW_DATA, TOGGLE_IMU_MODE).", "Research and tests", "R"},
        {"res.filtered127", "TEST: save filtered ECG (command 127)", "Save the strap-filtered ECG (test)", "Asks for the strap's 100 Hz filtered stream (command 127).", "Research and tests", "R"},
        {"res.config_scan", "Read strap settings (read-only)", "List the strap's setting names (read-only)", "Sends only name-list and value reads (115 / 116 / 121, 117 / 118 / 128). Nothing is written.", "Research and tests > RESEARCH", "R"},
        {"tools.device_settings", "Read strap settings (read-only) [ECG tools]", "Show 8 strap settings (read-only)", "Reads 8 named settings (about 6 s). A different action from the RESEARCH reader of the same old name.", "ECG > More tools", "R"},
        {"res.afe_read", "Read AFE registers (read-only)", "Read the sensor chip's settings (read-only)", "Seven read-only GET commands (26, 34, 40, 42, 44, 84, 98).", "Research and tests > RESEARCH", "R"},
        // was: {"res.opcodes", "Read opcodes (read-only)", "Ask the strap for its settings (read-only)", "Read-only GET commands with documented bodies (26, 11, 147, 1, 152, 84, 141, 67, 2, 76, 80, 40, 42, 44, 98, 62 x 132).", "Research and tests > RESEARCH", "R"},      // 0.147.0 TEXTS (was)
        {"res.opcodes", "Read opcodes (read-only)", "Ask the strap for its settings (read-only)", "Read-only GET commands with documented bodies (26, 11, 147, 1, 152, 84, 141, 67, 2, 76, 80, 40, 42, 44, 98). Opcode 62 is no longer sent: it set off the sensor-chip fault 3 times out of 3.", "Research and tests > RESEARCH", "R"},      // 0.147.0 TEXTS: TEXTS (AUDIT-TEXT M3; KNOWLEDGE 5: 0.146.1 refuses GET 62)
        // was: {"res.opcodes_reading", "Read opcodes during the next reading (read-only)", "Read strap settings during the next reading (read-only)", "Read-only GETs 11, 26, 62, 84, 147, 152 during one reading, then it switches itself off.", "Research and tests > RESEARCH", "R"},      // 0.147.0 TEXTS (was)
        {"res.opcodes_reading", "Read opcodes during the next reading (read-only)", "Read strap settings during the next reading (read-only)", "Off since 0.146.1: its 1-second reads were opcode 62, which set off the sensor-chip fault.", "Research and tests > RESEARCH", "R"},      // 0.147.0 TEXTS: TEXTS (AUDIT-TEXT M3): InReadingProbe refuses to arm since 0.146.1
        {"res.lab_s", "Scale lab (S) in the ECG Lab", "Scale test (needs the divider)", "Adds the scale and corner test S to Guided tests.", "Research and tests > RESEARCH", "R"},
        {"res.restart", "Restart strap", "Restart strap", "One user-confirmed REBOOT_STRAP (29). Stays visible in Simple mode: it is the fix for the sensor-chip notice.", "Research and tests (top)", ""},
        {"tools.live_frames", "Live frames (watch the strap's packets arrive)", "Live data packets", "Every packet the strap sends, counted and listed.", "You > Tools", "R"},
        {"tools.older", "Older screens (ECG tools)", "Older screens", "The screens before 0.9.0.", "You > Tools", "R"},
        {"tools.code", "Save the analysis code (Python and Java) to Downloads", "Save the analysis code", "Python and Java sources of the report.", "ECG > More tools", "R"},
        {"tools.stored", "Recover readings from the strap's stored data", "Recover readings from the strap", "Rebuilds readings from the strap's stored history.", "ECG > More tools", "R"},
        {"tools.bp_research", "Blood pressure research capture", "Blood pressure research capture", "Research capture around a cuff reading.", "ECG > More tools", "R"},
    };

    /** The row for an id or a 0.115.0 label; null when unknown. */
    static String[] row(String key) {
        if (key == null) return null;
        for (String[] r : TABLE) if (r[ID].equals(key)) return r;
        for (String[] r : TABLE) if (r[TECH].equals(key)) return r;
        return null;
    }

    /** The plain label for an id or an old label; the key itself when it is not in the table (so a missing row never blanks a screen). */
    static String plain(String key) { String[] r = row(key); return r == null ? key : r[PLAIN]; }

    /** The label a screen shows: plain in Simple mode; in Research mode the plain label with the technical name in brackets when the two differ. */
    static String shown(String key, boolean research) {
        String[] r = row(key);
        if (r == null) return key;
        if (!research || r[PLAIN].equals(r[TECH]) || r[TECH].contains("[")) return r[PLAIN];
        return r[PLAIN] + " (" + r[TECH] + ")";
    }

    /** The explain-sheet text: the plain label, what it means, and the technical name. */
    static String explain(String key) {
        String[] r = row(key);
        if (r == null) return "";
        String tech = r[TECH].replace(" [ECG tools]", "");
        return r[PLAIN] + ": " + r[MEANS] + (r[PLAIN].equals(tech) ? "" : " Technical name: " + tech + ".");
    }

    /** True for a row that moves behind the Research switch in Simple mode. */
    static boolean researchOnly(String key) { String[] r = row(key); return r != null && "R".equals(r[FLAG]); }

    // ------------------------------------------------------------------ error and empty states, in plain words
    static final String NO_STRAP_T = "Strap not connected";
    static final String NO_STRAP_B = "Keep the strap on your wrist and the phone close. It reconnects by itself, usually within a minute. A reading starts once it is back.";
    static final String BT_OFF_T = "Bluetooth is off";
    static final String BT_OFF_B = "Turn Bluetooth on so the phone can reach the strap.";
    static final String NO_READING_T = "No ECG reading yet";
    static final String NO_READING_B = "Sit with your forearm on a table and rest two fingertips lightly on the metal clasp. A reading takes about two and a half minutes.";
    static final String PREPARING_T = "Making your report";
    static final String PREPARING_B = "It appears here by itself, usually within a minute.";
    static final String CHIP_T = "Strap sensor needs a restart";
    static final String CHIP_FIX = "Restart the strap (You > Research and tests > Restart strap). It keeps its stored data and comes back in about 30 seconds.";

    /** After a reading: contact. offS = seconds with the fingers off, durS = the reading's length. Null when contact was fine (under 10 % off). */
    static String poorContact(int offS, int durS) {
        if (durS <= 0 || offS * 10 < durS) return null;
        return "Poor contact: the fingers were off the clasp for " + offS + " of " + durS + " seconds. Rest two fingertips lightly on the metal clasp with the forearm on a table, then take another reading.";
    }

    /** The strap's rhythm check in plain words, for the result card (code = status byte 23, mask = byte 26). Research only, never a diagnosis. */
    static String strapCheck(int code, int hr, int mask) {
        // was: if (code == 0) return "The strap's rhythm check did not finish: it needs about 40 seconds of steady contact.";      // 0.147.0 TEXTS (was)
        if (code == 0) return "The strap's rhythm check did not finish: it needs " + StrapVerdict.VERDICT_TIME + ".";      // 0.147.0 TEXTS: the ONE verdict-time figure (StrapVerdict.VERDICT_TIME, as Explain's result card and EcgPage's no-verdict line; FIX-A M6 40 s / last 30 s, FIX-B T6 wording; merge)
        // was: if (code == 6) return "Inconclusive: the strap's check could not decide from this reading. Take another reading, sitting still with the forearm on a table.";      // 0.148.0 C (was)
        if (code == 6) return StrapWords.R6_LABEL + ". " + StrapWords.R6_NOTE + ". Take another reading, sitting still with the forearm on a table; after three failed tries, wait 15 minutes.";      // 0.148.0 C: W6 / W7
        if (StrapWords.noiseOnly(code, mask)) return "Unreadable: " + StrapWords.NOISE_ONLY + ". If the app's analysis is not readable either, take another reading.";      // 0.148.0 C: HYPNOS 1 (result 2, noise bit only)
        if (code == 2) {
            String why = unreadableWhy(mask);
            return "Unreadable: the strap could not read this one" + (why.isEmpty() ? "." : ": " + why + ".") + " Take another reading.";
        }
        // was: return StrapVerdict.category(code, hr) + " (the strap's own check, heart rate " + hr + " bpm). Research only, not a diagnosis.";      // 0.147.0 TN (was)
        // was: return StrapVerdict.label147(code, hr) + " (the strap's own check, heart rate " + hr + " bpm). Research only, not a diagnosis.";      // 0.147.0 TN: display label (result 5 at 100-200 bpm = High heart rate (readable)); category() strings stay keys      // 0.148.0 C (was)
        return StrapWords.label(code, hr) + " (the strap's own check, heart rate " + hr + " bpm). Research only, not a diagnosis." + (StrapWords.saysPossibleAf(code, hr) ? " " + StrapWords.DOCTOR_AF : "");      // 0.148.0 C: IFU-aligned label; W10 doctor line only on the strap's possible AFib
    }

    // 0.144.0 HRTEXT begin
    /** The strap's heart-rate byte (27) and the ECG's own heart rate (bpm) disagree by more than this: the strap probably counted extra beats (or missed some) and its label
     *  may be off. OBSERVED (deepecg, 17 Dec): |byte - ECG| > 5 in 39 of 369 verdict readings, the byte higher in 37 (result 6: 27, result 1: 6, result 4: 4, result 5: 2). */
    static final int STRAP_HR_OFF_BPM = 5;
    static boolean strapHrOff(int hr, int ourHr) { return hr > 1 && ourHr > 0 && Math.abs(hr - ourHr) > STRAP_HR_OFF_BPM; }
    /** " The strap counted 70 bpm; the ECG shows 35 bpm, so it probably counted extra beats and its label may be off." when strapHrOff, else "". Text only. */
    static String strapHrNote(int hr, int ourHr) {
        if (!strapHrOff(hr, ourHr)) return "";
        return " The strap counted " + hr + " bpm; the ECG shows " + ourHr + " bpm, so it probably " + (hr > ourHr ? "counted extra beats" : "missed beats") + " and its label may be off.";
    }
    /** strapCheck with the ECG's own heart rate (0 = unknown: the text is strapCheck's). The category is never changed. */
    static String strapCheck(int code, int hr, int mask, int ourHr) { return strapCheck(code, hr, mask) + (code == 0 ? "" : strapHrNote(hr, ourHr)); }
    /** The ECG's heart rate from a median beat gap in seconds (Live500.medianRrS); 0 when unknown. */
    static int ecgHr(double rrS) { return Double.isNaN(rrS) || rrS <= 0 ? 0 : (int) Math.round(60.0 / rrS); }

    // 0.144.0 HRTEXT end
    /** The strap's unreadable reasons (byte 26 bits 0-3) as what to do. */
    static String unreadableWhy(int mask) {
        StringBuilder b = new StringBuilder();
        if ((mask & 1) != 0) b.append("the signal was very small (press the fingertips flat)");
        if ((mask & 2) != 0) b.append(b.length() > 0 ? "; " : "").append("too much noise (relax the hand, keep still)");
        if ((mask & 4) != 0) b.append(b.length() > 0 ? "; " : "").append("the signal kept changing (keep still)");
        if ((mask & 8) != 0) b.append(b.length() > 0 ? "; " : "").append("not enough data (keep going for at least 45 seconds)");
        return b.toString();
    }

    /** The sensor-chip banner from the AfeHealth counts (times seen this boot, the clock time of the first line, ECG starts without "Set ECG ON" / starts covered). */
    static String chipBanner(char strap, int seen, String since, int noSetOn, int covered) {
        StringBuilder b = new StringBuilder("Strap ").append(strap).append("'s sensor chip is not taking its settings");
        if (seen > 0) b.append(" (seen ").append(seen).append(seen == 1 ? " time" : " times").append(since == null || since.isEmpty() ? "" : " since " + since).append(")");
        b.append(". ECG readings may be affected");
        if (covered > 0 && noSetOn > 0) b.append(": the ECG did not switch on properly at ").append(noSetOn).append(" of ").append(covered).append(covered == 1 ? " start" : " starts");
        return b.append(". ").append(CHIP_FIX).toString();
    }

    // ------------------------------------------------------------------ one number format per unit (display only; files keep Locale.US)
    static final String MISSING = "—";      // one dash for every missing value (today the screens mix "--", "-" and "—")
    private static boolean bad(double v) { return Double.isNaN(v) || Double.isInfinite(v); }
    /** Microvolts, whole numbers: "27 µV". */
    static String uv(double v) { return bad(v) ? MISSING : String.format(Locale.UK, "%d µV", Math.round(v)); }
    /** Millivolts, two decimals: "1.08 mV". */
    static String mv(double v) { return bad(v) ? MISSING : String.format(Locale.UK, "%.2f mV", v); }
    /** Heart rate, whole beats: "64 bpm". */
    static String bpm(double v) { return bad(v) || v <= 0 ? MISSING : String.format(Locale.UK, "%d bpm", Math.round(v)); }
    /** Milliseconds, whole: "377 ms". */
    static String ms(double v) { return bad(v) ? MISSING : String.format(Locale.UK, "%d ms", Math.round(v)); }
    /** Percent, whole, a space before the sign (0.117.0, as the report and PDFs): "75 %". */
    static String pct(double v) { return bad(v) ? MISSING : String.format(Locale.UK, "%d %%", Math.round(v)); }
    /** A length of time: under a minute "45 s", under an hour "2:30", else "7 h 32 min". */
    static String dur(double s) {
        if (bad(s) || s < 0) return MISSING;
        long t = Math.round(s);
        if (t < 60) return t + " s";
        if (t < 3600) return (t / 60) + ":" + (t % 60 < 10 ? "0" : "") + (t % 60);
        long m = (t + 30) / 60;
        return (m / 60) + " h" + (m % 60 == 0 ? "" : " " + (m % 60) + " min");
    }
}
