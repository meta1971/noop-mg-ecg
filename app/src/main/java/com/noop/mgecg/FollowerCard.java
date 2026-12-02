package com.noop.mgecg;

// FILE VERSION 0.108.0 (2 Dec 2026): NEW. Follower mode, stage 1, the words and one card:
//   copy A's settings copy card: one line per other installed copy ("B · 0.108.0 · strap ··:32:47 connected · battery 64% · settings as A · seen 12 s ago", "C · not answering: open MG Heart C once"),
//   the follower's settings banner ("Copy C follows copy A: these settings come from A" and what it means),
//   the follower's slim card at the very top of Today ("Copy C · follows A · strap ··:32:47 connected · Start runs from copy A"; a tap opens copy A).
// The text methods are pure Java (tested off the phone). Display only: nothing here writes a setting or sends anything.

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class FollowerCard {
    private FollowerCard() { }

    // ------------------------------------------------------------------ words (pure)
    /** "0.108.0" from a versionName such as "0.108.0-pro-B"; "" when none. */
    static String shortVer(String v) {
        if (v == null) return "";
        v = v.trim();
        int k = v.indexOf('-');
        return k > 0 ? v.substring(0, k) : v;
    }

    /** The strap link in a few words, from LinkState.Info.code (the state Today's link chip shows). */
    static String linkWord(String code) {
        if (code == null) return "not connected";
        switch (code) {
            case "live": case "connected": return "connected";
            case "silent": return "connected, quiet";
            case "connecting": return "connecting";
            case "waiting": return "waiting for the strap";
            case "off": return "not connected (day logger off)";
            case "idle": return "not connected (link not running)";
            case "btoff": return "not connected (Bluetooth off)";
            default: return "not connected";
        }
    }
    static boolean linkUp(String code) { return "live".equals(code) || "connected".equals(code) || "silent".equals(code); }

    /** "strap ··:32:47 connected"; "strap chosen, connected" without an address; "no strap chosen". */
    static String strapPart(String tail, boolean chosen, String code) {
        if (tail != null && !tail.isEmpty()) return "strap ··:" + tail + " " + linkWord(code);
        if (chosen) return "strap chosen, " + linkWord(code);
        return linkUp(code) ? "strap " + linkWord(code) : "no strap chosen";
    }

    /** "12 s", "3 min", "2.1 h" (LinkState.age). */
    static String age(long ms) { return LinkState.age(ms); }

    /** 0 = answered, 1 = asking (a ping out for less than 5 s and no answer to it yet), 2 = not answering. */
    static int lineState(FollowerLink.Peer p, long pingMs, long now) {
        boolean fresh = p != null && (p.rxMs >= pingMs || now - p.rxMs < 2 * FollowerLink.PING_EVERY_MS + FollowerLink.PONG_WAIT_MS);
        if (fresh) return 0;
        if (pingMs > 0L && now - pingMs < FollowerLink.PONG_WAIT_MS) return 1;
        return 2;
    }

    /** One line of copy A's copy card for another installed copy. installedVer = its versionName from the package manager. aHash = hash of A's settings now (followOn only). Pure. */
    static String copyLine(String letter, String installedVer, FollowerLink.Peer p, long pingMs, long now, boolean followOn, String aHash) {
        String app = TriGo.appName(letter);
        int st = lineState(p, pingMs, now);
        if (st == 1) { String v = shortVer(installedVer); return letter + " · " + (v.isEmpty() ? "" : v + " · ") + "asking…"; }
        if (st == 2) {
            String s = letter + " · not answering: open " + app + " once";
            if (p != null) s += " (last seen " + age(now - p.rxMs) + " ago)";
            return s;
        }
        StringBuilder sb = new StringBuilder(letter);
        String v = shortVer(p.ver.isEmpty() ? installedVer : p.ver);
        if (!v.isEmpty()) sb.append(" · ").append(v);
        sb.append(" · ").append(strapPart(p.tail, p.chosen, p.link));
        if (p.batt >= 0 && p.battAgeS >= 0L && p.battAgeS < 3L * 3600L) sb.append(" · battery ").append(p.batt).append('%');
        if ("reading".equals(p.busy)) sb.append(" · reading running");
        else if ("lead_run".equals(p.busy)) sb.append(" · in a multi-strap run");
        if (followOn) {
            if (aHash != null && !aHash.isEmpty() && aHash.equals(p.hash) && p.aOn == 1) sb.append(" · settings as A");
            else if (aHash != null && !aHash.isEmpty() && aHash.equals(p.pendHash)) sb.append(" · A's settings wait for its reading to end");
            else sb.append(" · settings being sent");
        } else sb.append(" · own settings");
        sb.append(" · seen ").append(age(now - p.rxMs)).append(" ago");
        return sb.toString();
    }

    /** The follower's slim Today line. aState: FollowerLink.aState. Pure. */
    static String todayLine(String letter, int aState, String tail, boolean chosen, String code) {
        String role = aState == 1 ? "follows A" : aState == 0 ? "own settings (A keeps its own)" : aState == -2 ? "copy A is not installed" : "waiting for A's settings";
        String s = "Copy " + letter + " · " + role + " · " + strapPart(tail, chosen, code);
        if (aState != -2) s += " · Start runs from copy A";
        return s;
    }

    /** The follower settings banner: the line under its title. appliedMs / pendingMs 0 = none. Pure apart from the clock format. */
    static String bannerSub(String letter, long appliedMs, int appliedN, long pendingMs) {
        StringBuilder sb = new StringBuilder("Greyed rows are set in MG Heart (copy A) and arrive here by themselves. This copy keeps its own strap, strap position, notifications and readings.");
        if (appliedMs > 0L) sb.append(" Last from A: ").append(new SimpleDateFormat("d MMM HH:mm", Locale.UK).format(new Date(appliedMs))).append(" (").append(appliedN).append(" settings).");
        else sb.append(" Nothing applied from A yet.");
        if (pendingMs > 0L) sb.append(" New settings from A wait until the reading here ends.");
        sb.append(" To set them in this copy instead: in copy A, You > Settings, the card at the top: turn off \"Keep copies B and C on the same settings as this copy\".");
        return sb.toString();
    }

    // ------------------------------------------------------------------ the Today card (copies B and C)
    static final class Today { View view; TextView line; }

    /** The slim card at the very top of Today in a follower. A tap opens copy A. Null on any error. */
    static Today todayCard(final Context c) {
        try {
            final String letter = LeadLink.letter(c);
            int colour = "C".equals(letter) ? HealthViews.GOLD : HealthViews.VIOLET;
            LinearLayout r = new LinearLayout(c);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(HealthViews.alpha(colour, 0.10f)); bg.setCornerRadius(HealthViews.dp(c, 14)); bg.setStroke(Math.max(1, Math.round(HealthViews.dp(c, 1))), HealthViews.alpha(colour, 0.45f));
            r.setBackground(bg);
            int px = Math.round(HealthViews.dp(c, 12)), py = Math.round(HealthViews.dp(c, 8));
            r.setPadding(px, py, px, py);
            TextView badge = new TextView(c);
            badge.setText(letter); badge.setTextSize(13); badge.setTextColor(0xFF05131E); badge.setTypeface(HealthViews.font(c, 600)); badge.setGravity(Gravity.CENTER); badge.setIncludeFontPadding(false);
            GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(colour);
            badge.setBackground(g);
            int bs = Math.round(HealthViews.dp(c, 24));
            r.addView(badge, new LinearLayout.LayoutParams(bs, bs));
            TextView t = new TextView(c);
            t.setTextSize(12.5f); t.setTextColor(HealthViews.INK); t.setTypeface(HealthViews.font(c, 400)); t.setIncludeFontPadding(false); t.setLineSpacing(0, 1.2f);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
            tl.leftMargin = Math.round(HealthViews.dp(c, 10));
            r.addView(t, tl);
            TextView arrow = new TextView(c);
            arrow.setText("›"); arrow.setTextSize(18); arrow.setTextColor(colour); arrow.setPadding(Math.round(HealthViews.dp(c, 8)), 0, 0, 0);
            r.addView(arrow);
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                try {
                    Intent it = c.getPackageManager().getLaunchIntentForPackage(TriGo.PKGS[0]);
                    if (it != null) c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    else android.widget.Toast.makeText(c, "Copy A (MG Heart) is not installed.", android.widget.Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) { }
            } });
            Today out = new Today(); out.view = r; out.line = t;
            refresh(c, out);
            return out;
        } catch (Throwable e) { return null; }
    }

    /** Puts the current words in (every 2 s from the Today tick). */
    static void refresh(Context c, Today t) {
        try {
            if (t == null || t.line == null) return;
            String code = "", tail = "";
            try { code = MainActivity.linkState(c).code; } catch (Throwable ignored) { }
            try { tail = HealthActivity.strapTail(StrapLock.addr(c, MainActivity.KNOWN_STRAP_ADDR)); } catch (Throwable ignored) { }
            boolean chosen = false;
            try { chosen = StrapLock.has(c); } catch (Throwable ignored) { }
            String s = todayLine(LeadLink.letter(c), FollowerLink.aState(c), tail, chosen, code);
            if (!s.contentEquals(t.line.getText())) t.line.setText(s);
            t.view.setContentDescription(s + ". Tap to open copy A.");
        } catch (Throwable ignored) { }
    }
}
