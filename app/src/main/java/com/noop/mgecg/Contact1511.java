package com.noop.mgecg;

// FILE VERSION 0.151.1 (23 Dec 2026): (READFIX) where the electrodes had no contact, so HrGuards.fastPart does not call the noise of a lifted finger a very fast heart. Pure Java, no Android.

import java.util.List;

/** Contact per sample, in the order of HrGuards.samples: the strap's own contact bit of each sample, and the lead-off reading of the second. A saturated or recovering amplifier counts as contact (a real fast rhythm can cause it). */
final class Contact1511 {
    private Contact1511() { }

    /** True = no contact. */
    static boolean[] off(List<byte[]> recs) {
        int n = 0; for (byte[] f : recs) if (f.length == 1584) n += Math.max(0, EcgWhoopSpec.r16Count(f));
        boolean[] o = new boolean[n]; int k = 0;
        for (byte[] f : recs) {
            if (f.length != 1584) continue;
            boolean lead = EcgWhoopSpec.r16LeadOffMeanI(f) > EcgWhoopSpec.LEAD_OFF_I_THRESHOLD || EcgWhoopSpec.r16LeadOffMeanMag(f) > EcgWhoopSpec.LEAD_OFF_MAG_THRESHOLD;
            int c = EcgWhoopSpec.r16Count(f); for (int i = 0; i < c; i++) o[k++] = lead || (f[34 + 3 * i] & 0x80) == 0;
        }
        return o;
    }

    /** True when more than half of the piece [s, s + n) of the 100-a-second trace had no contact. off null = contact everywhere. */
    static boolean none(boolean[] off, int s, int n) {
        if (off == null) return false;
        int a = 5 * s, b = Math.min(off.length, 5 * (s + n)), c = 0; for (int i = a; i < b; i++) if (off[i]) c++;
        return b > a && 2 * c > b - a;
    }
}
