package vn.url24p24.m3u8;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

final class GitHubPlaylist {
    static final String OUTPUT_FILE_NAME = PlaylistMaintenance.PLAYLIST_FILE_NAME;
    static final String UNDONE_FILE_NAME = "undone.json";
    static final String CHANNEL_REFERENCE_FILE_NAME = "idkey.tsv";
    private static final int FILE_LIMIT = 1024 * 1024;
    private static final int API_RESPONSE_LIMIT = 2 * FILE_LIMIT;
    private static final String BRANCH = "main";
    // The channel catalog and daily scanner live with the Android project.
    // The playlist and the generated undone report remain in iOSPremium.
    private static final String CHANNEL_REFERENCE_URL = "https://raw.githubusercontent.com/thanhthovn/urlm3u8/"
        + BRANCH + "/" + CHANNEL_REFERENCE_FILE_NAME;
    private static final String GIT_API = "https://api.github.com/repos/thanhthovn/iOSPremium/git/";

    private GitHubPlaylist() {}

    static String load() throws IOException {
        return readPublicFile(PlaylistMaintenance.SOURCE_URL, PlaylistMaintenance.PLAYLIST_FILE_NAME);
    }

    static String loadChannelReference() throws IOException {
        return readPublicFile(CHANNEL_REFERENCE_URL, CHANNEL_REFERENCE_FILE_NAME);
    }

