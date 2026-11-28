package vn.url24p24.m3u8;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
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

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public final class M3uCheckActivity extends Activity {
    static final String EXTRA_LIST_URL = "list_url";
    private static final int WORKERS = 4;
    private static final int BACKGROUND = 0xff101815;
    private static final int TEXT = 0xfff1fbf6;
    private static final int MUTED = 0xffaec9bd;
    private static final int MINT = 0xff6ef2c3;
    private static final int ALERT = 0xffffc09d;

    private enum Status {
        PENDING("Chờ", MUTED), CHECKING("Đang dò", MUTED),
        OK("OK", MINT), FAILED("FAILED", ALERT);

        final String label;
        final int color;

        Status(String label, int color) {
            this.label = label;
            this.color = color;
        }
    }

    private final ExecutorService workers = Executors.newFixedThreadPool(WORKERS);
    private List<M3uProbe.Channel> channels = Collections.emptyList();
    private Status[] statuses = new Status[0];
    private String[] failures = new String[0];
    private String[] qualities = new String[0];
    private ResultAdapter adapter;
    private ProgressBar progress;
    private TextView summary;
    private Button stop;
    private boolean stopped;
    private int passed;
    private int failed;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        buildScreen();
        String url = getIntent().getStringExtra(EXTRA_LIST_URL);
        if (url == null) {
            showLoadError("Bạn chưa nhập link danh sách.");
            return;
        }
        workers.execute(() -> {
            try {
                List<M3uProbe.Channel> entries = M3uProbe.load(url);
                runOnUiThread(() -> startChecks(entries));
            } catch (IOException error) {
                runOnUiThread(() -> showLoadError(error.getMessage()));
            }
        });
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

        TextView title = label("Kiểm tra M3U", 20, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));

        stop = button("Dừng");
        stop.setOnClickListener(view -> stopChecks());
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
        adapter = new ResultAdapter();
        results.setAdapter(adapter);
        results.setOnItemClickListener((parent, row, position, id) -> showChannel(position));
        root.addView(results, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void startChecks(List<M3uProbe.Channel> entries) {
        if (stopped || isFinishing()) {
            return;
        }
        channels = entries;
        statuses = new Status[entries.size()];
        failures = new String[entries.size()];
        qualities = new String[entries.size()];
        progress.setIndeterminate(false);
        progress.setMax(entries.size());
        updateSummary();
        adapter.notifyDataSetChanged();

        AtomicInteger next = new AtomicInteger();
        for (int worker = 0; worker < Math.min(WORKERS, entries.size()); worker++) {
            workers.execute(() -> {
                while (!Thread.currentThread().isInterrupted()) {
                    int position = next.getAndIncrement();
                    if (position >= entries.size()) {
                        return;
                    }
                    runOnUiThread(() -> updateRow(position, Status.CHECKING, null, null));
                    M3uProbe.CheckResult result = M3uProbe.check(entries.get(position));
                    Status outcome = result.failure == null ? Status.OK : Status.FAILED;
                    runOnUiThread(() -> updateRow(position, outcome, result.failure, result.quality));
                }
            });
        }
    }

    private void updateRow(int position, Status state, String reason, String quality) {
        if (stopped || isFinishing()) {
            return;
        }
        statuses[position] = state;
        failures[position] = reason;
        qualities[position] = quality;
        if (state == Status.OK) {
            passed++;
        } else if (state == Status.FAILED) {
            failed++;
        }
        if (state != Status.CHECKING) {
            updateSummary();
        }
        adapter.notifyDataSetChanged();
    }

    private void updateSummary() {
        int done = passed + failed;
        summary.setText((stopped ? "Đã dừng · " : "") + done + "/" + channels.size()
            + " kênh · OK " + passed + " · FAILED " + failed);
        progress.setProgress(done);
        if (done == channels.size()) {
            stop.setVisibility(View.INVISIBLE);
            workers.shutdown();
        }
    }

    private void showLoadError(String reason) {
        if (stopped || isFinishing()) {
            return;
        }
        summary.setText("Không tải được danh sách M3U."
            + (TextUtils.isEmpty(reason) ? "" : " " + reason));
        summary.setTextColor(ALERT);
        stop.setVisibility(View.INVISIBLE);
        progress.setVisibility(View.INVISIBLE);
        workers.shutdown();
    }

    private void stopChecks() {
        stopped = true;
        workers.shutdownNow();
        stop.setVisibility(View.INVISIBLE);
        progress.setIndeterminate(false);
        if (channels.isEmpty()) {
            summary.setText("Đã dừng tải danh sách.");
        } else {
            updateSummary();
            adapter.notifyDataSetChanged();
        }
    }

    private void showChannel(int position) {
        M3uProbe.Channel channel = channels.get(position);
        String reason = failures[position];
        new AlertDialog.Builder(this)
            .setTitle(channel.name)
            .setMessage(channel.url + "\n\n" + statusLabel(position)
                + (TextUtils.isEmpty(qualities[position]) ? "" : "\n" + qualities[position])
                + (reason == null ? "" : "\n" + reason))
            .setPositiveButton("Đóng", null)
            .show();
    }

    private Status statusAt(int position) {
        return statuses[position] == null ? Status.PENDING : statuses[position];
    }

    private String statusLabel(int position) {
        Status status = statusAt(position);
        return stopped && (status == Status.CHECKING || status == Status.PENDING)
            ? "Chưa dò xong" : status.label;
    }

    private final class ResultAdapter extends BaseAdapter {
        @Override public int getCount() {
            return channels.size();
        }

        @Override public M3uProbe.Channel getItem(int position) {
            return channels.get(position);
        }

        @Override public long getItemId(int position) {
            return position;
        }

        @Override public View getView(int position, View recycled, ViewGroup parent) {
            ResultRow row = recycled instanceof ResultRow
                ? (ResultRow) recycled : new ResultRow(M3uCheckActivity.this);
            M3uProbe.Channel channel = getItem(position);
            row.name.setText(channel.name);
            row.url.setText(channel.url);
            row.status.setText(statusLabel(position));
            row.status.setTextColor(statusAt(position).color);
            row.quality.setText(qualities[position]);
            row.quality.setVisibility(TextUtils.isEmpty(qualities[position]) ? View.GONE : View.VISIBLE);
            row.reason.setText(failures[position]);
            row.reason.setVisibility(failures[position] == null ? View.GONE : View.VISIBLE);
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
            status.setPadding(dp(8), 0, 0, 0);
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

    @Override protected void onDestroy() {
        stopped = true;
        workers.shutdownNow();
        super.onDestroy();
    }
}
