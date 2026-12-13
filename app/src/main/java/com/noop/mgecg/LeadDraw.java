package com.noop.mgecg;

import java.util.ArrayList;
import java.util.List;

// FILE VERSION 0.136.0 (13 Dec 2026, placement decided): the Bridge pictures show the drawn-in bridge: the left upper arm drawn in on a cloth (elbow on the lower ribs) with A on it at nipple level, the left
//   fingertips on C taped on top of the left thigh, the right elbow on a towel with the hand at B and A, B at its site (V3 for the evening), and the H10 module turned to the BACK (dashed: hidden; its belt line
//   dashed too) in both pictures.
// FILE VERSION 0.136.0 (12 Dec 2026, part L): the Bridge runs LBV1 .. LBV6 (LeadPlace.SUPINE): body() draws the bed seen from above with a pillow and the figure on its back, legs straight, the left arm at the
//   side on a folded towel with its fingertip at C's clasp, the right forearm across the chest, A on the left mid-biceps, B at its chest site (V4 .. V6 just above the belt), C at the outer left mid-thigh (its pod
//   under the thigh), the H10 belt line just under the nipples and its module mark at the front edge of the left armpit; clasp() the left upper arm, the left thigh and the chest with B's pod, the belt and the
//   module, R marks on A (thumb) and B (index), the L mark on C. Every older run's steps are unchanged (the new branches run only for SUPINE).
// FILE VERSION 0.123.0 (REV123 review, 8 Dec 2026): the forearms-crossed runs (L3, L8) draw the cloth between the forearms when their text names it, in both pictures.
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): NEW. The two pictures of a lead run on the Lead runs page, as a list of drawing steps (paths, rounded boxes, circles, words, hatched cloth) in dp:
//  body()   a seated body map: the posture of the run (left ankle on the right knee, forearms crossed on a table, arms folded, legs crossed at the ankles, chest held, sitting with a toe wire)
//           with each strap on its limb in its colour (A blue, B violet, C gold), the cloth hatched, the toe foil and its wire;
//  clasp()  the close-up: the limbs as bars with the straps across them, each clasp and what touches it (R = a RIGHT fingertip, L = a LEFT fingertip, both on one clasp in L9, the bare skin of the
//           other limb in L10 / L11, the wire to the toe foil in L4 / L5 / L6), the hands with dashed lines to their marks, the cloth hatched.
// Every placement comes from LeadPlace.of(run), that is from TriGo.role and TriGo.runHow: nothing is drawn that the run's own text does not say. No bitmaps: LeadDiagram draws these steps with Canvas
// paths on the phone, the mock harness with Java2D off the phone. Pure Java.
final class LeadDraw {
    private LeadDraw() { }

    static final int PATH = 0, RRECT = 1, CIRCLE = 2, TEXT = 3, HATCH = 4;
    static final int PANEL = 0xFF0A0E13, LIMB = 0xFF2B333E, LIMB2 = 0xFF353E4B, FURN = 0xFF1A2029, CLOTH = 0x99C9D2DC, FOIL = 0xFFB8C0C8, DARK = 0xFF05131E, CLASP = 0xFF11161D;
    static final int INK = HealthViews.INK, MUT = HealthViews.MUT, ROSE = HealthViews.ROSE;

    /** One drawing step. PATH: pts x0 y0 x1 y1 ..., stroked (stroke > 0, round caps and joins, dash optional) or filled (fill). RRECT / CIRCLE: fill colour and an optional outline. TEXT: x, y = baseline,
     *  align 0 left, 1 centre, 2 right. HATCH: diagonal lines every `stroke` dp inside the rounded box x, y, w, h, r, over a faint fill. */
    static final class Op {
        int kind; float[] pts; boolean fill, dash; float x, y, w, h, r, stroke; int color, edge; float edgeW; String text = ""; float size; int weight = 400, align;
    }

    static int colour(String letter) { return "A".equals(letter) ? HealthViews.BLUE : "B".equals(letter) ? HealthViews.VIOLET : "C".equals(letter) ? HealthViews.GOLD : MUT; }

