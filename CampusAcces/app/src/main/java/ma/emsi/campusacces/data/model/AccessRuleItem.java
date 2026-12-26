package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AccessRuleItem {
    @SerializedName("_id")
    private String id;
    @SerializedName("role")
    private String role;
    @SerializedName("building_id")
    private String buildingId;
    @SerializedName("building_nom")
    private String buildingNom;
    @SerializedName("jours")
    private List<Integer> jours;
    @SerializedName("plages")
    private List<Plage> plages;
    @SerializedName("niveaux_zone")
    private List<String> niveauxZone;
    @SerializedName("actif")
    private boolean actif;

    public String getId() { return id; }
    public String getRole() { return role; }
    public String getBuildingId() { return buildingId; }
    public String getBuildingNom() { return buildingNom; }
    public List<Integer> getJours() { return jours; }
    public List<Plage> getPlages() { return plages; }
    public List<String> getNiveauxZone() { return niveauxZone; }
    public boolean isActif() { return actif; }

    public static class Plage {
        @SerializedName("debut")
        private String debut;
        @SerializedName("fin")
        private String fin;

        public String getDebut() { return debut; }
        public String getFin() { return fin; }
    }
}
