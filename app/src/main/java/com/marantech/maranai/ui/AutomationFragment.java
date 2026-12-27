package com.marantech.maranai.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.marantech.maranai.MaranApplication;
import com.marantech.maranai.R;
import com.marantech.maranai.data.MaranDatabase;
import com.marantech.maranai.data.Models;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Automation Center hosting Tasks, Daily Schedule, Goals, Custom Commands,
 * Reminders, and Execution Logs in one unified glassmorphism screen.
 */
public class AutomationFragment extends Fragment {

    private static final String[] TABS = {"Tasks", "Schedule", "Goals", "Commands", "Logs"};
    private String activeTab = "Tasks";
    private RecyclerView rv;
    private TextView btnAdd;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_automation, container, false);
        rv = v.findViewById(R.id.rvAutomation);
        btnAdd = v.findViewById(R.id.btnAutoAdd);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));

        ChipGroup cg = v.findViewById(R.id.chipGroupAutoTabs);
        for (String tab : TABS) {
            Chip chip = new Chip(requireContext());
            chip.setText(tab);
            chip.setCheckable(true);
            chip.setChecked("Tasks".equals(tab));
            chip.setChipBackgroundColorResource(R.color.bg_glass_soft);
            chip.setChipStrokeColorResource(R.color.stroke_glass);
            chip.setChipStrokeWidth(2f);
            chip.setTextColor(getResources().getColor(R.color.text_primary, null));
            chip.setOnCheckedChangeListener((b, checked) -> {
                if (checked) {
                    activeTab = tab;
                    updateAddButtonLabel();
                    render();
                }
            });
            cg.addView(chip);
        }

        btnAdd.setOnClickListener(b -> onAddClicked());
        updateAddButtonLabel();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        render();
    }

    private void updateAddButtonLabel() {
        if ("Logs".equals(activeTab)) btnAdd.setText("Clear Logs");
        else if ("Tasks".equals(activeTab)) btnAdd.setText("+ Task / Remind");
        else btnAdd.setText("+ Add");
    }

    private void onAddClicked() {
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        switch (activeTab) {
            case "Tasks":
                showAddTaskOrReminderDialog(app);
                break;
            case "Schedule":
                showAddScheduleDialog(app);
                break;
            case "Goals":
                showAddGoalDialog(app);
                break;
            case "Commands":
                showAddCommandDialog(app);
                break;
            case "Logs":
                app.getDatabase().clearLogs();
                render();
                break;
        }
    }

    private void render() {
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        MaranDatabase db = app.getDatabase();
        List<CardData> cards = new ArrayList<>();

        switch (activeTab) {
            case "Tasks":
                for (Models.AgentTask t : db.getTasks()) {
                    String body = t.description;
                    if (t.stepsJson != null && !t.stepsJson.isEmpty()) {
                        body = (body.isEmpty() ? "" : body + "\n") + String.join("\n", t.getStepLines());
                    }
                    if (t.errorLog != null && !t.errorLog.isEmpty()) {
                        body += "\nError: " + t.errorLog;
                    }
                    boolean done = "Done".equals(t.status);
                    cards.add(new CardData(t.title, t.status + " • " + t.priority, body.trim(),
                            true, t.progress,
                            done ? null : "Complete", "Delete",
                            () -> {
                                db.updateTaskStatus(t.id, "Done", 100, "");
                                db.log("INFO", "Tasks", "Complete", "OK", t.title);
                                render();
                            },
                            () -> {
                                db.deleteTask(t.id);
                                render();
                            }));
                }
                break;
            case "Schedule":
                for (Models.ScheduleItem s : db.getScheduleItems()) {
                    cards.add(new CardData((s.completed ? "✓ " : "") + s.title, s.timeLabel, s.notes,
                            false, 0, s.completed ? "Undo" : "Done", "Delete",
                            () -> { db.toggleScheduleItem(s.id, !s.completed); render(); },
                            () -> { db.deleteScheduleItem(s.id); render(); }));
                }
                break;
            case "Goals":
                for (Models.GoalItem g : db.getGoals()) {
                    cards.add(new CardData(g.title, g.progress + "/" + g.target + " " + g.unit,
                            g.category + " • " + g.getPercent() + "% complete",
                            true, g.getPercent(), "+1", "Delete",
                            () -> {
                                db.updateGoalProgress(g.id, Math.min(g.target, g.progress + 1));
                                render();
                            },
                            () -> { db.deleteGoal(g.id); render(); }));
                }
                break;
            case "Commands":
                for (Models.CustomCommand c : db.getCustomCommands()) {
                    cards.add(new CardData(c.phrase, "RUN", c.description + "\n\"" + c.prompt + "\"",
                            false, 0, "Run Now", "Delete",
                            () -> {
                                if (getActivity() instanceof MainActivity) {
                                    ((MainActivity) getActivity()).openChatWithPrompt(c.prompt, false);
                                }
                            },
                            () -> { db.deleteCustomCommand(c.id); render(); }));
                }
                break;
            case "Logs":
                SimpleDateFormat fmt = new SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault());
                for (Models.LogEntry l : db.getLogs(80)) {
                    cards.add(new CardData("[" + l.level + "] " + l.module + " • " + l.action,
                            l.status,
                            fmt.format(new Date(l.timestamp)) + (l.details.isEmpty() ? "" : "\n" + l.details),
                            false, 0, null, null, null, null));
                }
                break;
        }

        if (cards.isEmpty()) {
            cards.add(new CardData("No " + activeTab.toLowerCase() + " yet", "EMPTY",
                    "Tap the button above or ask MARAN AI in Chat to create one automatically.",
                    false, 0, null, null, null, null));
        }
        rv.setAdapter(new CardAdapter(cards));
    }

    private void showAddTaskOrReminderDialog(MaranApplication app) {
        LinearLayout box = makeForm();
        EditText etTitle = addField(box, "Task / Reminder Title");
        EditText etDesc = addField(box, "Details / Message");
        EditText etDelay = addField(box, "Reminder delay in minutes (0 = task only)");

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("New Task or Background Reminder")
                .setView(box)
                .setPositiveButton("Create", (d, w) -> {
                    String title = etTitle.getText().toString().trim();
                    String desc = etDesc.getText().toString().trim();
                    if (title.isEmpty()) return;
                    int mins = 0;
                    try { mins = Integer.parseInt(etDelay.getText().toString().trim()); } catch (Exception ignored) {}
                    if (mins > 0) {
                        long id = app.getDatabase().addTask(title, desc, "Pending", "High",
                                "In " + mins + " min", "1. WorkManager reminder queued", 20);
                        app.getScheduler().scheduleReminder(title, desc.isEmpty() ? title : desc, mins, id);
                        app.getDatabase().log("INFO", "Scheduler", "Reminder Created", "OK", title + " in " + mins + "m");
                        Toast.makeText(requireContext(), "Reminder scheduled in " + mins + " min.", Toast.LENGTH_SHORT).show();
                    } else {
                        app.getDatabase().addTask(title, desc, "Pending", "Medium", "Today", "", 0);
                    }
                    render();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddScheduleDialog(MaranApplication app) {
        LinearLayout box = makeForm();
        EditText etTitle = addField(box, "Event Title");
        EditText etTime = addField(box, "Time (e.g., 06:30 PM)");
        EditText etNotes = addField(box, "Notes");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Schedule Item")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String t = etTitle.getText().toString().trim();
                    String tm = etTime.getText().toString().trim();
                    if (!t.isEmpty()) {
                        app.getDatabase().addScheduleItem(t, tm.isEmpty() ? "Today" : tm,
                                etNotes.getText().toString().trim());
                        render();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddGoalDialog(MaranApplication app) {
        LinearLayout box = makeForm();
        EditText etTitle = addField(box, "Goal Title");
        EditText etTarget = addField(box, "Numeric Target (e.g., 10)");
        EditText etUnit = addField(box, "Unit (e.g., pages, km, tasks)");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Personal Goal")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String t = etTitle.getText().toString().trim();
                    int target = 5;
                    try { target = Math.max(1, Integer.parseInt(etTarget.getText().toString().trim())); } catch (Exception ignored) {}
                    if (!t.isEmpty()) {
                        app.getDatabase().addGoal(t, "Personal", target, etUnit.getText().toString().trim());
                        render();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddCommandDialog(MaranApplication app) {
        LinearLayout box = makeForm();
        EditText etPhrase = addField(box, "Trigger Phrase (e.g., Study Mode)");
        EditText etDesc = addField(box, "Short Description");
        EditText etPrompt = addField(box, "AI Prompt to Run");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Custom Command")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String ph = etPhrase.getText().toString().trim();
                    String pr = etPrompt.getText().toString().trim();
                    if (!ph.isEmpty() && !pr.isEmpty()) {
                        app.getDatabase().addCustomCommand(ph, etDesc.getText().toString().trim(), pr);
                        render();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private LinearLayout makeForm() {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 8);
        return box;
    }

    private EditText addField(LinearLayout parent, String hint) {
        EditText et = new EditText(requireContext());
        et.setHint(hint);
        parent.addView(et);
        return et;
    }

    static class CardData {
        final String title, badge, body, primaryLabel, secondaryLabel;
        final boolean showProgress;
        final int progress;
        final Runnable onPrimary, onSecondary;

        CardData(String title, String badge, String body, boolean showProgress, int progress,
                 String primaryLabel, String secondaryLabel, Runnable onPrimary, Runnable onSecondary) {
            this.title = title;
            this.badge = badge;
            this.body = body;
            this.showProgress = showProgress;
            this.progress = progress;
            this.primaryLabel = primaryLabel;
            this.secondaryLabel = secondaryLabel;
            this.onPrimary = onPrimary;
            this.onSecondary = onSecondary;
        }
    }

    static class CardAdapter extends RecyclerView.Adapter<CardAdapter.Holder> {
        private final List<CardData> items;
        CardAdapter(List<CardData> items) { this.items = items; }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_generic_card, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            CardData d = items.get(position);
            h.tvTitle.setText(d.title);
            h.tvBadge.setText(d.badge);
            h.tvBody.setText(d.body);
            h.pb.setVisibility(d.showProgress ? View.VISIBLE : View.GONE);
            h.pb.setProgress(d.progress);

            boolean anyAction = d.primaryLabel != null || d.secondaryLabel != null;
            h.actions.setVisibility(anyAction ? View.VISIBLE : View.GONE);
            if (d.primaryLabel != null) {
                h.btnPrimary.setVisibility(View.VISIBLE);
                h.btnPrimary.setText(d.primaryLabel);
                h.btnPrimary.setOnClickListener(v -> { if (d.onPrimary != null) d.onPrimary.run(); });
            } else {
                h.btnPrimary.setVisibility(View.GONE);
            }
            if (d.secondaryLabel != null) {
                h.btnSecondary.setVisibility(View.VISIBLE);
                h.btnSecondary.setText(d.secondaryLabel);
                h.btnSecondary.setOnClickListener(v -> { if (d.onSecondary != null) d.onSecondary.run(); });
            } else {
                h.btnSecondary.setVisibility(View.GONE);
            }
        }

        @Override public int getItemCount() { return items.size(); }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView tvTitle, tvBadge, tvBody, btnPrimary, btnSecondary;
            final ProgressBar pb;
            final View actions;
            Holder(@NonNull View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tvCardTitle);
                tvBadge = v.findViewById(R.id.tvCardBadge);
                tvBody = v.findViewById(R.id.tvCardBody);
                pb = v.findViewById(R.id.pbCardProgress);
                actions = v.findViewById(R.id.layoutCardActions);
                btnPrimary = v.findViewById(R.id.btnCardPrimary);
                btnSecondary = v.findViewById(R.id.btnCardSecondary);
            }
        }
    }
}
