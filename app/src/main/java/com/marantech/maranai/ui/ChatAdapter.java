package com.marantech.maranai.ui;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.marantech.maranai.R;
import com.marantech.maranai.data.Models.ChatMessage;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter displaying user and MARAN AI chat bubbles with tool traces & citations.
 */
public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.Holder> {

    private final List<ChatMessage> items = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm", Locale.getDefault());

    public void submitList(List<ChatMessage> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_message, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        ChatMessage m = items.get(position);
        boolean isUser = "user".equals(m.role);

        h.root.setGravity(isUser ? Gravity.END : Gravity.START);
        h.bubble.setBackgroundResource(isUser ? R.drawable.bg_bubble_user : R.drawable.bg_bubble_ai);
        h.tvRole.setText(isUser ? "YOU" : ("MARAN AI • " + (m.specialist == null ? "GENERAL" : m.specialist.toUpperCase(Locale.US))));
        h.tvContent.setText(m.content);
        h.tvTime.setText(fmt.format(new Date(m.timestamp)));

        if (!isUser && m.toolTrace != null && !m.toolTrace.trim().isEmpty()) {
            h.tvToolTrace.setVisibility(View.VISIBLE);
            h.tvToolTrace.setText(m.toolTrace);
        } else {
            h.tvToolTrace.setVisibility(View.GONE);
        }

        if (!isUser && m.citations != null && !m.citations.trim().isEmpty()) {
            h.tvCitations.setVisibility(View.VISIBLE);
            h.tvCitations.setText("Sources:\n" + m.citations);
        } else {
            h.tvCitations.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final LinearLayout root;
        final LinearLayout bubble;
        final TextView tvRole, tvToolTrace, tvContent, tvCitations, tvTime;

        Holder(@NonNull View v) {
            super(v);
            root = v.findViewById(R.id.rootChatRow);
            bubble = v.findViewById(R.id.bubbleContainer);
            tvRole = v.findViewById(R.id.tvMsgRole);
            tvToolTrace = v.findViewById(R.id.tvMsgToolTrace);
            tvContent = v.findViewById(R.id.tvMsgContent);
            tvCitations = v.findViewById(R.id.tvMsgCitations);
            tvTime = v.findViewById(R.id.tvMsgTime);
        }
    }
}
