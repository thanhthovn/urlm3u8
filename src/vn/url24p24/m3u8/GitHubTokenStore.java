package vn.url24p24.m3u8;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class GitHubTokenStore {
    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String ALIAS = "github_playlist_token";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String ENCRYPTED_TOKEN = "encrypted_token";
    private static final String TOKEN_IV = "token_iv";
    private static final String FROM_SCHOOL_FILE = "from_school_file";

    private GitHubTokenStore() {}

    static boolean prefersSchoolFile(Context context) {
        return preferences(context).getBoolean(FROM_SCHOOL_FILE, true);
    }

    static synchronized String load(Context context) throws IOException {
        SharedPreferences saved = preferences(context);
        String encrypted = saved.getString(ENCRYPTED_TOKEN, null);
        if (encrypted == null) {
            return null;
        }
        try {
            SecretKey key = key(false);
            String iv = saved.getString(TOKEN_IV, null);
            if (key == null || iv == null) {
                throw new GeneralSecurityException();
            }
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            byte[] token = cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP));
            return new String(token, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IOException | RuntimeException unavailable) {
            throw new IOException("Không đọc được token đã lưu. Hãy nhập token hoặc chọn lại school.txt.", unavailable);
        }
    }

    static synchronized void save(Context context, String token, boolean fromSchoolFile) throws IOException {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key(true));
            byte[] encrypted = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
            boolean written = preferences(context).edit()
                .putString(ENCRYPTED_TOKEN, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(TOKEN_IV, Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                .putBoolean(FROM_SCHOOL_FILE, fromSchoolFile)
                .commit();
            if (!written) {
                throw new IOException("Không ghi được token đã mã hóa.");
            }
        } catch (GeneralSecurityException | RuntimeException unavailable) {
            throw new IOException("Không mã hóa được token trên thiết bị.", unavailable);
        }
    }

    private static SecretKey key(boolean create) throws GeneralSecurityException, IOException {
        KeyStore keystore = KeyStore.getInstance(KEYSTORE);
        keystore.load(null);
        SecretKey existing = (SecretKey) keystore.getKey(ALIAS, null);
        if (existing != null || !create) {
            return existing;
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
            KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build());
        return generator.generateKey();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("github_push_token", Context.MODE_PRIVATE);
    }
}
