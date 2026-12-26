package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AlertItem {
    @SerializedName("_id")
    private String id;

    @SerializedName("type")
    private String type;

    @SerializedName("severity")
    private String severity;

    @SerializedName("badge_id")
    private String badgeId;

    @SerializedName("user_id")
    private String userId;

    @SerializedName("building_id")
    private String buildingId;

    @SerializedName("timestamp")
    private String timestamp;

    @SerializedName("description")
    private String description;

    @SerializedName("event_ids")
    private List<String> eventIds;

    @SerializedName("status")
    private String status;

    @SerializedName("handled_by")
    private String handledBy;

    @SerializedName("handled_at")
    private String handledAt;

    @SerializedName("user_nom")
    private String userNom;

    @SerializedName("user_email")
    private String userEmail;

    @SerializedName("building_nom")
    private String buildingNom;

    @SerializedName("handled_by_nom")
    private String handledByNom;

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getSeverity() {
        return severity;
    }

    public String getBadgeId() {
        return badgeId;
    }

    public String getUserId() {
        return userId;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public String getDescription() {
        return description;
    }

    public List<String> getEventIds() {
        return eventIds;
    }

    public String getStatus() {
        return status;
    }

    public String getHandledBy() {
        return handledBy;
    }

    public String getHandledAt() {
        return handledAt;
    }

    public String getUserNom() {
        return userNom;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public String getBuildingNom() {
        return buildingNom;
    }

    public String getHandledByNom() {
        return handledByNom;
    }
}
