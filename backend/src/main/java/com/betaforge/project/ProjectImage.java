package com.betaforge.project;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "project_images")
public class ProjectImage {
    @Id
    private UUID id = UUID.randomUUID();
    private UUID projectId;
    private String contentType;
    private byte[] data;
    private Instant createdAt;

    protected ProjectImage() {
    }

    ProjectImage(UUID projectId, String contentType, byte[] data, Instant createdAt) {
        this.projectId = projectId;
        this.contentType = contentType;
        this.data = data;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public String getContentType() { return contentType; }
    public byte[] getData() { return data; }
}
