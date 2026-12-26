package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class AdminBuildingItem {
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
    @SerializedName("horaires")
    private Horaires horaires;

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getNiveauSecurite() { return niveauSecurite; }
    public int getCapacite() { return capacite; }
    public String getVille() { return ville; }
    public Horaires getHoraires() { return horaires; }

    public static class Horaires {
        @SerializedName("debut")
        private String debut;
        @SerializedName("fin")
        private String fin;

        public String getDebut() { return debut; }
        public String getFin() { return fin; }
    }
}
