package com.noop.mgecg;

// FILE VERSION 0.148.0 (21 Dec 2026): (K) an 'Early beats' ECG series (the report's early-beat count, meta ecg-early, per minute of the reading's length from the report text; readings of 30 s or more; 0 allowed; no better direction) for the Trends card and 'What changed' (TrendChange). Display only.
// FILE VERSION 0.147.0 (19 Dec 2026): (M1) EcgPoint.labOut(): a Lab S or guided run, or a reading LabMark keeps out (lab / rig blocks, subject D, earlier owners, test signals), is left out of every ECG series (the noise and clean-beat lines too), the dots, the day grid and the ECG extras (EcgPoint.good); each series counts them (Series.labOut) for the card's note.
// FILE VERSION 0.130.0 (11 Dec 2026): (TRENDSSTALL) rhythm() reads the Sleep pulse scatter of all nights with one database query (IrregularWatch.sleepScatterNights); its only main-thread caller (TrendsScreen.show) now calls it from a background thread.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) the night series' band-width floors (minSpread) come from UsualRule's one table (resting HR 2.7 bpm, HRV 20 % of the median, ...).
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) every ECG point carries its Baseline reading (EcgPoint.base: strap copy, lead, posture, grade, afe_health, method tags; BaselineStore.fill /
// reading, the same mapping as the report and the store), so the Trends cards and the Trends ring judge the newest reading against Baseline's usual (comparable earlier readings).
// EcgPoint.good() leaves out readings made while the strap's sensor chip was not taking its settings (afe_health AFE_NOT_APPLYING, or strap A from 5 Dec 13:08 to 6 Dec 14:02 UTC),
// so every series, the day grid and the ECG extras lose them; each series counts them (afeOut, afeFrom, afeTo) for the card's note. Series.br holds one Baseline reading per point.
// FILE VERSION 0.116.0 (6 Dec 2026): R height marks the 0.116.0 step (audit item 3, N6): EcgPoint.rMethod from the report meta ecg-rm ('wide' or '40Hz'; absent = R_METHOD_0115, the
// fine-detail card's standard figure every earlier report gives). A tagged reading's R is its ecg-r (the averaged-beat table R the report shows, re-based like the rest), and the R line keeps
// only the readings of the newest reading's R method, with a step note naming how many were left out (as QT / T do with ecg-qtm).
// FILE VERSION 0.108.0 (2 Dec 2026): EcgPoint also carries the reading's QT as the report shows it (qtAny: the QT card's number, else the ecg-qt tag unless the report says "QT not reliable"), its clean beats (the averaged-beat count of the report) and its cuff notes (bp_before, bp_after, dur_s from reading_notes.csv, read in the same pass) for the Trends blood pressure section (BpTrend). Two more ECG series, QT and Clean beats, and the ECG series come out in the order heart rate, HRV, QTc, QT, QRS, R height, clean beats, then the rest. Display only.
// FILE VERSION 0.101.0 (29 Nov 2026): EcgPoint also carries QT (ms), RR (ms), the scale the reading was measured at and its averaged-beat tag, read from the new report meta tags (ecg-qt, ecg-rr, ecg-uv, ecg-beat); NaN / null for older reports.
// FILE VERSION 0.72.0 (20 Nov 2026): five more ECG series (P wave, PR interval, T wave, ST level at 60 ms, Tp-Te) read from the report's parameter table (EcgSeg), microvolt figures re-based to the scale in use now (as the readings table does), negative values allowed for P, T and ST. 0.49.0 (9 Nov 2026): the data of the Trends screen: one series per metric, the nights (from the strap's sleep records) and the ECG readings (from the saved reports, with the live notes for noise).
// Every series carries what the screen needs to judge it against the person's own usual: which direction is better (or neutral), the smallest spread worth believing, the smallest slope worth calling a trend.

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

final class TrendSeries {
    private TrendSeries() {}

    static final int MORNING = 0, AFTERNOON = 1, EVENING = 2;
    static final String[] BUCKET = { "morning", "afternoon", "evening" };

    static final class Series {
        String name, unit, group, key; int dec, color, good;          // good: +1 higher is better, -1 lower is better, 0 neither
        double minSpread, slopeUnit;
        String stepNote;      // 0.109.0 (X7b-3): set when readings of an older QT / T method were left out (TrendSeries.sameMethod)
        double[] day = new double[0], v = new double[0]; long[] ts = new long[0]; int[] bucket = new int[0];     // day = unix days; ts = unix seconds; bucket only for ECG (-1 for nights)
        int[] pos = new int[0];        // 0.94.0: ECG only: where the strap was worn for each point: 0 wrist, 1 ankle, -1 anywhere else or not noted
        boolean ecg;
        Baseline.Reading[] br = new Baseline.Reading[0];      // 0.117.0 (B1): ECG only: each point as a Baseline reading carrying this series' own figure (null = not known)
        Baseline.Metric bm;                                    // 0.117.0 (B1): the Baseline number of this series (null = none)
        int afeOut; long afeFrom, afeTo;                       // 0.117.0 (B1): readings with a value left out for the strap's sensor chip, first and last (unix s)
        int labOut;      // 0.147.0 M1: readings with a value left out as not his heart at rest (Lab S, guided runs, LabMark)
        Series(String name, String unit, String group, int dec, int color, int good, double minSpread, double slopeUnit, boolean ecg) { this.name = name; this.unit = unit; this.group = group; this.dec = dec; this.color = color; this.good = good; this.minSpread = minSpread; this.slopeUnit = slopeUnit; this.ecg = ecg; this.key = name; }
        int size() { return v.length; }
        /** The same series cut to one time of day (ECG only). */
        Series onlyBucket(int b) {
            Series s = new Series(name, unit, group, dec, color, good, minSpread, slopeUnit, ecg); int n = 0; for (int x : bucket) if (x == b) n++;
            s.day = new double[n]; s.v = new double[n]; s.ts = new long[n]; s.bucket = new int[n]; s.pos = new int[n]; s.br = new Baseline.Reading[n]; int k = 0;
            for (int i = 0; i < v.length; i++) if (bucket[i] == b) { s.day[k] = day[i]; s.v[k] = v[i]; s.ts[k] = ts[i]; s.bucket[k] = b; s.pos[k] = i < pos.length ? pos[i] : -1; s.br[k] = i < br.length ? br[i] : null; k++; }
            s.bm = bm; s.afeOut = afeOut; s.afeFrom = afeFrom; s.afeTo = afeTo; s.stepNote = stepNote; s.key = key;
            s.labOut = labOut;      // 0.147.0 M1
            return s;
        }
    }

    /** 0.116.0 (N6): the R method of a reading without an ecg-rm tag (reports before 0.116.0): its R is the fine-detail card's standard-band figure from the report text. */
    static final String R_METHOD_0115 = "0115";

    static final class EcgPoint { final EcgSeg.Pt s = new EcgSeg.Pt(); double qtMs = Double.NaN, rrMs = Double.NaN, uvThen = Double.NaN; String beatTag; String qtMethod = W1Port.METHOD_TAG_0108;      // 0.109.0 (X7b-3): ecg-qtm (absent = 0108)   // 0.101.0: from the report's meta tags (readings made with 0.101.0 or later)
         String rMethod = R_METHOD_0115; double rMeta = Double.NaN;      // 0.116.0 (N6): ecg-rm and ecg-r of the report
         double qtAny = Double.NaN, beats = Double.NaN, durS = Double.NaN; String bpBefore, bpAfter;      // 0.108.0: QT as the report shows it, clean beats, and the reading notes bp_before / bp_after ("124/78/61@unix") and dur_s
         long ts; String grade = "-"; double hr = Double.NaN, rmssd = Double.NaN, R = Double.NaN, QRS = Double.NaN, QTcF = Double.NaN, noise = Double.NaN; int bucket, pos = -1;
         Baseline.Reading base;      // 0.117.0 (B1): this reading as Baseline sees it (null = could not be made)
         double early148 = Double.NaN;      // 0.148.0 K: early beats per minute of the reading (meta ecg-early / the report's length), NaN when not known
         /** 0.117.0 (B1): the reading was made while the strap's sensor chip was not taking its settings (note, or strap A's window). */
         boolean afe() { return base != null && base.afeFault(); }
         /** 0.147.0 M1: not his heart at rest: a Lab S or guided run, or LabMark (Baseline.Reading.labOut); without a Baseline reading the time and strap rules of LabMark on this app's copy. */      // 0.147.0 M1
         boolean labOut() { return base != null ? base.labOut() : !LabMark.whyTime(BaselineStore.appCopy(), ts).isEmpty(); }      // 0.147.0 M1
         // was: boolean good() { return (grade.startsWith("A") || grade.startsWith("B")) && !afe(); } }      // 0.147.0 M1 (was)
         boolean good() { return (grade.startsWith("A") || grade.startsWith("B")) && !afe() && !labOut(); } }      // 0.147.0 M1: + not a lab / test reading

    static int bucketOf(long tsSec) {
        Calendar c = Calendar.getInstance(); c.setTimeInMillis(tsSec * 1000L); int h = c.get(Calendar.HOUR_OF_DAY); return h < 12 ? MORNING : h < 18 ? AFTERNOON : EVENING;
    }

    // ------------------------------------------------------------------ nights
    static List<Series> nights(HealthModel.Data d) {
        List<TodayModel.NightStat> all = Trends.allNights(d);
        // name, unit, decimals, colour, good direction, min spread, slope unit (per week)
        Object[][] def = {
            { "Recovery", "%", 0, 0xFF5CE5A0, 1, 6.0, 2.0 }, { "Resting HR", "bpm", 0, 0xFFFF7A93, -1, 1.5, 0.7 }, { "HRV", "ms", 0, 0xFF4CB4FF, 1, 3.0, 1.5 },
            { "Sleep", "h", 1, 0xFF9AA0F0, 1, 0.4, 0.25 }, { "Breathing", "per min", 1, 0xFF2EE0B8, 0, 0.4, 0.2 }, { "Skin temp", "\u00b0C", 1, 0xFFF2B35B, 0, 0.25, 0.1 }, { "Blood oxygen", "%", 0, 0xFF8E93E8, 1, 0.6, 0.3 } };
        List<Series> out = new ArrayList<>();
        for (int m = 0; m < def.length; m++) {
            Series s = new Series((String) def[m][0], (String) def[m][1], "NIGHTS", (Integer) def[m][2], (Integer) def[m][3], (Integer) def[m][4], (Double) def[m][5], (Double) def[m][6], false);
            double[] v = Trends.series(all, m); int n = 0; for (double x : v) if (!Double.isNaN(x)) n++;
            s.day = new double[n]; s.v = new double[n]; s.ts = new long[n]; s.bucket = new int[n]; int k = 0;
            for (int i = 0; i < v.length; i++) if (!Double.isNaN(v[i])) { s.day[k] = all.get(i).bed / 86400.0; s.v[k] = v[i]; s.ts[k] = all.get(i).bed; s.bucket[k] = -1; k++; }
            s.minSpread = UsualRule.floor(m, m == UsualRule.HRV ? TrendStats.median(s.v, s.v.length) : Double.NaN);      // 0.122.0 (B122-R): the one band-width floor table (UsualRule; nights in Trends order = its ids)
            out.add(s);
        }
        return out;
    }

    /** 0.50.0: Sleep pulse scatter, one point per night: the median normalised successive difference of the optical pulse intervals (percent) over the night's usable asleep windows (IrregularWatch, at least 6 of them). Neutral colouring: it is YOUR line that matters. Reads daylog.db: call off the main thread when the table is large. */
    static Series rhythm(Context c, HealthModel.Data d) {
        try { if (!IrregularWatch.backfillDone(c)) IrregularWatch.startBackfill(c); } catch (Throwable ignored) { }      // 0.50.1: the one-time fill of the stored windows runs in the background from here (reopen Trends when it has finished)
        List<TodayModel.NightStat> all = Trends.allNights(d);
        Series s = new Series("Sleep pulse scatter", "%", "NIGHTS", 1, 0xFF7FD6FF, 0, 0.8, 0.4, false);
        List<double[]> pts = new ArrayList<>();
        long[] from = new long[all.size()], to = new long[all.size()]; int q = 0;
        for (TodayModel.NightStat n : all) {
            double hours = Double.isNaN(n.tstH) ? 8.0 : n.tstH; from[q] = n.bed; to[q] = n.bed + Math.round((hours + 1.0) * 3600.0); q++;
        }
        double[][] rr = IrregularWatch.sleepScatterNights(c, from, to);      // 0.130.0: one database read for all nights (was one read, and one CREATE TABLE IF NOT EXISTS, per night)
        q = 0;
        for (TodayModel.NightStat n : all) { double[] r = rr[q++]; if (!Double.isNaN(r[0])) pts.add(new double[] { n.bed, r[0] }); }
        int k = pts.size(); s.day = new double[k]; s.v = new double[k]; s.ts = new long[k]; s.bucket = new int[k];
        for (int i = 0; i < k; i++) { s.day[i] = pts.get(i)[0] / 86400.0; s.v[i] = pts.get(i)[1]; s.ts[i] = (long) pts.get(i)[0]; s.bucket[i] = -1; }
        return s;
    }

    // ------------------------------------------------------------------ ECG readings
    /** One point per saved reading, oldest first. Reads the report files: call off the main thread. */
    static List<EcgPoint> loadEcg(Context c, HealthModel.Data d, int max) {
        List<EcgPoint> out = new ArrayList<>(); File dir = c.getExternalFilesDir(null);
        ScaleSetting.uv();      // 0.72.0: make sure the scale is loaded before the re-base factor is read
        Map<Long, Map<String, String>> notes = ReadingNotes.all(dir); Long[] keys = notes.keySet().toArray(new Long[0]);
        Map<Long, String> tags = BaselineStore.loadTags(dir); String copy = BaselineStore.appCopy(); double uvNow = ScaleSetting.uv(); java.util.TimeZone tz = java.util.TimeZone.getDefault();      // 0.117.0 (B1)
        int cnt = 0;
        for (HealthModel.Reading rd : d.readings) {
            if (cnt++ >= max) break; if (rd.file == null) continue;
            String n = rd.file.getName(); long ts; try { ts = Long.parseLong(n.substring("ecg_report_".length(), n.length() - ".html".length())); } catch (Exception e) { continue; }
            String txt = ReadingsTable.plain(rd.file);
            ReadingsTable.Row r = new ReadingsTable.Row(); ReadingsTable.fromText(r, txt);
            if (Double.isNaN(r.hr)) r.hr = ReadingsTable.grab(rd.hr == null ? "" : rd.hr, "(\\d+(?:\\.\\d+)?)");
            if (Double.isNaN(r.rmssd)) r.rmssd = ReadingsTable.grab(rd.hrv == null ? "" : rd.hrv, "(\\d+(?:\\.\\d+)?)");
            if (r.grade.equals("-")) r.grade = rd.grade == null ? "-" : rd.grade;
            Map<String, String> nt = null; long bd = 31; for (Long k : keys) { long dd = Math.abs(k - ts); if (dd < bd) { bd = dd; nt = notes.get(k); } }
            double fct = ScaleSetting.factorFrom(nt == null ? null : nt.get("uv_per_count")); if (Math.abs(fct - 1.0) > 1e-9 && !Double.isNaN(r.R)) r.R *= fct;      // 0.72.0: the same re-base as the readings table, so a change of scale is not read as a change of heart
            EcgPoint p = new EcgPoint();
            String head0 = null;      // 0.117.0 (B1): kept for the Baseline reading
            try { String head = OwnBeat.readHead(rd.file, 16000); head0 = head; p.qtMs = OwnBeat.num(OwnRange.meta(head, "ecg-qt")); { String qm = OwnRange.meta(head, "ecg-qtm"); if (qm != null && !qm.equals("-")) p.qtMethod = qm; } p.rrMs = OwnBeat.num(OwnRange.meta(head, "ecg-rr")); p.uvThen = OwnBeat.num(OwnRange.meta(head, "ecg-uv")); p.beatTag = OwnRange.meta(head, "ecg-beat");
                  { String rm = OwnRange.meta(head, "ecg-rm"); if (rm != null && !rm.equals("-")) { p.rMethod = rm; p.rMeta = OwnBeat.num(OwnRange.meta(head, "ecg-r")); } } } catch (Throwable ignored) { }      // 0.116.0 (N6)
            p.ts = ts; p.grade = r.grade; p.hr = r.hr; p.rmssd = r.rmssd; p.R = r.R; p.QRS = r.QRS; p.QTcF = r.QTcF; p.bucket = bucketOf(ts);
            if (!R_METHOD_0115.equals(p.rMethod)) { if (!Double.isNaN(p.rMeta) && p.rMeta > 0) p.R = p.rMeta * fct; else p.rMethod = R_METHOD_0115; }      // 0.116.0 (N6): the table R the report shows, re-based like r.R
            EcgSeg.fromText(p.s, txt); EcgSeg.rebase(p.s, fct);
            if (nt != null) {
                String ps = nt.get("pos"); if (ps != null) { String pu = ps.trim().toLowerCase(java.util.Locale.UK); p.pos = pu.startsWith("wrist") ? 0 : pu.startsWith("ankle") ? 1 : -1; }      // 0.94.0
                p.noise = ReadingsTable.grab(nt.get("noise_8_25") == null ? "" : nt.get("noise_8_25"), "([\\d.]+)");
                if (Double.isNaN(p.R)) p.R = ReadingsTable.grab(nt.get("live_R_uV") == null ? "" : nt.get("live_R_uV"), "([\\d.]+)");
                if (Double.isNaN(p.QRS)) p.QRS = ReadingsTable.grab(nt.get("live_QRS_ms") == null ? "" : nt.get("live_QRS_ms"), "([\\d.]+)");
            }
            try {      // 0.108.0: QT as the report's QT card shows it (the card withholds a vetoed QT), clean beats, and the cuff notes
                p.qtAny = !Double.isNaN(r.QT) && r.QT > 0 ? r.QT : (txt.contains("QT not reliable") ? Double.NaN : p.qtMs);
                p.beats = ReadingsTable.grab(txt, "(\\d+) clean beats laid on top"); if (Double.isNaN(p.beats)) p.beats = r.beats;
                if (nt != null) { p.bpBefore = nt.get("bp_before"); p.bpAfter = nt.get("bp_after"); p.durS = ReadingsTable.grab(nt.get("dur_s") == null ? "" : nt.get("dur_s"), "([\\d.]+)"); }
            } catch (Throwable ignored) { }
            try {      // 0.117.0 (B1): the reading as Baseline sees it (the report's own tags, its text, its notes and posture tag)
                BaselineStore.Entry be = new BaselineStore.Entry(); be.ts = ts; BaselineStore.fill(be, head0 == null ? "" : head0, txt); be.posture = BaselineStore.tagNear(tags, ts);
                p.base = BaselineStore.reading(be, nt, copy, uvNow, tz);
            } catch (Throwable ignored) { p.base = null; }
            try { double en = OwnBeat.num(OwnRange.meta(head0 == null ? "" : head0, "ecg-early")); if (en >= 0 && r.dur >= 30) p.early148 = en / (r.dur / 60.0); } catch (Throwable ignored) { }      // 0.148.0 K: early beats per minute
            EcgSeg.Pt q = p.s; q.ts = ts; q.bucket = p.bucket; q.good = p.good(); q.grade = p.grade;
            q.v[EcgSeg.HR] = p.hr; q.v[EcgSeg.HRV] = p.rmssd; q.v[EcgSeg.NOISE] = p.noise;
            if (Double.isNaN(q.v[EcgSeg.QRS])) q.v[EcgSeg.QRS] = p.QRS; if (Double.isNaN(q.v[EcgSeg.QTC])) q.v[EcgSeg.QTC] = p.QTcF; if (!Double.isNaN(p.R)) q.v[EcgSeg.R] = p.R;
            out.add(p);
        }
        java.util.Collections.sort(out, new java.util.Comparator<EcgPoint>() { @Override public int compare(EcgPoint a, EcgPoint b) { return Long.compare(a.ts, b.ts); } });
        return out;
    }

    static List<Series> ecg(List<EcgPoint> pts) {
        // name, unit, decimals, colour, good direction, min spread, slope unit
        Object[][] def = {
            { "ECG HRV", "ms", 0, 0xFF4CB4FF, 1, 4.0, 1.5 }, { "ECG heart rate", "bpm", 0, 0xFFFF7A93, -1, 2.5, 1.0 }, { "QRS", "ms", 0, 0xFF2EE0B8, 0, 4.0, 1.5 },
            { "QTc", "ms", 0, 0xFF9AA0F0, 0, 8.0, 3.0 }, { "R height", "\u00b5V", 0, 0xFFF2B35B, 0, 60.0, 25.0 }, { "Signal noise", "\u00b5V", 0, 0xFF8E93E8, -1, 4.0, 2.0 },
            { "P wave", "\u00b5V", 0, 0xFFE58CFF, 0, 6.0, 2.5 }, { "PR interval", "ms", 0, 0xFF7FD6FF, 0, 8.0, 3.0 }, { "T wave", "\u00b5V", 0, 0xFFFFD27F, 0, 20.0, 8.0 }, { "ST level", "\u00b5V", 0, 0xFFFF9A7A, 0, 12.0, 5.0 }, { "Tp-Te", "ms", 0, 0xFFA5E887, 0, 5.0, 2.0 },
            // was: { "QT", "ms", 0, 0xFFC3B5FF, 0, 8.0, 3.0 }, { "Clean beats", "beats", 0, 0xFF6FD3A8, 1, 10.0, 5.0 } };      // 0.108.0      // 0.148.0 K (was)
            { "QT", "ms", 0, 0xFFC3B5FF, 0, 8.0, 3.0 }, { "Clean beats", "beats", 0, 0xFF6FD3A8, 1, 10.0, 5.0 }, { "Early beats", "per min", 1, 0xFFFF8FB1, 0, 1.2, 0.5 } };      // 0.148.0 K: + Early beats (index 13; band floor 1.2 / min: counts are clustered, TRENDS148)
        List<Series> out = new ArrayList<>();
        for (int m = 0; m < def.length; m++) {
            Series s = new Series((String) def[m][0], (String) def[m][1], "ECG READINGS", (Integer) def[m][2], (Integer) def[m][3], (Integer) def[m][4], (Double) def[m][5], (Double) def[m][6], true);
            List<EcgPoint> use = new ArrayList<>();
            for (EcgPoint p : pts) {
                // was: double x = valueOf(p, m); if (Double.isNaN(x) || (x <= 0 && !(m == 6 || m == 8 || m == 9))) continue;      // 0.148.0 K (was)
                double x = valueOf(p, m); if (Double.isNaN(x) || (x <= 0 && !(m == 6 || m == 8 || m == 9 || m == 13))) continue;      // 0.148.0 K: 0 early beats is a value
                if (p.afe()) { s.afeOut++; s.afeFrom = s.afeFrom == 0 ? p.ts : Math.min(s.afeFrom, p.ts); s.afeTo = Math.max(s.afeTo, p.ts); }      // 0.117.0 (B1): counted for the card's note
                // was: if (m != 5 && m != 12 && !p.good()) continue; use.add(p);      // 0.147.0 M1 (was)
                if (p.labOut()) { s.labOut++; continue; } if (m != 5 && m != 12 && !p.good()) continue; use.add(p);      // 0.147.0 M1: lab / test readings out of every series (noise and clean beats too)
            }      // measures need a grade A or B reading made with the sensor chip working; the noise and the clean beats (signal quality) of any reading count (their usual leaves the fault out)
            String nm = (String) def[m][0];
            if (nm.equals("QT") || nm.equals("QTc") || nm.equals("T wave") || nm.equals("Tp-Te")) s.stepNote = sameMethod(use);      // 0.109.0 (X7b-3)
            if (nm.equals("R height")) s.stepNote = sameRMethod(use);      // 0.116.0 (N6)
            int n = use.size(); s.day = new double[n]; s.v = new double[n]; s.ts = new long[n]; s.bucket = new int[n]; s.pos = new int[n]; s.br = new Baseline.Reading[n]; s.bm = metricOf(m);
            for (int i = 0; i < n; i++) { EcgPoint p = use.get(i); s.day[i] = p.ts / 86400.0; s.v[i] = valueOf(p, m); s.ts[i] = p.ts; s.bucket[i] = p.bucket; s.pos[i] = p.pos;
                s.br[i] = p.base == null || s.bm == null ? null : p.base.only(s.bm, s.v[i]); }      // 0.117.0 (B1): the series' own figure on the reading's Baseline classes
            out.add(s);
        }
        final List<String> order = java.util.Arrays.asList(ORDER);      // 0.108.0: the owner's order of the ECG measures; the rest keep theirs
        java.util.Collections.sort(out, new java.util.Comparator<Series>() { @Override public int compare(Series a, Series b) { int x = order.indexOf(a.name), y = order.indexOf(b.name); return Integer.compare(x < 0 ? 99 : x, y < 0 ? 99 : y); } });
        return out;
    }

    /** 0.109.0 (X7b-3, W1): QT, QTc, T and Tp-Te keep only the readings measured with the newest reading's QT / T method (ecg-qtm), so the 0.109.0 step
     *  (QT about +25 ms vs the 0.108 tile, T about +19 uV) is not joined to the older points or judged against their usual; returns the note, or null when nothing was left out. */
    static String sameMethod(List<EcgPoint> use) {
        if (use.isEmpty()) return null;
        String want = use.get(use.size() - 1).qtMethod; int before = use.size();
        for (java.util.Iterator<EcgPoint> it = use.iterator(); it.hasNext(); ) if (!want.equals(it.next().qtMethod)) it.remove();
        int gone = before - use.size();
        return gone == 0 ? null : "QT / T method changed in 0.109.0 (QT about 25 ms longer than the earlier tile): " + gone + " earlier reading" + (gone == 1 ? "" : "s") + " left out of this line";
    }

    /** 0.116.0 (N6): R height keeps only the readings measured with the newest reading's R method (ecg-rm), so the 0.116.0 step (R from the 0.5-150 Hz beat,
     *  about 4-6 % higher on the wrist, 11-13 % on the ankle, than the earlier figure) is not joined to the older points or judged against their usual; the note, or null. */
    static String sameRMethod(List<EcgPoint> use) {
        if (use.isEmpty()) return null;
        String want = use.get(use.size() - 1).rMethod; int before = use.size();
        for (java.util.Iterator<EcgPoint> it = use.iterator(); it.hasNext(); ) if (!want.equals(it.next().rMethod)) it.remove();
        int gone = before - use.size();
        return gone == 0 ? null : "R height is measured another way from 0.116.0 (from the 0.5-150 Hz beat, about 4 to 6 % higher on the wrist): " + gone + " earlier reading" + (gone == 1 ? "" : "s") + " left out of this line";
    }

    /** 0.117.0 (B1): the Baseline number of ECG series m (the def order of ecg()). */
    static Baseline.Metric metricOf(int m) {
        switch (m) { case 0: return Baseline.HRV; case 1: return Baseline.HR; case 2: return Baseline.QRS; case 3: return Baseline.QTC; case 4: return Baseline.R; case 5: return Baseline.NOISE;
            case 6: return Baseline.P; case 7: return Baseline.PR; case 8: return Baseline.T; case 9: return Baseline.ST; case 10: return Baseline.TPE; case 11: return Baseline.QT; case 12: return Baseline.BEATS; default: return null; }
    }

    static final String[] ORDER = { "ECG heart rate", "ECG HRV", "QTc", "QT", "QRS", "R height", "Clean beats" };

    // was: private static double valueOf(EcgPoint p, int m) { switch (m) { case 0: return p.rmssd; case 1: return p.hr; case 2: return p.QRS; case 3: return p.QTcF; case 4: return p.R; case 5: return p.noise; case 6: return p.s.v[EcgSeg.P]; case 7: return p.s.v[EcgSeg.PR]; case 8: return p.s.v[EcgSeg.T]; case 9: return p.s.v[EcgSeg.ST]; case 11: return p.qtAny; case 12: return p.beats; default: return p.s.v[EcgSeg.TPE]; } }      // 0.148.0 K (was)
    private static double valueOf(EcgPoint p, int m) { switch (m) { case 0: return p.rmssd; case 1: return p.hr; case 2: return p.QRS; case 3: return p.QTcF; case 4: return p.R; case 5: return p.noise; case 6: return p.s.v[EcgSeg.P]; case 7: return p.s.v[EcgSeg.PR]; case 8: return p.s.v[EcgSeg.T]; case 9: return p.s.v[EcgSeg.ST]; case 11: return p.qtAny; case 12: return p.beats; case 13: return p.early148; default: return p.s.v[EcgSeg.TPE]; } }      // 0.148.0 K: case 13 early beats

    /** The personal result for one series: for ECG metrics against the usual of the SAME time of day as the newest reading when that time of day has at least 8 readings (the amplitude and the HRV both change with the clock). ctx names it ("evening readings") or is empty. */
    static final class Judged { TrendStats.Result r; Series used; String ctx = ""; int nAll; }

    static Judged judge(Series s, double winDays) {
        Judged j = new Judged(); j.used = s;
        if (s.ecg && s.size() > 0) {
            int b = s.bucket[s.size() - 1]; Series sb = s.onlyBucket(b);
            if (sb.size() >= 8) { j.used = sb; j.ctx = BUCKET[b] + " readings"; }
        }
        j.r = TrendStats.analyse(j.used.day, j.used.v, winDays, 60.0, s.minSpread, s.slopeUnit, !s.ecg);      // 0.122.0 (F8): whole days
        if (s.size() > 0) { double tEnd = s.day[s.size() - 1], w0 = TrendStats.windowStart(tEnd, winDays, !s.ecg); for (int i = 0; i < s.size(); i++) if (s.day[i] >= w0) j.nAll++; }      // every point of the series in the window, whatever time of day the usual was taken from
        return j;
    }
}
