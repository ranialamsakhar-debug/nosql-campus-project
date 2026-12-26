package ma.emsi.campusacces.ui.history;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AccessLogItem;
import ma.emsi.campusacces.data.repository.CampusUserRepository;

public class HistoryActivity extends AppCompatActivity {

    public static final String EXTRA_STAFF_SEARCH = "extra_staff_search";

    private static final String MODE_BUILDING = "building";
    private static final String MODE_BADGE = "badge";
    private static final String MODE_USER = "user";

    private CampusUserRepository repository;
    private AccessLogsAdapter adapter;
    private boolean staffSearchMode;

    private String selectedMonth = "2026-12";
    private String searchMode = MODE_BUILDING;

    private LinearLayout layoutPersonalFilter;
    private LinearLayout layoutStaffSearch;
    private TextInputLayout tilSearchValue;
    private TextInputLayout tilSearchDate;
    private TextInputEditText etSearchValue;
    private TextInputEditText etSearchDate;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView rvLogs;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        staffSearchMode = getIntent().getBooleanExtra(EXTRA_STAFF_SEARCH, false);
        repository = new CampusUserRepository(this);

        bindViews();
        setupToolbar();
        setupModeUi();
        loadLogs(true);
    }

    private void bindViews() {
        layoutPersonalFilter = findViewById(R.id.layoutPersonalFilter);
        layoutStaffSearch = findViewById(R.id.layoutStaffSearch);
        tilSearchValue = findViewById(R.id.tilSearchValue);
        tilSearchDate = findViewById(R.id.tilSearchDate);
        etSearchValue = findViewById(R.id.etSearchValue);
        etSearchDate = findViewById(R.id.etSearchDate);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        rvLogs = findViewById(R.id.rvLogs);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        MaterialButton btnRetry = findViewById(R.id.btnRetry);
        MaterialButton btnSearchLogs = findViewById(R.id.btnSearchLogs);

        adapter = new AccessLogsAdapter();
        rvLogs.setLayoutManager(new LinearLayoutManager(this));
        rvLogs.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(() -> loadLogs(false));
        btnRetry.setOnClickListener(v -> loadLogs(true));
        btnSearchLogs.setOnClickListener(v -> loadLogs(true));
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(staffSearchMode ? R.string.search_logs_title : R.string.history_title);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupModeUi() {
        if (!staffSearchMode) {
            layoutPersonalFilter.setVisibility(View.VISIBLE);
            layoutStaffSearch.setVisibility(View.GONE);
            tvEmpty.setText(R.string.history_empty);

            ChipGroup chipGroupMonth = findViewById(R.id.chipGroupMonth);
            chipGroupMonth.setOnCheckedStateChangeListener((group, checkedIds) -> {
                if (checkedIds.isEmpty()) return;
                selectedMonth = checkedIds.get(0) == R.id.chipMonthNov ? "2026-11" : "2026-12";
                loadLogs(true);
            });
        } else {
            layoutPersonalFilter.setVisibility(View.GONE);
            layoutStaffSearch.setVisibility(View.VISIBLE);
            tvEmpty.setText(R.string.search_logs_empty);

            ChipGroup chipGroupMode = findViewById(R.id.chipGroupSearchMode);
            chipGroupMode.setOnCheckedStateChangeListener((group, checkedIds) -> {
                if (checkedIds.isEmpty()) return;
                int id = checkedIds.get(0);
                if (id == R.id.chipModeBadge) {
                    searchMode = MODE_BADGE;
                    etSearchValue.setText("BDG-001");
                    tilSearchDate.setHint(getString(R.string.hint_search_day));
                    etSearchDate.setText("2026-12-11");
                } else if (id == R.id.chipModeUser) {
                    searchMode = MODE_USER;
                    etSearchValue.setText("u001");
                    tilSearchDate.setHint(getString(R.string.hint_search_month));
                    etSearchDate.setText("2026-12");
                } else {
                    searchMode = MODE_BUILDING;
                    etSearchValue.setText("BAT01");
                    tilSearchDate.setHint(getString(R.string.hint_search_day));
                    etSearchDate.setText("2026-12-11");
                }
            });
        }
    }

    private void loadLogs(boolean showSpinner) {
        layoutError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        tilSearchValue.setError(null);

        if (staffSearchMode) {
            String value = etSearchValue.getText() != null ? etSearchValue.getText().toString().trim() : "";
            String dateVal = etSearchDate.getText() != null ? etSearchDate.getText().toString().trim() : "";
            if (TextUtils.isEmpty(value)) {
                swipeRefresh.setRefreshing(false);
                tilSearchValue.setError(getString(R.string.error_search_value_required));
                return;
            }
            if (showSpinner) progressBar.setVisibility(View.VISIBLE);

            String bld = MODE_BUILDING.equals(searchMode) ? value : null;
            String bdg = MODE_BADGE.equals(searchMode) ? value : null;
            String usr = MODE_USER.equals(searchMode) ? value : null;
            String jour = MODE_USER.equals(searchMode) ? null : dateVal;
            String mois = MODE_USER.equals(searchMode) ? dateVal : null;

            repository.searchAccessLogs(bld, bdg, usr, jour, mois, createCallback());
        } else {
            if (showSpinner) progressBar.setVisibility(View.VISIBLE);
            repository.getHistory(null, selectedMonth, createCallback());
        }
    }

    private CampusUserRepository.RepoCallback<List<AccessLogItem>> createCallback() {
        return new CampusUserRepository.RepoCallback<List<AccessLogItem>>() {
            @Override
            public void onSuccess(List<AccessLogItem> result) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                adapter.setItems(result);
                if (result == null || result.isEmpty()) {
                    rvLogs.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                } else {
                    rvLogs.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                rvLogs.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        };
    }
}
