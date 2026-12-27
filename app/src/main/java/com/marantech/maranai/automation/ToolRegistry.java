package com.marantech.maranai.automation;

import com.marantech.maranai.ai.GeminiClient;
import com.marantech.maranai.androidcontrol.DeviceControlManager;
import com.marantech.maranai.data.MaranDatabase;
import com.marantech.maranai.data.Models;
import com.marantech.maranai.integrations.IntegrationManager;
import com.marantech.maranai.security.PermissionManager;
import com.marantech.maranai.security.SecureKeyStore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Central tool registry providing Gemini function-calling declarations and safe executors.
 */
public class ToolRegistry {

    private final MaranDatabase db;
    private final SecureKeyStore keyStore;
    private final DeviceControlManager deviceControl;
    private final IntegrationManager integrationManager;
    private final BackgroundScheduler scheduler;
    private final TaskPlanner planner;
    private final PermissionManager permissionManager;
    private final GeminiClient geminiClient;

    public ToolRegistry(MaranDatabase db,
                        SecureKeyStore keyStore,
                        DeviceControlManager deviceControl,
                        IntegrationManager integrationManager,
                        BackgroundScheduler scheduler,
                        TaskPlanner planner,
                        PermissionManager permissionManager,
                        GeminiClient geminiClient) {
        this.db = db;
        this.keyStore = keyStore;
        this.deviceControl = deviceControl;
        this.integrationManager = integrationManager;
        this.scheduler = scheduler;
        this.planner = planner;
        this.permissionManager = permissionManager;
        this.geminiClient = geminiClient;
    }

    /**
     * Returns JSON array of Gemini Interactions API function tool declarations.
     */
    public JSONArray buildToolDeclarations() {
        JSONArray tools = new JSONArray();
        try {
            tools.put(fn("save_memory",
                    "Save a personal fact, preference, or note to persistent memory.",
                    props(
                            prop("category", "string", "Category: Profile, Preference, Work, Routine, or Note"),
                            prop("key", "string", "Short unique identifier key"),
                            prop("value", "string", "Value to remember")
                    ),
                    req("key", "value")));

            tools.put(fn("search_memory",
                    "Search persistent personal memory by keyword.",
                    props(prop("query", "string", "Search query (empty string returns recent items)")),
                    req("query")));

            tools.put(fn("delete_memory",
                    "Delete a memory entry by key. Requires user confirmation.",
                    props(prop("key", "string", "Exact key of the memory to delete")),
                    req("key")));

            tools.put(fn("plan_multi_step_task",
                    "Create a structured multi-step task plan in the AI Task Manager.",
                    props(
                            prop("title", "string", "Task title"),
                            prop("description", "string", "Goal or context"),
                            prop("priority", "string", "High, Medium, or Low"),
                            prop("steps_csv", "string", "Semicolon-separated step descriptions")
                    ),
                    req("title", "steps_csv")));

            tools.put(fn("list_tasks",
                    "List current tasks and progress from the AI Task Manager.",
                    props(new JSONObject[0]),
                    new String[0]));

            tools.put(fn("create_goal",
                    "Create a new tracked personal goal.",
                    props(
                            prop("title", "string", "Goal title"),
                            prop("category", "string", "Category like Productivity, Wellness, Learning"),
                            prop("target", "integer", "Numeric target count"),
                            prop("unit", "string", "Unit label like tasks, km, pages, glasses")
                    ),
                    req("title", "target")));

            tools.put(fn("add_schedule_item",
                    "Add an entry to today's daily schedule.",
                    props(
                            prop("title", "string", "Event title"),
                            prop("time_label", "string", "Time like 09:30 AM"),
                            prop("notes", "string", "Optional notes")
                    ),
                    req("title", "time_label")));

            tools.put(fn("list_schedule",
                    "List today's schedule items.",
                    props(new JSONObject[0]),
                    new String[0]));

            tools.put(fn("create_reminder",
                    "Schedule a background notification reminder using Android WorkManager.",
                    props(
                            prop("title", "string", "Reminder title"),
                            prop("message", "string", "Reminder body text"),
                            prop("delay_minutes", "integer", "Minutes from now (minimum 1)")
                    ),
                    req("title", "delay_minutes")));

            tools.put(fn("launch_app",
                    "Launch an installed app by name (e.g., Spotify, Instagram, Gmail, Maps, YouTube, Zomato, Swiggy, Uber).",
                    props(prop("app_name", "string", "App name or integration ID")),
                    req("app_name")));

            tools.put(fn("open_url",
                    "Open a website URL in the default browser.",
                    props(prop("url", "string", "Full https URL")),
                    req("url")));

            tools.put(fn("open_device_setting",
                    "Open a safe Android system settings screen (wifi, bluetooth, sound, display, battery, notifications, location, apps).",
                    props(prop("setting", "string", "Setting name")),
                    req("setting")));

            tools.put(fn("share_content",
                    "Share text content to another Android app. Requires user confirmation.",
                    props(
                            prop("title", "string", "Share subject"),
                            prop("text", "string", "Message or content to share"),
                            prop("target_app", "string", "Optional app name (e.g., WhatsApp Business, Telegram, Gmail)")
                    ),
                    req("text")));

            tools.put(fn("prepare_order_or_booking",
                    "Prepare to launch an India service app (Zomato, Swiggy, Blinkit, BigBasket, Zepto, Uber, Rapido, MakeMyTrip, BookMyShow). Always requires confirmation; never completes purchases.",
                    props(
                            prop("service", "string", "Service name"),
                            prop("details", "string", "What the user wants to order or book")
                    ),
                    req("service", "details")));

            tools.put(fn("send_external_message",
                    "Prepare an external message draft to send via a messaging app share sheet. Always requires confirmation.",
                    props(
                            prop("app", "string", "Messaging app name"),
                            prop("recipient_hint", "string", "Recipient name or note"),
                            prop("message", "string", "Draft message text")
                    ),
                    req("app", "message")));

            tools.put(fn("read_recent_notifications",
                    "Read the last few device notifications if user enabled Notification Listener permission.",
                    props(prop("limit", "integer", "Max notifications to read (1-10)")),
                    new String[0]));

            tools.put(fn("check_integrations",
                    "Check real installation and API connection status of Connect Hub apps.",
                    props(prop("filter", "string", "Optional app or category filter")),
                    new String[0]));

            tools.put(fn("web_research",
                    "Perform live web research and summarization using Gemini Google Search grounding.",
                    props(prop("query", "string", "Research query")),
                    req("query")));
        } catch (JSONException ignored) {}
        return tools;
    }

