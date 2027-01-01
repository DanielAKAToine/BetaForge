package com.betaforge.user;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {
    @Id
    private UUID id = UUID.randomUUID();
    private String email;
    private String passwordHash;
    private boolean emailVerified;
    private String firstName;
    private String lastName;
    private LocalDate birthdate;
    @Enumerated(EnumType.STRING)
    private ProfileType profileType;
    private String devType;
    private String studioName;
    private String mainProject;
    private String discord;
    private String os;
    private String cpu;
    private String gpu;
    private String ram;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "favorites", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "project_id")
    private Set<UUID> favoriteProjects = new HashSet<>();

    protected User() {
    }

    public User(String email, String passwordHash, String firstName, String lastName,
                LocalDate birthdate, ProfileType profileType) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthdate = birthdate;
        this.profileType = profileType;
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public boolean isEmailVerified() { return emailVerified; }
    public void verifyEmail() { this.emailVerified = true; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public LocalDate getBirthdate() { return birthdate; }
    public ProfileType getProfileType() { return profileType; }
    public String getDevType() { return devType; }
    public void setDevType(String devType) { this.devType = devType; }
    public String getStudioName() { return studioName; }
    public void setStudioName(String studioName) { this.studioName = studioName; }
    public String getMainProject() { return mainProject; }
    public void setMainProject(String mainProject) { this.mainProject = mainProject; }
    public String getDiscord() { return discord; }
    public String getOs() { return os; }
    public String getCpu() { return cpu; }
    public String getGpu() { return gpu; }
    public String getRam() { return ram; }
    public Set<UUID> getFavoriteProjects() { return favoriteProjects; }

    public void setHardware(String discord, String os, String cpu, String gpu, String ram) {
        this.discord = discord;
        this.os = os;
        this.cpu = cpu;
        this.gpu = gpu;
        this.ram = ram;
    }
}
