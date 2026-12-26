package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class BasicResponse {
    @SerializedName("ok")
    private boolean ok;

    public boolean isOk() {
        return ok;
    }
}
