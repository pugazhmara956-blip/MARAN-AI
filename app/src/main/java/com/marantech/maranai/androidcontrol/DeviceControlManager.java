package com.marantech.maranai.androidcontrol;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

import java.util.Locale;

/**
 * Safe, permitted Android control helpers.
 * Uses only official Android Intents, Settings shortcuts, and PackageManager queries.
 */
public class DeviceControlManager {

    private final Context context;

    public DeviceControlManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public boolean isPackageInstalled(String packageName) {
        if (packageName == null || packageName.trim().isEmpty()) return false;
        try {
            context.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public String findInstalledPackage(String[] candidates) {
        if (candidates == null) return null;
        for (String pkg : candidates) {
            if (isPackageInstalled(pkg)) return pkg;
        }
        return null;
    }

    public boolean launchApp(String packageName) {
        if (packageName == null || packageName.trim().isEmpty()) return false;
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(packageName);
        if (intent == null) return false;
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean openUrl(String url) {
        if (url == null || url.trim().isEmpty()) return false;
        String safeUrl = url.trim();
        if (!safeUrl.startsWith("https://") && !safeUrl.startsWith("http://")) {
            safeUrl = "https://" + safeUrl;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean shareText(String title, String text, String targetPackage) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, title == null ? "MARAN AI" : title);
        send.putExtra(Intent.EXTRA_TEXT, text == null ? "" : text);
        if (targetPackage != null && isPackageInstalled(targetPackage)) {
            send.setPackage(targetPackage);
        }
        Intent chooser = targetPackage != null && isPackageInstalled(targetPackage)
                ? send
                : Intent.createChooser(send, title == null ? "Share via" : title);
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(chooser);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean openDeviceSetting(String settingKey) {
        String key = settingKey == null ? "" : settingKey.trim().toLowerCase(Locale.US);
        String action;
        switch (key) {
            case "wifi":
            case "wi-fi":
                action = Settings.ACTION_WIFI_SETTINGS;
                break;
            case "bluetooth":
                action = Settings.ACTION_BLUETOOTH_SETTINGS;
                break;
            case "sound":
            case "volume":
                action = Settings.ACTION_SOUND_SETTINGS;
                break;
            case "display":
            case "brightness":
                action = Settings.ACTION_DISPLAY_SETTINGS;
                break;
            case "battery":
                action = Settings.ACTION_BATTERY_SAVER_SETTINGS;
                break;
            case "notifications":
                action = Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS;
                break;
            case "date":
            case "time":
                action = Settings.ACTION_DATE_SETTINGS;
                break;
            case "apps":
                action = Settings.ACTION_APPLICATION_SETTINGS;
                break;
            case "location":
                action = Settings.ACTION_LOCATION_SOURCE_SETTINGS;
                break;
            default:
                action = Settings.ACTION_SETTINGS;
                break;
        }
        Intent intent = new Intent(action);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void openAppPermissionSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", context.getPackageName(), null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (Exception ignored) {}
    }

    public void openNotificationListenerSettings() {
        Intent intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (Exception ignored) {}
    }
}
