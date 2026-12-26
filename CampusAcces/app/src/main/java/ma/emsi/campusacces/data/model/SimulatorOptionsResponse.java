package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class SimulatorOptionsResponse {
    @SerializedName("badges")
    private List<BadgeOption> badges;

    @SerializedName("access_points")
    private List<AccessPointOption> accessPoints;

    public List<BadgeOption> getBadges() { return badges; }
    public List<AccessPointOption> getAccessPoints() { return accessPoints; }

    public static class BadgeOption {
        @SerializedName("id")
        private String id;
        @SerializedName("user_id")
        private String userId;
        @SerializedName("user_nom")
        private String userNom;
        @SerializedName("role")
        private String role;
        @SerializedName("type")
        private String type;
        @SerializedName("statut")
        private String statut;

        public String getId() { return id; }
        public String getUserId() { return userId; }
        public String getUserNom() { return userNom; }
        public String getRole() { return role; }
        public String getType() { return type; }
        public String getStatut() { return statut; }

        @Override
        public String toString() {
            return id + " — " + (userNom != null ? userNom : userId) + " (" + statut + ")";
        }
    }

    public static class AccessPointOption {
        @SerializedName("id")
        private String id;
        @SerializedName("emplacement")
        private String emplacement;
        @SerializedName("actif")
        private boolean actif;
        @SerializedName("building_id")
        private String buildingId;
        @SerializedName("building_nom")
        private String buildingNom;
        @SerializedName("zone_id")
        private String zoneId;
        @SerializedName("zone_nom")
        private String zoneNom;
        @SerializedName("niveau")
        private String niveau;

        public String getId() { return id; }
        public String getEmplacement() { return emplacement; }
        public boolean isActif() { return actif; }
        public String getBuildingId() { return buildingId; }
        public String getBuildingNom() { return buildingNom; }
        public String getZoneId() { return zoneId; }
        public String getZoneNom() { return zoneNom; }
        public String getNiveau() { return niveau; }

        @Override
        public String toString() {
            return buildingId + " • " + zoneNom + " • " + emplacement + " (" + id + ")";
        }
    }
}
