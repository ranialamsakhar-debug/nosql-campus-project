package ma.emsi.campusacces.ui.simulator;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.BuildingSummary;
import ma.emsi.campusacces.data.model.EvacuationResponse;
import ma.emsi.campusacces.data.repository.CampusUserRepository;
import ma.emsi.campusacces.data.repository.SimulatorRepository;

public class EvacuationActivity extends AppCompatActivity {

    private CampusUserRepository userRepository;
    private SimulatorRepository simulatorRepository;
    private OccupantsAdapter adapter;
    private final List<BuildingSummary> buildings = new ArrayList<>();

    private Spinner spinnerBuildings;
    private TextInputEditText etDay;
    private TextView tvEvacSummary;
    private RecyclerView rvOccupants;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_evacuation);

        userRepository = new CampusUserRepository(this);
        simulatorRepository = new SimulatorRepository(this);

        bindViews();
        setupToolbar();
        loadBuildings();
    }

    private void bindViews() {
        spinnerBuildings = findViewById(R.id.spinnerBuildings);
        etDay = findViewById(R.id.etDay);
        tvEvacSummary = findViewById(R.id.tvEvacSummary);
        rvOccupants = findViewById(R.id.rvOccupants);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        df.setTimeZone(TimeZone.getTimeZone("UTC"));
        etDay.setText(df.format(new Date()));

        adapter = new OccupantsAdapter();
        rvOccupants.setLayoutManager(new LinearLayoutManager(this));
        rvOccupants.setAdapter(adapter);

        findViewById(R.id.btnRefresh).setOnClickListener(v -> loadEvacuation());
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadEvacuation());

        spinnerBuildings.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadEvacuation();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadBuildings() {
        progressBar.setVisibility(View.VISIBLE);
        userRepository.getBuildings(new CampusUserRepository.RepoCallback<List<BuildingSummary>>() {
            @Override
            public void onSuccess(List<BuildingSummary> result) {
                buildings.clear();
                if (result != null) buildings.addAll(result);
                ArrayAdapter<BuildingSummary> spinnerAdapter = new ArrayAdapter<>(
                        EvacuationActivity.this, android.R.layout.simple_spinner_item, buildings);
                spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerBuildings.setAdapter(spinnerAdapter);
                if (buildings.isEmpty()) {
                    progressBar.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void loadEvacuation() {
        if (buildings.isEmpty() || spinnerBuildings.getSelectedItem() == null) return;
        BuildingSummary selected = (BuildingSummary) spinnerBuildings.getSelectedItem();
        String day = etDay.getText() != null ? etDay.getText().toString().trim() : "";

        layoutError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        simulatorRepository.getEvacuation(selected.getId(), day,
                new SimulatorRepository.RepoCallback<EvacuationResponse>() {
                    @Override
                    public void onSuccess(EvacuationResponse res) {
                        progressBar.setVisibility(View.GONE);
                        tvEvacSummary.setVisibility(View.VISIBLE);
                        tvEvacSummary.setText(getString(R.string.evac_summary, res.getTotalPresent(), res.getCapacite()));
                        adapter.setItems(res.getOccupants());
                        if (res.getOccupants() == null || res.getOccupants().isEmpty()) {
                            rvOccupants.setVisibility(View.GONE);
                            tvEmpty.setVisibility(View.VISIBLE);
                        } else {
                            rvOccupants.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        progressBar.setVisibility(View.GONE);
                        rvOccupants.setVisibility(View.GONE);
                        tvEvacSummary.setVisibility(View.GONE);
                        tvErrorMsg.setText(message);
                        layoutError.setVisibility(View.VISIBLE);
                    }
                });
    }
}
