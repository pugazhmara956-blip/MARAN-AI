package com.marantech.maranai.ai;

import android.os.Handler;
import android.os.Looper;

import com.marantech.maranai.automation.ToolRegistry;
import com.marantech.maranai.data.MaranDatabase;
import com.marantech.maranai.security.ConfirmationGate;
import com.marantech.maranai.security.SecureKeyStore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Autonomous multi-step AI agent loop powered by Gemini Interactions API + ToolRegistry.
 * Enforces ConfirmationGate for sensitive actions and supports instant Emergency Stop.
 */
public class AgentEngine {

    public interface Callback {
        void onStatus(String status);
        void onConfirmationNeeded(ConfirmationGate.PendingAction action, String reason);
        void onComplete(String replyText, String toolTrace, String citations);
        void onError(String errorMessage);
    }

    private final MaranDatabase db;
    private final SecureKeyStore keyStore;
    private final GeminiClient geminiClient;
    private final ToolRegistry toolRegistry;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicBoolean emergencyStop = new AtomicBoolean(false);
    private final AtomicBoolean running = new AtomicBoolean(false);

    // State preserved for resuming after confirmation dialog
    private volatile JSONArray pendingHistory;
    private volatile ConfirmationGate.PendingAction pendingAction;
    private volatile String pendingSpecialistId = "general";
    private volatile List<String> pendingTrace = new ArrayList<>();
    private volatile List<String> pendingCitations = new ArrayList<>();
    private volatile Callback pendingCallback;

    public AgentEngine(MaranDatabase db, SecureKeyStore keyStore,
                       GeminiClient geminiClient, ToolRegistry toolRegistry) {
        this.db = db;
        this.keyStore = keyStore;
        this.geminiClient = geminiClient;
        this.toolRegistry = toolRegistry;
    }

    public boolean isRunning() {
        return running.get();
    }

    public void triggerEmergencyStop() {
        emergencyStop.set(true);
        running.set(false);
        pendingAction = null;
        pendingHistory = null;
        db.log("WARN", "AgentEngine", "EMERGENCY STOP", "STOPPED",
                "User activated Emergency Stop; agent loop halted.");
    }

    public void resetStopFlag() {
        emergencyStop.set(false);
    }

    public void runUserMessage(String userText, String specialistId, boolean webResearchMode, Callback callback) {
        emergencyStop.set(false);
        running.set(true);
        db.addMessage("user", userText, specialistId, "", "");

        executor.execute(() -> {
            try {
                if (!keyStore.hasGeminiApiKey()) {
                    running.set(false);
                    String msg = "Gemini API key is not configured yet.\n\n" +
                            "Open Settings (top right gear icon) → paste your Gemini API key → tap Save & Test.\n" +
                            "Your key is stored locally inside Android EncryptedSharedPreferences and never uploaded to GitHub.";
                    db.addMessage("assistant", msg, specialistId, "setup_required", "");
                    db.log("WARN", "AgentEngine", "Chat", "NO_API_KEY", "Prompted user to add Gemini API key.");
                    post(() -> callback.onComplete(msg, "API key required", ""));
                    return;
                }

                SpecialistRouter.Specialist specialist = SpecialistRouter.byId(specialistId);
                boolean useSearch = webResearchMode || specialist.preferWebSearch;
                String sysInstruction = buildSystemPrompt(specialist);

                JSONArray history = new JSONArray();
                JSONObject userStep = new JSONObject();
                userStep.put("type", "user_input");
                JSONArray content = new JSONArray();
                content.put(new JSONObject().put("type", "text").put("text", userText));
                userStep.put("content", content);
                history.put(userStep);

                List<String> toolTrace = new ArrayList<>();
                List<String> citations = new ArrayList<>();

                if (useSearch) {
                    post(() -> callback.onStatus("Researching web with Google Search..."));
                    JSONArray searchTools = new JSONArray().put(new JSONObject().put("type", "google_search"));
                    GeminiClient.InteractionResponse resp = geminiClient.createInteraction(
                            keyStore.getGeminiApiKey(), keyStore.getModel(), sysInstruction, history, searchTools);
                    if (emergencyStop.get()) {
                        finishStopped(specialistId, callback);
                        return;
                    }
                    if (!resp.searchQueries.isEmpty()) {
                        toolTrace.add("google_search(" + String.join(", ", resp.searchQueries) + ")");
                    }
                    citations.addAll(resp.citations);
                    String text = (resp.text == null || resp.text.isEmpty())
                            ? "No research output returned." : resp.text;
                    finishSuccess(specialistId, text, toolTrace, citations, callback);
                    return;
                }

                runToolLoop(history, sysInstruction, specialistId, toolTrace, citations, callback, 0);
            } catch (Exception e) {
                running.set(false);
                String err = e.getMessage() == null ? "Unexpected error" : e.getMessage();
                db.log("ERROR", "AgentEngine", "Execution Failed", "ERROR", err);
                db.addMessage("assistant", "Error: " + err, specialistId, "error", "");
                post(() -> callback.onError(err));
            }
        });
    }

