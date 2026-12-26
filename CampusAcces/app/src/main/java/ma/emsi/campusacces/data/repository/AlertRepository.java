package ma.emsi.campusacces.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.api.ApiService;
import ma.emsi.campusacces.data.api.RetrofitClient;
import ma.emsi.campusacces.data.model.AlertItem;
import ma.emsi.campusacces.data.model.AlertStatusRequest;
import ma.emsi.campusacces.data.model.BasicResponse;
import ma.emsi.campusacces.util.NetworkErrorHelper;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AlertRepository {

    public interface RepoCallback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final Context appContext;
    private final ApiService apiService;

    public AlertRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = RetrofitClient.getApiService(appContext);
    }

    public void getAlerts(String status, String severity, String type, RepoCallback<List<AlertItem>> callback) {
        apiService.getAlerts(emptyToNull(status), emptyToNull(severity), emptyToNull(type))
                .enqueue(new Callback<List<AlertItem>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<AlertItem>> call, @NonNull Response<List<AlertItem>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            callback.onSuccess(response.body());
                        } else {
                            callback.onError(NetworkErrorHelper.extractErrorMessage(appContext, response));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<AlertItem>> call, @NonNull Throwable t) {
                        callback.onError(appContext.getString(R.string.error_network));
                    }
                });
    }

    public void getAlertById(String id, RepoCallback<AlertItem> callback) {
        apiService.getAlertById(id).enqueue(new Callback<AlertItem>() {
            @Override
            public void onResponse(@NonNull Call<AlertItem> call, @NonNull Response<AlertItem> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(NetworkErrorHelper.extractErrorMessage(appContext, response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AlertItem> call, @NonNull Throwable t) {
                callback.onError(appContext.getString(R.string.error_network));
            }
        });
    }

    public void updateAlertStatus(String id, String status, RepoCallback<BasicResponse> callback) {
        apiService.updateAlertStatus(id, new AlertStatusRequest(status)).enqueue(new Callback<BasicResponse>() {
            @Override
            public void onResponse(@NonNull Call<BasicResponse> call, @NonNull Response<BasicResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(NetworkErrorHelper.extractErrorMessage(appContext, response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<BasicResponse> call, @NonNull Throwable t) {
                callback.onError(appContext.getString(R.string.error_network));
            }
        });
    }

    private String emptyToNull(String value) {
        return (value == null || value.trim().isEmpty()) ? null : value.trim();
    }
}
