package com.gms.gmsmvp.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SubscriptionBypassRequest {
    @NotBlank(message = "Secret code is required")
    private String code;

    private String planCode;
}
