package ma.emsi.campusacces.ui.history;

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
import ma.emsi.campusacces.data.model.AccessLogItem;
import ma.emsi.campusacces.util.DateFormatUtils;

public class AccessLogsAdapter extends RecyclerView.Adapter<AccessLogsAdapter.LogViewHolder> {

    private final List<AccessLogItem> items = new ArrayList<>();

    public void setItems(List<AccessLogItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_access_log, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        AccessLogItem log = items.get(position);
        Context ctx = holder.itemView.getContext();

        String bld = log.getBuildingNom() != null
                ? log.getBuildingId() + " — " + log.getBuildingNom()
                : (log.getBuildingId() != null ? log.getBuildingId() : "—");
        holder.tvBuilding.setText(bld);

        boolean ok = "autorise".equals(log.getResult());
        holder.tvResult.setText(ok ? ctx.getString(R.string.result_autorise) : ctx.getString(R.string.result_refuse));
        holder.tvResult.setBackgroundColor(ContextCompat.getColor(ctx, ok ? R.color.success_container : R.color.error_container));
        holder.tvResult.setTextColor(ContextCompat.getColor(ctx, ok ? R.color.success : R.color.error));

        String dir = "entree".equals(log.getDirection())
                ? ctx.getString(R.string.direction_entree)
                : ctx.getString(R.string.direction_sortie);

        StringBuilder sb = new StringBuilder();
        sb.append(DateFormatUtils.formatUtcDateTime(log.getTs()))
                .append(" • ").append(dir);
        if (log.getAccessPointId() != null) {
            sb.append("\nPoint d'accès : ").append(log.getAccessPointId());
        }
        if (log.getBadgeId() != null) {
            sb.append(" • Badge : ").append(log.getBadgeId());
        }
        if (log.getUserNom() != null || log.getUserId() != null) {
            sb.append("\nUtilisateur : ").append(log.getUserNom() != null ? log.getUserNom() : log.getUserId());
        }
        if (log.getMotif() != null && !log.getMotif().trim().isEmpty()) {
            sb.append("\nMotif : ").append(log.getMotif());
        }
        holder.tvDetails.setText(sb.toString());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {
        final TextView tvBuilding;
        final TextView tvResult;
        final TextView tvDetails;

        LogViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBuilding = itemView.findViewById(R.id.tvLogBuilding);
            tvResult = itemView.findViewById(R.id.tvLogResult);
            tvDetails = itemView.findViewById(R.id.tvLogDetails);
        }
    }
}
