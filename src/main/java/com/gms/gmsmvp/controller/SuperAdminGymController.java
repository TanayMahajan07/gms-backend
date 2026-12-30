package com.gms.gmsmvp.controller;

import com.gms.gmsmvp.dto.SuperAdminDashboardResponse;
import com.gms.gmsmvp.entity.Gym;
import com.gms.gmsmvp.service.SuperAdminGymService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/superadmin/gyms")
@RequiredArgsConstructor
public class SuperAdminGymController {

    private final SuperAdminGymService superAdminGymService;

    @GetMapping
    public SuperAdminDashboardResponse listSubscribedGyms() {
        return superAdminGymService.getSubscribedGymsOverview();
    }

    @PatchMapping("/{gymId}/status")
    public Map<String, Object> updateStatus(@PathVariable Long gymId, @RequestBody Map<String, String> body) {
        Gym updated = superAdminGymService.updateGymStatus(gymId, body.get("status"));
        return Map.of(
                "gymId", updated.getId(),
                "gymCode", updated.getGymCode(),
                "status", updated.getStatus()
        );
    }

    @PostMapping
    public void createDisabled() {
        throw new AccessDeniedException(
                "Super Admin cannot create gym admin users. New gyms must subscribe through the onboarding flow.");
    }
}