package com.marantech.maranai.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.marantech.maranai.MaranApplication;
import com.marantech.maranai.R;

/**
 * Main single-activity shell hosting MARAN AI's 5 core screens,
 * header quick actions (Voice, Settings), and global Emergency Stop.
 */
public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    private String pendingSharedPrompt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottomNav);
        findViewById(R.id.btnHeaderVoice).setOnClickListener(
                v -> startActivity(new Intent(this, VoiceActivity.class)));
        findViewById(R.id.btnHeaderSettings).setOnClickListener(
                v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.btnEmergencyStop).setOnClickListener(v -> {
            MaranApplication app = (MaranApplication) getApplication();
            app.emergencyStopAll();
            Toast.makeText(this, "Emergency Stop activated. Active tasks & reminders halted.",
                    Toast.LENGTH_SHORT).show();
            Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
            if (current instanceof DashboardFragment) {
                ((DashboardFragment) current).showStoppedState();
            }
        });

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                switchFragment(new DashboardFragment());
            } else if (id == R.id.nav_chat) {
                switchFragment(ChatFragment.newInstance(pendingSharedPrompt, false));
                pendingSharedPrompt = null;
            } else if (id == R.id.nav_hub) {
                switchFragment(new ConnectHubFragment());
            } else if (id == R.id.nav_auto) {
                switchFragment(new AutomationFragment());
            } else if (id == R.id.nav_memory) {
                switchFragment(new MemoryFragment());
            }
            return true;
        });

        handleShareIntent(getIntent());
        if (savedInstanceState == null) {
            if (pendingSharedPrompt != null) {
                bottomNav.setSelectedItemId(R.id.nav_chat);
            } else {
                bottomNav.setSelectedItemId(R.id.nav_home);
            }
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleShareIntent(intent);
        if (pendingSharedPrompt != null) {
            openChatWithPrompt(pendingSharedPrompt, false);
            pendingSharedPrompt = null;
        }
    }

    private void handleShareIntent(Intent intent) {
        if (intent != null && Intent.ACTION_SEND.equals(intent.getAction())
                && "text/plain".equals(intent.getType())) {
            String shared = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (shared != null && !shared.trim().isEmpty()) {
                pendingSharedPrompt = "Summarize and suggest next actions for this shared text:\n\n" + shared;
            }
        }
    }

    public void openChatWithPrompt(String prompt, boolean webSearch) {
        pendingSharedPrompt = null;
        switchFragment(ChatFragment.newInstance(prompt, webSearch));
        if (bottomNav != null && bottomNav.getSelectedItemId() != R.id.nav_chat) {
            bottomNav.getMenu().findItem(R.id.nav_chat).setChecked(true);
        }
    }

    public void switchFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
