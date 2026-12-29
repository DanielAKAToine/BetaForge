package com.betaforge.project;

import com.betaforge.auth.CurrentUser;
import com.betaforge.config.Guard;
import com.betaforge.user.ProfileType;
import com.betaforge.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {
    private final ProjectRepository projects;
    private final CurrentUser currentUser;

    public ProjectController(ProjectRepository projects, CurrentUser currentUser) {
        this.projects = projects;
        this.currentUser = currentUser;
    }

    @GetMapping
    List<ProjectResponse> list() {
        return projects.findAllWithOwner().stream().map(ProjectResponse::from).toList();
    }

    @GetMapping("/mine")
    List<ProjectResponse> mine() {
        User user = developer();
        return projects.findByOwner(user.getId()).stream().map(ProjectResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    ProjectResponse create(@Valid @RequestBody ProjectRequest request) {
        Project project = new Project(developer());
        request.applyTo(project);
        return ProjectResponse.from(projects.save(project));
    }

    @PutMapping("/{id}")
    @Transactional
    ProjectResponse edit(@PathVariable UUID id, @Valid @RequestBody ProjectRequest request) {
        User user = developer();
        // Locked so that an edit cannot interleave with an approval that is using a key.
        Project project = projects.findForUpdate(id).orElseThrow(Guard::notFound);
        Guard.require(project.getOwner().getId().equals(user.getId()));
        // Keys may have been used since the form was opened; saving the old count would give them back.
        if (request.previousKeys() == null || request.previousKeys() != project.getKeysAvailable()) {
            throw Guard.conflict("The number of available keys changed. Please check it and save again.");
        }
        request.applyTo(project);
        return ProjectResponse.from(project);
    }

    private User developer() {
        User user = currentUser.require();
        Guard.require(user, ProfileType.DEVELOPER);
        return user;
    }
}
