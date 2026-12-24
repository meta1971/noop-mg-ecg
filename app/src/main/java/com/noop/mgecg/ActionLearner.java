package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYFIX) examples in which the devices looked at stood still are left out: taught once with the right hand (A, B, C worn) and again with the left (A alone), standing still was named.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYLEARN) NEW. Learns everyday actions from a few examples (8 to 10) with whatever is worn, one device or four, and names them when they come again. "Not known" is the usual answer. Pure Java, sends nothing.
// HOW: every device's gravity direction and turn rate, 10 rows a second, are compared with each example while they come in; an example may be played up to 1.7 times slower or faster (dynamic time warping without a fixed
//   start). The distance is written as a share of the example's own size: 0 = the same movement, 1 = as different as standing still. A name is given only under the action's limit. The limit comes from how well the examples agree
//   with each other and from how near plain walking and turning round (made up here, with this action's own hanging position) comes to them: an action that looks like walking on the devices worn gets no limit, so no name.
// LIMITS fixed by measurement on two real sessions, on purpose on the strict side: silence is better than a wrong name.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.CRC32;

final class ActionLearner {
    static final class Taught { boolean ok; int kept; String text = ""; }
    static final class Guess { String name; int sure; long fromMs, toMs; int count; String text = ""; }
    static final class Action { String name; int examples; String wear; long lastMs; String quality; }

    static final String LET = "ABCH"; static final int CH = 21, STEP = 100; static final int[] OFF = { 0, 6, 12, 18, 21 };
    static final int MAX_ACTIONS = 24, MAX_EX = 12, MAX_NOT = 8, MAX_ROWS = 200, RING = 18000, LEAST = 4, HOLE = 15;
    static final double LO = 0.30, HI = 0.40, LO0 = 0.12, HI0 = 0.22, TELL0 = 0.7, AGREE = 2.5, WALK = 0.55, TELL = 0.45, SMALL = 0.02, STAY = 0.02, LATE = 5, SHORT = 0.6, LONG = 1.7;
    private static final String[] NAME = { "left wrist", "right wrist", "left ankle", "chest belt" };

    // ------------------------------------------------------------------ what comes in
    /** One device's samples on the phone clock of the movement (seconds): v = acceleration x y z (g), rate x y z (dps / 150). */
    private static final class Dev {
        final int n; final double[] t; final float[][] v; int head, size; double last = Double.NaN, stamp = Double.NaN; final BodyPose.Clock clock = new BodyPose.Clock();
        Dev(int cap) { n = cap; t = new double[cap]; v = new float[cap][6]; }
        void clear() { head = size = 0; last = stamp = Double.NaN; clock.clear(); }
        void put(double x, double a, double b, double c, double d, double e, double f) { if (x <= last) return; t[head] = x; float[] r = v[head]; r[0] = (float) a; r[1] = (float) b; r[2] = (float) c; r[3] = (float) d; r[4] = (float) e; r[5] = (float) f; head = (head + 1) % n; if (size < n) size++; last = x; }
        /** The row around second x: gravity over 0.4 s, turn rate over 0.2 s; false = nothing there. */
        boolean row(double x, int ch, short[] out, int o) {
            double[] s = new double[6]; int na = 0, ng = 0; for (int i = 1; i <= size; i++) { int j = (head - i + n) % n; double d = t[j] - x; if (d < -0.21) break; if (d > 0.21) continue; na++; for (int c = 0; c < 3; c++) s[c] += v[j][c]; if (Math.abs(d) <= 0.105) { ng++; for (int c = 3; c < 6; c++) s[c] += v[j][c]; } }
            if (na == 0 || (ch > 3 && ng == 0)) return false; for (int c = 0; c < ch; c++) out[o + c] = (short) Math.max(-32000, Math.min(32000, Math.round(1000 * s[c] / (c < 3 ? na : ng)))); return true;
        }
    }
    private final Dev[] dev = { new Dev(1600), new Dev(1600), new Dev(1600), new Dev(400) };
    private int worn = 15, live; private double now = Double.NaN; private long next;      // next = the row to make, in steps of 100 ms
    private final short[][] ring = new short[RING][]; private final byte[] has = new byte[RING]; private long first = -1;      // rows first .. next-1 (at most RING) are kept; has = devices with data
    private final int[] gone = new int[4], back = new int[4];

    /** START: which devices he wears. Forgets the counts and the stream, not what was learned. */
    synchronized void wear(String letters) {
        int w = mask(letters); worn = w == 0 ? 15 : w; live = worn; for (Dev d : dev) d.clear(); now = Double.NaN; next = 0; first = -1; Arrays.fill(ring, null); Arrays.fill(gone, 0); Arrays.fill(back, 0); reps.clear(); teaching = null; named.clear(); wait.clear(); last = null; counts.clear(); arm();
    }
    static int mask(String s) { int m = 0; if (s != null) for (int i = 0; i < 4; i++) if (s.indexOf(LET.charAt(i)) >= 0) m |= 1 << i; return m; }
    static String letters(int m) { StringBuilder b = new StringBuilder(); for (int i = 0; i < 4; i++) if ((m >> i & 1) != 0) b.append(LET.charAt(i)); return b.toString(); }

    synchronized void strap(String letter, byte[] r21, long rxMs) {
        int i = letter == null || letter.length() != 1 ? -1 : "ABC".indexOf(letter); if (i < 0 || (worn >> i & 1) == 0) return; BodyPose.Frame f = BodyPose.parse(r21); if (f == null) return; Dev d = dev[i];
        double rx = rxMs / 1000.0; if (d.stamp == d.stamp && (f.stamp < d.stamp - 5 || Math.abs(d.clock.offset() - (rx - f.stamp)) > 20)) d.clear(); if (d.stamp == d.stamp && f.stamp <= d.stamp) return;      // the strap's clock was set anew; an old frame
        d.stamp = f.stamp; d.clock.add(rx, f.stamp); double o = d.clock.offset(); boolean fresh = false;
        for (int k = 0; k < f.n; k++) if (f.gOk[k]) { d.put(f.t[k] + o, f.a[k][0], f.a[k][1], f.a[k][2], f.g[k][0] / 150, f.g[k][1] / 150, f.g[k][2] / 150); fresh = true; }
        if (fresh) pump(rx);
    }
    synchronized void chest(byte[] acc, long tns, long rxMs) {
        if ((worn & 8) == 0) return; H10Acc.Frame f = H10Acc.parse(acc); if (f == null || f.why != H10Acc.OK || f.n <= 0) return; Dev d = dev[3]; double rx = rxMs / 1000.0, st = f.tsNs / 1e9;
        if (d.stamp == d.stamp && (st < d.stamp - 5 || Math.abs(d.clock.offset() - (rx - st)) > 20)) d.clear(); if (d.stamp == d.stamp && st <= d.stamp) return; d.stamp = st; d.clock.add(rx, st); double e = st + d.clock.offset();
        for (int k = 0; k < f.n; k++) d.put(e - (f.n - 1 - k) / 25.0, f.x[k] / 1000.0, f.y[k] / 1000.0, f.z[k] / 1000.0, 0, 0, 0); pump(rx);
    }

