package com.noop.mgecg;

// FILE VERSION 0.122.0 (7 Dec 2026): (B122S) NEW. Keeps a tab's scroll position when HealthActivity draws the tab again (its 60 s refresh, a load after a setting, an
//   earlier night read in the background on Rest, the import notes). The position from before the rebuild is put back in the first pre-draw pass after the new tab's
//   layout, so no frame is drawn at the top, and again in the next passes while cards that fill in late make the page tall enough (at most KEEP_MS after the first
//   layout). A page drawn again before it got there (Rest: 'Reading that night...' is short, the night comes a moment later) passes the same position on. It stops at
//   once when the page has been moved since its last pass (a finger, or a jump to a card), so it never fights the person.

import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.ScrollView;

final class ScrollKeep {
    private ScrollKeep() {}

    /** How long after the new page's first layout a kept position may wait for late cards (or the next drawing of the page) to make the page tall enough. */
    static final long KEEP_MS = 15000L;
    static final int STOP = -1, WAIT = -2;
    private static final java.util.WeakHashMap<View, int[]> PENDING = new java.util.WeakHashMap<>();      // main thread only: scroll views still working towards a kept position

    /**
     * Pure: one pre-draw pass. want = the position before the rebuild (px); laid = the new scroll view has been laid out (a screen in the background is not);
     * range = how far the new page can scroll now (child height minus the view's inner height); cur = its position now; set = where the last pass put it
     * (-1: none yet); ageMs = time since the first laid-out pass. Returns the position to scroll to now, WAIT (not laid out yet: try at the next pass) or STOP.
     */
    static int next(int want, boolean laid, int range, int cur, int set, long ageMs) {
        if (want <= 0) return STOP;
        if (!laid) return WAIT;
        if (set >= 0 && cur != set) return STOP;          // moved by a finger or by a jump to a card since the last pass: leave it there
        if (ageMs > KEEP_MS) return STOP;
        return Math.min(want, Math.max(0, range));
    }

    /** Pure: the position to keep when a page is drawn again: where it is now, or further down where a restore still running on it was going (pending, -1: none). */
    static int keep(int cur, int pending) { return Math.max(cur, pending); }

    /** The position to keep for v (the tab about to be drawn again). */
    static int wanted(View v) {
        if (!(v instanceof ScrollView)) return 0;
        int[] p = PENDING.get(v);
        return keep(v.getScrollY(), p == null ? -1 : p[0]);
    }

    /** Puts y back on v (the tab just drawn) after its layout; nothing when v is not a ScrollView or y is 0. Never throws. */
    static void restore(View v, final int y) {
        try {
            if (!(v instanceof ScrollView) || y <= 0) return;
            final ScrollView sv = (ScrollView) v;
            final ViewTreeObserver first = sv.getViewTreeObserver();
            PENDING.put(sv, new int[] {y});
            first.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                private int set = -1; private long t0 = -1L; private ViewTreeObserver live = first;
                @Override public boolean onPreDraw() {
                    try {
                        if (!sv.isAttachedToWindow()) { stop(this); return true; }      // drawn again since: this view is gone
                        live = sv.getViewTreeObserver();
                        boolean laid = sv.isLaidOut() && sv.getHeight() > 0;
                        long now = android.os.SystemClock.uptimeMillis();
                        if (laid && t0 < 0L) t0 = now;
                        int range = sv.getChildCount() > 0 ? sv.getChildAt(0).getHeight() - (sv.getHeight() - sv.getPaddingTop() - sv.getPaddingBottom()) : 0;
                        int to = next(y, laid, range, sv.getScrollY(), set, laid ? now - t0 : 0L);
                        if (to == WAIT) return true;
                        if (to == STOP) { stop(this); return true; }
                        if (to != sv.getScrollY()) sv.scrollTo(0, to);
                        set = sv.getScrollY();
                        if (set >= y) stop(this);
                    } catch (Throwable t) { stop(this); }
                    return true;
                }
                private void stop(ViewTreeObserver.OnPreDrawListener l) {
                    PENDING.remove(sv);
                    try { if (live.isAlive()) live.removeOnPreDrawListener(l); } catch (Throwable ignored) { }
                    try { if (first != live && first.isAlive()) first.removeOnPreDrawListener(l); } catch (Throwable ignored) { }
                }
            });
        } catch (Throwable ignored) { }
    }
}
