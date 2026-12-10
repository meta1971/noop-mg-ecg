package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP) the run starts every night, also when the daily backup is off (then only the safe keeping runs: SafeKeep.nightly).

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The daily alarm: set tomorrow's alarm first (so a failure today cannot stop the series), then start the backup service. */
public class BackupReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (i == null || !Backup.ACTION_RUN.equals(i.getAction())) return;
        Backup.schedule(c);
        Backup.startNow(c, "alarm");
    }
}
