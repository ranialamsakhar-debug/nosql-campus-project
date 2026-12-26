package ma.emsi.campusacces.ui.history;

import android.os.Bundle;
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

import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AuthorizedBuilding;
import ma.emsi.campusacces.data.repository.CampusUserRepository;

public class MyBuildingsActivity extends AppCompatActivity {

    private CampusUserRepository repository;
    private BuildingsAdapter adapter;

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView rvBuildings;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_buildings);

        repository = new CampusUserRepository(this);
        bindViews();
        setupToolbar();
        loadBuildings(true);
    }

    private void bindViews() {
        swipeRefresh = findViewById(R.id.swipeRefresh);
        rvBuildings = findViewById(R.id.rvBuildings);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);
        MaterialButton btnRetry = findViewById(R.id.btnRetry);

        adapter = new BuildingsAdapter();
        rvBuildings.setLayoutManager(new LinearLayoutManager(this));
        rvBuildings.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(() -> loadBuildings(false));
        btnRetry.setOnClickListener(v -> loadBuildings(true));
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadBuildings(boolean showSpinner) {
        layoutError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        if (showSpinner) {
            progressBar.setVisibility(View.VISIBLE);
        }

        repository.getMyBuildings(new CampusUserRepository.RepoCallback<List<AuthorizedBuilding>>() {
            @Override
            public void onSuccess(List<AuthorizedBuilding> result) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                adapter.setItems(result);
                if (result == null || result.isEmpty()) {
                    rvBuildings.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                } else {
                    rvBuildings.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                rvBuildings.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }
}