    /** Makes every row that is complete. A device that is late is waited for up to 5 s (the belt's packets can come 3 s late); one lost packet (1.5 s) is bridged; after 3 s without data the others go on without it. */
    private void pump(double t) {
        now = now == now ? Math.max(now, t) : t; double low = Double.MAX_VALUE, any = -1; for (int i = 0; i < 4; i++) if ((worn >> i & 1) != 0) { double l = dev[i].size == 0 ? -1 : dev[i].last; any = Math.max(any, l); if (l > t - LATE || dev[i].size == 0) low = Math.min(low, l); } if (any < 0) return;
        long to = (long) Math.floor((Math.min(any, Math.max(low, now - LATE)) - 0.21) * 1000 / STEP); if (first < 0 || to - next > 600) { first = next = to; reset(); }
        for (; next <= to; next++) {
            int at = (int) (next % RING); short[] r = ring[at] == null ? new short[CH] : ring[at], p = next > first ? ring[(int) ((next - 1) % RING)] : null; int h = 0;
            for (int i = 0; i < 4; i++) { if ((worn >> i & 1) == 0) continue; int c = OFF[i + 1] - OFF[i]; if (dev[i].row(next * STEP / 1000.0, c, r, OFF[i])) { h |= 1 << i; gone[i] = 0; back[i]++; } else { back[i] = 0; if (++gone[i] <= HOLE && p != null && (has[(int) ((next - 1) % RING)] >> i & 1) != 0) { System.arraycopy(p, OFF[i], r, OFF[i], c); h |= 1 << i; } else Arrays.fill(r, OFF[i], OFF[i + 1], (short) 0); } }
            ring[at] = r; has[at] = (byte) h; if (next - first >= RING) first = next - RING + 1;
            int l = live; for (int i = 0; i < 4; i++) if ((worn >> i & 1) != 0) { if (gone[i] > 30) l &= ~(1 << i); else if (back[i] > 10) l |= 1 << i; } if (l != live) { live = l; arm(); }
            match(next, r, h);
        }
    }

    // ------------------------------------------------------------------ what was learned
    private static final class Ex { int dev; long ms; short[][] v; }                    // rows of all channels; only dev's are filled
    private static final class Act { String name; long lastMs; final List<Ex> ex = new ArrayList<>(), not = new ArrayList<>(); final Map<Integer, Model> models = new HashMap<>(), pick = new HashMap<>(); }
    /** One action as the devices of 'dev' see it. limit 0 = it is never named. */
    private static final class Model { int dev; double z, limit, walk, loo; final List<Ex> ex = new ArrayList<>(); }
    private final List<Act> acts = new ArrayList<>();
    private Act act(String n) { for (Act a : acts) if (a.name.equalsIgnoreCase(n)) return a; return null; }
    private static String clean(String s) { if (s == null) return ""; StringBuilder b = new StringBuilder(); for (char c : s.trim().toCharArray()) if (c >= 32 && c != '"' && c != '\\' && c != 127) b.append(c); String r = b.toString().trim(); if (r.length() > 40) r = r.substring(0, Character.isHighSurrogate(r.charAt(39)) ? 39 : 40); return r; }

    private static int width(int dv) { int n = 0; for (int i = 0; i < 4; i++) if ((dv >> i & 1) != 0) n += OFF[i + 1] - OFF[i]; return n; }
    private static float[] take(short[] r, int dv) { float[] o = new float[width(dv)]; int k = 0; for (int i = 0; i < 4; i++) if ((dv >> i & 1) != 0) for (int c = OFF[i]; c < OFF[i + 1]; c++) o[k++] = r[c] / 1000f; return o; }
    private static float[][] take(short[][] v, int dv) { float[][] o = new float[v.length][]; for (int i = 0; i < o.length; i++) o[i] = take(v[i], dv); return o; }
    private static double size(float[][] p) { double s = 0; for (int c = 0; c < p[0].length; c++) { double m = 0; for (float[] r : p) m += r[c]; m /= p.length; for (float[] r : p) s += (r[c] - m) * (r[c] - m); } return s / p.length; }
    private static double median(double[] x) { double[] v = x.clone(); Arrays.sort(v); int n = v.length; return n == 0 ? Double.NaN : n % 2 == 1 ? v[n / 2] : (v[n / 2 - 1] + v[n / 2]) / 2; }

