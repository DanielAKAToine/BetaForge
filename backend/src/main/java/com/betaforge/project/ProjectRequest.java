package com.betaforge.project;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProjectRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull @Pattern(regexp = "PC|Consola|Android|iOS") String platform,
        // BigDecimal so that 1.5 is rejected instead of silently becoming 1.
        @NotNull @Digits(integer = 7, fraction = 0) @Min(0) @Max(1_000_000) BigDecimal keysAvailable,
        @NotBlank @Size(max = 4000) String systemRequirements,
        @NotBlank @Size(max = 1000) String rewards,
        @NotNull LocalDate endDate,
        @Size(max = 100) String version,
        // Key count the edit form was opened with; required when editing.
        Integer previousKeys) {

    void applyTo(Project project) {
        project.update(name.trim(), platform, keysAvailable.intValueExact(), systemRequirements.trim(),
                rewards.trim(), endDate, version == null || version.isBlank() ? "Alpha/Beta" : version.trim());
    }
}
