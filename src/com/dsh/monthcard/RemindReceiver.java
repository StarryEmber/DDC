package com.dsh.monthcard;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.ArrayList;
import java.util.List;

public class RemindReceiver extends BroadcastReceiver {

    private static final int NID = 1;

    @Override
    public void onReceive(Context context, Intent intent) {
        Context c = context.getApplicationContext();
        try {
            Store store = new Store(c);
            List<Store.Game> gs = store.games();
            long today = Store.today();

            List<String> cardTodo = new ArrayList<String>();  // 月卡还没领
            List<String> taskTodo = new ArrayList<String>();  // 每日任务还没做
            List<String> soon = new ArrayList<String>();      // 快到期

            for (int i = 0; i < gs.size(); i++) {
                Store.Game g = gs.get(i);
                if (g.hasCard) {
                    if (!g.isDone(today)) cardTodo.add(g.name);
                    long left = g.left(today);
                    if (left > 0 && left <= 3) soon.add(g.name + "剩 " + left + " 天");
                }
                if (g.hasTask && !g.isTaskDone(today)) taskTodo.add(g.name);
            }

            int pending = cardTodo.size() + taskTodo.size();
            if (pending > 0 || !soon.isEmpty()) {
                notify(c, cardTodo, taskTodo, soon);
            }
        } catch (Exception e) {
            // 通知失败不影响下次排期
        }
        try {
            Alarms.schedule(c);
        } catch (Exception e) {
            // 忽略
        }
    }

    private void notify(Context c, List<String> cardTodo, List<String> taskTodo, List<String> soon) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        int pending = cardTodo.size() + taskTodo.size();
        StringBuilder body = new StringBuilder();
        if (!cardTodo.isEmpty()) {
            body.append("月卡：").append(join(cardTodo, "、"));
        }
        if (!taskTodo.isEmpty()) {
            if (body.length() > 0) body.append("\n");
            body.append("任务：").append(join(taskTodo, "、"));
        }
        if (!soon.isEmpty()) {
            if (body.length() > 0) body.append("\n");
            body.append(join(soon, "、")).append("，要续吗");
        }
        String text = body.toString();
        String title = pending > 0 ? ("还有 " + pending + " 项没做") : "月卡快到期了";

        Intent open = new Intent(c, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(c, 9, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat);
        b.setContentTitle(title);
        b.setContentText(text);
        b.setStyle(new Notification.BigTextStyle().bigText(text));
        b.setAutoCancel(true);
        b.setDefaults(Notification.DEFAULT_ALL);
        b.setPriority(Notification.PRIORITY_HIGH);
        b.setColor(0xFF4C8DFF);
        b.setContentIntent(pi);
        b.setWhen(System.currentTimeMillis());
        nm.notify(NID, b.build());
    }

    private static String join(List<String> list, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(list.get(i));
        }
        return sb.toString();
    }
}
