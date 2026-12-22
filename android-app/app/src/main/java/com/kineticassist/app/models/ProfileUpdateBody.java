package com.kineticassist.app.models;

public class ProfileUpdateBody {
    public String fullName;
    public String phone;

    public ProfileUpdateBody(String fullName, String phone) {
        this.fullName = fullName;
        this.phone = phone;
    }
}
