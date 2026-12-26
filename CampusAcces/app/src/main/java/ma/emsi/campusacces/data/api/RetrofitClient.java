package ma.emsi.campusacces.data.api;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import ma.emsi.campusacces.ui.auth.LoginActivity;
import ma.emsi.campusacces.util.SessionManager;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class RetrofitClient {

    public static final String BASE_URL = "http://10.0.2.2:3000/";

    private static volatile ApiService apiService;

    private RetrofitClient() {
    }

    public static ApiService getApiService(Context context) {
        if (apiService == null) {
            synchronized (RetrofitClient.class) {
                if (apiService == null) {
                    Context appContext = context.getApplicationContext();

                    HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
                    logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

                    OkHttpClient client = new OkHttpClient.Builder()
                            .connectTimeout(10, TimeUnit.SECONDS)
                            .readTimeout(15, TimeUnit.SECONDS)
                            .writeTimeout(15, TimeUnit.SECONDS)
                            .addInterceptor(new AuthInterceptor(appContext))
                            .addInterceptor(logging)
                            .build();

                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(BASE_URL)
                            .client(client)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();

                    apiService = retrofit.create(ApiService.class);
                }
            }
        }
        return apiService;
    }

    private static final class AuthInterceptor implements Interceptor {
        private final Context appContext;
        private final Handler mainHandler = new Handler(Looper.getMainLooper());

        AuthInterceptor(Context appContext) {
            this.appContext = appContext;
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            Request original = chain.request();
            String path = original.url().encodedPath();

            SessionManager sessionManager = SessionManager.getInstance(appContext);
            String token = sessionManager.getToken();

            Request.Builder builder = original.newBuilder();
            if (token != null && !token.trim().isEmpty() && !path.endsWith("/api/login")) {
                builder.header("Authorization", "Bearer " + token);
            }

            Response response = chain.proceed(builder.build());

            if (response.code() == 401 && !path.endsWith("/api/login") && !path.endsWith("/api/logout")) {
                sessionManager.clearSession();
                mainHandler.post(() -> {
                    Intent intent = new Intent(appContext, LoginActivity.class);
                    intent.putExtra(LoginActivity.EXTRA_SESSION_EXPIRED, true);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    appContext.startActivity(intent);
                });
            }

            return response;
        }
    }
}
