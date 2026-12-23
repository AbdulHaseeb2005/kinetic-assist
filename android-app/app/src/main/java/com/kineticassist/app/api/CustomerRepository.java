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

public class CustomerRepository extends BaseRepository {

    public void profile(ApiCallback<UserDto> callback) {
        enqueue(ApiClient.customerApi().profile(), callback);
    }

    public void updateProfile(String fullName, String phone, String email, String password,
                              String currentPassword, ApiCallback<UserDto> callback) {
        enqueue(ApiClient.customerApi().updateProfile(
                new ProfileUpdateBody(fullName, phone, email, password, currentPassword)), callback);
    }

    public void vehicles(ApiCallback<List<VehicleDto>> callback) {
        enqueue(ApiClient.customerApi().vehicles(), callback);
    }

    public void addVehicle(VehicleRequest body, ApiCallback<VehicleDto> callback) {
        enqueue(ApiClient.customerApi().addVehicle(body), callback);
    }

    public void updateVehicle(long id, VehicleRequest body, ApiCallback<VehicleDto> callback) {
        enqueue(ApiClient.customerApi().updateVehicle(id, body), callback);
    }

    public void deleteVehicle(long id, ApiCallback<Void> callback) {
        enqueue(ApiClient.customerApi().deleteVehicle(id), callback);
    }

    public void services(ApiCallback<List<ServiceCategoryDto>> callback) {
        enqueue(ApiClient.customerApi().services(), callback);
    }

    public void createRequest(CreateServiceRequestBody body, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.customerApi().createRequest(body), callback);
    }

    public void requests(String status, ApiCallback<List<ServiceRequestDto>> callback) {
        enqueue(ApiClient.customerApi().requests(status), callback);
    }

    public void request(long id, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.customerApi().request(id), callback);
    }

    public void cancelRequest(long id, ApiCallback<ServiceRequestDto> callback) {
        enqueue(ApiClient.customerApi().cancel(id), callback);
    }

    public void review(long id, ReviewRequestBody body, ApiCallback<ReviewDto> callback) {
        enqueue(ApiClient.customerApi().review(id, body), callback);
    }

    public void payDemo(long id, ApiCallback<PaymentDto> callback) {
        enqueue(ApiClient.customerApi().payDemo(id), callback);
    }

    public void dashboard(ApiCallback<CustomerDashboardDto> callback) {
        enqueue(ApiClient.customerApi().dashboard(), callback);
    }
}
