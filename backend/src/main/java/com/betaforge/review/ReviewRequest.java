package com.betaforge.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotNull @Min(1) @Max(5) Integer rating,
        @NotBlank @Size(max = 4000) String feedback,
        @Size(max = 4000) String bugsReport,
        @Size(max = 100) String cpu,
        @Size(max = 100) String gpu,
        @Size(max = 100) String ram,
        @Size(max = 100) String os,
        @Size(max = 100) String deviceModel) {
}
