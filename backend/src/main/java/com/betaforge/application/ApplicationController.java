package com.betaforge.application;

import com.betaforge.auth.CurrentUser;
import com.betaforge.auth.MailService;
import com.betaforge.config.Guard;
import com.betaforge.user.ProfileType;
import com.betaforge.user.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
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
    private final MailService mail;
    private final TaskExecutor executor;

    public ApplicationController(ApplicationService applications, CurrentUser currentUser, MailService mail,
                                 @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.mail = mail;
        this.executor = executor;
        this.applications = applications;
        this.currentUser = currentUser;
    }

    @PostMapping("/projects/{id}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    void apply(@PathVariable UUID id, @Valid @RequestBody ApplyRequest request) {
        var created = applications.apply(user(ProfileType.PLAYER), id, request.motivation());
        // Sent after the transaction committed, in the background: email trouble never fails the request.
        executor.execute(() -> mail.sendNewApplication(created.developerEmail(), created.projectName()));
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
        return decide(id, true);
    }

    @PostMapping("/applications/{id}/reject")
    ApplicationResponse reject(@PathVariable UUID id) {
        return decide(id, false);
    }

    private ApplicationResponse decide(UUID id, boolean approve) {
        ApplicationResponse decided = applications.decide(user(ProfileType.DEVELOPER), id, approve);
        executor.execute(() -> mail.sendDecision(decided.playerEmail(), decided.projectName(), approve));
        return decided;
    }

    private User user(ProfileType type) {
        User user = currentUser.require();
        Guard.require(user, type);
        return user;
    }
}
