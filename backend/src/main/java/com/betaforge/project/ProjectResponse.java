package com.betaforge.project;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProjectResponse(UUID id, String name, String platform, int keysAvailable,
                              String systemRequirements, String rewards, LocalDate endDate,
                              String version, UUID developerId, String studioName, boolean closed, boolean ended,
                              String description, List<UUID> images) {

    static ProjectResponse from(Project p, long keysAvailable, LocalDate today, List<UUID> images) {
        String studio = p.getOwner().getStudioName();
        return new ProjectResponse(p.getId(), p.getName(), p.getPlatform(), (int) keysAvailable,
                p.getSystemRequirements(), p.getRewards(), p.getEndDate(), p.getVersion(),
                p.getOwner().getId(),
                studio == null || studio.isBlank() ? "Independent Developer" : studio, p.isClosed(), p.hasEnded(today),
                p.getDescription(), images);
    }
}
