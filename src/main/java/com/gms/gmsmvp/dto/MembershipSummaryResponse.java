package com.gms.gmsmvp.dto;

import com.gms.gmsmvp.repository.MembershipSummaryProjection;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class MembershipSummaryResponse {

    private Long membershipId;
    private String membershipCode;

    private Long memberId;
    private String memberCode;
    private String memberName;

    private Long planId;
    private String planName;

    private LocalDate startDate;
    private LocalDate endDate;

    private BigDecimal amount;
    private String membershipStatus;

    private Long totalMemberships;

    public static MembershipSummaryResponse from(
            MembershipSummaryProjection projection) {

        return MembershipSummaryResponse.builder()
                .membershipId(projection.getMembershipId())
                .membershipCode(projection.getMembershipCode())
                .memberId(projection.getMemberId())
                .memberCode(projection.getMemberCode())
                .memberName(projection.getMemberName())
                .planId(projection.getPlanId())
                .planName(projection.getPlanName())
                .startDate(projection.getStartDate())
                .endDate(projection.getEndDate())
                .amount(projection.getAmount())
                .membershipStatus(projection.getMembershipStatus())
                .totalMemberships(projection.getTotalMemberships())
                .build();
    }
}
