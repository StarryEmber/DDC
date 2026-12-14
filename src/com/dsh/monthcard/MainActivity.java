package com.dsh.monthcard;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {

    private static final int KIND_ALL = 0, KIND_CARD = 1, KIND_TASK = 2;
    private Store store;
    private int currentPage = 0;
    private SwipePager pager;
    private int dragFrom = -1, dragTo = -1;
    private float dragStartY;
    private ScrollView checkinScroll, recordsScroll, statsScroll;
    private LinearLayout statsBody;
    private LinearLayout[] tabCells = new LinearLayout[3];
    private TextView[] tabEn = new TextView[3];
    private TextView[] tabZh = new TextView[3];
    private LinearLayout listBox;
    private LinearLayout statBox;
    private MonthGrid grid;
    private LinearLayout calSelect;
    private int calGame = -1;   // -1 = 全部游戏
    private int calKind = KIND_ALL;   // 全部 / 月卡 / 每日任务
    private int statsKind = KIND_ALL;
    private LinearLayout calLegend;
    private TextView calSummary;
    private TextView monthView;
    private TextView prevMonth, nextMonth, yearView;
    private int monthOffset = 0;   // 0 = 本月，负数往前翻
    private TextView fieldRow;
    private TextView whenView;
    private TextView emptyBox;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        int mode = store.themeMode();
        boolean dark = mode == 2 || (mode == 0 && Ef.systemDark(this));
        setTheme(dark ? R.style.AppTheme_Dark : R.style.AppTheme);
        Ef.init(this, dark);
        getWindow().setStatusBarColor(Ef.COMMAND);
        getWindow().setNavigationBarColor(Ef.paper);
        setContentView(buildUi());
        refresh();
        Alarms.schedule(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (store != null && listBox != null) refresh();
    }

    // ---------- 界面 ----------

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ef.paper);

        // 命令栏
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Ef.COMMAND);
        bar.setPadding(dp(16), 0, dp(16), 0);

        View mark = new View(this);
        mark.setBackgroundColor(Ef.signal);
        bar.addView(mark, new LinearLayout.LayoutParams(dp(8), dp(8)));

        TextView brand = lab("DDC", 14, Ef.COMMAND_TEXT);
        brand.setLetterSpacing(0.2f);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.leftMargin = dp(9);
        bar.addView(brand, blp);

        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        whenView = fld("", 11, Ef.COMMAND_DIM);
        whenView.setLetterSpacing(0.12f);
        bar.addView(whenView);

        LinearLayout themeBtn = new LinearLayout(this);
        themeBtn.setGravity(Gravity.CENTER);
        themeBtn.setBackground(new Ef.Cut(0x22FFFFFF, 0, dp(7), Ef.BR, 0));
        themeBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean nowDark = Ef.dark;
                store.setThemeMode(nowDark ? 1 : 2);
                recreate();
            }
        });
        themeBtn.addView(new ContrastDot(this), new LinearLayout.LayoutParams(dp(16), dp(16)));
        LinearLayout.LayoutParams tblp = new LinearLayout.LayoutParams(dp(30), dp(30));
        tblp.leftMargin = dp(12);
        bar.addView(themeBtn, tblp);

        root.addView(bar, new LinearLayout.LayoutParams(-1, dp(40)));
        root.addView(triStrip(), new LinearLayout.LayoutParams(-1, dp(3)));

        // 内容区：两页共用一块，左右滑可以翻
        pager = new SwipePager(this);
        checkinScroll = pageCheckin();
        recordsScroll = pageRecords();
        pager.addView(checkinScroll, new android.widget.FrameLayout.LayoutParams(-1, -1));
        pager.addView(recordsScroll, new android.widget.FrameLayout.LayoutParams(-1, -1));
        statsScroll = pageStats();
        pager.addView(statsScroll, new android.widget.FrameLayout.LayoutParams(-1, -1));
        pager.setOnPage(new SwipePager.OnPage() {
            public void prepare(int page) {
                if (page == 1) rebuildRecords();
                if (page == 2) rebuildStats();
            }

            public void changed(int page) {
                currentPage = page;
                if (page == 0) refresh();
                styleTabs();
            }
        });
        pager.setCurrent(0);
        root.addView(pager, new LinearLayout.LayoutParams(-1, 0, 1f));

        // 底部标签栏
        root.addView(tabBar(), new LinearLayout.LayoutParams(-1, -2));
        return root;
    }

    private ScrollView pageCheckin() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ef.paper);
        sv.setFillViewport(true);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(20), dp(16), dp(28));
        sv.addView(body, new ViewGroup.LayoutParams(-1, -2));

        TextView eyebrow = lab("// DAILY CHECK", 11, Ef.ink2);
        eyebrow.setLetterSpacing(0.14f);
        body.addView(eyebrow);

        TextView title = cn("每日打卡", 30, Ef.ink, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.topMargin = dp(3);
        body.addView(title, tlp);

        fieldRow = fld("", 13, Ef.ink2);
        fieldRow.setLetterSpacing(0.02f);
        fieldRow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pickTime();
            }
        });
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-2, -2);
        flp.topMargin = dp(7);
        body.addView(fieldRow, flp);

        LinearLayout.LayoutParams r1 = new LinearLayout.LayoutParams(-1, dp(1));
        r1.topMargin = dp(16);
        r1.bottomMargin = dp(2);
        body.addView(rule(), r1);

        statBox = new LinearLayout(this);
        statBox.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(statBox, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams r2 = new LinearLayout.LayoutParams(-1, dp(1));
        r2.topMargin = dp(6);
        r2.bottomMargin = dp(4);
        body.addView(rule(), r2);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(listBox, new LinearLayout.LayoutParams(-1, -2));

        emptyBox = cn("还没有游戏。加一个之后，这里会按游戏列出每天要做的两件事："
                + "领月卡、清每日任务。", 15, Ef.ink2, false);
        emptyBox.setBackgroundColor(Ef.paper);
        emptyBox.setPadding(dp(14), dp(10), dp(14), dp(10));
        emptyBox.setLineSpacing(dp(3), 1.4f);

        TextView add = lab("＋  添加游戏", 15, Ef.onSignal);
        add.setGravity(Gravity.CENTER);
        add.setLetterSpacing(0.04f);
        add.setBackground(pressable(Ef.signal, 8));
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                editDialog(-1);
            }
        });
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, dp(52));
        alp.topMargin = dp(6);
        body.addView(add, alp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(smallButton("导入游戏", new View.OnClickListener() {
            public void onClick(View v) {
                importDialog();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));

        TextView test = smallButton("试通知", new View.OnClickListener() {
            public void onClick(View v) {
                Alarms.test(MainActivity.this);
                Toast.makeText(MainActivity.this, "2 秒后会弹一条通知", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, -2, 1f);
        rp.leftMargin = dp(8);
        row.addView(test, rp);

        TextView setTime = smallButton("改时间", new View.OnClickListener() {
            public void onClick(View v) {
                pickTime();
            }
        });
        LinearLayout.LayoutParams rp2 = new LinearLayout.LayoutParams(0, -2, 1f);
        rp2.leftMargin = dp(8);
        row.addView(setTime, rp2);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.topMargin = dp(10);
        body.addView(row, rowLp);

        TextView hint = cn("长按一行可以编辑、续期或删除", 12, Ef.ink2, false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.topMargin = dp(18);
        body.addView(hint, hlp);
        return sv;
    }

    private ScrollView pageRecords() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ef.paper);
        sv.setFillViewport(true);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(20), dp(16), dp(28));
        sv.addView(body, new ViewGroup.LayoutParams(-1, -2));

        TextView yearTag = lab(yearText(), 11, Ef.ink2);
        yearTag.setLetterSpacing(0.14f);
        yearView = yearTag;
        body.addView(yearTag);

        TextView title = cn("打卡记录", 30, Ef.ink, true);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(-1, -2);
        trlp.topMargin = dp(4);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView info = cn("!", 14, Ef.ink, true);
        info.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable ring = new android.graphics.drawable.GradientDrawable();
        ring.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        ring.setColor(0x00000000);
        ring.setStroke(dp(1.5f), Ef.ink);
        info.setBackground(ring);
        info.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showLegend();
            }
        });
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(26), dp(26));
        ilp.leftMargin = dp(10);
        titleRow.addView(info, ilp);
        body.addView(titleRow, trlp);

        LinearLayout monthRow = new LinearLayout(this);
        monthRow.setOrientation(LinearLayout.HORIZONTAL);
        monthRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams mrlp = new LinearLayout.LayoutParams(-1, -2);
        mrlp.topMargin = dp(10);
        prevMonth = monthButton("上月");
        monthView = fld("", 15, Ef.ink);
        monthView.setGravity(Gravity.CENTER);
        monthView.setLetterSpacing(0.06f);
        nextMonth = monthButton("下月");
        monthRow.addView(prevMonth);
        monthRow.addView(monthView, new LinearLayout.LayoutParams(0, -2, 1f));
        monthRow.addView(nextMonth);
        body.addView(monthRow, mrlp);

        LinearLayout.LayoutParams r1 = new LinearLayout.LayoutParams(-1, dp(1));
        r1.topMargin = dp(16);
        r1.bottomMargin = dp(14);
        body.addView(rule(), r1);

        calSelect = new LinearLayout(this);
        calSelect.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams selp = new LinearLayout.LayoutParams(-1, -2);
        selp.bottomMargin = dp(16);
        body.addView(calSelect, selp);

        grid = new MonthGrid(this);
        body.addView(grid, new LinearLayout.LayoutParams(-1, -2));

        calLegend = new LinearLayout(this);
        calLegend.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, -2);
        glp.topMargin = dp(12);
        body.addView(calLegend, glp);

        calSummary = fld("", 13, Ef.ink2);
        LinearLayout.LayoutParams cslp = new LinearLayout.LayoutParams(-1, -2);
        cslp.topMargin = dp(12);
        body.addView(calSummary, cslp);

        return sv;
    }

    private TextView monthButton(String text) {
        TextView b = lab(text, 12, Ef.ink);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), 0, dp(14), 0);
        b.setMinHeight(dp(40));
        b.setBackground(pressable(Ef.chip, 7));
        return b;
    }

    private void shiftMonth(int delta) {
        List<Store.Game> gs = store.games();
        int min = minMonthOffset(gs);
        int next = monthOffset + delta;
        if (next > 0) next = 0;
        if (next < min) next = min;
        if (next == monthOffset) return;
        monthOffset = next;
        rebuildRecords();
    }

    /** 最早能翻到哪个月：所有游戏里最早的开始日 */
    private int minMonthOffset(List<Store.Game> gs) {
        long earliest = Long.MAX_VALUE;
        for (int i = 0; i < gs.size(); i++) {
            if (gs.get(i).startDay < earliest) earliest = gs.get(i).startDay;
        }
        // 最少能往回翻 12 个月；游戏开始得更早的话，跟着再往前
        if (earliest == Long.MAX_VALUE) return -12;
        Calendar e = dayCalendar(earliest);
        Calendar now = Calendar.getInstance();
        int diff = (e.get(Calendar.YEAR) - now.get(Calendar.YEAR)) * 12
                + (e.get(Calendar.MONTH) - now.get(Calendar.MONTH));
        return Math.min(-12, diff);
    }

    private void styleMonthButton(TextView b, boolean enabled) {
        b.setAlpha(enabled ? 1f : 0.35f);
        b.setBackground(enabled ? pressable(Ef.chip, 7) : null);
        b.setEnabled(enabled);
    }

    private ScrollView pageStats() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ef.paper);
        sv.setFillViewport(true);
        statsBody = new LinearLayout(this);
        statsBody.setOrientation(LinearLayout.VERTICAL);
        statsBody.setPadding(dp(16), dp(20), dp(16), dp(28));
        sv.addView(statsBody, new ViewGroup.LayoutParams(-1, -2));
        return sv;
    }

    private void rebuildStats() {
        if (statsBody == null) return;
        statsBody.removeAllViews();
        List<Store.Game> gs = store.games();
        long today = Store.today();
        List<Store.Game> visible = new ArrayList<Store.Game>();

        TextView eyebrow = lab("// STATS", 11, Ef.ink2);
        eyebrow.setLetterSpacing(0.14f);
        statsBody.addView(eyebrow);
        TextView title = cn("统计", 30, Ef.ink, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.topMargin = dp(3);
        statsBody.addView(title, tlp);

        int full = 0, partial = 0, miss = 0, shouldSum = 0, doneSum = 0;
        long earliest = Long.MAX_VALUE;
        for (int i = 0; i < gs.size(); i++) {
            Store.Game g = gs.get(i);
            if (!supportsKind(g, statsKind)) continue;
            visible.add(g);
            if (g.startDay > 0 && g.startDay < earliest) earliest = g.startDay;
        }
        if (earliest != Long.MAX_VALUE) {
            for (long d = earliest; d <= today; d++) {
                int[] st = dayState(gs, d, today, statsKind);
                if (st[0] == 0) continue;
                shouldSum += st[0];
                doneSum += st[1];
                if (st[1] == st[0]) full++;
                else if (st[1] > 0) partial++;
                else miss++;
            }
        }
        int rate = shouldSum == 0 ? 0 : Math.round(100f * doneSum / shouldSum);

        String scope = statsKind == KIND_CARD ? "月卡 │ "
                : statsKind == KIND_TASK ? "每日任务 │ " : "";
        TextView field = fld(scope + (full + partial + miss) + " 天 │ 应做 " + shouldSum
                + " 项 │ 已做 " + doneSum + " 项", 13, Ef.ink2);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-2, -2);
        flp.topMargin = dp(7);
        statsBody.addView(field, flp);

        LinearLayout kinds = kindRow(statsKind, false);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(-1, -2);
        klp.topMargin = dp(12);
        statsBody.addView(kinds, klp);

        LinearLayout.LayoutParams r1 = new LinearLayout.LayoutParams(-1, dp(1));
        r1.topMargin = dp(12);
        r1.bottomMargin = dp(2);
        statsBody.addView(rule(), r1);

        LinearLayout board = new LinearLayout(this);
        board.setOrientation(LinearLayout.HORIZONTAL);
        board.setGravity(Gravity.CENTER_VERTICAL);
        board.addView(statCell("全勤", String.valueOf(full), false), new LinearLayout.LayoutParams(0, -2, 1f));
        board.addView(vRule(), new LinearLayout.LayoutParams(dp(1), dp(44)));
        board.addView(statCell("漏签", String.valueOf(shouldSum - doneSum), (shouldSum - doneSum) > 0),
                new LinearLayout.LayoutParams(0, -2, 1f));
        board.addView(vRule(), new LinearLayout.LayoutParams(dp(1), dp(44)));
        board.addView(statCell("完成率", rate + "%", rate >= 100), new LinearLayout.LayoutParams(0, -2, 1f));
        statsBody.addView(board, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams r2 = new LinearLayout.LayoutParams(-1, dp(1));
        r2.topMargin = dp(6);
        r2.bottomMargin = dp(18);
        statsBody.addView(rule(), r2);

        statsBody.addView(sectionLabel("// BY GAME", "各游戏"), new LinearLayout.LayoutParams(-2, -2));

        if (visible.isEmpty()) {
            LinearLayout frame = new LinearLayout(this);
            frame.setGravity(Gravity.CENTER);
            frame.setPadding(dp(18), dp(26), dp(18), dp(26));
            frame.setBackground(new Ef.Hatch(Ef.paper, withAlpha(Ef.ink, 0.14f), dp(9.2f), dp(1.2f)));
            String emptyText;
            if (statsKind == KIND_CARD) {
                emptyText = "还没有开月卡的游戏，加一个之后这里会按月卡算完成率。";
            } else if (statsKind == KIND_TASK) {
                emptyText = "还没有每日任务的游戏，加一个之后这里会按任务算完成率。";
            } else {
                emptyText = "还没有游戏，加一个之后这里会按游戏算完成率。";
            }
            TextView empty = cn(emptyText, 14, Ef.ink2, false);
            empty.setBackgroundColor(Ef.paper);
            empty.setPadding(dp(12), dp(8), dp(12), dp(8));
            frame.addView(empty);
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
            elp.topMargin = dp(14);
            statsBody.addView(frame, elp);
            return;
        }

        for (int i = 0; i < visible.size(); i++) {
            Store.Game g = visible.get(i);
            int[] total = totalsFor(g, today, statsKind);
            int should = total[0], done = total[1];
            int r = should == 0 ? 0 : Math.round(100f * done / should);
            statsBody.addView(gameStatRow(g, r, today, statsKind));
            if (i < visible.size() - 1) statsBody.addView(rule(), new LinearLayout.LayoutParams(-1, dp(1)));
        }
    }

    private View gameStatRow(final Store.Game g, int rate, long today, int kind) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(14), 0, dp(14));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = cn(g.name, 16, Ef.ink, true);
        head.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView pct = fld(rate + "%", 16, Ef.ink);
        pct.setFontFeatureSettings("tnum");
        head.addView(pct);
        row.addView(head, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackgroundColor(Ef.chip);
        if (rate > 0) {
            View fill = new View(this);
            fill.setBackgroundColor(Ef.ink);
            track.addView(fill, new LinearLayout.LayoutParams(0, -1, Math.min(100, rate)));
        }
        if (rate < 100) {
            track.addView(new View(this), new LinearLayout.LayoutParams(0, -1, Math.max(0, 100 - Math.min(100, rate))));
        }
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, dp(8));
        tlp.topMargin = dp(8);
        row.addView(track, tlp);

        if ((kind == KIND_ALL || kind == KIND_CARD) && g.hasCard) {
            int[] card = totalsFor(g, today, KIND_CARD);
            long left = g.left(today);
            addStatLine(row, "月卡 │ 应 " + card[0] + " │ 已 " + card[1]
                    + " │ 漏 " + Math.max(0, card[0] - card[1])
                    + " │ 连续 " + g.streak(today) + " 天"
                    + (left > 0 ? "，剩 " + left + " 天" : "，已到期"));
        }
        if ((kind == KIND_ALL || kind == KIND_TASK) && g.hasTask) {
            int[] task = totalsFor(g, today, KIND_TASK);
            addStatLine(row, "每日任务 │ 应 " + task[0] + " │ 已 " + task[1]
                    + " │ 漏 " + Math.max(0, task[0] - task[1])
                    + " │ 连续 " + g.taskStreak(today) + " 天");
        }
        return row;
    }

    private void addStatLine(LinearLayout row, String text) {
        TextView detail = fld(text, 12, Ef.ink2);
        detail.setLetterSpacing(0.02f);
        detail.setFontFeatureSettings("tnum");
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = dp(8);
        row.addView(detail, dlp);
    }

    private boolean supportsKind(Store.Game g, int kind) {
        if (kind == KIND_CARD) return g.hasCard;
        if (kind == KIND_TASK) return g.hasTask;
        return true;
    }

    private int[] totalsFor(Store.Game g, long today, int kind) {
        int should = 0, done = 0;
        if (g.startDay > 0) {
            for (long d = g.startDay; d <= today; d++) {
                int[] st = dayStateFor(g, d, today, kind);
                should += st[0];
                done += st[1];
            }
        }
        return new int[]{should, done};
    }

    private void showLegend() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(10), dp(20), dp(4));

        TextView a = cn("全做实心，没做完半墨。", 15, Ef.ink, false);
        a.setLineSpacing(dp(4), 1.3f);
        box.addView(a);

        TextView b = cn("点某一天，可以给那天补记，或把记错的取消。", 13, Ef.ink2, false);
        b.setLineSpacing(dp(4), 1.3f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        box.addView(b, lp);

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("// 怎么读")
                .setView(box)
                .setPositiveButton("好", null)
                .create();
        d.show();
        styleDialog(d);
    }

    private View tabBar() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(Ef.panel);

        View top = new View(this);
        top.setBackgroundColor(Ef.rule);
        wrap.addView(top, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(10), dp(8), dp(10), dp(8));
        bar.setBackgroundColor(Ef.panel);

        String[][] meta = {{"// TODAY", "打卡"}, {"// RECORDS", "记录"}, {"// STATS", "统计"}};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showPage(idx);
                }
            });

            TextView en = lab(meta[i][0], 9, Ef.ink2);
            en.setLetterSpacing(0.14f);
            en.setGravity(Gravity.CENTER);
            TextView zh = cn(meta[i][1], 14, Ef.ink2, false);
            zh.setGravity(Gravity.CENTER);
            cell.addView(en, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams zlp = new LinearLayout.LayoutParams(-1, -2);
            zlp.topMargin = dp(2);
            cell.addView(zh, zlp);

            tabCells[i] = cell;
            tabEn[i] = en;
            tabZh[i] = zh;

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, dp(52), 1f);
            if (i > 0) clp.leftMargin = dp(8);
            bar.addView(cell, clp);
        }

        wrap.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        styleTabs();
        return wrap;
    }

    private void showPage(int page) {
        if (page == currentPage) return;
        pager.animateTo(page);
    }

    /** 整页重建：动态加视图有时不会重排，重建最稳 */
    private void rebuildRecords() {
        ViewGroup parent = (ViewGroup) recordsScroll.getParent();
        if (parent == null) return;
        int idx = parent.indexOfChild(recordsScroll);
        parent.removeView(recordsScroll);
        recordsScroll = pageRecords();
        parent.addView(recordsScroll, idx, new android.widget.FrameLayout.LayoutParams(-1, -1));
        recordsScroll.setVisibility(View.VISIBLE);
        buildCalendar(store.games(), Store.today());
    }

    private void styleTabs() {
        for (int i = 0; i < 3; i++) {
            if (tabCells[i] == null) continue;
            boolean cur = i == currentPage;
            tabCells[i].setBackground(cur ? new Ef.Cut(Ef.signal, 0, dp(7), Ef.BR, 0) : null);
            tabEn[i].setTextColor(cur ? Ef.onSignal : Ef.ink2);
            tabZh[i].setTextColor(cur ? Ef.onSignal : Ef.ink2);
            tabZh[i].setTypeface(Typeface.create(Typeface.DEFAULT, cur ? Typeface.BOLD : Typeface.NORMAL));
        }
    }

    private String yearText() {
        Calendar c = Calendar.getInstance();
        return "// " + c.get(Calendar.YEAR) + " / RECORDS";
    }

    private View sectionLabel(String en, String zh) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView e = lab(en, 11, Ef.ink2);
        e.setLetterSpacing(0.14f);
        box.addView(e, new LinearLayout.LayoutParams(-2, -2));
        TextView z = cn(zh, 20, Ef.ink, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(2);
        box.addView(z, lp);
        return box;
    }

    private void refresh() {
        List<Store.Game> gs = store.games();
        long today = Store.today();

        int pending = 0;
        int missed = 0;
        for (int i = 0; i < gs.size(); i++) {
            Store.Game g = gs.get(i);
            if (g.hasCard) {
                if (!g.isDone(today)) pending++;
                missed += g.missed(today);
            }
            if (g.hasTask) {
                if (!g.isTaskDone(today)) pending++;
                missed += g.taskMissed(today);
            }
        }

        whenView.setText(dateText());
        fieldRow.setText(gs.size() + " 个游戏 │ 待办 " + pending + " 项 │ "
                + two(store.hour()) + ":" + two(store.minute()) + " 提醒");

        buildStats(pending, gs.size(), missed);
        buildList(gs, today);
        if (currentPage == 1) buildCalendar(gs, today);
    }

    private void buildStats(int pending, int games, int missed) {
        statBox.removeAllViews();
        statBox.setGravity(Gravity.CENTER_VERTICAL);
        statBox.addView(statCell("待办", two(pending), pending > 0),
                new LinearLayout.LayoutParams(0, -2, 1f));
        statBox.addView(vRule(), new LinearLayout.LayoutParams(dp(1), dp(44)));
        statBox.addView(statCell("游戏", two(games), false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        statBox.addView(vRule(), new LinearLayout.LayoutParams(dp(1), dp(44)));
        statBox.addView(statCell("漏签", two(missed), false),
                new LinearLayout.LayoutParams(0, -2, 1f));
    }

    private View statCell(String label, String value, boolean hot) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(0, dp(12), 0, dp(12));

        TextView v = fld(value, 32, hot ? Ef.onSignal : Ef.ink);
        v.setTypeface(Ef.label());
        v.setFontFeatureSettings("tnum");
        v.setIncludeFontPadding(false);
        v.setPadding(dp(6), dp(3), dp(6), dp(3));
        if (hot) v.setBackgroundColor(Ef.signal);
        c.addView(v, new LinearLayout.LayoutParams(-2, -2));

        TextView l = cn(label, 12, Ef.ink2, false);
        l.setPadding(dp(6), 0, 0, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(6);
        c.addView(l, lp);
        return c;
    }

    private void buildList(List<Store.Game> gs, long today) {
        listBox.removeAllViews();
        if (gs.isEmpty()) {
            listBox.addView(emptyState(), new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        for (int i = 0; i < gs.size(); i++) {
            listBox.addView(row(gs.get(i), i, today));
            if (i < gs.size() - 1) listBox.addView(rule(), new LinearLayout.LayoutParams(-1, dp(1)));
        }
    }

    private View emptyState() {
        LinearLayout frame = new LinearLayout(this);
        frame.setGravity(Gravity.CENTER);
        frame.setPadding(dp(18), dp(26), dp(18), dp(26));
        frame.setBackground(new Ef.Hatch(Ef.paper, withAlpha(Ef.ink, 0.14f), dp(9.2f), dp(1.2f)));
        frame.addView(emptyBox);
        return frame;
    }

    private View row(final Store.Game g, final int index, long today) {
        final boolean cardDone = g.isDone(today);
        final boolean taskDone = g.isTaskDone(today);
        long left = g.left(today);
        boolean current = (g.hasCard && !cardDone) || (g.hasTask && !taskDone);

        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(0, dp(13), 0, dp(13));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);



        final Grip grip = new Grip(this);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(18), dp(30));
        glp.gravity = Gravity.CENTER_VERTICAL;
        glp.rightMargin = dp(8);
        head.addView(grip, glp);

        TextView tag = lab("No." + two(index + 1), 12, current ? Ef.onSignal : Ef.tagFg);
        tag.setLetterSpacing(0.08f);
        tag.setFontFeatureSettings("tnum");
        tag.setBackground(new Ef.Cut(current ? Ef.signal : Ef.tagBg, 0, dp(7), Ef.BR, 0));
        tag.setPadding(dp(7), dp(3), dp(10), dp(3));
        head.addView(tag);

        grip.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        dragFrom = index;
                        dragTo = index;
                        dragStartY = e.getRawY();
                        r.setElevation(dp(8));
                        r.setAlpha(0.94f);
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dy = e.getRawY() - dragStartY;
                        r.setTranslationY(dy);
                        int pitch = Math.max(dp(1), r.getHeight() + dp(1));
                        int to = dragFrom + Math.round(dy / pitch);
                        int n = store.games().size();
                        dragTo = Math.max(0, Math.min(n - 1, to));
                        return true;
                    }
                    default: {
                        v.getParent().requestDisallowInterceptTouchEvent(false);
                        r.setTranslationY(0);
                        r.setElevation(0);
                        r.setAlpha(1f);
                        final int from = dragFrom;
                        final int to = dragTo;
                        dragFrom = -1;
                        dragTo = -1;
                        // 不能在触摸派发里直接重建列表，挪到下一个消息再动
                        listBox.post(new Runnable() {
                            public void run() {
                                if (from >= 0 && to >= 0 && to != from) moveItem(from, to);
                                else refresh();
                            }
                        });
                        return true;
                    }
                }
            }
        });
        head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView meta = fld(metaText(g, left), 13, metaColor(g, left));
        meta.setLetterSpacing(0.02f);
        head.addView(meta);

        if (g.pkg != null && g.pkg.length() > 0) {
            TextView enter = lab("进入", 12, Ef.ink);
            enter.setGravity(Gravity.CENTER);
            enter.setBackground(pressable(Ef.chip, 7));
            enter.setPadding(dp(12), 0, dp(12), 0);
            enter.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    openGame(g.pkg);
                }
            });
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-2, dp(44));
            elp.leftMargin = dp(10);
            head.addView(enter, elp);
        }

        r.addView(head, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = dp(7);

        TextView name = cn(g.name, 17, Ef.ink, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        nameRow.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));

        if (g.hasCard) {
            nameRow.addView(chip(cardDone ? "已领" : "月卡", cardDone, new View.OnClickListener() {
                public void onClick(View v) {
                    toggleCard(index);
                }
            }));
        }
        if (g.hasTask) {
            nameRow.addView(chip(taskDone ? "已做" : "任务", taskDone, new View.OnClickListener() {
                public void onClick(View v) {
                    toggleTask(index);
                }
            }));
        }
        r.addView(nameRow, nlp);

        String detail = detailText(g, today);
        if (detail.length() > 0) {
            TextView d = fld(detail, 13, Ef.ink2);
            d.setLetterSpacing(0.02f);
            d.setFontFeatureSettings("tnum");
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
            dlp.topMargin = dp(4);
            r.addView(d, dlp);
        }

        View.OnLongClickListener lp = new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                menu(index);
                return true;
            }
        };
        r.setOnLongClickListener(lp);
        name.setOnLongClickListener(lp);
        return r;
    }

    private String metaText(Store.Game g, long left) {
        if (!g.hasCard) return "每日任务";
        if (left > 0) return "剩 " + left + " 天";
        return "月卡到期";
    }

    private int metaColor(Store.Game g, long left) {
        if (g.hasCard && left <= 3) return Ef.ink;
        return Ef.ink2;
    }

    private String detailText(Store.Game g, long today) {
        StringBuilder sb = new StringBuilder();
        if (g.hasCard) {
            sb.append("连续 ").append(g.streak(today)).append(" 天");
            int m = g.missed(today);
            if (m > 0) sb.append(" │ 漏 ").append(m);
        }
        if (g.hasTask) {
            if (sb.length() > 0) sb.append(" │ ");
            sb.append("任务连续 ").append(g.taskStreak(today)).append(" 天");
            int m = g.taskMissed(today);
            if (m > 0) sb.append(" │ 漏 ").append(m);
        }
        if (g.reward != null && g.reward.length() > 0) {
            if (sb.length() > 0) sb.append(" │ ");
            sb.append(g.reward);
        }
        return sb.toString();
    }

    // ---------- 本月格子 ----------

    private void buildCalendar(List<Store.Game> gs, long today) {
        calLegend.removeAllViews();
        if (calGame >= gs.size()) calGame = -1;
        if (calGame >= 0 && !supportsKind(gs.get(calGame), calKind)) calGame = -1;
        buildSelect(gs);

        Store.Game only = calGame >= 0 ? gs.get(calGame) : null;

        Calendar now = Calendar.getInstance();
        now.add(Calendar.MONTH, monthOffset);
        int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH);
        int daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH);

        final int minOffset = minMonthOffset(gs);
        if (monthOffset < minOffset) monthOffset = minOffset;
        if (yearView != null) yearView.setText("// " + year + " / RECORDS");
        if (monthView != null) monthView.setText(year + "." + two(month + 1));
        styleMonthButton(prevMonth, monthOffset > minOffset);
        styleMonthButton(nextMonth, monthOffset < 0);
        prevMonth.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { shiftMonth(-1); }
        });
        nextMonth.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { shiftMonth(1); }
        });

        Calendar first = Calendar.getInstance();
        first.set(year, month, 1, 12, 0, 0);
        final long firstEpoch = Calc.epochDay(first.getTimeInMillis());
        int offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7;

        int[] kinds = new int[daysInMonth + 1];
        int fullDays = 0, partialDays = 0, missDays = 0;
        int todayIndex = -1;
        final int viewKind = calKind;
        int eligible = 0;
        for (int i = 0; i < gs.size(); i++) {
            if (supportsKind(gs.get(i), viewKind)) eligible++;
        }
        for (int d = 1; d <= daysInMonth; d++) {
            long day = firstEpoch + d - 1;
            int[] st = only != null ? dayStateFor(only, day, today, viewKind)
                    : dayState(gs, day, today, viewKind);
            if (day > today || st[0] == 0) {
                kinds[d] = MonthGrid.NONE;
            } else if (st[1] == st[0]) {
                kinds[d] = MonthGrid.FULL;
                fullDays++;
            } else if (st[1] > 0) {
                kinds[d] = MonthGrid.PARTIAL;
                partialDays++;
            } else {
                kinds[d] = MonthGrid.MISS;
                missDays++;
            }
            if (day == today) todayIndex = d;
        }

        final List<Store.Game> snapshot = gs;
        int todayDayNum = (today >= firstEpoch && today < firstEpoch + daysInMonth)
                ? (int) (today - firstEpoch) + 1 : 0;
        int maxDay = monthOffset == 0 ? todayDayNum : daysInMonth;
        grid.setMonth(daysInMonth, offset, todayIndex, maxDay, kinds);
        grid.setOnDayClick(new MonthGrid.OnDayClick() {
            public void onDayClick(int dayNum) {
                showDay(firstEpoch + dayNum - 1, snapshot, viewKind);
            }
        });

        legendItem("做完了", Ef.ink);
        legendItem("漏了一部分", mix(Ef.ink, Ef.paper, 0.45f));
        legendItem("全漏", Ef.paper);
        legendItem("今天", Ef.signal);

        String who = "";
        if (viewKind == KIND_CARD) who += " │ 月卡";
        if (viewKind == KIND_TASK) who += " │ 每日任务";
        if (only != null) who += " │ " + only.name;
        String scope = monthOffset == 0 ? "本月" : year + "." + two(month + 1);
        if (viewKind != KIND_ALL && eligible == 0) {
            calSummary.setText(viewKind == KIND_CARD ? "还没有开月卡的游戏。" : "还没有每日任务的游戏。");
        } else {
            calSummary.setText(scope + " " + daysInMonth + " 天 │ 全勤 " + fullDays
                    + " │ 有漏 " + (partialDays + missDays) + who);
        }
    }

    /** 全部 / 单个游戏 的切换条 */
    private void buildSelect(final List<Store.Game> gs) {
        calSelect.removeAllViews();
        LinearLayout kinds = kindRow(calKind, true);
        calSelect.addView(kinds, new LinearLayout.LayoutParams(-1, -2));
        List<TextView> chips = new ArrayList<TextView>();

        chips.add(selectChip("全部", -1));
        for (int i = 0; i < gs.size(); i++) {
            if (!supportsKind(gs.get(i), calKind)) continue;
            chips.add(selectChip(gs.get(i).name, i));
        }

        int maxW = getResources().getDisplayMetrics().widthPixels - dp(32);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int used = 0;
        for (int i = 0; i < chips.size(); i++) {
            TextView c = chips.get(i);
            c.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
            int w = c.getMeasuredWidth() + dp(8);
            if (used > 0 && used + w > maxW) {
                calSelect.addView(row, new LinearLayout.LayoutParams(-1, -2));
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                used = 0;
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(40));
            if (used > 0) lp.leftMargin = dp(8);
            row.addView(c, lp);
            used += w;
        }
        if (row.getChildCount() > 0) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = calSelect.getChildCount() > 0 ? dp(8) : 0;
            calSelect.addView(row, lp);
        }
    }

    /** 类型切换条：全部 / 月卡 / 每日任务 */
    private LinearLayout kindRow(int selected, final boolean records) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView label = cn("类型", 12, Ef.ink2, false);
        row.addView(label, new LinearLayout.LayoutParams(-2, -2));

        String[] labels = {"全部", "月卡", "每日任务"};
        for (int i = 0; i < labels.length; i++) {
            final int value = i;
            boolean cur = selected == i;
            TextView b = lab(labels[i], 13, cur ? Ef.onSignal : Ef.ink);
            b.setGravity(Gravity.CENTER);
            b.setMinHeight(dp(40));
            b.setPadding(dp(14), 0, dp(14), 0);
            b.setBackground(cur ? pressable(Ef.signal, 7) : pressable(Ef.chip, 7));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (records) {
                        calKind = value;
                        rebuildRecords();
                    } else {
                        statsKind = value;
                        rebuildStats();
                    }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(40));
            lp.leftMargin = dp(8);
            row.addView(b, lp);
        }
        return row;
    }

    private TextView selectChip(String text, final int idx) {
        boolean cur = idx == calGame;
        TextView b = lab(text, 13, cur ? Ef.onSignal : Ef.ink);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(40));
        b.setPadding(dp(14), 0, dp(14), 0);
        b.setBackground(cur ? pressable(Ef.signal, 7) : pressable(Ef.chip, 7));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                calGame = idx;
                rebuildRecords();
            }
        });
        return b;
    }

    /** 返回 {应做, 已做}，全部游戏 */
    private int[] dayState(List<Store.Game> gs, long day, long today, int kind) {
        if (day > today) return new int[]{0, 0};
        int should = 0, done = 0;
        for (int i = 0; i < gs.size(); i++) {
            int[] one = dayStateFor(gs.get(i), day, today, kind);
            should += one[0];
            done += one[1];
        }
        return new int[]{should, done};
    }

    /** 返回 {应做, 已做}，单个游戏 */
    private int[] dayStateFor(Store.Game g, long day, long today, int kind) {
        if (day > today || day < g.startDay) return new int[]{0, 0};
        int should = 0, done = 0;
        if ((kind == KIND_ALL || kind == KIND_CARD) && g.hasCard && day <= g.expiryDay) {
            should++;
            if (g.isDone(day)) done++;
        }
        if ((kind == KIND_ALL || kind == KIND_TASK) && g.hasTask) {
            should++;
            if (g.isTaskDone(day)) done++;
        }
        return new int[]{should, done};
    }

    /** 点某天：可以补记或取消 */
    private void showDay(final long day, List<Store.Game> gs, int kind) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(10), dp(20), dp(2));

        int rows = 0;
        for (int i = 0; i < gs.size(); i++) {
            Store.Game g = gs.get(i);
            if (calGame >= 0 && i != calGame) continue;
            if (!supportsKind(g, kind)) continue;
            if (day < g.startDay) continue;
            boolean cardDue = (kind == KIND_ALL || kind == KIND_CARD)
                    && g.hasCard && day <= g.expiryDay;
            boolean taskDue = (kind == KIND_ALL || kind == KIND_TASK) && g.hasTask;
            if (!cardDue && !taskDue) continue;

            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(0, dp(8), 0, dp(8));

            TextView name = cn(g.name, 15, Ef.ink, true);
            line.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));

            if (cardDue) line.addView(dayChip(i, day, true, g.isDone(day)));
            if (taskDue) line.addView(dayChip(i, day, false, g.isTaskDone(day)));

            box.addView(line, new LinearLayout.LayoutParams(-1, -2));
            rows++;
        }

        if (rows == 0) {
            String emptyText;
            if (kind == KIND_CARD) {
                emptyText = "这天没有要领的月卡。";
            } else if (kind == KIND_TASK) {
                emptyText = "这天没有要做的任务。";
            } else {
                emptyText = "这天没有需要打卡的游戏。";
            }
            TextView empty = cn(emptyText, 14, Ef.ink2, false);
            empty.setPadding(0, dp(8), 0, dp(8));
            box.addView(empty);
        }

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("// " + dayLabel(day))
                .setView(box)
                .setPositiveButton("好", null)
                .create();
        d.show();
        styleDialog(d);
    }

    private TextView dayChip(final int index, final long day, final boolean card, boolean done) {
        final TextView b = lab(card ? "月卡" : "任务", 12, done ? Ef.paper : Ef.ink);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), 0, dp(12), 0);
        b.setBackground(chipBg(done));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                List<Store.Game> list = store.games();
                if (index < 0 || index >= list.size()) return;
                Store.Game g = list.get(index);
                if (card) g.toggle(day);
                else g.toggleTask(day);
                store.save(list);
                boolean now = card ? g.isDone(day) : g.isTaskDone(day);
                b.setTextColor(now ? Ef.paper : Ef.ink);
                b.setBackground(chipBg(now));
                buildCalendar(store.games(), Store.today());
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(40));
        lp.leftMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private android.graphics.drawable.Drawable chipBg(boolean done) {
        return done ? new Ef.Cut(Ef.ink, 0, dp(7), Ef.BR, 0)
                : new Ef.Cut(0x00000000, Ef.ink, dp(7), Ef.BR, dp(1));
    }


    private void legendItem(String label, int color) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);

        View sw = new View(this);
        if (color == Ef.paper) {
            sw.setBackground(new Ef.Cut(Ef.paper, Ef.rule, 0, Ef.NONE, dp(1)));
        } else {
            sw.setBackgroundColor(color);
        }
        item.addView(sw, new LinearLayout.LayoutParams(dp(9), dp(9)));

        TextView t = cn(label, 11, Ef.ink2, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(5);
        item.addView(t, lp);

        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, -2, 1f);
        calLegend.addView(item, ilp);
    }

    // ---------- 操作 ----------

    private void toggleCard(int index) {
        List<Store.Game> gs = store.games();
        if (index < 0 || index >= gs.size()) return;
        Store.Game g = gs.get(index);
        long t = Store.today();
        g.toggle(t);
        store.save(gs);
        refresh();
        Toast.makeText(this, g.name + (g.isDone(t) ? " · 月卡已领" : " · 取消月卡"), Toast.LENGTH_SHORT).show();
    }

    private void toggleTask(int index) {
        List<Store.Game> gs = store.games();
        if (index < 0 || index >= gs.size()) return;
        Store.Game g = gs.get(index);
        long t = Store.today();
        g.toggleTask(t);
        store.save(gs);
        refresh();
        Toast.makeText(this, g.name + (g.isTaskDone(t) ? " · 任务已完成" : " · 取消任务"), Toast.LENGTH_SHORT).show();
    }

    private void moveItem(int from, int to) {
        List<Store.Game> list = store.games();
        if (from < 0 || from >= list.size() || to < 0 || to >= list.size()) return;
        Store.Game g = list.remove(from);
        list.add(to, g);
        store.save(list);
        refresh();
        Toast.makeText(this, "顺序已保存", Toast.LENGTH_SHORT).show();
    }

    private void openGame(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) {
            Toast.makeText(this, "找不到这个应用，可能被卸载了", Toast.LENGTH_SHORT).show();
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "打不开：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void menu(final int index) {
        final String[] items = {"打开游戏", "续 30 天", "编辑", "删除"};
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("No." + two(index + 1))
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dlg, int w) {
                        if (w == 0) {
                            List<Store.Game> gs = store.games();
                            if (index < gs.size() && gs.get(index).pkg != null && gs.get(index).pkg.length() > 0) {
                                openGame(gs.get(index).pkg);
                            } else {
                                Toast.makeText(MainActivity.this, "还没绑定游戏，编辑里可以选", Toast.LENGTH_SHORT).show();
                            }
                        } else if (w == 1) {
                            renew(index);
                        } else if (w == 2) {
                            editDialog(index);
                        } else {
                            confirmDelete(index);
                        }
                    }
                })
                .create();
        d.show();
        styleDialog(d);
    }

    private void renew(int index) {
        List<Store.Game> gs = store.games();
        if (index < 0 || index >= gs.size()) return;
        Store.Game g = gs.get(index);
        long today = Store.today();
        if (g.expiryDay < today) g.startDay = today;
        g.boughtDay = today;
        g.days = 30;
        g.expiryDay = today + 29;
        g.hasCard = true;
        store.save(gs);
        refresh();
        Toast.makeText(this, g.name + " 已续 30 天", Toast.LENGTH_SHORT).show();
    }

    private void confirmDelete(final int index) {
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("// 删除")
                .setMessage("删掉这条记录？打卡历史也会一起没。")
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dlg, int w) {
                        List<Store.Game> gs = store.games();
                        if (index >= 0 && index < gs.size()) {
                            gs.remove(index);
                            store.save(gs);
                            refresh();
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .create();
        d.show();
        styleDialog(d);
        if (d.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
            d.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Ef.danger);
        }
    }

    private void pickTime() {
        final WheelPicker hw = new WheelPicker(this, 0, 23, store.hour());
        final WheelPicker mw = new WheelPicker(this, 0, 59, store.minute());

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(16), dp(4), dp(16), 0);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.HORIZONTAL);
        left.setGravity(Gravity.CENTER_VERTICAL);
        left.addView(hw, new LinearLayout.LayoutParams(0, -2, 1f));
        left.addView(unit("时"), new LinearLayout.LayoutParams(-2, -2));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.HORIZONTAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        right.addView(mw, new LinearLayout.LayoutParams(0, -2, 1f));
        right.addView(unit("分"), new LinearLayout.LayoutParams(-2, -2));

        box.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, -2, 1f);
        rlp.leftMargin = dp(6);
        box.addView(right, rlp);

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("// 提醒时间")
                .setView(box)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dlg, int w) {
                        store.setRemind(hw.getValue(), mw.getValue());
                        Alarms.schedule(MainActivity.this);
                        refresh();
                    }
                })
                .setNegativeButton("取消", null)
                .create();
        d.show();
        styleDialog(d);
    }

    private TextView unit(String s) {
        TextView t = cn(s, 15, Ef.ink2, false);
        t.setPadding(dp(4), dp(6), dp(4), 0);
        return t;
    }

    private void editDialog(final int index) {
        List<Store.Game> gs = store.games();
        final Store.Game editing = (index >= 0 && index < gs.size()) ? gs.get(index) : null;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(10), dp(20), 0);

        box.addView(cn("游戏名", 13, Ef.ink2, false));
        final EditText nameEt = field(editing != null ? editing.name : "", "例如 碧蓝航线", false);
        box.addView(nameEt);

        LinearLayout cbRow = new LinearLayout(this);
        cbRow.setOrientation(LinearLayout.HORIZONTAL);
        cbRow.setPadding(0, dp(10), 0, 0);
        final CheckBox cbCard = new CheckBox(this);
        cbCard.setText("有月卡");
        cbCard.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cbCard.setChecked(editing == null || editing.hasCard);
        final CheckBox cbTask = new CheckBox(this);
        cbTask.setText("有每日任务");
        cbTask.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cbTask.setChecked(editing != null && editing.hasTask);
        cbRow.addView(cbCard, new LinearLayout.LayoutParams(0, -2, 1f));
        cbRow.addView(cbTask, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(cbRow);

        long today = Store.today();
        final long[] bought = {editing != null ? editing.boughtDay : today};
        if (bought[0] <= 0) bought[0] = editing != null ? editing.expiryDay - editing.days + 1 : today;

        box.addView(cn("买卡日", 13, Ef.ink2, false));
        final TextView boughtView = cn(dayLabel(bought[0]), 15, Ef.ink, false);
        boughtView.setBackground(new Ef.Cut(Ef.panel, Ef.rule, 0, Ef.NONE, dp(1)));
        boughtView.setPadding(dp(10), dp(10), dp(10), dp(10));
        boughtView.setMinHeight(dp(48));
        LinearLayout.LayoutParams bvlp = new LinearLayout.LayoutParams(-1, -2);
        bvlp.topMargin = dp(4);
        bvlp.bottomMargin = dp(8);
        box.addView(boughtView, bvlp);
        boughtView.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Calendar c = dayCalendar(bought[0]);
                new DatePickerDialog(MainActivity.this, new DatePickerDialog.OnDateSetListener() {
                    public void onDateSet(DatePicker dp, int y, int m, int d) {
                        bought[0] = epochDayOf(y, m, d);
                        boughtView.setText(dayLabel(bought[0]));
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        box.addView(cn("买了多少天", 13, Ef.ink2, false));
        final EditText daysEt = field(String.valueOf(editing != null ? Math.max(1, editing.days) : 30), "30", true);
        box.addView(daysEt);

        box.addView(cn("每天奖励", 13, Ef.ink2, false));
        final EditText rewardEt = field(editing != null ? editing.reward : "", "可留空", false);
        box.addView(rewardEt);

        final String[] picked = {editing != null && editing.pkg != null ? editing.pkg : ""};
        final TextView pkgView = cn(picked[0].length() == 0
                ? "绑定应用：未选择" : "绑定应用：" + appLabel(picked[0]), 14, Ef.ink, false);
        pkgView.setBackground(new Ef.Cut(Ef.chip, 0, dp(8), Ef.BR, 0));
        pkgView.setPadding(dp(12), dp(12), dp(12), dp(12));
        pkgView.setMinHeight(dp(48));
        pkgView.setGravity(Gravity.CENTER_VERTICAL);
        pkgView.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseApp(picked, pkgView, nameEt);
            }
        });
        box.addView(pkgView);

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle(editing == null ? "// 添加游戏" : "// 编辑游戏")
                .setView(box)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dlg, int w) {
                        saveGame(index, nameEt, daysEt, rewardEt, picked, cbCard, cbTask, bought[0]);
                    }
                })
                .setNegativeButton("取消", null)
                .create();
        d.show();
        styleDialog(d);
    }

    private void saveGame(int index, EditText nameEt, EditText daysEt, EditText rewardEt,
                          String[] picked, CheckBox cbCard, CheckBox cbTask, long boughtDay) {
        String name = nameEt.getText().toString().trim();
        if (name.length() == 0) {
            Toast.makeText(this, "先起个名字", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!cbCard.isChecked() && !cbTask.isChecked()) {
            Toast.makeText(this, "至少勾一个月卡或每日任务", Toast.LENGTH_SHORT).show();
            return;
        }
        int days = 30;
        try {
            String s = daysEt.getText().toString().trim();
            if (s.length() > 0) days = Integer.parseInt(s);
        } catch (Exception e) {
            days = 30;
        }
        if (days < 1) days = 1;

        List<Store.Game> gs = store.games();
        Store.Game g;
        boolean isNew = !(index >= 0 && index < gs.size());
        if (!isNew) {
            g = gs.get(index);
        } else {
            g = new Store.Game();
            g.startDay = boughtDay;
            gs.add(g);
        }
        g.name = name;
        g.reward = rewardEt.getText().toString().trim();
        g.pkg = picked[0] == null ? "" : picked[0];
        g.hasCard = cbCard.isChecked();
        g.hasTask = cbTask.isChecked();
        g.boughtDay = boughtDay;
        g.days = days;
        g.expiryDay = boughtDay + days - 1;
        if (isNew) g.startDay = boughtDay;
        store.save(gs);
        refresh();
        Alarms.schedule(this);
    }

    private void importDialog() {
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = getPackageManager().queryIntentActivities(main, 0);
        if (ris == null || ris.isEmpty()) {
            Toast.makeText(this, "读不到应用列表", Toast.LENGTH_SHORT).show();
            return;
        }
        Set<String> have = new HashSet<String>();
        List<Store.Game> gs = store.games();
        for (int i = 0; i < gs.size(); i++) {
            if (gs.get(i).pkg != null) have.add(gs.get(i).pkg);
        }
        final List<ResolveInfo> items = new ArrayList<ResolveInfo>();
        for (int i = 0; i < ris.size(); i++) {
            String p = ris.get(i).activityInfo.packageName;
            if (p == null || p.equals(getPackageName()) || have.contains(p)) continue;
            items.add(ris.get(i));
        }
        if (items.isEmpty()) {
            Toast.makeText(this, "已安装的应用都加过了", Toast.LENGTH_SHORT).show();
            return;
        }
        Collections.sort(items, new Comparator<ResolveInfo>() {
            public int compare(ResolveInfo a, ResolveInfo b) {
                return labelOf(a).compareTo(labelOf(b));
            }
        });
        final String[] labels = new String[items.size()];
        final boolean[] checked = new boolean[items.size()];
        for (int i = 0; i < items.size(); i++) labels[i] = labelOf(items.get(i));

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("// 从已安装应用导入")
                .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    public void onClick(DialogInterface dlg, int which, boolean isChecked) {
                        checked[which] = isChecked;
                    }
                })
                .setPositiveButton("导入", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dlg, int w) {
                        List<Store.Game> list = store.games();
                        long today = Store.today();
                        int n = 0;
                        for (int i = 0; i < items.size(); i++) {
                            if (!checked[i]) continue;
                            Store.Game g = new Store.Game();
                            g.name = labels[i];
                            g.pkg = items.get(i).activityInfo.packageName;
                            g.hasCard = true;
                            g.hasTask = false;
                            g.boughtDay = today;
                            g.days = 30;
                            g.expiryDay = today + 29;
                            g.startDay = today;
                            list.add(g);
                            n++;
                        }
                        if (n > 0) {
                            store.save(list);
                            refresh();
                            Toast.makeText(MainActivity.this, "导入了 " + n + " 个游戏", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .create();
        d.show();
        styleDialog(d);
    }

    private void chooseApp(final String[] picked, final TextView pkgView, final EditText nameEt) {
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = getPackageManager().queryIntentActivities(main, 0);
        if (ris == null || ris.isEmpty()) {
            Toast.makeText(this, "读不到应用列表", Toast.LENGTH_SHORT).show();
            return;
        }
        final List<ResolveInfo> items = new ArrayList<ResolveInfo>();
        for (int i = 0; i < ris.size(); i++) {
            String p = ris.get(i).activityInfo.packageName;
            if (p != null && !p.equals(getPackageName())) items.add(ris.get(i));
        }
        Collections.sort(items, new Comparator<ResolveInfo>() {
            public int compare(ResolveInfo a, ResolveInfo b) {
                return labelOf(a).compareTo(labelOf(b));
            }
        });
        final String[] labels = new String[items.size()];
        for (int i = 0; i < items.size(); i++) labels[i] = labelOf(items.get(i));

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("// 选择应用")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dlg, int w) {
                        picked[0] = items.get(w).activityInfo.packageName;
                        pkgView.setText("绑定应用：" + labels[w]);
                        if (nameEt.getText().toString().trim().length() == 0) {
                            nameEt.setText(labels[w]);
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .create();
        d.show();
        styleDialog(d);
    }

    private void styleDialog(AlertDialog d) {
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(new Ef.Board(dp(26), dp(5)));
        }
        if (d.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
            d.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Ef.ink2);
        }
    }

    private String labelOf(ResolveInfo ri) {
        try {
            CharSequence c = ri.loadLabel(getPackageManager());
            if (c != null) return c.toString();
        } catch (Exception e) {
            // 忽略
        }
        return ri.activityInfo.packageName;
    }

    private String appLabel(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    // ---------- 小工具 ----------

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private static int withAlpha(int color, float a) {
        return (color & 0x00FFFFFF) | (((int) (255 * a)) << 24);
    }

    private static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t), g = (int) (ag + (bg - ag) * t), bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private android.graphics.drawable.Drawable pressable(int fill, float cutDp) {
        android.graphics.drawable.StateListDrawable s = new android.graphics.drawable.StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},
                new Ef.Cut(mix(fill, Ef.ink, 0.16f), 0, dp(cutDp), Ef.BR, 0));
        s.addState(new int[]{}, new Ef.Cut(fill, 0, dp(cutDp), Ef.BR, 0));
        return s;
    }

    private LinearLayout.LayoutParams vMargin(int top, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = top;
        lp.bottomMargin = bottom;
        return lp;
    }

    private TextView base(String s, float sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    private TextView lab(String s, float sp, int color) {
        TextView t = base(s, sp, color);
        t.setTypeface(Ef.label());
        return t;
    }

    private TextView fld(String s, float sp, int color) {
        TextView t = base(s, sp, color);
        t.setTypeface(Ef.field());
        t.setFontFeatureSettings("tnum");
        return t;
    }

    private TextView cn(String s, float sp, int color, boolean bold) {
        TextView t = base(s, sp, color);
        t.setTypeface(Typeface.create(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    private EditText field(String value, String hint, boolean number) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setHint(hint);
        e.setHintTextColor(Ef.ink2);
        e.setTextColor(Ef.ink);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
        else e.setInputType(InputType.TYPE_CLASS_TEXT);
        e.setBackground(new Ef.Cut(Ef.panel, Ef.rule, 0, Ef.NONE, dp(1)));
        e.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(8);
        e.setLayoutParams(lp);
        return e;
    }

    private TextView chip(String text, boolean done, View.OnClickListener l) {
        TextView b = lab(text, 13, done ? Ef.ink2 : Ef.onSignal);
        b.setGravity(Gravity.CENTER);
        b.setLetterSpacing(0.04f);
        b.setMinHeight(dp(48));
        b.setBackground(pressable(done ? Ef.chip : Ef.signal, 8));
        b.setPadding(dp(14), 0, dp(14), 0);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private TextView smallButton(String text, View.OnClickListener l) {
        TextView b = cn(text, 14, Ef.ink, false);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setBackground(pressable(Ef.chip, 8));
        b.setOnClickListener(l);
        return b;
    }

    private View triStrip() {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.HORIZONTAL);
        int[] cs = {Ef.TRI_A, Ef.signal, Ef.TRI_C};
        for (int c : cs) {
            View v = new View(this);
            v.setBackgroundColor(c);
            t.addView(v, new LinearLayout.LayoutParams(0, -1, 1f));
        }
        return t;
    }

    private View rule() {
        View v = new View(this);
        v.setBackgroundColor(Ef.rule);
        return v;
    }

    private View vRule() {
        View v = new View(this);
        v.setBackgroundColor(Ef.rule);
        return v;
    }

    private long epochDayOf(int year, int month, int day) {
        Calendar c = Calendar.getInstance();
        c.set(year, month, day, 12, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        return Calc.epochDay(c.getTimeInMillis());
    }

    private Calendar dayCalendar(long epochDay) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(epochDay * 86400000L + 43200000L);
        return c;
    }

    private String dayLabel(long epochDay) {
        Calendar c = dayCalendar(epochDay);
        return c.get(Calendar.YEAR) + "." + two(c.get(Calendar.MONTH) + 1) + "."
                + two(c.get(Calendar.DAY_OF_MONTH));
    }

    private String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    private String dateText() {
        Calendar c = Calendar.getInstance();
        String[] w = {"SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"};
        return c.get(Calendar.YEAR) + "." + two(c.get(Calendar.MONTH) + 1) + "."
                + two(c.get(Calendar.DAY_OF_MONTH)) + " " + w[c.get(Calendar.DAY_OF_WEEK) - 1];
    }
}
