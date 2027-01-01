package com.betaforge.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectKeyRepository extends JpaRepository<ProjectKey, UUID> {
    List<ProjectKey> findByProjectIdAndApplicationIdIsNullOrderByCode(UUID projectId);

    Optional<ProjectKey> findFirstByProjectIdAndApplicationIdIsNullOrderByCode(UUID projectId);

    long countByProjectIdAndApplicationIdIsNull(UUID projectId);

    boolean existsByProjectIdAndCode(UUID projectId, String code);
}
