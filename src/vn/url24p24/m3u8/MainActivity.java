package vn.url24p24.m3u8;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputType;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.MotionEvent;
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
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MainActivity extends Activity {
    private static int BACKGROUND = Color.rgb(16, 24, 21);
    private static int PANEL = Color.rgb(25, 37, 32);
    private static int BORDER = Color.rgb(52, 72, 64);
    private static int TEXT = Color.rgb(241, 251, 246);
    private static int MUTED = Color.rgb(174, 201, 189);
    private static int MINT = Color.rgb(110, 242, 195);
    private static int ALERT = Color.rgb(255, 192, 157);
    private static final int MAX_RESULTS = 40;
    private static final int MAX_QUALITY_LOOKUPS = 6;
    private static final int MAX_VISIBLE_RESULT_ROWS = 5;
    private static final int MAX_BABY_SHARK_STATUS_LINES = 600;
    private static final int COMPACT_BROWSER_HEIGHT = 96;
    private static final int RESULT_ROW_HEIGHT = 46;
    private static final int RESULT_ROW_GAP = 2;
    private static final int RESULT_HANDLE_HEIGHT = 22;
    private static final int RESULT_HANDLE_WIDTH = 48;
    private static final int RESULT_ACTIONS_WIDTH = 48;
    private static final int MOBILE_BUTTON_COLOR = 0xffffd34e;
    private static final int DESKTOP_BUTTON_COLOR = 0xffff9348;
    private static final int PLAY_ICON_COLOR = 0xffb98aff;
    private static final int SETTINGS_BUTTON_COLOR = 0xffc8a7ff;
    private static final String DEFAULT_BROWSER_URL = "https://tv360.vn/";
    private static final String APP_PREFS = "app_settings";
    private static final String APP_LIGHT_THEME = "macos_light_theme";
    private static final String WEB_PREFS = "web_settings";
    private static final String WEB_AUDIO_ENABLED = "web_audio_enabled";
    private static final String WEB_USER_AGENT_MODE = "web_user_agent_mode";
    private static final int UA_SAFARI_MAC = 0;
    private static final int UA_CHROME_PC = 1;
    private static final int UA_FIREFOX_PC = 2;
    private static final int DEFAULT_WEB_USER_AGENT_MODE = UA_CHROME_PC;
    private static final Pattern CHROME_MAJOR_VERSION = Pattern.compile("Chrome/(\\d+)\\.");
    private static final Pattern QUALITY_HEIGHT = Pattern.compile("(\\d{3,4})p");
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
    private static final int MAX_BALONG_CANDIDATES = 3;
    private static final int OPEN_GITHUB_TOKEN_FILE = 201;
    private static final int OVERTHINKING_SCAN = 202;
    private static final int BABY_SHARK_OFF = 0;
    private static final int BABY_SHARK_ON_OPEN = -1;
    private static final int BABY_SHARK_DEFAULT_INTERVAL = 180;
    private static final String BABY_SHARK_PREFS = "baby_shark";
    private static final String BABY_SHARK_INTERVAL = "interval_minutes";
    private static final String BABY_SHARK_ENABLED = "enabled";
    private static final String BABY_SHARK_ALARM_AT = "next_alarm_at";
    private static final String BABY_SHARK_ALARM_TRIGGERED = "alarm_triggered";
    static final String BABY_SHARK_RUN_NEXT_SCAN = "run_next_scan";
    static final String BABY_SHARK_NOTIFICATION_CHANNEL = "url_m3u8_scan_schedule";
    static final int BABY_SHARK_NOTIFICATION_ID = 24017;
    private static final String BABY_SHARK_NOTIFICATION_PROMPTED = "notification_prompted";
    private static final String BABY_SHARK_EXACT_ALARM_PROMPTED = "exact_alarm_prompted";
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
    private static final String PLAY_SOURCE_VIDEO =
        "(() => {"
        + "const videos = document.querySelectorAll('video');"
        + "if (videos.length === 1 && videos[0].paused) videos[0].play().catch(() => {});"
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
        + "const channelId = new URLSearchParams(location.search).get('ch');"
        + "const channels = tv360 && Array.from(document.querySelectorAll('a[href][aria-label]'))"
        + ".filter(link => link.origin === location.origin && link.pathname.startsWith('/tv/')"
        + " && new URLSearchParams(link.search).get('ch') === channelId);"
        + "const channel = tv360 && (channels.find(link => link.pathname === location.pathname)"
        + " || channelId && channels[0]);"
        + "const name = tv360 ? (channel ? channel.getAttribute('aria-label') : '') : document.title;"
        + "const text = tv360Site && document.body"
        + " ? document.body.innerText.toLowerCase().replace(/\\s+/g, ' ') : '';"
        + "const unsupported = text.includes('nội dung chưa hỗ trợ xem trên nền tảng')"
        + " && text.includes('tải app tv360');"
        + "const videos = Array.from(document.querySelectorAll(tv360"
        + " ? '#tv360-video-player video, #videojs-wrapper video, video#tv360-video-player' : 'video'));"
        + "const active = videos.filter(video => !video.paused && !video.ended && video.readyState >= 2);"
        + "const playing = tv360 ? active.length > 0 : videos.length === 1 && active.length === 1;"
        + "const activeSrc = !tv360 && playing ? active[0].currentSrc : '';"
        + "return [location.href, name, unsupported, playing, document.title, activeSrc, ...urls];"
        + "})()";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, ChannelResult> channelResults = new HashMap<>();
    private final ArrayList<ResultItem> resultItems = new ArrayList<>();
    private long nextResultId;
    private ChannelResult currentResult;
    private final ExecutorService nimoWorker = Executors.newSingleThreadExecutor();
    private final ExecutorService qualityWorker = new ThreadPoolExecutor(2, 2, 0, TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(24), new ThreadPoolExecutor.DiscardOldestPolicy());
    private final ExecutorService maintenanceWorker = Executors.newSingleThreadExecutor();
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
    private FrameLayout resultsHandleSlot;
    private ListView resultsList;
    private ResultsAdapter resultsAdapter;
    private int resultsPanelHeight;
    private float resultsDragStartY;
    private int resultsDragStartHeight;
    private boolean resultsDragging;
    private ProgressBar progress;
    private EditText address;
    private boolean desktopMode = true;
    private Button autoScanButton;
    private Button babySharkButton;
    private boolean maintenanceBusy;
    private EditText gitHubTokenField;
    private String gitHubSchoolToken;
    private long tokenFileReadNumber;
    private TvScan autoScan;
    private String capturePage;
    private volatile long captureVersion;
    private AlertDialog resultPicker;
    private AlertDialog browserPopup;
    private WebView browserPopupView;
    private boolean pageFailed;
    private boolean openedPage;
    private boolean activityResumed;
    private boolean babySharkSessionStarted;
    private boolean babySharkRun;
    private boolean babySharkManualRun;
    private boolean hideManualResultsAfterBabyShark;
    private int babySharkScanId;
    private boolean babySharkScanHandled;
    private int babySharkProgressScanId;
    private boolean[] babySharkScanProgressReported = new boolean[0];
    private LinearLayout babySharkPanel;
    private AlertDialog updatedM3uDialog;
    private TextView babySharkStatusView;
    private ScrollView babySharkStatusScroll;
    private TextView babySharkCountdownView;
    private Button babySharkBeginButton;
    private Button babySharkStopButton;
    private FrameLayout babySharkBeginSlot;
    private Button babySharkTimeButton;
    private Button babySharkResultButton;
    private final ArrayList<String> babySharkStatusLog = new ArrayList<>();
    private final ArrayList<Integer> babySharkStatusColors = new ArrayList<>();
    private long babySharkNextRunAt;
    private long babySharkRunStartedAt;
    private ForLongReport lastBabySharkReport;
    private String lastBabySharkResult;
    private int lastBabySharkResultColor = MUTED;
    private boolean runNextBabySharkFromNotification;
    private static MainActivity foregroundActivity;

    private final Runnable babySharkTick = () -> {
        if (!activityResumed || isFinishing() || isDestroyed()) {
            return;
        }
        runBabySharkNow(false);
    };

    private final Runnable babySharkCountdownTick = new Runnable() {
        @Override public void run() {
            updateBabySharkCountdown();
            if (activityResumed && babySharkNextRunAt > 0) {
                handler.postDelayed(this, 1000);
            }
        }
    };

    private final Runnable babySharkScanObserver = () -> {
        if (!babySharkRun || babySharkScanHandled) {
            return;
        }
        M3uCheckService.Scan scan = M3uCheckService.latestScan();
        if (scan == null || scan.id != babySharkScanId) {
            return;
        }
        appendBabySharkScanProgress(scan);
        if (scan.running) {
            return;
        }
        babySharkScanHandled = true;
        if (scan.error != null || scan.cancelled) {
            finishBabyShark("URL m3u8 Scan không hoàn tất Dò kênh: "
                + (TextUtils.isEmpty(scan.error) ? "đã bị dừng." : scan.error), ALERT);
            return;
        }
        appendBabySharkStatus("Dò kênh hoàn tất: " + scan.passed + " OK, " + scan.failed
            + " kênh lỗi. Đang tải balance.json và idkey.tsv…", MUTED);
        maintenanceWorker.execute(() -> {
            try {
                PlaylistMaintenance.Balance balance = PlaylistMaintenance.loadBalance(this);
                if (balance.failures.isEmpty()) {
                    completeBabySharkWithoutTunning(balance.sourceUrl, Collections.emptyList(), null);
                    return;
                }
                List<PlaylistMaintenance.Failure> failures = balance.failures;
                if (failures.stream().anyMatch(failure -> failure.tvgId == null)) {
                    failures = PlaylistMaintenance.recoverTvgIds(loadRepairPlaylist(balance.sourceUrl), failures);
                }
                Tv360ChannelIndex reference = Tv360Reference.loadIndex();
                TvScan repairScan = buildBaLongScan(balance.sourceUrl, failures, reference);
                if (repairScan.channels.isEmpty()) {
                    completeBabySharkWithoutTunning(balance.sourceUrl, failures, reference);
                    return;
                }
                runOnUiThread(() -> {
                    if (!babySharkRun || !activityResumed || isFinishing() || isDestroyed()) {
                        return;
                    }
                    startBaLongScan(repairScan);
                });
            } catch (IOException error) {
                finishBabyShark("URL m3u8 Scan không đọc được dữ liệu Tunning: " + error.getMessage(), ALERT);
            }
        });
    };

    private void appendBabySharkScanProgress(M3uCheckService.Scan scan) {
        if (scan.channels == null || scan.channels.isEmpty()) {
            return;
        }
        if (babySharkProgressScanId != scan.id
            || babySharkScanProgressReported.length != scan.channels.size()) {
            babySharkProgressScanId = scan.id;
            babySharkScanProgressReported = new boolean[scan.channels.size()];
        }
        for (int index = 0; index < scan.channels.size(); index++) {
            if (babySharkScanProgressReported[index] || scan.results[index] == null) {
                continue;
            }
            M3uProbe.CheckResult result = scan.results[index];
            boolean passed = result.failure == null;
            appendBabySharkStatus(scan.channels.get(index).name + " : "
                + (passed ? "✓ OK" : "✕ NO"), passed ? MINT : ALERT);
            babySharkScanProgressReported[index] = true;
        }
    }

    private static final class ScanChannel {
        final String name;
        final String url;
        final String pageKey;
        final String channelId;
        final String host;
        final String referenceKey;

        ScanChannel(String name, String url, String pageKey) {
            this(name, url, pageKey, null);
        }

        ScanChannel(String name, String url, String pageKey, String referenceKey) {
            this.name = name;
            this.url = url;
            this.pageKey = pageKey;
            Uri page = Uri.parse(url);
            this.channelId = isTv360Channel(page) ? page.getQueryParameter("ch") : null;
            this.host = isTv360Site(page) ? "tv360.vn" : page.getHost().toLowerCase(Locale.ROOT);
            this.referenceKey = referenceKey;
        }
    }

    private static final class TvScan {
        final ArrayList<ScanChannel> channels = new ArrayList<>();
        final Set<String> previousUrls = new HashSet<>();
        int index;
        int found;
        Runnable timer;
        Runnable fallback;
        Repair repair;

        ScanChannel target() {
            return index < channels.size() ? channels.get(index) : null;
        }
    }

    private static final class Repair {
        final String sourceUrl;
        final List<PlaylistMaintenance.Failure> failures;
        final Tv360ChannelIndex reference;
        final List<PlaylistMaintenance.Failure> unmatched = new ArrayList<>();
        final Map<String, PlaylistMaintenance.Replacement> replacements = new HashMap<>();
        final Set<String> tested = new HashSet<>();
        final Set<String> rateLimitedHosts = new HashSet<>();
        final Set<ScanChannel> reportedSources = new HashSet<>();
        final ArrayList<CandidateChoice> validCandidates = new ArrayList<>();
        ScanChannel activeTarget;
        String expectedPage;
        Future<?> candidateCheck;

        Repair(String sourceUrl, List<PlaylistMaintenance.Failure> failures, Tv360ChannelIndex reference) {
            this.sourceUrl = sourceUrl;
            this.failures = failures;
            this.reference = reference;
        }
    }

    private static final class CandidateChoice {
        final String url;
        final String quality;
        final int score;

        CandidateChoice(String url, String quality) {
            this.url = url;
            this.quality = quality;
            this.score = qualityScore(quality);
        }
    }

    private static int qualityScore(String quality) {
        if (TextUtils.isEmpty(quality)) {
            return 0;
        }
        Matcher matcher = QUALITY_HEIGHT.matcher(quality);
        int best = 0;
        while (matcher.find()) {
            try {
                best = Math.max(best, Integer.parseInt(matcher.group(1)));
            } catch (NumberFormatException ignored) {
                // Ignore malformed quality labels.
            }
        }
        return best;
    }

    private static final class ChannelResult {
        final String pageKey;
        final String pageUrl;
        final ArrayList<String> playlists = new ArrayList<>();
        final Set<String> pagePlaylists = new HashSet<>();
        final Map<String, String> qualities = new HashMap<>();
        String name;
        String playerName = "";
        String activeSource = "";
        String failureReason;
        boolean playbackObserved;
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
            long version = captureVersion;
            current.evaluateJavascript(READ_MEDIA_URLS, json -> {
                if (current != browser || version != captureVersion || json == null || json.equals("null")) {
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
                    TvScan scan = autoScan;
                    if (scan != null && scan.repair != null && !isCurrentScanTarget(scan)) {
                        return;
                    }
                    String name = snapshot.optString(1);
                    if (scan != null && scan.repair != null) {
                        Tv360ChannelIndex reference = scan.repair.reference;
                        if (openedPage && reference.resolvePlayerName(name) == null) {
                            String title = snapshot.optString(4);
                            if (name.isEmpty() || reference.resolvePlayerName(title) != null) {
                                name = title;
                            }
                        }
                        currentResult.playerName = name.trim();
                    }
                    if (name != null && (scan == null || scan.repair == null || scan.target().channelId != null)) {
                        updateChannelName(name);
                    }
                    if (snapshot.optBoolean(2)) {
                        reportUnsupportedPlatform();
                        return;
                    }
                    boolean repair = scan != null && scan.repair != null;
                    if (repair) {
                        boolean playing = snapshot.optBoolean(3);
                        currentResult.playbackObserved = playing
                            || (scan.target().channelId != null && currentResult.playbackObserved);
                        currentResult.activeSource = snapshot.optString(5);
                    }
                    for (int index = 6; index < snapshot.length(); index++) {
                        String url = snapshot.optString(index);
                        addPlaylist(url);
                        if (repair && currentResult.playlists.contains(url)) {
                            currentResult.pagePlaylists.add(url);
                        }
                    }
                    if (scan != null && scan.repair != null && openedPage && isCurrentScanTarget(scan)) {
                        checkBaLongPage(scan, current);
                    } else if (scan != null && scan.repair == null && isCurrentScanTarget(scan) && !hasCurrentPlaylist()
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

    private void completeBabySharkWithoutTunning(String sourceUrl,
        List<PlaylistMaintenance.Failure> failures, Tv360ChannelIndex reference) throws IOException {
        M3uProbe.Playlist source = loadRepairPlaylist(sourceUrl);
        PlaylistMaintenance.Rewrite draft = PlaylistMaintenance.rewrite(source, failures,
            Collections.emptyMap(), reference);
        String revision = PlaylistMaintenance.SOURCE_URL.equals(sourceUrl)
            ? GitHubPlaylist.sourceRevision(source.text) : "";
        completeBabyShark(ForLongReport.from(failures.size(), draft, revision, reference));
    }

    private final Runnable showTimedOut = () -> {
        if (!hasCurrentPlaylist() && !pageFailed) {
            updateStatus("Chưa thấy M3U8. Bấm phát hoặc thử bật chế độ máy tính rồi mở lại.", MUTED);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        applyThemePalette(isMacOsLightTheme());
        applyThemeWindowColors();
        runNextBabySharkFromNotification = getIntent().getBooleanExtra(
            BABY_SHARK_RUN_NEXT_SCAN, false);
        resetStaleBabySharkSchedule();
        M3uCheckService.observe(babySharkScanObserver);
        buildScreen();
        address.setText(DEFAULT_BROWSER_URL);
        promptBabySharkNotificationsOnFirstOpen();
    }

    private boolean isMacOsLightTheme() {
        return getSharedPreferences(APP_PREFS, MODE_PRIVATE)
            .getBoolean(APP_LIGHT_THEME, false);
    }

    private void saveMacOsLightTheme(boolean enabled) {
        getSharedPreferences(APP_PREFS, MODE_PRIVATE)
            .edit().putBoolean(APP_LIGHT_THEME, enabled).apply();
    }

    private static void applyThemePalette(boolean light) {
        if (light) {
            BACKGROUND = Color.rgb(245, 247, 250);
            PANEL = Color.rgb(255, 255, 255);
            BORDER = Color.rgb(205, 213, 224);
            TEXT = Color.rgb(28, 36, 48);
            MUTED = Color.rgb(91, 105, 123);
            MINT = Color.rgb(0, 145, 105);
            ALERT = Color.rgb(190, 73, 49);
        } else {
            BACKGROUND = Color.rgb(16, 24, 21);
            PANEL = Color.rgb(25, 37, 32);
            BORDER = Color.rgb(52, 72, 64);
            TEXT = Color.rgb(241, 251, 246);
            MUTED = Color.rgb(174, 201, 189);
            MINT = Color.rgb(110, 242, 195);
            ALERT = Color.rgb(255, 192, 157);
        }
    }

    private void applyThemeWindowColors() {
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        int flags = 0;
        if (isMacOsLightTheme() && Build.VERSION.SDK_INT >= 23) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        if (isMacOsLightTheme() && Build.VERSION.SDK_INT >= 26) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    private void promptBabySharkNotificationsOnFirstOpen() {
        ensureBabySharkNotificationChannel();
        SharedPreferences preferences = babySharkPreferences();
        if (preferences.getBoolean(BABY_SHARK_NOTIFICATION_PROMPTED, false)) {
            return;
        }
        preferences.edit().putBoolean(BABY_SHARK_NOTIFICATION_PROMPTED, true).apply();
        handler.postDelayed(this::requestBabySharkNotificationPermission, 350);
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
        String appName = getApplicationInfo().loadLabel(getPackageManager()).toString();
        Button exit = action(appName, false);
        exit.setPadding(dp(5), 0, dp(5), 0);
        exit.setTextSize(17);
        exit.setTextColor(TEXT);
        exit.setSingleLine(true);
        exit.setEllipsize(TextUtils.TruncateAt.END);
        exit.setContentDescription(appName + ", đóng ứng dụng");
        Drawable appIcon = getApplicationInfo().loadIcon(getPackageManager());
        appIcon.setBounds(0, 0, dp(30), dp(30));
        exit.setCompoundDrawables(appIcon, null, null, null);
        exit.setCompoundDrawablePadding(dp(8));
        exit.setOnClickListener(view -> {
            M3uCheckService.stopCheck(this);
            stopBabySharkScheduleAndAlarm();
            finishAndRemoveTask();
        });
        FrameLayout titleSlot = new FrameLayout(this);
        titleSlot.addView(exit, new FrameLayout.LayoutParams(-2, dp(44)));
        topBar.addView(titleSlot, new LinearLayout.LayoutParams(0, -2, 1f));

        babySharkButton = addToolbarAction(topBar, "Cài đặt", this::openBabySharkSettings);
        babySharkButton.setTextColor(isMacOsLightTheme()
            ? Color.rgb(18, 35, 58) : BACKGROUND);
        babySharkButton.setBackground(rounded(SETTINGS_BUTTON_COLOR, SETTINGS_BUTTON_COLOR));
        updateBabySharkButton();
        babySharkPanel = buildBabySharkPanel();
        // Keep ACTION between the app title and the settings button.
        babySharkPanel.removeView(babySharkBeginSlot);
        FrameLayout.LayoutParams beginParams = (FrameLayout.LayoutParams) babySharkBeginButton.getLayoutParams();
        beginParams.height = dp(44);
        beginParams.leftMargin = 0;
        beginParams.rightMargin = 0;
        babySharkBeginButton.setLayoutParams(beginParams);
        babySharkBeginButton.setTextSize(16);
        LinearLayout.LayoutParams actionSlotParams = new LinearLayout.LayoutParams(0, dp(44), 1f);
        actionSlotParams.leftMargin = dp(4);
        actionSlotParams.rightMargin = dp(4);
        topBar.addView(babySharkBeginSlot, 1, actionSlotParams);
        addBrowserAddressRow(controls);
        screen.addView(babySharkPanel, new LinearLayout.LayoutParams(-1, -2));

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

        resultsPanel = new LinearLayout(this) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                if (resultsPanelHeight > 0) {
                    super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(
                        resultsPanelHeight, MeasureSpec.EXACTLY));
                    return;
                }
                int rows = Math.min(resultItems.size(), MAX_VISIBLE_RESULT_ROWS);
                int gap = dp(RESULT_ROW_GAP);
                int rowHeight = dp(RESULT_ROW_HEIGHT);
                int handleHeight = dp(RESULT_HANDLE_HEIGHT);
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
                int height = rows == 0 ? 0 : padding + handleHeight + rows * rowHeight + (rows - 1) * gap;
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
            }
        };
        resultsPanel.setOrientation(LinearLayout.VERTICAL);
        resultsPanel.setVisibility(View.GONE);
        resultsPanel.setPadding(dp(12), 0, dp(12), dp(5));
        screen.addView(resultsPanel, new LinearLayout.LayoutParams(-1, -2));

        resultsHandleSlot = new FrameLayout(this);
        resultsHandleSlot.setContentDescription("Kéo để thu gọn hoặc mở rộng danh sách link M3U8");
        View resultsHandle = new View(this);
        resultsHandle.setBackground(rounded(MUTED, MUTED));
        FrameLayout.LayoutParams handleParams = new FrameLayout.LayoutParams(
            dp(RESULT_HANDLE_WIDTH), dp(3), Gravity.CENTER);
        resultsHandleSlot.addView(resultsHandle, handleParams);
        resultsHandleSlot.setOnTouchListener(this::onResultsHandleTouch);
        resultsPanel.addView(resultsHandleSlot, new LinearLayout.LayoutParams(-1, dp(RESULT_HANDLE_HEIGHT)));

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

    private boolean onResultsHandleTouch(View view, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                resultsDragStartY = event.getRawY();
                resultsDragStartHeight = resultsPanel.getHeight();
                resultsDragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float distance = resultsDragStartY - event.getRawY();
                if (!resultsDragging && Math.abs(distance) < dp(6)) {
                    return true;
                }
                resultsDragging = true;
                setResultsPanelHeight(resultsDragStartHeight + Math.round(distance));
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!resultsDragging && event.getActionMasked() == MotionEvent.ACTION_UP) {
                    int minimum = minimumResultsPanelHeight();
                    int maximum = maximumResultsPanelHeight();
                    setResultsPanelHeight(resultsPanel.getHeight() <= minimum + dp(8) ? maximum : minimum);
                }
                resultsDragging = false;
                view.performClick();
                return true;
            default:
                return true;
        }
    }

    private void setResultsPanelHeight(int height) {
        int minimum = minimumResultsPanelHeight();
        int maximum = Math.max(minimum, maximumResultsPanelHeight());
        resultsPanelHeight = Math.max(minimum, Math.min(height, maximum));
        if (resultsList != null) {
            resultsList.setVisibility(resultsPanelHeight <= minimum ? View.GONE : View.VISIBLE);
        }
        resultsPanel.requestLayout();
    }

    private int minimumResultsPanelHeight() {
        return dp(RESULT_HANDLE_HEIGHT + 5);
    }

    private int maximumResultsPanelHeight() {
        if (screen == null || screen.getHeight() <= 0) {
            return dp(RESULT_HANDLE_HEIGHT + RESULT_ROW_HEIGHT * MAX_VISIBLE_RESULT_ROWS + 5
                + RESULT_ROW_GAP * (MAX_VISIBLE_RESULT_ROWS - 1));
        }
        int reserved = dp(COMPACT_BROWSER_HEIGHT);
        return Math.max(minimumResultsPanelHeight(), screen.getHeight() * 2 / 3 - reserved);
    }

    private Button addToolbarAction(LinearLayout bar, String text, Runnable onClick) {
        Button button = action(text, false);
        button.setPadding(dp(6), 0, dp(6), 0);
        button.setTextSize(12);
        button.setSingleLine(true);
        button.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(44));
        params.leftMargin = bar.getChildCount() == 0 ? 0 : dp(4);
        bar.addView(button, params);
        button.setOnClickListener(view -> onClick.run());
        return button;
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

    private void updateBrowserModeSettingButton(Button button) {
        button.setText(desktopMode
            ? "Yêu cầu trang web cho máy tính: Bật"
            : "Yêu cầu trang web cho máy tính: Tắt");
        button.setContentDescription(desktopMode
            ? "Đang yêu cầu trang web cho máy tính, chạm để tắt"
            : "Đang dùng giao diện Mobile, chạm để yêu cầu trang web cho máy tính");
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

    private void openOverThinking() {
        if (autoScan != null && autoScan.repair != null) {
            stopAutoScan("Đã dừng Tunning.", MUTED);
            return;
        }
        if (maintenanceBusy || autoScan != null) {
            Toast.makeText(this, "Hãy đợi thao tác hiện tại hoàn tất.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (M3uCheckService.isChecking()) {
            openOverThinkingScanner();
            return;
        }
        EditText field = urlField("Dán link danh sách M3U", "Link danh sách M3U");
        field.setText(PlaylistMaintenance.SOURCE_URL);
        field.setSelectAllOnFocus(true);

        TextView history = label("Nhấn để xem kết quả kiểm tra trước đó", 14, MINT);
        history.setGravity(Gravity.CENTER_VERTICAL);
        history.setMinHeight(dp(48));
        history.setFocusable(true);
        history.setPaintFlags(history.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setFocusableInTouchMode(true);
        content.setPadding(dp(20), dp(12), dp(20), dp(4));
        content.addView(field, new LinearLayout.LayoutParams(-1, dp(48)));
        content.addView(history, new LinearLayout.LayoutParams(-1, -2));

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Dò kênh")
            .setView(content)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("OK", null)
            .create();
        history.setOnClickListener(view -> openStoredCheckReport(dialog));
        Runnable submit = () -> {
            if (maintenanceBusy) {
                return;
            }
            String input = readAddress(field);
            if (input == null) {
                return;
            }
            dialog.dismiss();
            M3uCheckService.startOverThinking(this, PlaylistMaintenance.canonicalSourceUrl(input));
            openOverThinkingScanner();
        };
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(view -> submit.run()));
        submitOnGo(field, submit);
        content.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        dialog.show();
    }

    private void openBabySharkSettings() {
        int current = babySharkInterval();
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(12));

        TextView title = label("Cài đặt URL m3u8 Scan", 19, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setPadding(dp(4), 0, dp(4), dp(10));
        content.addView(title, new LinearLayout.LayoutParams(-1, -2));

        Button time = action("Chu trình Scan: " + babySharkLabel(current), false);
        time.setContentDescription("Cài Chu trình Scan, " + babySharkLabel(current));
        time.setEnabled(!babySharkRun);
        if (babySharkRun) {
            time.setContentDescription("Không thể đổi Chu trình Scan khi đang chạy");
        }
        Button theme = action(isMacOsLightTheme()
            ? "Giao diện: MacOS sáng"
            : "Giao diện: Xanh quân đội", false);
        theme.setContentDescription(isMacOsLightTheme()
            ? "Đang dùng giao diện MacOS sáng, chạm để đổi"
            : "Đang dùng giao diện Xanh quân đội, chạm để bật giao diện MacOS sáng");
        Button browserMode = action("Yêu cầu trang web cho máy tính", false);
        updateBrowserModeSettingButton(browserMode);
        Button userAgent = action("Trình duyệt: " + webUserAgentLabel(), false);
        userAgent.setContentDescription("User-Agent: " + webUserAgentLabel());
        Button audio = action(webAudioEnabled() ? "Âm thanh Web: Bật" : "Âm thanh Web: Tắt", false);
        audio.setContentDescription(webAudioEnabled()
            ? "Âm thanh Web đang bật, chạm để tắt"
            : "Âm thanh Web đang tắt, chạm để bật");
        Button token = action("Nhập token GitHub", false);
        token.setContentDescription("Nhập token GitHub");
        Button[] settingsButtons = {time, theme, browserMode, userAgent, audio, token};
        for (Button setting : settingsButtons) {
            content.addView(setting, new LinearLayout.LayoutParams(-1, dp(46)));
            if (setting != token) {
                Space gap = new Space(this);
                content.addView(gap, new LinearLayout.LayoutParams(1, dp(6)));
            }
        }
        Space footerGap = new Space(this);
        content.addView(footerGap, new LinearLayout.LayoutParams(1, dp(8)));
        Button close = action("Đóng", false);
        content.addView(close, new LinearLayout.LayoutParams(-1, dp(42)));

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(content)
            .create();
        close.setOnClickListener(view -> dialog.dismiss());
        time.setOnClickListener(view -> openBabySharkTimeSettings(time));
        theme.setOnClickListener(view -> {
            if (babySharkRun || maintenanceBusy) {
                Toast.makeText(this, "Hãy đổi giao diện khi chu trình đã dừng.",
                    Toast.LENGTH_SHORT).show();
                return;
            }
            saveMacOsLightTheme(!isMacOsLightTheme());
            dialog.dismiss();
            recreate();
        });
        browserMode.setOnClickListener(view -> {
            desktopMode = !desktopMode;
            updateBrowserModeSettingButton(browserMode);
            if (capturePage != null) {
                openPage(capturePage);
            }
            dialog.dismiss();
        });
        userAgent.setOnClickListener(view -> openWebUserAgentSettings(userAgent));
        audio.setOnClickListener(view -> {
            boolean enabled = !webAudioEnabled();
            saveWebAudioEnabled(enabled);
            audio.setText(enabled ? "Âm thanh Web: Bật" : "Âm thanh Web: Tắt");
            audio.setContentDescription(enabled
                ? "Âm thanh Web đang bật, chạm để tắt"
                : "Âm thanh Web đang tắt, chạm để bật");
            dialog.dismiss();
        });
        token.setOnClickListener(view -> askBabySharkToken(babySharkInterval(), false, false));
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(rounded(BACKGROUND, BORDER));
            dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f),
                WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private LinearLayout buildBabySharkPanel() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setFocusableInTouchMode(true);
        content.setPadding(dp(12), dp(4), dp(12), dp(8));

        LinearLayout countdownRow = new LinearLayout(this);
        countdownRow.setGravity(Gravity.CENTER_VERTICAL);
        babySharkCountdownView = label("Lịch đang tắt.", 13, MINT);
        babySharkCountdownView.setGravity(Gravity.CENTER);
        babySharkCountdownView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        babySharkCountdownView.setBackground(rounded(PANEL, BORDER));
        babySharkCountdownView.setPadding(dp(8), dp(7), dp(8), dp(7));
        babySharkCountdownView.setVisibility(View.GONE);
        countdownRow.addView(babySharkCountdownView, new LinearLayout.LayoutParams(0, dp(44), 1f));
        babySharkStopButton = action("STOP", false);
        babySharkStopButton.setTextSize(16);
        babySharkStopButton.setTextColor(Color.rgb(190, 45, 40));
        babySharkStopButton.setBackground(rounded(MOBILE_BUTTON_COLOR, Color.rgb(70, 180, 95)));
        babySharkStopButton.setContentDescription("STOP, dừng chu trình URL m3u8 Scan");
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(dp(76), dp(44));
        stopParams.leftMargin = dp(6);
        countdownRow.addView(babySharkStopButton, stopParams);
        content.addView(countdownRow, new LinearLayout.LayoutParams(-1, -2));

        babySharkStatusScroll = new ScrollView(this);
        babySharkStatusScroll.setBackground(rounded(PANEL, BORDER));
        babySharkStatusScroll.setPadding(dp(12), dp(8), dp(12), dp(8));
        babySharkStatusView = label("Chưa chạy URL m3u8 Scan.", 12, MUTED);
        babySharkStatusView.setTypeface(Typeface.MONOSPACE);
        babySharkStatusView.setTextIsSelectable(true);
        babySharkStatusScroll.addView(babySharkStatusView, new ScrollView.LayoutParams(-1, -2));
        babySharkStatusScroll.setVisibility(View.GONE);
        content.addView(babySharkStatusScroll, new LinearLayout.LayoutParams(-1, dp(132)));

        babySharkBeginSlot = new FrameLayout(this);
        FrameLayout beginSlot = babySharkBeginSlot;
        babySharkBeginButton = new Button(this);
        Button begin = babySharkBeginButton;
        begin.setTextSize(27);
        begin.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        begin.setText("ACTION");
        begin.setTextColor(Color.rgb(210, 45, 40));
        begin.setGravity(Gravity.CENTER);
        begin.setAllCaps(false);
        begin.setBackground(rounded(MOBILE_BUTTON_COLOR, Color.rgb(70, 180, 95)));
        begin.setContentDescription("ACTION, bắt đầu chu trình URL m3u8 Scan");
        FrameLayout.LayoutParams beginParams = new FrameLayout.LayoutParams(-1, dp(66), Gravity.CENTER);
        beginParams.leftMargin = dp(3);
        beginParams.rightMargin = dp(3);
        beginSlot.addView(begin, beginParams);
        content.addView(beginSlot, new LinearLayout.LayoutParams(-1, dp(78)));

        babySharkResultButton = action("Xem kết quả vừa chạy xong", false);
        babySharkResultButton.setVisibility(View.GONE);
        babySharkResultButton.setContentDescription("Xem kết quả URL m3u8 Scan vừa chạy");
        content.addView(babySharkResultButton, new LinearLayout.LayoutParams(-1, dp(44)));

        begin.setOnClickListener(view -> toggleBabySharkBegin());
        babySharkStopButton.setOnClickListener(view -> toggleBabySharkBegin());
        babySharkResultButton.setOnClickListener(view -> showLastBabySharkResult());
        refreshBabySharkStatusView();
        updateBabySharkCountdown();
        updateBabySharkButton();
        return content;
    }

    private void toggleBabySharkBegin() {
        if (babySharkRun) {
            if (babySharkEnabled()) {
                saveBabySharkEnabled(false);
            }
            stopBabyShark("Đã dừng URL m3u8 Scan.", MUTED);
        } else if (babySharkEnabled()) {
            saveBabySharkEnabled(false);
            stopBabyShark("Đã dừng URL m3u8 Scan.", MUTED);
        } else {
            beginBabySharkSchedule();
        }
    }

    private void beginBabySharkSchedule() {
        int interval = babySharkInterval();
        if (interval == BABY_SHARK_OFF) {
            appendBabySharkStatus("Hãy chọn thời gian trước khi bấm ACTION.", ALERT);
            return;
        }
        if (!hasStoredGitHubToken()) {
            askBabySharkToken(interval, true, true);
            return;
        }
        saveBabySharkInterval(interval);
        saveBabySharkEnabled(true);
        appendBabySharkStatus("Đã bật lịch " + babySharkLabel(interval) + ".", MINT);
        runBabySharkNow(true);
    }

    private void runBabySharkManually() {
        appendBabySharkStatus("Bắt đầu Dò kênh thủ công.", MINT);
        babySharkManualRun = true;
        runBabySharkNow(false, false);
    }

    private void openBabySharkTimeSettings(Button display) {
        if (babySharkRun) {
            Toast.makeText(this, "Không thể đổi thời gian khi chu trình đang chạy.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] choices = {"Mỗi 5 phút", "Mỗi 1 giờ", "Mỗi 3 giờ", "Mỗi 6 giờ", "Mỗi 12 giờ"};
        int current = babySharkInterval();
        int checked = 2;
        int[] minutes = {5, 60, 180, 360, 720};
        for (int index = 0; index < minutes.length; index++) {
            if (current == minutes[index]) {
                checked = index;
                break;
            }
        }
        final int[] selected = {checked};
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(10));
        TextView title = label("Thời gian URL m3u8 Scan", 19, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setPadding(dp(4), 0, dp(4), dp(10));
        content.addView(title, new LinearLayout.LayoutParams(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(content)
            .create();
        Button[] optionButtons = new Button[choices.length];
        Runnable refreshOptions = () -> {
            for (int index = 0; index < optionButtons.length; index++) {
                Button option = optionButtons[index];
                boolean active = index == selected[0];
                option.setTextColor(active ? BACKGROUND : MINT);
                option.setBackground(rounded(active ? MINT : PANEL, active ? MINT : BORDER));
            }
        };
        for (int index = 0; index < choices.length; index++) {
            final int choice = index;
            Button option = action(choices[index], false);
            option.setTextSize(15);
            option.setGravity(Gravity.CENTER);
            option.setContentDescription("Chọn " + choices[index]);
            optionButtons[index] = option;
            content.addView(option, new LinearLayout.LayoutParams(-1, dp(44)));
            if (index + 1 < choices.length) {
                Space gap = new Space(this);
                content.addView(gap, new LinearLayout.LayoutParams(1, dp(6)));
            }
            option.setOnClickListener(view -> {
                selected[0] = choice;
                int interval = minutes[choice];
                saveBabySharkInterval(interval);
                display.setText("Chu trình Scan: " + babySharkLabel(interval));
                display.setContentDescription("Cài Chu trình Scan, " + babySharkLabel(interval));
                if (!babySharkRun) {
                    scheduleBabySharkTick();
                }
                refreshOptions.run();
                dialog.dismiss();
            });
        }
        Space footerGap = new Space(this);
        content.addView(footerGap, new LinearLayout.LayoutParams(1, dp(8)));
        Button close = action("Đóng", false);
        content.addView(close, new LinearLayout.LayoutParams(-1, dp(42)));
        close.setOnClickListener(view -> dialog.dismiss());
        refreshOptions.run();
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(rounded(BACKGROUND, BORDER));
            dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.9f),
                WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private void askBabySharkToken(int interval, boolean startAfterSave, boolean enableSchedule) {
        EditText field = new EditText(this);
        field.setHint("Token GitHub");
        field.setTextColor(TEXT);
        field.setHintTextColor(MUTED);
        field.setPadding(dp(12), 0, dp(12), 0);
        field.setBackground(rounded(PANEL, BORDER));
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView title = label("Token cho URL m3u8 Scan", 19, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setPadding(dp(4), 0, dp(4), dp(8));
        content.addView(title, new LinearLayout.LayoutParams(-1, -2));
        TextView message = label("Nhập token GitHub có quyền Contents: Read and write. "
            + "Token sẽ được lưu mã hóa trên thiết bị để URL m3u8 Scan tự cập nhật TVThanhTho.m3u.",
            13, MUTED);
        message.setPadding(dp(4), 0, dp(4), dp(10));
        content.addView(message, new LinearLayout.LayoutParams(-1, -2));
        content.addView(field, new LinearLayout.LayoutParams(-1, dp(46)));
        Space gap = new Space(this);
        content.addView(gap, new LinearLayout.LayoutParams(1, dp(10)));
        Button save = action(startAfterSave ? "Lưu và START" : "Lưu token", true);
        Button school = action("Nhập school.txt", false);
        Button cancel = action("Hủy", false);
        save.setTextColor(Color.rgb(210, 45, 40));
        save.setBackground(rounded(MOBILE_BUTTON_COLOR, Color.rgb(70, 180, 95)));
        school.setTextColor(Color.rgb(18, 35, 58));
        school.setBackground(rounded(SETTINGS_BUTTON_COLOR, SETTINGS_BUTTON_COLOR));
        content.addView(save, new LinearLayout.LayoutParams(-1, dp(44)));
        Space actionGap = new Space(this);
        content.addView(actionGap, new LinearLayout.LayoutParams(1, dp(6)));
        LinearLayout secondaryActions = new LinearLayout(this);
        secondaryActions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams schoolParams = new LinearLayout.LayoutParams(0, dp(44), 1f);
        schoolParams.rightMargin = dp(3);
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(0, dp(44), 1f);
        cancelParams.leftMargin = dp(3);
        secondaryActions.addView(school, schoolParams);
        secondaryActions.addView(cancel, cancelParams);
        content.addView(secondaryActions, new LinearLayout.LayoutParams(-1, dp(44)));
        AlertDialog dialog = new AlertDialog.Builder(this).setView(content).create();
        gitHubTokenField = field;
        gitHubSchoolToken = null;
        dialog.setOnDismissListener(ignored -> {
            if (gitHubTokenField == field) {
                gitHubTokenField = null;
                gitHubSchoolToken = null;
            }
        });
        dialog.show();
        school.setOnClickListener(view -> chooseGitHubTokenFile());
        cancel.setOnClickListener(view -> dialog.dismiss());
        save.setOnClickListener(view -> {
            String token = field.getText().toString().trim();
            if (!token.matches("[!-~]+")) {
                field.setError("Hãy nhập token GitHub hợp lệ.");
                return;
            }
            save.setEnabled(false);
            field.setEnabled(false);
            boolean fromSchoolFile = token.equals(gitHubSchoolToken);
            maintenanceWorker.execute(() -> {
                try {
                    GitHubTokenStore.save(this, token, fromSchoolFile);
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            dialog.dismiss();
                            if (enableSchedule) {
                                saveBabySharkInterval(interval);
                                saveBabySharkEnabled(true);
                            }
                            appendBabySharkStatus(startAfterSave
                                ? "Đã lưu token. URL m3u8 Scan bắt đầu chạy." : "Đã lưu token URL m3u8 Scan.", MINT);
                            if (startAfterSave) {
                                runBabySharkNow(true);
                            }
                        }
                    });
                } catch (IOException error) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            field.setEnabled(true);
                            save.setEnabled(true);
                            field.setError(TextUtils.isEmpty(error.getMessage())
                                ? "Không lưu được token trên thiết bị." : error.getMessage());
                        }
                    });
                }
            });
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(rounded(BACKGROUND, BORDER));
            dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f),
                WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private boolean hasStoredGitHubToken() {
        try {
            String token = GitHubTokenStore.load(this);
            return token != null && !token.trim().isEmpty();
        } catch (IOException unavailable) {
            return false;
        }
    }

    private SharedPreferences babySharkPreferences() {
        return getSharedPreferences(BABY_SHARK_PREFS, MODE_PRIVATE);
    }

    private int babySharkInterval() {
        int interval = babySharkPreferences().getInt(BABY_SHARK_INTERVAL, BABY_SHARK_DEFAULT_INTERVAL);
        for (int allowed : new int[] {5, 60, 180, 360, 720}) {
            if (interval == allowed) {
                return interval;
            }
        }
        return BABY_SHARK_DEFAULT_INTERVAL;
    }

    private void saveBabySharkInterval(int interval) {
        if (babySharkRun) {
            Toast.makeText(this, "Không thể đổi thời gian khi chu trình đang chạy.", Toast.LENGTH_SHORT).show();
            return;
        }
        babySharkPreferences().edit().putInt(BABY_SHARK_INTERVAL, interval).apply();
        updateBabySharkButton();
    }

    private boolean babySharkEnabled() {
        return babySharkPreferences().getBoolean(BABY_SHARK_ENABLED, false);
    }

    private void saveBabySharkEnabled(boolean enabled) {
        babySharkPreferences().edit().putBoolean(BABY_SHARK_ENABLED, enabled).apply();
        if (!enabled) {
            cancelBabySharkReminder();
        }
        updateBabySharkButton();
    }

    private void resetStaleBabySharkSchedule() {
        SharedPreferences preferences = babySharkPreferences();
        if (preferences.getBoolean(BABY_SHARK_ENABLED, false)
            && preferences.getLong(BABY_SHARK_ALARM_AT, 0) <= 0) {
            preferences.edit().putBoolean(BABY_SHARK_ENABLED, false).apply();
        }
    }

    private PendingIntent babySharkAlarmIntent() {
        Intent intent = new Intent(this, BabySharkAlarmReceiver.class)
            .setAction(BabySharkAlarmReceiver.ACTION_ALARM);
        return PendingIntent.getBroadcast(this, BABY_SHARK_NOTIFICATION_ID, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private PendingIntent babySharkNotificationIntent() {
        Intent intent = new Intent(this, MainActivity.class)
            .putExtra(BABY_SHARK_RUN_NEXT_SCAN, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(this, BABY_SHARK_NOTIFICATION_ID, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void ensureBabySharkNotificationChannel() {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        // Older builds used a second foreground-service channel. Remove it so
        // Android shows one URL m3u8 Scan notification category only.
        manager.deleteNotificationChannel("m3u_check");
        NotificationChannel channel = new NotificationChannel(BABY_SHARK_NOTIFICATION_CHANNEL,
            "URL m3u8 Scan", NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription("Thông báo khi đến lượt URL m3u8 Scan tiếp theo");
        channel.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);
        manager.createNotificationChannel(channel);
    }

    private void requestBabySharkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
            && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"},
                BABY_SHARK_NOTIFICATION_ID);
        }
    }

    private void openAppNotificationSettings() {
        try {
            Intent settings = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(settings);
        } catch (ActivityNotFoundException ignored) {
            Intent fallback = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName()));
            startActivity(fallback);
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions,
        int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == BABY_SHARK_NOTIFICATION_ID && Build.VERSION.SDK_INT >= 33
            && grantResults.length > 0
            && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openAppNotificationSettings();
        }
    }

    private void scheduleBabySharkReminder() {
        cancelBabySharkReminder(false);
        int interval = babySharkInterval();
        if (!babySharkEnabled() || interval <= 0 || interval == BABY_SHARK_OFF) {
            babySharkNextRunAt = 0;
            updateBabySharkCountdown();
            return;
        }
        if (interval == BABY_SHARK_ON_OPEN) {
            babySharkNextRunAt = 0;
            babySharkPreferences().edit()
                .putLong(BABY_SHARK_ALARM_AT, 0)
                .putBoolean(BABY_SHARK_ALARM_TRIGGERED, false)
                .apply();
            updateBabySharkCountdown();
            return;
        }
        long triggerAt = System.currentTimeMillis()
            + TimeUnit.MINUTES.toMillis(interval);
        babySharkPreferences().edit()
            .putLong(BABY_SHARK_ALARM_AT, triggerAt)
            .putBoolean(BABY_SHARK_ALARM_TRIGGERED, false)
            .apply();
        ensureBabySharkNotificationChannel();
        requestBabySharkNotificationPermission();
        AlarmManager alarm = getSystemService(AlarmManager.class);
        if (alarm != null) {
            PendingIntent pending = babySharkAlarmIntent();
            if (Build.VERSION.SDK_INT >= 31 && alarm.canScheduleExactAlarms()) {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            } else if (Build.VERSION.SDK_INT >= 23) {
                // This fallback needs no special exact-alarm access, but Android
                // may delay it while Doze/battery saving is active.
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            } else {
                alarm.set(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            }
            maybeRequestExactAlarmAccess(alarm);
        }
        appendBabySharkStatus("Đã đặt lịch cho lượt kế tiếp sau "
            + babySharkLabel(interval) + ".", MINT);
        restoreBabySharkReminderUi();
        updateBabySharkCountdown();
    }

    private void maybeRequestExactAlarmAccess(AlarmManager alarm) {
        if (Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()
            || babySharkPreferences().getBoolean(BABY_SHARK_EXACT_ALARM_PROMPTED, false)
            || isFinishing() || isDestroyed()) {
            return;
        }
        babySharkPreferences().edit().putBoolean(BABY_SHARK_EXACT_ALARM_PROMPTED, true).apply();
        new AlertDialog.Builder(this)
            .setTitle("Cho phép hẹn giờ chính xác")
            .setMessage("Android đang dùng chế độ tiết kiệm pin nên thông báo có thể trễ. "
                + "Cho phép URL m3u8 Scan dùng Alarms & reminders để báo đúng giờ?")
            .setNegativeButton("Để sau", null)
            .setPositiveButton("Mở cài đặt", (dialog, which) -> {
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName())));
                } catch (ActivityNotFoundException ignored) {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
                }
            })
            .show();
    }

    private void rearmExistingBabySharkAlarm() {
        if (Build.VERSION.SDK_INT < 31) {
            return;
        }
        long triggerAt = babySharkPreferences().getLong(BABY_SHARK_ALARM_AT, 0);
        AlarmManager alarm = getSystemService(AlarmManager.class);
        if (alarm == null || triggerAt <= System.currentTimeMillis()
            || !babySharkEnabled() || babySharkPreferences().getBoolean(
                BABY_SHARK_ALARM_TRIGGERED, false) || !alarm.canScheduleExactAlarms()) {
            return;
        }
        alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, babySharkAlarmIntent());
    }

    private void restoreBabySharkReminderUi() {
        babySharkNextRunAt = 0;
        long triggerAt = babySharkPreferences().getLong(BABY_SHARK_ALARM_AT, 0);
        if (activityResumed && babySharkEnabled() && triggerAt > System.currentTimeMillis()
            && !babySharkPreferences().getBoolean(BABY_SHARK_ALARM_TRIGGERED, false)) {
            babySharkNextRunAt = SystemClock.elapsedRealtime()
                + (triggerAt - System.currentTimeMillis());
            handler.removeCallbacks(babySharkCountdownTick);
            handler.post(babySharkCountdownTick);
        }
    }

    private void cancelBabySharkReminder() {
        cancelBabySharkReminder(true);
    }

    private void cancelBabySharkReminder(boolean clearState) {
        handler.removeCallbacks(babySharkTick);
        handler.removeCallbacks(babySharkCountdownTick);
        babySharkNextRunAt = 0;
        AlarmManager alarm = getSystemService(AlarmManager.class);
        if (alarm != null) {
            alarm.cancel(babySharkAlarmIntent());
        }
        if (clearState) {
            babySharkPreferences().edit()
                .putLong(BABY_SHARK_ALARM_AT, 0)
                .putBoolean(BABY_SHARK_ALARM_TRIGGERED, false)
                .apply();
        }
    }

    private void consumeBabySharkReminder() {
        cancelBabySharkReminder();
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.cancel(BABY_SHARK_NOTIFICATION_ID);
        }
    }

    private void stopBabySharkScheduleAndAlarm() {
        saveBabySharkEnabled(false);
        cancelBabySharkReminder();
    }

    private void startNotificationRequestedBabySharkRun() {
        if (!runNextBabySharkFromNotification || !activityResumed) {
            return;
        }
        runNextBabySharkFromNotification = false;
        consumeBabySharkReminder();
        if (!babySharkEnabled()) {
            appendBabySharkStatus("Lịch URL m3u8 Scan đã tắt.", ALERT);
            updateBabySharkCountdown();
            return;
        }
        runBabySharkNow(true);
    }

    static boolean tryStartScheduledRunWhileVisible(Context context) {
        MainActivity activity = foregroundActivity;
        if (activity == null || !activity.activityResumed || activity.isFinishing()
            || activity.isDestroyed()) {
            return false;
        }
        PowerManager power = context.getSystemService(PowerManager.class);
        if (power != null && !power.isInteractive()) {
            return false;
        }
        activity.handler.post(() -> {
            if (!activity.activityResumed || activity.isFinishing() || activity.isDestroyed()
                || !activity.babySharkEnabled()) {
                return;
            }
            activity.appendBabySharkStatus(
                "Màn hình đang mở, tự bắt đầu lượt URL m3u8 Scan tiếp theo.", MINT);
            activity.runBabySharkNow(true);
        });
        return true;
    }

    private void updateBabySharkButton() {
        int interval = babySharkInterval();
        if (babySharkButton != null) {
            babySharkButton.setText("Cài đặt");
            babySharkButton.setContentDescription(babySharkEnabled()
                ? "Cài đặt URL m3u8 Scan, đang bật " + babySharkLabel(interval)
                : "Mở cài đặt URL m3u8 Scan");
        }
        if (babySharkBeginButton != null) {
            boolean active = babySharkEnabled() || babySharkRun;
            babySharkBeginButton.setText("ACTION");
            babySharkBeginButton.setVisibility(active ? View.GONE : View.VISIBLE);
            babySharkBeginButton.setContentDescription("ACTION, bắt đầu chu trình URL m3u8 Scan");
        }
        if (babySharkBeginSlot != null) {
            babySharkBeginSlot.setVisibility(babySharkEnabled() || babySharkRun
                ? View.GONE : View.VISIBLE);
        }
        if (babySharkStopButton != null) {
            babySharkStopButton.setVisibility(babySharkEnabled() || babySharkRun
                ? View.VISIBLE : View.GONE);
        }
        if (babySharkTimeButton != null) {
            babySharkTimeButton.setText("Chu trình Scan: " + babySharkLabel(interval));
            babySharkTimeButton.setContentDescription("Cài Chu trình Scan, "
                + babySharkLabel(interval));
        }
    }

    private static String babySharkLabel(int interval) {
        if (interval == BABY_SHARK_OFF) {
            return "Tắt";
        }
        if (interval == BABY_SHARK_ON_OPEN) {
            return "khi mở app";
        }
        return interval < 60 ? "mỗi " + interval + " phút" : "mỗi " + (interval / 60) + " giờ";
    }

    private void scheduleBabySharkTick() {
        handler.removeCallbacks(babySharkTick);
        handler.removeCallbacks(babySharkCountdownTick);
        restoreBabySharkReminderUi();
        updateBabySharkCountdown();
    }

    private void runBabySharkNow(boolean userRequested) {
        runBabySharkNow(userRequested, true);
    }

    private void runBabySharkNow(boolean userRequested, boolean requireToken) {
        if (!activityResumed || babySharkRun || maintenanceBusy || autoScan != null
            || M3uCheckService.isChecking()) {
            if (!requireToken) {
                babySharkManualRun = false;
            }
            return;
        }
        if (requireToken && !hasStoredGitHubToken()) {
            if (userRequested) {
                openBabySharkSettings();
            }
            return;
        }
        if (updatedM3uDialog != null && updatedM3uDialog.isShowing()) {
            updatedM3uDialog.dismiss();
            updatedM3uDialog = null;
        }
        babySharkStatusLog.clear();
        babySharkStatusColors.clear();
        lastBabySharkReport = null;
        lastBabySharkResult = null;
        lastBabySharkResultColor = MUTED;
        if (babySharkResultButton != null) {
            babySharkResultButton.setVisibility(View.GONE);
        }
        refreshBabySharkStatusView();
        handler.removeCallbacks(babySharkTick);
        handler.removeCallbacks(babySharkCountdownTick);
        babySharkNextRunAt = 0;
        updateBabySharkCountdown();
        babySharkRun = true;
        babySharkRunStartedAt = SystemClock.elapsedRealtime();
        if (requireToken) {
            babySharkManualRun = false;
        }
        updateBabySharkButton();
        hideManualResultsAfterBabyShark = babySharkEnabled() || !userRequested;
        updateManualResultsVisibility();
        babySharkScanHandled = false;
        babySharkProgressScanId = 0;
        babySharkScanProgressReported = new boolean[0];
        updateBabySharkCountdown();
        setMaintenanceBusy(true);
            showStatus("URL m3u8 Scan đang Dò kênh TVThanhTho.m3u…", MUTED);
        M3uCheckService.Scan scan = M3uCheckService.startOverThinking(this, PlaylistMaintenance.SOURCE_URL);
        babySharkScanId = scan == null ? 0 : scan.id;
        if (babySharkScanId == 0) {
            finishBabyShark("Không bắt đầu được Dò kênh.", ALERT);
        } else if (!scan.running) {
            babySharkScanObserver.run();
        }
    }

    private void finishBabyShark(String message, int color) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            runOnUiThread(() -> finishBabyShark(message, color));
            return;
        }
        appendBabySharkStatus(message, color);
        babySharkRun = false;
        babySharkManualRun = false;
        updateBabySharkButton();
        if (resultsPanel != null) {
            resultsPanel.setVisibility(View.GONE);
        }
        hideManualResultsAfterBabyShark = false;
        setMaintenanceBusy(false);
        showStatus(message, color);
        scheduleBabySharkReminder();
    }

    private void stopBabyShark(String message, int color) {
        handler.removeCallbacks(babySharkTick);
        handler.removeCallbacks(babySharkCountdownTick);
        babySharkNextRunAt = 0;
        if (M3uCheckService.isChecking()) {
            M3uCheckService.stopCheck(this);
        }
        if (autoScan != null && autoScan.repair != null) {
            stopAutoScan(null, MUTED);
        }
        appendBabySharkStatus(message, color);
        babySharkRun = false;
        babySharkManualRun = false;
        babySharkScanHandled = false;
        if (resultsPanel != null) {
            resultsPanel.setVisibility(View.GONE);
        }
        hideManualResultsAfterBabyShark = false;
        setMaintenanceBusy(false);
        updateBabySharkButton();
        updateBabySharkCountdown();
        showStatus(message, color);
    }

    private void updateBabySharkCountdown() {
        if (babySharkCountdownView == null) {
            return;
        }
        updateBabySharkPanelVisibility();
        if (babySharkRun) {
            babySharkCountdownView.setText("Đang chạy chu trình URL m3u8 Scan…");
            return;
        }
        int interval = babySharkInterval();
        if (!babySharkEnabled() || interval == BABY_SHARK_OFF) {
            babySharkCountdownView.setText("Lịch đang tắt.");
            return;
        }
        if (interval == BABY_SHARK_ON_OPEN) {
            babySharkCountdownView.setText("Lượt tiếp theo: khi mở app.");
            return;
        }
        if (babySharkPreferences().getBoolean(BABY_SHARK_ALARM_TRIGGERED, false)) {
            babySharkCountdownView.setText("Đã đến giờ — chạm thông báo để chạy lượt tiếp theo.");
            return;
        }
        if (babySharkNextRunAt <= 0) {
            babySharkCountdownView.setText("Đang chờ thông báo cho lượt tiếp theo.");
            return;
        }
        long remaining = Math.max(0, babySharkNextRunAt - SystemClock.elapsedRealtime());
        long seconds = (remaining + 999) / 1000;
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long rest = seconds % 60;
        babySharkCountdownView.setText(String.format(Locale.ROOT,
            "Lượt tiếp theo sau %02d:%02d:%02d", hours, minutes, rest));
    }

    private void updateBabySharkPanelVisibility() {
        boolean hasActivity = babySharkRun || babySharkEnabled();
        if (babySharkCountdownView != null) {
            babySharkCountdownView.setVisibility(hasActivity ? View.VISIBLE : View.GONE);
        }
        if (babySharkStatusScroll != null) {
            babySharkStatusScroll.setVisibility(hasActivity && !babySharkStatusLog.isEmpty()
                ? View.VISIBLE : View.GONE);
        }
    }

    private void completeBabyShark(ForLongReport report) {
        boolean manualRun = babySharkManualRun;
        runOnUiThread(() -> appendBabySharkStatus("Tunning hoàn tất: sửa được " + report.changes.size()
            + "/" + report.failed + " kênh. Đang lưu M3U"
            + (manualRun ? " để bạn xem và Push thủ công…" : " và cập nhật GitHub…"), MUTED));
        String message;
        int color;
        try {
            ForLongReport.save(this, report);
            PlaylistMaintenance.savePreview(this, report.playlist, !report.sourceRevision.isEmpty());
            if (report.changes.isEmpty()) {
                if (!manualRun) {
                    String token = GitHubTokenStore.load(this);
                    if (TextUtils.isEmpty(token)) {
                        throw new IOException("Chưa có token GitHub đã lưu. Hãy nhập lại token trong URL m3u8 Scan.");
                    }
                    GitHubPlaylist.publishUndone(token, report);
                    message = report.failed == 0
                        ? "URL m3u8 Scan hoàn tất: tất cả kênh đều OK, đã làm mới undone.json."
                        : "URL m3u8 Scan hoàn tất: sửa được 0/" + report.failed
                            + " kênh, đã cập nhật undone.json.";
                    color = MINT;
                } else {
                    message = "URL m3u8 Scan hoàn tất: sửa được 0/" + report.failed
                        + " kênh, chưa có gì để push.";
                    color = report.failed == 0 ? MINT : ALERT;
                }
            } else if (manualRun) {
                message = "Dò kênh hoàn tất: đã tìm được link thay thế cho " + report.changes.size()
                    + "/" + report.failed + " kênh. Hãy xem kết quả và Push thủ công nếu muốn.";
                color = MINT;
            } else {
                String token = GitHubTokenStore.load(this);
                if (TextUtils.isEmpty(token)) {
                    throw new IOException("Chưa có token GitHub đã lưu. Hãy nhập lại token trong URL m3u8 Scan.");
                }
                GitHubPlaylist.publish(token, report);
                message = "URL m3u8 Scan hoàn tất: đã sửa " + report.changes.size() + "/" + report.failed
                    + " kênh và cập nhật GitHub.";
                color = MINT;
            }
        } catch (IOException error) {
            message = "URL m3u8 Scan lỗi: " + (TextUtils.isEmpty(error.getMessage()) ? "không cập nhật được GitHub." : error.getMessage());
            color = ALERT;
        }
        long durationSeconds = Math.max(0, (SystemClock.elapsedRealtime()
            - babySharkRunStartedAt + 999) / 1000);
        if (color == ALERT) {
            message = "Scan lỗi. Thời gian thực hiện " + durationSeconds + "s. " + message;
        } else {
            String detail = manualRun
                ? "Hãy xem kết quả và Push thủ công nếu muốn."
                : message.contains("undone.json")
                    ? "Đã cập nhật undone.json."
                    : "Đã cập nhật GitHub.";
            message = "Scan hoàn tất. Thời gian thực hiện " + durationSeconds
                + "s. Sửa được " + report.changes.size() + " kênh. " + detail;
        }
        String result = message;
        int resultColor = color;
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                lastBabySharkReport = report;
                lastBabySharkResult = manualRun ? null : result;
                lastBabySharkResultColor = resultColor;
                if (babySharkResultButton != null) {
                    babySharkResultButton.setVisibility(View.VISIBLE);
                    babySharkResultButton.setText(resultColor == ALERT
                        ? "Xem kết quả vừa chạy (có lỗi)" : "Xem kết quả vừa chạy xong");
                }
                // The scan WebView is only a working surface; close it once the report is ready.
                releaseBrowser();
                finishBabyShark(result, resultColor);
            }
        });
    }

    private void showLastBabySharkResult() {
        if (lastBabySharkReport == null) {
            appendBabySharkStatus("Chưa có kết quả URL m3u8 Scan.", MUTED);
            return;
        }
        showUpdatedM3u(lastBabySharkReport, lastBabySharkResult, lastBabySharkResultColor);
    }

    private void openOverThinkingScanner() {
        int scanId = M3uCheckService.latestScan().id;
        Intent scanner = new Intent(this, M3uCheckActivity.class)
            .putExtra(M3uCheckActivity.EXTRA_OVERTHINKING_SCAN_ID, scanId);
        startActivityForResult(scanner, OVERTHINKING_SCAN);
    }

    private void showOverThinkingReport(M3uCheckService.Scan scan) {
        if (scan.error != null) {
            showMaintenanceError(scan.error);
            return;
        }
        if (scan.cancelled) {
            showStatus("Đã dừng Dò kênh.", MUTED);
            return;
        }
        openStoredCheckReport(null);
    }

    private void openStoredCheckReport(AlertDialog inputDialog) {
        if (maintenanceBusy) {
            return;
        }
        setMaintenanceBusy(true);
        maintenanceWorker.execute(() -> {
            try {
                PlaylistMaintenance.Balance balance = PlaylistMaintenance.loadBalance(this);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        setMaintenanceBusy(false);
                        if (inputDialog == null || inputDialog.isShowing()) {
                            showCheckReport(balance, inputDialog);
                        }
                    }
                });
            } catch (IOException error) {
                showMaintenanceError(error.getMessage());
            }
        });
    }

    private void showCheckReport(PlaylistMaintenance.Balance balance, AlertDialog inputDialog) {
        int failed = balance.failures.size();
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(10), dp(18), dp(4));

        String sourceName = PlaylistMaintenance.SOURCE_URL.equals(balance.sourceUrl)
            ? PlaylistMaintenance.PLAYLIST_FILE_NAME : balance.sourceUrl;
        TextView source = label(sourceName, 13, MUTED);
        source.setMaxLines(2);
        source.setEllipsize(TextUtils.TruncateAt.END);
        content.addView(source, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout totals = addReportTotals(content);
        if (balance.passed >= 0) {
            addReportTotal(totals, "Tổng số kênh", balance.passed + failed, TEXT);
            addReportTotal(totals, "✓ OK", balance.passed, MINT);
        }
        addReportTotal(totals, "FAILED", failed, failed > 0 ? ALERT : MUTED);
        if (failed > 0) {
            TextView heading = label("Kênh lỗi", 14, TEXT);
            heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            heading.setPadding(0, 0, 0, dp(6));
            content.addView(heading, new LinearLayout.LayoutParams(-1, -2));
            List<CharSequence> names = new ArrayList<>(failed);
            for (PlaylistMaintenance.Failure failure : balance.failures) {
                names.add(failure.name);
            }
            content.addView(reportChannelList(names), new LinearLayout.LayoutParams(-1, -2));
        }
        AlertDialog report = new AlertDialog.Builder(this)
            .setTitle(inputDialog == null ? "Báo cáo Dò kênh" : "Kết quả kiểm tra trước đó")
            .setView(content)
            .setNegativeButton("Đóng", null)
            .setPositiveButton("Tunning", null)
            .show();
        Button tune = report.getButton(AlertDialog.BUTTON_POSITIVE);
        tune.setEnabled(failed > 0);
        tune.setOnClickListener(view -> startTunning(report, balance, inputDialog));
    }

    private LinearLayout addReportTotals(LinearLayout content) {
        LinearLayout totals = new LinearLayout(this);
        int sidePadding = Math.round(getResources().getDisplayMetrics().widthPixels * 0.10f);
        totals.setPadding(sidePadding, 0, sidePadding, 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(10);
        params.bottomMargin = dp(10);
        content.addView(totals, params);
        return totals;
    }

    private void addReportTotal(LinearLayout totals, String title, int count, int color) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setMinimumHeight(dp(60));
        card.setPadding(dp(4), dp(4), dp(4), dp(4));
        card.setBackground(rounded(PANEL, BORDER));
        TextView value = label(Integer.toString(count), 20, color);
        value.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        value.setGravity(Gravity.CENTER);
        card.addView(value, new LinearLayout.LayoutParams(-1, 0, 1f));
        TextView caption = label(title, 12, color);
        caption.setGravity(Gravity.CENTER);
        caption.setMaxLines(2);
        caption.setIncludeFontPadding(false);
        card.addView(caption, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(60), 1f);
        params.setMarginStart(totals.getChildCount() == 0 ? 0 : dp(6));
        totals.addView(card, params);
    }

    private ListView reportChannelList(List<CharSequence> entries) {
        ListView list = new ListView(this) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int limit = Math.min(dp(280), getResources().getDisplayMetrics().heightPixels / 3);
                if (MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED) {
                    limit = Math.min(limit, MeasureSpec.getSize(heightSpec));
                }
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
            }
        };
        list.setBackground(rounded(PANEL, BORDER));
        list.setPaddingRelative(dp(12), dp(1), dp(10), dp(1));
        list.setScrollBarStyle(View.SCROLLBARS_INSIDE_INSET);
        list.setDivider(new ColorDrawable(BORDER));
        list.setDividerHeight(dp(1));
        list.setSelector(new ColorDrawable(Color.TRANSPARENT));
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, entries) {
            @Override public View getView(int position, View recycled, ViewGroup parent) {
                TextView row = (TextView) recycled;
                if (row == null) {
                    row = label("", 14, TEXT);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setMinHeight(dp(42));
                    row.setPadding(0, dp(8), 0, dp(8));
                }
                row.setText(getItem(position));
                return row;
            }
        });
        return list;
    }

    private void startTunning(AlertDialog report, PlaylistMaintenance.Balance balance, AlertDialog inputDialog) {
        if (maintenanceBusy || autoScan != null || M3uCheckService.isChecking()) {
            Toast.makeText(this, "Hãy đợi thao tác hiện tại hoàn tất.", Toast.LENGTH_SHORT).show();
            return;
        }
        setMaintenanceBusy(true);
        report.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        showStatus("Tunning đang tải " + GitHubPlaylist.CHANNEL_REFERENCE_FILE_NAME + " từ GitHub…", MUTED);
        maintenanceWorker.execute(() -> {
            try {
                List<PlaylistMaintenance.Failure> failures = balance.failures;
                if (failures.stream().anyMatch(failure -> failure.tvgId == null)) {
                    failures = PlaylistMaintenance.recoverTvgIds(loadRepairPlaylist(balance.sourceUrl), failures);
                }
                Tv360ChannelIndex reference = Tv360Reference.loadIndex();
                TvScan scan = buildBaLongScan(balance.sourceUrl, failures, reference);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        setMaintenanceBusy(false);
                        if (report.isShowing()) {
                            report.dismiss();
                            if (inputDialog != null) {
                                inputDialog.dismiss();
                            }
                            startBaLongScan(scan);
                        }
                    }
                });
            } catch (IOException error) {
                runOnUiThread(() -> {
                    if (report.isShowing()) {
                        report.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    }
                    showMaintenanceError(error.getMessage());
                });
            }
        });
    }

    private static TvScan buildBaLongScan(String sourceUrl, List<PlaylistMaintenance.Failure> failures,
        Tv360ChannelIndex reference) {
        TvScan scan = new TvScan();
        scan.repair = new Repair(sourceUrl, failures, reference);
        Set<String> queued = new HashSet<>();
        for (PlaylistMaintenance.Failure failure : failures) {
            String key = reference.resolve(failure.tvgId, failure.hasDeclaredName ? failure.name : null);
            if (key == null) {
                scan.repair.unmatched.add(failure);
            } else if (queued.add(key)) {
                Set<String> sources = new HashSet<>();
                for (String url : reference.pages(key)) {
                    if (!url.isEmpty() && sources.add(url)) {
                        scan.channels.add(new ScanChannel(failure.name, url, channelKey(Uri.parse(url)), key));
                    }
                }
            }
        }
        return scan;
    }

    private void startBaLongScan(TvScan scan) {
        if (scan.channels.isEmpty()) {
            finishBaLong(scan);
            return;
        }
        autoScan = scan;
        browserSlot.setKeepScreenOn(true);
        updateBabySharkButton();
        handler.removeCallbacks(showTimedOut);
        scanNextChannel(scan, true);
    }

    private void checkBaLongPage(TvScan scan, WebView view) {
        Repair repair = scan.repair;
        ScanChannel target = scan.target();
        ChannelResult entry = currentResult;
        String playerName = entry.playerName;
        String key = target.referenceKey;
        boolean tv360 = target.channelId != null;
        boolean sameTv360Channel = tv360 && target.channelId.equals(
            Uri.parse(entry.pageUrl).getQueryParameter("ch"));
        if (repair.candidateCheck != null || (tv360 && !sameTv360Channel)) {
            return;
        }
        if (!entry.playbackObserved) {
            view.evaluateJavascript(tv360 ? PLAY_TV360_CHANNEL : PLAY_SOURCE_VIDEO, null);
            return;
        }
        boolean directSource = !tv360 && isWebUrl(Uri.parse(entry.activeSource));
        List<String> candidates = directSource ? Collections.singletonList(entry.activeSource) : entry.playlists;
        int candidateLimit = Math.min(MAX_BALONG_CANDIDATES, candidates.size());
        if (repair.tested.size() >= candidateLimit) {
            finishBaLongCandidateSelection(scan, entry);
            return;
        }
        for (String url : candidates) {
            if ((!directSource && !entry.pagePlaylists.contains(url))
                || (tv360 && !isTv360PlaylistHost(Uri.parse(url))) || !repair.tested.add(url)) {
                continue;
            }
            verifyBaLongCandidate(scan, target, url, result -> {
                if (currentResult != entry) {
                    return;
                }
                boolean samePlayer = tv360 ? target.channelId.equals(
                    Uri.parse(entry.pageUrl).getQueryParameter("ch"))
                    : entry.playbackObserved && (!directSource || url.equals(entry.activeSource));
                if (result.failure == null && samePlayer) {
                    repair.validCandidates.add(new CandidateChoice(url, result.quality));
                }
                if (repair.tested.size() >= candidateLimit) {
                    finishBaLongCandidateSelection(scan, entry);
                } else {
                    checkBaLongPage(scan, view);
                }
            });
            return;
        }
        finishBaLongCandidateSelection(scan, entry);
    }

    private void finishBaLongCandidateSelection(TvScan scan, ChannelResult entry) {
        Repair repair = scan.repair;
        ScanChannel target = scan.target();
        if (target == null || autoScan != scan || repair.activeTarget != target) {
            return;
        }
        CandidateChoice best = null;
        for (CandidateChoice candidate : repair.validCandidates) {
            if (best == null || candidate.score > best.score) {
                best = candidate;
            }
        }
        if (best == null) {
            showBaLongSourceResult(scan, target, "NO", ALERT);
            finishScanChannel(scan);
            return;
        }
        PlaylistMaintenance.Replacement replacement = target.channelId != null
            ? new PlaylistMaintenance.Replacement(target.referenceKey, entry.playerName, best.url)
            : PlaylistMaintenance.Replacement.fromSource(target.url, best.url);
        repair.reportedSources.add(target);
        acceptBaLongCandidate(scan, entry, replacement);
        showBaLongSourceResult(scan, target, "OK", MINT);
    }

    private void startBaLongSource(TvScan scan, ScanChannel target) {
        releaseBrowser();
        blankBrowser.setVisibility(View.VISIBLE);
        progress.setVisibility(View.INVISIBLE);
        scan.repair.tested.clear();
        scan.repair.validCandidates.clear();
        scan.repair.activeTarget = target;
        scan.repair.expectedPage = target.url;
        if (target.channelId != null) {
            openBrowser(target.url);
            return;
        }
        verifyBaLongCandidate(scan, target, target.url, result -> {
            String error = result.failure;
            if (error == null) {
                ChannelResult entry = new ChannelResult(target.pageKey, target.name, target.url);
                scan.repair.reportedSources.add(target);
                acceptBaLongCandidate(scan, entry, PlaylistMaintenance.Replacement.fromSource(target.url, target.url));
                showBaLongSourceResult(scan, target, "OK", MINT);
            } else if ("HTTP 429".equals(error)) {
                showBaLongSourceResult(scan, target, "NO", ALERT);
                scan.repair.rateLimitedHosts.add(target.host);
                finishScanChannel(scan);
            } else if (isPlaylist(Uri.parse(target.url)) || "HTTP 404".equals(error) || "HTTP 410".equals(error)) {
                showBaLongSourceResult(scan, target, "NO", ALERT);
                finishScanChannel(scan);
            } else {
                showBaLongSourceResult(scan, target, "NO", ALERT);
                scheduleScan(scan, () -> finishScanChannel(scan), SCAN_CHANNEL_TIMEOUT);
                openBrowser(target.url);
            }
        });
    }

    private void verifyBaLongCandidate(TvScan scan, ScanChannel target, String url,
        Consumer<M3uProbe.CheckResult> onChecked) {
        scheduleScan(scan, () -> finishScanChannel(scan), SCAN_CHANNEL_TIMEOUT);
        scan.repair.candidateCheck = maintenanceWorker.submit(() -> {
            M3uProbe.CheckResult result = checkBaLongStream(target.name, url);
            runOnUiThread(() -> {
                if (autoScan == scan && scan.repair.activeTarget == target) {
                    scan.repair.candidateCheck = null;
                    onChecked.accept(result);
                }
            });
        });
    }

    private void acceptBaLongCandidate(TvScan scan, ChannelResult entry, PlaylistMaintenance.Replacement replacement) {
        scan.repair.replacements.put(scan.target().referenceKey, replacement);
        if (!entry.playlists.contains(replacement.url)) {
            entry.playlists.add(replacement.url);
        }
        addResultRow(entry, replacement.url);
        finishScanChannel(scan);
    }

    private void finishBaLong(TvScan scan) {
        showStatus("Có link " + scan.repair.replacements.size() + "/"
            + scan.channels.size() + " nguồn dò", scan.repair.replacements.isEmpty() ? MUTED : MINT);
        stopAutoScan(null, MUTED);
        setMaintenanceBusy(true);
        showStatus("Tunning đang tổng hợp kết quả…", MUTED);
        maintenanceWorker.execute(() -> {
            try {
                Repair repair = scan.repair;
                M3uProbe.Playlist source = loadRepairPlaylist(repair.sourceUrl);
                PlaylistMaintenance.Rewrite draft =
                    PlaylistMaintenance.rewrite(source, repair.failures, repair.replacements, repair.reference);
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                OutReport.save(this, repair.unmatched);
                String revision = PlaylistMaintenance.SOURCE_URL.equals(repair.sourceUrl)
                    ? GitHubPlaylist.sourceRevision(source.text) : "";
                ForLongReport report = ForLongReport.from(repair.failures.size(), draft, revision, repair.reference);
                if (babySharkRun) {
                    completeBabyShark(report);
                    return;
                }
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        setMaintenanceBusy(false);
                        showStatus("Tunning tìm được link cho " + report.changes.size() + "/"
                            + report.failed + " kênh lỗi.", report.changes.isEmpty() ? MUTED : MINT);
                        showTunningReport(report);
                    }
                });
            } catch (IOException error) {
                showMaintenanceError(error.getMessage());
            }
        });
    }

    private static M3uProbe.Playlist loadRepairPlaylist(String sourceUrl) throws IOException {
        if (PlaylistMaintenance.SOURCE_URL.equals(sourceUrl)) {
            return new M3uProbe.Playlist(GitHubPlaylist.load(), URI.create(sourceUrl));
        }
        return M3uProbe.loadPlaylist(sourceUrl);
    }

    private void showTunningReport(ForLongReport report) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), 0, dp(18), dp(4));
        LinearLayout totals = addReportTotals(content);
        addReportTotal(totals, "Kênh lỗi", report.failed, TEXT);
        addReportTotal(totals, "✓ Sửa được", report.changes.size(), MINT);
        addReportTotal(totals, "✕ Chưa sửa", report.skipped.size(), ALERT);

        List<CharSequence> channels = new ArrayList<>();
        if (!report.changes.isEmpty()) {
            channels.add(styledReportLabel("Có link thay thế", "", MINT));
            for (PlaylistMaintenance.Change change : report.changes) {
                channels.add(styledReportLabel("✓  ", change.name, MINT));
            }
        }
        if (!report.skipped.isEmpty()) {
            channels.add(styledReportLabel("Chưa sửa được", "", ALERT));
            for (String name : report.skipped) {
                channels.add(styledReportLabel("✕  ", name, ALERT));
            }
        }
        if (!channels.isEmpty()) {
            content.addView(reportChannelList(channels), new LinearLayout.LayoutParams(-1, -2));
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Báo cáo Tunning")
            .setView(content)
            .setNegativeButton("Đóng", null)
            .setNeutralButton("Xem dữ liệu", null)
            .setPositiveButton("Thay thế vào file M3U", null)
            .show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view -> showTunningFiles());
        Button apply = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        apply.setEnabled(!report.changes.isEmpty());
        apply.setOnClickListener(view -> applyTunningResults(dialog, report));
    }

    private LinearLayout buildTunningSummary(ForLongReport report) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackground(rounded(PANEL, BORDER));
        LinearLayout totals = addReportTotals(box);
        addReportTotal(totals, "Kênh lỗi", report.failed, TEXT);
        addReportTotal(totals, "✓ Sửa được", report.changes.size(), MINT);
        addReportTotal(totals, "✕ Chưa sửa", report.skipped.size(), ALERT);
        if (!report.changes.isEmpty()) {
            TextView heading = label("Kênh đã sửa", 13, MINT);
            heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            heading.setPadding(0, dp(8), 0, dp(3));
            box.addView(heading);
            for (PlaylistMaintenance.Change change : report.changes) {
                box.addView(label("✓ " + change.name, 13, MINT));
            }
        }
        if (!report.skipped.isEmpty()) {
            TextView heading = label("Kênh chưa sửa", 13, ALERT);
            heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            heading.setPadding(0, dp(8), 0, dp(3));
            box.addView(heading);
            for (String name : report.skipped) {
                box.addView(label("✕ " + name, 13, ALERT));
            }
        }
        return box;
    }

    private static CharSequence styledReportLabel(String label, String detail, int color) {
        SpannableString text = new SpannableString(label + detail);
        text.setSpan(new ForegroundColorSpan(color), 0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new StyleSpan(Typeface.BOLD), 0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    private void applyTunningResults(AlertDialog dialog, ForLongReport report) {
        if (maintenanceBusy) {
            return;
        }
        setMaintenanceBusy(true);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
        dialog.setCancelable(false);
        maintenanceWorker.execute(() -> {
            try {
                ForLongReport.save(this, report);
                PlaylistMaintenance.savePreview(this, report.playlist, !report.sourceRevision.isEmpty());
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        setMaintenanceBusy(false);
                        dialog.dismiss();
                        showStatus("Đã cập nhật " + report.changes.size() + " link trong bản M3U.", MINT);
                        showUpdatedM3u(report, null, MUTED);
                    }
                });
            } catch (IOException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
                        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(true);
                        dialog.setCancelable(true);
                        showMaintenanceError(error.getMessage());
                    }
                });
            }
        });
    }

    private void showTunningFiles() {
        String[] files = {PlaylistMaintenance.BALANCE_FILE_NAME, GitHubPlaylist.CHANNEL_REFERENCE_FILE_NAME,
            OutReport.FILE_NAME};
        new AlertDialog.Builder(this)
            .setTitle("Dữ liệu Tunning")
            .setItems(files, (picker, index) -> maintenanceWorker.execute(() -> {
                String content;
                try {
                    switch (index) {
                        case 0:
                            content = PlaylistMaintenance.readBalanceForPreview(this);
                            break;
                        case 1:
                            content = GitHubPlaylist.loadChannelReference();
                            break;
                        default:
                            content = OutReport.readForPreview(this);
                            break;
                    }
                } catch (IOException error) {
                    content = TextUtils.isEmpty(error.getMessage()) ? "Không đọc được dữ liệu." : error.getMessage();
                }
                String result = content;
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        AlertDialog preview = new AlertDialog.Builder(this)
                            .setTitle(files[index])
                            .setMessage(result)
                            .setPositiveButton("Quay lại", null)
                            .show();
                        styleFilePreview(preview);
                    }
                });
            }))
            .setNegativeButton("Quay lại", null)
            .show();
    }

    private void showUpdatedM3u(ForLongReport report, String pushResult, int resultColor) {
        boolean githubSource = !report.sourceRevision.isEmpty();
        String fileName = PlaylistMaintenance.previewFileName(githubSource);
        boolean canRetryPush = !report.changes.isEmpty() && githubSource
            && (pushResult == null || resultColor == ALERT);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), 0, dp(14), dp(10));
        ScrollView reportScroll = new ScrollView(this);
        reportScroll.setBackgroundColor(Color.TRANSPARENT);
        reportScroll.addView(buildTunningSummary(report), new ScrollView.LayoutParams(-1, -2));
        content.addView(reportScroll, new LinearLayout.LayoutParams(-1,
            (int) (getResources().getDisplayMetrics().heightPixels * 0.28f)));
        if (!report.changes.isEmpty()) {
            TextView m3uTitle = label("M3U đã thay thế", 14, TEXT);
            m3uTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            m3uTitle.setPadding(0, dp(10), 0, dp(5));
            content.addView(m3uTitle, new LinearLayout.LayoutParams(-1, -2));
            ScrollView playlistScroll = new ScrollView(this);
            playlistScroll.setBackground(rounded(PANEL, BORDER));
            TextView playlistText = label("", 11, TEXT);
            playlistText.setTypeface(Typeface.MONOSPACE);
            playlistText.setTextIsSelectable(true);
            playlistText.setGravity(Gravity.TOP | Gravity.START);
            playlistText.setPadding(dp(12), dp(12), dp(12), dp(12));
            playlistText.setText(colorChangedM3uEntries(report.playlist, report.changes));
            playlistScroll.addView(playlistText, new ScrollView.LayoutParams(-1, -2));
            content.addView(playlistScroll, new LinearLayout.LayoutParams(-1,
                (int) (getResources().getDisplayMetrics().heightPixels * 0.42f)));
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
            .setTitle(fileName)
            .setView(content)
            .setNegativeButton("Đóng", null);
        if (githubSource) {
            builder.setNeutralButton("Mở RAW", null);
        }
        if (pushResult != null) {
            LinearLayout heading = new LinearLayout(this);
            heading.setOrientation(LinearLayout.VERTICAL);
            heading.setPadding(dp(24), dp(18), dp(24), dp(8));
            TextView name = label(fileName, 20, TEXT);
            name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            heading.addView(name);
            TextView outcome = label(pushResult, 14, resultColor);
            outcome.setPadding(0, dp(6), 0, 0);
            outcome.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            heading.addView(outcome);
            builder.setCustomTitle(heading);
        }
        if (canRetryPush) {
            builder.setPositiveButton("Push lên GitHub", null);
        }
        AlertDialog preview = builder.show();
        updatedM3uDialog = preview;
        preview.setOnDismissListener(ignored -> {
            if (updatedM3uDialog == preview) {
                updatedM3uDialog = null;
            }
        });
        if (canRetryPush) {
            preview.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> askGitHubToken(preview, report));
        }
        if (githubSource) {
            preview.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view ->
                openInDefaultBrowser(PlaylistMaintenance.SOURCE_URL));
        }
        if (preview.getWindow() != null) {
            preview.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.96f),
                WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private CharSequence colorChangedM3uEntries(String playlist, List<PlaylistMaintenance.Change> changes) {
        if (changes.isEmpty()) {
            return playlist;
        }
        SpannableStringBuilder text = new SpannableStringBuilder(playlist);
        for (PlaylistMaintenance.Change change : changes) {
            String url = change.url;
            int searchFrom = 0;
            while (searchFrom < playlist.length()) {
                int urlStart = playlist.indexOf(url, searchFrom);
                if (urlStart < 0) {
                    break;
                }
                int lineStart = playlist.lastIndexOf("\n", urlStart - 1) + 1;
                int blockStart = lineStart;
                int cursor = lineStart - 2;
                while (cursor >= 0) {
                    int previousStart = playlist.lastIndexOf("\n", cursor) + 1;
                    int previousEnd = playlist.indexOf("\n", previousStart);
                    if (previousEnd < 0) {
                        previousEnd = playlist.length();
                    }
                    String previousLine = playlist.substring(previousStart, previousEnd).trim();
                    if (previousLine.startsWith("#EXTINF:")) {
                        blockStart = previousStart;
                        break;
                    }
                    cursor = previousStart - 2;
                }
                int lineEnd = playlist.indexOf("\n", urlStart);
                if (lineEnd < 0) {
                    lineEnd = playlist.length();
                }
                text.setSpan(new ForegroundColorSpan(MINT), blockStart, lineEnd,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                searchFrom = Math.max(lineEnd, urlStart + url.length());
            }
        }
        return text;
    }

    private static void styleFilePreview(AlertDialog preview) {
        TextView text = preview.findViewById(android.R.id.message);
        if (text != null) {
            text.setTypeface(Typeface.MONOSPACE);
            text.setTextSize(12);
            text.setTextIsSelectable(true);
        }
    }

    private void askGitHubToken(AlertDialog preview, ForLongReport report) {
        if (maintenanceBusy) {
            Toast.makeText(this, "Hãy đợi thao tác hiện tại hoàn tất.", Toast.LENGTH_SHORT).show();
            return;
        }
        EditText field = new EditText(this);
        field.setHint("Token GitHub");
        field.setContentDescription("Token GitHub");
        field.setTextColor(TEXT);
        field.setHintTextColor(MUTED);
        field.setPadding(dp(12), 0, dp(12), 0);
        field.setBackground(rounded(PANEL, BORDER));
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        field.setSaveEnabled(false);
        if (Build.VERSION.SDK_INT >= 26) {
            field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView title = label("Push lên GitHub", 19, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setPadding(dp(4), 0, dp(4), dp(8));
        content.addView(title, new LinearLayout.LayoutParams(-1, -2));
        TextView message = label("Cập nhật " + GitHubPlaylist.OUTPUT_FILE_NAME + " và "
            + GitHubPlaylist.UNDONE_FILE_NAME + " trên nhánh main của thanhthovn/iOSPremium. "
            + "Dùng token có quyền Contents: Read and write. Token được lưu mã hóa trên thiết bị sau khi xác nhận.",
            13, MUTED);
        message.setPadding(dp(4), 0, dp(4), dp(10));
        content.addView(message, new LinearLayout.LayoutParams(-1, -2));
        content.addView(field, new LinearLayout.LayoutParams(-1, dp(46)));
        Space gap = new Space(this);
        content.addView(gap, new LinearLayout.LayoutParams(1, dp(10)));
        Button push = action("Push lên GitHub", true);
        Button school = action("Chọn school.txt", false);
        Button cancel = action("Hủy", false);
        content.addView(push, new LinearLayout.LayoutParams(-1, dp(44)));
        content.addView(school, new LinearLayout.LayoutParams(-1, dp(44)));
        content.addView(cancel, new LinearLayout.LayoutParams(-1, dp(44)));
        AlertDialog dialog = new AlertDialog.Builder(this).setView(content).create();
        gitHubTokenField = field;
        gitHubSchoolToken = null;
        dialog.setOnDismissListener(ignored -> {
            field.getText().clear();
            if (gitHubTokenField == field) {
                gitHubTokenField = null;
                gitHubSchoolToken = null;
            }
        });
        dialog.show();
        school.setOnClickListener(view -> chooseGitHubTokenFile());
        cancel.setOnClickListener(view -> dialog.dismiss());
        push.setOnClickListener(view -> {
            String token = field.getText().toString().trim();
            if (token.isEmpty()) {
                field.setError("Chọn school.txt hoặc nhập token GitHub.");
                return;
            }
            if (!token.matches("[!-~]+")) {
                field.setError("Hãy nhập token GitHub hợp lệ.");
                return;
            }
            boolean fromSchoolFile = token.equals(gitHubSchoolToken);
            dialog.dismiss();
            preview.dismiss();
            uploadUpdatedPlaylist(token, fromSchoolFile, report);
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(rounded(BACKGROUND, BORDER));
            dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f),
                WindowManager.LayoutParams.WRAP_CONTENT);
        }
        Uri preferred = GitHubTokenStore.prefersSchoolFile(this) ? GitHubTokenFile.preferred(this) : null;
        loadGitHubToken(preferred, false);
    }

    private void chooseGitHubTokenFile() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("text/plain")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(picker, OPEN_GITHUB_TOKEN_FILE);
        } catch (ActivityNotFoundException unavailable) {
            Toast.makeText(this, "Thiết bị không mở được trình chọn tệp.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent result) {
        super.onActivityResult(requestCode, resultCode, result);
        if (resultCode != RESULT_OK || result == null || isFinishing() || isDestroyed()) {
            return;
        }
        if (requestCode == OVERTHINKING_SCAN) {
            M3uCheckService.Scan scan = M3uCheckService.latestScan();
            int scanId = result.getIntExtra(M3uCheckActivity.EXTRA_OVERTHINKING_SCAN_ID, 0);
            if (scan != null && !scan.running && scan.id == scanId) {
                showOverThinkingReport(scan);
            }
        } else if (requestCode == OPEN_GITHUB_TOKEN_FILE) {
            Uri file = result.getData();
            if (file != null && ContentResolver.SCHEME_CONTENT.equals(file.getScheme())) {
                loadGitHubToken(file, true);
            }
        }
    }

    private void loadGitHubToken(Uri file, boolean selected) {
        EditText field = gitHubTokenField;
        if (field == null) {
            return;
        }
        long readNumber = ++tokenFileReadNumber;
        String inputBeforeRead = field.getText().toString();
        maintenanceWorker.execute(() -> {
            try {
                String token = readGitHubToken(file, selected);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && gitHubTokenField == field
                        && readNumber == tokenFileReadNumber
                        && token != null && TextUtils.equals(field.getText(), inputBeforeRead)) {
                        gitHubSchoolToken = file == null ? null : token;
                        field.setError(null);
                        field.setText(token);
                    }
                });
            } catch (IOException | SecurityException unavailable) {
                String message = unavailable instanceof IOException ? unavailable.getMessage()
                    : "Không có quyền đọc school.txt. Hãy chọn lại tệp.";
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && gitHubTokenField == field
                        && readNumber == tokenFileReadNumber
                        && TextUtils.equals(field.getText(), inputBeforeRead)) {
                        field.setError(message);
                    }
                });
            }
        });
    }

    private String readGitHubToken(Uri file, boolean selected) throws IOException {
        if (file == null) {
            return GitHubTokenStore.load(this);
        }
        if (selected) {
            return GitHubTokenFile.select(this, file);
        }
        try {
            return GitHubTokenFile.read(this, file);
        } catch (IOException | SecurityException unavailable) {
            String saved = GitHubTokenStore.load(this);
            if (saved == null) {
                throw unavailable;
            }
            return saved;
        }
    }

    private void uploadUpdatedPlaylist(String token, boolean fromSchoolFile, ForLongReport report) {
        setMaintenanceBusy(true);
        String uploading = "Đang cập nhật " + GitHubPlaylist.OUTPUT_FILE_NAME + " và "
            + GitHubPlaylist.UNDONE_FILE_NAME + " trên nhánh main…";
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(12), dp(24), dp(20));
        TextView step = label("Đang lưu token trên thiết bị…", 14, TEXT);
        step.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        content.addView(step, new LinearLayout.LayoutParams(-1, -2));
        ProgressBar indicator = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        indicator.setIndeterminate(true);
        indicator.setIndeterminateTintList(ColorStateList.valueOf(MINT));
        LinearLayout.LayoutParams indicatorLayout = new LinearLayout.LayoutParams(-1, -2);
        indicatorLayout.topMargin = dp(10);
        content.addView(indicator, indicatorLayout);
        AlertDialog progressDialog = new AlertDialog.Builder(this)
            .setTitle("Đang push lên GitHub")
            .setView(content)
            .setCancelable(false)
            .show();
        maintenanceWorker.execute(() -> {
            boolean saved = false;
            try {
                GitHubTokenStore.save(this, token, fromSchoolFile);
                saved = true;
            } catch (IOException unavailable) {
                // A storage failure does not prevent this upload with the submitted token.
            }
            boolean tokenSaved = saved;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed() && progressDialog.isShowing()) {
                    step.setText(uploading);
                }
            });
            String error = null;
            try {
                GitHubPlaylist.publish(token, report);
            } catch (IOException unavailable) {
                error = TextUtils.isEmpty(unavailable.getMessage()) ? "GitHub chưa nhận được bản M3U."
                    : unavailable.getMessage();
            } catch (RuntimeException unavailable) {
                error = "Không hoàn tất được yêu cầu gửi tới GitHub.";
            }
            String failure = error;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    setMaintenanceBusy(false);
                    progressDialog.dismiss();
                    String message = failure == null
                        ? "✓ Đã đồng bộ lên nhánh main." : "✕ Push thất bại\n" + failure;
                    if (!tokenSaved) {
                        message += "\nChưa lưu được token trên thiết bị.";
                    }
                    int color = failure == null && tokenSaved ? MINT : ALERT;
                    showStatus(message, color);
                    showUpdatedM3u(report, message, color);
                }
            });
        });
    }

    private void showMaintenanceError(String message) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                setMaintenanceBusy(false);
                String detail = TextUtils.isEmpty(message) ? "Không hoàn tất được thao tác." : message;
                showStatus(detail, ALERT);
                new AlertDialog.Builder(this)
                    .setTitle("Dò kênh")
                    .setMessage(detail)
                    .setPositiveButton("Đóng", null)
                    .show();
            }
        });
    }

    private static M3uProbe.CheckResult checkBaLongStream(String name, String url) {
        try {
            return M3uProbe.checkLive(new M3uProbe.Channel(name, url, null, null));
        } catch (RuntimeException invalidStream) {
            return new M3uProbe.CheckResult("URL luồng không hợp lệ.", null);
        }
    }

    private static boolean isTv360PlaylistHost(Uri url) {
        String host = url.getHost();
        return host != null && (host.equalsIgnoreCase("tv360.vn")
            || host.toLowerCase(Locale.ROOT).endsWith(".tv360.vn"));
    }

    private void setMaintenanceBusy(boolean busy) {
        maintenanceBusy = busy;
        updateBabySharkButton();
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
        openBrowser(input);
    }

    private void openBrowser(String input) {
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

    private void showBaLongSourceResult(TvScan scan, ScanChannel target, String result, int color) {
        scan.repair.reportedSources.add(target);
        String mark = "OK".equals(result) ? "✓ OK" : "✕ NO";
        showStatus(target.name + " : " + mark, color);
    }

    private void scanNextChannel(TvScan scan, boolean openFreshPage) {
        ScanChannel target = scan.target();
        if (target == null) {
            if (scan.repair != null) {
                finishBaLong(scan);
            } else {
                stopAutoScan("Đã dò " + scan.index + " kênh · Có link " + scan.found
                    + " · Chưa có " + (scan.index - scan.found), scan.found == 0 ? MUTED : MINT);
            }
            return;
        }
        showStatus((scan.repair == null ? "Đang dò " : "Đang dò nguồn ")
            + (scan.index + 1) + "/" + scan.channels.size() + " · " + target.name
            + (scan.repair == null ? "" : " · Đang kiểm tra"), MUTED);
        scan.previousUrls.clear();
        scheduleScan(scan, () -> finishScanChannel(scan), SCAN_CHANNEL_TIMEOUT);

        if (scan.repair != null) {
            startBaLongSource(scan, target);
            return;
        }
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
        if (target == null || currentResult == null) {
            return false;
        }
        if (scan.repair == null) {
            return target.pageKey.equals(currentResult.pageKey);
        }
        return isCurrentRepairPage(scan, Uri.parse(currentResult.pageUrl));
    }

    private boolean isCurrentRepairPage(TvScan scan, Uri page) {
        ScanChannel target = scan.target();
        if (target == null || scan.repair.activeTarget != target) {
            return false;
        }
        if (target.channelId != null) {
            return isTv360Channel(page) && target.channelId.equals(page.getQueryParameter("ch"));
        }
        return scan.repair.expectedPage != null && sameSourcePage(Uri.parse(scan.repair.expectedPage), page);
    }

    private static boolean sameSourcePage(Uri expected, Uri page) {
        String expectedPath = expected.getEncodedPath();
        String pagePath = page.getEncodedPath();
        boolean samePath = TextUtils.equals(expectedPath, pagePath)
            || (TextUtils.isEmpty(expectedPath) && "/".equals(pagePath));
        return samePath && expected.getPort() == page.getPort() && expected.getScheme().equalsIgnoreCase(page.getScheme())
            && expected.getHost().equalsIgnoreCase(page.getHost())
            && TextUtils.equals(expected.getEncodedQuery(), page.getEncodedQuery())
            && TextUtils.equals(expected.getEncodedFragment(), page.getEncodedFragment());
    }

    private void finishScanChannel(TvScan scan) {
        ScanChannel target = scan.target();
        if (autoScan != scan || target == null || (scan.repair != null && scan.repair.activeTarget != target)) {
            return;
        }
        if (scan.fallback != null) {
            handler.removeCallbacks(scan.fallback);
            scan.fallback = null;
        }
        if (scan.repair != null) {
            if (!scan.repair.reportedSources.contains(target)) {
                showBaLongSourceResult(scan, target, "NO", ALERT);
            }
            cancelCandidateCheck(scan.repair);
            scan.repair.activeTarget = null;
            do {
                scan.index++;
                target = scan.target();
            } while (target != null && (scan.repair.replacements.containsKey(target.referenceKey)
                || scan.repair.rateLimitedHosts.contains(target.host)));
            scheduleScan(scan, () -> scanNextChannel(scan, true), 400);
            return;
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

    private void cancelCandidateCheck(Repair repair) {
        if (repair.candidateCheck != null) {
            repair.candidateCheck.cancel(true);
            repair.candidateCheck = null;
        }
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
        if (scan.repair != null) {
            cancelCandidateCheck(scan.repair);
            updateBabySharkButton();
            browserSlot.setKeepScreenOn(false);
        } else {
            autoScanButton.setText("Dò kênh");
        }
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
        boolean isTarget = target != null && (scan.repair == null ? key.equals(target.pageKey)
            : isCurrentRepairPage(scan, url));
        String name = isTarget ? target.name : defaultChannelName(url);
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

    private void configureWebSettings(WebView webView, boolean allowPopups) {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(allowPopups);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        if (desktopMode) {
            settings.setUserAgentString(webUserAgentString(settings.getUserAgentString()));
        }
    }

    private int webUserAgentMode() {
        int mode = getSharedPreferences(WEB_PREFS, MODE_PRIVATE)
            .getInt(WEB_USER_AGENT_MODE, DEFAULT_WEB_USER_AGENT_MODE);
        return mode < UA_SAFARI_MAC || mode > UA_FIREFOX_PC
            ? DEFAULT_WEB_USER_AGENT_MODE : mode;
    }

    private String webUserAgentLabel() {
        switch (webUserAgentMode()) {
            case UA_SAFARI_MAC:
                return "Safari macOS";
            case UA_FIREFOX_PC:
                return "Firefox PC";
            default:
                return "Chrome PC";
        }
    }

    private String webUserAgentString(String fallback) {
        switch (webUserAgentMode()) {
            case UA_SAFARI_MAC:
                return "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) "
                    + "AppleWebKit/605.1.15 (KHTML, like Gecko) "
                    + "Version/17.5 Safari/605.1.15";
            case UA_FIREFOX_PC:
                return "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:131.0) "
                    + "Gecko/20100101 Firefox/131.0";
            default:
                Matcher chrome = CHROME_MAJOR_VERSION.matcher(fallback == null ? "" : fallback);
                String version = chrome.find() ? chrome.group(1) + ".0.0.0" : "131.0.0.0";
                return "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
                    + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/"
                    + version + " Safari/537.36";
        }
    }

    private void saveWebUserAgentMode(int mode) {
        getSharedPreferences(WEB_PREFS, MODE_PRIVATE)
            .edit().putInt(WEB_USER_AGENT_MODE, mode).apply();
    }

    private void openWebUserAgentSettings(Button display) {
        String[] choices = {"Safari macOS", "Chrome PC", "Firefox PC"};
        int[] selected = {webUserAgentMode()};
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView title = label("User-Agent trình duyệt", 19, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setPadding(dp(4), 0, dp(4), dp(10));
        content.addView(title, new LinearLayout.LayoutParams(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(content)
            .create();
        Button[] optionButtons = new Button[choices.length];
        Runnable refreshOptions = () -> {
            for (int index = 0; index < optionButtons.length; index++) {
                Button option = optionButtons[index];
                boolean active = index == selected[0];
                option.setTextColor(active ? BACKGROUND : MINT);
                option.setBackground(rounded(active ? MINT : PANEL, active ? MINT : BORDER));
            }
        };
        for (int index = 0; index < choices.length; index++) {
            final int choice = index;
            Button option = action(choices[index], false);
            option.setTextSize(15);
            option.setGravity(Gravity.CENTER);
            option.setContentDescription("Chọn " + choices[index]);
            optionButtons[index] = option;
            content.addView(option, new LinearLayout.LayoutParams(-1, dp(44)));
            if (index + 1 < choices.length) {
                Space gap = new Space(this);
                content.addView(gap, new LinearLayout.LayoutParams(1, dp(6)));
            }
            option.setOnClickListener(view -> {
                selected[0] = choice;
                saveWebUserAgentMode(choice);
                display.setText("Trình duyệt: " + webUserAgentLabel());
                display.setContentDescription("User-Agent: " + webUserAgentLabel());
                if (capturePage != null) {
                    openPage(capturePage);
                }
                refreshOptions.run();
                dialog.dismiss();
            });
        }
        Space footerGap = new Space(this);
        content.addView(footerGap, new LinearLayout.LayoutParams(1, dp(8)));
        Button close = action("Đóng", false);
        content.addView(close, new LinearLayout.LayoutParams(-1, dp(42)));
        close.setOnClickListener(view -> dialog.dismiss());
        refreshOptions.run();
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(rounded(BACKGROUND, BORDER));
            dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.9f),
                WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private boolean webAudioEnabled() {
        return getSharedPreferences(WEB_PREFS, MODE_PRIVATE)
            .getBoolean(WEB_AUDIO_ENABLED, true);
    }

    private void saveWebAudioEnabled(boolean enabled) {
        getSharedPreferences(WEB_PREFS, MODE_PRIVATE)
            .edit().putBoolean(WEB_AUDIO_ENABLED, enabled).apply();
        applyWebAudioSetting(browser);
        applyWebAudioSetting(browserPopupView);
    }

    private void applyWebAudioSetting(WebView webView) {
        if (webView == null) {
            return;
        }
        String muted = webAudioEnabled() ? "false" : "true";
        String script = "(function(){"
            + "const muted=" + muted + ";"
            + "const apply=()=>document.querySelectorAll('audio,video').forEach(e=>{"
            + "e.muted=muted;e.defaultMuted=muted;});"
            + "apply();"
            + "const key='__urlM3u8AudioObserver';"
            + "if(window[key])window[key].disconnect();"
            + "if(document.documentElement){const o=new MutationObserver(apply);"
            + "o.observe(document.documentElement,{childList:true,subtree:true});window[key]=o;}"
            + "})()";
        webView.evaluateJavascript(script, null);
    }

    private void configureBrowser(WebView webView) {
        configureWebSettings(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri page = request.getUrl();
                if (!isWebUrl(page)) {
                    return true;
                }
                TvScan scan = autoScan;
                if (view == browser && request.isForMainFrame() && scan != null && scan.repair != null) {
                    ScanChannel target = scan.repair.activeTarget;
                    if (target == null) {
                        return true;
                    }
                    if (target.channelId == null) {
                        if (!openedPage && request.isRedirect()) {
                            scan.repair.expectedPage = page.toString();
                        }
                        return !isCurrentRepairPage(scan, page);
                    }
                }
                return false;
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
                applyWebAudioSetting(view);
            }

            @Override public void onPageFinished(WebView view, String url) {
                applyWebAudioSetting(view);
                if (view == browser && url.equals(capturePage)) {
                    showPageReady();
                }
            }

            @Override public void onReceivedError(
                WebView view, WebResourceRequest request, WebResourceError error) {
                if (view == browser && request.isForMainFrame() && !hasCurrentPlaylist()) {
                    TvScan scan = autoScan;
                    if (scan != null && scan.repair != null && isCurrentRepairPage(scan, request.getUrl())) {
                        finishScanChannel(scan);
                        return;
                    }
                    pageFailed = true;
                    progress.setVisibility(View.INVISIBLE);
                    updateStatus("Không mở được trang. Kiểm tra kết nối hoặc URL.", ALERT);
                }
            }

            @Override public void onReceivedHttpError(
                WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (view == browser && request.isForMainFrame()) {
                    int code = response.getStatusCode();
                    TvScan scan = autoScan;
                    if (scan != null && scan.repair != null && isCurrentRepairPage(scan, request.getUrl())) {
                        if (code == 429) {
                            scan.repair.rateLimitedHosts.add(scan.target().host);
                        }
                        pageFailed = true;
                        finishScanChannel(scan);
                    } else if (!hasCurrentPlaylist()) {
                        pageFailed = true;
                        updateStatus("Trang trả lỗi HTTP " + code + ".", ALERT);
                    }
                }
            }

            @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                if (view == browser) {
                    TvScan scan = autoScan;
                    if (scan != null && scan.repair != null && scan.repair.activeTarget != null) {
                        releaseBrowser();
                        finishScanChannel(scan);
                        return true;
                    }
                    closeBrowser();
                    blankBrowser.setVisibility(View.VISIBLE);
                    progress.setVisibility(View.INVISIBLE);
                    updateStatus("Trình duyệt đã dừng. Bấm OK để thử lại.", ALERT);
                }
                return true;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onCreateWindow(WebView view, boolean isDialog, boolean userGesture, Message result) {
                if (view != browser || !userGesture || autoScan != null || browserPopup != null
                    || isFinishing() || isDestroyed()) {
                    return false;
                }
                showBrowserPopup((WebView.WebViewTransport) result.obj);
                result.sendToTarget();
                return true;
            }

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

    private void showBrowserPopup(WebView.WebViewTransport transport) {
        WebView popup = new WebView(this);
        browserPopupView = popup;
        configureWebSettings(popup, false);
        FrameLayout content = new FrameLayout(this);
        content.addView(popup, new FrameLayout.LayoutParams(-1, -1));
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Cửa sổ web")
            .setView(content)
            .setPositiveButton("Đóng", null)
            .create();
        browserPopup = dialog;
        dialog.setOnDismissListener(ignored -> {
            if (browserPopup == dialog) {
                browserPopup = null;
            }
            if (browserPopupView == popup) {
                browserPopupView = null;
            }
            content.removeView(popup);
            popup.destroy();
        });
        popup.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !isWebUrl(request.getUrl());
            }

            @Override public void onPageStarted(WebView view, String url, Bitmap favicon) {
                applyWebAudioSetting(view);
                Uri page = Uri.parse(url);
                if (isWebUrl(page)) {
                    int port = page.getPort();
                    dialog.setTitle(page.getScheme() + "://" + page.getHost() + (port < 0 ? "" : ":" + port));
                } else {
                    dialog.setTitle("Cửa sổ web");
                }
            }

            @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                dialog.dismiss();
                return true;
            }
        });
        popup.setWebChromeClient(new WebChromeClient() {
            @Override public void onCloseWindow(WebView window) {
                dialog.dismiss();
            }
        });
        dialog.show();
        dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        transport.setWebView(popup);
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
        if (scan != null && scan.repair != null) {
            return;
        }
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

        updateManualResultsVisibility();
        resultsPanel.requestLayout();
        resultsAdapter.notifyDataSetChanged();
        if (position == 0 && atTop) {
            resultsList.setSelection(0);
        }
    }

    private void updateManualResultsVisibility() {
        if (resultsPanel == null) {
            return;
        }
        resultsPanel.setVisibility(!babySharkRun && !resultItems.isEmpty() ? View.VISIBLE : View.GONE);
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
            View.OnClickListener copy = found ? view -> LinkClipboard.copy(MainActivity.this, url) : null;
            detail.setOnClickListener(copy);
            detail.setClickable(found);
            mediaDetails.setOnClickListener(copy);
            mediaDetails.setClickable(found);
            View.OnLongClickListener preview = found ? view -> {
                showLink(item);
                return true;
            } : null;
            detail.setOnLongClickListener(preview);
            detail.setLongClickable(found);
            mediaDetails.setOnLongClickListener(preview);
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
            .setPositiveButton("Sao chép URL", (dialog, which) -> LinkClipboard.copy(this, item.url))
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
        if (autoScan == null && !maintenanceBusy) {
            showStatus(message, color);
        }
    }

    private void showStatus(String message, int color) {
        if (!TextUtils.isEmpty(message) && babySharkRun) {
            appendBabySharkStatus(message, color);
        }
        resultsPanel.forceLayout();
        status.setVisibility(TextUtils.isEmpty(message) ? View.GONE : View.VISIBLE);
        status.setText(message);
        status.setTextColor(color);
    }

    private void appendBabySharkStatus(String message, int color) {
        if (TextUtils.isEmpty(message)) {
            return;
        }
        String line = message.replace('\n', ' ');
        if (babySharkStatusLog.isEmpty() || !line.equals(babySharkStatusLog.get(babySharkStatusLog.size() - 1))) {
            babySharkStatusLog.add(line);
            babySharkStatusColors.add(color);
            while (babySharkStatusLog.size() > MAX_BABY_SHARK_STATUS_LINES) {
                babySharkStatusLog.remove(0);
                babySharkStatusColors.remove(0);
            }
        }
        refreshBabySharkStatusView();
    }

    private void refreshBabySharkStatusView() {
        if (babySharkStatusView == null) {
            return;
        }
        updateBabySharkPanelVisibility();
        if (babySharkStatusLog.isEmpty()) {
            babySharkStatusView.setText("Chưa chạy URL m3u8 Scan.");
        } else {
            SpannableStringBuilder text = new SpannableStringBuilder();
            for (int index = 0; index < babySharkStatusLog.size(); index++) {
                if (index > 0) {
                    text.append('\n');
                }
                int start = text.length();
                text.append(babySharkStatusLog.get(index));
                int color = index < babySharkStatusColors.size()
                    ? babySharkStatusColors.get(index) : MUTED;
                text.setSpan(new ForegroundColorSpan(color), start, text.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            babySharkStatusView.setText(text);
        }
        if (babySharkStatusScroll != null) {
            babySharkStatusScroll.post(() -> babySharkStatusScroll.fullScroll(View.FOCUS_DOWN));
        }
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
        releaseBrowser();
    }

    private void releaseBrowser() {
        if (browserPopup != null) {
            browserPopup.dismiss();
        }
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
        activityResumed = false;
        if (foregroundActivity == this) {
            foregroundActivity = null;
        }
        boolean resetBabySharkOnResume = babySharkRun;
        handler.removeCallbacks(babySharkTick);
        handler.removeCallbacks(babySharkCountdownTick);
        updateBabySharkButton();
        if (babySharkRun) {
            saveBabySharkEnabled(false);
            stopBabyShark("URL m3u8 Scan tạm dừng khi ứng dụng rời màn hình.", MUTED);
        } else {
            stopAutoScan("Đã dừng dò kênh.", MUTED);
        }
        if (resetBabySharkOnResume) {
            babySharkSessionStarted = false;
            releaseBrowser();
            channelResults.clear();
            resultItems.clear();
            if (resultsAdapter != null) {
                resultsAdapter.notifyDataSetChanged();
            }
            if (resultsPanel != null) {
                resultsPanel.setVisibility(View.GONE);
            }
            babySharkStatusLog.clear();
            babySharkStatusColors.clear();
            refreshBabySharkStatusView();
        }
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        activityResumed = true;
        foregroundActivity = this;
        if (!babySharkSessionStarted) {
            babySharkSessionStarted = true;
        }
        rearmExistingBabySharkAlarm();
        scheduleBabySharkTick();
        handler.post(this::startNotificationRequestedBabySharkRun);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.getBooleanExtra(BABY_SHARK_RUN_NEXT_SCAN, false)) {
            runNextBabySharkFromNotification = true;
            handler.post(this::startNotificationRequestedBabySharkRun);
        }
    }

    @Override protected void onDestroy() {
        if (foregroundActivity == this) {
            foregroundActivity = null;
        }
        M3uCheckService.removeObserver(babySharkScanObserver);
        handler.removeCallbacks(babySharkTick);
        handler.removeCallbacks(babySharkCountdownTick);
        if (updatedM3uDialog != null) {
            updatedM3uDialog.dismiss();
            updatedM3uDialog = null;
        }
        closeBrowser();
        nimoWorker.shutdownNow();
        qualityWorker.shutdownNow();
        maintenanceWorker.shutdownNow();
        super.onDestroy();
    }
}
