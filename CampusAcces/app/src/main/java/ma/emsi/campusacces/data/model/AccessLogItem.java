package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class AccessLogItem {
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
    @SerializedName("access_point_id")
    private String accessPointId;
    @SerializedName("direction")
    private String direction;
    @SerializedName("result")
    private String result;
    @SerializedName("motif")
    private String motif;

    public String getTs() { return ts; }
    public String getBadgeId() { return badgeId; }
    public String getUserId() { return userId; }
    public String getUserNom() { return userNom; }
    public String getBuildingId() { return buildingId; }
    public String getBuildingNom() { return buildingNom; }
    public String getAccessPointId() { return accessPointId; }
    public String getDirection() { return direction; }
    public String getResult() { return result; }
    public String getMotif() { return motif; }
}
