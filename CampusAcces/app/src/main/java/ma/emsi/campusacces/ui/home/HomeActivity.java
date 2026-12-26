package ma.emsi.campusacces.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.DashboardResponse;
import ma.emsi.campusacces.data.repository.AuthRepository;
import ma.emsi.campusacces.data.repository.StatsRepository;
import ma.emsi.campusacces.ui.admin.AdminBadgesActivity;
import ma.emsi.campusacces.ui.admin.AdminBuildingsRulesActivity;
import ma.emsi.campusacces.ui.admin.AdminThresholdsActivity;
import ma.emsi.campusacces.ui.admin.AdminUsersActivity;
import ma.emsi.campusacces.ui.admin.AuditLogsActivity;
import ma.emsi.campusacces.ui.admin.ReportsActivity;
import ma.emsi.campusacces.ui.alerts.AlertsActivity;
import ma.emsi.campusacces.ui.auth.LoginActivity;
import ma.emsi.campusacces.ui.history.AccessRequestsActivity;
import ma.emsi.campusacces.ui.history.HistoryActivity;
import ma.emsi.campusacces.ui.history.MyBuildingsActivity;
import ma.emsi.campusacces.ui.history.ProfileBadgesActivity;
import ma.emsi.campusacces.ui.simulator.EvacuationActivity;
import ma.emsi.campusacces.ui.simulator.SimulatorActivity;
import ma.emsi.campusacces.util.RoleUtils;
import ma.emsi.campusacces.util.SessionManager;

