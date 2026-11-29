package com.noop.mgecg;

// FILE VERSION 0.100.0 (29 Nov 2026): gainMm: a fixed live-graph gain (5, 10, 20 or 40 mm per mV, 25 mm/s paper convention 10 mm = 1 mV) instead of the automatic window; 0 = automatic as before. The R wave keeps the same side of the baseline (flip rule unchanged). Display only.
// FILE VERSION 0.74.0 (21 Nov 2026): flip flag (a lead whose R wave points down is drawn mirrored so it reads the usual way up; the samples are not changed). FILE VERSION 0.2.3 (3 Oct): live graph auto-scale (calmer zoom)

import java.util.Arrays;

/**
 * Chooses the vertical window of the live ECG graph. WHOOP's fixed window (-1 to +2 mV) suits the 1 mV R waves of a
 * good contact, but at 0.45 mV the peaks fill only 15% of the box. This keeps the grid calibrated (small box 0.1 mV,
 * large box 0.5 mV) and moves only the window, so the label always tells the true scale.
 *
 * Pure Java, no Android. update() is cheap enough to call every 25 samples (0.25 s at 100 Hz).
 */
public final class EcgAutoScale {

    public static final float DEFAULT_MIN = -1000f, DEFAULT_MAX = 2000f;   // WHOOP's own window, uV
    public static final float MIN_RANGE = 1000f, MAX_RANGE = 3000f;
    static final float OUTLIER_UV = 3000f;
    static final int MIN_SAMPLES = 200;                                   // 2 s at 100 Hz before the window moves
    static final float ABOVE = 1.6f, BELOW = 0.65f;                       // window = peak x (1.6 above, 0.65 below baseline)

    public float min = DEFAULT_MIN, max = DEFAULT_MAX;
    /** 0.74.0: true while the R waves point down (strap on the right wrist with the left finger, addendum 350). Sticky: it changes only when one side is 1.3 times the other. The view mirrors the trace; min and max stay in recorded coordinates. */
    public boolean flip = false;
    /** 0.100.0: 0 = automatic window (as before); 5, 10, 20, 40 = fixed gain in mm per mV (GraphSettings). */
    public float gainMm = 0f;

    public void reset() {
        min = DEFAULT_MIN;
        max = DEFAULT_MAX;
        flip = false;
    }

    /** vals[0..n) are the samples currently on screen (any order), in microvolts. */
    public void update(float[] vals, int n) {
        if (n < MIN_SAMPLES) return;
        float[] s0 = Arrays.copyOf(vals, n);
        Arrays.sort(s0);
        float med0 = s0[n / 2];
        // 0.7.0: samples more than 3 mV from the median are start-up or contact artefacts; they must not stretch the window
        int m = 0;
        float[] s = new float[n];
        for (int i = 0; i < n; i++) if (Math.abs(s0[i] - med0) <= OUTLIER_UV) s[m++] = s0[i];
        if (m < MIN_SAMPLES) return;
        n = m;
        s = Arrays.copyOf(s, n);
        float med = s[n / 2];
        // robust peak: the 99th percentile away from the baseline (a 6 s window holds about 7 R waves, so p99 lands on them
        // while a single spike of movement does not)
        float pPos = s[Math.min(n - 1, (int) (0.99 * (n - 1)))] - med;
        float pNeg = med - s[Math.max(0, (int) (0.01 * (n - 1)))];
        boolean inverted = pNeg > 1.3f * pPos;
        if (inverted) flip = true; else if (pPos > 1.3f * pNeg) flip = false;
        if (gainMm > 0f) {                                  // 0.100.0: fixed gain (10 mm per mV = a 3 mV window), baseline a third up from the bottom (a third down when the R waves point down)
            float span = 3000f * 10f / gainMm;
            float t2 = flip ? med + span / 3f : med + 2f * span / 3f, b2 = flip ? med - 2f * span / 3f : med - span / 3f;
            t2 = (float) Math.ceil(t2 / 100f) * 100f; b2 = (float) Math.floor(b2 / 100f) * 100f;
            max += (t2 - max) * (t2 > max ? 0.6f : 0.08f); min += (b2 - min) * (b2 < min ? 0.6f : 0.08f);
            return;
        }
        float peak = Math.max(pPos, pNeg);
        if (peak < 1f) return;

        float top, bottom;
        if (inverted) {
            top = med + BELOW * peak;
            bottom = med - ABOVE * peak;
        } else {
            top = med + ABOVE * peak;
            bottom = med - BELOW * peak;
        }
        top = (float) Math.ceil(top / 100f) * 100f;
        bottom = (float) Math.floor(bottom / 100f) * 100f;
        float range = top - bottom;
        if (range < MIN_RANGE) {                       // keep noise from being blown up: widen around the middle
            float mid = (top + bottom) / 2f;
            top = (float) Math.ceil((mid + MIN_RANGE / 2f) / 100f) * 100f;
            bottom = top - MIN_RANGE;
        } else if (range > MAX_RANGE) {
            top = bottom + MAX_RANGE;
        }

        // grow fast so a peak never clips for long, shrink slowly so the picture does not breathe
        float kTop = top > max ? 0.6f : 0.08f;
        float kBottom = bottom < min ? 0.6f : 0.08f;
        max += (top - max) * kTop;
        min += (bottom - min) * kBottom;
    }
}
