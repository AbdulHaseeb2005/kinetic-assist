package com.kineticassist.app.models;

public class ProviderServiceUpdateBody {
    public boolean active;
    public Double customPrice;

    public ProviderServiceUpdateBody(boolean active, Double customPrice) {
        this.active = active;
        this.customPrice = customPrice;
    }
}