    /** The devices to judge this action by. First all that are worn and that at least LEAST examples have. When the action can not be told that way (one device sees something else each time) the smaller sets are tried, the largest first,
     *  and of the same size the one whose examples agree best against plain walking. So what was taught with one set works with another as far as those devices can tell it. */
    private static Model model(Act a, int have) {
        Model full = a.pick.get(have); if (full != null) return full; int most = 0, bn = 0;
        for (int m = 1; m < 16; m++) { if ((m & ~have) != 0) continue; int n = Math.min(LEAST, with(a, m)); if (n > bn || n == bn && n > 0 && Integer.bitCount(m) > Integer.bitCount(most)) { bn = n; most = m; } }
        full = only(a, most); if (full.limit <= 0 && bn >= LEAST) for (int c = Integer.bitCount(most); c > 0 && full.limit <= 0; c--) { Model b = null; for (int m = 1; m < 16; m++) if ((m & ~have) == 0 && Integer.bitCount(m) == c && with(a, m) >= LEAST) { Model q = only(a, m); if (q.limit > 0 && (b == null || q.loo / q.walk < b.loo / b.walk)) b = q; } if (b != null) full = b; }
        a.pick.put(have, full); return full;
    }
    private static int with(Act a, int m) { int n = 0; for (Ex e : a.ex) if ((e.dev & m) == m) n++; return n; }
    private static Model only(Act a, int dv) {
        Model m = a.models.get(dv); if (m != null) return m; m = new Model(); m.dev = dv; a.models.put(dv, m); if (dv == 0) return m;
        for (Ex e : a.ex) if ((e.dev & dv) == dv) m.ex.add(e); moved(m.ex, dv); int n = m.ex.size(); float[][][] p = new float[n][][]; double[] z = new double[n]; for (int i = 0; i < n; i++) { p[i] = take(m.ex.get(i).v, dv); z[i] = size(p[i]); } m.z = median(z); if (m.z < SMALL || n < 3) return m;
        m.loo = median(agree(p, m.z)); double[] w = new double[Math.min(3, n)]; for (int i = 0; i < w.length; i++) { int k = i * (n - 1) / Math.max(1, w.length - 1); w[i] = near(p[k], walk(p[k], dv), m.z); } m.walk = median(w);
        boolean arm = (dv & 3) != 0; double l = Math.min(Math.min(arm ? HI : HI0, Math.max(arm ? LO : LO0, AGREE * m.loo)), WALK * m.walk); m.limit = n < LEAST || m.walk < tell(dv) || l < m.loo ? 0 : l; return m;
    }
    /** Leaves out the examples in which these devices hardly moved while they moved in others (taught with the other hand, for instance): such an example is standing still, and standing still would then get the name. When they moved in too few, all stay. */
    private static void moved(List<Ex> l, int dv) {
        int n = l.size(); if (n < 3) return; double[] z = new double[n]; for (int i = 0; i < n; i++) z[i] = size(take(l.get(i).v, dv)); double[] v = z.clone(); Arrays.sort(v); double least = 0.15 * v[n - 3];
        if (v[n - 3] < SMALL) return; for (int i = n - 1; i >= 0; i--) if (z[i] < least) l.remove(i);
    }
    /** Without a wrist strap everything he does looks much more alike: stricter limits. */
    private static double tell(int dv) { return (dv & 3) != 0 ? TELL : TELL0; }
    /** For each example: how far it is from the two others most like it. */
    private static double[] agree(float[][][] p, double z) { int n = p.length; double[] r = new double[n]; for (int i = 0; i < n; i++) { double a = 9, b = 9; float[][] q = pad(p[i]); for (int j = 0; j < n; j++) if (j != i) { double d = near(p[j], q, z); if (d < a) { b = a; a = d; } else if (d < b) b = d; } r[i] = n > 2 ? (a + b) / 2 : a; } return r; }
    /** The example with its first and last position held for a second, so that a slightly different cut does not count. */
    private static float[][] pad(float[][] p) { float[][] q = new float[p.length + 20][]; for (int i = 0; i < q.length; i++) q[i] = p[Math.max(0, Math.min(p.length - 1, i - 10))]; for (int i = 0; i < q.length; i++) if (i < 10 || i >= p.length + 10) { q[i] = q[i].clone(); if (q[i].length % 6 == 0) for (int c = 0; c < q[i].length; c++) if (c % 6 > 2) q[i][c] = 0; } return q; }

    /** Made-up walking and turning round, 10 rows a second, as these devices would see it: arms and legs hang as at the start of the example, swing by 0, 15 or 30 degrees, the body turns by 0 to 360. */
    private static float[][] walk(float[][] p, int dv) {
        int w = width(dv); double[] g = new double[w]; for (int i = 0; i < 3 && i < p.length; i++) for (int c = 0; c < w; c++) g[c] += p[i][c]; List<float[]> out = new ArrayList<>();
        int[] deg = { 0, 90, -90, 180, -180, 270, -270, 360, -360 }; double[] len = { 1.5, 3, 5 };
        for (int s = 0; s < 3; s++) for (int d = 0; d < deg.length; d++) for (int q = 0; q < 3; q++) {
            if (deg[d] == 0 && q > 0) continue; double T = len[q], f = 0.8 + 0.05 * ((s + d + q) % 5), ph = 1.3 * (d + 2 * q), side = 0.5 * ((s + d + q) % 3 - 1); int n = (int) (10 * (T + 5)); double sum = 0; for (int i = 0; i < n; i++) sum += bell(i, n, T) * 0.1;
            for (int i = 0; i < n; i++) { float[] r = new float[w]; int k = 0; double y = Math.toRadians(deg[d]) * bell(i, n, T) / sum;
                for (int v = 0; v < 4; v++) { if ((dv >> v & 1) == 0) continue; double[] h = BodyPose.unit(new double[] { g[k], g[k + 1], g[k + 2] }); if (v == 3) { for (int c = 0; c < 3; c++) r[k + c] = (float) h[c]; k += 3; continue; }
                    double[] e = BodyPose.unit(BodyPose.cross(h, Math.abs(h[2]) < 0.9 ? new double[] { 0, 0, 1 } : new double[] { 0, 1, 0 })), e2 = BodyPose.cross(h, e), ax = new double[3]; for (int c = 0; c < 3; c++) ax[c] = Math.cos(side) * e[c] + Math.sin(side) * e2[c];
                    double am = Math.toRadians(15 * s) * (v == 1 ? -1 : 1), wt = 2 * Math.PI * f, th = am * Math.sin(wt * i / 10 + ph), rate = am * wt * Math.cos(wt * i / 10 + ph); double[] a = BodyPose.rot(BodyPose.axis(-th, ax[0], ax[1], ax[2]), h);
                    for (int c = 0; c < 3; c++) { r[k + c] = (float) a[c]; r[k + 3 + c] = (float) (Math.toDegrees(rate * ax[c] + y * a[c]) / 150); } k += 6; }
                out.add(r); } }
        return out.toArray(new float[0][]);
    }
    private static double bell(int i, int n, double T) { double x = (i - n / 2.0) / 10 / (T / 3); return Math.exp(-0.5 * x * x); }

