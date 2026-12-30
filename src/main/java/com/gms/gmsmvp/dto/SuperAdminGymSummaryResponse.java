package com.gms.gmsmvp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class SuperAdminGymSummaryResponse {
    private Long gymId;
    private String gymCode;
    private String gymName;
    private String city;
    private String state;
    private String phone;
    private String email;
    private String gymStatus;
    private String adminUsername;
    private String adminFullName;
    private String adminEmail;
    private String adminMobile;
    private String latestPlanName;
    private BigDecimal latestAmountPaid;
    private BigDecimal totalAmountPaid;
    private Long subscriptionCount;
    private String paymentMethod;
    private Boolean bypass;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long daysLeft;
    private String subscriptionStatus;
}