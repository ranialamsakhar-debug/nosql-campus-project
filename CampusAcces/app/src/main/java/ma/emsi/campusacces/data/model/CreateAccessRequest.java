package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class CreateAccessRequest {
    @SerializedName("building_id")
    private final String buildingId;
    @SerializedName("date_debut")
    private final String dateDebut;
    @SerializedName("date_fin")
    private final String dateFin;
    @SerializedName("motif")
    private final String motif;

    public CreateAccessRequest(String buildingId, String dateDebut, String dateFin, String motif) {
        this.buildingId = buildingId;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.motif = motif;
    }
}
