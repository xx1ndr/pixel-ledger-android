package com.pixel.ledger;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = 0xFFF4F6F8;
    private static final int SURFACE = 0xFFFFFFFF;
    private static final int SURFACE_2 = 0xFFF1F4F6;
    private static final int SURFACE_3 = 0xFFE4E9ED;
    private static final int TEXT = 0xFF152026;
    private static final int MUTED = 0xFF6B7A86;
    private static final int PRIMARY = 0xFF00AA13;
    private static final int PRIMARY_CONTAINER = 0xFFDDF6E1;
    private static final int ON_PRIMARY = 0xFFFFFFFF;
    private static final int EXPENSE = 0xFFE5484D;
    private static final int SAVING = 0xFF00AA13;
    private static final int GOLD = 0xFFF2A93B;

    private static final int TYPE_EXPENSE = 0;
    private static final int TYPE_SAVING = 1;
    private static final int TYPE_GOAL = 2;
    private static final int TYPE_NOTE = 3;

    private static final String[] CATEGORIES = {"Makan", "Jalan", "Belanja", "Tagihan", "Hiburan", "Lain"};
    private static final int[] CATEGORY_ICONS = {
            R.drawable.ic_food, R.drawable.ic_transport, R.drawable.ic_bag,
            R.drawable.ic_receipt, R.drawable.ic_fun, R.drawable.ic_other
    };

    interface Action {
        void run();
    }

    interface BoolAction {
        boolean run();
    }

    private Db db;
    private LinearLayout content;
    private ImageView[] navIcons = new ImageView[4];
    private TextView[] navLabels = new TextView[4];
    private TextView[] navPills = new TextView[4];
    private int tab = 0;
    private String filter = "Semua";
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private final SimpleDateFormat noteTime = new SimpleDateFormat("dd MMM · HH:mm", new Locale("id"));
    private final NumberFormat nf = NumberFormat.getNumberInstance(new Locale("id", "ID"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new Db(this);
        nf.setMaximumFractionDigits(0);
        setContentView(buildRoot());
        selectTab(0);
    }

    private float dp(int value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    private int px(int value) {
        return Math.round(dp(value));
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String value, int sp, int color, int weight) {
        TextView tv = new TextView(this);
        tv.setText(value);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(null, weight);
        return tv;
    }

    private ImageView iconView(int res, int color, int sizeDp) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(res);
        iv.setColorFilter(color);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setLayoutParams(new LinearLayout.LayoutParams(px(sizeDp), px(sizeDp)));
        return iv;
    }

    private LinearLayout box(int color, int radius, int padding) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(shape(color, radius));
        int p = px(padding);
        box.setPadding(p, p, p, p);
        return box;
    }

    private View buildRoot() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        root.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        column.addView(buildHeader());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(px(18), px(8), px(18), px(24));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        column.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        column.addView(buildNav());
        return root;
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(px(20), px(20), px(20), px(24));
        GradientDrawable headBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF00AA13, 0xFF35BE60});
        header.setBackground(headBg);

        TextView logo = text("PL", 13, PRIMARY, android.graphics.Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(shape(0xFFFFFFFF, 13));
        header.addView(logo, new LinearLayout.LayoutParams(px(40), px(40)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(px(12), 0, 0, 0);
        titles.addView(text("Pixel Ledger", 18, 0xFFFFFFFF, android.graphics.Typeface.BOLD));
        titles.addView(text("Catatan keuangan offline", 11, 0xFFDDF6E1, android.graphics.Typeface.NORMAL));
        header.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackground(shape(0x33FFFFFF, 999));
        chip.setPadding(px(10), px(6), px(10), px(6));
        TextView dot = text("•", 12, 0xFFFFFFFF, android.graphics.Typeface.BOLD);
        dot.setPadding(0, 0, px(5), 0);
        chip.addView(dot);
        chip.addView(text("LOKAL", 10, 0xFFFFFFFF, android.graphics.Typeface.BOLD));
        header.addView(chip, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return header;
    }

    private View buildNav() {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(92)));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(shape(0xFFFFFFFF, 999));
        bar.setElevation(dp(14));
        bar.setPadding(px(4), 0, px(4), 0);
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(68));
        barLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        barLp.setMargins(px(12), 0, px(12), px(16));
        wrap.addView(bar, barLp);

        String[] labels = {"Beranda", "Keluar", "Tabung", "Catatan"};
        final int[] icons = {R.drawable.ic_home, R.drawable.ic_wallet, R.drawable.ic_saving, R.drawable.ic_note};
        for (int i = 0; i < 4; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, px(2), 0, px(2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);

            navPills[i] = new TextView(this);
            navPills[i].setGravity(Gravity.CENTER);
            item.addView(navPills[i], new LinearLayout.LayoutParams(px(58), px(28)));

            navIcons[i] = iconView(icons[i], MUTED, 21);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(px(22), px(22));
            iconLp.topMargin = px(2);
            iconLp.bottomMargin = px(2);
            item.addView(navIcons[i], iconLp);

            navLabels[i] = text(labels[i], 10, MUTED, android.graphics.Typeface.NORMAL);
            item.addView(navLabels[i]);

            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(index);
                }
            });
            bar.addView(item, lp);
            if (i == 1) {
                View spacer = new View(this);
                bar.addView(spacer, new LinearLayout.LayoutParams(px(50), 1));
            }
        }

        ImageView fab = iconView(R.drawable.ic_plus, ON_PRIMARY, 26);
        fab.setBackground(shape(PRIMARY, 999));
        fab.setElevation(dp(10));
        fab.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        fab.setPadding(px(12), px(12), px(12), px(12));
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddChooser();
            }
        });
        FrameLayout.LayoutParams fabLp = new FrameLayout.LayoutParams(px(54), px(54));
        fabLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        fabLp.topMargin = px(6);
        wrap.addView(fab, fabLp);
        return wrap;
    }

    private void selectTab(int index) {
        tab = index;
        for (int i = 0; i < 4; i++) {
            boolean on = i == index;
            navIcons[i].setColorFilter(on ? PRIMARY : MUTED);
            navLabels[i].setTextColor(on ? PRIMARY : MUTED);
            navPills[i].setBackground(on ? shape(PRIMARY_CONTAINER, 999) : null);
        }
        content.removeAllViews();
        if (index == 0) renderHome();
        else if (index == 1) renderExpense();
        else if (index == 2) renderSaving();
        else renderNote();
    }

    private String rupiah(long value) {
        return "Rp" + nf.format(value);
    }

    private String today() {
        return dateFormat.format(new Date());
    }

    private String monthNow() {
        return today().substring(0, 7);
    }

    private String monthName() {
        return new SimpleDateFormat("MMMM yyyy", new Locale("id")).format(new Date()).toUpperCase();
    }

    private long scalar(String sql, String[] args) {
        Cursor c = db.getReadableDatabase().rawQuery(sql, args);
        long value = 0;
        if (c.moveToFirst()) value = c.getLong(0);
        c.close();
        return value;
    }

    private void addPageHead(String eyebrow, String title, String sub) {
        content.addView(text(eyebrow, 11, PRIMARY, android.graphics.Typeface.BOLD));
        TextView h = text(title, 27, TEXT, android.graphics.Typeface.BOLD);
        h.setPadding(0, px(8), 0, px(6));
        content.addView(h);
        TextView p = text(sub, 14, MUTED, android.graphics.Typeface.NORMAL);
        p.setPadding(0, 0, 0, px(18));
        content.addView(p);
    }

    private void addSection(String title, int count) {
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, px(24), 0, px(12));
        line.addView(text(title, 11, MUTED, android.graphics.Typeface.BOLD));
        TextView pill = text(String.valueOf(count), 10, PRIMARY, android.graphics.Typeface.BOLD);
        pill.setBackground(shape(PRIMARY_CONTAINER, 999));
        pill.setPadding(px(8), px(3), px(8), px(3));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = px(8);
        line.addView(pill, lp);
        content.addView(line);
    }

    private View progressBar(long saved, long spent, int colorSaved, int colorSpent) {
        LinearLayout bar = new LinearLayout(this);
        long total = saved + spent;
        int filled = total <= 0 ? 0 : (int) Math.round((double) saved / total * 16);
        for (int i = 0; i < 16; i++) {
            View segment = new View(this);
            segment.setBackground(shape(i < filled ? colorSaved : colorSpent, 999));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(8), 1f);
            lp.setMargins(px(2), 0, px(2), 0);
            bar.addView(segment, lp);
        }
        return bar;
    }

    private void renderHome() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting = hour < 11 ? "Selamat pagi" : hour < 15 ? "Selamat siang" : hour < 19 ? "Selamat sore" : "Selamat malam";
        long noteCount = scalar("SELECT COUNT(*) FROM notes", null);
        addPageHead(monthName(), greeting, noteCount + " catatan tersimpan di perangkat ini.");

        long totalSaving = scalar("SELECT IFNULL(SUM(amount),0) FROM savings", null);
        long monthExpense = scalar("SELECT IFNULL(SUM(amount),0) FROM expenses WHERE substr(date,1,7)=?", new String[]{monthNow()});
        long monthSaving = scalar("SELECT IFNULL(SUM(amount),0) FROM savings WHERE substr(date,1,7)=?", new String[]{monthNow()});

        LinearLayout hero = box(0xFF00AA13, 24, 20);
        GradientDrawable heroBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF00AA13, 0xFF2EBE58});
        heroBg.setCornerRadius(dp(24));
        hero.setBackground(heroBg);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(text("TOTAL TABUNGAN", 10, 0xFFD7F5DC, android.graphics.Typeface.BOLD));
        left.addView(text(rupiah(totalSaving), 27, 0xFFFFFFFF, android.graphics.Typeface.BOLD));
        top.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.RIGHT);
        right.addView(text("KELUAR BULAN INI", 10, 0xFFD7F5DC, android.graphics.Typeface.BOLD));
        right.addView(text(rupiah(monthExpense), 19, 0xFFFFFFFF, android.graphics.Typeface.BOLD));
        top.addView(right, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        hero.addView(top);

        LinearLayout bar = (LinearLayout) progressBar(monthSaving, monthExpense, 0xFFFFFFFF, 0xFFC6EBCD);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(8));
        barLp.topMargin = px(20);
        hero.addView(bar, barLp);
        hero.addView(text("Putih = tabungan  ·  Hijau muda = pengeluaran", 11, 0xFFD7F5DC, android.graphics.Typeface.NORMAL));
        content.addView(hero);

        content.addView(quickActions());

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        long depositCount = scalar("SELECT COUNT(*) FROM savings", null);
        stats.addView(statCard("TABUNG BULAN INI", rupiah(monthSaving), SAVING));
        stats.addView(statCard("TOTAL SETORAN", depositCount + " kali", GOLD));
        content.addView(stats);

        final List<Object[]> recent = new ArrayList<Object[]>();
        Cursor ce = db.getReadableDatabase().rawQuery("SELECT _id,title,amount,category,date FROM expenses", null);
        while (ce.moveToNext()) recent.add(new Object[]{"expense", ce.getString(1), ce.getString(3), ce.getLong(2), ce.getString(4), ce.getLong(0)});
        ce.close();
        Cursor cs = db.getReadableDatabase().rawQuery("SELECT _id,title,amount,date FROM savings", null);
        while (cs.moveToNext()) recent.add(new Object[]{"saving", cs.getString(1), "Tabungan", cs.getLong(2), cs.getString(3), cs.getLong(0)});
        cs.close();
        Collections.sort(recent, new Comparator<Object[]>() {
            @Override
            public int compare(Object[] a, Object[] b) {
                int byDate = String.valueOf(b[4]).compareTo(String.valueOf(a[4]));
                return byDate != 0 ? byDate : Long.compare((Long) b[5], (Long) a[5]);
            }
        });

        addSection("AKTIVITAS TERAKHIR", Math.min(5, recent.size()));
        if (recent.isEmpty()) {
            content.addView(emptyView("Belum ada aktivitas", "Tekan tombol + untuk mulai mencatat."));
        } else {
            for (int i = 0; i < Math.min(5, recent.size()); i++) {
                Object[] r = recent.get(i);
                boolean saving = "saving".equals(r[0]);
                content.addView(makeRow(
                        String.valueOf(r[1]),
                        shortDate(String.valueOf(r[4])) + " · " + r[2],
                        (saving ? "+" : "-") + rupiah((Long) r[3]),
                        saving ? R.drawable.ic_saving : iconFor(String.valueOf(r[2])),
                        saving ? SAVING : EXPENSE,
                        saving ? TYPE_SAVING : TYPE_EXPENSE,
                        (Long) r[5]
                ));
            }
        }
    }

    private View quickActions() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, px(16), 0, px(8));
        String[] labels = {"Keluar", "Tabung", "Target", "Catatan"};
        final int[] icons = {R.drawable.ic_wallet, R.drawable.ic_saving, R.drawable.ic_target, R.drawable.ic_note};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            ImageView circle = iconView(icons[i], PRIMARY, 22);
            circle.setBackground(shape(PRIMARY_CONTAINER, 999));
            circle.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            circle.setPadding(px(11), px(11), px(11), px(11));
            item.addView(circle, new LinearLayout.LayoutParams(px(46), px(46)));
            TextView label = text(labels[i], 11, TEXT, android.graphics.Typeface.BOLD);
            label.setPadding(0, px(8), 0, 0);
            item.addView(label);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openComposer(index, 0, 0);
                }
            });
            row.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return row;
    }

    private View statCard(String label, String value, int color) {
        LinearLayout card = box(SURFACE, 20, 16);
        card.addView(text(label, 10, PRIMARY, android.graphics.Typeface.BOLD));
        TextView v = text(value, 16, color, android.graphics.Typeface.BOLD);
        v.setPadding(0, px(10), 0, 0);
        card.addView(v);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(0, 0, px(6), 0);
        card.setLayoutParams(lp);
        return card;
    }

    private int iconFor(String category) {
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equalsIgnoreCase(category)) return CATEGORY_ICONS[i];
        }
        return R.drawable.ic_other;
    }

    private String shortDate(String date) {
        if (date == null || date.length() < 10) return "-";
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat out = new SimpleDateFormat("dd MMM", new Locale("id"));
            return out.format(in.parse(date));
        } catch (Exception e) {
            return date;
        }
    }

    private View emptyView(String title, String sub) {
        LinearLayout empty = box(SURFACE, 28, 28);
        empty.addView(iconView(R.drawable.ic_note, MUTED, 44));
        TextView t = text(title, 15, TEXT, android.graphics.Typeface.BOLD);
        t.setPadding(0, px(10), 0, 0);
        empty.addView(t);
        empty.addView(text(sub, 13, MUTED, android.graphics.Typeface.NORMAL));
        return empty;
    }

    private void renderExpense() {
        long total = scalar("SELECT IFNULL(SUM(amount),0) FROM expenses WHERE substr(date,1,7)=?", new String[]{monthNow()});
        addPageHead("BUKU KAS", "Pengeluaran", "Total bulan ini: " + rupiah(total));

        HorizontalScrollView chips = new HorizontalScrollView(this);
        chips.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] all = new String[CATEGORIES.length + 1];
        all[0] = "Semua";
        System.arraycopy(CATEGORIES, 0, all, 1, CATEGORIES.length);
        for (final String name : all) {
            boolean on = filter.equals(name);
            TextView chip = text(name, 12, on ? ON_PRIMARY : MUTED, android.graphics.Typeface.BOLD);
            chip.setBackground(shape(on ? PRIMARY : SURFACE_2, 999));
            chip.setPadding(px(14), px(8), px(14), px(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, px(8), 0);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    filter = name;
                    selectTab(1);
                }
            });
            chipRow.addView(chip, lp);
        }
        chips.addView(chipRow);
        content.addView(chips);

        String where = filter.equals("Semua") ? "" : " WHERE category=?";
        String[] args = filter.equals("Semua") ? null : new String[]{filter};
        Cursor c = db.getReadableDatabase().rawQuery("SELECT _id,title,amount,category,note,date FROM expenses" + where + " ORDER BY date DESC,_id DESC", args);
        final List<Object[]> rows = new ArrayList<Object[]>();
        while (c.moveToNext()) rows.add(new Object[]{c.getLong(0), c.getString(1), c.getLong(2), c.getString(3), c.getString(4), c.getString(5)});
        c.close();

        addSection("SEMUA PENGELUARAN", rows.size());
        if (rows.isEmpty()) {
            content.addView(emptyView("Belum ada pengeluaran", "Catat pengeluaran pertama lewat tombol +."));
        } else {
            for (Object[] r : rows) {
                String meta = shortDate((String) r[5]) + " · " + r[3];
                if (r[4] != null && String.valueOf(r[4]).length() > 0) meta += " · " + r[4];
                content.addView(makeRow(String.valueOf(r[1]), meta, "-" + rupiah((Long) r[2]), iconFor(String.valueOf(r[3])), EXPENSE, TYPE_EXPENSE, (Long) r[0]));
            }
        }
    }

    private void renderSaving() {
        long total = scalar("SELECT IFNULL(SUM(amount),0) FROM savings", null);
        addPageHead("DOMPET MASA DEPAN", "Tabungan", "Terkumpul: " + rupiah(total));

        Cursor cg = db.getReadableDatabase().rawQuery("SELECT _id,title,target FROM goals ORDER BY _id DESC", null);
        final List<Object[]> goals = new ArrayList<Object[]>();
        while (cg.moveToNext()) goals.add(new Object[]{cg.getLong(0), cg.getString(1), cg.getLong(2)});
        cg.close();

        addSection("TARGET", goals.size());
        if (goals.isEmpty()) {
            content.addView(emptyView("Belum ada target", "Buat target lalu mulai menabung."));
        } else {
            for (Object[] g : goals) {
                final long goalId = (Long) g[0];
                String name = String.valueOf(g[1]);
                long target = (Long) g[2];
                long reached = scalar("SELECT IFNULL(SUM(amount),0) FROM savings WHERE goal_id=?", new String[]{String.valueOf(goalId)});
                int pct = target <= 0 ? 0 : (int) Math.min(100, Math.round((double) reached / target * 100));

                LinearLayout card = box(SURFACE, 24, 18);
                LinearLayout head = new LinearLayout(this);
                head.setOrientation(LinearLayout.HORIZONTAL);
                head.addView(text(name, 16, TEXT, android.graphics.Typeface.BOLD), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                head.addView(text(pct + "%", 13, PRIMARY, android.graphics.Typeface.BOLD));
                card.addView(head);

                LinearLayout bar = new LinearLayout(this);
                int filled = Math.round(pct / 100f * 16);
                for (int i = 0; i < 16; i++) {
                    View seg = new View(this);
                    seg.setBackground(shape(i < filled ? PRIMARY : SURFACE_3, 999));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(8), 1f);
                    lp.setMargins(px(1), 0, px(1), 0);
                    bar.addView(seg, lp);
                }
                LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(8));
                barLp.topMargin = px(16);
                card.addView(bar, barLp);

                LinearLayout foot = new LinearLayout(this);
                foot.setOrientation(LinearLayout.HORIZONTAL);
                foot.setGravity(Gravity.CENTER_VERTICAL);
                foot.setPadding(0, px(12), 0, 0);
                foot.addView(text(rupiah(reached) + " / " + rupiah(target), 12, MUTED, android.graphics.Typeface.NORMAL), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView add = text("+ TABUNG", 11, PRIMARY, android.graphics.Typeface.BOLD);
                add.setBackground(shape(PRIMARY_CONTAINER, 999));
                add.setPadding(px(12), px(8), px(12), px(8));
                add.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openComposer(TYPE_SAVING, 0, goalId);
                    }
                });
                foot.addView(add);
                foot.addView(moreButton(TYPE_GOAL, goalId));
                card.addView(foot);
                content.addView(card);
            }
        }

        Cursor cs = db.getReadableDatabase().rawQuery("SELECT _id,title,amount,date,note,goal_id FROM savings ORDER BY date DESC,_id DESC", null);
        final List<Object[]> saves = new ArrayList<Object[]>();
        while (cs.moveToNext()) saves.add(new Object[]{cs.getLong(0), cs.getString(1), cs.getLong(2), cs.getString(3), cs.getString(4), cs.getLong(5)});
        cs.close();

        addSection("SETORAN", saves.size());
        if (saves.isEmpty()) {
            content.addView(emptyView("Belum ada setoran", "Setoran tabungan akan muncul di sini."));
        } else {
            for (Object[] s : saves) {
                String goalName = "";
                Cursor g = db.getReadableDatabase().rawQuery("SELECT title FROM goals WHERE _id=?", new String[]{String.valueOf(s[5])});
                if (g.moveToFirst()) goalName = g.getString(0);
                g.close();
                String meta = shortDate((String) s[3]) + (goalName.length() > 0 ? " · " + goalName : "");
                if (s[4] != null && String.valueOf(s[4]).length() > 0) meta += " · " + s[4];
                content.addView(makeRow(String.valueOf(s[1]), meta, "+" + rupiah((Long) s[2]), R.drawable.ic_saving, SAVING, TYPE_SAVING, (Long) s[0]));
            }
        }
    }

    private void renderNote() {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT _id,title,body,pinned,updated_at FROM notes ORDER BY pinned DESC,updated_at DESC", null);
        final List<Object[]> notes = new ArrayList<Object[]>();
        while (c.moveToNext()) notes.add(new Object[]{c.getLong(0), c.getString(1), c.getString(2), c.getInt(3), c.getLong(4)});
        c.close();
        addPageHead("CATATAN", "Catatan", "Tersimpan lokal. Tidak perlu internet.");
        addSection("SEMUA CATATAN", notes.size());
        if (notes.isEmpty()) {
            content.addView(emptyView("Catatan kosong", "Tulis ide, janji, atau apa pun."));
            return;
        }
        for (final Object[] n : notes) {
            final long id = (Long) n[0];
            boolean pinned = ((Integer) n[3]) == 1;
            LinearLayout card = box(SURFACE, 24, 18);
            card.addView(text(String.valueOf(n[1]), 16, TEXT, android.graphics.Typeface.BOLD));
            TextView body = text(String.valueOf(n[2]), 14, TEXT, android.graphics.Typeface.NORMAL);
            body.setPadding(0, px(8), 0, px(14));
            body.setLineSpacing(dp(2), 1);
            card.addView(body);

            LinearLayout foot = new LinearLayout(this);
            foot.setOrientation(LinearLayout.HORIZONTAL);
            foot.setGravity(Gravity.CENTER_VERTICAL);
            foot.addView(text((pinned ? "★ " : "") + noteTime.format(new Date((Long) n[4])), 12, MUTED, android.graphics.Typeface.NORMAL), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            final ImageView pin = iconView(R.drawable.ic_pin, pinned ? GOLD : MUTED, 18);
            pin.setPadding(px(6), px(4), px(6), px(4));
            pin.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ContentValues cv = new ContentValues();
                    cv.put("pinned", ((Integer) n[3]) == 1 ? 0 : 1);
                    cv.put("updated_at", System.currentTimeMillis());
                    db.getWritableDatabase().update("notes", cv, "_id=?", new String[]{String.valueOf(id)});
                    selectTab(3);
                }
            });
            foot.addView(pin);
            foot.addView(moreButton(TYPE_NOTE, id));
            card.addView(foot);
            content.addView(card);
        }
    }

    private ImageView moreButton(final int type, final long id) {
        ImageView more = iconView(R.drawable.ic_more, MUTED, 18);
        more.setBackground(shape(SURFACE_3, 999));
        more.setPadding(px(6), px(6), px(6), px(6));
        more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showItemMenu(type, id);
            }
        });
        return more;
    }

    private View makeRow(String title, String meta, String amount, int iconRes, int amountColor, final int type, final long id) {
        LinearLayout row = box(SURFACE_2, 18, 12);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = iconView(iconRes, amountColor, 20);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.argb(28, Color.red(amountColor), Color.green(amountColor), Color.blue(amountColor)));
        g.setCornerRadius(dp(999));
        icon.setBackground(g);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setPadding(px(6), px(6), px(6), px(6));
        row.addView(icon, new LinearLayout.LayoutParams(px(40), px(40)));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(px(12), 0, px(6), 0);
        TextView t = text(title, 15, TEXT, android.graphics.Typeface.BOLD);
        t.setSingleLine(true);
        body.addView(t);
        TextView m = text(meta, 12, MUTED, android.graphics.Typeface.NORMAL);
        m.setSingleLine(true);
        body.addView(m);
        row.addView(body, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        row.addView(text(amount, 13, amountColor, android.graphics.Typeface.BOLD));
        row.addView(moreButton(type, id));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openComposer(type, id, 0);
            }
        });
        return row;
    }

    private TextView panelButton(String label, int bg, int fg, final BoolAction action, final Dialog dialog) {
        TextView b = text(label, 13, fg, android.graphics.Typeface.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(shape(bg, 999));
        b.setPadding(px(12), px(12), px(12), px(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b.setLayoutParams(lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean close = action == null || action.run();
                if (close) dialog.dismiss();
            }
        });
        return b;
    }

    private Dialog showPanel(String title, View body, String okText, final BoolAction ok, String deleteText, final BoolAction del) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(true);

        FrameLayout container = new FrameLayout(this);

        LinearLayout root = box(SURFACE, 28, 20);
        root.addView(text(title, 20, TEXT, android.graphics.Typeface.BOLD));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(18)));
        root.addView(spacer);

        ScrollView bodyScroll = new ScrollView(this);
        bodyScroll.addView(body, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        int screen = getResources().getDisplayMetrics().heightPixels;
        int bodyHeight = Math.min(px(420), Math.round(screen * 0.6f));
        bodyScroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, bodyHeight));
        root.addView(bodyScroll);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, px(18), 0, 0);
        buttons.addView(panelButton("Batal", SURFACE_3, TEXT, null, dialog));
        if (deleteText != null) {
            buttons.addView(new View(this), new LinearLayout.LayoutParams(px(8), 1));
            buttons.addView(panelButton(deleteText, 0xFF5A2C2B, EXPENSE, del, dialog));
        }
        if (okText != null) {
            buttons.addView(new View(this), new LinearLayout.LayoutParams(px(8), 1));
            buttons.addView(panelButton(okText, PRIMARY, ON_PRIMARY, ok, dialog));
        }
        root.addView(buttons);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        cardLp.setMargins(px(12), px(12), px(12), px(12));
        container.addView(root, cardLp);
        dialog.setContentView(container);

        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setGravity(Gravity.BOTTOM);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.show();
        return dialog;
    }

    private void showAddChooser() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final String[] labels = {"Pengeluaran", "Tabungan", "Target tabungan", "Catatan"};
        final Dialog[] holder = new Dialog[1];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView option = text(labels[i], 15, TEXT, android.graphics.Typeface.NORMAL);
            option.setBackground(shape(SURFACE_2, 14));
            option.setPadding(px(14), px(14), px(14), px(14));
            option.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    holder[0].dismiss();
                    openComposer(index, 0, 0);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, px(8), 0);
            body.addView(option, lp);
        }
        holder[0] = showPanel("Tambah data", body, null, null, null, null);
    }

    private void showItemMenu(final int type, final long id) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog[] holder = new Dialog[1];
        String[] labels = {"Ubah", "Hapus"};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView option = text(labels[i], 15, i == 0 ? TEXT : EXPENSE, android.graphics.Typeface.NORMAL);
            option.setBackground(shape(SURFACE_2, 14));
            option.setPadding(px(14), px(14), px(14), px(14));
            option.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    holder[0].dismiss();
                    if (index == 0) openComposer(type, id, 0);
                    else confirmDelete(type, id);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, px(8), 0);
            body.addView(option, lp);
        }
        holder[0] = showPanel("Pilih aksi", body, null, null, null, null);
    }

    private EditText field(String label, String value, boolean number, String hint) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(text(label, 12, MUTED, android.graphics.Typeface.BOLD));
        EditText e = new EditText(this);
        e.setText(value);
        e.setHint(hint);
        e.setHintTextColor(MUTED);
        e.setTextColor(TEXT);
        e.setBackground(shape(SURFACE_2, 14));
        e.setPadding(px(14), px(13), px(14), px(13));
        e.setInputType(number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(8);
        wrap.addView(e, lp);
        return e;
    }

    private View labeled(String label, EditText e) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(text(label, 12, MUTED, android.graphics.Typeface.BOLD));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(8);
        wrap.addView(e, lp);
        return wrap;
    }

    private EditText dateField(String value) {
        final EditText e = new EditText(this);
        e.setText(value);
        e.setFocusable(false);
        e.setClickable(true);
        e.setTextColor(TEXT);
        e.setBackground(shape(SURFACE_2, 14));
        e.setPadding(px(14), px(13), px(14), px(13));
        e.setTag("date");
        e.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int year = Calendar.getInstance().get(Calendar.YEAR);
                int month = Calendar.getInstance().get(Calendar.MONTH);
                int day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
                try {
                    String[] parts = e.getText().toString().split("-");
                    if (parts.length == 3) {
                        year = Integer.parseInt(parts[0]);
                        month = Integer.parseInt(parts[1]) - 1;
                        day = Integer.parseInt(parts[2]);
                    }
                } catch (Exception ignored) {
                }
                final int y = year, m = month, d = day;
                DatePickerDialog picker = new DatePickerDialog(MainActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int pickedYear, int pickedMonth, int pickedDay) {
                        e.setText(String.format(Locale.getDefault(), "%04d-%02d-%02d", pickedYear, pickedMonth + 1, pickedDay));
                    }
                }, y, m, d);
                picker.show();
            }
        });
        return e;
    }

    private View composerView(int type, long id, long goalId) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        String title = "", note = "", date = today(), category = CATEGORIES[0];
        long amount = 0, target = 0, savedGoalId = 0;
        boolean pinned = false;
        Cursor c = null;
        if (id > 0) {
            if (type == TYPE_EXPENSE) c = db.getReadableDatabase().rawQuery("SELECT title,amount,category,note,date FROM expenses WHERE _id=?", new String[]{String.valueOf(id)});
            else if (type == TYPE_SAVING) c = db.getReadableDatabase().rawQuery("SELECT title,amount,note,date,goal_id FROM savings WHERE _id=?", new String[]{String.valueOf(id)});
            else if (type == TYPE_GOAL) c = db.getReadableDatabase().rawQuery("SELECT title,target FROM goals WHERE _id=?", new String[]{String.valueOf(id)});
            else c = db.getReadableDatabase().rawQuery("SELECT title,body,pinned FROM notes WHERE _id=?", new String[]{String.valueOf(id)});
            if (c.moveToFirst()) {
                title = c.getString(0);
                if (type == TYPE_EXPENSE) {
                    amount = c.getLong(1);
                    category = c.getString(2);
                    note = c.getString(3);
                    date = c.getString(4);
                } else if (type == TYPE_SAVING) {
                    amount = c.getLong(1);
                    note = c.getString(2);
                    date = c.getString(3);
                    savedGoalId = c.getLong(4);
                } else if (type == TYPE_GOAL) {
                    target = c.getLong(1);
                } else {
                    note = c.getString(1);
                    pinned = c.getInt(2) == 1;
                }
            }
            c.close();
        }

        if (type == TYPE_EXPENSE || type == TYPE_SAVING) {
            EditText amountE = field("Nominal (Rp)", amount > 0 ? String.valueOf(amount) : "", true, "25000");
            amountE.setTag("amount");
            root.addView(amountE);
            EditText titleE = field("Keterangan", title, false, "Beli kopi susu");
            titleE.setTag("title");
            root.addView(titleE);

            LinearLayout dateWrap = (LinearLayout) labeled("Tanggal", dateField(date));
            root.addView(dateWrap);

            if (type == TYPE_EXPENSE) {
                TextView label = text("Kategori", 12, MUTED, android.graphics.Typeface.BOLD);
                root.addView(label);
                Spinner sp = spinner(CATEGORIES, 0);
                for (int i = 0; i < CATEGORIES.length; i++) if (CATEGORIES[i].equals(category)) sp.setSelection(i);
                sp.setTag("category");
                root.addView(sp);
            } else {
                List<String> names = new ArrayList<String>();
                final List<Long> ids = new ArrayList<Long>();
                names.add("Tanpa target");
                ids.add(0L);
                Cursor cg = db.getReadableDatabase().rawQuery("SELECT _id,title FROM goals ORDER BY _id DESC", null);
                int selected = 0;
                long activeGoal = goalId > 0 ? goalId : savedGoalId;
                while (cg.moveToNext()) {
                    names.add(cg.getString(1));
                    ids.add(cg.getLong(0));
                    if (activeGoal > 0 && cg.getLong(0) == activeGoal) selected = names.size() - 1;
                }
                cg.close();
                Spinner sp = spinner(names.toArray(new String[0]), selected);
                sp.setTag("goalIds");
                sp.setTag(R.id.spinner_ids, ids);
                root.addView(sp);
            }
            EditText noteE = field("Catatan tambahan", note, false, "Opsional");
            noteE.setTag("note");
            root.addView(noteE);
        } else if (type == TYPE_GOAL) {
            EditText titleE = field("Nama target", title, false, "Laptop baru");
            titleE.setTag("title");
            root.addView(titleE);
            EditText targetE = field("Target nominal (Rp)", target > 0 ? String.valueOf(target) : "", true, "5000000");
            targetE.setTag("target");
            root.addView(targetE);
        } else {
            EditText titleE = field("Judul", title, false, "Ide penting");
            titleE.setTag("title");
            root.addView(titleE);
            EditText bodyE = field("Isi catatan", note, false, "Tulis apa saja...");
            bodyE.setTag("note");
            bodyE.setMinLines(4);
            root.addView(bodyE);
            CheckBox pin = new CheckBox(this);
            pin.setText("Sematkan di atas");
            pin.setTextColor(TEXT);
            pin.setChecked(pinned);
            pin.setTag("pinned");
            root.addView(pin);
        }
        return root;
    }

    private Spinner spinner(String[] items, int selected) {
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, R.layout.spinner_item, items);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown);
        sp.setAdapter(adapter);
        sp.setSelection(selected);
        return sp;
    }

    private void openComposer(final int type, final long id, final long goalId) {
        final View body = composerView(type, id, goalId);
        BoolAction save = new BoolAction() {
            @Override
            public boolean run() {
                return saveComposer(body, type, id);
            }
        };
        BoolAction del = null;
        if (id > 0) {
            del = new BoolAction() {
                @Override
                public boolean run() {
                    new Handler().post(new Runnable() {
                        @Override
                        public void run() {
                            confirmDelete(type, id);
                        }
                    });
                    return true;
                }
            };
        }
        showPanel(id > 0 ? "Ubah data" : "Tambah data", body, "Simpan", save, id > 0 ? "Hapus" : null, del);
    }

    @SuppressWarnings("unchecked")
    private boolean saveComposer(View v, int type, long id) {
        EditText titleE = (EditText) v.findViewWithTag("title");
        String title = titleE != null ? titleE.getText().toString().trim() : "";
        ContentValues cv = new ContentValues();

        if (type == TYPE_EXPENSE || type == TYPE_SAVING) {
            EditText amountE = (EditText) v.findViewWithTag("amount");
            long amount = parseLong(amountE != null ? amountE.getText().toString() : "");
            if (amount <= 0) {
                toast("Nominal harus lebih dari nol");
                return false;
            }
            if (title.length() == 0) {
                toast("Keterangan wajib diisi");
                return false;
            }
            EditText dateE = (EditText) v.findViewWithTag("date");
            EditText noteE = (EditText) v.findViewWithTag("note");
            cv.put("title", title);
            cv.put("amount", amount);
            cv.put("date", dateE != null && dateE.getText().length() > 0 ? dateE.getText().toString() : today());
            cv.put("note", noteE != null ? noteE.getText().toString().trim() : "");
            if (type == TYPE_EXPENSE) {
                Spinner sp = (Spinner) v.findViewWithTag("category");
                cv.put("category", CATEGORIES[sp != null ? sp.getSelectedItemPosition() : 0]);
                write("expenses", cv, id);
            } else {
                Spinner sp = (Spinner) v.findViewWithTag("goalIds");
                List<Long> ids = sp != null ? (List<Long>) sp.getTag(R.id.spinner_ids) : null;
                int pos = sp != null ? sp.getSelectedItemPosition() : 0;
                cv.put("goal_id", ids != null && pos < ids.size() ? ids.get(pos) : 0);
                write("savings", cv, id);
            }
        } else if (type == TYPE_GOAL) {
            EditText targetE = (EditText) v.findViewWithTag("target");
            long target = parseLong(targetE != null ? targetE.getText().toString() : "");
            if (title.length() == 0 || target <= 0) {
                toast("Nama dan target wajib diisi");
                return false;
            }
            cv.put("title", title);
            cv.put("target", target);
            write("goals", cv, id);
        } else {
            EditText noteE = (EditText) v.findViewWithTag("note");
            String body = noteE != null ? noteE.getText().toString().trim() : "";
            if (body.length() == 0) {
                toast("Isi catatan wajib diisi");
                return false;
            }
            CheckBox pin = (CheckBox) v.findViewWithTag("pinned");
            cv.put("title", title.length() > 0 ? title : "Catatan");
            cv.put("body", body);
            cv.put("pinned", pin != null && pin.isChecked() ? 1 : 0);
            cv.put("updated_at", System.currentTimeMillis());
            write("notes", cv, id);
        }
        toast(id > 0 ? "Perubahan tersimpan" : "Data tersimpan");
        selectTab(tab);
        return true;
    }

    private long parseLong(String value) {
        try {
            return Long.parseLong(value.trim().replace(".", "").replace(",", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private void write(String table, ContentValues cv, long id) {
        if (id > 0) db.getWritableDatabase().update(table, cv, "_id=?", new String[]{String.valueOf(id)});
        else db.getWritableDatabase().insert(table, null, cv);
    }

    private void confirmDelete(final int type, final long id) {
        LinearLayout body = new LinearLayout(this);
        body.addView(text("Data akan dihapus dari perangkat ini.", 14, MUTED, android.graphics.Typeface.NORMAL));
        BoolAction del = new BoolAction() {
            @Override
            public boolean run() {
                String table = type == TYPE_EXPENSE ? "expenses" : type == TYPE_SAVING ? "savings" : type == TYPE_GOAL ? "goals" : "notes";
                db.getWritableDatabase().delete(table, "_id=?", new String[]{String.valueOf(id)});
                toast("Data dihapus");
                selectTab(tab);
                return true;
            }
        };
        showPanel("Hapus item ini?", body, null, null, "Hapus", del);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