public class HomeActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private AuthRepository authRepository;
    private StatsRepository statsRepository;

    private TextView tvWelcome;
    private TextView tvUserMeta;
    private Chip chipRole;
    private MaterialCardView cardCriticalBanner;
    private TextView tvCriticalBanner;
    private RecyclerView rvHomeActions;
    private TextView tvEmptyModules;
    private ProgressBar progressHome;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        sessionManager = SessionManager.getInstance(this);
        if (!sessionManager.isTokenValidLocally()) {
            redirectToLogin();
            return;
        }

        authRepository = new AuthRepository(this);
        statsRepository = new StatsRepository(this);
        bindViews();
        setupToolbar();
        renderUserHeader();
        loadRoleModules();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (RoleUtils.isStaff(sessionManager.getRole())) {
            refreshCriticalAlertBanner();
        }
    }

    private void refreshCriticalAlertBanner() {
        statsRepository.getDashboard(new StatsRepository.RepoCallback<DashboardResponse>() {
            @Override
            public void onSuccess(DashboardResponse res) {
                int crit = res.getAlertsSummary() != null ? res.getAlertsSummary().getCritiqueNouvelle() : 0;
                if (crit > 0) {
                    tvCriticalBanner.setText(getString(R.string.critical_banner_msg, crit));
                    cardCriticalBanner.setVisibility(View.VISIBLE);
                } else {
                    cardCriticalBanner.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                // Silencieux sur la bannière d'accueil
            }
        });
    }

    private void bindViews() {
        tvWelcome = findViewById(R.id.tvWelcome);
        tvUserMeta = findViewById(R.id.tvUserMeta);
        chipRole = findViewById(R.id.chipRole);
        cardCriticalBanner = findViewById(R.id.cardCriticalBanner);
        tvCriticalBanner = findViewById(R.id.tvCriticalBanner);
        cardCriticalBanner.setOnClickListener(v -> startActivity(new Intent(this, AlertsActivity.class)));
        rvHomeActions = findViewById(R.id.rvHomeActions);
        tvEmptyModules = findViewById(R.id.tvEmptyModules);
        progressHome = findViewById(R.id.progressHome);
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_logout) {
                confirmLogout();
                return true;
            }
            return false;
        });
    }

    private void renderUserHeader() {
        String nom = sessionManager.getNom();
        String email = sessionManager.getEmail();
        String dept = sessionManager.getDepartement();
        String role = sessionManager.getRole();

        tvWelcome.setText(getString(R.string.home_welcome, nom));
        String meta = dept != null && !dept.isEmpty() ? email + " • " + dept : email;
        tvUserMeta.setText(meta);
        chipRole.setText(RoleUtils.getRoleLabel(this, role));
    }

    private void loadRoleModules() {
        List<HomeAction> actions = buildActionsForRole(sessionManager.getRole());
        if (actions.isEmpty()) {
            rvHomeActions.setVisibility(View.GONE);
            tvEmptyModules.setVisibility(View.VISIBLE);
            return;
        }

        tvEmptyModules.setVisibility(View.GONE);
        rvHomeActions.setVisibility(View.VISIBLE);
        rvHomeActions.setLayoutManager(new LinearLayoutManager(this));
        rvHomeActions.setAdapter(new HomeMenuAdapter(actions, this::handleActionClick));
    }

    private List<HomeAction> buildActionsForRole(String role) {
        List<HomeAction> list = new ArrayList<>();

        if (RoleUtils.isSecurity(role)) {
            list.add(new HomeAction(HomeAction.ACTION_DASHBOARD,
                    getString(R.string.mod_dashboard_title), getString(R.string.mod_dashboard_desc), R.drawable.ic_mod_dashboard));
            list.add(new HomeAction(HomeAction.ACTION_ALERTS,
                    getString(R.string.mod_alerts_title), getString(R.string.mod_alerts_desc), R.drawable.ic_mod_simulator));
            list.add(new HomeAction(HomeAction.ACTION_SEARCH_LOGS,
                    getString(R.string.mod_search_logs_title), getString(R.string.mod_search_logs_desc), R.drawable.ic_mod_history));
            list.add(new HomeAction(HomeAction.ACTION_EVACUATION,
                    getString(R.string.mod_evacuation_title), getString(R.string.mod_evacuation_desc), R.drawable.ic_mod_evacuation));
            list.add(new HomeAction(HomeAction.ACTION_SIMULATOR,
                    getString(R.string.mod_simulator_title), getString(R.string.mod_simulator_desc), R.drawable.ic_simulator));
            return list;
        }

        if (RoleUtils.isAdmin(role)) {
            list.add(new HomeAction(HomeAction.ACTION_DASHBOARD,
                    getString(R.string.mod_dashboard_title), getString(R.string.mod_dashboard_desc), R.drawable.ic_mod_dashboard));
            list.add(new HomeAction(HomeAction.ACTION_ALERTS,
                    getString(R.string.mod_alerts_title), getString(R.string.mod_alerts_desc), R.drawable.ic_mod_simulator));
            list.add(new HomeAction(HomeAction.ACTION_ADMIN_USERS,
                    getString(R.string.mod_admin_users_title), getString(R.string.mod_admin_users_desc), R.drawable.ic_mod_admin));
            list.add(new HomeAction(HomeAction.ACTION_ADMIN_BADGES,
                    getString(R.string.mod_admin_badges_title), getString(R.string.mod_admin_badges_desc), R.drawable.ic_mod_alerts));
            list.add(new HomeAction(HomeAction.ACTION_ADMIN_BUILDINGS,
                    getString(R.string.mod_admin_buildings_title), getString(R.string.mod_admin_buildings_desc), R.drawable.ic_mod_badge));
            list.add(new HomeAction(HomeAction.ACTION_ADMIN_THRESHOLDS,
                    getString(R.string.mod_admin_thresholds_title), getString(R.string.mod_admin_thresholds_desc), R.drawable.ic_mod_admin));
            list.add(new HomeAction(HomeAction.ACTION_SIMULATOR,
                    getString(R.string.mod_simulator_title), getString(R.string.mod_simulator_desc), R.drawable.ic_simulator));
            list.add(new HomeAction(HomeAction.ACTION_ADMIN_REPORTS,
                    getString(R.string.mod_admin_reports_title), getString(R.string.mod_admin_reports_desc), R.drawable.ic_mod_dashboard));
            list.add(new HomeAction(HomeAction.ACTION_REVIEW_REQUESTS,
                    getString(R.string.mod_review_requests_title), getString(R.string.mod_review_requests_desc), R.drawable.ic_mod_simulator));
            list.add(new HomeAction(HomeAction.ACTION_AUDIT,
                    getString(R.string.mod_audit_title), getString(R.string.mod_audit_desc), R.drawable.ic_mod_history));
            return list;
        }

        if (RoleUtils.ROLE_RESPONSABLE_DEPT.equals(role)) {
            list.add(new HomeAction(HomeAction.ACTION_REVIEW_REQUESTS,
                    getString(R.string.mod_review_requests_title), getString(R.string.mod_review_requests_desc), R.drawable.ic_mod_simulator));
            list.add(new HomeAction(HomeAction.ACTION_PROFILE_BADGES,
                    getString(R.string.mod_profile_badges_title), getString(R.string.mod_profile_badges_desc), R.drawable.ic_mod_alerts));
            list.add(new HomeAction(HomeAction.ACTION_MY_BUILDINGS,
                    getString(R.string.mod_my_buildings_title), getString(R.string.mod_my_buildings_desc), R.drawable.ic_mod_badge));
            list.add(new HomeAction(HomeAction.ACTION_MY_HISTORY,
                    getString(R.string.mod_history_title), getString(R.string.mod_history_desc), R.drawable.ic_mod_history));
            return list;
        }

        if (RoleUtils.ROLE_AUDITEUR.equals(role)) {
            list.add(new HomeAction(HomeAction.ACTION_AUDIT,
                    getString(R.string.mod_audit_title), getString(R.string.mod_audit_desc), R.drawable.ic_mod_history));
            return list;
        }

        if (RoleUtils.isVisitor(role)) {
            list.add(new HomeAction(HomeAction.ACTION_PROFILE_BADGES,
                    getString(R.string.mod_temp_badge_title), getString(R.string.mod_temp_badge_desc), R.drawable.ic_mod_alerts));
            list.add(new HomeAction(HomeAction.ACTION_MY_BUILDINGS,
                    getString(R.string.mod_my_buildings_title), getString(R.string.mod_my_buildings_desc), R.drawable.ic_mod_badge));
            list.add(new HomeAction(HomeAction.ACTION_MY_HISTORY,
                    getString(R.string.mod_history_title), getString(R.string.mod_history_desc), R.drawable.ic_mod_history));
            return list;
        }

        // Porteur de badge : etudiant, enseignant, personnel, responsable_departement
        list.add(new HomeAction(HomeAction.ACTION_PROFILE_BADGES,
                getString(R.string.mod_profile_badges_title), getString(R.string.mod_profile_badges_desc), R.drawable.ic_mod_alerts));
        list.add(new HomeAction(HomeAction.ACTION_MY_BUILDINGS,
                getString(R.string.mod_my_buildings_title), getString(R.string.mod_my_buildings_desc), R.drawable.ic_mod_badge));
        list.add(new HomeAction(HomeAction.ACTION_MY_HISTORY,
                getString(R.string.mod_history_title), getString(R.string.mod_history_desc), R.drawable.ic_mod_history));
        list.add(new HomeAction(HomeAction.ACTION_ACCESS_REQUEST,
                getString(R.string.mod_access_request_title), getString(R.string.mod_access_request_desc), R.drawable.ic_mod_simulator));
        return list;
    }

    private void handleActionClick(HomeAction action) {
        String id = action.getId();
        if (HomeAction.ACTION_ALERTS.equals(id)) {
            startActivity(new Intent(this, AlertsActivity.class));
            return;
        }
        if (HomeAction.ACTION_PROFILE_BADGES.equals(id)) {
            startActivity(new Intent(this, ProfileBadgesActivity.class));
            return;
        }
        if (HomeAction.ACTION_MY_BUILDINGS.equals(id)) {
            startActivity(new Intent(this, MyBuildingsActivity.class));
            return;
        }
        if (HomeAction.ACTION_MY_HISTORY.equals(id)) {
            startActivity(new Intent(this, HistoryActivity.class));
            return;
        }
        if (HomeAction.ACTION_SEARCH_LOGS.equals(id)) {
            Intent intent = new Intent(this, HistoryActivity.class);
            intent.putExtra(HistoryActivity.EXTRA_STAFF_SEARCH, true);
            startActivity(intent);
            return;
        }
        if (HomeAction.ACTION_ACCESS_REQUEST.equals(id)) {
            startActivity(new Intent(this, AccessRequestsActivity.class));
            return;
        }
        if (HomeAction.ACTION_SIMULATOR.equals(id)) {
            startActivity(new Intent(this, SimulatorActivity.class));
            return;
        }
        if (HomeAction.ACTION_EVACUATION.equals(id)) {
            startActivity(new Intent(this, EvacuationActivity.class));
            return;
        }
        if (HomeAction.ACTION_ADMIN_USERS.equals(id)) {
            startActivity(new Intent(this, AdminUsersActivity.class));
            return;
        }
        if (HomeAction.ACTION_ADMIN_BADGES.equals(id)) {
            startActivity(new Intent(this, AdminBadgesActivity.class));
            return;
        }
        if (HomeAction.ACTION_ADMIN_BUILDINGS.equals(id)) {
            startActivity(new Intent(this, AdminBuildingsRulesActivity.class));
            return;
        }
        if (HomeAction.ACTION_ADMIN_THRESHOLDS.equals(id)) {
            startActivity(new Intent(this, AdminThresholdsActivity.class));
            return;
        }
        if (HomeAction.ACTION_AUDIT.equals(id)) {
            startActivity(new Intent(this, AuditLogsActivity.class));
            return;
        }
        if (HomeAction.ACTION_REVIEW_REQUESTS.equals(id)) {
            Intent intent = new Intent(this, AccessRequestsActivity.class);
            intent.putExtra(AccessRequestsActivity.EXTRA_REVIEW_MODE, true);
            startActivity(intent);
            return;
        }
        if (HomeAction.ACTION_DASHBOARD.equals(id)) {
            startActivity(new Intent(this, DashboardActivity.class));
            return;
        }
        if (HomeAction.ACTION_ADMIN_REPORTS.equals(id)) {
            startActivity(new Intent(this, ReportsActivity.class));
            return;
        }
        Toast.makeText(this, getString(R.string.module_coming_soon, action.getTitle()), Toast.LENGTH_SHORT).show();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_confirm, (dialog, which) -> performLogout())
                .show();
    }

    private void performLogout() {
        progressHome.setVisibility(View.VISIBLE);
        authRepository.logout(() -> {
            progressHome.setVisibility(View.GONE);
            redirectToLogin();
        });
    }

    private void redirectToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
