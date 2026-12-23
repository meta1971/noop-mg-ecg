package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (TESTLIST) the big timer of 'B   Cell steps' (SimLabSheet.tick, the run's own clock): the next switch, its countdown, and what to say 5 s before it and at it. The run,
//   its switch times (the ones on its row since 0.116.0) and its 7:05 end are unchanged. Pure; tested off the phone (Runs151Test). play() is the small Android part: buzz, beep, voice.

import java.util.Locale;

final class CellCue {
    private CellCue() { }

    static final int[] AT = { 60, 120, 180, 240, 300, 360 };
    static final int END_S = 425, WARN_S = 5, NOW_S = 3;
    private static int prev = -1; private static long prevStart;

    static boolean on(int i) { return i % 2 == 0; }
    private static String clock(int s) { return String.format(Locale.UK, "%d:%02d", s / 60, s % 60); }

    /** The large line. */
    static String big(int s) {
        for (int i = 0; i < AT.length; i++) {
            if (s >= AT[i] && s < AT[i] + NOW_S) return "SWITCH " + (on(i) ? "ON" : "OFF") + " NOW";
            if (s < AT[i]) return (on(i) ? "ON" : "OFF") + " in " + clock(AT[i] - s);
        }
        return s >= END_S ? "DONE" : "Ends in " + clock(END_S - s);
    }

    /** The line under it. */
    static String small(int s) {
        int k = -1; for (int i = 0; i < AT.length; i++) if (s >= AT[i]) k = i;
        String now = k < 0 || !on(k) ? "OFF" : "ON";
        return clock(Math.min(s, END_S)) + " of " + clock(END_S) + "  \u00b7  switch should be " + now + "  \u00b7  keep still";
    }

    /** { pulses, voice } when the run goes from second prev to second s; null = nothing. A cue missed by more than 2 s is not given late. */
    static String[] event(int prev, int s) {
        for (int i = AT.length - 1; i >= 0; i--) {
            if (RunsToDo.hit(AT[i], prev, s)) return new String[] { "2", "Switch " + (on(i) ? "on" : "off") + " now." };
            if (RunsToDo.hit(AT[i] - WARN_S, prev, s)) return new String[] { "1", "Switch " + (on(i) ? "on" : "off") + " in five seconds." };
        }
        return null;
    }

    /** Once per tick of the run (main thread): the timer on the cue pill and, once each, the buzz, beep and voice. */
    static void tick(EcgPage p, NewLookActivity a, int s, long readingStartMs) {
        p.simCueBig(big(s), small(s));
        if (prevStart != readingStartMs) { prevStart = readingStartMs; prev = s; p.speak("", false); return; }      // the speech engine is made ready at the first tick
        String[] e = event(prev, s); prev = s;
        if (e == null) return;
        LeadRun.buzz(a, "2".equals(e[0]) ? 2 : 1);
        beep("2".equals(e[0]));
        p.speak(e[1], true);
    }

    static void beep(boolean two) {
        try {
            final android.media.ToneGenerator tg = new android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 100);
            tg.startTone(two ? android.media.ToneGenerator.TONE_PROP_BEEP2 : android.media.ToneGenerator.TONE_PROP_BEEP, 400);
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { @Override public void run() { try { tg.release(); } catch (Throwable ignored) { } } }, 900L);
        } catch (Throwable ignored) { }
    }
}
