package com.kineticassist.app.api;

public interface ApiCallback<T> {
    void onSuccess(T data);

    void onError(String message, int statusCode);
}
