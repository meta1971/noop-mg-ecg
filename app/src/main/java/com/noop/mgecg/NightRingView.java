package com.noop.mgecg;

// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): a THIN WRAPPER over LaneRingView: the night is LaneRingLayout.rest (lanes = deep, light, REM, awake in their stage colours; axis = bed
//   to waking in clock hours) and LaneRingView issues the Canvas calls this class issued in 0.122.0, in the same order with the same Paint values, so the Rest ring looks the same
//   (Ame 7 Dec 20:31: "I like our rest page circle so don't change that"). Proven op for op and pixel for pixel in the Java2D port at 288, 180, 170, 100 and 73 dp (RINGBUILD/test,
//   pixel_diff.txt); NOT checked on a phone: compare a screenshot of Rest before and after.
// FILE VERSION 0.119.0 (6 Dec 2026): NEW. The night ring on Rest, on the Sleep ring page and on Today's LAST NIGHT card (replaces DotRing.UnitRingView with RingUnits.sleep there): the sleep SPHERE as
//   before (SphereRing.drawScore, the same colour and seed, lit to your sleep need with its heart trace and spark) with the night drawn round it as a RADIAL HYPNOGRAM (StageRingLayout): four lanes,
//   deep nearest the sphere, then light, REM and awake outermost, each stage in its own colour-blind-safe hue on a faint track of its own; blocks under StageRingLayout.SURE_MIN confidence are
//   striped in the same hue; thin radial steps join the lanes where the stage changes; clock-hour ticks round the outside (numbered when labels is on), bedtime just right of 12 o'clock and
//   waking just left of it, with their times; the lane initials in the gap at the top. Hour and time labels are in sp (they follow the text-size setting). Drawn with plain arcs and lines (no
//   bitmaps beyond the sphere's own cached layers); if the sphere fails a thin arc is drawn instead, the lanes always. Display only.

import android.content.Context;

import java.util.List;
import java.util.TimeZone;

final class NightRingView extends LaneRingView {
    /** big / label / sub: the words in the sphere (as UnitRingView); frac: the sphere's lit share (sleep against need); color: the sphere's colour; blocks from bed to end; labels: numbered hours (off on Today's small card). */
    NightRingView(Context c, String big, String label, String sub, float frac, int color, List<StageRingLayout.Block> blocks, long bed, long end, boolean labels) {
        super(c, LaneRingLayout.rest(big, label, sub, frac, color, blocks, bed, end, TimeZone.getDefault()), labels);
    }
}
