package com.marantech.maranai.ai;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * REST client for the official Gemini Interactions API (/v1beta/interactions).
 * Supports text generation, stateless multi-turn history, function calling,
 * and Google Search grounding. Never hardcodes API keys.
 */
public class GeminiClient {

    public static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/interactions";
    private static final MediaType JSON_MEDIA = MediaType.get("application/json; charset=utf-8");

    public static class FunctionCall {
        public final String id;
        public final String name;
        public final JSONObject arguments;

        public FunctionCall(String id, String name, JSONObject arguments) {
            this.id = id;
            this.name = name;
            this.arguments = arguments == null ? new JSONObject() : arguments;
        }
    }

    public static class InteractionResponse {
        public String id;
        public String status;
        public String text;
        public final JSONArray rawSteps = new JSONArray();
        public final List<FunctionCall> functionCalls = new ArrayList<>();
        public final List<String> citations = new ArrayList<>();
        public final List<String> searchQueries = new ArrayList<>();
        public int totalTokens;
    }

    public static class GeminiException extends Exception {
        public final int httpCode;

        public GeminiException(String message, int httpCode) {
            super(message);
            this.httpCode = httpCode;
        }

        public GeminiException(String message, Throwable cause) {
            super(message, cause);
            this.httpCode = -1;
        }
    }

    private final OkHttpClient httpClient;

