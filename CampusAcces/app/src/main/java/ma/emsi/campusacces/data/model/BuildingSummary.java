package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class BuildingSummary {
    @SerializedName("_id")
    private String id;
    @SerializedName("nom")
    private String nom;
    @SerializedName("niveau_securite")
    private String niveauSecurite;
    @SerializedName("capacite")
    private int capacite;
    @SerializedName("ville")
    private String ville;

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getNiveauSecurite() { return niveauSecurite; }
    public int getCapacite() { return capacite; }
    public String getVille() { return ville; }

    @Override
    public String toString() {
        return id + " — " + (nom != null ? nom : "");
    }
}
