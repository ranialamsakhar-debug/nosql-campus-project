package ma.emsi.campusacces.ui.history;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.BadgeItem;
import ma.emsi.campusacces.util.DateFormatUtils;

public class BadgesAdapter extends RecyclerView.Adapter<BadgesAdapter.BadgeViewHolder> {

    public interface OnReportLostListener {
        void onReportLost(BadgeItem badge);
    }

    private final List<BadgeItem> items = new ArrayList<>();
    private final boolean allowLostReport;
    private final OnReportLostListener listener;

    public BadgesAdapter(boolean allowLostReport, OnReportLostListener listener) {
        this.allowLostReport = allowLostReport;
        this.listener = listener;
    }

    public void setItems(List<BadgeItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BadgeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_badge, parent, false);
        return new BadgeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BadgeViewHolder holder, int position) {
        BadgeItem badge = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvBadgeId.setText(badge.getId() != null ? badge.getId() : "—");
        holder.tvBadgeStatut.setText(getStatutLabel(ctx, badge.getStatut()));

        if ("actif".equals(badge.getStatut())) {
            holder.tvBadgeStatut.setBackgroundColor(ContextCompat.getColor(ctx, R.color.success_container));
            holder.tvBadgeStatut.setTextColor(ContextCompat.getColor(ctx, R.color.success));
        } else if ("perdu".equals(badge.getStatut())) {
            holder.tvBadgeStatut.setBackgroundColor(ContextCompat.getColor(ctx, R.color.error_container));
            holder.tvBadgeStatut.setTextColor(ContextCompat.getColor(ctx, R.color.error));
        } else {
            holder.tvBadgeStatut.setBackgroundColor(ContextCompat.getColor(ctx, R.color.border_subtle));
            holder.tvBadgeStatut.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
        }

        String meta = "Type : " + getTypeLabel(ctx, badge.getType())
                + "\nÉmis le : " + DateFormatUtils.formatUtcDateOnly(badge.getDateEmission())
                + "\nExpire le : " + DateFormatUtils.formatUtcDateOnly(badge.getDateExpiration());
        holder.tvBadgeMeta.setText(meta);

        boolean showButton = allowLostReport && "actif".equals(badge.getStatut());
        holder.btnReportLost.setVisibility(showButton ? View.VISIBLE : View.GONE);
        holder.btnReportLost.setOnClickListener(v -> listener.onReportLost(badge));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String getTypeLabel(Context ctx, String type) {
        if ("principal".equals(type)) return ctx.getString(R.string.badge_type_principal);
        if ("secours".equals(type)) return ctx.getString(R.string.badge_type_secours);
        if ("temporaire".equals(type)) return ctx.getString(R.string.badge_type_temporaire);
        return type != null ? type : "—";
    }

    private String getStatutLabel(Context ctx, String statut) {
        if ("actif".equals(statut)) return ctx.getString(R.string.badge_statut_actif);
        if ("perdu".equals(statut)) return ctx.getString(R.string.badge_statut_perdu);
        if ("revoque".equals(statut)) return ctx.getString(R.string.badge_statut_revoque);
        return statut != null ? statut : "—";
    }

    static class BadgeViewHolder extends RecyclerView.ViewHolder {
        final TextView tvBadgeId;
        final TextView tvBadgeStatut;
        final TextView tvBadgeMeta;
        final MaterialButton btnReportLost;

        BadgeViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBadgeId = itemView.findViewById(R.id.tvBadgeId);
            tvBadgeStatut = itemView.findViewById(R.id.tvBadgeStatut);
            tvBadgeMeta = itemView.findViewById(R.id.tvBadgeMeta);
            btnReportLost = itemView.findViewById(R.id.btnReportLost);
        }
    }
}
