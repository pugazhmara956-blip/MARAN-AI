package com.marantech.maranai.automation;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

/**
 * Permitted NotificationListenerService that reads notifications ONLY after
 * explicit user activation in Android System Settings.
 * Stores a small bounded in-memory ring buffer (last 20 notifications) and never uploads anything automatically.
 */
public class MaranNotificationListener extends NotificationListenerService {

    private static final int MAX_BUFFER = 20;
    private static final LinkedList<String> BUFFER = new LinkedList<>();
    private static volatile boolean connected = false;

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        connected = true;
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        connected = false;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return;
        if (getPackageName().equals(sbn.getPackageName())) return;
        Bundle extras = sbn.getNotification().extras;
        if (extras == null) return;
        String title = String.valueOf(extras.getCharSequence(Notification.EXTRA_TITLE, ""));
        String text = String.valueOf(extras.getCharSequence(Notification.EXTRA_TEXT, ""));
        if (title.trim().isEmpty() && text.trim().isEmpty()) return;

        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String pkg = sbn.getPackageName();
        String line = "[" + time + "] " + pkg + " — " + title + (text.isEmpty() ? "" : ": " + text);
        synchronized (BUFFER) {
            BUFFER.addFirst(line);
            while (BUFFER.size() > MAX_BUFFER) {
                BUFFER.removeLast();
            }
        }
    }

    public static boolean isConnected() {
        return connected;
    }

    public static List<String> getRecent(int limit) {
        synchronized (BUFFER) {
            List<String> out = new ArrayList<>();
            int n = Math.min(limit, BUFFER.size());
            for (int i = 0; i < n; i++) out.add(BUFFER.get(i));
            return out;
        }
    }

    public static void clearBuffer() {
        synchronized (BUFFER) {
            BUFFER.clear();
        }
    }
}
