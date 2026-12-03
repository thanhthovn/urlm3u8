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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class ForLongReport {
    private static final String FILE_NAME = "forlong-report.json";
    private static final int VERSION = 1;

    final int failed;
    final List<PlaylistMaintenance.Change> changes;
    final List<String> skipped;
    final String playlist;
    final String sourceRevision;

    private ForLongReport(int failed, List<PlaylistMaintenance.Change> changes, List<String> skipped,
        String playlist, String sourceRevision) {
        this.failed = failed;
        this.changes = Collections.unmodifiableList(new ArrayList<>(changes));
        this.skipped = Collections.unmodifiableList(new ArrayList<>(skipped));
        this.playlist = playlist;
        this.sourceRevision = sourceRevision;
    }

    static ForLongReport from(int failed, PlaylistMaintenance.Rewrite draft, String sourceRevision) {
        return new ForLongReport(failed, draft.changes, draft.skipped, draft.text, sourceRevision);
    }

    static synchronized void save(Context context, ForLongReport report) throws IOException {
        byte[] content;
        try {
            JSONArray changes = new JSONArray();
            for (PlaylistMaintenance.Change change : report.changes) {
                changes.put(new JSONObject().put("name", change.name).put("url", change.url));
            }
            JSONObject state = new JSONObject().put("version", VERSION).put("failed", report.failed)
                .put("changes", changes).put("skipped", new JSONArray(report.skipped))
                .put("playlist", report.playlist).put("sourceRevision", report.sourceRevision);
            content = state.toString().getBytes(StandardCharsets.UTF_8);
        } catch (JSONException error) {
            throw new IOException("Không tạo được báo cáo Tunning.", error);
        }

        AtomicFile file = reportFile(context);
        FileOutputStream output = file.startWrite();
        try {
            output.write(content);
            file.finishWrite(output);
        } catch (IOException | RuntimeException error) {
            file.failWrite(output);
            throw error;
        }
    }

    static synchronized ForLongReport load(Context context) throws IOException {
        byte[] content;
        try {
            content = reportFile(context).readFully();
        } catch (FileNotFoundException missing) {
            throw new FileNotFoundException("Chưa có báo cáo. Hãy chạy Tunning trước.");
        }

        try {
            JSONObject state = new JSONObject(new String(content, StandardCharsets.UTF_8));
            int failed = state.getInt("failed");
            JSONArray changes = state.getJSONArray("changes");
            JSONArray skipped = state.getJSONArray("skipped");
            if (state.getInt("version") != VERSION || failed != (long) changes.length() + skipped.length()) {
                throw new JSONException("Invalid report version or totals");
            }

            List<PlaylistMaintenance.Change> fixedChannels = new ArrayList<>();
            for (int index = 0; index < changes.length(); index++) {
                JSONObject change = changes.getJSONObject(index);
                fixedChannels.add(new PlaylistMaintenance.Change(change.getString("name"), change.getString("url")));
            }
            List<String> skippedChannels = new ArrayList<>();
            for (int index = 0; index < skipped.length(); index++) {
                skippedChannels.add(skipped.getString(index));
            }
            return new ForLongReport(failed, fixedChannels, skippedChannels, state.getString("playlist"),
                state.optString("sourceRevision"));
        } catch (JSONException error) {
            throw new IOException("Báo cáo Tunning không hợp lệ. Hãy chạy lại Tunning.", error);
        }
    }

    private static AtomicFile reportFile(Context context) {
        return new AtomicFile(new File(context.getFilesDir(), FILE_NAME));
    }
}
