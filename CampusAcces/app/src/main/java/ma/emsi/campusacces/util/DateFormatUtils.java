package ma.emsi.campusacces.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public final class DateFormatUtils {

    private static final String[] INPUT_PATTERNS = {
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
    };

    private static final String[] DAY_NAMES = {"", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"};

    private DateFormatUtils() {
    }

    public static String formatUtcDateTime(String isoDate) {
        if (isoDate == null || isoDate.trim().isEmpty()) {
            return "—";
        }
        Date parsed = parseIso(isoDate.trim());
        if (parsed == null) {
            return isoDate;
        }
        SimpleDateFormat out = new SimpleDateFormat("dd/MM/yyyy HH:mm 'UTC'", Locale.FRANCE);
        out.setTimeZone(TimeZone.getTimeZone("UTC"));
        return out.format(parsed);
    }

    public static String formatUtcDateOnly(String isoDate) {
        if (isoDate == null || isoDate.trim().isEmpty()) {
            return "—";
        }
        Date parsed = parseIso(isoDate.trim());
        if (parsed == null) {
            return isoDate;
        }
        SimpleDateFormat out = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE);
        out.setTimeZone(TimeZone.getTimeZone("UTC"));
        return out.format(parsed);
    }

    public static String formatDays(List<Integer> jours) {
        if (jours == null || jours.isEmpty()) {
            return "Tous les jours";
        }
        List<String> labels = new ArrayList<>();
        for (Integer j : jours) {
            if (j != null && j >= 1 && j <= 7) {
                labels.add(DAY_NAMES[j]);
            }
        }
        return labels.isEmpty() ? "—" : android.text.TextUtils.join(", ", labels);
    }

    private static Date parseIso(String raw) {
        for (String pattern : INPUT_PATTERNS) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                return sdf.parse(raw);
            } catch (ParseException ignored) {
            }
        }
        return null;
    }
}
