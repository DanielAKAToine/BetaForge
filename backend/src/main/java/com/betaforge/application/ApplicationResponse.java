package com.betaforge.application;

import java.time.Instant;
import java.util.UUID;

public record ApplicationResponse(UUID id, UUID projectId, String projectName, String platform,
                                  String playerEmail, String motivation, ApplicationStatus status,
                                  String keyAssigned, Instant appliedAt, Instant approvedAt, boolean reviewed) {

    static ApplicationResponse from(Application a, boolean reviewed) {
        return new ApplicationResponse(a.getId(), a.getProject().getId(), a.getProject().getName(),
                a.getProject().getPlatform(), a.getPlayer().getEmail(), a.getMotivation(), a.getStatus(),
                a.getKeyCode(), a.getAppliedAt(), a.getApprovedAt(), reviewed);
    }
}
