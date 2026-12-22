package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (D) NEW (agent RECOV's HrvBalanceTest). HrvBalance pins: the 7-night value, the usual mean +- 0.5 SD band, the levels, the card line. Runs like the other suites (T).
import java.util.ArrayList;
import java.util.List;

public final class HrvBalanceTest {
    private HrvBalanceTest() {}
    static final long T0 = 1797800000L, D = 86400L;
    static TodayModel.NightStat n(long bed, double rmssd, double cover) { TodayModel.NightStat s = new TodayModel.NightStat(); s.bed = bed; s.rmssd = rmssd; s.cover = cover; return s; }

    public static void main(String[] a) {
        T.suite("HrvBalanceTest");
        // 20 usual nights 8-27 days before: ln values alternate ln 14 / ln 16 -> mean ln(sqrt(14*16)), SD of the 20
        List<TodayModel.NightStat> ns = new ArrayList<>();
        for (int i = 8; i < 28; i++) ns.add(n(T0 - i * D, i % 2 == 0 ? 14 : 16, 85));
        double m = 0.5 * (Math.log(14) + Math.log(16)), h = 0.5 * (Math.log(16) - Math.log(14)), sd = h * Math.sqrt(20.0 / 19.0);
        // the last 7 nights: 6 earlier at 16 ms + tonight at 16 ms
        for (int i = 1; i < 7; i++) ns.add(n(T0 - i * D, 16, 85));
        ns.add(n(T0, 16, 85));
        HrvBalance.Result r = HrvBalance.of(ns, T0);
        double base = 0; int k = 0; for (TodayModel.NightStat o : ns) if (o.bed < T0) { base += Math.log(o.rmssd); k++; }
        double mu = base / k, v = 0; for (TodayModel.NightStat o : ns) if (o.bed < T0) v += (Math.log(o.rmssd) - mu) * (Math.log(o.rmssd) - mu);
        double s = Math.max(HrvBalance.LN_SD_FLOOR, Math.sqrt(v / (k - 1)));
        T.eq("usual nights: the 26 earlier nights in 30 days", 26, r.nBase);
        T.near("mean ln of the usual nights", mu, r.mu, 1e-12);
        T.near("SD (n - 1) of the usual nights", s, r.sd, 1e-12);
        T.eq("7-night window: tonight + 6", 7, r.n7);
        T.near("7-night value 16 ms", 16.0, r.ms7(), 1e-9);
        T.near("z in smallest worthwhile changes = (ln 16 - mean) / (0.5 SD)", (Math.log(16) - mu) / (0.5 * s), r.z, 1e-12);
        T.near("range = exp(mean +- 0.5 SD)", Math.exp(mu + 0.5 * s), r.hi(), 1e-12);
        // fewer than 3 nights this week: not known, and it says why
        List<TodayModel.NightStat> few = new ArrayList<>(); for (int i = 8; i < 28; i++) few.add(n(T0 - i * D, 15, 85)); few.add(n(T0 - D, 15, 85)); few.add(n(T0, 15, 85));
        HrvBalance.Result rf = HrvBalance.of(few, T0);
        T.ok("2 nights this week: no balance", !rf.enough() && HrvBalance.line(rf).contains("needs 3 nights in the last 7 days (2 so far)"));
        T.ok("SD floor: 20 equal nights do not divide by 0", rf.sd == HrvBalance.LN_SD_FLOOR);
        // under 50 % beat coverage: left out
        List<TodayModel.NightStat> lc = new ArrayList<>(ns); lc.add(n(T0 - 2 * D + 600, 5, 40));
        T.near("a night with beats on 40 % of it is left out", r.z, HrvBalance.of(lc, T0).z, 1e-12);
        // words at the printed precision
        HrvBalance.Result e = new HrvBalance.Result(); e.mu = Math.log(15); e.sd = 0.10; e.n7 = 7; e.nBase = 20;
        e.ln7 = Math.log(e.hi()) + 1e-6; e.z = (e.ln7 - e.mu) / (0.5 * e.sd);
        T.eq("just over the range edge but printing the same: balanced", 0, HrvBalance.level(e));
        e.ln7 = Math.log(e.hi() + 0.2); e.z = (e.ln7 - e.mu) / (0.5 * e.sd);
        T.eq("0.2 ms over the edge: above", 1, HrvBalance.level(e));
        e.ln7 = e.mu - 0.11; e.z = (e.ln7 - e.mu) / (0.5 * e.sd);
        T.eq("2.2 smallest worthwhile changes below: well below", -2, HrvBalance.level(e));
        // order of the nights does not matter (to the bit)
        List<TodayModel.NightStat> rev = new ArrayList<>(ns); java.util.Collections.reverse(rev);
        T.eq("nights in reverse order: same z", r.z, HrvBalance.of(rev, T0).z);
        // FIX ROUND NIT-11 part 2 (REVIEW148C mutation D was caught only through golden.txt): RecoveryV2.hrvNumber's 0.6 / 0.4 shares checked directly
        java.util.List<RecoveryV2.Night> wv = new java.util.ArrayList<>();
        for (int i = 8; i < 28; i++) { RecoveryV2.Night en = new RecoveryV2.Night(); en.bed = T0 - i * D; en.hrv = i % 2 == 0 ? 14 : 16; en.cover = 85; wv.add(en); }
        for (int i = 1; i < 7; i++) { RecoveryV2.Night en = new RecoveryV2.Night(); en.bed = T0 - i * D; en.hrv = 20; en.cover = 85; wv.add(en); }
        RecoveryV2.Night tn = new RecoveryV2.Night(); tn.bed = T0; tn.hrv = 12; tn.cover = 85;
        RecoveryV2.Part hp = new RecoveryV2.Part(); RecoveryV2.hrvNumber(hp, tn, wv);
        double wantNight = hp.bal == null ? Double.NaN : 100.0 * TodayModel.phi((Math.log(12) - hp.bal.mu) / hp.bal.sd), wantWeek = hp.bal == null ? Double.NaN : 100.0 * TodayModel.phi(hp.bal.z);
        T.ok("hrvNumber: score = 0.6 x last night + 0.4 x the 7-night balance (night " + String.format(java.util.Locale.UK, "%.1f", hp.hrvNight) + ", week " + String.format(java.util.Locale.UK, "%.1f", hp.hrvWeek) + ", score " + String.format(java.util.Locale.UK, "%.2f", hp.score) + ")",
                hp.bal != null && Math.abs(hp.hrvNight - wantNight) < 1e-9 && Math.abs(hp.hrvWeek - wantWeek) < 1e-9 && Math.abs(hp.hrvWeek - hp.hrvNight) > 5 && Math.abs(hp.score - (0.6 * wantNight + 0.4 * wantWeek)) < 1e-9 && RecoveryV2.HRV_NIGHT_SHARE == 0.6);
        System.exit(T.done());
    }
}