    private static String readPublicFile(String url, String fileName) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        int status;
        byte[] content = null;
        try {
            connection.setRequestMethod("GET");
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("User-Agent", "URL-m3u8-Android");
            connection.setRequestProperty("Cache-Control", "no-cache");
            status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_OK) {
                try (InputStream input = connection.getInputStream()) {
                    content = readLimited(input, FILE_LIMIT);
                }
            }
        } catch (SocketTimeoutException timeout) {
            throw new IOException("Hết thời gian chờ tải " + fileName + " từ GitHub.", timeout);
        } catch (IOException error) {
            throw new IOException("Không tải được " + fileName + " từ GitHub.", error);
        } finally {
            connection.disconnect();
        }
        if (status != HttpURLConnection.HTTP_OK) {
            throw new IOException("Không tải được " + fileName + " từ GitHub (HTTP " + status + ").");
        }
        if (content == null) {
            throw new IOException("Tệp " + fileName + " vượt giới hạn 1 MB.");
        }
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(content)).toString();
        } catch (CharacterCodingException error) {
            throw new IOException("Tệp " + fileName + " không có nội dung UTF-8 hợp lệ.", error);
        }
    }

    static String sourceRevision(String playlist) {
        return blobRevision(playlist.getBytes(StandardCharsets.UTF_8));
    }

    private static String blobRevision(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            // Git hashes the blob header together with the exact file bytes.
            digest.update(("blob " + content.length + "\0").getBytes(StandardCharsets.US_ASCII));
            return String.format(Locale.ROOT, "%040x", new BigInteger(1, digest.digest(content)));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("SHA-1 is unavailable", unavailable);
        }
    }

    static void publish(String token, ForLongReport report) throws IOException {
        publish(token, report, () -> true);
    }

    // Only the final non-forced ref update makes either file visible on main.
    static void publish(String token, ForLongReport report, java.util.function.BooleanSupplier active)
        throws IOException {
        if (token == null || !token.matches("[!-~]+")) {
            throw new IOException("Hãy nhập token GitHub hợp lệ.");
        }
        if (report.sourceRevision.isEmpty()) {
            throw new IOException("Hãy quét lại để lấy phiên bản M3U hiện tại.");
        }
        byte[] content = report.playlist.getBytes(StandardCharsets.UTF_8);
        if (content.length == 0 || content.length > FILE_LIMIT) {
            throw new IOException("Cần bản M3U có nội dung và không vượt quá 1 MB.");
        }
        try {
            String head = sha(request(token, "GET", "ref/heads/" + BRANCH, null, active)
                .getJSONObject("object"));
            String base = sha(request(token, "GET", "commits/" + head, null, active)
                .getJSONObject("tree"));
            JSONObject root = request(token, "GET", "trees/" + base, null, active);
            if (root.optBoolean("truncated")) {
                throw new IOException("Danh sách tệp GitHub không đầy đủ.");
            }
            JSONArray files = root.getJSONArray("tree");
            String current = null;
            for (int i = 0; i < files.length(); i++) {
                JSONObject file = files.getJSONObject(i);
                if (OUTPUT_FILE_NAME.equals(file.optString("path"))) {
                    current = sha(file);
                    break;
                }
            }
            JSONArray changes = new JSONArray();
            if (!blobRevision(content).equals(current)) {
                if (!report.sourceRevision.equals(current) || report.changes.isEmpty()) {
                    throw new IOException("Playlist trên GitHub đã thay đổi. Hãy quét lại.");
                }
                changes.put(entry(OUTPUT_FILE_NAME, report.playlist));
            }
            changes.put(entry(UNDONE_FILE_NAME, undone(report)));
            String tree = sha(request(token, "POST", "trees", new JSONObject()
                .put("base_tree", base).put("tree", changes), active));
            if (tree.equals(base)) {
                return;
            }
            String commit = sha(request(token, "POST", "commits", new JSONObject()
                .put("message", changes.length() == 1 ? "Update undone.json" : "Update playlist and undone.json")
                .put("tree", tree).put("parents", new JSONArray().put(head)), active));
            JSONObject result = request(token, "PATCH", "refs/heads/" + BRANCH,
                new JSONObject().put("sha", commit).put("force", false), active);
            if (!commit.equals(sha(result.getJSONObject("object")))) {
                throw new IOException("Chưa xác nhận được commit trên GitHub.");
            }
        } catch (JSONException invalid) {
            throw new IOException("Dữ liệu GitHub không hợp lệ.", invalid);
        }
    }

    private static String sha(JSONObject object) throws IOException {
        String value = object.optString("sha");
        if (!value.matches("[0-9a-f]{40}")) {
            throw new IOException("Không xác định được phiên bản GitHub.");
        }
        return value;
    }

    private static JSONObject entry(String path, String text) throws JSONException {
        return new JSONObject().put("path", path).put("mode", "100644")
            .put("type", "blob").put("content", text);
    }

    private static String undone(ForLongReport report) throws JSONException {
        JSONArray channelsIn = new JSONArray();
        JSONArray channelsOut = new JSONArray();
        for (int index = 0; index < report.skipped.size(); index++) {
            int order = index < report.skippedOrders.size() ? report.skippedOrders.get(index) : -1;
            if (order > 0) {
                channelsIn.put(order + ". " + report.skipped.get(index));
            } else {
                channelsOut.put(report.skipped.get(index));
            }
        }
        SimpleDateFormat timestamp = new SimpleDateFormat("dd/MM/yyyy '·' HH:mm:ss", Locale.ROOT);
        timestamp.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        JSONObject state = new JSONObject()
            .put("last_push_at", timestamp.format(new Date()))
            .put("timezone", "Asia/Ho_Chi_Minh (UTC+07:00)")
            .put("undone_count", report.skipped.size())
            .put("channels-in", channelsIn)
            .put("channels-out", channelsOut);
        return state.toString(2);
    }

    private static JSONObject request(String token, String method, String path, JSONObject payload,
        java.util.function.BooleanSupplier active) throws IOException, JSONException {
        if (!active.getAsBoolean()) {
            throw new IOException("Đã dừng Scan.");
        }
        URL url = new URL(GIT_API + path);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        int status;
        byte[] response = null;
        try {
            connection.setRequestMethod(method);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("User-Agent", "URL-m3u8-Android");
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("X-GitHub-Api-Version", "2026-03-10");
            connection.setRequestProperty("Authorization", "Bearer " + token);
            if (payload != null) {
                byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setFixedLengthStreamingMode(body.length);
                if (!active.getAsBoolean()) {
                    throw new IOException("Đã dừng Scan.");
                }
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body);
                }
            }
            status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_OK || status == HttpURLConnection.HTTP_CREATED) {
                try (InputStream input = connection.getInputStream()) {
                    response = readLimited(input, API_RESPONSE_LIMIT);
                }
            }
        } catch (SocketTimeoutException timeout) {
            throw new IOException("Hết thời gian chờ GitHub.");
        } catch (IOException error) {
            throw new IOException("Không kết nối được với GitHub.");
        } finally {
            connection.disconnect();
        }
        if (status != HttpURLConnection.HTTP_OK && status != HttpURLConnection.HTTP_CREATED) {
            throw uploadError(status);
        }
        if (response == null) {
            throw new IOException("Phản hồi GitHub vượt giới hạn.");
        }
        return new JSONObject(new String(response, StandardCharsets.UTF_8));
    }

    private static IOException uploadError(int status) {
        if (status == HttpURLConnection.HTTP_UNAUTHORIZED) {
            return new IOException("Token GitHub không hợp lệ hoặc đã hết hạn.");
        }
        if (status == HttpURLConnection.HTTP_FORBIDDEN || status == HttpURLConnection.HTTP_NOT_FOUND) {
            return new IOException("Kiểm tra quyền Contents Read and write của token cho repo iOSPremium.");
        }
        if (status == HttpURLConnection.HTTP_CONFLICT || status == 422) {
            return new IOException("GitHub từ chối cập nhật. Kiểm tra nhánh main và quét lại (HTTP " + status + ").");
        }
        return new IOException("Không cập nhật được GitHub (HTTP " + status + ").");
    }

    private static byte[] readLimited(InputStream input, int limit) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) {
            if (count > limit - output.size()) {
                return null;
            }
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }
}
