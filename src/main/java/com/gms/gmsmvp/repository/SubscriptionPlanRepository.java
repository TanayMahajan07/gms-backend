package com.gms.gmsmvp.repository;

import com.gms.gmsmvp.entity.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {
    List<SubscriptionPlan> findByActiveTrueOrderByDurationMonthsAsc();
    Optional<SubscriptionPlan> findByPlanCodeAndActiveTrue(String planCode);
    Optional<SubscriptionPlan> findByPlanCode(String planCode);
}
