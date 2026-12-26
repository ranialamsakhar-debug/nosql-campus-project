package ma.emsi.campusacces.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.DashboardResponse;
import ma.emsi.campusacces.data.model.MonthlyReportResponse;
import ma.emsi.campusacces.data.repository.StatsRepository;
import ma.emsi.campusacces.util.AlertFormatUtils;

public class ReportsActivity extends AppCompatActivity {

    private StatsRepository repository;
    private String selectedMonth = "2026-12";

    private ScrollView scrollContent;
    private ProgressBar progressBar;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    private TextView tvReportTitle;
    private TextView tvReportSummary;
    private TextView tvReportMotifs;
    private TextView tvReportAlerts;
    private TextView tvReportBuildings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);

        repository = new StatsRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        scrollContent = findViewById(R.id.scrollContent);
        progressBar = findViewById(R.id.progressBar);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        tvReportTitle = findViewById(R.id.tvReportTitle);
        tvReportSummary = findViewById(R.id.tvReportSummary);
        tvReportMotifs = findViewById(R.id.tvReportMotifs);
        tvReportAlerts = findViewById(R.id.tvReportAlerts);
        tvReportBuildings = findViewById(R.id.tvReportBuildings);

        ChipGroup chipGroupMonth = findViewById(R.id.chipGroupMonth);
        chipGroupMonth.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            selectedMonth = checkedIds.get(0) == R.id.chipNov ? "2026-11" : "2026-12";
            loadReport();
        });

        findViewById(R.id.btnRetry).setOnClickListener(v -> loadReport());
        loadReport();
    }

    private void loadReport() {
        scrollContent.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        repository.getMonthlyReport(selectedMonth, new StatsRepository.RepoCallback<MonthlyReportResponse>() {
            @Override
            public void onSuccess(MonthlyReportResponse res) {
                progressBar.setVisibility(View.GONE);
                scrollContent.setVisibility(View.VISIBLE);
                render(res);
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void render(MonthlyReportResponse res) {
        tvReportTitle.setText("Rapport du mois " + res.getMois());
        String summary = "Passages autorisés : " + res.getTotalAutorises()
                + "\nPassages refusés : " + res.getTotalRefus()
                + " (" + res.getTauxRefusPct() + " %)"
                + "\nAlertes générées : " + res.getAlertsTotal();
        tvReportSummary.setText(summary);

        if (res.getRefusParMotif() == null || res.getRefusParMotif().isEmpty()) {
            tvReportMotifs.setText(R.string.report_empty_data);
        } else {
            StringBuilder sb = new StringBuilder();
            for (MonthlyReportResponse.MotifCount m : res.getRefusParMotif()) {
                sb.append("• ").append(m.getMotif()).append(" : ").append(m.getCount()).append('\n');
            }
            tvReportMotifs.setText(sb.toString().trim());
        }

        if (res.getAlertsParType() == null || res.getAlertsParType().isEmpty()) {
            tvReportAlerts.setText(R.string.report_empty_data);
        } else {
            StringBuilder sb = new StringBuilder();
            for (MonthlyReportResponse.TypeCount t : res.getAlertsParType()) {
                sb.append("• ").append(AlertFormatUtils.getTypeLabel(this, t.getType()))
                        .append(" : ").append(t.getCount()).append('\n');
            }
            if (res.getAlertsParSeverite() != null && !res.getAlertsParSeverite().isEmpty()) {
                sb.append("\nPar sévérité :\n");
                for (MonthlyReportResponse.SeverityCount s : res.getAlertsParSeverite()) {
                    sb.append("• ").append(AlertFormatUtils.getSeverityLabel(this, s.getSeverity()))
                            .append(" : ").append(s.getCount()).append('\n');
                }
            }
            tvReportAlerts.setText(sb.toString().trim());
        }

        if (res.getTopBuildings() == null || res.getTopBuildings().isEmpty()) {
            tvReportBuildings.setText(R.string.report_empty_data);
        } else {
            StringBuilder sb = new StringBuilder();
            for (DashboardResponse.BuildingCount b : res.getTopBuildings()) {
                sb.append("• ").append(b.getBuildingId()).append(" — ")
                        .append(b.getBuildingNom()).append(" : ").append(b.getTotal()).append(" passages\n");
            }
            tvReportBuildings.setText(sb.toString().trim());
        }
    }
}
