package com.mano.meters;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Main extends Activity {
    static final int BG = Color.parseColor("#F1F5F9"), CARD = Color.WHITE, HEAD = Color.parseColor("#0F3D3E"), ACC = Color.parseColor("#0D9488"),
            AMB = Color.parseColor("#D97706"), TXT = Color.parseColor("#0F172A"), SUB = Color.parseColor("#475569"), GRN = Color.parseColor("#15803D"),
            RD = Color.parseColor("#B91C1C"), SOFT = Color.parseColor("#E2E8F0"), SEL = Color.parseColor("#CCFBF1");
    SharedPreferences sp; JSONObject db; LinearLayout body, drawerList; View drawer, scrim; TextView title; int sel = -1; boolean drawerOpen = false;
    SimpleDateFormat DF = new SimpleDateFormat("d/M/yyyy", Locale.US);

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int c, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(dp(r)); return g; }
    GradientDrawable bgs(int c, int r, int stroke) { GradientDrawable g = bg(c, r); g.setStroke(dp(1), stroke); return g; }
    TextView tv(String s, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
    String n(double v) { return v == Math.rint(v) ? String.format(Locale.US, "%,.0f", v) : String.format(Locale.US, "%,.2f", v); }
    JSONArray people() { return db.optJSONArray("people"); }
    long dayStart(long t) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(t); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis(); }

    // ---------- النسخ الاحتياطي ----------
    static File bdir(Context c) { File d = c.getExternalFilesDir("backups"); if (d == null) d = new File(c.getFilesDir(), "backups"); d.mkdirs(); return d; }
    static void writeBackup(Context c, String json) {
        try {
            File d = bdir(c); String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            String wrapped = "{\"app\":\"utility-meters\",\"saved\":" + System.currentTimeMillis() + ",\"db\":" + json + "}";
            for (String nm : new String[]{"meters-" + day + ".json", "latest.json"}) { FileOutputStream o = new FileOutputStream(new File(d, nm)); o.write(wrapped.getBytes("UTF-8")); o.close(); }
            File[] fs = d.listFiles((x, nm) -> nm.startsWith("meters-")); if (fs != null && fs.length > 30) { Arrays.sort(fs); for (int i = 0; i < fs.length - 30; i++) fs[i].delete(); }
        } catch (Exception e) {}
    }
    static String readFile(File f) throws Exception { FileInputStream i = new FileInputStream(f); ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[4096]; int r; while ((r = i.read(buf)) > 0) b.write(buf, 0, r); i.close(); return b.toString("UTF-8"); }
    void scheduleDaily() {
        try { JobScheduler js = (JobScheduler) getSystemService(Context.JOB_SCHEDULER_SERVICE); for (JobInfo j : js.getAllPendingJobs()) if (j.getId() == 77) return;
            js.schedule(new JobInfo.Builder(77, new ComponentName(this, BackupService.class)).setPeriodic(24L * 3600 * 1000).build()); } catch (Exception e) {}
    }
    // يقبل نص نسخة (من ملف أو لصق) ويستبدل البيانات
    boolean restoreText(String s) {
        try { JSONObject o = new JSONObject(s.trim()); JSONObject d = o.has("db") ? o.getJSONObject("db") : o; if (d.optJSONArray("people") == null) return false; db = d; sel = -1; save(); return true; } catch (Exception e) { return false; }
    }
    void save() { String j = db.toString(); sp.edit().putString("v2", j).apply(); writeBackup(this, j); render(); }

    // نقل بيانات النسخة 1.x: كل فرق بين قراءتين يتحول لاستهلاك بسعر الشخص
    JSONObject migrate() {
        JSONObject d = new JSONObject();
        try {
            JSONObject old = new JSONObject(sp.getString("all", "{}")); JSONArray np = new JSONArray(); long first = 0;
            JSONArray names = old.optJSONArray("pp0"); int cnt = names != null ? names.length() : (old.optJSONArray("m0") != null ? 1 : 0);
            for (int i = 0; i < cnt; i++) {
                JSONObject p = new JSONObject(); p.put("n", names != null ? names.optString(i) : "أنا");
                double pr = old.optDouble("pr0_" + i, 0); if (pr <= 0) pr = old.optDouble("p0", 0); p.put("price", pr);
                JSONArray rs = old.optJSONArray(i == 0 ? "m0" : "m0_" + i), es = new JSONArray();
                if (rs != null) for (int k = 1; k < rs.length(); k++) { JSONObject a = rs.optJSONObject(k - 1), z = rs.optJSONObject(k); JSONObject e = new JSONObject(); e.put("f", a.optDouble("v")); e.put("to", z.optDouble("v")); e.put("k", z.optDouble("v") - a.optDouble("v")); e.put("p", pr); e.put("t", z.optLong("t")); es.put(e); if (first == 0 || z.optLong("t") < first) first = z.optLong("t"); }
                p.put("e", es); p.put("pay", new JSONArray()); np.put(p);
            }
            d.put("people", np); d.put("start", dayStart(first > 0 ? first : System.currentTimeMillis()));
        } catch (Exception e) { try { d.put("people", new JSONArray()); d.put("start", dayStart(System.currentTimeMillis())); } catch (Exception x) {} }
        return d;
    }

    // [إجمالي كيلو، إجمالي تكلفة، مدفوع، كيلو غير مسدد، المتبقي]
    double[] calc(JSONObject p) {
        long st = db.optLong("start"); List<JSONObject> es = new ArrayList<>(); JSONArray ea = p.optJSONArray("e"); double kw = 0, cost = 0, paid = 0;
        for (int i = 0; i < ea.length(); i++) { JSONObject e = ea.optJSONObject(i); if (e.optLong("t") >= st) es.add(e); }
        Collections.sort(es, (a, b) -> Long.compare(a.optLong("t"), b.optLong("t")));
        JSONArray pa = p.optJSONArray("pay"); for (int i = 0; i < pa.length(); i++) if (pa.optJSONObject(i).optLong("t") >= st) paid += pa.optJSONObject(i).optDouble("a");
        double pool = paid, unk = 0;
        for (JSONObject e : es) { double k = e.optDouble("k"), pr = e.optDouble("p"), c = k * pr; kw += k; cost += c; if (pool >= c) pool -= c; else { double rem = c - pool; pool = 0; unk += pr > 0 ? rem / pr : 0; } }
        return new double[]{kw, cost, paid, unk, cost - paid};
    }

    String status(double rem) { return rem > 0.005 ? "عليه " + n(rem) + " ج.م" : rem < -0.005 ? "فاضل له " + n(-rem) + " ج.م" : "خالص ✅"; }

    String personReport(JSONObject p) {
        double[] r = calc(p); String nm = p.optString("n"); StringBuilder s = new StringBuilder();
        s.append("تقرير الكهرباء - ").append(nm).append("\nمن ").append(DF.format(new Date(db.optLong("start")))).append(" إلى ").append(DF.format(new Date())).append("\n");
        s.append("الاستهلاك: ").append(n(r[0])).append(" كيلووات ساعة\nإجمالي المطلوب: ").append(n(r[1])).append(" ج.م\nالمدفوع: ").append(n(r[2])).append(" ج.م\n");
        if (r[4] > 0.005) s.append(nm).append(" متأخر في الدفع: عليه ").append(n(r[4])).append(" ج.م (").append(n(r[3])).append(" كيلووات غير مسددة)");
        else if (r[4] < -0.005) s.append("الحالة: فاضل له ").append(n(-r[4])).append(" ج.م"); else s.append("الحالة: خالص");
        return s.toString();
    }

    String ownerReport() {
        JSONArray pl = people(); double kw = 0, cost = 0, paid = 0, dueK = 0, dueM = 0, credit = 0; StringBuilder late = new StringBuilder();
        for (int i = 0; i < pl.length(); i++) { double[] r = calc(pl.optJSONObject(i)); kw += r[0]; cost += r[1]; paid += r[2]; if (r[4] > 0.005) { dueM += r[4]; dueK += r[3]; late.append("\n• ").append(pl.optJSONObject(i).optString("n")).append(": ").append(n(r[3])).append(" كيلووات = ").append(n(r[4])).append(" ج.م"); } else if (r[4] < -0.005) credit += -r[4]; }
        StringBuilder s = new StringBuilder("تقرير المالك\nمن " + DF.format(new Date(db.optLong("start"))) + " إلى " + DF.format(new Date()) + "\n");
        s.append("إجمالي الاستهلاك: ").append(n(kw)).append(" كيلووات ساعة\nإجمالي الفلوس: ").append(n(cost)).append(" ج.م\nتم تحصيله: ").append(n(paid)).append(" ج.م\n");
        s.append("المطلوب جمعه: ").append(n(dueK)).append(" كيلووات  /  ").append(n(dueM)).append(" ج.م"); if (late.length() > 0) s.append(late);
        if (credit > 0.005) s.append("\nرصيد زيادة للناس: ").append(n(credit)).append(" ج.م");
        return s.toString();
    }

    // ---------- الشاشة ----------
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); sp = getSharedPreferences("d", 0);
        boolean fresh = false; String saved = sp.getString("v2", null);
        try { db = new JSONObject(saved == null ? "" : saved); } catch (Exception e) {
            File lf = new File(bdir(this), "latest.json"); boolean hadOld = sp.getString("all", null) != null;
            db = null;
            if (!hadOld && lf.exists()) { try { JSONObject o = new JSONObject(readFile(lf)); db = o.getJSONObject("db"); fresh = true; } catch (Exception x) { db = null; } }
            if (db == null) db = migrate();
            sp.edit().putString("v2", db.toString()).apply();
        }
        FrameLayout root = new FrameLayout(this); root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); root.setBackgroundColor(BG);
        LinearLayout main = new LinearLayout(this); main.setOrientation(LinearLayout.VERTICAL); root.addView(main, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout bar = new LinearLayout(this); bar.setBackgroundColor(HEAD); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setPadding(dp(8), dp(34), dp(16), dp(10));
        TextView mb = tv("☰", 28, Color.WHITE, true); mb.setPadding(dp(14), dp(4), dp(14), dp(4)); mb.setOnClickListener(v -> toggleDrawer(!drawerOpen)); bar.addView(mb);
        title = tv("⚡ عدّاداتي", 22, Color.WHITE, true); bar.addView(title); main.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        ScrollView sv = new ScrollView(this); main.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(dp(14), dp(14), dp(14), dp(40)); sv.addView(body);
        scrim = new View(this); scrim.setBackgroundColor(Color.parseColor("#80000000")); scrim.setVisibility(View.GONE); scrim.setOnClickListener(v -> toggleDrawer(false)); root.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        ScrollView ds = new ScrollView(this); ds.setBackgroundColor(Color.WHITE); ds.setVisibility(View.GONE); drawer = ds;
        drawerList = new LinearLayout(this); drawerList.setOrientation(LinearLayout.VERTICAL); drawerList.setPadding(0, 0, 0, dp(30)); ds.addView(drawerList);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(dp(290), -1); dlp.gravity = Gravity.START; root.addView(ds, dlp);
        setContentView(root); render(); scheduleDaily();
        if (fresh) Toast.makeText(this, "تم استرجاع آخر نسخة احتياطية تلقائياً", Toast.LENGTH_LONG).show();
        else if (saved != null) writeBackup(this, db.toString());
    }

    void toggleDrawer(boolean open) {
        drawerOpen = open; if (open) buildDrawer();
        drawer.setVisibility(open ? View.VISIBLE : View.GONE); scrim.setVisibility(open ? View.VISIBLE : View.GONE);
        if (open) { drawer.setTranslationX(dp(290)); drawer.animate().translationX(0).setDuration(180).start(); }
    }
    @Override public void onBackPressed() { if (drawerOpen) toggleDrawer(false); else super.onBackPressed(); }

    TextView btn(String s, int color, int txt) { TextView b = tv(s, 15, txt, true); b.setGravity(Gravity.CENTER); b.setPadding(dp(10), dp(14), dp(10), dp(14)); b.setBackground(bg(color, 12)); return b; }
    LinearLayout row2(View a, View b) { LinearLayout r = new LinearLayout(this); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.setMarginEnd(dp(8)); LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1); r.addView(a, p); if (b != null) r.addView(b, q); else q.weight = 1; return r; }
    LinearLayout card() { LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(16), dp(16), dp(16)); c.setBackground(bgs(CARD, 16, SOFT)); return c; }

    TextView drawerItem(String s, boolean active, final Runnable r) {
        TextView t = tv(s, 17, active ? HEAD : TXT, active); t.setPadding(dp(20), dp(15), dp(20), dp(15)); if (active) t.setBackgroundColor(SEL); t.setOnClickListener(v -> { toggleDrawer(false); r.run(); }); return t;
    }
    void buildDrawer() {
        drawerList.removeAllViews(); JSONArray pl = people();
        TextView h = tv("⚡ عدّاداتي", 22, Color.WHITE, true); h.setBackgroundColor(HEAD); h.setPadding(dp(20), dp(40), dp(20), dp(18)); drawerList.addView(h);
        drawerList.addView(drawerItem("🏠  الإجمالي والتقرير", sel == -1, () -> { sel = -1; render(); }));
        TextView sec = tv("الأشخاص", 13, SUB, true); sec.setPadding(dp(20), dp(14), dp(20), dp(4)); drawerList.addView(sec);
        for (int i = 0; i < pl.length(); i++) { final int k = i; double[] r = calc(pl.optJSONObject(i)); String st = r[4] > 0.005 ? "  •  عليه " + n(r[4]) : r[4] < -0.005 ? "  •  له " + n(-r[4]) : "  •  خالص";
            drawerList.addView(drawerItem("👤  " + pl.optJSONObject(i).optString("n") + st, sel == i, () -> { sel = k; render(); })); }
        drawerList.addView(drawerItem("＋  إضافة شخص", false, () -> addPerson()));
        View ln = new View(this); ln.setBackgroundColor(SOFT); drawerList.addView(ln, new LinearLayout.LayoutParams(-1, dp(1)));
        TextView s2 = tv("النسخ الاحتياطي", 13, SUB, true); s2.setPadding(dp(20), dp(14), dp(20), dp(4)); drawerList.addView(s2);
        File lf = new File(bdir(this), "latest.json"); String when = lf.exists() ? new SimpleDateFormat("d/M/yyyy h:mm a", Locale.US).format(new Date(lf.lastModified())) : "لسه";
        TextView lt = tv("آخر نسخة: " + when + "\nبتتحفظ تلقائياً كل يوم وعند كل تعديل", 12, SUB, false); lt.setPadding(dp(20), 0, dp(20), dp(6)); drawerList.addView(lt);
        drawerList.addView(drawerItem("💾  حفظ نسخة الآن", false, () -> { writeBackup(this, db.toString()); Toast.makeText(this, "تم الحفظ", Toast.LENGTH_SHORT).show(); }));
        drawerList.addView(drawerItem("♻️  استرجاع نسخة", false, () -> restoreMenu()));
        drawerList.addView(drawerItem("📤  مشاركة نسخة (نص)", false, () -> { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, "{\"app\":\"utility-meters\",\"db\":" + db.toString() + "}"); startActivity(Intent.createChooser(i, "مشاركة النسخة")); }));
        drawerList.addView(drawerItem("📥  لصق نسخة نصية", false, () -> pasteRestore()));
    }

    void restoreMenu() {
        File[] fs = bdir(this).listFiles((x, nm) -> nm.startsWith("meters-")); if (fs == null || fs.length == 0) { Toast.makeText(this, "مفيش نسخ محفوظة لسه", Toast.LENGTH_LONG).show(); return; }
        Arrays.sort(fs, (a, b) -> b.getName().compareTo(a.getName())); final File[] list = fs; String[] names = new String[fs.length];
        for (int i = 0; i < fs.length; i++) names[i] = fs[i].getName().replace("meters-", "").replace(".json", "");
        new AlertDialog.Builder(this).setTitle("اختار نسخة للاسترجاع").setItems(names, (d, w) -> {
            final File f = list[w]; new AlertDialog.Builder(this).setMessage("الاسترجاع هيستبدل كل البيانات الحالية بنسخة " + names[w] + ". متأكد؟").setPositiveButton("استرجع", (x, y) -> {
                boolean ok = false; try { ok = restoreText(readFile(f)); } catch (Exception e) {} Toast.makeText(this, ok ? "تم الاسترجاع" : "الملف مش سليم", Toast.LENGTH_LONG).show(); }).setNegativeButton("إلغاء", null).show(); }).setNegativeButton("إغلاق", null).show();
    }
    void pasteRestore() {
        final EditText e = new EditText(this); e.setHint("الصق نص النسخة هنا"); e.setMinLines(4);
        new AlertDialog.Builder(this).setTitle("استرجاع من نص").setMessage("هيستبدل البيانات الحالية.").setView(form(e)).setPositiveButton("استرجع", (x, w) -> Toast.makeText(this, restoreText(e.getText().toString()) ? "تم الاسترجاع" : "النص مش سليم", Toast.LENGTH_LONG).show()).setNegativeButton("إلغاء", null).show();
    }

    void render() {
        body.removeAllViews(); JSONArray pl = people(); if (sel >= pl.length()) sel = -1;
        if (sel == -1) overview(pl); else personScreen(sel);
    }

    void overview(JSONArray pl) {
        title.setText("⚡ الإجمالي");
        LinearLayout sd = card(); sd.addView(tv("بداية الحساب", 14, SUB, false)); sd.addView(tv("📅 " + DF.format(new Date(db.optLong("start"))), 22, TXT, true), lp(2));
        TextView cb = btn("تغيير تاريخ البداية", SOFT, TXT); sd.addView(cb, lp(8)); cb.setOnClickListener(v -> pickDate(db.optLong("start"), t -> { try { db.put("start", dayStart(t)); } catch (Exception e) {} save(); })); body.addView(sd);
        if (pl.length() == 0) { TextView a = btn("＋ إضافة أول شخص", ACC, Color.WHITE); a.setOnClickListener(v -> addPerson()); body.addView(a, lp(12)); body.addView(tv("ضيف شخص بسعر الكيلو بتاعه، وبعدها سجّل استهلاكه (من كيلو كذا لكيلو كذا) ودفعاته. تقدر تفتح القائمة ☰ من فوق.", 15, SUB, false), lp(12)); return; }
        double dueK = 0, dueM = 0, kw = 0, cost = 0, paid = 0;
        for (int i = 0; i < pl.length(); i++) { double[] r = calc(pl.optJSONObject(i)); kw += r[0]; cost += r[1]; paid += r[2]; if (r[4] > 0.005) { dueM += r[4]; dueK += r[3]; } }
        LinearLayout o = card(); o.setBackground(bg(HEAD, 18)); o.addView(tv("المطلوب جمعه من الكل", 14, Color.parseColor("#99F6E4"), false)); o.addView(tv(n(dueM) + " ج.م", 34, Color.WHITE, true), lp(2)); o.addView(tv(n(dueK) + " كيلووات ساعة", 18, Color.parseColor("#FDE68A"), true), lp(2));
        o.addView(tv("إجمالي الاستهلاك " + n(kw) + " ك.و  •  إجمالي الفلوس " + n(cost) + "  •  اتحصل " + n(paid), 13, Color.WHITE, false), lp(8));
        TextView orp = btn("📄 تقرير المالك", Color.WHITE, HEAD); o.addView(orp, lp(10)); orp.setOnClickListener(v -> showReport("تقرير المالك", ownerReport())); body.addView(o, lp(12));
        for (int i = 0; i < pl.length(); i++) { final int k = i; JSONObject p = pl.optJSONObject(i); double[] r = calc(p);
            LinearLayout c = card(); c.addView(tv("👤 " + p.optString("n"), 20, TXT, true));
            c.addView(tv(n(r[0]) + " كيلووات  •  السعر " + n(p.optDouble("price")) + " ج.م", 14, SUB, false), lp(2));
            c.addView(tv(status(r[4]) + (r[4] > 0.005 ? "  (" + n(r[3]) + " كيلووات)" : ""), 19, r[4] > 0.005 ? RD : GRN, true), lp(4));
            TextView op = btn("فتح الحساب", ACC, Color.WHITE); c.addView(op, lp(10)); op.setOnClickListener(v -> { sel = k; render(); }); body.addView(c, lp(12)); }
    }

    void personScreen(final int idx) {
        final JSONObject p = people().optJSONObject(idx); double[] r = calc(p); title.setText("👤 " + p.optString("n"));
        LinearLayout h = card(); h.setBackground(bg(r[4] > 0.005 ? Color.parseColor("#FEE2E2") : Color.parseColor("#DCFCE7"), 18));
        h.addView(tv(status(r[4]), 30, r[4] > 0.005 ? RD : GRN, true)); if (r[4] > 0.005) h.addView(tv("وده " + n(r[3]) + " كيلووات ساعة", 16, TXT, true), lp(2));
        h.addView(tv("الاستهلاك " + n(r[0]) + " كيلووات   •   المطلوب " + n(r[1]) + " ج.م   •   المدفوع " + n(r[2]) + " ج.م", 14, TXT, false), lp(8));
        h.addView(tv("سعر الكيلو: " + n(p.optDouble("price")) + " ج.م   •   من " + DF.format(new Date(db.optLong("start"))), 14, SUB, false), lp(4)); body.addView(h);
        TextView b1 = btn("⚡ تسجيل استهلاك", ACC, Color.WHITE), b2 = btn("💵 تسجيل دفعة", GRN, Color.WHITE), b3 = btn("📄 تقرير " + p.optString("n"), HEAD, Color.WHITE), b4 = btn("💲 تغيير السعر", AMB, Color.WHITE), b5 = btn("✏️ تغيير الاسم", SOFT, TXT), b6 = btn("🗑 حذف الشخص", Color.parseColor("#FEE2E2"), RD);
        b1.setOnClickListener(v -> addUse(idx)); b2.setOnClickListener(v -> addPay(idx)); b3.setOnClickListener(v -> showReport("تقرير " + p.optString("n"), personReport(p))); b4.setOnClickListener(v -> askPrice(idx)); b5.setOnClickListener(v -> rename(idx)); b6.setOnClickListener(v -> delPerson(idx));
        body.addView(row2(b1, b2), lp(12)); body.addView(row2(b3, b4), lp(8)); body.addView(row2(b5, b6), lp(8));
        body.addView(tv("السجل", 18, TXT, true), lp(18));
        List<Object[]> rows = new ArrayList<>(); JSONArray ea = p.optJSONArray("e"), pa = p.optJSONArray("pay");
        for (int i = 0; i < ea.length(); i++) rows.add(new Object[]{ea.optJSONObject(i).optLong("t"), 0, i});
        for (int i = 0; i < pa.length(); i++) rows.add(new Object[]{pa.optJSONObject(i).optLong("t"), 1, i});
        Collections.sort(rows, (a, b) -> Long.compare((Long) b[0], (Long) a[0]));
        if (rows.isEmpty()) body.addView(tv("لسه مفيش سجل. اضغط \"تسجيل استهلاك\" أو \"تسجيل دفعة\".", 14, SUB, false), lp(6));
        for (Object[] row : rows) { final boolean pay = (Integer) row[1] == 1; final int k = (Integer) row[2]; String s;
            if (pay) { JSONObject y = pa.optJSONObject(k); s = "💵 دفعة " + n(y.optDouble("a")) + " ج.م\n" + DF.format(new Date(y.optLong("t"))); }
            else { JSONObject e = ea.optJSONObject(k); s = "⚡ من " + n(e.optDouble("f")) + " إلى " + n(e.optDouble("to")) + " = " + n(e.optDouble("k")) + " كيلووات\n× " + n(e.optDouble("p")) + " = " + n(e.optDouble("k") * e.optDouble("p")) + " ج.م  •  " + DF.format(new Date(e.optLong("t"))); }
            LinearLayout rw = new LinearLayout(this); rw.setGravity(Gravity.CENTER_VERTICAL); rw.setPadding(dp(14), dp(10), dp(8), dp(10)); rw.setBackground(bgs(CARD, 12, SOFT));
            rw.addView(tv(s, 14, TXT, false), new LinearLayout.LayoutParams(0, -2, 1));
            TextView del = tv("🗑", 22, RD, false); del.setPadding(dp(14), dp(8), dp(14), dp(8)); del.setOnClickListener(x -> new AlertDialog.Builder(this).setMessage("حذف السطر ده؟").setPositiveButton("حذف", (y, w) -> { (pay ? p.optJSONArray("pay") : p.optJSONArray("e")).remove(k); save(); }).setNegativeButton("إلغاء", null).show()); rw.addView(del);
            body.addView(rw, lp(8)); }
    }

    void rename(final int idx) { final JSONObject p = people().optJSONObject(idx); final EditText e = new EditText(this); e.setText(p.optString("n")); e.setSingleLine(true);
        new AlertDialog.Builder(this).setTitle("تغيير الاسم").setView(form(e)).setPositiveButton("حفظ", (x, w) -> { String s = e.getText().toString().trim(); if (s.isEmpty()) return; try { p.put("n", s); } catch (Exception ex) {} save(); }).setNegativeButton("إلغاء", null).show(); }
    void delPerson(final int idx) { final JSONObject p = people().optJSONObject(idx);
        new AlertDialog.Builder(this).setMessage("حذف " + p.optString("n") + " وكل استهلاكه ودفعاته؟ (فيه نسخة احتياطية تقدر ترجع منها)").setPositiveButton("حذف", (x, w) -> { people().remove(idx); sel = -1; save(); }).setNegativeButton("إلغاء", null).show(); }

    void showReport(String title, final String text) {
        ScrollView s = new ScrollView(this); TextView t = tv(text, 16, Color.BLACK, false); t.setTextIsSelectable(true); t.setPadding(dp(20), dp(10), dp(20), dp(10)); s.addView(t);
        new AlertDialog.Builder(this).setTitle(title).setView(s).setPositiveButton("مشاركة", (x, w) -> { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, text); startActivity(Intent.createChooser(i, "مشاركة التقرير")); }).setNegativeButton("إغلاق", null).show();
    }

    interface DateCb { void got(long t); }
    void pickDate(long init, final DateCb cb) {
        Calendar c = Calendar.getInstance(); c.setTimeInMillis(init);
        new DatePickerDialog(this, (v, y, m, d) -> { Calendar z = Calendar.getInstance(); z.set(y, m, d, 12, 0, 0); cb.got(z.getTimeInMillis()); }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }
    EditText num(String hint) { EditText e = new EditText(this); e.setHint(hint); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); e.setSingleLine(true); return e; }
    LinearLayout form(View... vs) { LinearLayout f = new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); f.setPadding(dp(20), dp(10), dp(20), 0); for (View v : vs) f.addView(v, new LinearLayout.LayoutParams(-1, -2)); return f; }
    TextView dateBtn(final long[] holder) { final TextView t = tv("📅 " + DF.format(new Date(holder[0])) + " (دوس لتغيير التاريخ)", 15, ACC, true); t.setPadding(0, dp(14), 0, dp(8)); t.setOnClickListener(v -> pickDate(holder[0], x -> { holder[0] = x; t.setText("📅 " + DF.format(new Date(x)) + " (دوس لتغيير التاريخ)"); })); return t; }

    void addPerson() {
        final EditText nm = new EditText(this); nm.setHint("اسم الشخص"); nm.setSingleLine(true); final EditText pr = num("سعر الكيلو بالجنيه (مثلاً 2.5)");
        new AlertDialog.Builder(this).setTitle("إضافة شخص").setView(form(nm, pr)).setPositiveButton("حفظ", (x, w) -> { try {
            String s = nm.getText().toString().trim(); double p = Double.parseDouble(pr.getText().toString().trim()); if (s.isEmpty() || p < 0) throw new Exception();
            JSONObject o = new JSONObject(); o.put("n", s); o.put("price", p); o.put("e", new JSONArray()); o.put("pay", new JSONArray()); people().put(o); sel = people().length() - 1; save(); } catch (Exception ex) { Toast.makeText(this, "اكتب الاسم والسعر", Toast.LENGTH_SHORT).show(); } }).setNegativeButton("إلغاء", null).show();
    }

    void askPrice(final int idx) {
        final JSONObject p = people().optJSONObject(idx); final EditText e = num("سعر الكيلو الجديد"); e.setText(n(p.optDouble("price")).replace(",", ""));
        new AlertDialog.Builder(this).setTitle("سعر الكيلو لـ " + p.optString("n")).setMessage("السعر الجديد يطبق على الاستهلاك اللي تسجله من دلوقتي. القديم يفضل بسعره.").setView(form(e)).setPositiveButton("حفظ", (x, w) -> { try { double v = Double.parseDouble(e.getText().toString().trim()); if (v < 0) return; p.put("price", v); save(); } catch (Exception ex) { Toast.makeText(this, "اكتب رقم", Toast.LENGTH_SHORT).show(); } }).setNegativeButton("إلغاء", null).show();
    }

    void addUse(final int idx) {
        final JSONObject p = people().optJSONObject(idx); JSONArray ea = p.optJSONArray("e"); double last = 0; long lt = 0;
        for (int i = 0; i < ea.length(); i++) { JSONObject e = ea.optJSONObject(i); if (e.optLong("t") >= lt) { lt = e.optLong("t"); last = e.optDouble("to"); } }
        final EditText f = num("من كيلو (مثلاً 100)"); if (ea.length() > 0) f.setText(n(last).replace(",", "")); final EditText t = num("إلى كيلو (مثلاً 150)"); final long[] d = {System.currentTimeMillis()};
        new AlertDialog.Builder(this).setTitle("استهلاك " + p.optString("n")).setMessage("الفرق بين الرقمين بيتضاف لاستهلاكه بسعر " + n(p.optDouble("price")) + " ج.م للكيلو").setView(form(f, t, dateBtn(d))).setPositiveButton("حفظ", (x, w) -> { try {
            double a = Double.parseDouble(f.getText().toString().trim()), z = Double.parseDouble(t.getText().toString().trim()); if (a < 0 || z <= a) { Toast.makeText(this, "الرقم التاني لازم يكون أكبر من الأول", Toast.LENGTH_LONG).show(); return; }
            JSONObject e = new JSONObject(); e.put("f", a); e.put("to", z); e.put("k", z - a); e.put("p", p.optDouble("price")); e.put("t", d[0]); p.optJSONArray("e").put(e); save(); } catch (Exception ex) { Toast.makeText(this, "اكتب أرقام", Toast.LENGTH_SHORT).show(); } }).setNegativeButton("إلغاء", null).show();
    }

    void addPay(final int idx) {
        final JSONObject p = people().optJSONObject(idx); double[] r = calc(p); final EditText a = num("المبلغ المدفوع بالجنيه"); if (r[4] > 0.005) a.setHint("المبلغ المدفوع (المطلوب " + n(r[4]) + ")"); final long[] d = {System.currentTimeMillis()};
        new AlertDialog.Builder(this).setTitle("دفعة من " + p.optString("n")).setView(form(a, dateBtn(d))).setPositiveButton("حفظ", (x, w) -> { try {
            double v = Double.parseDouble(a.getText().toString().trim()); if (v <= 0) throw new Exception(); JSONObject y = new JSONObject(); y.put("a", v); y.put("t", d[0]); p.optJSONArray("pay").put(y); save(); } catch (Exception ex) { Toast.makeText(this, "اكتب مبلغ", Toast.LENGTH_SHORT).show(); } }).setNegativeButton("إلغاء", null).show();
    }
}
