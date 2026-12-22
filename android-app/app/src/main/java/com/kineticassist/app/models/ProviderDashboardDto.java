package com.kineticassist.app.models;

import java.util.ArrayList;
import java.util.List;

public class ProviderDashboardDto {
    public boolean online;
    public long newRequests;
    public long dispatchedRequests;
    public long completedRequests;
    public double completionRatePercent;
    public double earnings;
    public long pendingPayments;
    public List<ServiceRequestDto> availableRequests = new ArrayList<>();
    public List<ServiceRequestDto> recentRequests = new ArrayList<>();
}
