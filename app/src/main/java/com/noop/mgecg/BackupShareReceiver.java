package com.noop.mgecg;

// FILE VERSION 0.129.0 (10 Dec 2026): NEW (SAFEKEEP). The share sheet tells this receiver which app he picked for this week's backup zip (Intent.EXTRA_CHOSEN_COMPONENT);
//   SafeKeep.onShared notes the zip, the app and the time for the Storage card. Not exported; only the share sheet's own PendingIntent reaches it. It cannot tell
//   whether the copy arrived, and the card says so.

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

public class BackupShareReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (i == null) return;
        try {
            ComponentName cn = i.getParcelableExtra(Intent.EXTRA_CHOSEN_COMPONENT);
            SafeKeep.onShared(c, i.getStringExtra("name"), cn);
        } catch (Throwable ignored) { }
    }
}
