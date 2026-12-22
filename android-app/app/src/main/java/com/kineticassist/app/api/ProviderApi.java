package com.kineticassist.app.api;

import com.kineticassist.app.models.AvailabilityBody;
import com.kineticassist.app.models.EarningsDto;
import com.kineticassist.app.models.PaymentDto;
import com.kineticassist.app.models.ProviderDashboardDto;
import com.kineticassist.app.models.ProviderProfileDto;
import com.kineticassist.app.models.ProviderProfileUpdateBody;
import com.kineticassist.app.models.ProviderServiceDto;
import com.kineticassist.app.models.ProviderServiceUpdateBody;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.models.StatusUpdateBody;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ProviderApi {

    @GET("api/provider/profile")
    Call<ProviderProfileDto> profile();

    @PUT("api/provider/profile")
    Call<ProviderProfileDto> updateProfile(@Body ProviderProfileUpdateBody body);

    @PUT("api/provider/availability")
    Call<ProviderProfileDto> availability(@Body AvailabilityBody body);

    @GET("api/provider/dashboard")
    Call<ProviderDashboardDto> dashboard();

    @GET("api/provider/services")
    Call<List<ProviderServiceDto>> services();

    @PUT("api/provider/services/{categoryId}")
    Call<ProviderServiceDto> updateService(@Path("categoryId") long categoryId, @Body ProviderServiceUpdateBody body);

    @GET("api/provider/requests/available")
    Call<List<ServiceRequestDto>> availableRequests();

    @GET("api/provider/requests/assigned")
    Call<List<ServiceRequestDto>> assignedRequests(@Query("status") String status);

    @GET("api/provider/requests/{id}")
    Call<ServiceRequestDto> request(@Path("id") long id);

    @POST("api/provider/requests/{id}/accept")
    Call<ServiceRequestDto> accept(@Path("id") long id);

    @POST("api/provider/requests/{id}/reject")
    Call<ServiceRequestDto> reject(@Path("id") long id);

    @PUT("api/provider/requests/{id}/status")
    Call<ServiceRequestDto> updateStatus(@Path("id") long id, @Body StatusUpdateBody body);

    @POST("api/provider/requests/{id}/payment/confirm")
    Call<PaymentDto> confirmCash(@Path("id") long id);

    @GET("api/provider/earnings")
    Call<EarningsDto> earnings();
}
