package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHT6) six more pages (LightMore); a long reading stops when the pages are opened anew.      // 0.155.0 LIGHT6
// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) reads the phone for the light pages (main process, one worker thread) and hands each page over as a file: cacheDir/light/<token>/<page>.json, written whole
//   and then renamed, so the other process never sees half a file. Every read is one an existing screen makes: HealthModel.Data (HealthActivity's), DayLog.sleepSeries (the Rest chart), DailyData.load
//   (the Recovery sphere), TrendSeries (the Trends page), EcgR16Analyzer + EcgReport.checkEarly148 (the report). Read only: no table, no column, no strap, nothing kept after the next opening.

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

final class LightBuild {
    private LightBuild() {}

    static final String X_PAGE = "page", X_TOKEN = "token";
    private static volatile int gen;

    /** Opens LightActivity on the page and works the pages out behind it: the one asked for first. */
    static void open(Activity a, HealthModel.Data d, String page) {
        final Context app = a.getApplicationContext(); final HealthModel.Data d0 = d; final int first = LightPages.indexOf(page), g = ++gen; final String token = Long.toString(System.currentTimeMillis(), 36);
        final File dir = dir(app, token);
        a.startActivity(new Intent(a, LightActivity.class).putExtra(X_PAGE, page).putExtra(X_TOKEN, token));
        new Thread(new Runnable() { @Override public void run() {
            try { sweep(new File(app.getCacheDir(), "light"), token); dir.mkdirs(); } catch (Throwable ignored) { }
            // was: Src s = new Src(app, d0);      // 0.155.0 LIGHT6 (was)
            Src s = new Src(app, d0); s.g155 = g; s.dir155 = dir;      // 0.155.0 LIGHT6
            // was: for (int k = 0; k < LightPages.ALL.length && g == gen; k++) {      // 0.155.0 LIGHTNEXT (was)
                // was: LightPages.Row r = LightPages.ALL[k == 0 ? first : k <= first ? k - 1 : k]; LightPages.Out o;      // 0.155.0 LIGHTNEXT (was)
            boolean[] done = new boolean[LightPages.ALL.length]; for (int k = 0; k < done.length && !s.stop(); k++) {      // 0.155.0 LIGHTNEXT
                int at = k == 0 ? first : next(dir, done); done[at] = true; LightPages.Row r = LightPages.ALL[at]; LightPages.Out o;      // 0.155.0 LIGHTNEXT
                try { o = r.b.build(s); } catch (Throwable t) { o = LightPages.Out.none("This picture could not be worked out just now. The normal screen has the numbers."); }
                // was: try { write(new File(dir, r.id + ".json"), LightPages.text(r, o)); } catch (Throwable ignored) { }      // 0.155.0 LIGHT6 (was)
                if (!s.stop()) try { write(new File(dir, r.id + ".json"), LightPages.text(r, o)); } catch (Throwable ignored) { }      // 0.155.0 LIGHT6
            }
        } }, "light-build").start();
    }

    static File dir(Context c, String token) { return new File(new File(c.getCacheDir(), "light"), token == null ? "none" : token.replaceAll("[^0-9a-z]", "")); }

    // 0.155.0 LIGHTNEXT begin
    /** The page he is looking at when it is not done yet, else the first one that is not. */
    static int next(File dir, boolean[] done) {
        try (java.io.InputStream in = new java.io.FileInputStream(new File(dir, LightNightRead.WANT))) { int i = LightPages.indexOf(new String(ArchiveRead.readAll(in), "UTF-8")); if (!done[i]) return i; } catch (java.io.IOException ignored) { }
        for (int i = 0; i < done.length; i++) if (!done[i]) return i; return 0;
    }
    // 0.155.0 LIGHTNEXT end
    /** The files of earlier openings go. */
    static void sweep(File root, String keep) {
        File[] ds = root.listFiles(); if (ds == null) return;
        for (File x : ds) { if (x.getName().equals(keep)) continue; File[] fs = x.listFiles(); if (fs != null) for (File f : fs) f.delete(); x.delete(); }
    }
    static void write(File f, String s) throws java.io.IOException {
        File t = new File(f.getPath() + ".tmp"); FileOutputStream o = new FileOutputStream(t);
        try { o.write(s.getBytes("UTF-8")); } finally { o.close(); }
        if (!t.renameTo(f)) throw new java.io.IOException("rename");
    }

