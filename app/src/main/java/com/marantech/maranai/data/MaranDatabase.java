package com.marantech.maranai.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Local SQLite persistence for MARAN AI chat history, personal memory, tasks,
 * goals, daily schedule, custom commands, integration statuses, and execution logs.
 */
public class MaranDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "maran_ai.db";
    private static final int DB_VERSION = 1;

    public MaranDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE messages (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "role TEXT NOT NULL," +
                "content TEXT NOT NULL," +
                "specialist TEXT," +
                "tool_trace TEXT," +
                "citations TEXT," +
                "timestamp INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE memories (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "category TEXT NOT NULL," +
                "mem_key TEXT NOT NULL UNIQUE," +
                "mem_value TEXT NOT NULL," +
                "updated_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE tasks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "title TEXT NOT NULL," +
                "description TEXT," +
                "status TEXT NOT NULL," +
                "priority TEXT NOT NULL," +
                "schedule_time TEXT," +
                "steps_json TEXT," +
                "progress INTEGER NOT NULL DEFAULT 0," +
                "error_log TEXT," +
                "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE goals (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "title TEXT NOT NULL," +
                "category TEXT NOT NULL," +
                "progress INTEGER NOT NULL DEFAULT 0," +
                "target INTEGER NOT NULL DEFAULT 100," +
                "unit TEXT)");

        db.execSQL("CREATE TABLE schedule (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "title TEXT NOT NULL," +
                "time_label TEXT NOT NULL," +
                "notes TEXT," +
                "completed INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE custom_commands (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "phrase TEXT NOT NULL UNIQUE," +
                "description TEXT," +
                "prompt TEXT NOT NULL)");

        db.execSQL("CREATE TABLE integration_state (" +
                "integration_id TEXT PRIMARY KEY," +
                "status TEXT NOT NULL," +
                "account_label TEXT," +
                "last_checked INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE execution_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "timestamp INTEGER NOT NULL," +
                "level TEXT NOT NULL," +
                "module TEXT NOT NULL," +
                "action TEXT NOT NULL," +
                "status TEXT NOT NULL," +
                "details TEXT)");

        seedDefaults(db);
    }

    private void seedDefaults(SQLiteDatabase db) {
        long now = System.currentTimeMillis();

        // Helpful starter memory preferences (user can edit/delete freely)
        insertMem(db, "Profile", "assistant_name", "MARAN AI", now);
        insertMem(db, "Preference", "response_style", "Concise, actionable, and clear", now);
        insertMem(db, "Preference", "region", "India (IST)", now);

        // Starter schedule
        insertSched(db, "Morning briefing & task review", "08:30 AM", "Ask MARAN AI to summarize priorities", 0);
        insertSched(db, "Deep focus work block", "10:00 AM", "Enable Do Not Disturb via Android Settings", 0);
        insertSched(db, "Evening goal check-in", "07:30 PM", "Review completed tasks and tomorrow's plan", 0);

        // Starter goals
        insertGoal(db, "Complete daily top 3 priorities", "Productivity", 1, 3, "tasks");
        insertGoal(db, "Hydration tracker", "Wellness", 4, 8, "glasses");

        // Starter custom commands
        insertCmd(db, "Morning Brief", "Plan today's schedule and goals",
                "Review my schedule, pending tasks, and goals, then give me a sharp morning briefing with top 3 priorities.");
        insertCmd(db, "Order Dinner", "Launch Zomato safely (confirmation required)",
                "Help me pick a quick dinner option and prepare to open Zomato with confirmation.");
        insertCmd(db, "Research Latest Tech", "Web research with Google Search grounding",
                "Use web research to summarize today's top AI and Android developer news with citations.");

        // Starter log
        ContentValues log = new ContentValues();
        log.put("timestamp", now);
        log.put("level", "INFO");
        log.put("module", "System");
        log.put("action", "Initialize");
        log.put("status", "OK");
        log.put("details", "MARAN AI database initialized by MARAN TECH.");
        db.insert("execution_logs", null, log);
    }

    private void insertMem(SQLiteDatabase db, String cat, String key, String val, long now) {
        ContentValues cv = new ContentValues();
        cv.put("category", cat);
        cv.put("mem_key", key);
        cv.put("mem_value", val);
        cv.put("updated_at", now);
        db.insert("memories", null, cv);
    }

    private void insertSched(SQLiteDatabase db, String title, String time, String notes, int done) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("time_label", time);
        cv.put("notes", notes);
        cv.put("completed", done);
        db.insert("schedule", null, cv);
    }

    private void insertGoal(SQLiteDatabase db, String title, String cat, int prog, int target, String unit) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("category", cat);
        cv.put("progress", prog);
        cv.put("target", target);
        cv.put("unit", unit);
        db.insert("goals", null, cv);
    }

    private void insertCmd(SQLiteDatabase db, String phrase, String desc, String prompt) {
        ContentValues cv = new ContentValues();
        cv.put("phrase", phrase);
        cv.put("description", desc);
        cv.put("prompt", prompt);
        db.insert("custom_commands", null, cv);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future schema migrations go here.
    }

    // --- Messages ---

    public long addMessage(String role, String content, String specialist, String toolTrace, String citations) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("role", role);
        cv.put("content", content == null ? "" : content);
        cv.put("specialist", specialist == null ? "General" : specialist);
        cv.put("tool_trace", toolTrace == null ? "" : toolTrace);
        cv.put("citations", citations == null ? "" : citations);
        cv.put("timestamp", System.currentTimeMillis());
        return db.insert("messages", null, cv);
    }

    public List<Models.ChatMessage> getMessages(int limit) {
        List<Models.ChatMessage> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT id, role, content, specialist, tool_trace, citations, timestamp " +
                        "FROM messages ORDER BY id ASC LIMIT ?",
                new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) {
                list.add(new Models.ChatMessage(
                        c.getLong(0), c.getString(1), c.getString(2),
                        c.getString(3), c.getString(4), c.getString(5), c.getLong(6)));
            }
        }
        return list;
    }

    public void clearMessages() {
        getWritableDatabase().delete("messages", null, null);
    }

    // --- Memory ---

    public long upsertMemory(String category, String key, String value) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("category", category == null || category.trim().isEmpty() ? "Note" : category.trim());
        cv.put("mem_key", key.trim());
        cv.put("mem_value", value.trim());
        cv.put("updated_at", System.currentTimeMillis());
        return db.insertWithOnConflict("memories", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Models.MemoryEntry> getMemories(String query) {
        List<Models.MemoryEntry> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String sql;
        String[] args;
        if (query == null || query.trim().isEmpty()) {
            sql = "SELECT id, category, mem_key, mem_value, updated_at FROM memories ORDER BY updated_at DESC";
            args = null;
        } else {
            String like = "%" + query.trim() + "%";
            sql = "SELECT id, category, mem_key, mem_value, updated_at FROM memories " +
                    "WHERE mem_key LIKE ? OR mem_value LIKE ? OR category LIKE ? ORDER BY updated_at DESC";
            args = new String[]{like, like, like};
        }
        try (Cursor c = db.rawQuery(sql, args)) {
            while (c.moveToNext()) {
                list.add(new Models.MemoryEntry(
                        c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4)));
            }
        }
        return list;
    }

    public int deleteMemoryById(long id) {
        return getWritableDatabase().delete("memories", "id=?", new String[]{String.valueOf(id)});
    }

    public int deleteMemoryByKey(String key) {
        return getWritableDatabase().delete("memories", "mem_key=?", new String[]{key});
    }

    public void clearMemories() {
        getWritableDatabase().delete("memories", null, null);
    }

    public String buildMemoryPromptBlock() {
        List<Models.MemoryEntry> entries = getMemories(null);
        if (entries.isEmpty()) return "No saved personal memories yet.";
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (Models.MemoryEntry e : entries) {
            if (count++ >= 25) break;
            sb.append("- [").append(e.category).append("] ").append(e.key).append(": ").append(e.value).append("\n");
        }
        return sb.toString();
    }

    // --- Tasks ---

    public long addTask(String title, String description, String status, String priority,
                        String scheduleTime, String stepsJson, int progress) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("description", description == null ? "" : description);
        cv.put("status", status == null ? "Pending" : status);
        cv.put("priority", priority == null ? "Medium" : priority);
        cv.put("schedule_time", scheduleTime == null ? "" : scheduleTime);
        cv.put("steps_json", stepsJson == null ? "" : stepsJson);
        cv.put("progress", Math.max(0, Math.min(100, progress)));
        cv.put("error_log", "");
        cv.put("created_at", System.currentTimeMillis());
        return db.insert("tasks", null, cv);
    }

    public void updateTaskStatus(long id, String status, int progress, String errorLog) {
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        cv.put("progress", Math.max(0, Math.min(100, progress)));
        if (errorLog != null) cv.put("error_log", errorLog);
        getWritableDatabase().update("tasks", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public List<Models.AgentTask> getTasks() {
        List<Models.AgentTask> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT id, title, description, status, priority, schedule_time, steps_json, progress, error_log, created_at " +
                        "FROM tasks ORDER BY CASE status WHEN 'Running' THEN 0 WHEN 'Pending' THEN 1 ELSE 2 END, created_at DESC",
                null)) {
            while (c.moveToNext()) {
                list.add(new Models.AgentTask(
                        c.getLong(0), c.getString(1), c.getString(2), c.getString(3),
                        c.getString(4), c.getString(5), c.getString(6), c.getInt(7),
                        c.getString(8), c.getLong(9)));
            }
        }
        return list;
    }

    public int deleteTask(long id) {
        return getWritableDatabase().delete("tasks", "id=?", new String[]{String.valueOf(id)});
    }

    public int countActiveTasks() {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM tasks WHERE status IN ('Pending','Running')", null)) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    // --- Goals ---

    public long addGoal(String title, String category, int target, String unit) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("category", category == null ? "Personal" : category);
        cv.put("progress", 0);
        cv.put("target", Math.max(1, target));
        cv.put("unit", unit == null ? "" : unit);
        return getWritableDatabase().insert("goals", null, cv);
    }

    public void updateGoalProgress(long id, int newProgress) {
        ContentValues cv = new ContentValues();
        cv.put("progress", Math.max(0, newProgress));
        getWritableDatabase().update("goals", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteGoal(long id) {
        getWritableDatabase().delete("goals", "id=?", new String[]{String.valueOf(id)});
    }

    public List<Models.GoalItem> getGoals() {
        List<Models.GoalItem> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, title, category, progress, target, unit FROM goals ORDER BY id DESC", null)) {
            while (c.moveToNext()) {
                list.add(new Models.GoalItem(
                        c.getLong(0), c.getString(1), c.getString(2),
                        c.getInt(3), c.getInt(4), c.getString(5)));
            }
        }
        return list;
    }

    // --- Daily Schedule ---

    public long addScheduleItem(String title, String timeLabel, String notes) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("time_label", timeLabel == null ? "Today" : timeLabel);
        cv.put("notes", notes == null ? "" : notes);
        cv.put("completed", 0);
        return getWritableDatabase().insert("schedule", null, cv);
    }

    public void toggleScheduleItem(long id, boolean completed) {
        ContentValues cv = new ContentValues();
        cv.put("completed", completed ? 1 : 0);
        getWritableDatabase().update("schedule", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteScheduleItem(long id) {
        getWritableDatabase().delete("schedule", "id=?", new String[]{String.valueOf(id)});
    }

    public List<Models.ScheduleItem> getScheduleItems() {
        List<Models.ScheduleItem> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, title, time_label, notes, completed FROM schedule ORDER BY id ASC", null)) {
            while (c.moveToNext()) {
                list.add(new Models.ScheduleItem(
                        c.getLong(0), c.getString(1), c.getString(2),
                        c.getString(3), c.getInt(4) == 1));
            }
        }
        return list;
    }

    // --- Custom Commands ---

    public long addCustomCommand(String phrase, String description, String prompt) {
        ContentValues cv = new ContentValues();
        cv.put("phrase", phrase.trim());
        cv.put("description", description == null ? "" : description.trim());
        cv.put("prompt", prompt.trim());
        return getWritableDatabase().insertWithOnConflict(
                "custom_commands", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deleteCustomCommand(long id) {
        getWritableDatabase().delete("custom_commands", "id=?", new String[]{String.valueOf(id)});
    }

    public List<Models.CustomCommand> getCustomCommands() {
        List<Models.CustomCommand> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, phrase, description, prompt FROM custom_commands ORDER BY id DESC", null)) {
            while (c.moveToNext()) {
                list.add(new Models.CustomCommand(
                        c.getLong(0), c.getString(1), c.getString(2), c.getString(3)));
            }
        }
        return list;
    }

    // --- Integration State ---

    public void saveIntegrationState(String integrationId, String status, String accountLabel) {
        ContentValues cv = new ContentValues();
        cv.put("integration_id", integrationId);
        cv.put("status", status);
        cv.put("account_label", accountLabel == null ? "" : accountLabel);
        cv.put("last_checked", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict(
                "integration_state", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public String[] getIntegrationState(String integrationId) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT status, account_label, last_checked FROM integration_state WHERE integration_id=?",
                new String[]{integrationId})) {
            if (c.moveToFirst()) {
                return new String[]{c.getString(0), c.getString(1), String.valueOf(c.getLong(2))};
            }
        }
        return null;
    }

    public void deleteIntegrationState(String integrationId) {
        getWritableDatabase().delete("integration_state", "integration_id=?", new String[]{integrationId});
    }

    public int countConnectedIntegrations() {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM integration_state WHERE status='CONNECTED'", null)) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    // --- Execution Logs ---

    public void log(String level, String module, String action, String status, String details) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("timestamp", System.currentTimeMillis());
        cv.put("level", level);
        cv.put("module", module);
        cv.put("action", action);
        cv.put("status", status);
        cv.put("details", details == null ? "" : details);
        db.insert("execution_logs", null, cv);
        // Keep table bounded to last 300 entries
        db.execSQL("DELETE FROM execution_logs WHERE id NOT IN " +
                "(SELECT id FROM execution_logs ORDER BY id DESC LIMIT 300)");
    }

    public List<Models.LogEntry> getLogs(int limit) {
        List<Models.LogEntry> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, timestamp, level, module, action, status, details FROM execution_logs " +
                        "ORDER BY id DESC LIMIT ?", new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) {
                list.add(new Models.LogEntry(
                        c.getLong(0), c.getLong(1), c.getString(2), c.getString(3),
                        c.getString(4), c.getString(5), c.getString(6)));
            }
        }
        return list;
    }

    public void clearLogs() {
        getWritableDatabase().delete("execution_logs", null, null);
    }

    public void clearAllUserData() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("messages", null, null);
        db.delete("memories", null, null);
        db.delete("tasks", null, null);
        db.delete("goals", null, null);
        db.delete("schedule", null, null);
        db.delete("custom_commands", null, null);
        db.delete("integration_state", null, null);
        db.delete("execution_logs", null, null);
    }
}
