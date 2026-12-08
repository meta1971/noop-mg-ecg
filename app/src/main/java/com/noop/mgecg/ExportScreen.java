package com.noop.mgecg;

// FILE VERSION 0.123.0 (8 Dec 2026): (EXPORTFIX) the export runs as a foreground job (ExportJob / ExportService): it goes on when this screen or the app is left and a
//   notification with Send says when it is saved. The status line shows 'part k of n' and a percentage from ExportJob's snapshot (posted to the screen at most 4 times a
//   second: a setText, nothing else on the main thread). An export is listed from its start ('making', with its part), the list refreshes at every new part and at the
//   end (read on a worker thread). New preset 'For analysis (all days, small)': minutes, nights, day load and readings only. 'Include raw' now also gives All data every
//   day of the raw-heavy parts (without it they cover the last 7 days, and the index says so). The 'making' flag is ExportJob's (cleared in a finally, and by a new screen).
// FILE VERSION 0.14.0 (26 Oct): the Export screen: choose a period, make one dated export, see every earlier export, send or delete it. Research only.

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.noop.mgecg.HealthViews.*;

final class ExportScreen {
    private ExportScreen() {}

    static final int[] DAYS = {1, 7, 0, 0};
    static final String[] LABEL = {"Last 24 hours", "Last 7 days", "All data", "For analysis (all days, small)"};
    static final boolean[] ANALYSIS = {false, false, false, true};
    private static int scopeIdx = 0;
    private static boolean raw = false;

    /** The options of the chosen preset. Pure. */
    static SummaryExport.Options options(int idx, boolean withRaw) {
        SummaryExport.Options o = new SummaryExport.Options();
        o.days = DAYS[idx]; o.analysis = ANALYSIS[idx]; o.raw = withRaw && !o.analysis;
        return o;
    }

