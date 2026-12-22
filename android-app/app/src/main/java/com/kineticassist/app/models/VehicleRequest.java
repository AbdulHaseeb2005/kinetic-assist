package com.kineticassist.app.models;

public class VehicleRequest {
    public String make;
    public String model;
    public Integer year;
    public String plateNumber;
    public String color;
    public Boolean isDefault;

    public VehicleRequest(String make, String model, Integer year, String plateNumber, String color, Boolean isDefault) {
        this.make = make;
        this.model = model;
        this.year = year;
        this.plateNumber = plateNumber;
        this.color = color;
        this.isDefault = isDefault;
    }
}
