package com.marantech.maranai.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.marantech.maranai.MaranApplication;
import com.marantech.maranai.R;
import com.marantech.maranai.ai.AgentEngine;
import com.marantech.maranai.ai.SpecialistRouter;
import com.marantech.maranai.ai.VoiceController;
import com.marantech.maranai.data.Models;
import com.marantech.maranai.security.ConfirmationGate;

import java.util.List;

/**
 * Intelligent AI Chat screen supporting specialist personas, web research grounding,
 * voice input/TTS, tool traces, citations, and interactive confirmation dialogs.
 */
public class ChatFragment extends Fragment {

    private static final String ARG_PROMPT = "arg_prompt";
    private static final String ARG_WEB = "arg_web";

    public static ChatFragment newInstance(String initialPrompt, boolean webSearch) {
        ChatFragment f = new ChatFragment();
        Bundle b = new Bundle();
        b.putString(ARG_PROMPT, initialPrompt);
        b.putBoolean(ARG_WEB, webSearch);
        f.setArguments(b);
        return f;
    }

    private ChatAdapter adapter;
    private RecyclerView rvChat;
    private EditText etInput;
    private CheckBox cbWeb, cbSpeak;
    private View statusBar;
    private android.widget.TextView tvStatus;
    private String activeSpecialistId = "general";
    private VoiceController voiceController;
    private boolean listening = false;

    private final ActivityResultLauncher<String> micPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted && voiceController != null) {
                    voiceController.startListening();
                } else {
                    Toast.makeText(requireContext(), "Microphone permission required for voice input.",
                            Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_chat, container, false);
        rvChat = v.findViewById(R.id.rvChat);
        etInput = v.findViewById(R.id.etChatInput);
        cbWeb = v.findViewById(R.id.cbWebResearch);
        cbSpeak = v.findViewById(R.id.cbSpeakReply);
        statusBar = v.findViewById(R.id.layoutAgentStatus);
        tvStatus = v.findViewById(R.id.tvChatStatus);

        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        cbSpeak.setChecked(app.getKeyStore().isVoiceAutoSpeakEnabled());

        adapter = new ChatAdapter();
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(true);
        rvChat.setLayoutManager(lm);
        rvChat.setAdapter(adapter);

        setupSpecialistChips(v.findViewById(R.id.chipGroupSpecialists));

        voiceController = new VoiceController(requireContext(), new VoiceController.Callback() {
            @Override public void onListeningState(boolean isListening) {
                listening = isListening;
                if (!isAdded()) return;
                statusBar.setVisibility(isListening ? View.VISIBLE : View.GONE);
                if (isListening) tvStatus.setText("Listening...");
            }
            @Override public void onAmplitude(float rmsDb) {}
            @Override public void onPartialTranscript(String text) {
                if (isAdded() && etInput != null) etInput.setText(text);
            }
            @Override public void onFinalTranscript(String text) {
                if (!isAdded()) return;
                etInput.setText(text);
                sendMessage(text);
            }
            @Override public void onSpeakingState(boolean speaking) {}
            @Override public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });

        v.findViewById(R.id.btnChatSend).setOnClickListener(btn -> sendMessage(etInput.getText().toString()));
        v.findViewById(R.id.btnChatMic).setOnClickListener(btn -> toggleVoiceInput());
        v.findViewById(R.id.btnClearChat).setOnClickListener(btn -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Clear chat history?")
                    .setMessage("This removes conversation messages stored locally.")
                    .setPositiveButton("Clear", (d, w) -> {
                        app.getDatabase().clearMessages();
                        reloadMessages();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        etInput.setOnEditorActionListener((tv, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage(etInput.getText().toString());
                return true;
            }
            return false;
        });

        reloadMessages();

        Bundle args = getArguments();
        if (args != null) {
            boolean web = args.getBoolean(ARG_WEB, false);
            cbWeb.setChecked(web);
            String prompt = args.getString(ARG_PROMPT);
            if (prompt != null && !prompt.trim().isEmpty()) {
                args.remove(ARG_PROMPT);
                sendMessage(prompt);
            }
        }
        return v;
    }

    private void setupSpecialistChips(ChipGroup group) {
        for (SpecialistRouter.Specialist s : SpecialistRouter.ALL) {
            Chip chip = new Chip(requireContext());
            chip.setText(s.label);
            chip.setCheckable(true);
            chip.setChecked("general".equals(s.id));
            chip.setChipBackgroundColorResource(R.color.bg_glass_soft);
            chip.setChipStrokeColorResource(R.color.stroke_glass);
            chip.setChipStrokeWidth(2f);
            chip.setTextColor(getResources().getColor(R.color.text_primary, null));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    activeSpecialistId = s.id;
                    if (s.preferWebSearch) cbWeb.setChecked(true);
                }
            });
            group.addView(chip);
        }
    }

    private void toggleVoiceInput() {
        if (listening) {
            voiceController.stopListening();
            return;
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            voiceController.startListening();
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void sendMessage(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) return;
        etInput.setText("");

        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        statusBar.setVisibility(View.VISIBLE);
        tvStatus.setText("MARAN AI is thinking...");

        app.getAgentEngine().runUserMessage(text, activeSpecialistId, cbWeb.isChecked(),
                new AgentEngine.Callback() {
                    @Override
                    public void onStatus(String status) {
                        if (!isAdded()) return;
                        statusBar.setVisibility(View.VISIBLE);
                        tvStatus.setText(status);
                    }

                    @Override
                    public void onConfirmationNeeded(ConfirmationGate.PendingAction action, String reason) {
                        if (!isAdded()) return;
                        statusBar.setVisibility(View.GONE);
                        reloadMessages();
                        new MaterialAlertDialogBuilder(requireContext())
                                .setTitle("Confirm Action: " + action.toolName)
                                .setMessage(reason + "\n\n" + action.summary)
                                .setCancelable(false)
                                .setPositiveButton("Approve", (d, w) ->
                                        app.getAgentEngine().resolvePendingAction(true))
                                .setNegativeButton("Decline", (d, w) ->
                                        app.getAgentEngine().resolvePendingAction(false))
                                .show();
                    }

                    @Override
                    public void onComplete(String replyText, String toolTrace, String citations) {
                        if (!isAdded()) return;
                        statusBar.setVisibility(View.GONE);
                        reloadMessages();
                        if (cbSpeak.isChecked() && voiceController != null) {
                            voiceController.speak(replyText);
                        }
                    }

                    @Override
                    public void onError(String errorMessage) {
                        if (!isAdded()) return;
                        statusBar.setVisibility(View.GONE);
                        reloadMessages();
                        Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
        reloadMessages();
    }

    private void reloadMessages() {
        if (!isAdded()) return;
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        List<Models.ChatMessage> list = app.getDatabase().getMessages(150);
        if (list.isEmpty()) {
            app.getDatabase().addMessage("assistant",
                    "Hello! I'm MARAN AI, your personal Android agent built by MARAN TECH.\n\n" +
                            "Ask me to plan tasks, remember preferences, schedule background reminders, research the web, " +
                            "or launch apps across Social, Google, Productivity, Entertainment, and India Services.",
                    "general", "", "");
            list = app.getDatabase().getMessages(150);
        }
        adapter.submitList(list);
        if (!list.isEmpty()) {
            rvChat.scrollToPosition(list.size() - 1);
        }
    }

    @Override
    public void onDestroyView() {
        if (voiceController != null) {
            voiceController.release();
            voiceController = null;
        }
        super.onDestroyView();
    }
}
