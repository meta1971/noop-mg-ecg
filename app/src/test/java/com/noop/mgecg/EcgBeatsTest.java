package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;

/** Beat detector on the 10 real live seconds held in the repository (sample of 29 Oct 2026, about 65 bpm, strap B), live and stored copies. */
public final class EcgBeatsTest {
    private EcgBeatsTest() {}

    static List<byte[]> frames(String prefix) throws Exception {
        List<byte[]> out = new ArrayList<>();
        for (String s : T.lines("mg_live_r16_126_sample.txt")) {
            if (!s.startsWith(prefix)) continue;
            String hex = s.substring(s.indexOf(':') + 1).trim();
            byte[] f = new byte[hex.length() / 2];
            for (int i = 0; i < f.length; i++) f[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
            out.add(f);
        }
        return out;
    }

    static double[] trace(List<byte[]> fr) {
        double[] x = new double[fr.size() * 500];
        for (int i = 0; i < fr.size(); i++) for (int k = 0; k < 500; k++) x[i * 500 + k] = EcgR16Analyzer.sample(fr.get(i), k);
        return x;
    }

    public static void main(String[] a) throws Exception {
        T.suite("EcgBeatsTest");
        List<byte[]> live = frames("LIVE"), stored = frames("STORED");
        T.eq("live seconds", 10, live.size());
        T.ok("every live second usable", allUsable(live));
        T.ok("no live second flagged by tagFlag (contact, fast recovery, lead-off)", noTag(live));
        List<Integer> pk = EcgR16Analyzer.peaks(trace(live));
        T.ok("beats found in 10 s (60-70 bpm reading): " + pk.size(), pk.size() >= 9 && pk.size() <= 11);
        int out = 0;
        for (int i = 1; i < pk.size(); i++) { double ms = (pk.get(i) - pk.get(i - 1)) * 2.0; if (ms < 850 || ms > 1050) out++; }
        T.eq("beat intervals outside 850-1050 ms", 0, out);
        T.eq("stored copy gives the same beats as the live copy", pk, EcgR16Analyzer.peaks(trace(stored)));
        EcgR16Analyzer.Peaks fine = EcgR16Analyzer.peaksFine(trace(live), EcgR16Analyzer.ALIGN_PASSES);
        T.eq("peaksFine and peaks give the same count", pk.size(), fine.pk.size());
        boolean threw = false; EcgR16Analyzer.Result r = null;
        try { r = EcgR16Analyzer.analyse(live); } catch (Throwable t) { threw = true; System.out.println("analyse threw " + t); }
        T.ok("analyse() on the 10 s does not throw and returns a result", !threw && r != null);
        T.ok("a flat trace gives no beats", EcgR16Analyzer.peaks(new double[5000]).size() == 0);
        System.exit(T.done());
    }

    static boolean allUsable(List<byte[]> l) { for (byte[] f : l) if (!EcgR16Analyzer.usable(f)) return false; return true; }
    static boolean noTag(List<byte[]> l) { for (byte[] f : l) if (EcgR16Analyzer.tagFlag(f)) return false; return true; }
}
