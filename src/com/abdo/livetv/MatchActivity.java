package com.abdo.livetv;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;
import org.json.*;

public class MatchActivity extends Activity {
    String ymd, id, home, away, homeLogo, awayLogo, league, venue, time, round, channel, status, scoreH, scoreA;
    JSONObject data;
    boolean loading = true, failed;
    int tab = 0;
    LinearLayout body, tabsRow, scoreBox;
    TextView[] tabViews = new TextView[3];
    Handler hand = new Handler();
    boolean alive = true;
    String state = "";
    boolean animatedOnce;
    final Map<String, Data.Ch> chMap = new HashMap<>();
    boolean chReady, swap;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.apply(this);
        Theme.applyWindow(this);
        Intent in = getIntent();
        id = in.getStringExtra("id"); ymd = s(in, "ymd"); home = s(in, "home"); away = s(in, "away");
        homeLogo = s(in, "homeLogo"); awayLogo = s(in, "awayLogo"); league = s(in, "league");
        venue = s(in, "venue"); time = s(in, "time"); round = s(in, "round"); channel = s(in, "channel");
        status = s(in, "status"); scoreH = s(in, "scoreH"); scoreA = s(in, "scoreA");

        final LinearLayout base = new LinearLayout(this);
        base.setOrientation(LinearLayout.VERTICAL);
        Theme.applyBackground(base);