    /** Collects the steps in design units and scales them into the box (uniform scale, centred). */
    private static final class B {
        final List<Op> ops = new ArrayList<>(); final float s, ox, oy;
        B(float w, float h, float uw, float uh) { s = Math.min(w / uw, h / uh); ox = (w - uw * s) / 2f; oy = (h - uh * s) / 2f; }
        float X(float x) { return ox + x * s; } float Y(float y) { return oy + y * s; }
        void line(float width, int col, boolean dash, float... p) { Op o = new Op(); o.kind = PATH; o.stroke = width * s; o.color = col; o.dash = dash; o.pts = new float[p.length]; for (int i = 0; i < p.length; i += 2) { o.pts[i] = X(p[i]); o.pts[i + 1] = Y(p[i + 1]); } ops.add(o); }
        void poly(int col, float... p) { line(0, col, false, p); ops.get(ops.size() - 1).fill = true; ops.get(ops.size() - 1).stroke = 0; }
        void rrect(float x, float y, float w, float h, float r, int fill, int edge, float edgeW) { Op o = new Op(); o.kind = RRECT; o.x = X(x); o.y = Y(y); o.w = w * s; o.h = h * s; o.r = r * s; o.color = fill; o.edge = edge; o.edgeW = edgeW * s; ops.add(o); }
        void circle(float cx, float cy, float r, int fill, int edge, float edgeW) { Op o = new Op(); o.kind = CIRCLE; o.x = X(cx); o.y = Y(cy); o.r = r * s; o.color = fill; o.edge = edge; o.edgeW = edgeW * s; ops.add(o); }
        void text(String t, float x, float y, float size, int weight, int col, int align) { Op o = new Op(); o.kind = TEXT; o.text = t; o.x = X(x); o.y = Y(y); o.size = size * s; o.weight = weight; o.color = col; o.align = align; ops.add(o); }
        void hatch(float x, float y, float w, float h, float r, float every) { Op o = new Op(); o.kind = HATCH; o.x = X(x); o.y = Y(y); o.w = w * s; o.h = h * s; o.r = r * s; o.stroke = every * s; o.color = CLOTH; ops.add(o); }
        /** A quadratic curve from (x0, y0) through the control (cx, cy) to (x1, y1), as a 17-point line. */
        void curve(float width, int col, boolean dash, float x0, float y0, float cx, float cy, float x1, float y1) {
            float[] p = new float[34];
            for (int i = 0; i <= 16; i++) { float t = i / 16f, u = 1 - t; p[2 * i] = u * u * x0 + 2 * u * t * cx + t * t * x1; p[2 * i + 1] = u * u * y0 + 2 * u * t * cy + t * t * y1; }
            line(width, col, dash, p);
        }
    }

    // ------------------------------------------------------------------ the body map (design units 100 x 190)
    static final float LW_ = 8.5f;      // limb width

