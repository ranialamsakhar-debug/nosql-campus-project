package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AccessSimulationResponse {
    @SerializedName("event_id")
    private String eventId;
    @SerializedName("ts")
    private String ts;
    @SerializedName("badge_id")
    private String badgeId;
    @SerializedName("user_id")
    private String userId;
    @SerializedName("user_nom")
    private String userNom;
    @SerializedName("building_id")
    private String buildingId;
    @SerializedName("building_nom")
    private String buildingNom;
    @SerializedName("zone_nom")
    private String zoneNom;
    @SerializedName("access_point_id")
    private String accessPointId;
    @SerializedName("direction")
    private String direction;
    @SerializedName("result")
    private String result;
    @SerializedName("motif")
    private String motif;
    @SerializedName("alerts_created")
    private List<AlertItem> alertsCreated;

    public String getEventId() { return eventId; }
    public String getTs() { return ts; }
    public String getBadgeId() { return badgeId; }
    public String getUserId() { return userId; }
    public String getUserNom() { return userNom; }
    public String getBuildingId() { return buildingId; }
    public String getBuildingNom() { return buildingNom; }
    public String getZoneNom() { return zoneNom; }
    public String getAccessPointId() { return accessPointId; }
    public String getDirection() { return direction; }
    public String getResult() { return result; }
    public String getMotif() { return motif; }
    public List<AlertItem> getAlertsCreated() { return alertsCreated; }
}
