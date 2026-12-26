package ma.emsi.campusacces.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.api.ApiService;
import ma.emsi.campusacces.data.api.RetrofitClient;
import ma.emsi.campusacces.data.model.DashboardResponse;
import ma.emsi.campusacces.data.model.MonthlyReportResponse;
import ma.emsi.campusacces.util.NetworkErrorHelper;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StatsRepository {

    public interface RepoCallback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final Context appContext;
    private final ApiService apiService;

    public StatsRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = RetrofitClient.getApiService(appContext);
    }

    public void getDashboard(RepoCallback<DashboardResponse> callback) {
        enqueue(apiService.getDashboard(), callback);
    }

    public void getMonthlyReport(String mois, RepoCallback<MonthlyReportResponse> callback) {
        enqueue(apiService.getMonthlyReport(mois), callback);
    }

    private <T> void enqueue(Call<T> call, RepoCallback<T> callback) {
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> c, @NonNull Response<T> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(NetworkErrorHelper.extractErrorMessage(appContext, response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> c, @NonNull Throwable t) {
                callback.onError(appContext.getString(R.string.error_network));
            }
        });
    }
}
