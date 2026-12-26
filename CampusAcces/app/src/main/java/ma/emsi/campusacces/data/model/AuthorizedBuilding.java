package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AuthorizedBuilding {
    @SerializedName("id")
    private String id;
    @SerializedName("nom")
    private String nom;
    @SerializedName("niveau")
    private String niveau;
    @SerializedName("debut")
    private String debut;
    @SerializedName("fin")
    private String fin;
    @SerializedName("jours")
    private List<Integer> jours;
    @SerializedName("niveaux")
    private List<String> niveaux;

    public String getId() { return id; }
    public String getNom() { return nom; }
    public String getNiveau() { return niveau; }
    public String getDebut() { return debut; }
    public String getFin() { return fin; }
    public List<Integer> getJours() { return jours; }
    public List<String> getNiveaux() { return niveaux; }
}
