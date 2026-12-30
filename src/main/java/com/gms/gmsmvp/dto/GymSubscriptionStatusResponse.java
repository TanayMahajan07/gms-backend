package com.gms.gmsmvp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class GymSubscriptionStatusResponse {
    private String status;
    private String planCode;
    private String planName;
    private Integer durationMonths;
    private BigDecimal price;
    private BigDecimal amountPaid;
    private String paymentMethod;
    private Boolean bypass;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long daysLeft;
    private Integer graceDaysRemaining;
    private Boolean expiringSoon;
    private Boolean readOnly;
    private Boolean blocked;
}