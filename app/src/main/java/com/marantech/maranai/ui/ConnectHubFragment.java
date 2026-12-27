package com.marantech.maranai.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import com.marantech.maranai.data.Models.AppIntegration;
import com.marantech.maranai.integrations.IntegrationCatalog;
import com.marantech.maranai.integrations.IntegrationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Modular Connect Hub screen for all 25 apps across Social, Google,
 * Productivity, Entertainment, and India Services.
 */
public class ConnectHubFragment extends Fragment {

    private IntegrationAdapter adapter;
    private TextView tvSummary;
    private String selectedCategory = IntegrationCatalog.CAT_ALL;
    private String searchQuery = "";
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_connect_hub, container, false);
        tvSummary = v.findViewById(R.id.tvHubSummary);
        EditText etSearch = v.findViewById(R.id.etHubSearch);
        RecyclerView rv = v.findViewById(R.id.rvIntegrations);

        adapter = new IntegrationAdapter(this::showIntegrationDialog);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        setupCategoryChips(v.findViewById(R.id.chipGroupCategories));

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                searchQuery = s == null ? "" : s.toString().trim().toLowerCase();
                refreshList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshList();
    }

    private void setupCategoryChips(ChipGroup group) {
        String[] cats = {
                IntegrationCatalog.CAT_ALL,
                IntegrationCatalog.CAT_SOCIAL,
                IntegrationCatalog.CAT_GOOGLE,
                IntegrationCatalog.CAT_PRODUCTIVITY,
                IntegrationCatalog.CAT_ENTERTAINMENT,
                IntegrationCatalog.CAT_INDIA
        };
        for (String cat : cats) {
            Chip chip = new Chip(requireContext());
            chip.setText(cat);
            chip.setCheckable(true);
            chip.setChecked(IntegrationCatalog.CAT_ALL.equals(cat));
            chip.setChipBackgroundColorResource(R.color.bg_glass_soft);
            chip.setChipStrokeColorResource(R.color.stroke_glass);
            chip.setChipStrokeWidth(2f);
            chip.setTextColor(getResources().getColor(R.color.text_primary, null));
            chip.setOnCheckedChangeListener((btn, checked) -> {
                if (checked) {
                    selectedCategory = cat;
                    refreshList();
                }
            });
            group.addView(chip);
        }
    }

    private void refreshList() {
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        List<AppIntegration> all = app.getIntegrationManager().getAll();
        List<AppIntegration> filtered = new ArrayList<>();
        int connected = 0;
        int installed = 0;
        for (AppIntegration i : all) {
            if ("CONNECTED".equals(i.status)) connected++;
            if (i.installed) installed++;
            boolean catOk = IntegrationCatalog.CAT_ALL.equals(selectedCategory)
                    || i.category.equalsIgnoreCase(selectedCategory);
            boolean qOk = searchQuery.isEmpty()
                    || i.name.toLowerCase().contains(searchQuery)
                    || i.category.toLowerCase().contains(searchQuery)
                    || i.description.toLowerCase().contains(searchQuery);
            if (catOk && qOk) filtered.add(i);
        }
        tvSummary.setText(connected + " API • " + installed + " installed");
        adapter.submitList(filtered);
    }

    private void showIntegrationDialog(AppIntegration item) {
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        StringBuilder msg = new StringBuilder();
        msg.append("Category: ").append(item.category).append("\n");
        msg.append("Status: ").append(item.status.replace("_", " "));
        if (!item.accountLabel.isEmpty()) msg.append(" (").append(item.accountLabel).append(")");
        msg.append("\nCapabilities: ").append(item.capabilities).append("\n\n");
        msg.append(item.description);

        MaterialAlertDialogBuilder dlg = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(item.name)
                .setMessage(msg.toString())
                .setPositiveButton(item.installed ? "Launch App" : "Open Web", (d, w) -> {
                    String res = app.getIntegrationManager().launchOrOpenWeb(item);
                    Toast.makeText(requireContext(), res, Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Share", (d, w) -> {
                    String pkg = app.getDeviceControl().findInstalledPackage(item.packageNames);
                    app.getDeviceControl().shareText("MARAN AI", "Shared via MARAN AI", pkg);
                });

        if ("CONNECTED".equals(item.status)) {
            dlg.setNegativeButton("Disconnect", (d, w) -> {
                app.getIntegrationManager().disconnect(item);
                Toast.makeText(requireContext(), item.name + " disconnected & token cleared.",
                        Toast.LENGTH_SHORT).show();
                refreshList();
            });
        } else if ("TOKEN_API".equals(item.authMode)) {
            dlg.setNegativeButton("Connect API Token", (d, w) -> promptTokenDialog(item));
        } else if ("OAUTH2_GUIDE".equals(item.authMode)) {
            dlg.setNegativeButton("API Docs", (d, w) ->
                    app.getDeviceControl().openUrl(item.apiDocsUrl));
        } else {
            dlg.setNegativeButton("Close", null);
        }
        dlg.show();
    }

    private void promptTokenDialog(AppIntegration item) {
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        EditText input = new EditText(requireContext());
        input.setHint("Paste official API / Bot token");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setPadding(48, 32, 48, 32);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Verify " + item.name + " Token")
                .setMessage("Your token is verified live against the official API and stored encrypted in Android Keystore.")
                .setView(input)
                .setPositiveButton("Verify & Connect", (d, w) -> {
                    String token = input.getText().toString();
                    Toast.makeText(requireContext(), "Verifying with official API...", Toast.LENGTH_SHORT).show();
                    Executors.newSingleThreadExecutor().execute(() -> {
                        IntegrationManager.VerifyResult res =
                                app.getIntegrationManager().connectWithToken(item, token);
                        mainHandler.post(() -> {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), res.message, Toast.LENGTH_LONG).show();
                            refreshList();
                        });
                    });
                })
                .setNeutralButton("Docs", (d, w) -> app.getDeviceControl().openUrl(item.apiDocsUrl))
                .setNegativeButton("Cancel", null)
                .show();
    }
}
