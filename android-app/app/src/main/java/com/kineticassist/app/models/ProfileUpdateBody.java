package com.kineticassist.app.models;

public class ProfileUpdateBody {
    public String fullName;
    public String phone;
    public String email;
    public String password;
    public String currentPassword;

    public ProfileUpdateBody(String fullName, String phone, String email, String password,
                             String currentPassword) {
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.password = password;
        this.currentPassword = currentPassword;
    }
}
