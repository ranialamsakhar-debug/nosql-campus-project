package ma.emsi.campusacces.ui.history;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.BadgeItem;
import ma.emsi.campusacces.data.model.BasicResponse;
import ma.emsi.campusacces.data.model.ProfileResponse;
import ma.emsi.campusacces.data.model.UserProfile;
import ma.emsi.campusacces.data.repository.CampusUserRepository;
import ma.emsi.campusacces.util.RoleUtils;
import ma.emsi.campusacces.util.SessionManager;

public class ProfileBadgesActivity extends AppCompatActivity {

    private CampusUserRepository repository;
    private BadgesAdapter adapter;

    private SwipeRefreshLayout swipeRefresh;
    private LinearLayout layoutContent;
    private ProgressBar progressBar;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;
    private TextView tvProfileName;
    private TextView tvProfileDetails;
    private RecyclerView rvBadges;
    private TextView tvEmptyBadges;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_badges);

        repository = new CampusUserRepository(this);
        boolean allowLostReport = !RoleUtils.isVisitor(SessionManager.getInstance(this).getRole());

        bindViews(allowLostReport);
        setupToolbar();
        loadProfile(true);
    }

    private void bindViews(boolean allowLostReport) {
        swipeRefresh = findViewById(R.id.swipeRefresh);
        layoutContent = findViewById(R.id.layoutContent);
        progressBar = findViewById(R.id.progressBar);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileDetails = findViewById(R.id.tvProfileDetails);
        rvBadges = findViewById(R.id.rvBadges);
        tvEmptyBadges = findViewById(R.id.tvEmptyBadges);
        MaterialButton btnRetry = findViewById(R.id.btnRetry);

        adapter = new BadgesAdapter(allowLostReport, this::confirmReportLost);
        rvBadges.setLayoutManager(new LinearLayoutManager(this));
        rvBadges.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(() -> loadProfile(false));
        btnRetry.setOnClickListener(v -> loadProfile(true));
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadProfile(boolean showSpinner) {
        layoutError.setVisibility(View.GONE);
        if (showSpinner) {
            progressBar.setVisibility(View.VISIBLE);
        }

        repository.getProfile(new CampusUserRepository.RepoCallback<ProfileResponse>() {
            @Override
            public void onSuccess(ProfileResponse result) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                layoutContent.setVisibility(View.VISIBLE);
                renderProfile(result);
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                layoutContent.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void renderProfile(ProfileResponse data) {
        UserProfile u = data.getUser();
        if (u != null) {
            tvProfileName.setText((u.getPrenom() != null ? u.getPrenom() : "") + " " + (u.getNom() != null ? u.getNom() : ""));
            String details = "Identifiant : " + nonEmpty(u.getIdentifiant())
                    + "\nE-mail : " + nonEmpty(u.getEmail())
                    + "\nRôle : " + RoleUtils.getRoleLabel(this, u.getRole())
                    + "\nDépartement : " + nonEmpty(u.getDepartement())
                    + "\nVille : " + nonEmpty(u.getVille())
                    + "\nCompte : " + (u.isActif() ? "Actif" : "Désactivé");
            tvProfileDetails.setText(details);
        }

        if (data.getBadges() == null || data.getBadges().isEmpty()) {
            rvBadges.setVisibility(View.GONE);
            tvEmptyBadges.setVisibility(View.VISIBLE);
        } else {
            tvEmptyBadges.setVisibility(View.GONE);
            rvBadges.setVisibility(View.VISIBLE);
            adapter.setItems(data.getBadges());
        }
    }

    private void confirmReportLost(BadgeItem badge) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.badge_lost_confirm_title)
                .setMessage(getString(R.string.badge_lost_confirm_msg, badge.getId()))
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_confirm, (d, w) -> submitReportLost(badge.getId()))
                .show();
    }

    private void submitReportLost(String badgeId) {
        progressBar.setVisibility(View.VISIBLE);
        repository.reportBadgeLost(badgeId, new CampusUserRepository.RepoCallback<BasicResponse>() {
            @Override
            public void onSuccess(BasicResponse result) {
                Toast.makeText(ProfileBadgesActivity.this, R.string.badge_lost_success, Toast.LENGTH_SHORT).show();
                loadProfile(false);
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(ProfileBadgesActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String nonEmpty(String val) {
        return (val == null || val.trim().isEmpty()) ? "—" : val;
    }
}
