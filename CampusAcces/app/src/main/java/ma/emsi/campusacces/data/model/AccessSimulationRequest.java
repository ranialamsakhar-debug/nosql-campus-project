package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class AccessSimulationRequest {
    @SerializedName("badge_id")
    private final String badgeId;
    @SerializedName("access_point_id")
    private final String accessPointId;
    @SerializedName("direction")
    private final String direction;
    @SerializedName("timestamp")
    private final String timestamp;

    public AccessSimulationRequest(String badgeId, String accessPointId, String direction, String timestamp) {
        this.badgeId = badgeId;
        this.accessPointId = accessPointId;
        this.direction = direction;
        this.timestamp = timestamp;
    }
}
