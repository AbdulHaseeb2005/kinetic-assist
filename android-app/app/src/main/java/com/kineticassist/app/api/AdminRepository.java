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

public class AdminRepository extends BaseRepository {

    public void dashboard(ApiCallback<AdminDashboardDto> callback) {
        enqueue(ApiClient.adminApi().dashboard(), callback);
    }

    public void users(String role, Boolean active, String query, ApiCallback<List<AdminUserDto>> callback) {
        enqueue(ApiClient.adminApi().users(role, active, query), callback);
    }

    public void setUserStatus(long id, boolean active, ApiCallback<AdminUserDto> callback) {
        enqueue(ApiClient.adminApi().updateUserStatus(id, new UserStatusBody(active)), callback);
    }

    public void providers(Boolean online, ApiCallback<List<AdminUserDto>> callback) {
        enqueue(ApiClient.adminApi().providers(online), callback);
    }

    public void createProvider(CreateProviderBody body, ApiCallback<AdminUserDto> callback) {
        enqueue(ApiClient.adminApi().createProvider(body), callback);
    }

    public void verifyProvider(long id, ApiCallback<AdminUserDto> callback) {
        enqueue(ApiClient.adminApi().verifyProvider(id), callback);
    }

    public void providerProfiles(ApiCallback<List<ProviderProfileDto>> callback) {
        enqueue(ApiClient.adminApi().providerProfiles(), callback);
    }

    public void updateProviderService(long providerId, long categoryId, boolean active, Double customPrice,
                                      ApiCallback<ProviderServiceDto> callback) {
        enqueue(ApiClient.adminApi().updateProviderService(providerId, categoryId,
                new ProviderServiceUpdateBody(active, customPrice)), callback);
    }

    public void services(ApiCallback<List<ServiceCategoryDto>> callback) {
        enqueue(ApiClient.adminApi().services(), callback);
    }

    public void createService(ServiceCategoryBody body, ApiCallback<ServiceCategoryDto> callback) {
        enqueue(ApiClient.adminApi().createService(body), callback);
    }

    public void updateService(long id, ServiceCategoryBody body, ApiCallback<ServiceCategoryDto> callback) {
        enqueue(ApiClient.adminApi().updateService(id, body), callback);
    }

    public void deleteService(long id, ApiCallback<Void> callback) {
        enqueue(ApiClient.adminApi().deleteService(id), callback);
    }

    public void requests(String status, ApiCallback<List<ServiceRequestDto>> callback) {
        enqueue(ApiClient.adminApi().requests(status), callback);
    }

    public void request(long id, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.adminApi().request(id), callback);
    }

    public void assign(long id, long providerId, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.adminApi().assign(id, new AssignProviderBody(providerId)), callback);
    }

    public void updateRequestStatus(long id, String status, String note, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.adminApi().updateRequestStatus(id, new StatusUpdateBody(status, note)), callback);
    }

    public void payments(ApiCallback<List<PaymentDto>> callback) {
        enqueue(ApiClient.adminApi().payments(), callback);
    }

    public void updatePaymentStatus(long id, String status, ApiCallback<PaymentDto> callback) {
        enqueue(ApiClient.adminApi().updatePaymentStatus(id, new PaymentStatusBody(status)), callback);
    }

    public void profile(ApiCallback<UserDto> callback) {
        enqueue(ApiClient.adminApi().profile(), callback);
    }

    public void updateProfile(String fullName, String phone, String email, String password,
                              String currentPassword, ApiCallback<UserDto> callback) {
        enqueue(ApiClient.adminApi().updateProfile(
                new ProfileUpdateBody(fullName, phone, email, password, currentPassword)), callback);
    }
}
