package com.example.planit;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;

import java.util.List;

public class EventsAdapter extends RecyclerView.Adapter<EventsAdapter.EventViewHolder> {

    public interface OnDeleteClickListener {
        void onDeleteClick(Event ev, int position);
    }

    private final List<Event> events;
    private final OnDeleteClickListener deleteListener;

    public EventsAdapter(List<Event> events, OnDeleteClickListener deleteListener) {
        this.events = events;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        Event ev = events.get(position);

        holder.tvEventName.setText(ev.getName());
        holder.tvEventDateTime.setText(ev.getDate() + " | " + ev.getHour());
        holder.tvEventLocation.setText(ev.getLocation());

        String[] parts = ev.getDate() != null ? ev.getDate().split("-") : null;
        if (parts != null && parts.length == 3) {
            holder.tvDay.setText(parts[2]);
            holder.tvMonth.setText(getMonthName(parts[1]));
        } else {
            holder.tvDay.setText("--");
            holder.tvMonth.setText("");
        }

        // מחיקה
        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                int adapterPos = holder.getAdapterPosition();
                if (adapterPos != RecyclerView.NO_POSITION) {
                    deleteListener.onDeleteClick(ev, adapterPos);
                }
            }
        });

        // פתיחת מסך פרטי אירוע בלחיצה על הכרטיס
        holder.itemView.setOnClickListener(v -> {
            android.content.Context c = v.getContext();
            android.content.Intent i = new android.content.Intent(c, ViewEventActivity.class);
            i.putExtra("EVENT_ID", ev.getId());
            i.putExtra("TITLE", ev.getName());
            i.putExtra("DATE", ev.getDate());
            i.putExtra("HOUR", ev.getHour());
            i.putExtra("LOCATION", ev.getLocation());
            i.putExtra("DESC", ev.getDescription());
            c.startActivity(i);
        });
    }

    @Override
    public int getItemCount() {
        return events != null ? events.size() : 0;
    }

    public void updateList(List<Event> newEvents) {
        events.clear();
        events.addAll(newEvents);
        notifyDataSetChanged();
    }

    public void removeAt(int position) {
        if (position >= 0 && position < events.size()) {
            events.remove(position);
            notifyItemRemoved(position);
        }
    }

    public static class EventViewHolder extends RecyclerView.ViewHolder {
        final TextView tvEventName;
        final TextView tvEventDateTime;
        final TextView tvEventLocation;
        final TextView tvDay;
        final TextView tvMonth;
        final ImageButton btnDelete;

        public EventViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEventName     = itemView.findViewById(R.id.tvEventName);
            tvEventDateTime = itemView.findViewById(R.id.tvEventDateTime);
            tvEventLocation = itemView.findViewById(R.id.tvEventLocation);
            tvDay           = itemView.findViewById(R.id.tvDay);
            tvMonth         = itemView.findViewById(R.id.tvMonth);
            btnDelete       = itemView.findViewById(R.id.btnDeleteEvent);
        }
    }

    private String getMonthName(String monthNum) {
        switch (monthNum) {
            case "01": return "ינואר";
            case "02": return "פברואר";
            case "03": return "מרץ";
            case "04": return "אפריל";
            case "05": return "מאי";
            case "06": return "יוני";
            case "07": return "יולי";
            case "08": return "אוגוסט";
            case "09": return "ספטמבר";
            case "10": return "אוקטובר";
            case "11": return "נובמבר";
            case "12": return "דצמבר";
            default: return "";
        }
    }



}
