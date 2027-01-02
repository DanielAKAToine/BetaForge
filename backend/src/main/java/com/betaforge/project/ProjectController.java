package com.betaforge.project;

import com.betaforge.application.ApplicationRepository;
import com.betaforge.application.ApplicationStatus;
import com.betaforge.auth.CurrentUser;
import com.betaforge.config.ApiException;
import com.betaforge.config.Guard;
import com.betaforge.user.ProfileType;
import com.betaforge.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {
    private final ProjectRepository projects;
    private final ProjectKeyRepository keys;
    private final CurrentUser currentUser;
    private final ApplicationRepository applications;
    private final Clock clock;
    private final ProjectImageRepository images;

    private static final long MAX_IMAGE_BYTES = 2L * 1024 * 1024;
    private static final int MAX_IMAGES = 5;

    record KeyResponse(UUID id, String code) {
    }

    public ProjectController(ProjectRepository projects, ProjectKeyRepository keys, CurrentUser currentUser,
                             ApplicationRepository applications, Clock clock,
                             ProjectImageRepository images) {
        this.images = images;
        this.clock = clock;
        this.applications = applications;
        this.projects = projects;
        this.keys = keys;
        this.currentUser = currentUser;
    }

    @GetMapping
    List<ProjectResponse> list() {
        return projects.findOpenWithOwner(today()).stream().map(this::response).toList();
    }

    @GetMapping("/mine")
    List<ProjectResponse> mine() {
        User user = developer();
        return projects.findByOwner(user.getId()).stream().map(this::response).toList();
    }

    /** The page of one project. Closed and ended projects are only shown to their developer. */
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    ProjectResponse one(@PathVariable UUID id, Authentication auth) {
        Project project = projects.findWithOwner(id).orElseThrow(Guard::notFound);
        boolean visible = !project.isClosed() && !project.hasEnded(today());
        boolean owner = auth != null && project.getOwner().getId().equals(auth.getPrincipal());
        if (!visible && !owner) {
            throw Guard.notFound();
        }
        return response(project);
    }

    @PostMapping("/{id}/images")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    ProjectResponse addImage(@PathVariable UUID id, @RequestParam("file") MultipartFile file) throws IOException {
        Project project = ownProject(id);
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Images can be at most 2 MB.");
        }
        byte[] data = file.getBytes();
        String type = ImageType.of(data).orElseThrow(() ->
                new ApiException(HttpStatus.BAD_REQUEST, "Only PNG, JPEG or WebP images are accepted."));
        if (images.countByProjectId(id) >= MAX_IMAGES) {
            throw Guard.conflict("A project can have at most 5 images.");
        }
        images.saveAndFlush(new ProjectImage(id, type, data, clock.instant()));
        return response(project);
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void deleteImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        ownProject(id);
        ProjectImage image = images.findById(imageId).filter(i -> i.getProjectId().equals(id))
                .orElseThrow(Guard::notFound);
        images.delete(image);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    ProjectResponse create(@Valid @RequestBody ProjectRequest request) {
        Project project = new Project(developer());
        request.applyTo(project);
        projects.save(project);
        addKeys(project.getId(), request.newKeys());
        return response(project);
    }

    @PutMapping("/{id}")
    @Transactional
    ProjectResponse edit(@PathVariable UUID id, @Valid @RequestBody ProjectRequest request) {
        Project project = ownProject(id);
        request.applyTo(project);
        addKeys(id, request.newKeys());
        return response(project);
    }

    @GetMapping("/{id}/keys")
    @Transactional
    List<KeyResponse> unusedKeys(@PathVariable UUID id) {
        ownProject(id);
        return keys.findByProjectIdAndApplicationIdIsNullOrderByCode(id).stream()
                .map(k -> new KeyResponse(k.getId(), k.getCode())).toList();
    }

    @DeleteMapping("/{id}/keys/{keyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void deleteKey(@PathVariable UUID id, @PathVariable UUID keyId) {
        ownProject(id);
        // A key a tester already has cannot be taken back.
        ProjectKey key = keys.findById(keyId)
                .filter(k -> k.getProjectId().equals(id) && k.getApplicationId() == null)
                .orElseThrow(Guard::notFound);
        keys.delete(key);
    }

    @PostMapping("/{id}/close")
    @Transactional
    ProjectResponse close(@PathVariable UUID id) {
        return setClosed(id, true);
    }

    @PostMapping("/{id}/reopen")
    @Transactional
    ProjectResponse reopen(@PathVariable UUID id) {
        return setClosed(id, false);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void delete(@PathVariable UUID id) {
        Project project = ownProject(id);
        // Deleting would take away keys and reports testers already have.
        if (applications.existsByProjectIdAndStatus(id, ApplicationStatus.APPROVED)) {
            throw Guard.conflict("Testers already have keys for this project. Close it instead.");
        }
        applications.deleteByProjectId(id);
        projects.deleteFavorites(id);
        User owner = project.getOwner();
        if (project.getName().equals(owner.getMainProject())) {
            owner.setMainProject(null);
        }
        projects.delete(project);
    }

    private ProjectResponse setClosed(UUID id, boolean closed) {
        Project project = ownProject(id);
        project.setClosed(closed);
        return response(project);
    }

    /** The developer's own project, locked so that changes to its keys cannot interleave. */
    private Project ownProject(UUID id) {
        User user = developer();
        Project project = projects.findForUpdate(id).orElseThrow(Guard::notFound);
        Guard.require(project.getOwner().getId().equals(user.getId()));
        return project;
    }

    private void addKeys(UUID projectId, List<String> codes) {
        if (codes == null) {
            return;
        }
        codes.stream().filter(Objects::nonNull).map(String::trim).filter(c -> !c.isEmpty()).distinct()
                .filter(c -> !keys.existsByProjectIdAndCode(projectId, c))
                .forEach(c -> keys.save(new ProjectKey(projectId, c)));
    }

    private ProjectResponse response(Project project) {
        return ProjectResponse.from(project, keys.countByProjectIdAndApplicationIdIsNull(project.getId()),
                today(), images.findIds(project.getId()));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private User developer() {
        User user = currentUser.require();
        Guard.require(user, ProfileType.DEVELOPER);
        return user;
    }
}
