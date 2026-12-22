package com.kineticassist.app.models;

public class CreateServiceRequestBody {
    public long vehicleId;
    public long serviceCategoryId;
    public String problemType;
    public String paymentMethod;
    public String description;
    public String landmark;
    public String address;
    public Double latitude;
    public Double longitude;
    public String imageBase64;

    public CreateServiceRequestBody(long vehicleId, long serviceCategoryId, String problemType,
                                     String paymentMethod, String description, String landmark,
                                     String address, Double latitude, Double longitude, String imageBase64) {
        this.vehicleId = vehicleId;
        this.serviceCategoryId = serviceCategoryId;
        this.problemType = problemType;
        this.paymentMethod = paymentMethod;
        this.description = description;
        this.landmark = landmark;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.imageBase64 = imageBase64;
    }
}
