package vn.url24p24.m3u8;

import android.net.Uri;
import android.util.Base64;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Nimo TV room and HLS format adapted from Streamlink 8.6.3's nimotv plugin.
// See assets/STREAMLINK-LICENSE.txt.
final class NimoTv {
    private static final String MOBILE_ORIGIN = "https://m.nimo.tv/";
    private static final Pattern CHANNEL = Pattern.compile(
        "^/(live/[0-9]+|[a-zA-Z0-9_-]+)/?$");
    private static final Pattern ROOM = Pattern.compile(
        "var\\s+G_roomBaseInfo\\s*=\\s*(\\{.*?\\});\\s*</script>", Pattern.DOTALL);
    private static final Pattern CDN = Pattern.compile(
        "https?://([a-zA-Z]{2,3}\\.hls\\.nimo\\.tv/[a-zA-Z/]+)(?:V|&)");
    private static final int[] QUALITY_RATIOS = {6000, 2000, 1000, 500, 250};

    private NimoTv() {}

    static String channel(Uri uri) {
        String host = uri.getHost();
        if (host == null || uri.getPath() == null) {
            return null;
        }
        String name = host.toLowerCase(Locale.ROOT);
        if (!name.equals("nimo.tv") && !name.equals("www.nimo.tv") && !name.equals("m.nimo.tv")) {
            return null;
        }
        Matcher path = CHANNEL.matcher(uri.getPath());
        return path.matches() ? path.group(1) : null;
    }

    static String resolve(String channel, String userAgent) {
        try {
            HttpURLConnection room = connection(MOBILE_ORIGIN + channel, userAgent);
            JSONObject roomData;
            try (InputStream body = room.getInputStream();
                 ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
                byte[] chunk = new byte[8192];
                int bytesRead;
                while ((bytesRead = body.read(chunk)) != -1) {
                    if (buffer.size() + bytesRead > 4_000_000) {
                        return null;
                    }
                    buffer.write(chunk, 0, bytesRead);
                }
                Matcher roomObject = ROOM.matcher(new String(buffer.toByteArray(), StandardCharsets.UTF_8));
                if (!roomObject.find()) {
                    return null;
                }
                roomData = new JSONObject(roomObject.group(1));
            } finally {
                room.disconnect();
            }

            String encodedPackage = roomData.optString("mStreamPkg");
            if (roomData.optInt("liveStreamStatus") == 0 || encodedPackage.isEmpty()) {
                return null;
            }
            return findPlayable(decodeHex(encodedPackage), userAgent);
        } catch (Exception unavailable) {
            // The embedded browser stays available when room metadata or HLS is unavailable.
            return null;
        }
    }

    private static String findPlayable(String stream, String userAgent) throws Exception {
        Matcher cdn = CDN.matcher(stream);
        if (!cdn.find() || !stream.contains("appid=")) {
            return null;
        }

        String id = extract(stream, "id=([a-zA-Z0-9_-]+)");
        String appId = extract(stream, "appid=([0-9]+)");
        String timestamp = extract(stream, "tp=([0-9]+)");
        String expires = extract(stream, "wsTime=([a-zA-Z0-9_]+)");
        String clientType = extract(stream, "ctype=([^&A-Z]+)");
        String fm = extract(stream, "fm=([^&]+)");
        String prefix = new String(Base64.decode(Uri.decode(fm), Base64.DEFAULT), StandardCharsets.UTF_8)
            .split("_", 2)[0];

        long sequence = System.currentTimeMillis();
        String secretInput = prefix + "_0_" + id + "_" + sequence + "_" + expires;
        byte[] hash = MessageDigest.getInstance("MD5").digest(secretInput.getBytes(StandardCharsets.UTF_8));
        StringBuilder secret = new StringBuilder();
        for (byte value : hash) {
            secret.append(Character.forDigit((value & 0xff) >>> 4, 16));
            secret.append(Character.forDigit(value & 0xf, 16));
        }

        Uri.Builder base = Uri.parse("https://" + cdn.group(1) + id + ".m3u8").buildUpon()
            .appendQueryParameter("appid", appId)
            .appendQueryParameter("ctype", clientType)
            .appendQueryParameter("id", id)
            .appendQueryParameter("tp", timestamp)
            .appendQueryParameter("wsTime", expires)
            .appendQueryParameter("t", "110")
            .appendQueryParameter("sv", "2411271811")
            .appendQueryParameter("wsSecret", secret.toString())
            .appendQueryParameter("seqid", Long.toString(sequence))
            .appendQueryParameter("u", "0");

        for (int ratio : QUALITY_RATIOS) {
            if (Thread.currentThread().isInterrupted()) {
                return null;
            }
            String candidate = base.build().buildUpon()
                .appendQueryParameter("ratio", Integer.toString(ratio)).build().toString();
            if (isHls(candidate, userAgent)) {
                return candidate;
            }
        }
        return null;
    }

    private static boolean isHls(String url, String userAgent) {
        HttpURLConnection playlist = null;
        try {
            playlist = connection(url, userAgent);
            try (BufferedReader body = new BufferedReader(new InputStreamReader(
                playlist.getInputStream(), StandardCharsets.UTF_8))) {
                return "#EXTM3U".equals(body.readLine());
            }
        } catch (Exception unavailable) {
            return false;
        } finally {
            if (playlist != null) {
                playlist.disconnect();
            }
        }
    }

    private static HttpURLConnection connection(String url, String userAgent) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);
        connection.setRequestProperty("User-Agent", userAgent);
        connection.setRequestProperty("Referer", MOBILE_ORIGIN);
        return connection;
    }

    private static String extract(String text, String expression) {
        Matcher match = Pattern.compile(expression).matcher(text);
        if (!match.find()) {
            throw new IllegalArgumentException("Missing room metadata");
        }
        return match.group(1);
    }

    private static String decodeHex(String encoded) {
        if (encoded.length() % 2 != 0) {
            throw new IllegalArgumentException("Invalid room metadata");
        }
        byte[] data = new byte[encoded.length() / 2];
        for (int index = 0; index < data.length; index++) {
            int high = Character.digit(encoded.charAt(index * 2), 16);
            int low = Character.digit(encoded.charAt(index * 2 + 1), 16);
            if (high < 0 || low < 0) {
                throw new IllegalArgumentException("Invalid room metadata");
            }
            data[index] = (byte) ((high << 4) | low);
        }
        return new String(data, StandardCharsets.ISO_8859_1);
    }
}
