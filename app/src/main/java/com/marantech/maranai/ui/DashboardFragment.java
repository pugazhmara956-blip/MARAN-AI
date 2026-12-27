package com.marantech.maranai.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.marantech.maranai.MaranApplication;
import com.marantech.maranai.R;
import com.marantech.maranai.data.MaranDatabase;
import com.marantech.maranai.data.Models;

import java.util.List;

/**
 * Animated AI dashboard showing neural orb, live counts, Gemini brain status,
 * quick commands, daily schedule preview, and active goals.
 */
public class DashboardFragment extends Fragment {

    private OrbVisualizerView orb;
    private TextView tvGreeting, tvAgentStatus, tvStatTasks, tvStatConnected, tvStatMemories;
    private TextView tvBrainTitle, tvBrainSub, tvBrainBadge;
    private LinearLayout containerSchedule, containerGoals;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_dashboard, container, false);
        orb = v.findViewById(R.id.dashboardOrb);
        tvGreeting = v.findViewById(R.id.tvGreeting);
        tvAgentStatus = v.findViewById(R.id.tvAgentStatus);
        tvStatTasks = v.findViewById(R.id.tvStatTasks);
        tvStatConnected = v.findViewById(R.id.tvStatConnected);
        tvStatMemories = v.findViewById(R.id.tvStatMemories);
        tvBrainTitle = v.findViewById(R.id.tvBrainTitle);
        tvBrainSub = v.findViewById(R.id.tvBrainSub);
        tvBrainBadge = v.findViewById(R.id.tvBrainBadge);
        containerSchedule = v.findViewById(R.id.containerTodaySchedule);
        containerGoals = v.findViewById(R.id.containerTodayGoals);

        View.OnClickListener openVoice = btn ->
                startActivity(new Intent(requireContext(), VoiceActivity.class));
        orb.setOnClickListener(openVoice);
        v.findViewById(R.id.btnQuickVoice).setOnClickListener(openVoice);

        v.findViewById(R.id.btnQuickChat).setOnClickListener(btn -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openChatWithPrompt(null, false);
            }
        });

        v.findViewById(R.id.cardBrainStatus).setOnClickListener(btn ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));

        v.findViewById(R.id.chipMorningBrief).setOnClickListener(btn -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openChatWithPrompt(
                        "Give me my morning briefing using my schedule, pending tasks, and active goals.", false);
            }
        });

        v.findViewById(R.id.chipWebResearch).setOnClickListener(btn -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openChatWithPrompt(
                        "Research today's top AI and Android developer news and summarize with citations.", true);
            }
        });

        v.findViewById(R.id.chipOpenZomato).setOnClickListener(btn -> launchHubApp("zomato"));
        v.findViewById(R.id.chipOpenUber).setOnClickListener(btn -> launchHubApp("uber"));
        v.findViewById(R.id.chipWifiSettings).setOnClickListener(btn -> {
            MaranApplication app = (MaranApplication) requireActivity().getApplication();
            app.getDeviceControl().openDeviceSetting("wifi");
        });

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    public void showStoppedState() {
        if (orb != null) orb.setState(OrbVisualizerView.State.STOPPED);
        if (tvAgentStatus != null) {
            tvAgentStatus.setText("Emergency Stop active • Ready when you resume");
        }
    }

    private void launchHubApp(String id) {
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        Models.AppIntegration item = app.getIntegrationManager().find(id);
        if (item != null) {
            String msg = app.getIntegrationManager().launchOrOpenWeb(item);
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
        }
    }

    private void refresh() {
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        MaranDatabase db = app.getDatabase();

        tvGreeting.setText("Welcome back, " + app.getKeyStore().getUserName());
        tvStatTasks.setText(String.valueOf(db.countActiveTasks()));
        tvStatConnected.setText(String.valueOf(db.countConnectedIntegrations()));
        tvStatMemories.setText(String.valueOf(db.getMemories(null).size()));

        if (app.getKeyStore().hasGeminiApiKey()) {
            tvBrainTitle.setText("Gemini AI Brain • " + app.getKeyStore().getModel());
            tvBrainSub.setText("Key stored in encrypted vault (" + app.getKeyStore().getMaskedGeminiKey() + ")");
            tvBrainBadge.setText("ACTIVE");
            tvBrainBadge.setTextColor(getResources().getColor(R.color.status_success, null));
            orb.setState(app.getAgentEngine().isRunning()
                    ? OrbVisualizerView.State.THINKING : OrbVisualizerView.State.IDLE);
            tvAgentStatus.setText("Online • Tap the orb for voice commands");
        } else {
            tvBrainTitle.setText("Gemini AI Brain");
            tvBrainSub.setText("Tap to add your Gemini API key securely");
            tvBrainBadge.setText("SETUP");
            tvBrainBadge.setTextColor(getResources().getColor(R.color.status_warning, null));
            orb.setState(OrbVisualizerView.State.IDLE);
            tvAgentStatus.setText("Setup API key in Settings to activate AI");
        }

        // Populate schedule preview
        containerSchedule.removeAllViews();
        List<Models.ScheduleItem> sched = db.getScheduleItems();
        if (sched.isEmpty()) {
            addMutedRow(containerSchedule, "No schedule items yet. Add one in Auto.");
        } else {
            for (int i = 0; i < Math.min(4, sched.size()); i++) {
                Models.ScheduleItem s = sched.get(i);
                TextView row = new TextView(requireContext());
                row.setText((s.completed ? "✓ " : "◦ ") + s.timeLabel + "  —  " + s.title);
                row.setTextColor(getResources().getColor(
                        s.completed ? R.color.text_muted : R.color.text_primary, null));
                row.setTextSize(13f);
                row.setPadding(0, 6, 0, 6);
                containerSchedule.addView(row);
            }
        }

        // Populate goals preview
        containerGoals.removeAllViews();
        List<Models.GoalItem> goals = db.getGoals();
        if (goals.isEmpty()) {
            addMutedRow(containerGoals, "No active goals yet.");
        } else {
            for (int i = 0; i < Math.min(3, goals.size()); i++) {
                Models.GoalItem g = goals.get(i);
                TextView title = new TextView(requireContext());
                title.setText(g.title + " (" + g.progress + "/" + g.target + " " + g.unit + ")");
                title.setTextColor(getResources().getColor(R.color.text_primary, null));
                title.setTextSize(12f);
                title.setPadding(0, 6, 0, 4);
                containerGoals.addView(title);

                ProgressBar pb = new ProgressBar(requireContext(), null,
                        android.R.attr.progressBarStyleHorizontal);
                pb.setMax(100);
                pb.setProgress(g.getPercent());
                containerGoals.addView(pb, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 14));
            }
        }
    }

    private void addMutedRow(LinearLayout parent, String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextColor(getResources().getColor(R.color.text_muted, null));
        tv.setTextSize(12f);
        parent.addView(tv);
    }
}
