package com.kineticassist.app.api;

import com.kineticassist.app.models.LoginRequest;
import com.kineticassist.app.models.LoginResponse;
import com.kineticassist.app.models.ProfileUpdateBody;
import com.kineticassist.app.models.RegisterRequest;
import com.kineticassist.app.models.UserDto;

public class AuthRepository extends BaseRepository {

    public void register(String fullName, String email, String phone, String password, ApiCallback<LoginResponse> callback) {
        enqueue(ApiClient.authApi().register(new RegisterRequest(fullName, email, phone, password)), callback);
    }

    public void login(String email, String password, ApiCallback<LoginResponse> callback) {
        enqueue(ApiClient.authApi().login(new LoginRequest(email, password)), callback);
    }

    public void providerLogin(String email, String password, ApiCallback<LoginResponse> callback) {
        enqueue(ApiClient.authApi().providerLogin(new LoginRequest(email, password)), callback);
    }

    public void adminLogin(String email, String password, ApiCallback<LoginResponse> callback) {
        enqueue(ApiClient.authApi().adminLogin(new LoginRequest(email, password)), callback);
    }

    public void me(ApiCallback<UserDto> callback) {
        enqueue(ApiClient.authApi().me(), callback);
    }

    public void updateMe(String fullName, String phone, ApiCallback<UserDto> callback) {
        enqueue(ApiClient.authApi().updateMe(new ProfileUpdateBody(fullName, phone)), callback);
    }
}
