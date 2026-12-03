package vn.url24p24.m3u8;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class GitHubTokenFile {
    private static final String FILE_NAME = "school.txt";
    private static final String URI_KEY = "token_file_uri";
    private static final int MAX_BYTES = 1024;

    private GitHubTokenFile() {}

    static Uri preferred(Context context) {
        String saved = preferences(context).getString(URI_KEY, null);
        return saved == null ? null : Uri.parse(saved);
    }

    static String select(Context context, Uri uri) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        String[] projection = {OpenableColumns.DISPLAY_NAME};
        try (Cursor file = resolver.query(uri, projection, null, null, null)) {
            if (file == null || !file.moveToFirst() || !FILE_NAME.equalsIgnoreCase(file.getString(0))) {
                throw new IOException("Hãy chọn đúng tệp school.txt.");
            }
        }

        String token = read(context, uri);
        int readGrant = Intent.FLAG_GRANT_READ_URI_PERMISSION;
        resolver.takePersistableUriPermission(uri, readGrant);
        Uri previous = preferred(context);
        preferences(context).edit().putString(URI_KEY, uri.toString()).apply();
        if (previous != null && !previous.equals(uri)) {
            try {
                resolver.releasePersistableUriPermission(previous, readGrant);
            } catch (SecurityException ignored) {
                // The previous grant may have been revoked outside the app.
            }
        }
        return token;
    }

    static String read(Context context, Uri uri) throws IOException {
        byte[] bytes = new byte[MAX_BYTES + 1];
        int size = 0;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) {
                throw new IOException("Không mở được school.txt.");
            }
            while (size < bytes.length) {
                int count = input.read(bytes, size, bytes.length - size);
                if (count < 0) {
                    break;
                }
                size += count;
            }
        } catch (IOException error) {
            throw new IOException("Không đọc được school.txt. Hãy chọn lại tệp.", error);
        }
        if (size > MAX_BYTES) {
            throw new IOException("school.txt chỉ cần chứa một dòng token GitHub.");
        }
        String text = new String(bytes, 0, size, StandardCharsets.UTF_8);
        String token = (text.startsWith("\uFEFF") ? text.substring(1) : text).trim();
        if (!token.matches("[!-~]+")) {
            throw new IOException("school.txt cần chứa một dòng token GitHub.");
        }
        return token;
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("github_upload", Context.MODE_PRIVATE);
    }
}
