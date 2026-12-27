package com.marantech.maranai.security;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Safety gate ensuring high-risk actions (sending messages, purchases, deleting files/data,
 * or changing account settings) always require explicit user confirmation before execution.
 */
public class ConfirmationGate {

    public enum RiskLevel {
        SAFE,
        CONFIRM_REQUIRED
    }

    public static class PendingAction {
        public final String id;
        public final String toolName;
        public final String summary;
        public final String argsJson;
        public final String callId;
        public final long createdAt;

        public PendingAction(String id, String toolName, String summary,
                             String argsJson, String callId) {
            this.id = id;
            this.toolName = toolName;
            this.summary = summary;
            this.argsJson = argsJson;
            this.callId = callId;
            this.createdAt = System.currentTimeMillis();
        }
    }

    private static final Set<String> ALWAYS_CONFIRM_TOOLS;

    static {
        Set<String> set = new HashSet<>();
        set.add("send_external_message");
        set.add("prepare_order_or_booking");
        set.add("delete_memory");
        set.add("delete_task");
        set.add("disconnect_integration");
        set.add("change_account_setting");
        set.add("share_content");
        ALWAYS_CONFIRM_TOOLS = Collections.unmodifiableSet(set);
    }

    public static RiskLevel classify(String toolName, boolean strictMode) {
        if (toolName == null) return RiskLevel.CONFIRM_REQUIRED;
        if (ALWAYS_CONFIRM_TOOLS.contains(toolName)) {
            return RiskLevel.CONFIRM_REQUIRED;
        }
        if (strictMode && ("open_device_setting".equals(toolName))) {
            return RiskLevel.CONFIRM_REQUIRED;
        }
        return RiskLevel.SAFE;
    }

    public static boolean requiresConfirmation(String toolName, boolean strictMode) {
        return classify(toolName, strictMode) == RiskLevel.CONFIRM_REQUIRED;
    }

    public static String describeRiskReason(String toolName) {
        if (toolName == null) return "Sensitive action requires your approval.";
        switch (toolName) {
            case "send_external_message":
                return "Sending an external message requires your explicit confirmation.";
            case "share_content":
                return "Sharing content to another app requires your approval.";
            case "prepare_order_or_booking":
                return "Orders, rides, and bookings involve purchases or external accounts.";
            case "delete_memory":
            case "delete_task":
                return "Deleting saved personal data cannot be undone.";
            case "disconnect_integration":
                return "Disconnecting removes stored credentials for that integration.";
            case "change_account_setting":
                return "Changing account or security settings requires explicit approval.";
            case "open_device_setting":
                return "Opening system settings (strict confirmation enabled).";
            default:
                return "Please confirm this action before MARAN AI proceeds.";
        }
    }
}