    /** The seated body map of a run in a w x h dp box. */
    static List<Op> body(String run, float w, float h) {
        LeadPlace.Plan p = LeadPlace.of(run);
        B b = new B(w, h, 100, 190);
        b.rrect(0, 0, 100, 190, 14, PANEL, 0, 0);
        if (p.straps.isEmpty()) return b.ops;
        int pos = p.posture;
        if (pos == LeadPlace.SUPINE) { supineBody(b, p); return b.ops; }      // 0.136.0
        // furniture
        if (pos == LeadPlace.TABLE || pos == LeadPlace.FOLDED) { b.line(1.2f, FURN, false, 10, 101, 10, 182); b.line(1.2f, FURN, false, 90, 101, 90, 182); }
        b.rrect(24, 96, 52, 5, 2.5f, FURN, 0, 0);
        // legs
        float[] la, ra;      // left / right ankle points
        switch (pos) {
            case LeadPlace.KNEE:
                b.line(LW_, LIMB, false, 44, 93, 35, 124, 36, 170, 27, 175);
                b.line(LW_, LIMB2, false, 56, 93, 79, 111, 45, 120, 33, 114);
                la = new float[] { 47, 119.4f }; ra = new float[] { 36, 168 }; break;
            case LeadPlace.LEGS:
                b.line(LW_, LIMB, false, 56, 93, 56, 132, 41, 171, 35, 176);
                b.line(LW_, LIMB2, false, 44, 93, 45, 132, 60, 171, 66, 176);
                la = new float[] { 43, 165 }; ra = new float[] { 58, 165 }; break;
            case LeadPlace.TABLE: case LeadPlace.FOLDED:
                b.line(LW_, 0xFF222932, false, 44, 93, 42, 140, 40, 178); b.line(LW_, 0xFF222932, false, 56, 93, 58, 140, 60, 178);
                la = new float[] { 60, 172 }; ra = new float[] { 40, 172 }; break;
            default:
                b.line(LW_, LIMB, false, 44, 93, 40, 130, 40, 174, 33, 177);
                b.line(LW_, LIMB, false, 56, 93, 62, 130, 64, 174, 71, 177);
                la = new float[] { 64, 170 }; ra = new float[] { 40, 170 };
        }
        // torso and head
        b.poly(LIMB, 37, 37, 63, 37, 66, 44, 62, 93, 38, 93, 34, 44);
        b.line(6, LIMB, false, 50, 29, 50, 37);
        b.circle(50, 20, 10.5f, LIMB, 0, 0);
        // cloth / towel under the arms
        if (pos == LeadPlace.CHESTHOLD && p.towel) {
            b.hatch(37, 47, 26, 45, 4, 3.2f);
            b.circle(51, 56, 4.6f, LIMB, 0, 0); b.circle(62, 65, 4.6f, LIMB, 0, 0);
        }
        if (pos == LeadPlace.LEGS && p.lapCloth) b.hatch(36, 89, 30, 10, 3, 3f);
        // arms
        float[] lw, rw;      // left / right wrist points
        switch (pos) {
            case LeadPlace.KNEE:
                b.line(LW_, LIMB, false, 37, 42, 22, 74, 44, 110); b.circle(46, 112, 4.2f, LIMB, 0, 0);
                if (p.clothWristAnkle) b.poly(CLOTH, 47, 110.5f, 72, 106, 73, 109.6f, 48, 114.2f);
                b.line(LW_, LIMB2, false, 63, 42, 76, 72, 57, 104); b.circle(53, 107, 4.2f, LIMB2, 0, 0);
                lw = new float[] { 58.5f, 101.5f }; rw = null; break;
            case LeadPlace.TABLE:
                b.rrect(4, 95, 92, 6, 2, FURN, 0, 0);
                b.line(LW_, LIMB, false, 37, 42, 20, 80, 70, 89);
                if (p.clothForearms) b.hatch(39, 82.5f, 24, 6, 2, 2.4f);      // REV123: the cloth where the forearms cross
                b.line(LW_, LIMB2, false, 63, 42, 80, 80, 30, 92);
                lw = new float[] { 33, 91.6f }; rw = new float[] { 67, 88.6f }; break;
            case LeadPlace.FOLDED:
                b.rrect(4, 97, 92, 6, 2, FURN, 0, 0);
                b.line(LW_, LIMB2, false, 63, 42, 82, 84, 24, 94);
                if (p.clothForearms) b.hatch(24, 85.5f, 54, 4.5f, 2, 2.4f);
                b.line(LW_, LIMB, false, 37, 42, 18, 78, 76, 84);
                lw = new float[] { 28, 93.3f }; rw = new float[] { 72, 83.6f }; break;
            case LeadPlace.LEGS:
                b.line(LW_, LIMB, false, 37, 42, 26, 70, 49, 96); b.line(LW_, LIMB2, false, 63, 42, 74, 70, 57, 95);
                lw = new float[] { 59, 92 }; rw = null; break;
            case LeadPlace.CHESTHOLD:
                b.line(LW_, LIMB2, false, 63, 42, 82, 60, 69, 59, 56, 57);
                b.line(LW_, LIMB, false, 37, 42, 24, 70, 48, 74, 60, 67);
                lw = new float[] { 72, 59.4f }; rw = null; break;
            default:
                if ("L6".equals(TriGo.base(run))) {
                    b.line(LW_, LIMB2, false, 63, 42, 80, 72, 64, 75, 58, 66);
                    if (p.clothWristChest) b.hatch(56, 67.5f, 14, 4, 1.5f, 2.2f);
                    b.line(LW_, LIMB, false, 37, 42, 24, 78, 64, 80);
                    lw = new float[] { 66, 75 };
                } else {
                    b.line(LW_, LIMB2, false, 63, 42, 78, 72, 61, 98);
                    b.line(LW_, LIMB, false, 37, 42, 24, 74, 55, 102);
                    lw = new float[] { 62, 96.5f };
                }
                rw = null;
        }
        // toe foil and its wire (L4, L5, L6: strap A's T clip, a wire and a foil on the left big toe)
        LeadPlace.Strap toe = null; for (LeadPlace.Strap s : p.straps) if (LeadPlace.TOE.equals(s.touch)) toe = s;
        if (toe != null) {
            float[] t = pos == LeadPlace.KNEE ? new float[] { 31, 112 } : new float[] { 72, 175 };
            float[] a = lw;
            b.curve(1.1f, FOIL, true, a[0], a[1], pos == LeadPlace.KNEE ? 30 : 86, pos == LeadPlace.KNEE ? 98 : 140, t[0], t[1]);
            b.rrect(t[0] - 3, t[1] - 3, 6, 6, 1, FOIL, 0, 0);
        }
        // straps: a dot in the strap's colour on its limb, the letter beside it
        for (LeadPlace.Strap s : p.straps) {
            float[] at = siteAt(s, p, lw, rw, la, ra, run);
            if (at == null) continue;
            b.circle(at[0], at[1], 4.4f, colour(s.letter), PANEL, 1.2f);
            float[] lab = labelAt(s, p, at);
            b.text(s.letter, lab[0], lab[1], 9.5f, 600, colour(s.letter), 1);
        }
        b.text(LeadPlace.postureText(p), 50, 187, 7.2f, 400, MUT, 1);
        return b.ops;
    }

