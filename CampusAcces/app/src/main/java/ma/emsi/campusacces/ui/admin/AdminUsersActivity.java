package ma.emsi.campusacces.ui.admin;

import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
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
import ma.emsi.campusacces.data.model.UserProfile;
import ma.emsi.campusacces.data.repository.AdminRepository;
import ma.emsi.campusacces.util.RoleUtils;

public class AdminUsersActivity extends AppCompatActivity {

    private static final List<String> ROLES = Arrays.asList(
            "etudiant", "enseignant", "personnel", "visiteur",
            "security_agent", "admin", "responsable_departement", "auditeur"
    );

    private AdminRepository repository;
    private AdminListAdapter adapter;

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
        toolbar.setTitle(R.string.admin_users_title);
        toolbar.setNavigationOnClickListener(v -> finish());

        swipeRefresh = findViewById(R.id.swipeRefresh);
        rvItems = findViewById(R.id.rvItems);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMsg = findViewById(R.id.tvErrorMsg);

        adapter = new AdminListAdapter(item -> showEditDialog((UserProfile) item.payload));
        rvItems.setLayoutManager(new LinearLayoutManager(this));
        rvItems.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fabAdd);
        fab.setVisibility(View.VISIBLE);
        fab.setOnClickListener(v -> showCreateDialog());

        swipeRefresh.setOnRefreshListener(() -> loadUsers(false));
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadUsers(true));

        loadUsers(true);
    }

    private void loadUsers(boolean showSpinner) {
        layoutError.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        if (showSpinner) progressBar.setVisibility(View.VISIBLE);

        repository.getUsers(new AdminRepository.RepoCallback<List<UserProfile>>() {
            @Override
            public void onSuccess(List<UserProfile> result) {
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                List<AdminListAdapter.RowItem> rows = new ArrayList<>();
                if (result != null) {
                    for (UserProfile u : result) {
                        String title = u.getPrenom() + " " + u.getNom() + " (" + u.getId() + ")";
                        String badge = u.isActif() ? "ACTIF" : "INACTIF";
                        int bg = u.isActif() ? R.color.success_container : R.color.error_container;
                        int fg = u.isActif() ? R.color.success : R.color.error;
                        String sub = u.getEmail()
                                + "\nRôle : " + RoleUtils.getRoleLabel(AdminUsersActivity.this, u.getRole())
                                + (u.getDepartement() != null && !u.getDepartement().isEmpty() ? " • " + u.getDepartement() : "");
                        rows.add(new AdminListAdapter.RowItem(title, badge, bg, fg, sub, u));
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

    private void showCreateDialog() {
        LinearLayout container = buildDialogContainer();
        EditText etPrenom = addInput(container, "Prénom", InputType.TYPE_CLASS_TEXT);
        EditText etNom = addInput(container, "Nom", InputType.TYPE_CLASS_TEXT);
        EditText etEmail = addInput(container, "E-mail", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText etPass = addInput(container, "Mot de passe (min 6 car.)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText etDept = addInput(container, "Département", InputType.TYPE_CLASS_TEXT);
        Spinner spRole = addRoleSpinner(container, "etudiant");

        new AlertDialog.Builder(this)
                .setTitle("Nouvel utilisateur")
                .setView(container)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton("Créer", (d, w) -> {
                    String prenom = etPrenom.getText().toString().trim();
                    String nom = etNom.getText().toString().trim();
                    String email = etEmail.getText().toString().trim();
                    String pass = etPass.getText().toString();
                    String dept = etDept.getText().toString().trim();
                    String role = (String) spRole.getSelectedItem();

                    if (TextUtils.isEmpty(prenom) || TextUtils.isEmpty(nom) || TextUtils.isEmpty(email) || pass.length() < 6) {
                        Toast.makeText(this, "Champs invalides (mot de passe >= 6 caractères).", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Map<String, Object> body = new HashMap<>();
                    body.put("prenom", prenom);
                    body.put("nom", nom);
                    body.put("email", email);
                    body.put("mot_de_passe", pass);
                    body.put("departement", dept);
                    body.put("role", role);

                    repository.createUser(body, new AdminRepository.RepoCallback<UserProfile>() {
                        @Override
                        public void onSuccess(UserProfile result) {
                            Toast.makeText(AdminUsersActivity.this, "Utilisateur créé (sync Neo4j OK).", Toast.LENGTH_SHORT).show();
                            loadUsers(false);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(AdminUsersActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .show();
    }

    private void showEditDialog(UserProfile user) {
        LinearLayout container = buildDialogContainer();
        EditText etDept = addInput(container, "Département", InputType.TYPE_CLASS_TEXT);
        etDept.setText(user.getDepartement());
        Spinner spRole = addRoleSpinner(container, user.getRole());
        CheckBox cbActif = new CheckBox(this);
        cbActif.setText("Compte actif");
        cbActif.setChecked(user.isActif());
        container.addView(cbActif);

        new AlertDialog.Builder(this)
                .setTitle(user.getPrenom() + " " + user.getNom())
                .setView(container)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("departement", etDept.getText().toString().trim());
                    body.put("role", spRole.getSelectedItem());
                    body.put("actif", cbActif.isChecked());

                    repository.updateUser(user.getId(), body, new AdminRepository.RepoCallback<UserProfile>() {
                        @Override
                        public void onSuccess(UserProfile result) {
                            Toast.makeText(AdminUsersActivity.this, "Utilisateur mis à jour.", Toast.LENGTH_SHORT).show();
                            loadUsers(false);
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(AdminUsersActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .show();
    }

    private LinearLayout buildDialogContainer() {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 24, 48, 12);
        return ll;
    }

    private EditText addInput(LinearLayout parent, String hint, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setInputType(inputType);
        parent.addView(et);
        return et;
    }

    private Spinner addRoleSpinner(LinearLayout parent, String currentRole) {
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, ROLES);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        int idx = ROLES.indexOf(currentRole);
        if (idx >= 0) sp.setSelection(idx);
        parent.addView(sp);
        return sp;
    }
}
