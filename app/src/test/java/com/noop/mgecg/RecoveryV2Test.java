package com.noop.mgecg;

// FILE VERSION 0.141.0 (15 Dec 2026): two pins renewed on purpose (0.141.0 SLEEPPOLISH, item C): HR settling weight 0 (shown, not counted), the other five scaled by 1 / 0.95, so HRV 0.35 -> 0.35 / 0.95 and sleeping HR 0.25 -> 0.25 / 0.95. Nothing else changed (SleepPolishTest checks the new rule).

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Recovery v2 (the night's score against the person's own usual). SYNTHETIC nights from fixed seeds: these are rule checks (ranges, direction,
 * ordering, the data-quality rules, the stated weights), not measurements of anyone. The exact numbers are frozen elsewhere (golden tests).
 */
public final class RecoveryV2Test {
    private RecoveryV2Test() {}

    static final long T0 = 1_790_000_000L;      // an arbitrary bed time (Sep 2026)

    /** n earlier nights (bed T0 - k days), values around the given medians with a fixed seed. */
    static List<RecoveryV2.Night> earlier(int n, long seed) {
        Random r = new Random(seed);
        List<RecoveryV2.Night> out = new ArrayList<>();
        for (int k = 1; k <= n; k++) out.add(night(T0 - k * 86400L, 45 + 6 * r.nextGaussian(), 52 + 2.5 * r.nextGaussian(), 7.2 + 0.5 * r.nextGaussian(),
                14.5 + 0.5 * r.nextGaussian(), 33.8 + 0.25 * r.nextGaussian(), 40 + 8 * r.nextGaussian(), 90 + 2 * r.nextGaussian()));
        return out;
    }

    static RecoveryV2.Night night(long bed, double hrv, double rhr, double asleepH, double br, double skin, double settle, double cover) {
        RecoveryV2.Night n = new RecoveryV2.Night();
        n.bed = bed; n.end = bed + 8 * 3600L; n.hrv = hrv; n.rhr = rhr; n.asleepH = asleepH; n.br = br; n.skin = skin; n.settle = settle; n.cover = cover;
        return n;
    }

    static RecoveryV2.Night typical() { return night(T0, 45, 52, 7.2, 14.5, 33.8, 40, 90); }

