package ma.emsi.campusacces.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AlertItem;
import ma.emsi.campusacces.data.model.DashboardResponse;
import ma.emsi.campusacces.data.repository.StatsRepository;
import ma.emsi.campusacces.ui.alerts.AlertDetailActivity;
import ma.emsi.campusacces.util.AlertFormatUtils;
import ma.emsi.campusacces.util.DateFormatUtils;

public class DashboardActivity extends AppCompatActivity {

    private StatsRepository repository;

    private SwipeRefreshLayout swipeRefresh;
    private ScrollView scrollContent;
    private ProgressBar progressBar;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    private TextView tvKpiPassages;
    private TextView tvKpiRefus;
    private TextView tvKpiAlerts;
    private TextView tvKpiAlertsSub;
    private TextView tvKpiUsers;
    private TextView tvKpiUsersSub;
    private LinearLayout layoutTopBuildings;
    private LinearLayout layoutCriticalAlerts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        repository = new StatsRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        swipeRefresh = findViewById(R.id.swipeRefresh);
        scrollContent = findViewById(R.id.scrollContent);
        progressBar = findViewById(R.id.progressBar);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        tvKpiPassages = findViewById(R.id.tvKpiPassages);
        tvKpiRefus = findViewById(R.id.tvKpiRefus);
        tvKpiAlerts = findViewById(R.id.tvKpiAlerts);
        tvKpiAlertsSub = findViewById(R.id.tvKpiAlertsSub);
        tvKpiUsers = findViewById(R.id.tvKpiUsers);
        tvKpiUsersSub = findViewById(R.id.tvKpiUsersSub);
        layoutTopBuildings = findViewById(R.id.layoutTopBuildings);
        layoutCriticalAlerts = findViewById(R.id.layoutCriticalAlerts);

        swipeRefresh.setOnRefreshListener(() -> loadDashboard(false));
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadDashboard(true));

        loadDashboard(true);
    }

    private void loadDashboard(boolean showSpinner) {
        layoutError.setVisibility(View.GONE);
        if (showSpinner) {
            scrollContent.setVisibility(View.GONE);
            progressBar.setVisibility(View.VISIBLE);
        }

        repository.getDashboard(new StatsRepository.RepoCallback<DashboardResponse>() {
            @Override
            public void onSuccess(DashboardResponse res) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                scrollContent.setVisibility(View.VISIBLE);
                render(res);
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                scrollContent.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void render(DashboardResponse res) {
        tvKpiPassages.setText(String.valueOf(res.getTotalPassagesAutorises()));
        tvKpiRefus.setText(String.valueOf(res.getTotalRefus()));

        DashboardResponse.AlertsSummary sum = res.getAlertsSummary();
        if (sum != null) {
            tvKpiAlerts.setText(String.valueOf(sum.getNouvelle()));
            tvKpiAlertsSub.setText("Alertes nouvelles (critiques : " + sum.getCritiqueNouvelle() + ")");
        }
        tvKpiUsers.setText(res.getUsersActifs() + " / " + res.getBadgesActifs());
        tvKpiUsersSub.setText("Utilisateurs / Badges • Demandes : " + res.getPendingRequests());

        renderTopBuildings(res.getTopBuildings());
        renderCriticalAlerts(res.getCriticalAlerts());
    }

    private void renderTopBuildings(List<DashboardResponse.BuildingCount> top) {
        layoutTopBuildings.removeAllViews();
        if (top == null || top.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText(R.string.admin_list_empty);
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            layoutTopBuildings.addView(tv);
            return;
        }

        int max = 1;
        for (DashboardResponse.BuildingCount b : top) {
            if (b.getTotal() > max) max = b.getTotal();
        }

        for (DashboardResponse.BuildingCount b : top) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, 8, 0, 10);

            TextView label = new TextView(this);
            label.setText(b.getBuildingId() + " — " + b.getBuildingNom() + " (" + b.getTotal() + ")");
            label.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            label.setTextSize(13f);
            row.addView(label);

            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(max);
            bar.setProgress(b.getTotal());
            bar.setProgressTintList(ContextCompat.getColorStateList(this, R.color.primary));
            row.addView(bar);

            layoutTopBuildings.addView(row);
        }
    }

    private void renderCriticalAlerts(List<AlertItem> alerts) {
        layoutCriticalAlerts.removeAllViews();
        if (alerts == null || alerts.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText(R.string.dash_no_critical);
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            layoutCriticalAlerts.addView(tv);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (AlertItem a : alerts) {
            MaterialCardView card = (MaterialCardView) inflater.inflate(R.layout.item_alert, layoutCriticalAlerts, false);
            TextView tvType = card.findViewById(R.id.tvAlertType);
            TextView tvSev = card.findViewById(R.id.tvSeverityBadge);
            TextView tvSt = card.findViewById(R.id.tvStatusBadge);
            TextView tvDesc = card.findViewById(R.id.tvDescription);
            TextView tvMeta = card.findViewById(R.id.tvMetaLeft);
            TextView tvTs = card.findViewById(R.id.tvTimestamp);

            tvType.setText(AlertFormatUtils.getTypeLabel(this, a.getType()));
            tvDesc.setText(a.getDescription());
            tvMeta.setText((a.getBuildingId() != null ? a.getBuildingId() : "—") + " • " + (a.getBadgeId() != null ? a.getBadgeId() : "—"));
            tvTs.setText(DateFormatUtils.formatUtcDateTime(a.getTimestamp()));

            tvSev.setText(AlertFormatUtils.getSeverityLabel(this, a.getSeverity()));
            tvSev.setBackgroundColor(ContextCompat.getColor(this, AlertFormatUtils.getSeverityBgColor(a.getSeverity())));
            tvSev.setTextColor(ContextCompat.getColor(this, AlertFormatUtils.getSeverityTextColor(a.getSeverity())));

            tvSt.setText(AlertFormatUtils.getStatusLabel(this, a.getStatus()));
            tvSt.setBackgroundColor(ContextCompat.getColor(this, AlertFormatUtils.getStatusBgColor(a.getStatus())));
            tvSt.setTextColor(ContextCompat.getColor(this, AlertFormatUtils.getStatusTextColor(a.getStatus())));

            card.setOnClickListener(v -> {
                Intent intent = new Intent(this, AlertDetailActivity.class);
                intent.putExtra(AlertDetailActivity.EXTRA_ALERT_ID, a.getId());
                startActivity(intent);
            });
            layoutCriticalAlerts.addView(card);
        }
    }
}
