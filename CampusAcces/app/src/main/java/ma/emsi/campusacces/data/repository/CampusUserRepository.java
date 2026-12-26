package ma.emsi.campusacces.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.List;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.api.ApiService;
import ma.emsi.campusacces.data.api.RetrofitClient;
import ma.emsi.campusacces.data.model.AccessLogItem;
import ma.emsi.campusacces.data.model.AccessRequestItem;
import ma.emsi.campusacces.data.model.AuthorizedBuilding;
import ma.emsi.campusacces.data.model.BasicResponse;
import ma.emsi.campusacces.data.model.BuildingSummary;
import ma.emsi.campusacces.data.model.CreateAccessRequest;
import ma.emsi.campusacces.data.model.ProfileResponse;
import ma.emsi.campusacces.util.NetworkErrorHelper;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CampusUserRepository {

    public interface RepoCallback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final Context appContext;
    private final ApiService apiService;

    public CampusUserRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = RetrofitClient.getApiService(appContext);
    }

    public void getProfile(RepoCallback<ProfileResponse> callback) {
        enqueueCall(apiService.getProfile(), callback);
    }

    public void reportBadgeLost(String badgeId, RepoCallback<BasicResponse> callback) {
        enqueueCall(apiService.reportBadgeLost(badgeId), callback);
    }

    public void getMyBuildings(RepoCallback<List<AuthorizedBuilding>> callback) {
        enqueueCall(apiService.getMyBuildings(), callback);
    }

    public void getBuildings(RepoCallback<List<BuildingSummary>> callback) {
        enqueueCall(apiService.getBuildings(), callback);
    }

    public void getHistory(String userId, String mois, RepoCallback<List<AccessLogItem>> callback) {
        enqueueCall(apiService.getHistory(emptyToNull(userId), emptyToNull(mois)), callback);
    }

    public void searchAccessLogs(String buildingId, String badgeId, String userId, String jour, String mois,
                                 RepoCallback<List<AccessLogItem>> callback) {
        enqueueCall(apiService.searchAccessLogs(
                emptyToNull(buildingId),
                emptyToNull(badgeId),
                emptyToNull(userId),
                emptyToNull(jour),
                emptyToNull(mois)
        ), callback);
    }

    public void getMyAccessRequests(RepoCallback<List<AccessRequestItem>> callback) {
        enqueueCall(apiService.getMyAccessRequests(), callback);
    }

    public void createAccessRequest(CreateAccessRequest request, RepoCallback<AccessRequestItem> callback) {
        enqueueCall(apiService.createAccessRequest(request), callback);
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

    private String emptyToNull(String value) {
        return (value == null || value.trim().isEmpty()) ? null : value.trim();
    }
}
