package com.mano.meters;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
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
import java.text.SimpleDateFormat;
import java.util.*;

public class Main extends Activity {
    static final int BG = Color.parseColor("#0A0F1E"), CARD = Color.parseColor("#151D38"), ACC = Color.parseColor("#FACC15"),
            TXT = Color.parseColor("#F3F5FD"), SUB = Color.parseColor("#8F9BB8"), GRN = Color.parseColor("#4ADE80"), RD = Color.parseColor("#F87171"), DEEP = Color.parseColor("#1E2D66");
    SharedPreferences sp; JSONObject db; LinearLayout body; Set<Integer> open = new HashSet<>();
    SimpleDateFormat DF = new SimpleDateFormat("d/M/yyyy", Locale.US);

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int c, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(dp(r)); return g; }
    TextView tv(String s, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
    String n(double v) { return v == Math.rint(v) ? String.format(Locale.US, "%,.0f", v) : String.format(Locale.US, "%,.2f", v); }
    void save() { sp.edit().putString("v2", db.toString()).apply(); render(); }
    JSONArray people() { return db.optJSONArray("people"); }
    long dayStart(long t) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(t); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis(); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); sp = getSharedPreferences("d", 0);
        try { db = new JSONObject(sp.getString("v2", "")); } catch (Exception e) { db = migrate(); sp.edit().putString("v2", db.toString()).apply(); }
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG); sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(40), dp(16), dp(40)); sv.addView(c);
        c.addView(tv("⚡ عدّاداتي", 30, ACC, true));
        c.addView(tv("حساب استهلاك الكهرباء وفلوس كل شخص", 14, SUB, false));
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); c.addView(body, lp(10));
        setContentView(sv); render();
    }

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

    void showReport(String title, final String text) {
        ScrollView s = new ScrollView(this); TextView t = tv(text, 15, Color.BLACK, false); t.setTextIsSelectable(true); t.setPadding(dp(20), dp(10), dp(20), dp(10)); s.addView(t);
        new AlertDialog.Builder(this).setTitle(title).setView(s).setPositiveButton("مشاركة", (x, w) -> { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, text); startActivity(Intent.createChooser(i, "مشاركة التقرير")); }).setNegativeButton("إغلاق", null).show();
    }

    void render() {
        body.removeAllViews(); JSONArray pl = people();
        TextView sd = tv("📅 بداية الحساب: " + DF.format(new Date(db.optLong("start"))) + "  (دوس للتغيير، تقدر تختار تاريخ قديم)", 14, ACC, true); sd.setPadding(dp(14), dp(12), dp(14), dp(12)); sd.setBackground(bg(CARD, 12)); sd.setOnClickListener(v -> pickDate(db.optLong("start"), t -> { try { db.put("start", dayStart(t)); } catch (Exception e) {} save(); })); body.addView(sd);
        TextView ap = tv("＋ إضافة شخص", 16, Color.BLACK, true); ap.setGravity(Gravity.CENTER); ap.setPadding(dp(14), dp(14), dp(14), dp(14)); ap.setBackground(bg(ACC, 16)); ap.setOnClickListener(v -> addPerson()); body.addView(ap, lp(10));
        if (pl.length() == 0) { body.addView(tv("ضيف أول شخص بسعر الكيلو بتاعه، وبعدها سجّل استهلاكه (من كيلو كذا لكيلو كذا) ودفعاته.", 14, SUB, false), lp(14)); return; }
        double dueK = 0, dueM = 0;
        for (int i = 0; i < pl.length(); i++) { double[] r = calc(pl.optJSONObject(i)); if (r[4] > 0.005) { dueM += r[4]; dueK += r[3]; } }
        LinearLayout o = new LinearLayout(this); o.setOrientation(LinearLayout.VERTICAL); o.setPadding(dp(16), dp(16), dp(16), dp(16)); o.setBackground(bg(DEEP, 20));
        o.addView(tv("المطلوب جمعه من الكل", 13, SUB, false)); o.addView(tv(n(dueM) + " ج.م", 30, TXT, true), lp(2)); o.addView(tv(n(dueK) + " كيلووات ساعة", 15, ACC, true), lp(2));
        TextView orp = tv("📄 تقرير المالك", 14, Color.BLACK, true); orp.setPadding(dp(12), dp(8), dp(12), dp(8)); orp.setBackground(bg(ACC, 12)); orp.setOnClickListener(v -> showReport("تقرير المالك", ownerReport())); o.addView(orp, lp(8));
        body.addView(o, lp(12));
        for (int i = 0; i < pl.length(); i++) personCard(i);
        body.addView(tv("سعر الكيلو بيفضل ثابت لكل شخص لحد ما تغيّره، والتغيير بيأثر على الاستهلاك الجديد بس. الدفعات بتتخصم من الأقدم. اضغط على اسم الشخص لتفاصيله، وضغطة طويلة للتعديل أو الحذف.", 12, SUB, false), lp(14));
    }

    void personCard(final int idx) {
        final JSONObject p = people().optJSONObject(idx); double[] r = calc(p);
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(14), dp(14), dp(14), dp(14)); c.setBackground(bg(CARD, 16));
        TextView h = tv("👤 " + p.optString("n"), 18, TXT, true); c.addView(h);
        c.setOnClickListener(v -> { if (!open.add(idx)) open.remove(idx); render(); });
        c.setOnLongClickListener(v -> { personMenu(idx); return true; });
        c.addView(tv("💰 سعر الكيلو: " + n(p.optDouble("price")) + " ج.م  (دوس هنا لتغييره)", 13, ACC, true), lp(4)); c.getChildAt(1).setOnClickListener(v -> askPrice(idx));
        c.addView(tv("الاستهلاك: " + n(r[0]) + " كيلووات   •   المطلوب: " + n(r[1]) + " ج.م   •   المدفوع: " + n(r[2]) + " ج.م", 13, TXT, false), lp(6));
        c.addView(tv(status(r[4]) + (r[4] > 0.005 ? "  (" + n(r[3]) + " كيلووات)" : ""), 18, r[4] > 0.005 ? RD : GRN, true), lp(4));
        LinearLayout bt = new LinearLayout(this);
        String[] nm = {"＋ استهلاك", "＋ دفعة", "📄 تقرير"};
        for (int k = 0; k < 3; k++) { final int kk = k; TextView b = tv(nm[k], 13, Color.BLACK, true); b.setGravity(Gravity.CENTER); b.setPadding(dp(10), dp(10), dp(10), dp(10)); b.setBackground(bg(k == 0 ? ACC : k == 1 ? GRN : TXT, 12)); LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1); q.setMarginEnd(dp(6)); b.setOnClickListener(v -> { if (kk == 0) addUse(idx); else if (kk == 1) addPay(idx); else showReport("تقرير " + p.optString("n"), personReport(p)); }); bt.addView(b, q); }
        c.addView(bt, lp(10));
        if (open.contains(idx)) {
            List<Object[]> rows = new ArrayList<>(); JSONArray ea = p.optJSONArray("e"), pa = p.optJSONArray("pay");
            for (int i = 0; i < ea.length(); i++) rows.add(new Object[]{ea.optJSONObject(i).optLong("t"), 0, i});
            for (int i = 0; i < pa.length(); i++) rows.add(new Object[]{pa.optJSONObject(i).optLong("t"), 1, i});
            Collections.sort(rows, (a, b) -> Long.compare((Long) b[0], (Long) a[0]));
            c.addView(tv("السجل (ضغطة طويلة تحذف)", 13, SUB, true), lp(12));
            for (Object[] row : rows) { final boolean pay = (Integer) row[1] == 1; final int k = (Integer) row[2]; String s;
                if (pay) { JSONObject y = pa.optJSONObject(k); s = "💵 دفعة " + n(y.optDouble("a")) + " ج.م   •   " + DF.format(new Date(y.optLong("t"))); }
                else { JSONObject e = ea.optJSONObject(k); s = "⚡ من " + n(e.optDouble("f")) + " إلى " + n(e.optDouble("to")) + " = " + n(e.optDouble("k")) + " كيلووات × " + n(e.optDouble("p")) + " = " + n(e.optDouble("k") * e.optDouble("p")) + " ج.م   •   " + DF.format(new Date(e.optLong("t"))); }
                TextView t = tv(s, 13, TXT, false); t.setPadding(dp(10), dp(8), dp(10), dp(8)); t.setBackground(bg(BG, 10));
                t.setOnLongClickListener(x -> { new AlertDialog.Builder(this).setMessage("حذف السطر ده؟").setPositiveButton("حذف", (y, w) -> { (pay ? p.optJSONArray("pay") : p.optJSONArray("e")).remove(k); save(); }).setNegativeButton("إلغاء", null).show(); return true; });
                c.addView(t, lp(5)); }
            if (rows.isEmpty()) c.addView(tv("لسه مفيش سجل.", 13, SUB, false), lp(6));
        }
        body.addView(c, lp(12));
    }

    interface DateCb { void got(long t); }
    void pickDate(long init, final DateCb cb) {
        Calendar c = Calendar.getInstance(); c.setTimeInMillis(init);
        new DatePickerDialog(this, (v, y, m, d) -> { Calendar z = Calendar.getInstance(); z.set(y, m, d, 12, 0, 0); cb.got(z.getTimeInMillis()); }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }
    EditText num(String hint) { EditText e = new EditText(this); e.setHint(hint); e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL); e.setSingleLine(true); return e; }
    LinearLayout form(View... vs) { LinearLayout f = new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); f.setPadding(dp(20), dp(10), dp(20), 0); for (View v : vs) f.addView(v, new LinearLayout.LayoutParams(-1, -2)); return f; }
    TextView dateBtn(final long[] holder) { final TextView t = tv("📅 " + DF.format(new Date(holder[0])) + " (دوس لتغيير التاريخ)", 14, Color.BLUE, true); t.setPadding(0, dp(12), 0, dp(6)); t.setOnClickListener(v -> pickDate(holder[0], x -> { holder[0] = x; t.setText("📅 " + DF.format(new Date(x)) + " (دوس لتغيير التاريخ)"); })); return t; }

    void addPerson() {
        final EditText nm = new EditText(this); nm.setHint("اسم الشخص"); nm.setSingleLine(true); final EditText pr = num("سعر الكيلو بالجنيه (مثلاً 2.5)");
        new AlertDialog.Builder(this).setTitle("إضافة شخص").setView(form(nm, pr)).setPositiveButton("حفظ", (x, w) -> { try {
            String s = nm.getText().toString().trim(); double p = Double.parseDouble(pr.getText().toString().trim()); if (s.isEmpty() || p < 0) throw new Exception();
            JSONObject o = new JSONObject(); o.put("n", s); o.put("price", p); o.put("e", new JSONArray()); o.put("pay", new JSONArray()); people().put(o); save(); } catch (Exception ex) { Toast.makeText(this, "اكتب الاسم والسعر", Toast.LENGTH_SHORT).show(); } }).setNegativeButton("إلغاء", null).show();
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

    void personMenu(final int idx) {
        final JSONObject p = people().optJSONObject(idx);
        new AlertDialog.Builder(this).setTitle(p.optString("n")).setItems(new String[]{"تغيير الاسم", "حذف الشخص وكل سجله"}, (d, which) -> {
            if (which == 0) { final EditText e = new EditText(this); e.setText(p.optString("n")); e.setSingleLine(true);
                new AlertDialog.Builder(this).setTitle("تغيير الاسم").setView(form(e)).setPositiveButton("حفظ", (x, w) -> { String s = e.getText().toString().trim(); if (s.isEmpty()) return; try { p.put("n", s); } catch (Exception ex) {} save(); }).setNegativeButton("إلغاء", null).show();
            } else new AlertDialog.Builder(this).setMessage("حذف " + p.optString("n") + " وكل استهلاكه ودفعاته؟").setPositiveButton("حذف", (x, w) -> { people().remove(idx); open.clear(); save(); }).setNegativeButton("إلغاء", null).show();
        }).show();
    }
}
