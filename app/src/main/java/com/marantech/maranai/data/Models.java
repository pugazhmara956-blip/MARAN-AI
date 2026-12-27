package com.marantech.maranai.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Core data models for MARAN AI.
 */
public final class Models {

    private Models() {}

    public static class ChatMessage {
        public long id;
        public String role; // "user", "assistant", "system", "tool"
        public String content;
        public String specialist;
        public String toolTrace;
        public String citations;
        public long timestamp;

        public ChatMessage(long id, String role, String content, String specialist,
                           String toolTrace, String citations, long timestamp) {
            this.id = id;
            this.role = role;
            this.content = content;
            this.specialist = specialist;
            this.toolTrace = toolTrace;
            this.citations = citations;
            this.timestamp = timestamp;
        }
    }

    public static class MemoryEntry {
        public long id;
        public String category; // "Preference", "Profile", "Work", "Routine", "Note"
        public String key;
        public String value;
        public long updatedAt;

        public MemoryEntry(long id, String category, String key, String value, long updatedAt) {
            this.id = id;
            this.category = category;
            this.key = key;
            this.value = value;
            this.updatedAt = updatedAt;
        }
    }

    public static class AgentTask {
        public long id;
        public String title;
        public String description;
        public String status; // "Pending", "Running", "Done", "Failed", "Stopped"
        public String priority; // "High", "Medium", "Low"
        public String scheduleTime;
        public String stepsJson;
        public int progress; // 0..100
        public String errorLog;
        public long createdAt;

        public AgentTask(long id, String title, String description, String status,
                         String priority, String scheduleTime, String stepsJson,
                         int progress, String errorLog, long createdAt) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.status = status;
            this.priority = priority;
            this.scheduleTime = scheduleTime;
            this.stepsJson = stepsJson;
            this.progress = progress;
            this.errorLog = errorLog;
            this.createdAt = createdAt;
        }

        public List<String> getStepLines() {
            List<String> out = new ArrayList<>();
            if (stepsJson == null || stepsJson.trim().isEmpty()) return out;
            String[] parts = stepsJson.split("\\|\\|");
            for (String p : parts) {
                if (!p.trim().isEmpty()) out.add(p.trim());
            }
            return out;
        }
    }

    public static class GoalItem {
        public long id;
        public String title;
        public String category;
        public int progress;
        public int target;
        public String unit;

        public GoalItem(long id, String title, String category, int progress, int target, String unit) {
            this.id = id;
            this.title = title;
            this.category = category;
            this.progress = progress;
            this.target = Math.max(1, target);
            this.unit = unit == null ? "" : unit;
        }

        public int getPercent() {
            return Math.min(100, Math.max(0, (int) Math.round((progress * 100.0) / Math.max(1, target))));
        }
    }

    public static class ScheduleItem {
        public long id;
        public String title;
        public String timeLabel;
        public String notes;
        public boolean completed;

        public ScheduleItem(long id, String title, String timeLabel, String notes, boolean completed) {
            this.id = id;
            this.title = title;
            this.timeLabel = timeLabel;
            this.notes = notes;
            this.completed = completed;
        }
    }

    public static class CustomCommand {
        public long id;
        public String phrase;
        public String description;
        public String prompt;

        public CustomCommand(long id, String phrase, String description, String prompt) {
            this.id = id;
            this.phrase = phrase;
            this.description = description;
            this.prompt = prompt;
        }
    }

    public static class LogEntry {
        public long id;
        public long timestamp;
        public String level; // "INFO", "WARN", "ERROR", "CONFIRM"
        public String module;
        public String action;
        public String status;
        public String details;

        public LogEntry(long id, long timestamp, String level, String module,
                        String action, String status, String details) {
            this.id = id;
            this.timestamp = timestamp;
            this.level = level;
            this.module = module;
            this.action = action;
            this.status = status;
            this.details = details;
        }
    }

    public static class AppIntegration {
        public final String id;
        public final String name;
        public final String category; // SOCIAL, GOOGLE, PRODUCTIVITY, ENTERTAINMENT, INDIA
        public final String[] packageNames;
        public final String webUrl;
        public final String apiDocsUrl;
        public final String authMode; // TOKEN_API, OAUTH2_GUIDE, APP_LAUNCH_SHARE
        public final String verifyEndpoint; // nullable
        public final String description;
        public final String capabilities;
        public final String accentHex;

        // Dynamic runtime status (never faked)
        public boolean installed;
        public String status; // "CONNECTED", "TOKEN_INVALID", "INSTALLED", "APP_ONLY", "NOT_INSTALLED"
        public String accountLabel;
        public long lastChecked;

        public AppIntegration(String id, String name, String category, String[] packageNames,
                              String webUrl, String apiDocsUrl, String authMode,
                              String verifyEndpoint, String description, String capabilities,
                              String accentHex) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.packageNames = packageNames;
            this.webUrl = webUrl;
            this.apiDocsUrl = apiDocsUrl;
            this.authMode = authMode;
            this.verifyEndpoint = verifyEndpoint;
            this.description = description;
            this.capabilities = capabilities;
            this.accentHex = accentHex;
            this.status = "NOT_INSTALLED";
            this.accountLabel = "";
        }
    }
}
