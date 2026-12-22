package com.kineticassist.app.models;

import java.util.ArrayList;
import java.util.List;

public class EarningsDto {
    public double totalEarned;
    public double thisMonthEarned;
    public double pendingAmount;
    public long completedCount;
    public List<PaymentDto> paidPayments = new ArrayList<>();
    public List<PaymentDto> pendingPayments = new ArrayList<>();
}
