package ma.emsi.campusacces.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class ProfileResponse {
    @SerializedName("user")
    private UserProfile user;
    @SerializedName("badges")
    private List<BadgeItem> badges;

    public UserProfile getUser() { return user; }
    public List<BadgeItem> getBadges() { return badges; }
}
