package com.kineticassist.app.models;

public class AvailabilityBody {
    public Boolean online;
    public Double latitude;
    public Double longitude;

    public AvailabilityBody(Boolean online) {
        this.online = online;
    }

    public AvailabilityBody(Boolean online, Double latitude, Double longitude) {
        this.online = online;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
