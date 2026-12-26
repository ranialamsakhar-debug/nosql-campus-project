package ma.emsi.campusacces.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import ma.emsi.campusacces.R;

public class HomeMenuAdapter extends RecyclerView.Adapter<HomeMenuAdapter.ActionViewHolder> {

    public interface OnActionClickListener {
        void onActionClick(HomeAction action);
    }

    private final List<HomeAction> actions;
    private final OnActionClickListener listener;

    public HomeMenuAdapter(List<HomeAction> actions, OnActionClickListener listener) {
        this.actions = actions;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ActionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_action, parent, false);
        return new ActionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ActionViewHolder holder, int position) {
        HomeAction action = actions.get(position);
        holder.tvTitle.setText(action.getTitle());
        holder.tvSubtitle.setText(action.getSubtitle());
        holder.ivIcon.setImageResource(action.getIconRes());
        holder.itemView.setOnClickListener(v -> listener.onActionClick(action));
    }

    @Override
    public int getItemCount() {
        return actions.size();
    }

    static class ActionViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvTitle;
        final TextView tvSubtitle;

        ActionViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivActionIcon);
            tvTitle = itemView.findViewById(R.id.tvActionTitle);
            tvSubtitle = itemView.findViewById(R.id.tvActionSubtitle);
        }
    }
}
