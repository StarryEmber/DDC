package com.dsh.monthcard;

import android.app.Activity;
import android.app.AlertDialog;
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
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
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
import java.util.List;

public class MainActivity extends Activity {

    private Store store;
    private LinearLayout listBox;
    private LinearLayout statBox;
    private TextView fieldRow;
    private TextView whenView;
    private TextView emptyBox;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        Ef.init(this);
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
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ef.paper);
        sv.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        sv.addView(root, new ViewGroup.LayoutParams(-1, -2));

        // 命令栏：两套主题都是深色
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

        root.addView(bar, new LinearLayout.LayoutParams(-1, dp(40)));
        root.addView(triStrip(), new LinearLayout.LayoutParams(-1, dp(3)));

        // 内容
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(20), dp(16), dp(28));

        TextView eyebrow = lab("// DAILY CHECK", 11, Ef.ink2);
        eyebrow.setLetterSpacing(0.14f);
        eyebrow.setAllCaps(false);
        body.addView(eyebrow);

        TextView title = cn("每日打卡", 30, Ef.ink, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.topMargin = dp(3);
        body.addView(title, tlp);

        fieldRow = fld("", 13, Ef.ink2);
        fieldRow.setLetterSpacing(0.02f);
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

        // 主要操作：触屏上静止就是黄底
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
        alp.topMargin = dp(8);
        body.addView(add, alp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(smallButton("试一下通知", new View.OnClickListener() {
            public void onClick(View v) {
                Alarms.test(MainActivity.this);
                Toast.makeText(MainActivity.this, "2 秒后会弹一条通知", Toast.LENGTH_SHORT).show();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));

        TextView setTime = smallButton("改提醒时间", new View.OnClickListener() {
            public void onClick(View v) {
                pickTime();
            }
        });
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, -2, 1f);
        rp.leftMargin = dp(10);
        row.addView(setTime, rp);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.topMargin = dp(12);
        body.addView(row, rowLp);

        TextView hint = cn("长按一行可以编辑、续期或删除", 12, Ef.ink2, false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.topMargin = dp(20);
        body.addView(hint, hlp);

        root.addView(body, new LinearLayout.LayoutParams(-1, -2));
        return sv;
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

        pendingCount = pending;
        whenView.setText(dateText());
        fieldRow.setText(gs.size() + " 个游戏 │ 待办 " + pending + " 项 │ "
                + two(store.hour()) + ":" + two(store.minute()) + " 提醒");

        buildStats(pending, gs.size(), missed);
        buildList(gs, today);
    }

    private int pendingCount;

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
        // 左右内边距两边都留，垫黄时数字才不会跳位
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

        // 第一行：编号 + 右侧字段
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView tag = lab("No." + two(index + 1), 12, current ? Ef.onSignal : Ef.tagFg);
        tag.setLetterSpacing(0.08f);
        tag.setFontFeatureSettings("tnum");
        tag.setBackground(new Ef.Cut(current ? Ef.signal : Ef.tagBg, 0, dp(7), Ef.BR, 0));
        tag.setPadding(dp(7), dp(3), dp(10), dp(3));
        head.addView(tag);

        head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView meta = fld(metaText(g, left), 13, metaColor(g, left));
        meta.setLetterSpacing(0.02f);
        meta.setFontFeatureSettings("tnum");
        head.addView(meta);

        r.addView(head, new LinearLayout.LayoutParams(-1, -2));

        // 第二行：名称 + 操作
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

        // 第三行：细项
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
        // 红色只留给删除，告警一律用墨色加重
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

    /** 可以按的块：一律切掉右下角 */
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


    /** 按下去压一层墨，对应「机械」的瞬时反馈 */
    private android.graphics.drawable.Drawable pressable(int fill, float cutDp) {
        android.graphics.drawable.StateListDrawable s = new android.graphics.drawable.StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},
                new Ef.Cut(mix(fill, Ef.ink, 0.16f), 0, dp(cutDp), Ef.BR, 0));
        s.addState(new int[]{}, new Ef.Cut(fill, 0, dp(cutDp), Ef.BR, 0));
        return s;
    }

    private static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t), g = (int) (ag + (bg - ag) * t), bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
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
        long base = Math.max(g.expiryDay, today - 1);
        g.expiryDay = base + 30;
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
        new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() {
            public void onTimeSet(TimePicker v, int h, int m) {
                store.setRemind(h, m);
                Alarms.schedule(MainActivity.this);
                refresh();
            }
        }, store.hour(), store.minute(), true).show();
    }

    private void editDialog(final int index) {
        List<Store.Game> gs = store.games();
        final Store.Game editing = (index >= 0 && index < gs.size()) ? gs.get(index) : null;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(10), dp(20), 0);

        TextView hint = cn("游戏名", 13, Ef.ink2, false);
        box.addView(hint);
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

        box.addView(cn("月卡还剩几天", 13, Ef.ink2, false));
        String days = editing != null ? String.valueOf(Math.max(1, editing.left(Store.today()))) : "30";
        final EditText daysEt = field(days, "30", true);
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
                        saveGame(index, nameEt, daysEt, rewardEt, picked, cbCard, cbTask);
                    }
                })
                .setNegativeButton("取消", null)
                .create();
        d.show();
        styleDialog(d);
    }

    private void saveGame(int index, EditText nameEt, EditText daysEt, EditText rewardEt,
                          String[] picked, CheckBox cbCard, CheckBox cbTask) {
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
        if (index >= 0 && index < gs.size()) {
            g = gs.get(index);
        } else {
            g = new Store.Game();
            g.startDay = Store.today();
            gs.add(g);
        }
        g.name = name;
        g.reward = rewardEt.getText().toString().trim();
        g.pkg = picked[0] == null ? "" : picked[0];
        g.hasCard = cbCard.isChecked();
        g.hasTask = cbTask.isChecked();
        g.expiryDay = Store.today() + days - 1;
        store.save(gs);
        refresh();
        Alarms.schedule(this);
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

    private TextView base(String s, float sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** 宽体拉丁：标签、眉标、按钮、字标 */
    private TextView lab(String s, float sp, int color) {
        TextView t = base(s, sp, color);
        t.setTypeface(Ef.label());
        return t;
    }

    /** 宽体等宽数字：编号、日期、计数 */
    private TextView fld(String s, float sp, int color) {
        TextView t = base(s, sp, color);
        t.setTypeface(Ef.field());
        t.setFontFeatureSettings("tnum");
        return t;
    }

    /** 中文黑体 */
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
