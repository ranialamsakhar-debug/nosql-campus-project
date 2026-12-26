package ma.emsi.campusacces.util;

import android.content.Context;

import com.google.gson.Gson;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.model.ApiError;
import okhttp3.ResponseBody;
import retrofit2.Response;

public final class NetworkErrorHelper {

    private static final Gson GSON = new Gson();

    private NetworkErrorHelper() {
    }

    public static String extractErrorMessage(Context context, Response<?> response) {
        if (response != null) {
            ResponseBody errorBody = response.errorBody();
            if (errorBody != null) {
                try {
                    String raw = errorBody.string();
                    ApiError apiError = GSON.fromJson(raw, ApiError.class);
                    if (apiError != null && apiError.getErreur() != null && !apiError.getErreur().trim().isEmpty()) {
                        return apiError.getErreur();
                    }
                } catch (Exception ignored) {
                }
            }
            if (response.code() == 401) {
                return context.getString(R.string.error_session_expired);
            }
        }
        return context.getString(R.string.error_unknown);
    }
}
