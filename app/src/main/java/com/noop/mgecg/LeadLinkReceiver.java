package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYLINK) one more dispatch line: BodyLink.receive takes only BODY_CTRL (the same receiver, the same signature permission, no manifest change).
// FILE VERSION 0.147.0 (19 Dec 2026): (E1) one more dispatch line: ExportAll.receive takes only EXPORT_ALL / EXPORT_ALL_REPLY (the same receiver, the same signature permission, no manifest change). (CRASHLOG) CrashLog.install at every broadcast, so a copy started by the lead link (E1, lead packets, follower) records an uncaught crash (AUDIT-STABLE S3).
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
        CrashLog.install(c);      // 0.147.0 CRASHLOG (AUDIT-STABLE S3): a copy started by a lead-link broadcast (E1 request, lead packet, follower sync) records an uncaught crash too (it was installed only by MainActivity / DayLogService)
        try { LeadLink.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "receive failed " + t); } catch (Throwable ignored) { } }      // 0.107.0: a packet or a status (LEAD_STATUS); ignores LAB_RESULT
        try { LabLink.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "lab receive failed " + t); } catch (Throwable ignored) { } }      // 0.105.0
        try { FollowerLink.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "follow receive failed " + t); } catch (Throwable ignored) { } }      // 0.108.0: FOLLOW_SYNC / FOLLOW_PING / FOLLOW_PONG
        try { BodyLink.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "body receive failed " + t); } catch (Throwable ignored) { } }      // 0.153.0 BODYLINK: BODY_CTRL (start / beat / stop of a live 3D body session)
        try { ExportAll.receive(c, in); } catch (Throwable t) { try { android.util.Log.w("LEAD_LINK", "export-all receive failed " + t); } catch (Throwable ignored) { } }      // 0.147.0 E1: EXPORT_ALL (A asks B / C) / EXPORT_ALL_REPLY (B / C answer A)
    }
}
