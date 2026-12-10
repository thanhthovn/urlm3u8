package vn.url24p24.m3u8;

import android.util.Base64;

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
    private static final String CONTENTS_API_BASE_URL = "https://api.github.com/repos/thanhthovn/iOSPremium/contents/";
    private static final String OUTPUT_API_URL = CONTENTS_API_BASE_URL + OUTPUT_FILE_NAME;
    private static final String UNDONE_API_URL = CONTENTS_API_BASE_URL + UNDONE_FILE_NAME;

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
        if (report.sourceRevision.isEmpty()) {
            throw new IOException("Hãy chạy lại OverThinking để tạo bản M3U từ nguồn hiện tại.");
        }
        String authorization = token == null ? "" : token.trim();
        if (!authorization.matches("[!-~]+")) {
            throw new IOException("Hãy nhập token GitHub hợp lệ.");
        }
        byte[] content = report.playlist.getBytes(StandardCharsets.UTF_8);
        if (content.length == 0 || content.length > FILE_LIMIT) {
            throw new IOException("Cần bản M3U có nội dung và không vượt quá 1 MB.");
        }
        String sha = requestOutput(authorization, null);
        if (!blobRevision(content).equals(sha)) {
            if (!report.sourceRevision.equals(sha)) {
                throw new IOException("Tệp trên GitHub đã thay đổi. Hãy chạy lại OverThinking trước khi đẩy.");
            }
            byte[] body;
            try {
                JSONObject payload = new JSONObject()
                    .put("message", "Update " + OUTPUT_FILE_NAME)
                    .put("content", Base64.encodeToString(content, Base64.NO_WRAP))
                    .put("branch", BRANCH)
                    .put("sha", sha);
                body = payload.toString().getBytes(StandardCharsets.UTF_8);
            } catch (JSONException invalid) {
                throw new IOException("Không tạo được nội dung tải lên GitHub.");
            }
            requestOutput(authorization, body);
        }
        publishUndone(authorization, report);
    }

    private static String requestOutput(String token, byte[] body) throws IOException {
        return requestFile(token, OUTPUT_FILE_NAME, body);
    }

    private static String requestUndone(String token, byte[] body) throws IOException {
        return requestFile(token, UNDONE_FILE_NAME, body);
    }

    static void publishUndone(String token, ForLongReport report) throws IOException {
        byte[] content;
        try {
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
            content = state.toString(2).getBytes(StandardCharsets.UTF_8);
        } catch (JSONException invalid) {
            throw new IOException("Không tạo được " + UNDONE_FILE_NAME + ".");
        }
        String sha = requestUndone(token, null);
        try {
            JSONObject payload = new JSONObject()
                .put("message", "Update " + UNDONE_FILE_NAME)
                .put("content", Base64.encodeToString(content, Base64.NO_WRAP))
                .put("branch", BRANCH);
            if (sha != null) {
                payload.put("sha", sha);
            }
            requestUndone(token, payload.toString().getBytes(StandardCharsets.UTF_8));
        } catch (JSONException invalid) {
            throw new IOException("Không tạo được nội dung tải lên " + UNDONE_FILE_NAME + ".");
        }
    }

    private static String requestFile(String token, String fileName, byte[] body) throws IOException {
        boolean read = body == null;
        String apiUrl = UNDONE_FILE_NAME.equals(fileName) ? UNDONE_API_URL : OUTPUT_API_URL;
        URL url = new URL(apiUrl + (read ? "?ref=" + BRANCH : ""));
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        int status;
        byte[] response = null;
        try {
            connection.setRequestMethod(read ? "GET" : "PUT");
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("User-Agent", "URL-m3u8-Android");
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("X-GitHub-Api-Version", "2026-03-10");
            connection.setRequestProperty("Authorization", "Bearer " + token);
            if (!read) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setFixedLengthStreamingMode(body.length);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body);
                }
            }
            status = connection.getResponseCode();
            if (read && status == HttpURLConnection.HTTP_OK) {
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
        if (read && status == HttpURLConnection.HTTP_NOT_FOUND) {
            return null;
        }
        if (!read && (status == HttpURLConnection.HTTP_OK || status == HttpURLConnection.HTTP_CREATED)) {
            return null;
        }
        if (status != HttpURLConnection.HTTP_OK) {
            throw uploadError(status, fileName);
        }
        if (response == null) {
            throw new IOException("Phản hồi thông tin tệp từ GitHub vượt giới hạn.");
        }
        try {
            JSONObject file = new JSONObject(new String(response, StandardCharsets.UTF_8));
            String sha = file.getString("sha");
            if ("file".equals(file.optString("type")) && sha.matches("[0-9a-f]{40}")) {
                return sha;
            }
        } catch (JSONException invalid) {
            // The response must identify the current file revision before replacing it.
        }
        throw new IOException("Không xác định được phiên bản của " + fileName + " trên GitHub.");
    }

    private static IOException uploadError(int status) {
        return uploadError(status, OUTPUT_FILE_NAME);
    }

    private static IOException uploadError(int status, String fileName) {
        if (status == HttpURLConnection.HTTP_UNAUTHORIZED) {
            return new IOException("Token GitHub không hợp lệ hoặc đã hết hạn.");
        }
        if (status == HttpURLConnection.HTTP_FORBIDDEN || status == HttpURLConnection.HTTP_NOT_FOUND) {
            return new IOException("Kiểm tra quyền Contents Read and write của token cho repo iOSPremium.");
        }
        if (status == HttpURLConnection.HTTP_CONFLICT) {
            return new IOException("Tệp trên GitHub vừa thay đổi. Hãy chạy lại OverThinking trước khi đẩy.");
        }
        return new IOException("Không đẩy được " + fileName + " lên GitHub (HTTP " + status + ").");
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
