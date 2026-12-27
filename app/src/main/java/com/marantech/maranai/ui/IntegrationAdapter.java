package com.marantech.maranai.ui;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.marantech.maranai.R;
import com.marantech.maranai.data.Models.AppIntegration;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter rendering Connect Hub integrations with honest status badges.
 */
public class IntegrationAdapter extends RecyclerView.Adapter<IntegrationAdapter.Holder> {

    public interface OnIntegrationClick {
        void onClick(AppIntegration item);
    }

    private final List<AppIntegration> items = new ArrayList<>();
    private final OnIntegrationClick listener;

    public IntegrationAdapter(OnIntegrationClick listener) {
        this.listener = listener;
    }

    public void submitList(List<AppIntegration> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_integration, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        AppIntegration i = items.get(position);
        h.tvInitial.setText(i.name.substring(0, 1).toUpperCase());
        try {
            h.tvInitial.setTextColor(Color.parseColor(i.accentHex));
        } catch (Exception ignored) {
            h.tvInitial.setTextColor(Color.WHITE);
        }

        h.tvName.setText(i.name);
        String authLabel = "TOKEN_API".equals(i.authMode) ? "API TOKEN"
                : ("OAUTH2_GUIDE".equals(i.authMode) ? "OAUTH GUIDE" : "LAUNCH & SHARE");
        h.tvMeta.setText(i.category + " • " + authLabel);

        if (i.accountLabel != null && !i.accountLabel.isEmpty()) {
            h.tvAccount.setVisibility(View.VISIBLE);
            h.tvAccount.setText(i.accountLabel);
        } else {
            h.tvAccount.setVisibility(View.GONE);
        }

        h.tvStatus.setText(i.status.replace("_", " "));
        switch (i.status) {
            case "CONNECTED":
                h.tvStatus.setTextColor(Color.parseColor("#10B981"));
                break;
            case "TOKEN_INVALID":
                h.tvStatus.setTextColor(Color.parseColor("#EF4444"));
                break;
            case "INSTALLED":
                h.tvStatus.setTextColor(Color.parseColor("#22D3EE"));
                break;
            default:
                h.tvStatus.setTextColor(Color.parseColor("#94A3B8"));
                break;
        }

        h.itemView.setOnClickListener(v -> listener.onClick(i));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView tvInitial, tvName, tvMeta, tvAccount, tvStatus;

        Holder(@NonNull View v) {
            super(v);
            tvInitial = v.findViewById(R.id.tvIntInitial);
            tvName = v.findViewById(R.id.tvIntName);
            tvMeta = v.findViewById(R.id.tvIntMeta);
            tvAccount = v.findViewById(R.id.tvIntAccount);
            tvStatus = v.findViewById(R.id.tvIntStatus);
        }
    }
}
