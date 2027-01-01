package com.betaforge.user;

import com.betaforge.auth.CurrentUser;
import com.betaforge.config.Guard;
import com.betaforge.project.ProjectRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/me")
@Transactional
public class ProfileController {

    record HardwareRequest(@Size(max = 100) String discord, @NotNull @Valid Specs hardware) {
    }

    record Specs(@Size(max = 100) String os, @Size(max = 100) String cpu,
                 @Size(max = 100) String gpu, @Size(max = 100) String ram) {
    }

    record StudioRequest(@NotBlank @Size(max = 200) String studioName) {
    }

    record MainProjectRequest(@NotBlank @Size(max = 200) String name) {
    }

    private final CurrentUser currentUser;
    private final ProjectRepository projects;

    public ProfileController(CurrentUser currentUser, ProjectRepository projects) {
        this.currentUser = currentUser;
        this.projects = projects;
    }

    @PutMapping("/hardware")
    UserResponse hardware(@Valid @RequestBody HardwareRequest request) {
        User user = player();
        Specs specs = request.hardware();
        user.setHardware(request.discord(), specs.os(), specs.cpu(), specs.gpu(), specs.ram());
        return UserResponse.from(user);
    }

    @PutMapping("/studio")
    UserResponse studio(@Valid @RequestBody StudioRequest request) {
        User user = developer();
        user.setStudioName(request.studioName().trim());
        user.setDevType("studio");
        return UserResponse.from(user);
    }

    @DeleteMapping("/studio")
    UserResponse removeStudio() {
        User user = developer();
        user.setStudioName(null);
        user.setDevType("independent");
        return UserResponse.from(user);
    }

    @PutMapping("/main-project")
    UserResponse mainProject(@Valid @RequestBody MainProjectRequest request) {
        User user = developer();
        user.setMainProject(request.name().trim());
        return UserResponse.from(user);
    }

    @PutMapping("/favorites/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addFavorite(@PathVariable UUID projectId) {
        User user = player();
        if (!projects.existsById(projectId)) {
            throw Guard.notFound();
        }
        user.getFavoriteProjects().add(projectId);
    }

    @DeleteMapping("/favorites/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeFavorite(@PathVariable UUID projectId) {
        player().getFavoriteProjects().remove(projectId);
    }

    private User player() {
        User user = currentUser.require();
        Guard.require(user, ProfileType.PLAYER);
        return user;
    }

    private User developer() {
        User user = currentUser.require();
        Guard.require(user, ProfileType.DEVELOPER);
        return user;
    }
}
