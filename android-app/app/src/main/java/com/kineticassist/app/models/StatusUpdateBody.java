package com.kineticassist.app.models;

public class StatusUpdateBody {
    public String status;
    public String note;

    public StatusUpdateBody(String status) {
        this.status = status;
    }

    public StatusUpdateBody(String status, String note) {
        this.status = status;
        this.note = note;
    }
}
