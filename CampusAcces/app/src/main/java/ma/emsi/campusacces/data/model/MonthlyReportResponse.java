package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class MonthlyReportResponse {
    @SerializedName("mois")
    private String mois;
    @SerializedName("total_autorises")
    private int totalAutorises;
    @SerializedName("total_refus")
    private int totalRefus;
    @SerializedName("taux_refus_pct")
    private double tauxRefusPct;
    @SerializedName("refus_par_motif")
    private List<MotifCount> refusParMotif;
    @SerializedName("top_buildings")
    private List<DashboardResponse.BuildingCount> topBuildings;
    @SerializedName("alerts_total")
    private int alertsTotal;
    @SerializedName("alerts_par_type")
    private List<TypeCount> alertsParType;
    @SerializedName("alerts_par_severite")
    private List<SeverityCount> alertsParSeverite;

    public String getMois() { return mois; }
    public int getTotalAutorises() { return totalAutorises; }
    public int getTotalRefus() { return totalRefus; }
    public double getTauxRefusPct() { return tauxRefusPct; }
    public List<MotifCount> getRefusParMotif() { return refusParMotif; }
    public List<DashboardResponse.BuildingCount> getTopBuildings() { return topBuildings; }
    public int getAlertsTotal() { return alertsTotal; }
    public List<TypeCount> getAlertsParType() { return alertsParType; }
    public List<SeverityCount> getAlertsParSeverite() { return alertsParSeverite; }

    public static class MotifCount {
        @SerializedName("motif")
        private String motif;
        @SerializedName("count")
        private int count;

        public String getMotif() { return motif; }
        public int getCount() { return count; }
    }

    public static class TypeCount {
        @SerializedName("type")
        private String type;
        @SerializedName("count")
        private int count;

        public String getType() { return type; }
        public int getCount() { return count; }
    }

    public static class SeverityCount {
        @SerializedName("severity")
        private String severity;
        @SerializedName("count")
        private int count;

        public String getSeverity() { return severity; }
        public int getCount() { return count; }
    }
}
