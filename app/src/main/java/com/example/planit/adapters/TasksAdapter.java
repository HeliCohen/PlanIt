package com.example.planit.adapters;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.R;
import com.example.planit.Task;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TasksAdapter extends RecyclerView.Adapter<TasksAdapter.TaskVH> {

    public interface OnToggleListener { void onToggle(Task t, boolean isDone, int pos); }
    public interface OnDeleteListener { void onDelete(Task t, int pos); }
    public interface OnEditListener   { void onEdit(Task t, int pos); }
    public interface OnAssignListener { void onAssign(Task t, int pos); }
    public interface OnWhatsappListener { void onWhatsapp(Task t, int pos); }

    private final List<Task> tasks = new ArrayList<>();
    private final OnToggleListener toggleListener;
    private final OnDeleteListener deleteListener;
    private final OnEditListener   editListener;
    private final OnAssignListener assignListener;
    private final OnWhatsappListener whatsappListener;

    private final SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    public TasksAdapter(List<Task> initial,
                        OnToggleListener toggleListener,
                        OnDeleteListener deleteListener,
                        OnEditListener editListener,
                        OnAssignListener assignListener,
                        OnWhatsappListener whatsappListener) {
        if (initial != null) tasks.addAll(initial);
        this.toggleListener = toggleListener;
        this.deleteListener = deleteListener;
        this.editListener   = editListener;
        this.assignListener = assignListener;
        this.whatsappListener = whatsappListener;
    }

    @NonNull @Override
    public TaskVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new TaskVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskVH h, int position) {
        Task t = tasks.get(position);

        h.tvTitle.setText(t.title == null ? "" : t.title);
        String dueText = t.deadlineUtcMillis > 0
                ? "דד ליין: " + fmt.format(new Date(t.deadlineUtcMillis))
                : "ללא דד ליין";
        h.tvDue.setText(dueText);

        String assigneeTxt = (t.assignee == null || t.assignee.isEmpty())
                ? "אחריות: לא הוגדר"
                : "אחריות: " + t.assignee;
        h.tvAssignee.setText(assigneeTxt);

        boolean overdue = t.deadlineUtcMillis > 0
                && atMidnight(t.deadlineUtcMillis) < atMidnight(System.currentTimeMillis())
                && !t.done;
        int color = ContextCompat.getColor(h.itemView.getContext(),
                overdue ? android.R.color.holo_red_dark : android.R.color.darker_gray);
        h.tvDue.setTextColor(color);

        h.cbDone.setOnCheckedChangeListener(null);
        h.cbDone.setChecked(t.done);
        h.cbDone.setOnCheckedChangeListener((b, checked) -> {
            int pos = h.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && toggleListener != null) {
                toggleListener.onToggle(t, checked, pos);
            }
        });

        h.tvTitle.setPaintFlags(t.done
                ? h.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                : h.tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));

        h.btnDelete.setOnClickListener(v -> {
            int pos = h.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && deleteListener != null) {
                deleteListener.onDelete(t, pos);
            }
        });

        h.itemView.setOnClickListener(v -> {
            int pos = h.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && editListener != null) {
                editListener.onEdit(t, pos);
            }
        });

        h.btnAssign.setOnClickListener(v -> {
            int pos = h.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && assignListener != null) {
                assignListener.onAssign(t, pos);
            }
        });

        h.btnWhatsapp.setOnClickListener(v -> {
            int pos = h.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && whatsappListener != null) {
                whatsappListener.onWhatsapp(t, pos);
            }
        });
    }

    @Override public int getItemCount() { return tasks.size(); }

    public void updateAll(List<Task> list) {
        tasks.clear();
        if (list != null) tasks.addAll(list);
        notifyDataSetChanged();
    }

    private static long atMidnight(long ms) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ms);
        c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static class TaskVH extends RecyclerView.ViewHolder {
        CheckBox cbDone;
        TextView tvTitle, tvDue, tvAssignee;
        ImageButton btnDelete, btnWhatsapp;
        View btnAssign;

        TaskVH(@NonNull View itemView) {
            super(itemView);
            cbDone = itemView.findViewById(R.id.cbDone);
            tvTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvDue = itemView.findViewById(R.id.tvTaskDue);
            tvAssignee = itemView.findViewById(R.id.tvAssignee);
            btnDelete = itemView.findViewById(R.id.btnDeleteTask);
            btnWhatsapp = itemView.findViewById(R.id.btnWhatsapp);
            btnAssign = itemView.findViewById(R.id.btnAssign);
        }
    }
}
