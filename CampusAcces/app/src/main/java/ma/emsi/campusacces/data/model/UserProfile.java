package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class UserProfile {
    @SerializedName("_id")
    private String id;
    @SerializedName("identifiant")
    private String identifiant;
    @SerializedName("prenom")
    private String prenom;
    @SerializedName("nom")
    private String nom;
    @SerializedName("email")
    private String email;
    @SerializedName("role")
    private String role;
    @SerializedName("departement")
    private String departement;
    @SerializedName("ville")
    private String ville;
    @SerializedName("actif")
    private boolean actif;
    @SerializedName("date_creation")
    private String dateCreation;

    public String getId() { return id; }
    public String getIdentifiant() { return identifiant; }
    public String getPrenom() { return prenom; }
    public String getNom() { return nom; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public String getDepartement() { return departement; }
    public String getVille() { return ville; }
    public boolean isActif() { return actif; }
    public String getDateCreation() { return dateCreation; }
}