    public void resolvePendingAction(boolean approved) {
        final ConfirmationGate.PendingAction action = pendingAction;
        final JSONArray history = pendingHistory;
        final Callback callback = pendingCallback;
        final String specId = pendingSpecialistId;
        final List<String> trace = new ArrayList<>(pendingTrace);
        final List<String> cites = new ArrayList<>(pendingCitations);

        pendingAction = null;
        pendingHistory = null;
        if (action == null || history == null || callback == null) return;

        running.set(true);
        executor.execute(() -> {
            try {
                if (emergencyStop.get()) {
                    finishStopped(specId, callback);
                    return;
                }
                String toolOutput;
                if (approved) {
                    post(() -> callback.onStatus("Executing approved action: " + action.toolName));
                    JSONObject args = new JSONObject(action.argsJson);
                    toolOutput = toolRegistry.executeTool(action.toolName, args);
                    trace.add("✓ " + action.toolName + " (approved)");
                    db.log("INFO", "ConfirmationGate", action.toolName, "APPROVED", action.summary);
                } else {
                    toolOutput = new JSONObject().put("ok", false)
                            .put("message", "User declined this action. Do not retry it.").toString();
                    trace.add("✕ " + action.toolName + " (declined)");
                    db.log("WARN", "ConfirmationGate", action.toolName, "DECLINED", action.summary);
                }

                history.put(buildFunctionResultStep(action.toolName, action.callId, toolOutput));
                String sysInstruction = buildSystemPrompt(SpecialistRouter.byId(specId));
                runToolLoop(history, sysInstruction, specId, trace, cites, callback, 1);
            } catch (Exception e) {
                running.set(false);
                String err = e.getMessage() == null ? "Failed resuming action" : e.getMessage();
                db.log("ERROR", "AgentEngine", "Resume Error", "ERROR", err);
                post(() -> callback.onError(err));
            }
        });
    }

