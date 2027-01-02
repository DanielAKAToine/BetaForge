package com.betaforge.application;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {
    @Query("select a from Application a join fetch a.project join fetch a.player u "
            + "where u.id = :playerId order by a.appliedAt desc")
    List<Application> findByPlayer(UUID playerId);

    @Query("select a from Application a join fetch a.project p join fetch a.player "
            + "where p.owner.id = :ownerId order by a.appliedAt desc")
    List<Application> findReceived(UUID ownerId);

    boolean existsByProjectIdAndStatus(UUID projectId, ApplicationStatus status);

    void deleteByProjectId(UUID projectId);

    boolean existsByProjectIdAndPlayerId(UUID projectId, UUID playerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Application a where a.id = :id")
    Optional<Application> findForUpdate(UUID id);
}
