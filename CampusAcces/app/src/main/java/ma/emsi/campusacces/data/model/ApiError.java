package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class ApiError {
    @SerializedName("erreur")
    private String erreur;

    public String getErreur() {
        return erreur;
    }
}
