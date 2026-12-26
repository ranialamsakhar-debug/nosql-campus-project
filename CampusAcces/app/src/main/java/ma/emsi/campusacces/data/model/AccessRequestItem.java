package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class AccessRequestItem {
    @SerializedName("_id")
    private String id;
    @SerializedName("user_id")
    private String userId;
    @SerializedName("user_nom")
    private String userNom;
    @SerializedName("building_id")
    private String buildingId;
    @SerializedName("building_nom")
    private String buildingNom;
    @SerializedName("date_debut")
    private String dateDebut;
    @SerializedName("date_fin")
    private String dateFin;
    @SerializedName("motif")
    private String motif;
    @SerializedName("statut")
    private String statut;
    @SerializedName("created_at")
    private String createdAt;

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getUserNom() { return userNom; }
    public String getBuildingId() { return buildingId; }
    public String getBuildingNom() { return buildingNom; }
    public String getDateDebut() { return dateDebut; }
    public String getDateFin() { return dateFin; }
    public String getMotif() { return motif; }
    public String getStatut() { return statut; }
    public String getCreatedAt() { return createdAt; }
}
