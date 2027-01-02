package com.betaforge.application;

import com.betaforge.project.Project;
import com.betaforge.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "applications")
public class Application {
    @Id
    private UUID id = UUID.randomUUID();
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private Project project;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id")
    private User player;
    private String motivation;
    @Enumerated(EnumType.STRING)
    private ApplicationStatus status = ApplicationStatus.PENDING;
    private String keyCode;
    private Instant appliedAt;
    private Instant approvedAt;

    protected Application() {
    }

    Application(Project project, User player, String motivation, Instant appliedAt) {
        this.project = project;
        this.player = player;
        this.motivation = motivation;
        this.appliedAt = appliedAt;
    }

    void approve(String key, Instant when) {
        this.status = ApplicationStatus.APPROVED;
        this.keyCode = key;
        this.approvedAt = when;
    }

    void reject() {
        this.status = ApplicationStatus.REJECTED;
    }

    public UUID getId() { return id; }
    public Project getProject() { return project; }
    public User getPlayer() { return player; }
    public String getMotivation() { return motivation; }
    public ApplicationStatus getStatus() { return status; }
    public String getKeyCode() { return keyCode; }
    public Instant getAppliedAt() { return appliedAt; }
    public Instant getApprovedAt() { return approvedAt; }
}
