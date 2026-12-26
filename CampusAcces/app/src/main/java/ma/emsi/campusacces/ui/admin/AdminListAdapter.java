package ma.emsi.campusacces.ui.admin;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ma.emsi.campusacces.R;

public class AdminListAdapter extends RecyclerView.Adapter<AdminListAdapter.RowViewHolder> {

    public static class RowItem {
        public final String title;
        public final String badgeText;
        @ColorRes
        public final int badgeBgColor;
        @ColorRes
        public final int badgeTextColor;
        public final String subtitle;
        public final Object payload;

        public RowItem(String title, String badgeText, @ColorRes int badgeBgColor,
                       @ColorRes int badgeTextColor, String subtitle, Object payload) {
            this.title = title;
            this.badgeText = badgeText;
            this.badgeBgColor = badgeBgColor;
            this.badgeTextColor = badgeTextColor;
            this.subtitle = subtitle;
            this.payload = payload;
        }
    }

    public interface OnRowClickListener {
        void onRowClick(RowItem item);
    }

    private final List<RowItem> items = new ArrayList<>();
    private final OnRowClickListener listener;

    public AdminListAdapter(OnRowClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<RowItem> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RowViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_row, parent, false);
        return new RowViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RowViewHolder holder, int position) {
        RowItem row = items.get(position);
        Context ctx = holder.itemView.getContext();
        holder.tvTitle.setText(row.title);
        holder.tvBadge.setText(row.badgeText);
        holder.tvBadge.setBackgroundColor(ContextCompat.getColor(ctx, row.badgeBgColor));
        holder.tvBadge.setTextColor(ContextCompat.getColor(ctx, row.badgeTextColor));
        holder.tvSubtitle.setText(row.subtitle);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onRowClick(row);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class RowViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle;
        final TextView tvBadge;
        final TextView tvSubtitle;

        RowViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvRowTitle);
            tvBadge = itemView.findViewById(R.id.tvRowBadge);
            tvSubtitle = itemView.findViewById(R.id.tvRowSubtitle);
        }
    }
}
