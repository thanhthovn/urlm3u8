package vn.url24p24.m3u8;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

/** Posts a reminder only. The scan starts after the user taps the notification. */
public final class BabySharkAlarmReceiver extends BroadcastReceiver {
    static final String ACTION_ALARM = "vn.url24p24.m3u8.BABY_SHARK_ALARM";

    @Override public void onReceive(Context context, Intent intent) {
        if (!ACTION_ALARM.equals(intent.getAction())) {
            return;
        }
        SharedPreferences preferences = context.getSharedPreferences("baby_shark", Context.MODE_PRIVATE);
        if (!preferences.getBoolean("enabled", false)
            || preferences.getLong("next_alarm_at", 0) <= 0) {
            return;
        }
        if (MainActivity.tryStartScheduledRunWhileVisible(context)) {
            return;
        }
        preferences.edit().putBoolean("alarm_triggered", true).apply();
        if (Build.VERSION.SDK_INT >= 33
            && context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManager manager = (NotificationManager)
            context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        Intent open = new Intent(context, MainActivity.class)
            .putExtra(MainActivity.BABY_SHARK_RUN_NEXT_SCAN, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pending = PendingIntent.getActivity(context,
            MainActivity.BABY_SHARK_NOTIFICATION_ID, open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, MainActivity.BABY_SHARK_NOTIFICATION_CHANNEL)
            : new Notification.Builder(context);
        Notification notification = builder
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("URL m3u8 Scan")
            .setContentText("Đã đến giờ chạy lượt quét tiếp theo. Chạm để bắt đầu.")
            .setStyle(new Notification.BigTextStyle()
                .bigText("Đã đến giờ chạy lượt URL m3u8 Scan tiếp theo. Chạm thông báo để mở app và bắt đầu."))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .build();
        manager.notify(MainActivity.BABY_SHARK_NOTIFICATION_ID, notification);
    }
}
