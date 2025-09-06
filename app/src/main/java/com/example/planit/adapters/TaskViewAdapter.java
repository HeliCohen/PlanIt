package com.example.planit.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.R;
import com.example.planit.Task;
import com.example.planit.TasksRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TaskViewAdapter extends RecyclerView.Adapter<TaskViewAdapter.TaskVH> {

    private final Context context;
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
    private List<Task> data = new ArrayList<>();

    public TaskViewAdapter(Context ctx) {
        this.context = ctx;
    }

    public void submit(List<Task> tasks) {
        this.data = tasks != null ? tasks : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.task_item_view, parent, false); // חשוב: זה הקובץ עם tvTaskTitle ו tvTaskDeadline
        return new TaskVH(row);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskVH h, int position) {
        Task t = data.get(position);
        h.tvTitle.setText(t.title);
        h.tvDeadline.setText("דד ליין: " + fmt.format(new Date(t.deadlineUtcMillis)));

        h.cb.setOnCheckedChangeListener(null);
        h.cb.setChecked(t.done);
        h.cb.setOnCheckedChangeListener((buttonView, isChecked) ->
                TasksRepository.toggleDone(context, t.id, isChecked)
        );
    }

    @Override
    public int getItemCount() {
        return data == null ? 0 : data.size();
    }

    static class TaskVH extends RecyclerView.ViewHolder {
        CheckBox cb;
        TextView tvTitle;
        TextView tvDeadline;

        TaskVH(@NonNull View v) {
            super(v);
            cb = v.findViewById(R.id.cbDone);
            tvTitle = v.findViewById(R.id.tvTaskTitle);
            tvDeadline = v.findViewById(R.id.tvTaskDeadline);
        }
    }
}
