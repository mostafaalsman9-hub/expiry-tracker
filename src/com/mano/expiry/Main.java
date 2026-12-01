package com.mano.expiry;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Main extends Activity {
    static final int BG = Color.parseColor("#14080E"), CARD = Color.parseColor("#2A1220"), ACC = Color.parseColor("#F472B6"),
            TXT = Color.parseColor("#FFF0F7"), SUB = Color.parseColor("#BE9AAD"), GRN = Color.parseColor("#4ADE80"), AMB = Color.parseColor("#FBBF24"), RD = Color.parseColor("#F87171"), DEEP = Color.parseColor("#4A1233");
    static final long DAY = 86400000L;
    SharedPreferences sp; JSONArray items; LinearLayout body;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int c, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(dp(r)); return g; }
    TextView tv(String s, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
    void save() { sp.edit().putString("i", items.toString()).apply(); render(); }
    long dayStart(long t) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(t); c.set(Calendar.HOUR_OF_DAY, 12); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); return c.getTimeInMillis(); }
    int daysLeft(long exp) { return (int) Math.round((dayStart(exp) - dayStart(System.currentTimeMillis())) / (double) DAY); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); sp = getSharedPreferences("d", 0);
        try { items = new JSONArray(sp.getString("i", "[]")); } catch (Exception e) { items = new JSONArray(); }
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG); sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(40), dp(16), dp(40)); sv.addView(c);
        c.addView(tv("🥫 صلاحيتي", 30, ACC, true));
        c.addView(tv("متابعة تواريخ انتهاء الأكل والدوا قبل ما يبوظ", 14, SUB, false));
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); c.addView(body, lp(14));
        setContentView(sv); render();
    }

    @Override protected void onResume() { super.onResume(); if (body != null) render(); }

    void render() {
        body.removeAllViews();
        List<Integer> idx = new ArrayList<>(); for (int i = 0; i < items.length(); i++) idx.add(i);
        Collections.sort(idx, (a, b) -> Long.compare(items.optJSONObject(a).optLong("e"), items.optJSONObject(b).optLong("e")));
        int exp = 0, soon = 0; for (int i : idx) { int d = daysLeft(items.optJSONObject(i).optLong("e")); if (d < 0) exp++; else if (d <= 7) soon++; }
        LinearLayout s = new LinearLayout(this); s.setOrientation(LinearLayout.VERTICAL); s.setPadding(dp(16), dp(16), dp(16), dp(16)); s.setBackground(bg(DEEP, 20));
        s.addView(tv(items.length() + " صنف", 22, TXT, true));
        s.addView(tv("🔴 منتهي: " + exp + "   •   🟡 خلال أسبوع: " + soon, 14, exp > 0 ? RD : soon > 0 ? AMB : GRN, true), lp(4));
        body.addView(s);
        TextView add = tv("＋ صنف", 16, Color.BLACK, true); add.setGravity(Gravity.CENTER); add.setPadding(dp(14), dp(14), dp(14), dp(14)); add.setBackground(bg(ACC, 16)); add.setOnClickListener(v -> addItem()); body.addView(add, lp(12));
        if (items.length() == 0) body.addView(tv("أضف اللبن والجبنة والعلب والدوا وتاريخ انتهاء كل واحد. بيترتبوا حسب الأقرب انتهاءً بألوان واضحة.", 14, SUB, false), lp(14));
        SimpleDateFormat f = new SimpleDateFormat("d/M/yyyy", Locale.US);
        for (final int i : idx) {
            JSONObject o = items.optJSONObject(i); int d = daysLeft(o.optLong("e"));
            LinearLayout c = new LinearLayout(this); c.setGravity(Gravity.CENTER_VERTICAL); c.setPadding(dp(14), dp(12), dp(14), dp(12)); c.setBackground(bg(CARD, 12));
            LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
            l.addView(tv(o.optString("n"), 16, TXT, true)); l.addView(tv("ينتهي " + f.format(new Date(o.optLong("e"))), 12, SUB, false), lp(2));
            c.addView(l); c.addView(tv(d < 0 ? "منتهي من " + (-d) + " يوم" : d == 0 ? "ينتهي النهارده" : "باقي " + d + " يوم", 14, d < 0 ? RD : d <= 7 ? AMB : GRN, true));
            c.setOnLongClickListener(x -> { new AlertDialog.Builder(this).setMessage("حذف الصنف (استُهلك أو اترمى)؟").setPositiveButton("حذف", (y, w) -> { items.remove(i); save(); }).setNegativeButton("إلغاء", null).show(); return true; });
            body.addView(c, lp(7));
        }
        body.addView(tv("الترتيب من الأقرب انتهاءً. ضغطة طويلة تحذف الصنف. التطبيق مش بيبعت تنبيهات، افتحه من وقت للتاني.", 12, SUB, false), lp(14));
    }

    void addItem() {
        final EditText n = new EditText(this); n.setHint("اسم الصنف (مثال: لبن)"); n.setSingleLine(true);
        final long[] ex = {System.currentTimeMillis() + 7 * DAY};
        final SimpleDateFormat f = new SimpleDateFormat("d/M/yyyy", Locale.US);
        final TextView dt = tv("📅 الانتهاء: " + f.format(new Date(ex[0])) + "  (دوس للتغيير)", 14, ACC, true); dt.setPadding(0, dp(14), 0, dp(6));
        dt.setOnClickListener(v -> { Calendar c = Calendar.getInstance(); c.setTimeInMillis(ex[0]); new DatePickerDialog(this, (p, y, m, d) -> { Calendar q = Calendar.getInstance(); q.set(y, m, d, 12, 0, 0); ex[0] = q.getTimeInMillis(); dt.setText("📅 الانتهاء: " + f.format(new Date(ex[0])) + "  (دوس للتغيير)"); }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show(); });
        LinearLayout fm = new LinearLayout(this); fm.setOrientation(LinearLayout.VERTICAL); fm.setPadding(dp(20), dp(10), dp(20), 0); fm.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); fm.addView(n); fm.addView(dt);
        new AlertDialog.Builder(this).setTitle("صنف جديد").setView(fm).setPositiveButton("حفظ", (x, w) -> {
            String s = n.getText().toString().trim(); if (s.isEmpty()) { Toast.makeText(this, "اكتب اسم الصنف", Toast.LENGTH_SHORT).show(); return; }
            try { JSONObject o = new JSONObject(); o.put("n", s); o.put("e", ex[0]); items.put(o); save(); } catch (Exception e) {}
        }).setNegativeButton("إلغاء", null).show();
    }
}
