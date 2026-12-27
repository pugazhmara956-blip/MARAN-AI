package com.marantech.maranai.ui;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.marantech.maranai.MaranApplication;
import com.marantech.maranai.R;
import com.marantech.maranai.ai.GeminiClient;
import com.marantech.maranai.security.PermissionManager;
import com.marantech.maranai.security.SecureKeyStore;

import java.util.concurrent.Executors;

/**
 * Settings, Encrypted Gemini API Key Vault, Model Picker, Safety Toggles,
 * Permission Manager, and safe SAF File Picker.
 */
public class SettingsActivity extends AppCompatActivity {

    private static final String[] MODELS = {
            "gemini-helium",
            "gemini-4-neon",
            "gemini-4-carbon",
            "gemini-3.5-flash-lite"
    };

    private TextView tvVaultStatus, tvMaskedKey, tvTestResult;
    private TextView tvPermMic, tvPermNotif, tvPermListener;
    private EditText etUserName, etApiKey;
    private Spinner spinnerModel;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String> permLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> refreshPermissions());

    private final ActivityResultLauncher<String[]> safFilePicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    handlePickedFile(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        MaranApplication app = (MaranApplication) getApplication();
        SecureKeyStore vault = app.getKeyStore();

        tvVaultStatus = findViewById(R.id.tvVaultStatus);
        tvMaskedKey = findViewById(R.id.tvMaskedKey);
        tvTestResult = findViewById(R.id.tvTestResult);
        etUserName = findViewById(R.id.etUserName);
        etApiKey = findViewById(R.id.etGeminiApiKey);
        spinnerModel = findViewById(R.id.spinnerModel);
        tvPermMic = findViewById(R.id.tvPermMic);
        tvPermNotif = findViewById(R.id.tvPermNotif);
        tvPermListener = findViewById(R.id.tvPermListener);

        findViewById(R.id.btnSettingsBack).setOnClickListener(v -> finish());

        ArrayAdapter<String> modelAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, MODELS);
        spinnerModel.setAdapter(modelAdapter);
        String currentModel = vault.getModel();
        for (int i = 0; i < MODELS.length; i++) {
            if (MODELS[i].equals(currentModel)) {
                spinnerModel.setSelection(i);
                break;
            }
        }

        etUserName.setText(vault.getUserName());
        tvVaultStatus.setText(vault.isHardwareEncrypted()
                ? "Encrypted via Android Keystore (AES-256-GCM)"
                : "Private app storage active");
        tvMaskedKey.setText("Current key: " + vault.getMaskedGeminiKey());

        SwitchCompat switchSpeak = findViewById(R.id.switchAutoSpeak);
        switchSpeak.setChecked(vault.isVoiceAutoSpeakEnabled());
        switchSpeak.setOnCheckedChangeListener((b, checked) -> vault.setVoiceAutoSpeakEnabled(checked));

        SwitchCompat switchStrict = findViewById(R.id.switchStrictConfirm);
        switchStrict.setChecked(vault.isStrictConfirmEnabled());
        switchStrict.setOnCheckedChangeListener((b, checked) -> vault.setStrictConfirmEnabled(checked));

        findViewById(R.id.btnSaveKey).setOnClickListener(v -> saveAndTestKey(app));
        findViewById(R.id.btnRemoveKey).setOnClickListener(v -> {
            vault.setGeminiApiKey("");
            etApiKey.setText("");
            tvMaskedKey.setText("Current key: Not configured");
            tvTestResult.setText("API key removed from encrypted vault.");
            app.getDatabase().log("INFO", "Security", "API Key Removed", "OK", "Cleared from vault.");
        });

        tvPermMic.setOnClickListener(v -> permLauncher.launch(Manifest.permission.RECORD_AUDIO));
        tvPermNotif.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                Toast.makeText(this, "Notifications enabled on this Android version.", Toast.LENGTH_SHORT).show();
            }
        });
        tvPermListener.setOnClickListener(v -> app.getDeviceControl().openNotificationListenerSettings());
        findViewById(R.id.tvPermFiles).setOnClickListener(v ->
                safFilePicker.launch(new String[]{"*/*"}));
        findViewById(R.id.tvPermAppSettings).setOnClickListener(v ->
                app.getDeviceControl().openAppPermissionSettings());

        findViewById(R.id.btnClearAllData).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Wipe all local data?")
                        .setMessage("This deletes chat history, memories, tasks, goals, logs, API keys, and integration tokens on this device.")
                        .setPositiveButton("Wipe Everything", (d, w) -> {
                            app.emergencyStopAll();
                            vault.clearAllSecrets();
                            app.getDatabase().clearAllUserData();
                            tvMaskedKey.setText("Current key: Not configured");
                            tvTestResult.setText("All local data wiped.");
                            Toast.makeText(this, "Local data cleared.", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissions();
    }

    private void refreshPermissions() {
        MaranApplication app = (MaranApplication) getApplication();
        PermissionManager pm = app.getPermissionManager();
        tvPermMic.setText("Microphone (Voice Commands): " + (pm.hasAudioPermission() ? "GRANTED" : "TAP TO GRANT"));
        tvPermNotif.setText("Notifications (Reminders): " + (pm.hasNotificationPermission() ? "GRANTED" : "TAP TO GRANT"));
        tvPermListener.setText("Notification Reader (Optional): " +
                (pm.isNotificationListenerEnabled() ? "ACTIVE" : "OFF — TAP FOR SETTINGS"));
    }

    private void saveAndTestKey(MaranApplication app) {
        SecureKeyStore vault = app.getKeyStore();
        String name = etUserName.getText().toString().trim();
        if (!name.isEmpty()) vault.setUserName(name);

        String model = String.valueOf(spinnerModel.getSelectedItem());
        vault.setModel(model);

        String typedKey = etApiKey.getText().toString().trim();
        if (!typedKey.isEmpty()) {
            vault.setGeminiApiKey(typedKey);
            etApiKey.setText("");
        }
        tvMaskedKey.setText("Current key: " + vault.getMaskedGeminiKey());

        if (!vault.hasGeminiApiKey()) {
            tvTestResult.setText("Please paste a valid Gemini API key first.");
            return;
        }

        tvTestResult.setText("Testing live connection with " + model + "...");
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                GeminiClient.InteractionResponse r = app.getGeminiClient().quickPrompt(
                        vault.getGeminiApiKey(), model,
                        "Reply with exactly: MARAN AI online.",
                        "Connection test", false);
                app.getDatabase().log("INFO", "Gemini", "API Test", "OK",
                        "Model=" + model + " Tokens=" + r.totalTokens);
                mainHandler.post(() -> tvTestResult.setText("✓ Connected! Model response: " + r.text));
            } catch (Exception e) {
                app.getDatabase().log("ERROR", "Gemini", "API Test", "FAILED", e.getMessage());
                mainHandler.post(() -> tvTestResult.setText("✕ Connection failed: " + e.getMessage()));
            }
        });
    }

    private void handlePickedFile(Uri uri) {
        MaranApplication app = (MaranApplication) getApplication();
        String name = uri.getLastPathSegment();
        app.getDatabase().log("INFO", "Files", "SAF Selected", "OK", String.valueOf(name));
        new MaterialAlertDialogBuilder(this)
                .setTitle("Selected File")
                .setMessage("URI: " + uri + "\n\nYou can share this file with another app or save its reference in Personal Memory.")
                .setPositiveButton("Save Reference", (d, w) -> {
                    app.getDatabase().upsertMemory("Note", "last_picked_file", String.valueOf(name));
                    Toast.makeText(this, "Saved reference to Memory.", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Share", (d, w) -> {
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("*/*");
                    share.putExtra(Intent.EXTRA_STREAM, uri);
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share, "Share selected file"));
                })
                .setNegativeButton("Close", null)
                .show();
    }
}
