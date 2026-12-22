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

public class ProviderRepository extends BaseRepository {

    public void profile(ApiCallback<ProviderProfileDto> callback) {
        enqueue(ApiClient.providerApi().profile(), callback);
    }

    public void updateProfile(ProviderProfileUpdateBody body, ApiCallback<ProviderProfileDto> callback) {
        enqueue(ApiClient.providerApi().updateProfile(body), callback);
    }

    public void setAvailability(Boolean online, Double latitude, Double longitude, ApiCallback<ProviderProfileDto> callback) {
        enqueue(ApiClient.providerApi().availability(new AvailabilityBody(online, latitude, longitude)), callback);
    }

    public void dashboard(ApiCallback<ProviderDashboardDto> callback) {
        enqueue(ApiClient.providerApi().dashboard(), callback);
    }

    public void services(ApiCallback<List<ProviderServiceDto>> callback) {
        enqueue(ApiClient.providerApi().services(), callback);
    }

    public void updateService(long categoryId, boolean active, Double customPrice, ApiCallback<ProviderServiceDto> callback) {
        enqueue(ApiClient.providerApi().updateService(categoryId, new ProviderServiceUpdateBody(active, customPrice)), callback);
    }

    public void availableRequests(ApiCallback<List<ServiceRequestDto>> callback) {
        enqueue(ApiClient.providerApi().availableRequests(), callback);
    }

    public void assignedRequests(String status, ApiCallback<List<ServiceRequestDto>> callback) {
        enqueue(ApiClient.providerApi().assignedRequests(status), callback);
    }

    public void request(long id, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.providerApi().request(id), callback);
    }

    public void accept(long id, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.providerApi().accept(id), callback);
    }

    public void reject(long id, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.providerApi().reject(id), callback);
    }

    public void updateStatus(long id, String status, String note, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.providerApi().updateStatus(id, new StatusUpdateBody(status, note)), callback);
    }

    public void confirmCash(long id, ApiCallback<PaymentDto> callback) {
        enqueue(ApiClient.providerApi().confirmCash(id), callback);
    }

    public void earnings(ApiCallback<EarningsDto> callback) {
        enqueue(ApiClient.providerApi().earnings(), callback);
    }
}
