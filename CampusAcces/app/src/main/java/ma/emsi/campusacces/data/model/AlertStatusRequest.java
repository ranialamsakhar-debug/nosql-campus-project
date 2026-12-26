package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class AlertStatusRequest {
    @SerializedName("status")
    private final String status;

    public AlertStatusRequest(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }
}
