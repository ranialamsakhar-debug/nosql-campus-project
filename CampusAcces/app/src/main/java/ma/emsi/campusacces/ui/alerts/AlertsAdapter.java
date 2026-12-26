package ma.emsi.campusacces.ui.alerts;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AlertItem;
import ma.emsi.campusacces.util.AlertFormatUtils;
import ma.emsi.campusacces.util.DateFormatUtils;

public class AlertsAdapter extends RecyclerView.Adapter<AlertsAdapter.AlertViewHolder> {

    public interface OnAlertClickListener {
        void onAlertClick(AlertItem alert);
    }

    private final List<AlertItem> items = new ArrayList<>();
    private final OnAlertClickListener listener;

    public AlertsAdapter(OnAlertClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<AlertItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AlertViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alert, parent, false);
        return new AlertViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AlertViewHolder holder, int position) {
        AlertItem item = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvType.setText(AlertFormatUtils.getTypeLabel(ctx, item.getType()));
        holder.tvDescription.setText(item.getDescription() != null ? item.getDescription() : "—");
        holder.tvTimestamp.setText(DateFormatUtils.formatUtcDateTime(item.getTimestamp()));

        holder.tvSeverity.setText(AlertFormatUtils.getSeverityLabel(ctx, item.getSeverity()));
        holder.tvSeverity.setBackgroundColor(ContextCompat.getColor(ctx, AlertFormatUtils.getSeverityBgColor(item.getSeverity())));
        holder.tvSeverity.setTextColor(ContextCompat.getColor(ctx, AlertFormatUtils.getSeverityTextColor(item.getSeverity())));

        holder.tvStatus.setText(AlertFormatUtils.getStatusLabel(ctx, item.getStatus()));
        holder.tvStatus.setBackgroundColor(ContextCompat.getColor(ctx, AlertFormatUtils.getStatusBgColor(item.getStatus())));
        holder.tvStatus.setTextColor(ContextCompat.getColor(ctx, AlertFormatUtils.getStatusTextColor(item.getStatus())));

        String building = item.getBuildingId() != null ? item.getBuildingId() : "—";
        String badge = item.getBadgeId() != null ? item.getBadgeId() : "—";
        String who = item.getUserNom() != null ? item.getUserNom() : (item.getUserId() != null ? item.getUserId() : "—");
        holder.tvMetaLeft.setText(building + " • " + badge + " • " + who);

        holder.itemView.setOnClickListener(v -> listener.onAlertClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AlertViewHolder extends RecyclerView.ViewHolder {
        final TextView tvType;
        final TextView tvSeverity;
        final TextView tvStatus;
        final TextView tvDescription;
        final TextView tvMetaLeft;
        final TextView tvTimestamp;

        AlertViewHolder(@NonNull View itemView) {
            super(itemView);
            tvType = itemView.findViewById(R.id.tvAlertType);
            tvSeverity = itemView.findViewById(R.id.tvSeverityBadge);
            tvStatus = itemView.findViewById(R.id.tvStatusBadge);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvMetaLeft = itemView.findViewById(R.id.tvMetaLeft);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
        }
    }
}
