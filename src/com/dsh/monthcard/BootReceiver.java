package com.dsh.monthcard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Alarms.schedule(context.getApplicationContext());
        } catch (Exception e) {
            // 忽略
        }
    }
}
