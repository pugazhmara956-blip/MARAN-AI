package com.marantech.maranai.integrations;

import com.marantech.maranai.androidcontrol.DeviceControlManager;
import com.marantech.maranai.data.MaranDatabase;
import com.marantech.maranai.data.Models.AppIntegration;
import com.marantech.maranai.security.SecureKeyStore;

import org.json.JSONObject;

import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Manages real integration statuses, encrypted token storage, live HTTP verification,
 * app launching, sharing, and safe disconnection. Never fakes successful connections.
 */
public class IntegrationManager {

    public static class VerifyResult {
        public final boolean success;
        public final String accountLabel;
        public final String message;

        public VerifyResult(boolean success, String accountLabel, String message) {
            this.success = success;
            this.accountLabel = accountLabel;
            this.message = message;
        }
    }

    private final MaranDatabase db;
    private final SecureKeyStore keyStore;
    private final DeviceControlManager deviceControl;
    private final List<AppIntegration> catalog;
    private final OkHttpClient httpClient;

    public IntegrationManager(MaranDatabase db, SecureKeyStore keyStore, DeviceControlManager deviceControl) {
        this.db = db;
        this.keyStore = keyStore;
        this.deviceControl = deviceControl;
        this.catalog = IntegrationCatalog.createCatalog();
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build();
        refreshAllStatuses();
    }

    public List<AppIntegration> getAll() {
        refreshAllStatuses();
        return catalog;
    }

    public AppIntegration find(String idOrName) {
        refreshAllStatuses();
        return IntegrationCatalog.findByNameOrId(catalog, idOrName);
    }

    public void refreshAllStatuses() {
        for (AppIntegration item : catalog) {
            item.installed = deviceControl.findInstalledPackage(item.packageNames) != null;
            String[] saved = db.getIntegrationState(item.id);
            String token = keyStore.getIntegrationToken(item.id);

            if (saved != null && "CONNECTED".equals(saved[0]) && !token.isEmpty()) {
                item.status = "CONNECTED";
                item.accountLabel = saved[1] == null ? "" : saved[1];
                try { item.lastChecked = Long.parseLong(saved[2]); } catch (Exception ignored) {}
            } else if (saved != null && "TOKEN_INVALID".equals(saved[0])) {
                item.status = "TOKEN_INVALID";
                item.accountLabel = saved[1] == null ? "" : saved[1];
            } else if (item.installed) {
                item.status = "INSTALLED";
                item.accountLabel = "";
            } else {
                item.status = "NOT_INSTALLED";
                item.accountLabel = "";
            }
        }
    }