    /** 0.136.0: the H10 colour on both pictures. */
    static final int H10 = HealthViews.ROSE;

    /** 0.136.0: the Bridge body map: the bed from above, the figure on its back (frontal view: its left on the viewer's right). */
    private static void supineBody(B b, LeadPlace.Plan p) {
        b.rrect(6, 3, 88, 180, 8, FURN, 0, 0);                         // the bed
        b.rrect(34, 6, 32, 15, 5, 0xFF222932, 0, 0);                   // one pillow
        b.line(LW_, LIMB, false, 44, 93, 42, 135, 41, 176);            // right leg, straight
        b.line(LW_, LIMB2, false, 56, 93, 58, 135, 59, 176);           // left leg, straight
        b.poly(LIMB, 37, 37, 63, 37, 66, 44, 62, 93, 38, 93, 34, 44);
        b.line(6, LIMB, false, 50, 29, 50, 37);
        b.circle(50, 20, 10.5f, LIMB, 0, 0);
        if (p.towel) b.hatch(37, 46, 26, 21, 4, 3.2f);                 // dry towel over the chest (B's clasp through its hole)
        b.line(1.2f, H10, true, 34.6f, 71, 64.6f, 71);                 // 13 Dec: the H10 belt under the nipples, turned: dashed
        b.line(1.2f, H10, true, 51, 68, 56, 68, 56, 74, 51, 74, 51, 68);      // its module at the BACK just left of the spine (hidden from the front: dashed)
        b.text("H10 at the back", 50, 80, 5.6f, 400, H10, 1);
        b.hatch(63, 44, 9, 42, 3, 2.6f);                               // cloth under the drawn-in left upper arm
        b.hatch(15, 60, 15, 18, 3, 2.6f);                              // towel under the right elbow
        b.line(LW_, LIMB2, false, 63, 42, 66, 62, 64, 84, 58, 106);    // left arm drawn in: upper arm on the cloth, elbow on the lower ribs, index + middle on C (front of the thigh)
        b.line(LW_, LIMB, false, 37, 42, 23, 70, 56, 64);              // right arm: elbow on the towel, thumb on B, index on A
        for (LeadPlace.Strap s : p.straps) {
            float[] at;
            if (s.site == LeadPlace.LUA) at = new float[] { 67, 62 };      // 13 Dec: on the drawn-in upper arm, level with the nipple
            else if (s.site == LeadPlace.LTH) at = new float[] { 58, 108 };      // 13 Dec: taped on top of the left thigh, where the fingertips land
            else if (s.site == LeadPlace.CHEST) {
                String v = s.chest.length() >= 2 && s.chest.charAt(0) == 'V' && Character.isDigit(s.chest.charAt(1)) ? s.chest.substring(0, 2) : "";
                float[][] xy = { { 46, 61 }, { 53, 61 }, { 56, 62 }, { 59, 63 }, { 63, 63 }, { 67, 63 } };      // V4 .. V6 just above the belt
                int i = v.isEmpty() ? 2 : v.charAt(1) - '1';
                at = xy[Math.max(0, Math.min(5, i))];
            } else continue;
            b.circle(at[0], at[1], 4.4f, colour(s.letter), PANEL, 1.2f);
            float[] lab = s.site == LeadPlace.CHEST ? new float[] { at[0] - 9, at[1] - 5 } : new float[] { at[0] + 9, at[1] + 3 };
            b.text(s.letter, lab[0], lab[1], 9.5f, 600, colour(s.letter), 1);
        }
        b.text(LeadPlace.postureText(p), 50, 189, 7.2f, 400, MUT, 1);
    }

    /** Where a strap sits on the body map. */
    private static float[] siteAt(LeadPlace.Strap s, LeadPlace.Plan p, float[] lw, float[] rw, float[] la, float[] ra, String run) {
        boolean beside = !s.besideOf.isEmpty();
        switch (s.site) {
            case LeadPlace.LW:
                if (lw == null) return null;
                if (!beside) return lw;
                if (p.posture == LeadPlace.TABLE) return new float[] { lw[0] + 7, lw[1] - 0.7f };
                if (p.posture == LeadPlace.FOLDED) return new float[] { lw[0] + 7, lw[1] - 1.2f };
                if (p.posture == LeadPlace.KNEE) return new float[] { lw[0] + 3.4f, lw[1] - 6 };
                if ("L6".equals(TriGo.base(run))) return new float[] { lw[0] + 6, lw[1] - 0.7f };
                return new float[] { lw[0] + 3.6f, lw[1] - 5.6f };
            case LeadPlace.RW: return rw;
            case LeadPlace.LA:
                if (la == null) return null;
                return beside ? new float[] { la[0] + 7, la[1] - 1.4f } : la;
            case LeadPlace.RA: return ra;
            case LeadPlace.CHEST: {
                String v = s.chest.length() >= 2 && s.chest.charAt(0) == 'V' && Character.isDigit(s.chest.charAt(1)) ? s.chest.substring(0, 2) : "";
                if (p.posture == LeadPlace.CHESTHOLD) return "C".equals(s.letter) ? new float[] { 51, 56 } : new float[] { 62, 65 };
                if (v.isEmpty()) return new float[] { 56, 64 };
                float[][] xy = { { 46, 61 }, { 53, 61 }, { 56, 64 }, { 59, 67 }, { 63, 67 }, { 67, 67 } };
                return xy[v.charAt(1) - '1'];
            }
            default: return null;
        }
    }

