package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class EvacuationResponse {
    @SerializedName("building_id")
    private String buildingId;
    @SerializedName("building_nom")
    private String buildingNom;
    @SerializedName("capacite")
    private int capacite;
    @SerializedName("jour")
    private String jour;
    @SerializedName("total_present")
    private int totalPresent;
    @SerializedName("occupants")
    private List<OccupantItem> occupants;

    public String getBuildingId() { return buildingId; }
    public String getBuildingNom() { return buildingNom; }
    public int getCapacite() { return capacite; }
    public String getJour() { return jour; }
    public int getTotalPresent() { return totalPresent; }
    public List<OccupantItem> getOccupants() { return occupants; }

    public static class OccupantItem {
        @SerializedName("user_id")
        private String userId;
        @SerializedName("user_nom")
        private String userNom;
        @SerializedName("role")
        private String role;
        @SerializedName("departement")
        private String departement;
        @SerializedName("badge_id")
        private String badgeId;
        @SerializedName("access_point_id")
        private String accessPointId;
        @SerializedName("entered_at")
        private String enteredAt;

        public String getUserId() { return userId; }
        public String getUserNom() { return userNom; }
        public String getRole() { return role; }
        public String getDepartement() { return departement; }
        public String getBadgeId() { return badgeId; }
        public String getAccessPointId() { return accessPointId; }
        public String getEnteredAt() { return enteredAt; }
    }
}
