package ma.emsi.campusacces.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

public class SessionManager {
    private static final String PREF_NAME = "campus_acces_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_NOM = "nom";
    private static final String KEY_ROLE = "role";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_DEPARTEMENT = "departement";

    private static SessionManager instance;
    private final SharedPreferences prefs;

    private SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
        return instance;
    }

    public void saveSession(String token, String userId, String nom, String role, String email, String departement) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_USER_ID, userId)
                .putString(KEY_NOM, nom)
                .putString(KEY_ROLE, role)
                .putString(KEY_EMAIL, email)
                .putString(KEY_DEPARTEMENT, departement)
                .apply();
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, "");
    }

    public String getNom() {
        return prefs.getString(KEY_NOM, "");
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, "");
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getDepartement() {
        return prefs.getString(KEY_DEPARTEMENT, "");
    }

    public boolean isTokenValidLocally() {
        String token = getToken();
        if (token == null || token.trim().isEmpty()) {
            return false;
        }
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            return false;
        }
        try {
            byte[] decoded = Base64.decode(parts[1], Base64.URL_SAFE | Base64.NO_WRAP);
            JSONObject payload = new JSONObject(new String(decoded, StandardCharsets.UTF_8));
            if (payload.has("exp")) {
                long expMillis = payload.getLong("exp") * 1000L;
                return expMillis > System.currentTimeMillis();
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