        final LinearLayout head = Ui.row(this);
        head.setBackgroundColor(Theme.PUR);
        head.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        ImageView back = Ui.icon(this, R.drawable.ic_close, 26);
        back.setPadding(Ui.dp(this, 7), Ui.dp(this, 7), Ui.dp(this, 7), Ui.dp(this, 7));
        back.setOnClickListener(v -> finish());
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        TextView ttl = Ui.tv(this, league.isEmpty() ? "تفاصيل المباراة" : league, 16, 0xFFFFFFFF, true);
        ttl.setGravity(Gravity.CENTER);
        head.addView(ttl, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(Ui.space(this, 44, 1));
        base.addView(head, new LinearLayout.LayoutParams(-1, Ui.dp(this, 48)));

        scoreBox = new LinearLayout(this);
        scoreBox.setOrientation(LinearLayout.VERTICAL);
        base.addView(scoreBox, new LinearLayout.LayoutParams(-1, -2));

        tabsRow = Ui.row(this);
        tabsRow.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 6));
        String[] names = {"نظرة عامة", "التشكيلة", "الإحصائيات"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            TextView t = Ui.tv(this, names[i], 14, Theme.PUR, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
            t.setLayoutParams(lp);
            t.setOnClickListener(v -> { tab = k; animatedOnce = false; render(); });
            tabViews[i] = t; tabsRow.addView(t);
        }
        tabsRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        base.addView(tabsRow);

        ScrollView sv = new ScrollView(this);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 24));
        sv.addView(body, new ViewGroup.LayoutParams(-1, -2));
        base.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        FrameLayout root = new FrameLayout(this);
        root.addView(base);
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            int top = ins.getSystemWindowInsetTop(), bot = ins.getSystemWindowInsetBottom();
            head.setPadding(Ui.dp(this, 4), top, Ui.dp(this, 4), 0);
            head.setLayoutParams(new LinearLayout.LayoutParams(-1, Ui.dp(this, 48) + top));
            base.setPadding(0, 0, 0, bot);
            return ins;
        });
        setContentView(root);
        render();
        fetch();
        resolveChannels();
    }

    void resolveChannels() {
        final List<String> names = new ArrayList<>();
        for (String p0 : channel.split("[،,/+&]|\\s-\\s")) if (!p0.trim().isEmpty()) names.add(p0.trim());
        new Thread(() -> {
            final Map<String, Data.Ch> r = new HashMap<>();
            for (String n : names) { Data.Ch c = MainActivity.findChannel(n); if (c != null) r.put(n, c); }
            runOnUiThread(() -> { chMap.putAll(r); chReady = true; if (alive && tab == 0) render(); });
        }).start();
    }

    String s(Intent i, String k) { String v = i.getStringExtra(k); return v == null ? "" : v; }

    /* ---------- data ---------- */
    void fetch() {
        new Thread(() -> {
            try {
                if (id == null || id.isEmpty()) resolveId();
                if (id == null || id.isEmpty()) { runOnUiThread(() -> { loading = false; if (data == null) failed = true; render(); }); return; }
                String js = Net.get("https://site.api.espn.com/apis/site/v2/sports/soccer/all/summary?event=" + id);
                final JSONObject j = new JSONObject(js);
                runOnUiThread(() -> { data = j; loading = false; failed = false; readState(); render(); schedule(); });
            } catch (Exception e) {
                runOnUiThread(() -> { loading = false; if (data == null) failed = true; render(); schedule(); });
            }
        }).start();
    }

    static String nrm(String t) {
        if (t == null) return "";
        t = t.replaceAll("[\\u064B-\\u0652\\u0640]", "").replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").replace("ة", "ه").replace("ى", "ي");
        t = t.replaceAll("^نادي\\s+", "").replaceAll("\\s+", "");
        return t.toLowerCase(Locale.ROOT);
    }

    /* Yallakora matches carry no ESPN id: find the ESPN event by team names + kickoff time. Runs in the background. */
    void resolveId() throws Exception {
        if (ymd == null || ymd.length() < 10) return;
        String[] dp = ymd.split("-");
        Calendar cal = Calendar.getInstance();
        cal.set(toInt(dp[0]), toInt(dp[1]) - 1, toInt(dp[2]), 12, 0, 0);
        int[] shifts = {0, -1, 1};
        String nh = nrm(home), na = nrm(away);
        java.text.SimpleDateFormat in = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US);
        in.setTimeZone(TimeZone.getTimeZone("UTC"));
        java.text.SimpleDateFormat tf = new java.text.SimpleDateFormat("HH:mm", Locale.US);
        for (int sh : shifts) {
            Calendar c2 = (Calendar) cal.clone(); c2.add(Calendar.DAY_OF_MONTH, sh);
            String d8 = String.format(Locale.US, "%04d%02d%02d", c2.get(Calendar.YEAR), c2.get(Calendar.MONTH) + 1, c2.get(Calendar.DAY_OF_MONTH));
            JSONArray evs = new JSONObject(Net.get("https://site.api.espn.com/apis/site/v2/sports/soccer/all/scoreboard?dates=" + d8 + "&limit=500")).optJSONArray("events");
            if (evs == null) continue;
            String bestId = null; boolean bestSwap = false; int best = 0;
            for (int i = 0; i < evs.length(); i++) {
                JSONObject e = evs.getJSONObject(i);
                JSONArray comps = e.optJSONArray("competitions");
                if (comps == null || comps.length() == 0) continue;
                JSONObject c = comps.getJSONObject(0);
                JSONArray cps = c.optJSONArray("competitors");
                if (cps == null) continue;
                String eh = "", ea = "";
                for (int k = 0; k < cps.length(); k++) {
                    JSONObject cp = cps.getJSONObject(k);
                    String en = cp.getJSONObject("team").optString("displayName").replaceAll("\\s+U\\d+$", "").replaceAll("\\s+Women$", "");
                    String ar = nrm(Espn.team(en));
                    if ("home".equals(cp.optString("homeAway"))) eh = ar; else ea = ar;
                }
                boolean same = eh.equals(nh) && ea.equals(na), flip = eh.equals(na) && ea.equals(nh);
                int hit = (same || flip) ? 2 : (eh.equals(nh) || ea.equals(na) || eh.equals(na) || ea.equals(nh)) ? 1 : 0;
                if (hit == 0) continue;
                boolean timeOk = false;
                try {
                    Date dt = in.parse(c.optString("date"));
                    String[] a = tf.format(dt).split(":"), b = time.split(":");
                    int dm = Math.abs((toInt(a[0]) * 60 + toInt(a[1])) - (toInt(b[0].trim()) * 60 + toInt(b[1].trim())));
                    timeOk = dm <= 30;
                } catch (Exception ignored) {}
                if (hit == 1 && !timeOk) continue;
                int score = hit * 2 + (timeOk ? 1 : 0);
                if (score > best) { best = score; bestId = e.optString("id"); bestSwap = flip || (!same && (eh.equals(na) || ea.equals(nh))); }
            }
            if (bestId != null) { id = bestId; swap = bestSwap; return; }
        }
    }

    void readState() {
        try {
            JSONObject c = data.getJSONObject("header").getJSONArray("competitions").getJSONObject(0);
            state = c.getJSONObject("status").getJSONObject("type").optString("state");
        } catch (Exception ignored) {}
    }

    void schedule() {
        if (!alive || "post".equals(state)) return;
        hand.removeCallbacksAndMessages(null);
        hand.postDelayed(this::fetch, "in".equals(state) ? 30000 : 60000);
    }

    protected void onDestroy() { super.onDestroy(); alive = false; hand.removeCallbacksAndMessages(null); }

    /* ---------- render ---------- */
    void render() {
        for (int i = 0; i < 3; i++) {
            tabViews[i].setBackground(Ui.round(i == tab ? Theme.PUR : Theme.FIELD, 10, this));
            tabViews[i].setTextColor(i == tab ? 0xFFFFFFFF : Theme.PUR);
        }
        renderScore();
        body.removeAllViews();
        if (tab == 0) renderOverview();
        else if (tab == 1) renderLineups();
        else renderStats();
    }

    ImageView logoView(String url, String nm, int dp) {
        ImageView v = new ImageView(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, dp), Ui.dp(this, dp)));
        v.setPadding(Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3));
        LogoCache.into(v, url, nm);
        return v;
    }

    String ha(String side) { return swap ? ("home".equals(side) ? "away" : "home") : side; }

    String liveScore(String homeAway) {
        try {
            JSONArray cs = data.getJSONObject("header").getJSONArray("competitions").getJSONObject(0).getJSONArray("competitors");
            for (int i = 0; i < cs.length(); i++) if (homeAway.equals(cs.getJSONObject(i).optString("homeAway"))) {
                String sc = cs.getJSONObject(i).optString("score", "");
                if (!sc.isEmpty()) return sc;
            }
        } catch (Exception ignored) {}
        return null;
    }

    String statusText() {
        if (data != null) {
            try {
                JSONObject st = data.getJSONObject("header").getJSONArray("competitions").getJSONObject(0).getJSONObject("status");
                String s0 = st.getJSONObject("type").optString("state");
                if ("in".equals(s0)) { String dc = st.optString("displayClock", ""); return "مباشر " + dc; }
                if ("post".equals(s0)) return "انتهت";
                if ("pre".equals(s0)) return "لم تبدأ";
            } catch (Exception ignored) {}
        }
        return status.isEmpty() ? "" : status;
    }

    void renderScore() {
        scoreBox.removeAllViews();
        LinearLayout r = Ui.row(this);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        r.setPadding(Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 6));
        // visual: away (left) ... home (right), same as the match card
        r.addView(teamCol(awayLogo, away));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER);
        String a = data != null && liveScore(ha("away")) != null ? liveScore(ha("away")) : scoreA;
        String h = data != null && liveScore(ha("home")) != null ? liveScore(ha("home")) : scoreH;
        String stt = statusText();
        boolean pre = stt.contains("لم") || a.equals("-");
        TextView sc = Ui.tv(this, pre ? Matches.fmtTime(time) : a + " - " + h, pre ? 20 : 28, Theme.TXT, true);
        sc.setGravity(Gravity.CENTER);
        mid.addView(sc);
        boolean live = stt.contains("مباشر");
        TextView stv = Ui.tv(this, stt, 12, live ? Theme.RED : Theme.MUT, true);
        stv.setBackground(Ui.round(live ? Theme.ERROR_BG : Theme.FIELD, 8, this));
        stv.setPadding(Ui.dp(this, 10), Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 2));
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2);
        sl.topMargin = Ui.dp(this, 4);
        mid.addView(stv, sl);
        r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(teamCol(homeLogo, home));
        scoreBox.addView(r);
    }

    View teamCol(String logo, String name) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 100), -2));
        c.addView(logoView(logo, name, 56));
        TextView t = Ui.tv(this, name, 13, Theme.PUR, true);
        t.setGravity(Gravity.CENTER); t.setMaxLines(2);
        c.addView(t);
        return c;
    }

    TextView section(String t) {
        TextView v = Ui.tv(this, t, 15, Theme.PUR, true);
        v.setGravity(Gravity.RIGHT);
        v.setPadding(Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 6));
        return v;
    }

    View card(View... kids) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.card(this, Theme.CARD, Theme.LINE, 14));
        c.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        for (View k : kids) c.addView(k);
        c.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return c;
    }

    View info(String label, String value) {
        LinearLayout r = new LinearLayout(this);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        r.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        TextView l = Ui.tv(this, label, 13, Theme.MUT, false);
        l.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 90), -2));
        l.setGravity(Gravity.RIGHT);
        TextView v = Ui.tv(this, value.isEmpty() ? "-" : value, 14, Theme.TXT, true);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        v.setGravity(Gravity.RIGHT);
        r.addView(v); r.addView(l);
        return r;
    }

    String venueName() {
        try { String v = data.getJSONObject("gameInfo").getJSONObject("venue").optString("fullName", ""); if (!v.isEmpty()) return v; } catch (Exception ignored) {}
        return venue;
    }

    String referee() {
        try {
            JSONArray o = data.getJSONObject("gameInfo").optJSONArray("officials");
            if (o != null && o.length() > 0) return o.getJSONObject(0).optString("displayName", "");
        } catch (Exception ignored) {}
        return "";
    }

    void note(String t) {
        TextView n = Ui.tv(this, t, 13, Theme.MUT, false);
        n.setGravity(Gravity.CENTER);
        n.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 20));
        body.addView(n);
    }

    /* ---------- overview ---------- */
    void renderOverview() {
        body.addView(card(info("البطولة", league), info("الاستاد", venueName()), info("الحكم", referee()),
            info("الوقت", Matches.fmtTime(time)), info("الجولة", round)));
        // events
        body.addView(section("أحداث المباراة"));
        List<JSONObject> evs = events();
        if (loading && data == null) note("جاري التحميل...");
        else if (evs.isEmpty()) note(failed ? "تعذر تحميل التفاصيل (لا إنترنت أو غير متاحة لهذه المباراة)" : "لا توجد أحداث بعد");
        else {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            String homeId = teamId(ha("home"));
            for (JSONObject e : evs) box.addView(eventRow(e, homeId));
            body.addView(card(box));
        }
        // channels
        body.addView(section("القنوات الناقلة"));
        boolean any = false;
        for (String p0 : channel.split("[،,/+&]|\\s-\\s")) {
            final String nm = p0.trim();
            if (nm.isEmpty()) continue;
            any = true;
            body.addView(channelCard(nm));
        }
        if (!any) note("لا توجد قنوات ناقلة معلنة");
    }

    View channelCard(final String nm) {
        final Data.Ch ch = chMap.get(nm);
        LinearLayout bt = Ui.row(this);
        bt.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        bt.setBackground(Ui.card(this, ch != null ? Theme.PUR_L : Theme.FIELD, ch != null ? Theme.PUR : Theme.LINE, 12));
        bt.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        bt.setLayoutParams(lp);
        TextView act = Ui.tv(this, ch != null ? "▶ تشغيل الآن" : (chReady ? "غير متوفرة" : "..."), 12, ch != null ? 0xFFFFFFFF : Theme.MUT, true);
        act.setBackground(Ui.round(ch != null ? Theme.PUR : Theme.LINE, 10, this));
        act.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        TextView nmv = Ui.tv(this, ch != null ? ch.disp() : nm, 14, ch != null ? Theme.PUR : Theme.MUT, true);
        nmv.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        nmv.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        ImageView lg = logoView(ch != null ? ch.logo : null, nm, 44);
        ((LinearLayout.LayoutParams) lg.getLayoutParams()).setMargins(Ui.dp(this, 10), 0, 0, 0);
        bt.addView(act); bt.addView(nmv); bt.addView(lg);
        if (ch != null) bt.setOnClickListener(v -> {
            Intent i = new Intent(this, PlayerActivity.class);
            i.putExtra("url", ch.url); i.putExtra("name", ch.disp()); i.putExtra("ua", ch.ua); i.putExtra("ref", ch.ref);
            startActivity(i);
        });
        return bt;
    }

    String teamId(String homeAway) {
        try {
            JSONArray ros = data.getJSONArray("rosters");
            for (int i = 0; i < ros.length(); i++) if (homeAway.equals(ros.getJSONObject(i).optString("homeAway")))
                return ros.getJSONObject(i).getJSONObject("team").optString("id");
        } catch (Exception ignored) {}
        return "";
    }

    List<JSONObject> events() {
        List<JSONObject> out = new ArrayList<>();
        if (data == null) return out;
        JSONArray ke = data.optJSONArray("keyEvents");
        if (ke == null) return out;
        for (int i = 0; i < ke.length(); i++) {
            JSONObject e = ke.optJSONObject(i);
            if (e == null) continue;
            String t = e.optJSONObject("type") != null ? e.optJSONObject("type").optString("type") : "";
            if (t.contains("goal") || t.contains("card") || t.contains("substitution") || t.contains("penalty")) out.add(e);
        }
        return out;
    }

    View eventRow(JSONObject e, String homeId) {
        String t = e.optJSONObject("type").optString("type");
        String icon = t.contains("red") ? "🟥" : t.contains("yellow") ? "🟨" : t.contains("substitution") ? "🔄" : t.contains("own") ? "⚽ (عكسي)" : "⚽";
        if (t.contains("penalty") && t.contains("miss")) icon = "❌";
        String minute = e.optJSONObject("clock") != null ? e.optJSONObject("clock").optString("displayValue") : "";
        String who = "";
        JSONArray ps = e.optJSONArray("participants");
        if (ps != null && ps.length() > 0) {
            JSONObject a0 = ps.optJSONObject(0).optJSONObject("athlete");
            if (a0 != null) who = a0.optString("displayName");
            if (t.contains("substitution") && ps.length() > 1) {
                JSONObject a1 = ps.optJSONObject(1).optJSONObject("athlete");
                if (a1 != null) who = "⬆ " + who + "  ⬇ " + a1.optString("displayName");
            }
        }
        if (who.isEmpty()) who = e.optString("shortText", "");
        String tid = e.optJSONObject("team") != null ? e.optJSONObject("team").optString("id") : "";
        boolean isHome = tid.equals(homeId);
        LinearLayout r = new LinearLayout(this);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
        TextView ic = Ui.tv(this, icon + "  " + who, 13, Theme.TXT, false);
        ic.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        TextView mn = Ui.tv(this, minute, 12, Theme.MUT, true);
        mn.setGravity(Gravity.CENTER);
        mn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 46), -2));
        View gap = new View(this);
        gap.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1));
        if (isHome) { ic.setGravity(Gravity.LEFT); r.addView(gap); r.addView(mn); r.addView(ic); ic.setGravity(Gravity.LEFT); }
        else { ic.setGravity(Gravity.RIGHT); r.addView(ic); r.addView(mn); r.addView(gap); }
        return r;
    }

    /* ---------- lineups ---------- */
    static class P { float x, y; String num, name; int color; boolean home; }

    void renderLineups() {
        JSONArray ros = data == null ? null : data.optJSONArray("rosters");
        if (ros == null || ros.length() < 2 || ros.optJSONObject(0).optJSONArray("roster") == null || ros.optJSONObject(0).optJSONArray("roster").length() == 0) {
            note(loading && data == null ? "جاري التحميل..." : "التشكيلة غير متاحة لهذه المباراة بعد (غالبا تظهر قبل المباراة بساعة، وبعض البطولات لا تتوفر لها بيانات).");
            return;
        }
        List<P> pts = new ArrayList<>();
        String fh = "", fa = "";
        for (int i = 0; i < ros.length(); i++) {
            JSONObject r = ros.optJSONObject(i);
            boolean isHome = ha("home").equals(r.optString("homeAway"));
            String f = r.optString("formation", "");
            if (isHome) fh = f; else fa = f;
            int col = parseColor(r.optJSONObject("team") != null ? r.optJSONObject("team").optString("color") : "", isHome ? 0xFF8B5CF6 : 0xFFE57373);
            addTeamPoints(pts, r.optJSONArray("roster"), f, isHome, col);
        }
        TextView lh = Ui.tv(this, home + "  " + fh, 13, Theme.TXT, true);
        TextView la = Ui.tv(this, away + "  " + fa, 13, Theme.TXT, true);
        la.setGravity(Gravity.CENTER); lh.setGravity(Gravity.CENTER);
        body.addView(la);
        final PitchView pv = new PitchView(this, pts);
        body.addView(pv, new LinearLayout.LayoutParams(-1, Ui.dp(this, 520)));
        body.addView(lh);
        if (!animatedOnce) { animatedOnce = true; pv.animateIn(); } else pv.progress = 1f;
        // bench
        for (int i = 0; i < ros.length(); i++) {
            JSONObject r = ros.optJSONObject(i);
            JSONArray arr = r.optJSONArray("roster");
            StringBuilder sb = new StringBuilder();
            for (int k = 0; arr != null && k < arr.length(); k++) {
                JSONObject p = arr.optJSONObject(k);
                if (p.optBoolean("starter")) continue;
                JSONObject at = p.optJSONObject("athlete");
                if (at == null) continue;
                if (sb.length() > 0) sb.append("\n");
                sb.append(p.optString("jersey", "-")).append("  ").append(at.optString("displayName"));
            }
            if (sb.length() == 0) continue;
            String tn = ha("home").equals(r.optString("homeAway")) ? home : away;
            body.addView(section("البدلاء - " + tn));
            TextView t = Ui.tv(this, sb.toString(), 13, Theme.TXT, false);
            t.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            t.setGravity(Gravity.LEFT);
            body.addView(card(t));
        }
    }

    int parseColor(String hex, int def) {
        try { if (hex != null && hex.length() == 6) return 0xFF000000 | Integer.parseInt(hex, 16); } catch (Exception ignored) {}
        return def;
    }

    void addTeamPoints(List<P> out, JSONArray roster, String formation, boolean isHome, int color) {
        if (roster == null) return;
        List<JSONObject> st = new ArrayList<>();
        for (int i = 0; i < roster.length(); i++) if (roster.optJSONObject(i).optBoolean("starter")) st.add(roster.optJSONObject(i));
        Collections.sort(st, (a, b) -> {
            int c = Float.compare(depth(posOf(a)), depth(posOf(b)));
            if (c != 0) return c;
            c = Integer.compare(side(posOf(a)), side(posOf(b)));
            return c != 0 ? c : Integer.compare(toInt(a.optString("formationPlace")), toInt(b.optString("formationPlace")));
        });
        List<Integer> lines = new ArrayList<>();
        if (formation != null) for (String x : formation.split("-")) { int n = toInt(x); if (n > 0) lines.add(n); }
        int sum = 0; for (int n : lines) sum += n;
        if (st.size() < 11 || sum != st.size() - 1) { lines.clear(); int rest = st.size() - 1; lines.add(Math.max(0, rest / 2)); lines.add(rest - Math.max(0, rest / 2)); }
        int idx = 0;
        int rows = lines.size() + 1;
        for (int row = 0; row < rows && idx < st.size(); row++) {
            int n = row == 0 ? 1 : lines.get(row - 1);
            if (idx + n <= st.size()) Collections.sort(st.subList(idx, idx + n), (a, b) -> Integer.compare(side(posOf(a)), side(posOf(b))));
            for (int k = 0; k < n && idx < st.size(); k++, idx++) {
                JSONObject p = st.get(idx);
                P pt = new P();
                float depth = rows == 1 ? 0f : row / (float) (rows - 1); // 0 = GK, 1 = forwards
                float ypos = 0.94f - depth * 0.40f; // home half: bottom
                pt.y = isHome ? ypos : 1f - ypos;
                pt.x = (k + 1f) / (n + 1f);
                if (!isHome) pt.x = 1f - pt.x;
                pt.num = p.optString("jersey", "");
                JSONObject at = p.optJSONObject("athlete");
                pt.name = at == null ? "" : (at.optString("lastName").isEmpty() ? at.optString("shortName") : at.optString("lastName"));
                pt.color = color; pt.home = isHome;
                out.add(pt);
            }
        }
    }

    String posOf(JSONObject p) {
        JSONObject po = p.optJSONObject("position");
        return po == null ? "" : po.optString("abbreviation", "");
    }

    int side(String pos) {
        int v = 0;
        for (String t : pos.toUpperCase(Locale.ROOT).split("-")) {
            if (t.startsWith("L")) v = -1; else if (t.startsWith("R")) v = 1;
        }
        return v;
    }

    float depth(String pos) {
        String u = pos.toUpperCase(Locale.ROOT);
        if (u.equals("G") || u.equals("GK")) return 0f;
        if (u.startsWith("CD") || u.equals("SW") || u.equals("D")) return 1f;
        if (u.endsWith("B") && !u.startsWith("C")) return 1.1f; // RB LB WB
        if (u.startsWith("DM")) return 2f;
        if (u.startsWith("CM") || u.equals("M")) return 2.5f;
        if (u.equals("LM") || u.equals("RM")) return 2.6f;
        if (u.startsWith("AM")) return 3.5f;
        if (u.equals("LW") || u.equals("RW") || u.equals("W")) return 3.8f;
        return 4f; // F, CF, ST, SS
    }

    int toInt(String s) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; } }

    class PitchView extends View {
        List<P> pts; float progress = 1f;
        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG), nm = new Paint(Paint.ANTI_ALIAS_FLAG);
        PitchView(android.content.Context c, List<P> p) {
            super(c); pts = p;
            line.setStyle(Paint.Style.STROKE); line.setColor(0xB3FFFFFF); line.setStrokeWidth(Ui.dp(c, 2));
            txt.setColor(0xFFFFFFFF); txt.setTextAlign(Paint.Align.CENTER); txt.setTypeface(Typeface.DEFAULT_BOLD); txt.setTextSize(Ui.dp(c, 12));
            nm.setColor(0xFFFFFFFF); nm.setTextAlign(Paint.Align.CENTER); nm.setTextSize(Ui.dp(c, 10)); nm.setShadowLayer(3, 0, 1, 0xFF000000);
        }
        void animateIn() {
            progress = 0f;
            ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
            va.setDuration(900);
            va.setInterpolator(new android.view.animation.DecelerateInterpolator());
            va.addUpdateListener(a -> { progress = (Float) a.getAnimatedValue(); invalidate(); });
            va.start();
        }
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            float r = Ui.dp(getContext(), 14);
            RectF pitch = new RectF(Ui.dp(getContext(), 2), Ui.dp(getContext(), 2), w - Ui.dp(getContext(), 2), h - Ui.dp(getContext(), 2));
            fill.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF2E7D4F, 0xFF3A9060, 0xFF2E7D4F}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(pitch, r, r, fill);
            fill.setShader(null);
            for (int i = 0; i < 8; i += 2) { // mowing stripes
                fill.setColor(0x14000000);
                c.drawRect(pitch.left, pitch.top + i * pitch.height() / 8, pitch.right, pitch.top + (i + 1) * pitch.height() / 8, fill);
            }
            c.drawRoundRect(pitch, r, r, line);
            c.drawLine(pitch.left, h / 2f, pitch.right, h / 2f, line);
            c.drawCircle(w / 2f, h / 2f, w * 0.13f, line);
            float bw = pitch.width() * 0.56f, bh = pitch.height() * 0.15f, gw = pitch.width() * 0.26f, gh = pitch.height() * 0.06f;
            c.drawRect(w / 2f - bw / 2, pitch.top, w / 2f + bw / 2, pitch.top + bh, line);
            c.drawRect(w / 2f - bw / 2, pitch.bottom - bh, w / 2f + bw / 2, pitch.bottom, line);
            c.drawRect(w / 2f - gw / 2, pitch.top, w / 2f + gw / 2, pitch.top + gh, line);
            c.drawRect(w / 2f - gw / 2, pitch.bottom - gh, w / 2f + gw / 2, pitch.bottom, line);
            float dr = Ui.dp(getContext(), 14);
            for (P p : pts) {
                float tx = pitch.left + p.x * pitch.width(), ty = pitch.top + p.y * pitch.height();
                float cx = w / 2f + (tx - w / 2f) * progress, cy = h / 2f + (ty - h / 2f) * progress;
                fill.setColor(0xFFFFFFFF); c.drawCircle(cx, cy, dr + Ui.dp(getContext(), 1.5f), fill);
                fill.setColor(p.color); c.drawCircle(cx, cy, dr, fill);
                int lum = ((p.color >> 16 & 255) * 3 + (p.color >> 8 & 255) * 6 + (p.color & 255)) / 10;
                txt.setColor(lum > 170 ? 0xFF111111 : 0xFFFFFFFF);
                c.drawText(p.num, cx, cy + Ui.dp(getContext(), 4.5f), txt);
                nm.setAlpha((int) (255 * progress));
                String n = p.name.length() > 11 ? p.name.substring(0, 10) + "." : p.name;
                c.drawText(n, cx, cy + dr + Ui.dp(getContext(), 12), nm);
            }
        }
    }

    /* ---------- stats ---------- */
    void renderStats() {
        JSONArray teams = data == null || data.optJSONObject("boxscore") == null ? null : data.optJSONObject("boxscore").optJSONArray("teams");
        if (teams == null || teams.length() < 2 || teams.optJSONObject(0).optJSONArray("statistics") == null || teams.optJSONObject(0).optJSONArray("statistics").length() == 0) {
            note(loading && data == null ? "جاري التحميل..." : "الإحصائيات غير متاحة لهذه المباراة.");
            return;
        }
        JSONObject th = null, ta = null;
        for (int i = 0; i < teams.length(); i++) { JSONObject t = teams.optJSONObject(i); if (ha("home").equals(t.optString("homeAway"))) th = t; else ta = t; }
        if (th == null || ta == null) { th = teams.optJSONObject(0); ta = teams.optJSONObject(1); }
        String[][] keys = {
            {"possessionPct", "الاستحواذ %"}, {"totalShots", "التسديدات"}, {"shotsOnTarget", "على المرمى"}, {"wonCorners", "الركنيات"},
            {"foulsCommitted", "الأخطاء"}, {"offsides", "التسلل"}, {"saves", "تصديات الحارس"}, {"totalPasses", "التمريرات"},
            {"accuratePasses", "تمريرات صحيحة"}, {"yellowCards", "بطاقات صفراء"}, {"redCards", "بطاقات حمراء"}, {"blockedShots", "تسديدات محجوبة"}};
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int shown = 0;
        for (String[] k : keys) {
            String vh = stat(th, k[0]), va = stat(ta, k[0]);
            if (vh == null || va == null) continue;
            box.addView(statRow(k[1], vh, va));
            shown++;
        }
        if (shown == 0) { note("الإحصائيات غير متاحة لهذه المباراة."); return; }
        body.addView(card(box));
    }

    String stat(JSONObject team, String name) {
        JSONArray a = team.optJSONArray("statistics");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject s = a.optJSONObject(i);
            if (name.equals(s.optString("name"))) { String v = s.optString("displayValue", ""); return v.isEmpty() ? null : v; }
        }
        return null;
    }

    double num(String s) { try { return Double.parseDouble(s.replace("%", "").trim()); } catch (Exception e) { return 0; } }

    View statRow(String label, String vh, String va) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        LinearLayout r = new LinearLayout(this);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        TextView a = Ui.tv(this, va, 14, Theme.TXT, true); a.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1)); a.setGravity(Gravity.LEFT);
        TextView m = Ui.tv(this, label, 12, Theme.MUT, false); m.setGravity(Gravity.CENTER); m.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 2));
        TextView h = Ui.tv(this, vh, 14, Theme.TXT, true); h.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1)); h.setGravity(Gravity.RIGHT);
        r.addView(a); r.addView(m); r.addView(h);
        c.addView(r);
        double x = num(va), y = num(vh), tot = x + y;
        LinearLayout bar = new LinearLayout(this);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, Ui.dp(this, 5));
        bl.topMargin = Ui.dp(this, 5);
        float wa = tot == 0 ? 1f : (float) (x / tot), wh = tot == 0 ? 1f : (float) (y / tot);
        View ba = new View(this); ba.setBackground(Ui.round(Theme.RED, 3, this));
        View bh = new View(this); bh.setBackground(Ui.round(Theme.PUR, 3, this));
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, -1, Math.max(wa, 0.02f)); l1.rightMargin = Ui.dp(this, 2);
        bar.addView(ba, l1); bar.addView(bh, new LinearLayout.LayoutParams(0, -1, Math.max(wh, 0.02f)));
        c.addView(bar, bl);
        return c;
    }
}
