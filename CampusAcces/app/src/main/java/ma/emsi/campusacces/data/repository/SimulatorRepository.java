package ma.emsi.campusacces.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.api.ApiService;
import ma.emsi.campusacces.data.api.RetrofitClient;
import ma.emsi.campusacces.data.model.AccessSimulationRequest;
import ma.emsi.campusacces.data.model.AccessSimulationResponse;
import ma.emsi.campusacces.data.model.EvacuationResponse;
import ma.emsi.campusacces.data.model.SimulatorOptionsResponse;
import ma.emsi.campusacces.util.NetworkErrorHelper;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SimulatorRepository {

    public interface RepoCallback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final Context appContext;
    private final ApiService apiService;

    public SimulatorRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = RetrofitClient.getApiService(appContext);
    }

    public void getOptions(RepoCallback<SimulatorOptionsResponse> callback) {
        enqueueCall(apiService.getSimulatorOptions(), callback);
    }

    public void simulateAccess(String badgeId, String accessPointId, String direction, String timestamp,
                               RepoCallback<AccessSimulationResponse> callback) {
        String ts = (timestamp == null || timestamp.trim().isEmpty()) ? null : timestamp.trim();
        enqueueCall(apiService.simulateAccess(new AccessSimulationRequest(badgeId, accessPointId, direction, ts)), callback);
    }

    public void getEvacuation(String buildingId, String jour, RepoCallback<EvacuationResponse> callback) {
        String day = (jour == null || jour.trim().isEmpty()) ? null : jour.trim();
        enqueueCall(apiService.getEvacuation(buildingId, day), callback);
    }

    private <T> void enqueueCall(Call<T> call, RepoCallback<T> callback) {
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
