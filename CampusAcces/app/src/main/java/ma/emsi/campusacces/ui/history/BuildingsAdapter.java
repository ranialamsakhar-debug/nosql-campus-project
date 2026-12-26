package ma.emsi.campusacces.ui.history;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AuthorizedBuilding;
import ma.emsi.campusacces.util.DateFormatUtils;

public class BuildingsAdapter extends RecyclerView.Adapter<BuildingsAdapter.BuildingViewHolder> {

    private final List<AuthorizedBuilding> items = new ArrayList<>();

    public void setItems(List<AuthorizedBuilding> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BuildingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_building_auth, parent, false);
        return new BuildingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BuildingViewHolder holder, int position) {
        AuthorizedBuilding b = items.get(position);
        holder.tvName.setText(b.getId() + " — " + (b.getNom() != null ? b.getNom() : ""));
        holder.tvLevel.setText(b.getNiveau() != null ? b.getNiveau().toUpperCase() : "PUBLIC");

        String zones = (b.getNiveaux() != null && !b.getNiveaux().isEmpty())
                ? TextUtils.join(", ", b.getNiveaux())
                : "public";
        String info = "Horaires autorisés : " + b.getDebut() + " – " + b.getFin()
                + "\nJours : " + DateFormatUtils.formatDays(b.getJours())
                + "\nZones : " + zones;
        holder.tvSchedule.setText(info);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class BuildingViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvLevel;
        final TextView tvSchedule;

        BuildingViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvBuildingName);
            tvLevel = itemView.findViewById(R.id.tvBuildingLevel);
            tvSchedule = itemView.findViewById(R.id.tvBuildingSchedule);
        }
    }
}
