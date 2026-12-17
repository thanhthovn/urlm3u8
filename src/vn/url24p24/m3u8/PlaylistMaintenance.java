package vn.url24p24.m3u8;

import android.content.Context;
import android.util.AtomicFile;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class PlaylistMaintenance {
    static final String BALANCE_FILE_NAME = "balance.json";
    static final String PLAYLIST_FILE_NAME = "TVThanhTho.m3u";
    static final String SOURCE_URL = "https://raw.githubusercontent.com/thanhthovn/iOSPremium/"
        + "refs/heads/main/" + PLAYLIST_FILE_NAME;
    private static final String CUSTOM_PREVIEW_FILE_NAME = "playlist-da-cap-nhat.m3u";
    private static final Pattern LINES = Pattern.compile("[^\\n]+");
    private static final Pattern ABSOLUTE_URL_LINE = Pattern.compile("[A-Za-z][A-Za-z0-9+.-]*://.*");
    private static final Pattern PLAYER_DESCRIPTION = Pattern.compile(
        "\\s*[:–—-]\\s*xem\\s+(?:truc tuyen|online)\\b.*$|\\s*[|–—-]\\s*tv360\\s*$");
    private static final Pattern SUFFIX = Pattern.compile(
        "(?:[\\s.()\\[\\]_-]+|(?<=\\d))(?:truc\\s+tiep|full\\s*hd|fhd|uhd|hd|sd|4k|[0-9]{3,4}p)"
            + "[\\s.)\\]_-]*$");
    private static final String VINH_LONG_NAME = "(?:thvl|vinh ?long) ?([1-5])";
    private static final String VINH_LONG_BADGES =
        "(?:[ ._-]*(?:tv|truc tiep|full ?hd|fhd|uhd|hd|sd|4k|[0-9]{3,4}p))*";
    private static final Pattern VINH_LONG_STATION = Pattern.compile(VINH_LONG_NAME);
    private static final Pattern VINH_LONG_PLAYLIST_LABEL = Pattern.compile(
        VINH_LONG_NAME + VINH_LONG_BADGES + "\\s*\\|\\s*bao va ptth vinh long");
    private static final Pattern VINH_LONG_PLAYER_TITLE = Pattern.compile(
        "(?:kenh )?" + VINH_LONG_NAME + VINH_LONG_BADGES + "(?:\\s*:\\s*(?:kenh|xem)\\b.*)?");

    static final class Failure {
        final String name;
        final String url;
        final String userAgent;
        final String referer;
        final boolean hasDeclaredName;
        final String tvgId;

        Failure(String name, String url, String userAgent, String referer) {
            this(name, url, userAgent, referer, true);
        }

        Failure(String name, String url, String userAgent, String referer, boolean hasDeclaredName) {
            this(name, url, userAgent, referer, hasDeclaredName, null);
        }

        Failure(String name, String url, String userAgent, String referer, boolean hasDeclaredName, String tvgId) {
            this.name = name;
            this.url = url;
            this.userAgent = userAgent;
            this.referer = referer;
            this.hasDeclaredName = hasDeclaredName;
            this.tvgId = tvgId;
        }

        @Override public boolean equals(Object other) {
            if (!(other instanceof Failure)) {
                return false;
            }
            Failure channel = (Failure) other;
            return name.equals(channel.name) && url.equals(channel.url)
                && Objects.equals(userAgent, channel.userAgent) && Objects.equals(referer, channel.referer);
        }

        @Override public int hashCode() {
            return Objects.hash(name, url, userAgent, referer);
        }
    }

    static final class Replacement {
        private final String channelKey;
        private final String playerName;
        private final String sourceUrl;
        final String url;

        Replacement(String playerName, String url) {
            this(null, playerName, null, url);
        }

        Replacement(String channelKey, String playerName, String url) {
            this(channelKey, playerName, null, url);
        }

        private Replacement(String channelKey, String playerName, String sourceUrl, String url) {
            this.channelKey = channelKey;
            this.playerName = playerName;
            this.sourceUrl = sourceUrl;
            this.url = url;
        }

        static Replacement fromSource(String sourceUrl, String url) {
            return new Replacement(null, null, Objects.requireNonNull(sourceUrl), url);
        }

        private boolean matchesChannel(String key, Tv360ChannelIndex reference) {
            if (channelKey != null) {
                return channelKey.equals(key);
            }
            return sourceUrl == null ? key.equals(reference.resolvePlayerName(playerName))
                : reference.pages(key).contains(sourceUrl);
        }
    }

    static final class Rewrite {
        final String text;
        final List<Change> changes;
        final List<String> skipped;

        Rewrite(String text, List<Change> changes, List<String> skipped) {
            this.text = text;
            this.changes = changes;
            this.skipped = skipped;
        }
    }

    static final class Change {
        final String name;
        final String url;

        Change(String name, String url) {
            this.name = name;
            this.url = url;
        }
    }

    private PlaylistMaintenance() {}

    static String canonicalSourceUrl(String url) {
        if (url.equals("https://github.com/thanhthovn/iOSPremium/blob/main/" + PLAYLIST_FILE_NAME)
            || url.equals("https://raw.githubusercontent.com/thanhthovn/iOSPremium/main/" + PLAYLIST_FILE_NAME)) {
            return SOURCE_URL;
        }
        return url;
    }

    static final class Balance {
        final String sourceUrl;
        final int passed;
        final List<Failure> failures;

        Balance(String sourceUrl, int passed, List<Failure> failures) {
            this.sourceUrl = sourceUrl;
            this.passed = passed;
            this.failures = failures;
        }
    }

    static synchronized void saveBalance(Context context, String sourceUrl, List<M3uProbe.Channel> channels,
        M3uProbe.CheckResult[] results) throws IOException {
        if (channels.size() != results.length) {
            throw new IOException("Kết quả kiểm tra không khớp với danh sách kênh.");
        }
        String contents;
        try {
            JSONArray failed = new JSONArray();
            for (int index = 0; index < results.length; index++) {
                M3uProbe.CheckResult result = results[index];
                if (result != null && result.failure != null) {
                    M3uProbe.Channel channel = channels.get(index);
                    failed.put(new JSONObject().put("name", channel.name).put("url", channel.url)
                        .put("userAgent", channel.userAgent).put("referer", channel.referer)
                        .put("declaredName", channel.hasDeclaredName).put("tvgId", channel.tvgId));
                }
            }
            contents = new JSONObject().put("version", 1).put("sourceUrl", sourceUrl)
                .put("passed", results.length - failed.length()).put("channels", failed).toString();
        } catch (JSONException error) {
            throw new IOException("Không tạo được dữ liệu balance.json.", error);
        }

        writeUtf8(balanceFile(context), contents);
    }

    static String previewFileName(boolean githubSource) {
        return githubSource ? PLAYLIST_FILE_NAME : CUSTOM_PREVIEW_FILE_NAME;
    }

    static synchronized void savePreview(Context context, String text, boolean githubSource) throws IOException {
        writeUtf8(new AtomicFile(new File(context.getFilesDir(), previewFileName(githubSource))), text);
    }

    private static void writeUtf8(AtomicFile file, String text) throws IOException {
        FileOutputStream output = file.startWrite();
        try {
            output.write(text.getBytes(StandardCharsets.UTF_8));
            file.finishWrite(output);
        } catch (IOException | RuntimeException error) {
            file.failWrite(output);
            throw error;
        }
    }

    static synchronized String readBalanceForPreview(Context context) throws IOException {
        try {
            return readBalance(context).toString(2);
        } catch (JSONException error) {
            throw new IOException("Không đọc được balance.json. Hãy chạy lại OverThinking.", error);
        }
    }

    static synchronized Balance loadBalance(Context context) throws IOException {
        try {
            JSONObject state = readBalance(context);
            if (state.getInt("version") != 1) {
                throw new IOException("Phiên bản balance.json không tương thích. Hãy chạy lại OverThinking.");
            }
            JSONArray channels = state.getJSONArray("channels");
            List<Failure> failures = new ArrayList<>();
            for (int index = 0; index < channels.length(); index++) {
                JSONObject channel = channels.getJSONObject(index);
                failures.add(new Failure(channel.getString("name"), channel.getString("url"),
                    channel.optString("userAgent", null), channel.optString("referer", null),
                    channel.optBoolean("declaredName", true),
                    channel.isNull("tvgId") ? null : channel.getString("tvgId")));
            }
            return new Balance(state.optString("sourceUrl", SOURCE_URL), state.optInt("passed", -1), failures);
        } catch (JSONException error) {
            throw new IOException("Không đọc được balance.json. Hãy chạy lại OverThinking.", error);
        }
    }

    private static JSONObject readBalance(Context context) throws IOException, JSONException {
        try {
            return new JSONObject(new String(balanceFile(context).readFully(), StandardCharsets.UTF_8));
        } catch (FileNotFoundException missing) {
            throw new FileNotFoundException("Chưa có " + BALANCE_FILE_NAME + ". Hãy chạy OverThinking trước.");
        }
    }

    private static AtomicFile balanceFile(Context context) {
        return new AtomicFile(new File(context.getFilesDir(), BALANCE_FILE_NAME));
    }

    static String channelKey(String name) {
        String key = foldName(name);
        Matcher vinhLong = VINH_LONG_PLAYLIST_LABEL.matcher(key);
        return vinhLong.matches() ? "thvl" + vinhLong.group(1) : matchKey(key);
    }

    static String playerChannelKey(String name) {
        String key = foldName(name);
        Matcher vinhLong = VINH_LONG_PLAYER_TITLE.matcher(key);
        if (vinhLong.matches()) {
            return "thvl" + vinhLong.group(1);
        }
        key = PLAYER_DESCRIPTION.matcher(key).replaceFirst("").trim();
        return matchKey(key.replaceFirst("^xem\\s+(?:kenh\\s+)?", ""));
    }

    private static String foldName(String name) {
        return name == null ? "" : Normalizer.normalize(name, Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).replace('đ', 'd')
            .replaceAll("[\\p{Z}\\s]+", " ").trim();
    }

    private static String matchKey(String key) {
        Matcher suffix = SUFFIX.matcher(key);
        while (suffix.find()) {
            key = key.substring(0, suffix.start()).trim();
            suffix.reset(key);
        }
        key = key.replaceFirst("^(vtv|htv|thvl) (?=[0-9])", "$1");
        Matcher vinhLong = VINH_LONG_STATION.matcher(key);
        if (vinhLong.matches()) {
            return "thvl" + vinhLong.group(1);
        }
        if (key.matches("vtv ?(?:ct|can ?tho)")) {
            return "vtvcantho";
        }
        return key;
    }

    static List<Failure> recoverTvgIds(M3uProbe.Playlist playlist, List<Failure> failures) throws IOException {
        Map<Failure, Set<String>> idsByRow = new HashMap<>();
        for (M3uProbe.Channel entry : M3uProbe.parseList(playlist.text, playlist.address)) {
            Failure row = new Failure(entry.name, entry.url, entry.userAgent, entry.referer);
            idsByRow.computeIfAbsent(row, ignored -> new HashSet<>()).add(entry.tvgId);
        }

        List<Failure> recovered = new ArrayList<>(failures.size());
        for (Failure failure : failures) {
            Set<String> ids = idsByRow.get(failure);
            if (failure.tvgId == null && ids != null && ids.size() == 1 && !ids.contains(null)) {
                recovered.add(new Failure(failure.name, failure.url, failure.userAgent, failure.referer,
                    failure.hasDeclaredName, ids.iterator().next()));
            } else {
                recovered.add(failure);
            }
        }
        return recovered;
    }

    static Rewrite rewrite(M3uProbe.Playlist input, List<Failure> failures, Map<String, Replacement> replacements,
        Tv360ChannelIndex reference) {
        String source = input.text;
        boolean hasBom = source.startsWith("\uFEFF");
        String playlist = (hasBom ? source.substring(1) : source).trim();
        if (playlist.startsWith("#EXTM3U") && playlist.contains("\n#EXT-X-")) {
            return new Rewrite(source, Collections.emptyList(), skippedNames(failures, Collections.emptyMap()));
        }
        List<M3uProbe.Channel> channels;
        try {
            channels = M3uProbe.parseList(playlist, input.address);
        } catch (IOException invalid) {
            return new Rewrite(source, Collections.emptyList(), skippedNames(failures, Collections.emptyMap()));
        }
        List<int[]> offsets = urlOffsets(source, hasBom, playlist.startsWith("#EXTM3U"));
        if (offsets.size() != channels.size()) {
            return new Rewrite(source, Collections.emptyList(), skippedNames(failures, Collections.emptyMap()));
        }

        Map<Failure, Integer> failedCounts = new HashMap<>();
        Map<Failure, Set<String>> failedIds = new HashMap<>();
        for (Failure entry : failures) {
            if (entry.hasDeclaredName || entry.tvgId != null) {
                failedCounts.merge(entry, 1, Integer::sum);
                failedIds.computeIfAbsent(entry, ignored -> new HashSet<>()).add(entry.tvgId);
            }
        }
        Map<Failure, Integer> currentCounts = new HashMap<>();
        for (M3uProbe.Channel entry : channels) {
            Failure identity = new Failure(entry.name, entry.url, entry.userAgent, entry.referer);
            if (failedCounts.containsKey(identity)) {
                currentCounts.merge(identity, 1, Integer::sum);
            }
        }

        StringBuilder updated = new StringBuilder(source.length());
        Map<Failure, Integer> changedCounts = new HashMap<>();
        List<Change> changes = new ArrayList<>();
        int bufferStart = 0;
        for (int index = 0; index < channels.size(); index++) {
            M3uProbe.Channel entry = channels.get(index);
            Failure identity = new Failure(entry.name, entry.url, entry.userAgent, entry.referer);
            // Identical duplicate rows can only be changed when the scan failed every copy.
            if ((!entry.hasDeclaredName && entry.tvgId == null) || !currentCounts.containsKey(identity)
                || !currentCounts.get(identity).equals(failedCounts.get(identity))) {
                continue;
            }
            Set<String> originalIds = failedIds.get(identity);
            if (!originalIds.contains(null) && !originalIds.contains(entry.tvgId)) {
                continue;
            }
            String key = reference.resolve(entry.tvgId, entry.hasDeclaredName ? entry.name : null);
            if (key == null) {
                continue;
            }
            Replacement replacement = replacements.get(key);
            if (replacement == null || !replacement.matchesChannel(key, reference)
                || !isReplacementUrl(replacement.url) || entry.url.equals(replacement.url)) {
                continue;
            }
            int[] span = offsets.get(index);
            updated.append(source, bufferStart, span[0]).append(replacement.url);
            bufferStart = span[1];
            changedCounts.merge(identity, 1, Integer::sum);
            changes.add(new Change(entry.name, replacement.url));
        }
        return new Rewrite(updated.append(source, bufferStart, source.length()).toString(),
            changes, skippedNames(failures, changedCounts));
    }

    private static List<int[]> urlOffsets(String source, boolean hasBom, boolean extended) {
        List<int[]> offsets = new ArrayList<>();
        Matcher lines = LINES.matcher(source).region(hasBom ? 1 : 0, source.length());
        while (lines.find()) {
            String line = lines.group().trim();
            if (line.startsWith("#EXTINF:")) {
                extended = true;
            } else if (!line.isEmpty() && !line.startsWith("#")
                && (extended || ABSOLUTE_URL_LINE.matcher(line).matches())) {
                int start = lines.start();
                while (source.charAt(start) <= ' ') {
                    start++;
                }
                int pipe = line.indexOf('|');
                String reference = pipe < 0 ? line : line.substring(0, pipe).trim();
                offsets.add(new int[] {start, start + reference.length()});
            }
        }
        return offsets;
    }

    private static boolean isReplacementUrl(String value) {
        if (value == null) {
            return false;
        }
        try {
            URI url = URI.create(value);
            return url.getHost() != null && url.getRawUserInfo() == null
                && ("https".equalsIgnoreCase(url.getScheme()) || "http".equalsIgnoreCase(url.getScheme()));
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static List<String> skippedNames(List<Failure> failures, Map<Failure, Integer> changedCounts) {
        Map<Failure, Integer> remainingChanges = new HashMap<>(changedCounts);
        List<String> names = new ArrayList<>();
        for (Failure entry : failures) {
            int count = remainingChanges.getOrDefault(entry, 0);
            if ((!entry.hasDeclaredName && entry.tvgId == null) || count == 0) {
                names.add(entry.name);
            } else {
                remainingChanges.put(entry, count - 1);
            }
        }
        return names;
    }
}
