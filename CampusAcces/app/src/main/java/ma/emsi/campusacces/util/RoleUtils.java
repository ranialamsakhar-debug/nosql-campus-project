package ma.emsi.campusacces.util;

import android.content.Context;

import ma.emsi.campusacces.R;

public final class RoleUtils {

    public static final String ROLE_ETUDIANT = "etudiant";
    public static final String ROLE_ENSEIGNANT = "enseignant";
    public static final String ROLE_PERSONNEL = "personnel";
    public static final String ROLE_VISITEUR = "visiteur";
    public static final String ROLE_SECURITY_AGENT = "security_agent";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_RESPONSABLE_DEPT = "responsable_departement";
    public static final String ROLE_AUDITEUR = "auditeur";

    private RoleUtils() {
    }

    public static String getRoleLabel(Context context, String role) {
        if (role == null) {
            return "";
        }
        switch (role) {
            case ROLE_ETUDIANT:
                return context.getString(R.string.role_etudiant);
            case ROLE_ENSEIGNANT:
                return context.getString(R.string.role_enseignant);
            case ROLE_PERSONNEL:
                return context.getString(R.string.role_personnel);
            case ROLE_VISITEUR:
                return context.getString(R.string.role_visiteur);
            case ROLE_SECURITY_AGENT:
                return context.getString(R.string.role_security_agent);
            case ROLE_ADMIN:
                return context.getString(R.string.role_admin);
            case ROLE_RESPONSABLE_DEPT:
                return context.getString(R.string.role_responsable_departement);
            case ROLE_AUDITEUR:
                return context.getString(R.string.role_auditeur);
            default:
                return role;
        }
    }

    public static boolean isAdmin(String role) {
        return ROLE_ADMIN.equals(role);
    }

    public static boolean isSecurity(String role) {
        return ROLE_SECURITY_AGENT.equals(role);
    }

    public static boolean isStaff(String role) {
        return ROLE_ADMIN.equals(role) || ROLE_SECURITY_AGENT.equals(role);
    }

    public static boolean isVisitor(String role) {
        return ROLE_VISITEUR.equals(role);
    }
}
