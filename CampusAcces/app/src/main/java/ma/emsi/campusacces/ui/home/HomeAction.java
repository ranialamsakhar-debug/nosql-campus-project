package ma.emsi.campusacces.ui.home;

import androidx.annotation.DrawableRes;

public class HomeAction {
    public static final String ACTION_PROFILE_BADGES = "profile_badges";
    public static final String ACTION_MY_BUILDINGS = "my_buildings";
    public static final String ACTION_MY_HISTORY = "my_history";
    public static final String ACTION_ACCESS_REQUEST = "access_request";
    public static final String ACTION_DASHBOARD = "dashboard";
    public static final String ACTION_ALERTS = "alerts";
    public static final String ACTION_SEARCH_LOGS = "search_logs";
    public static final String ACTION_EVACUATION = "evacuation";
    public static final String ACTION_SIMULATOR = "simulator";
    public static final String ACTION_ADMIN_USERS = "admin_users";
    public static final String ACTION_ADMIN_BADGES = "admin_badges";
    public static final String ACTION_ADMIN_BUILDINGS = "admin_buildings";
    public static final String ACTION_ADMIN_THRESHOLDS = "admin_thresholds";
    public static final String ACTION_ADMIN_REPORTS = "admin_reports";
    public static final String ACTION_AUDIT = "audit";
    public static final String ACTION_REVIEW_REQUESTS = "review_requests";

    private final String id;
    private final String title;
    private final String subtitle;
    @DrawableRes
    private final int iconRes;

    public HomeAction(String id, String title, String subtitle, @DrawableRes int iconRes) {
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.iconRes = iconRes;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public int getIconRes() {
        return iconRes;
    }
}
