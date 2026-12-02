package com.abdo.livetv;

import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

/* Fallback schedule: ESPN public soccer scoreboard (English data, arabized for major teams/leagues). */
public class Espn implements Matches.Src {
    static final Map<String, String> TEAMS = new HashMap<>();
    static void t(String en, String ar) { TEAMS.put(en.toLowerCase(Locale.ROOT), ar); }
    static {
        t("arsenal","أرسنال"); t("chelsea","تشيلسي"); t("liverpool","ليفربول"); t("manchester city","مانشستر سيتي");
        t("manchester united","مانشستر يونايتد"); t("tottenham hotspur","توتنهام"); t("tottenham","توتنهام");
        t("newcastle united","نيوكاسل"); t("aston villa","أستون فيلا"); t("brighton & hove albion","برايتون"); t("brighton","برايتون");
        t("west ham united","وست هام"); t("everton","إيفرتون"); t("brentford","برينتفورد"); t("fulham","فولهام");
        t("crystal palace","كريستال بالاس"); t("wolverhampton wanderers","ولفرهامبتون"); t("wolves","ولفرهامبتون");
        t("nottingham forest","نوتنغهام فورست"); t("bournemouth","بورنموث"); t("afc bournemouth","بورنموث");
        t("leicester city","ليستر سيتي"); t("ipswich town","إيبسويتش"); t("southampton","ساوثهامبتون");
        t("leeds united","ليدز يونايتد"); t("sunderland","سندرلاند"); t("burnley","بيرنلي");
        t("real madrid","ريال مدريد"); t("barcelona","برشلونة"); t("atletico madrid","أتلتيكو مدريد"); t("atlético madrid","أتلتيكو مدريد");
        t("sevilla","إشبيلية"); t("valencia","فالنسيا"); t("villarreal","فياريال"); t("real sociedad","ريال سوسيداد");
        t("real betis","ريال بيتيس"); t("athletic club","أتلتيك بلباو"); t("athletic bilbao","أتلتيك بلباو"); t("girona","جيرونا");
        t("inter milan","إنتر ميلان"); t("inter","إنتر ميلان"); t("ac milan","ميلان"); t("milan","ميلان"); t("juventus","يوفنتوس");
        t("napoli","نابولي"); t("as roma","روما"); t("roma","روما"); t("lazio","لاتسيو"); t("atalanta","أتالانتا");
        t("fiorentina","فيورنتينا"); t("torino","تورينو"); t("bologna","بولونيا");
        t("bayern munich","بايرن ميونخ"); t("borussia dortmund","بوروسيا دورتموند"); t("dortmund","بوروسيا دورتموند");
        t("bayer leverkusen","باير ليفركوزن"); t("rb leipzig","لايبزيغ"); t("eintracht frankfurt","آينتراخت فرانكفورت");
        t("paris saint-germain","باريس سان جيرمان"); t("psg","باريس سان جيرمان"); t("marseille","مارسيليا"); t("olympique marseille","مارسيليا");
        t("lyon","ليون"); t("olympique lyon","ليون"); t("monaco","موناكو"); t("as monaco","موناكو"); t("lille","ليل");
        t("al ahly","الأهلي"); t("zamalek","الزمالك"); t("pyramids","بيراميدز"); t("pyramids fc","بيراميدز");
        t("ismaily","الإسماعيلي"); t("al masry","المصري"); t("al ittihad alexandria","الاتحاد السكندري"); t("smouha","سموحة");
        t("enppi","إنبي"); t("ceramica cleopatra","سيراميكا كليوباترا"); t("zed fc","زد"); t("zed","زد"); t("pharco","فاركو");
        t("national bank of egypt","البنك الأهلي"); t("talaea el gaish","طلائع الجيش"); t("modern sport","مودرن سبورت");
        t("petrojet","بتروجيت"); t("ghazl el mahalla","غزل المحلة"); t("wadi degla","وادي دجلة"); t("el gouna","الجونة");
        t("al mokawloon","المقاولون العرب"); t("arab contractors","المقاولون العرب"); t("haras el hodoud","حرس الحدود");
        t("al-hilal","الهلال"); t("al hilal","الهلال"); t("al-nassr","النصر"); t("al nassr","النصر"); t("al-ahli","الأهلي السعودي");
        t("al-ittihad","الاتحاد"); t("al shabab","الشباب"); t("al taawoun","التعاون"); t("al ettifaq","الاتفاق"); t("al fayha","الفيحاء");
        t("egypt","مصر"); t("saudi arabia","السعودية"); t("morocco","المغرب"); t("algeria","الجزائر"); t("tunisia","تونس");
        t("qatar","قطر"); t("united arab emirates","الإمارات"); t("iraq","العراق"); t("jordan","الأردن"); t("kuwait","الكويت");
        t("argentina","الأرجنتين"); t("brazil","البرازيل"); t("france","فرنسا"); t("germany","ألمانيا"); t("spain","إسبانيا");
        t("england","إنجلترا"); t("italy","إيطاليا"); t("portugal","البرتغال"); t("netherlands","هولندا"); t("belgium","بلجيكا");
        t("croatia","كرواتيا"); t("uruguay","أوروغواي"); t("senegal","السنغال"); t("nigeria","نيجيريا"); t("cameroon","الكاميرون");
        t("ghana","غانا"); t("ivory coast","ساحل العاج"); t("mali","مالي"); t("burkina faso","بوركينا فاسو"); t("south africa","جنوب أفريقيا");
        t("columbus crew","كولومبوس كرو"); t("inter miami","إنتر ميامي"); t("inter miami cf","إنتر ميامي");
    }
    static final String[][] LEAGUES = {
        {"premier league","الدوري الإنجليزي"},{"fa cup","كأس الاتحاد الإنجليزي"},{"league cup","كأس الرابطة الإنجليزية"},
        {"laliga","الدوري الإسباني"},{"la liga","الدوري الإسباني"},{"copa del rey","كأس ملك إسبانيا"},
        {"serie a","الدوري الإيطالي"},{"coppa italia","كأس إيطاليا"},{"bundesliga","الدوري الألماني"},{"dfb-pokal","كأس ألمانيا"},{"german cup","كأس ألمانيا"},
        {"ligue 1","الدوري الفرنسي"},{"coupe de france","كأس فرنسا"},
        {"champions league","دوري الأبطال"},{"europa league","الدوري الأوروبي"},{"conference league","دوري المؤتمر"},
        {"egyptian","الدوري المصري"},{"saudi","الدوري السعودي"},{"world cup","كأس العالم"},{"friendly","مباريات ودية"},
        {"eredivisie","الدوري الهولندي"},{"knvb","كأس هولندا"},{"liga portugal","الدوري البرتغالي"},{"primeira","الدوري البرتغالي"},
        {"mls","الدوري الأمريكي"},{"afc champions","دوري أبطال آسيا"},{"caf champions","دوري أبطال أفريقيا"},
        {"brasileiro","الدوري البرازيلي"},{"brazil","الدوري البرازيلي"},{"argentin","الدوري الأرجنتيني"},
        {"libertadores","كوبا ليبرتادوريس"},{"super cup","السوبر"},{"copa america","كوبا أمريكا"},{"liga mx","الدوري المكسيكي"},
    };

