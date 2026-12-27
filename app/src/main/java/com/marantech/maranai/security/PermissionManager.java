package com.marantech.maranai.security;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.core.content.ContextCompat;

import com.marantech.maranai.automation.MaranNotificationListener;

/**
 * Checks permitted Android permissions without ever bypassing Android security.
 */
public class PermissionManager {

    private final Context context;

    public PermissionManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public boolean hasAudioPermission() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public boolean hasCalendarReadPermission() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean hasCalendarWritePermission() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isNotificationListenerEnabled() {
        String flat = Settings.Secure.getString(
                context.getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(flat)) {
            return false;
        }
        ComponentName target = new ComponentName(context, MaranNotificationListener.class);
        String[] names = flat.split(":");
        for (String name : names) {
            ComponentName cn = ComponentName.unflattenFromString(name);
            if (cn != null && target.equals(cn)) {
                return true;
            }
        }
        return false;
    }

    public boolean isIgnoringBatteryOptimizations() {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (pm == null) return false;
        return pm.isIgnoringBatteryOptimizations(context.getPackageName());
    }

    public String getSummaryLine() {
        int granted = 0;
        if (hasAudioPermission()) granted++;
        if (hasNotificationPermission()) granted++;
        if (hasCalendarReadPermission()) granted++;
        if (isNotificationListenerEnabled()) granted++;
        return granted + "/4 core permissions active";
    }
}
