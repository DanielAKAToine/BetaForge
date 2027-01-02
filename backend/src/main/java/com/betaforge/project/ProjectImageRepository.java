package com.betaforge.project;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ProjectImageRepository extends JpaRepository<ProjectImage, UUID> {
    // Only the ids: listing projects must not load the pictures themselves.
    @Query("select i.id from ProjectImage i where i.projectId = :projectId order by i.createdAt, i.id")
    List<UUID> findIds(UUID projectId);

    long countByProjectId(UUID projectId);
}
