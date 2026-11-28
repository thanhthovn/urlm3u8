package vn.url24p24.m3u8;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PersistableBundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = Color.rgb(16, 24, 21);
    private static final int PANEL = Color.rgb(25, 37, 32);
    private static final int BORDER = Color.rgb(52, 72, 64);
    private static final int TEXT = Color.rgb(241, 251, 246);
    private static final int MUTED = Color.rgb(174, 201, 189);
    private static final int MINT = Color.rgb(110, 242, 195);
    private static final int ALERT = Color.rgb(255, 192, 157);
    private static final int MAX_RESULTS = 40;
    private static final int MAX_QUALITY_LOOKUPS = 6;
    private static final int MAX_VISIBLE_RESULT_ROWS = 5;
    private static final int COMPACT_BROWSER_HEIGHT = 96;
    private static final int RESULT_ROW_HEIGHT = 46;
    private static final int RESULT_ROW_GAP = 2;
    private static final int RESULT_ACTIONS_WIDTH = 48;
    private static final int MOBILE_BUTTON_COLOR = 0xffffd34e;
    private static final int DESKTOP_BUTTON_COLOR = 0xffff9348;
    private static final int PLAY_ICON_COLOR = 0xffb98aff;
    private static final String DEFAULT_BROWSER_URL = "https://tv360.vn/";
    private static final Pattern CHROME = Pattern.compile("Chrome/([\\d.]+)");
    private static final String COMPACT_PLAYER_CSS =
        "#videojs-wrapper:not(:fullscreen, :fullscreen *) {"
        + " width: 50% !important; min-width: 0 !important; margin-inline: auto !important; }"
        + "video[controls]:not(#videojs-wrapper video, :fullscreen, :fullscreen *) {"
        + " display: block !important; width: 50% !important; height: auto !important;"
        + " margin-inline: auto !important; }";
    private static final String COMPACT_PLAYER_LAYOUT =
        "(() => {"
        + "const id = 'url-m3u8-player-layout';"
        + "if (document.getElementById(id)) return;"
        + "const style = document.createElement('style');"
        + "style.id = id;"
        + "style.textContent = " + JSONObject.quote(COMPACT_PLAYER_CSS) + ";"
        + "(document.head || document.documentElement).appendChild(style);"
        + "})()";

    private static final int SCAN_CHANNEL_TIMEOUT = 15000;
    private static final String READ_TV360_CHANNELS =
        "(() => Array.from(document.querySelectorAll('a[href][aria-label]'))"
        + ".filter(link => link.origin === location.origin && /^\\/tv\\/[^/]+\\/?$/.test(link.pathname))"
        + ".map(link => [link.getAttribute('aria-label').trim(), link.href])"
        + ".filter(([name, href]) => {"
        + " const params = new URL(href).searchParams;"
        + " return name && params.has('ch') && (!params.has('c') || params.get('c') === '0');"
        + "}))()";
    private static final String PLAY_TV360_CHANNEL =
        "(() => {"
        + "const player = document.querySelector('#tv360-video-player, #videojs-wrapper');"
        + "if (!player) return;"
        + "const video = player.querySelector('video');"
        + "if (video && !video.paused) return;"
        + "const play = player.querySelector('button[aria-label=\"Phát\"], button[aria-label=\"Play\"],"
        + " button[aria-label=\"Phát video\"], .vjs-big-play-button');"
        + "if (play && play.getClientRects().length) play.click();"
        + "else if (video) video.play().catch(() => {});"
        + "})()";
    private static final String CLICK_TV360_CHANNEL =
        "href => {"
        + "const card = Array.from(document.querySelectorAll('a[href][aria-label]'))"
        + ".find(link => link.href === href && link.origin === location.origin);"
        + "if (!card) return false;"
        + "card.click();"
        + "return true;"
        + "}";

    private static final String READ_MEDIA_URLS =
        "(() => {"
        + "const last = window.__urlM3u8Scan || { time: 0, sources: [] };"
        + "const time = performance.now();"
        + "const sources = Array.from(document.querySelectorAll('video, source'),"
        + " node => node.currentSrc || node.src);"
        + "const resources = performance.getEntriesByType('resource')"
        + ".filter(entry => entry.responseEnd > last.time && !(entry.responseStatus >= 400))"
        + ".map(entry => entry.name);"
        + "window.__urlM3u8Scan = { time, sources };"
        + "const urls = [...new Set(resources.concat(sources.filter(url => !last.sources.includes(url))))]"
        + ".filter(url => typeof url === 'string' && /\\.m3u8(?:[?#]|$)/i.test(url)).slice(-40);"
        + "const tv360Site = /^(www\\.)?tv360\\.vn$/i.test(location.hostname);"
        + "const tv360 = tv360Site && location.pathname.startsWith('/tv/');"
        + "const channel = tv360 && Array.from(document.querySelectorAll('a[href][aria-label]'))"
        + ".find(link => link.origin === location.origin && link.pathname === location.pathname);"
        + "const name = tv360 ? (channel ? channel.getAttribute('aria-label') : '') : document.title;"
        + "const text = tv360Site && document.body"
        + " ? document.body.innerText.toLowerCase().replace(/\\s+/g, ' ') : '';"
        + "const unsupported = text.includes('nội dung chưa hỗ trợ xem trên nền tảng')"
        + " && text.includes('tải app tv360');"
        + "return [location.href, name, unsupported, ...urls];"
        + "})()";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, ChannelResult> channelResults = new HashMap<>();
    private final ArrayList<ResultItem> resultItems = new ArrayList<>();
    private long nextResultId;
    private ChannelResult currentResult;
    private final ExecutorService nimoWorker = Executors.newSingleThreadExecutor();
    private final ExecutorService qualityWorker = new ThreadPoolExecutor(2, 2, 0, TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(24), new ThreadPoolExecutor.DiscardOldestPolicy());
    private Future<?> nimoLookup;
    private WebView browser;
    private WebChromeClient.CustomViewCallback fullScreenCallback;
    private FrameLayout windowRoot;
    private LinearLayout screen;
    private FrameLayout browserSlot;
    private View fullScreenVideo;
    private TextView blankBrowser;
    private TextView status;
    private LinearLayout resultsPanel;
    private ListView resultsList;
    private ResultsAdapter resultsAdapter;
    private ProgressBar progress;
    private String lastM3uUrl = "";
    private EditText address;
    private boolean desktopMode = true;
    private Button autoScanButton;
    private TvScan autoScan;
    private String capturePage;
    private volatile long captureVersion;
    private AlertDialog resultPicker;
    private boolean pageFailed;
    private boolean openedPage;

    private static final class ScanChannel {
        final String name;
        final String url;
        final String pageKey;

        ScanChannel(String name, String url, String pageKey) {
            this.name = name;
            this.url = url;
            this.pageKey = pageKey;
        }
    }

    private static final class TvScan {
        final ArrayList<ScanChannel> channels = new ArrayList<>();
        final Set<String> previousUrls = new HashSet<>();
        int index;
        int found;
        Runnable timer;
        Runnable fallback;

        ScanChannel target() {
            return index < channels.size() ? channels.get(index) : null;
        }
    }

    private static final class ChannelResult {
        final String pageKey;
        final String pageUrl;
        final ArrayList<String> playlists = new ArrayList<>();
        final Map<String, String> qualities = new HashMap<>();
        String name;
        String failureReason;
        int qualityLookups;

        ChannelResult(String pageKey, String name, String pageUrl) {
            this.pageKey = pageKey;
            this.name = name;
            this.pageUrl = pageUrl;
        }
    }

    private static final class ResultItem {
        final long id;
        final ChannelResult channel;
        final String url;

        ResultItem(long id, ChannelResult channel, String url) {
            this.id = id;
            this.channel = channel;
            this.url = url;
        }
    }

    private final Runnable probeMedia = new Runnable() {
        @Override public void run() {
            WebView current = browser;
            if (current == null) {
                return;
            }
            current.evaluateJavascript(READ_MEDIA_URLS, json -> {
                if (current != browser || json == null || json.equals("null")) {
                    return;
                }
                try {
                    JSONArray snapshot = new JSONArray(json);
                    String page = snapshot.optString(0);
                    if (!page.equals(capturePage)) {
                        if (!page.equals(current.getUrl()) || !openedPage) {
                            return;
                        }
                        beginCapture(current, page);
                        showPageReady();
                    }
                    updateChannelName(snapshot.optString(1));
                    if (snapshot.optBoolean(2)) {
                        reportUnsupportedPlatform();
                        return;
                    }
                    for (int index = 3; index < snapshot.length(); index++) {
                        addPlaylist(snapshot.optString(index));
                    }
                    TvScan scan = autoScan;
                    if (scan != null && isCurrentScanTarget(scan) && !hasCurrentPlaylist()
                        && currentResult.failureReason == null) {
                        current.evaluateJavascript(PLAY_TV360_CHANNEL, null);
                    }
                } catch (JSONException ignored) {
                    // The WebView can leave the page while JavaScript is running.
                }
            });
            handler.postDelayed(this, 1000);
        }
    };

    private final Runnable showTimedOut = () -> {
        if (!hasCurrentPlaylist() && !pageFailed) {
            updateStatus("Chưa thấy M3U8. Bấm phát hoặc thử bật chế độ máy tính rồi mở lại.", MUTED);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        buildScreen();
        address.setText(DEFAULT_BROWSER_URL);
        openPage(DEFAULT_BROWSER_URL);
    }

    private void buildScreen() {
        windowRoot = new FrameLayout(this);
        windowRoot.setBackgroundColor(BACKGROUND);
        screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        windowRoot.addView(screen, new FrameLayout.LayoutParams(-1, -1));
        setContentView(windowRoot);
        windowRoot.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                int bottom = Math.max(bars.bottom, insets.getInsets(WindowInsets.Type.ime()).bottom);
                screen.setPadding(bars.left, bars.top, bars.right, bottom);
            } else {
                screen.setPadding(0, 0, 0, 0);
            }
            return insets;
        });
        windowRoot.requestApplyInsets();

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setPadding(dp(12), dp(5), dp(12), dp(4));
        screen.addView(controls, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        controls.addView(topBar, new LinearLayout.LayoutParams(-1, -2));
        ImageView appIcon = new ImageView(this);
        appIcon.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        appIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(30), dp(30));
        iconParams.rightMargin = dp(8);
        topBar.addView(appIcon, iconParams);

        TextView title = label(getApplicationInfo().loadLabel(getPackageManager()).toString(), 17, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        topBar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        Button checkList = action("m3u Check", false);
        topBar.addView(checkList, new LinearLayout.LayoutParams(-2, dp(44)));
        checkList.setOnClickListener(view -> showM3uDialog());
        addBrowserAddressRow(controls);

        browserSlot = new FrameLayout(this);
        browserSlot.setBackgroundColor(PANEL);
        screen.addView(browserSlot, new LinearLayout.LayoutParams(-1, 0, 1f));
        blankBrowser = label("Mở trang livestream, rồi bấm phát nếu cần.", 15, MUTED);
        blankBrowser.setGravity(Gravity.CENTER);
        blankBrowser.setPadding(dp(24), dp(16), dp(24), dp(16));
        browserSlot.addView(blankBrowser, new FrameLayout.LayoutParams(-1, -1));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(ColorStateList.valueOf(MINT));
        progress.setVisibility(View.INVISIBLE);
        browserSlot.addView(progress, new FrameLayout.LayoutParams(-1, dp(3), Gravity.TOP));

        status = label("", 13, MUTED);
        status.setPadding(dp(12), dp(6), dp(12), dp(3));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setVisibility(View.GONE);
        screen.addView(status, new LinearLayout.LayoutParams(-1, -2));

        resultsPanel = new LinearLayout(this) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int rows = Math.min(resultItems.size(), MAX_VISIBLE_RESULT_ROWS);
                int gap = dp(RESULT_ROW_GAP);
                int rowHeight = dp(RESULT_ROW_HEIGHT);
                int padding = getPaddingTop() + getPaddingBottom();
                if (MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED) {
                    // The weighted browser is measured last, so this spec also covers the controls and status.
                    int statusHeight = status.getVisibility() == View.GONE ? 0 : status.getMeasuredHeight();
                    int space = Math.max(0, MeasureSpec.getSize(heightSpec)
                        - controls.getMeasuredHeight() - statusHeight);
                    int browserHeight = Math.min(dp(COMPACT_BROWSER_HEIGHT), space / 2);
                    int roomForRows = Math.max(0, space - browserHeight - padding);
                    rows = Math.min(rows, (roomForRows + gap) / (rowHeight + gap));
                }
                int height = rows == 0 ? 0 : padding + rows * rowHeight + (rows - 1) * gap;
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
            }
        };
        resultsPanel.setOrientation(LinearLayout.VERTICAL);
        resultsPanel.setVisibility(View.GONE);
        resultsPanel.setPadding(dp(12), 0, dp(12), dp(5));
        screen.addView(resultsPanel, new LinearLayout.LayoutParams(-1, -2));

        resultsList = new ListView(this);
        resultsList.setDivider(new ColorDrawable(BACKGROUND));
        resultsList.setDividerHeight(dp(RESULT_ROW_GAP));
        resultsList.setItemsCanFocus(true);
        resultsAdapter = new ResultsAdapter();
        resultsList.setAdapter(resultsAdapter);
        resultsPanel.addView(resultsList, new LinearLayout.LayoutParams(-1, 0, 1f));

        screen.setFocusableInTouchMode(true);
        screen.requestFocus();
    }

    private void addBrowserAddressRow(LinearLayout controls) {
        LinearLayout entry = new LinearLayout(this);
        entry.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams entryParams = new LinearLayout.LayoutParams(-1, -2);
        entryParams.topMargin = dp(4);
        controls.addView(entry, entryParams);

        address = urlField("Dán URL livestream", "URL livestream");
        entry.addView(address, new LinearLayout.LayoutParams(0, dp(44), 1f));

        Button open = action("OK", true);
        open.setContentDescription("OK, mở URL livestream");
        LinearLayout.LayoutParams openParams = new LinearLayout.LayoutParams(-2, dp(44));
        openParams.leftMargin = dp(8);
        entry.addView(open, openParams);
        open.setOnClickListener(view -> openAddress());
        submitOnGo(address, this::openAddress);

        ImageButton browserMode = iconButton();
        LinearLayout.LayoutParams modeParams = new LinearLayout.LayoutParams(dp(44), dp(44));
        modeParams.leftMargin = dp(8);
        entry.addView(browserMode, modeParams);
        updateBrowserModeButton(browserMode);
        browserMode.setOnClickListener(view -> {
            desktopMode = !desktopMode;
            updateBrowserModeButton(browserMode);
            if (capturePage != null) {
                openPage(capturePage);
            }
        });

        autoScanButton = action("Dò kênh", false);
        autoScanButton.setOnClickListener(view -> toggleAutoScan());
        autoScanButton.setVisibility(View.GONE);
        entry.addView(autoScanButton, new LinearLayout.LayoutParams(-2, dp(44)));
    }

    private void updateBrowserModeButton(ImageButton button) {
        Path icon = new Path();
        icon.setFillType(Path.FillType.EVEN_ODD);
        if (desktopMode) {
            icon.addRoundRect(6, 2, 18, 22, 2, 2, Path.Direction.CW);
            icon.addRoundRect(8, 4, 16, 18.5f, 0.8f, 0.8f, Path.Direction.CW);
            icon.addCircle(12, 20.2f, 0.7f, Path.Direction.CW);
            styleIconButton(button, icon, MOBILE_BUTTON_COLOR, BACKGROUND);
            button.setContentDescription("Chuyển sang chế độ điện thoại");
        } else {
            icon.addRoundRect(2, 3, 22, 17, 2, 2, Path.Direction.CW);
            icon.addRoundRect(4, 5, 20, 15, 0.8f, 0.8f, Path.Direction.CW);
            icon.addRect(10.8f, 17, 13.2f, 20, Path.Direction.CW);
            icon.addRoundRect(7, 20, 17, 22, 1, 1, Path.Direction.CW);
            styleIconButton(button, icon, DESKTOP_BUTTON_COLOR, BACKGROUND);
            button.setContentDescription("Chuyển sang chế độ máy tính");
        }
    }

    private EditText urlField(String hint, String description) {
        EditText field = new EditText(this);
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        field.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        field.setHint(hint);
        field.setContentDescription(description);
        field.setTextColor(TEXT);
        field.setHintTextColor(MUTED);
        field.setTextSize(15);
        field.setBackground(rounded(PANEL, BORDER));
        field.setPadding(dp(12), 0, dp(12), 0);
        return field;
    }

    private void submitOnGo(EditText field, Runnable submit) {
        field.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                submit.run();
                return true;
            }
            return false;
        });
    }

    private String readAddress(EditText field) {
        String input = field.getText().toString().trim().replace(":\\/", ":/");
        if (!isWebUrl(Uri.parse(input))) {
            field.setError("Nhập URL bắt đầu bằng https:// hoặc http://");
            return null;
        }
        field.setError(null);
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(field.getWindowToken(), 0);
        field.clearFocus();
        return input;
    }

    private void showM3uDialog() {
        EditText field = urlField("Dán link danh sách M3U", "Link danh sách M3U");
        field.setText(lastM3uUrl);
        field.setSelectAllOnFocus(true);

        FrameLayout content = new FrameLayout(this);
        content.setPadding(dp(20), dp(12), dp(20), dp(4));
        content.addView(field, new FrameLayout.LayoutParams(-1, dp(48)));

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Kiểm tra danh sách M3U")
            .setView(content)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Kiểm tra", null)
            .create();
        Runnable submit = () -> {
            String input = readAddress(field);
            if (input == null) {
                return;
            }
            lastM3uUrl = input;
            dialog.dismiss();
            startActivity(new Intent(this, M3uCheckActivity.class)
                .putExtra(M3uCheckActivity.EXTRA_LIST_URL, input));
        };
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(view -> submit.run()));
        submitOnGo(field, submit);
        field.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
        dialog.show();
    }

    private void openAddress() {
        String input = readAddress(address);
        if (input == null) {
            return;
        }
        openPage(input);
    }

    private void openPage(String input) {
        closeBrowser();
        blankBrowser.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        progress.setProgress(0);

        WebView nextBrowser = new WebView(this);
        browser = nextBrowser;
        browserSlot.addView(browser, 0, new FrameLayout.LayoutParams(-1, -1));
        configureBrowser(nextBrowser);
        beginCapture(nextBrowser, input);
        nextBrowser.loadUrl(input);
        handler.postDelayed(probeMedia, 1000);
    }

    private void toggleAutoScan() {
        if (autoScan != null) {
            stopAutoScan("Đã dừng dò kênh.", MUTED);
            return;
        }
        WebView view = browser;
        String page = view == null ? null : view.getUrl();
        if (page == null || !isTv360Site(Uri.parse(page))) {
            updateStatus("Mở trang TV360 có danh sách kênh rồi bấm Dò kênh.", MUTED);
            return;
        }

        TvScan scan = new TvScan();
        autoScan = scan;
        autoScanButton.setText("Dừng dò");
        handler.removeCallbacks(showTimedOut);
        showStatus("Đang đọc danh sách kênh TV360…", MUTED);
        scheduleScan(scan, () -> stopAutoScan("Không đọc được danh sách kênh.", ALERT), 5000);
        view.evaluateJavascript(READ_TV360_CHANNELS, json -> {
            if (autoScan != scan || view != browser) {
                return;
            }
            try {
                JSONArray discovered = new JSONArray(json == null ? "[]" : json);
                Set<String> seen = new HashSet<>();
                for (int index = 0; index < discovered.length(); index++) {
                    JSONArray item = discovered.optJSONArray(index);
                    if (item == null) {
                        continue;
                    }
                    String url = item.optString(1);
                    Uri candidate = Uri.parse(url);
                    if (!isWebUrl(candidate) || !isTv360Channel(candidate)) {
                        continue;
                    }
                    String key = channelKey(candidate);
                    if (seen.add(key)) {
                        String name = item.optString(0).trim();
                        scan.channels.add(new ScanChannel(name.isEmpty() ? defaultChannelName(candidate) : name, url, key));
                    }
                }
            } catch (JSONException ignored) {
                // The page may navigate while the channel list is being read.
            }
            if (scan.channels.isEmpty()) {
                stopAutoScan("Chưa thấy danh sách kênh TV360 trên trang này.", ALERT);
            } else {
                scanNextChannel(scan, false);
            }
        });
    }

    private void scanNextChannel(TvScan scan, boolean openFreshPage) {
        ScanChannel target = scan.target();
        if (target == null) {
            stopAutoScan("Đã dò " + scan.index + " kênh · Có link " + scan.found
                + " · Chưa có " + (scan.index - scan.found), scan.found == 0 ? MUTED : MINT);
            return;
        }
        showStatus("Đang dò " + (scan.index + 1) + "/" + scan.channels.size() + " · " + target.name, MUTED);
        scan.previousUrls.clear();
        scheduleScan(scan, () -> finishScanChannel(scan), SCAN_CHANNEL_TIMEOUT);

        if (isCurrentScanTarget(scan)) {
            if (hasCurrentPlaylist()) {
                scheduleScan(scan, () -> finishScanChannel(scan), 650);
            }
            return;
        }
        if (currentResult != null) {
            scan.previousUrls.addAll(currentResult.playlists);
        }

        WebView view = browser;
        if (openFreshPage) {
            view.loadUrl(target.url);
            return;
        }
        Runnable openDirectly = () -> {
            if (autoScan == scan && scan.target() == target && view == browser && !isCurrentScanTarget(scan)) {
                view.loadUrl(target.url);
            }
        };
        scan.fallback = openDirectly;
        handler.postDelayed(openDirectly, 2500);
        view.evaluateJavascript("(" + CLICK_TV360_CHANNEL + ")(" + JSONObject.quote(target.url) + ")", result -> {
            if ("false".equals(result) && autoScan == scan && scan.target() == target) {
                handler.removeCallbacks(openDirectly);
                openDirectly.run();
            }
        });
    }

    private boolean isCurrentScanTarget(TvScan scan) {
        ScanChannel target = scan.target();
        return target != null && currentResult != null && target.pageKey.equals(currentResult.pageKey);
    }

    private void finishScanChannel(TvScan scan) {
        ScanChannel target = scan.target();
        if (autoScan != scan || target == null) {
            return;
        }
        if (scan.fallback != null) {
            handler.removeCallbacks(scan.fallback);
            scan.fallback = null;
        }
        boolean currentTarget = isCurrentScanTarget(scan);
        boolean platformBlocked = currentTarget && currentResult.failureReason != null;
        if (currentTarget && hasCurrentPlaylist()) {
            scan.found++;
        } else {
            addResultRow(platformBlocked ? currentResult : new ChannelResult(target.pageKey, target.name, target.url), null);
        }
        scan.index++;
        scanNextChannel(scan, platformBlocked);
    }

    private void reportUnsupportedPlatform() {
        ChannelResult entry = currentResult;
        if (entry == null || entry.failureReason != null) {
            return;
        }

        ChannelResult blocked = new ChannelResult(entry.pageKey, entry.name, entry.pageUrl);
        blocked.failureReason = "Không hỗ trợ xem web";
        currentResult = blocked;
        ++captureVersion;
        pageFailed = true;
        handler.removeCallbacks(showTimedOut);

        TvScan scan = autoScan;
        if (scan != null && isCurrentScanTarget(scan)) {
            finishScanChannel(scan);
        } else if (scan == null) {
            addResultRow(blocked, null);
            updateStatus("Kênh chưa hỗ trợ xem ở đây. Bấm Mở để mở bên ngoài.", ALERT);
        }
    }

    private void scheduleScan(TvScan scan, Runnable task, long delay) {
        if (scan.timer != null) {
            handler.removeCallbacks(scan.timer);
        }
        scan.timer = () -> {
            if (autoScan == scan) {
                task.run();
            }
        };
        handler.postDelayed(scan.timer, delay);
    }

    private void stopAutoScan(String message, int color) {
        TvScan scan = autoScan;
        if (scan == null) {
            return;
        }
        autoScan = null;
        if (scan.timer != null) {
            handler.removeCallbacks(scan.timer);
        }
        if (scan.fallback != null) {
            handler.removeCallbacks(scan.fallback);
        }
        autoScanButton.setText("Dò kênh");
        if (message != null) {
            showStatus(message, color);
        }
    }

    private void beginCapture(WebView view, String page) {
        if (view != browser || page == null || page.equals(capturePage)) {
            return;
        }
        Uri url = Uri.parse(page);
        if (!isWebUrl(url)) {
            return;
        }

        capturePage = page;
        long version = ++captureVersion;
        String key = channelKey(url);
        TvScan scan = autoScan;
        ScanChannel target = scan == null ? null : scan.target();
        String name = target != null && key.equals(target.pageKey) ? target.name : defaultChannelName(url);
        currentResult = new ChannelResult(key, name, page);
        pageFailed = false;
        openedPage = false;
        if (!address.hasFocus()) {
            address.setText(page);
        }
        updateStatus("Đang chờ playlist của kênh…", MUTED);
        handler.removeCallbacks(showTimedOut);
        if (scan == null) {
            handler.postDelayed(showTimedOut, 45000);
        }

        if (nimoLookup != null) {
            nimoLookup.cancel(true);
            nimoLookup = null;
        }
        if (isPlaylist(url)) {
            addPlaylist(page);
        }
        String nimoChannel = NimoTv.channel(url);
        if (nimoChannel != null) {
            String mobileAgent = WebSettings.getDefaultUserAgent(this).replace("; wv)", ")");
            nimoLookup = nimoWorker.submit(() -> {
                String playlist = NimoTv.resolve(nimoChannel, mobileAgent);
                if (playlist != null) {
                    runOnUiThread(() -> {
                        if (view == browser && version == captureVersion) {
                            addPlaylist(playlist, mobileAgent, "https://m.nimo.tv/");
                        }
                    });
                }
            });
        }
    }

    private void showPageReady() {
        if (!openedPage && !pageFailed) {
            openedPage = true;
            if (!hasCurrentPlaylist()) {
                updateStatus("Chọn kênh hoặc bấm phát trong trang.", MUTED);
            }
        }
    }

    private void configureBrowser(WebView webView) {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        if (desktopMode) {
            Matcher chrome = CHROME.matcher(settings.getUserAgentString());
            if (chrome.find()) {
                settings.setUserAgentString("Mozilla/5.0 (X11; Linux x86_64) "
                    + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/"
                    + chrome.group(1) + " Safari/537.36");
            }
        }

        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !isWebUrl(request.getUrl());
            }

            @Override public WebResourceResponse shouldInterceptRequest(
                WebView view, WebResourceRequest request) {
                Uri candidate = request.getUrl();
                if (isPlaylist(candidate)) {
                    long version = captureVersion;
                    Map<String, String> headers = request.getRequestHeaders();
                    String userAgent = requestHeader(headers, "User-Agent");
                    String referer = requestHeader(headers, "Referer");
                    runOnUiThread(() -> {
                        if (view == browser && version == captureVersion) {
                            addPlaylist(candidate.toString(), userAgent, referer);
                        }
                    });
                }
                return null;
            }

            @Override public void onPageStarted(WebView view, String url, Bitmap favicon) {
                beginCapture(view, url);
            }

            @Override public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
                boolean wasOpen = openedPage;
                beginCapture(view, url);
                if (view == browser && wasOpen && url.equals(capturePage)) {
                    showPageReady();
                }
            }

            @Override public void onPageCommitVisible(WebView view, String url) {
                if (view == browser) {
                    view.evaluateJavascript(COMPACT_PLAYER_LAYOUT, null);
                }
            }

            @Override public void onPageFinished(WebView view, String url) {
                if (view == browser && url.equals(capturePage)) {
                    showPageReady();
                }
            }

            @Override public void onReceivedError(
                WebView view, WebResourceRequest request, WebResourceError error) {
                if (view == browser && request.isForMainFrame() && !hasCurrentPlaylist()) {
                    pageFailed = true;
                    progress.setVisibility(View.INVISIBLE);
                    updateStatus("Không mở được trang. Kiểm tra kết nối hoặc URL.", ALERT);
                }
            }

            @Override public void onReceivedHttpError(
                WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (view == browser && request.isForMainFrame() && !hasCurrentPlaylist()) {
                    pageFailed = true;
                    updateStatus("Trang trả lỗi HTTP " + response.getStatusCode() + ".", ALERT);
                }
            }

            @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                if (view == browser) {
                    closeBrowser();
                    blankBrowser.setVisibility(View.VISIBLE);
                    progress.setVisibility(View.INVISIBLE);
                    updateStatus("Trình duyệt đã dừng. Bấm OK để thử lại.", ALERT);
                }
                return true;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int value) {
                if (view == browser) {
                    progress.setProgress(value);
                    progress.setVisibility(value == 100 ? View.INVISIBLE : View.VISIBLE);
                }
            }

            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (webView != browser || fullScreenVideo != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                fullScreenVideo = view;
                fullScreenCallback = callback;
                screen.setVisibility(View.GONE);
                windowRoot.addView(view, new FrameLayout.LayoutParams(-1, -1));
            }

            @Override public void onHideCustomView() {
                hideFullScreen();
            }
        });
    }

    private boolean hasCurrentPlaylist() {
        return currentResult != null && !currentResult.playlists.isEmpty();
    }

    private void updateChannelName(String title) {
        String name = title.trim();
        if (currentResult == null || name.isEmpty() || name.length() > 160
            || name.equals(currentResult.name)) {
            return;
        }
        currentResult.name = name;
        if (channelResults.get(currentResult.pageKey) == currentResult) {
            resultsAdapter.notifyDataSetChanged();
        }
    }

    private static String requestHeader(Map<String, String> headers, String name) {
        for (Map.Entry<String, String> header : headers.entrySet()) {
            if (name.equalsIgnoreCase(header.getKey())) {
                return header.getValue();
            }
        }
        return null;
    }

    private void addPlaylist(String url) {
        addPlaylist(url, null, null);
    }

    private void addPlaylist(String url, String userAgent, String referer) {
        ChannelResult entry = currentResult;
        TvScan scan = autoScan;
        if (scan != null && scan.target() != null
            && (!isCurrentScanTarget(scan) || scan.previousUrls.contains(url))) {
            return;
        }
        if (entry == null || entry.failureReason != null || url.length() > 16384 || !isPlaylist(Uri.parse(url))
            || entry.playlists.size() >= MAX_RESULTS || entry.playlists.contains(url)) {
            return;
        }
        entry.playlists.add(url);
        addResultRow(entry, url);
        if (entry.playlists.size() == 1 && scan != null && isCurrentScanTarget(scan)) {
            scheduleScan(scan, () -> finishScanChannel(scan), 650);
        }
        inspectQuality(entry, url, userAgent, referer);
        updateStatus(null, MUTED);
    }

    private void inspectQuality(ChannelResult entry, String url, String userAgent, String referer) {
        if (entry.qualities.containsKey(url) || entry.qualityLookups >= MAX_QUALITY_LOOKUPS) {
            return;
        }
        entry.qualityLookups++;
        String agent = userAgent != null || browser == null
            ? userAgent : browser.getSettings().getUserAgentString();
        Uri page = Uri.parse(capturePage);
        String origin = page.getScheme() + "://" + page.getHost()
            + (page.getPort() < 0 ? "" : ":" + page.getPort()) + "/";
        String referrer = referer == null ? origin : referer;
        qualityWorker.execute(() -> {
            M3uProbe.PlaylistQuality quality = M3uProbe.inspectQuality(url, agent, referrer);
            if (quality.label != null || !quality.renditions.isEmpty()) {
                runOnUiThread(() -> {
                    if (isDestroyed() || channelResults.get(entry.pageKey) != entry) {
                        return;
                    }
                    if (quality.label != null) {
                        entry.qualities.put(url, quality.label);
                    }
                    for (Map.Entry<String, String> rendition : quality.renditions.entrySet()) {
                        entry.qualities.putIfAbsent(rendition.getKey(), rendition.getValue());
                    }
                    resultsAdapter.notifyDataSetChanged();
                });
            }
        });
    }

    private void addResultRow(ChannelResult entry, String url) {
        boolean atTop = resultsList.getFirstVisiblePosition() == 0
            && (resultsList.getChildCount() == 0 || resultsList.getChildAt(0).getTop() >= 0);
        ChannelResult previous = channelResults.put(entry.pageKey, entry);
        int position = 0;
        if (previous != null && previous != entry) {
            resultItems.removeIf(item -> item.channel == previous);
        } else if (previous == entry) {
            while (position < resultItems.size() && resultItems.get(position).channel != entry) {
                position++;
            }
            while (position < resultItems.size() && resultItems.get(position).channel == entry) {
                position++;
            }
        }
        resultItems.add(position, new ResultItem(++nextResultId, entry, url));

        resultsPanel.setVisibility(View.VISIBLE);
        resultsPanel.requestLayout();
        resultsAdapter.notifyDataSetChanged();
        if (position == 0 && atTop) {
            resultsList.setSelection(0);
        }
    }

    private final class ResultsAdapter extends BaseAdapter {
        @Override public int getCount() {
            return resultItems.size();
        }

        @Override public ResultItem getItem(int position) {
            return resultItems.get(position);
        }

        @Override public long getItemId(int position) {
            return getItem(position).id;
        }

        @Override public boolean hasStableIds() {
            return true;
        }

        @Override public View getView(int position, View recycled, ViewGroup parent) {
            ResultRow row = recycled == null ? new ResultRow() : (ResultRow) recycled.getTag();
            row.bind(getItem(position));
            return row.layout;
        }
    }

    private final class ResultRow {
        final LinearLayout layout;
        final LinearLayout mediaDetails;
        final TextView name;
        final TextView detail;
        final TextView quality;
        final ImageButton play;
        final Button openChannel;

        ResultRow() {
            name = label("", 13, TEXT);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

            detail = label("", 13, MINT);
            detail.setSingleLine(true);
            detail.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            quality = label("", 11, MUTED);
            quality.setSingleLine(true);
            quality.setEllipsize(TextUtils.TruncateAt.END);

            mediaDetails = new LinearLayout(MainActivity.this);
            mediaDetails.setOrientation(LinearLayout.VERTICAL);
            mediaDetails.setGravity(Gravity.CENTER_VERTICAL);
            mediaDetails.addView(detail, new LinearLayout.LayoutParams(-1, -2));
            mediaDetails.addView(quality, new LinearLayout.LayoutParams(-1, -2));

            Path triangle = new Path();
            triangle.moveTo(7, 4.5f);
            triangle.lineTo(20, 12);
            triangle.lineTo(7, 19.5f);
            triangle.close();
            play = iconButton();
            styleIconButton(play, triangle, Color.TRANSPARENT, PLAY_ICON_COLOR);

            openChannel = action("Mở", false);
            openChannel.setTextSize(12);
            openChannel.setSingleLine(true);
            openChannel.setPadding(dp(4), 0, dp(4), 0);
            FrameLayout actions = new FrameLayout(MainActivity.this);
            actions.addView(play, new FrameLayout.LayoutParams(-1, -1));
            actions.addView(openChannel, new FrameLayout.LayoutParams(-1, -1));

            layout = resultColumns(name, mediaDetails, actions);
            layout.setBackground(rounded(PANEL, BORDER));
            layout.setLayoutParams(new AbsListView.LayoutParams(-1, dp(RESULT_ROW_HEIGHT)));
            layout.setTag(this);
        }

        void bind(ResultItem item) {
            ChannelResult channel = item.channel;
            String url = item.url;
            boolean found = url != null;
            name.setText(channel.name);
            String text = found ? url
                : (channel.failureReason == null ? "Chưa bắt được link" : channel.failureReason);
            detail.setText(text);
            detail.setTextColor(found ? MINT : ALERT);
            mediaDetails.setOnClickListener(found ? view -> copyLink(url) : null);
            mediaDetails.setClickable(found);
            mediaDetails.setOnLongClickListener(found ? view -> {
                showLink(item);
                return true;
            } : null);
            mediaDetails.setLongClickable(found);
            mediaDetails.setContentDescription(found ? "Sao chép URL của " + channel.name : null);

            String label = found ? channel.qualities.get(url) : null;
            quality.setText(label);
            quality.setVisibility(TextUtils.isEmpty(label) ? View.GONE : View.VISIBLE);
            play.setVisibility(found ? View.VISIBLE : View.INVISIBLE);
            play.setOnClickListener(found ? view -> openInDefaultBrowser(url) : null);
            if (found) {
                play.setContentDescription("Phát " + channel.name + " bằng trình duyệt");
            }
            boolean canOpenChannel = !found && channel.failureReason != null;
            openChannel.setVisibility(canOpenChannel ? View.VISIBLE : View.INVISIBLE);
            openChannel.setContentDescription(canOpenChannel ? "Mở " + channel.name + " bên ngoài ứng dụng" : null);
            openChannel.setOnClickListener(canOpenChannel ? view -> openTv360Outside(channel) : null);
        }
    }

    private ImageButton iconButton() {
        ImageButton button = new ImageButton(this);
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setPadding(0, 0, 0, 0);
        return button;
    }

    private void styleIconButton(ImageButton button, Path path, int fill, int tint) {
        ShapeDrawable glyph = new ShapeDrawable(new PathShape(path, 24, 24));
        glyph.getPaint().setAntiAlias(true);
        glyph.getPaint().setColor(tint);
        glyph.setIntrinsicWidth(dp(23));
        glyph.setIntrinsicHeight(dp(23));
        button.setImageDrawable(glyph);
        button.setBackground(fill == Color.TRANSPARENT ? null
            : new RippleDrawable(ColorStateList.valueOf(0x33ffffff), rounded(fill, fill), null));
    }

    private LinearLayout resultColumns(TextView channel, View url, View actions) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(9), 0, dp(4), 0);
        channel.setGravity(Gravity.CENTER_VERTICAL);
        url.setPadding(dp(8), 0, dp(8), 0);
        row.addView(channel, new LinearLayout.LayoutParams(0, -1, 1f));
        row.addView(url, new LinearLayout.LayoutParams(0, -1, 2f));
        row.addView(actions, new LinearLayout.LayoutParams(dp(RESULT_ACTIONS_WIDTH), -1));
        return row;
    }

    private void showLink(ResultItem item) {
        String quality = item.channel.qualities.get(item.url);
        resultPicker = new AlertDialog.Builder(this)
            .setTitle(item.channel.name)
            .setMessage(TextUtils.isEmpty(quality) ? item.url : quality + "\n\n" + item.url)
            .setNegativeButton("Đóng", null)
            .setOnDismissListener(dialog -> {
                if (resultPicker == dialog) {
                    resultPicker = null;
                }
            })
            .show();
        TextView message = resultPicker.findViewById(android.R.id.message);
        if (message != null) {
            message.setTextIsSelectable(true);
        }
    }

    private void openTv360Outside(ChannelResult entry) {
        Uri page = Uri.parse(entry.pageUrl);
        if (!isWebUrl(page) || !isTv360Site(page)) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, page).addCategory(Intent.CATEGORY_BROWSABLE);
        openExternal(intent, "Không tìm thấy ứng dụng để mở kênh.");
    }

    private void openInDefaultBrowser(String url) {
        Uri page = Uri.parse(url);
        if (!isWebUrl(page)) {
            return;
        }

        Intent link = new Intent(Intent.ACTION_VIEW, page).addCategory(Intent.CATEGORY_BROWSABLE);
        // Resolve a generic URL locally so a media host's App Link cannot override the browser.
        Intent browserProbe = new Intent(link).setData(Uri.parse("https://example.invalid/"));
        ResolveInfo preferred = getPackageManager().resolveActivity(browserProbe, PackageManager.MATCH_DEFAULT_ONLY);
        if (preferred != null && preferred.activityInfo != null) {
            try {
                startActivity(new Intent(link).setPackage(preferred.activityInfo.packageName));
                return;
            } catch (ActivityNotFoundException ignored) {
                // Android can return the resolver itself when there is no default.
            }
        }
        link.setSelector(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER));
        openExternal(link, "Không tìm thấy trình duyệt để mở link.");
    }

    private void openExternal(Intent intent, String unavailableMessage) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException unavailable) {
            Toast.makeText(this, unavailableMessage, Toast.LENGTH_SHORT).show();
        }
    }

    private void copyLink(String url) {
        ClipData clip = ClipData.newPlainText("M3U8", url);
        if (Build.VERSION.SDK_INT >= 33) {
            PersistableBundle extra = new PersistableBundle();
            extra.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
            clip.getDescription().setExtras(extra);
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(clip);
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(this, "Đã sao chép link M3U8", Toast.LENGTH_SHORT).show();
        }
    }

    private static boolean isTv360Site(Uri page) {
        String host = page.getHost();
        return "tv360.vn".equalsIgnoreCase(host) || "www.tv360.vn".equalsIgnoreCase(host);
    }

    private static boolean isTv360Channel(Uri page) {
        String path = page.getPath();
        return isTv360Site(page) && path != null && path.startsWith("/tv/");
    }

    private static String channelKey(Uri page) {
        if (isTv360Channel(page)) {
            return "tv360.vn" + page.getPath().replaceFirst("/+$", "");
        }
        return page.toString();
    }

    private static String defaultChannelName(Uri page) {
        String segment = page.getLastPathSegment();
        if (TextUtils.isEmpty(segment)) {
            return page.getHost();
        }
        if (isTv360Channel(page) && segment.matches("(?i)[a-z]+[0-9]+[a-z]*")) {
            return segment.toUpperCase(Locale.ROOT);
        }
        return segment.replace('-', ' ').replace('_', ' ');
    }

    private void updateStatus(String message, int color) {
        if (autoScan == null) {
            showStatus(message, color);
        }
    }

    private void showStatus(String message, int color) {
        resultsPanel.forceLayout();
        status.setVisibility(TextUtils.isEmpty(message) ? View.GONE : View.VISIBLE);
        status.setText(message);
        status.setTextColor(color);
    }

    private static boolean isWebUrl(Uri url) {
        return ("https".equalsIgnoreCase(url.getScheme()) || "http".equalsIgnoreCase(url.getScheme()))
            && !TextUtils.isEmpty(url.getHost());
    }

    private static boolean isPlaylist(Uri url) {
        String path = url.getPath();
        return isWebUrl(url) && path != null && path.toLowerCase(Locale.ROOT).endsWith(".m3u8");
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(size);
        return view;
    }

    private Button action(String text, boolean primary) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(primary ? BACKGROUND : MINT);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setBackground(rounded(primary ? MINT : PANEL, primary ? MINT : BORDER));
        return button;
    }

    private GradientDrawable rounded(int fill, int border) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(10));
        drawable.setStroke(dp(1), border);
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void hideFullScreen() {
        if (fullScreenVideo != null) {
            windowRoot.removeView(fullScreenVideo);
            fullScreenVideo = null;
            screen.setVisibility(View.VISIBLE);
            WebChromeClient.CustomViewCallback callback = fullScreenCallback;
            fullScreenCallback = null;
            callback.onCustomViewHidden();
        }
    }

    private void closeBrowser() {
        stopAutoScan(null, MUTED);
        hideFullScreen();
        capturePage = null;
        currentResult = null;
        if (resultPicker != null) {
            resultPicker.dismiss();
        }
        if (nimoLookup != null) {
            nimoLookup.cancel(true);
            nimoLookup = null;
        }
        handler.removeCallbacks(probeMedia);
        handler.removeCallbacks(showTimedOut);
        if (browser != null) {
            WebView closing = browser;
            browser = null;
            browserSlot.removeView(closing);
            closing.destroy();
        }
    }

    @Override public void onBackPressed() {
        if (fullScreenVideo != null) {
            hideFullScreen();
        } else if (autoScan != null) {
            stopAutoScan("Đã dừng dò kênh.", MUTED);
        } else if (browser != null && browser.canGoBack()) {
            browser.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override protected void onPause() {
        stopAutoScan("Đã dừng dò kênh.", MUTED);
        super.onPause();
    }

    @Override protected void onDestroy() {
        closeBrowser();
        nimoWorker.shutdownNow();
        qualityWorker.shutdownNow();
        super.onDestroy();
    }
}
