package com.betaforge.review;

import com.betaforge.application.Application;
import com.betaforge.application.ApplicationRepository;
import com.betaforge.application.ApplicationStatus;
import com.betaforge.auth.CurrentUser;
import com.betaforge.config.ApiException;
import com.betaforge.config.Guard;
import com.betaforge.user.User;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/applications/{id}/review")
@Transactional
public class ReviewController {
    private static final Duration WINDOW = Duration.ofDays(15);
    private static final String DUPLICATE = "You have already submitted a review.";

    private final ReviewRepository reviews;
    private final ApplicationRepository applications;
    private final CurrentUser currentUser;
    private final Clock clock;

    public ReviewController(ReviewRepository reviews, ApplicationRepository applications,
                            CurrentUser currentUser, Clock clock) {
        this.reviews = reviews;
        this.applications = applications;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void submit(@PathVariable UUID id, @Valid @RequestBody ReviewRequest request) {
        User user = currentUser.require();
        Application application = applications.findById(id).orElseThrow(Guard::notFound);
        Guard.require(application.getPlayer().getId().equals(user.getId()));
        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw Guard.conflict("Only approved applications can be reviewed.");
        }
        if (!clock.instant().isBefore(application.getApprovedAt().plus(WINDOW))) {
            throw Guard.conflict("The 15 day testing period has ended.");
        }
        if (reviews.existsByApplicationId(id)) {
            throw Guard.conflict(DUPLICATE);
        }
        boolean console = "Consola".equals(application.getProject().getPlatform());
        Stream<String> required = console ? Stream.of(request.deviceModel())
                : Stream.of(request.cpu(), request.gpu(), request.ram(), request.os());
        if (required.anyMatch(value -> value == null || value.isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please fill in all mandatory hardware fields.");
        }
        try {
            reviews.saveAndFlush(new Review(id, request, clock.instant()));
        } catch (DataIntegrityViolationException e) {
            throw Guard.conflict(DUPLICATE);
        }
    }

    @GetMapping
    ReviewResponse read(@PathVariable UUID id) {
        User user = currentUser.require();
        Application application = applications.findById(id).orElseThrow(Guard::notFound);
        Guard.require(application.getPlayer().getId().equals(user.getId())
                || application.getProject().getOwner().getId().equals(user.getId()));
        Review review = reviews.findByApplicationId(id).orElseThrow(Guard::notFound);
        return new ReviewResponse(application.getPlayer().getEmail(), review.getRating(), review.getFeedback(),
                review.getBugsReport(), application.getProject().getPlatform(),
                new ReviewResponse.HardwareSpecs(review.getCpu(), review.getGpu(), review.getRam(),
                        review.getOs(), review.getDeviceModel()));
    }
}
