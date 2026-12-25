package vn.url24p24.m3u8;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

public final class M3uCheckActivity extends Activity {
    static final String EXTRA_OVERTHINKING_SCAN_ID = "overthinking_scan_id";
    private static final String ASKED_NOTIFICATIONS = "asked_notifications";
    private static final int BACKGROUND = 0xff101815;
    private static final int TEXT = 0xfff1fbf6;
    private static final int MUTED = 0xffaec9bd;
    private static final int MINT = 0xff6ef2c3;
    private static final int ALERT = 0xffffc09d;

    private enum Status {
        PENDING("Chờ", MUTED), CHECKING("Đang dò", MUTED),
        OK("✓ OK", MINT), FAILED("FAILED", ALERT);

        final String label;
        final int color;

        Status(String label, int color) {
            this.label = label;
            this.color = color;
        }
    }

    private final Runnable scanChanged = this::refreshResults;
    private M3uCheckService.Scan scan;
    private ResultAdapter adapter;
    private ProgressBar progress;
    private TextView summary;
    private Button stop;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        buildScreen();
        if (state == null && M3uCheckService.isChecking()) {
            askForNotifications();
        }
    }

    private void askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            && !getPreferences(MODE_PRIVATE).getBoolean(ASKED_NOTIFICATIONS, false)) {
            getPreferences(MODE_PRIVATE).edit().putBoolean(ASKED_NOTIFICATIONS, true).apply();
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);
        root.setPadding(dp(16), dp(10), dp(16), dp(8));
        setContentView(root);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left + dp(16), bars.top + dp(10),
                    bars.right + dp(16), bars.bottom + dp(8));
            }
            return insets;
        });
        root.requestApplyInsets();

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        Button back = button("Quay lại");
        back.setOnClickListener(view -> finish());
        bar.addView(back, new LinearLayout.LayoutParams(-2, dp(48)));

        TextView title = label("OverThinking", 20, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));

        stop = button("Dừng");
        stop.setOnClickListener(view -> M3uCheckService.stopCheck(this));
        bar.addView(stop, new LinearLayout.LayoutParams(-2, dp(48)));

        summary = label("Đang tải danh sách M3U…", 14, MUTED);
        summary.setPadding(0, dp(8), 0, dp(7));
        root.addView(summary, new LinearLayout.LayoutParams(-1, -2));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(ColorStateList.valueOf(MINT));
        progress.setIndeterminateTintList(ColorStateList.valueOf(MINT));
        progress.setIndeterminate(true);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(4)));

        ListView results = new ListView(this);
        results.setDividerHeight(dp(1));
        results.setScrollBarStyle(View.SCROLLBARS_INSIDE_INSET);
        adapter = new ResultAdapter();
        results.setAdapter(adapter);
        results.setOnItemClickListener((parent, row, position, id) -> showChannel(position));
        root.addView(results, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void refreshResults() {
        scan = M3uCheckService.latestScan();
        int requestedScanId = getIntent().getIntExtra(EXTRA_OVERTHINKING_SCAN_ID, 0);
        if (requestedScanId != 0) {
            if (scan == null || scan.id != requestedScanId) {
                finish();
                return;
            }
            if (!scan.running) {
                setResult(RESULT_OK, new Intent().putExtra(EXTRA_OVERTHINKING_SCAN_ID, scan.id));
                finish();
                return;
            }
        }
        boolean running = scan != null && scan.running;
        boolean saving = scan != null && scan.savingBalance();
        stop.setVisibility(running && !saving ? View.VISIBLE : View.INVISIBLE);
        progress.setVisibility(scan != null && scan.error == null ? View.VISIBLE : View.INVISIBLE);
        summary.setTextColor(scan == null || scan.error != null ? ALERT : MUTED);
        if (scan == null) {
            summary.setText("Hãy quay lại để bắt đầu lượt kiểm tra mới.");
        } else if (scan.error != null) {
            summary.setText(scan.error);
        } else if (scan.channels.isEmpty()) {
            progress.setIndeterminate(running);
            summary.setText(running ? "Đang tải danh sách M3U…" : "Đã dừng tải danh sách.");
        } else {
            progress.setIndeterminate(false);
            progress.setMax(scan.channels.size());
            progress.setProgress(scan.completed());
            String counts = (scan.cancelled ? "Đã dừng · " : "") + scan.completed() + "/"
                + scan.channels.size() + " kênh · OK " + scan.passed + " · FAILED " + scan.failed;
            if (saving) {
                counts += "\nĐang lưu balance.json…";
            } else if (!running && !scan.cancelled) {
                counts += "\nĐã lưu balance.json · Thời gian Dò kênh: " + scan.durationSeconds()
                    + " giây.";
            }
            summary.setText(counts);
        }
        adapter.notifyDataSetChanged();
    }

    private void showChannel(int position) {
        M3uProbe.Channel channel = scan.channels.get(position);
        M3uProbe.CheckResult result = scan.results[position];
        String reason = result == null ? null : result.failure;
        String quality = result == null ? null : result.quality;
        new AlertDialog.Builder(this)
            .setTitle(channel.name)
            .setMessage(channel.url + "\n\n" + statusLabel(position)
                + (TextUtils.isEmpty(quality) ? "" : "\n" + quality)
                + (reason == null ? "" : "\n" + reason))
            .setNegativeButton("Đóng", null)
            .setPositiveButton("Sao chép URL", (dialog, which) -> LinkClipboard.copy(this, channel.url))
            .show();
    }

    private Status statusAt(int position) {
        M3uProbe.CheckResult result = scan.results[position];
        if (result == null) {
            return scan.checking[position] ? Status.CHECKING : Status.PENDING;
        }
        return result.failure == null ? Status.OK : Status.FAILED;
    }

    private String statusLabel(int position) {
        Status status = statusAt(position);
        return scan.cancelled && scan.results[position] == null ? "Chưa dò xong" : status.label;
    }

    private final class ResultAdapter extends BaseAdapter {
        @Override public int getCount() {
            return scan == null ? 0 : scan.channels.size();
        }

        @Override public M3uProbe.Channel getItem(int position) {
            return scan.channels.get(position);
        }

        @Override public long getItemId(int position) {
            return position;
        }

        @Override public View getView(int position, View recycled, ViewGroup parent) {
            ResultRow row = recycled instanceof ResultRow
                ? (ResultRow) recycled : new ResultRow(M3uCheckActivity.this);
            M3uProbe.Channel channel = getItem(position);
            M3uProbe.CheckResult result = scan.results[position];
            String quality = result == null ? null : result.quality;
            String reason = result == null ? null : result.failure;
            row.name.setText(channel.name);
            row.url.setText(channel.url);
            row.url.setOnClickListener(view -> LinkClipboard.copy(M3uCheckActivity.this, channel.url));
            row.url.setFocusable(false);
            row.status.setText(statusLabel(position));
            row.status.setTextColor(statusAt(position).color);
            row.quality.setText(quality);
            row.quality.setVisibility(TextUtils.isEmpty(quality) ? View.GONE : View.VISIBLE);
            row.reason.setText(reason);
            row.reason.setVisibility(reason == null ? View.GONE : View.VISIBLE);
            return row;
        }
    }

    private final class ResultRow extends LinearLayout {
        final TextView name;
        final TextView status;
        final TextView url;
        final TextView quality;
        final TextView reason;

        ResultRow(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setPadding(0, dp(10), 0, dp(10));

            LinearLayout line = new LinearLayout(context);
            line.setGravity(Gravity.CENTER_VERTICAL);
            addView(line, new LayoutParams(-1, -2));

            name = label("", 15, TEXT);
            name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            line.addView(name, new LayoutParams(0, -2, 1));

            status = label("", 12, MUTED);
            status.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            status.setPaddingRelative(dp(8), 0, dp(8), 0);
            line.addView(status, new LayoutParams(-2, -2));

            url = label("", 12, MUTED);
            url.setSingleLine(true);
            url.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            addView(url, new LayoutParams(-1, -2));

            quality = label("", 12, MUTED);
            addView(quality, new LayoutParams(-1, -2));

            reason = label("", 12, ALERT);
            addView(reason, new LayoutParams(-1, -2));
        }
    }

    private TextView label(String text, int size, int color) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        return label;
    }

    private Button button(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(MINT);
        button.setAllCaps(false);
        return button;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override protected void onStart() {
        super.onStart();
        M3uCheckService.observe(scanChanged);
        refreshResults();
    }

    @Override protected void onStop() {
        M3uCheckService.removeObserver(scanChanged);
        super.onStop();
    }
}