    /** Where a strap's letter goes (outside the figure, away from the other letters). */
    private static float[] labelAt(LeadPlace.Strap s, LeadPlace.Plan p, float[] at) {
        float x = at[0], y = at[1];
        switch (p.posture) {
            case LeadPlace.KNEE:
                if (s.site == LeadPlace.LW) return s.besideOf.isEmpty() ? new float[] { x + 11, y + 2 } : new float[] { x + 11, y - 3 };
                return s.besideOf.isEmpty() ? new float[] { x - 4, y + 15 } : new float[] { x + 5, y + 15 };
            case LeadPlace.TABLE: return new float[] { x, s.site == LeadPlace.RW ? y - 10 : y + 17 };
            case LeadPlace.FOLDED: return new float[] { x, s.site == LeadPlace.RW ? y - 10 : y + 17 };
            case LeadPlace.LEGS: return s.site == LeadPlace.LW ? new float[] { x + 11, y + 3 } : s.site == LeadPlace.RA ? new float[] { x + 11, y + 2 } : new float[] { x - 11, y + 2 };
            case LeadPlace.CHESTHOLD: return "C".equals(s.letter) ? new float[] { x - 3, y - 9 } : "B".equals(s.letter) ? new float[] { x + 2, y + 14 } : new float[] { x + 10, y - 5 };
            default:
                if (s.site == LeadPlace.CHEST) return new float[] { x - 10, y + 3 };
                return s.besideOf.isEmpty() ? new float[] { x - 10, y + 3 } : new float[] { x + 10, y };
        }
    }

    // ------------------------------------------------------------------ the clasp close-up (design units 190 x 190)
    /** A limb as a bar: centre y, thickness, from x0 to x1 (an end past the box runs off it), its words. */
    private static final class Bar { float y, t, x0, x1; String label = ""; float lx, ly; int la; Bar(float y, float t, float x0, float x1) { this.y = y; this.t = t; this.x0 = x0; this.x1 = x1; } }
    /** A strap on a bar at x; up = its clasp faces up. */
    private static final class At { String letter; Bar bar; float x; boolean up = true; At(String l, Bar b, float x, boolean up) { letter = l; bar = b; this.x = x; this.up = up; } }

