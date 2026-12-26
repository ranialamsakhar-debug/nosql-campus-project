package ma.emsi.campusacces.ui.simulator;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AccessSimulationResponse;
import ma.emsi.campusacces.data.model.AlertItem;
import ma.emsi.campusacces.data.model.SimulatorOptionsResponse;
import ma.emsi.campusacces.data.repository.SimulatorRepository;
import ma.emsi.campusacces.ui.alerts.AlertsActivity;
import ma.emsi.campusacces.util.AlertFormatUtils;
import ma.emsi.campusacces.util.DateFormatUtils;

public class SimulatorActivity extends AppCompatActivity {

    private SimulatorRepository repository;
    private final List<SimulatorOptionsResponse.BadgeOption> badges = new ArrayList<>();
    private final List<SimulatorOptionsResponse.AccessPointOption> accessPoints = new ArrayList<>();

    private ScrollView scrollContent;
    private ProgressBar progressBar;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    private Spinner spinnerBadges;
    private Spinner spinnerAccessPoints;
    private TextInputEditText etTimestamp;
    private MaterialButton btnSimulate;

    private MaterialCardView cardResult;
    private TextView tvDecisionBanner;
    private TextView tvDecisionDetails;
    private LinearLayout layoutAlertsCreated;
    private TextView tvAlertsTitle;
    private TextView tvAlertsDesc;

