package ma.emsi.campusacces.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.HashMap;
import java.util.Map;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.ConfigIaModel;
import ma.emsi.campusacces.data.repository.AdminRepository;

public class AdminThresholdsActivity extends AppCompatActivity {

    private AdminRepository repository;
    private ScrollView scrollContent;
    private ProgressBar progressBar;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    private TextInputEditText etWalkSpeed;
    private TextInputEditText etMaxRefus;
    private TextInputEditText etWindowMin;
    private TextInputEditText etZScore;
    private MaterialButton btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_thresholds);

        repository = new AdminRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        scrollContent = findViewById(R.id.scrollContent);
        progressBar = findViewById(R.id.progressBar);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        etWalkSpeed = findViewById(R.id.etWalkSpeed);
        etMaxRefus = findViewById(R.id.etMaxRefus);
        etWindowMin = findViewById(R.id.etWindowMin);
        etZScore = findViewById(R.id.etZScore);
        btnSave = findViewById(R.id.btnSave);

        findViewById(R.id.btnRetry).setOnClickListener(v -> loadConfig());
        btnSave.setOnClickListener(v -> saveConfig());

        loadConfig();
    }

    private void loadConfig() {
        scrollContent.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        repository.getConfigIa(new AdminRepository.RepoCallback<ConfigIaModel>() {
            @Override
            public void onSuccess(ConfigIaModel res) {
                progressBar.setVisibility(View.GONE);
                scrollContent.setVisibility(View.VISIBLE);
                if (res.getDoublePresence() != null) {
                    etWalkSpeed.setText(String.valueOf(res.getDoublePresence().getVitesseMarcheMS()));
                }
                if (res.getTentativesRepetees() != null) {
                    etMaxRefus.setText(String.valueOf(res.getTentativesRepetees().getMaxRefus()));
                    etWindowMin.setText(String.valueOf(res.getTentativesRepetees().getFenetreMin()));
                }
                if (res.getPicFrequentation() != null) {
                    etZScore.setText(String.valueOf(res.getPicFrequentation().getZScore()));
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

    private void saveConfig() {
        try {
            double speed = Double.parseDouble(etWalkSpeed.getText().toString().trim());
            int maxRefus = Integer.parseInt(etMaxRefus.getText().toString().trim());
            int windowMin = Integer.parseInt(etWindowMin.getText().toString().trim());
            double zScore = Double.parseDouble(etZScore.getText().toString().trim());

            if (speed <= 0 || maxRefus < 1 || windowMin < 1 || zScore <= 0) {
                Toast.makeText(this, R.string.error_invalid_numbers, Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> body = new HashMap<>();
            body.put("vitesse_marche_m_s", speed);
            body.put("max_refus", maxRefus);
            body.put("fenetre_min", windowMin);
            body.put("z_score", zScore);

            btnSave.setEnabled(false);
            progressBar.setVisibility(View.VISIBLE);
            repository.updateConfigIa(body, new AdminRepository.RepoCallback<ConfigIaModel>() {
                @Override
                public void onSuccess(ConfigIaModel result) {
                    btnSave.setEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(AdminThresholdsActivity.this, R.string.thresholds_saved, Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String message) {
                    btnSave.setEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(AdminThresholdsActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        } catch (Exception e) {
            Toast.makeText(this, R.string.error_invalid_numbers, Toast.LENGTH_SHORT).show();
        }
    }
}
