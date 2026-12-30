package com.gms.gmsmvp.repository;

import com.gms.gmsmvp.entity.GymSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GymSubscriptionRepository extends JpaRepository<GymSubscription, Long> {
    Optional<GymSubscription> findBySubscriptionToken(String subscriptionToken);
    Optional<GymSubscription> findTopByGymIdOrderByEndDateDesc(Long gymId);
    List<GymSubscription> findByGymIdOrderByCreatedAtDesc(Long gymId);
    List<GymSubscription> findByGymIdIsNotNullOrderByCreatedAtDesc();
}