    // ------------------------------------------------------------------ the comparison
    /** One example against the stream. After each row: r = distance per row of the best stretch that ends here (a share of the size z), b = where that stretch starts. */
    private static final class Dtw {
        final float[][] p; final double z, pen; double[] d, d2; long[] s, s2; int[] l, l2; double r = 9; long b;
        Dtw(float[][] p, double z) { this.p = p; this.z = z; pen = STAY * z; int m = p.length; d = new double[m]; d2 = new double[m]; s = new long[m]; s2 = new long[m]; l = new int[m]; l2 = new int[m]; reset(); }
        void reset() { Arrays.fill(d, 1e9); r = 9; }
        void row(float[] x, long t) {
            int m = p.length, w = x.length;
            for (int i = 0; i < m; i++) {
                double v = 0; long bs = t; int bl = 0; if (i > 0) { v = d[i] + pen; bs = s[i]; bl = l[i]; if (d[i - 1] < v) { v = d[i - 1]; bs = s[i - 1]; bl = l[i - 1]; } if (i > 1 && d[i - 2] + pen < v) { v = d[i - 2] + pen; bs = s[i - 2]; bl = l[i - 2]; } }
                if (v < 1e8) { float[] q = p[i]; double c = 0; for (int k = 0; k < w; k++) { double e = x[k] - q[k]; c += e * e; } v += c; } d2[i] = v; s2[i] = bs; l2[i] = bl + 1;
            }
            double[] a = d; d = d2; d2 = a; long[] c = s; s = s2; s2 = c; int[] e = l; l = l2; l2 = e; double g = t - s[m - 1] + 1; b = s[m - 1]; r = d[m - 1] < 1e8 && g >= SHORT * m && g <= LONG * m ? d[m - 1] / l[m - 1] / z : 9;
        }
    }
    private static double near(float[][] p, float[][] q, double z) { Dtw d = new Dtw(p, z); double m = 9; for (int i = 0; i < q.length; i++) { d.row(q[i], i); m = Math.min(m, d.r); } return m; }

    /** What is running now: every action that can be told with the devices that are live. */
    private static final class Run { Act a; Model m; Dtw[] ex, not; final double[] o = new double[17], v = new double[17]; final long[] b = new long[17]; }
    private final List<Run> runs = new ArrayList<>();
    private static final class Hit { Act a; long from, to; double ratio; int dev; Guess g; }
    private final List<Hit> wait = new ArrayList<>(), named = new ArrayList<>(); private final Map<String, Integer> counts = new HashMap<>(); private Hit last;

    private void arm() {
        said.clear(); runs.clear(); if (live != 0) for (Act a : acts) { Model m = model(a, live); if (m.limit <= 0) continue; Run r = new Run(); r.a = a; r.m = m; r.ex = new Dtw[m.ex.size()]; for (int i = 0; i < r.ex.length; i++) r.ex[i] = new Dtw(take(m.ex.get(i).v, m.dev), m.z);
            List<Dtw> n = new ArrayList<>(); for (Ex e : a.not) if ((e.dev & m.dev) == m.dev) n.add(new Dtw(take(e.v, m.dev), m.z)); r.not = n.toArray(new Dtw[0]); Arrays.fill(r.o, 9); runs.add(r); }
    }
    private void reset() { for (Run r : runs) { for (Dtw d : r.ex) d.reset(); for (Dtw d : r.not) d.reset(); Arrays.fill(r.o, 9); } }

