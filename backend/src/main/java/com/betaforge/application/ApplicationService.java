package com.betaforge.application;

import com.betaforge.config.Guard;
import com.betaforge.project.Project;
import com.betaforge.project.ProjectKey;
import com.betaforge.project.ProjectKeyRepository;
import com.betaforge.project.ProjectRepository;
import com.betaforge.review.ReviewRepository;
import com.betaforge.user.User;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ApplicationService {
    private static final String DUPLICATE = "You have already applied for this project!";

    private final ApplicationRepository applications;
    private final ProjectRepository projects;
    private final ReviewRepository reviews;
    private final ProjectKeyRepository keys;
    private final Clock clock;

    public ApplicationService(ApplicationRepository applications, ProjectRepository projects,
                              ReviewRepository reviews, ProjectKeyRepository keys, Clock clock) {
        this.applications = applications;
        this.projects = projects;
        this.reviews = reviews;
        this.keys = keys;
        this.clock = clock;
    }

    /** What the developer needs to be told about a new application. */
    record NewApplication(String developerEmail, String projectName) {
    }

    NewApplication apply(User player, UUID projectId, String motivation) {
        Project project = projects.findById(projectId).orElseThrow(Guard::notFound);
        if (applications.existsByProjectIdAndPlayerId(projectId, player.getId())) {
            throw Guard.conflict(DUPLICATE);
        }
        if (project.isClosed()) {
            throw Guard.conflict("This project is closed to new applications.");
        }
        if (project.hasEnded(LocalDate.now(clock))) {
            throw Guard.conflict("The testing period of this project has ended.");
        }
        if (keys.countByProjectIdAndApplicationIdIsNull(projectId) == 0) {
            throw Guard.conflict("This project is out of keys.");
        }
        try {
            applications.saveAndFlush(new Application(project, player, motivation.trim(), clock.instant()));
        } catch (DataIntegrityViolationException e) {
            throw Guard.conflict(DUPLICATE);
        }
        return new NewApplication(project.getOwner().getEmail(), project.getName());
    }

    List<ApplicationResponse> mine(User player) {
        return applications.findByPlayer(player.getId()).stream().map(this::response).toList();
    }

    List<ApplicationResponse> received(User developer) {
        return applications.findReceived(developer.getId()).stream().map(this::response).toList();
    }

    ApplicationResponse decide(User developer, UUID applicationId, boolean approve) {
        // Both rows are locked before anything is checked: application first, then project.
        Application application = applications.findForUpdate(applicationId).orElseThrow(Guard::notFound);
        Project project = projects.findForUpdate(application.getProject().getId()).orElseThrow(Guard::notFound);
        Guard.require(project.getOwner().getId().equals(developer.getId()));
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw Guard.conflict("This application was already processed.");
        }
        if (!approve) {
            application.reject();
        } else {
            // The project lock above means no one else can be taking a key now.
            ProjectKey key = keys.findFirstByProjectIdAndApplicationIdIsNullOrderByCode(project.getId())
                    .orElseThrow(() -> Guard.conflict("No keys left. Add more keys to this project."));
            key.assignTo(application.getId());
            application.approve(key.getCode(), clock.instant());
        }
        return response(application);
    }

    private ApplicationResponse response(Application a) {
        return ApplicationResponse.from(a, reviews.existsByApplicationId(a.getId()));
    }
}
