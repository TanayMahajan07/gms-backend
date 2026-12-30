package com.gms.gmsmvp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class SubscriptionTokenResponse {
    private String subscriptionToken;
    private String planCode;
    private String planName;
    private Integer durationMonths;
    private BigDecimal price;
    private BigDecimal amountPaid;
    private String currency;
    private String paymentMethod;
    private Boolean bypass;
    private LocalDateTime expiresAt;
}
