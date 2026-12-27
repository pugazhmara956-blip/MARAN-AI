package com.marantech.maranai.ai;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Coordinates Android SpeechRecognizer (voice commands) and TextToSpeech (spoken replies).
 */
public class VoiceController {

    public interface Callback {
        void onListeningState(boolean listening);
        void onAmplitude(float rmsDb);
        void onPartialTranscript(String text);
        void onFinalTranscript(String text);
        void onSpeakingState(boolean speaking);
        void onError(String message);
    }

    private final Context context;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private Callback callback;

    public VoiceController(Context context, Callback callback) {
        this.context = context.getApplicationContext();
        this.callback = callback;
        initTts();
    }

    public void setCallback(Callback callback) {
        this.callback = callback;
    }

    private void initTts() {
        try {
            tts = new TextToSpeech(context, status -> {
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    int lang = tts.setLanguage(new Locale("en", "IN"));
                    if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(Locale.US);
                    }
                    tts.setSpeechRate(1.02f);
                    tts.setPitch(0.98f);
                    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                        @Override public void onStart(String id) {
                            mainHandler.post(() -> { if (callback != null) callback.onSpeakingState(true); });
                        }
                        @Override public void onDone(String id) {
                            mainHandler.post(() -> { if (callback != null) callback.onSpeakingState(false); });
                        }
                        @Override public void onError(String id) {
                            mainHandler.post(() -> { if (callback != null) callback.onSpeakingState(false); });
                        }
                    });
                    ttsReady = true;
                }
            });
        } catch (Exception ignored) {
            ttsReady = false;
        }
    }

    public boolean isRecognitionAvailable() {
        return SpeechRecognizer.isRecognitionAvailable(context);
    }

    public void startListening() {
        mainHandler.post(() -> {
            stopSpeaking();
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                if (callback != null) callback.onError("Speech recognition service unavailable on this device.");
                return;
            }
            destroyRecognizer();
            recognizer = SpeechRecognizer.createSpeechRecognizer(context);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) {
                    if (callback != null) callback.onListeningState(true);
                }
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rmsdB) {
                    if (callback != null) callback.onAmplitude(rmsdB);
                }
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() {
                    if (callback != null) callback.onListeningState(false);
                }
                @Override public void onError(int error) {
                    if (callback != null) {
                        callback.onListeningState(false);
                        callback.onError(speechErrorText(error));
                    }
                }
                @Override public void onResults(Bundle results) {
                    if (callback != null) callback.onListeningState(false);
                    ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty() && callback != null) {
                        callback.onFinalTranscript(matches.get(0));
                    }
                }
                @Override public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> matches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty() && callback != null) {
                        callback.onPartialTranscript(matches.get(0));
                    }
                }
                @Override public void onEvent(int eventType, Bundle params) {}
            });

            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            try {
                recognizer.startListening(intent);
            } catch (Exception e) {
                if (callback != null) {
                    callback.onListeningState(false);
                    callback.onError("Could not start microphone: " + e.getMessage());
                }
            }
        });
    }

    public void stopListening() {
        mainHandler.post(() -> {
            if (recognizer != null) {
                try { recognizer.stopListening(); } catch (Exception ignored) {}
            }
            if (callback != null) callback.onListeningState(false);
        });
    }

    public void speak(String text) {
        if (text == null || text.trim().isEmpty()) return;
        mainHandler.post(() -> {
            if (!ttsReady || tts == null) return;
            // Strip markdown symbols for cleaner speech
            String clean = text.replaceAll("[*#`_~]", "").replaceAll("https?://\\S+", "link");
            if (clean.length() > 800) clean = clean.substring(0, 800) + "...";
            tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "maran_" + System.currentTimeMillis());
        });
    }

    public void stopSpeaking() {
        mainHandler.post(() -> {
            if (tts != null) {
                try { tts.stop(); } catch (Exception ignored) {}
            }
            if (callback != null) callback.onSpeakingState(false);
        });
    }

    private void destroyRecognizer() {
        if (recognizer != null) {
            try { recognizer.destroy(); } catch (Exception ignored) {}
            recognizer = null;
        }
    }

    public void release() {
        mainHandler.post(() -> {
            destroyRecognizer();
            if (tts != null) {
                try {
                    tts.stop();
                    tts.shutdown();
                } catch (Exception ignored) {}
                tts = null;
                ttsReady = false;
            }
        });
    }

    private static String speechErrorText(int code) {
        switch (code) {
            case SpeechRecognizer.ERROR_AUDIO: return "Audio recording error.";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "Microphone permission is required.";
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: return "Network unavailable for speech recognition.";
            case SpeechRecognizer.ERROR_NO_MATCH: return "Didn't catch that. Tap the orb to try again.";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "No speech detected.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "Voice recognizer busy, try again.";
            default: return "Voice recognition stopped (code " + code + ").";
        }
    }
}
