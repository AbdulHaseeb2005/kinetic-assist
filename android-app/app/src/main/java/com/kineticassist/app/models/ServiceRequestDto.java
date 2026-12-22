package com.kineticassist.app.models;

import java.util.ArrayList;
import java.util.List;

public class ServiceRequestDto {
    public long id;
    public String status;
    public String problemType;
    public String paymentMethod;
    public String description;
    public String landmark;
    public String address;
    public Double latitude;
    public Double longitude;
    public String imageBase64;
    public double estimatedPrice;
    public Double finalPrice;
    public String createdAt;
    public String acceptedAt;
    public String completedAt;
    public String cancelledAt;
    public ContactDto customer;
    public ContactDto provider;
    public VehicleDto vehicle;
    public ServiceCategoryDto serviceCategory;
    public List<StatusHistoryDto> statusHistory = new ArrayList<>();
    public ReviewDto review;
    public PaymentDto payment;

    public String serviceName() {
        return serviceCategory == null ? "Roadside Assistance" : serviceCategory.name;
    }

    public boolean isActive() {
        return "PENDING".equals(status) || "ACCEPTED".equals(status)
                || "ON_THE_WAY".equals(status) || "ARRIVED".equals(status);
    }

    public boolean canCancel() {
        return "PENDING".equals(status) || "ACCEPTED".equals(status);
    }
}
