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
import java.nio.charset.StandardCharsets;
import java.util.List;

final class OutReport {
    static final String FILE_NAME = "out.json";
    private static final String LEGACY_FILE_NAME = "king.json";
    private static final int VERSION = 1;

    private OutReport() {}

    static synchronized void save(Context context, List<PlaylistMaintenance.Failure> missing) throws IOException {
        byte[] content;
        try {
            JSONArray channels = new JSONArray();
            for (PlaylistMaintenance.Failure failure : missing) {
                channels.put(new JSONObject().put("name", failure.name).put("url", failure.url)
                    .put("tvgId", failure.tvgId)
                    .put("reason", "Không tìm thấy kênh theo tvg-id hoặc tên trong "
                        + GitHubPlaylist.CHANNEL_REFERENCE_FILE_NAME + "."));
            }
            content = new JSONObject().put("version", VERSION).put("channels", channels)
                .toString().getBytes(StandardCharsets.UTF_8);
        } catch (JSONException error) {
            throw new IOException("Không tạo được " + FILE_NAME + ".", error);
        }

        AtomicFile file = reportFile(context, FILE_NAME);
        FileOutputStream output = file.startWrite();
        try {
            output.write(content);
            file.finishWrite(output);
        } catch (IOException | RuntimeException error) {
            file.failWrite(output);
            throw error;
        }
    }

    static synchronized String readForPreview(Context context) throws IOException {
        byte[] content;
        try {
            content = reportFile(context, FILE_NAME).readFully();
        } catch (FileNotFoundException missing) {
            try {
                content = reportFile(context, LEGACY_FILE_NAME).readFully();
            } catch (FileNotFoundException legacyMissing) {
                throw new FileNotFoundException("Chưa có " + FILE_NAME + ". Hãy chạy Tunning trước.");
            }
        }

        try {
            JSONObject report = new JSONObject(new String(content, StandardCharsets.UTF_8));
            if (report.getInt("version") != VERSION) {
                throw new JSONException("Invalid report version");
            }
            report.getJSONArray("channels");
            return report.toString(2);
        } catch (JSONException error) {
            throw new IOException("Không đọc được " + FILE_NAME + ". Hãy chạy lại Tunning.", error);
        }
    }

    private static AtomicFile reportFile(Context context, String name) {
        return new AtomicFile(new File(context.getFilesDir(), name));
    }
}
