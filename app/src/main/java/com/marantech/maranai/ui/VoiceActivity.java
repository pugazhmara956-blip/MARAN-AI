package com.marantech.maranai.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.marantech.maranai.MaranApplication;
import com.marantech.maranai.R;
import com.marantech.maranai.ai.AgentEngine;
import com.marantech.maranai.ai.VoiceController;
import com.marantech.maranai.security.ConfirmationGate;

/**
 * Full-screen futuristic Voice Assistant interface powered by SpeechRecognizer,
 * TextToSpeech, OrbVisualizerView, and AgentEngine.
 */
public class VoiceActivity extends AppCompatActivity {

    private OrbVisualizerView orb;
    private TextView tvState, tvTranscript, tvReply, btnListen;
    private VoiceController voiceController;
    private boolean isListening = false;

    private final ActivityResultLauncher<String> micLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startListening();
                else Toast.makeText(this, "Microphone permission is required.", Toast.LENGTH_SHORT).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voice);

        orb = findViewById(R.id.voiceOrb);
        tvState = findViewById(R.id.tvVoiceState);
        tvTranscript = findViewById(R.id.tvVoiceTranscript);
        tvReply = findViewById(R.id.tvVoiceReply);
        btnListen = findViewById(R.id.btnVoiceListen);

        findViewById(R.id.btnVoiceBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnVoiceStop).setOnClickListener(v -> {
            MaranApplication app = (MaranApplication) getApplication();
            app.emergencyStopAll();
            if (voiceController != null) {
                voiceController.stopListening();
                voiceController.stopSpeaking();
            }
            orb.setState(OrbVisualizerView.State.STOPPED);
            tvState.setText("EMERGENCY STOP ACTIVATED");
            btnListen.setText("Start Listening");
        });

        voiceController = new VoiceController(this, new VoiceController.Callback() {
            @Override public void onListeningState(boolean listening) {
                isListening = listening;
                orb.setState(listening ? OrbVisualizerView.State.LISTENING : OrbVisualizerView.State.IDLE);
                tvState.setText(listening ? "LISTENING..." : "TAP ORB TO SPEAK");
                btnListen.setText(listening ? "Stop Listening" : "Start Listening");
            }
            @Override public void onAmplitude(float rmsDb) {
                orb.setAmplitude(rmsDb);
            }
            @Override public void onPartialTranscript(String text) {
                tvTranscript.setText(text);
            }
            @Override public void onFinalTranscript(String text) {
                tvTranscript.setText(text);
                runAgent(text);
            }
            @Override public void onSpeakingState(boolean speaking) {
                if (speaking) {
                    orb.setState(OrbVisualizerView.State.SPEAKING);
                    tvState.setText("SPEAKING...");
                } else if (!isListening) {
                    orb.setState(OrbVisualizerView.State.IDLE);
                    tvState.setText("TAP ORB TO SPEAK");
                }
            }
            @Override public void onError(String message) {
                tvState.setText("READY");
                Toast.makeText(VoiceActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });

        orb.setOnClickListener(v -> toggleListen());
        btnListen.setOnClickListener(v -> toggleListen());
    }

    private void toggleListen() {
        if (isListening) {
            voiceController.stopListening();
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            startListening();
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void startListening() {
        tvReply.setText("Listening for your command...");
        voiceController.startListening();
    }

    private void runAgent(String prompt) {
        MaranApplication app = (MaranApplication) getApplication();
        orb.setState(OrbVisualizerView.State.THINKING);
        tvState.setText("THINKING...");
        app.getAgentEngine().runUserMessage(prompt, "general", false, new AgentEngine.Callback() {
            @Override public void onStatus(String status) {
                tvState.setText(status.toUpperCase());
            }
            @Override public void onConfirmationNeeded(ConfirmationGate.PendingAction action, String reason) {
                orb.setState(OrbVisualizerView.State.IDLE);
                tvState.setText("CONFIRMATION NEEDED");
                new MaterialAlertDialogBuilder(VoiceActivity.this)
                        .setTitle("Confirm: " + action.toolName)
                        .setMessage(reason + "\n\n" + action.summary)
                        .setCancelable(false)
                        .setPositiveButton("Approve", (d, w) ->
                                app.getAgentEngine().resolvePendingAction(true))
                        .setNegativeButton("Decline", (d, w) ->
                                app.getAgentEngine().resolvePendingAction(false))
                        .show();
            }
            @Override public void onComplete(String replyText, String toolTrace, String citations) {
                tvReply.setText(replyText);
                orb.setState(OrbVisualizerView.State.IDLE);
                tvState.setText("TAP ORB TO SPEAK");
                if (app.getKeyStore().isVoiceAutoSpeakEnabled()) {
                    voiceController.speak(replyText);
                }
            }
            @Override public void onError(String errorMessage) {
                tvReply.setText("Error: " + errorMessage);
                orb.setState(OrbVisualizerView.State.IDLE);
                tvState.setText("ERROR • TAP TO RETRY");
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (voiceController != null) {
            voiceController.release();
        }
        super.onDestroy();
    }
}
