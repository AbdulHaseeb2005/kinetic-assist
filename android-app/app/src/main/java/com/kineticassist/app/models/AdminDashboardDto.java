package com.kineticassist.app.models;

import java.util.ArrayList;
import java.util.List;

public class AdminDashboardDto {
    public long totalCustomers;
    public long totalProviders;
    public long activeProviders;
    public long totalRequests;
    public long pendingRequests;
    public long inProgressRequests;
    public long completedRequests;
    public long cancelledRequests;
    public double paidRevenue;
    public List<ServiceRequestDto> recentRequests = new ArrayList<>();
}
