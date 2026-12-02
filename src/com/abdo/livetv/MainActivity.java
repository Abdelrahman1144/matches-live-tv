package com.abdo.livetv;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    static final int SCR_MATCHES = 0, SCR_COUNTRIES = 1, SCR_COUNTRY = 2, SCR_GRID = 3;

    FrameLayout root;
    LinearLayout content, headerRow;
    TextView headerTitle;
    LinearLayout actionsBox;
    FrameLayout drawerWrap;
    View overlay;
    LinearLayout drawer, dhead;
    boolean drawerOpen;

    int screen = SCR_MATCHES;
    Calendar date = Calendar.getInstance();
    List<Matches.M> matches = new ArrayList<>();
    Map<String, List<Matches.M>> matchCache = new HashMap<>();
    boolean matchesLoading;
    TextView matchesStatus, dateLabel;

    String selCountry = "", selCat = "";
    List<Data.Ch> gridList = new ArrayList<>();
    String gridTitle = "";
    String query = "";
    EditText searchBox;
    List<String[]> countries = new ArrayList<>(); // [code, arName, count]

    Handler main = new Handler(Looper.getMainLooper());

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.apply(this);
        LogoCache.init(this);
        Theme.applyWindow(this);

        root = new FrameLayout(this);
        LinearLayout base = new LinearLayout(this);
        base.setOrientation(LinearLayout.VERTICAL);
        Theme.applyBackground(base);

        buildHeader();
        base.addView(headerRow, new LinearLayout.LayoutParams(-1, Ui.dp(this, 48)));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        base.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));

        root.addView(base);
        final LinearLayout fbase = base;
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            int top = ins.getSystemWindowInsetTop(), bot = ins.getSystemWindowInsetBottom();
            headerRow.setPadding(Ui.dp(this, 8), top, Ui.dp(this, 8), 0);
            headerRow.setLayoutParams(new LinearLayout.LayoutParams(-1, Ui.dp(this, 48) + top));
            if (dhead != null) dhead.setPadding(Ui.dp(this, 16), top + Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
            fbase.setPadding(0, 0, 0, bot);
            return ins;
        });
        buildDrawer();
        setContentView(root);

        showCountries();
        Data.load(this, false, ok -> {
            buildCountries();
            if (screen == SCR_COUNTRIES) showCountries();
        });
        loadMatches();
        root.requestApplyInsets();
    }

    void buildHeader() {
        headerRow = Ui.row(this);
        headerRow.setBackgroundColor(Theme.PUR);
        headerRow.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);

        actionsBox = Ui.row(this);
        headerRow.addView(actionsBox);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1));
        headerRow.addView(spacer);

        headerTitle = Ui.tv(this, "جدول المباريات", 18, 0xFFFFFFFF, true);
        headerRow.addView(headerTitle);
        headerRow.addView(Ui.space(this, 10, 1));

        ImageView burger = Ui.icon(this, R.drawable.ic_menu, 26);
        burger.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        burger.setOnClickListener(v -> toggleDrawer());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
        lp.gravity = Gravity.CENTER_VERTICAL;
        burger.setLayoutParams(lp);
        headerRow.addView(burger);
    }

    ImageView actionIcon(int res, View.OnClickListener l) {
        ImageView i = Ui.icon(this, res, 24);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
        lp.gravity = Gravity.CENTER_VERTICAL;
        i.setLayoutParams(lp);
        i.setPadding(Ui.dp(this, 7), Ui.dp(this, 7), Ui.dp(this, 7), Ui.dp(this, 7));
        i.setOnClickListener(l);
        return i;
    }

    TextView dayChip(String label, final int delta) {
        TextView t = Ui.tv(this, label, 13, 0xFFFFFFFF, true);
        t.setBackground(Ui.round(0x33FFFFFF, 10, this));
        t.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.gravity = Gravity.CENTER_VERTICAL;
        lp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
        t.setLayoutParams(lp);
        t.setOnClickListener(v -> shiftDate(delta));
        return t;
    }

    void setHeader(String title, boolean matchActions) {
        headerTitle.setText(title);
        actionsBox.removeAllViews();
        if (matchActions) {
            actionsBox.addView(actionIcon(R.drawable.ic_cal, v -> pickDate()));
            actionsBox.addView(dayChip("غدا", 1));
            actionsBox.addView(dayChip("أمس", -1));
            actionsBox.addView(actionIcon(R.drawable.ic_refresh, v -> { matchCache.clear(); loadMatches(); }));
        } else {
            actionsBox.addView(actionIcon(R.drawable.ic_refresh, v -> refreshAll()));
            actionsBox.addView(actionIcon(R.drawable.ic_search, v -> toggleSearch()));
        }
    }

    void buildDrawer() {
        drawerWrap = new FrameLayout(this);
        drawerWrap.setVisibility(View.GONE);

        overlay = new View(this);
        overlay.setBackgroundColor(0x66000000);
        overlay.setOnClickListener(v -> closeDrawer());
        drawerWrap.addView(overlay, new FrameLayout.LayoutParams(-1, -1));

        drawer = new LinearLayout(this);
        drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setBackgroundColor(Theme.CARD);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(Ui.dp(this, 280), -1);
        dlp.gravity = Gravity.RIGHT;
        drawer.setLayoutParams(dlp);

        dhead = new LinearLayout(this);
        dhead.setOrientation(LinearLayout.VERTICAL);
        dhead.setBackgroundColor(Theme.PUR);
        dhead.setPadding(Ui.dp(this, 16), Ui.dp(this, 24), Ui.dp(this, 16), Ui.dp(this, 16));
        TextView app = Ui.tv(this, "مباريات وقنوات", 20, 0xFFFFFFFF, true);
        TextView sub = Ui.tv(this, "بث مباشر وجدول المباريات", 12, 0xDDFFFFFF, false);
        dhead.addView(app); dhead.addView(sub);
        drawer.addView(dhead);

        addDrawerItem("📺  القنوات", v -> { closeDrawer(); showCountries(); });
        addDrawerItem("⚽  جدول المباريات", v -> { closeDrawer(); showMatches(); });
        addDrawerItem("🔄  تحديث القنوات", v -> { closeDrawer(); refreshAll(); });
        addDrawerItem("🎨  المظهر: " + Theme.modeName(this), v -> {
            int m = Theme.mode(this);
            Theme.setMode(this, (m + 1) % 3);
            recreate();
        });
        addDrawerItem("ℹ️  حول التطبيق", v -> { closeDrawer(); showAbout(); });

        drawerWrap.addView(drawer);
        root.addView(drawerWrap, new FrameLayout.LayoutParams(-1, -1));
    }

    void addDrawerItem(String label, View.OnClickListener l) {
        TextView t = Ui.tv(this, label, 16, Theme.TXT, false);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        t.setOnClickListener(l);
        drawer.addView(t);
        View line = new View(this);
        line.setBackgroundColor(Theme.LINE);
        drawer.addView(line, new LinearLayout.LayoutParams(-1, 1));
    }

    void toggleDrawer() { if (drawerOpen) closeDrawer(); else openDrawer(); }
    void openDrawer() {
        drawerOpen = true;
        drawerWrap.setVisibility(View.VISIBLE);
        drawer.setTranslationX(Ui.dp(this, 280));
        drawer.animate().translationX(0).setDuration(200).start();
    }
    void closeDrawer() {
        drawerOpen = false;
        drawer.animate().translationX(Ui.dp(this, 280)).setDuration(180).withEndAction(() -> drawerWrap.setVisibility(View.GONE)).start();
    }

    void showAbout() {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 20));
        box.setBackground(Ui.card(this, Theme.CARD, Theme.LINE, 16));
        TextView t = Ui.tv(this, "مباريات وقنوات", 20, Theme.PUR, true);
        t.setGravity(Gravity.CENTER);
        TextView v = Ui.tv(this, "الإصدار " + appVersion(), 12, Theme.MUT, false);
        v.setGravity(Gravity.CENTER);
        TextView src = Ui.tv(this, "مصادر البيانات:\n• القنوات: iptv-org.github.io\n• جدول المباريات: يلا كورة (yallakora.com)\n• بديل تلقائي: ESPN", 14, Theme.TXT, false);
        src.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        TextView brand = new TextView(this);
        Brand.name(brand); brand.setTextSize(14); brand.setTextColor(Theme.MUT); brand.setGravity(Gravity.CENTER);
        TextView contact = new TextView(this);
        Brand.contact(contact); contact.setTextSize(13); contact.setTextColor(Theme.MUT); contact.setGravity(Gravity.CENTER);
        box.addView(t); box.addView(v); box.addView(src); box.addView(brand); box.addView(contact);
        d.setContentView(box);
        d.show();
        d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    }

    String appVersion() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return "1.0"; }
    }

    void refreshAll() {
        Toast.makeText(this, "جاري تحديث القنوات...", Toast.LENGTH_SHORT).show();
        Data.load(this, true, ok -> {
            Toast.makeText(this, ok ? "تم التحديث" : "تعذر التحديث، تحقق من الإنترنت", Toast.LENGTH_SHORT).show();
            buildCountries();
            refreshScreen();
        });
        matchCache.clear();
        loadMatches();
    }

    void refreshScreen() {
        if (screen == SCR_MATCHES) showMatches();
        else if (screen == SCR_COUNTRIES) showCountries();
        else if (screen == SCR_COUNTRY) showCountry(selCountry);
        else if (screen == SCR_GRID) showGrid(gridList, gridTitle);
    }

    /* ---------- dates ---------- */
    String ymd() { return String.format(Locale.US, "%04d-%02d-%02d", date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1, date.get(Calendar.DAY_OF_MONTH)); }

    void shiftDate(int delta) { date.add(Calendar.DAY_OF_MONTH, delta); loadMatches(); }

    void pickDate() {
        new DatePickerDialog(this, (vw, y, m, d) -> {
            date.set(y, m, d); loadMatches();
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH)).show();
    }

    String readCache(String name) {
        try {
            java.io.File f = new java.io.File(getFilesDir(), name);
            if (!f.exists()) return null;
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) != -1) bo.write(b, 0, n);
            in.close();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Exception e) { return null; }
    }

    void writeCache(String name, String text) {
        try {
            java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(getFilesDir(), name));
            o.write(text.getBytes("UTF-8")); o.close();
        } catch (Exception ignored) {}
    }

    void loadMatches() {
        final String key = ymd();
        List<Matches.M> mem = matchCache.get(key);
        if (mem != null) { matches = mem; matchesLoading = false; if (screen == SCR_MATCHES) renderMatches(); return; }
        // show the last saved copy instantly, refresh below
        String disk = readCache("m_" + key + ".json");
        List<Matches.M> seeded = disk == null ? null : Matches.fromJson(disk);
        if (seeded != null && !seeded.isEmpty()) { matches = seeded; matchesLoading = false; }
        else { matches = new ArrayList<>(); matchesLoading = true; }
        if (screen == SCR_MATCHES) renderMatches();

        final int y = date.get(Calendar.YEAR), mo = date.get(Calendar.MONTH) + 1, d = date.get(Calendar.DAY_OF_MONTH);
        final boolean[] st = {false, false, false}; // yallaDone, yallaGot, espnDone
        final List<Matches.M>[] espn = new List[]{null};
        new Thread(() -> {
            final List<Matches.M> e = Matches.load(y, mo, d);
            main.post(() -> {
                st[2] = true; espn[0] = e;
                if (!key.equals(ymd())) return;
                if (!st[1] && !e.isEmpty()) {
                    matches = e; matchesLoading = false;
                    if (st[0]) matchCache.put(key, e);
                    if (screen == SCR_MATCHES) renderMatches();
                } else if (!st[1] && st[0]) { matchesLoading = false; if (screen == SCR_MATCHES) renderMatches(); }
            });
        }).start();
        YkWeb.fetch(this, "https://www.yallakora.com/matches-center?date=" + mo + "/" + d + "/" + y, js -> {
            st[0] = true;
            List<Matches.M> l = js == null || js.isEmpty() ? new ArrayList<Matches.M>() : Matches.fromJson(js);
            if (!l.isEmpty()) {
                st[1] = true;
                writeCache("m_" + key + ".json", Matches.toJson(l));
                matchCache.put(key, l);
                if (key.equals(ymd())) { matches = l; matchesLoading = false; if (screen == SCR_MATCHES) renderMatches(); }
            } else if (st[2] && key.equals(ymd())) {
                if (espn[0] != null && !espn[0].isEmpty()) matchCache.put(key, espn[0]);
                matchesLoading = false; if (screen == SCR_MATCHES) renderMatches();
            }
        });
    }

    /* ---------- matches screen ---------- */
    void showMatches() {
        screen = SCR_MATCHES;
        SimpleDateFormat df = new SimpleDateFormat("EEEE d MMMM", new Locale("ar"));
        setHeader("جدول المباريات", true);
        content.removeAllViews();
        dateLabel = Ui.tv(this, df.format(date.getTime()), 13, Theme.MUT, false);
        dateLabel.setGravity(Gravity.CENTER);
        dateLabel.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 2));
        content.addView(dateLabel);
        matchesStatus = Ui.tv(this, "", 14, Theme.MUT, false);
        matchesStatus.setGravity(Gravity.CENTER);
        content.addView(matchesStatus);
        ListView lv = new ListView(this);
        lv.setDivider(null); lv.setDividerHeight(0);
        lv.setTag("matchesList");
        content.addView(lv, new LinearLayout.LayoutParams(-1, 0, 1));
        renderMatches();
    }

    void renderMatches() {
        ListView lv = content.findViewWithTag("matchesList");
        if (lv == null) return;
        if (dateLabel != null) {
            SimpleDateFormat df = new SimpleDateFormat("EEEE d MMMM", new Locale("ar"));
            dateLabel.setText(df.format(date.getTime()));
        }
        if (matchesLoading) matchesStatus.setText("جاري تحميل المباريات...");
        else if (matches.isEmpty()) matchesStatus.setText("لا توجد مباريات في هذا اليوم");
        else matchesStatus.setText("");
        // flatten: league headers + matches
        final List<Object> rows = new ArrayList<>();
        String last = null;
        for (Matches.M m : matches) {
            if (m.league != null && !m.league.isEmpty() && !m.league.equals(last)) { rows.add(m.league); last = m.league; }
            rows.add(m);
        }
        lv.setAdapter(new BaseAdapter() {
            public int getCount() { return rows.size(); }
            public Object getItem(int i) { return rows.get(i); }
            public long getItemId(int i) { return i; }
            public int getViewTypeCount() { return 2; }
            public int getItemViewType(int i) { return rows.get(i) instanceof String ? 0 : 1; }
            public View getView(int i, View cv, ViewGroup p) {
                Object o = rows.get(i);
                if (o instanceof String) {
                    TextView h = Ui.tv(MainActivity.this, (String) o, 14, Theme.PUR, true);
                    h.setPadding(Ui.dp(MainActivity.this, 14), Ui.dp(MainActivity.this, 10), Ui.dp(MainActivity.this, 14), Ui.dp(MainActivity.this, 4));
                    h.setGravity(Gravity.RIGHT);
                    h.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
                    return h;
                }
                return matchCard((Matches.M) o);
            }
        });
    }

    View matchCard(final Matches.M m) {
        int pad = Ui.dp(this, 10);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        LinearLayout card = Ui.row(this);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(Ui.card(this, Theme.CARD, Theme.LINE, 14));

        // visual order (LTR): away logo, away name, center, home name, home logo  (home on the right)
        ImageView awayLogo = logo(42);
        LogoCache.into(awayLogo, m.awayLogo, m.away);
        TextView away = Ui.tv(this, m.away, 13, Theme.PUR, true);
        away.setGravity(Gravity.CENTER);
        away.setMaxLines(2);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(0, -2, 1);
        away.setLayoutParams(al);

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        TextView pill = statusPill(m);
        LinearLayout scores = Ui.row(this);
        TextView sH = Ui.tv(this, m.scoreH == null || m.scoreH.isEmpty() ? "-" : m.scoreH, 15, Theme.TXT, true);
        TextView dash = Ui.tv(this, " - ", 13, Theme.MUT, false);
        TextView sA = Ui.tv(this, m.scoreA == null || m.scoreA.isEmpty() ? "-" : m.scoreA, 15, Theme.TXT, true);
        scores.addView(sA); scores.addView(dash); scores.addView(sH);
        TextView time = Ui.tv(this, Matches.fmtTime(m.time == null ? "" : m.time), 11, Theme.MUT, false);
        center.addView(pill); center.addView(scores); center.addView(time);

        TextView home = Ui.tv(this, m.home, 13, Theme.PUR, true);
        home.setGravity(Gravity.CENTER);
        home.setMaxLines(2);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(0, -2, 1);
        home.setLayoutParams(hl);
        ImageView homeLogo = logo(42);
        LogoCache.into(homeLogo, m.homeLogo, m.home);

        card.addView(awayLogo);
        card.addView(away);
        card.addView(center);
        card.addView(home);
        card.addView(homeLogo);
        wrap.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        card.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        wrap.addView(card);
        wrap.setOnClickListener(v -> {
            Intent i = new Intent(this, MatchActivity.class);
            i.putExtra("id", m.id); i.putExtra("ymd", ymd()); i.putExtra("home", m.home); i.putExtra("away", m.away);
            i.putExtra("homeLogo", m.homeLogo); i.putExtra("awayLogo", m.awayLogo); i.putExtra("league", m.league);
            i.putExtra("venue", m.venue); i.putExtra("time", m.time); i.putExtra("round", m.round);
            i.putExtra("channel", m.channel); i.putExtra("status", m.status); i.putExtra("scoreH", m.scoreH); i.putExtra("scoreA", m.scoreA);
            startActivity(i);
        });
        return wrap;
    }

    ImageView logo(int dp) {
        ImageView i = new ImageView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, dp), Ui.dp(this, dp));
        lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        i.setLayoutParams(lp);
        return i;
    }

    TextView statusPill(Matches.M m) {
        String st = m.status == null || m.status.isEmpty() ? "لم تبدأ" : m.status;
        boolean live = st.contains("مباشر") || st.contains("جاري");
        boolean done = st.contains("انته") || st.contains("انتهت");
        int bg = live ? Theme.ERROR_BG : done ? Theme.FIELD : Theme.GRN_L;
        int fg = live ? Theme.RED : done ? Theme.MUT : Theme.GRN;
        TextView t = Ui.tv(this, st, 10, fg, true);
        t.setBackground(Ui.round(bg, 8, this));
        t.setPadding(Ui.dp(this, 10), Ui.dp(this, 3), Ui.dp(this, 10), Ui.dp(this, 3));
        return t;
    }

    static final java.util.regex.Pattern P_PAREN = java.util.regex.Pattern.compile("\\(.*?\\)");
    static final java.util.regex.Pattern P_Q = java.util.regex.Pattern.compile("\\b(uhd|fhd|hd|sd|hevc|4k|1080p|720p|576p|480p|360p)\\b");
    static final java.util.regex.Pattern P_NON = java.util.regex.Pattern.compile("[^a-z0-9\\u0600-\\u06FF]");

    static Data.Ch findChannel(String name) {
        String n = normName(name);
        if (n.isEmpty()) return null;
        boolean endsDigit = Character.isDigit(n.charAt(n.length() - 1));
        Data.Ch best = null; int bestScore = 0;
        List<Data.Ch> snap = new ArrayList<>(Data.all);
        for (Data.Ch c : snap) {
            if (c.nA == null) { c.nA = normName(c.name); c.nB = normName(c.disp()); }
            String a = c.nA, b = c.nB;
            int sc = 0;
            if (a.equals(n) || b.equals(n)) sc = 100;
            else {
                for (String x : new String[]{a, b}) {
                    if (x.startsWith(n) && !(endsDigit && x.length() > n.length() && Character.isDigit(x.charAt(n.length())))) {
                        sc = Math.max(sc, 70 - Math.min(40, x.length() - n.length()));
                    }
                }
            }
            if (sc > bestScore) { bestScore = sc; best = c; }
        }
        return best;
    }

    static String normName(String s) {
        if (s == null) return "";
        s = s.toLowerCase(Locale.ROOT);
        s = P_PAREN.matcher(s).replaceAll(" ");
        s = P_Q.matcher(s).replaceAll(" ");
        s = P_NON.matcher(s).replaceAll("");
        return s.replace("sports", "sport");
    }

    void matchDetails(Matches.M m) {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.card(this, Theme.CARD, Theme.LINE, 16));
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 18));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));

        TextView title = Ui.tv(this, m.home + "  ×  " + m.away, 16, Theme.PUR, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
        box.addView(title);
        box.addView(divider());
        box.addView(detailRow("البطولة", dash(m.league)));
        box.addView(divider());
        box.addView(detailRow("الاستاد", dash(m.venue)));
        box.addView(divider());
        box.addView(detailRow("المعلق", "-"));
        box.addView(divider());
        box.addView(detailRow("الوقت", Matches.fmtTime(m.time == null ? "" : m.time)));
        box.addView(divider());
        box.addView(detailRow("الجولة", dash(m.round)));
        box.addView(divider());
        TextView chl = Ui.tv(this, "القنوات الناقلة", 14, Theme.MUT, false);
        chl.setGravity(Gravity.RIGHT);
        chl.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 6));
        box.addView(chl);
        String raw = m.channel == null ? "" : m.channel;
        String[] parts = raw.split("[،,/+&]|\\s-\\s");
        boolean any = false;
        for (String p0 : parts) {
            final String nm = p0.trim();
            if (nm.isEmpty()) continue;
            any = true;
            final Data.Ch ch = findChannel(nm);
            LinearLayout bt = Ui.row(this);
            bt.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            bt.setBackground(Ui.card(this, ch != null ? Theme.PUR_L : Theme.FIELD, ch != null ? Theme.PUR : Theme.LINE, 12));
            bt.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            bt.setLayoutParams(lp);
            TextView act = Ui.tv(this, ch != null ? "▶ تشغيل الآن" : "بدائل", 12, ch != null ? 0xFFFFFFFF : Theme.MUT, true);
            act.setBackground(Ui.round(ch != null ? Theme.PUR : Theme.LINE, 10, this));
            act.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
            TextView nmv = Ui.tv(this, ch != null ? ch.disp() : nm, 14, ch != null ? Theme.PUR : Theme.MUT, true);
            nmv.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            nmv.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
            ImageView lg = new ImageView(this);
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44));
            ll.setMargins(Ui.dp(this, 10), 0, 0, 0);
            lg.setLayoutParams(ll);
            lg.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
            LogoCache.into(lg, ch != null ? ch.logo : null, nm);
            bt.addView(act); bt.addView(nmv); bt.addView(lg);
            if (ch != null) bt.setOnClickListener(v -> { d.dismiss(); play(ch); });
            else bt.setOnClickListener(v -> {
                String q = nm.toLowerCase(Locale.ROOT).split("\\s+")[0];
                List<Data.Ch> res = new ArrayList<>();
                for (Data.Ch c0 : Data.all) if (c0.name.toLowerCase(Locale.ROOT).contains(q) || c0.disp().contains(nm)) res.add(c0);
                if (res.isEmpty()) { Toast.makeText(this, "لا توجد قناة مطابقة في القوائم المفتوحة", Toast.LENGTH_LONG).show(); return; }
                d.dismiss(); showGrid(res, "بحث: " + nm);
            });
            box.addView(bt);
        }
        if (!any) {
            TextView none = Ui.tv(this, "-", 15, Theme.TXT, true);
            none.setGravity(Gravity.RIGHT);
            box.addView(none);
        }
        TextView close = Ui.tv(this, "إغلاق", 14, Theme.RED, true);
        close.setGravity(Gravity.CENTER);
        close.setPadding(0, Ui.dp(this, 14), 0, 0);
        close.setOnClickListener(v -> d.dismiss());
        box.addView(close);

        d.setContentView(sv);
        d.show();
        Window w = d.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        int sw = getResources().getDisplayMetrics().widthPixels;
        w.setLayout((int) (sw * 0.92f), ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    String dash(String s) { return s == null || s.isEmpty() ? "-" : s; }

    View detailRow(String label, String value) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        TextView l = Ui.tv(this, label, 14, Theme.MUT, false);
        l.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 80), -2));
        l.setGravity(Gravity.RIGHT);
        TextView v = Ui.tv(this, value, 15, Theme.TXT, true);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        v.setGravity(Gravity.RIGHT);
        r.addView(v); r.addView(l);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        return r;
    }

    View divider() {
        View v = new View(this);
        v.setBackgroundColor(Theme.LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, 1));
        return v;
    }

    /* ---------- countries ---------- */
    void buildCountries() {
        Map<String, Integer> counts = new HashMap<>();
        for (Data.Ch c : Data.all) {
            String k = c.country == null ? "" : c.country;
            counts.put(k, (counts.containsKey(k) ? counts.get(k) : 0) + 1);
        }
        List<String[]> list = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            list.add(new String[]{e.getKey(), Data.countryAr(e.getKey()), String.valueOf(e.getValue())});
        }
        Collections.sort(list, (a, b) -> {
            int ga = Data.countryGroup(a[0]), gb = Data.countryGroup(b[0]);
            if (ga != gb) return ga - gb;
            if ("eg".equals(a[0])) return -1; if ("eg".equals(b[0])) return 1;
            return Integer.parseInt(b[2]) - Integer.parseInt(a[2]);
        });
        countries = list;
    }

    List<Integer> visNets() {
        List<Integer> r = new ArrayList<>();
        for (int k = 0; k < Data.NETS.length; k++) if (!Data.network(k).isEmpty()) r.add(k);
        return r;
    }

    void showCountries() {
        final List<Integer> vn = visNets();
        screen = SCR_COUNTRIES;
        setHeader("القنوات", false);
        content.removeAllViews();
        ListView lv = new ListView(this);
        lv.setDivider(null); lv.setDividerHeight(0);
        // rows: 0 = sports, 1.. = countries
        lv.setAdapter(new BaseAdapter() {
            public int getCount() { return countries.size() + 1 + vn.size(); }
            public Object getItem(int i) { return i; }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup p) {
                if (i == 0) return countryRow(null, "الرياضة", sportsCount(), true);
                if (i <= vn.size()) {
                    int k = vn.get(i - 1);
                    List<Data.Ch> nl = Data.network(k);
                    View rv = countryRow(null, Data.NETS[k][0], nl.size(), true);
                    ImageView ic = findImage(rv);
                    String lg = null;
                    for (Data.Ch c2 : nl) if (c2.logo != null && !c2.logo.isEmpty()) { lg = c2.logo; break; }
                    if (ic != null && lg != null) LogoCache.into(ic, lg, Data.NETS[k][0]);
                    return rv;
                }
                String[] c = countries.get(i - 1 - vn.size());
                return countryRow(c[0], c[1], Integer.parseInt(c[2]), false);
            }
        });
        lv.setOnItemClickListener((a, v, i, id) -> {
            if (i == 0) {
                List<Data.Ch> sp = new ArrayList<>();
                for (Data.Ch c : Data.all) if (Data.isSports(c)) sp.add(c);
                showGrid(sp, "الرياضة");
            } else if (i <= vn.size()) {
                showGrid(Data.network(vn.get(i - 1)), Data.NETS[vn.get(i - 1)][0]);
            } else {
                showCountry(countries.get(i - 1 - vn.size())[0]);
            }
        });
        content.addView(lv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    ImageView findImage(View v) {
        if (v instanceof ImageView) return (ImageView) v;
        if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int k = 0; k < g.getChildCount(); k++) { ImageView r = findImage(g.getChildAt(k)); if (r != null) return r; } }
        return null;
    }

    int sportsCount() {
        int n = 0;
        for (Data.Ch c : Data.all) if (Data.isSports(c)) n++;
        return n;
    }

    View countryRow(String code, String name, int count, boolean sports) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        LinearLayout row = Ui.row(this);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        row.setBackground(Ui.card(this, Theme.CARD, Theme.LINE, 14));

        TextView cnt = Ui.tv(this, count + " قناة", 11, Theme.MUT, false);
        TextView nm = Ui.tv(this, name, 16, Theme.PUR, true);
        nm.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        nm.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        ImageView ic = new ImageView(this);
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44));
        il.setMargins(Ui.dp(this, 10), 0, 0, 0);
        ic.setLayoutParams(il);
        if (sports) ic.setImageResource(R.drawable.ic_ball);
        else { ic.setImageDrawable(flagDrawable(code, name)); }

        row.addView(cnt); row.addView(nm); row.addView(ic);
        wrap.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        row.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        wrap.addView(row);
        return wrap;
    }

    android.graphics.drawable.Drawable flagDrawable(final String code, final String name) {
        final String emoji = (code == null || code.length() != 2) ? "\uD83C\uDF10" :
            new String(Character.toChars(0x1F1E6 + code.toUpperCase(Locale.ROOT).charAt(0) - 'A')) + new String(Character.toChars(0x1F1E6 + code.toUpperCase(Locale.ROOT).charAt(1) - 'A'));
        return new android.graphics.drawable.Drawable() {
            android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            public void draw(android.graphics.Canvas c) {
                android.graphics.Rect b = getBounds();
                p.setTextSize(b.height() * 0.75f); p.setTextAlign(android.graphics.Paint.Align.CENTER);
                android.graphics.Paint.FontMetrics fm = p.getFontMetrics();
                c.drawText(emoji, b.centerX(), b.centerY() - (fm.ascent + fm.descent) / 2, p);
            }
            public void setAlpha(int a) {}
            public void setColorFilter(android.graphics.ColorFilter cf) {}
            public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        };
    }

    void showCountry(String code) {
        screen = SCR_COUNTRY;
        selCountry = code;
        final String arName = Data.countryAr(code);
        setHeader(arName, false);
        content.removeAllViews();

        final Map<String, List<Data.Ch>> byCat = new LinkedHashMap<>();
        for (Data.Ch c : Data.all) {
            if (!Objects.equals(c.country == null ? "" : c.country, code)) continue;
            String cat = Data.catAr(c.group);
            if (!byCat.containsKey(cat)) byCat.put(cat, new ArrayList<>());
            byCat.get(cat).add(c);
        }
        final List<String> cats = new ArrayList<>(byCat.keySet());
        Collections.sort(cats, (a, b) -> byCat.get(b).size() - byCat.get(a).size());

        ListView lv = new ListView(this);
        lv.setDivider(null); lv.setDividerHeight(0);
        lv.setAdapter(new BaseAdapter() {
            public int getCount() { return cats.size(); }
            public Object getItem(int i) { return cats.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup p) {
                String cat = cats.get(i);
                List<Data.Ch> list = byCat.get(cat);
                LinearLayout wrap = new LinearLayout(MainActivity.this);
                wrap.setPadding(Ui.dp(MainActivity.this, 10), Ui.dp(MainActivity.this, 5), Ui.dp(MainActivity.this, 10), Ui.dp(MainActivity.this, 5));
                LinearLayout row = Ui.row(MainActivity.this);
                row.setPadding(Ui.dp(MainActivity.this, 14), Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 14), Ui.dp(MainActivity.this, 12));
                row.setBackground(Ui.card(MainActivity.this, Theme.CARD, Theme.LINE, 14));
                TextView cnt = Ui.tv(MainActivity.this, list.size() + " قناة", 11, Theme.MUT, false);
                TextView nm = Ui.tv(MainActivity.this, cat, 16, Theme.PUR, true);
                nm.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
                nm.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
                ImageView ic = new ImageView(MainActivity.this);
                LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 40), Ui.dp(MainActivity.this, 40));
                il.setMargins(Ui.dp(MainActivity.this, 10), 0, 0, 0);
                ic.setLayoutParams(il);
                LogoCache.into(ic, list.get(0).logo, cat);
                row.addView(cnt); row.addView(nm); row.addView(ic);
                wrap.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
                row.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
                wrap.addView(row);
                return wrap;
            }
        });
        lv.setOnItemClickListener((a, v, i, id) -> {
            String cat = cats.get(i);
            showGrid(byCat.get(cat), arName + " - " + cat);
        });
        content.addView(lv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    /* ---------- grid + search ---------- */
    void showGrid(List<Data.Ch> list, String title) {
        screen = SCR_GRID;
        gridList = list; gridTitle = title;
        setHeader(title, false);
        content.removeAllViews();
        if (title.startsWith("بحث")) reAddSearch();
        addGrid(content, list);
    }

    void reAddSearch() {
        if (searchBox != null && searchBox.getParent() == null) {
            content.addView(searchBox, 0, new LinearLayout.LayoutParams(-1, Ui.dp(this, 44)));
        }
    }

    void addGrid(LinearLayout parent, final List<Data.Ch> list) {
        if (list != Data.all) java.util.Collections.sort(list, (x, y) -> Boolean.compare(x.geo, y.geo));
        GridView gv = new GridView(this);
        gv.setNumColumns(3);
        gv.setVerticalSpacing(Ui.dp(this, 4));
        gv.setHorizontalSpacing(Ui.dp(this, 4));
        gv.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        gv.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        gv.setAdapter(new BaseAdapter() {
            public int getCount() { return list.size(); }
            public Object getItem(int i) { return list.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup p) { View v = channelCell(list.get(i)); v.setLayoutParams(new AbsListView.LayoutParams(-1, Ui.dp(MainActivity.this, 136))); return v; }
        });
        gv.setOnItemClickListener((a, v, i, id) -> play(list.get(i)));
        parent.addView(gv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    View channelCell(Data.Ch c) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8));
        cell.setBackground(Ui.card(this, Theme.CARD, Theme.LINE, 14));

        FrameLayout logoBox = new FrameLayout(this);
        logoBox.setBackground(Ui.round(Theme.FIELD, 10, this));
        ImageView ic = new ImageView(this);
        FrameLayout.LayoutParams il = new FrameLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52));
        il.gravity = Gravity.CENTER;
        ic.setLayoutParams(il);
        ic.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        LogoCache.into(ic, c.logo, c.disp());
        logoBox.addView(ic);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 72));
        cell.addView(logoBox, bl);

        TextView nm = Ui.tv(this, c.disp(), 11, Theme.PUR, true);
        nm.setGravity(Gravity.CENTER);
        nm.setMaxLines(2);
        cell.addView(nm);
        if (c.geo || c.part) {
            TextView bd = Ui.tv(this, c.geo ? "قد لا تعمل" : "ليس 24/7", 9, c.geo ? 0xFFE57373 : Theme.MUT, false);
            bd.setGravity(Gravity.CENTER);
            cell.addView(bd);
        }
        return cell;
    }

    void play(Data.Ch c) {
        Intent i = new Intent(this, PlayerActivity.class);
        i.putExtra("url", c.url);
        i.putExtra("name", c.disp());
        i.putExtra("ua", c.ua);
        i.putExtra("ref", c.ref);
        startActivity(i);
    }

    void toggleSearch() {
        if (searchBox != null && searchBox.getVisibility() == View.VISIBLE) {
            searchBox.setVisibility(View.GONE);
            query = "";
            hideKeyboard();
            refreshScreen();
            return;
        }
        if (searchBox == null) {
            searchBox = new EditText(this);
            searchBox.setHint("ابحث عن قناة...");
            searchBox.setTextColor(Theme.TXT);
            searchBox.setHintTextColor(Theme.MUT);
            searchBox.setBackground(Ui.card(this, Theme.FIELD, Theme.LINE, 12));
            searchBox.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
            searchBox.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                public void onTextChanged(CharSequence s, int a, int b, int c) { query = s.toString(); applySearch(); }
                public void afterTextChanged(Editable s) {}
            });
        }
        if (content.getChildAt(0) != searchBox) content.addView(searchBox, 0, new LinearLayout.LayoutParams(-1, Ui.dp(this, 44)));
        searchBox.setVisibility(View.VISIBLE);
        searchBox.requestFocus();
    }

    void applySearch() {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (screen != SCR_GRID && !q.isEmpty()) {
            // search globally from anywhere
            List<Data.Ch> res = new ArrayList<>();
            for (Data.Ch c : Data.all) {
                if (c.name.toLowerCase(Locale.ROOT).contains(q) || c.disp().contains(q)) res.add(c);
            }
            showGrid(res, "بحث: " + query);
            return;
        }
        if (screen == SCR_GRID) {
            if (q.isEmpty()) { showGrid(gridList, gridTitle); return; }
            List<Data.Ch> res = new ArrayList<>();
            for (Data.Ch c : gridList) {
                if (c.name.toLowerCase(Locale.ROOT).contains(q) || c.disp().contains(q)) res.add(c);
            }
            content.removeAllViews();
            reAddSearch();
            addGrid(content, res);
        }
    }

    void hideKeyboard() {
        try {
            InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            View v = getCurrentFocus();
            if (v != null) im.hideSoftInputFromWindow(v.getWindowToken(), 0);
        } catch (Exception ignored) {}
    }

    public void onBackPressed() {
        if (drawerOpen) { closeDrawer(); return; }
        if (searchBox != null && searchBox.getVisibility() == View.VISIBLE) { toggleSearch(); return; }
        if (screen == SCR_GRID && gridTitle.startsWith("بحث")) { showCountries(); return; }
        if (screen == SCR_GRID) { showCountry(selCountry); return; }
        if (screen == SCR_COUNTRY) { showCountries(); return; }
        super.onBackPressed();
    }
}
