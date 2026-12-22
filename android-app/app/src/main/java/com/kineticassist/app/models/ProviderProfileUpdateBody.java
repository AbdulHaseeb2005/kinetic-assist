package com.kineticassist.app.models;

public class ProviderProfileUpdateBody {
    public String fullName;
    public String phone;
    public String skills;
    public String bio;

    public ProviderProfileUpdateBody(String fullName, String phone, String skills, String bio) {
        this.fullName = fullName;
        this.phone = phone;
        this.skills = skills;
        this.bio = bio;
    }
}
