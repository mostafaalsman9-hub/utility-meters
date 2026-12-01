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
            double tot = 0; StringBuilder sb = new StringBuilder(); boolean any = false;
            for (int i = 0; i < pl.length(); i++) { double[] r = last(arrOf(tab, i)); if (r != null) { any = true; tot += r[0]; sb.append(pl.optString(i)).append(": ").append(f1(r[0])).append(" ").append(u).append("\n"); } }
            if (any) { LinearLayout g = new LinearLayout(this); g.setOrientation(LinearLayout.VERTICAL); g.setPadding(dp(14), dp(12), dp(14), dp(12)); g.setBackground(bg(CARD, 14)); g.addView(tv("إجمالي استهلاك الكل (آخر فترة لكل شخص)", 12, SUB, false)); g.addView(tv(f1(tot) + " " + u, 22, GRN, true), lp(2)); g.addView(tv(sb.toString().trim(), 13, TXT, false), lp(4)); body.addView(g, lp(10)); }
        }
        TextView add = tv("＋ قراءة جديدة لـ " + pl.optString(cur[tab]), 16, Color.BLACK, true); add.setGravity(Gravity.CENTER); add.setPadding(dp(14), dp(14), dp(14), dp(14)); add.setBackground(bg(ACC, 16)); add.setOnClickListener(v -> addR()); body.addView(add);
        double price = all.optDouble("p" + tab, 0);
        TextView pr = tv("💰 سعر الوحدة: " + (price > 0 ? f1(price) + " ج.م/" + u : "غير محدد (دوس لتحديده)"), 14, ACC, true); pr.setPadding(dp(14), dp(12), dp(14), dp(12)); pr.setBackground(bg(CARD, 12)); pr.setOnClickListener(v -> setPrice()); body.addView(pr, lp(10));
        if (n == 0) { body.addView(tv("اكتب قراءة العداد الحالية للشخص المختار. وبعد قراءتين يحسب الاستهلاك بينهم ومتوسطه اليومي والتكلفة.", 14, SUB, false), lp(14)); return; }
        if (n >= 2) {
            JSONObject l = a.optJSONObject(n - 1), p = a.optJSONObject(n - 2); double use = l.optDouble("v") - p.optDouble("v"); double days = Math.max(1, (l.optLong("t") - p.optLong("t")) / 86400000.0);
            LinearLayout s = new LinearLayout(this); s.setOrientation(LinearLayout.VERTICAL); s.setPadding(dp(16), dp(16), dp(16), dp(16)); s.setBackground(bg(DEEP, 20));
            s.addView(tv("آخر فترة", 13, SUB, false)); s.addView(tv(f1(use) + " " + u, 30, TXT, true), lp(2));
            s.addView(tv("المتوسط اليومي: " + f1(use / days) + " " + u + "   •   " + (int) Math.round(days) + " يوم", 14, ACC, true), lp(4));
            if (price > 0) s.addView(tv("التكلفة التقريبية: " + f1(use * price) + " ج.م   •   الشهري المتوقع: " + f1(use / days * 30 * price) + " ج.م", 14, GRN, true), lp(4));
            if (n >= 3) { JSONObject p2 = a.optJSONObject(n - 3); double pu = p.optDouble("v") - p2.optDouble("v"), pd = Math.max(1, (p.optLong("t") - p2.optLong("t")) / 86400000.0); double ch = (use / days) / Math.max(0.0001, pu / pd) * 100 - 100; s.addView(tv((ch >= 0 ? "▲ زاد " : "▼ قل ") + f1(Math.abs(ch)) + "% عن الفترة اللي قبلها (بالمتوسط اليومي)", 13, ch > 5 ? RD : ch < -5 ? GRN : SUB, true), lp(4)); }
            body.addView(s, lp(12));
        }
        body.addView(tv("القراءات", 16, TXT, true), lp(16));
        SimpleDateFormat f = new SimpleDateFormat("d/M/yyyy", Locale.US);
        for (int i = n - 1; i >= 0; i--) { final int k = i; JSONObject o = a.optJSONObject(i); String d = i > 0 ? "   (+" + f1(o.optDouble("v") - a.optJSONObject(i - 1).optDouble("v")) + ")" : "";
            TextView t = tv(f1(o.optDouble("v")) + d + "   •   " + f.format(new Date(o.optLong("t"))), 14, TXT, false); t.setPadding(dp(14), dp(11), dp(14), dp(11)); t.setBackground(bg(CARD, 12));
            t.setOnLongClickListener(x -> { new AlertDialog.Builder(this).setMessage("حذف القراءة؟").setPositiveButton("حذف", (y, w) -> { arr().remove(k); save(); }).setNegativeButton("إلغاء", null).show(); return true; }); body.addView(t, lp(6)); }
        body.addView(tv("الحساب خطي (استهلاك × سعر وحدة واحد). شرائح الكهرباء والمياه الرسمية أغلى مع زيادة الاستهلاك، فالتكلفة هنا تقدير فقط. ضغطة طويلة تحذف.", 12, SUB, false), lp(14));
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
                        all.remove(key(tab, cnt - 1)); if (cnt - 1 == 0) {} all.put("pp" + tab, np); cur[tab] = 0; } catch (Exception ex) {}
                    save(); }).setNegativeButton("إلغاء", null).show();
            }
        }).show();
    }

    void setPrice() {
        final EditText e = new EditText(this); e.setHint("سعر الوحدة بالجنيه (متوسط)"); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); e.setSingleLine(true);
        LinearLayout f = new LinearLayout(this); f.setPadding(dp(20), dp(10), dp(20), 0); f.addView(e, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this).setTitle("سعر الوحدة").setView(f).setPositiveButton("حفظ", (x, w) -> { try { all.put("p" + tab, Double.parseDouble(e.getText().toString().trim())); save(); } catch (Exception ex) {} }).setNegativeButton("إلغاء", null).show();
    }
}
