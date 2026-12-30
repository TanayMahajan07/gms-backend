package com.gms.gmsmvp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@AllArgsConstructor
public class SuperAdminDashboardResponse {
    private long totalGyms;
    private long activeGyms;
    private long expiringSoonGyms;
    private long gracePeriodGyms;
    private long expiredGyms;
    private long totalSubscriptions;
    private BigDecimal totalRevenue;
    private List<SuperAdminGymSummaryResponse> gyms;
    private List<SuperAdminSubscriptionRecordResponse> subscriptions;
}