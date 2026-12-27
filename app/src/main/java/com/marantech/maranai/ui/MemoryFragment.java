package com.marantech.maranai.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.marantech.maranai.MaranApplication;
import com.marantech.maranai.R;
import com.marantech.maranai.data.Models;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent personal memory manager allowing users to search, add, edit, and delete memories.
 */
public class MemoryFragment extends Fragment {

    private RecyclerView rv;
    private String query = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_memory, container, false);
        rv = v.findViewById(R.id.rvMemories);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));

        EditText etSearch = v.findViewById(R.id.etMemorySearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                query = s == null ? "" : s.toString().trim();
                render();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        v.findViewById(R.id.btnMemoryAdd).setOnClickListener(b -> showMemoryDialog(null));
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        List<Models.MemoryEntry> list = app.getDatabase().getMemories(query);
        List<AutomationFragment.CardData> cards = new ArrayList<>();
        for (Models.MemoryEntry m : list) {
            cards.add(new AutomationFragment.CardData(
                    m.key, m.category.toUpperCase(), m.value,
                    false, 0, "Edit", "Delete",
                    () -> showMemoryDialog(m),
                    () -> {
                        app.getDatabase().deleteMemoryById(m.id);
                        app.getDatabase().log("INFO", "Memory", "Deleted", "OK", m.key);
                        render();
                    }));
        }
        if (cards.isEmpty()) {
            cards.add(new AutomationFragment.CardData("No saved memories", "MEMORY",
                    "Tap + Remember or tell MARAN AI in Chat what you'd like it to remember.",
                    false, 0, null, null, null, null));
        }
        rv.setAdapter(new AutomationFragment.CardAdapter(cards));
    }

    private void showMemoryDialog(@Nullable Models.MemoryEntry existing) {
        MaranApplication app = (MaranApplication) requireActivity().getApplication();
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 8);

        EditText etCat = new EditText(requireContext());
        etCat.setHint("Category (Preference, Profile, Work, Routine, Note)");
        EditText etKey = new EditText(requireContext());
        etKey.setHint("Key (e.g., favorite_food)");
        EditText etVal = new EditText(requireContext());
        etVal.setHint("Value");
        if (existing != null) {
            etCat.setText(existing.category);
            etKey.setText(existing.key);
            etVal.setText(existing.value);
        }
        box.addView(etCat);
        box.addView(etKey);
        box.addView(etVal);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? "Add Personal Memory" : "Edit Memory")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String k = etKey.getText().toString().trim();
                    String val = etVal.getText().toString().trim();
                    String cat = etCat.getText().toString().trim();
                    if (!k.isEmpty() && !val.isEmpty()) {
                        app.getDatabase().upsertMemory(cat.isEmpty() ? "Note" : cat, k, val);
                        render();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
