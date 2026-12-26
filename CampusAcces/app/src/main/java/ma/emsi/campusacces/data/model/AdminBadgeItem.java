package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class AdminBadgeItem {
    @SerializedName("_id")
    private String id;
    @SerializedName("user_id")
    private String userId;
    @SerializedName("user_nom")
    private String userNom;
    @SerializedName("user_role")
    private String userRole;
    @SerializedName("type")
    private String type;
    @SerializedName("statut")
    private String statut;
    @SerializedName("date_emission")
    private String dateEmission;
    @SerializedName("date_expiration")
    private String dateExpiration;

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getUserNom() { return userNom; }
    public String getUserRole() { return userRole; }
    public String getType() { return type; }
    public String getStatut() { return statut; }
    public String getDateEmission() { return dateEmission; }
    public String getDateExpiration() { return dateExpiration; }
}
