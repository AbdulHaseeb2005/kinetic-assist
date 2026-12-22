package com.kineticassist.app.models;

import java.util.ArrayList;
import java.util.List;

public class ProviderProfileDto {
    public Long id;
    public long userId;
    public String fullName;
    public String email;
    public String phone;
    public String skills;
    public String bio;
    public Double rating;
    public Integer totalJobs;
    public boolean verified;
    public boolean online;
    public Double latitude;
    public Double longitude;
    public long completedJobs;
    public List<ProviderServiceDto> services = new ArrayList<>();
}
