package ma.emsi.campusacces.ui.admin;

import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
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
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.AccessRuleItem;
import ma.emsi.campusacces.data.model.AdminBuildingItem;
import ma.emsi.campusacces.data.repository.AdminRepository;
import ma.emsi.campusacces.util.DateFormatUtils;
import ma.emsi.campusacces.util.RoleUtils;

public class AdminBuildingsRulesActivity extends AppCompatActivity {

    private static final List<String> LEVELS = Arrays.asList("public", "restreint", "critique");
    private static final List<String> ROLES = Arrays.asList("etudiant", "enseignant", "personnel", "visiteur", "security_agent", "admin");

    private AdminRepository repository;
    private AdminListAdapter adapter;
    private boolean showRulesTab = false;
    private final List<AdminBuildingItem> cachedBuildings = new ArrayList<>();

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
        toolbar.setTitle(R.string.admin_buildings_rules_title);
        toolbar.setNavigationOnClickListener(v -> finish());

        swipeRefresh = findViewById(R.id.swipeRefresh);
        rvItems = findViewById(R.id.rvItems);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        setupTabs();

        adapter = new AdminListAdapter(item -> {
            if (item.payload instanceof AdminBuildingItem) {
                showEditBuildingDialog((AdminBuildingItem) item.payload);
            } else if (item.payload instanceof AccessRuleItem) {
                showEditRuleDialog((AccessRuleItem) item.payload);
            }
        });
        rvItems.setLayoutManager(new LinearLayoutManager(this));
        rvItems.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fabAdd);
        fab.setVisibility(View.VISIBLE);
        fab.setOnClickListener(v -> {
            if (showRulesTab) showUpsertRuleDialog();
            else showCreateBuildingDialog();
        });

        swipeRefresh.setOnRefreshListener(() -> loadCurrentTab(false));
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadCurrentTab(true));

        loadCurrentTab(true);
    }

    private void setupTabs() {
        HorizontalScrollView scrollFilter = findViewById(R.id.scrollFilter);
        scrollFilter.setVisibility(View.VISIBLE);
        ChipGroup chipGroup = findViewById(R.id.chipGroupFilter);

        Chip chipBuildings = new Chip(this);
        chipBuildings.setId(View.generateViewId());
        chipBuildings.setText(R.string.tab_buildings);
        chipBuildings.setCheckable(true);
        chipBuildings.setChecked(true);

        Chip chipRules = new Chip(this);
        chipRules.setId(View.generateViewId());
        chipRules.setText(R.string.tab_rules);
        chipRules.setCheckable(true);

        chipGroup.addView(chipBuildings);
        chipGroup.addView(chipRules);

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            showRulesTab = checkedIds.get(0) == chipRules.getId();
            loadCurrentTab(true);
        });
    }

    private void loadCurrentTab(boolean showSpinner) {
        layoutError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        if (showSpinner) progressBar.setVisibility(View.VISIBLE);

        if (!showRulesTab) {
            repository.getBuildings(new AdminRepository.RepoCallback<List<AdminBuildingItem>>() {
                @Override
                public void onSuccess(List<AdminBuildingItem> result) {
                    progressBar.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    cachedBuildings.clear();
                    List<AdminListAdapter.RowItem> rows = new ArrayList<>();
                    if (result != null) {
                        cachedBuildings.addAll(result);
                        for (AdminBuildingItem b : result) {
                            String h = b.getHoraires() != null
                                    ? b.getHoraires().getDebut() + " – " + b.getHoraires().getFin()
                                    : "—";
                            String sub = "Horaires : " + h + " • Capacité : " + b.getCapacite()
                                    + (b.getVille() != null ? " • " + b.getVille() : "");
                            rows.add(new AdminListAdapter.RowItem(
                                    b.getId() + " — " + b.getNom(),
                                    b.getNiveauSecurite() != null ? b.getNiveauSecurite().toUpperCase() : "PUBLIC",
                                    R.color.primary_container,
                                    R.color.primary_dark,
                                    sub,
                                    b
                            ));
                        }
                    }
                    renderRows(rows);
                }

                @Override
                public void onError(String message) {
                    showLoadError(message);
                }
            });
        } else {
            repository.getRules(new AdminRepository.RepoCallback<List<AccessRuleItem>>() {
                @Override
                public void onSuccess(List<AccessRuleItem> result) {
                    progressBar.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    List<AdminListAdapter.RowItem> rows = new ArrayList<>();
                    if (result != null) {
                        for (AccessRuleItem r : result) {
                            String plage = (r.getPlages() != null && !r.getPlages().isEmpty())
                                    ? r.getPlages().get(0).getDebut() + " – " + r.getPlages().get(0).getFin()
                                    : "—";
                            String zones = r.getNiveauxZone() != null ? TextUtils.join(", ", r.getNiveauxZone()) : "public";
                            String title = RoleUtils.getRoleLabel(AdminBuildingsRulesActivity.this, r.getRole())
                                    + " → " + r.getBuildingId();
                            String sub = (r.getBuildingNom() != null ? r.getBuildingNom() + "\n" : "")
                                    + "Horaires : " + plage + " • Jours : " + DateFormatUtils.formatDays(r.getJours())
                                    + "\nZones : " + zones;
                            rows.add(new AdminListAdapter.RowItem(
                                    title,
                                    r.isActif() ? "ACTIVE" : "INACTIVE",
                                    r.isActif() ? R.color.success_container : R.color.error_container,
                                    r.isActif() ? R.color.success : R.color.error,
                                    sub,
                                    r
                            ));
                        }
                    }
                    renderRows(rows);
                }

                @Override
                public void onError(String message) {
                    showLoadError(message);
                }
            });
        }
    }

    private void renderRows(List<AdminListAdapter.RowItem> rows) {
        adapter.setItems(rows);
        if (rows.isEmpty()) {
            rvItems.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            rvItems.setVisibility(View.VISIBLE);
        }
    }

    private void showLoadError(String message) {
        progressBar.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(false);
        rvItems.setVisibility(View.GONE);
        tvErrorMsg.setText(message);
        layoutError.setVisibility(View.VISIBLE);
    }

    private void showCreateBuildingDialog() {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 24, 48, 12);

        EditText etCode = addInput(ll, "Code (ex: BAT22)", InputType.TYPE_CLASS_TEXT);
        EditText etNom = addInput(ll, "Nom du bâtiment", InputType.TYPE_CLASS_TEXT);
        EditText etCap = addInput(ll, "Capacité", InputType.TYPE_CLASS_NUMBER);
        etCap.setText("60");
        EditText etDebut = addInput(ll, "Ouverture (HH:MM)", InputType.TYPE_CLASS_TEXT);
        etDebut.setText("07:00");
        EditText etFin = addInput(ll, "Fermeture (HH:MM)", InputType.TYPE_CLASS_TEXT);
        etFin.setText("21:00");

        Spinner spLevel = new Spinner(this);
        spLevel.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, LEVELS));
        ll.addView(spLevel);

        new AlertDialog.Builder(this)
                .setTitle("Nouveau bâtiment")
                .setView(ll)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton("Créer", (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("_id", etCode.getText().toString().trim());
                    body.put("nom", etNom.getText().toString().trim());
                    body.put("niveau_securite", spLevel.getSelectedItem());
                    body.put("debut", etDebut.getText().toString().trim());
                    body.put("fin", etFin.getText().toString().trim());
                    try {
                        body.put("capacite", Integer.parseInt(etCap.getText().toString().trim()));
                    } catch (Exception ignored) {
                    }
                    repository.createBuilding(body, new AdminRepository.RepoCallback<AdminBuildingItem>() {
                        @Override
                        public void onSuccess(AdminBuildingItem result) {
                            Toast.makeText(AdminBuildingsRulesActivity.this, "Bâtiment créé.", Toast.LENGTH_SHORT).show();
                            loadCurrentTab(false);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(AdminBuildingsRulesActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .show();
    }

    private void showEditBuildingDialog(AdminBuildingItem b) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 24, 48, 12);

        EditText etNom = addInput(ll, "Nom", InputType.TYPE_CLASS_TEXT);
        etNom.setText(b.getNom());
        EditText etCap = addInput(ll, "Capacité", InputType.TYPE_CLASS_NUMBER);
        etCap.setText(String.valueOf(b.getCapacite()));
        EditText etDebut = addInput(ll, "Ouverture (HH:MM)", InputType.TYPE_CLASS_TEXT);
        etDebut.setText(b.getHoraires() != null ? b.getHoraires().getDebut() : "07:00");
        EditText etFin = addInput(ll, "Fermeture (HH:MM)", InputType.TYPE_CLASS_TEXT);
        etFin.setText(b.getHoraires() != null ? b.getHoraires().getFin() : "21:00");

        Spinner spLevel = new Spinner(this);
        spLevel.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, LEVELS));
        int idx = LEVELS.indexOf(b.getNiveauSecurite());
        if (idx >= 0) spLevel.setSelection(idx);
        ll.addView(spLevel);

        new AlertDialog.Builder(this)
                .setTitle("Modifier " + b.getId())
                .setView(ll)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("nom", etNom.getText().toString().trim());
                    body.put("niveau_securite", spLevel.getSelectedItem());
                    body.put("debut", etDebut.getText().toString().trim());
                    body.put("fin", etFin.getText().toString().trim());
                    try {
                        body.put("capacite", Integer.parseInt(etCap.getText().toString().trim()));
                    } catch (Exception ignored) {
                    }
                    repository.updateBuilding(b.getId(), body, new AdminRepository.RepoCallback<AdminBuildingItem>() {
                        @Override
                        public void onSuccess(AdminBuildingItem result) {
                            Toast.makeText(AdminBuildingsRulesActivity.this, "Bâtiment mis à jour.", Toast.LENGTH_SHORT).show();
                            loadCurrentTab(false);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(AdminBuildingsRulesActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .show();
    }

    private void showUpsertRuleDialog() {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 24, 48, 12);

        Spinner spRole = new Spinner(this);
        spRole.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, ROLES));
        ll.addView(spRole);

        List<String> bIds = new ArrayList<>();
        for (AdminBuildingItem b : cachedBuildings) bIds.add(b.getId());
        if (bIds.isEmpty()) bIds.add("BAT01");
        Spinner spBuilding = new Spinner(this);
        spBuilding.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, bIds));
        ll.addView(spBuilding);

        EditText etDebut = addInput(ll, "Début (HH:MM)", InputType.TYPE_CLASS_TEXT);
        etDebut.setText("07:00");
        EditText etFin = addInput(ll, "Fin (HH:MM)", InputType.TYPE_CLASS_TEXT);
        etFin.setText("21:00");

        new AlertDialog.Builder(this)
                .setTitle("Créer / Mettre à jour une règle")
                .setView(ll)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("role", spRole.getSelectedItem());
                    body.put("building_id", spBuilding.getSelectedItem());
                    body.put("debut", etDebut.getText().toString().trim());
                    body.put("fin", etFin.getText().toString().trim());
                    body.put("jours", Arrays.asList(1, 2, 3, 4, 5, 6));
                    body.put("niveaux_zone", Arrays.asList("public", "restreint"));
                    body.put("actif", true);

                    repository.upsertRule(body, new AdminRepository.RepoCallback<AccessRuleItem>() {
                        @Override
                        public void onSuccess(AccessRuleItem result) {
                            Toast.makeText(AdminBuildingsRulesActivity.this, "Règle enregistrée (sync Neo4j OK).", Toast.LENGTH_SHORT).show();
                            loadCurrentTab(false);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(AdminBuildingsRulesActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .show();
    }

    private void showEditRuleDialog(AccessRuleItem rule) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 24, 48, 12);

        String dInit = (rule.getPlages() != null && !rule.getPlages().isEmpty()) ? rule.getPlages().get(0).getDebut() : "07:00";
        String fInit = (rule.getPlages() != null && !rule.getPlages().isEmpty()) ? rule.getPlages().get(0).getFin() : "21:00";

        EditText etDebut = addInput(ll, "Début (HH:MM)", InputType.TYPE_CLASS_TEXT);
        etDebut.setText(dInit);
        EditText etFin = addInput(ll, "Fin (HH:MM)", InputType.TYPE_CLASS_TEXT);
        etFin.setText(fInit);

        CheckBox cbActif = new CheckBox(this);
        cbActif.setText("Règle active");
        cbActif.setChecked(rule.isActif());
        ll.addView(cbActif);

        new AlertDialog.Builder(this)
                .setTitle("Règle " + rule.getId())
                .setView(ll)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("debut", etDebut.getText().toString().trim());
                    body.put("fin", etFin.getText().toString().trim());
                    body.put("actif", cbActif.isChecked());
                    repository.updateRule(rule.getId(), body, new AdminRepository.RepoCallback<AccessRuleItem>() {
                        @Override
                        public void onSuccess(AccessRuleItem result) {
                            Toast.makeText(AdminBuildingsRulesActivity.this, "Règle mise à jour.", Toast.LENGTH_SHORT).show();
                            loadCurrentTab(false);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(AdminBuildingsRulesActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .show();
    }

    private EditText addInput(LinearLayout parent, String hint, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setInputType(inputType);
        parent.addView(et);
        return et;
    }
}
