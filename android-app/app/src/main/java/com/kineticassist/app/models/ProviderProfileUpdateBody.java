package com.kineticassist.app.models;

public class ProviderProfileUpdateBody {
    public String fullName;
    public String phone;
    public String skills;
    public String bio;
    public String email;
    public String password;
    public String currentPassword;

    public ProviderProfileUpdateBody(String fullName, String phone, String skills, String bio,
                                     String email, String password, String currentPassword) {
        this.fullName = fullName;
        this.phone = phone;
        this.skills = skills;
        this.bio = bio;
        this.email = email;
        this.password = password;
        this.currentPassword = currentPassword;
    }
}
