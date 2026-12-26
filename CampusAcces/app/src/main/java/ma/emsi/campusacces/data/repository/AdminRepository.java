package ma.emsi.campusacces.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.List;
import java.util.Map;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.api.ApiService;
import ma.emsi.campusacces.data.api.RetrofitClient;
import ma.emsi.campusacces.data.model.AccessRequestItem;
import ma.emsi.campusacces.data.model.AccessRuleItem;
import ma.emsi.campusacces.data.model.AdminBadgeItem;
import ma.emsi.campusacces.data.model.AdminBuildingItem;
import ma.emsi.campusacces.data.model.AuditLogItem;
import ma.emsi.campusacces.data.model.BasicResponse;
import ma.emsi.campusacces.data.model.ConfigIaModel;
import ma.emsi.campusacces.data.model.UserProfile;
import ma.emsi.campusacces.util.NetworkErrorHelper;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminRepository {

    public interface RepoCallback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final Context appContext;
    private final ApiService apiService;

    public AdminRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = RetrofitClient.getApiService(appContext);
    }

    public void getUsers(RepoCallback<List<UserProfile>> cb) { enqueue(apiService.getAdminUsers(), cb); }
    public void createUser(Map<String, Object> body, RepoCallback<UserProfile> cb) { enqueue(apiService.createAdminUser(body), cb); }
    public void updateUser(String id, Map<String, Object> body, RepoCallback<UserProfile> cb) { enqueue(apiService.updateAdminUser(id, body), cb); }

    public void getBadges(RepoCallback<List<AdminBadgeItem>> cb) { enqueue(apiService.getAdminBadges(), cb); }
    public void createBadge(Map<String, Object> body, RepoCallback<AdminBadgeItem> cb) { enqueue(apiService.createAdminBadge(body), cb); }
    public void updateBadge(String id, Map<String, Object> body, RepoCallback<AdminBadgeItem> cb) { enqueue(apiService.updateAdminBadge(id, body), cb); }
    public void replaceBadge(String id, RepoCallback<AdminBadgeItem> cb) { enqueue(apiService.replaceAdminBadge(id), cb); }

    public void getBuildings(RepoCallback<List<AdminBuildingItem>> cb) { enqueue(apiService.getAdminBuildings(), cb); }
    public void createBuilding(Map<String, Object> body, RepoCallback<AdminBuildingItem> cb) { enqueue(apiService.createAdminBuilding(body), cb); }
    public void updateBuilding(String id, Map<String, Object> body, RepoCallback<AdminBuildingItem> cb) { enqueue(apiService.updateAdminBuilding(id, body), cb); }

    public void getRules(RepoCallback<List<AccessRuleItem>> cb) { enqueue(apiService.getAdminRules(), cb); }
    public void upsertRule(Map<String, Object> body, RepoCallback<AccessRuleItem> cb) { enqueue(apiService.upsertAdminRule(body), cb); }
    public void updateRule(String id, Map<String, Object> body, RepoCallback<AccessRuleItem> cb) { enqueue(apiService.updateAdminRule(id, body), cb); }

    public void getConfigIa(RepoCallback<ConfigIaModel> cb) { enqueue(apiService.getConfigIa(), cb); }
    public void updateConfigIa(Map<String, Object> body, RepoCallback<ConfigIaModel> cb) { enqueue(apiService.updateConfigIa(body), cb); }

    public void getAuditLogs(String collection, RepoCallback<List<AuditLogItem>> cb) {
        enqueue(apiService.getAuditLogs(collection), cb);
    }

    public void getAllAccessRequests(String statut, RepoCallback<List<AccessRequestItem>> cb) {
        enqueue(apiService.getAllAccessRequests(statut), cb);
    }

    public void reviewAccessRequest(String id, Map<String, Object> body, RepoCallback<BasicResponse> cb) {
        enqueue(apiService.reviewAccessRequest(id, body), cb);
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
