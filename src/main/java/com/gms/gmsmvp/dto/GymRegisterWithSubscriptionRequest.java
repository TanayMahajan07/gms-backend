package com.gms.gmsmvp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GymRegisterWithSubscriptionRequest {

    @NotBlank(message = "Subscription token is required")
    private String subscriptionToken;

    @Valid
    @NotNull(message = "Gym details are required")
    private GymDetails gym;

    @Valid
    @NotNull(message = "Owner account details are required")
    private AdminDetails admin;

    @Getter
    @Setter
    public static class GymDetails {
        private String gymCode;

        @NotBlank(message = "Gym name is required")
        @Size(max = 150, message = "Gym name cannot exceed 150 characters")
        private String gymName;

        @Size(max = 500)
        private String address;

        @Size(max = 100)
        private String city;

        @Size(max = 100)
        private String state;

        @Size(max = 15)
        private String phone;

        @Email(message = "Invalid gym email")
        @Size(max = 150)
        private String email;

        @Size(max = 10)
        private String currency = "INR";

        @Size(max = 20)
        private String dateFormat = "dd-MM-yyyy";
    }

    @Getter
    @Setter
    public static class AdminDetails {
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 100, message = "Username must be between 3 and 100 characters")
        private String username;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email address")
        @Size(max = 150)
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        private String password;

        @NotBlank(message = "First name is required")
        @Size(max = 100)
        private String firstName;

        @Size(max = 100)
        private String lastName;

        @Size(max = 15)
        private String mobile;
    }
}
