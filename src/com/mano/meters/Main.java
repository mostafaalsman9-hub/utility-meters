package com.mano.meters;

import android.app.Activity;
import android.app.AlertDialog;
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
import java.text.SimpleDateFormat;
import java.util.*;

public class Main extends Activity {
    static final int BG = Color.parseColor("#0A0F1E"), CARD = Color.parseColor("#151D38"), ACC = Color.parseColor("#FACC15"),
            TXT = Color.parseColor("#F3F5FD"), SUB = Color.parseColor("#8F9BB8"), GRN = Color.parseColor("#4ADE80"), RD = Color.parseColor("#F87171"), DEEP = Color.parseColor("#1E2D66");
    static final String[] NM = {"⚡ كهرباء", "💧 مياه", "🔥 غاز"};
    static final String[] UN = {"kWh", "م³", "م³"};
    int[] cur = new int[3];
    SharedPreferences sp; JSONObject all; LinearLayout body, tabs; int tab = 0;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int c, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(dp(r)); return g; }
    TextView tv(String s, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
    String f1(double v) { return String.format(Locale.US, "%,.1f", v); }
    void save() { sp.edit().putString("all", all.toString()).apply(); render(); }
    String key(int t, int i) { return i == 0 ? "m" + t : "m" + t + "_" + i; }
    JSONArray people() { String k = "pp" + tab; JSONArray a = all.optJSONArray(k); if (a == null) { a = new JSONArray(); a.put("أنا"); try { all.put(k, a); } catch (Exception e) {} } return a; }
    JSONArray arrOf(int t, int i) { String k = key(t, i); JSONArray a = all.optJSONArray(k); if (a == null) { a = new JSONArray(); try { all.put(k, a); } catch (Exception e) {} } return a; }
    JSONArray arr() { return arrOf(tab, cur[tab]); }
    double[] last(JSONArray a) { int n = a.length(); if (n < 2) return null; JSONObject l = a.optJSONObject(n - 1), p = a.optJSONObject(n - 2); double use = l.optDouble("v") - p.optDouble("v"); double days = Math.max(1, (l.optLong("t") - p.optLong("t")) / 86400000.0); return new double[]{use, days}; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); sp = getSharedPreferences("d", 0);
        try { all = new JSONObject(sp.getString("all", "{}")); } catch (Exception e) { all = new JSONObject(); }
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG); sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(40), dp(16), dp(40)); sv.addView(c);
        c.addView(tv("🔢 عدّاداتي", 30, ACC, true));
        c.addView(tv("سجل قراءة العداد واعرف استهلاكك وتكلفته", 14, SUB, false));
        tabs = new LinearLayout(this); c.addView(tabs, lp(12));
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); c.addView(body, lp(10));
        setContentView(sv); render();
    }

    void render() {
        tabs.removeAllViews();
        for (int i = 0; i < 3; i++) { final int k = i; TextView t = tv(NM[i], 14, tab == i ? Color.BLACK : TXT, true); t.setPadding(dp(14), dp(10), dp(14), dp(10)); t.setBackground(bg(tab == i ? ACC : CARD, 14)); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.setMarginEnd(dp(6)); t.setOnClickListener(v -> { tab = k; render(); }); tabs.addView(t, p); }
        body.removeAllViews(); JSONArray pl = people(); if (cur[tab] >= pl.length()) cur[tab] = 0; JSONArray a = arr(); int n = a.length(); String u = UN[tab];
        HorizontalScrollView hs = new HorizontalScrollView(this); LinearLayout pr0 = new LinearLayout(this); hs.addView(pr0);
        for (int i = 0; i < pl.length(); i++) { final int k = i; TextView t = tv("👤 " + pl.optString(i), 14, cur[tab] == i ? Color.BLACK : TXT, true); t.setPadding(dp(12), dp(8), dp(12), dp(8)); t.setBackground(bg(cur[tab] == i ? GRN : CARD, 14)); LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(-2, -2); q.setMarginEnd(dp(6)); t.setOnClickListener(v -> { cur[tab] = k; render(); }); t.setOnLongClickListener(v -> { personMenu(k); return true; }); pr0.addView(t, q); }
        TextView ap = tv("＋ شخص", 14, ACC, true); ap.setPadding(dp(12), dp(8), dp(12), dp(8)); ap.setBackground(bg(CARD, 14)); ap.setOnClickListener(v -> addPerson()); pr0.addView(ap);
        body.addView(hs);
        if (pl.length() > 1) {
            double tot = 0, tc = 0, mx = -1, mn = 1e18; int nc = 0; String mxn = "", mnn = ""; StringBuilder sb = new StringBuilder(); boolean any = false;
            for (int i = 0; i < pl.length(); i++) { double[] r = last(arrOf(tab, i)); if (r != null) { any = true; tot += r[0]; sb.append(pl.optString(i)).append(": ").append(f1(r[0])).append(" ").append(u); if (hasCost(tab, i)) { double c = costOf(tab, i, r[0]); sb.append("  =  ").append(f1(c)).append(" ج.م"); tc += c; if (c > mx) { mx = c; mxn = pl.optString(i); } if (c < mn) { mn = c; mnn = pl.optString(i); } nc++; } sb.append("\n"); } }
            if (any) { LinearLayout g = new LinearLayout(this); g.setOrientation(LinearLayout.VERTICAL); g.setPadding(dp(14), dp(12), dp(14), dp(12)); g.setBackground(bg(CARD, 14)); g.addView(tv("إجمالي استهلاك الكل (آخر فترة لكل شخص)", 12, SUB, false)); g.addView(tv(f1(tot) + " " + u, 22, GRN, true), lp(2)); g.addView(tv(sb.toString().trim(), 13, TXT, false), lp(4)); if (nc > 0) g.addView(tv("إجمالي التكلفة: " + f1(tc) + " ج.م", 14, GRN, true), lp(4)); if (nc > 1) g.addView(tv("الفرق بين الأعلى (" + mxn + ") والأقل (" + mnn + "): " + f1(mx - mn) + " ج.م", 13, ACC, true), lp(2)); body.addView(g, lp(10)); }
        }
        TextView add = tv("＋ قراءة جديدة لـ " + pl.optString(cur[tab]), 16, Color.BLACK, true); add.setGravity(Gravity.CENTER); add.setPadding(dp(14), dp(14), dp(14), dp(14)); add.setBackground(bg(ACC, 16)); add.setOnClickListener(v -> addR()); body.addView(add);
        double price = priceOf(tab, cur[tab]); JSONArray trs = tiersOf(tab, cur[tab]);
        TextView pr = tv("💰 " + priceDesc(tab, cur[tab]) + "   (دوس للتعديل)", 14, ACC, true); pr.setPadding(dp(14), dp(12), dp(14), dp(12)); pr.setBackground(bg(CARD, 12)); pr.setOnClickListener(v -> priceMenu()); body.addView(pr, lp(10));
        if (n == 0) { body.addView(tv("اكتب قراءة العداد الحالية للشخص المختار. وبعد قراءتين يحسب الاستهلاك بينهم ومتوسطه اليومي والتكلفة.", 14, SUB, false), lp(14)); return; }
        if (n >= 2) {
            JSONObject l = a.optJSONObject(n - 1), p = a.optJSONObject(n - 2); double use = l.optDouble("v") - p.optDouble("v"); double days = Math.max(1, (l.optLong("t") - p.optLong("t")) / 86400000.0);
            LinearLayout s = new LinearLayout(this); s.setOrientation(LinearLayout.VERTICAL); s.setPadding(dp(16), dp(16), dp(16), dp(16)); s.setBackground(bg(DEEP, 20));
            s.addView(tv("آخر فترة", 13, SUB, false)); s.addView(tv(f1(use) + " " + u, 30, TXT, true), lp(2));
            s.addView(tv("المتوسط اليومي: " + f1(use / days) + " " + u + "   •   " + (int) Math.round(days) + " يوم", 14, ACC, true), lp(4));
            if (hasCost(tab, cur[tab])) { s.addView(tv("التكلفة التقريبية: " + f1(costOf(tab, cur[tab], use)) + " ج.م   •   الشهري المتوقع: " + f1(costOf(tab, cur[tab], use / days * 30)) + " ج.م", 14, GRN, true), lp(4)); if (trs.length() > 0) s.addView(tv(tierBreak(trs, use, u), 12, TXT, false), lp(4)); }
            if (n >= 3) { JSONObject p2 = a.optJSONObject(n - 3); double pu = p.optDouble("v") - p2.optDouble("v"), pd = Math.max(1, (p.optLong("t") - p2.optLong("t")) / 86400000.0); double ch = (use / days) / Math.max(0.0001, pu / pd) * 100 - 100; s.addView(tv((ch >= 0 ? "▲ زاد " : "▼ قل ") + f1(Math.abs(ch)) + "% عن الفترة اللي قبلها (بالمتوسط اليومي)", 13, ch > 5 ? RD : ch < -5 ? GRN : SUB, true), lp(4)); }
            body.addView(s, lp(12));
        }
        body.addView(tv("القراءات", 16, TXT, true), lp(16));
        SimpleDateFormat f = new SimpleDateFormat("d/M/yyyy", Locale.US);
        for (int i = n - 1; i >= 0; i--) { final int k = i; JSONObject o = a.optJSONObject(i); String d = i > 0 ? "   (+" + f1(o.optDouble("v") - a.optJSONObject(i - 1).optDouble("v")) + ")" : "";
            TextView t = tv(f1(o.optDouble("v")) + d + "   •   " + f.format(new Date(o.optLong("t"))), 14, TXT, false); t.setPadding(dp(14), dp(11), dp(14), dp(11)); t.setBackground(bg(CARD, 12));
            t.setOnLongClickListener(x -> { new AlertDialog.Builder(this).setMessage("حذف القراءة؟").setPositiveButton("حذف", (y, w) -> { arr().remove(k); save(); }).setNegativeButton("إلغاء", null).show(); return true; }); body.addView(t, lp(6)); }
        body.addView(tv("التكلفة بسعر ثابت أو بالشرائح اللي بتحددها أنت (الأرقام من عندك، التطبيق مش بيعرف الأسعار الرسمية). ضغطة طويلة تحذف.", 12, SUB, false), lp(14));
    }

    void addR() {
        final JSONArray a = arr(); double last = a.length() > 0 ? a.optJSONObject(a.length() - 1).optDouble("v") : 0;
        final EditText e = new EditText(this); e.setHint("قراءة العداد" + (last > 0 ? " (آخر: " + f1(last) + ")" : "")); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); e.setSingleLine(true);
        LinearLayout f = new LinearLayout(this); f.setPadding(dp(20), dp(10), dp(20), 0); f.addView(e, new LinearLayout.LayoutParams(-1, -2));
        final double lv = last;
        new AlertDialog.Builder(this).setTitle("قراءة " + NM[tab] + " - " + people().optString(cur[tab])).setView(f).setPositiveButton("حفظ", (x, w) -> { try { double v = Double.parseDouble(e.getText().toString().trim()); if (v < 0 || (a.length() > 0 && v < lv)) { Toast.makeText(this, "القراءة لازم تكون أكبر من أو تساوي آخر قراءة", Toast.LENGTH_LONG).show(); return; } JSONObject o = new JSONObject(); o.put("v", v); o.put("t", System.currentTimeMillis()); a.put(o); save(); } catch (Exception ex) { Toast.makeText(this, "اكتب رقم", Toast.LENGTH_SHORT).show(); } }).setNegativeButton("إلغاء", null).show();
    }

    void addPerson() {
        final EditText e = new EditText(this); e.setHint("اسم الشخص"); e.setSingleLine(true);
        LinearLayout f = new LinearLayout(this); f.setPadding(dp(20), dp(10), dp(20), 0); f.addView(e, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this).setTitle("إضافة شخص").setView(f).setPositiveButton("حفظ", (x, w) -> { String nm = e.getText().toString().trim(); if (nm.isEmpty()) return; people().put(nm); cur[tab] = people().length() - 1; save(); }).setNegativeButton("إلغاء", null).show();
    }

    void personMenu(final int k) {
        new AlertDialog.Builder(this).setTitle(people().optString(k)).setItems(new String[]{"تغيير الاسم", "حذف الشخص وقراءاته"}, (d, which) -> {
            if (which == 0) {
                final EditText e = new EditText(this); e.setText(people().optString(k)); e.setSingleLine(true);
                LinearLayout f = new LinearLayout(this); f.setPadding(dp(20), dp(10), dp(20), 0); f.addView(e, new LinearLayout.LayoutParams(-1, -2));
                new AlertDialog.Builder(this).setTitle("تغيير الاسم").setView(f).setPositiveButton("حفظ", (x, w) -> { String nm = e.getText().toString().trim(); if (nm.isEmpty()) return; try { people().put(k, nm); } catch (Exception ex) {} save(); }).setNegativeButton("إلغاء", null).show();
            } else {
                if (people().length() < 2) { Toast.makeText(this, "لازم يفضل شخص واحد على الأقل", Toast.LENGTH_SHORT).show(); return; }
                new AlertDialog.Builder(this).setMessage("حذف " + people().optString(k) + " وكل قراءاته؟").setPositiveButton("حذف", (x, w) -> {
                    JSONArray pl = people(), np = new JSONArray(); int cnt = pl.length();
                    try { for (int i = 0; i < cnt; i++) if (i != k) np.put(pl.optString(i));
                        JSONArray[] rs = new JSONArray[cnt]; for (int i = 0; i < cnt; i++) rs[i] = arrOf(tab, i);
                        int j = 0; for (int i = 0; i < cnt; i++) { if (i == k) continue; all.put(key(tab, j), rs[i]); j++; }
                        all.remove(key(tab, cnt - 1)); for (String pf : new String[]{"pr", "tr"}) { Object[] vs = new Object[cnt]; for (int i = 0; i < cnt; i++) vs[i] = all.opt(pf + tab + "_" + i); for (int i = 0; i < cnt; i++) all.remove(pf + tab + "_" + i); int jj = 0; for (int i = 0; i < cnt; i++) { if (i == k) continue; if (vs[i] != null) all.put(pf + tab + "_" + jj, vs[i]); jj++; } } if (cnt - 1 == 0) {} all.put("pp" + tab, np); cur[tab] = 0; } catch (Exception ex) {}
                    save(); }).setNegativeButton("إلغاء", null).show();
            }
        }).show();
    }

    double priceOf(int t, int i) { double p = all.optDouble("pr" + t + "_" + i, 0); return p > 0 ? p : all.optDouble("p" + t, 0); }
    JSONArray tiersOf(int t, int i) { JSONArray a = all.optJSONArray("tr" + t + "_" + i); if (a != null && a.length() > 0) return a; a = all.optJSONArray("tr" + t + "_d"); return a == null ? new JSONArray() : a; }
    boolean hasCost(int t, int i) { return tiersOf(t, i).length() > 0 || priceOf(t, i) > 0; }
    double costOf(int t, int i, double use) {
        JSONArray tr = tiersOf(t, i); if (tr.length() == 0) return use * priceOf(t, i);
        double c = 0, covered = 0;
        for (int k = 0; k < tr.length(); k++) { JSONObject o = tr.optJSONObject(k); double f = o.optDouble("f"), to = o.has("to") ? o.optDouble("to") : 1e18; double amt = Math.max(0, Math.min(use, to) - f); c += amt * o.optDouble("p"); covered = Math.max(covered, Math.min(use, to)); }
        return c;
    }
    String tierBreak(JSONArray tr, double use, String u) {
        StringBuilder sb = new StringBuilder("الشرائح:"); double uncovered = use;
        for (int k = 0; k < tr.length(); k++) { JSONObject o = tr.optJSONObject(k); double f = o.optDouble("f"), to = o.has("to") ? o.optDouble("to") : 1e18; double amt = Math.max(0, Math.min(use, to) - f); sb.append("\n").append(f1(f)).append("-").append(o.has("to") ? f1(to) : "∞").append(" ").append(u).append(" @ ").append(f1(o.optDouble("p"))).append(" : ").append(f1(amt)).append(" ").append(u).append(" = ").append(f1(amt * o.optDouble("p"))).append(" ج.م"); }
        return sb.toString();
    }
    String priceDesc(int t, int i) {
        JSONArray tr = tiersOf(t, i); String u = UN[t];
        if (tr.length() > 0) return "شرائح (" + tr.length() + ") " + (all.optJSONArray("tr" + t + "_" + i) != null && all.optJSONArray("tr" + t + "_" + i).length() > 0 ? "لـ " + people().optString(i) : "لكل الأشخاص");
        double p = priceOf(t, i); if (p <= 0) return "سعر الوحدة: غير محدد";
        return "سعر الوحدة: " + f1(p) + " ج.م/" + u + (all.optDouble("pr" + t + "_" + i, 0) > 0 ? " (لـ " + people().optString(i) + ")" : " (لكل الأشخاص)");
    }
    EditText num(String hint) { EditText e = new EditText(this); e.setHint(hint); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); e.setSingleLine(true); return e; }
    void priceMenu() {
        final String nm = people().optString(cur[tab]);
        new AlertDialog.Builder(this).setTitle("السعر والشرائح").setItems(new String[]{"سعر ثابت لـ " + nm, "سعر ثابت لكل الأشخاص", "إضافة شريحة لـ " + nm + " (من..إلى..سعر)", "إضافة شريحة لكل الأشخاص", "مسح شرائح " + nm, "مسح شرائح الكل", "مسح سعر " + nm}, (d, w) -> {
            try {
                if (w == 0) askPrice(true); else if (w == 1) askPrice(false); else if (w == 2) askTier(true); else if (w == 3) askTier(false);
                else if (w == 4) { all.remove("tr" + tab + "_" + cur[tab]); save(); } else if (w == 5) { all.remove("tr" + tab + "_d"); save(); } else { all.remove("pr" + tab + "_" + cur[tab]); save(); }
            } catch (Exception ex) {}
        }).show();
    }
    void askPrice(final boolean person) {
        final EditText e = num("سعر الوحدة بالجنيه");
        LinearLayout f = new LinearLayout(this); f.setPadding(dp(20), dp(10), dp(20), 0); f.addView(e, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this).setTitle(person ? "سعر " + people().optString(cur[tab]) : "السعر لكل الأشخاص").setView(f).setPositiveButton("حفظ", (x, w) -> { try { double v = Double.parseDouble(e.getText().toString().trim()); if (v < 0) return; all.put(person ? "pr" + tab + "_" + cur[tab] : "p" + tab, v); save(); } catch (Exception ex) { Toast.makeText(this, "اكتب رقم", Toast.LENGTH_SHORT).show(); } }).setNegativeButton("إلغاء", null).show();
    }
    void askTier(final boolean person) {
        final EditText a = num("من (كمية)"), b = num("إلى (اتركه فاضي = بلا حد)"), c = num("سعر الوحدة في الشريحة");
        LinearLayout f = new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); f.setPadding(dp(20), dp(10), dp(20), 0); f.addView(a); f.addView(b); f.addView(c);
        new AlertDialog.Builder(this).setTitle("شريحة جديدة").setView(f).setPositiveButton("حفظ", (x, w) -> { try {
            double fr = Double.parseDouble(a.getText().toString().trim()), pr = Double.parseDouble(c.getText().toString().trim()); String bs = b.getText().toString().trim();
            if (fr < 0 || pr < 0) throw new Exception(); JSONObject o = new JSONObject(); o.put("f", fr); if (!bs.isEmpty()) { double to = Double.parseDouble(bs); if (to <= fr) { Toast.makeText(this, "الحد الأعلى لازم يكون أكبر من البداية", Toast.LENGTH_LONG).show(); return; } o.put("to", to); } o.put("p", pr);
            String k = person ? "tr" + tab + "_" + cur[tab] : "tr" + tab + "_d"; JSONArray t = all.optJSONArray(k); if (t == null) { t = new JSONArray(); all.put(k, t); }
            if (person && t.length() == 0) { JSONArray dflt = all.optJSONArray("tr" + tab + "_d"); } t.put(o); save(); } catch (Exception ex) { Toast.makeText(this, "اكتب أرقام صحيحة", Toast.LENGTH_SHORT).show(); } }).setNegativeButton("إلغاء", null).show();
    }
}
