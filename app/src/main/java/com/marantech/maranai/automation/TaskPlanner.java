package com.marantech.maranai.automation;

import com.marantech.maranai.data.MaranDatabase;

import java.util.List;

/**
 * Creates structured multi-step autonomous task plans stored in SQLite.
 */
public class TaskPlanner {

    private final MaranDatabase db;

    public TaskPlanner(MaranDatabase db) {
        this.db = db;
    }

    public long createPlannedTask(String title, String description, String priority,
                                  String scheduleTime, List<String> steps) {
        StringBuilder sb = new StringBuilder();
        if (steps != null) {
            for (int i = 0; i < steps.size(); i++) {
                String s = steps.get(i);
                if (s == null || s.trim().isEmpty()) continue;
                if (sb.length() > 0) sb.append("||");
                sb.append((i + 1)).append(". ").append(s.trim());
            }
        }
        long id = db.addTask(title, description, "Pending",
                priority == null ? "Medium" : priority,
                scheduleTime == null ? "Today" : scheduleTime,
                sb.toString(), 0);
        db.log("INFO", "TaskPlanner", "Plan Created", "OK",
                "Task #" + id + ": " + title + " (" + (steps == null ? 0 : steps.size()) + " steps)");
        return id;
    }
}