    private void runToolLoop(JSONArray history, String sysInstruction, String specialistId,
                             List<String> toolTrace, List<String> citations,
                             Callback callback, int depth) throws Exception {
        JSONArray tools = toolRegistry.buildToolDeclarations();
        boolean strict = keyStore.isStrictConfirmEnabled();

        for (int step = depth; step < 6; step++) {
            if (emergencyStop.get()) {
                finishStopped(specialistId, callback);
                return;
            }
            int turnLabel = step + 1;
            post(() -> callback.onStatus(turnLabel == 1 ? "Thinking..." : "Planning step " + turnLabel + "..."));

            GeminiClient.InteractionResponse resp = geminiClient.createInteraction(
                    keyStore.getGeminiApiKey(), keyStore.getModel(), sysInstruction, history, tools);

            if (emergencyStop.get()) {
                finishStopped(specialistId, callback);
                return;
            }

            citations.addAll(resp.citations);

            if (resp.functionCalls.isEmpty()) {
                String finalText = (resp.text == null || resp.text.isEmpty())
                        ? "Done." : resp.text;
                finishSuccess(specialistId, finalText, toolTrace, citations, callback);
                return;
            }

            // Append all model steps unchanged (preserves thought & function_call signatures!)
            for (int i = 0; i < resp.rawSteps.length(); i++) {
                history.put(resp.rawSteps.get(i));
            }

            // Process first function call needing confirmation, or execute safe ones
            for (GeminiClient.FunctionCall fc : resp.functionCalls) {
                if (emergencyStop.get()) {
                    finishStopped(specialistId, callback);
                    return;
                }
                if (ConfirmationGate.requiresConfirmation(fc.name, strict)) {
                    String summary = ToolRegistry.summarizeConfirmation(fc.name, fc.arguments);
                    String reason = ConfirmationGate.describeRiskReason(fc.name);
                    ConfirmationGate.PendingAction pa = new ConfirmationGate.PendingAction(
                            UUID.randomUUID().toString(), fc.name, summary,
                            fc.arguments.toString(), fc.id);
                    pendingAction = pa;
                    pendingHistory = history;
                    pendingSpecialistId = specialistId;
                    pendingTrace = new ArrayList<>(toolTrace);
                    pendingCitations = new ArrayList<>(citations);
                    pendingCallback = callback;
                    running.set(false);
                    db.log("CONFIRM", "ConfirmationGate", fc.name, "AWAITING_USER", summary);
                    post(() -> callback.onConfirmationNeeded(pa, reason));
                    return;
                }

                post(() -> callback.onStatus("Running tool: " + fc.name));
                String resultStr = toolRegistry.executeTool(fc.name, fc.arguments);
                toolTrace.add("⚙ " + fc.name);
                history.put(buildFunctionResultStep(fc.name, fc.id, resultStr));
            }
        }

        finishSuccess(specialistId,
                "Reached step limit for this autonomous run. Check Tasks and Logs for completed steps.",
                toolTrace, citations, callback);
    }

    private void finishSuccess(String specialistId, String text, List<String> toolTrace,
                               List<String> citations, Callback callback) {
        running.set(false);
        String traceStr = String.join("  •  ", toolTrace);
        String citeStr = String.join("\n", citations);
        db.addMessage("assistant", text, specialistId, traceStr, citeStr);
        db.log("INFO", "AgentEngine", "Reply", "OK",
                "Specialist=" + specialistId + (traceStr.isEmpty() ? "" : " | Tools=" + traceStr));
        post(() -> callback.onComplete(text, traceStr, citeStr));
    }

    private void finishStopped(String specialistId, Callback callback) {
        running.set(false);
        String msg = "Stopped immediately by Emergency Stop.";
        db.addMessage("assistant", msg, specialistId, "emergency_stop", "");
        post(() -> callback.onComplete(msg, "STOPPED", ""));
    }

    private JSONObject buildFunctionResultStep(String name, String callId, String resultJson)
            throws JSONException {
        JSONArray resContent = new JSONArray()
                .put(new JSONObject().put("type", "text").put("text", resultJson));
        return new JSONObject()
                .put("type", "function_result")
                .put("name", name)
                .put("call_id", callId)
                .put("result", resContent);
    }

    private String buildSystemPrompt(SpecialistRouter.Specialist specialist) {
        String date = new SimpleDateFormat("EEEE, dd MMM yyyy HH:mm", Locale.getDefault()).format(new Date());
        return specialist.instruction + "\n\n" +
                "Current date/time: " + date + "\n" +
                "User name: " + keyStore.getUserName() + "\n" +
                "Personal Memory:\n" + db.buildMemoryPromptBlock() + "\n" +
                "Safety Rules:\n" +
                "- Always ask confirmation via tools before sending messages, sharing content, deleting data, or opening order/booking apps.\n" +
                "- Never claim you completed a purchase, sent a private email/message automatically, or connected an app without real API verification.\n";
    }

    private void post(Runnable r) {
        mainHandler.post(r);
    }
}
