package ma.emsi.campusacces.ui.history;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AccessRequestItem;
import ma.emsi.campusacces.data.model.BasicResponse;
import ma.emsi.campusacces.data.model.BuildingSummary;
import ma.emsi.campusacces.data.model.CreateAccessRequest;
import ma.emsi.campusacces.data.repository.AdminRepository;
import ma.emsi.campusacces.data.repository.CampusUserRepository;

public class AccessRequestsActivity extends AppCompatActivity {

    public static final String EXTRA_REVIEW_MODE = "extra_review_mode";

    private CampusUserRepository repository;
    private AdminRepository adminRepository;
    private boolean reviewMode;
    private AccessRequestsAdapter adapter;
    private final List<BuildingSummary> buildings = new ArrayList<>();

    private Spinner spinnerBuildings;
    private TextInputEditText etDateDebut;
    private TextInputEditText etDateFin;
    private TextInputEditText etMotif;
    private MaterialButton btnSubmit;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private TextView tvErrorMsg;
    private RecyclerView rvRequests;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_access_requests);

        reviewMode = getIntent().getBooleanExtra(EXTRA_REVIEW_MODE, false);
        repository = new CampusUserRepository(this);
        adminRepository = new AdminRepository(this);
        bindViews();
        setupToolbar();
        if (!reviewMode) {
            loadBuildings();
        }
        loadRequests();
    }

    private void bindViews() {
        spinnerBuildings = findViewById(R.id.spinnerBuildings);
        etDateDebut = findViewById(R.id.etDateDebut);
        etDateFin = findViewById(R.id.etDateFin);
        etMotif = findViewById(R.id.etMotif);
        btnSubmit = findViewById(R.id.btnSubmitRequest);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);
        rvRequests = findViewById(R.id.rvRequests);

        adapter = new AccessRequestsAdapter(item -> {
            if (reviewMode && "en_attente".equals(item.getStatut())) {
                showReviewDialog(item);
            }
        });
        rvRequests.setLayoutManager(new LinearLayoutManager(this));
        rvRequests.setAdapter(adapter);

        if (reviewMode) {
            View formCard = (View) spinnerBuildings.getParent().getParent();
            formCard.setVisibility(View.GONE);
        }
        btnSubmit.setOnClickListener(v -> submitRequest());
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (reviewMode) {
            toolbar.setTitle(R.string.mod_review_requests_title);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void showReviewDialog(AccessRequestItem item) {
        new AlertDialog.Builder(this)
                .setTitle("Demande " + item.getBuildingId())
                .setMessage((item.getUserNom() != null ? item.getUserNom() + "\n" : "") + item.getMotif())
                .setNegativeButton("Refuser", (d, w) -> sendReview(item.getId(), "refusee"))
                .setPositiveButton("Approuver", (d, w) -> sendReview(item.getId(), "approuvee"))
                .setNeutralButton(R.string.btn_cancel, null)
                .show();
    }

    private void sendReview(String id, String statut) {
        Map<String, Object> body = new HashMap<>();
        body.put("statut", statut);
        adminRepository.reviewAccessRequest(id, body, new AdminRepository.RepoCallback<BasicResponse>() {
            @Override
            public void onSuccess(BasicResponse result) {
                Toast.makeText(AccessRequestsActivity.this, "Décision enregistrée.", Toast.LENGTH_SHORT).show();
                loadRequests();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(AccessRequestsActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadBuildings() {
        repository.getBuildings(new CampusUserRepository.RepoCallback<List<BuildingSummary>>() {
            @Override
            public void onSuccess(List<BuildingSummary> result) {
                buildings.clear();
                if (result != null) {
                    buildings.addAll(result);
                }
                ArrayAdapter<BuildingSummary> spinnerAdapter = new ArrayAdapter<>(
                        AccessRequestsActivity.this,
                        android.R.layout.simple_spinner_item,
                        buildings
                );
                spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerBuildings.setAdapter(spinnerAdapter);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(AccessRequestsActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadRequests() {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        tvErrorMsg.setVisibility(View.GONE);

        if (reviewMode) {
            adminRepository.getAllAccessRequests(null, new AdminRepository.RepoCallback<List<AccessRequestItem>>() {
                @Override
                public void onSuccess(List<AccessRequestItem> result) {
                    progressBar.setVisibility(View.GONE);
                    adapter.setItems(result);
                    if (result == null || result.isEmpty()) {
                        rvRequests.setVisibility(View.GONE);
                        tvEmpty.setVisibility(View.VISIBLE);
                    } else {
                        rvRequests.setVisibility(View.VISIBLE);
                    }
                }

                @Override
                public void onError(String message) {
                    progressBar.setVisibility(View.GONE);
                    rvRequests.setVisibility(View.GONE);
                    tvErrorMsg.setText(message);
                    tvErrorMsg.setVisibility(View.VISIBLE);
                }
            });
            return;
        }

        repository.getMyAccessRequests(new CampusUserRepository.RepoCallback<List<AccessRequestItem>>() {
            @Override
            public void onSuccess(List<AccessRequestItem> result) {
                progressBar.setVisibility(View.GONE);
                adapter.setItems(result);
                if (result == null || result.isEmpty()) {
                    rvRequests.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                } else {
                    rvRequests.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                rvRequests.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                tvErrorMsg.setVisibility(View.VISIBLE);
            }
        });
    }

    private void submitRequest() {
        if (buildings.isEmpty() || spinnerBuildings.getSelectedItem() == null) {
            Toast.makeText(this, R.string.error_network, Toast.LENGTH_SHORT).show();
            return;
        }
        String debut = etDateDebut.getText() != null ? etDateDebut.getText().toString().trim() : "";
        String fin = etDateFin.getText() != null ? etDateFin.getText().toString().trim() : "";
        String motif = etMotif.getText() != null ? etMotif.getText().toString().trim() : "";

        if (TextUtils.isEmpty(debut) || TextUtils.isEmpty(fin) || TextUtils.isEmpty(motif)) {
            Toast.makeText(this, R.string.error_request_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        BuildingSummary selected = (BuildingSummary) spinnerBuildings.getSelectedItem();
        btnSubmit.setEnabled(false);

        repository.createAccessRequest(
                new CreateAccessRequest(selected.getId(), debut, fin, motif),
                new CampusUserRepository.RepoCallback<AccessRequestItem>() {
                    @Override
                    public void onSuccess(AccessRequestItem result) {
                        btnSubmit.setEnabled(true);
                        etMotif.setText("");
                        Toast.makeText(AccessRequestsActivity.this, R.string.request_created_success, Toast.LENGTH_SHORT).show();
                        loadRequests();
                    }

                    @Override
                    public void onError(String message) {
                        btnSubmit.setEnabled(true);
                        Toast.makeText(AccessRequestsActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                }
        );
    }
}
