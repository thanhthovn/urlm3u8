package vn.url24p24.m3u8;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

final class M3uProbe {
    private static final int LIST_LIMIT = 8 * 1024 * 1024;
    private static final int MANIFEST_LIMIT = 1024 * 1024;
    private static final int SAMPLE_SIZE = 512;
    private static final int MAX_CANDIDATES = 4;
    private static final int MEDIA_TIMEOUT = 12000;
    private static final Pattern EXTINF_ATTRIBUTE = Pattern.compile(
        "(?:^|\\s)([A-Za-z0-9_-]+)\\s*=\\s*(?:\"([^\"]*)\"|([^,\\s]+))");

    static final class Channel {
        final String name;
        final String url;
        final String userAgent;
        final String referer;
        final boolean hasDeclaredName;
        final String tvgId;

        Channel(String name, String url, String userAgent, String referer) {
            this(name, url, userAgent, referer, true, null);
        }

        private Channel(String name, String url, String userAgent, String referer, boolean hasDeclaredName, String tvgId) {
            this.name = name;
            this.url = url;
            this.userAgent = userAgent;
            this.referer = referer;
            this.hasDeclaredName = hasDeclaredName;
            this.tvgId = tvgId;
        }
    }

    static final class CheckResult {
        final String failure;
        final String quality;

        CheckResult(String failure, String quality) {
            this.failure = failure;
            this.quality = quality;
        }
    }

    static final class PlaylistQuality {
        static final PlaylistQuality UNKNOWN = new PlaylistQuality(null, Collections.emptyMap());

        final String label;
        final Map<String, String> renditions;

        PlaylistQuality(String label, Map<String, String> renditions) {
            this.label = label;
            this.renditions = renditions;
        }
    }

    private static final class Response implements Closeable {
        final HttpURLConnection connection;
        final URI address;
        final BufferedInputStream body;

        Response(HttpURLConnection connection, URI address) throws IOException {
            this.connection = connection;
            this.address = address;
            this.body = new BufferedInputStream(connection.getInputStream());
        }

        @Override public void close() throws IOException {
            try {
                body.close();
            } finally {
                connection.disconnect();
            }
        }
    }

    private static final class Segment {
        final String reference;
        final String key;
        final boolean encrypted;
        final String initialization;
        final String range;
        final String iv;
        final long sequence;

        Segment(String reference, String key, boolean encrypted, String initialization, String range,
            String iv, long sequence) {
            this.reference = reference;
            this.key = key;
            this.encrypted = encrypted;
            this.initialization = initialization;
            this.range = range;
            this.iv = iv;
            this.sequence = sequence;
        }
    }

    private M3uProbe() {}

    static final class Playlist {
        final String text;
        final URI address;

        Playlist(String text, URI address) {
            this.text = text;
            this.address = address;
        }
    }

    static Playlist loadPlaylist(String url) throws IOException {
        long deadline = deadline(25000);
        try (Response response = open(parseUri(url), null, null, deadline)) {
            String text = new String(readBytes(response.body, LIST_LIMIT, deadline), StandardCharsets.UTF_8);
            return new Playlist(text, response.address);
        }
    }

    static List<Channel> load(String url) throws IOException {
        Playlist playlist = loadPlaylist(url);
        return parseList(playlist.text, playlist.address);
    }