    public static void main(String[] a) {
        T.suite("RecoveryV2Test");

        // constants stated in the header of the class and on screen
        double w = 0; for (int p = 0; p < RecoveryV2.N_COUNTED; p++) w += RecoveryV2.WEIGHT[p];
        T.near("counted weights sum to 1", 1.0, w, 1e-9);
        T.near("HRV weight 0.35 / 0.95 (0.141.0: HR settling 0, the rest scaled)", 0.35 / 0.95, RecoveryV2.WEIGHT[RecoveryV2.HRV], 1e-9);      // 0.141.0 SLEEPPOLISH: pin renewed on purpose (was 0.35)
        T.near("sleeping HR weight 0.25 / 0.95", 0.25 / 0.95, RecoveryV2.WEIGHT[RecoveryV2.RHR], 1e-9);      // 0.141.0 SLEEPPOLISH: pin renewed on purpose (was 0.25)
        T.eq("band: recovered from", 67.0, RecoveryV2.HIGH_FROM);
        T.eq("band: partly from", 34.0, RecoveryV2.LOW_FROM);
        T.eq("bandOf 66.4 (prints 66)", 2, RecoveryV2.bandOf(66.4)); T.eq("bandOf 66.9 (prints 67, 0.126.0)", 3, RecoveryV2.bandOf(66.9)); T.eq("bandOf 67", 3, RecoveryV2.bandOf(67)); T.eq("bandOf 33.4 (prints 33)", 1, RecoveryV2.bandOf(33.4)); T.eq("bandOf 33.9 (prints 34, 0.126.0)", 2, RecoveryV2.bandOf(33.9));
        T.eq("bandOf NaN", 0, RecoveryV2.bandOf(Double.NaN));

        List<RecoveryV2.Night> base = earlier(30, 7);
        RecoveryV2.Result mid = RecoveryV2.compute(typical(), base);
        T.ok("a typical night is scored", mid.scored());
        T.ok("a typical night sits near the middle: " + mid.score, mid.score > 30 && mid.score < 70);
        T.eq("30 earlier nights inside the window", 30, mid.baseNights);
        double ws = 0; for (RecoveryV2.Part p : mid.parts) if (p.counted) ws += p.weight;
        T.near("applied weights scale to 1", 1.0, ws, 1e-9);
        double cs = 0; for (RecoveryV2.Part p : mid.parts) if (p.counted) cs += p.contrib;
        T.near("contributions add to the score (before the 1-99 limit)", Math.max(1, Math.min(99, cs)), mid.score, 1e-9);

        // direction: HRV up -> score up, HRV down -> score down, monotone in between
        double prev = -1; boolean mono = true;
        for (double h = 20; h <= 90; h += 5) { RecoveryV2.Night n = typical(); n.hrv = h; double s = RecoveryV2.compute(n, base).score; if (s < prev - 1e-9) mono = false; prev = s; }
        T.ok("score never falls as HRV rises", mono);
        RecoveryV2.Night hi = typical(); hi.hrv = 80; RecoveryV2.Night lo = typical(); lo.hrv = 20;
        T.ok("high HRV beats typical beats low HRV", RecoveryV2.compute(hi, base).score > mid.score && mid.score > RecoveryV2.compute(lo, base).score);
        // sleeping HR is lower-is-better
        RecoveryV2.Night calm = typical(); calm.rhr = 44; RecoveryV2.Night racing = typical(); racing.rhr = 64;
        T.ok("a lower sleeping HR scores higher", RecoveryV2.compute(calm, base).score > RecoveryV2.compute(racing, base).score);
        // breathing: higher is worse, lower gets no credit
        RecoveryV2.Night fast = typical(); fast.br = 19; RecoveryV2.Night slow = typical(); slow.br = 11;
        T.ok("faster breathing does not raise the score", RecoveryV2.compute(fast, base).score <= mid.score + 1e-9);
        RecoveryV2.Night slower = typical(); slower.br = 9;
        T.near("slower breathing: the part sits at 50, no credit", 50.0, RecoveryV2.compute(slow, base).parts[RecoveryV2.BREATH].score, 1e-9);
        T.eq("slower breathing: 9 and 11 a minute score the same", RecoveryV2.compute(slow, base).score, RecoveryV2.compute(slower, base).score);
        T.near("partScore UP_BAD below the median is 50", 50.0, RecoveryV2.partScore(RecoveryV2.UP_BAD, -2), 1e-9);
        T.ok("partScore UP_BAD two bands above is under 5", RecoveryV2.partScore(RecoveryV2.UP_BAD, 2) < 5);
        // range
        RecoveryV2.Night best = night(T0, 500, 30, 12, 8, 30, 5, 99), worst = night(T0, 5, 100, 2, 30, 38, 95, 99);
        double sb = RecoveryV2.compute(best, base).score, sw = RecoveryV2.compute(worst, base).score;
        T.ok("limits 1-99 hold", sb <= 99 && sb > 80 && sw >= 1 && sw < 20);

        // the usual: order of the earlier nights and nights from the future do not matter
        List<RecoveryV2.Night> rev = new ArrayList<>(base); Collections.reverse(rev);
        T.eq("earlier nights in reverse order", mid.score, RecoveryV2.compute(typical(), rev).score);
        List<RecoveryV2.Night> withFuture = new ArrayList<>(base); withFuture.add(night(T0 + 86400L, 200, 40, 9, 12, 33, 40, 90)); withFuture.add(night(T0, 200, 40, 9, 12, 33, 40, 90));
        T.eq("a later night and the same night are ignored", mid.score, RecoveryV2.compute(typical(), withFuture).score);
        List<RecoveryV2.Night> old = new ArrayList<>(base); old.add(night(T0 - 40 * 86400L, 200, 40, 9, 12, 33, 40, 90));
        T.eq("a night older than 30 days is ignored", mid.score, RecoveryV2.compute(typical(), old).score);
        T.eq("same input, same answer", mid.score, RecoveryV2.compute(typical(), base).score);

        // not enough history: no score, and it says why
        RecoveryV2.Result few = RecoveryV2.compute(typical(), earlier(UsualRule.MIN_N - 1, 7));
        T.ok("under " + UsualRule.MIN_N + " earlier nights: no score", !few.scored() && few.why.length() > 0);
        T.ok("exactly " + UsualRule.MIN_N + " earlier nights: scored", RecoveryV2.compute(typical(), earlier(UsualRule.MIN_N, 7)).scored());
        T.ok("no nights: no score", !RecoveryV2.compute(typical(), new ArrayList<RecoveryV2.Night>()).scored());
        T.ok("null night: no score, no crash", !RecoveryV2.compute(null, base).scored());

        // needs HRV and sleeping HR
        RecoveryV2.Night noHrv = typical(); noHrv.hrv = Double.NaN;
        T.ok("no HRV: no score", !RecoveryV2.compute(noHrv, base).scored());
        RecoveryV2.Night noRhr = typical(); noRhr.rhr = Double.NaN;
        T.ok("no sleeping HR: no score", !RecoveryV2.compute(noRhr, base).scored());
        // a missing optional part is left out, never filled
        RecoveryV2.Night noSkin = typical(); noSkin.skin = Double.NaN;
        RecoveryV2.Result rs = RecoveryV2.compute(noSkin, base);
        T.ok("no skin value: still scored, skin not counted", rs.scored() && !rs.parts[RecoveryV2.SKIN].counted);

        // data quality
        RecoveryV2.Night half = typical(); half.cover = 60;
        RecoveryV2.Result rh = RecoveryV2.compute(half, base);
        T.ok("coverage 60 %: HRV counts half and is striped", rh.scored() && !rh.parts[RecoveryV2.HRV].sure && rh.parts[RecoveryV2.HRV].weight < RecoveryV2.WEIGHT[RecoveryV2.HRV]);
        RecoveryV2.Night drop = typical(); drop.cover = 40;
        RecoveryV2.Result rd = RecoveryV2.compute(drop, base);
        T.ok("coverage 40 %: HRV left out, so no score", !rd.scored() && rd.parts[RecoveryV2.HRV].note.length() > 0);
        RecoveryV2.Night part = typical(); part.partial = true;
        RecoveryV2.Result rp = RecoveryV2.compute(part, base);
        T.ok("partial night: time asleep left out, parts striped", rp.scored() && !rp.parts[RecoveryV2.SLEEP].counted && !rp.parts[RecoveryV2.HRV].sure);

        // settle position
        T.ok("settleOf: low in the middle of the night", Math.abs(RecoveryV2.settleOf(T0 + 4 * 3600L - 150, T0, T0 + 8 * 3600L) - 50) < 1);
        T.ok("settleOf: unknown low is NaN", Double.isNaN(RecoveryV2.settleOf(0, T0, T0 + 8 * 3600L)));
        System.exit(T.done());
    }
}
