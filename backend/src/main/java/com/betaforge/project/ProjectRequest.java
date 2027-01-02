package com.betaforge.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record ProjectRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull @Pattern(regexp = "PC|Consola|Android|iOS") String platform,
        // Keys to add to the project's pool; editing never removes any.
        @Size(max = 1000) List<@Size(max = 200) String> newKeys,
        @NotBlank @Size(max = 4000) String systemRequirements,
        @NotBlank @Size(max = 1000) String rewards,
        @NotNull LocalDate endDate,
        @Size(max = 100) String version,
        @Size(max = 4000) String description) {

    void applyTo(Project project) {
        project.setDescription(description == null ? "" : description.trim());
        project.update(name.trim(), platform, systemRequirements.trim(), rewards.trim(), endDate,
                version == null || version.isBlank() ? "Alpha/Beta" : version.trim());
    }
}
