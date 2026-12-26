package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {
    @SerializedName("token")
    private String token;

    @SerializedName("id")
    private String id;

    @SerializedName("nom")
    private String nom;

    @SerializedName("role")
    private String role;

    @SerializedName("email")
    private String email;

    @SerializedName("departement")
    private String departement;

    public String getToken() {
        return token;
    }

    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getRole() {
        return role;
    }

    public String getEmail() {
        return email;
    }

    public String getDepartement() {
        return departement;
    }
}
