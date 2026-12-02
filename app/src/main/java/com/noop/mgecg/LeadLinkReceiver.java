package com.noop.mgecg;

// FILE VERSION 0.108.0 (2 Dec 2026): also hands every intent to FollowerLink (follower mode: settings from copy A, ping/pong); each receiver takes only its own actions.

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// FILE VERSION 0.107.0 (2 Dec 2026): a third action, com.noop.mgecg.action.LEAD_STATUS (the lead-run status a copy sends to the home copy), also under the same permission and with no intent filter; LeadLink.receive
// dispatches it (status or packet), LabLink.receive still gets every intent and takes only its own action. No manifest change.
// FILE VERSION 0.105.0 (1 Dec 2026): the same receiver, under the same signature permission, also takes the meter-run result of another copy (action com.noop.mgecg.action.LAB_RESULT, LabLink.receive); each of the two takes only its own action. No manifest change.
// FILE VERSION 0.104.0 (1 Dec 2026): NEW. Receives the lead packet another copy of this app (A, B or C) sent at the end of a lead run. Declared in the manifest, exported, and guarded by the
// signature permission com.noop.mgecg.permission.LEAD_LINK: only an app signed with this app's own key can deliver to it. Everything is done in LeadLink.receive.
public class LeadLinkReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try { LeadLink.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "receive failed " + t); } catch (Throwable ignored) { } }      // 0.107.0: a packet or a status (LEAD_STATUS); ignores LAB_RESULT
        try { LabLink.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "lab receive failed " + t); } catch (Throwable ignored) { } }      // 0.105.0
        try { FollowerLink.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "follow receive failed " + t); } catch (Throwable ignored) { } }      // 0.108.0: FOLLOW_SYNC / FOLLOW_PING / FOLLOW_PONG
    }
}