    /** The close-up of a run in a w x h dp box. */
    static List<Op> clasp(String run, float w, float h) {
        LeadPlace.Plan p = LeadPlace.of(run);
        B b = new B(w, h, 190, 190);
        b.rrect(0, 0, 190, 190, 14, PANEL, 0, 0);
        if (p.straps.isEmpty()) return b.ops;
        List<Bar> bars = new ArrayList<>(); List<At> at = new ArrayList<>();
        float[] foil = null; float[] chest = null;      // chest panel x, y, w, h
        String caption = "";
        LeadPlace.Strap sa = p.get("A"), sb = p.get("B"), sc = p.get("C");
        switch (p.posture) {
            case LeadPlace.KNEE: {
                Bar fa = null, sh = null;
                for (LeadPlace.Strap s : p.straps) if (s.site == LeadPlace.LW && fa == null) { fa = new Bar(80, 22, 70, 200); fa.label = "left forearm"; fa.lx = 186; fa.ly = 63; fa.la = 2; bars.add(fa); }
                for (LeadPlace.Strap s : p.straps) if (s.site == LeadPlace.LA && sh == null) { sh = new Bar(144, 26, 16, 200); sh.label = "left shin, ankle on the right knee"; sh.lx = 186; sh.ly = 179; sh.la = 2; bars.add(sh); }
                float xa = 104, xs = 82;
                for (LeadPlace.Strap s : p.straps) {
                    if (s.site == LeadPlace.LW) { at.add(new At(s.letter, fa, s.besideOf.isEmpty() ? xa : xa + 28, true)); }
                    else if (s.site == LeadPlace.LA) { at.add(new At(s.letter, sh, s.besideOf.isEmpty() ? xs : xs + 26, true)); }
                }
                if (p.toe) foil = new float[] { 8, 116 };
                if (sh != null) caption = "left foot";
                break;
            }
            case LeadPlace.TABLE: {
                Bar l = new Bar(82, 22, 40, 200); l.label = "left forearm"; l.lx = 186; l.ly = 65; l.la = 2;
                Bar r = new Bar(146, 22, -10, 152); r.label = "right forearm"; r.lx = 6; r.ly = 178; r.la = 0;
                bars.add(l); bars.add(r);
                for (LeadPlace.Strap s : p.straps) {
                    if (s.site == LeadPlace.LW) at.add(new At(s.letter, l, s.besideOf.isEmpty() ? 74 : 100, true));
                    else if (s.site == LeadPlace.RW) at.add(new At(s.letter, r, 120, true));
                }
                caption = "";
                break;
            }
            case LeadPlace.FOLDED: {
                Bar r = new Bar(86, 22, -10, 156); r.label = "right forearm, on top"; r.lx = 6; r.ly = 66; r.la = 0;
                Bar l = new Bar(118, 22, 34, 200); l.label = "left forearm, underneath"; l.lx = 186; l.ly = 146; l.la = 2;
                bars.add(r); bars.add(l);
                for (LeadPlace.Strap s : p.straps) {
                    if (s.site == LeadPlace.LW) at.add(new At(s.letter, l, s.besideOf.isEmpty() ? 62 : 88, true));
                    else if (s.site == LeadPlace.RW) at.add(new At(s.letter, r, 128, false));
                }
                caption = "no fingertips: each clasp rests on the other forearm's bare skin";
                break;
            }
            case LeadPlace.LEGS: {      // the labels sit inside the bars here: three limbs, a lap cloth and two skin contacts leave no room around them
                Bar wr = new Bar(52, 20, 80, 200); wr.label = "left wrist"; wr.lx = 186; wr.ly = 55; wr.la = 2;
                Bar rl = new Bar(118, 24, -10, 172); rl.label = "right leg, over"; rl.lx = 8; rl.ly = 121; rl.la = 0;
                Bar ll = new Bar(152, 24, 18, 200); ll.label = "left leg"; ll.lx = 186; ll.ly = 155; ll.la = 2;
                bars.add(wr); bars.add(rl); bars.add(ll);
                for (LeadPlace.Strap s : p.straps) {
                    if (s.site == LeadPlace.LW) at.add(new At(s.letter, wr, 104, true));
                    else if (s.site == LeadPlace.RA) at.add(new At(s.letter, rl, 98, false));
                    else if (s.site == LeadPlace.LA) at.add(new At(s.letter, ll, 132, true));
                }
                caption = "B's clasp on the left shin  ·  C's clasp on the right calf";
                break;
            }
            case LeadPlace.SUPINE: {      // 0.136.0: the Bridge runs
                chest = new float[] { 58, 42, 128, 48 };
                Bar ua = new Bar(126, 18, 110, 200); ua.label = "left upper arm, drawn in"; ua.lx = 104; ua.ly = 129; ua.la = 2;      // 13 Dec
                Bar th = new Bar(172, 20, -10, 200); th.label = "front of the left thigh, C's pod on top"; th.lx = 186; th.ly = 157; th.la = 2;      // 13 Dec
                bars.add(ua); bars.add(th);
                if (sa != null) at.add(new At("A", ua, 170, true));      // clear of the H10 module mark
                if (sc != null) at.add(new At("C", th, 60, true));       // the LEFT hand's line passes left of the upper arm
                caption = "";
                break;
            }
            case LeadPlace.CHESTHOLD: {
                chest = new float[] { 58, 42, 128, 92 };
                Bar wr = new Bar(160, 18, 70, 200); wr.label = "left wrist, on the towel"; wr.lx = 186; wr.ly = 184; wr.la = 2;
                bars.add(wr);
                if (sa != null) at.add(new At("A", wr, 104, true));
                caption = "";
                break;
            }
            default: {
                boolean l6 = "L6".equals(TriGo.base(run));
                Bar fa = new Bar(l6 ? 134 : 92, 22, 56, 200); fa.label = "left forearm"; fa.lx = 186; fa.ly = l6 ? 118 : 75; fa.la = 2;
                bars.add(fa);
                for (LeadPlace.Strap s : p.straps) if (s.site == LeadPlace.LW) at.add(new At(s.letter, fa, s.besideOf.isEmpty() ? 92 : 120, true));
                if (l6) chest = new float[] { 58, 44, 128, 62 };
                foil = l6 ? new float[] { 14, 166 } : new float[] { 34, 150 };
            }
        }
        // the chest panel, its sites, the towel
        if (chest != null) {
            b.rrect(chest[0], chest[1], chest[2], chest[3], 18, LIMB, 0, 0);
            b.text("chest", chest[0] + chest[2] - 8, chest[1] + 13, 8, 400, MUT, 2);
            float[][] v = vSites(chest);
            for (int i = 0; i < 6; i++) { b.circle(v[i][0], v[i][1], 1.6f, 0x55FFFFFF, 0, 0); b.text("V" + (i + 1), v[i][0], v[i][1] + 9, 6.2f, 400, 0x88FFFFFF, 1); }
            if (p.towel) b.hatch(chest[0], chest[1], chest[2], chest[3], 18, 4f);
            if (p.posture == LeadPlace.SUPINE) {      // 0.136.0: the H10 belt under the nipples; 13 Dec: its module turned to the back (dashed: hidden); B at V5 / V6 would sit just above the belt
                float by = chest[1] + chest[3] * 0.86f;
                b.line(1.4f, H10, true, chest[0] + 4, by, chest[0] + chest[2] - 4, by);
                b.text("H10 module at the back", chest[0] + chest[2] - 6, by + 13, 6.5f, 400, H10, 2);
            }
        }
        // cloth
        if (p.posture == LeadPlace.KNEE && p.clothWristAnkle && bars.size() == 2) { b.hatch(56, 101, 144, 15, 3, 4.2f); clothLabel(b, 186, 112); }
        if (p.posture == LeadPlace.FOLDED && p.clothForearms) { b.hatch(-4, 98.5f, 200, 7.5f, 2, 3.4f); }
        if (p.posture == LeadPlace.TABLE && p.clothForearms) { b.hatch(40, 104, 112, 11, 3, 4.2f); clothLabel(b, 186, 110); }      // REV123
        if (p.posture == LeadPlace.LEGS && p.lapCloth) { b.hatch(80, 70, 120, 22, 4, 4.2f); clothLabel(b, 186, 85); }
        if (p.clothWristChest && chest != null) { b.hatch(56, 109, 144, 11, 3, 4.2f); clothLabel(b, 186, 118); }
        // limbs
        for (Bar r : bars) {
            float x0 = Math.max(-20, r.x0), x1 = Math.min(210, r.x1);
            b.rrect(x0, r.y - r.t / 2f, x1 - x0, r.t, r.t / 2f, LIMB, 0x24FFFFFF, 0.8f);
            if (!r.label.isEmpty()) b.text(r.label, r.lx, r.ly, 8, 400, MUT, r.la);
        }
        if (p.posture == LeadPlace.KNEE && !caption.isEmpty()) { b.circle(17, 138, 9, LIMB, 0, 0); b.text(caption, 6, 179, 8, 400, MUT, 0); }
        else if (!caption.isEmpty()) b.text(caption, 95, p.posture == LeadPlace.FOLDED ? 30 : 186, 7.6f, 400, MUT, 1);
        // chest pods (L12, L6)
        List<float[]> rMarks = new ArrayList<>(), lMarks = new ArrayList<>();
        if (chest != null) {
            float[][] v = vSites(chest);
            for (LeadPlace.Strap s : p.straps) {
                if (s.site != LeadPlace.CHEST) continue;
                float[] c = podAt(s, v, chest);
                b.circle(c[0], c[1], 9.5f, LIMB, 0, 0);
                b.rrect(c[0] - 8, c[1] - 7, 16, 14, 4, colour(s.letter), PANEL, 1);
                b.text(s.letter, c[0], c[1] + 3.4f, 9, 600, DARK, 1);
                b.rrect(c[0] - 6, c[1] - 12, 12, 5, 2, CLASP, colour(s.letter), 1);
                float mx = c[0], my = c[1] - 21;
                mark(b, s.touch, mx, my, rMarks, lMarks);
            }
        }
        // straps on the limbs, their clasps and marks
        for (At a : at) {
            LeadPlace.Strap s = p.get(a.letter); if (s == null) continue;
            Bar r = a.bar; int col = colour(a.letter);
            b.rrect(a.x - 8, r.y - r.t / 2f - 3, 16, r.t + 6, 4, col, PANEL, 1);
            b.text(a.letter, a.x, r.y + 3.5f, 10, 600, DARK, 1);
            float cy = a.up ? r.y - r.t / 2f - 9 : r.y + r.t / 2f + 2;
            b.rrect(a.x - 10, cy, 20, 7, 3, CLASP, col, 1.2f);
            if (LeadPlace.SKIN.equals(s.touch)) continue;      // the clasp rests on the other limb's bare skin: drawn by the bars themselves
            if (LeadPlace.TOE.equals(s.touch) && foil != null) {
                b.curve(1.2f, FOIL, true, a.x, cy, a.x - 30, cy - 20, foil[0] + 6, foil[1]);
                continue;
            }
            float my = a.up ? cy - 10 : cy + 17;
            mark(b, s.touch, a.x, my, rMarks, lMarks);
        }
        if (foil != null) { b.rrect(foil[0], foil[1], 12, 9, 1.5f, FOIL, 0, 0); b.text("foil, left big toe", foil[0], foil[1] + 19, 7.6f, 400, MUT, 0); }
        // the hands and their dashed lines
        boolean right = !rMarks.isEmpty(), left = !lMarks.isEmpty();
        if (right) { hand(b, 26, 22, INK, "R"); b.text("RIGHT hand", 44, 18, 8.6f, 400, INK, 0); for (float[] m : rMarks) b.curve(1, 0x99F2F6FA, true, 26, 40, (26 + m[0]) / 2f - 6, Math.min(40, m[1]) - 2, m[0] - 4, m[1] - 8); }
        if (left) { hand(b, 164, 22, ROSE, "L"); b.text("LEFT hand", 146, 18, 8.6f, 400, ROSE, 2); for (float[] m : lMarks) b.curve(1, 0xB3FF8CA2, true, 164, 40, (164 + m[0]) / 2f + 6, Math.min(40, m[1]) - 2, m[0] + 4, m[1] - 8); }
        // the marks last, over the lines
        for (float[] m : rMarks) { b.circle(m[0], m[1], 7.2f, INK, PANEL, 1.2f); b.text("R", m[0], m[1] + 3.3f, 9, 600, DARK, 1); }
        for (float[] m : lMarks) { b.circle(m[0], m[1], 7.2f, ROSE, PANEL, 1.2f); b.text("L", m[0], m[1] + 3.3f, 9, 600, DARK, 1); }
        return b.ops;
    }

