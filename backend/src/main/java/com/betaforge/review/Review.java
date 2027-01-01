package com.betaforge.review;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reviews")
public class Review {
    @Id
    private UUID id = UUID.randomUUID();
    private UUID applicationId;
    private int rating;
    private String feedback;
    private String bugsReport;
    private String cpu;
    private String gpu;
    private String ram;
    private String os;
    private String deviceModel;
    private Instant createdAt;

    protected Review() {
    }

    Review(UUID applicationId, ReviewRequest r, Instant createdAt) {
        this.applicationId = applicationId;
        this.rating = r.rating();
        this.feedback = r.feedback().trim();
        this.bugsReport = r.bugsReport() == null || r.bugsReport().isBlank() ? "No bugs reported." : r.bugsReport().trim();
        this.cpu = r.cpu();
        this.gpu = r.gpu();
        this.ram = r.ram();
        this.os = r.os();
        this.deviceModel = r.deviceModel();
        this.createdAt = createdAt;
    }

    int getRating() { return rating; }
    String getFeedback() { return feedback; }
    String getBugsReport() { return bugsReport; }
    String getCpu() { return cpu; }
    String getGpu() { return gpu; }
    String getRam() { return ram; }
    String getOs() { return os; }
    String getDeviceModel() { return deviceModel; }
}
