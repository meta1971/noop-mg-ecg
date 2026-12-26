package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHTECG) NEW. Reads the phone for the pages of LightEcg (LightBuild's worker thread). Read only.
//   Old readings: the averaged beats that LightBeats has already read from the report heads (one small read a report, held in memory, at most MAX_READINGS); no raw reading is opened. The waves on them are found once an
//   opening and take a few hundredths of a second for some hundred readings. The clock's rule is fitted here too and its page kept as text until a reading is added. The runs: the lead packets LightMore has read; joins are kept by LeadHistory. The arrows of all runs are kept as text in cacheDir/light_keep.

import java.util.List;

final class LightEcgRead {
    private LightEcgRead() {}

    static final int MAX_RUNS = LeadStore.KEEP;
    static final String BUSY = "Your readings could not be read just now.";
    private static LightPages.Out out(String json, String why) { return json == null ? LightPages.Out.none(why) : LightPages.Out.json(json); }
    private static String none() { return CopyB.B || CopyB.H ? LightLeads.OTHER : LightLeads.NO_RUN; }
    private static String need(int n, int have) { return String.format(java.util.Locale.UK, LightEcg.NEED, n, have); }

    /** The stored beats with their waves, oldest first; worked out once an opening. */
    static List<LightEcg.Read> reads(LightBuild.Src s) {
        if (s.reads155 == null) { List<LightBeats.Rec> l = LightBeats.regular155(s.c); s.wrist155 = l.isEmpty() ? !CopyB.C : l.get(0).place.startsWith("Wrist"); s.reads155 = LightEcg.reads(l, s.tz); }
        return s.reads155;
    }
    static LightPages.Out lead(LightBuild.Src s) { return out(LightEcg.lead(LightMore.packets(s), LightMore.runs(s), s.tz), none()); }
    static LightPages.Out sdip(LightBuild.Src s) { List<LightEcg.Read> l = reads(s); return out(LightEcg.dip(l, s.tz, s.wrist155), need(LightEcg.MIN_DIP, l.size())); }
    static LightPages.Out parts(LightBuild.Src s) { List<LightEcg.Read> l = reads(s); return out(LightEcg.parts(l, s.tz, s.wrist155), "This page needs " + LightEcg.MIN_SET + " clear ECG readings at rest, either after 19:00 or before noon."); }
    static LightPages.Out clock(final LightBuild.Src s) {
        if (CopyB.B || CopyB.C || CopyB.H) return LightPages.Out.none(LightEcg.STRAP_A); List<LightEcg.Read> l = reads(s); if (!s.wrist155) return LightPages.Out.none(LightEcg.STRAP_A); String m = LightEcg.clockMore(l, s.tz); if (!m.isEmpty()) return LightPages.Out.none(m);
        StringBuilder k = new StringBuilder("1|").append(s.tz.getID()); for (LightEcg.Read r : l) k.append('|').append(r.ts).append(':').append(java.util.Arrays.hashCode(r.g)); String key = Integer.toHexString(k.toString().hashCode()) + "-" + l.size(), j = LightMore.kept(s.c, "clock", key);
        if (j == null) { j = LightEcg.clock(l, s.tz, new NightChest.Stop() { @Override public boolean stop() { return s.stop(); } }); if (j != null && !s.stop()) LightMore.keep(s.c, "clock", key, j); }
        return out(j, BUSY);
    }
    static LightPages.Out faster(LightBuild.Src s) { List<LightEcg.Read> l = reads(s); LightEcg.Give g = LightEcg.give(l, s.tz); String m = LightEcg.fasterMore(g); return out(m.isEmpty() ? LightEcg.faster(l, g, s.tz) : null, m.isEmpty() ? BUSY : m); }
    static LightPages.Out arrow(LightBuild.Src s) {
        List<LeadPacket> l = LightMore.packets(s); StringBuilder k = new StringBuilder("1|").append(s.tz.getID()); for (LeadPacket p : l) k.append('|').append(p.key()).append(p.letter); String key = Integer.toHexString(k.toString().hashCode()) + "-" + l.size(), j = LightMore.kept(s.c, "arrow", key);
        if (j == null) { j = LightEcg.arrow(LightLeads.runs(l, MAX_RUNS), s.tz); if (j != null && !s.stop()) LightMore.keep(s.c, "arrow", key, j); }
        return out(j, CopyB.B || CopyB.H ? LightLeads.OTHER : "This lights up after two lead runs with a strap on the wrist and one on the ankle. " + LightLeads.HERE);
    }
}
