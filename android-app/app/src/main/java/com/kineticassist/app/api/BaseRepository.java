package com.kineticassist.app.api;

import android.util.Log;

import com.google.gson.Gson;
import com.kineticassist.app.models.ApiError;

import java.io.IOException;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Small helper class every repository extends. It turns Retrofit callbacks
 * into one simple success/error callback for activities.
 */
abstract class BaseRepository {

    protected <T> void enqueue(Call<T> call, ApiCallback<T> callback) {
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<T> call, Response<T> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(response.body());
                    return;
                }
                callback.onError(readError(response), response.code());
            }

            @Override
            public void onFailure(Call<T> call, Throwable t) {
                Log.e("ApiClient", "Network failure", t);
                callback.onError("Cannot reach the server. Check your connection and that the backend is running.", 0);
            }
        });
    }

    private String readError(Response<?> response) {
        ResponseBody body = response.errorBody();
        if (body != null) {
            try {
                String json = body.string();
                ApiError error = new Gson().fromJson(json, ApiError.class);
                if (error != null && error.message != null && !error.message.isBlank()) {
                    return error.message;
                }
            } catch (IOException | RuntimeException ignored) {
                // fall through to generic message
            }
        }
        if (response.code() == 401) {
            return "Your session has expired. Please log in again.";
        }
        if (response.code() == 403) {
            return "You do not have permission to perform this action.";
        }
        return "Request failed (HTTP " + response.code() + ").";
    }
}
