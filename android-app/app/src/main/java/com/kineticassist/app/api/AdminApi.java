package com.kineticassist.app.api;

import com.kineticassist.app.models.AdminDashboardDto;
import com.kineticassist.app.models.AdminUserDto;
import com.kineticassist.app.models.AssignProviderBody;
import com.kineticassist.app.models.CreateProviderBody;
import com.kineticassist.app.models.PaymentDto;
import com.kineticassist.app.models.PaymentStatusBody;
import com.kineticassist.app.models.ProfileUpdateBody;
import com.kineticassist.app.models.ProviderProfileDto;
import com.kineticassist.app.models.ProviderServiceDto;
import com.kineticassist.app.models.ProviderServiceUpdateBody;
import com.kineticassist.app.models.ServiceCategoryBody;
import com.kineticassist.app.models.ServiceCategoryDto;
import com.kineticassist.app.models.ServiceRequestDto;
import com.kineticassist.app.models.StatusUpdateBody;
import com.kineticassist.app.models.UserDto;
import com.kineticassist.app.models.UserStatusBody;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface AdminApi {

    @GET("api/admin/dashboard")
    Call<AdminDashboardDto> dashboard();

    @GET("api/admin/users")
    Call<List<AdminUserDto>> users(@Query("role") String role,
                                   @Query("active") Boolean active,
                                   @Query("q") String query);

    @PUT("api/admin/users/{id}/status")
    Call<AdminUserDto> updateUserStatus(@Path("id") long id, @Body UserStatusBody body);

    @GET("api/admin/providers")
    Call<List<AdminUserDto>> providers(@Query("online") Boolean online);

    @POST("api/admin/providers")
    Call<AdminUserDto> createProvider(@Body CreateProviderBody body);

    @POST("api/admin/providers/{id}/verify")
    Call<AdminUserDto> verifyProvider(@Path("id") long id);

    @GET("api/admin/provider-profiles")
    Call<List<ProviderProfileDto>> providerProfiles();

    @PUT("api/admin/providers/{id}/services/{categoryId}")
    Call<ProviderServiceDto> updateProviderService(@Path("id") long id, @Path("categoryId") long categoryId,
                                                   @Body ProviderServiceUpdateBody body);

    @GET("api/admin/services")
    Call<List<ServiceCategoryDto>> services();

    @POST("api/admin/services")
    Call<ServiceCategoryDto> createService(@Body ServiceCategoryBody body);

    @PUT("api/admin/services/{id}")
    Call<ServiceCategoryDto> updateService(@Path("id") long id, @Body ServiceCategoryBody body);

    @DELETE("api/admin/services/{id}")
    Call<Void> deleteService(@Path("id") long id);

    @GET("api/admin/requests")
    Call<List<ServiceRequestDto>> requests(@Query("status") String status);

    @GET("api/admin/requests/{id}")
    Call<ServiceRequestDto> request(@Path("id") long id);

    @POST("api/admin/requests/{id}/assign")
    Call<ServiceRequestDto> assign(@Path("id") long id, @Body AssignProviderBody body);

    @PUT("api/admin/requests/{id}/status")
    Call<ServiceRequestDto> updateRequestStatus(@Path("id") long id, @Body StatusUpdateBody body);

    @GET("api/admin/payments")
    Call<List<PaymentDto>> payments();

    @PUT("api/admin/payments/{id}/status")
    Call<PaymentDto> updatePaymentStatus(@Path("id") long id, @Body PaymentStatusBody body);

    @GET("api/admin/profile")
    Call<UserDto> profile();

    @PUT("api/admin/profile")
    Call<UserDto> updateProfile(@Body ProfileUpdateBody body);
}
