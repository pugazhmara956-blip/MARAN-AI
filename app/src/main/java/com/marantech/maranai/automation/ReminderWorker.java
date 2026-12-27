package com.marantech.maranai.automation;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.marantech.maranai.MaranApplication;
import com.marantech.maranai.R;
import com.marantech.maranai.ui.MainActivity;

/**
 * WorkManager worker that posts scheduled MARAN AI reminders and logs execution.
 */
public class ReminderWorker extends Worker {

    public static final String CHANNEL_ID = "maran_reminders";
    public static final String KEY_TITLE = "reminder_title";
    public static final String KEY_BODY = "reminder_body";
    public static final String KEY_TASK_ID = "task_id";

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        String title = getInputData().getString(KEY_TITLE);
        String body = getInputData().getString(KEY_BODY);
        long taskId = getInputData().getLong(KEY_TASK_ID, -1L);
        if (title == null || title.trim().isEmpty()) title = "MARAN AI Reminder";
        if (body == null || body.trim().isEmpty()) body = "Your scheduled task reminder is due.";

        ensureChannel(getApplicationContext());
        postNotification(getApplicationContext(), title, body);

        try {
            MaranApplication app = (MaranApplication) getApplicationContext();
            if (taskId > 0) {
                app.getDatabase().updateTaskStatus(taskId, "Done", 100, "");
            }
            app.getDatabase().log("INFO", "Scheduler", "Reminder Fired", "OK", title + " — " + body);
        } catch (Exception ignored) {}

        return Result.success();
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "MARAN AI Reminders", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Scheduled reminders and autonomous task alerts from MARAN AI.");
            nm.createNotificationChannel(ch);
        }
    }

    private static void postNotification(Context context, String title, String body) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Intent tap = new Intent(context, MainActivity.class);
        tap.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                context, (int) (System.currentTimeMillis() & 0xFFFF),
                tap, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_maran_spark)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi);

        nm.notify((int) (System.currentTimeMillis() & 0x7FFFFFFF), builder.build());
    }
}
