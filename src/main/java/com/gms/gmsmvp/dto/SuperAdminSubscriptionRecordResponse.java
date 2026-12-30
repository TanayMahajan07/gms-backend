package com.gms.gmsmvp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class SuperAdminSubscriptionRecordResponse {
    private Long id;
    private Long gymId;
    private String gymCode;
    private String gymName;
    private String planCode;
    private String planName;
    private Integer durationMonths;
    private BigDecimal amountPaid;
    private String paymentMethod;
    private String paymentReference;
    private Boolean bypass;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private LocalDateTime createdAt;
}