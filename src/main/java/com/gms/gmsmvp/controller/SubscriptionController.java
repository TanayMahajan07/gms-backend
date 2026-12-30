package com.gms.gmsmvp.controller;

import com.gms.gmsmvp.dto.GymSubscriptionStatusResponse;
import com.gms.gmsmvp.dto.SubscriptionBypassRequest;
import com.gms.gmsmvp.dto.SubscriptionCheckoutRequest;
import com.gms.gmsmvp.dto.SubscriptionPlanResponse;
import com.gms.gmsmvp.dto.SubscriptionRenewRequest;
import com.gms.gmsmvp.dto.SubscriptionTokenResponse;
import com.gms.gmsmvp.security.GmsUserDetails;
import com.gms.gmsmvp.security.SecurityUtils;
import com.gms.gmsmvp.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping("/plans")
    public List<SubscriptionPlanResponse> listPlans() {
        return subscriptionService.listActivePlans();
    }

    @PostMapping("/checkout")
    public SubscriptionTokenResponse checkout(@Valid @RequestBody SubscriptionCheckoutRequest request) {
        return subscriptionService.checkout(request);
    }

    @PostMapping("/verify-bypass")
    public SubscriptionTokenResponse verifyBypass(@Valid @RequestBody SubscriptionBypassRequest request) {
        return subscriptionService.verifyBypass(request);
    }

    @GetMapping("/verify-token")
    public SubscriptionTokenResponse verifyToken(@RequestParam String token) {
        return subscriptionService.verifyToken(token);
    }

    @GetMapping("/my-status")
    public GymSubscriptionStatusResponse myStatus() {
        GmsUserDetails currentUser = SecurityUtils.requireCurrentUser();
        return subscriptionService.getGymSubscriptionStatus(currentUser.getGymId());
    }

    @PostMapping("/renew")
    public GymSubscriptionStatusResponse renew(@Valid @RequestBody SubscriptionRenewRequest request) {
        GmsUserDetails currentUser = SecurityUtils.requireCurrentUser();
        return subscriptionService.renewSubscription(currentUser.getGymId(), currentUser.getId(), request);
    }
}