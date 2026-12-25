package vn.url24p24.m3u8;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class M3uCheckService extends Service {
    private static final String CHANNEL_ID = MainActivity.BABY_SHARK_NOTIFICATION_CHANNEL;
    private static final int NOTIFICATION_ID = 100;
    private static final int WORKERS = 4;
    private static final String ACTION_STOP = "vn.url24p24.m3u8.STOP_CHECK";
    private static final String EXTRA_SCAN_ID = "scan_id";

    // Scan state and listeners are only accessed on the main thread.
    private static final Set<Runnable> listeners = new HashSet<>();
    private static int nextScanId;
    private static Scan latest;

    static final class Scan {
        final int id;
        final String sourceUrl;
        List<M3uProbe.Channel> channels = Collections.emptyList();
        M3uProbe.CheckResult[] results = new M3uProbe.CheckResult[0];
        boolean[] checking = new boolean[0];
        boolean running = true;
        boolean cancelled;
        String error;
        int passed;
        int failed;
        private final long startedAt = SystemClock.elapsedRealtime();
        private long durationMillis;

        Scan(int id, String sourceUrl) {
            this.id = id;
            this.sourceUrl = sourceUrl;
        }

        int completed() {
            return passed + failed;
        }

        boolean savingBalance() {
            return running && !channels.isEmpty() && completed() == channels.size();
        }

        long durationSeconds() {
            long elapsed = durationMillis > 0
                ? durationMillis : SystemClock.elapsedRealtime() - startedAt;
            return Math.max(0, (elapsed + 999) / 1000);
        }
    }

    private final Handler mainThread = new Handler(Looper.getMainLooper());
    private Scan scan;
    private ExecutorService workers;
    private PowerManager.WakeLock wakeLock;
    private long lastNotification;
    private boolean foreground;

    static Scan latestScan() {
        return latest;
    }

    static boolean isChecking() {
        return latest != null && latest.running;
    }

    static void observe(Runnable listener) {
        listeners.add(listener);
    }

    static void removeObserver(Runnable listener) {
        listeners.remove(listener);
    }

    static Scan startOverThinking(Context context, String url) {
        if (isChecking()) {
            return latest;
        }
        latest = new Scan(++nextScanId, url);
        Intent intent = new Intent(context, M3uCheckService.class)
            .putExtra(EXTRA_SCAN_ID, latest.id);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (IllegalStateException | SecurityException unavailable) {
            latest.running = false;
            latest.error = "Không thể bắt đầu kiểm tra M3U trong nền.";
            notifyObservers();
        }
        return latest;
    }

    static void stopCheck(Context context) {
        if (isChecking()) {
            context.startService(stopIntent(context, latest.id));
        }
    }

    private static Intent stopIntent(Context context, int scanId) {
        return new Intent(context, M3uCheckService.class).setAction(ACTION_STOP)
            .putExtra(EXTRA_SCAN_ID, scanId);
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            if (scan != null && scan.running && scan.id == intent.getIntExtra(EXTRA_SCAN_ID, 0)) {
                if (!scan.savingBalance()) {
                    finish(true, null);
                }
            } else if (scan == null || !scan.running) {
                stopSelf(startId);
            }
            return START_NOT_STICKY;
        }
        if (scan != null && scan.running) {
            return START_NOT_STICKY;
        }
        if (intent == null || !isChecking() || latest.id != intent.getIntExtra(EXTRA_SCAN_ID, 0)) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        scan = latest;
        try {
            startScanForeground();
            PowerManager power = getSystemService(PowerManager.class);
            wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, getPackageName() + ":m3uCheck");
            wakeLock.setReferenceCounted(false);
            wakeLock.acquire(TimeUnit.HOURS.toMillis(6));

            Scan current = scan;
            workers = Executors.newFixedThreadPool(WORKERS);
            workers.execute(() -> loadChannels(current));
        } catch (IllegalStateException | SecurityException unavailable) {
            finish(false, "Không thể bắt đầu kiểm tra M3U trong nền.");
        }
        return START_NOT_STICKY;
    }

    private void loadChannels(Scan current) {
        try {
            List<M3uProbe.Channel> entries = M3uProbe.load(current.sourceUrl);
            mainThread.post(() -> startWorkers(current, entries));
        } catch (IOException | RuntimeException error) {
            mainThread.post(() -> {
                if (isActive(current)) {
                    String reason = error instanceof IOException ? error.getMessage() : null;
                    finish(false, reason == null || reason.isEmpty() ? "Không tải được danh sách M3U."
                        : "Không tải được danh sách M3U. " + reason);
                }
            });
        }
    }

    private void startWorkers(Scan current, List<M3uProbe.Channel> entries) {
        if (!isActive(current)) {
            return;
        }
        current.channels = entries;
        current.results = new M3uProbe.CheckResult[entries.size()];
        current.checking = new boolean[entries.size()];
        if (entries.isEmpty()) {
            finish(false, "Danh sách M3U không có kênh để kiểm tra.");
            return;
        }
        notifyObservers();
        updateNotification();
        AtomicInteger next = new AtomicInteger();
        for (int i = 0; i < Math.min(WORKERS, entries.size()); i++) {
            workers.execute(() -> checkChannels(current, entries, next));
        }
    }

    private void checkChannels(Scan current, List<M3uProbe.Channel> entries, AtomicInteger next) {
        while (!Thread.currentThread().isInterrupted()) {
            int position = next.getAndIncrement();
            if (position >= entries.size()) {
                return;
            }
            mainThread.post(() -> {
                if (isActive(current)) {
                    current.checking[position] = true;
                    notifyObservers();
                }
            });
            M3uProbe.CheckResult result;
            try {
                result = M3uProbe.check(entries.get(position));
            } catch (RuntimeException unavailable) {
                result = new M3uProbe.CheckResult("Không đọc được dữ liệu luồng.", null);
            }
            M3uProbe.CheckResult completed = result;
            mainThread.post(() -> recordResult(current, position, completed));
        }
    }

    private void recordResult(Scan current, int position, M3uProbe.CheckResult result) {
        if (!isActive(current)) {
            return;
        }
        current.results[position] = result;
        current.checking[position] = false;
        if (result.failure == null) {
            current.passed++;
        } else {
            current.failed++;
        }
        if (current.completed() == current.channels.size()) {
            completeScan(current);
        } else {
            notifyObservers();
            if (SystemClock.elapsedRealtime() - lastNotification >= 500) {
                updateNotification();
            }
        }
    }

    private void completeScan(Scan current) {
        // The checks are complete. Keep the service active until the new balance is committed.
        notifyObservers();
        updateNotification();
        workers.execute(() -> {
            String error = null;
            try {
                PlaylistMaintenance.saveBalance(this, current.sourceUrl, current.channels, current.results);
            } catch (IOException | RuntimeException unavailable) {
                error = "Đã kiểm tra xong, nhưng không lưu được balance.json.";
            }
            String saveError = error;
            mainThread.post(() -> {
                if (isActive(current)) {
                    finish(false, saveError);
                }
            });
        });
    }

    private boolean isActive(Scan current) {
        return scan == current && current.running;
    }

    private void finish(boolean cancelled, String error) {
        if (scan != null && scan.running) {
            scan.running = false;
            scan.cancelled = cancelled;
            scan.error = error;
            scan.durationMillis = Math.max(0, SystemClock.elapsedRealtime() - scan.startedAt);
            notifyObservers();
        }
        releaseResources();
        if (foreground) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            foreground = false;
        }
        stopSelf();
    }

    private void releaseResources() {
        if (workers != null) {
            workers.shutdownNow();
            workers = null;
        }
        if (wakeLock != null) {
            if (wakeLock.isHeld()) {
                wakeLock.release();
            }
            wakeLock = null;
        }
        mainThread.removeCallbacksAndMessages(null);
    }

    private void startScanForeground() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                "URL m3u8 Scan", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Tiến trình quét và thông báo lượt URL m3u8 Scan tiếp theo");
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        foreground = true;
    }

    private Notification buildNotification() {
        Intent show = new Intent(this, M3uCheckActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open = PendingIntent.getActivity(this, 0, show, PendingIntent.FLAG_IMMUTABLE);
        int total = scan.channels.size();
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        boolean saving = scan.savingBalance();
        String detail = saving ? "Đang lưu balance.json…" : total == 0 ? "Đang tải danh sách…"
            : scan.completed() + "/" + total + " kênh";
        if (!saving) {
            PendingIntent stop = PendingIntent.getService(this, scan.id, stopIntent(this, scan.id),
                PendingIntent.FLAG_IMMUTABLE);
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dừng", stop);
        }
        return builder.setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("URL m3u8 Scan")
            .setContentText(detail)
            .setProgress(total, scan.completed(), total == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .build();
    }

    private void updateNotification() {
        lastNotification = SystemClock.elapsedRealtime();
        getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, buildNotification());
    }

    private static void notifyObservers() {
        for (Runnable listener : listeners) {
            listener.run();
        }
    }

    @Override public void onTimeout(int startId, int fgsType) {
        finish(true, "Android đã hết thời gian cho lượt kiểm tra trong nền.");
    }

    @Override public void onDestroy() {
        if (scan != null && scan.running) {
            scan.running = false;
            scan.cancelled = true;
            notifyObservers();
        }
        releaseResources();
        super.onDestroy();
    }
}
