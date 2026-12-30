package com.gms.gmsmvp.repository;

import com.gms.gmsmvp.entity.Membership;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    boolean existsByMembershipCode(String membershipCode);

    boolean existsByMemberIdAndGymIdAndMembershipStatus(Long memberId, Long gymId, String membershipStatus);

    long countByGymIdAndMembershipStatus(Long gymId, String membershipStatus);

    @Query(value = """
        WITH ranked_memberships AS (
            SELECT
                m.*,
                COUNT(*) OVER (
                    PARTITION BY m.member_id
                ) AS total_memberships,
                ROW_NUMBER() OVER (
                    PARTITION BY m.member_id
                    ORDER BY
                        m.start_date DESC,
                        m.created_at DESC,
                        m.id DESC
                ) AS rn
            FROM tbl_memberships m
            WHERE m.gym_id = :gymId
        )
        SELECT
            m.id AS membershipId,
            m.membership_code AS membershipCode,
            m.member_id AS memberId,
            m.plan_id AS planId,
            m.start_date AS startDate,
            m.end_date AS endDate,
            m.amount AS amount,
            m.membership_status AS membershipStatus,
            m.total_memberships AS totalMemberships,
            mem.member_code AS memberCode,
            CONCAT(mem.first_name, ' ', mem.last_name) AS memberName,
            p.plan_name AS planName
        FROM ranked_memberships m
        JOIN tbl_members mem ON mem.id = m.member_id
        JOIN tbl_membership_plans p ON p.id = m.plan_id
        WHERE m.rn = 1
          AND (:status IS NULL OR m.membership_status = :status)
          AND (
                :search IS NULL
                OR LOWER(m.membership_code) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(mem.member_code) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(mem.first_name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(mem.last_name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(p.plan_name) LIKE LOWER(CONCAT('%', :search, '%'))
          )
        ORDER BY m.start_date DESC
        """,
            countQuery = """
        WITH ranked_memberships AS (
            SELECT
                m.*,
                ROW_NUMBER() OVER (
                    PARTITION BY m.member_id
                    ORDER BY
                        m.start_date DESC,
                        m.created_at DESC,
                        m.id DESC
                ) AS rn
            FROM tbl_memberships m
            WHERE m.gym_id = :gymId
        )
        SELECT COUNT(*)
        FROM ranked_memberships m
        JOIN tbl_members mem ON mem.id = m.member_id
        JOIN tbl_membership_plans p ON p.id = m.plan_id
        WHERE m.rn = 1
          AND (:status IS NULL OR m.membership_status = :status)
          AND (
                :search IS NULL
                OR LOWER(m.membership_code) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(mem.member_code) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(mem.first_name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(mem.last_name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(p.plan_name) LIKE LOWER(CONCAT('%', :search, '%'))
          )
        """,
            nativeQuery = true)
    Page<MembershipSummaryProjection> searchGroupedByMember(
            @Param("gymId") Long gymId,
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Membership m
            set m.membershipStatus = :expiredStatus,
                m.membershipStatusId = :expiredStatusId
            where m.membershipStatus = :activeStatus
              and m.endDate < :today
            """)
    int expirePastDue(@Param("today") LocalDate today,
                      @Param("activeStatus") String activeStatus,
                      @Param("expiredStatus") String expiredStatus,
                      @Param("expiredStatusId") Long expiredStatusId);

    @Query("""
            select m from Membership m
            where m.gymId = :gymId
              and m.membershipStatus = 'ACTIVE'
              and m.endDate >= :today
              and m.endDate <= :horizon
            order by m.endDate asc
            """)
    List<Membership> findExpiringSoon(@Param("gymId") Long gymId,
                                      @Param("today") LocalDate today,
                                      @Param("horizon") LocalDate horizon,
                                      Pageable pageable);

    @Query("""
            select count(m) from Membership m
            where m.gymId = :gymId
              and m.membershipStatus = 'ACTIVE'
              and m.endDate >= :today
              and m.endDate <= :horizon
            """)
    long countExpiringSoon(@Param("gymId") Long gymId,
                           @Param("today") LocalDate today,
                           @Param("horizon") LocalDate horizon);

    @Query("""
            select m from Membership m
            where m.gymId = :gymId
              and m.membershipStatus = 'EXPIRED'
              and not exists (
                    select 1 from Membership a
                    where a.memberId = m.memberId
                      and a.gymId = m.gymId
                      and a.membershipStatus = 'ACTIVE'
              )
            order by m.endDate asc
            """)
    List<Membership> findExpiredNeedingRenew(@Param("gymId") Long gymId, Pageable pageable);

    @Query("""
            select count(m) from Membership m
            where m.gymId = :gymId
              and m.membershipStatus = 'EXPIRED'
              and not exists (
                    select 1 from Membership a
                    where a.memberId = m.memberId
                      and a.gymId = m.gymId
                      and a.membershipStatus = 'ACTIVE'
              )
            """)
    long countExpiredNeedingRenew(@Param("gymId") Long gymId);

    @Query("""
            select count(m) from Membership m
            where m.gymId = :gymId
              and m.amount > (
                    select coalesce(sum(p.amount), 0) from Payment p
                    where p.membershipId = m.id
                      and p.paymentStatus not in ('REFUNDED', 'CANCELLED')
              )
            """)
    long countOutstanding(@Param("gymId") Long gymId);

    @Query("""
            select coalesce(sum(
                m.amount - (
                    select coalesce(sum(p.amount), 0) from Payment p
                    where p.membershipId = m.id
                      and p.paymentStatus not in ('REFUNDED', 'CANCELLED')
                )
            ), 0) from Membership m
            where m.gymId = :gymId
              and m.amount > (
                    select coalesce(sum(p.amount), 0) from Payment p
                    where p.membershipId = m.id
                      and p.paymentStatus not in ('REFUNDED', 'CANCELLED')
              )
            """)
    BigDecimal sumOutstandingAmount(@Param("gymId") Long gymId);

    @Query("""
            select m from Membership m
            where m.gymId = :gymId
              and m.amount > (
                    select coalesce(sum(p.amount), 0) from Payment p
                    where p.membershipId = m.id
                      and p.paymentStatus not in ('REFUNDED', 'CANCELLED')
              )
            order by m.id desc
            """)
    List<Membership> findOutstanding(@Param("gymId") Long gymId, Pageable pageable);

    Optional<List<Membership>> findByMemberIdAndGymId(Long memberId, Long gymId);
}
