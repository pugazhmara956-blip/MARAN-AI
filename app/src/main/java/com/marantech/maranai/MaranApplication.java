package com.marantech.maranai;

import android.app.Application;

import com.marantech.maranai.ai.AgentEngine;
import com.marantech.maranai.ai.GeminiClient;
import com.marantech.maranai.androidcontrol.DeviceControlManager;
import com.marantech.maranai.automation.BackgroundScheduler;
import com.marantech.maranai.automation.ReminderWorker;
import com.marantech.maranai.automation.TaskPlanner;
import com.marantech.maranai.automation.ToolRegistry;
import com.marantech.maranai.data.MaranDatabase;
import com.marantech.maranai.integrations.IntegrationManager;
import com.marantech.maranai.security.PermissionManager;
import com.marantech.maranai.security.SecureKeyStore;

/**
 * Application entry point owning singletons for MARAN AI's core engines.
 */
public class MaranApplication extends Application {

    private SecureKeyStore keyStore;
    private MaranDatabase database;
    private PermissionManager permissionManager;
    private DeviceControlManager deviceControl;
    private IntegrationManager integrationManager;
    private BackgroundScheduler scheduler;
    private TaskPlanner taskPlanner;
    private GeminiClient geminiClient;
    private ToolRegistry toolRegistry;
    private AgentEngine agentEngine;

    @Override
    public void onCreate() {
        super.onCreate();
        ReminderWorker.ensureChannel(this);

        keyStore = new SecureKeyStore(this);
        database = new MaranDatabase(this);
        permissionManager = new PermissionManager(this);
        deviceControl = new DeviceControlManager(this);
        integrationManager = new IntegrationManager(database, keyStore, deviceControl);
        scheduler = new BackgroundScheduler(this);
        taskPlanner = new TaskPlanner(database);
        geminiClient = new GeminiClient();
        toolRegistry = new ToolRegistry(
                database, keyStore, deviceControl, integrationManager,
                scheduler, taskPlanner, permissionManager, geminiClient);
        agentEngine = new AgentEngine(database, keyStore, geminiClient, toolRegistry);
    }

    public SecureKeyStore getKeyStore() { return keyStore; }
    public MaranDatabase getDatabase() { return database; }
    public PermissionManager getPermissionManager() { return permissionManager; }
    public DeviceControlManager getDeviceControl() { return deviceControl; }
    public IntegrationManager getIntegrationManager() { return integrationManager; }
    public BackgroundScheduler getScheduler() { return scheduler; }
    public TaskPlanner getTaskPlanner() { return taskPlanner; }
    public GeminiClient getGeminiClient() { return geminiClient; }
    public ToolRegistry getToolRegistry() { return toolRegistry; }
    public AgentEngine getAgentEngine() { return agentEngine; }

    public void emergencyStopAll() {
        agentEngine.triggerEmergencyStop();
        scheduler.cancelAllScheduled();
    }
}
