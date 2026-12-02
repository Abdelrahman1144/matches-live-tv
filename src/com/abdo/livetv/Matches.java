package com.abdo.livetv;

import java.util.*;

public class Matches {
    public static class M {
        public String league = "", home = "", away = "", homeLogo = "", awayLogo = "";
        public String scoreH = "", scoreA = "", status = "", time = "", channel = "", round = "", venue = "";
        public String source = "", id = "";
    }

    public interface Src { List<M> load(int year, int month, int day) throws Exception; }

    /* Try Yallakora first (Arabic, channels), fall back to ESPN. */
    public static List<M> load(int y, int m, int d) {
        try {
            return new Espn().load(y, m, d);
        } catch (Exception e) { return new ArrayList<>(); }
    }

    public static List<M> fromJson(String js) {
        List<M> out = new ArrayList<>();
        try {
            org.json.JSONArray a = new org.json.JSONArray(js);
            for (int i = 0; i < a.length(); i++) {
                org.json.JSONObject o = a.getJSONObject(i);
                M mm = new M();
                mm.league = o.optString("league"); mm.home = o.optString("home"); mm.away = o.optString("away");
                mm.homeLogo = o.optString("homeLogo"); mm.awayLogo = o.optString("awayLogo");
                mm.scoreH = o.optString("scoreH"); mm.scoreA = o.optString("scoreA");
                mm.status = o.optString("status"); mm.time = o.optString("time");
                mm.venue = o.optString("venue"); mm.channel = o.optString("channel"); mm.round = o.optString("round"); mm.source = "yallakora"; mm.id = o.optString("id");
                out.add(mm);
            }
        } catch (Exception ignored) {}
        return out;
    }

    public static String toJson(List<M> l) {
        org.json.JSONArray a = new org.json.JSONArray();
        try {
            for (M m : l) {
                org.json.JSONObject o = new org.json.JSONObject();
                o.put("league", m.league); o.put("home", m.home); o.put("away", m.away);
                o.put("homeLogo", m.homeLogo); o.put("awayLogo", m.awayLogo);
                o.put("scoreH", m.scoreH); o.put("scoreA", m.scoreA); o.put("status", m.status);
                o.put("time", m.time); o.put("venue", m.venue); o.put("channel", m.channel); o.put("round", m.round); o.put("id", m.id);
                a.put(o);
            }
        } catch (Exception ignored) {}
        return a.toString();
    }

    public static String fmtTime(String hhmm) {
        try {
            String[] p = hhmm.trim().split(":");
            int h = Integer.parseInt(p[0]);
            String suf = h >= 12 ? "م" : "ص";
            int h12 = h % 12; if (h12 == 0) h12 = 12;
            return h12 + ":" + p[1] + " " + suf;
        } catch (Exception e) { return hhmm; }
    }
}
