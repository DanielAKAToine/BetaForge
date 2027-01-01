package com.betaforge.project;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "project_keys")
public class ProjectKey {
    @Id
    private UUID id = UUID.randomUUID();
    private UUID projectId;
    private String code;
    // Set once the key is handed to a tester.
    private UUID applicationId;

    protected ProjectKey() {
    }

    ProjectKey(UUID projectId, String code) {
        this.projectId = projectId;
        this.code = code;
    }

    public void assignTo(UUID applicationId) { this.applicationId = applicationId; }
    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public String getCode() { return code; }
    public UUID getApplicationId() { return applicationId; }
}
