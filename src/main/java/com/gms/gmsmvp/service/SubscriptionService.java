package com.gms.gmsmvp.service;

import com.gms.gmsmvp.dto.*;
import com.gms.gmsmvp.entity.*;
import com.gms.gmsmvp.exception.DuplicateResourceException;
import com.gms.gmsmvp.exception.ResourceNotFoundException;
import com.gms.gmsmvp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    public static final int GRACE_PERIOD_DAYS = 3;
    public static final int EXPIRING_SOON_DAYS = 7;

    private static final String ADMIN_ROLE = "ADMIN";
    private static final String STATUS_PENDING_SIGNUP = "PENDING_SIGNUP";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_EXPIRING_SOON = "EXPIRING_SOON";
    private static final String STATUS_GRACE_PERIOD = "GRACE_PERIOD";
    private static final String STATUS_EXPIRED = "EXPIRED";
    private static final String STATUS_NONE = "NONE";
    private static final String DEFAULT_BYPASS_PLAN = "PLAN_1Y";

    private final SubscriptionPlanRepository planRepository;
    private final GymSubscriptionRepository subscriptionRepository;
    private final GymRepository gymRepository;
    private final GymSettingsRepository gymSettingsRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.subscription.bypass-code:GMS-BYPASS-2026}")
    private String configuredBypassCode;

    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponse> listActivePlans() {
        return planRepository.findByActiveTrueOrderByDurationMonthsAsc().stream()
                .map(p -> new SubscriptionPlanResponse(p.getId(), p.getPlanCode(), p.getPlanName(),
                        p.getDurationMonths(), p.getPrice(), p.getCurrency(), p.getDescription(),
                        Boolean.TRUE.equals(p.getPopular())))
                .toList();
    }

    @Transactional
    public SubscriptionTokenResponse checkout(SubscriptionCheckoutRequest request) {
        String planCode = request.getPlanCode().trim().toUpperCase(Locale.ROOT);
        SubscriptionPlan plan = planRepository.findByPlanCodeAndActiveTrue(planCode)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription plan not found: " + planCode));
        String paymentMethod = request.getPaymentMethod().trim().toUpperCase(Locale.ROOT);
        String ref = StringUtils.hasText(request.getTransactionReference())
                ? request.getTransactionReference().trim()
                : "SUB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        GymSubscription s = new GymSubscription();
        s.setSubscriptionToken(generateToken());
        s.setPlan(plan);
        s.setAmountPaid(plan.getPrice());
        s.setPaymentMethod(paymentMethod);
        s.setPaymentReference(ref);
        s.setBypass(false);
        s.setTokenUsed(false);
        s.setTokenExpiresAt(LocalDateTime.now().plusHours(24));
        s.setStatus(STATUS_PENDING_SIGNUP);
        return toTokenResponse(subscriptionRepository.save(s));
    }

    @Transactional
    public SubscriptionTokenResponse verifyBypass(SubscriptionBypassRequest request) {
        String submitted = request.getCode() == null ? "" : request.getCode().trim();
        if (!StringUtils.hasText(configuredBypassCode) || !configuredBypassCode.equals(submitted)) {
            throw new IllegalArgumentException("Invalid secret bypass code.");
        }
        String planCode = StringUtils.hasText(request.getPlanCode())
                ? request.getPlanCode().trim().toUpperCase(Locale.ROOT) : DEFAULT_BYPASS_PLAN;
        SubscriptionPlan plan = planRepository.findByPlanCodeAndActiveTrue(planCode)
                .orElseGet(() -> planRepository.findByActiveTrueOrderByDurationMonthsAsc().stream().findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException("No active subscription plans configured.")));
        GymSubscription s = new GymSubscription();
        s.setSubscriptionToken(generateToken());
        s.setPlan(plan);
        s.setAmountPaid(BigDecimal.ZERO);
        s.setPaymentMethod("BYPASS");
        s.setPaymentReference("BYPASS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        s.setBypass(true);
        s.setTokenUsed(false);
        s.setTokenExpiresAt(LocalDateTime.now().plusHours(2));
        s.setStatus(STATUS_PENDING_SIGNUP);
        return toTokenResponse(subscriptionRepository.save(s));
    }

    @Transactional(readOnly = true)
    public SubscriptionTokenResponse verifyToken(String token) {
        return toTokenResponse(requireValidUnusedToken(token));
    }

    @Transactional
    public GymSubscriptionStatusResponse getGymSubscriptionStatus(Long gymId) {
        if (gymId == null) {
            return emptyStatus();
        }
        Optional<GymSubscription> latestOpt = subscriptionRepository.findTopByGymIdOrderByEndDateDesc(gymId);
        if (latestOpt.isEmpty() || latestOpt.get().getEndDate() == null) {
            return emptyStatus();
        }
        GymSubscription latest = latestOpt.get();
        LocalDate today = LocalDate.now();
        long daysLeft = ChronoUnit.DAYS.between(today, latest.getEndDate());
        String effectiveStatus;
        int graceRemaining = 0;
        boolean expiringSoon = false;
        boolean readOnly = false;
        boolean blocked = false;
        if (daysLeft >= 0) {
            expiringSoon = daysLeft <= EXPIRING_SOON_DAYS;
            effectiveStatus = expiringSoon ? STATUS_EXPIRING_SOON : STATUS_ACTIVE;
        } else {
            long daysPastExpiry = Math.abs(daysLeft);
            if (!STATUS_EXPIRED.equals(latest.getStatus()) && daysPastExpiry > GRACE_PERIOD_DAYS) {
                latest.setStatus(STATUS_EXPIRED);
                subscriptionRepository.save(latest);
            }
            if (daysPastExpiry <= GRACE_PERIOD_DAYS) {
                effectiveStatus = STATUS_GRACE_PERIOD;
                graceRemaining = (int) (GRACE_PERIOD_DAYS - daysPastExpiry + 1);
                readOnly = true;
            } else {
                effectiveStatus = STATUS_EXPIRED;
                blocked = true;
            }
        }
        SubscriptionPlan plan = latest.getPlan();
        return new GymSubscriptionStatusResponse(effectiveStatus, plan.getPlanCode(), plan.getPlanName(),
                plan.getDurationMonths(), plan.getPrice(), latest.getAmountPaid(), latest.getPaymentMethod(),
                Boolean.TRUE.equals(latest.getBypass()), latest.getStartDate(), latest.getEndDate(),
                daysLeft, graceRemaining, expiringSoon, readOnly, blocked);
    }

    @Transactional
    public GymSubscriptionStatusResponse renewSubscription(Long gymId, Long userId, SubscriptionRenewRequest request) {
        if (gymId == null) {
            throw new IllegalArgumentException("No gym associated with this account.");
        }
        boolean isBypass = StringUtils.hasText(request.getBypassCode());
        if (isBypass && (!StringUtils.hasText(configuredBypassCode)
                || !configuredBypassCode.equals(request.getBypassCode().trim()))) {
            throw new IllegalArgumentException("Invalid secret bypass code.");
        }
        String planCode = request.getPlanCode().trim().toUpperCase(Locale.ROOT);
        SubscriptionPlan plan = planRepository.findByPlanCodeAndActiveTrue(planCode)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription plan not found: " + planCode));
        LocalDate today = LocalDate.now();
        Optional<GymSubscription> latestOpt = subscriptionRepository.findTopByGymIdOrderByEndDateDesc(gymId);
        LocalDate startDate = today;
        if (latestOpt.isPresent() && latestOpt.get().getEndDate() != null
                && !latestOpt.get().getEndDate().isBefore(today)) {
            startDate = latestOpt.get().getEndDate().plusDays(1);
        }
        LocalDate endDate = startDate.plusMonths(plan.getDurationMonths());
        String paymentMethod;
        String paymentRef;
        BigDecimal amountPaid;
        if (isBypass) {
            paymentMethod = "BYPASS";
            paymentRef = "REN-BYPASS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            amountPaid = BigDecimal.ZERO;
        } else {
            if (!StringUtils.hasText(request.getPaymentMethod())) {
                throw new IllegalArgumentException("Payment method is required.");
            }
            paymentMethod = request.getPaymentMethod().trim().toUpperCase(Locale.ROOT);
            paymentRef = StringUtils.hasText(request.getTransactionReference())
                    ? request.getTransactionReference().trim()
                    : "REN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            amountPaid = plan.getPrice();
        }
        // Expire all previous active subscriptions for this gym
        List<GymSubscription> previousSubs = subscriptionRepository.findByGymIdOrderByCreatedAtDesc(gymId);
        for (GymSubscription prev : previousSubs) {
            if (!STATUS_EXPIRED.equalsIgnoreCase(prev.getStatus())) {
                prev.setStatus(STATUS_EXPIRED);
                subscriptionRepository.save(prev);
            }
        }

        GymSubscription renewal = new GymSubscription();
        renewal.setSubscriptionToken(generateToken());
        renewal.setPlan(plan);
        renewal.setGymId(gymId);
        renewal.setCreatedByUserId(userId);
        renewal.setAmountPaid(amountPaid);
        renewal.setPaymentMethod(paymentMethod);
        renewal.setPaymentReference(paymentRef);
        renewal.setBypass(isBypass);
        renewal.setTokenUsed(true);
        renewal.setStartDate(startDate);
        renewal.setEndDate(endDate);
        renewal.setStatus(STATUS_ACTIVE);
        subscriptionRepository.save(renewal);
        return getGymSubscriptionStatus(gymId);
    }

    @Transactional
    public GymRegisterWithSubscriptionResponse registerGymWithSubscription(GymRegisterWithSubscriptionRequest request) {
        GymSubscription subscription = requireValidUnusedToken(request.getSubscriptionToken());
        var g = request.getGym();
        var a = request.getAdmin();
        String gymCode = StringUtils.hasText(g.getGymCode())
                ? g.getGymCode().trim().toUpperCase(Locale.ROOT) : generateGymCode();
        if (gymRepository.existsByGymCode(gymCode)) {
            throw new DuplicateResourceException("Gym code already exists: " + gymCode);
        }
        String username = a.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username already exists: " + username);
        }
        String email = a.getEmail().trim();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already exists: " + email);
        }
        Role adminRole = roleRepository.findByRoleName(ADMIN_ROLE)
                .orElseThrow(() -> new IllegalStateException("ADMIN role is required in tbl_roles"));
        Gym gym = new Gym();
        gym.setGymCode(gymCode);
        gym.setGymName(g.getGymName().trim());
        gym.setAddress(trimToNull(g.getAddress()));
        gym.setCity(trimToNull(g.getCity()));
        gym.setState(trimToNull(g.getState()));
        gym.setPhone(trimToNull(g.getPhone()));
        gym.setEmail(trimToNull(g.getEmail()));
        gym.setCurrency(StringUtils.hasText(g.getCurrency()) ? g.getCurrency().trim() : "INR");
        gym.setDateFormat(StringUtils.hasText(g.getDateFormat()) ? g.getDateFormat().trim() : "dd-MM-yyyy");
        gym.setStatus(STATUS_ACTIVE);
        Gym savedGym = gymRepository.save(gym);
        GymSettings settings = new GymSettings();
        settings.setGymId(savedGym.getId());
        settings.setGymName(savedGym.getGymName());
        settings.setAddress(savedGym.getAddress());
        settings.setPhone(savedGym.getPhone());
        settings.setEmail(savedGym.getEmail());
        settings.setCurrency(savedGym.getCurrency());
        settings.setDateFormat(savedGym.getDateFormat());
        settings.setExpiryAlertThresholds("3,7,15,30");
        settings.setReceiptPrefix("RCPT");
        gymSettingsRepository.save(settings);
        Users admin = new Users();
        admin.setUsername(username);
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(a.getPassword()));
        admin.setFirstName(a.getFirstName().trim());
        admin.setLastName(trimToNull(a.getLastName()));
        admin.setMobile(trimToNull(a.getMobile()));
        admin.setRole(adminRole);
        admin.setGymId(savedGym.getId());
        admin.setActive(true);
        Users savedAdmin = userRepository.save(admin);
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusMonths(subscription.getPlan().getDurationMonths());
        subscription.setGymId(savedGym.getId());
        subscription.setCreatedByUserId(savedAdmin.getId());
        subscription.setStartDate(startDate);
        subscription.setEndDate(endDate);
        subscription.setTokenUsed(true);
        subscription.setStatus(STATUS_ACTIVE);
        subscriptionRepository.save(subscription);
        String fullName = savedAdmin.getLastName() == null || savedAdmin.getLastName().isBlank()
                ? savedAdmin.getFirstName() : savedAdmin.getFirstName() + " " + savedAdmin.getLastName();
        return new GymRegisterWithSubscriptionResponse(savedGym.getId(), savedGym.getGymCode(), savedGym.getGymName(),
                savedAdmin.getId(), savedAdmin.getUsername(), savedAdmin.getEmail(), fullName,
                savedAdmin.getRole().getRoleName(), subscription.getPlan().getPlanName(), startDate, endDate,
                Boolean.TRUE.equals(subscription.getBypass()));
    }

    private GymSubscriptionStatusResponse emptyStatus() {
        return new GymSubscriptionStatusResponse(STATUS_NONE, null, null, null, null, null, null,
                false, null, null, null, 0, false, false, false);
    }

    private GymSubscription requireValidUnusedToken(String token) {
        if (!StringUtils.hasText(token)) {
            throw new IllegalArgumentException("Subscription token is required. Please subscribe first.");
        }
        GymSubscription s = subscriptionRepository.findBySubscriptionToken(token.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Invalid subscription token. Please subscribe again."));
        if (Boolean.TRUE.equals(s.getTokenUsed())) {
            throw new IllegalArgumentException("This subscription token has already been used to create a gym account.");
        }
        if (s.getTokenExpiresAt() != null && s.getTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("This subscription token has expired. Please subscribe again.");
        }
        return s;
    }

    private SubscriptionTokenResponse toTokenResponse(GymSubscription s) {
        SubscriptionPlan p = s.getPlan();
        return new SubscriptionTokenResponse(s.getSubscriptionToken(), p.getPlanCode(), p.getPlanName(),
                p.getDurationMonths(), p.getPrice(), s.getAmountPaid(), p.getCurrency(), s.getPaymentMethod(),
                Boolean.TRUE.equals(s.getBypass()), s.getTokenExpiresAt());
    }

    private String generateToken() {
        return "SUBTOK_" + UUID.randomUUID().toString().replace("-", "");
    }

    private String generateGymCode() {
        for (int i = 0; i < 10; i++) {
            String candidate = "GYM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
            if (!gymRepository.existsByGymCode(candidate)) return candidate;
        }
        return "GYM-" + System.currentTimeMillis();
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}