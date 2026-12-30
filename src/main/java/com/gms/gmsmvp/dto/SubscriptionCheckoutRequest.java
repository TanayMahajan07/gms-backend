package com.gms.gmsmvp.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SubscriptionCheckoutRequest {
    @NotBlank(message = "Plan code is required")
    private String planCode;

    @NotBlank(message = "Payment method is required")
    private String paymentMethod;

    private String transactionReference;
}
