package ma.emsi.campusacces.data.api;

import java.util.List;
import java.util.Map;

import ma.emsi.campusacces.data.model.AccessLogItem;
import ma.emsi.campusacces.data.model.AccessRequestItem;
import ma.emsi.campusacces.data.model.AccessRuleItem;
import ma.emsi.campusacces.data.model.AccessSimulationRequest;
import ma.emsi.campusacces.data.model.AccessSimulationResponse;
import ma.emsi.campusacces.data.model.AdminBadgeItem;
import ma.emsi.campusacces.data.model.AdminBuildingItem;
import ma.emsi.campusacces.data.model.AlertItem;
import ma.emsi.campusacces.data.model.AlertStatusRequest;
import ma.emsi.campusacces.data.model.AuditLogItem;
import ma.emsi.campusacces.data.model.AuthorizedBuilding;
import ma.emsi.campusacces.data.model.BasicResponse;
import ma.emsi.campusacces.data.model.BuildingSummary;
import ma.emsi.campusacces.data.model.ConfigIaModel;
import ma.emsi.campusacces.data.model.CreateAccessRequest;
import ma.emsi.campusacces.data.model.DashboardResponse;
import ma.emsi.campusacces.data.model.EvacuationResponse;
import ma.emsi.campusacces.data.model.LoginRequest;
import ma.emsi.campusacces.data.model.LoginResponse;
import ma.emsi.campusacces.data.model.MonthlyReportResponse;
import ma.emsi.campusacces.data.model.ProfileResponse;
import ma.emsi.campusacces.data.model.SimulatorOptionsResponse;
import ma.emsi.campusacces.data.model.UserProfile;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    @POST("api/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @POST("api/logout")
    Call<BasicResponse> logout();

    @GET("api/alerts")
    Call<List<AlertItem>> getAlerts(
            @Query("status") String status,
            @Query("severity") String severity,
            @Query("type") String type
    );

    @GET("api/alerts/{id}")
    Call<AlertItem> getAlertById(@Path("id") String id);

    @PATCH("api/alerts/{id}")
    Call<BasicResponse> updateAlertStatus(@Path("id") String id, @Body AlertStatusRequest request);

    @GET("api/profile")
    Call<ProfileResponse> getProfile();

    @POST("api/badges/{id}/lost")
    Call<BasicResponse> reportBadgeLost(@Path("id") String badgeId);

    @GET("api/my-buildings")
    Call<List<AuthorizedBuilding>> getMyBuildings();

    @GET("api/buildings")
    Call<List<BuildingSummary>> getBuildings();

    @GET("api/history")
    Call<List<AccessLogItem>> getHistory(
            @Query("userId") String userId,
            @Query("mois") String mois
    );

    @GET("api/access-logs")
    Call<List<AccessLogItem>> searchAccessLogs(
            @Query("building_id") String buildingId,
            @Query("badge_id") String badgeId,
            @Query("user_id") String userId,
            @Query("jour") String jour,
            @Query("mois") String mois
    );

    @GET("api/access-requests/my")
    Call<List<AccessRequestItem>> getMyAccessRequests();

    @POST("api/access-requests")
    Call<AccessRequestItem> createAccessRequest(@Body CreateAccessRequest request);

    @GET("api/access-requests")
    Call<List<AccessRequestItem>> getAllAccessRequests(@Query("statut") String statut);

    @PATCH("api/access-requests/{id}")
    Call<BasicResponse> reviewAccessRequest(@Path("id") String id, @Body Map<String, Object> body);

    @GET("api/simulator/options")
    Call<SimulatorOptionsResponse> getSimulatorOptions();

    @POST("api/access")
    Call<AccessSimulationResponse> simulateAccess(@Body AccessSimulationRequest request);

    @GET("api/evacuation/{buildingId}")
    Call<EvacuationResponse> getEvacuation(
            @Path("buildingId") String buildingId,
            @Query("jour") String jour
    );

    // Administration
    @GET("api/admin/users")
    Call<List<UserProfile>> getAdminUsers();

    @POST("api/admin/users")
    Call<UserProfile> createAdminUser(@Body Map<String, Object> body);

    @PATCH("api/admin/users/{id}")
    Call<UserProfile> updateAdminUser(@Path("id") String id, @Body Map<String, Object> body);

    @GET("api/admin/badges")
    Call<List<AdminBadgeItem>> getAdminBadges();

    @POST("api/admin/badges")
    Call<AdminBadgeItem> createAdminBadge(@Body Map<String, Object> body);

    @PATCH("api/admin/badges/{id}")
    Call<AdminBadgeItem> updateAdminBadge(@Path("id") String id, @Body Map<String, Object> body);

    @POST("api/admin/badges/{id}/replace")
    Call<AdminBadgeItem> replaceAdminBadge(@Path("id") String id);

    @GET("api/admin/buildings")
    Call<List<AdminBuildingItem>> getAdminBuildings();

    @POST("api/admin/buildings")
    Call<AdminBuildingItem> createAdminBuilding(@Body Map<String, Object> body);

    @PATCH("api/admin/buildings/{id}")
    Call<AdminBuildingItem> updateAdminBuilding(@Path("id") String id, @Body Map<String, Object> body);

    @GET("api/admin/rules")
    Call<List<AccessRuleItem>> getAdminRules();

    @POST("api/admin/rules")
    Call<AccessRuleItem> upsertAdminRule(@Body Map<String, Object> body);

    @PATCH("api/admin/rules/{id}")
    Call<AccessRuleItem> updateAdminRule(@Path("id") String id, @Body Map<String, Object> body);

    @GET("api/admin/config-ia")
    Call<ConfigIaModel> getConfigIa();

    @PUT("api/admin/config-ia")
    Call<ConfigIaModel> updateConfigIa(@Body Map<String, Object> body);

    @GET("api/audit-logs")
    Call<List<AuditLogItem>> getAuditLogs(@Query("collection_cible") String collectionCible);

    // Tableau de bord & Rapports
    @GET("api/dashboard")
    Call<DashboardResponse> getDashboard();

    @GET("api/reports/monthly")
    Call<MonthlyReportResponse> getMonthlyReport(@Query("mois") String mois);
}
