package com.noop.mgecg;

// FILE VERSION 0.146.1 (19 Dec 2026): (AFEWATCH) saveWatch: AfeWatch's verdict after a pull sets the state (AFE_NOT_APPLYING with its banner, or OK) without a console.
// FILE VERSION 0.116.0 (6 Dec 2026): new. The newest AfeHealth result (strap sensor chip) for the Home banner, prefs "afe_health". Saved by the ECG page after a reading and by
//   Strap data; hidden after the user sends Restart strap until a newer console is read. Sends nothing.

import android.content.Context;
import android.content.SharedPreferences;

final class AfeHealthPrefs {
    private AfeHealthPrefs() {}

    static final String P = "afe_health";

    /** Keeps the newest state; a result without a console (UNKNOWN) keeps the last known one. */
    static void save(Context c, AfeHealth.Result r) {
        if (c == null || r == null || r.state == AfeHealth.State.UNKNOWN) return;
        c.getSharedPreferences(P, Context.MODE_PRIVATE).edit().putString("state", r.state.name()).putInt("boot", r.bootCount)
            .putString("banner", r.banner(ExportMark.copyLetter(c), 0L, null)).putLong("at_ms", System.currentTimeMillis()).apply();
    }

    /** Banner text or null: AFE_NOT_APPLYING found in the last 3 days and no Restart strap sent after it. */
    static String banner(Context c) {
        SharedPreferences p = c.getSharedPreferences(P, Context.MODE_PRIVATE); long at = p.getLong("at_ms", 0L);
        if (!"AFE_NOT_APPLYING".equals(p.getString("state", "")) || System.currentTimeMillis() - at > 3L * 86400000L || p.getLong("restart_ms", 0L) > at) return null;
        String b = p.getString("banner", null);
        return b == null || b.isEmpty() ? null : b;
    }

    // 0.146.1 AFEWATCH begin
    /** 0.146.1 (A970): AfeWatch's verdict after a pull, no console needed. notApplying: state AFE_NOT_APPLYING and the banner (shown until Restart strap is sent after it);
     *  false: state OK (the chip took a setting again). */
    static void saveWatch(Context c, boolean notApplying, String banner) {
        if (c == null) return;
        c.getSharedPreferences(P, Context.MODE_PRIVATE).edit().putString("state", notApplying ? "AFE_NOT_APPLYING" : "OK")
            .putString("banner", notApplying && banner != null ? banner : "").putLong("at_ms", System.currentTimeMillis()).apply();
    }

    // 0.146.1 AFEWATCH end
    /** The user sent Restart strap: the banner stays hidden until a newer console is read. */
    static void restartSent(Context c) { c.getSharedPreferences(P, Context.MODE_PRIVATE).edit().putLong("restart_ms", System.currentTimeMillis()).apply(); }
}
