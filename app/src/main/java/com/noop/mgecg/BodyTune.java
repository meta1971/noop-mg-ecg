package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYCORE) NEW. The numbers that can be tuned in the live 3D body, one line of text, plain Java. Defaults are general body rules, not one man's measurements.

import java.util.Locale;

final class BodyTune {
    static final String LETTERS = "ABCH";
    /** Seconds the device's picture is moved later (+) or earlier (-) against the phone clock: A, B, C, H.
     *  A strap frame needs about 0.1 s longer to the phone than a chest frame (arrival 0.18-0.27 s after its stamp), hence -0.1. */
    final double[] lagS = { -0.1, -0.1, -0.1, 0 };
    /** A small turn of the DRAWN limb about its own axes (w, x, y, z; x forward, y left, z up along the limb): A, B, C, H. A turn of -a about y lifts a hanging forearm forward by a. */
    final double[][] mount = { { 1, 0, 0, 0 }, { 1, 0, 0, 0 }, { 1, 0, 0, 0 }, { 1, 0, 0, 0 } };
    /** Extra heading of the limb in degrees, + = towards his left: A, B, C, H. The arms swing across the body, so a forearm's walking direction points about 30 degrees outward of where the hand points. */
    final double[] headDeg = { -30, 30, 0, 0 };

    BodyTune copy() { return parse(toString()); }

    @Override public String toString() {
        StringBuilder b = new StringBuilder("body1");
        for (int i = 0; i < 4; i++) b.append(String.format(Locale.US, ";%s,%.3f,%.6f,%.6f,%.6f,%.6f,%.2f", LETTERS.charAt(i), lagS[i], mount[i][0], mount[i][1], mount[i][2], mount[i][3], headDeg[i]));
        return b.toString();
    }

    /** A line written by toString; anything unreadable or out of range (lag over 1 s, turn over 45 degrees, heading over 90 degrees) = the defaults for that device. Never null. */
    static BodyTune parse(String s) {
        BodyTune t = new BodyTune(); if (s == null || !s.startsWith("body1;")) return t;
        for (String p : s.substring(6).split(";")) {
            String[] f = p.split(","); int i = f.length == 7 && f[0].length() == 1 ? LETTERS.indexOf(f[0]) : -1; if (i < 0) continue;
            try {
                double lag = Double.parseDouble(f[1]), hd = Double.parseDouble(f[6]); double[] q = BodyPose.unit(new double[] { Double.parseDouble(f[2]), Double.parseDouble(f[3]), Double.parseDouble(f[4]), Double.parseDouble(f[5]) });
                if (!(Math.abs(lag) <= 1) || !(Math.abs(hd) <= 90) || !(Math.abs(q[0]) >= Math.cos(Math.toRadians(22.5)))) continue;
                t.lagS[i] = lag; t.headDeg[i] = hd; t.mount[i] = q;
            } catch (RuntimeException e) { /* the defaults for this device */ }
        }
        return t;
    }
}