    private static void clothLabel(B b, float x, float y) { b.rrect(x - 40, y - 8.5f, 41, 11, 4, PANEL, 0, 0); b.text("dry cloth", x - 3, y, 8, 400, INK, 2); }

    /** The six chest sites inside the chest panel (standard landmarks, schematic). */
    private static float[][] vSites(float[] c) {
        float x = c[0], y = c[1], w = c[2], h = c[3];
        return new float[][] { { x + w * 0.22f, y + h * 0.42f }, { x + w * 0.36f, y + h * 0.42f }, { x + w * 0.47f, y + h * 0.56f }, { x + w * 0.58f, y + h * 0.70f }, { x + w * 0.72f, y + h * 0.70f }, { x + w * 0.86f, y + h * 0.70f } };
    }
    private static float[] podAt(LeadPlace.Strap s, float[][] v, float[] chest) {
        String c = s.chest;
        if (c.length() >= 2 && c.charAt(0) == 'V' && Character.isDigit(c.charAt(1)) && (c.length() == 2 || c.charAt(2) == ',' || c.charAt(2) == ' ')) {
            int i = c.charAt(1) - '1';
            if (c.length() == 2 && i >= 0 && i < 6) return v[i];
        }
        if (c.startsWith("V1, V2")) return new float[] { (v[0][0] + v[2][0]) / 2f, v[1][1] + 2 };      // the medial site, one of V1 .. V3
        if (c.startsWith("V4, V5")) return v[4];                                                     // the lateral site, one of V4 .. V6
        return new float[] { chest[0] + chest[2] * 0.5f, chest[1] + chest[3] * 0.55f };              // L6: the site he picks
    }
    private static void mark(B b, String touch, float x, float y, List<float[]> r, List<float[]> l) {
        if (LeadPlace.BOTH.equals(touch)) { r.add(new float[] { x - 8, y }); l.add(new float[] { x + 8, y }); }
        else if (LeadPlace.RIGHT.equals(touch)) r.add(new float[] { x, y });
        else if (LeadPlace.LEFT.equals(touch)) l.add(new float[] { x, y });
    }

    /** A hand seen from above, fingers down: palm, four fingers, thumb; its letter in the palm. */
    private static void hand(B b, float cx, float cy, int col, String letter) {
        b.rrect(cx - 8, cy - 8, 16, 14, 4.5f, PANEL, col, 1.2f);
        float[] fx = { -5.4f, -1.8f, 1.8f, 5.4f }, len = { 8, 10.5f, 10, 7.5f };
        for (int i = 0; i < 4; i++) b.line(2.8f, col, false, cx + fx[i], cy + 7, cx + fx[i] * 1.1f, cy + 7 + len[i]);
        float tx = "R".equals(letter) ? 1 : -1;
        b.line(2.8f, col, false, cx + tx * 8.5f, cy + 1, cx + tx * 13.5f, cy + 8);
        b.text(letter, cx, cy + 3, 7.5f, 600, col, 1);
    }
}
