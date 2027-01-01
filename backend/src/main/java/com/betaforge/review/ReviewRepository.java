package com.betaforge.review;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    boolean existsByApplicationId(UUID applicationId);

    Optional<Review> findByApplicationId(UUID applicationId);
}
