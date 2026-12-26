package ma.emsi.campusacces.util;

import android.content.Context;

import androidx.annotation.ColorRes;

import ma.emsi.campusacces.R;

public final class AlertFormatUtils {

    private AlertFormatUtils() {
    }

    public static String getTypeLabel(Context context, String type) {
        if (type == null) return "—";
        switch (type) {
            case "double_presence":
                return context.getString(R.string.alert_type_double_presence);
            case "hors_horaire":
                return context.getString(R.string.alert_type_hors_horaire);
            case "tentatives_repetees":
                return context.getString(R.string.alert_type_tentatives_repetees);
            case "parcours_inhabituel":
                return context.getString(R.string.alert_type_parcours_inhabituel);
            case "pic_frequentation":
                return context.getString(R.string.alert_type_pic_frequentation);
            default:
                return type;
        }
    }

    public static String getSeverityLabel(Context context, String severity) {
        if (severity == null) return "—";
        switch (severity) {
            case "critique":
                return context.getString(R.string.severity_critique);
            case "elevee":
                return context.getString(R.string.severity_elevee);
            case "moyenne":
                return context.getString(R.string.severity_moyenne);
            case "faible":
                return context.getString(R.string.severity_faible);
            default:
                return severity;
        }
    }

    public static String getStatusLabel(Context context, String status) {
        if (status == null) return "—";
        switch (status) {
            case "nouvelle":
                return context.getString(R.string.status_nouvelle);
            case "traitee":
                return context.getString(R.string.status_traitee);
            case "ignoree":
                return context.getString(R.string.status_ignoree);
            default:
                return status;
        }
    }

    @ColorRes
    public static int getSeverityBgColor(String severity) {
        if (severity == null) return R.color.primary_container;
        switch (severity) {
            case "critique":
            case "elevee":
                return R.color.error_container;
            case "moyenne":
                return R.color.warning_container;
            default:
                return R.color.primary_container;
        }
    }

    @ColorRes
    public static int getSeverityTextColor(String severity) {
        if (severity == null) return R.color.primary;
        switch (severity) {
            case "critique":
            case "elevee":
                return R.color.error;
            case "moyenne":
                return R.color.warning;
            default:
                return R.color.primary;
        }
    }

    @ColorRes
    public static int getStatusBgColor(String status) {
        if ("traitee".equals(status)) return R.color.success_container;
        if ("ignoree".equals(status)) return R.color.border_subtle;
        return R.color.warning_container;
    }

    @ColorRes
    public static int getStatusTextColor(String status) {
        if ("traitee".equals(status)) return R.color.success;
        if ("ignoree".equals(status)) return R.color.text_secondary;
        return R.color.warning;
    }
}
