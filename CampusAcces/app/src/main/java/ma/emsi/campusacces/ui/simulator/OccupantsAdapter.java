package ma.emsi.campusacces.ui.simulator;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.EvacuationResponse;
import ma.emsi.campusacces.util.DateFormatUtils;
import ma.emsi.campusacces.util.RoleUtils;

public class OccupantsAdapter extends RecyclerView.Adapter<OccupantsAdapter.OccupantViewHolder> {

    private final List<EvacuationResponse.OccupantItem> items = new ArrayList<>();

    public void setItems(List<EvacuationResponse.OccupantItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OccupantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_occupant, parent, false);
        return new OccupantViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OccupantViewHolder holder, int position) {
        EvacuationResponse.OccupantItem item = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvName.setText(item.getUserNom() != null ? item.getUserNom() : item.getUserId());
        String role = RoleUtils.getRoleLabel(ctx, item.getRole());
        String dept = item.getDepartement() != null && !item.getDepartement().isEmpty() ? " • " + item.getDepartement() : "";
        String meta = role + dept
                + "\nBadge : " + item.getBadgeId() + " • Lecteur : " + item.getAccessPointId()
                + "\nEntrée : " + DateFormatUtils.formatUtcDateTime(item.getEnteredAt());
        holder.tvMeta.setText(meta);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class OccupantViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvMeta;

        OccupantViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvOccupantName);
            tvMeta = itemView.findViewById(R.id.tvOccupantMeta);
        }
    }
}
