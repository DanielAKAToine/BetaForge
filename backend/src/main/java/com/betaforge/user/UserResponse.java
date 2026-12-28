package com.betaforge.user;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public record UserResponse(UUID id, String email, String firstName, String lastName, LocalDate birthdate,
                           ProfileType profileType, String devType, String studioName, String mainProject,
                           String discord, Hardware hardware, Set<UUID> favoriteProjects) {

    public record Hardware(String os, String cpu, String gpu, String ram) {
    }

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getBirthdate(),
                u.getProfileType(), u.getDevType(), u.getStudioName(), u.getMainProject(), u.getDiscord(),
                new Hardware(u.getOs(), u.getCpu(), u.getGpu(), u.getRam()), Set.copyOf(u.getFavoriteProjects()));
    }
}
