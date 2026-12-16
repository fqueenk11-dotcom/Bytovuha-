package com.bytovuha.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** После перезагрузки телефона и обновления приложения заново ставит напоминания. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Notifier.createChannels(c);
        if (Prefs.getb(c, "onboarded", false)) Notifier.rescheduleAll(c);
    }
}
