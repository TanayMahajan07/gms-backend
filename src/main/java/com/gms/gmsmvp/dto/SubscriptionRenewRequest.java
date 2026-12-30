package com.gms.gmsmvp.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SubscriptionRenewRequest {
    @NotBlank(message = "Plan code is required")
    private String planCode;
    private String paymentMethod;
    private String transactionReference;
    private String bypassCode;
}