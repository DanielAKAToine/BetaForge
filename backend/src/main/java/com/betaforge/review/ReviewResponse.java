package com.betaforge.review;

public record ReviewResponse(String playerEmail, int rating, String feedback, String bugsReport,
                             String platform, HardwareSpecs hardwareSpecs) {

    public record HardwareSpecs(String cpu, String gpu, String ram, String os, String deviceModel) {
    }
}
