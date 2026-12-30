package com.gms.gmsmvp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class SubscriptionPlanResponse {
    private Long id;
    private String planCode;
    private String planName;
    private Integer durationMonths;
    private BigDecimal price;
    private String currency;
    private String description;
    private Boolean popular;
}
