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
import ma.emsi.campusacces.data.model.AccessRequestItem;

public class AccessRequestsAdapter extends RecyclerView.Adapter<AccessRequestsAdapter.ReqViewHolder> {

    public interface OnRequestClickListener {
        void onRequestClick(AccessRequestItem item);
    }

    private final List<AccessRequestItem> items = new ArrayList<>();
    private final OnRequestClickListener listener;

    public AccessRequestsAdapter() {
        this(null);
    }

    public AccessRequestsAdapter(OnRequestClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<AccessRequestItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReqViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_access_request, parent, false);
        return new ReqViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReqViewHolder holder, int position) {
        AccessRequestItem item = items.get(position);
        Context ctx = holder.itemView.getContext();

        String bld = item.getBuildingNom() != null
                ? item.getBuildingId() + " — " + item.getBuildingNom()
                : item.getBuildingId();
        holder.tvBuilding.setText(bld);

        String st = item.getStatut();
        if ("approuvee".equals(st)) {
            holder.tvStatus.setText(R.string.req_statut_approuvee);
            holder.tvStatus.setBackgroundColor(ContextCompat.getColor(ctx, R.color.success_container));
            holder.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.success));
        } else if ("refusee".equals(st)) {
            holder.tvStatus.setText(R.string.req_statut_refusee);
            holder.tvStatus.setBackgroundColor(ContextCompat.getColor(ctx, R.color.error_container));
            holder.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.error));
        } else {
            holder.tvStatus.setText(R.string.req_statut_en_attente);
            holder.tvStatus.setBackgroundColor(ContextCompat.getColor(ctx, R.color.warning_container));
            holder.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.warning));
        }

        String details = (item.getUserNom() != null ? "Demandeur : " + item.getUserNom() + "\n" : "")
                + "Du " + item.getDateDebut() + " au " + item.getDateFin()
                + "\nMotif : " + item.getMotif();
        holder.tvDetails.setText(details);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onRequestClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ReqViewHolder extends RecyclerView.ViewHolder {
        final TextView tvBuilding;
        final TextView tvStatus;
        final TextView tvDetails;

        ReqViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBuilding = itemView.findViewById(R.id.tvReqBuilding);
            tvStatus = itemView.findViewById(R.id.tvReqStatus);
            tvDetails = itemView.findViewById(R.id.tvReqDetails);
        }
    }
}
