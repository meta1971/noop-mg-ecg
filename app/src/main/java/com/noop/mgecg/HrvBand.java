package com.noop.mgecg;

// FILE VERSION 0.151.0 (23 Dec 2026): (HRVBAND) RMSSD of healthy people of the same sex and age group, measured lying down: the middle half. Pure.
// Data: Autonomic Aging (PhysioNet 1.0.0, ODbL), 2-minute windows, worked out with the app's own RMSSD: men 45-59 n 60: median 18, middle half 12-27, p10 9, p90 45; women 45-59 n 54:
// median 23, middle half 12-34. It describes those people: no target, no rank, no colour. Other ages: null (the text of before stays).

final class HrvBand {
    private HrvBand() {}
    static final int FROM = 45, TO = 59;
    static String text(double age, boolean male) {
        double y = Math.floor(age);
        if (!(y >= FROM && y <= TO)) return null;
        return (male ? "Men" : "Women") + " 45 to 59, healthy, lying down: half of them read " + (male ? "12 to 27" : "12 to 34") + " ms. It describes them, it is not a target.";
    }
    static String source(boolean male) {
        return "RMSSD over 2 minutes, " + (male ? "60 men" : "54 women") + ". Source: Autonomic Aging, PhysioNet 1.0.0 (ODbL). Readings taken sitting or at night are not measured the same way.";
    }
}
