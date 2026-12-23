package com.kineticassist.app.api;

import com.kineticassist.app.models.ForgotPasswordBody;
import com.kineticassist.app.models.LoginRequest;
import com.kineticassist.app.models.LoginResponse;
import com.kineticassist.app.models.ProfileUpdateBody;
import com.kineticassist.app.models.ProviderRegisterBody;
import com.kineticassist.app.models.RegisterRequest;
import com.kineticassist.app.models.ResendVerificationBody;
import com.kineticassist.app.models.UserDto;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface AuthApi {

    @POST("api/auth/register")
    Call<LoginResponse> register(@Body RegisterRequest request);

    @POST("api/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @POST("api/auth/resend-verification")
    Call<Void> resendVerification(@Body ResendVerificationBody body);

    @POST("api/auth/forgot-password")
    Call<Void> forgotPassword(@Body ForgotPasswordBody body);

    @POST("api/auth/provider/register")
    Call<UserDto> providerRegister(@Body ProviderRegisterBody body);

    @POST("api/auth/provider/login")
    Call<LoginResponse> providerLogin(@Body LoginRequest request);

    @POST("api/auth/admin/login")
    Call<LoginResponse> adminLogin(@Body LoginRequest request);

    @GET("api/auth/me")
    Call<UserDto> me();

    @PUT("api/auth/me")
    Call<UserDto> updateMe(@Body ProfileUpdateBody request);
}
