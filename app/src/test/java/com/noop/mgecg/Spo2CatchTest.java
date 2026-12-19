package com.noop.mgecg;

// FILE VERSION 0.146.0 (18 Dec 2026): (CATCH) NEW. Spo2Catch: the planner on synthetic R18 records (entry from 1 / 3, duplicates and any order, gaps, WAKE, k, record-clock pauses, high-frequency
// mode both ways, staleness), the 81 bodies, the catch start modes, nearWindow, the A4 pass rule, the two-hour report, holds, the stop check; and on HELD records of strap A (embedded below
// as runs: index, ts, state, b82 only, no identifiers): three segments (12-13 Nov night with high-frequency mode-on + 3 s, 3 Dec day with a 7,907-s record-clock pause, 14-15 Dec night):
// every observed window start (first second of a b82 != 0 run) is predicted from the records before it (lead 60-900 s) to within 1 s, except the one window the slot rule cut.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class Spo2CatchTest {
    private Spo2CatchTest() {}

    /** Held windows per segment and how many the planner gets within 1 s. The one miss: 3 Dec 15:27:13, the window a raw recording cut (slot rule: the recording ended 15:27:11,
     *  16 s after the slot opened, and the window ran only to the slot's end); the planner says 15:26:58. Exact second: 35 of 38 (the other two are 1 s early: ts drift after the plan). */
    static final int[] HELD_WINDOWS = { 19, 2, 17 }, HELD_HITS = { 19, 1, 17 };

    static final String[] FIXTURE = {
        "S A_12nov_night_hf",
        "30505880 1794506400 333 0 0;30506213 1794506733 1170 1 0;30507383 1794507903 1890 0 0;30509273 1794509793 180 1 0;30509453 1794509973 360 0 0;30509813 1794510333 510 1 0;30510323 1794510843 180 0 0;30510503 1794511587 2432 0 0",
        "30512935 1794514019 1140 1 0;30514075 1794515159 360 2 0;30514435 1794515519 9390 3 0;30523825 1794524909 1053 2 0;30524878 1794525962 2 2 16;30524880 1794525964 3 2 96;30524883 1794525967 11 2 97;30524894 1794525978 1 2 96",
        "30524895 1794525979 13 2 97;30524908 1794525992 1170 2 0;30526078 1794527162 1 2 160;30526079 1794527163 2 2 128;30526081 1794527165 5 2 96;30526086 1794527170 20 2 95;30526106 1794527190 2 2 96;30526108 1794527192 1170 2 0",
        "30527278 1794528362 1 2 99;30527279 1794528363 22 2 2;30527301 1794528385 1 2 100;30527302 1794528386 6 2 2;30527308 1794528392 1170 2 0;30528478 1794529562 1 2 99;30528479 1794529563 1 2 96;30528480 1794529564 1 2 94",
        "30528481 1794529565 4 2 91;30528485 1794529569 1 2 92;30528486 1794529570 11 2 91;30528497 1794529581 2 2 160;30528499 1794529583 3 2 40;30528502 1794529586 2 2 24;30528504 1794529588 1 2 40;30528505 1794529589 3 2 8",
        "30528508 1794529592 1170 2 0;30529678 1794530762 1 2 93;30529679 1794530763 1 2 128;30529680 1794530764 1 2 160;30529681 1794530765 27 2 94;30529708 1794530792 1170 2 0;30530878 1794531963 1 2 32;30530879 1794531964 1 2 94",
        "30530880 1794531965 7 2 95;30530887 1794531972 1 2 96;30530888 1794531973 18 2 95;30530906 1794531991 2 2 96;30530908 1794531993 1170 2 0;30532078 1794533163 1 2 95;30532079 1794533164 29 2 96;30532108 1794533193 1170 2 0",
        "30533278 1794534363 2 2 95;30533280 1794534365 1 2 16;30533281 1794534366 1 2 144;30533282 1794534367 3 2 99;30533285 1794534370 1 2 100;30533286 1794534371 3 2 2;30533289 1794534374 1 2 100;30533290 1794534375 3 2 98",
        "30533293 1794534378 1 2 99;30533294 1794534379 4 2 100;30533298 1794534383 3 2 99;30533301 1794534386 1 2 100;30533302 1794534387 6 2 99;30533308 1794534393 1170 2 0;30534478 1794535563 1 2 3;30534479 1794535564 1 2 160",
        "30534480 1794535565 28 2 95;30534508 1794535593 1170 2 0;30535678 1794536763 30 2 95;30535708 1794536793 1170 2 0;30536878 1794537963 2 2 95;30536880 1794537965 2 2 96;30536882 1794537967 26 2 95;30536908 1794537993 1170 2 0",
        "30538078 1794539163 2 2 32;30538080 1794539165 2 2 160;30538082 1794539167 11 2 95;30538093 1794539178 2 2 8;30538095 1794539180 2 2 136;30538097 1794539182 1 2 168;30538098 1794539183 1 2 136;30538099 1794539184 2 2 168",
        "30538101 1794539186 1 2 40;30538102 1794539187 6 2 168;30538108 1794539193 1170 2 0;30539278 1794540363 30 2 95;30539308 1794540393 1170 2 0;30540478 1794541563 16 2 8;30540494 1794541579 14 2 96;30540508 1794541593 1107 2 0",
        "30541615 1794542700 900 3 0;30542515 1794543600 1173 2 0;30543688 1794544773 1 2 160;30543689 1794544774 2 2 96;30543691 1794544776 7 2 95;30543698 1794544783 7 2 96;30543705 1794544790 7 2 95;30543712 1794544797 1 2 96",
        "30543713 1794544798 1 2 95;30543714 1794544799 4 2 96;30543718 1794544803 1170 2 0;30544888 1794545973 3 2 95;30544891 1794545976 23 2 94;30544914 1794545999 2 2 95;30544916 1794546001 2 2 94;30544918 1794546003 1170 2 0",
        "30546088 1794547173 3 2 94;30546091 1794547176 27 2 95;30546118 1794547203 1170 2 0;30547288 1794548373 1 2 168;30547289 1794548374 19 2 8;30547308 1794548393 6 2 95;30547314 1794548399 4 2 32;30547318 1794548403 1170 2 0",
        "30548488 1794549573 2 2 160;30548490 1794549575 2 2 128;30548492 1794549577 23 2 96;30548515 1794549600 3 2 8;30548518 1794549603 207 2 0;30548725 1794549810 630 3 0;30549355 1794550440 330 0 0;30549685 1794550770 180 1 0",
        "30549865 1794550950 420 0 0;30550285 1794551370 180 1 0;30550465 1794551550 1650 0 0",
        "S A_3dec_day_pause",
        "32258292 1796292000 4410 0 0;32262702 1796296586 269 0 0;32262971 1796296855 636 1 0;32263607 1796298718 926 1 0;32264533 1796299644 374 2 0;32264907 1796307924 93 2 0;32265000 1796308017 1 2 16;32265001 1796308018 1 2 48",
        "32265002 1796308019 2 2 160;32265004 1796308021 4 2 32;32265008 1796308025 2 2 98;32265010 1796308027 1 2 100;32265011 1796308028 1 2 2;32265012 1796308029 2 2 99;32265014 1796308031 1 2 97;32265015 1796308032 2 2 98",
        "32265017 1796308034 2 2 99;32265019 1796308036 2 2 97;32265021 1796308038 1 2 95;32265022 1796308039 1 2 96;32265023 1796308040 1 2 99;32265024 1796308041 1 2 98;32265025 1796308042 3 2 100;32265028 1796308045 2 2 99",
        "32265030 1796308047 5 2 32;32265035 1796308052 1 2 100;32265036 1796308053 1 2 98;32265037 1796308054 3 2 2;32265040 1796308057 3 2 100;32265043 1796308060 1 2 32;32265044 1796308061 1 2 99;32265045 1796308062 1 2 2",
        "32265046 1796308063 12 2 32;32265058 1796308075 8 2 100;32265066 1796308083 2 2 32;32265068 1796308085 1 2 99;32265069 1796308086 1 2 100;32265070 1796308087 2 2 32;32265072 1796308089 1 2 2;32265073 1796308090 6 2 32",
        "32265079 1796308096 1 2 2;32265080 1796308097 2 2 100;32265082 1796308099 1 2 2;32265083 1796308100 4 2 32;32265087 1796308104 3 2 16;32265090 1796308107 1 2 160;32265091 1796308108 6 2 32;32265097 1796308115 1978 2 0",
        "32267075 1796310930 703 2 0;32267778 1796311633 1 2 16;32267779 1796311634 1 2 1;32267780 1796311635 2 2 128;32267782 1796311637 10 2 160;32267792 1796311647 1 2 32;32267793 1796311648 2088 2 0;32269881 1796313786 148 2 0",
        "32270029 1796313934 630 3 0;32270659 1796314564 836 0 0",
        "S A_14dec_night",
        "33213974 1797278400 621 0 0;33214595 1797279021 720 1 0;33215315 1797279741 1170 0 0;33216485 1797280911 690 1 0;33217175 1797281601 960 0 0;33218135 1797282561 390 1 0;33218525 1797282951 420 0 0;33218945 1797283371 240 1 0",
        "33219185 1797283611 1500 0 0;33220685 1797285111 210 1 0;33220895 1797285321 1470 0 0;33222365 1797286791 900 1 0;33223265 1797287691 330 0 0;33223595 1797288021 720 1 0;33224315 1797288741 1173 2 0;33225488 1797289914 2 2 16",
        "33225490 1797289916 28 2 94;33225518 1797289944 1170 2 0;33226688 1797291114 1 2 94;33226689 1797291115 29 2 93;33226718 1797291144 447 2 0;33227165 1797291591 900 3 0;33228065 1797292491 1173 2 0;33229238 1797293664 1 2 93",
        "33229239 1797293665 3 2 94;33229242 1797293668 8 2 95;33229250 1797293676 18 2 94;33229268 1797293694 1137 2 0;33230405 1797294831 900 3 0;33231305 1797295731 1173 2 0;33232478 1797296904 2 2 94;33232480 1797296906 28 2 93",
        "33232508 1797296934 1170 2 0;33233678 1797298104 30 2 93;33233708 1797298134 1170 2 0;33234878 1797299304 2 2 93;33234880 1797299306 2 2 32;33234882 1797299308 2 2 95;33234884 1797299310 1 2 94;33234885 1797299311 4 2 95",
        "33234889 1797299315 1 2 96;33234890 1797299316 9 2 95;33234899 1797299325 9 2 94;33234908 1797299334 1170 2 0;33236078 1797300504 2 2 94;33236080 1797300506 2 2 95;33236082 1797300508 10 2 94;33236092 1797300518 7 2 95",
        "33236099 1797300525 4 2 94;33236103 1797300529 1 2 95;33236104 1797300530 4 2 94;33236108 1797300534 1170 2 0;33237278 1797301704 1 2 94;33237279 1797301705 2 2 95;33237281 1797301707 1 2 94;33237282 1797301708 1 2 95",
        "33237283 1797301709 2 2 128;33237285 1797301711 2 2 160;33237287 1797301713 4 2 168;33237291 1797301717 1 2 136;33237292 1797301718 2 2 40;33237294 1797301720 1 2 8;33237295 1797301721 4 2 168;33237299 1797301725 3 2 40",
        "33237302 1797301728 6 2 8;33237308 1797301734 1170 2 0;33238478 1797302904 1 2 95;33238479 1797302905 1 2 94;33238480 1797302906 1 2 91;33238481 1797302907 8 2 94;33238489 1797302915 3 2 93;33238492 1797302918 8 2 94",
        "33238500 1797302926 4 2 93;33238504 1797302930 2 2 94;33238506 1797302932 1 2 93;33238507 1797302933 1 2 94;33238508 1797302934 1170 2 0;33239678 1797304104 3 2 93;33239681 1797304107 17 2 92;33239698 1797304124 10 2 93",
        "33239708 1797304134 1170 2 0;33240878 1797305304 3 2 93;33240881 1797305307 1 2 32;33240882 1797305308 2 2 93;33240884 1797305310 3 2 92;33240887 1797305313 3 2 94;33240890 1797305316 2 2 93;33240892 1797305318 3 2 92",
        "33240895 1797305321 3 2 93;33240898 1797305324 4 2 94;33240902 1797305328 6 2 93;33240908 1797305334 1170 2 0;33242078 1797306504 1 2 93;33242079 1797306505 24 2 94;33242103 1797306529 5 2 95;33242108 1797306534 1170 2 0",
        "33243278 1797307704 10 2 94;33243288 1797307714 4 2 95;33243292 1797307718 16 2 94;33243308 1797307734 1170 2 0;33244478 1797308905 2 2 94;33244480 1797308907 17 2 93;33244497 1797308924 2 2 92;33244499 1797308926 2 2 8",
        "33244501 1797308928 2 2 168;33244503 1797308930 2 2 152;33244505 1797308932 1 2 40;33244506 1797308933 2 2 8;33244508 1797308935 1170 2 0;33245678 1797310105 30 2 94;33245708 1797310135 1170 2 0;33246878 1797311305 2 2 93",
        "33246880 1797311307 9 2 92;33246889 1797311316 10 2 91;33246899 1797311326 2 2 92;33246901 1797311328 1 2 91;33246902 1797311329 5 2 92;33246907 1797311334 1 2 93;33246908 1797311335 1170 2 0;33248078 1797312505 3 2 93",
        "33248081 1797312508 27 2 94;33248108 1797312535 1017 2 0;33249125 1797313552 1800 3 0;33250925 1797315352 1470 0 0;33252395 1797316822 240 1 0;33252635 1797317062 4538 0 0"
    };

    /** One synthetic R18 frame (124 B): index, ts, state, b82, byte 10. */
    static byte[] r18(long idx, long ts, int state, int b82, int b10) {
        byte[] f = new byte[124]; f[0] = (byte) 0xAA; f[1] = 1; f[2] = 116; f[8] = 47; f[9] = 18; f[10] = (byte) b10;
        for (int k = 0; k < 4; k++) { f[11 + k] = (byte) (idx >>> (8 * k)); f[15 + k] = (byte) (ts >>> (8 * k)); }
        f[81] = (byte) (state << 4); f[82] = (byte) b82; return f;
    }
    /** n records from (idx, ts), +1 each. */
    static void add(List<byte[]> l, long idx, long ts, int n, int state, int b82) { for (int i = 0; i < n; i++) l.add(r18(idx + i, ts + i, state, b82, 0x80)); }
    static byte[] r20(long idx, long ts) { byte[] f = new byte[2140]; f[0] = (byte) 0xAA; f[1] = 1; f[8] = 47; f[9] = 20; for (int k = 0; k < 4; k++) { f[11 + k] = (byte) (idx >>> (8 * k)); f[15 + k] = (byte) (ts >>> (8 * k)); } return f; }
    static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) { if (s.length() > 0) s.append(' '); s.append(String.format("%02X", x & 255)); } return s.toString(); }

    public static void main(String[] a) throws Exception {
        T.suite("Spo2CatchTest");
        constants();
        synthetic();
        highFreq();
        helpers();
        held();
        System.exit(T.done());
    }

    static void constants() {
        T.eq("CATCH_MS", 90000, Spo2Catch.CATCH_MS); T.eq("NAP_MS", 120000, Spo2Catch.NAP_MS); T.eq("A4_MS", 60000, Spo2Catch.A4_MS); T.eq("EV120_MS", 110000, Spo2Catch.EV120_MS); T.eq("MAX_PER_NIGHT (FIX146: 18, SMOKE146 S1)", 18, Spo2Catch.MAX_PER_NIGHT);
        T.eq("body 90,000 ms = 02 90 5F 01 00", "02 90 5F 01 00", hex(Spo2Catch.body(Spo2Catch.CATCH_MS)));
        T.eq("body 60,000 ms = 02 60 EA 00 00 (A4)", "02 60 EA 00 00", hex(Spo2Catch.body(Spo2Catch.A4_MS)));
        T.eq("body 120,000 ms = 02 C0 D4 01 00 (nap)", "02 C0 D4 01 00", hex(Spo2Catch.body(Spo2Catch.NAP_MS)));
        T.eq("body 110,000 ms = 02 B0 AD 01 00 (event 120)", "02 B0 AD 01 00", hex(Spo2Catch.body(Spo2Catch.EV120_MS)));
        T.eq("body 1,800,000 ms = 02 40 77 1B 00 (A4 second tap / A5)", "02 40 77 1B 00", hex(Spo2Catch.body(1800000)));
        T.eq("body 330,000 ms (the reading's own) = 02 10 09 05 00", "02 10 09 05 00", hex(Spo2Catch.body(330000)));
    }

    static void synthetic() {
        long I = 1000000L, S = 1797000000L;
        List<byte[]> l = new ArrayList<>();
        add(l, I, S, 600, 1, 0);                   // STILL 10 min
        add(l, I + 600, S + 600, 7200, 2, 0);       // SLEEP 2 h, entry at record I+600, ts S+600
        long E = S + 600, last = S + 600 + 7199;
        Spo2Catch.Plan p = Spo2Catch.plan(l, last + 10);
        T.ok("plan ok", p.ok);
        T.eq("entry ts", E, p.entryTs); T.eq("entry index", I + 600, p.entryIdx); T.eq("state", 2, p.lastState); T.eq("no pause", 0L, p.pauseS); T.ok("not high-frequency (session younger than 3 h)", !p.hf || p.modeOnTs > last);
        T.eq("slot 0 = entry + 1,173", E + 1173, p.slots[0]); T.eq("slot 1 = entry + 2,373", E + 2373, p.slots[1]); T.eq("slot 5 = entry + 7,173", E + 7173, p.slots[5]);
        T.eq("next window after now = k 6 (entry + 8,373)", E + 8373, p.nextT); T.eq("k", 6, p.k);
        T.eq("nextAfter(now + 30)", E + 8373, Spo2Catch.nextAfter(p, last + 10 + 30));
        T.eq("nextAfter a slot second exactly gives the next one", E + 2373, Spo2Catch.nextAfter(p, E + 1173));
        // duplicates and any order
        List<byte[]> d = new ArrayList<>(l); d.addAll(l.subList(100, 3000)); Collections.shuffle(d, new java.util.Random(7));
        Spo2Catch.Plan pd = Spo2Catch.plan(d, last + 10);
        T.ok("duplicates and any order: the same plan", pd.ok && pd.entryTs == E && pd.nextT == p.nextT && pd.records == 7800);
        // other frames ignored
        List<byte[]> o = new ArrayList<>(l); o.add(r20(5, S)); o.add(new byte[124]); o.add(null);
        T.ok("other frames and nulls ignored", Spo2Catch.plan(o, last + 10).nextT == p.nextT);
        // exit from SLEEP resets
        List<byte[]> x = new ArrayList<>(l); add(x, I + 7800, last + 1, 300, 3, 0);
        Spo2Catch.Plan px = Spo2Catch.plan(x, last + 400);
        T.ok("newest state UP: no plan", !px.ok && px.lastState == 3 && px.nextT == -1L && px.why.startsWith("newest state 3"));
        // re-entry from UP: the last entry counts
        add(x, I + 8100, last + 301, 2000, 2, 0);
        Spo2Catch.Plan pr = Spo2Catch.plan(x, last + 2300);
        T.eq("re-entry from UP: the LAST entry counts", last + 301, pr.entryTs); T.eq("re-entry: first window + 1,173", last + 301 + 1173, pr.slots[0]);
        // entry from WAKE is no rule; entry inside an index gap is unknown
        List<byte[]> w = new ArrayList<>(); add(w, I, S, 100, 0, 0); add(w, I + 100, S + 100, 500, 2, 0);
        T.ok("SLEEP right after WAKE: no plan", !Spo2Catch.plan(w, S + 700).ok);
        List<byte[]> g = new ArrayList<>(); add(g, I, S, 100, 1, 0); add(g, I + 150, S + 150, 500, 2, 0);
        Spo2Catch.Plan pg = Spo2Catch.plan(g, S + 700);
        T.ok("entry inside a 50-record gap: unknown, no plan", !pg.ok && pg.why.contains("gap of 50 records"));
        List<byte[]> g2 = new ArrayList<>(); add(g2, I, S, 100, 1, 0); add(g2, I + 100, S + 100, 500, 2, 0); add(g2, I + 900, S + 900, 500, 2, 0);
        T.ok("a gap of 300+ records inside SLEEP: no plan", !Spo2Catch.plan(g2, S + 1500).ok);
        List<byte[]> g3 = new ArrayList<>(); add(g3, I, S, 100, 1, 0); add(g3, I + 100, S + 100, 500, 2, 0); add(g3, I + 700, S + 700, 500, 2, 0);
        T.eq("a gap of 100 records inside SLEEP keeps the run (slots by index)", S + 100 + 1173, Spo2Catch.plan(g3, S + 1250).nextT);
        T.ok("first record already SLEEP: entry not seen", !Spo2Catch.plan(l.subList(700, 7800), last + 10).ok);
        T.ok("empty / null: no plan", !Spo2Catch.plan(new ArrayList<byte[]>(), S).ok && !Spo2Catch.plan(null, S).ok && Spo2Catch.plan(null, S).why.equals("no R18 records"));
        T.ok("stale: newest record over 1 h old", !Spo2Catch.plan(l, last + 3601).ok && Spo2Catch.plan(l, last + 3600).ok);
        // a record-clock pause (ts jumps, index contiguous): slots keep real time
        List<byte[]> pz = new ArrayList<>(); add(pz, I, S, 100, 1, 0); add(pz, I + 100, S + 100, 400, 2, 0); add(pz, I + 500, S + 100 + 400 + 7000, 2000, 2, 0);
        Spo2Catch.Plan pp = Spo2Catch.plan(pz, S + 7500 + 2000);
        T.eq("pause: 7,000 s counted", 7000L, pp.pauseS);
        T.eq("pause: window k 6 at entry + 8,373 s real time (only 467 + records later)", S + 100 + 8373, pp.slots[6]);
        T.eq("pause: next after now", S + 100 + 9573, pp.nextT);
        // ts that lags the index by 1 (a repeated second) moves the slot with the index
        List<byte[]> lag = new ArrayList<>(); add(lag, I, S, 100, 1, 0); add(lag, I + 100, S + 100, 500, 2, 0); add(lag, I + 600, S + 599, 1000, 2, 0);
        T.eq("a repeated ts second: slot by index (entry + 1,173 records = ts - 1)", S + 100 + 1172, Spo2Catch.plan(lag, S + 1500).slots[0]);
        T.ok("line names the plan", Spo2Catch.line(p).startsWith("CATCH_PLAN ok=1 state=2 entry_ts=" + E) && Spo2Catch.line(px).contains("why=newest_state_3"));
    }

    static void highFreq() {
        long I = 2000000L, S = 1797100000L;
        // session starts S+100; no valid SpO2 in 3 h (windows with flag words only); entry after mode-on -> first window entry + 573, then + 1,200
        List<byte[]> l = new ArrayList<>(); add(l, I, S, 100, 1, 0); add(l, I + 100, S + 100, 3000, 2, 0); add(l, I + 3100, S + 3100, 300, 3, 0);
        for (int k = 0; k < 2; k++) { l.set((int) (100 + 1173 + 1200 * k), r18(I + 100 + 1173 + 1200 * k, S + 100 + 1173 + 1200 * k, 2, 56, 0x80)); }      // flag words in the windows, never 70-100
        add(l, I + 3400, S + 3400, 8000, 3, 0);     // UP until after mode-on (S + 100 + 10,800)
        add(l, I + 11400, S + 11400, 100, 1, 0); add(l, I + 11500, S + 11500, 200, 2, 0);
        Spo2Catch.Plan p = Spo2Catch.plan(l, S + 11700);
        T.ok("high-frequency: no valid run in the session's first 3 h, entry after mode-on", p.ok && p.hf && !p.validSeen && p.sessionStartTs == S + 100 && p.modeOnTs == S + 100 + 10800);
        T.eq("high-frequency: first window entry + 573", S + 11500 + 573, p.slots[0]); T.eq("then + 1,200", S + 11500 + 1773, p.slots[1]); T.ok("its slots are marked", p.slotHf[0] && p.slotHf[1]);
        // entry before mode-on: normal windows until mode-on, then mode-on + 3, then + 1,200
        List<byte[]> m = new ArrayList<>(); add(m, I, S, 100, 1, 0); add(m, I + 100, S + 100, 12000, 2, 0);
        Spo2Catch.Plan q = Spo2Catch.plan(m, S + 12100);
        long mo = S + 100 + 10800;
        T.ok("entry before mode-on: high-frequency from mode-on", q.ok && q.hf);
        int nNormal = 0; for (int i = 0; i < q.slots.length; i++) if (!q.slotHf[i]) { nNormal++; T.ok("normal slot before mode-on", q.slots[i] < mo && (q.slots[i] - S - 100 - 1173) % 1200 == 0); }
        T.eq("9 normal windows before mode-on (1,173 + 1,200 k < 10,800)", 9, nNormal);
        T.eq("then mode-on + 3", mo + 3, q.slots[nNormal]); T.eq("then + 1,200", mo + 1203, q.slots[nNormal + 1]);
        // a valid run (6 s of 96) in the first 3 h: normal schedule throughout
        List<byte[]> v = new ArrayList<>(); add(v, I, S, 100, 1, 0); add(v, I + 100, S + 100, 1173, 2, 0); add(v, I + 1273, S + 1273, 6, 2, 96); add(v, I + 1279, S + 1279, 11000, 2, 0);
        Spo2Catch.Plan r = Spo2Catch.plan(v, S + 12200);
        T.ok("a valid run before mode-on: normal schedule", r.ok && !r.hf && r.validSeen && r.firstValidTs == S + 1278);
        for (int i = 0; i < r.slots.length; i++) if ((r.slots[i] - S - 100 - 1173) % 1200 != 0) { T.ok("normal slot " + i, false); break; }
        // 5 s of 96 is not a valid run
        List<byte[]> v5 = new ArrayList<>(); add(v5, I, S, 100, 1, 0); add(v5, I + 100, S + 100, 1173, 2, 0); add(v5, I + 1273, S + 1273, 5, 2, 96); add(v5, I + 1278, S + 1278, 11000, 2, 0);
        T.ok("5 valid seconds are not a run", Spo2Catch.plan(v5, S + 12200).hf);
        // the first valid run ends the mode for later entries (C 22 Nov): HF window valid, then a new entry is normal
        List<byte[]> c = new ArrayList<>(l); add(c, I + 11700, S + 11700, 373, 2, 0); add(c, I + 12073, S + 12073, 10, 2, 96); add(c, I + 12083, S + 12083, 500, 2, 0);
        add(c, I + 12583, S + 12583, 300, 3, 0); add(c, I + 12883, S + 12883, 400, 2, 0);
        Spo2Catch.Plan cc = Spo2Catch.plan(c, S + 13290);
        T.ok("after a valid run the next entry is normal again", cc.ok && !cc.hf && cc.slots[0] == S + 12883 + 1173);
        // a WAKE starts a new session (no carry-over)
        List<byte[]> wk = new ArrayList<>(l); add(wk, I + 11700, S + 11700, 60, 3, 0); add(wk, I + 11760, S + 11760, 600, 0, 0); add(wk, I + 12360, S + 12360, 100, 1, 0); add(wk, I + 12460, S + 12460, 300, 2, 0);
        Spo2Catch.Plan pw = Spo2Catch.plan(wk, S + 12770);
        T.ok("WAKE then SLEEP: a new session (mode-on 3 h later again), normal windows first", pw.ok && pw.sessionStartTs == S + 12460 && pw.modeOnTs == S + 12460 + 10800 && pw.slots[0] == S + 12460 + 1173 && !pw.slotHf[0]);
    }

    static void helpers() {
        long I = 3000000L, S = 1797200000L;
        List<byte[]> l = new ArrayList<>(); add(l, I, S, 100, 3, 0); add(l, I + 100, S + 100, 1000, 2, 0);
        Spo2Catch.Plan p = Spo2Catch.plan(l, S + 1100);
        long T0 = S + 100 + 1173;
        T.eq("next window", T0, p.nextT);
        T.eq("mode 0: T + 4", T0 + 4, Spo2Catch.catchStartTs(p, 0, 0)); T.eq("mode 0, any nth: T + 4", T0 + 4, Spo2Catch.catchStartTs(p, 0, 3));
        T.eq("mode 1, nth 0: T + 4", T0 + 4, Spo2Catch.catchStartTs(p, 1, 0)); T.eq("mode 1, nth 1: T - 20", T0 - 20, Spo2Catch.catchStartTs(p, 1, 1)); T.eq("mode 1, nth 2: T + 4", T0 + 4, Spo2Catch.catchStartTs(p, 1, 2));
        T.eq("no window: -1", -1L, Spo2Catch.catchStartTs(Spo2Catch.plan(null, S), 0, 0)); T.eq("null plan: -1", -1L, Spo2Catch.catchStartTs(null, 0, 0));
        T.ok("nearWindow: inside, edges, outside", Spo2Catch.nearWindow(p, T0 + 10, 0) && Spo2Catch.nearWindow(p, T0 - 60, 60) && Spo2Catch.nearWindow(p, T0 + 30 + 60, 60) && !Spo2Catch.nearWindow(p, T0 - 61, 60) && !Spo2Catch.nearWindow(p, T0 + 91, 60));
        T.ok("nearWindow: later slots too", Spo2Catch.nearWindow(p, T0 + 1200 + 5, 0) && !Spo2Catch.nearWindow(Spo2Catch.plan(null, 0), T0, 1000) && !Spo2Catch.nearWindow(null, T0, 1000));
        // A4
        long send = S + 5000; List<byte[]> f = new ArrayList<>();
        for (int i = 0; i < 39; i++) f.add(r20(70000 + i, send + 2 + i));
        T.ok("A4: 39 frames fail", !Spo2Catch.a4Pass(f, send) && Spo2Catch.a4Count(f, send) == 39);
        f.add(r20(70039, send + 70)); T.ok("A4: the 40th at send + 70 passes", Spo2Catch.a4Pass(f, send));
        List<byte[]> f2 = new ArrayList<>(f.subList(0, 39)); f2.addAll(f.subList(0, 39)); f2.add(r20(80000, send + 71)); f2.add(r20(80001, send - 1));
        T.ok("A4: duplicates count once, outside [send, send + 70] not at all", Spo2Catch.a4Count(f2, send) == 39);
        byte[] shortR20 = new byte[1244]; shortR20[0] = (byte) 0xAA; shortR20[1] = 1; shortR20[8] = 47; shortR20[9] = 20; List<byte[]> f3 = new ArrayList<>(f.subList(0, 39)); f3.add(shortR20); f3.add(r18(1, send + 3, 2, 0, 0));
        T.ok("A4: only 2,140-B layout-20 frames", Spo2Catch.a4Count(f3, send) == 39 && !Spo2Catch.a4Pass(null, send));
        // event 120
        T.near("next120: last + 7,200.06", 1000.0 + 7200.06, Spo2Catch.next120(1000.0, 1500.0), 1e-6);
        T.near("next120: n = 3", 1000.0 + 3 * 7200.06, Spo2Catch.next120(1000.0, 1000.0 + 2 * 7200.06 + 1), 1e-6);
        T.near("next120: exactly on a report time gives the next one", 1000.0 + 2 * 7200.06, Spo2Catch.next120(1000.0, 1000.0 + 7200.06), 1e-6);
        T.near("next120: now before last gives last + period", 1000.0 + 7200.06, Spo2Catch.next120(1000.0, 10.0), 1e-6);
        T.ok("next120: no report yet: -1", Spo2Catch.next120(0, 5000) < 0);
        T.near("ev120 capture starts 100 s before (110 s, ends + 10)", 8100.06, Spo2Catch.ev120CaptureStart(8200.06), 1e-9);
        T.eq("ev120 capture end = predicted + 10", 10.0, Spo2Catch.ev120CaptureStart(8200.0) + Spo2Catch.EV120_MS / 1000.0 - 8200.0);
        // holds / stop check
        T.ok("holds: another path's 81 / 82 / 106 while a catch runs", Spo2Catch.holds(81, "START_RAW_DATA [TEST IMU]", true) && Spo2Catch.holds(82, null, true) && Spo2Catch.holds(106, "TOGGLE_IMU_MODE_ON", true));
        T.ok("holds: the catch's own commands pass; nothing held when no catch runs; other opcodes pass", !Spo2Catch.holds(81, "START_RAW_DATA " + Spo2Catch.LABEL, true) && !Spo2Catch.holds(81, "x", false) && !Spo2Catch.holds(84, "x", true));
        List<byte[]> z = new ArrayList<>(); z.add(r18(1, 100, 2, 0, 0)); z.add(r18(2, 150, 2, 0, 0));
        T.ok("stop check: no 25-Hz record after the catch", !Spo2Catch.backTo25Hz(z, 120));
        z.add(r18(3, 160, 2, 0, 0x80)); T.ok("stop check: 25-Hz record after it", Spo2Catch.backTo25Hz(z, 120) && !Spo2Catch.backTo25Hz(z, 161) && !Spo2Catch.backTo25Hz(null, 0));
        T.eq("csv row", "1,2,START,0,-1,-1,-1,5,90000,a;b", Spo2Catch.csvRow(1, 2, "START", 0, null, 5, 90000, "a,b"));
        T.ok("csv header", Spo2Catch.CSV_HEADER.startsWith("phone_ms,strap_s,kind"));
    }

    // ------------------------------------------------------------------ held records (strap A)
    static List<List<long[]>> segments(List<String> names) {
        List<List<long[]>> out = new ArrayList<>(); List<long[]> cur = null;
        for (String chunk : FIXTURE) {
            if (chunk.startsWith("S ")) { cur = new ArrayList<>(); out.add(cur); names.add(chunk.substring(2)); continue; }
            for (String run : chunk.split(";")) {
                String[] v = run.trim().split(" "); long idx = Long.parseLong(v[0]), ts = Long.parseLong(v[1]); int n = Integer.parseInt(v[2]), st = Integer.parseInt(v[3]), b82 = Integer.parseInt(v[4]);
                for (int i = 0; i < n; i++) cur.add(new long[] { idx + i, ts + i, st, b82 });
            }
        }
        return out;
    }

    /** Observed window starts: the first record of a b82 != 0 run (contiguous index), fragments within 40 records of a window start merged (SPO2V win.py). */
    static List<Integer> windows(List<long[]> r) {
        List<Integer> w = new ArrayList<>(); long lastStartIdx = -1000, lastEndIdx = -1000;
        for (int i = 0; i < r.size(); i++) {
            boolean on = r.get(i)[3] != 0, prevOn = i > 0 && r.get(i - 1)[3] != 0 && r.get(i)[0] - r.get(i - 1)[0] == 1;
            if (on && !prevOn) { if (r.get(i)[0] - lastStartIdx < 40 && r.get(i)[0] - lastEndIdx <= 30) { lastEndIdx = r.get(i)[0]; continue; } w.add(i); lastStartIdx = r.get(i)[0]; }
            if (on) lastEndIdx = r.get(i)[0];
        }
        return w;
    }

    static void held() {
        List<String> names = new ArrayList<>(); List<List<long[]>> segs = segments(names);
        T.eq("three held segments", 3, segs.size());
        int[] wantWin = HELD_WINDOWS, wantHit = HELD_HITS;
        int allW = 0, allHit = 0, allExact = 0;
        for (int s = 0; s < segs.size(); s++) {
            List<long[]> r = segs.get(s); List<byte[]> fr = new ArrayList<>(r.size());
            for (long[] x : r) fr.add(r18(x[0], x[1], (int) x[2], (int) x[3], 0x80));
            List<Integer> w = windows(r); int hit = 0, exact = 0; StringBuilder miss = new StringBuilder();
            for (int j = 0; j < w.size(); j++) {
                long W = r.get(w.get(j))[1], lead = 60 + (j * 137L) % 841, now = W - lead;
                int cut = 0; while (cut < r.size() && r.get(cut)[1] < now) cut++;
                Spo2Catch.Plan p = Spo2Catch.plan(fr.subList(0, cut), now);
                long d = p.nextT - W;
                if (p.ok && Math.abs(d) <= 1) { hit++; if (d == 0) exact++; } else miss.append(" [window ").append(W).append(p.ok ? " d=" + d : " " + p.why).append(']');
            }
            T.eq("held " + names.get(s) + ": observed windows", wantWin[s], w.size());
            T.eq("held " + names.get(s) + ": predicted within 1 s from the records before (lead 60-900 s)" + miss, wantHit[s], hit);
            allW += w.size(); allHit += hit; allExact += exact;
        }
        T.ok("held total: " + allHit + " / " + allW + " windows within 1 s, " + allExact + " to the second", allHit == 37 && allW == 38 && allExact == 35);
        // the 12 Nov high-frequency window: mode-on + 3 s, then + 1,200
        List<long[]> r = segs.get(0); List<byte[]> fr = new ArrayList<>(); for (long[] x : r) fr.add(r18(x[0], x[1], (int) x[2], (int) x[3], 0x80));
        long now = 1794525962L - 300; int cut = 0; while (cut < r.size() && r.get(cut)[1] < now) cut++;
        Spo2Catch.Plan p = Spo2Catch.plan(fr.subList(0, cut), now);
        T.ok("12 Nov: high-frequency mode (session 20:25:59, no valid run in 3 h)", p.ok && p.hf && p.sessionStartTs == 1794515159L && p.modeOnTs == 1794515159L + 10800);
        T.eq("12 Nov: the window at mode-on + 3 s (23:26:02 London)", 1794525962L, p.nextT); T.eq("12 Nov: then + 1,200", 1794525962L + 1200, p.slots[p.k + 1]);
        // the 3 Dec pause: planned after the 7,907-s record-clock pause, the window in real time
        List<long[]> r3 = segs.get(1); List<byte[]> f3 = new ArrayList<>(); for (long[] x : r3) f3.add(r18(x[0], x[1], (int) x[2], (int) x[3], 0x80));
        long now3 = 1796308017L - 60; int c3 = 0; while (c3 < r3.size() && r3.get(c3)[1] < now3) c3++;
        Spo2Catch.Plan p3 = Spo2Catch.plan(f3.subList(0, c3), now3);
        T.ok("3 Dec: the pause is counted (7,906 s over the index)", p3.ok && p3.pauseS == 7906L);
        T.eq("3 Dec: window 14:26:57 = entry + 8,373 s real time", 1796308017L, p3.nextT); T.eq("3 Dec: k 6", 6, p3.k);
    }
}
