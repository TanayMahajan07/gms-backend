package com.gms.gmsmvp.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Projection for {@link com.gms.gmsmvp.entity.Membership}
 */
public interface MembershipSummaryProjection {
    Long getMembershipId();

    String getMembershipCode();

    Long getMemberId();

    Long getPlanId();

    LocalDate getStartDate();

    LocalDate getEndDate();

    BigDecimal getAmount();

    String getMembershipStatus();

    Long getTotalMemberships();

    String getMemberCode();

    String getMemberName();

    String getPlanName();
}