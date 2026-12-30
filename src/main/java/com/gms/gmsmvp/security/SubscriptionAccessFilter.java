package com.gms.gmsmvp.security;

import com.gms.gmsmvp.dto.GymSubscriptionStatusResponse;
import com.gms.gmsmvp.entity.Gym;
import com.gms.gmsmvp.repository.GymRepository;
import com.gms.gmsmvp.service.SubscriptionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class SubscriptionAccessFilter extends OncePerRequestFilter {

    private final SubscriptionService subscriptionService;
    private final GymRepository gymRepository;

    public SubscriptionAccessFilter(@Lazy SubscriptionService subscriptionService,
                                    GymRepository gymRepository) {
        this.subscriptionService = subscriptionService;
        this.gymRepository = gymRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String method = request.getMethod();

        if (HttpMethod.OPTIONS.matches(method)
                || !path.startsWith("/api/")
                || path.startsWith("/api/auth/")
                || path.startsWith("/api/subscriptions/")
                || path.startsWith("/api/me/")
                || path.startsWith("/api/superadmin/")) {
            filterChain.doFilter(request, response);
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof GmsUserDetails user)) {
            filterChain.doFilter(request, response);
            return;
        }

        if ("SUPER_ADMIN".equalsIgnoreCase(user.getRoleName()) || user.getGymId() == null) {
            filterChain.doFilter(request, response);
            return;
        }

        Optional<Gym> gymOpt = gymRepository.findById(user.getGymId());
        if (gymOpt.isPresent() && !"ACTIVE".equalsIgnoreCase(gymOpt.get().getStatus())) {
            writeForbidden(response, "GYM_DEACTIVATED",
                    "Your gym account has been deactivated by the administrator. Please contact support.", path);
            return;
        }

        GymSubscriptionStatusResponse status = subscriptionService.getGymSubscriptionStatus(user.getGymId());

        if (Boolean.TRUE.equals(status.getBlocked())) {
            writeForbidden(response, "SUBSCRIPTION_EXPIRED",
                    "Your gym subscription has expired. Please renew your plan to continue using PulseGMS.", path);
            return;
        }

        if (Boolean.TRUE.equals(status.getReadOnly())
                && !(HttpMethod.GET.matches(method) || HttpMethod.HEAD.matches(method))) {
            writeForbidden(response, "SUBSCRIPTION_GRACE_READONLY",
                    "Your subscription expired. You are in a 3-day read-only grace period ("
                            + status.getGraceDaysRemaining() + " day(s) left). Renew now to make changes.", path);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeForbidden(HttpServletResponse response, String errorCode, String message, String path) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(String.format(
                "{\"timestamp\":\"%s\",\"status\":403,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                LocalDateTime.now(), errorCode, message.replace("\"", "\\\""), path.replace("\"", "\\\"")));
    }
}