    /**
     * Verifies a user-supplied API/Bot token against the official service endpoint.
     * Only marks CONNECTED when the remote API confirms HTTP 2xx.
     */
    public VerifyResult connectWithToken(AppIntegration item, String rawToken) {
        if (item == null || item.verifyEndpoint == null) {
            return new VerifyResult(false, "", "This service does not support direct token verification.");
        }
        String token = rawToken == null ? "" : rawToken.trim();
        if (token.isEmpty()) {
            return new VerifyResult(false, "", "Please enter a valid token.");
        }

        try {
            String url = item.verifyEndpoint.replace("%TOKEN%", token);
            Request.Builder rb = new Request.Builder().url(url).get();

            switch (item.id) {
                case "github":
                    rb.addHeader("Authorization", "Bearer " + token);
                    rb.addHeader("Accept", "application/vnd.github+json");
                    rb.addHeader("User-Agent", "MARAN-AI-Android");
                    break;
                case "notion":
                    rb.addHeader("Authorization", "Bearer " + token);
                    rb.addHeader("Notion-Version", "2022-06-28");
                    break;
                case "slack":
                    rb.addHeader("Authorization", "Bearer " + token);
                    break;
                case "discord":
                    String header = token.startsWith("Bot ") ? token : "Bot " + token;
                    rb.addHeader("Authorization", header);
                    break;
                case "telegram":
                default:
                    break;
            }

            try (Response resp = httpClient.newCall(rb.build()).execute()) {
                String body = resp.body() != null ? resp.body().string() : "";
                if (!resp.isSuccessful()) {
                    db.saveIntegrationState(item.id, "TOKEN_INVALID", "HTTP " + resp.code());
                    db.log("WARN", "ConnectHub", "Verify " + item.name, "FAILED",
                            "Official API returned HTTP " + resp.code());
                    return new VerifyResult(false, "", "Official API rejected token (HTTP " + resp.code() + ").");
                }

                String label = extractAccountLabel(item.id, body);
                // Slack returns HTTP 200 even when ok:false
                if ("slack".equals(item.id)) {
                    JSONObject obj = new JSONObject(body);
                    if (!obj.optBoolean("ok", false)) {
                        String err = obj.optString("error", "invalid_auth");
                        db.saveIntegrationState(item.id, "TOKEN_INVALID", err);
                        return new VerifyResult(false, "", "Slack returned error: " + err);
                    }
                }
                if ("telegram".equals(item.id)) {
                    JSONObject obj = new JSONObject(body);
                    if (!obj.optBoolean("ok", false)) {
                        db.saveIntegrationState(item.id, "TOKEN_INVALID", "invalid_token");
                        return new VerifyResult(false, "", "Telegram rejected the bot token.");
                    }
                }

                keyStore.setIntegrationToken(item.id, token);
                db.saveIntegrationState(item.id, "CONNECTED", label);
                db.log("INFO", "ConnectHub", "Connect " + item.name, "CONNECTED",
                        "Verified account: " + label);
                refreshAllStatuses();
                return new VerifyResult(true, label, "Verified and connected as " + label);
            }
        } catch (Exception e) {
            db.log("ERROR", "ConnectHub", "Verify " + item.name, "ERROR", e.getMessage());
            return new VerifyResult(false, "", "Connection check failed: " + e.getMessage());
        }
    }

    private String extractAccountLabel(String id, String jsonBody) {
        try {
            JSONObject o = new JSONObject(jsonBody);
            switch (id) {
                case "github":
                    return "@" + o.optString("login", "github-user");
                case "telegram": {
                    JSONObject r = o.optJSONObject("result");
                    return r != null ? "@" + r.optString("username", r.optString("first_name", "bot")) : "bot";
                }
                case "notion":
                    return o.optString("name", "Notion Workspace");
                case "slack":
                    return o.optString("user", "user") + " @ " + o.optString("team", "workspace");
                case "discord":
                    return o.optString("username", "Discord Bot");
                default:
                    return "Verified";
            }
        } catch (Exception e) {
            return "Verified";
        }
    }

    public boolean disconnect(AppIntegration item) {
        if (item == null) return false;
        keyStore.clearIntegrationToken(item.id);
        db.deleteIntegrationState(item.id);
        db.log("INFO", "ConnectHub", "Disconnect " + item.name, "OK", "Token wiped from vault.");
        refreshAllStatuses();
        return true;
    }

    public String launchOrOpenWeb(AppIntegration item) {
        if (item == null) return "Integration not found.";
        String pkg = deviceControl.findInstalledPackage(item.packageNames);
        if (pkg != null && deviceControl.launchApp(pkg)) {
            db.log("INFO", "ConnectHub", "Launch " + item.name, "OK", "Opened " + pkg);
            return "Launched " + item.name + " app.";
        }
        if (deviceControl.openUrl(item.webUrl)) {
            db.log("INFO", "ConnectHub", "Open Web " + item.name, "OK", item.webUrl);
            return item.name + " app not installed; opened official website.";
        }
        return "Could not launch " + item.name + ".";
    }

    public String buildStatusSummary() {
        refreshAllStatuses();
        StringBuilder sb = new StringBuilder();
        for (AppIntegration i : catalog) {
            sb.append(i.name).append(" (").append(i.category).append("): ").append(i.status);
            if (!i.accountLabel.isEmpty()) sb.append(" [").append(i.accountLabel).append("]");
            sb.append("\n");
        }
        return sb.toString();
    }
}