    private void match(long t, short[] row, int have) {
        for (Run r : runs) {
            System.arraycopy(r.o, 1, r.o, 0, 16); System.arraycopy(r.v, 1, r.v, 0, 16); System.arraycopy(r.b, 1, r.b, 0, 16);
            if ((have & r.m.dev) != r.m.dev) { for (Dtw d : r.ex) d.reset(); for (Dtw d : r.not) d.reset(); r.o[16] = 9; }
            else { float[] x = take(row, r.m.dev); double a = 9, b = 9, n = 9; long s = t; for (Dtw d : r.ex) { d.row(x, t); if (d.r < a) { b = a; a = d.r; s = d.b; } else if (d.r < b) b = d.r; } for (Dtw d : r.not) { d.row(x, t); n = Math.min(n, d.r); } r.o[16] = (a + b) / 2; r.v[16] = n; r.b[16] = s; }
            double c = r.o[8]; if (!(c < r.m.limit)) continue; boolean low = true; for (int i = 0; i < 17; i++) if (r.o[i] < c || (i < 8 && r.o[i] == c)) low = false; if (!low) continue;
            double no = 9; for (int i = 5; i < 12; i++) no = Math.min(no, r.v[i]); if (no <= c) continue;      // he said 'no' to something at least as like this
            Hit h = new Hit(); h.a = r.a; h.from = r.b[8]; h.to = t - 8; h.ratio = c / r.m.limit; h.dev = r.m.dev; wait.add(h);
        }
        // the best of those that lie over each other gets the name, 1.6 s after its end
        for (int i = 0; i < wait.size(); i++) { Hit h = wait.get(i); if (t < h.to + 16) continue; boolean best = true; for (Hit o : wait) if (o != h && over(o, h) && (o.ratio < h.ratio || o.ratio == h.ratio && o.to < h.to)) best = false; for (int k = named.size() - 1; k >= 0 && k >= named.size() - 5 && best; k--) if (over(named.get(k), h)) best = false; wait.remove(i--); if (best) name(h); }
    }
    private static boolean over(Hit a, Hit b) { long c = Math.min(a.to, b.to) - Math.max(a.from, b.from); return c > 0.3 * Math.min(a.to - a.from, b.to - b.from); }
    private void name(Hit h) {
        Integer n = counts.get(h.a.name); n = n == null ? 1 : n + 1; counts.put(h.a.name, n); h.a.lastMs = h.to * STEP; Guess g = new Guess(); g.name = h.a.name; g.sure = (int) Math.round(100 - 40 * h.ratio * h.ratio); g.fromMs = h.from * STEP; g.toMs = h.to * STEP; g.count = n; g.text = cap(g.name) + ", " + nth(n) + " time"; h.g = g; named.add(h); if (named.size() > 60) named.remove(0); last = h;
    }
    static String nth(int n) { String[] w = { "first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth" }; if (n >= 1 && n <= 10) return w[n - 1]; int t = n % 100, d = n % 10; return n + (t > 10 && t < 14 ? "th" : d == 1 ? "st" : d == 2 ? "nd" : d == 3 ? "rd" : "th"); }
    private static String cap(String s) { return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Locale.UK) + s.substring(1); }

    /** The last action named, for 10 s after it was named; otherwise "not known". A new one has a new fromMs. */
    synchronized Guess guess(long nowMs) {
        if (now == now) pump(Math.max(now, Math.min(nowMs / 1000.0, now + 5))); Guess g = new Guess(); if (last != null && nowMs - last.g.toMs <= 14000 && nowMs >= last.g.fromMs) { Guess l = last.g; g.name = l.name; g.sure = l.sure; g.fromMs = l.fromMs; g.toMs = l.toMs; g.count = l.count; g.text = l.text; } return g;
    }

    // ------------------------------------------------------------------ teaching
    private String teaching; private final List<long[]> reps = new ArrayList<>();
    synchronized void teachStart(String name) { teaching = clean(name); reps.clear(); }
    /** One example: from the beep to the end of its time. */
    synchronized void rep(long goMs, long endMs) { if (teaching != null && endMs > goMs && reps.size() < 20) reps.add(new long[] { goMs, Math.min(endMs, goMs + 30000) }); }

    /** The moving part of the rows between two moments, or null: why[0] = 0 device missing, 1 nothing moved. */
    private Ex cut(long from, long to, int dv, int[] why) {
        long a = Math.max(first, from / STEP - 3), b = Math.min(next - 1, to / STEP + 5); why[0] = 0; if (first < 0 || b - a < 5 || from / STEP < first || next - 1 < to / STEP - 5) return null; int miss = 0; for (long i = a; i <= b; i++) if ((has[(int) (i % RING)] & dv) != dv) miss++; if (miss > 0.1 * (b - a + 1)) return null;
        long s = -1, e = -1; for (long i = a + 2; i <= b; i++) { short[] r = ring[(int) (i % RING)], p = ring[(int) (Math.max(a, i - 5) % RING)]; boolean on = false; for (int d = 0; d < 4 && !on; d++) { if ((dv >> d & 1) == 0) continue; double g = 0, m = 0; for (int c = OFF[d]; c < OFF[d] + 3; c++) g += (r[c] - p[c]) * (double) (r[c] - p[c]); if (d < 3) for (int c = OFF[d] + 3; c < OFF[d + 1]; c++) m += r[c] * (double) r[c]; on = Math.sqrt(g) > 80 || Math.sqrt(m) > 150; } if (on) { if (s < 0) s = i; e = i; } }
        why[0] = 1; if (s < 0 || e - s < 3) return null; s = Math.max(a, s - 2); e = Math.min(b, Math.min(e + 2, s + MAX_ROWS - 1)); Ex x = new Ex(); x.dev = dv; x.ms = s * STEP; x.v = new short[(int) (e - s + 1)][CH];
        for (int i = 0; i < x.v.length; i++) { short[] r = ring[(int) ((s + i) % RING)]; for (int d = 0; d < 4; d++) if ((dv >> d & 1) != 0) System.arraycopy(r, OFF[d], x.v[i], OFF[d], OFF[d + 1] - OFF[d]); } return x;
    }

    /** Call it when the last example's pictures are in (about 4 s after its end). Says what was kept and whether the action can be told with what is worn. Examples of an action that can not be told now are kept for the day more is worn. */
    synchronized Taught teachEnd() {
        Taught t = new Taught(); String nm = teaching; teaching = null; List<long[]> rs = new ArrayList<>(reps); reps.clear(); if (nm == null) { t.text = "Nothing was being taught."; return t; } if (nm.isEmpty()) { t.text = "It needs a name."; return t; }
        if (now == now) pump(now); int dv = live & worn, missing = 0, still = 0; List<Ex> in = new ArrayList<>(); int[] why = new int[1]; for (long[] r : rs) { Ex x = dv == 0 ? null : cut(r[0], r[1], dv, why); if (x != null) in.add(x); else if (why[0] == 1) still++; else missing++; }
        int n = rs.size(); String who = names(dv); if (n == 0) { t.text = "No examples were made."; return t; }
        if (in.size() < 3) { t.text = missing >= still ? "Not learned: data was missing in " + (missing == n ? "all" : "most") + " of the examples." : "Not learned: " + (Integer.bitCount(dv) == 1 ? "the " + who + " does not move in this." : "nothing worn moves in this.") + hint(dv); return t; }
        // the odd ones: against each other and against what is already known of it
        Act old = act(nm); List<Ex> pool = new ArrayList<>(in); if (old != null) for (Ex e : old.ex) if ((e.dev & dv) == dv) pool.add(e); float[][][] p = new float[pool.size()][][]; double[] z = new double[p.length]; for (int i = 0; i < p.length; i++) { p[i] = take(pool.get(i).v, dv); z[i] = size(p[i]); }
        double mz = Math.max(1e-4, median(z)), md; double[] g = agree(p, mz); md = median(g); int odd = 0; List<Ex> bad = new ArrayList<>(); for (int k = 0; k < in.size() * 3 / 10; k++) { int w = -1; for (int i = 0; i < in.size(); i++) if (!bad.contains(in.get(i)) && g[i] > Math.max(0.35, 2.5 * md) && (w < 0 || g[i] > g[w])) w = i; if (w < 0) break; bad.add(in.get(w)); } in.removeAll(bad); odd = bad.size();
        if (old == null) { if (acts.size() >= MAX_ACTIONS) { t.text = "It already knows " + MAX_ACTIONS + " actions: forget one first."; return t; } old = new Act(); old.name = nm; acts.add(old); } for (Ex e : in) add(old, e); old.lastMs = in.get(in.size() - 1).ms;
        t.kept = in.size(); Model m = model(old, dv); arm(); StringBuilder b = new StringBuilder("Kept " + t.kept + " of " + n + "."); if (odd > 0) b.append(odd == 1 ? " One was different from the rest." : " " + odd + " were different from the rest."); if (missing > 0) b.append(" Data was missing in " + missing + "."); if (still > 0) b.append(" Nothing moved in " + still + ".");
        String q = quality(old, dv); t.ok = q.equals("clear"); if (q.equals("clear")) b.append(" Clear."); else if (q.startsWith("needs")) b.append(" It needs more examples."); else if (q.startsWith("too like")) b.append(" But it looks ").append(q).append(": one of them may be named for the other.");
        else if (m.z < SMALL) b.append(" But the " + who + (Integer.bitCount(dv) > 1 ? " hardly move" : " hardly moves") + " in this, so it can not be told." + hint(dv)); else if (m.walk < tell(m.dev)) b.append(" But with the " + who + " alone it looks like walking or turning round, so it will not be named." + hint(dv)); else b.append(" But the examples differ too much from each other. Do it the same way each time and teach it again.");
        t.text = b.toString(); return t;
    }
    private static String names(int dv) { StringBuilder b = new StringBuilder(); int n = Integer.bitCount(dv), k = 0; for (int i = 0; i < 4; i++) if ((dv >> i & 1) != 0) b.append(k++ == 0 ? "" : k == n ? " and " : ", ").append(NAME[i]); return b.toString(); }
    private static String hint(int dv) { return (dv & 3) == 1 ? " Use your left hand, or put B on the right wrist." : (dv & 3) == 2 ? " Use your right hand, or put A on the left wrist." : (dv & 3) == 0 ? " A strap on the wrist that does it would help." : ""; }

    private static void add(Act a, Ex e) {
        a.ex.add(e); a.models.clear(); a.pick.clear(); while (a.ex.size() > MAX_EX) {      // of the two most alike the one with fewer devices goes, else the older one
            int dv = 15; for (Ex x : a.ex) dv &= x.dev; int out = 0; if (dv != 0) { double z = 0; float[][][] p = new float[a.ex.size()][][]; for (int i = 0; i < p.length; i++) { p[i] = take(a.ex.get(i).v, dv); z += size(p[i]) / p.length; } z = Math.max(z, 1e-4); double m = 99; for (int i = 0; i < p.length - 1; i++) for (int j = i + 1; j < p.length; j++) { double d = near(p[i], pad(p[j]), z); if (d < m) { m = d; out = Integer.bitCount(a.ex.get(j).dev) < Integer.bitCount(a.ex.get(i).dev) ? j : i; } } } a.ex.remove(out); }
    }

    /** Which other action this one could be taken for, or null: at least 3 in 10 of its examples lie under the other one's limit and nearer to it than twice their own distance, or the other way round. */
    private String like(Act a, int have) {
        Model m = model(a, have); for (Act o : acts) { if (o == a) continue; Model q = model(o, have); int dv = m.dev & q.dev; if (dv == 0 || q.limit <= 0 || m.limit <= 0) continue; if (mix(m, q, dv) || mix(q, m, dv)) return o.name; } return null;
    }
    private static boolean mix(Model m, Model q, int dv) {
        float[][][] own = new float[m.ex.size()][][], oth = new float[q.ex.size()][][]; double z = 0, zo = 0; for (int i = 0; i < own.length; i++) { own[i] = take(m.ex.get(i).v, dv); z += size(own[i]) / own.length; } for (int i = 0; i < oth.length; i++) { oth[i] = take(q.ex.get(i).v, dv); zo += size(oth[i]) / oth.length; } if (z < 1e-4 || zo < 1e-4) return false;
        double[] g = agree(own, z); int c = 0; for (int i = 0; i < own.length; i++) { double a = 9, b = 9; float[][] w = pad(own[i]); for (float[][] o : oth) { double d = near(o, w, zo); if (d < a) { b = a; a = d; } else if (d < b) b = d; } double d = (a + b) / 2; if (d < q.limit && d < 2 * g[i]) c++; } return c >= 0.3 * own.length;
    }
    private final Map<String, String> said = new HashMap<>();      // worked out once for each action and set, until something is learned
    private String quality(Act a, int have) { String k = have + a.name, q = said.get(k); if (q == null) said.put(k, q = judge(a, have)); return q; }
    private String judge(Act a, int have) {
        Model m = model(a, have); if (m.ex.size() < LEAST) return "needs more examples"; if (m.limit <= 0) { int add = 0; for (int k = 1; k < 3 && add == 0; k++) for (int x = 1; x < 16 && add == 0; x++) if ((x & have) == 0 && Integer.bitCount(x) == k && model(a, have | x).limit > 0) add = x; String w = letters(have).replaceAll("(?<=.)(?=.)", " + ").replace("H", "the belt"); int seen = 0; for (Ex e : a.ex) seen |= e.dev; int fresh = have & ~seen & 3; if (add == 0 && fresh != 0) return "teach it again with " + letters(fresh).replaceAll("(?<=.)(?=.)", " + ") + " on"; return add != 0 ? "not with " + w + ", needs " + letters(add).replaceAll("(?<=.)(?=.)", " + ").replace("H", "the belt") : m.z < SMALL || m.walk < tell(m.dev) ? "not with " + w : "examples differ too much"; } String l = like(a, have); return l != null ? "too like " + l : m.ex.size() < 5 ? "needs more examples" : "clear";
    }
    /** wear = the devices of its examples. The quality is for the devices that are live now: 'clear', 'needs more examples', 'too like the door', 'not with A + C, needs B', 'not with A', 'teach it again with B on', 'examples differ too much'. */
    synchronized List<Action> actions() { List<Action> l = new ArrayList<>(); for (Act a : acts) { Action x = new Action(); x.name = a.name; x.examples = a.ex.size(); int d = 0; for (Ex e : a.ex) d |= e.dev; x.wear = letters(d); x.lastMs = a.lastMs; x.quality = quality(a, live == 0 ? worn : live); l.add(x); } return l; }
    /** Renaming onto a name that is there already joins the two. */
    synchronized void rename(String from, String to) { Act a = act(clean(from)); String n = clean(to); if (a == null || n.isEmpty()) return; Act b = act(n); Integer c = counts.remove(a.name); if (b != null && b != a) { for (Ex e : a.ex) add(b, e); acts.remove(a); b.lastMs = Math.max(a.lastMs, b.lastMs); for (Hit h : named) if (h.a == a) h.a = b; } else { a.name = n; b = a; } if (c != null) { Integer k = counts.get(b.name); counts.put(b.name, k == null ? c : k + c); } for (Hit h : named) if (h.a == b) h.g.name = b.name; wait.clear(); arm(); }
    synchronized void forget(String n) { Act a = act(clean(n)); if (a == null) return; acts.remove(a); counts.remove(a.name); for (int i = named.size() - 1; i >= 0; i--) if (named.get(i).a == a) named.remove(i); if (last != null && last.a == a) last = null; wait.clear(); arm(); }

    // ------------------------------------------------------------------ 'Right' and 'No'
    /** atMs = any moment of the action, or up to 20 s after it. Right = its own name: the example is added. Another name: it becomes an example of that. null = none of these: only things this like it lose the name. */
    synchronized void correct(long atMs, String name) {
        Hit h = null; for (int i = named.size() - 1; i >= 0 && h == null; i--) { Hit x = named.get(i); if (atMs >= x.from * STEP - 1000 && atMs <= x.to * STEP + 20000) h = x; } String n = name == null ? null : clean(name); if (n != null && n.isEmpty()) return; int dv = live & worn; if (dv == 0) return; Ex e = null; int[] why = new int[1];
        if (h != null) e = cut(h.from * STEP + 200, h.to * STEP - 300, dv, why); else { long b = Math.min(next - 1, atMs / STEP + 5), a = b; if (first < 0) return; int quiet = 0; boolean on = false; for (long i = b; i > Math.max(first + 5, b - 150); i--) { boolean m = moves(i, dv); if (m) { if (!on) b = i; on = true; a = i; quiet = 0; } else if (on && ++quiet > 10) break; } if (on) e = cut(a * STEP, b * STEP, dv, why); }
        if (e == null) return; boolean same = h != null && n != null && h.a.name.equalsIgnoreCase(n);
        if (h != null && !same) { Integer c = counts.get(h.a.name); if (c != null) { if (c <= 1) counts.remove(h.a.name); else counts.put(h.a.name, c - 1); } named.remove(h); if (last == h) last = null; no(h.a, e, h.dev); }
        if (n != null) { Act a = act(n); if (a == null) { if (acts.size() >= MAX_ACTIONS) return; a = new Act(); a.name = n; acts.add(a); } boolean fits = true; if (a.ex.size() >= LEAST) { Model m = model(a, dv); int v = m.dev & e.dev; if (v == m.dev && m.z >= SMALL) { double d = 9; float[][] w = pad(take(e.v, v)); for (Ex x : m.ex) d = Math.min(d, near(take(x.v, v), w, m.z)); fits = d < 1; } } if (fits) { add(a, e); a.lastMs = e.ms; if (!same) { Integer c = counts.get(a.name); counts.put(a.name, c == null ? 1 : c + 1); } } }      // something wholly unlike the action does not become an example of it
        arm();
    }
    /** A mark from memory: the action was somewhere within atMs plus or minus tolMs (the last half hour is kept). The best matching moment there is looked for and used only when it is clear: under 1.5 times the limit for naming, and
     *  any other moment there is either a sure one too or clearly less like it. With null: the one name given in that time is taken back, if there is exactly one. False = not used, nothing changed. */
    synchronized boolean correct(long atMs, String name, long tolMs) {
        if (tolMs <= 1000) { int n = size(); correct(atMs, name); return size() != n; } if (now == now) pump(now); long lo = (atMs - tolMs) / STEP, hi = (atMs + tolMs) / STEP;
        if (name == null) { Hit h = null; for (Hit x : named) if (x.to >= lo && x.from <= hi) { if (h != null) return false; h = x; } if (h == null) return false; correct(h.to * STEP, null); return true; }
        Act a = act(clean(name)); int dv = live & worn; if (a == null || first < 0 || dv == 0) return false; Model m = model(a, dv); if (m.limit <= 0) return false;
        long s0 = Math.max(first, lo - MAX_ROWS), e0 = Math.min(next - 1, hi + MAX_ROWS); int n = (int) (e0 - s0 + 1); if (n < 20) return false; double[] o = new double[n]; long[] st = new long[n]; Dtw[] d = new Dtw[m.ex.size()]; for (int i = 0; i < d.length; i++) d[i] = new Dtw(take(m.ex.get(i).v, m.dev), m.z);
        for (int i = 0; i < n; i++) { int at = (int) ((s0 + i) % RING); o[i] = 9; if ((has[at] & m.dev) != m.dev) { for (Dtw x : d) x.reset(); continue; } float[] r = take(ring[at], m.dev); double p = 9, q = 9; for (Dtw x : d) { x.row(r, s0 + i); if (x.r < p) { q = p; p = x.r; st[i] = x.b; } else if (x.r < q) q = x.r; } o[i] = (p + q) / 2; if (st[i] > hi || s0 + i < lo) o[i] = 9; }
        int b = 0; for (int i = 1; i < n; i++) if (o[i] < o[b]) b = i; if (o[b] >= 1.5 * m.limit) return false; double second = 9; for (int i = 0; i < n; i++) { long c = Math.min(s0 + i, s0 + b) - Math.max(st[i], st[b]); if (o[i] < 9 && c < 0.3 * Math.min(s0 + i - st[i], s0 + b - st[b])) second = Math.min(second, o[i]); }
        if (o[b] >= m.limit && second < 1.4 * o[b]) return false; Hit h = null; for (Hit x : named) { Hit y = new Hit(); y.from = st[b]; y.to = s0 + b; if (over(x, y)) h = x; } if (h != null) { foundMs = (h.from + h.to) / 2 * STEP; correct(foundMs, a.name); return true; }
        int[] why = new int[1]; Ex e = cut(st[b] * STEP + 200, (s0 + b) * STEP - 300, dv, why); if (e == null) return false; add(a, e); a.lastMs = Math.max(a.lastMs, e.ms); Integer c = counts.get(a.name); counts.put(a.name, c == null ? 1 : c + 1); foundMs = (st[b] + s0 + b) / 2 * STEP; arm(); return true;
    }
    /** The middle of the moment the last loose mark was used for. */
    long foundMs;
    private int size() { int n = 0; for (Act a : acts) n += a.ex.size() * 100 + a.not.size() + (int) (a.lastMs % 97); return n; }
    /** A 'no' is a small island: it takes the name only from what is at least as like it as like the examples. One that would take it from more than 3 in 10 of his own examples is not kept. */
    private static void no(Act a, Ex e, int dv) {
        Model m = model(a, dv); if (m.ex.isEmpty() || m.z < SMALL || (e.dev & m.dev) != m.dev) return; float[][] w = take(e.v, m.dev); float[][][] p = new float[m.ex.size()][][]; for (int i = 0; i < p.length; i++) p[i] = take(m.ex.get(i).v, m.dev); double[] g = agree(p, m.z); int c = 0; for (int i = 0; i < p.length; i++) if (near(w, pad(p[i]), m.z) <= g[i]) c++;
        if (c > 0.3 * p.length) return; a.not.add(e); if (a.not.size() > MAX_NOT) a.not.remove(0);
    }
    private boolean moves(long i, int dv) { short[] r = ring[(int) (i % RING)], p = ring[(int) ((i - 5) % RING)]; for (int d = 0; d < 4; d++) { if ((dv >> d & 1) == 0) continue; double g = 0, m = 0; for (int c = OFF[d]; c < OFF[d] + 3; c++) g += (r[c] - p[c]) * (double) (r[c] - p[c]); if (d < 3) for (int c = OFF[d] + 3; c < OFF[d + 1]; c++) m += r[c] * (double) r[c]; if (Math.sqrt(g) > 80 || Math.sqrt(m) > 150) return true; } return false; }

    // ------------------------------------------------------------------ kept as text
    /** Exact: load(save()) gives the same names for the same movement. */
    synchronized String save() {
        StringBuilder b = new StringBuilder("{\"v\":1,\"what\":\"actions learned by the 3D body\",\"actions\":["); for (int i = 0; i < acts.size(); i++) { Act a = acts.get(i); b.append(i > 0 ? ",\n" : "\n").append("{\"name\":\"").append(a.name).append("\",\"last_ms\":").append(a.lastMs).append(",\"examples\":["); put(b, a.ex); b.append("],\"not\":["); put(b, a.not); b.append("]}"); }
        b.append("\n],\"crc\":").append(crc(b.toString())).append("}"); return b.toString();
    }
    private static void put(StringBuilder b, List<Ex> l) { for (int i = 0; i < l.size(); i++) { Ex e = l.get(i); int w = width(e.dev); byte[] o = new byte[2 * w * e.v.length]; int k = 0; for (short[] r : e.v) for (int d = 0; d < 4; d++) if ((e.dev >> d & 1) != 0) for (int c = OFF[d]; c < OFF[d + 1]; c++) { o[k++] = (byte) r[c]; o[k++] = (byte) (r[c] >> 8); } b.append(i > 0 ? "," : "").append("{\"wear\":\"").append(letters(e.dev)).append("\",\"ms\":").append(e.ms).append(",\"rows\":\"").append(Base64.getEncoder().encodeToString(o)).append("\"}"); } }
    private static long crc(String s) { CRC32 c = new CRC32(); c.update(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)); return c.getValue(); }

    /** How many actions were read; -1 = the text is not whole or not of this kind, and nothing was changed. "" = none (0). */
    synchronized int load(String text) {
        if (text == null) return -1; String s = text.trim(); if (s.isEmpty()) { acts.clear(); renew(); return 0; } if (s.length() > 12_000_000) return -1;
        try {
            int z = s.lastIndexOf(",\"crc\":"); String body = z < 0 ? null : s.substring(0, z + 7); if (body == null || !s.endsWith("}") || Long.parseLong(s.substring(z + 7, s.length() - 1)) != crc(body)) return -1; In in = new In(s); in.lit("{\"v\":1,\"what\":\"actions learned by the 3D body\",\"actions\":["); List<Act> l = new ArrayList<>(); if (!in.is("\n]")) do { in.lit("\n{\"name\":\""); Act a = new Act(); a.name = in.to('"'); if (!a.name.equals(clean(a.name)) || a.name.isEmpty()) return -1; for (Act o : l) if (o.name.equalsIgnoreCase(a.name)) return -1; in.lit(",\"last_ms\":"); a.lastMs = Long.parseLong(in.to(',')); in.lit("\"examples\":["); get(in, a.ex, MAX_EX); in.lit(",\"not\":["); get(in, a.not, MAX_NOT); in.lit("}"); l.add(a); } while (in.is(",")); if (!in.is("\n],\"crc\":") && !in.is(",\"crc\":") || l.size() > MAX_ACTIONS) return -1;
            acts.clear(); acts.addAll(l); renew(); return l.size();
        } catch (RuntimeException e) { return -1; }
    }
    private void renew() { named.clear(); wait.clear(); last = null; counts.clear(); arm(); }
    private static void get(In in, List<Ex> l, int most) {
        if (in.is("]")) return; do { in.lit("{\"wear\":\""); Ex e = new Ex(); String w = in.to('"'); e.dev = mask(w); if (e.dev == 0 || !letters(e.dev).equals(w)) throw new IllegalArgumentException(); in.lit(",\"ms\":"); e.ms = Long.parseLong(in.to(',')); in.lit("\"rows\":\""); byte[] o = Base64.getDecoder().decode(in.to('"')); in.lit("}"); int n = width(e.dev) * 2, m = o.length / n; if (m < 4 || m > MAX_ROWS || o.length != m * n) throw new IllegalArgumentException();
            e.v = new short[m][CH]; int k = 0; for (short[] r : e.v) for (int d = 0; d < 4; d++) if ((e.dev >> d & 1) != 0) for (int c = OFF[d]; c < OFF[d + 1]; c++) { r[c] = (short) (o[k] & 255 | o[k + 1] << 8); k += 2; } l.add(e); } while (in.is(",")); in.lit("]"); if (l.size() > most) throw new IllegalArgumentException();
    }
    private static final class In { final String s; int i; In(String s) { this.s = s; } boolean is(String x) { if (!s.startsWith(x, i)) return false; i += x.length(); return true; } void lit(String x) { if (!is(x)) throw new IllegalArgumentException(); } String to(char c) { int e = s.indexOf(c, i); if (e < 0) throw new IllegalArgumentException(); String r = s.substring(i, e); i = e + 1; return r; } }
}
