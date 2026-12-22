package com.kineticassist.app.models;

import java.util.ArrayList;
import java.util.List;

public class CustomerDashboardDto {
    public long totalRequests;
    public long completedRequests;
    public ServiceRequestDto activeRequest;
    public List<ServiceRequestDto> recentRequests = new ArrayList<>();
}
