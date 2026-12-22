package com.kineticassist.app.util;

/**
 * Small in-memory draft shared between RequestDetails, ConfirmLocation and the create call.
 * Keeps large Base64 photos out of Intent extras (which have a size limit).
 */
public final class RequestDraft {

    public long serviceId;
    public String serviceName;
    public double servicePrice;
    public long vehicleId;
    public String vehicleName;
    public String vehiclePlate;
    public String problemType = "OTHER";
    public String description = "";
    public String paymentMethod = "CASH";
    public String imageBase64;
    public String address;
    public String landmark;
    public Double latitude;
    public Double longitude;

    private static RequestDraft current;

    private RequestDraft() {
    }

    public static RequestDraft get() {
        if (current == null) {
            current = new RequestDraft();
        }
        return current;
    }

    public static void reset() {
        current = null;
    }
}
