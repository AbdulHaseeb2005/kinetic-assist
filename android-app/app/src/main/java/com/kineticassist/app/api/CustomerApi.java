package com.kineticassist.app.api;

import com.kineticassist.app.models.CreateServiceRequestBody;
import com.kineticassist.app.models.CustomerDashboardDto;
import com.kineticassist.app.models.PaymentDto;
import com.kineticassist.app.models.ProfileUpdateBody;
import com.kineticassist.app.models.ReviewDto;
import com.kineticassist.app.models.ReviewRequestBody;
import com.kineticassist.app.models.ServiceCategoryDto;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.models.UserDto;
import com.kineticassist.app.models.VehicleDto;
import com.kineticassist.app.models.VehicleRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface CustomerApi {

    @GET("api/customer/profile")
    Call<UserDto> profile();

    @PUT("api/customer/profile")
    Call<UserDto> updateProfile(@Body ProfileUpdateBody body);

    @GET("api/customer/vehicles")
    Call<List<VehicleDto>> vehicles();

    @POST("api/customer/vehicles")
    Call<VehicleDto> addVehicle(@Body VehicleRequest body);

    @PUT("api/customer/vehicles/{id}")
    Call<VehicleDto> updateVehicle(@Path("id") long id, @Body VehicleRequest body);

    @DELETE("api/customer/vehicles/{id}")
    Call<Void> deleteVehicle(@Path("id") long id);

    @GET("api/services")
    Call<List<ServiceCategoryDto>> services();

    @POST("api/customer/requests")
    Call<ServiceRequestDto> createRequest(@Body CreateServiceRequestBody body);

    @GET("api/customer/requests")
    Call<List<ServiceRequestDto>> requests(@Query("status") String status);

    @GET("api/customer/requests/{id}")
    Call<ServiceRequestDto> request(@Path("id") long id);

    @POST("api/customer/requests/{id}/cancel")
    Call<ServiceRequestDto> cancel(@Path("id") long id);

    @POST("api/customer/requests/{id}/review")
    Call<ReviewDto> review(@Path("id") long id, @Body ReviewRequestBody body);

    @POST("api/customer/requests/{id}/payment/pay")
    Call<PaymentDto> payDemo(@Path("id") long id);

    @GET("api/customer/dashboard")
    Call<CustomerDashboardDto> dashboard();
}
