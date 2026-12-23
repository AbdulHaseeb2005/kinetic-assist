package com.kineticassist.app.models;

public class ProviderRegisterBody {
    public String fullName;
    public String email;
    public String phone;
    public String password;
    public String skills;
    public String bio;

    public ProviderRegisterBody(String fullName, String email, String phone, String password,
                                String skills, String bio) {
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.password = password;
        this.skills = skills;
        this.bio = bio;
    }
}