    static String team(String en) {
        if (en == null) return "";
        String v = TEAMS.get(en.toLowerCase(Locale.ROOT));
        return v != null ? v : en;
    }

    static String league(String name, String slug) {
        String hay = ((name == null ? "" : name) + " " + (slug == null ? "" : slug)).toLowerCase(Locale.ROOT);
        for (String[] p : LEAGUES) if (hay.contains(p[0])) return p[1];
        return name != null && !name.isEmpty() ? name : "بطولات أخرى";
    }

    public List<Matches.M> load(int y, int m, int d) throws Exception {
        String ymd = String.format(Locale.US, "%04d%02d%02d", y, m, d);
        String js = Net.get("https://site.api.espn.com/apis/site/v2/sports/soccer/all/scoreboard?dates=" + ymd + "&limit=500");
        JSONObject root = new JSONObject(js);
        JSONArray events = root.optJSONArray("events");
        List<Matches.M> out = new ArrayList<>();
        if (events == null) return out;
        SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US);
        in.setTimeZone(TimeZone.getTimeZone("UTC"));
        SimpleDateFormat tf = new SimpleDateFormat("HH:mm", Locale.US);
        tf.setTimeZone(TimeZone.getDefault());
        for (int i = 0; i < events.length(); i++) {
            JSONObject e = events.getJSONObject(i);
            JSONArray comps = e.optJSONArray("competitions");
            if (comps == null || comps.length() == 0) continue;
            JSONObject c = comps.getJSONObject(0);
            Matches.M mm = new Matches.M();
            mm.league = league(c.optString("altGameNote", null), e.optJSONObject("season") != null ? e.optJSONObject("season").optString("slug") : "");
            JSONArray teams = c.optJSONArray("competitors");
            if (teams == null) continue;
            for (int k = 0; k < teams.length(); k++) {
                JSONObject cp = teams.getJSONObject(k);
                JSONObject team = cp.optJSONObject("team");
                String nm = team != null ? team.optString("displayName") : "";
                String logo = team != null ? team.optString("logo") : "";
                if ("home".equals(cp.optString("homeAway"))) {
                    mm.home = team(nm); mm.homeLogo = logo; mm.scoreH = cp.optString("score", "");
                } else {
                    mm.away = team(nm); mm.awayLogo = logo; mm.scoreA = cp.optString("score", "");
                }
            }
            JSONObject st = c.optJSONObject("status");
            if (st != null) {
                JSONObject ty = st.optJSONObject("type");
                if (ty != null) {
                    String state = ty.optString("state");
                    mm.status = "pre".equals(state) ? "لم تبدأ" : "in".equals(state) ? "مباشر" : "انتهت";
                    if ("pre".equals(state)) { mm.scoreH = "-"; mm.scoreA = "-"; }
                }
            }
            try { mm.time = tf.format(in.parse(c.optString("date"))); } catch (Exception ignored) {}
            JSONObject venue = c.optJSONObject("venue");
            if (venue != null) mm.venue = venue.optString("fullName", "");
            JSONArray br = c.optJSONArray("broadcasts");
            if (br != null && br.length() > 0) {
                JSONArray names = br.getJSONObject(0).optJSONArray("names");
                if (names != null && names.length() > 0) mm.channel = names.join("، ").replace("\"", "");
            }
            mm.source = "espn"; mm.id = e.optString("id");
            out.add(mm);
        }
        return out;
    }
}
