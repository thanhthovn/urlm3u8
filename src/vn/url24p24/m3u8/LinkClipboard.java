package vn.url24p24.m3u8;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.PersistableBundle;
import android.widget.Toast;

final class LinkClipboard {
    private LinkClipboard() {}

    static void copy(Context context, String url) {
        ClipboardManager clipboard = context.getSystemService(ClipboardManager.class);
        if (clipboard == null) {
            Toast.makeText(context, "Không mở được bộ nhớ tạm.", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipData clip = ClipData.newPlainText("URL", url);
        if (Build.VERSION.SDK_INT >= 33) {
            PersistableBundle extra = new PersistableBundle();
            extra.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
            clip.getDescription().setExtras(extra);
        }
        clipboard.setPrimaryClip(clip);
        Toast.makeText(context, "Đã sao chép URL", Toast.LENGTH_SHORT).show();
    }
}
