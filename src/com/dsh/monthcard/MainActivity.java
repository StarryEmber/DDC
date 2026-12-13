package com.dsh.monthcard;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.CheckBox;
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

    private static final int BG = 0xFF0F1115;
    private static final int CARD = 0xFF1A1D25;
    private static final int TEXT = 0xFFF2F5FA;
    private static final int SUB = 0xFF8A93A6;
    private static final int ACCENT = 0xFF4C8DFF;
    private static final int GOOD = 0xFF2FBF8F;
    private static final int BAD = 0xFFE0616F;
    private static final int[] PALETTE = {
            0xFF4C8DFF, 0xFF2FBF8F, 0xFFFF9F43, 0xFFE0616F, 0xFF9B7BFF, 0xFF35C3D6
    };

    private Store store;
    private LinearLayout listBox;
    private TextView summaryView;
    private TextView remindView;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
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
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(26), dp(18), dp(30));
        sv.addView(root, new ViewGroup.LayoutParams(-1, -2));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(label("月卡签到", 25, TEXT, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        top.addView(label(dateText(), 12, SUB, false));
        root.addView(top);

        summaryView = label("", 15, SUB, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(9);
        sp.bottomMargin = dp(18);
        root.addView(summaryView, sp);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox, new LinearLayout.LayoutParams(-1, -2));

        TextView add = label("＋  添加游戏", 16, 0xFFFFFFFF, true);
        add.setGravity(Gravity.CENTER);
        add.setPadding(0, dp(15), 0, dp(15));
        add.setBackground(round(ACCENT, 14));
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                editDialog(-1);
            }
        });
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
        alp.topMargin = dp(6);
        root.addView(add, alp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        remindView = label("", 13, SUB, false);
        remindView.setGravity(Gravity.CENTER);
        remindView.setPadding(0, dp(12), 0, dp(12));
        remindView.setBackground(stroke(0xFF2B303A, 12));
        remindView.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pickTime();
            }
        });
        LinearLayout.LayoutParams r1 = new LinearLayout.LayoutParams(0, -2, 1f);
        row.addView(remindView, r1);

        TextView test = label("试一下通知", 13, SUB, false);
        test.setGravity(Gravity.CENTER);
        test.setPadding(0, dp(12), 0, dp(12));
        test.setBackground(stroke(0xFF2B303A, 12));
        test.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Alarms.test(MainActivity.this);
                Toast.makeText(MainActivity.this, "2 秒后会弹一条通知", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams r2 = new LinearLayout.LayoutParams(0, -2, 1f);
        r2.leftMargin = dp(10);
        row.addView(test, r2);

        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = dp(14);
        root.addView(row, rlp);

        TextView hint = label("点圆形按钮打卡 · 长按卡片可编辑或删除", 11, 0xFF5E6675, false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.topMargin = dp(22);
        root.addView(hint, hlp);

        return sv;
    }

    private void refresh() {
        List<Store.Game> gs = store.games();
        long today = Store.today();
        listBox.removeAllViews();
        int undone = 0;
        for (int i = 0; i < gs.size(); i++) {
            Store.Game g = gs.get(i);
            if (g.hasCard && !g.isDone(today)) undone++;
            if (g.hasTask && !g.isTaskDone(today)) undone++;
        }
        for (int i = 0; i < gs.size(); i++) {
            listBox.addView(card(gs.get(i), i, today));
        }
        if (gs.isEmpty()) {
            summaryView.setText("还没有游戏，点下面加一个");
            summaryView.setTextColor(SUB);
        } else if (undone == 0) {
            summaryView.setText("今天全部做完了");
            summaryView.setTextColor(GOOD);
        } else {
            summaryView.setText("今天还差 " + undone + " 项 · 共 " + gs.size() + " 个游戏");
            summaryView.setTextColor(SUB);
        }
        remindView.setText("每日提醒  " + two(store.hour()) + ":" + two(store.minute()));
    }

    private View card(final Store.Game g, final int index, long today) {
        final boolean cardDone = g.isDone(today);
        final boolean taskDone = g.isTaskDone(today);
        long left = g.left(today);

        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setBackground(round(CARD, 16));
        c.setPadding(dp(14), dp(13), dp(12), dp(13));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.bottomMargin = dp(9);
        c.setLayoutParams(clp);

        View dot = new View(this);
        GradientDrawable dd = new GradientDrawable();
        dd.setShape(GradientDrawable.OVAL);
        dd.setColor(g.color);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(9), dp(9));
        dlp.rightMargin = dp(12);
        dlp.gravity = Gravity.TOP;
        dlp.topMargin = dp(6);
        c.addView(dot, dlp);
        dot.setBackground(dd);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);

        TextView nm = label(g.name, 16, TEXT, true);
        nm.setSingleLine(true);
        nm.setEllipsize(TextUtils.TruncateAt.END);
        mid.addView(nm);

        StringBuilder sb = new StringBuilder();
        if (g.hasCard) {
            if (left > 0) sb.append("剩 ").append(left).append(" 天");
            else sb.append("月卡到期");
            sb.append(" · 连续 ").append(g.streak(today)).append(" 天");
        }
        if (g.hasTask) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append("任务 ").append(g.taskStreak(today)).append(" 天");
        }
        int ms = (g.hasCard ? g.missed(today) : 0) + (g.hasTask ? g.taskMissed(today) : 0);
        if (ms > 0) sb.append(" · 漏 ").append(ms);
        if (g.reward != null && g.reward.length() > 0) sb.append(" · ").append(g.reward);

        int subColor = SUB;
        if (g.hasCard && left <= 0) subColor = BAD;
        else if (g.hasCard && left <= 3) subColor = 0xFFFF9F43;
        TextView sub = label(sb.toString(), 12, subColor, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(3);
        mid.addView(sub, slp);
        mid.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                List<Store.Game> gs = store.games();
                if (index < gs.size() && gs.get(index).pkg != null && gs.get(index).pkg.length() > 0) {
                    openGame(gs.get(index).pkg);
                }
            }
        });
        c.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(Gravity.CENTER_VERTICAL);
        if (g.hasCard) {
            btns.addView(pill(cardDone ? "已领" : "月卡", cardDone, new View.OnClickListener() {
                public void onClick(View v) {
                    toggleCard(index);
                }
            }));
        }
        if (g.hasTask) {
            btns.addView(pill(taskDone ? "已做" : "任务", taskDone, new View.OnClickListener() {
                public void onClick(View v) {
                    toggleTask(index);
                }
            }));
        }
        c.addView(btns, new LinearLayout.LayoutParams(-2, -2));

        View.OnLongClickListener longPress = new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                menu(index);
                return true;
            }
        };
        // 文字区自己吃掉了长按，必须单独挂一遍，否则按在名字上没反应
        mid.setOnLongClickListener(longPress);
        c.setOnLongClickListener(longPress);
        return c;
    }

    private TextView pill(String text, boolean done, View.OnClickListener l) {
        TextView b = label(text, 12, done ? 0xFF06201A : ACCENT, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(10), dp(8), dp(10), dp(8));
        b.setBackground(done ? round(GOOD, 16) : stroke(ACCENT, 16));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(6);
        b.setLayoutParams(lp);
        return b;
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
        Toast.makeText(this, g.name + (g.isDone(t) ? " · 月卡已领" : " · 取消月卡"),
                Toast.LENGTH_SHORT).show();
    }

    private void toggleTask(int index) {
        List<Store.Game> gs = store.games();
        if (index < 0 || index >= gs.size()) return;
        Store.Game g = gs.get(index);
        long t = Store.today();
        g.toggleTask(t);
        store.save(gs);
        refresh();
        Toast.makeText(this, g.name + (g.isTaskDone(t) ? " · 任务已完成" : " · 取消任务"),
                Toast.LENGTH_SHORT).show();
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
        new AlertDialog.Builder(this)
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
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
                .show();
    }

    private void renew(int index) {
        List<Store.Game> gs = store.games();
        if (index < 0 || index >= gs.size()) return;
        Store.Game g = gs.get(index);
        long today = Store.today();
        if (g.expiryDay < today) g.startDay = today; // 过期了重新起算，漏签统计别背着旧账
        long base = Math.max(g.expiryDay, today - 1);
        g.expiryDay = base + 30;
        g.hasCard = true;
        store.save(gs);
        refresh();
        Toast.makeText(this, g.name + " 已续 30 天", Toast.LENGTH_SHORT).show();
    }

    private void confirmDelete(final int index) {
        new AlertDialog.Builder(this)
                .setMessage("删掉这条记录？签到的历史也会一起没。")
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        List<Store.Game> gs = store.games();
                        if (index >= 0 && index < gs.size()) {
                            gs.remove(index);
                            store.save(gs);
                            refresh();
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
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
        box.setPadding(dp(20), dp(12), dp(20), 0);

        final EditText nameEt = field(editing != null ? editing.name : "", "游戏名，例如 碧蓝航线", false);
        box.addView(nameEt);

        LinearLayout cbRow = new LinearLayout(this);
        cbRow.setOrientation(LinearLayout.HORIZONTAL);
        cbRow.setPadding(0, dp(10), 0, 0);
        final CheckBox cbCard = new CheckBox(this);
        cbCard.setText("有月卡");
        cbCard.setTextColor(TEXT);
        cbCard.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cbCard.setChecked(editing == null || editing.hasCard);
        final CheckBox cbTask = new CheckBox(this);
        cbTask.setText("有每日任务");
        cbTask.setTextColor(TEXT);
        cbTask.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cbTask.setChecked(editing != null && editing.hasTask);
        cbRow.addView(cbCard, new LinearLayout.LayoutParams(0, -2, 1f));
        cbRow.addView(cbTask, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(cbRow);

        String days = editing != null ? String.valueOf(Math.max(1, editing.left(Store.today()))) : "30";
        final EditText daysEt = field(days, "月卡还剩几天", true);
        box.addView(daysEt);

        final EditText rewardEt = field(editing != null ? editing.reward : "",
                "每天奖励，例如 90 原石（可留空）", false);
        box.addView(rewardEt);

        final String[] picked = {editing != null && editing.pkg != null ? editing.pkg : ""};
        final TextView pkgView = label("", 13, ACCENT, false);
        pkgView.setPadding(0, dp(12), 0, dp(6));
        pkgView.setText(picked[0].length() == 0
                ? "绑定应用：未选择（点这里选，可一键打开游戏）"
                : "绑定应用：" + appLabel(picked[0]));
        pkgView.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chooseApp(picked, pkgView, nameEt);
            }
        });
        box.addView(pkgView);

        new AlertDialog.Builder(this)
                .setTitle(editing == null ? "添加游戏" : "编辑游戏")
                .setView(box)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        saveGame(index, nameEt, daysEt, rewardEt, picked, cbCard, cbTask);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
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
            g.color = PALETTE[gs.size() % PALETTE.length];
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

        new AlertDialog.Builder(this)
                .setTitle("选一个应用")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        picked[0] = items.get(w).activityInfo.packageName;
                        pkgView.setText("绑定应用：" + labels[w]);
                        if (nameEt.getText().toString().trim().length() == 0) {
                            nameEt.setText(labels[w]);
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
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

    private TextView label(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private EditText field(String value, String hint, boolean number) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setHint(hint);
        e.setHintTextColor(0xFF6E7686);
        e.setTextColor(TEXT);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(6);
        e.setLayoutParams(lp);
        return e;
    }

    private GradientDrawable round(int color, float r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(r));
        return d;
    }

    private GradientDrawable stroke(int color, float r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0x00000000);
        d.setCornerRadius(dp(r));
        d.setStroke(dp(1), color);
        return d;
    }

    private String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    private String dateText() {
        Calendar c = Calendar.getInstance();
        String[] w = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
        return (c.get(Calendar.MONTH) + 1) + "月" + c.get(Calendar.DAY_OF_MONTH) + "日 "
                + w[c.get(Calendar.DAY_OF_WEEK) - 1];
    }
}
