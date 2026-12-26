package ma.emsi.campusacces.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import ma.emsi.campusacces.R;
import ma.emsi.campusacces.data.api.ApiService;
import ma.emsi.campusacces.data.api.RetrofitClient;
import ma.emsi.campusacces.data.model.BasicResponse;
import ma.emsi.campusacces.data.model.LoginRequest;
import ma.emsi.campusacces.data.model.LoginResponse;
import ma.emsi.campusacces.util.NetworkErrorHelper;
import ma.emsi.campusacces.util.SessionManager;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthRepository {

    public interface AuthCallback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final Context appContext;
    private final ApiService apiService;
    private final SessionManager sessionManager;

    public AuthRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = RetrofitClient.getApiService(appContext);
        this.sessionManager = SessionManager.getInstance(appContext);
    }

    public void login(String email, String password, AuthCallback<LoginResponse> callback) {
        apiService.login(new LoginRequest(email, password)).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(@NonNull Call<LoginResponse> call, @NonNull Response<LoginResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    LoginResponse body = response.body();
                    sessionManager.saveSession(
                            body.getToken(),
                            body.getId(),
                            body.getNom(),
                            body.getRole(),
                            body.getEmail() != null ? body.getEmail() : email,
                            body.getDepartement() != null ? body.getDepartement() : ""
                    );
                    callback.onSuccess(body);
                } else {
                    callback.onError(NetworkErrorHelper.extractErrorMessage(appContext, response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<LoginResponse> call, @NonNull Throwable t) {
                callback.onError(appContext.getString(R.string.error_network));
            }
        });
    }

    public void logout(Runnable onComplete) {
        apiService.logout().enqueue(new Callback<BasicResponse>() {
            @Override
            public void onResponse(@NonNull Call<BasicResponse> call, @NonNull Response<BasicResponse> response) {
                sessionManager.clearSession();
                onComplete.run();
            }

            @Override
            public void onFailure(@NonNull Call<BasicResponse> call, @NonNull Throwable t) {
                sessionManager.clearSession();
                onComplete.run();
            }
        });
    }
}