    private String selectedDirection = "entree";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simulator);

        repository = new SimulatorRepository(this);
        bindViews();
        setupToolbar();
        loadOptions();
    }

    private void bindViews() {
        scrollContent = findViewById(R.id.scrollContent);
        progressBar = findViewById(R.id.progressBar);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        spinnerBadges = findViewById(R.id.spinnerBadges);
        spinnerAccessPoints = findViewById(R.id.spinnerAccessPoints);
        etTimestamp = findViewById(R.id.etTimestamp);
        btnSimulate = findViewById(R.id.btnSimulate);

        cardResult = findViewById(R.id.cardResult);
        tvDecisionBanner = findViewById(R.id.tvDecisionBanner);
        tvDecisionDetails = findViewById(R.id.tvDecisionDetails);
        layoutAlertsCreated = findViewById(R.id.layoutAlertsCreated);
        tvAlertsTitle = findViewById(R.id.tvAlertsTitle);
        tvAlertsDesc = findViewById(R.id.tvAlertsDesc);

        ChipGroup chipGroupDirection = findViewById(R.id.chipGroupDirection);
        chipGroupDirection.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            selectedDirection = checkedIds.get(0) == R.id.chipSortie ? "sortie" : "entree";
        });

        findViewById(R.id.btnPresetNow).setOnClickListener(v -> etTimestamp.setText(""));
        findViewById(R.id.btnPresetOffHours).setOnClickListener(v -> {
            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            df.setTimeZone(TimeZone.getTimeZone("UTC"));
            etTimestamp.setText(df.format(new Date()) + "T23:30:00Z");
        });
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadOptions());
        findViewById(R.id.btnViewAlerts).setOnClickListener(v ->
                startActivity(new Intent(this, AlertsActivity.class)));

        btnSimulate.setOnClickListener(v -> runSimulation());
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadOptions() {
        scrollContent.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        repository.getOptions(new SimulatorRepository.RepoCallback<SimulatorOptionsResponse>() {
            @Override
            public void onSuccess(SimulatorOptionsResponse result) {
                progressBar.setVisibility(View.GONE);
                scrollContent.setVisibility(View.VISIBLE);

                badges.clear();
                if (result.getBadges() != null) badges.addAll(result.getBadges());
                accessPoints.clear();
                if (result.getAccessPoints() != null) accessPoints.addAll(result.getAccessPoints());

                ArrayAdapter<SimulatorOptionsResponse.BadgeOption> badgeAdapter = new ArrayAdapter<>(
                        SimulatorActivity.this, android.R.layout.simple_spinner_item, badges);
                badgeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerBadges.setAdapter(badgeAdapter);

                ArrayAdapter<SimulatorOptionsResponse.AccessPointOption> apAdapter = new ArrayAdapter<>(
                        SimulatorActivity.this, android.R.layout.simple_spinner_item, accessPoints);
                apAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerAccessPoints.setAdapter(apAdapter);
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void runSimulation() {
        if (badges.isEmpty() || accessPoints.isEmpty()) return;
        SimulatorOptionsResponse.BadgeOption badge = (SimulatorOptionsResponse.BadgeOption) spinnerBadges.getSelectedItem();
        SimulatorOptionsResponse.AccessPointOption ap = (SimulatorOptionsResponse.AccessPointOption) spinnerAccessPoints.getSelectedItem();
        String ts = etTimestamp.getText() != null ? etTimestamp.getText().toString().trim() : "";

        btnSimulate.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        repository.simulateAccess(badge.getId(), ap.getId(), selectedDirection, ts,
                new SimulatorRepository.RepoCallback<AccessSimulationResponse>() {
                    @Override
                    public void onSuccess(AccessSimulationResponse res) {
                        btnSimulate.setEnabled(true);
                        progressBar.setVisibility(View.GONE);
                        renderDecision(res);
                    }

                    @Override
                    public void onError(String message) {
                        btnSimulate.setEnabled(true);
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(SimulatorActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void renderDecision(AccessSimulationResponse res) {
        cardResult.setVisibility(View.VISIBLE);
        boolean ok = "autorise".equals(res.getResult());

        tvDecisionBanner.setText(ok ? R.string.sim_decision_authorized : R.string.sim_decision_refused);
        tvDecisionBanner.setBackgroundColor(ContextCompat.getColor(this, ok ? R.color.success_container : R.color.error_container));
        tvDecisionBanner.setTextColor(ContextCompat.getColor(this, ok ? R.color.success : R.color.error));

        StringBuilder details = new StringBuilder();
        details.append("Utilisateur : ").append(res.getUserNom()).append(" (").append(res.getBadgeId()).append(")\n");
        details.append("Bâtiment : ").append(res.getBuildingId()).append(" — ").append(res.getBuildingNom()).append('\n');
        details.append("Zone : ").append(res.getZoneNom()).append(" • Lecteur : ").append(res.getAccessPointId()).append('\n');
        details.append("Sens : ").append("entree".equals(res.getDirection()) ? "Entrée" : "Sortie").append('\n');
        details.append("Horodatage : ").append(DateFormatUtils.formatUtcDateTime(res.getTs()));
        if (res.getMotif() != null && !res.getMotif().trim().isEmpty()) {
            details.append("\nMotif du refus : ").append(translateMotif(res.getMotif()));
        }
        tvDecisionDetails.setText(details.toString());

        List<AlertItem> alerts = res.getAlertsCreated();
        if (alerts != null && !alerts.isEmpty()) {
            layoutAlertsCreated.setVisibility(View.VISIBLE);
            tvAlertsTitle.setText(getString(R.string.sim_alerts_triggered, alerts.size()));
            StringBuilder sb = new StringBuilder();
            for (AlertItem a : alerts) {
                sb.append("• [").append(AlertFormatUtils.getSeverityLabel(this, a.getSeverity())).append("] ")
                        .append(AlertFormatUtils.getTypeLabel(this, a.getType()))
                        .append(" : ").append(a.getDescription()).append('\n');
            }
            tvAlertsDesc.setText(sb.toString().trim());
        } else {
            layoutAlertsCreated.setVisibility(View.GONE);
        }
    }

    private String translateMotif(String motif) {
        switch (motif) {
            case "hors_horaire":
                return "Hors horaire autorisé";
            case "anti_passback":
                return "Anti-passback (deux passages consécutifs dans le même sens)";
            case "badge_perdu":
                return "Badge déclaré perdu";
            case "badge_revoque":
                return "Badge révoqué";
            case "badge_expire":
                return "Badge expiré";
            case "utilisateur_inactif":
                return "Compte utilisateur désactivé";
            case "jour_ferie":
                return "Bâtiment fermé (exception / jour férié)";
            case "aucune_regle":
                return "Aucune règle d'accès pour ce rôle";
            case "jour_non_autorise":
                return "Jour de la semaine non autorisé";
            case "niveau_zone_interdit":
                return "Niveau de sécurité de la zone non autorisé";
            case "point_acces_inactif":
                return "Lecteur hors service";
            default:
                return motif;
        }
    }
}