    /** The phone's data, each part read once and only when a page asks for it. */
    static final class Src {
        final Context c; final TimeZone tz = TimeZone.getDefault(); private HealthModel.Data d; private boolean seriesRead, useRead; private SleepNight.Series series; private DailySphere.In use;
        Src(Context c, HealthModel.Data d) { this.c = c; this.d = d; }
    // 0.155.0 LIGHT6 begin
        List<LeadPacket> packs155; List<LightLeads.Run> runs155; int g155 = -1;      // LightMore's, read once an opening
        List<LightEcg.Read> reads155; boolean wrist155;      // LightEcgRead's, worked out once an opening
        /** True when the pages were opened anew: a long reading stops. */
        boolean stop() { return g155 >= 0 && g155 != gen || dir155 != null && new File(dir155, LightNightRead.CLOSED).isFile(); }
    // 0.155.0 LIGHT6 end
    // 0.155.0 LIGHTNIGHT begin
        List<LightNight.Sum> nights155; File dir155;      // LightNightRead's, read once an opening; the folder of this opening
    // 0.155.0 LIGHTNIGHT end
        HealthModel.Data data() {
            if (d == null) { HealthSnap h = HealthSnap.get(System.currentTimeMillis(), HealthSnap.MAX_AGE_MS); if (h != null) d = h.data; }
            if (d == null) d = HealthModel.load(c, HrProfile.maxHr(c), c.getSharedPreferences("today", Context.MODE_PRIVATE).getFloat("goal", 8.0f));
            return d;
        }
        long now() { return System.currentTimeMillis() / 1000L; }
        SleepNight.Series series() { if (!seriesRead) { seriesRead = true; try { HealthModel.Data x = data(); if (x.day != null && x.day.night != null) { series = DayLog.sleepSeries(c, 0); if (series != null && (series.night == null || Math.abs(series.night.bedTs - x.day.night.bedTs) > 3600L)) series = null; } } catch (Throwable ignored) { series = null; } } return series; }
        DailySphere.In use() { if (!useRead) { useRead = true; try { use = DailyData.load(c, data()); } catch (Throwable ignored) { use = null; } } return use; }
        File newest() { HealthModel.Data x = data(); return x.readings.isEmpty() ? null : x.readings.get(0).file; }

        String today() {
            float[] avg = null; File f = newest();
            try { if (f != null) { EcgBoard.Lite l = EcgBoard.cached(f); if (l != null && l.avgN >= 5) avg = l.avg; } } catch (Throwable ignored) { }      // the average beat Today's ECG card has already read; without it the button has no trace
            return LightData.today(data(), use(), avg, !CopyB.H, tz);
        }
        String night() { return LightData.night(data(), series(), use(), now(), tz); }
        String recovery() { return LightData.recovery(data(), series(), use(), now(), tz); }
        String trends() {
            HealthModel.Data x = data(); List<TrendSeries.Series> all = new ArrayList<TrendSeries.Series>(TrendSeries.nights(x));
            try { all.addAll(TrendSeries.ecg(TrendSeries.loadEcg(c, x, 400))); } catch (Throwable ignored) { }      // as TrendsScreen reads them
            return LightData.trends(all, System.currentTimeMillis() / 86400000.0, tz);
        }
        /** The newest reading, by the report's own analysis (ReadingPdf's path); the word, the rate and the count are the ones stored in the report. */
        String ecg() throws Exception {
            File rep = newest(); if (rep == null) return LightData.miss(LightData.ECG, "ECG", "No reading yet", "Take your first reading: two fingers on the clasp, forearm on a table. Its beats show here one behind the other.");
            long unix = ProReportMaker.unixOf(rep); File bin = ProReportMaker.findBin(rep.getParentFile(), unix);
            if (bin == null) return LightData.miss(LightData.ECG, "ECG", "The trace is not here", "The raw file of the newest reading is not on this phone, so its beats cannot be drawn. The report is safe.");
            List<byte[]> mine = new ArrayList<byte[]>();
            for (byte[] f : ProAnalysis.frames(java.nio.file.Files.readAllBytes(bin.toPath()))) if (f.length == 1584 && (f[9] & 0xFF) == 16 && ProAnalysis.crcOk(f)) mine.add(f);
            if (mine.size() < 5) return LightData.miss(LightData.ECG, "ECG", "Too short to draw", "The newest reading holds too few records to draw. The report shows what there is.");
            EcgR16Analyzer.Result r = EcgR16Analyzer.analyse(mine); EcgR16Analyzer.Strip s = EcgR16Analyzer.stripQuiet(mine);
            if (r != null) { r.sqiReading = null; EcgReport.checkEarly148(r, s); }
            String head = OwnBeat.readHead(rep, 16000); if (head == null) head = "";
            RhythmStatement.Statement st = null; try { st = ProReportMaker.statementFor(c, rep, s != null ? s.strapResult : -1, s != null ? s.strapMask : -1, s != null ? s.strapHr : -1); } catch (Throwable ignored) { }
            return LightData.ecg(r, s, st, OwnRange.meta(head, "ecg-rhythm"), OwnRange.meta(head, "ecg-hr"), OwnRange.meta(head, "ecg-early"), unix, tz);
        }
    }
}