    static List<Channel> parseList(String text, URI base) throws IOException {
        text = text.trim();
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1).trim();
        }
        List<Channel> channels = new ArrayList<>();
        if (text.startsWith("#EXTM3U") && text.contains("\n#EXT-X-")) {
            channels.add(new Channel(fallbackName(base), base.toString(), null, null, false, null));
            return channels;
        }

        boolean extended = text.startsWith("#EXTM3U");
        String name = "";
        String tvgId = null;
        String userAgent = null;
        String referer = null;
        for (String raw : text.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.startsWith("#EXTINF:")) {
                extended = true;
                int separator = channelNameSeparator(line);
                name = channelTitle(line, separator);
                tvgId = extinfTvgId(line, separator < 0 ? line.length() : separator);
                userAgent = null;
                referer = null;
            } else if (line.startsWith("#EXTVLCOPT:")) {
                String option = line.substring(11);
                if (option.startsWith("http-user-agent=")) {
                    userAgent = option.substring(16);
                } else if (option.startsWith("http-referrer=") || option.startsWith("http-referer=")) {
                    referer = option.substring(option.indexOf('=') + 1);
                }
            } else if (!line.isEmpty() && !line.startsWith("#")
                && (extended || line.matches("[A-Za-z][A-Za-z0-9+.-]*://.*"))) {
                int optionsAt = line.indexOf('|');
                String reference = optionsAt < 0 ? line : line.substring(0, optionsAt).trim();
                if (optionsAt >= 0) {
                    for (String option : line.substring(optionsAt + 1).split("&")) {
                        int equal = option.indexOf('=');
                        if (equal < 1) {
                            continue;
                        }
                        String header = option.substring(0, equal).trim();
                        String value = decodeOption(option.substring(equal + 1));
                        if (header.equalsIgnoreCase("User-Agent")) {
                            userAgent = value;
                        } else if (header.equalsIgnoreCase("Referer") || header.equalsIgnoreCase("Referrer")) {
                            referer = value;
                        }
                    }
                }
                URI resolved = null;
                try {
                    resolved = base.resolve(URI.create(reference));
                } catch (IllegalArgumentException invalid) {
                    // Keep the entry so the scan can report it as FAILED.
                }
                String address = resolved == null ? reference : resolved.toString();
                String channelName = name.isEmpty()
                    ? (resolved == null ? "Kênh " + (channels.size() + 1) : fallbackName(resolved))
                    : name;
                channels.add(new Channel(channelName, address, userAgent, referer, !name.isEmpty(), tvgId));
                name = "";
                tvgId = null;
                userAgent = null;
                referer = null;
            }
        }
        if (channels.isEmpty()) {
            throw new IOException("Danh sách M3U không có link kênh.");
        }
        return channels;
    }

    private static int channelNameSeparator(String line) {
        boolean quoted = false;
        for (int index = 8; index < line.length(); index++) {
            char character = line.charAt(index);
            if (character == '"') {
                quoted = !quoted;
            } else if (character == ',' && !quoted) {
                return index;
            }
        }
        return -1;
    }

    private static String channelTitle(String line, int separator) {
        if (separator >= 0) {
            String displayName = line.substring(separator + 1).trim();
            if (!displayName.isEmpty()) {
                return displayName;
            }
        }
        String name = attribute(line, "tvg-name");
        return name == null ? "" : name.trim();
    }

    private static String extinfTvgId(String line, int end) {
        Matcher attributes = EXTINF_ATTRIBUTE.matcher(line).region(8, end);
        while (attributes.find()) {
            if (attributes.group(1).equalsIgnoreCase("tvg-id")) {
                String value = attributes.group(2) == null ? attributes.group(3) : attributes.group(2);
                return value.trim().isEmpty() ? null : value;
            }
        }
        return null;
    }

    private static String fallbackName(URI address) {
        String path = address.getPath();
        if (path != null && !path.isEmpty() && !path.endsWith("/")) {
            return path.substring(path.lastIndexOf('/') + 1);
        }
        return address.getHost() == null ? "Kênh chưa có tên" : address.getHost();
    }

    private static String decodeOption(String value) {
        try {
            return URLDecoder.decode(value, "UTF-8");
        } catch (Exception malformed) {
            return value;
        }
    }

    static CheckResult check(Channel channel) {
        return check(channel, false);
    }

    static CheckResult checkLive(Channel channel) {
        return check(channel, true);
    }

    private static CheckResult check(Channel channel, boolean liveOnly) {
        try {
            String quality = verifyStream(parseUri(channel.url), channel, 0, deadline(MEDIA_TIMEOUT),
                new HashSet<>(), liveOnly);
            return new CheckResult(null, quality);
        } catch (SocketTimeoutException timeout) {
            return new CheckResult("Hết thời gian chờ.", null);
        } catch (IOException unavailable) {
            String message = unavailable.getMessage();
            return new CheckResult(message == null || message.startsWith("http")
                ? "Không kết nối được tới luồng." : message, null);
        }
    }

    static PlaylistQuality inspectQuality(String url, String userAgent, String referer) {
        long deadline = deadline(5000);
        Channel channel = new Channel("", url, userAgent, referer);
        try (Response response = open(parseUri(url), channel, null, deadline)) {
            if (utf8(peek(response.body, deadline)).startsWith("#EXTM3U")) {
                return parseQuality(readText(response.body, MANIFEST_LIMIT, deadline), response.address);
            }
        } catch (IOException ignored) {
            // A captured link can require cookies or expire before this optional lookup.
        }
        return PlaylistQuality.UNKNOWN;
    }

    static PlaylistQuality parseQuality(String manifest, URI base) {
        TreeSet<Integer> heights = new TreeSet<>(Collections.reverseOrder());
        Map<String, String> renditions = new HashMap<>();
        int pendingHeight = 0;
        for (String raw : manifest.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.startsWith("#EXT-X-STREAM-INF:")) {
                pendingHeight = resolutionHeight(attribute(line, "RESOLUTION"));
            } else if (line.startsWith("#EXT-X-MEDIA:") && "AUDIO".equals(attribute(line, "TYPE"))) {
                String reference = attribute(line, "URI");
                addRendition(renditions, base, reference, "Âm thanh");
            } else if (!line.isEmpty() && !line.startsWith("#")) {
                if (pendingHeight > 0) {
                    if (addRendition(renditions, base, line, pendingHeight + "p")) {
                        heights.add(pendingHeight);
                    }
                    pendingHeight = 0;
                }
            }
        }
        ArrayList<String> labels = new ArrayList<>();
        for (int height : heights) {
            labels.add(height + "p");
        }
        return new PlaylistQuality(labels.isEmpty() ? null : String.join(" · ", labels), renditions);
    }

    private static boolean addRendition(Map<String, String> variants, URI base, String reference, String quality) {
        if (reference != null) {
            try {
                variants.put(resolve(base, reference).toString(), quality);
                return true;
            } catch (IOException ignored) {
                // Ignore malformed rendition URIs while retaining the other variants.
            }
        }
        return false;
    }

    private static int resolutionHeight(String resolution) {
        if (resolution == null || !resolution.matches("[0-9]{1,5}[xX][0-9]{1,5}")) {
            return 0;
        }
        String[] size = resolution.split("[xX]");
        return Integer.parseInt(size[0]) > 0 ? Integer.parseInt(size[1]) : 0;
    }

    private static String verifyStream(URI url, Channel channel, int depth, long deadline, Set<URI> visited,
        boolean liveOnly)
        throws IOException {
        if (depth >= 4 || !visited.add(url)) {
            throw new IOException("Playlist lồng nhau hoặc lặp lại.");
        }
        String manifest;
        URI base;
        try (Response response = open(url, channel, null, deadline)) {
            byte[] prefix = peek(response.body, deadline);
            if (!utf8(prefix).startsWith("#EXTM3U")) {
                if (!liveOnly && isMedia(prefix, response.connection.getContentType())) {
                    return null;
                }
                throw new IOException("Máy chủ không trả dữ liệu media.");
            }
            manifest = readText(response.body, MANIFEST_LIMIT, deadline);
            base = response.address;
        }

        if (manifest.contains("#EXT-X-STREAM-INF:") || !manifest.contains("\n#EXT-X-")) {
            int attempts = 0;
            IOException failure = new IOException("Playlist không có luồng con.");
            for (String raw : manifest.split("\\r?\\n")) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                try {
                    String verified = verifyStream(resolve(base, line), channel, depth + 1, deadline, visited, liveOnly);
                    String advertised = parseQuality(manifest, base).label;
                    return advertised == null ? verified : advertised;
                } catch (IOException unavailable) {
                    failure = unavailable;
                    if (++attempts >= MAX_CANDIDATES) {
                        break;
                    }
                }
            }
            throw failure;
        }

        if (liveOnly && manifest.contains("#EXT-X-ENDLIST")) {
            throw new IOException("Playlist đã kết thúc hoặc là video theo yêu cầu.");
        }
        List<Segment> segments = new ArrayList<>();
        List<Segment> parts = new ArrayList<>();
        String key = null;
        boolean encrypted = false;
        String initialization = null;
        String range = null;
        String iv = null;
        long sequence = 0;
        long nextOffset = 0;
        for (String raw : manifest.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.startsWith("#EXT-X-MEDIA-SEQUENCE:")) {
                try {
                    sequence = Long.parseLong(line.substring(22).trim());
                } catch (NumberFormatException invalid) {
                    throw new IOException("Số thứ tự phân đoạn HLS không hợp lệ.");
                }
            } else if (line.startsWith("#EXT-X-KEY:")) {
                String method = attribute(line, "METHOD");
                String format = attribute(line, "KEYFORMAT");
                encrypted = method != null && !method.equals("NONE");
                key = "AES-128".equals(method) && (format == null || "identity".equals(format))
                    ? attribute(line, "URI") : null;
                iv = attribute(line, "IV");
            } else if (line.startsWith("#EXT-X-MAP:")) {
                initialization = attribute(line, "URI");
            } else if (line.startsWith("#EXT-X-BYTERANGE:")) {
                String[] span = line.substring(17).split("@", 2);
                try {
                    long length = Long.parseLong(span[0]);
                    long offset = span.length == 2 ? Long.parseLong(span[1]) : nextOffset;
                    if (length > 0 && offset >= 0 && offset <= Long.MAX_VALUE - length) {
                        range = "bytes=" + offset + "-" + (offset + Math.min(length, SAMPLE_SIZE) - 1);
                        nextOffset = offset + length;
                    }
                } catch (NumberFormatException invalid) {
                    range = null;
                }
            } else if (line.startsWith("#EXT-X-PART:")) {
                String reference = attribute(line, "URI");
                if (reference != null) {
                    parts.add(new Segment(reference, key, encrypted, initialization, null, iv, sequence));
                }
            } else if (!line.isEmpty() && !line.startsWith("#")) {
                segments.add(new Segment(line, key, encrypted, initialization, range, iv, sequence++));
                range = null;
            }
        }

        List<Segment> candidates = segments.isEmpty() ? parts : segments;
        IOException failure = new IOException("Playlist không có phân đoạn media.");
        for (int index = candidates.size() - 1; index >= Math.max(0, candidates.size() - MAX_CANDIDATES); index--) {
            Segment segment = candidates.get(index);
            try {
                byte[] secret = null;
                if (segment.encrypted) {
                    if (segment.key == null) {
                        throw new IOException("Luồng yêu cầu phương thức mã hóa chưa hỗ trợ.");
                    }
                    try (Response keyResponse = open(resolve(base, segment.key), channel, null, deadline)) {
                        secret = sample(keyResponse.body, 17, deadline);
                        if (secret.length != 16) {
                            throw new IOException("Không đọc được khóa AES-128 của luồng.");
                        }
                    }
                }
                if (segment.initialization != null) {
                    verifySegment(resolve(base, segment.initialization), channel, null, secret, segment, true, deadline);
                }
                verifySegment(resolve(base, segment.reference), channel, segment.range, secret, segment, false, deadline);
                return null;
            } catch (IOException unavailable) {
                failure = unavailable;
            }
        }
        throw failure;
    }

    private static void verifySegment(URI address, Channel channel, String range, byte[] secret,
        Segment segment, boolean initialization, long deadline) throws IOException {
        try (Response response = open(address, channel, range, deadline)) {
            byte[] bytes = sample(response.body, SAMPLE_SIZE, deadline);
            if (secret == null && isMedia(bytes, response.connection.getContentType())) {
                return;
            }
            if (secret != null && ((initialization && isMedia(bytes, null))
                || isMedia(decryptSample(bytes, secret, segment), null))) {
                return;
            }
            throw new IOException("Phân đoạn không chứa dữ liệu media đọc được.");
        }
    }

    private static byte[] decryptSample(byte[] bytes, byte[] secret, Segment segment) throws IOException {
        try {
            String source = segment.iv == null ? Long.toHexString(segment.sequence) : segment.iv;
            String hex = source.replaceFirst("^0[xX]", "");
            if (!hex.matches("[0-9a-fA-F]{1,32}")) {
                throw new IOException("IV AES-128 của luồng không hợp lệ.");
            }
            byte[] value = new BigInteger(hex, 16).toByteArray();
            byte[] iv = new byte[16];
            int size = Math.min(value.length, iv.length);
            System.arraycopy(value, value.length - size, iv, iv.length - size, size);

            Cipher cipher = Cipher.getInstance("AES/CBC/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(secret, "AES"), new IvParameterSpec(iv));
            return cipher.doFinal(bytes, 0, bytes.length - bytes.length % 16);
        } catch (java.security.GeneralSecurityException invalid) {
            throw new IOException("Không đọc được phân đoạn AES-128.", invalid);
        }
    }

    private static String attribute(String line, String name) {
        Matcher pattern = Pattern.compile("(?:^|[,:\\s])" + Pattern.quote(name)
            + "=(?:\"([^\"]*)\"|([^,\\s]+))", Pattern.CASE_INSENSITIVE).matcher(line);
        if (pattern.find()) {
            return pattern.group(1) == null ? pattern.group(2) : pattern.group(1);
        }
        return null;
    }

    private static byte[] peek(BufferedInputStream input, long deadline) throws IOException {
        input.mark(SAMPLE_SIZE);
        byte[] data = sample(input, SAMPLE_SIZE, deadline);
        input.reset();
        return data;
    }

    private static byte[] sample(InputStream input, int limit, long deadline) throws IOException {
        ByteArrayOutputStream result = new ByteArrayOutputStream(limit);
        byte[] data = new byte[limit];
        while (result.size() < limit) {
            checkTime(deadline);
            int bytes = input.read(data, 0, limit - result.size());
            if (bytes < 0) {
                break;
            }
            result.write(data, 0, bytes);
        }
        return result.toByteArray();
    }

    private static String readText(InputStream input, int limit, long deadline) throws IOException {
        return utf8(readBytes(input, limit, deadline));
    }

    private static byte[] readBytes(InputStream input, int limit, long deadline) throws IOException {
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        byte[] data = new byte[8192];
        while (true) {
            checkTime(deadline);
            int bytes = input.read(data);
            if (bytes < 0) {
                return result.toByteArray();
            }
            if (result.size() + bytes > limit) {
                throw new IOException("Danh sách M3U vượt quá giới hạn tải.");
            }
            result.write(data, 0, bytes);
        }
    }

    private static String utf8(byte[] data) {
        String value = new String(data, StandardCharsets.UTF_8).trim();
        return value.startsWith("\uFEFF") ? value.substring(1).trim() : value;
    }

    private static boolean isMostlyText(byte[] bytes) {
        String text = new String(bytes, StandardCharsets.UTF_8);
        int nonText = 0;
        for (int index = 0; index < text.length(); index++) {
            char value = text.charAt(index);
            if (value == '\uFFFD' || (Character.isISOControl(value)
                && value != '\r' && value != '\n' && value != '\t')) {
                nonText++;
            }
        }
        return nonText <= text.length() / 32;
    }

    private static boolean isMedia(byte[] bytes, String contentType) {
        if (bytes.length < 8) {
            return false;
        }
        String prefix = new String(bytes, 0, Math.min(bytes.length, 12), StandardCharsets.ISO_8859_1);
        String box = prefix.substring(4, 8);
        if ((bytes.length > 188 && bytes[0] == 0x47 && bytes[188] == 0x47)
            || box.equals("ftyp") || box.equals("styp") || box.equals("moof") || box.equals("moov")
            || prefix.startsWith("ID3") || prefix.startsWith("OggS") || prefix.startsWith("FLV")
            || ((bytes[0] & 0xff) == 0x1a && (bytes[1] & 0xff) == 0x45
                && (bytes[2] & 0xff) == 0xdf && (bytes[3] & 0xff) == 0xa3)
            || ((bytes[0] & 0xff) == 0xff && (bytes[1] & 0xe0) == 0xe0)) {
            return true;
        }
        String type = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        return (type.startsWith("video/") || type.startsWith("audio/") || type.startsWith("application/mp4"))
            && !isMostlyText(bytes);
    }

    private static Response open(URI address, Channel channel, String range, long deadline) throws IOException {
        for (int redirect = 0; redirect <= 5; redirect++) {
            int timeout = Math.min(5000, checkTime(deadline));
            if (!("http".equalsIgnoreCase(address.getScheme()) || "https".equalsIgnoreCase(address.getScheme()))
                || address.getHost() == null) {
                throw new IOException("Chỉ hỗ trợ link luồng HTTP hoặc HTTPS.");
            }
            HttpURLConnection connection = (HttpURLConnection) address.toURL().openConnection();
            try {
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(timeout);
                connection.setReadTimeout(timeout);
                connection.setRequestProperty("User-Agent", channel != null && validHeader(channel.userAgent)
                    ? channel.userAgent : "URL-m3u8/1.0");
                if (channel != null && validHeader(channel.referer)) {
                    connection.setRequestProperty("Referer", channel.referer);
                }
                if (range != null) {
                    connection.setRequestProperty("Range", range);
                }
                int status = connection.getResponseCode();
                String location = connection.getHeaderField("Location");
                if (status >= 300 && status < 400 && location != null) {
                    address = resolve(address, location);
                    connection.disconnect();
                    continue;
                }
                if (status < 200 || status >= 300) {
                    throw new IOException("HTTP " + status);
                }
                return new Response(connection, address);
            } catch (IOException | IllegalArgumentException unavailable) {
                connection.disconnect();
                if (unavailable instanceof SocketTimeoutException) {
                    throw (SocketTimeoutException) unavailable;
                }
                String message = unavailable.getMessage();
                if (message != null && message.startsWith("HTTP ")) {
                    throw new IOException(message);
                }
                throw new IOException("Không kết nối được tới máy chủ.", unavailable);
            }
        }
        throw new IOException("Link chuyển hướng quá nhiều lần.");
    }

    private static boolean validHeader(String value) {
        return value != null && !value.isEmpty() && value.length() < 2048
            && value.indexOf('\r') < 0 && value.indexOf('\n') < 0;
    }

    private static URI parseUri(String value) throws IOException {
        try {
            return URI.create(value);
        } catch (IllegalArgumentException malformed) {
            throw new IOException("URL không hợp lệ.");
        }
    }

    private static URI resolve(URI base, String reference) throws IOException {
        return base.resolve(parseUri(reference));
    }

    private static long deadline(int millis) {
        return System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(millis);
    }

    private static int checkTime(long deadline) throws IOException {
        if (Thread.currentThread().isInterrupted()) {
            throw new IOException("Đã dừng kiểm tra.");
        }
        long remaining = deadline - System.nanoTime();
        if (remaining <= 0) {
            throw new SocketTimeoutException();
        }
        return (int) Math.max(1, TimeUnit.NANOSECONDS.toMillis(remaining));
    }
}
