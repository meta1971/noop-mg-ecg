package com.noop.mgecg;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// FILE VERSION 0.105.0 (1 Dec 2026): the same receiver, under the same signature permission, also takes the meter-run result of another copy (action com.noop.mgecg.action.LAB_RESULT, LabLink.receive); each of the two takes only its own action. No manifest change.
// FILE VERSION 0.104.0 (1 Dec 2026): NEW. Receives the lead packet another copy of this app (A, B or C) sent at the end of a lead run. Declared in the manifest, exported, and guarded by the
// signature permission com.noop.mgecg.permission.LEAD_LINK: only an app signed with this app's own key can deliver to it. Everything is done in LeadLink.receive.
public class LeadLinkReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try { LeadLink.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "receive failed " + t); } catch (Throwable ignored) { } }
        try { LabLink.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "lab receive failed " + t); } catch (Throwable ignored) { } }      // 0.105.0
    }
}
