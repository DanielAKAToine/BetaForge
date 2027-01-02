package com.betaforge.application;

import com.betaforge.auth.CurrentUser;
import com.betaforge.config.Guard;
import com.betaforge.user.ProfileType;
import com.betaforge.user.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ApplicationController {

    record ApplyRequest(@NotBlank @Size(max = 4000) String motivation) {
    }

    private final ApplicationService applications;
    private final CurrentUser currentUser;

    public ApplicationController(ApplicationService applications, CurrentUser currentUser) {
        this.applications = applications;
        this.currentUser = currentUser;
    }

    @PostMapping("/projects/{id}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    void apply(@PathVariable UUID id, @Valid @RequestBody ApplyRequest request) {
        applications.apply(user(ProfileType.PLAYER), id, request.motivation());
    }

    @GetMapping("/applications/mine")
    List<ApplicationResponse> mine() {
        return applications.mine(user(ProfileType.PLAYER));
    }

    @GetMapping("/applications/received")
    List<ApplicationResponse> received() {
        return applications.received(user(ProfileType.DEVELOPER));
    }

    @PostMapping("/applications/{id}/approve")
    ApplicationResponse approve(@PathVariable UUID id) {
        return applications.decide(user(ProfileType.DEVELOPER), id, true);
    }

    @PostMapping("/applications/{id}/reject")
    ApplicationResponse reject(@PathVariable UUID id) {
        return applications.decide(user(ProfileType.DEVELOPER), id, false);
    }

    private User user(ProfileType type) {
        User user = currentUser.require();
        Guard.require(user, type);
        return user;
    }
}
