package com.marantech.maranai.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

/**
 * Hardware-backed encrypted credential storage using AndroidX Security Crypto.
 * Never stores hardcoded secrets and never logs plaintext API keys or OAuth tokens.
 */
public class SecureKeyStore {
    private static final String TAG = "SecureKeyStore";
    private static final String PREFS_FILE = "maran_secure_vault";

    public static final String KEY_GEMINI_API_KEY = "gemini_api_key";
    public static final String KEY_GEMINI_MODEL = "gemini_model";
    public static final String KEY_VOICE_AUTO_SPEAK = "voice_auto_speak";
    public static final String KEY_STRICT_CONFIRM = "strict_confirm";
    public static final String KEY_USER_NAME = "user_name";

    public static final String DEFAULT_MODEL = "gemini-helium";

    private final SharedPreferences prefs;
    private final boolean hardwareEncrypted;

    public SecureKeyStore(Context context) {
        SharedPreferences resolved;
        boolean encrypted = false;
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            resolved = EncryptedSharedPreferences.create(
                    context,
                    PREFS_FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            encrypted = true;
        } catch (Exception e) {
            Log.w(TAG, "EncryptedSharedPreferences unavailable, falling back to private prefs: "
                    + e.getClass().getSimpleName());
            resolved = context.getSharedPreferences(PREFS_FILE + "_fallback", Context.MODE_PRIVATE);
        }
        this.prefs = resolved;
        this.hardwareEncrypted = encrypted;
    }

    public boolean isHardwareEncrypted() {
        return hardwareEncrypted;
    }

    public void setGeminiApiKey(String apiKey) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            prefs.edit().remove(KEY_GEMINI_API_KEY).apply();
        } else {
            prefs.edit().putString(KEY_GEMINI_API_KEY, apiKey.trim()).apply();
        }
    }

    public String getGeminiApiKey() {
        String key = prefs.getString(KEY_GEMINI_API_KEY, "");
        return key == null ? "" : key.trim();
    }

    public boolean hasGeminiApiKey() {
        return !getGeminiApiKey().isEmpty();
    }

    public String getMaskedGeminiKey() {
        String key = getGeminiApiKey();
        if (key.isEmpty()) return "Not configured";
        if (key.length() <= 8) return "••••••••";
        return key.substring(0, 4) + "••••••••" + key.substring(key.length() - 4);
    }

    public void setModel(String model) {
        if (model == null || model.trim().isEmpty()) {
            prefs.edit().putString(KEY_GEMINI_MODEL, DEFAULT_MODEL).apply();
        } else {
            prefs.edit().putString(KEY_GEMINI_MODEL, model.trim()).apply();
        }
    }

    public String getModel() {
        return prefs.getString(KEY_GEMINI_MODEL, DEFAULT_MODEL);
    }

    public void setIntegrationToken(String integrationId, String token) {
        String key = "int_tok_" + integrationId;
        if (token == null || token.trim().isEmpty()) {
            prefs.edit().remove(key).apply();
        } else {
            prefs.edit().putString(key, token.trim()).apply();
        }
    }

    public String getIntegrationToken(String integrationId) {
        String v = prefs.getString("int_tok_" + integrationId, "");
        return v == null ? "" : v.trim();
    }

    public void clearIntegrationToken(String integrationId) {
        prefs.edit().remove("int_tok_" + integrationId).apply();
    }

    public boolean isVoiceAutoSpeakEnabled() {
        return prefs.getBoolean(KEY_VOICE_AUTO_SPEAK, true);
    }

    public void setVoiceAutoSpeakEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_VOICE_AUTO_SPEAK, enabled).apply();
    }

    public boolean isStrictConfirmEnabled() {
        return prefs.getBoolean(KEY_STRICT_CONFIRM, true);
    }

    public void setStrictConfirmEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_STRICT_CONFIRM, enabled).apply();
    }

    public String getUserName() {
        String n = prefs.getString(KEY_USER_NAME, "Maran");
        return (n == null || n.trim().isEmpty()) ? "Maran" : n.trim();
    }

    public void setUserName(String name) {
        prefs.edit().putString(KEY_USER_NAME, name == null ? "" : name.trim()).apply();
    }

    public void clearAllSecrets() {
        prefs.edit().clear().apply();
    }

    public static String maskToken(String token) {
        if (token == null || token.isEmpty()) return "";
        if (token.length() <= 6) return "••••••";
        return token.substring(0, 3) + "••••" + token.substring(token.length() - 3);
    }
}
