package com.kineticassist.app.api;

import android.content.Context;

import com.kineticassist.app.BuildConfig;
import com.kineticassist.app.auth.TokenManager;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Single Retrofit client. Every request automatically carries the JWT token.
 */
public final class ApiClient {

    private static Retrofit retrofit;
    private static TokenManager tokenManager;

    private ApiClient() {
    }

    public static void init(Context context) {
        tokenManager = new TokenManager(context.getApplicationContext());
    }

    private static Retrofit retrofit() {
        if (retrofit == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BASIC : HttpLoggingInterceptor.Level.NONE);

            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(90, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        okhttp3.Request request = chain.request();
                        String token = tokenManager == null ? null : tokenManager.getToken();
                        if (token != null && !token.isEmpty()) {
                            request = request.newBuilder()
                                    .header("Authorization", "Bearer " + token)
                                    .build();
                        }
                        return chain.proceed(request);
                    })
                    .addInterceptor(logging)
                    .build();

            String baseUrl = BuildConfig.API_BASE_URL;
            if (!baseUrl.endsWith("/")) {
                baseUrl = baseUrl + "/";
            }

            retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static AuthApi authApi() {
        return retrofit().create(AuthApi.class);
    }

    public static CustomerApi customerApi() {
        return retrofit().create(CustomerApi.class);
    }

    public static ProviderApi providerApi() {
        return retrofit().create(ProviderApi.class);
    }

    public static AdminApi adminApi() {
        return retrofit().create(AdminApi.class);
    }
}
