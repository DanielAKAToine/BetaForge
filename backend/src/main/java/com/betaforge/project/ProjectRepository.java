package com.betaforge.project;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    @Query("select p from Project p join fetch p.owner where p.closed = false and p.endDate >= :today order by p.name")
    List<Project> findOpenWithOwner(LocalDate today);

    @Query("select p from Project p join fetch p.owner where p.id = :id")
    Optional<Project> findWithOwner(UUID id);

    @Query("select p from Project p join fetch p.owner o where o.id = :ownerId order by p.name")
    List<Project> findByOwner(UUID ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Project p where p.id = :id")
    Optional<Project> findForUpdate(UUID id);

    @Modifying
    @Query(value = "delete from favorites where project_id = :id", nativeQuery = true)
    void deleteFavorites(UUID id);
}
