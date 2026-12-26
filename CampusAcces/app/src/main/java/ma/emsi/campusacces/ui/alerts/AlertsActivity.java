package ma.emsi.campusacces.ui.alerts;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AlertItem;
import ma.emsi.campusacces.data.repository.AlertRepository;

public class AlertsActivity extends AppCompatActivity {

    private AlertRepository alertRepository;
    private AlertsAdapter adapter;

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView rvAlerts;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    private String selectedStatus = null;
    private String selectedSeverity = null;

    private final ActivityResultLauncher<Intent> detailLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadAlerts(false);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alerts);

        alertRepository = new AlertRepository(this);
        bindViews();
        setupToolbar();
        setupFilters();
        loadAlerts(true);
    }

    private void bindViews() {
        swipeRefresh = findViewById(R.id.swipeRefresh);
        rvAlerts = findViewById(R.id.rvAlerts);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);
        MaterialButton btnRetry = findViewById(R.id.btnRetry);

        adapter = new AlertsAdapter(this::openDetail);
        rvAlerts.setLayoutManager(new LinearLayoutManager(this));
        rvAlerts.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(() -> loadAlerts(false));
        btnRetry.setOnClickListener(v -> loadAlerts(true));
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupFilters() {
        ChipGroup chipGroupStatus = findViewById(R.id.chipGroupStatus);
        ChipGroup chipGroupSeverity = findViewById(R.id.chipGroupSeverity);

        chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipStatusNew) {
                selectedStatus = "nouvelle";
            } else if (id == R.id.chipStatusTreated) {
                selectedStatus = "traitee";
            } else if (id == R.id.chipStatusIgnored) {
                selectedStatus = "ignoree";
            } else {
                selectedStatus = null;
            }
            loadAlerts(true);
        });

        chipGroupSeverity.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipSevCritical) {
                selectedSeverity = "critique";
            } else if (id == R.id.chipSevHigh) {
                selectedSeverity = "elevee";
            } else if (id == R.id.chipSevMedium) {
                selectedSeverity = "moyenne";
            } else if (id == R.id.chipSevLow) {
                selectedSeverity = "faible";
            } else {
                selectedSeverity = null;
            }
            loadAlerts(true);
        });
    }

    private void loadAlerts(boolean showCenterSpinner) {
        layoutError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        if (showCenterSpinner) {
            progressBar.setVisibility(View.VISIBLE);
        }

        alertRepository.getAlerts(selectedStatus, selectedSeverity, null, new AlertRepository.RepoCallback<List<AlertItem>>() {
            @Override
            public void onSuccess(List<AlertItem> result) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                adapter.setItems(result);
                if (result == null || result.isEmpty()) {
                    rvAlerts.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                } else {
                    rvAlerts.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                rvAlerts.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void openDetail(AlertItem alert) {
        Intent intent = new Intent(this, AlertDetailActivity.class);
        intent.putExtra(AlertDetailActivity.EXTRA_ALERT_ID, alert.getId());
        detailLauncher.launch(intent);
    }
}
