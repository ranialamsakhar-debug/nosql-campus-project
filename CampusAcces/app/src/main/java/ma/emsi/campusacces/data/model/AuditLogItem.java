package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

public class AuditLogItem {
    @SerializedName("_id")
    private String id;
    @SerializedName("user_id")
    private String userId;
    @SerializedName("user_nom")
    private String userNom;
    @SerializedName("action")
    private String action;
    @SerializedName("collection_cible")
    private String collectionCible;
    @SerializedName("cible_id")
    private String cibleId;
    @SerializedName("timestamp")
    private String timestamp;
    @SerializedName("adresse_ip")
    private String adresseIp;

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getUserNom() { return userNom; }
    public String getAction() { return action; }
    public String getCollectionCible() { return collectionCible; }
    public String getCibleId() { return cibleId; }
    public String getTimestamp() { return timestamp; }
    public String getAdresseIp() { return adresseIp; }
}