    public String executeTool(String name, JSONObject args) {
        if (args == null) args = new JSONObject();
        try {
            switch (name) {
                case "save_memory": {
                    String cat = args.optString("category", "Note");
                    String key = args.optString("key", "note_" + System.currentTimeMillis());
                    String val = args.optString("value", "");
                    db.upsertMemory(cat, key, val);
                    db.log("INFO", "Memory", "save_memory", "OK", key);
                    return resultJson(true, "Saved memory [" + cat + "] " + key + " = " + val);
                }
                case "search_memory": {
                    String q = args.optString("query", "");
                    List<Models.MemoryEntry> found = db.getMemories(q);
                    if (found.isEmpty()) return resultJson(true, "No matching memories found.");
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < Math.min(15, found.size()); i++) {
                        Models.MemoryEntry m = found.get(i);
                        sb.append("[").append(m.category).append("] ").append(m.key).append(": ").append(m.value).append("\n");
                    }
                    return resultJson(true, sb.toString().trim());
                }
                case "delete_memory": {
                    String key = args.optString("key", "");
                    int rows = db.deleteMemoryByKey(key);
                    db.log("INFO", "Memory", "delete_memory", rows > 0 ? "OK" : "MISS", key);
                    return resultJson(rows > 0, rows > 0 ? "Deleted memory: " + key : "No memory found for key: " + key);
                }
                case "plan_multi_step_task": {
                    String title = args.optString("title", "New Task");
                    String desc = args.optString("description", "");
                    String prio = args.optString("priority", "Medium");
                    String csv = args.optString("steps_csv", "");
                    List<String> steps = new ArrayList<>();
                    for (String s : csv.split(";")) {
                        if (!s.trim().isEmpty()) steps.add(s.trim());
                    }
                    long id = planner.createPlannedTask(title, desc, prio, "Today", steps);
                    return resultJson(true, "Created planned task #" + id + " '" + title + "' with " + steps.size() + " steps.");
                }
                case "list_tasks": {
                    List<Models.AgentTask> tasks = db.getTasks();
                    if (tasks.isEmpty()) return resultJson(true, "No tasks in the AI Task Manager.");
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < Math.min(12, tasks.size()); i++) {
                        Models.AgentTask t = tasks.get(i);
                        sb.append("#").append(t.id).append(" ").append(t.title)
                                .append(" [").append(t.status).append(", ").append(t.progress).append("%]\n");
                    }
                    return resultJson(true, sb.toString().trim());
                }
                case "create_goal": {
                    String title = args.optString("title", "Goal");
                    String cat = args.optString("category", "Personal");
                    int target = Math.max(1, args.optInt("target", 5));
                    String unit = args.optString("unit", "steps");
                    long id = db.addGoal(title, cat, target, unit);
                    db.log("INFO", "Goals", "create_goal", "OK", title);
                    return resultJson(true, "Created goal #" + id + ": " + title + " (0/" + target + " " + unit + ").");
                }
                case "add_schedule_item": {
                    String title = args.optString("title", "Event");
                    String time = args.optString("time_label", "Today");
                    String notes = args.optString("notes", "");
                    long id = db.addScheduleItem(title, time, notes);
                    db.log("INFO", "Schedule", "add_schedule_item", "OK", time + " - " + title);
                    return resultJson(true, "Added to schedule (#" + id + "): " + time + " — " + title);
                }
                case "list_schedule": {
                    List<Models.ScheduleItem> items = db.getScheduleItems();
                    if (items.isEmpty()) return resultJson(true, "Schedule is empty.");
                    StringBuilder sb = new StringBuilder();
                    for (Models.ScheduleItem s : items) {
                        sb.append(s.completed ? "[x] " : "[ ] ").append(s.timeLabel)
                                .append(" — ").append(s.title).append("\n");
                    }
                    return resultJson(true, sb.toString().trim());
                }
                case "create_reminder": {
                    String title = args.optString("title", "MARAN AI Reminder");
                    String msg = args.optString("message", title);
                    int delay = Math.max(1, args.optInt("delay_minutes", 5));
                    long taskId = db.addTask("Reminder: " + title, msg, "Pending", "High",
                            "In " + delay + " min", "1. Background notification queued", 25);
                    String workId = scheduler.scheduleReminder(title, msg, delay, taskId);
                    db.log("INFO", "Scheduler", "create_reminder", "OK",
                            delay + " min | work=" + workId.substring(0, Math.min(8, workId.length())));
                    return resultJson(true, "Scheduled reminder '" + title + "' in " + delay + " minute(s).");
                }
                case "launch_app": {
                    String appName = args.optString("app_name", "");
                    Models.AppIntegration item = integrationManager.find(appName);
                    if (item != null) {
                        String msg = integrationManager.launchOrOpenWeb(item);
                        return resultJson(true, msg);
                    }
                    return resultJson(false, "App '" + appName + "' is not in the Connect Hub catalog.");
                }
                case "open_url": {
                    String url = args.optString("url", "");
                    boolean ok = deviceControl.openUrl(url);
                    db.log(ok ? "INFO" : "WARN", "Device", "open_url", ok ? "OK" : "FAILED", url);
                    return resultJson(ok, ok ? "Opened URL: " + url : "Failed to open URL: " + url);
                }
                case "open_device_setting": {
                    String setting = args.optString("setting", "settings");
                    boolean ok = deviceControl.openDeviceSetting(setting);
                    db.log(ok ? "INFO" : "WARN", "Device", "open_device_setting", ok ? "OK" : "FAILED", setting);
                    return resultJson(ok, ok ? "Opened device settings: " + setting : "Could not open setting: " + setting);
                }
                case "share_content": {
                    String title = args.optString("title", "Shared from MARAN AI");
                    String text = args.optString("text", "");
                    String target = args.optString("target_app", "");
                    String pkg = null;
                    if (!target.isEmpty()) {
                        Models.AppIntegration item = integrationManager.find(target);
                        if (item != null) pkg = deviceControl.findInstalledPackage(item.packageNames);
                    }
                    boolean ok = deviceControl.shareText(title, text, pkg);
                    db.log(ok ? "INFO" : "WARN", "Device", "share_content", ok ? "OK" : "FAILED", target);
                    return resultJson(ok, ok ? "Opened share sheet." : "Failed to open share sheet.");
                }
                case "prepare_order_or_booking": {
                    String service = args.optString("service", "");
                    String details = args.optString("details", "");
                    Models.AppIntegration item = integrationManager.find(service);
                    if (item == null) {
                        return resultJson(false, "Service not found: " + service);
                    }
                    String res = integrationManager.launchOrOpenWeb(item);
                    db.log("INFO", "IndiaServices", "prepare_order_or_booking", "OPENED",
                            item.name + " | " + details);
                    return resultJson(true, res + " User must review and complete checkout directly in " + item.name + ".");
                }
                case "send_external_message": {
                    String app = args.optString("app", "");
                    String recipient = args.optString("recipient_hint", "");
                    String message = args.optString("message", "");
                    String pkg = null;
                    Models.AppIntegration item = integrationManager.find(app);
                    if (item != null) pkg = deviceControl.findInstalledPackage(item.packageNames);
                    boolean ok = deviceControl.shareText("Message to " + recipient, message, pkg);
                    db.log(ok ? "INFO" : "WARN", "Messaging", "send_external_message", ok ? "DRAFT_OPENED" : "FAILED", app);
                    return resultJson(ok, ok
                            ? "Opened " + app + " share sheet with your approved draft. Confirm recipient and tap Send inside the app."
                            : "Could not open share sheet for " + app + ".");
                }
                case "read_recent_notifications": {
                    if (!permissionManager.isNotificationListenerEnabled()) {
                        return resultJson(false, "Notification access is NOT enabled. User must enable it in Settings > Permissions.");
                    }
                    int limit = Math.max(1, Math.min(10, args.optInt("limit", 5)));
                    List<String> list = MaranNotificationListener.getRecent(limit);
                    if (list.isEmpty()) return resultJson(true, "No recent notifications captured since listener connected.");
                    StringBuilder sb = new StringBuilder();
                    for (String n : list) sb.append(n).append("\n");
                    return resultJson(true, sb.toString().trim());
                }
                case "check_integrations": {
                    String filter = args.optString("filter", "").trim().toLowerCase();
                    StringBuilder sb = new StringBuilder();
                    for (Models.AppIntegration i : integrationManager.getAll()) {
                        if (filter.isEmpty()
                                || i.name.toLowerCase().contains(filter)
                                || i.category.toLowerCase().contains(filter)) {
                            sb.append(i.name).append(": ").append(i.status);
                            if (!i.accountLabel.isEmpty()) sb.append(" (").append(i.accountLabel).append(")");
                            sb.append("\n");
                        }
                    }
                    return resultJson(true, sb.length() == 0 ? "No matching integrations." : sb.toString().trim());
                }
                case "web_research": {
                    String query = args.optString("query", "");
                    if (!keyStore.hasGeminiApiKey()) {
                        return resultJson(false, "Gemini API key required for live web research.");
                    }
                    GeminiClient.InteractionResponse r = geminiClient.quickPrompt(
                            keyStore.getGeminiApiKey(),
                            keyStore.getModel(),
                            "You are a concise web research assistant. Summarize verified facts clearly.",
                            query,
                            true);
                    StringBuilder out = new StringBuilder(r.text == null ? "" : r.text);
                    if (!r.citations.isEmpty()) {
                        out.append("\n\nSources:\n");
                        for (int i = 0; i < Math.min(5, r.citations.size()); i++) {
                            out.append("- ").append(r.citations.get(i)).append("\n");
                        }
                    }
                    db.log("INFO", "Research", "web_research", "OK", query);
                    return resultJson(true, out.toString().trim());
                }
                default:
                    return resultJson(false, "Unknown tool: " + name);
            }
        } catch (Exception e) {
            db.log("ERROR", "ToolRegistry", name, "ERROR", e.getMessage());
            return resultJson(false, "Tool error (" + name + "): " + e.getMessage());
        }
    }

    public static String summarizeConfirmation(String toolName, JSONObject args) {
        if (args == null) return toolName;
        switch (toolName) {
            case "send_external_message":
                return "Draft via " + args.optString("app", "app")
                        + " to " + args.optString("recipient_hint", "recipient")
                        + ": \"" + args.optString("message", "") + "\"";
            case "share_content":
                return "Share to " + args.optString("target_app", "chooser")
                        + ": \"" + args.optString("text", "") + "\"";
            case "prepare_order_or_booking":
                return "Open " + args.optString("service", "service")
                        + " for: " + args.optString("details", "order/booking");
            case "delete_memory":
                return "Delete memory key: " + args.optString("key", "");
            case "open_device_setting":
                return "Open Android Settings: " + args.optString("setting", "");
            default:
                return toolName + " " + args.toString();
        }
    }

    private static String resultJson(boolean ok, String message) {
        try {
            return new JSONObject().put("ok", ok).put("message", message).toString();
        } catch (JSONException e) {
            return "{\"ok\":" + ok + "}";
        }
    }

    private static JSONObject fn(String name, String description, JSONObject properties, String[] required)
            throws JSONException {
        JSONObject params = new JSONObject();
        params.put("type", "object");
        params.put("properties", properties);
        if (required != null && required.length > 0) {
            JSONArray reqArr = new JSONArray();
            for (String r : required) reqArr.put(r);
            params.put("required", reqArr);
        }
        return new JSONObject()
                .put("type", "function")
                .put("name", name)
                .put("description", description)
                .put("parameters", params);
    }

    private static JSONObject prop(String name, String type, String description) throws JSONException {
        return new JSONObject()
                .put("name", name)
                .put("type", type)
                .put("description", description);
    }

    private static JSONObject props(JSONObject... items) throws JSONException {
        JSONObject obj = new JSONObject();
        for (JSONObject item : items) {
            String n = item.getString("name");
            JSONObject def = new JSONObject()
                    .put("type", item.getString("type"))
                    .put("description", item.getString("description"));
            obj.put(n, def);
        }
        return obj;
    }

    private static String[] req(String... names) {
        return names;
    }
}
