package com.noop.mgecg;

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

    /** One self-contained page: the scripts, the font and the data are put in, so the WebView asks for no file and no address. A page may name the engine and the font in its own folder or one up
     *  ("../glow.js"), and may leave out x.js and the data's place (&lt;!--MG--&gt;): both then go in front of its first script. */
    static String html(String page, String x, String glow, String fontB64, String json) {
        String h = page.replace("\"../", "\"").replace("url(../", "url(").replace("<!--MG-->", ""), mg = "<script>window.MG=" + json + ";</script>";
        h = h.replace("<script src=\"x.js\"></script>", "").replace("url(font.woff)", "url(data:font/woff;base64," + fontB64 + ")");
        int i = h.indexOf("<script"); if (i < 0) i = h.length();
        return h.substring(0, i) + mg + "<script>" + x + "</script>" + h.substring(i).replace("<script src=\"glow.js\"></script>", "<script>" + glow + "</script>");
    }
}
