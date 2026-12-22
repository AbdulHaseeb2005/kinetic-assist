package com.kineticassist.app.models;

public class ServiceCategoryBody {
    public String name;
    public String description;
    public double basePrice;
    public int etaMinutes;
    public String iconKey;
    public Boolean active;

    public ServiceCategoryBody(String name, String description, double basePrice, int etaMinutes, String iconKey, Boolean active) {
        this.name = name;
        this.description = description;
        this.basePrice = basePrice;
        this.etaMinutes = etaMinutes;
        this.iconKey = iconKey;
        this.active = active;
    }
}
