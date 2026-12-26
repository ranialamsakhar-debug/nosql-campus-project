package ma.emsi.campusacces.ui.alerts;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AlertItem;
import ma.emsi.campusacces.data.model.BasicResponse;
import ma.emsi.campusacces.data.repository.AlertRepository;
import ma.emsi.campusacces.util.AlertFormatUtils;
import ma.emsi.campusacces.util.DateFormatUtils;

public class AlertDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ALERT_ID = "extra_alert_id";

    private AlertRepository alertRepository;
    private String alertId;

    private ScrollView scrollContent;
    private ProgressBar progressBar;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    private TextView tvDetailType;
    private TextView tvDetailSeverity;
    private TextView tvDetailStatus;
    private TextView tvDetailDescription;
    private TextView tvDetailMeta;
    private LinearLayout layoutActions;
    private MaterialButton btnTreat;
    private MaterialButton btnIgnore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alert_detail);

        alertId = getIntent().getStringExtra(EXTRA_ALERT_ID);
        if (TextUtils.isEmpty(alertId)) {
            finish();
            return;
        }

        alertRepository = new AlertRepository(this);
        bindViews();
        setupToolbar();
        loadDetail();
    }

    private void bindViews() {
        scrollContent = findViewById(R.id.scrollContent);
        progressBar = findViewById(R.id.progressBar);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);
        MaterialButton btnRetry = findViewById(R.id.btnRetry);

        tvDetailType = findViewById(R.id.tvDetailType);
        tvDetailSeverity = findViewById(R.id.tvDetailSeverity);
        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailDescription = findViewById(R.id.tvDetailDescription);
        tvDetailMeta = findViewById(R.id.tvDetailMeta);
        layoutActions = findViewById(R.id.layoutActions);
        btnTreat = findViewById(R.id.btnTreat);
        btnIgnore = findViewById(R.id.btnIgnore);

        btnRetry.setOnClickListener(v -> loadDetail());
        btnTreat.setOnClickListener(v -> confirmUpdate("traitee",
                R.string.alert_confirm_treat_title, R.string.alert_confirm_treat_msg));
        btnIgnore.setOnClickListener(v -> confirmUpdate("ignoree",
                R.string.alert_confirm_ignore_title, R.string.alert_confirm_ignore_msg));
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadDetail() {
        scrollContent.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        alertRepository.getAlertById(alertId, new AlertRepository.RepoCallback<AlertItem>() {
            @Override
            public void onSuccess(AlertItem result) {
                progressBar.setVisibility(View.GONE);
                scrollContent.setVisibility(View.VISIBLE);
                renderAlert(result);
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void renderAlert(AlertItem alert) {
        tvDetailType.setText(AlertFormatUtils.getTypeLabel(this, alert.getType()));
        tvDetailDescription.setText(alert.getDescription() != null ? alert.getDescription() : "—");

        tvDetailSeverity.setText(AlertFormatUtils.getSeverityLabel(this, alert.getSeverity()));
        tvDetailSeverity.setBackgroundColor(ContextCompat.getColor(this, AlertFormatUtils.getSeverityBgColor(alert.getSeverity())));
        tvDetailSeverity.setTextColor(ContextCompat.getColor(this, AlertFormatUtils.getSeverityTextColor(alert.getSeverity())));

        tvDetailStatus.setText(AlertFormatUtils.getStatusLabel(this, alert.getStatus()));
        tvDetailStatus.setBackgroundColor(ContextCompat.getColor(this, AlertFormatUtils.getStatusBgColor(alert.getStatus())));
        tvDetailStatus.setTextColor(ContextCompat.getColor(this, AlertFormatUtils.getStatusTextColor(alert.getStatus())));

        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.alert_label_id)).append(" : ").append(nonEmpty(alert.getId())).append('\n');

        String userDisplay = alert.getUserNom() != null
                ? alert.getUserNom() + " (" + nonEmpty(alert.getUserId()) + ")"
                : nonEmpty(alert.getUserId());
        sb.append(getString(R.string.alert_label_user)).append(" : ").append(userDisplay).append('\n');
        sb.append(getString(R.string.alert_label_badge)).append(" : ").append(nonEmpty(alert.getBadgeId())).append('\n');

        String buildingDisplay = alert.getBuildingNom() != null
                ? alert.getBuildingId() + " — " + alert.getBuildingNom()
                : nonEmpty(alert.getBuildingId());
        sb.append(getString(R.string.alert_label_building)).append(" : ").append(buildingDisplay).append('\n');
        sb.append(getString(R.string.alert_label_date)).append(" : ")
                .append(DateFormatUtils.formatUtcDateTime(alert.getTimestamp())).append('\n');

        if (alert.getEventIds() != null && !alert.getEventIds().isEmpty()) {
            sb.append(getString(R.string.alert_label_events)).append(" : ")
                    .append(TextUtils.join(", ", alert.getEventIds())).append('\n');
        }
        if (alert.getHandledBy() != null) {
            String handlerDisplay = alert.getHandledByNom() != null
                    ? alert.getHandledByNom() + " (" + alert.getHandledBy() + ")"
                    : alert.getHandledBy();
            sb.append(getString(R.string.alert_label_handled_by)).append(" : ").append(handlerDisplay).append('\n');
        }
        if (alert.getHandledAt() != null) {
            sb.append(getString(R.string.alert_label_handled_at)).append(" : ")
                    .append(DateFormatUtils.formatUtcDateTime(alert.getHandledAt()));
        }
        tvDetailMeta.setText(sb.toString().trim());

        boolean isNew = "nouvelle".equals(alert.getStatus());
        layoutActions.setVisibility(View.VISIBLE);
        btnTreat.setEnabled(!"traitee".equals(alert.getStatus()));
        btnIgnore.setEnabled(!"ignoree".equals(alert.getStatus()));
        if (!isNew) {
            btnTreat.setVisibility("traitee".equals(alert.getStatus()) ? View.GONE : View.VISIBLE);
            btnIgnore.setVisibility("ignoree".equals(alert.getStatus()) ? View.GONE : View.VISIBLE);
        } else {
            btnTreat.setVisibility(View.VISIBLE);
            btnIgnore.setVisibility(View.VISIBLE);
        }
    }

    private void confirmUpdate(String targetStatus, int titleRes, int msgRes) {
        new AlertDialog.Builder(this)
                .setTitle(titleRes)
                .setMessage(msgRes)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_confirm, (dialog, which) -> applyStatusUpdate(targetStatus))
                .show();
    }

    private void applyStatusUpdate(String targetStatus) {
        btnTreat.setEnabled(false);
        btnIgnore.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        alertRepository.updateAlertStatus(alertId, targetStatus, new AlertRepository.RepoCallback<BasicResponse>() {
            @Override
            public void onSuccess(BasicResponse result) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(AlertDetailActivity.this, R.string.alert_updated_success, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                loadDetail();
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                btnTreat.setEnabled(true);
                btnIgnore.setEnabled(true);
                Toast.makeText(AlertDetailActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String nonEmpty(String value) {
        return (value == null || value.trim().isEmpty()) ? "—" : value;
    }
}