    static void show(final Activity a) {
        final Context app = a.getApplicationContext();
        ExportJob.resetIfStale();                                                  // 0.123.0: a flag left by a job that is gone never blocks a new export
        final Dialog dlg = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        int pad = Math.round(dp(a, 16));
        root.setPadding(pad, Math.round(dp(a, 30)), pad, Math.round(dp(a, 14)));

        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(HeartGraph.label(a, "Export data", 22, INK, 300));
        top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView close = HeartGraph.pill(a, "Close", 0x1AFFFFFF, INK);
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dlg.dismiss(); } });
        top.addView(close);
        root.addView(top);

        TextView intro = HeartGraph.label(a, "Each export is saved in Download/" + ExportCatalog.ROOT + " in its own folder, named with the date and time it was made and the period it covers, and also as one zip. Send the zip: it holds every file and an index that says what each file is and which dates it covers. An export keeps going if you leave this screen; a notification says when it is saved.", 12, MUT, 400);
        intro.setLineSpacing(0, 1.2f);
        root.addView(intro, HeartGraph.lp(a, -1, -2, 8));

        final LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(chips, HeartGraph.lp(a, -1, -2, 12));
        final LinearLayout chips2 = new LinearLayout(a);
        chips2.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(chips2, HeartGraph.lp(a, -1, -2, 8));
        final TextView rawChip = HeartGraph.pill(a, "", 0x1AFFFFFF, INK);
        root.addView(rawChip, HeartGraph.lp(a, -2, -2, 8));
        final TextView make = HeartGraph.pill(a, "Make export", BLUE, 0xFF05131E);
        make.setGravity(Gravity.CENTER);
        root.addView(make, HeartGraph.lp(a, -1, -2, 12));
        final TextView status = HeartGraph.label(a, "", 12, MUT, 400);
        status.setLineSpacing(0, 1.2f);
        root.addView(status, HeartGraph.lp(a, -1, -2, 8));
        root.addView(HeartGraph.label(a, "EARLIER EXPORTS", 11, 0xFF6EC3FF, 600), HeartGraph.lp(a, -1, -2, 16));

        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(a);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        final Runnable[] refresh = new Runnable[1];
        final Runnable[] drawChips = new Runnable[1];
        drawChips[0] = new Runnable() {
            @Override public void run() {
                chips.removeAllViews(); chips2.removeAllViews();
                for (int i = 0; i < LABEL.length; i++) {
                    final int ri = i;
                    TextView ch = HeartGraph.pill(a, LABEL[i], i == scopeIdx ? BLUE : 0x1AFFFFFF, i == scopeIdx ? 0xFF05131E : INK);
                    ch.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { scopeIdx = ri; drawChips[0].run(); } });
                    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2);
                    l.rightMargin = Math.round(dp(a, 8));
                    (ANALYSIS[i] ? chips2 : chips).addView(ch, l);
                }
                boolean an = ANALYSIS[scopeIdx];
                rawChip.setText((raw && !an ? "☑" : "☐") + "  Include raw (history files, and every day of ECG status, pulse packets and log lines)");
                rawChip.setTextColor(raw && !an ? BLUE : INK);
                rawChip.setAlpha(an ? 0.4f : 1f);
            }
        };
        rawChip.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (!ANALYSIS[scopeIdx]) { raw = !raw; drawChips[0].run(); } } });

        final AtomicBoolean listing = new AtomicBoolean(false), again = new AtomicBoolean(false);
        refresh[0] = new Runnable() {
            @Override public void run() {
                if (!listing.compareAndSet(false, true)) { again.set(true); return; }      // one read at a time; a change meanwhile reads once more after it
                new Thread(new Runnable() {
                    @Override public void run() {
                        List<ExportCatalog.Entry> es0;
                        try { es0 = ExportCatalog.list(app); } catch (Throwable t) { es0 = new java.util.ArrayList<>(); }
                        final List<ExportCatalog.Entry> es = es0;
                        a.runOnUiThread(new Runnable() {
                            @Override public void run() {
                                listing.set(false);
                                list.removeAllViews();
                                if (es.isEmpty()) list.addView(HeartGraph.label(a, "No exports yet. Choose a period and tap Make export.", 13, MUT, 400));
                                else for (ExportCatalog.Entry e : es) list.addView(row(a, app, e, refresh), HeartGraph.lp(a, -1, -2, 10));
                                if (again.getAndSet(false)) refresh[0].run();
                            }
                        });
                    }
                }, "export-list").start();
            }
        };

        // 0.123.0: the job's snapshot, posted to the screen (coalesced: one post waits at a time), a new part or the end also re-reads the list
        final Handler ui = new Handler(Looper.getMainLooper());
        final AtomicBoolean posted = new AtomicBoolean(false);
        final int[] lastPart = {-1};
        final boolean[] lastRun = {ExportJob.snapshot().running};
        final Runnable render = new Runnable() {
            @Override public void run() {
                posted.set(false);
                ExportJob.Snap s = ExportJob.snapshot();
                status.setText(ExportJob.statusText(s));
                make.setAlpha(s.running ? 0.5f : 1f);
                if (s.part != lastPart[0] || s.running != lastRun[0]) { lastPart[0] = s.part; lastRun[0] = s.running; refresh[0].run(); }
            }
        };
        final ExportJob.Listener listener = new ExportJob.Listener() {
            @Override public void changed(ExportJob.Snap s) { if (posted.compareAndSet(false, true)) ui.post(render); }
        };
        ExportJob.addListener(listener);
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() { @Override public void onDismiss(DialogInterface d) { ExportJob.removeListener(listener); ui.removeCallbacks(render); } });

        make.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ExportJob.resetIfStale();
                if (ExportJob.snapshot().running) { Toast.makeText(a, "An export is already being made.", Toast.LENGTH_SHORT).show(); return; }
                if (!ExportJob.start(app, options(scopeIdx, raw))) { Toast.makeText(a, "An export is already being made.", Toast.LENGTH_SHORT).show(); return; }
                render.run();
            }
        });

        dlg.setContentView(root);
        dlg.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        dlg.show();
        drawChips[0].run();
        status.setText(ExportJob.statusText(ExportJob.snapshot()));
        make.setAlpha(ExportJob.snapshot().running ? 0.5f : 1f);
        refresh[0].run();
    }

    /** The line under a row's title: its part while making, why when it failed, its files and size when done. Pure. */
    static String rowLine(ExportCatalog.Entry e) {
        if (ExportCatalog.MAKING.equals(e.state)) return "Making… " + (e.note == null ? "" : e.note) + "  ·  " + e.id;
        if (ExportCatalog.FAILED.equals(e.state)) return "Failed: " + (e.note == null || e.note.isEmpty() ? "stopped" : e.note) + "  ·  " + e.id;
        return e.files + " files  ·  " + ExportCatalog.sizeText(e.bytes) + "  ·  " + e.id;
    }

    private static View row(final Activity a, final Context app, final ExportCatalog.Entry e, final Runnable[] refresh) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x0DFFFFFF); g.setCornerRadius(dp(a, 16)); g.setStroke(Math.round(dp(a, 1)), 0x0FFFFFFF);
        c.setBackground(g);
        int p = Math.round(dp(a, 14));
        c.setPadding(p, p, p, p);
        SimpleDateFormat f = new SimpleDateFormat("EEE d MMM HH:mm", Locale.UK);
        boolean done = ExportCatalog.DONE.equals(e.state), making = ExportCatalog.MAKING.equals(e.state);
        c.addView(HeartGraph.label(a, f.format(new Date(e.madeMs)) + "  ·  " + e.scope, 14, INK, 600));
        if (done && e.dataFrom > 0) c.addView(HeartGraph.label(a, "Data " + f.format(new Date(e.dataFrom * 1000L)) + "  →  " + f.format(new Date(e.dataTo * 1000L)), 12, MUT, 400), HeartGraph.lp(a, -1, -2, 3));
        c.addView(HeartGraph.label(a, rowLine(e), 11, done ? MUT : making ? BLUE : ROSE, 400), HeartGraph.lp(a, -1, -2, 3));
        if (making) return c;                                                      // no Send or Delete while it is being written
        LinearLayout btn = new LinearLayout(a);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        if (done && e.zipUri != null) {
            TextView sendZip = HeartGraph.pill(a, "Send zip", BLUE, 0xFF05131E);
            sendZip.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ExportCatalog.send(a, e.zipUri, "application/zip", e.id + ".zip"); } });
            btn.addView(sendZip);
        }
        if (done && e.indexUri != null) {
            TextView sendIdx = HeartGraph.pill(a, "Index", 0x1AFFFFFF, INK);
            sendIdx.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ExportCatalog.send(a, e.indexUri, "text/plain", e.id + "_00_INDEX.txt"); } });
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.leftMargin = Math.round(dp(a, 8));
            btn.addView(sendIdx, l);
        }
        if (done && e.rawUri != null) {
            TextView sendRaw = HeartGraph.pill(a, "Raw", 0x1AFFFFFF, INK);
            sendRaw.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ExportCatalog.send(a, e.rawUri, "application/zip", e.id + "_raw_history.zip"); } });
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.leftMargin = Math.round(dp(a, 8));
            btn.addView(sendRaw, l);
        }
        btn.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView del = HeartGraph.pill(a, "Delete", 0x1AFFFFFF, ROSE);
        del.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Delete this export?")
                        .setMessage(e.id + " and all its files in Download/" + ExportCatalog.ROOT + " will be removed from this phone.")
                        .setPositiveButton("Delete", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                new Thread(new Runnable() { @Override public void run() { ExportCatalog.delete(app, e); a.runOnUiThread(refresh[0]); } }, "export-del").start();
                            }
                        }).setNegativeButton("Keep", null).show();
            }
        });
        btn.addView(del);
        c.addView(btn, HeartGraph.lp(a, -1, -2, 10));
        return c;
    }
}
