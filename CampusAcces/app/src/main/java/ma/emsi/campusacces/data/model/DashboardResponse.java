package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class DashboardResponse {
    @SerializedName("users_actifs")
    private int usersActifs;
    @SerializedName("badges_actifs")
    private int badgesActifs;
    @SerializedName("buildings_count")
    private int buildingsCount;
    @SerializedName("pending_requests")
    private int pendingRequests;
    @SerializedName("total_passages_autorises")
    private int totalPassagesAutorises;
    @SerializedName("total_refus")
    private int totalRefus;
    @SerializedName("alerts_summary")
    private AlertsSummary alertsSummary;
    @SerializedName("critical_alerts")
    private List<AlertItem> criticalAlerts;
    @SerializedName("top_buildings")
    private List<BuildingCount> topBuildings;

    public int getUsersActifs() { return usersActifs; }
    public int getBadgesActifs() { return badgesActifs; }
    public int getBuildingsCount() { return buildingsCount; }
    public int getPendingRequests() { return pendingRequests; }
    public int getTotalPassagesAutorises() { return totalPassagesAutorises; }
    public int getTotalRefus() { return totalRefus; }
    public AlertsSummary getAlertsSummary() { return alertsSummary; }
    public List<AlertItem> getCriticalAlerts() { return criticalAlerts; }
    public List<BuildingCount> getTopBuildings() { return topBuildings; }

    public static class AlertsSummary {
        @SerializedName("total")
        private int total;
        @SerializedName("nouvelle")
        private int nouvelle;
        @SerializedName("traitee")
        private int traitee;
        @SerializedName("ignoree")
        private int ignoree;
        @SerializedName("critique_nouvelle")
        private int critiqueNouvelle;

        public int getTotal() { return total; }
        public int getNouvelle() { return nouvelle; }
        public int getTraitee() { return traitee; }
        public int getIgnoree() { return ignoree; }
        public int getCritiqueNouvelle() { return critiqueNouvelle; }
    }

    public static class BuildingCount {
        @SerializedName("building_id")
        private String buildingId;
        @SerializedName("building_nom")
        private String buildingNom;
        @SerializedName("total")
        private int total;

        public String getBuildingId() { return buildingId; }
        public String getBuildingNom() { return buildingNom; }
        public int getTotal() { return total; }
    }
}