    public GeminiClient() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
    }

    /**
     * Calls Gemini Interactions API with optional system instruction, stateless history steps,
     * and tool declarations (function tools or google_search).
     */
    public InteractionResponse createInteraction(
            String apiKey,
            String model,
            String systemInstruction,
            JSONArray inputHistory,
            JSONArray tools
    ) throws GeminiException {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new GeminiException("Gemini API key is not configured. Add it in Settings.", 0);
        }

        JSONObject body = new JSONObject();
        try {
            body.put("model", (model == null || model.trim().isEmpty()) ? "gemini-helium" : model.trim());
            body.put("store", false);
            if (systemInstruction != null && !systemInstruction.trim().isEmpty()) {
                body.put("system_instruction", systemInstruction.trim());
            }
            body.put("input", inputHistory);
            if (tools != null && tools.length() > 0) {
                body.put("tools", tools);
            }
        } catch (JSONException e) {
            throw new GeminiException("Failed to build Gemini request payload.", e);
        }

        Request request = new Request.Builder()
                .url(BASE_URL)
                .addHeader("x-goog-api-key", apiKey.trim())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(body.toString(), JSON_MEDIA))
                .build();

        GeminiException lastErr = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try (Response response = httpClient.newCall(request).execute()) {
                String respStr = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    int code = response.code();
                    String errMsg = extractApiError(respStr, code);
                    // Retry once on transient 429/500/503
                    if ((code == 429 || code == 500 || code == 503) && attempt == 0) {
                        try { Thread.sleep(1000L); } catch (InterruptedException ignored) {}
                        lastErr = new GeminiException(errMsg, code);
                        continue;
                    }
                    throw new GeminiException(errMsg, code);
                }
                return parseResponse(respStr);
            } catch (IOException e) {
                lastErr = new GeminiException("Network error contacting Gemini API: " + e.getMessage(), e);
                if (attempt == 0) {
                    try { Thread.sleep(800L); } catch (InterruptedException ignored) {}
                }
            }
        }
        throw lastErr != null ? lastErr : new GeminiException("Unknown Gemini API failure.", -1);
    }

    /**
     * Quick single-turn text helper (used by Web Research tool & API key connection test).
     */
    public InteractionResponse quickPrompt(String apiKey, String model, String systemInstruction,
                                           String userPrompt, boolean enableGoogleSearch)
            throws GeminiException {
        JSONArray history = new JSONArray();
        try {
            JSONObject step = new JSONObject();
            step.put("type", "user_input");
            JSONArray content = new JSONArray();
            content.put(new JSONObject().put("type", "text").put("text", userPrompt));
            step.put("content", content);
            history.put(step);
        } catch (JSONException e) {
            throw new GeminiException("Failed to format prompt.", e);
        }
        JSONArray tools = new JSONArray();
        if (enableGoogleSearch) {
            try {
                tools.put(new JSONObject().put("type", "google_search"));
            } catch (JSONException ignored) {}
        }
        return createInteraction(apiKey, model, systemInstruction, history, tools);
    }

    public static InteractionResponse parseResponse(String jsonStr) throws GeminiException {
        try {
            JSONObject root = new JSONObject(jsonStr);
            InteractionResponse out = new InteractionResponse();
            out.id = root.optString("id", "");
            out.status = root.optString("status", "");

            JSONObject usage = root.optJSONObject("usage");
            if (usage != null) {
                out.totalTokens = usage.optInt("total_tokens", 0);
            }

            StringBuilder textBuilder = new StringBuilder();
            JSONArray steps = root.optJSONArray("steps");
            if (steps != null) {
                for (int i = 0; i < steps.length(); i++) {
                    JSONObject step = steps.optJSONObject(i);
                    if (step == null) continue;
                    out.rawSteps.put(step);
                    String type = step.optString("type", "");

                    if ("function_call".equals(type)) {
                        String callId = step.optString("id", "call_" + i);
                        String name = step.optString("name", "");
                        JSONObject args = step.optJSONObject("arguments");
                        if (args == null) {
                            String argsStr = step.optString("arguments", "{}");
                            try { args = new JSONObject(argsStr); } catch (Exception e) { args = new JSONObject(); }
                        }
                        out.functionCalls.add(new FunctionCall(callId, name, args));
                    } else if ("google_search_call".equals(type)) {
                        JSONObject args = step.optJSONObject("arguments");
                        if (args != null) {
                            JSONArray queries = args.optJSONArray("queries");
                            if (queries != null) {
                                for (int q = 0; q < queries.length(); q++) {
                                    out.searchQueries.add(queries.optString(q));
                                }
                            }
                        }
                    } else if ("google_search_result".equals(type)) {
                        JSONArray results = step.optJSONArray("result");
                        if (results != null) {
                            for (int r = 0; r < results.length(); r++) {
                                JSONObject item = results.optJSONObject(r);
                                if (item == null) continue;
                                String url = item.optString("url", "");
                                String title = item.optString("title", url);
                                if (!url.isEmpty()) {
                                    String line = title + " — " + url;
                                    if (!out.citations.contains(line)) out.citations.add(line);
                                }
                            }
                        }
                    } else if ("model_output".equals(type)) {
                        JSONArray content = step.optJSONArray("content");
                        if (content != null) {
                            for (int c = 0; c < content.length(); c++) {
                                JSONObject part = content.optJSONObject(c);
                                if (part == null) continue;
                                if ("text".equals(part.optString("type", ""))) {
                                    String t = part.optString("text", "");
                                    if (!t.isEmpty()) {
                                        if (textBuilder.length() > 0) textBuilder.append("\n");
                                        textBuilder.append(t);
                                    }
                                    JSONArray ann = part.optJSONArray("annotations");
                                    if (ann != null) {
                                        for (int a = 0; a < ann.length(); a++) {
                                            JSONObject an = ann.optJSONObject(a);
                                            if (an == null) continue;
                                            String url = an.optString("url", an.optString("source", ""));
                                            String title = an.optString("title", url);
                                            if (!url.isEmpty()) {
                                                String line = title + " — " + url;
                                                if (!out.citations.contains(line)) out.citations.add(line);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            out.text = textBuilder.toString().trim();
            return out;
        } catch (JSONException e) {
            throw new GeminiException("Invalid JSON response from Gemini API.", e);
        }
    }

    private static String extractApiError(String body, int httpCode) {
        try {
            JSONObject obj = new JSONObject(body);
            JSONObject err = obj.optJSONObject("error");
            if (err != null) {
                String msg = err.optString("message", "");
                if (!msg.isEmpty()) return "Gemini API error (" + httpCode + "): " + msg;
            }
            String msg = obj.optString("message", "");
            if (!msg.isEmpty()) return "Gemini API error (" + httpCode + "): " + msg;
        } catch (Exception ignored) {}
        if (httpCode == 401 || httpCode == 403) {
            return "Gemini API rejected your key (HTTP " + httpCode + "). Verify it in Settings.";
        }
        return "Gemini API request failed with HTTP " + httpCode;
    }
}
