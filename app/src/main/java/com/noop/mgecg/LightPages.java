package com.noop.mgecg;

// FILE VERSION 0.155.0 (25 Dec 2026): (LIGHT6) six more pages, made with kit.js.      // 0.155.0 LIGHT6
// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) the table of the light pages: id (= assets/light/<id>.html), the word on its tab, its builder. A NEW PAGE IS ONE LINE in ALL.
//   A builder runs off the UI thread in the main process (LightBuild) and returns Out: the page's JSON (window.MG), or nothing and a reason: the page then shows that reason as one calm sentence.
//   From an org.json object: Out.of(object or null, reason); 'ok' and 'title' are filled in when the object has none.

final class LightPages {
    private LightPages() {}

    static final class Out {
        final String json, why;
        private Out(String json, String why) { this.json = json; this.why = why; }
        static Out json(String j) { return new Out(j, null); }
        static Out none(String why) { return new Out(null, why); }
        static Out of(org.json.JSONObject o, String why) {
            if (o == null) return none(why);
            try { if (!o.has("ok")) o.put("ok", true); } catch (Throwable ignored) { }
            return json(o.toString());
        }
    }
    interface Builder { Out build(LightBuild.Src s) throws Exception; }
    static final class Row { final String id, tab; final Builder b; Row(String id, String tab, Builder b) { this.id = id; this.tab = tab; this.b = b; } }

    static final Row[] ALL = {
        new Row("today", "Today", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return Out.json(s.today()); } }),
        new Row("night", "Night", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return Out.json(s.night()); } }),
        new Row("recovery", "Recovery", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return Out.json(s.recovery()); } }),
        new Row("ecg", "ECG", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return Out.json(s.ecg()); } }),
        new Row("trends", "Trends", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return Out.json(s.trends()); } }),
        new Row("everybeat", "Every beat", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return Out.of(LightBeats.everyBeat(s.c), LightBeats.why("everybeat")); } }),
        new Row("onebeat", "One beat", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return Out.of(LightBeats.oneBeat(s.c), LightBeats.why("onebeat")); } }),
    // 0.155.0 LIGHT6 begin
        new Row("twelve", "Twelve lights", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightMore.twelve(s); } }),
        new Row("loop", "The loop", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightMore.loop(s); } }),
        new Row("pwave", "P wave", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightMore.pwave(s); } }),
        new Row("breath", "Breath and beat", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightMore.breath(s); } }),
        new Row("walk", "Strap and belt", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightMore.walk(s); } }),
        new Row("sea", "The sea", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightMore.sea(s); } }),
    // 0.155.0 LIGHT6 end
    // 0.155.0 LIGHTECG begin
        new Row("lead", "One lead", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightEcgRead.lead(s); } }),
        new Row("sdip", "S dip clock", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightEcgRead.sdip(s); } }),
        new Row("parts", "Every part", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightEcgRead.parts(s); } }),
        new Row("clock", "Beat clock", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightEcgRead.clock(s); } }),
        new Row("faster", "Faster, slower", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightEcgRead.faster(s); } }),
        new Row("arrow", "Steady arrow", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightEcgRead.arrow(s); } }),
    // 0.155.0 LIGHTECG end
    // 0.155.0 LIGHTBODY begin
        new Row("stride", "Your stride", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightBodyRead.stride(s); } }),
        new Row("heat", "Where the heat went", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightBodyRead.heat(s); } }),
        new Row("work", "Work and rest", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightBodyRead.work(s); } }),
        new Row("thump", "The thump", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightBodyRead.thump(s); } }),
        new Row("side", "Which side", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightBodyRead.side(s); } }),
    // 0.155.0 LIGHTBODY end
    // 0.155.0 LIGHTNIGHT begin
        new Row("follow", "QT follows the rate", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightNightRead.follow(s); } }),
        new Row("after", "After an early beat", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightNightRead.after(s); } }),
        new Row("asleep", "First and last sleep", new Builder() { @Override public Out build(LightBuild.Src s) throws Exception { return LightNightRead.asleep(s); } }),
    // 0.155.0 LIGHTNIGHT end
    };

    static int indexOf(String id) { for (int i = 0; i < ALL.length; i++) if (ALL[i].id.equals(id)) return i; return 0; }

    /** What goes into the page's file: the builder's JSON, or the calm sentence. Never null. */
    static String text(Row r, Out o) {
        if (o != null && o.json != null) return safe(o.json);
        String why = o == null || o.why == null || o.why.trim().isEmpty() ? "There is not enough on the phone to draw this yet." : o.why.trim();
        return LightData.miss(r.id, r.tab, "Not enough yet", why);
    }
    /** JSON that may stand inside a script tag. */
    static String safe(String j) { return j.replace("<", "\\u003c").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029"); }
    // 0.155.0 LIGHT6 begin
    /** True when the start of a page's file says there is nothing to draw yet: its tab is written quietly. */
    static boolean quiet(String head) { int i = head == null ? -1 : head.indexOf("\"ok\":"); return i >= 0 && head.startsWith("false", i + 5); }
    /** html() for a page that also uses kit.js: textScale = the phone's text size, held to 1 .. 1.3. */
    static String html(String page, String x, String glow, String kit, String fontB64, String json, float textScale) {
        float z = !(textScale > 1f) ? 1f : Math.min(1.3f, textScale);
        return html(page, x, glow, fontB64, json).replace("<script src=\"kit.js\"></script>", "<script>window.MGZ=" + z + ";" + kit + "</script>");
    }
    // 0.155.0 LIGHT6 end
    // 0.155.0 LIGHTECG begin
    /** The page's data with the choice it opens on (window.MGP); LightActivity gives a lead name or "". */
    static String pick(String json, String p) { return p == null || !p.matches("[A-Za-z0-9]{1,4}") ? json : json + ";window.MGP=\"" + p + "\""; }
    // 0.155.0 LIGHTECG end

    /** One self-contained page: the scripts, the font and the data are put in, so the WebView asks for no file and no address. A page may name the engine and the font in its own folder or one up
     *  ("../glow.js"), and may leave out x.js and the data's place (&lt;!--MG--&gt;): both then go in front of its first script. */
    static String html(String page, String x, String glow, String fontB64, String json) {
        String h = page.replace("\"../", "\"").replace("url(../", "url(").replace("<!--MG-->", ""), mg = "<script>window.MG=" + json + ";</script>";
        h = h.replace("<script src=\"x.js\"></script>", "").replace("url(font.woff)", "url(data:font/woff;base64," + fontB64 + ")");
        int i = h.indexOf("<script"); if (i < 0) i = h.length();
        return h.substring(0, i) + mg + "<script>" + x + "</script>" + h.substring(i).replace("<script src=\"glow.js\"></script>", "<script>" + glow + "</script>");
    }
}
