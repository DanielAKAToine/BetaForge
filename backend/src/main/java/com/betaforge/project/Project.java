package com.betaforge.project;

import com.betaforge.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "projects")
public class Project {
    @Id
    private UUID id = UUID.randomUUID();
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private User owner;
    private String name;
    private String platform;
    private String systemRequirements;
    private String rewards;
    private LocalDate endDate;
    private String version;
    private boolean closed;
    private String description = "";

    protected Project() {
    }

    public Project(User owner) {
        this.owner = owner;
    }

    public void update(String name, String platform, String systemRequirements,
                       String rewards, LocalDate endDate, String version) {
        this.name = name;
        this.platform = platform;
        this.systemRequirements = systemRequirements;
        this.rewards = rewards;
        this.endDate = endDate;
        this.version = version;
    }

    public void setClosed(boolean closed) { this.closed = closed; }
    public boolean isClosed() { return closed; }
    public void setDescription(String description) { this.description = description; }
    public String getDescription() { return description; }
    /** The end date is the last day on which testers can apply. */
    public boolean hasEnded(LocalDate today) { return endDate.isBefore(today); }

    public UUID getId() { return id; }
    public User getOwner() { return owner; }
    public String getName() { return name; }
    public String getPlatform() { return platform; }
    public String getSystemRequirements() { return systemRequirements; }
    public String getRewards() { return rewards; }
    public LocalDate getEndDate() { return endDate; }
    public String getVersion() { return version; }
}
