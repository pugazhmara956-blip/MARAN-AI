package com.marantech.maranai.automation;

import android.content.Context;

import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

/**
 * Schedules background tasks and reminders via Android WorkManager.
 */
public class BackgroundScheduler {

    public static final String TAG_REMINDERS = "maran_reminder_work";
    private final Context context;

    public BackgroundScheduler(Context context) {
        this.context = context.getApplicationContext();
    }

    public String scheduleReminder(String title, String body, int delayMinutes, long taskId) {
        int safeDelay = Math.max(1, delayMinutes);
        Data input = new Data.Builder()
                .putString(ReminderWorker.KEY_TITLE, title)
                .putString(ReminderWorker.KEY_BODY, body)
                .putLong(ReminderWorker.KEY_TASK_ID, taskId)
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(safeDelay, TimeUnit.MINUTES)
                .setInputData(input)
                .addTag(TAG_REMINDERS)
                .build();

        WorkManager.getInstance(context).enqueue(request);
        return request.getId().toString();
    }

    public void cancelAllScheduled() {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG_REMINDERS);
    }
}
