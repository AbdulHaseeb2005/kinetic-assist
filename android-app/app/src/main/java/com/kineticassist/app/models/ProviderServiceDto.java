package com.kineticassist.app.models;

public class ProviderServiceDto {
    public long categoryId;
    public String name;
    public String description;
    public double basePrice;
    public Double customPrice;
    public Integer etaMinutes;
    public String iconKey;
    public boolean active;

    public double effectivePrice() {
        return customPrice == null ? basePrice : customPrice;
    }
}
