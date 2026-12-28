package com.pixel.ledger;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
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

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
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
    private static final int GOLD = 0xFFE09222;
    private static final int INCOME = 0xFF1B7FD6;

    private static final int TYPE_EXPENSE = 0;
    private static final int TYPE_INCOME = 1;
    private static final int TYPE_SAVING = 2;
    private static final int TYPE_GOAL = 3;
    private static final int TYPE_NOTE = 4;

    private static final int BOOK_EXPENSE = 0;
    private static final int BOOK_INCOME = 1;
    private static final int REQ_EXPORT = 101;
    private static final int REQ_IMPORT = 102;

    private static final String[] EXPENSE_CATEGORIES = {"Makan", "Jalan", "Belanja", "Tagihan", "Hiburan", "Lain"};
    private static final int[] EXPENSE_ICONS = {
            R.drawable.ic_food, R.drawable.ic_transport, R.drawable.ic_bag,
            R.drawable.ic_receipt, R.drawable.ic_fun, R.drawable.ic_other
    };
    private static final String[] INCOME_CATEGORIES = {"Gaji", "Bonus", "Usaha", "Hadiah", "Lain"};
    private static final int[] INCOME_ICONS = {
            R.drawable.ic_wallet, R.drawable.ic_saving, R.drawable.ic_bag,
            R.drawable.ic_target, R.drawable.ic_other
    };

    private static final String[] TABLES = {"expenses", "incomes", "savings", "goals", "notes"};
    private static final String[][] COLUMNS = {
            {"_id", "title", "amount", "category", "note", "date"},
            {"_id", "title", "amount", "category", "note", "date"},
            {"_id", "title", "amount", "goal_id", "note", "date"},
            {"_id", "title", "target"},
            {"_id", "title", "body", "pinned", "updated_at"}
    };

    interface Action {
        void run();
    }

    interface BoolAction {
        boolean run();
    }

    interface MonthRef {
        String get();
        void set(String value);
    }

    private Db db;
    private LinearLayout content;
    private ImageView[] navIcons = new ImageView[4];
    private TextView[] navLabels = new TextView[4];
    private TextView[] navPills = new TextView[4];
    private int tab = 0;
    private int bookMode = BOOK_EXPENSE;
    private String filterExpense = "Semua";
    private String filterIncome = "Semua";
    private String searchExpense = "";
    private String searchIncome = "";
    private String month = monthNow();
    private String savingMonth = "ALL";
    private static final Locale ID = Locale.forLanguageTag("id");
    private static final Locale ID_ID = Locale.forLanguageTag("id-ID");
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private final SimpleDateFormat noteTime = new SimpleDateFormat("dd MMM · HH:mm", ID);
    private final NumberFormat nf = NumberFormat.getNumberInstance(ID_ID);

    private final MonthRef homeMonth = new MonthRef() {
        @Override public String get() { return month; }
        @Override public void set(String value) { month = value; selectTab(0); }
    };
    private final MonthRef bookMonth = new MonthRef() {
        @Override public String get() { return month; }
        @Override public void set(String value) { month = value; selectTab(1); }
    };
    private final MonthRef depositsMonth = new MonthRef() {
        @Override public String get() { return savingMonth; }
        @Override public void set(String value) { savingMonth = value; selectTab(2); }
    };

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
        titles.addView(text("Catatan uang & tabungan", 11, 0xFFDDF6E1, android.graphics.Typeface.NORMAL));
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

        ImageView menu = iconView(R.drawable.ic_more, 0xFFFFFFFF, 22);
        menu.setPadding(px(6), px(6), px(6), px(6));
        menu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMenu();
            }
        });
        LinearLayout.LayoutParams menuLp = new LinearLayout.LayoutParams(px(36), px(36));
        menuLp.leftMargin = px(6);
        header.addView(menu, menuLp);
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

        String[] labels = {"Beranda", "Buku Kas", "Tabung", "Catatan"};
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
        else if (index == 1) renderBook();
        else if (index == 2) renderSaving();
        else renderNote();
    }

    private String rupiah(long value) {
        return (value < 0 ? "-Rp" : "Rp") + nf.format(Math.abs(value));
    }

    private String today() {
        return dateFormat.format(new Date());
    }

    private String monthNow() {
        return today().substring(0, 7);
    }

    private String shiftMonth(String ym, int delta) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.set(Integer.parseInt(ym.substring(0, 4)), Integer.parseInt(ym.substring(5, 7)) - 1 + delta, 1);
            return String.format(Locale.getDefault(), "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
        } catch (Exception e) {
            return monthNow();
        }
    }

    private String monthLabel(String ym) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.set(Integer.parseInt(ym.substring(0, 4)), Integer.parseInt(ym.substring(5, 7)) - 1, 1);
            return new SimpleDateFormat("MMMM yyyy", ID).format(cal.getTime()).toUpperCase();
        } catch (Exception e) {
            return ym;
        }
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
        p.setPadding(0, 0, 0, px(16));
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

    private View flowBar(long income, long expense, long saving) {
        LinearLayout bar = new LinearLayout(this);
        long total = income + expense + saving;
        int inSeg = 0, outSeg = 0;
        if (total > 0) {
            inSeg = (int) Math.round((double) income / total * 16);
            outSeg = (int) Math.round((double) expense / total * 16);
            if (inSeg + outSeg > 16) outSeg = 16 - inSeg;
            if (inSeg > 16) inSeg = 16;
        }
        final int a = inSeg, b = outSeg;
        for (int i = 0; i < 16; i++) {
            int color = i < a ? 0xFFFFFFFF : i < a + b ? 0xFFF4B3B6 : 0xFFF7C873;
            View segment = new View(this);
            segment.setBackground(shape(color, 999));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(8), 1f);
            lp.setMargins(px(1), 0, px(1), 0);
            bar.addView(segment, lp);
        }
        return bar;
    }

    private View monthBar(final MonthRef ref, final boolean allowAll) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(shape(SURFACE, 18));
        row.setPadding(px(6), px(6), px(6), px(6));

        ImageView prev = iconView(R.drawable.ic_chevron_left, TEXT, 20);
        prev.setPadding(px(6), px(6), px(6), px(6));
        prev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String cur = ref.get();
                if ("ALL".equals(cur)) cur = monthNow();
                ref.set(shiftMonth(cur, -1));
            }
        });
        row.addView(prev, new LinearLayout.LayoutParams(px(36), px(36)));

        String label = "ALL".equals(ref.get()) ? "SEMUA BULAN" : monthLabel(ref.get());
        TextView title = text(label, 12, TEXT, android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView next = iconView(R.drawable.ic_chevron_right, TEXT, 20);
        next.setPadding(px(6), px(6), px(6), px(6));
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String cur = ref.get();
                if ("ALL".equals(cur)) cur = monthNow();
                ref.set(shiftMonth(cur, 1));
            }
        });
        row.addView(next, new LinearLayout.LayoutParams(px(36), px(36)));

        if (!"ALL".equals(ref.get()) && !monthNow().equals(ref.get())) {
            TextView todayBtn = text("Bulan ini", 11, PRIMARY, android.graphics.Typeface.BOLD);
            todayBtn.setBackground(shape(PRIMARY_CONTAINER, 999));
            todayBtn.setPadding(px(10), px(6), px(10), px(6));
            todayBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ref.set(monthNow());
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = px(4);
            row.addView(todayBtn, lp);
        } else if (allowAll) {
            TextView allBtn = text(!"ALL".equals(ref.get()) ? "Semua" : "Bulan ini", 11, PRIMARY, android.graphics.Typeface.BOLD);
            allBtn.setBackground(shape(PRIMARY_CONTAINER, 999));
            allBtn.setPadding(px(10), px(6), px(10), px(6));
            allBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ref.set(!"ALL".equals(ref.get()) ? "ALL" : monthNow());
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = px(4);
            row.addView(allBtn, lp);
        }
        return row;
    }

    private View statCard(String label, String value, int color) {
        LinearLayout card = box(SURFACE, 20, 14);
        card.addView(text(label, 9, MUTED, android.graphics.Typeface.BOLD));
        TextView v = text(value, 15, color, android.graphics.Typeface.BOLD);
        v.setPadding(0, px(8), 0, 0);
        card.addView(v);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(0, 0, px(6), 0);
        card.setLayoutParams(lp);
        return card;
    }

    private int expenseIcon(String category) {
        for (int i = 0; i < EXPENSE_CATEGORIES.length; i++) {
            if (EXPENSE_CATEGORIES[i].equalsIgnoreCase(category)) return EXPENSE_ICONS[i];
        }
        return R.drawable.ic_other;
    }

    private int incomeIcon(String category) {
        for (int i = 0; i < INCOME_CATEGORIES.length; i++) {
            if (INCOME_CATEGORIES[i].equalsIgnoreCase(category)) return INCOME_ICONS[i];
        }
        return R.drawable.ic_other;
    }

    private String shortDate(String date) {
        if (date == null || date.length() < 10) return "-";
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat out = new SimpleDateFormat("dd MMM", ID);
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

    private void renderHome() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting = hour < 11 ? "Selamat pagi" : hour < 15 ? "Selamat siang" : hour < 19 ? "Selamat sore" : "Selamat malam";
        long noteCount = scalar("SELECT COUNT(*) FROM notes", null);
        addPageHead(monthLabel(month), greeting, noteCount + " catatan tersimpan di perangkat ini.");

        LinearLayout bar = (LinearLayout) monthBar(homeMonth, false);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.bottomMargin = px(14);
        bar.setLayoutParams(barLp);
        content.addView(bar);

        String m = month;
        String[] mArgs = new String[]{m};
        long monthIncome = scalar("SELECT IFNULL(SUM(amount),0) FROM incomes WHERE substr(date,1,7)=?", mArgs);
        long monthExpense = scalar("SELECT IFNULL(SUM(amount),0) FROM expenses WHERE substr(date,1,7)=?", mArgs);
        long monthSaving = scalar("SELECT IFNULL(SUM(amount),0) FROM savings WHERE substr(date,1,7)=?", mArgs);
        long totalSaving = scalar("SELECT IFNULL(SUM(amount),0) FROM savings", null);
        long balance = monthIncome - monthExpense - monthSaving;

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable heroBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF00AA13, 0xFF2EBE58});
        heroBg.setCornerRadius(dp(24));
        hero.setBackground(heroBg);
        int pad = px(20);
        hero.setPadding(pad, pad, pad, pad);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(text("SALDO BULAN INI", 10, 0xFFD7F5DC, android.graphics.Typeface.BOLD));
        left.addView(text(rupiah(balance), 27, 0xFFFFFFFF, android.graphics.Typeface.BOLD));
        top.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.RIGHT);
        right.addView(text("TABUNGAN TERKUMPUL", 10, 0xFFD7F5DC, android.graphics.Typeface.BOLD));
        right.addView(text(rupiah(totalSaving), 18, 0xFFFFFFFF, android.graphics.Typeface.BOLD));
        top.addView(right, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        hero.addView(top);

        LinearLayout flow = (LinearLayout) flowBar(monthIncome, monthExpense, monthSaving);
        LinearLayout.LayoutParams flowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(8));
        flowLp.topMargin = px(20);
        hero.addView(flow, flowLp);
        TextView legend = text("Putih = masuk  ·  Merah = keluar  ·  Kuning = tabung", 10, 0xFFD7F5DC, android.graphics.Typeface.NORMAL);
        legend.setPadding(0, px(10), 0, 0);
        hero.addView(legend);
        content.addView(hero);

        content.addView(quickActions());

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.addView(statCard("PEMASUKAN", rupiah(monthIncome), INCOME));
        stats.addView(statCard("PENGELUARAN", rupiah(monthExpense), EXPENSE));
        stats.addView(statCard("DITABUNG", rupiah(monthSaving), GOLD));
        content.addView(stats);

        content.addView(categoryBreakdown(m));

        final List<Object[]> recent = new ArrayList<Object[]>();
        Cursor ce = db.getReadableDatabase().rawQuery(
                "SELECT _id,title,amount,category,date FROM expenses WHERE substr(date,1,7)=?", mArgs);
        while (ce.moveToNext()) recent.add(new Object[]{"expense", ce.getString(1), ce.getString(3), ce.getLong(2), ce.getString(4), ce.getLong(0)});
        ce.close();
        Cursor ci = db.getReadableDatabase().rawQuery(
                "SELECT _id,title,amount,category,date FROM incomes WHERE substr(date,1,7)=?", mArgs);
        while (ci.moveToNext()) recent.add(new Object[]{"income", ci.getString(1), ci.getString(3), ci.getLong(2), ci.getString(4), ci.getLong(0)});
        ci.close();
        Cursor cs = db.getReadableDatabase().rawQuery(
                "SELECT _id,title,amount,date FROM savings WHERE substr(date,1,7)=?", mArgs);
        while (cs.moveToNext()) recent.add(new Object[]{"saving", cs.getString(1), "Tabungan", cs.getLong(2), cs.getString(3), cs.getLong(0)});
        cs.close();
        Collections.sort(recent, new Comparator<Object[]>() {
            @Override
            public int compare(Object[] a, Object[] b) {
                int byDate = String.valueOf(b[4]).compareTo(String.valueOf(a[4]));
                return byDate != 0 ? byDate : Long.compare((Long) b[5], (Long) a[5]);
            }
        });

        addSection("AKTIVITAS " + monthLabel(m), Math.min(6, recent.size()));
        if (recent.isEmpty()) {
            content.addView(emptyView("Belum ada aktivitas", "Tekan tombol + untuk mulai mencatat."));
        } else {
            for (int i = 0; i < Math.min(6, recent.size()); i++) {
                Object[] r = recent.get(i);
                boolean saving = "saving".equals(r[0]);
                boolean income = "income".equals(r[0]);
                int type = saving ? TYPE_SAVING : income ? TYPE_INCOME : TYPE_EXPENSE;
                int color = saving ? GOLD : income ? INCOME : EXPENSE;
                int icon = saving ? R.drawable.ic_saving : income ? incomeIcon(String.valueOf(r[2])) : expenseIcon(String.valueOf(r[2]));
                String sign = income || saving ? "+" : "-";
                content.addView(makeRow(
                        String.valueOf(r[1]),
                        shortDate(String.valueOf(r[4])) + " · " + r[2],
                        sign + rupiah((Long) r[3]),
                        icon, color, type, (Long) r[5]
                ));
            }
            TextView more = text("Lihat semua di Buku Kas →", 12, PRIMARY, android.graphics.Typeface.BOLD);
            more.setPadding(0, px(12), 0, 0);
            more.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(1);
                }
            });
            content.addView(more);
        }
    }

    private View categoryBreakdown(String m) {
        LinearLayout card = box(SURFACE, 24, 18);
        card.addView(text("PENGELUARAN PER KATEGORI", 11, MUTED, android.graphics.Typeface.BOLD));
        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT category,SUM(amount) FROM expenses WHERE substr(date,1,7)=? GROUP BY category ORDER BY SUM(amount) DESC LIMIT 4",
                new String[]{m});
        if (!c.moveToFirst()) {
            c.close();
            TextView none = text("Belum ada pengeluaran bulan ini", 13, MUTED, android.graphics.Typeface.NORMAL);
            none.setPadding(0, px(12), 0, 0);
            card.addView(none);
            return card;
        }
        long max = c.getLong(1);
        do {
            String cat = c.getString(0);
            long amount = c.getLong(1);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, px(12), 0, 0);
            row.addView(iconView(expenseIcon(cat), EXPENSE, 18), new LinearLayout.LayoutParams(px(24), px(24)));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setPadding(px(8), 0, px(8), 0);
            mid.addView(text(cat, 13, TEXT, android.graphics.Typeface.BOLD));
            LinearLayout track = new LinearLayout(this);
            track.setBackground(shape(SURFACE_3, 999));
            View fill = new View(this);
            fill.setBackground(shape(EXPENSE, 999));
            int width = max <= 0 ? 0 : (int) Math.max(4, Math.round((double) amount / max * 100));
            if (width > 0) track.addView(fill, new LinearLayout.LayoutParams(0, px(5), width));
            if (width < 100) track.addView(new View(this), new LinearLayout.LayoutParams(0, px(5), 100 - width));
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(5));
            tLp.topMargin = px(5);
            mid.addView(track, tLp);
            row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(text(rupiah(amount), 12, TEXT, android.graphics.Typeface.BOLD));
            card.addView(row);
        } while (c.moveToNext());
        c.close();
        return card;
    }

    private View quickActions() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, px(16), 0, px(8));
        String[] labels = {"Keluar", "Masuk", "Tabung", "Target", "Catatan"};
        final int[] icons = {R.drawable.ic_wallet, R.drawable.ic_income, R.drawable.ic_saving, R.drawable.ic_target, R.drawable.ic_note};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            ImageView circle = iconView(icons[i], PRIMARY, 20);
            circle.setBackground(shape(PRIMARY_CONTAINER, 999));
            circle.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            circle.setPadding(px(10), px(10), px(10), px(10));
            item.addView(circle, new LinearLayout.LayoutParams(px(44), px(44)));
            TextView label = text(labels[i], 10, TEXT, android.graphics.Typeface.BOLD);
            label.setPadding(0, px(7), 0, 0);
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

    private View segmentToggle() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        wrap.setBackground(shape(SURFACE_3, 999));
        wrap.setPadding(px(4), px(4), px(4), px(4));
        String[] labels = {"Pengeluaran", "Pemasukan"};
        for (int i = 0; i < 2; i++) {
            final int mode = i;
            boolean on = bookMode == mode;
            TextView tabBtn = text(labels[i], 12, on ? ON_PRIMARY : MUTED, android.graphics.Typeface.BOLD);
            tabBtn.setGravity(Gravity.CENTER);
            tabBtn.setBackground(shape(on ? (mode == BOOK_EXPENSE ? EXPENSE : INCOME) : SURFACE_3, 999));
            tabBtn.setPadding(px(8), px(10), px(8), px(10));
            tabBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    bookMode = mode;
                    selectTab(1);
                }
            });
            wrap.addView(tabBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return wrap;
    }

    private void renderBook() {
        String table = bookMode == BOOK_EXPENSE ? "expenses" : "incomes";
        long total = scalar("SELECT IFNULL(SUM(amount),0) FROM " + table + " WHERE substr(date,1,7)=?", new String[]{month});
        addPageHead("BUKU KAS", bookMode == BOOK_EXPENSE ? "Pengeluaran" : "Pemasukan",
                "Total " + monthLabel(month) + ": " + rupiah(total));
        content.addView(segmentToggle());

        LinearLayout mBar = (LinearLayout) monthBar(bookMonth, false);
        LinearLayout.LayoutParams mBarLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mBarLp.topMargin = px(14);
        mBar.setLayoutParams(mBarLp);
        content.addView(mBar);

        final EditText search = new EditText(this);
        search.setHint("Cari keterangan, kategori, atau catatan...");
        search.setHintTextColor(MUTED);
        search.setText(bookMode == BOOK_EXPENSE ? searchExpense : searchIncome);
        search.setTextColor(TEXT);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        search.setSingleLine(true);
        search.setBackground(shape(SURFACE, 16));
        search.setPadding(px(14), px(12), px(14), px(12));
        search.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_search, 0, 0, 0);
        search.setCompoundDrawablePadding(px(10));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = px(12);
        content.addView(search, sLp);

        HorizontalScrollView chips = new HorizontalScrollView(this);
        chips.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] categories = bookMode == BOOK_EXPENSE ? EXPENSE_CATEGORIES : INCOME_CATEGORIES;
        final String activeFilter = bookMode == BOOK_EXPENSE ? filterExpense : filterIncome;
        String[] all = new String[categories.length + 1];
        all[0] = "Semua";
        System.arraycopy(categories, 0, all, 1, categories.length);
        for (final String name : all) {
            boolean on = activeFilter.equals(name);
            TextView chip = text(name, 12, on ? ON_PRIMARY : MUTED, android.graphics.Typeface.BOLD);
            chip.setBackground(shape(on ? (bookMode == BOOK_EXPENSE ? EXPENSE : INCOME) : SURFACE, 999));
            chip.setPadding(px(14), px(8), px(14), px(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = px(12);
            lp.setMargins(0, px(12), px(8), 0);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (bookMode == BOOK_EXPENSE) filterExpense = name;
                    else filterIncome = name;
                    selectTab(1);
                }
            });
            chipRow.addView(chip, lp);
        }
        chips.addView(chipRow);
        content.addView(chips);

        final LinearLayout listHost = new LinearLayout(this);
        listHost.setOrientation(LinearLayout.VERTICAL);
        content.addView(listHost);
        renderBookList(listHost);

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                String q = s.toString().trim();
                if (bookMode == BOOK_EXPENSE) searchExpense = q;
                else searchIncome = q;
                renderBookList(listHost);
            }
        });
    }

    private void renderBookList(LinearLayout host) {
        host.removeAllViews();
        boolean expense = bookMode == BOOK_EXPENSE;
        String table = expense ? "expenses" : "incomes";
        String filter = expense ? filterExpense : filterIncome;
        String q = expense ? searchExpense : searchIncome;
        int color = expense ? EXPENSE : INCOME;
        int type = expense ? TYPE_EXPENSE : TYPE_INCOME;

        StringBuilder where = new StringBuilder(" WHERE substr(date,1,7)=?");
        List<String> args = new ArrayList<String>();
        args.add(month);
        if (!"Semua".equals(filter)) {
            where.append(" AND category=?");
            args.add(filter);
        }
        if (q.length() > 0) {
            where.append(" AND (title LIKE ? OR note LIKE ? OR category LIKE ?)");
            String like = "%" + q + "%";
            args.add(like); args.add(like); args.add(like);
        }
        Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT _id,title,amount,category,note,date FROM " + table + where + " ORDER BY date DESC,_id DESC",
                args.toArray(new String[0]));
        final List<Object[]> rows = new ArrayList<Object[]>();
        long sum = 0;
        while (c.moveToNext()) {
            rows.add(new Object[]{c.getLong(0), c.getString(1), c.getLong(2), c.getString(3), c.getString(4), c.getString(5)});
            sum += c.getLong(2);
        }
        c.close();

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, px(20), 0, px(10));
        head.addView(text((q.length() > 0 || !"Semua".equals(filter)) ? "HASIL FILTER" : "SEMUA TRANSAKSI", 11, MUTED, android.graphics.Typeface.BOLD),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(text(rupiah(sum), 12, color, android.graphics.Typeface.BOLD));
        host.addView(head);

        if (rows.isEmpty()) {
            host.addView(emptyView("Tidak ada transaksi", "Coba ganti bulan, filter, atau kata kunci."));
        } else {
            for (Object[] r : rows) {
                String meta = shortDate((String) r[5]) + " · " + r[3];
                if (r[4] != null && String.valueOf(r[4]).length() > 0) meta += " · " + r[4];
                int icon = expense ? expenseIcon(String.valueOf(r[3])) : incomeIcon(String.valueOf(r[3]));
                host.addView(makeRow(String.valueOf(r[1]), meta, (expense ? "-" : "+") + rupiah((Long) r[2]),
                        icon, color, type, (Long) r[0]));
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
                bar.setBackground(shape(SURFACE_3, 999));
                View fill = new View(this);
                fill.setBackground(shape(pct >= 100 ? GOLD : PRIMARY, 999));
                bar.addView(fill, new LinearLayout.LayoutParams(0, px(8), pct));
                if (pct < 100) bar.addView(new View(this), new LinearLayout.LayoutParams(0, px(8), 100 - pct));
                LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(8));
                barLp.topMargin = px(16);
                card.addView(bar, barLp);

                LinearLayout foot = new LinearLayout(this);
                foot.setOrientation(LinearLayout.HORIZONTAL);
                foot.setGravity(Gravity.CENTER_VERTICAL);
                foot.setPadding(0, px(12), 0, 0);
                foot.addView(text(rupiah(reached) + " / " + rupiah(target), 11, MUTED, android.graphics.Typeface.NORMAL),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView add = pillAction("+ TABUNG", PRIMARY_CONTAINER, PRIMARY, new Action() {
                    @Override public void run() { openSavingComposer(goalId, false); }
                });
                foot.addView(add);

                TextView withdraw = pillAction("TARIK", SURFACE_2, EXPENSE, new Action() {
                    @Override public void run() { openSavingComposer(goalId, true); }
                });
                LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                wLp.leftMargin = px(6);
                foot.addView(withdraw, wLp);
                foot.addView(moreButton(TYPE_GOAL, goalId));
                card.addView(foot);
                content.addView(card);
            }
        }

        LinearLayout dBar = (LinearLayout) monthBar(depositsMonth, true);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.topMargin = px(12);
        dBar.setLayoutParams(dLp);
        content.addView(dBar);

        String where = "ALL".equals(savingMonth) ? "" : " WHERE substr(date,1,7)=?";
        String[] args = "ALL".equals(savingMonth) ? null : new String[]{savingMonth};
        Cursor cs = db.getReadableDatabase().rawQuery("SELECT _id,title,amount,date,note,goal_id FROM savings" + where + " ORDER BY date DESC,_id DESC", args);
        final List<Object[]> saves = new ArrayList<Object[]>();
        while (cs.moveToNext()) saves.add(new Object[]{cs.getLong(0), cs.getString(1), cs.getLong(2), cs.getString(3), cs.getString(4), cs.getLong(5)});
        cs.close();

        addSection("SETORAN & PENARIKAN", saves.size());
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
                long amount = (Long) s[2];
                content.addView(makeRow(String.valueOf(s[1]), meta, (amount < 0 ? "" : "+") + rupiah(amount),
                        amount < 0 ? R.drawable.ic_withdraw : R.drawable.ic_saving,
                        amount < 0 ? EXPENSE : SAVING, TYPE_SAVING, (Long) s[0]));
            }
        }
    }

    private TextView pillAction(String label, int bg, int fg, final Action action) {
        TextView b = text(label, 10, fg, android.graphics.Typeface.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setBackground(shape(bg, 999));
        b.setPadding(px(9), px(7), px(9), px(7));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        return b;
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

    private void showMenu() {
        final String[] labels = {"Cadangkan data (.json)", "Pulihkan data (.json)", "Tentang Pixel Ledger"};
        final int[] icons = {R.drawable.ic_backup, R.drawable.ic_income, R.drawable.ic_note};
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final Dialog[] holder = new Dialog[1];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout option = new LinearLayout(this);
            option.setOrientation(LinearLayout.HORIZONTAL);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setBackground(shape(SURFACE_2, 14));
            option.setPadding(px(14), px(13), px(14), px(13));
            option.addView(iconView(icons[i], PRIMARY, 20));
            TextView label = text(labels[i], 14, TEXT, android.graphics.Typeface.NORMAL);
            label.setPadding(px(12), 0, 0, 0);
            option.addView(label);
            option.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    holder[0].dismiss();
                    if (index == 0) exportData();
                    else if (index == 1) importData();
                    else showAbout();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, px(8));
            body.addView(option, lp);
        }
        holder[0] = showPanel("Menu data", body, null, null, null, null);
    }

    private void showAbout() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(text("Pixel Ledger v1.3", 16, TEXT, android.graphics.Typeface.BOLD));
        TextView desc = text("Aplikasi pencatat pemasukan, pengeluaran, dan tabungan. Semua data tersimpan di SQLite perangkat ini — tanpa internet, akun, atau izin khusus. Gunakan menu Cadangkan data untuk menyimpan salinan sebelum ganti HP.", 13, MUTED, android.graphics.Typeface.NORMAL);
        desc.setPadding(0, px(10), 0, 0);
        desc.setLineSpacing(dp(2), 1);
        body.addView(desc);
        showPanel("Tentang", body, "Tutup", null, null, null);
    }

    private void showAddChooser() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final String[] labels = {"Pengeluaran", "Pemasukan", "Setoran tabungan", "Target tabungan", "Catatan"};
        final int[] icons = {R.drawable.ic_wallet, R.drawable.ic_income, R.drawable.ic_saving, R.drawable.ic_target, R.drawable.ic_note};
        final Dialog[] holder = new Dialog[1];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout option = new LinearLayout(this);
            option.setOrientation(LinearLayout.HORIZONTAL);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setBackground(shape(SURFACE_2, 14));
            option.setPadding(px(14), px(13), px(14), px(13));
            option.addView(iconView(icons[i], PRIMARY, 20));
            TextView label = text(labels[i], 15, TEXT, android.graphics.Typeface.NORMAL);
            label.setPadding(px(12), 0, 0, 0);
            option.addView(label);
            option.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    holder[0].dismiss();
                    openComposer(index, 0, 0);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, px(8));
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
            lp.setMargins(0, 0, 0, px(8));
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
                int monthVal = Calendar.getInstance().get(Calendar.MONTH);
                int day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
                try {
                    String[] parts = e.getText().toString().split("-");
                    if (parts.length == 3) {
                        year = Integer.parseInt(parts[0]);
                        monthVal = Integer.parseInt(parts[1]) - 1;
                        day = Integer.parseInt(parts[2]);
                    }
                } catch (Exception ignored) {
                }
                final int y = year, m = monthVal, d = day;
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

    private View composerView(int type, long id, long goalId, boolean withdraw) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        String title = "", note = "", date = today(), category = EXPENSE_CATEGORIES[0];
        long amount = 0, target = 0, savedGoalId = 0;
        boolean pinned = false;
        Cursor c = null;
        if (id > 0) {
            if (type == TYPE_EXPENSE) c = db.getReadableDatabase().rawQuery("SELECT title,amount,category,note,date FROM expenses WHERE _id=?", new String[]{String.valueOf(id)});
            else if (type == TYPE_INCOME) c = db.getReadableDatabase().rawQuery("SELECT title,amount,category,note,date FROM incomes WHERE _id=?", new String[]{String.valueOf(id)});
            else if (type == TYPE_SAVING) c = db.getReadableDatabase().rawQuery("SELECT title,amount,note,date,goal_id FROM savings WHERE _id=?", new String[]{String.valueOf(id)});
            else if (type == TYPE_GOAL) c = db.getReadableDatabase().rawQuery("SELECT title,target FROM goals WHERE _id=?", new String[]{String.valueOf(id)});
            else c = db.getReadableDatabase().rawQuery("SELECT title,body,pinned FROM notes WHERE _id=?", new String[]{String.valueOf(id)});
            if (c != null && c.moveToFirst()) {
                title = c.getString(0);
                if (type == TYPE_EXPENSE || type == TYPE_INCOME) {
                    amount = c.getLong(1);
                    category = c.getString(2);
                    note = c.getString(3);
                    date = c.getString(4);
                } else if (type == TYPE_SAVING) {
                    amount = c.getLong(1);
                    if (amount < 0) withdraw = true;
                    else amount = Math.abs(amount);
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
            if (c != null) c.close();
        }

        if (type == TYPE_EXPENSE || type == TYPE_INCOME || type == TYPE_SAVING) {
            if (type == TYPE_SAVING) {
                root.setTag(withdraw ? "tarik" : "setor");
                LinearLayout kind = new LinearLayout(this);
                kind.setOrientation(LinearLayout.HORIZONTAL);
                kind.setBackground(shape(SURFACE_3, 999));
                kind.setPadding(px(4), px(4), px(4), px(4));
                final TextView setorBtn = text("Setor", 12, withdraw ? MUTED : ON_PRIMARY, android.graphics.Typeface.BOLD);
                final TextView tarikBtn = text("Tarik", 12, withdraw ? ON_PRIMARY : MUTED, android.graphics.Typeface.BOLD);
                setorBtn.setGravity(Gravity.CENTER);
                tarikBtn.setGravity(Gravity.CENTER);
                setorBtn.setBackground(shape(withdraw ? SURFACE_3 : PRIMARY, 999));
                tarikBtn.setBackground(shape(withdraw ? EXPENSE : SURFACE_3, 999));
                setorBtn.setPadding(px(8), px(9), px(8), px(9));
                tarikBtn.setPadding(px(8), px(9), px(8), px(9));
                setorBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        root.setTag("setor");
                        setorBtn.setBackground(shape(PRIMARY, 999));
                        setorBtn.setTextColor(ON_PRIMARY);
                        tarikBtn.setBackground(shape(SURFACE_3, 999));
                        tarikBtn.setTextColor(MUTED);
                    }
                });
                tarikBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        root.setTag("tarik");
                        tarikBtn.setBackground(shape(EXPENSE, 999));
                        tarikBtn.setTextColor(ON_PRIMARY);
                        setorBtn.setBackground(shape(SURFACE_3, 999));
                        setorBtn.setTextColor(MUTED);
                    }
                });
                kind.addView(setorBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                kind.addView(tarikBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                root.addView(kind);
            }
            EditText amountE = field("Nominal (Rp)", amount > 0 ? String.valueOf(amount) : "", true, "25000");
            amountE.setTag("amount");
            LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            aLp.topMargin = px(12);
            root.addView(amountE, aLp);
            EditText titleE = field("Keterangan", title, false, type == TYPE_INCOME ? "Gaji bulanan" : type == TYPE_SAVING ? "Setoran tabungan" : "Beli kopi susu");
            titleE.setTag("title");
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tLp.topMargin = px(12);
            root.addView(titleE, tLp);

            LinearLayout dateWrap = (LinearLayout) labeled("Tanggal", dateField(date));
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dLp.topMargin = px(12);
            root.addView(dateWrap, dLp);

            if (type == TYPE_EXPENSE || type == TYPE_INCOME) {
                String[] cats = type == TYPE_EXPENSE ? EXPENSE_CATEGORIES : INCOME_CATEGORIES;
                TextView label = text("Kategori", 12, MUTED, android.graphics.Typeface.BOLD);
                label.setPadding(0, px(12), 0, 0);
                root.addView(label);
                Spinner sp = spinner(cats, 0);
                for (int i = 0; i < cats.length; i++) if (cats[i].equalsIgnoreCase(category)) sp.setSelection(i);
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
                TextView label = text("Target tabungan", 12, MUTED, android.graphics.Typeface.BOLD);
                label.setPadding(0, px(12), 0, 0);
                root.addView(label);
                Spinner sp = spinner(names.toArray(new String[0]), selected);
                sp.setTag("goalIds");
                sp.setTag(R.id.spinner_ids, ids);
                root.addView(sp);
            }
            EditText noteE = field("Catatan tambahan", note, false, "Opsional");
            LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nLp.topMargin = px(12);
            root.addView(noteE, nLp);
            noteE.setTag("note");
        } else if (type == TYPE_GOAL) {
            EditText titleE = field("Nama target", title, false, "Laptop baru");
            titleE.setTag("title");
            root.addView(titleE);
            EditText targetE = field("Target nominal (Rp)", target > 0 ? String.valueOf(target) : "", true, "5000000");
            targetE.setTag("target");
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tLp.topMargin = px(12);
            root.addView(targetE, tLp);
        } else {
            EditText titleE = field("Judul", title, false, "Ide penting");
            titleE.setTag("title");
            root.addView(titleE);
            EditText bodyE = field("Isi catatan", note, false, "Tulis apa saja...");
            bodyE.setTag("note");
            bodyE.setMinLines(4);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bLp.topMargin = px(12);
            root.addView(bodyE, bLp);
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

    private void openSavingComposer(final long goalId, final boolean withdraw) {
        openComposer(TYPE_SAVING, 0, goalId, withdraw);
    }

    private void openComposer(final int type, final long id, final long goalId) {
        openComposer(type, id, goalId, false);
    }

    private void openComposer(final int type, final long id, final long goalId, final boolean withdraw) {
        final View body = composerView(type, id, goalId, withdraw);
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
                    new Handler(getMainLooper()).post(new Runnable() {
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

        if (type == TYPE_EXPENSE || type == TYPE_INCOME || type == TYPE_SAVING) {
            EditText amountE = (EditText) v.findViewWithTag("amount");
            long amount = parseLong(amountE != null ? amountE.getText().toString() : "");
            if (amount <= 0) {
                toast("Nominal harus lebih dari nol");
                return false;
            }
            EditText dateE = (EditText) v.findViewWithTag("date");
            EditText noteE = (EditText) v.findViewWithTag("note");
            String date = dateE != null && dateE.getText().length() > 0 ? dateE.getText().toString() : today();
            if (date.length() < 10) {
                toast("Tanggal tidak valid");
                return false;
            }
            cv.put("title", title);
            cv.put("amount", amount);
            cv.put("date", date);
            cv.put("note", noteE != null ? noteE.getText().toString().trim() : "");
            if (type == TYPE_EXPENSE || type == TYPE_INCOME) {
                if (title.length() == 0) {
                    toast("Keterangan wajib diisi");
                    return false;
                }
                String[] cats = type == TYPE_EXPENSE ? EXPENSE_CATEGORIES : INCOME_CATEGORIES;
                Spinner sp = (Spinner) v.findViewWithTag("category");
                cv.put("category", cats[sp != null ? sp.getSelectedItemPosition() : 0]);
                write(type == TYPE_EXPENSE ? "expenses" : "incomes", cv, id);
            } else {
                Spinner sp = (Spinner) v.findViewWithTag("goalIds");
                List<Long> ids = sp != null ? (List<Long>) sp.getTag(R.id.spinner_ids) : null;
                int pos = sp != null ? sp.getSelectedItemPosition() : 0;
                long goalId = ids != null && pos < ids.size() ? ids.get(pos) : 0;
                cv.put("goal_id", goalId);
                boolean withdraw = "tarik".equals(v.getTag());
                if (withdraw) {
                    long checkGoal = goalId;
                    long oldAmount = 0;
                    if (id > 0) {
                        Cursor old = db.getReadableDatabase().rawQuery("SELECT amount,goal_id FROM savings WHERE _id=?", new String[]{String.valueOf(id)});
                        if (old.moveToFirst()) {
                            oldAmount = old.getLong(0);
                            checkGoal = old.getLong(1);
                        }
                        old.close();
                    }
                    long available = checkGoal > 0
                            ? scalar("SELECT IFNULL(SUM(amount),0) FROM savings WHERE goal_id=?", new String[]{String.valueOf(checkGoal)})
                            : scalar("SELECT IFNULL(SUM(amount),0) FROM savings", null);
                    available -= oldAmount;
                    if (amount > available) {
                        toast("Saldo tabungan tidak cukup");
                        return false;
                    }
                    cv.put("amount", -amount);
                    if (title.length() == 0) cv.put("title", "Penarikan tabungan");
                }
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
                String table = type == TYPE_EXPENSE ? "expenses" : type == TYPE_INCOME ? "incomes"
                        : type == TYPE_SAVING ? "savings" : type == TYPE_GOAL ? "goals" : "notes";
                if (type == TYPE_GOAL) {
                    ContentValues cv = new ContentValues();
                    cv.put("goal_id", 0);
                    db.getWritableDatabase().update("savings", cv, "goal_id=?", new String[]{String.valueOf(id)});
                    toast("Target dihapus, setoran tetap tersimpan");
                } else {
                    toast("Data dihapus");
                }
                db.getWritableDatabase().delete(table, "_id=?", new String[]{String.valueOf(id)});
                selectTab(tab);
                return true;
            }
        };
        showPanel("Hapus item ini?", body, null, null, "Hapus", del);
    }

    private void exportData() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "pixel-ledger-" + today() + ".json");
        try {
            startActivityForResult(intent, REQ_EXPORT);
        } catch (Exception e) {
            toast("Tidak bisa membuka dialog cadangan");
        }
    }

    private void importData() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        try {
            startActivityForResult(intent, REQ_IMPORT);
        } catch (Exception e) {
            toast("Tidak bisa membuka file");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT) {
            try {
                OutputStream out = getContentResolver().openOutputStream(uri);
                if (out == null) throw new Exception("File tidak dapat ditulis");
                out.write(buildBackupJson().getBytes("UTF-8"));
                out.close();
                toast("Cadangan berhasil disimpan");
            } catch (Exception e) {
                toast("Gagal mencadangkan: " + e.getMessage());
            }
        } else if (requestCode == REQ_IMPORT) {
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                if (in == null) throw new Exception("File tidak dapat dibaca");
                ByteArrayOutputStream buf = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int n;
                while ((n = in.read(chunk)) > 0) buf.write(chunk, 0, n);
                in.close();
                restoreBackupJson(new String(buf.toByteArray(), "UTF-8"));
                toast("Data berhasil dipulihkan");
            } catch (Exception e) {
                toast("Gagal memulihkan: " + e.getMessage());
            }
        }
    }

    private String buildBackupJson() throws JSONException {
        JSONObject root = new JSONObject();
        root.put("app", "pixel-ledger");
        root.put("version", Db.VERSION);
        root.put("exported_at", today());
        for (int i = 0; i < TABLES.length; i++) {
            root.put(TABLES[i], dumpTable(TABLES[i], COLUMNS[i]));
        }
        return root.toString(2);
    }

    private JSONArray dumpTable(String table, String[] columns) {
        JSONArray arr = new JSONArray();
        StringBuilder cols = new StringBuilder();
        for (int i = 0; i < columns.length; i++) {
            if (i > 0) cols.append(",");
            cols.append(columns[i]);
        }
        Cursor c = db.getReadableDatabase().rawQuery("SELECT " + cols + " FROM " + table, null);
        try {
            while (c.moveToNext()) {
                JSONObject o = new JSONObject();
                for (int i = 0; i < columns.length; i++) {
                    o.put(columns[i], c.isNull(i) ? JSONObject.NULL : c.getString(i));
                }
                arr.put(o);
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        } finally {
            c.close();
        }
        return arr;
    }

    private void restoreBackupJson(String json) throws Exception {
        JSONObject root = new JSONObject(json);
        if (!"pixel-ledger".equals(root.optString("app"))) {
            throw new Exception("Bukan file cadangan Pixel Ledger");
        }
        SQLiteDatabase w = db.getWritableDatabase();
        w.beginTransaction();
        try {
            for (int i = 0; i < TABLES.length; i++) {
                w.delete(TABLES[i], null, null);
                JSONArray rows = root.optJSONArray(TABLES[i]);
                if (rows == null) continue;
                for (int j = 0; j < rows.length(); j++) {
                    JSONObject o = rows.getJSONObject(j);
                    ContentValues cv = new ContentValues();
                    for (String col : COLUMNS[i]) {
                        if (o.isNull(col)) continue;
                        String val = o.getString(col);
                        if (isIntegerColumn(col)) cv.put(col, Long.parseLong(val));
                        else cv.put(col, val);
                    }
                    if (cv.size() > 0) w.insert(TABLES[i], null, cv);
                }
            }
            w.setTransactionSuccessful();
        } finally {
            w.endTransaction();
        }
        selectTab(tab);
    }

    private boolean isIntegerColumn(String col) {
        return "_id".equals(col) || "amount".equals(col) || "target".equals(col)
                || "goal_id".equals(col) || "pinned".equals(col) || "updated_at".equals(col);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
