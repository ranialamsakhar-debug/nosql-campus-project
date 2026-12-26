package ma.emsi.campusacces.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AuditLogItem;
import ma.emsi.campusacces.data.repository.AdminRepository;
import ma.emsi.campusacces.util.DateFormatUtils;

public class AuditLogsActivity extends AppCompatActivity {

    private AdminRepository repository;
    private AdminListAdapter adapter;
    private String selectedCollection = null;

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView rvItems;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_list);

        repository = new AdminRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.audit_title);
        toolbar.setNavigationOnClickListener(v -> finish());

        swipeRefresh = findViewById(R.id.swipeRefresh);
        rvItems = findViewById(R.id.rvItems);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        setupCollectionFilters();

        adapter = new AdminListAdapter(null);
        rvItems.setLayoutManager(new LinearLayoutManager(this));
        rvItems.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(() -> loadAudit(false));
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadAudit(true));

        loadAudit(true);
    }

    private void setupCollectionFilters() {
        HorizontalScrollView scrollFilter = findViewById(R.id.scrollFilter);
        scrollFilter.setVisibility(View.VISIBLE);
        ChipGroup chipGroup = findViewById(R.id.chipGroupFilter);

        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("Toutes", null);
        filters.put("users", "users");
        filters.put("badges", "badges");
        filters.put("alerts", "alerts");
        filters.put("access_rules", "access_rules");

        Map<Integer, String> idToValue = new LinkedHashMap<>();
        boolean first = true;
        for (Map.Entry<String, String> entry : filters.entrySet()) {
            Chip chip = new Chip(this);
            int id = View.generateViewId();
            chip.setId(id);
            chip.setText(entry.getKey());
            chip.setCheckable(true);
            chip.setChecked(first);
            first = false;
            idToValue.put(id, entry.getValue());
            chipGroup.addView(chip);
        }

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            selectedCollection = idToValue.get(checkedIds.get(0));
            loadAudit(true);
        });
    }

    private void loadAudit(boolean showSpinner) {
        layoutError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        if (showSpinner) progressBar.setVisibility(View.VISIBLE);

        repository.getAuditLogs(selectedCollection, new AdminRepository.RepoCallback<List<AuditLogItem>>() {
            @Override
            public void onSuccess(List<AuditLogItem> result) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                List<AdminListAdapter.RowItem> rows = new ArrayList<>();
                if (result != null) {
                    for (AuditLogItem a : result) {
                        String who = a.getUserNom() != null ? a.getUserNom() : a.getUserId();
                        String sub = "Auteur : " + who
                                + "\nCible : " + a.getCollectionCible() + " → " + a.getCibleId()
                                + (a.getAdresseIp() != null && !a.getAdresseIp().isEmpty() ? "\nIP : " + a.getAdresseIp() : "")
                                + "\nDate : " + DateFormatUtils.formatUtcDateTime(a.getTimestamp());
                        rows.add(new AdminListAdapter.RowItem(
                                a.getAction(),
                                a.getCollectionCible() != null ? a.getCollectionCible() : "—",
                                R.color.primary_container,
                                R.color.primary_dark,
                                sub,
                                a
                        ));
                    }
                }
                adapter.setItems(rows);
                if (rows.isEmpty()) {
                    rvItems.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                } else {
                    rvItems.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                rvItems.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }
}
