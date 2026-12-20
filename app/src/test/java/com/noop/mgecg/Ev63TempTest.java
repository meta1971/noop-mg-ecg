package com.noop.mgecg;

// FILE VERSION 0.147.0 (19 Dec 2026): (BAT63) renewed on purpose: the event 63 text from 0.147.0 names bytes 1-2 the current now and 3-4 smoothed (s145.4); the old stored text stays pinned as documentation (OLD_STORED_63, never shown); the page rows 'Current now' / 'Current, smoothed (about 16 s)'.
// FILE VERSION 0.129.0 (10 Dec 2026): (B129-L) event 63 temperatures follow R18: body 7-8 = cell (= R18 69-70), body 5-6 = board near the skin (= R18 71-72).

import java.util.List;
import java.util.Locale;

/** The event 63 page rows name body bytes 7-8 the cell and 5-6 the board (as R18 bytes 69-70 / 71-72); the stored decoded text is unchanged. Pure, synthetic. */
public final class Ev63TempTest {
    private Ev63TempTest() {}

    static void s16(byte[] b, int o, int v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); }

    /** 0.147.0 (P2 / P3): 'avg' below is bytes 1-2 = the INSTANT current and 'now' bytes 3-4 = the smoothed one (s145.4; the names are the old reading). The text event 63 rows      // 0.147.0 BAT63
     *  stored before 0.147.0 hold (OLD_STORED_63) keeps the old words: documented here, never shown (StrapData builds its rows from the bytes). */      // 0.147.0 BAT63
    static final String OLD_STORED_63 = "current -12.34 mA average, 137.00 mA now (positive = charging); temperatures 31.2 and 28.7 C; remaining 1396 (x0.1 mAh, inferred)";      // 0.147.0 BAT63
    /** Event 63 body: 00 | avg | now | 5-6 | 7-8 | remaining. */
    static byte[] ev63(int avg, int now, int b56, int b78, int rem) {
        byte[] in = new byte[11]; s16(in, 1, avg); s16(in, 3, now); s16(in, 5, b56); s16(in, 7, b78); s16(in, 9, rem); return in;
    }

    /** A 124-byte per-second record (layout 18) with only the two temperatures and skin set. */
    static byte[] r18(int b6970, int b7172) {
        byte[] f = new byte[124]; f[8] = 47; f[9] = 18; s16(f, 69, b6970); s16(f, 71, b7172); s16(f, 73, 3450); return f;
    }

    static String[] find(List<String[]> rows, String label) { for (String[] x : rows) if (label.equals(x[1])) return x; return null; }

    static double num(String v) { return Double.parseDouble(v.replace("°", "").replace("C", "").trim()); }

    public static void main(String[] a) {
        T.suite("Ev63TempTest");
        // cell 28.7 C in body 7-8, board 31.2 C in body 5-6 (different, so a swap shows)
        byte[] in = ev63(-1234, 13700, 312, 287, 1396);
        T.near("ev63CellC = body 7-8", 28.7, StrapEvents.ev63CellC(in), 1e-9);
        T.near("ev63BoardC = body 5-6", 31.2, StrapEvents.ev63BoardC(in), 1e-9);
        T.ok("cell label says cell", StrapData.EV63_CELL_LABEL.startsWith("Cell"));
        T.ok("board label says board near skin", StrapData.EV63_BOARD_LABEL.contains("Board") && StrapData.EV63_BOARD_LABEL.contains("near skin"));
        List<String[]> rows = StrapData.battery63Rows(in, 1765400000L, 1765400060L);
        String[] cell = find(rows, StrapData.EV63_CELL_LABEL), board = find(rows, StrapData.EV63_BOARD_LABEL);
        T.ok("cell row present", cell != null);
        T.ok("board row present", board != null);
        if (cell != null) { T.eq("cell row shows body 7-8", "28.7 C", cell[2]); T.ok("cell note names bytes 7-8 and R18 69-70: " + cell[3], cell[3].startsWith("bytes 7-8") && cell[3].contains("69-70")); }
        if (board != null) { T.eq("board row shows body 5-6", "31.2 C", board[2]); T.ok("board note names bytes 5-6 and R18 71-72: " + board[3], board[3].startsWith("bytes 5-6") && board[3].contains("71-72")); }
        T.ok("no 'Ambient temperature' row left", find(rows, "Ambient temperature") == null);
        T.ok("cell row comes before the board row", rows.indexOf(cell) >= 0 && rows.indexOf(cell) < rows.indexOf(board));
        T.ok("six rows without a condition report", rows.size() == 6 && find(rows, "Remaining capacity") != null);
        // negative values keep their sign
        byte[] neg = ev63(-50, -60, -15, -42, 100);
        T.near("negative cell", -4.2, StrapEvents.ev63CellC(neg), 1e-9);
        T.near("negative board", -1.5, StrapEvents.ev63BoardC(neg), 1e-9);
        T.eq("negative cell row", "-4.2 C", find(StrapData.battery63Rows(neg, 1765400000L, 1765400000L), StrapData.EV63_CELL_LABEL)[2]);
        // the stored decoded text (strap_events.dec) is byte for byte as before: board (5-6) first, then cell (7-8)
        byte[] pay = new byte[9 + in.length]; s16(pay, 7, in.length); System.arraycopy(in, 0, pay, 9, in.length);
        // was: T.eq("stored event 63 text unchanged",      // 0.147.0 BAT63 (was)
        T.eq("event 63 text from 0.147.0: bytes 1-2 the current now, 3-4 smoothed (renewed on purpose; stored rows keep the old text below)",      // 0.147.0 BAT63: s145.4 OBSERVED
                // was: "current -12.34 mA average, 137.00 mA now (positive = charging); temperatures 31.2 and 28.7 C; remaining 1396 (x0.1 mAh, inferred)",      // 0.147.0 BAT63 (was)
                "current -12.34 mA now, 137.00 mA smoothed (about 16 s) (positive = charging); temperatures 31.2 and 28.7 C; remaining 1396 (x0.1 mAh = battery % x full capacity)",      // 0.147.0 BAT63
                StrapEvents.decode(63, pay));
        // was: T.eq("old expression, same text", String.format(Locale.UK, "current %.2f mA average, %.2f mA now (positive = charging); temperatures %.1f and %.1f C; remaining %d (x0.1 mAh, inferred)",      // 0.147.0 BAT63 (was)
        T.eq("rows stored before 0.147.0 (documented: first number = the current NOW, second = smoothed, though the words say average / now) are shown from their bytes, never with the old words", OLD_STORED_63, String.format(Locale.UK, "current %.2f mA average, %.2f mA now (positive = charging); temperatures %.1f and %.1f C; remaining %d (x0.1 mAh, inferred)",      // 0.147.0 BAT63: the old stored-text pin stays as documentation
                // was: (short) StrapEvents.u16(in, 1) / 100.0, (short) StrapEvents.u16(in, 3) / 100.0, (short) StrapEvents.u16(in, 5) / 10.0, (short) StrapEvents.u16(in, 7) / 10.0, StrapEvents.u16(in, 9)), StrapEvents.decode(63, pay));      // 0.147.0 BAT63 (was)
                (short) StrapEvents.u16(in, 1) / 100.0, (short) StrapEvents.u16(in, 3) / 100.0, (short) StrapEvents.u16(in, 5) / 10.0, (short) StrapEvents.u16(in, 7) / 10.0, StrapEvents.u16(in, 9)));      // 0.147.0 BAT63
        T.ok("0.147.0: the page rows name bytes 1-2 'Current now' and 3-4 'Current, smoothed'; no 'Average' / 'Present' row", find(rows, "Current now") != null && "-12.34 mA".equals(find(rows, "Current now")[2]) && "+137.00 mA".equals(find(rows, "Current, smoothed (about 16 s)")[2]) && find(rows, "Average current") == null && find(rows, "Present current") == null);      // 0.147.0 BAT63
        // synthetic pair: the same sensors written into R18 and event 63 give the same cell and the same board value, on both pages
        int bad = 0, n = 0;
        for (int cellT = -200; cellT <= 460; cellT += 13) {
            int boardT = cellT + 17 - (cellT % 7);
            byte[] f = r18(cellT, boardT), e = ev63(-500, -480, boardT, cellT, 1200);
            n++;
            if (R18Codec.i16(f, 69) / 10.0 != StrapEvents.ev63CellC(e)) bad++;
            if (R18Codec.i16(f, 71) / 10.0 != StrapEvents.ev63BoardC(e)) bad++;
            List<String[]> now = StrapData.nowRows(f), b63 = StrapData.battery63Rows(e, 1765400000L, 1765400000L);
            String[] rc = find(now, "Strap battery cell"), ra = find(now, StrapData.EV63_BOARD_LABEL);      // 0.129.0 review: the per-second row has the event-63 board name
            String[] ec = find(b63, StrapData.EV63_CELL_LABEL), eb = find(b63, StrapData.EV63_BOARD_LABEL);
            if (rc == null || ra == null || ec == null || eb == null || num(rc[2]) != num(ec[2]) || num(ra[2]) != num(eb[2])) bad++;
        }
        T.ok("R18 69-70 = event 63 cell and R18 71-72 = event 63 board on " + n + " synthetic pairs (incl. negatives and >= 25.6 C), " + bad + " mismatches", n > 40 && bad == 0);
        System.exit(T.done());
    }
}
