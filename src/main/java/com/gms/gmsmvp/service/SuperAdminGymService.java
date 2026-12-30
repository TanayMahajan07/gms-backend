package com.gms.gmsmvp.service;

import com.gms.gmsmvp.dto.SuperAdminDashboardResponse;
import com.gms.gmsmvp.dto.SuperAdminGymSummaryResponse;
import com.gms.gmsmvp.dto.SuperAdminSubscriptionRecordResponse;
import com.gms.gmsmvp.entity.Gym;
import com.gms.gmsmvp.entity.GymSubscription;
import com.gms.gmsmvp.entity.Users;
import com.gms.gmsmvp.repository.GymRepository;
import com.gms.gmsmvp.repository.GymSubscriptionRepository;
import com.gms.gmsmvp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SuperAdminGymService {

    private final GymRepository gymRepository;
    private final GymSubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public SuperAdminDashboardResponse getSubscribedGymsOverview() {
        List<Gym> allGyms = gymRepository.findAll();
        Map<Long, Gym> gymMap = new HashMap<>();
        for (Gym gym : allGyms) {
            gymMap.put(gym.getId(), gym);
        }

        List<GymSubscription> allSubs = subscriptionRepository.findByGymIdIsNotNullOrderByCreatedAtDesc();
        Map<Long, List<GymSubscription>> subsByGym = new HashMap<>();
        BigDecimal totalRevenue = BigDecimal.ZERO;
        List<SuperAdminSubscriptionRecordResponse> subRecords = new ArrayList<>();

        for (GymSubscription s : allSubs) {
            subsByGym.computeIfAbsent(s.getGymId(), k -> new ArrayList<>()).add(s);
            if (s.getAmountPaid() != null) {
                totalRevenue = totalRevenue.add(s.getAmountPaid());
            }
            Gym gym = gymMap.get(s.getGymId());
            subRecords.add(new SuperAdminSubscriptionRecordResponse(
                    s.getId(),
                    s.getGymId(),
                    gym != null ? gym.getGymCode() : null,
                    gym != null ? gym.getGymName() : "Unknown Gym",
                    s.getPlan().getPlanCode(),
                    s.getPlan().getPlanName(),
                    s.getPlan().getDurationMonths(),
                    s.getAmountPaid(),
                    s.getPaymentMethod(),
                    s.getPaymentReference(),
                    Boolean.TRUE.equals(s.getBypass()),
                    s.getStartDate(),
                    s.getEndDate(),
                    computeRecordStatus(s),
                    s.getCreatedAt()
            ));
        }

        long activeGyms = 0;
        long expiringSoonGyms = 0;
        long gracePeriodGyms = 0;
        long expiredGyms = 0;
        List<SuperAdminGymSummaryResponse> gymSummaries = new ArrayList<>();

        LocalDate today = LocalDate.now();
        for (Gym gym : allGyms) {
            List<GymSubscription> gymSubs = subsByGym.getOrDefault(gym.getId(), List.of());
            Optional<GymSubscription> latestOpt = gymSubs.stream()
                    .filter(s -> s.getEndDate() != null)
                    .max(Comparator.comparing(GymSubscription::getEndDate));

            BigDecimal gymTotalPaid = gymSubs.stream()
                    .map(s -> s.getAmountPaid() == null ? BigDecimal.ZERO : s.getAmountPaid())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Optional<Users> adminOpt = userRepository.findByGymIdAndRole_RoleName(gym.getId(), "ADMIN");
            String adminUsername = adminOpt.map(Users::getUsername).orElse(null);
            String adminEmail = adminOpt.map(Users::getEmail).orElse(null);
            String adminMobile = adminOpt.map(Users::getMobile).orElse(null);
            String adminFullName = adminOpt.map(u ->
                    u.getLastName() == null || u.getLastName().isBlank()
                            ? u.getFirstName() : u.getFirstName() + " " + u.getLastName()
            ).orElse(null);

            String subStatus = "NONE";
            Long daysLeft = null;
            String latestPlanName = null;
            BigDecimal latestAmountPaid = BigDecimal.ZERO;
            String paymentMethod = null;
            Boolean bypass = false;
            LocalDate startDate = null;
            LocalDate endDate = null;

            if (latestOpt.isPresent()) {
                GymSubscription latest = latestOpt.get();
                latestPlanName = latest.getPlan().getPlanName();
                latestAmountPaid = latest.getAmountPaid();
                paymentMethod = latest.getPaymentMethod();
                bypass = Boolean.TRUE.equals(latest.getBypass());
                startDate = latest.getStartDate();
                endDate = latest.getEndDate();
                daysLeft = ChronoUnit.DAYS.between(today, endDate);
                if (daysLeft >= 0) {
                    if (daysLeft <= SubscriptionService.EXPIRING_SOON_DAYS) {
                        subStatus = "EXPIRING_SOON";
                        expiringSoonGyms++;
                    } else {
                        subStatus = "ACTIVE";
                        activeGyms++;
                    }
                } else {
                    long past = Math.abs(daysLeft);
                    if (past <= SubscriptionService.GRACE_PERIOD_DAYS) {
                        subStatus = "GRACE_PERIOD";
                        gracePeriodGyms++;
                    } else {
                        subStatus = "EXPIRED";
                        expiredGyms++;
                    }
                }
            }

            gymSummaries.add(new SuperAdminGymSummaryResponse(
                    gym.getId(),
                    gym.getGymCode(),
                    gym.getGymName(),
                    gym.getCity(),
                    gym.getState(),
                    gym.getPhone(),
                    gym.getEmail(),
                    gym.getStatus(),
                    adminUsername,
                    adminFullName,
                    adminEmail,
                    adminMobile,
                    latestPlanName,
                    latestAmountPaid,
                    gymTotalPaid,
                    (long) gymSubs.size(),
                    paymentMethod,
                    bypass,
                    startDate,
                    endDate,
                    daysLeft,
                    subStatus
            ));
        }

        gymSummaries.sort(Comparator.comparing(SuperAdminGymSummaryResponse::getGymId).reversed());

        return new SuperAdminDashboardResponse(
                allGyms.size(),
                activeGyms,
                expiringSoonGyms,
                gracePeriodGyms,
                expiredGyms,
                allSubs.size(),
                totalRevenue,
                gymSummaries,
                subRecords
        );
    }

    @Transactional
    public Gym updateGymStatus(Long gymId, String rawStatus) {
        String status = rawStatus == null ? "" : rawStatus.trim().toUpperCase(Locale.ROOT);
        if (!"ACTIVE".equals(status) && !"INACTIVE".equals(status)) {
            throw new IllegalArgumentException("Status must be ACTIVE or INACTIVE");
        }
        Gym gym = gymRepository.findById(gymId)
                .orElseThrow(() -> new com.gms.gmsmvp.exception.ResourceNotFoundException("Gym not found: " + gymId));
        gym.setStatus(status);
        return gymRepository.save(gym);
    }

    private String computeRecordStatus(GymSubscription s) {
        if ("EXPIRED".equalsIgnoreCase(s.getStatus())) return "EXPIRED";
        if (s.getEndDate() == null) return s.getStatus();
        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), s.getEndDate());
        if (daysLeft >= 0) return daysLeft <= SubscriptionService.EXPIRING_SOON_DAYS ? "EXPIRING_SOON" : "ACTIVE";
        return Math.abs(daysLeft) <= SubscriptionService.GRACE_PERIOD_DAYS ? "GRACE_PERIOD" : "EXPIRED";
    }
}