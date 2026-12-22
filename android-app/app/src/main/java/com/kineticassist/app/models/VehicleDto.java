package com.kineticassist.app.models;

public class VehicleDto {
    public long id;
    public String make;
    public String model;
    public Integer year;
    public String plateNumber;
    public String color;
    public boolean isDefault;

    public String displayName() {
        return (make == null ? "" : make) + " " + (model == null ? "" : model);
    }
}
