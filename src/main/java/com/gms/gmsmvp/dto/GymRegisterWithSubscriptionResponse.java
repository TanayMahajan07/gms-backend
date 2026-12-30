package com.gms.gmsmvp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class GymRegisterWithSubscriptionResponse {
    private Long gymId;
    private String gymCode;
    private String gymName;
    private Long userId;
    private String username;
    private String email;
    private String fullName;
    private String role;
    private String planName;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean bypass;
}
