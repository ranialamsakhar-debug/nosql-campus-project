package ma.emsi.campusacces.ui.admin;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AdminBadgeItem;
import ma.emsi.campusacces.data.model.UserProfile;
import ma.emsi.campusacces.data.repository.AdminRepository;
import ma.emsi.campusacces.util.DateFormatUtils;

public class AdminBadgesActivity extends AppCompatActivity {

    private static final List<String> TYPES = Arrays.asList("principal", "secours", "temporaire");
    private static final List<String> STATUSES = Arrays.asList("actif", "perdu", "revoque");

    private AdminRepository repository;
    private AdminListAdapter adapter;
    private final List<UserProfile> cachedUsers = new ArrayList<>();

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView rvItems;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private LinearLayout layoutError;
    private TextView tvErrorMsg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_list);

        repository = new AdminRepository(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.admin_badges_title);
        toolbar.setNavigationOnClickListener(v -> finish());

        swipeRefresh = findViewById(R.id.swipeRefresh);
        rvItems = findViewById(R.id.rvItems);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        adapter = new AdminListAdapter(item -> showBadgeActionDialog((AdminBadgeItem) item.payload));
        rvItems.setLayoutManager(new LinearLayoutManager(this));
        rvItems.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fabAdd);
        fab.setVisibility(View.VISIBLE);
        fab.setOnClickListener(v -> showCreateBadgeDialog());

        swipeRefresh.setOnRefreshListener(() -> loadBadges(false));
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadBadges(true));

        loadUsersCache();
        loadBadges(true);
    }

    private void loadUsersCache() {
        repository.getUsers(new AdminRepository.RepoCallback<List<UserProfile>>() {
            @Override
            public void onSuccess(List<UserProfile> result) {
                cachedUsers.clear();
                if (result != null) cachedUsers.addAll(result);
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void loadBadges(boolean showSpinner) {
        layoutError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        if (showSpinner) progressBar.setVisibility(View.VISIBLE);

        repository.getBadges(new AdminRepository.RepoCallback<List<AdminBadgeItem>>() {
            @Override
            public void onSuccess(List<AdminBadgeItem> result) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                List<AdminListAdapter.RowItem> rows = new ArrayList<>();
                if (result != null) {
                    for (AdminBadgeItem b : result) {
                        int bg = "actif".equals(b.getStatut()) ? R.color.success_container
                                : ("perdu".equals(b.getStatut()) ? R.color.error_container : R.color.border_subtle);
                        int fg = "actif".equals(b.getStatut()) ? R.color.success
                                : ("perdu".equals(b.getStatut()) ? R.color.error : R.color.text_secondary);
                        String title = b.getId() + " — " + (b.getUserNom() != null ? b.getUserNom() : b.getUserId());
                        String sub = "Type : " + b.getType()
                                + " • Expire : " + DateFormatUtils.formatUtcDateOnly(b.getDateExpiration());
                        rows.add(new AdminListAdapter.RowItem(title, b.getStatut().toUpperCase(), bg, fg, sub, b));
                    }
                }
                adapter.setItems(rows);
                if (rows.isEmpty()) {
                    rvItems.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                } else {
                    rvItems.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                rvItems.setVisibility(View.GONE);
                tvErrorMsg.setText(message);
                layoutError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void showCreateBadgeDialog() {
        if (cachedUsers.isEmpty()) {
            Toast.makeText(this, "Chargement des utilisateurs en cours…", Toast.LENGTH_SHORT).show();
            loadUsersCache();
            return;
        }
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 24, 48, 12);

        List<String> userLabels = new ArrayList<>();
        for (UserProfile u : cachedUsers) {
            userLabels.add(u.getId() + " — " + u.getPrenom() + " " + u.getNom() + " (" + u.getRole() + ")");
        }
        Spinner spUser = new Spinner(this);
        spUser.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, userLabels));
        ll.addView(spUser);

        Spinner spType = new Spinner(this);
        spType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, TYPES));
        ll.addView(spType);

        EditText etDays = new EditText(this);
        etDays.setHint("Durée de validité (jours, ex: 365 ou 7)");
        etDays.setInputType(InputType.TYPE_CLASS_NUMBER);
        etDays.setText("365");
        ll.addView(etDays);

        new AlertDialog.Builder(this)
                .setTitle("Émettre un badge")
                .setView(ll)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton("Émettre", (d, w) -> {
                    UserProfile selectedUser = cachedUsers.get(spUser.getSelectedItemPosition());
                    String type = (String) spType.getSelectedItem();
                    int days = 365;
                    try {
                        days = Integer.parseInt(etDays.getText().toString().trim());
                    } catch (Exception ignored) {
                    }
                    Map<String, Object> body = new HashMap<>();
                    body.put("user_id", selectedUser.getId());
                    body.put("type", type);
                    body.put("jours_validite", days);

                    repository.createBadge(body, new AdminRepository.RepoCallback<AdminBadgeItem>() {
                        @Override
                        public void onSuccess(AdminBadgeItem result) {
                            Toast.makeText(AdminBadgesActivity.this, "Badge " + result.getId() + " créé.", Toast.LENGTH_SHORT).show();
                            loadBadges(false);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(AdminBadgesActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .show();
    }

    private void showBadgeActionDialog(AdminBadgeItem badge) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 24, 48, 12);

        Spinner spStatus = new Spinner(this);
        spStatus.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, STATUSES));
        int idx = STATUSES.indexOf(badge.getStatut());
        if (idx >= 0) spStatus.setSelection(idx);
        ll.addView(spStatus);

        new AlertDialog.Builder(this)
                .setTitle("Badge " + badge.getId())
                .setView(ll)
                .setNegativeButton(R.string.btn_cancel, null)
                .setNeutralButton("Remplacer", (d, w) -> repository.replaceBadge(badge.getId(),
                        new AdminRepository.RepoCallback<AdminBadgeItem>() {
                            @Override
                            public void onSuccess(AdminBadgeItem result) {
                                Toast.makeText(AdminBadgesActivity.this, "Remplacé par " + result.getId(), Toast.LENGTH_SHORT).show();
                                loadBadges(false);
                            }

                            @Override
                            public void onError(String message) {
                                Toast.makeText(AdminBadgesActivity.this, message, Toast.LENGTH_LONG).show();
                            }
                        }))
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("statut", spStatus.getSelectedItem());
                    repository.updateBadge(badge.getId(), body, new AdminRepository.RepoCallback<AdminBadgeItem>() {
                        @Override
                        public void onSuccess(AdminBadgeItem result) {
                            Toast.makeText(AdminBadgesActivity.this, "Statut du badge mis à jour.", Toast.LENGTH_SHORT).show();
                            loadBadges(false);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(AdminBadgesActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .show();
    }
}
