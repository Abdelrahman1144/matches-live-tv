package com.abdo.livetv;

import android.content.Context;
import java.util.*;

public class Data {
    public static final String PLAYLIST_URL = "https://iptv-org.github.io/iptv/index.m3u";

    public static class Ch {
        public String name, logo, url, ua, ref, group = "", country = "";
        public boolean geo, part;
        public String nA, nB; // cached normalized names for matching
        public String disp() { String a = Arab.arabize(name); return a != null ? a : name; }
    }

    public static List<Ch> all = new ArrayList<>();
    public static boolean loaded = false;

    public interface Cb { void done(boolean ok); }

    public static void load(final Context c, final boolean force, final Cb cb) {
        new Thread(() -> {
            String text = Net.cachedGet(c, "playlist.m3u", PLAYLIST_URL, force || !loaded);
            boolean ok = false;
            if (text != null) {
                List<Ch> list = parse(text);
                mergeEgypt(c, list, force || !loaded);
                if (!list.isEmpty()) { all = list; loaded = true; ok = true; }
            }
            final boolean fok = ok;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> cb.done(fok));
        }).start();
    }

    /* Extra Egyptian channels: iptv-org country file (tags channels the id-based detection missed)
       and the Egypt group of Free-TV/IPTV (runtime download only). */
    static void mergeEgypt(Context c, List<Ch> list, boolean force) {
        try {
            Map<String, Ch> byUrl = new HashMap<>();
            for (Ch x : list) byUrl.put(x.url, x);
            String eg = Net.cachedGet(c, "eg.m3u", "https://iptv-org.github.io/iptv/countries/eg.m3u", force);
            if (eg != null) {
                for (Ch x : parse(eg)) {
                    Ch ex = byUrl.get(x.url);
                    if (ex != null) ex.country = "eg";
                    else { x.country = "eg"; list.add(x); byUrl.put(x.url, x); }
                }
            }
            String ft = Net.cachedGet(c, "freetv.m3u8", "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8", force);
            if (ft != null) {
                for (Ch x : parse(ft)) {
                    if (!"Egypt".equals(x.group)) continue;
                    Ch ex = byUrl.get(x.url);
                    if (ex != null) { ex.country = "eg"; continue; }
                    x.country = "eg"; x.group = "General"; list.add(x); byUrl.put(x.url, x);
                }
            }
        } catch (Exception ignored) {}
    }

    public static List<Ch> parse(String text) {
        List<Ch> out = new ArrayList<>();
        String[] lines = text.split("\n");
        Ch cur = null; String pendingUa = null;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.startsWith("#EXTINF")) {
                cur = new Ch();
                cur.logo = attr(line, "tvg-logo");
                cur.group = attr(line, "group-title");
                String rf = attr(line, "http-referrer"); if (!rf.isEmpty()) cur.ref = rf;
                String id = attr(line, "tvg-id");
                cur.country = countryOf(id);
                int comma = line.indexOf(',');
                cur.name = comma >= 0 ? line.substring(comma + 1).trim() : line;
                String lo = cur.name.toLowerCase(Locale.ROOT);
                cur.geo = lo.contains("[geo-blocked]"); cur.part = lo.contains("[not 24/7]");
                cur.name = cur.name.replaceAll("\\s*\\[[^\\]]*\\]", "").replaceAll("\\s*\\(\\d{3,4}[pi]\\)", "").trim();
                if (pendingUa != null) { cur.ua = pendingUa; pendingUa = null; }
            } else if (line.startsWith("#EXTVLCOPT:http-user-agent=")) {
                pendingUa = line.substring("#EXTVLCOPT:http-user-agent=".length()).trim();
            } else if (!line.startsWith("#") && !line.isEmpty() && cur != null) {
                cur.url = line;
                if (!Arab.isAdult(cur.name) && !Arab.isAdult(cur.group) && !Arab.isTest(cur.name)) out.add(cur);
                cur = null;
            }
        }
        return out;
    }

    static String attr(String line, String key) {
        String k = key + "=\"";
        int i = line.indexOf(k);
        if (i < 0) return "";
        int j = line.indexOf('"', i + k.length());
        return j < 0 ? "" : line.substring(i + k.length(), j);
    }

    public static String countryOf(String tvgId) {
        if (tvgId == null) return "";
        int at = tvgId.indexOf('@');
        String base = at > 0 ? tvgId.substring(0, at) : tvgId;
        int dot = base.lastIndexOf('.');
        if (dot < 0 || dot == base.length() - 1) return "";
        String cc = base.substring(dot + 1).toLowerCase(Locale.ROOT);
        return cc.matches("[a-z]{2}") ? cc : "";
    }

    /* networks: arabic name, regex on channel name */
    public static final String[][] NETS = {
        {"روتانا", "rotana|روتانا"}, {"MBC", "\\bmbc|ام بي سي"}, {"النيل", "^nile |نايل|النيل"},
        {"ON", "^on (tv|drama|e|sport|live)|^on$|^ON "}, {"CBC", "^cbc( |$)(?!news|sport|television|tv8)|^cbc$"},
        {"DMC", "^dmc"}, {"LBC", "^lbc"}, {"الرسالة", "resalah|risala|الرسالة"},
        {"الجزيرة", "jazeera|الجزيرة"}, {"السعودية / SBC", "saudi|sbc|ksa|السعودية"},
        {"الإمارات (دبي / أبوظبي / الشارقة)", "dubai|abu dhabi|sharjah|دبي|أبوظبي|الشارقة"}
    };
    public static List<Ch> network(int i) {
        List<Ch> o = new ArrayList<>();
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(NETS[i][1], java.util.regex.Pattern.CASE_INSENSITIVE);
        for (Ch c : all) if (p.matcher(c.name).find() && !c.name.toLowerCase(Locale.ROOT).contains("radio") && !c.name.toLowerCase(Locale.ROOT).contains("canada") && !c.name.contains("CBC Television")) o.add(c);
        return o;
    }
    public static boolean isSports(Ch c) { return c.group.toLowerCase(Locale.ROOT).contains("sport"); }

    /* country code -> [arabic name, order group 0=arab 1=west 2=rest] */
    static final Map<String, String[]> CC = new HashMap<>();
    static void cc(String code, String ar, int g) { CC.put(code, new String[]{ar, String.valueOf(g)}); }
    static {
        cc("eg","مصر",0); cc("sa","السعودية",0); cc("ae","الإمارات",0); cc("qa","قطر",0); cc("kw","الكويت",0);
        cc("bh","البحرين",0); cc("om","عمان",0); cc("ye","اليمن",0); cc("iq","العراق",0); cc("jo","الأردن",0);
        cc("ps","فلسطين",0); cc("lb","لبنان",0); cc("sy","سوريا",0); cc("ly","ليبيا",0); cc("tn","تونس",0);
        cc("dz","الجزائر",0); cc("ma","المغرب",0); cc("sd","السودان",0); cc("mr","موريتانيا",0); cc("so","الصومال",0);
        cc("us","أمريكا",1); cc("gb","بريطانيا",1); cc("fr","فرنسا",1); cc("de","ألمانيا",1); cc("es","إسبانيا",1);
        cc("it","إيطاليا",1); cc("pt","البرتغال",1); cc("nl","هولندا",1); cc("be","بلجيكا",1); cc("ch","سويسرا",1);
        cc("at","النمسا",1); cc("se","السويد",1); cc("no","النرويج",1); cc("dk","الدنمارك",1); cc("fi","فنلندا",1);
        cc("ie","أيرلندا",1); cc("gr","اليونان",1); cc("pl","بولندا",1); cc("cz","التشيك",1); cc("ro","رومانيا",1);
        cc("ua","أوكرانيا",1); cc("ru","روسيا",1); cc("tr","تركيا",1); cc("il","إسرائيل",1); cc("ca","كندا",1);
        cc("au","أستراليا",2); cc("nz","نيوزيلندا",2); cc("in","الهند",2); cc("pk","باكستان",2); cc("bd","بنغلاديش",2);
        cc("id","إندونيسيا",2); cc("my","ماليزيا",2); cc("th","تايلاند",2); cc("vn","فيتنام",2); cc("ph","الفلبين",2);
        cc("jp","اليابان",2); cc("kr","كوريا الجنوبية",2); cc("cn","الصين",2); cc("hk","هونغ كونغ",2); cc("tw","تايوان",2);
        cc("ir","إيران",2); cc("af","أفغانستان",2); cc("br","البرازيل",2); cc("ar","الأرجنتين",2); cc("mx","المكسيك",2);
        cc("cl","تشيلي",2); cc("co","كولومبيا",2); cc("pe","بيرو",2); cc("ve","فنزويلا",2); cc("za","جنوب أفريقيا",2);
        cc("ng","نيجيريا",2); cc("ke","كينيا",2); cc("gh","غانا",2); cc("sn","السنغال",2); cc("ci","ساحل العاج",2);
        cc("cm","الكاميرون",2); cc("al","ألبانيا",2); cc("bg","بلغاريا",2); cc("hu","المجر",2); cc("sk","سلوفاكيا",2);
        cc("si","سلوفينيا",2); cc("hr","كرواتيا",2); cc("rs","صربيا",2); cc("ge","جورجيا",2); cc("am","أرمينيا",2);
        cc("az","أذربيجان",2); cc("kz","كازاخستان",2); cc("mt","مالطا",2); cc("cy","قبرص",2); cc("is","أيسلندا",2);
        cc("lu","لوكسمبورغ",2); cc("ee","إستونيا",2); cc("lv","لاتفيا",2); cc("lt","ليتوانيا",2); cc("md","مولدوفا",2);
    }

    public static String countryAr(String code) {
        if (code == null || code.isEmpty()) return "أخرى";
        String[] v = CC.get(code);
        return v != null ? v[0] : code.toUpperCase(Locale.ROOT);
    }

    public static int countryGroup(String code) {
        String[] v = CC.get(code);
        return v != null ? Integer.parseInt(v[1]) : 2;
    }

    public static String flagUrl(String code) { return "https://flagcdn.com/w160/" + code + ".png"; }

    static final Map<String, String> CATS = new HashMap<>();
    static {
        CATS.put("sports","رياضة"); CATS.put("news","أخبار"); CATS.put("movies","أفلام"); CATS.put("series","مسلسلات");
        CATS.put("kids","أطفال"); CATS.put("music","موسيقى"); CATS.put("entertainment","ترفيه"); CATS.put("general","عام");
        CATS.put("documentary","وثائقي"); CATS.put("religious","ديني"); CATS.put("cooking","طبخ"); CATS.put("travel","سفر");
        CATS.put("shop","تسوق"); CATS.put("business","أعمال"); CATS.put("weather","طقس"); CATS.put("animation","رسوم متحركة");
        CATS.put("comedy","كوميديا"); CATS.put("culture","ثقافة"); CATS.put("education","تعليم"); CATS.put("family","عائلي");
        CATS.put("lifestyle","لايف ستايل"); CATS.put("science","علوم"); CATS.put("outdoor","هواء طلق"); CATS.put("auto","سيارات");
        CATS.put("classic","كلاسيك"); CATS.put("gaming","ألعاب"); CATS.put("interactive","تفاعلي"); CATS.put("legislative","برلمان");
        CATS.put("relax","استرخاء"); CATS.put("xxx","للكبار");
    }

    public static String catAr(String group) {
        if (group == null || group.isEmpty()) return "أخرى";
        String g = group.toLowerCase(Locale.ROOT).trim();
        String v = CATS.get(g);
        if (v != null) return v;
        if (g.contains(";")) {
            String[] parts = g.split(";");
            StringBuilder sb = new StringBuilder();
            for (String p : parts) {
                String t = CATS.get(p.trim());
                if (sb.length() > 0) sb.append("، ");
                sb.append(t != null ? t : p.trim());
            }
            return sb.toString();
        }
        return group;
    }
}
